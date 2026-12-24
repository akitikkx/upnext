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

package com.theupnextapp.widget

import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.TraktUserListItem
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleEpisodeIds
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponse
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponseItem
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleShow
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktPlaybackResponse
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowInfo
import com.theupnextapp.repository.TraktRepository
import com.theupnextapp.repository.fakes.FakeDashboardRepository
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import java.io.IOException
import java.time.LocalDate

class UpnextWidgetDataProviderTest {
    private lateinit var dashboardRepository: FakeDashboardRepository
    private lateinit var traktRepository: TraktRepository
    private lateinit var provider: UpnextWidgetDataProvider

    @Before
    fun setUp() {
        dashboardRepository = FakeDashboardRepository()
        traktRepository = mock()
        provider =
            UpnextWidgetDataProvider(
                dashboardRepository = dashboardRepository,
                traktRepository = traktRepository,
                todayProvider = { LocalDate.of(2026, 12, 14) },
            )
    }

    @Test
    fun loadWidgetState_forGuestUser_returnsTonightOnTvFromTodayShows() =
        runTest {
            whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(null)
            dashboardRepository.setTodayShows(listOf(sampleScheduleShow(id = 1, name = "Severance")))

            val state = provider.loadWidgetState()

            assertEquals(UpnextWidgetMode.TONIGHT_ON_TV, state.mode)
            assertEquals(1, state.items.size)
            assertEquals("Severance", state.items.first().showTitle)
            assertEquals("Scripted · 55m", state.items.first().subtitle)
        }

    @Test
    fun loadWidgetState_forTraktUserWithSchedule_returnsTraktUpNextAndFiltersSpecials() =
        runTest {
            whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(validToken())
            val scheduleResponse =
                NetworkTraktMyScheduleResponse().apply {
                    add(
                        NetworkTraktMyScheduleResponseItem(
                            first_aired = "2026-12-15T02:00:00.000Z",
                            episode =
                                NetworkTraktMyScheduleEpisode(
                                    season = 0,
                                    number = 1,
                                    title = "Recap Special",
                                    ids = NetworkTraktMyScheduleEpisodeIds(1, null, null, null),
                                ),
                            show =
                                NetworkTraktMyScheduleShow(
                                    title = "Severance",
                                    year = 2022,
                                    ids = NetworkTraktMyScheduleShowIds(10, "severance", null, null, null),
                                ),
                        ),
                    )
                    add(
                        NetworkTraktMyScheduleResponseItem(
                            first_aired = "2026-12-15T02:00:00.000Z",
                            episode =
                                NetworkTraktMyScheduleEpisode(
                                    season = 2,
                                    number = 3,
                                    title = "Who Is Alive?",
                                    ids = NetworkTraktMyScheduleEpisodeIds(2, null, null, null),
                                ),
                            show =
                                NetworkTraktMyScheduleShow(
                                    title = "Severance",
                                    year = 2022,
                                    ids = NetworkTraktMyScheduleShowIds(10, "severance", null, null, null),
                                ),
                        ),
                    )
                }
            whenever(traktRepository.getTraktMySchedule(any(), any(), any()))
                .thenReturn(Result.success(scheduleResponse))

            val state = provider.loadWidgetState()

            assertEquals(UpnextWidgetMode.TRAKT_UP_NEXT, state.mode)
            assertEquals(1, state.items.size)
            assertEquals("Severance", state.items.first().showTitle)
            assertEquals("S02E03 · Who Is Alive?", state.items.first().subtitle)
        }

    @Test
    fun loadWidgetState_forTraktUserWithEmptySchedule_usesPlaybackProgress() =
        runTest {
            whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(validToken())
            whenever(traktRepository.getTraktMySchedule(any(), any(), any()))
                .thenReturn(Result.success(NetworkTraktMyScheduleResponse()))
            val playback =
                listOf(
                    NetworkTraktPlaybackResponse(
                        progress = 42.6f,
                        action = "pause",
                        type = "episode",
                        show =
                            NetworkTraktWatchedShowInfo(
                                title = "Andor",
                                year = 2022,
                                ids = NetworkTraktWatchedShowIds(trakt = 77, slug = "andor", tvdb = null, imdb = null, tmdb = null),
                            ),
                        episode =
                            NetworkTraktWatchedEpisode(
                                season = 1,
                                number = 6,
                                title = "The Eye",
                                plays = 0,
                                lastWatchedAt = null,
                                ids = null,
                            ),
                    ),
                )
            whenever(traktRepository.getTraktPlaybackProgress(any()))
                .thenReturn(Result.success(playback))

            val state = provider.loadWidgetState()

            assertEquals(UpnextWidgetMode.TRAKT_UP_NEXT, state.mode)
            assertEquals(1, state.items.size)
            assertEquals("Andor", state.items.first().showTitle)
            assertEquals("S01E06 · The Eye · 42%", state.items.first().subtitle)
        }

