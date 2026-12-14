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
import androidx.work.WorkManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.theupnextapp.CoroutineTestRule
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.kotlin.any

@ExperimentalCoroutinesApi
class DashboardGuestBannerViewModelTest {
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

    @Before
    fun setup() {
        traktRepository = mock(TraktRepository::class.java)
        dashboardRepository = mock(DashboardRepository::class.java)
        watchProgressRepository = mock(WatchProgressRepository::class.java)
        settingsRepository = mock(SettingsRepository::class.java)
        localWorkManager = mock(WorkManager::class.java)
        firebaseAnalytics = mock(FirebaseAnalytics::class.java)

        `when`(traktRepository.traktAccessToken).thenReturn(MutableStateFlow(null))
        `when`(traktRepository.traktMostAnticipatedShows).thenReturn(flowOf(emptyList()))
        `when`(settingsRepository.isTraktBannerDismissed).thenReturn(MutableStateFlow(false))
        runBlocking {
            `when`(traktRepository.getRegionalTrendingShows(any())).thenReturn(Result.success(emptyList()))
            `when`(traktRepository.getTraktPlaybackProgress(any())).thenReturn(Result.success(emptyList()))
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
    fun `onDismissTraktBanner persists dismissed flag to SettingsRepository`() =
        runTest {
            viewModel.onDismissTraktBanner()
            advanceUntilIdle()
            verify(settingsRepository).setTraktBannerDismissed(true)
        }
}
