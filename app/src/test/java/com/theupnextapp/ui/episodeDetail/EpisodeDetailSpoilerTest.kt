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

package com.theupnextapp.ui.episodeDetail

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class EpisodeDetailSpoilerTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun episodeOverviewSection_whenSpoilerHidden_masksOverviewAndInvokesRevealOnTap() {
        var revealed = false

        composeTestRule.setContent {
            EpisodeOverviewSection(
                overview = "The shocking finale twist happens in the vault.",
                isLoading = false,
                isSpoilerHidden = true,
                onRevealSpoiler = { revealed = true },
            )
        }

        composeTestRule
            .onNodeWithText("The shocking finale twist happens in the vault.")
            .assertDoesNotExist()
        composeTestRule
            .onNodeWithTag("episode_detail_spoiler_reveal")
            .assertIsDisplayed()
            .performClick()

        assertTrue(revealed)
    }

    @Test
    fun episodeOverviewSection_whenSpoilerNotHidden_showsOverviewDirectly() {
        composeTestRule.setContent {
            EpisodeOverviewSection(
                overview = "The shocking finale twist happens in the vault.",
                isLoading = false,
                isSpoilerHidden = false,
            )
        }

        composeTestRule
            .onNodeWithTag("episode_detail_spoiler_reveal")
            .assertDoesNotExist()
        composeTestRule
            .onNodeWithText("The shocking finale twist happens in the vault.")
            .assertIsDisplayed()
    }
}