    @Test
    fun loadWidgetState_whenTraktOfflineOrHiatus_usesCachedWatchlistInsteadOfGenericTv() =
        runTest {
            whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(validToken())
            whenever(traktRepository.getTraktMySchedule(any(), any(), any()))
                .thenReturn(Result.failure(IOException("Offline")))
            whenever(traktRepository.getTraktPlaybackProgress(any()))
                .thenReturn(Result.failure(IOException("Offline")))
            whenever(traktRepository.traktWatchlistShows).thenReturn(
                flowOf(
                    listOf(
                        TraktUserListItem(
                            id = 1,
                            traktID = 500,
                            title = "Foundation",
                            year = "2021",
                            network = "Apple TV+",
                            status = "Returning Series",
                            imdbID = "tt0804484",
                            mediumImageUrl = null,
                            originalImageUrl = null,
                            slug = "foundation",
                            tmdbID = null,
                            tvdbID = null,
                            tvMazeID = null,
                            rating = 8.0,
                        ),
                    ),
                ),
            )
            dashboardRepository.setTodayShows(listOf(sampleScheduleShow(id = 9, name = "Silo")))

            val state = provider.loadWidgetState()

            assertEquals(UpnextWidgetMode.TRAKT_WATCHLIST, state.mode)
            assertEquals(1, state.items.size)
            assertEquals("Foundation", state.items.first().showTitle)
            assertEquals("Apple TV+ · Returning Series · 2021", state.items.first().subtitle)
        }

    @Test
    fun loadWidgetState_whenTraktUserHasNoItemsAnywhere_staysPersonalizedEmptyState() =
        runTest {
            whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(validToken())
            whenever(traktRepository.getTraktMySchedule(any(), any(), any()))
                .thenReturn(Result.success(NetworkTraktMyScheduleResponse()))
            whenever(traktRepository.getTraktPlaybackProgress(any()))
                .thenReturn(Result.success(emptyList()))
            whenever(traktRepository.traktWatchlistShows).thenReturn(flowOf(emptyList()))
            dashboardRepository.setTodayShows(listOf(sampleScheduleShow(id = 9, name = "Monday Night Football")))

            val state = provider.loadWidgetState()

            assertEquals(UpnextWidgetMode.TRAKT_UP_NEXT, state.mode)
            assertTrue(state.items.isEmpty())
        }

    @Test
    fun loadWidgetState_whenNoDataAvailable_returnsEmptyTonightOnTvState() =
        runTest {
            whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(null)
            dashboardRepository.setTodayShows(emptyList())

            val state = provider.loadWidgetState()

            assertEquals(UpnextWidgetMode.TONIGHT_ON_TV, state.mode)
            assertTrue(state.items.isEmpty())
        }

    private fun validToken(): TraktAccessToken {
        val nowSeconds = System.currentTimeMillis() / 1000L
        return TraktAccessToken(
            access_token = "test-access-token",
            created_at = nowSeconds,
            expires_in = 7200L,
            refresh_token = "test-refresh-token",
            scope = "public",
            token_type = "bearer",
        )
    }

    private fun sampleScheduleShow(
        id: Int,
        name: String,
    ): ScheduleShow =
        ScheduleShow(
            id = id,
            showId = id * 10,
            originalImage = null,
            mediumImage = null,
            language = "English",
            name = name,
            officialSite = null,
            premiered = "2024-01-01",
            runtime = "55",
            status = "Running",
            summary = "Summary",
            type = "Scripted",
            updated = null,
            url = null,
        )
}
