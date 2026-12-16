/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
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

package com.theupnextapp.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace
import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.domain.isTraktAccessTokenValid
import com.theupnextapp.repository.DashboardRepository
import com.theupnextapp.repository.TraktRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

sealed interface CalendarExportResult {
    data class Success(
        val icsContent: String,
        val eventCount: Int,
        val isPersonalized: Boolean,
    ) : CalendarExportResult

    data object Empty : CalendarExportResult

    data object Error : CalendarExportResult
}

@HiltViewModel
class ScheduleViewModel
    @Inject
    constructor(
        private val dashboardRepository: DashboardRepository,
        private val traktRepository: TraktRepository,
        private val workManager: WorkManager,
        private val firebaseAnalytics: FirebaseAnalytics,
    ) : ViewModel() {

        val isLoadingYesterdayShows = dashboardRepository.isLoadingYesterdayShows
        val isLoadingTodayShows = dashboardRepository.isLoadingTodayShows
        val isLoadingTomorrowShows = dashboardRepository.isLoadingTomorrowShows

        val yesterdayShowsList: StateFlow<List<ScheduleShow>> = dashboardRepository.yesterdayShows
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList(),
            )

        val todayShowsList: StateFlow<List<ScheduleShow>> = dashboardRepository.todayShows
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList(),
            )

        val tomorrowShowsList: StateFlow<List<ScheduleShow>> = dashboardRepository.tomorrowShows
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = emptyList(),
            )

        val isLoading: StateFlow<Boolean> =
            combine(
                isLoadingYesterdayShows,
                isLoadingTodayShows,
                isLoadingTomorrowShows,
            ) { yesterday, today, tomorrow ->
                yesterday || today || tomorrow
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = true,
            )

        private val _isExportingCalendar = MutableStateFlow(false)
        val isExportingCalendar: StateFlow<Boolean> = _isExportingCalendar.asStateFlow()

        private val _calendarExportEvent = MutableSharedFlow<CalendarExportResult>(extraBufferCapacity = 1)
        val calendarExportEvent: SharedFlow<CalendarExportResult> = _calendarExportEvent.asSharedFlow()

        init {
            firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
                param(FirebaseAnalytics.Param.SCREEN_NAME, "Schedule")
                param(FirebaseAnalytics.Param.SCREEN_CLASS, "ScheduleScreen")
            }

            viewModelScope.launch {
                var trace: Trace? = null
                isLoading.collect { loading ->
                    if (loading) {
                        if (trace == null) {
                            try {
                                trace = FirebasePerformance.getInstance().newTrace("schedule_data_load")
                                trace?.start()
                            } catch (e: Exception) {
                                // Ignored in unit tests
                            }
                        }
                    } else {
                        try {
                            trace?.stop()
                        } catch (e: Exception) {
                            // Ignored
                        }
                        trace = null
                    }
                }
            }
        }

        fun exportScheduleToIcs() {
            if (_isExportingCalendar.value) return
            viewModelScope.launch {
                _isExportingCalendar.value = true
                try {
                    val result =
                        withContext(Dispatchers.IO) {
                            buildCalendarExportResult()
                        }
                    _calendarExportEvent.emit(result)
                    if (result is CalendarExportResult.Success) {
                        firebaseAnalytics.logEvent("schedule_export_ical") {
                            param("event_count", result.eventCount.toLong())
                            param("is_personalized", if (result.isPersonalized) "true" else "false")
                        }
                    }
                } catch (_: Exception) {
                    _calendarExportEvent.emit(CalendarExportResult.Error)
                } finally {
                    _isExportingCalendar.value = false
                }
            }
        }

        private suspend fun buildCalendarExportResult(): CalendarExportResult {
            val token = traktRepository.getTraktAccessTokenSync()
            if (token != null && token.isTraktAccessTokenValid() && !token.access_token.isNullOrBlank()) {
                val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val traktSchedule =
                    traktRepository.getTraktMySchedule(
                        token = token.access_token.orEmpty(),
                        startDate = todayIso,
                        days = TRAKT_SCHEDULE_DAYS,
                    ).getOrNull().orEmpty()
                val personalEvents =
                    IcalExporter.fromTraktMySchedule(
                        traktSchedule.filter { it.episode?.season != 0 },
                    )
                if (personalEvents.isNotEmpty()) {
                    return CalendarExportResult.Success(
                        icsContent = IcalExporter.generateIcs(personalEvents),
                        eventCount = personalEvents.size,
                        isPersonalized = true,
                    )
                }
            }

            val todayShows = dashboardRepository.todayShows.firstOrNull().orEmpty()
            val tomorrowShows = dashboardRepository.tomorrowShows.firstOrNull().orEmpty()
            val tvScheduleEvents =
                IcalExporter.fromScheduleShows(
                    todayShows = todayShows,
                    tomorrowShows = tomorrowShows,
                )

            return if (tvScheduleEvents.isEmpty()) {
                CalendarExportResult.Empty
            } else {
                CalendarExportResult.Success(
                    icsContent = IcalExporter.generateIcs(tvScheduleEvents),
                    eventCount = tvScheduleEvents.size,
                    isPersonalized = false,
                )
            }
        }

        companion object {
            private const val STOP_TIMEOUT_MS = 5_000L
            private const val TRAKT_SCHEDULE_DAYS = 14
        }
    }
