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

package com.theupnextapp.ui.dashboard

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.core.designsystem.ui.widgets.UpNextEpisodeCard
import com.theupnextapp.core.designsystem.ui.widgets.UpNextLandscapeCard
import com.theupnextapp.domain.Theme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UpNextQuickWatchedDeviceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun upNextLandscapeCard_markWatchedTap_doesNotTriggerCardClick() {
        var cardClicked = false
        var markedWatchedCount = 0

        composeRule.setContent {
            var isWatched by remember { mutableStateOf(false) }
            UpnextTheme(themeState = Theme.DARK, hideSpoilers = true) {
                UpNextLandscapeCard(
                    showTitle = "Severance",
                    episodeInfo = "Season 2 • Episode 1",
                    airDateRibbon = "45% completed",
                    progressPercentage = 45f,
                    isWatched = isWatched,
                    imageUrl = "https://example.com/still.jpg",
                    modifier = Modifier.width(300.dp),
                    onCardClick = { cardClicked = true },
                    onMarkAsWatchedClick = {
                        isWatched = !isWatched
                        markedWatchedCount++
                    },
                )
            }
        }

        composeRule.onNodeWithText("Severance").assertIsDisplayed()
        composeRule
            .onNodeWithTag("mark_watched_card_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertEquals(1, markedWatchedCount)
        assertFalse(cardClicked)
    }

    @Test
    fun upNextEpisodeCard_togglesWatchedStateCleanly() {
        var isWatchedState = false

        composeRule.setContent {
            var watched by remember { mutableStateOf(false) }
            UpnextTheme(themeState = Theme.DARK, reducedMotion = true) {
                UpNextEpisodeCard(
                    showTitle = "Silo",
                    episodeInfo = "Season 1 • Episode 3",
                    airDateRibbon = "In 2 hr",
                    isWatched = watched,
                    imageUrl = "https://example.com/poster.jpg",
                    modifier = Modifier.width(200.dp),
                    onMarkAsWatchedClick = {
                        watched = !watched
                        isWatchedState = watched
                    },
                )
            }
        }

        composeRule
            .onNodeWithTag("mark_watched_card_button")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(isWatchedState)
    }
}
