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

package com.theupnextapp.ui.stats

import com.theupnextapp.CoroutineTestRule
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.TraktUserStats
import com.theupnextapp.domain.WatchHistoryItem
import com.theupnextapp.domain.WatchHistorySyncResult
import com.theupnextapp.repository.TraktRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.Instant
import java.time.ZoneOffset
import java.util.Locale

@ExperimentalCoroutinesApi
class StatsAnalyticsAndViewModelTest {
    @get:Rule
    val coroutineTestRule = CoroutineTestRule()

    private fun validToken(): TraktAccessToken {
        val nowSeconds = System.currentTimeMillis() / 1000L
        return TraktAccessToken(
            access_token = "valid_stats_token",
            created_at = nowSeconds,
            expires_in = 86_400L,
            refresh_token = "refresh",
            scope = "public",
            token_type = "bearer",
        )
    }

    private fun historyItem(
        id: Long,
        showTraktId: Int,
        showTitle: String,
        season: Int,
        episode: Int,
        isoTime: String,
        posterUrl: String? = "https://example.com/$showTraktId.jpg",
    ): WatchHistoryItem =
        WatchHistoryItem(
            historyId = id,
            watchedAt = isoTime,
            watchedAtEpochMillis = Instant.parse(isoTime).toEpochMilli(),
            showTraktId = showTraktId,
            episodeTraktId = id.toInt(),
            showTvmazeId = showTraktId * 10,
            showImdbId = "tt$showTraktId",
            showTitle = showTitle,
            seasonNumber = season,
            episodeNumber = episode,
            episodeTitle = "Ep $episode",
            episodeImageUrl = null,
            showPosterUrl = posterUrl,
        )

    @Test
    fun `formatWatchDuration splits days hours and minutes accurately`() {
        val duration = StatsAnalytics.formatWatchDuration(totalMinutes = 2 * 1440 + 5 * 60 + 45)
        assertEquals(2, duration.days)
        assertEquals(5, duration.hours)
        assertEquals(45, duration.minutes)
        assertEquals(53, duration.totalHours)
        assertEquals(3225, duration.totalMinutes)
    }

    @Test
    fun `computeMonthlyActivity builds 6 chronological buckets and normalizes fractions`() {
        val nowMillis = Instant.parse("2026-12-14T12:00:00Z").toEpochMilli()
        val history =
            listOf(
                historyItem(1, 100, "Severance", 2, 1, "2026-12-10T10:00:00Z"),
                historyItem(2, 100, "Severance", 2, 2, "2026-12-11T10:00:00Z"),
                historyItem(3, 100, "Severance", 2, 3, "2026-12-12T10:00:00Z"),
                historyItem(4, 100, "Severance", 2, 4, "2026-12-13T10:00:00Z"),
                historyItem(5, 200, "Silo", 1, 1, "2026-10-05T10:00:00Z"),
                historyItem(6, 200, "Silo", 1, 2, "2026-10-06T10:00:00Z"),
            )

        val buckets =
            StatsAnalytics.computeMonthlyActivity(
                history = history,
                nowMillis = nowMillis,
                zoneId = ZoneOffset.UTC,
                locale = Locale.US,
            )

        assertEquals(6, buckets.size)
        assertEquals("2026-07", buckets.first().yearMonthKey)
        assertEquals("2026-12", buckets.last().yearMonthKey)
        assertEquals(4, buckets.last().episodeCount)
        assertEquals(1.0f, buckets.last().fraction, 0.001f)
        assertEquals(2, buckets[3].episodeCount)
        assertEquals(0.5f, buckets[3].fraction, 0.001f)
    }

    @Test
    fun `computeWatchStreakDays handles active streak and broken streak`() {
        val nowMillis = Instant.parse("2026-12-14T12:00:00Z").toEpochMilli()
        val consecutiveHistory =
            listOf(
                historyItem(1, 100, "Severance", 1, 1, "2026-12-14T08:00:00Z"),
                historyItem(2, 100, "Severance", 1, 2, "2026-12-13T20:00:00Z"),
                historyItem(3, 100, "Severance", 1, 3, "2026-12-12T19:00:00Z"),
                historyItem(4, 100, "Severance", 1, 4, "2026-12-10T19:00:00Z"),
            )

        assertEquals(
            3,
            StatsAnalytics.computeWatchStreakDays(consecutiveHistory, nowMillis, ZoneOffset.UTC),
        )

        val staleHistory =
            listOf(
                historyItem(1, 100, "Severance", 1, 1, "2026-12-10T08:00:00Z"),
            )
        assertEquals(
            0,
            StatsAnalytics.computeWatchStreakDays(staleHistory, nowMillis, ZoneOffset.UTC),
        )
    }

    @Test
    fun `computeAverageRating and buckets calculate weighted mean`() {
        val distribution = mapOf(8 to 2, 10 to 2)
        val average = StatsAnalytics.computeAverageRating(distribution)
        val buckets = StatsAnalytics.computeRatingBuckets(distribution)

        assertNotNull(average)
        assertEquals(9.0, average!!, 0.001)
        assertEquals(10, buckets.size)
        assertEquals(1.0f, buckets[7].fraction, 0.001f)
        assertEquals(1.0f, buckets[9].fraction, 0.001f)
        assertEquals(0f, buckets[0].fraction, 0.001f)
    }

