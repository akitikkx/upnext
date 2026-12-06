/*
 * MIT License
 *
 * Copyright (c) 2026 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and
 * associated documentation files (the "Software"), to deal in the Software without restriction,
 * including without limitation the rights to use, copy, modify, merge, publish, distribute,
 * sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or
 * substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING
 * BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM,
 * DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.repository

import com.theupnextapp.domain.EpisodePeople
import com.theupnextapp.domain.Result
import com.theupnextapp.domain.TmdbWatchProviders
import com.theupnextapp.network.TmdbService
import com.theupnextapp.network.TraktService
import com.theupnextapp.network.models.tmdb.NetworkTmdbPersonImagesResponse
import com.theupnextapp.network.models.tmdb.NetworkTmdbPersonProfile
import com.theupnextapp.network.models.trakt.NetworkTraktCast
import com.theupnextapp.network.models.trakt.NetworkTraktCrew
import com.theupnextapp.network.models.trakt.NetworkTraktCrewMember
import com.theupnextapp.network.models.trakt.NetworkTraktEpisodePeopleResponse
import com.theupnextapp.network.models.trakt.NetworkTraktPerson
import com.theupnextapp.network.models.trakt.NetworkTraktPersonIds
import com.theupnextapp.repository.fakes.FakeCrashlytics
import com.theupnextapp.repository.fakes.FakeTvMazeService
import com.theupnextapp.repository.fakes.FakeUpnextDao
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import retrofit2.HttpException
import retrofit2.Response

@ExperimentalCoroutinesApi
class ShowDetailRepositoryTmdbResilienceTest {
    private lateinit var fakeUpnextDao: FakeUpnextDao
    private lateinit var fakeTvMazeService: FakeTvMazeService
    private lateinit var fakeCrashlytics: FakeCrashlytics
    private lateinit var traktService: TraktService
    private lateinit var tmdbService: TmdbService
    private lateinit var showDetailRepository: ShowDetailRepository

    @Before
    fun setUp() {
        fakeUpnextDao = FakeUpnextDao()
        fakeTvMazeService = FakeTvMazeService()
        fakeCrashlytics = FakeCrashlytics()
        traktService = mock()
        tmdbService = mock()

        showDetailRepository =
            ShowDetailRepositoryImpl(
                upnextDao = fakeUpnextDao,
                tvMazeService = fakeTvMazeService,
                traktService = traktService,
                tmdbService = tmdbService,
                crashlytics = fakeCrashlytics,
            )
    }

    @Test
    fun `getEpisodePeople deduplicates tmdbId across roles and reuses person cache across episodes`() =
        runTest {
            val traktId = 500
            val sharedPerson =
                NetworkTraktPerson(
                    name = "Shared Creator",
                    ids = NetworkTraktPersonIds(trakt = 10, imdb = "nm10", tmdb = 777, slug = "shared", tvrage = null),
                )
            val episodeResponse =
                NetworkTraktEpisodePeopleResponse(
                    cast =
                        listOf(
                            NetworkTraktCast(
                                characters = listOf("Lead"),
                                person = sharedPerson,
                                episode_count = null,
                                series_regular = null,
                            ),
                        ),
                    guest_stars = emptyList(),
                    crew =
                        NetworkTraktCrew(
                            production = null,
                            art = null,
                            crew = null,
                            costume_and_make_up = null,
                            directing =
                                listOf(
                                    NetworkTraktCrewMember(
                                        jobs = listOf("Director"),
                                        person = sharedPerson,
                                    ),
                                ),
                            writing =
                                listOf(
                                    NetworkTraktCrewMember(
                                        jobs = listOf("Writer"),
                                        person = sharedPerson,
                                    ),
                                ),
                            sound = null,
                            camera = null,
                        ),
                )

            whenever(traktService.getEpisodePeopleAsync(traktId.toString(), 1, 1))
                .thenReturn(CompletableDeferred(episodeResponse))
            whenever(traktService.getEpisodePeopleAsync(traktId.toString(), 1, 2))
                .thenReturn(CompletableDeferred(episodeResponse))
            whenever(tmdbService.getPersonImagesAsync(777))
                .thenReturn(
                    CompletableDeferred(
                        NetworkTmdbPersonImagesResponse(
                            id = 777,
                            profiles =
                                listOf(
                                    NetworkTmdbPersonProfile(
                                        file_path = "/shared_777.jpg",
                                        width = 200,
                                        height = 300,
                                        aspect_ratio = 0.6,
                                        vote_average = 5.0,
                                        vote_count = 1,
                                        iso_639_1 = null,
                                    ),
                                ),
                        ),
                    ),
                )

            val ep1 = showDetailRepository.getEpisodePeople(traktId, 1, 1).toList()
                .first { it is Result.Success } as Result.Success<EpisodePeople>
            val ep2 = showDetailRepository.getEpisodePeople(traktId, 1, 2).toList()
                .first { it is Result.Success } as Result.Success<EpisodePeople>

            assertEquals("/shared_777.jpg", ep1.data.cast?.first()?.originalImageUrl)
            assertEquals("/shared_777.jpg", ep1.data.crew?.first()?.originalImageUrl)
            assertEquals("/shared_777.jpg", ep2.data.cast?.first()?.originalImageUrl)
            verify(tmdbService, times(1)).getPersonImagesAsync(777)
        }

    @Test
    fun `getEpisodePeople negative-caches 404 person lookups and skips non-positive tmdbIds`() =
        runTest {
            val traktId = 501
            val episodeResponse =
                NetworkTraktEpisodePeopleResponse(
                    cast =
                        listOf(
                            NetworkTraktCast(
                                characters = listOf("Missing"),
                                person =
                                    NetworkTraktPerson(
                                        name = "Not On TMDB",
                                        ids = NetworkTraktPersonIds(trakt = 1, imdb = null, tmdb = 4040, slug = null, tvrage = null),
                                    ),
                                episode_count = null,
                                series_regular = null,
                            ),
                            NetworkTraktCast(
                                characters = listOf("Invalid"),
                                person =
                                    NetworkTraktPerson(
                                        name = "Zero ID",
                                        ids = NetworkTraktPersonIds(trakt = 2, imdb = null, tmdb = 0, slug = null, tvrage = null),
                                    ),
                                episode_count = null,
                                series_regular = null,
                            ),
                        ),
                    guest_stars = emptyList(),
                    crew = null,
                )

            whenever(traktService.getEpisodePeopleAsync(traktId.toString(), 1, 1))
                .thenReturn(CompletableDeferred(episodeResponse))
            whenever(traktService.getEpisodePeopleAsync(traktId.toString(), 1, 2))
                .thenReturn(CompletableDeferred(episodeResponse))
            val notFoundDeferred = CompletableDeferred<NetworkTmdbPersonImagesResponse>()
            notFoundDeferred.completeExceptionally(
                HttpException(
                    Response.error<NetworkTmdbPersonImagesResponse>(
                        404,
                        "{}".toResponseBody("application/json".toMediaType()),
                    ),
                ),
            )
            whenever(tmdbService.getPersonImagesAsync(4040)).thenReturn(notFoundDeferred)

            showDetailRepository.getEpisodePeople(traktId, 1, 1).toList()
            showDetailRepository.getEpisodePeople(traktId, 1, 2).toList()

            verify(tmdbService, times(1)).getPersonImagesAsync(4040)
            verify(tmdbService, never()).getPersonImagesAsync(0)
        }

    @Test
    fun `TMDB endpoints short-circuit on non-positive IDs without network calls`() =
        runTest {
            val providers =
                showDetailRepository.getShowWatchProviders(imdbID = null, tmdbID = 0, countryCode = "US").toList()
                    .last() as Result.Success<TmdbWatchProviders>
            val credits =
                showDetailRepository.getPersonTvCredits(personId = 0).toList()
                    .last() as Result.Success
            val images =
                showDetailRepository.getPersonImages(personId = -1).toList()
                    .last() as Result.Success

            assertTrue(providers.data.providers.isNullOrEmpty())
            assertTrue(credits.data.cast.isNullOrEmpty())
            assertTrue(images.data.profiles.isNullOrEmpty())
            verify(tmdbService, never()).getShowWatchProvidersAsync(any())
            verify(tmdbService, never()).getPersonTvCreditsAsync(any())
            verify(tmdbService, never()).getPersonImagesAsync(any())
        }
}
