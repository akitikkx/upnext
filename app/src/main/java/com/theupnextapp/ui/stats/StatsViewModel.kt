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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.theupnextapp.domain.TraktUserStats
import com.theupnextapp.domain.WatchHistoryItem
import com.theupnextapp.domain.isTraktAccessTokenValid
import com.theupnextapp.repository.TraktRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class StatsViewModel
@Inject
constructor(
    private val traktRepository: TraktRepository,
) : ViewModel() {
    private val _traktUserStats = MutableStateFlow<TraktUserStats?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _isRefreshing = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)

    private data class LoadingSnapshot(
        val traktStats: TraktUserStats?,
        val isLoading: Boolean,
        val isRefreshing: Boolean,
        val errorMessage: String?,
    )

    private val loadingSnapshot =
        combine(
            _traktUserStats,
            _isLoading,
            _isRefreshing,
            _errorMessage,
        ) { stats, isLoading, isRefreshing, error ->
            LoadingSnapshot(
                traktStats = stats,
                isLoading = isLoading,
                isRefreshing = isRefreshing,
                errorMessage = error,
            )
        }

    val uiState: StateFlow<StatsUiState> =
        combine(
            traktRepository.traktAccessToken,
            traktRepository.watchHistory,
            loadingSnapshot,
        ) { token, history, snapshot ->
            val isAuthorized = token != null && token.isTraktAccessTokenValid()
            if (!isAuthorized) {
                StatsUiState(isAuthorized = false)
            } else {
                buildAuthorizedState(
                    history = history,
                    snapshot = snapshot,
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StatsUiState(isLoading = true),
        )

    init {
        viewModelScope.launch {
            traktRepository.traktAccessToken
                .map { token ->
                    if (token != null && token.isTraktAccessTokenValid()) token.access_token else null
                }
                .distinctUntilChanged()
                .collect { accessToken ->
                    if (!accessToken.isNullOrEmpty()) {
                        fetchStatsInternal(token = accessToken, isPullRefresh = false)
                        val existingHistory = traktRepository.watchHistory.firstOrNull().orEmpty()
                        if (existingHistory.isEmpty()) {
                            traktRepository.syncWatchHistory(forceFull = false)
                        }
                    } else {
                        _traktUserStats.value = null
                        _errorMessage.value = null
                        _isLoading.value = false
                        _isRefreshing.value = false
                    }
                }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            val token =
                traktRepository.traktAccessToken
                    .firstOrNull()
                    ?.takeIf { it.isTraktAccessTokenValid() }
                    ?.access_token
            if (!token.isNullOrEmpty()) {
                fetchStatsInternal(token = token, isPullRefresh = true)
                traktRepository.syncWatchHistory(forceFull = false)
            }
        }
    }

    private suspend fun fetchStatsInternal(
        token: String,
        isPullRefresh: Boolean,
    ) {
        if (isPullRefresh) {
            _isRefreshing.value = true
        } else {
            _isLoading.value = true
        }
        _errorMessage.value = null

        val result = traktRepository.getTraktUserStats(token)
        result
            .onSuccess { stats ->
                _traktUserStats.value = stats
                _errorMessage.value = null
            }
            .onFailure { throwable ->
                _errorMessage.value = throwable.message ?: DEFAULT_ERROR_MESSAGE
            }

        _isLoading.value = false
        _isRefreshing.value = false
    }

    private fun buildAuthorizedState(
        history: List<WatchHistoryItem>,
        snapshot: LoadingSnapshot,
    ): StatsUiState {
        val stats = snapshot.traktStats
        val localShowCount = history.map { it.showTraktId }.distinct().size
        val episodesWatched = stats?.episodesWatched ?: history.size
        val episodePlays = stats?.episodesPlays ?: history.size
        val showsWatched = stats?.showsWatched ?: localShowCount
        val ratingDistribution = stats?.ratingsDistribution.orEmpty()

        return StatsUiState(
            isAuthorized = true,
            isLoading = snapshot.isLoading,
            isRefreshing = snapshot.isRefreshing,
            hasLiveTraktStats = stats != null,
            errorMessage = snapshot.errorMessage,
            watchDuration = StatsAnalytics.formatWatchDuration(stats?.episodesMinutes ?: 0),
            episodesWatched = episodesWatched,
            episodePlays = episodePlays,
            showsWatched = showsWatched,
            episodesLast30Days = StatsAnalytics.computeEpisodesInLastDays(history, LAST_30_DAYS),
            currentStreakDays = StatsAnalytics.computeWatchStreakDays(history),
            watchlistShows = stats?.watchlistShows ?: 0,
            ratingsTotal = stats?.ratingsTotal ?: 0,
            averageRating = StatsAnalytics.computeAverageRating(ratingDistribution),
            ratingBuckets = StatsAnalytics.computeRatingBuckets(ratingDistribution),
            monthlyActivity = StatsAnalytics.computeMonthlyActivity(history),
            topWatchedShows = StatsAnalytics.computeTopWatchedShows(history),
            recentlyWatched = StatsAnalytics.computeRecentlyWatchedShows(history),
        )
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val LAST_30_DAYS = 30
        private const val DEFAULT_ERROR_MESSAGE = "Unable to load Trakt stats"
    }
}
