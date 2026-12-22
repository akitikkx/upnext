/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.ui.schedule

import androidx.work.WorkManager
import app.cash.turbine.test
import com.google.firebase.analytics.FirebaseAnalytics
import com.theupnextapp.CoroutineTestRule
import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleEpisodeIds
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponse
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponseItem
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleShow
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleShowIds
import com.theupnextapp.repository.TraktRepository
import com.theupnextapp.repository.fakes.FakeDashboardRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever

@ExperimentalCoroutinesApi
class ScheduleViewModelTest {

    @get:Rule
    var coroutineTestRule = CoroutineTestRule()

    private lateinit var workManager: WorkManager
    private val firebaseAnalytics: FirebaseAnalytics = Mockito.mock(FirebaseAnalytics::class.java)

    private lateinit var viewModel: ScheduleViewModel
    private lateinit var fakeRepository: FakeDashboardRepository
    private lateinit var traktRepository: TraktRepository

    @Before
    fun setup() {
        workManager = Mockito.mock(WorkManager::class.java)
        fakeRepository = FakeDashboardRepository()
        traktRepository = mock()
        viewModel = ScheduleViewModel(fakeRepository, traktRepository, workManager, firebaseAnalytics)
    }

    @Test
    fun `isLoading is true when only yesterday is loading`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isLoading.collect {}
        }
        fakeRepository.setLoadingYesterday(true)
        fakeRepository.setLoadingToday(false)
        fakeRepository.setLoadingTomorrow(false)

        // Then
        assertTrue(viewModel.isLoading.value)
        collectJob.cancel()
    }

    @Test
    fun `isLoading is true when only today is loading`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isLoading.collect {}
        }
        fakeRepository.setLoadingYesterday(false)
        fakeRepository.setLoadingToday(true)
        fakeRepository.setLoadingTomorrow(false)

        // Then
        assertTrue(viewModel.isLoading.value)
        collectJob.cancel()
    }

    @Test
    fun `isLoading is true when only tomorrow is loading`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isLoading.collect {}
        }
        fakeRepository.setLoadingYesterday(false)
        fakeRepository.setLoadingToday(false)
        fakeRepository.setLoadingTomorrow(true)

        // Then
        assertTrue(viewModel.isLoading.value)
        collectJob.cancel()
    }

    @Test
    fun `isLoading is false when all of the loading states are false`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.isLoading.collect {}
        }
        fakeRepository.setLoadingYesterday(false)
        fakeRepository.setLoadingToday(false)
        fakeRepository.setLoadingTomorrow(false)

        // Then
        assertFalse(viewModel.isLoading.value)
        collectJob.cancel()
    }

    @Test
    fun `yesterdayShowsList returns the correct data`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.yesterdayShowsList.collect {}
        }
        val shows =
            listOf(
                ScheduleShow(
                    id = 1,
                    showId = 1,
                    name = "Show 1",
                    summary = "Summary 1",
                    originalImage = "url",
                    mediumImage = "url",
                    language = "English",
                    officialSite = "url",
                    premiered = "yesterday",
                    runtime = "60",
                    status = "running",
                    type = "scripted",
                    updated = "yesterday",
                    url = "url",
                ),
            )
        fakeRepository.setYesterdayShows(shows)

        // Then
        assertEquals(shows, viewModel.yesterdayShowsList.value)
        collectJob.cancel()
    }

    @Test
    fun `todayShowsList returns the correct data`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.todayShowsList.collect {}
        }
        val shows =
            listOf(
                ScheduleShow(
                    id = 2,
                    showId = 2,
                    name = "Show 2",
                    summary = "Summary 2",
                    originalImage = "url",
                    mediumImage = "url",
                    language = "English",
                    officialSite = "url",
                    premiered = "today",
                    runtime = "60",
                    status = "running",
                    type = "scripted",
                    updated = "today",
                    url = "url",
                ),
            )
        fakeRepository.setTodayShows(shows)

        // Then
        assertEquals(shows, viewModel.todayShowsList.value)
        collectJob.cancel()
    }

    @Test
    fun `tomorrowShowsList returns the correct data`() = runTest {
        // Given
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.tomorrowShowsList.collect {}
        }
        val shows =
            listOf(
                ScheduleShow(
                    id = 3,
                    showId = 3,
                    name = "Show 3",
                    summary = "Summary 3",
                    originalImage = "url",
                    mediumImage = "url",
                    language = "English",
                    officialSite = "url",
                    premiered = "tomorrow",
                    runtime = "60",
                    status = "running",
                    type = "scripted",
                    updated = "tomorrow",
                    url = "url",
                ),
            )
        fakeRepository.setTomorrowShows(shows)

        // Then
        assertEquals(shows, viewModel.tomorrowShowsList.value)
        collectJob.cancel()
    }

    @Test
    fun `exportScheduleToIcs for guest emits success with TV schedule events`() = runTest {
        whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(null)
        fakeRepository.setTodayShows(
            listOf(
                ScheduleShow(
                    id = 10,
                    showId = 100,
                    name = "Severance",
                    summary = "<p>Great show</p>",
                    originalImage = null,
                    mediumImage = null,
                    language = "English",
                    officialSite = null,
                    premiered = "2022-02-18",
                    runtime = "55",
                    status = "Running",
                    type = "Scripted",
                    updated = null,
                    url = null,
                ),
            ),
        )

        viewModel.calendarExportEvent.test {
            viewModel.exportScheduleToIcs()
            val event = awaitItem()
            assertTrue(event is CalendarExportResult.Success)
            val success = event as CalendarExportResult.Success
            assertFalse(success.isPersonalized)
            assertEquals(1, success.eventCount)
            assertTrue(success.icsContent.contains("SUMMARY:Severance"))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exportScheduleToIcs when schedule is empty emits empty result`() = runTest {
        whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(null)
        fakeRepository.setTodayShows(emptyList())
        fakeRepository.setTomorrowShows(emptyList())

        viewModel.calendarExportEvent.test {
            viewModel.exportScheduleToIcs()
            val event = awaitItem()
            assertEquals(CalendarExportResult.Empty, event)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `exportScheduleToIcs for authorized Trakt user emits personalized UTC calendar`() = runTest {
        val nowSeconds = System.currentTimeMillis() / 1000L
        whenever(traktRepository.getTraktAccessTokenSync()).thenReturn(
            TraktAccessToken(
                access_token = "token-123",
                created_at = nowSeconds,
                expires_in = 7200L,
                refresh_token = "refresh-123",
                scope = "public",
                token_type = "bearer",
            ),
        )
        val scheduleResponse =
            NetworkTraktMyScheduleResponse().apply {
                add(
                    NetworkTraktMyScheduleResponseItem(
                        first_aired = "2026-12-16T01:00:00.000Z",
                        episode =
                            NetworkTraktMyScheduleEpisode(
                                season = 1,
                                number = 4,
                                title = "Aldhani",
                                ids = NetworkTraktMyScheduleEpisodeIds(555, null, null, null),
                            ),
                        show =
                            NetworkTraktMyScheduleShow(
                                title = "Andor",
                                year = 2022,
                                ids = NetworkTraktMyScheduleShowIds(88, "andor", null, null, null),
                            ),
                    ),
                )
            }
        whenever(traktRepository.getTraktMySchedule(any(), any(), any()))
            .thenReturn(Result.success(scheduleResponse))

        viewModel.calendarExportEvent.test {
            viewModel.exportScheduleToIcs()
            val event = awaitItem()
            assertTrue(event is CalendarExportResult.Success)
            val success = event as CalendarExportResult.Success
            assertTrue(success.isPersonalized)
            assertEquals(1, success.eventCount)
            assertTrue(success.icsContent.contains("DTSTART:20261216T010000Z"))
            assertTrue(success.icsContent.contains("SUMMARY:Andor — S01E04 · Aldhani"))
            cancelAndIgnoreRemainingEvents()
        }
    }
}
