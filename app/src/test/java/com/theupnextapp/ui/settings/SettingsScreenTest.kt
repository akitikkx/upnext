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

package com.theupnextapp.ui.settings

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.domain.Theme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class SettingsScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun settingsContent_guestUser_disablesNotificationsAndAllowsHideSpoilers() {
        var hideSpoilersToggledTo: Boolean? = null

        composeTestRule.setContent {
            SettingsContent(
                theme = Theme.SYSTEM,
                dataSaver = false,
                reducedMotion = false,
                hideSpoilers = false,
                notificationsEnabled = true,
                isTraktConnected = false,
                onNotificationsToggled = {},
                onThemeSelected = {},
                onDataSaverToggled = {},
                onHideSpoilersToggled = { hideSpoilersToggledTo = it },
                onReducedMotionToggled = {},
                onConnectTraktClick = {},
                onDisconnectTraktConfirm = {},
            )
        }

        composeTestRule
            .onNodeWithText("Connect a Trakt account to receive episode airing alerts")
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("settings_notifications_switch")
            .assertIsNotEnabled()
            .assertIsOff()

        composeTestRule
            .onNodeWithTag("settings_hide_spoilers_switch")
            .assertIsEnabled()
            .performClick()
        assertEquals(true, hideSpoilersToggledTo)
    }

    @Test
    fun settingsContent_traktUser_enablesNotificationsSwitch() {
        var notificationsToggledTo: Boolean? = null

        composeTestRule.setContent {
            SettingsContent(
                theme = Theme.DARK,
                dataSaver = false,
                reducedMotion = false,
                hideSpoilers = true,
                notificationsEnabled = false,
                isTraktConnected = true,
                onNotificationsToggled = { notificationsToggledTo = it },
                onThemeSelected = {},
                onDataSaverToggled = {},
                onHideSpoilersToggled = {},
                onReducedMotionToggled = {},
                onConnectTraktClick = {},
                onDisconnectTraktConfirm = {},
            )
        }

        composeTestRule
            .onNodeWithTag("settings_notifications_switch")
            .assertIsEnabled()
            .performClick()
        assertEquals(true, notificationsToggledTo)
    }
}
