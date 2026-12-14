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

package com.theupnextapp.ui.dashboard

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.Operation
import androidx.work.WorkManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.theupnextapp.CoroutineTestRule
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.network.models.trakt.NetworkTraktPlaybackResponse
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowInfo
import com.theupnextapp.repository.DashboardRepository
import com.theupnextapp.repository.SettingsRepository
import com.theupnextapp.repository.TraktRepository
import com.theupnextapp.repository.WatchProgressRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq

@ExperimentalCoroutinesApi
class DashboardMarkWatchedUndoViewModelTest {
    @get:Rule
    var instantTaskExecutorRule = InstantTaskExecutorRule()

    @get:Rule
    var coroutineTestRule = CoroutineTestRule()

    private lateinit var traktRepository: TraktRepository
    private lateinit var dashboardRepository: DashboardRepository
    private lateinit var watchProgressRepository: WatchProgressRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var localWorkManager: WorkManager
    private lateinit var firebaseAnalytics: FirebaseAnalytics
    private lateinit var viewModel: DashboardViewModel

    private val token =
        TraktAccessToken(
            access_token = "valid_token",
            created_at = 100L,
            expires_in = 3600L,
            refresh_token = "refresh",
            scope = "public",
            token_type = "bearer",
        )

    private val firstItem =
        NetworkTraktPlaybackResponse(
            progress = 45f,
            action = "pause",
            type = "episode",
            show =
                NetworkTraktWatchedShowInfo(
                    title = "Severance",
                    year = 2022,
                    ids = NetworkTraktWatchedShowIds(trakt = 100, tvdb = 1, imdb = "tt100", tmdb = 1, slug = "severance"),
                ),
            episode =
                NetworkTraktWatchedEpisode(
                    season = 2,
                    number = 1,
                    title = "Hello Ms. Cobel",
                    plays = 0,
                    lastWatchedAt = null,
                ),
        )

    private val secondItem =
        NetworkTraktPlaybackResponse(
            progress = 10f,
            action = "pause",
            type = "episode",
            show =
                NetworkTraktWatchedShowInfo(
                    title = "Silo",
                    year = 2023,
                    ids = NetworkTraktWatchedShowIds(trakt = 200, tvdb = 2, imdb = "tt200", tmdb = 2, slug = "silo"),
                ),
            episode =
                NetworkTraktWatchedEpisode(
                    season = 1,
                    number = 3,
                    title = "Machines",
                    plays = 0,
                    lastWatchedAt = null,
                ),
        )

    @Before
    fun setup() {
        traktRepository = mock(TraktRepository::class.java)
        dashboardRepository = mock(DashboardRepository::class.java)
        watchProgressRepository = mock(WatchProgressRepository::class.java)
        settingsRepository = mock(SettingsRepository::class.java)
        localWorkManager = mock(WorkManager::class.java)
        firebaseAnalytics = mock(FirebaseAnalytics::class.java)

        `when`(traktRepository.traktAccessToken).thenReturn(MutableStateFlow(token))
        `when`(traktRepository.traktMostAnticipatedShows).thenReturn(flowOf(emptyList()))
        `when`(settingsRepository.isTraktBannerDismissed).thenReturn(MutableStateFlow(false))
        `when`(
            localWorkManager.enqueueUniqueWork(
                any<String>(),
                any<ExistingWorkPolicy>(),
                any<OneTimeWorkRequest>(),
            ),
        ).thenReturn(mock(Operation::class.java))
        runBlocking {
            `when`(traktRepository.getRegionalTrendingShows(any())).thenReturn(Result.success(emptyList()))
            `when`(traktRepository.getTraktPlaybackProgress(any())).thenReturn(Result.success(listOf(firstItem, secondItem)))
            `when`(traktRepository.getTraktMySchedule(any(), any(), any())).thenReturn(Result.failure(Exception("skip")))
            `when`(traktRepository.getTraktRecommendations(any())).thenReturn(Result.failure(Exception("skip")))
            `when`(
                traktRepository.getTraktRecentHistory(
                    any(),
                    any(),
                    any(),
                    anyOrNull(),
                    anyOrNull(),
                ),
            ).thenReturn(Result.failure(Exception("skip")))
            `when`(dashboardRepository.getEpisodeImageAndTvmazeId(any(), any(), any())).thenReturn(null to null)
        }
        `when`(dashboardRepository.todayShows).thenReturn(flowOf(emptyList()))
        `when`(dashboardRepository.yesterdayShows).thenReturn(flowOf(emptyList()))
        `when`(dashboardRepository.tomorrowShows).thenReturn(flowOf(emptyList()))
        `when`(dashboardRepository.isLoadingYesterdayShows).thenReturn(MutableStateFlow(false))
        `when`(dashboardRepository.isLoadingTodayShows).thenReturn(MutableStateFlow(false))
        `when`(dashboardRepository.isLoadingTomorrowShows).thenReturn(MutableStateFlow(false))
        `when`(traktRepository.isLoading).thenReturn(MutableStateFlow(false))
        `when`(traktRepository.isLoadingTraktMostAnticipated).thenReturn(MutableStateFlow(false))
        `when`(watchProgressRepository.isSyncing).thenReturn(MutableStateFlow(false))

        viewModel =
            DashboardViewModel(
                traktRepository = traktRepository,
                dashboardRepository = dashboardRepository,
                watchProgressRepository = watchProgressRepository,
                settingsRepository = settingsRepository,
                localWorkManager = localWorkManager,
                firebaseAnalytics = firebaseAnalytics,
            )
    }

    @Test
    fun `onMarkEpisodeWatched removes item optimistically and onUndo restores it at original index`() =
        runTest {
            viewModel.fetchDashboardData(token.access_token!!)
            advanceUntilIdle()

            assertEquals(listOf(firstItem, secondItem), viewModel.upNextShows.value)

            viewModel.onMarkEpisodeWatched(
                showTvMazeId = 55,
                imdbId = "tt100",
                showTraktId = 100,
                season = 2,
                number = 1,
                showTitle = "Severance",
            )
            advanceUntilIdle()

            // Optimistically removed from Up Next and tracked in markedEpisodeKeys
            assertEquals(listOf(secondItem), viewModel.upNextShows.value)
            assertTrue(viewModel.markedEpisodeKeys.value.contains("100-2-1"))

            val undoEvent = viewModel.undoEpisodeEvent.value
            assertNotNull(undoEvent)
            assertEquals("Severance", undoEvent?.showTitle)
            assertEquals(0, undoEvent?.originalUpNextIndex)
            assertEquals(firstItem, undoEvent?.removedUpNextItem)

            verify(watchProgressRepository).markEpisodeWatched(
                showTraktId = eq(100),
                showTvMazeId = eq(55),
                showImdbId = eq("tt100"),
                seasonNumber = eq(2),
                episodeNumber = eq(1),
            )

            // Undo restores item at original index 0 and unmarks in repository
            viewModel.onUndoMarkEpisodeWatched(undoEvent!!)
            advanceUntilIdle()

            assertEquals(listOf(firstItem, secondItem), viewModel.upNextShows.value)
            assertFalse(viewModel.markedEpisodeKeys.value.contains("100-2-1"))
            assertNull(viewModel.undoEpisodeEvent.value)

            verify(watchProgressRepository).markEpisodeUnwatched(
                showTraktId = eq(100),
                seasonNumber = eq(2),
                episodeNumber = eq(1),
            )

            // Calling undo twice does not duplicate the restored item
            viewModel.onUndoMarkEpisodeWatched(undoEvent)
            advanceUntilIdle()
            assertEquals(2, viewModel.upNextShows.value?.size)
        }
}
