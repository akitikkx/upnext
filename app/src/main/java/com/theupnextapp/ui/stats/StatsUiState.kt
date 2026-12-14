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

data class WatchDuration(
    val days: Int = 0,
    val hours: Int = 0,
    val minutes: Int = 0,
    val totalHours: Int = 0,
    val totalMinutes: Int = 0,
)

data class MonthlyWatchActivity(
    val yearMonthKey: String,
    val monthLabel: String,
    val episodeCount: Int,
    val fraction: Float,
)

data class RatingBucket(
    val rating: Int,
    val count: Int,
    val fraction: Float,
)

data class TopWatchedShow(
    val showTraktId: Int,
    val showTvmazeId: Int?,
    val showImdbId: String?,
    val title: String,
    val posterUrl: String?,
    val episodeCount: Int,
    val shareFraction: Float,
)

data class RecentWatchedShow(
    val showTraktId: Int,
    val showTvmazeId: Int?,
    val showImdbId: String?,
    val title: String,
    val posterUrl: String?,
    val lastEpisodeLabel: String,
)

data class StatsUiState(
    val isAuthorized: Boolean = false,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val hasLiveTraktStats: Boolean = false,
    val errorMessage: String? = null,
    val watchDuration: WatchDuration = WatchDuration(),
    val episodesWatched: Int = 0,
    val episodePlays: Int = 0,
    val showsWatched: Int = 0,
    val episodesLast30Days: Int = 0,
    val currentStreakDays: Int = 0,
    val watchlistShows: Int = 0,
    val ratingsTotal: Int = 0,
    val averageRating: Double? = null,
    val ratingBuckets: List<RatingBucket> = emptyList(),
    val monthlyActivity: List<MonthlyWatchActivity> = emptyList(),
    val topWatchedShows: List<TopWatchedShow> = emptyList(),
    val recentlyWatched: List<RecentWatchedShow> = emptyList(),
)
