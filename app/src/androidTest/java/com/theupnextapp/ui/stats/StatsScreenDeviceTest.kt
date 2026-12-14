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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.domain.Theme
import com.theupnextapp.domain.TraktAuthState
import com.theupnextapp.ui.traktAccount.AccountContent
import com.theupnextapp.ui.traktAccount.WatchlistSortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatsScreenDeviceTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val sampleStatsState =
        StatsUiState(
            isAuthorized = true,
            hasLiveTraktStats = true,
            watchDuration = WatchDuration(days = 15, hours = 8, minutes = 20, totalHours = 368, totalMinutes = 22100),
            episodesWatched = 480,
            episodePlays = 510,
            showsWatched = 32,
            episodesLast30Days = 19,
            currentStreakDays = 6,
            ratingsTotal = 45,
            averageRating = 8.6,
            ratingBuckets =
                (1..10).map { score ->
                    RatingBucket(rating = score, count = score, fraction = score / 10f)
                },
            monthlyActivity =
                listOf(
                    MonthlyWatchActivity("2026-07", "Jul", 8, 0.4f),
                    MonthlyWatchActivity("2026-08", "Aug", 12, 0.6f),
                    MonthlyWatchActivity("2026-09", "Sep", 16, 0.8f),
                    MonthlyWatchActivity("2026-10", "Oct", 20, 1.0f),
                    MonthlyWatchActivity("2026-11", "Nov", 14, 0.7f),
                    MonthlyWatchActivity("2026-12", "Dec", 19, 0.95f),
                ),
            topWatchedShows =
                listOf(
                    TopWatchedShow(100, 10, "tt100", "Severance", null, 19, 1.0f),
                    TopWatchedShow(200, 20, "tt200", "Silo", null, 15, 0.79f),
                ),
            recentlyWatched =
                listOf(
                    RecentWatchedShow(100, 10, "tt100", "Severance", null, "S2E9"),
                ),
        )

    @Test
    fun statsContent_rendersFullAnalyticsAndNavigatesToTopShow() {
        var clickedShow: String? = null

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK, reducedMotion = true) {
                StatsContent(
                    uiState = sampleStatsState,
                    onTopShowClick = { clickedShow = it.title },
                )
            }
        }

        composeRule.onNodeWithTag("stats_hero_time_card").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_metrics_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_monthly_activity_card").assertIsDisplayed()

        composeRule.onNodeWithTag("stats_content_list")
            .performScrollToNode(hasTestTag("stats_top_shows_card"))
        composeRule.onNodeWithText("Severance").assertIsDisplayed().performClick()

        assertEquals("Severance", clickedShow)
    }

    @Test
    fun statsContent_guestMode_displaysConnectAction() {
        var connectTapped = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                StatsContent(
                    uiState = StatsUiState(isAuthorized = false),
                    onConnectTraktClick = { connectTapped = true },
                )
            }
        }

        composeRule.onNodeWithTag("stats_guest_state").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_connect_trakt_button").assertIsDisplayed().performClick()
        assertTrue(connectTapped)
    }

    @OptIn(
        ExperimentalMaterial3Api::class,
        ExperimentalMaterial3WindowSizeClassApi::class,
        ExperimentalFoundationApi::class,
    )
    @Test
    fun accountContent_watchStatsCard_triggersNavigationCallback() {
        var watchStatsClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                AccountContent(
                    traktAuthState = TraktAuthState.LoggedIn,
                    watchlistShowsList = emptyList(),
                    isWatchlistShowsEmpty = true,
                    isLoadingConnection = false,
                    isLoadingWatchlists = false,
                    isDisconnecting = false,
                    watchlistSearchQuery = "",
                    watchlistSortOption = WatchlistSortOption.ADDED,
                    watchlistLazyListState = rememberLazyListState(),
                    onSearchQueryChange = {},
                    onSortOptionChange = {},
                    onRefreshWatchlist = {},
                    onConnectToTraktClick = {},
                    onWatchlistClick = {},
                    onWatchStatsClick = { watchStatsClicked = true },
                    onRemoveItem = {},
                    onLogoutClick = {},
                )
            }
        }

        composeRule.onNodeWithTag("account_watch_stats_card").assertIsDisplayed().performClick()
        assertTrue(watchStatsClicked)
    }
}
