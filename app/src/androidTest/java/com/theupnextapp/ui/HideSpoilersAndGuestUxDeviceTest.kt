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

package com.theupnextapp.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.LocalHideSpoilers
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.domain.ShowSeasonEpisode
import com.theupnextapp.domain.Theme
import com.theupnextapp.ui.episodeDetail.EpisodeOverviewSection
import com.theupnextapp.ui.schedule.ScheduleContent
import com.theupnextapp.ui.settings.SettingsContent
import com.theupnextapp.ui.showSeasonEpisodes.ShowSeasonEpisodes
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
)
@RunWith(AndroidJUnit4::class)
class HideSpoilersAndGuestUxDeviceTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun settings_guestMode_disablesNotificationsAndTogglesHideSpoilers() {
        composeRule.setContent {
            var hideSpoilers by remember { mutableStateOf(false) }
            UpnextTheme(themeState = Theme.DARK, hideSpoilers = hideSpoilers) {
                SettingsContent(
                    theme = Theme.DARK,
                    dataSaver = false,
                    reducedMotion = false,
                    hideSpoilers = hideSpoilers,
                    notificationsEnabled = true,
                    isTraktConnected = false,
                    onNotificationsToggled = {},
                    onThemeSelected = {},
                    onDataSaverToggled = {},
                    onHideSpoilersToggled = { hideSpoilers = it },
                    onReducedMotionToggled = {},
                    onConnectTraktClick = {},
                    onDisconnectTraktConfirm = {},
                )
            }
        }

        composeRule.onNodeWithTag("settings_notifications_switch").assertIsNotEnabled()
        composeRule.onNodeWithTag("settings_hide_spoilers_switch").assertIsEnabled().performClick()
    }

    @Test
    fun schedule_whenEmptyAndNotLoading_showsEmptyStateOnDevice() {
        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK) {
                ScheduleContent(
                    yesterdayShowsList = emptyList(),
                    todayShowsList = emptyList(),
                    tomorrowShowsList = emptyList(),
                    isLoading = false,
                    onNavigate = {},
                )
            }
        }

        composeRule.onNodeWithTag("schedule_empty_state").assertIsDisplayed()
    }

    @Test
    fun seasonEpisodes_hideSpoilers_masksAndRevealsForGuest() {
        val episode =
            ShowSeasonEpisode(
                id = 1,
                number = 1,
                season = 1,
                name = "Cold Harbor",
                isWatched = false,
                originalImageUrl = "https://example.com/still.jpg",
                mediumImageUrl = "",
                summary = "Mark discovers the truth about Gemma.",
                airstamp = "2026-03-21T20:00:00.000Z",
                runtime = 60,
                type = "scripted",
                airdate = "2026-03-21",
                airtime = "20:00",
                imdbID = "tt11280740",
            )

        composeRule.setContent {
            UpnextTheme(themeState = Theme.DARK, hideSpoilers = true) {
                ShowSeasonEpisodes(
                    seasonNumber = 1,
                    list = listOf(episode),
                    isAuthorizedOnTrakt = false,
                )
            }
        }

        composeRule.onNodeWithText("Mark discovers the truth about Gemma.").assertDoesNotExist()
        composeRule.onNodeWithTag("episode_spoiler_reveal_1").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Mark discovers the truth about Gemma.").assertIsDisplayed()
    }

    @Test
    fun episodeDetailOverview_hideSpoilers_revealsOnTap() {
        composeRule.setContent {
            var revealed by remember { mutableStateOf(false) }
            UpnextTheme(themeState = Theme.DARK) {
                CompositionLocalProvider(LocalHideSpoilers provides true) {
                    EpisodeOverviewSection(
                        overview = "Major season finale reveal.",
                        isLoading = false,
                        isSpoilerHidden = !revealed,
                        onRevealSpoiler = { revealed = true },
                    )
                }
            }
        }

        composeRule.onNodeWithText("Major season finale reveal.").assertDoesNotExist()
        composeRule.onNodeWithTag("episode_detail_spoiler_reveal").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Major season finale reveal.").assertIsDisplayed()
    }
}
