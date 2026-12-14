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

import com.theupnextapp.domain.WatchHistoryItem
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

object StatsAnalytics {
    private const val MINUTES_PER_HOUR = 60
    private const val HOURS_PER_DAY = 24
    private const val MINUTES_PER_DAY = MINUTES_PER_HOUR * HOURS_PER_DAY
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private const val DEFAULT_MONTHS_WINDOW = 6
    private const val MIN_RATING = 1
    private const val MAX_RATING = 10
    private const val DEFAULT_TOP_SHOWS_LIMIT = 5
    private const val DEFAULT_RECENT_SHOWS_LIMIT = 10

    fun formatWatchDuration(totalMinutes: Int): WatchDuration {
        val safeMinutes = totalMinutes.coerceAtLeast(0)
        val days = safeMinutes / MINUTES_PER_DAY
        val remainingAfterDays = safeMinutes % MINUTES_PER_DAY
        val hours = remainingAfterDays / MINUTES_PER_HOUR
        val minutes = remainingAfterDays % MINUTES_PER_HOUR
        val totalHours = safeMinutes / MINUTES_PER_HOUR
        return WatchDuration(
            days = days,
            hours = hours,
            minutes = minutes,
            totalHours = totalHours,
            totalMinutes = safeMinutes,
        )
    }

    fun computeMonthlyActivity(
        history: List<WatchHistoryItem>,
        monthsCount: Int = DEFAULT_MONTHS_WINDOW,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
    ): List<MonthlyWatchActivity> {
        val currentMonth = YearMonth.from(Instant.ofEpochMilli(nowMillis).atZone(zoneId))
        val targetMonths =
            (monthsCount - 1 downTo 0).map { offset ->
                currentMonth.minusMonths(offset.toLong())
            }

        val countsByMonth =
            history
                .groupingBy { item ->
                    YearMonth.from(Instant.ofEpochMilli(item.watchedAtEpochMillis).atZone(zoneId))
                }
                .eachCount()

        val maxCount = targetMonths.maxOfOrNull { countsByMonth[it] ?: 0 } ?: 0

        return targetMonths.map { ym ->
            val count = countsByMonth[ym] ?: 0
            val fraction = if (maxCount > 0) count.toFloat() / maxCount.toFloat() else 0f
            MonthlyWatchActivity(
                yearMonthKey = ym.toString(),
                monthLabel = ym.month.getDisplayName(TextStyle.SHORT, locale),
                episodeCount = count,
                fraction = fraction,
            )
        }
    }

    fun computeEpisodesInLastDays(
        history: List<WatchHistoryItem>,
        days: Int,
        nowMillis: Long = System.currentTimeMillis(),
    ): Int {
        if (history.isEmpty() || days <= 0) return 0
        val cutoffMillis = nowMillis - (days.toLong() * MILLIS_PER_DAY)
        return history.count { it.watchedAtEpochMillis >= cutoffMillis }
    }

    fun computeWatchStreakDays(
        history: List<WatchHistoryItem>,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Int {
        if (history.isEmpty()) return 0
        val activeDates =
            history
                .map { Instant.ofEpochMilli(it.watchedAtEpochMillis).atZone(zoneId).toLocalDate() }
                .toHashSet()

        val today = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate()
        val startDate: LocalDate =
            when {
                activeDates.contains(today) -> today
                activeDates.contains(today.minusDays(1)) -> today.minusDays(1)
                else -> return 0
            }

        var streak = 0
        var cursor = startDate
        while (activeDates.contains(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun computeAverageRating(distribution: Map<Int, Int>): Double? {
        var totalScore = 0L
        var totalVotes = 0L
        for ((score, count) in distribution) {
            if (score in MIN_RATING..MAX_RATING && count > 0) {
                totalScore += score.toLong() * count.toLong()
                totalVotes += count.toLong()
            }
        }
        return if (totalVotes > 0L) totalScore.toDouble() / totalVotes.toDouble() else null
    }

    fun computeRatingBuckets(distribution: Map<Int, Int>): List<RatingBucket> {
        if (distribution.values.none { it > 0 }) return emptyList()
        val maxCount = (MIN_RATING..MAX_RATING).maxOfOrNull { distribution[it] ?: 0 } ?: 0
        return (MIN_RATING..MAX_RATING).map { score ->
            val count = (distribution[score] ?: 0).coerceAtLeast(0)
            val fraction = if (maxCount > 0) count.toFloat() / maxCount.toFloat() else 0f
            RatingBucket(
                rating = score,
                count = count,
                fraction = fraction,
            )
        }
    }

    fun computeTopWatchedShows(
        history: List<WatchHistoryItem>,
        limit: Int = DEFAULT_TOP_SHOWS_LIMIT,
    ): List<TopWatchedShow> {
        if (history.isEmpty()) return emptyList()

        val grouped =
            history
                .groupBy { it.showTraktId }
                .mapNotNull { (traktId, episodes) ->
                    val latest = episodes.maxByOrNull { it.watchedAtEpochMillis } ?: return@mapNotNull null
                    val posterUrl =
                        episodes.firstNotNullOfOrNull { it.showPosterUrl?.takeIf(String::isNotBlank) }
                            ?: episodes.firstNotNullOfOrNull { it.episodeImageUrl?.takeIf(String::isNotBlank) }
                    val tvmazeId = episodes.firstNotNullOfOrNull { it.showTvmazeId }
                    val imdbId = episodes.firstNotNullOfOrNull { it.showImdbId?.takeIf(String::isNotBlank) }
                    Triple(
                        episodes.size,
                        latest.watchedAtEpochMillis,
                        TopWatchedShow(
                            showTraktId = traktId,
                            showTvmazeId = tvmazeId,
                            showImdbId = imdbId,
                            title = latest.showTitle,
                            posterUrl = posterUrl,
                            episodeCount = episodes.size,
                            shareFraction = 0f,
                        ),
                    )
                }
                .sortedWith(
                    compareByDescending<Triple<Int, Long, TopWatchedShow>> { it.first }
                        .thenByDescending { it.second },
                )
                .take(limit)

        val maxEpisodes = grouped.firstOrNull()?.first ?: 0
        return grouped.map { (count, _, item) ->
            item.copy(
                shareFraction = if (maxEpisodes > 0) count.toFloat() / maxEpisodes.toFloat() else 0f,
            )
        }
    }

    fun computeRecentlyWatchedShows(
        history: List<WatchHistoryItem>,
        limit: Int = DEFAULT_RECENT_SHOWS_LIMIT,
    ): List<RecentWatchedShow> {
        if (history.isEmpty()) return emptyList()

        val seenShowIds = HashSet<Int>()
        val result = ArrayList<RecentWatchedShow>(limit)

        for (item in history.sortedByDescending { it.watchedAtEpochMillis }) {
            if (seenShowIds.add(item.showTraktId)) {
                result.add(
                    RecentWatchedShow(
                        showTraktId = item.showTraktId,
                        showTvmazeId = item.showTvmazeId,
                        showImdbId = item.showImdbId,
                        title = item.showTitle,
                        posterUrl = item.showPosterUrl?.takeIf(String::isNotBlank) ?: item.episodeImageUrl,
                        lastEpisodeLabel = "S${item.seasonNumber}E${item.episodeNumber}",
                    ),
                )
                if (result.size >= limit) break
            }
        }
        return result
    }
}
