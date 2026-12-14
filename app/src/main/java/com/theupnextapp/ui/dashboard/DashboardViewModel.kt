package com.theupnextapp.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace
import com.theupnextapp.domain.ExtractedTraktInfo
import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.TraktMostAnticipated
import com.theupnextapp.domain.TraktTrendingShows
import com.theupnextapp.domain.WatchedEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktHistoryResponse
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponse
import com.theupnextapp.network.models.trakt.NetworkTraktPlaybackResponse
import com.theupnextapp.network.models.trakt.NetworkTraktRecommendationsResponse
import com.theupnextapp.repository.DashboardRepository
import com.theupnextapp.repository.SettingsRepository
import com.theupnextapp.repository.TraktRepository
import com.theupnextapp.repository.WatchProgressRepository
import com.theupnextapp.work.SyncWatchProgressWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class MarkedEpisodeUndoEvent(
    val showTraktId: Int,
    val showTitle: String?,
    val season: Int,
    val number: Int,
    val removedUpNextItem: NetworkTraktPlaybackResponse? = null,
    val originalUpNextIndex: Int = -1,
    val eventId: Long = System.nanoTime(),
)

@HiltViewModel
class DashboardViewModel
@Inject
constructor(
    private val traktRepository: TraktRepository,
    private val dashboardRepository: DashboardRepository,
    private val watchProgressRepository: WatchProgressRepository,
    private val settingsRepository: SettingsRepository,
    private val localWorkManager: WorkManager,
    private val firebaseAnalytics: FirebaseAnalytics,
) : ViewModel() {
    val isTraktBannerDismissed: StateFlow<Boolean> =
        settingsRepository.isTraktBannerDismissed
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false,
            )

    fun onDismissTraktBanner() {
        viewModelScope.launch {
            settingsRepository.setTraktBannerDismissed(true)
        }
    }

    val traktAccessToken: StateFlow<TraktAccessToken?> =
        traktRepository.traktAccessToken
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    private val _upNextShows = MutableStateFlow<List<NetworkTraktPlaybackResponse>?>(null)
    val upNextShows: StateFlow<List<NetworkTraktPlaybackResponse>?> = _upNextShows.asStateFlow()

    private val _markedEpisodeKeys = MutableStateFlow<Set<String>>(emptySet())
    val markedEpisodeKeys: StateFlow<Set<String>> = _markedEpisodeKeys.asStateFlow()

    private val _undoEpisodeEvent = MutableStateFlow<MarkedEpisodeUndoEvent?>(null)
    val undoEpisodeEvent: StateFlow<MarkedEpisodeUndoEvent?> = _undoEpisodeEvent.asStateFlow()

    private val _upNextImages = MutableStateFlow<Map<String, ExtractedTraktInfo>>(emptyMap())
    val upNextImages: StateFlow<Map<String, ExtractedTraktInfo>> = _upNextImages.asStateFlow()

    private val _isLoadingUpNext = MutableStateFlow(false)
    val isLoadingUpNext: StateFlow<Boolean> = _isLoadingUpNext.asStateFlow()

    private val _airingSoonShows = MutableStateFlow<NetworkTraktMyScheduleResponse?>(null)
    val airingSoonShows: StateFlow<NetworkTraktMyScheduleResponse?> = _airingSoonShows.asStateFlow()

    private val _airingSoonImages = MutableStateFlow<Map<String, ExtractedTraktInfo>>(emptyMap())
    val airingSoonImages: StateFlow<Map<String, ExtractedTraktInfo>> =
        _airingSoonImages.asStateFlow()

    private val _isLoadingAiringSoon = MutableStateFlow(false)
    val isLoadingAiringSoon: StateFlow<Boolean> = _isLoadingAiringSoon.asStateFlow()

    private val _recentHistory =
        MutableStateFlow<List<NetworkTraktHistoryResponse>?>(null)
    val recentHistory: StateFlow<List<NetworkTraktHistoryResponse>?> = _recentHistory.asStateFlow()

    private val _historyImages = MutableStateFlow<Map<String, ExtractedTraktInfo>>(emptyMap())
    val historyImages: StateFlow<Map<String, ExtractedTraktInfo>> = _historyImages.asStateFlow()

    private val _isLoadingHistory = MutableStateFlow(false)
    val isLoadingHistory: StateFlow<Boolean> = _isLoadingHistory.asStateFlow()

    private val _recommendedShows =
        MutableStateFlow<NetworkTraktRecommendationsResponse?>(null)
    val recommendedShows: StateFlow<NetworkTraktRecommendationsResponse?> =
        _recommendedShows.asStateFlow()

    private val _recommendedShowsImages =
        MutableStateFlow<Map<String, ExtractedTraktInfo>>(emptyMap())
    val recommendedShowsImages: StateFlow<Map<String, ExtractedTraktInfo>> =
        _recommendedShowsImages.asStateFlow()

    private val _isLoadingRecommendations = MutableStateFlow(false)
    val isLoadingRecommendations: StateFlow<Boolean> = _isLoadingRecommendations.asStateFlow()

    val todayShows: StateFlow<List<ScheduleShow>?> =
        dashboardRepository.todayShows
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    val mostAnticipatedShows: StateFlow<List<TraktMostAnticipated>?> =
        traktRepository.traktMostAnticipatedShows
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = null,
            )

    val isLoadingTodayShows: StateFlow<Boolean> = dashboardRepository.isLoadingTodayShows
    val isLoadingMostAnticipated: StateFlow<Boolean> = traktRepository.isLoadingTraktMostAnticipated

    private val _regionalTrendingShows = MutableStateFlow<List<TraktTrendingShows>?>(null)
    val regionalTrendingShows: StateFlow<List<TraktTrendingShows>?> =
        _regionalTrendingShows.asStateFlow()

    private val _regionalTrendingShowsImages =
        MutableStateFlow<Map<String, ExtractedTraktInfo>>(emptyMap())
    val regionalTrendingShowsImages: StateFlow<Map<String, ExtractedTraktInfo>> =
        _regionalTrendingShowsImages.asStateFlow()

    private val _isLoadingRegionalTrending = MutableStateFlow(false)
    val isLoadingRegionalTrending: StateFlow<Boolean> = _isLoadingRegionalTrending.asStateFlow()

    val isLoading: StateFlow<Boolean> =
        combine(
            isLoadingUpNext,
            isLoadingAiringSoon,
            isLoadingHistory,
            isLoadingRecommendations,
            isLoadingTodayShows,
            isLoadingMostAnticipated,
            isLoadingRegionalTrending
        ) { flowsArray ->
            flowsArray.any { it }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false,
        )

    init {
        viewModelScope.launch {
            var trace: Trace? = null
            try {
                trace = FirebasePerformance.getInstance().newTrace("dashboard_data_load")
                trace.start()
            } catch (e: Exception) {
                // Ignored in unit tests
            }

            combine(
                isLoading,
                todayShows,
                mostAnticipatedShows,
                _airingSoonShows,
                _recentHistory
            ) { loading, today, anticipated, airing, history ->
                val hasContent = !today.isNullOrEmpty() || !anticipated.isNullOrEmpty() || !airing.isNullOrEmpty() || !history.isNullOrEmpty()
                hasContent || !loading
            }.collect { canStopTrace ->
                if (canStopTrace && trace != null) {
                    try {
                        trace?.stop()
                    } catch (e: Exception) {
                        // Ignored
                    }
                    trace = null
                }
            }
        }

        viewModelScope.launch {
            firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
                param(FirebaseAnalytics.Param.SCREEN_NAME, "Dashboard")
                param(FirebaseAnalytics.Param.SCREEN_CLASS, "DashboardScreen")
            }

            traktRepository.refreshTraktMostAnticipatedShows(forceRefresh = false)
            dashboardRepository.refreshTodayShows(
                countryCode = "US",
                date = null,
            )
            fetchRegionalTrendingShows()
        }

        viewModelScope.launch {
            var wasSyncing = false
            watchProgressRepository.isSyncing.collect { isSyncing ->
                if (wasSyncing && !isSyncing) {
                    traktRepository.traktAccessToken.firstOrNull()?.access_token?.let { token ->
                        fetchRecentHistory(token)
                        fetchUpNextShows(token)
                    }
                }
                wasSyncing = isSyncing
            }
        }
    }

    fun fetchDashboardData(token: String) {
        val bearerToken = token
        if (_airingSoonShows.value == null && !_isLoadingAiringSoon.value) {
            fetchAiringSoonShows(bearerToken)
        }
        if (_recommendedShows.value == null && !_isLoadingRecommendations.value) {
            fetchRecommendations(bearerToken)
        }
        if (_recentHistory.value == null && !_isLoadingHistory.value) {
            fetchRecentHistory(bearerToken)
        }
        if (_upNextShows.value == null && !_isLoadingUpNext.value) {
            fetchUpNextShows(bearerToken)
        }
    }

    private fun fetchUpNextShows(bearerToken: String) {
        viewModelScope.launch {
            _isLoadingUpNext.value = true
            try {
                val response = traktRepository.getTraktPlaybackProgress(bearerToken)
                if (response.isSuccess) {
                    val shows = response.getOrNull()
                    _upNextShows.value = shows
                    shows?.forEach { upNextItem ->
                        val traktId = upNextItem.show?.ids?.trakt
                        val imdbId = upNextItem.show?.ids?.imdb
                        val season = upNextItem.episode?.season
                        val number = upNextItem.episode?.number
                        if (traktId != null && imdbId != null) {
                            launch {
                                try {
                                    val (url, tvmazeId) =
                                        if (season != null && number != null) {
                                            dashboardRepository.getEpisodeImageAndTvmazeId(
                                                imdbId,
                                                season,
                                                number,
                                            )
                                        } else {
                                            dashboardRepository.getShowImageAndTvmazeId(
                                                imdbId,
                                            )
                                        }
                                    val uniqueKey = "$traktId-${season ?: 0}-${number ?: 0}"
                                    _upNextImages.update { current ->
                                        current + (
                                            uniqueKey to
                                                ExtractedTraktInfo(
                                                    imageUrl = url,
                                                    tvmazeId = tvmazeId,
                                                )
                                        )
                                    }
                                } catch (e: Exception) {
                                    // Ignored
                                }
                            }
                        }
                    }
                } else {
                    if (_upNextShows.value == null) {
                        _upNextShows.value = emptyList()
                    }
                }
            } catch (e: Exception) {
                if (_upNextShows.value == null) {
                    _upNextShows.value = emptyList()
                }
            } finally {
                _isLoadingUpNext.value = false
            }
        }
    }

    private fun fetchAiringSoonShows(bearerToken: String) {
        viewModelScope.launch {
            _isLoadingAiringSoon.value = true
            try {
                val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

                val response = traktRepository.getTraktMySchedule(bearerToken, today, 14)
                if (response.isSuccess) {
                    val shows =
                        response.getOrNull()?.let { responseList ->
                            val filtered = responseList.filter { it.episode?.season != 0 }
                            NetworkTraktMyScheduleResponse().apply {
                                addAll(filtered)
                            }
                        }
                    _airingSoonShows.value = shows
                    shows?.forEach { scheduleItem ->
                        val traktId = scheduleItem.show?.ids?.trakt
                        val imdbId = scheduleItem.show?.ids?.imdb
                        val season = scheduleItem.episode?.season
                        val number = scheduleItem.episode?.number
                        if (traktId != null && imdbId != null) {
                            launch {
                                try {
                                    val (url, tvmazeId) =
                                        dashboardRepository.getShowImageAndTvmazeId(
                                            imdbId,
                                        )
                                    val uniqueKey = "$traktId-${season ?: 0}-${number ?: 0}"
                                    _airingSoonImages.update { current ->
                                        current + (
                                            uniqueKey to
                                                ExtractedTraktInfo(
                                                    imageUrl = url,
                                                    tvmazeId = tvmazeId,
                                                )
                                        )
                                    }
                                } catch (e: Exception) {
                                    // Ignored
                                }
                            }
                        }
                    }
                } else {
                    if (_airingSoonShows.value == null) {
                        _airingSoonShows.value = NetworkTraktMyScheduleResponse()
                    }
                }
            } catch (e: Exception) {
                if (_airingSoonShows.value == null) {
                    _airingSoonShows.value = NetworkTraktMyScheduleResponse()
                }
            } finally {
                _isLoadingAiringSoon.value = false
            }
        }
    }

    private fun fetchRecommendations(bearerToken: String) {
        viewModelScope.launch {
            _isLoadingRecommendations.value = true
            try {
                val response = traktRepository.getTraktRecommendations(bearerToken)
                if (response.isSuccess) {
                    val shows = response.getOrNull()
                    _recommendedShows.value = shows

                    shows?.forEach { item ->
                        val traktId = item.ids?.trakt
                        val imdbId = item.ids?.imdb
                        if (traktId != null && imdbId != null) {
                            launch {
                                try {
                                    val (url, tvmazeId) =
                                        dashboardRepository.getShowImageAndTvmazeId(
                                            imdbId,
                                        )
                                    val uniqueKey = traktId.toString()
                                    _recommendedShowsImages.update { current ->
                                        current + (
                                            uniqueKey to
                                                ExtractedTraktInfo(
                                                    imageUrl = url,
                                                    tvmazeId = tvmazeId,
                                                )
                                        )
                                    }
                                } catch (e: Exception) {
                                    // Ignored
                                }
                            }
                        }
                    }
                } else {
                    if (_recommendedShows.value == null) {
                        _recommendedShows.value = NetworkTraktRecommendationsResponse()
                    }
                }
            } catch (e: Exception) {
                if (_recommendedShows.value == null) {
                    _recommendedShows.value = NetworkTraktRecommendationsResponse()
                }
            } finally {
                _isLoadingRecommendations.value = false
            }
        }
    }

    private fun fetchRecentHistory(bearerToken: String) {
        viewModelScope.launch {
            _isLoadingHistory.value = true
            try {
                val response = traktRepository.getTraktRecentHistory(bearerToken)
                if (response.isSuccess) {
                    val items = response.getOrNull()?.items
                    _recentHistory.value = items
                    items?.let { historyList ->
                        val watchedEpisodes =
                            historyList.mapNotNull { item ->
                                val traktId = item.show?.ids?.trakt
                                val season = item.episode?.season
                                val number = item.episode?.number
                                if (traktId != null && season != null && number != null) {
                                    WatchedEpisode(
                                        showTraktId = traktId,
                                        showTvMazeId = null,
                                        showImdbId = item.show?.ids?.imdb,
                                        seasonNumber = season,
                                        episodeNumber = number,
                                        watchedAt = System.currentTimeMillis(),
                                        isSynced = true,
                                    )
                                } else {
                                    null
                                }
                            }
                        if (watchedEpisodes.isNotEmpty()) {
                            watchProgressRepository.saveWatchedEpisodes(watchedEpisodes)
                        }

                        historyList.forEach { item ->
                            val traktId = item.show?.ids?.trakt
                            val imdbId = item.show?.ids?.imdb
                            if (traktId != null && imdbId != null) {
                                launch {
                                    try {
                                        val season = item.episode?.season
                                        val number = item.episode?.number
                                        val (url, tvmazeId) =
                                            if (season != null && number != null) {
                                                dashboardRepository.getEpisodeImageAndTvmazeId(
                                                    imdbId,
                                                    season,
                                                    number,
                                                )
                                            } else {
                                                dashboardRepository.getShowImageAndTvmazeId(
                                                    imdbId,
                                                )
                                            }
                                        val uniqueKey = "$traktId-${season ?: 0}-${number ?: 0}"
                                        _historyImages.update { current ->
                                            current + (
                                                uniqueKey to
                                                    ExtractedTraktInfo(
                                                        imageUrl = url,
                                                        tvmazeId = tvmazeId,
                                                    )
                                            )
                                        }
                                    } catch (e: Exception) {
                                        // Ignored
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (_recentHistory.value == null) {
                        _recentHistory.value = emptyList()
                    }
                }
            } catch (e: Exception) {
                if (_recentHistory.value == null) {
                    _recentHistory.value = emptyList()
                }
            } finally {
                _isLoadingHistory.value = false
            }
        }
    }

    private fun fetchRegionalTrendingShows() {
        viewModelScope.launch {
            _isLoadingRegionalTrending.value = true
            val countryCode = Locale.getDefault().country
            traktRepository.getRegionalTrendingShows(countryCode)
                .onSuccess { response ->
                    _regionalTrendingShows.value = response

                    response.forEach { item ->
                        val traktId = item.traktID
                        val imdbId = item.imdbID
                        if (traktId != null && imdbId != null) {
                            launch {
                                try {
                                    val (url, tvmazeId) =
                                        dashboardRepository.getShowImageAndTvmazeId(
                                            imdbId,
                                        )
                                    val uniqueKey = traktId.toString()
                                    _regionalTrendingShowsImages.update { current ->
                                        current + (
                                            uniqueKey to
                                                ExtractedTraktInfo(
                                                    imageUrl = url,
                                                    tvmazeId = tvmazeId,
                                                )
                                        )
                                    }
                                } catch (e: Exception) {
                                    // Ignored
                                }
                            }
                        }
                    }
                }
                .onFailure {
                    _regionalTrendingShows.value = emptyList()
                }
            _isLoadingRegionalTrending.value = false
        }
    }

    fun onMarkEpisodeWatched(
        showTvMazeId: Int?,
        imdbId: String?,
        showTraktId: Int?,
        season: Int,
        number: Int,
        showTitle: String? = null,
    ) {
        val validTraktId = showTraktId ?: return

        firebaseAnalytics.logEvent(FirebaseAnalytics.Event.SELECT_CONTENT) {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "episode")
            param(FirebaseAnalytics.Param.ITEM_ID, validTraktId.toString())
            param("season", season.toLong())
            param("episode", number.toLong())
        }

        val episodeKey = "$validTraktId-$season-$number"
        val currentUpNext = _upNextShows.value
        val originalIndex =
            currentUpNext?.indexOfFirst {
                it.show?.ids?.trakt == validTraktId &&
                    it.episode?.season == season &&
                    it.episode?.number == number
            } ?: -1
        val removedItem = if (originalIndex >= 0) currentUpNext?.getOrNull(originalIndex) else null

        // Optimistically remove from Up Next if present
        if (originalIndex >= 0 && currentUpNext != null) {
            _upNextShows.value = currentUpNext.filterIndexed { index, _ -> index != originalIndex }
        }
        _markedEpisodeKeys.update { it + episodeKey }
        _undoEpisodeEvent.value =
            MarkedEpisodeUndoEvent(
                showTraktId = validTraktId,
                showTitle = showTitle ?: removedItem?.show?.title,
                season = season,
                number = number,
                removedUpNextItem = removedItem,
                originalUpNextIndex = originalIndex,
            )

        viewModelScope.launch {
            traktRepository.invalidateShowProgress(validTraktId)
            watchProgressRepository.markEpisodeWatched(
                showTraktId = validTraktId,
                showTvMazeId = showTvMazeId,
                showImdbId = imdbId,
                seasonNumber = season,
                episodeNumber = number,
            )
            triggerSyncIfAuthenticated()
        }
    }

    fun onUndoMarkEpisodeWatched(event: MarkedEpisodeUndoEvent) {
        onUndoEventConsumed(event.eventId)
        val episodeKey = "${event.showTraktId}-${event.season}-${event.number}"
        _markedEpisodeKeys.update { it - episodeKey }

        event.removedUpNextItem?.let { restoredItem ->
            _upNextShows.update { currentList ->
                val mutableList = currentList.orEmpty().toMutableList()
                val alreadyPresent =
                    mutableList.any {
                        it.show?.ids?.trakt == event.showTraktId &&
                            it.episode?.season == event.season &&
                            it.episode?.number == event.number
                    }
                if (!alreadyPresent) {
                    val insertIndex =
                        if (event.originalUpNextIndex >= 0) {
                            event.originalUpNextIndex.coerceAtMost(mutableList.size)
                        } else {
                            0
                        }
                    mutableList.add(insertIndex, restoredItem)
                }
                mutableList
            }
        }

        viewModelScope.launch {
            traktRepository.invalidateShowProgress(event.showTraktId)
            watchProgressRepository.markEpisodeUnwatched(
                showTraktId = event.showTraktId,
                seasonNumber = event.season,
                episodeNumber = event.number,
            )
            triggerSyncIfAuthenticated()
        }
    }

    fun onUndoEventConsumed(eventId: Long) {
        _undoEpisodeEvent.update { current ->
            if (current?.eventId == eventId) null else current
        }
    }

    private fun triggerSyncIfAuthenticated() {
        viewModelScope.launch {
            traktRepository.traktAccessToken.firstOrNull()?.access_token?.let { token ->
                val syncWork =
                    OneTimeWorkRequestBuilder<SyncWatchProgressWorker>()
                        .setInputData(
                            Data
                                .Builder()
                                .putString(SyncWatchProgressWorker.ARG_TOKEN, token)
                                .build(),
                        ).build()
                localWorkManager.enqueueUniqueWork(
                    SYNC_WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    syncWork,
                )
            }
        }
    }

    companion object {
        const val SYNC_WORK_NAME = "sync_watch_progress"
    }
}
