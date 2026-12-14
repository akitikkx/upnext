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

@file:Suppress("MagicNumber")

package com.theupnextapp.ui.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import com.theupnextapp.core.designsystem.ui.widgets.ListPosterCard
import com.theupnextapp.ui.components.EmptyState
import java.text.NumberFormat
import java.util.Locale

@Composable
internal fun StatsHeroTimeCard(
    watchDuration: WatchDuration,
    modifier: Modifier = Modifier,
) {
    val formattedPrimary =
        when {
            watchDuration.days > 0 ->
                stringResource(
                    R.string.stats_duration_days_hours,
                    watchDuration.days,
                    watchDuration.hours,
                )

            watchDuration.hours > 0 ->
                stringResource(
                    R.string.stats_duration_hours_minutes,
                    watchDuration.hours,
                    watchDuration.minutes,
                )

            else ->
                stringResource(
                    R.string.stats_duration_minutes_only,
                    watchDuration.minutes,
                )
        }

    val formattedHoursCount = NumberFormat.getIntegerInstance().format(watchDuration.totalHours)

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = modifier.fillMaxWidth().testTag("stats_hero_time_card"),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors =
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer,
                                ),
                        ),
                    )
                    .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.stats_total_time_watched),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                }

                Text(
                    text = formattedPrimary,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )

                Text(
                    text = stringResource(R.string.stats_total_hours_subtitle, formattedHoursCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
        }
    }
}

