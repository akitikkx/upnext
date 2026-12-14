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

import android.app.Application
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class StatsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val populatedState =
        StatsUiState(
            isAuthorized = true,
            hasLiveTraktStats = true,
            watchDuration = WatchDuration(days = 10, hours = 4, minutes = 15, totalHours = 244, totalMinutes = 14655),
            episodesWatched = 320,
            episodePlays = 350,
            showsWatched = 24,
            episodesLast30Days = 14,
            currentStreakDays = 4,
            ratingsTotal = 30,
            averageRating = 8.4,
            ratingBuckets =
                (1..10).map { score ->
                    RatingBucket(rating = score, count = if (score == 8) 20 else 2, fraction = if (score == 8) 1f else 0.1f)
                },
            monthlyActivity =
                listOf(
                    MonthlyWatchActivity("2026-07", "Jul", 5, 0.25f),
                    MonthlyWatchActivity("2026-08", "Aug", 10, 0.5f),
                    MonthlyWatchActivity("2026-09", "Sep", 15, 0.75f),
                    MonthlyWatchActivity("2026-10", "Oct", 20, 1.0f),
                    MonthlyWatchActivity("2026-11", "Nov", 8, 0.4f),
                    MonthlyWatchActivity("2026-12", "Dec", 14, 0.7f),
                ),
            topWatchedShows =
                listOf(
                    TopWatchedShow(100, 10, "tt100", "Severance", null, 19, 1.0f),
                    TopWatchedShow(200, 20, "tt200", "Silo", null, 12, 0.63f),
                ),
            recentlyWatched =
                listOf(
                    RecentWatchedShow(100, 10, "tt100", "Severance", null, "S2E9"),
                ),
        )

    @Test
    fun statsContent_guestUser_displaysConnectTraktPromptAndTriggersCallback() {
        var connectClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                StatsContent(
                    uiState = StatsUiState(isAuthorized = false),
                    onConnectTraktClick = { connectClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("stats_guest_state").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_connect_trakt_button").assertIsDisplayed().performClick()
        assertTrue(connectClicked)
    }

    @Test
    fun statsContent_initialLoading_displaysProgressIndicator() {
        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                StatsContent(
                    uiState = StatsUiState(isAuthorized = true, isLoading = true),
                )
            }
        }

        composeRule.onNodeWithTag("stats_loading_indicator").assertIsDisplayed()
    }

    @Test
    fun statsContent_populated_displaysSectionsAndHandlesClicks() {
        var clickedTopShowTitle: String? = null
        var viewFullHistoryClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                StatsContent(
                    uiState = populatedState,
                    onTopShowClick = { clickedTopShowTitle = it.title },
                    onViewFullHistoryClick = { viewFullHistoryClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("stats_hero_time_card").assertIsDisplayed()
        composeRule.onNodeWithText("10d 4h").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_metrics_grid").assertIsDisplayed()
        composeRule.onNodeWithTag("stats_monthly_activity_card").assertIsDisplayed()

        composeRule.onNodeWithTag("stats_content_list")
            .performScrollToNode(hasTestTag("stats_ratings_breakdown_card"))
        composeRule.onNodeWithTag("stats_ratings_breakdown_card").assertIsDisplayed()

        composeRule.onNodeWithTag("stats_content_list")
            .performScrollToNode(hasTestTag("stats_top_shows_card"))
        composeRule.onNodeWithText("Severance").assertIsDisplayed().performClick()
        assertEquals("Severance", clickedTopShowTitle)

        composeRule.onNodeWithTag("stats_content_list")
            .performScrollToNode(hasTestTag("stats_recently_watched_section"))
        composeRule.onNodeWithText("View full history").performClick()
        assertTrue(viewFullHistoryClicked)
    }

    @Test
    fun statsContent_errorBanner_triggersRetryOnClick() {
        var retryClicked = false

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                StatsContent(
                    uiState = populatedState.copy(errorMessage = "Offline"),
                    onRefresh = { retryClicked = true },
                )
            }
        }

        composeRule.onNodeWithTag("stats_offline_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()
        assertTrue(retryClicked)
    }
}