    @Test
    fun `computeTopWatchedShows ranks by episode count and recently watched deduplicates shows`() {
        val history =
            listOf(
                historyItem(1, 100, "Severance", 2, 1, "2026-12-10T10:00:00Z"),
                historyItem(2, 100, "Severance", 2, 2, "2026-12-12T10:00:00Z"),
                historyItem(3, 200, "Silo", 1, 5, "2026-12-13T10:00:00Z"),
            )

        val topShows = StatsAnalytics.computeTopWatchedShows(history)
        assertEquals(2, topShows.size)
        assertEquals("Severance", topShows[0].title)
        assertEquals(2, topShows[0].episodeCount)
        assertEquals(1.0f, topShows[0].shareFraction, 0.001f)
        assertEquals("Silo", topShows[1].title)
        assertEquals(0.5f, topShows[1].shareFraction, 0.001f)

        val recent = StatsAnalytics.computeRecentlyWatchedShows(history)
        assertEquals(2, recent.size)
        assertEquals("Silo", recent[0].title)
        assertEquals("S1E5", recent[0].lastEpisodeLabel)
        assertEquals("Severance", recent[1].title)
        assertEquals("S2E2", recent[1].lastEpisodeLabel)
    }

    @Test
    fun `StatsViewModel emits guest state when not authorized`() =
        runTest {
            val traktRepository: TraktRepository = mock()
            whenever(traktRepository.traktAccessToken).thenReturn(MutableStateFlow(null))
            whenever(traktRepository.watchHistory).thenReturn(MutableStateFlow(emptyList()))

            val viewModel = StatsViewModel(traktRepository)
            val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isAuthorized)
            assertFalse(viewModel.uiState.value.isLoading)
            collectJob.cancel()
        }

    @Test
    fun `StatsViewModel loads live Trakt stats and merges local watch history`() =
        runTest {
            val traktRepository: TraktRepository = mock()
            val tokenFlow = MutableStateFlow<TraktAccessToken?>(validToken())
            val historyItems =
                listOf(
                    historyItem(1, 100, "Severance", 2, 1, Instant.now().toString()),
                    historyItem(2, 100, "Severance", 2, 2, Instant.now().toString()),
                )
            whenever(traktRepository.traktAccessToken).thenReturn(tokenFlow)
            whenever(traktRepository.watchHistory).thenReturn(MutableStateFlow(historyItems))
            whenever(traktRepository.getTraktUserStats(eq("valid_stats_token"))).thenReturn(
                Result.success(
                    TraktUserStats(
                        episodesWatched = 500,
                        episodesPlays = 540,
                        episodesMinutes = 25000,
                        showsWatched = 30,
                        ratingsTotal = 20,
                        ratingsDistribution = mapOf(8 to 10, 9 to 10),
                        watchlistShows = 12,
                    ),
                ),
            )

            val viewModel = StatsViewModel(traktRepository)
            val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isAuthorized)
            assertTrue(state.hasLiveTraktStats)
            assertNull(state.errorMessage)
            assertEquals(500, state.episodesWatched)
            assertEquals(30, state.showsWatched)
            assertEquals(416, state.watchDuration.totalHours)
            assertEquals(20, state.ratingsTotal)
            assertEquals(8.5, state.averageRating!!, 0.001)
            assertEquals(1, state.topWatchedShows.size)
            assertEquals("Severance", state.topWatchedShows.first().title)

            collectJob.cancel()
        }

    @Test
    fun `StatsViewModel falls back to local history when Trakt stats call fails and refreshes on retry`() =
        runTest {
            val traktRepository: TraktRepository = mock()
            val tokenFlow = MutableStateFlow<TraktAccessToken?>(validToken())
            val historyItems =
                listOf(
                    historyItem(1, 200, "Silo", 1, 1, Instant.now().toString()),
                )
            whenever(traktRepository.traktAccessToken).thenReturn(tokenFlow)
            whenever(traktRepository.watchHistory).thenReturn(MutableStateFlow(historyItems))
            whenever(traktRepository.getTraktUserStats(eq("valid_stats_token")))
                .thenReturn(Result.failure(Exception("Network offline")))
            whenever(traktRepository.syncWatchHistory(any())).thenReturn(
                Result.success(WatchHistorySyncResult(totalItemCount = 1, itemsFetchedCount = 1)),
            )

            val viewModel = StatsViewModel(traktRepository)
            val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.hasLiveTraktStats)
            assertEquals("Network offline", viewModel.uiState.value.errorMessage)
            assertEquals(1, viewModel.uiState.value.episodesWatched)
            assertEquals(1, viewModel.uiState.value.showsWatched)

            whenever(traktRepository.getTraktUserStats(eq("valid_stats_token")))
                .thenReturn(Result.success(TraktUserStats(episodesWatched = 75, showsWatched = 8)))
            viewModel.refresh()
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.hasLiveTraktStats)
            assertNull(viewModel.uiState.value.errorMessage)
            assertEquals(75, viewModel.uiState.value.episodesWatched)
            verify(traktRepository).syncWatchHistory(eq(false))

            collectJob.cancel()
        }
}