@Composable
internal fun StatsMetricsGrid(
    uiState: StatsUiState,
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val numberFormat = NumberFormat.getIntegerInstance()
    val fourthMetric =
        if (uiState.currentStreakDays > 0) {
            Triple(
                Icons.Default.LocalFireDepartment,
                numberFormat.format(uiState.currentStreakDays),
                stringResource(R.string.stats_metric_streak),
            )
        } else {
            Triple(
                Icons.Default.PlayCircleOutline,
                numberFormat.format(uiState.episodePlays),
                stringResource(R.string.stats_metric_plays),
            )
        }

    val metrics =
        listOf(
            Triple(
                Icons.Default.PlayCircleOutline,
                numberFormat.format(uiState.episodesWatched),
                stringResource(R.string.stats_metric_episodes),
            ),
            Triple(
                Icons.Default.Tv,
                numberFormat.format(uiState.showsWatched),
                stringResource(R.string.stats_metric_shows),
            ),
            Triple(
                Icons.Default.CalendarMonth,
                numberFormat.format(uiState.episodesLast30Days),
                stringResource(R.string.stats_metric_last_30_days),
            ),
            fourthMetric,
        )

    if (isExpanded) {
        Row(
            modifier = modifier.fillMaxWidth().testTag("stats_metrics_grid"),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            metrics.forEach { (icon, value, label) ->
                StatMetricTile(
                    icon = icon,
                    value = value,
                    label = label,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    } else {
        Column(
            modifier = modifier.fillMaxWidth().testTag("stats_metrics_grid"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatMetricTile(
                    icon = metrics[0].first,
                    value = metrics[0].second,
                    label = metrics[0].third,
                    modifier = Modifier.weight(1f),
                )
                StatMetricTile(
                    icon = metrics[1].first,
                    value = metrics[1].second,
                    label = metrics[1].third,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatMetricTile(
                    icon = metrics[2].first,
                    value = metrics[2].second,
                    label = metrics[2].third,
                    modifier = Modifier.weight(1f),
                )
                StatMetricTile(
                    icon = metrics[3].first,
                    value = metrics[3].second,
                    label = metrics[3].third,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatMetricTile(
    icon: ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun MonthlyActivityChartCard(
    monthlyActivity: List<MonthlyWatchActivity>,
    modifier: Modifier = Modifier,
) {
    val isReducedMotion = LocalReducedMotion.current
    val hasAnyActivity = monthlyActivity.any { it.episodeCount > 0 }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth().testTag("stats_monthly_activity_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_section_monthly_activity),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            if (!hasAnyActivity) {
                Text(
                    text = stringResource(R.string.stats_monthly_activity_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().height(152.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    monthlyActivity.forEach { month ->
                        val targetFraction = month.fraction.coerceIn(0f, 1f)
                        val animatedFraction by animateFloatAsState(
                            targetValue = targetFraction,
                            animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 450),
                            label = "MonthlyBar_${month.yearMonthKey}",
                        )
                        val barHeight = (animatedFraction * 96f).coerceAtLeast(if (month.episodeCount > 0) 8f else 3f)

                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                        ) {
                            Text(
                                text = month.episodeCount.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color =
                                    if (month.episodeCount > 0) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    },
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth(0.62f)
                                        .height(barHeight.dp)
                                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                        .background(
                                            if (month.episodeCount > 0) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.surfaceVariant
                                            },
                                        ),
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = month.monthLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RatingsBreakdownCard(
    averageRating: Double?,
    ratingsTotal: Int,
    ratingBuckets: List<RatingBucket>,
    modifier: Modifier = Modifier,
) {
    if (ratingsTotal <= 0 || ratingBuckets.isEmpty()) return

    val isReducedMotion = LocalReducedMotion.current
    val formattedAverage =
        averageRating?.let { String.format(Locale.getDefault(), "%.1f", it) } ?: "–"
    val formattedTotal = NumberFormat.getIntegerInstance().format(ratingsTotal)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth().testTag("stats_ratings_breakdown_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.stats_section_ratings),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text =
                            stringResource(
                                R.string.stats_ratings_average_summary,
                                formattedAverage,
                                formattedTotal,
                            ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().height(104.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                ratingBuckets.forEach { bucket ->
                    val animatedFraction by animateFloatAsState(
                        targetValue = bucket.fraction.coerceIn(0f, 1f),
                        animationSpec = tween(durationMillis = if (isReducedMotion) 0 else 450),
                        label = "RatingBar_${bucket.rating}",
                    )
                    val barHeight = (animatedFraction * 68f).coerceAtLeast(if (bucket.count > 0) 6f else 3f)

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(0.7f)
                                    .height(barHeight.dp)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        if (bucket.count > 0) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        },
                                    ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = bucket.rating.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TopWatchedShowsCard(
    shows: List<TopWatchedShow>,
    onShowClick: (TopWatchedShow) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (shows.isEmpty()) return

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth().testTag("stats_top_shows_card"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.stats_section_top_shows),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))

            shows.forEachIndexed { index, show ->
                TopWatchedShowRow(
                    rank = index + 1,
                    show = show,
                    onClick = { onShowClick(show) },
                )
                if (index < shows.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopWatchedShowRow(
    rank: Int,
    show: TopWatchedShow,
    onClick: () -> Unit,
) {
    val episodeCountText =
        if (show.episodeCount == 1) {
            stringResource(R.string.watch_history_single_episode_count)
        } else {
            stringResource(R.string.watch_history_episodes_count, show.episodeCount)
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "#$rank",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(28.dp),
        )

        if (!show.posterUrl.isNullOrBlank()) {
            AsyncImage(
                model = show.posterUrl,
                contentDescription = show.title,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .size(width = 40.dp, height = 56.dp)
                        .clip(RoundedCornerShape(6.dp)),
            )
        } else {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(width = 40.dp, height = 56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = show.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = episodeCountText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { show.shareFraction.coerceIn(0f, 1f) },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3WindowSizeClassApi::class)
@Composable
internal fun RecentlyWatchedSection(
    shows: List<RecentWatchedShow>,
    onShowClick: (RecentWatchedShow) -> Unit,
    onViewFullHistoryClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (shows.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth().testTag("stats_recently_watched_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.stats_section_recently_watched),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onViewFullHistoryClick) {
                Text(text = stringResource(R.string.stats_view_full_history))
            }
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(
                items = shows,
                key = { it.showTraktId },
            ) { show ->
                ListPosterCard(
                    itemName = "${show.title} · ${show.lastEpisodeLabel}",
                    itemUrl = show.posterUrl,
                    onClick = { onShowClick(show) },
                )
            }
        }
    }
}

@Composable
internal fun StatsOfflineBanner(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = modifier.fillMaxWidth().testTag("stats_offline_banner"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.stats_offline_fallback_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) {
                Text(
                    text = stringResource(R.string.stats_retry_button),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
internal fun StatsGuestState(
    onConnectTraktClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp).testTag("stats_guest_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        EmptyState(
            icon = Icons.Default.BarChart,
            title = stringResource(R.string.stats_guest_title),
            message = stringResource(R.string.stats_guest_message),
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onConnectTraktClick,
            modifier = Modifier.testTag("stats_connect_trakt_button"),
        ) {
            Text(
                text = stringResource(R.string.connect_to_trakt_button),
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
