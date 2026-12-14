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

package com.theupnextapp.datasource

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.theupnextapp.database.TraktDao
import com.theupnextapp.database.UpnextDao
import com.theupnextapp.network.TraktService
import com.theupnextapp.network.TvMazeService
import com.theupnextapp.network.models.trakt.NetworkTraktUserStatsEpisodes
import com.theupnextapp.network.models.trakt.NetworkTraktUserStatsLists
import com.theupnextapp.network.models.trakt.NetworkTraktUserStatsRatings
import com.theupnextapp.network.models.trakt.NetworkTraktUserStatsResponse
import com.theupnextapp.network.models.trakt.NetworkTraktUserStatsShows
import com.theupnextapp.network.models.trakt.NetworkTraktUserStatsWatchlist
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import retrofit2.HttpException
import retrofit2.Response

class TraktUserStatsDataSourceTest {
    private val traktDao: TraktDao = mock()
    private val upnextDao: UpnextDao = mock()
    private val tvMazeService: TvMazeService = mock()
    private val firebaseCrashlytics: FirebaseCrashlytics = mock()
    private val traktService: TraktService = mock()
    private val moshi: Moshi =
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()

    private lateinit var dataSource: TraktAccountDataSource

    @Before
    fun setup() {
        dataSource =
            TraktAccountDataSource(
                traktDao = traktDao,
                traktService = traktService,
                moshi = moshi,
                upnextDao = upnextDao,
                tvMazeService = tvMazeService,
                firebaseCrashlytics = firebaseCrashlytics,
            )
    }

    @Test
    fun `getUserStats maps Trakt response into domain model and filters invalid rating keys`() =
        runBlocking {
            val response =
                NetworkTraktUserStatsResponse(
                    shows = NetworkTraktUserStatsShows(watched = 42, collected = 10, ratings = 25),
                    episodes = NetworkTraktUserStatsEpisodes(plays = 950, watched = 890, minutes = 40200, collected = 100, ratings = 60),
                    ratings =
                        NetworkTraktUserStatsRatings(
                            total = 85,
                            distribution = mapOf("8" to 40, "9" to 30, "10" to 15, "bad" to 5, "11" to 2),
                        ),
                    lists = NetworkTraktUserStatsLists(personal = 4),
                    watchlist = NetworkTraktUserStatsWatchlist(shows = 18),
                )
            whenever(traktService.getUserStatsAsync(eq("Bearer my_token")))
                .thenReturn(CompletableDeferred(response))

            val result = dataSource.getUserStats("my_token")

            assertTrue(result.isSuccess)
            val stats = result.getOrThrow()
            assertEquals(890, stats.episodesWatched)
            assertEquals(950, stats.episodesPlays)
            assertEquals(40200, stats.episodesMinutes)
            assertEquals(42, stats.showsWatched)
            assertEquals(85, stats.ratingsTotal)
            assertEquals(mapOf(8 to 40, 9 to 30, 10 to 15), stats.ratingsDistribution)
            assertEquals(18, stats.watchlistShows)
            assertEquals(4, stats.personalLists)
        }

    @Test
    fun `getUserStats returns failure when token is empty`() =
        runBlocking {
            val result = dataSource.getUserStats("")

            assertTrue(result.isFailure)
        }

    @Test
    fun `getUserStats handles partial null response safely`() =
        runBlocking {
            whenever(traktService.getUserStatsAsync(eq("Bearer token")))
                .thenReturn(CompletableDeferred(NetworkTraktUserStatsResponse()))

            val result = dataSource.getUserStats("token")

            assertTrue(result.isSuccess)
            val stats = result.getOrThrow()
            assertEquals(0, stats.episodesWatched)
            assertEquals(0, stats.episodesMinutes)
            assertEquals(0, stats.showsWatched)
            assertTrue(stats.ratingsDistribution.isEmpty())
        }

    @Test
    fun `getUserStats maps HTTP errors into failure result`() =
        runBlocking {
            val errorBody = """{"error":"unauthorized","error_description":"Token expired"}"""
                .toResponseBody("application/json".toMediaType())
            val deferred = CompletableDeferred<NetworkTraktUserStatsResponse>()
            deferred.completeExceptionally(HttpException(Response.error<Any>(401, errorBody)))
            whenever(traktService.getUserStatsAsync(eq("Bearer expired"))).thenReturn(deferred)

            val result = dataSource.getUserStats("expired")

            assertTrue(result.isFailure)
        }
}
