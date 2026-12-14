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

package com.theupnextapp.ui.stats

import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theupnextapp.common.utils.TraktConstants
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.domain.Theme
import com.theupnextapp.navigation.Destinations

private val EXPANDED_BREAKPOINT = 600.dp
private val MAX_CONTENT_WIDTH = 840.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: StatsViewModel = hiltViewModel(),
    onNavigate: (Destinations) -> Unit = {},
    @Suppress("UnusedParameter") onBack: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    StatsContent(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onConnectTraktClick = {
            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.launchUrl(context, Uri.parse(TraktConstants.TRAKT_AUTH_URL))
        },
        onTopShowClick = { show ->
            onNavigate(
                Destinations.ShowDetail(
                    source = "watch_stats",
                    showId = show.showTvmazeId?.toString(),
                    showTitle = show.title,
                    showImageUrl = show.posterUrl,
                    showBackgroundUrl = show.posterUrl,
                    imdbID = show.showImdbId,
                    isAuthorizedOnTrakt = true,
                    showTraktId = show.showTraktId,
                ),
            )
        },
        onRecentShowClick = { show ->
            onNavigate(
                Destinations.ShowDetail(
                    source = "watch_stats_recent",
                    showId = show.showTvmazeId?.toString(),
                    showTitle = show.title,
                    showImageUrl = show.posterUrl,
                    showBackgroundUrl = show.posterUrl,
                    imdbID = show.showImdbId,
                    isAuthorizedOnTrakt = true,
                    showTraktId = show.showTraktId,
                ),
            )
        },
        onViewFullHistoryClick = {
            onNavigate(Destinations.WatchHistory)
        },
        contentPadding = contentPadding,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsContent(
    uiState: StatsUiState,
    onRefresh: () -> Unit = {},
    onConnectTraktClick: () -> Unit = {},
    onTopShowClick: (TopWatchedShow) -> Unit = {},
    onRecentShowClick: (RecentWatchedShow) -> Unit = {},
    onViewFullHistoryClick: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues(0.dp),
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier.fillMaxSize()) {
        if (!uiState.isAuthorized && !uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize().padding(contentPadding),
                contentAlignment = Alignment.Center,
            ) {
                StatsGuestState(
                    onConnectTraktClick = onConnectTraktClick,
                    modifier = Modifier.widthIn(max = 520.dp),
                )
            }
        } else if (uiState.isLoading && !uiState.hasLiveTraktStats && uiState.recentlyWatched.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(contentPadding).testTag("stats_loading_indicator"),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.fillMaxSize(),
            ) {
                BoxWithConstraints(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    val isExpanded = maxWidth >= EXPANDED_BREAKPOINT
                    LazyColumn(
                        modifier =
                            Modifier
                                .widthIn(max = MAX_CONTENT_WIDTH)
                                .fillMaxWidth()
                                .testTag("stats_content_list"),
                        contentPadding =
                            PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = contentPadding.calculateTopPadding() + 12.dp,
                                bottom = contentPadding.calculateBottomPadding() + 24.dp,
                            ),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (uiState.errorMessage != null) {
                            item(key = "offline_banner") {
                                StatsOfflineBanner(onRetry = onRefresh)
                            }
                        }

                        item(key = "hero_watch_time") {
                            StatsHeroTimeCard(watchDuration = uiState.watchDuration)
                        }

                        item(key = "metrics_grid") {
                            StatsMetricsGrid(
                                uiState = uiState,
                                isExpanded = isExpanded,
                            )
                        }

                        item(key = "monthly_activity") {
                            MonthlyActivityChartCard(monthlyActivity = uiState.monthlyActivity)
                        }

                        if (uiState.ratingsTotal > 0 && uiState.ratingBuckets.isNotEmpty()) {
                            item(key = "ratings_breakdown") {
                                RatingsBreakdownCard(
                                    averageRating = uiState.averageRating,
                                    ratingsTotal = uiState.ratingsTotal,
                                    ratingBuckets = uiState.ratingBuckets,
                                )
                            }
                        }

                        if (uiState.topWatchedShows.isNotEmpty()) {
                            item(key = "top_shows") {
                                TopWatchedShowsCard(
                                    shows = uiState.topWatchedShows,
                                    onShowClick = onTopShowClick,
                                )
                            }
                        }

                        if (uiState.recentlyWatched.isNotEmpty()) {
                            item(key = "recently_watched") {
                                RecentlyWatchedSection(
                                    shows = uiState.recentlyWatched,
                                    onShowClick = onRecentShowClick,
                                    onViewFullHistoryClick = onViewFullHistoryClick,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Suppress("MagicNumber")
@Preview(showBackground = true)
@Composable
private fun StatsContentPreview() {
    UpnextTheme(themeState = Theme.DARK) {
        StatsContent(
            uiState =
                StatsUiState(
                    isAuthorized = true,
                    hasLiveTraktStats = true,
                    watchDuration = WatchDuration(days = 42, hours = 14, minutes = 30, totalHours = 1022, totalMinutes = 61350),
                    episodesWatched = 1420,
                    episodePlays = 1580,
                    showsWatched = 64,
                    episodesLast30Days = 28,
                    currentStreakDays = 5,
                    ratingsTotal = 48,
                    averageRating = 8.4,
                    ratingBuckets =
                        (1..10).map { score ->
                            RatingBucket(
                                rating = score,
                                count = if (score >= 7) score * 2 else 1,
                                fraction = if (score >= 7) score / 10f else 0.1f,
                            )
                        },
                    monthlyActivity =
                        listOf(
                            MonthlyWatchActivity("2026-07", "Jul", 14, 0.5f),
                            MonthlyWatchActivity("2026-08", "Aug", 22, 0.78f),
                            MonthlyWatchActivity("2026-09", "Sep", 18, 0.64f),
                            MonthlyWatchActivity("2026-10", "Oct", 28, 1.0f),
                            MonthlyWatchActivity("2026-11", "Nov", 20, 0.71f),
                            MonthlyWatchActivity("2026-12", "Dec", 16, 0.57f),
                        ),
                    topWatchedShows =
                        listOf(
                            TopWatchedShow(1, 1, "tt1", "Severance", null, 19, 1.0f),
                            TopWatchedShow(2, 2, "tt2", "Silo", null, 15, 0.79f),
                        ),
                    recentlyWatched =
                        listOf(
                            RecentWatchedShow(1, 1, "tt1", "Severance", null, "S2E9"),
                        ),
                ),
        )
    }
}
