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

package com.theupnextapp.ui.schedule

import android.app.Application
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.domain.ScheduleShow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class ScheduleScreenTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scheduleContent_whenEmptyAndNotLoading_showsEmptyState() {
        composeTestRule.setContent {
            ScheduleContent(
                yesterdayShowsList = emptyList(),
                todayShowsList = emptyList(),
                tomorrowShowsList = emptyList(),
                isLoading = false,
                onNavigate = {},
            )
        }

        composeTestRule.onNodeWithTag("schedule_empty_state").assertIsDisplayed()
        composeTestRule.onNodeWithText("No TV Schedule").assertIsDisplayed()
    }

    @Test
    fun scheduleContent_whenEmptyAndLoading_hidesEmptyState() {
        composeTestRule.setContent {
            ScheduleContent(
                yesterdayShowsList = emptyList(),
                todayShowsList = emptyList(),
                tomorrowShowsList = emptyList(),
                isLoading = true,
                onNavigate = {},
            )
        }

        composeTestRule.onNodeWithTag("schedule_empty_state").assertDoesNotExist()
    }

    @Test
    fun scheduleContent_whenTodayShowsAvailable_rendersRowAndHidesEmptyState() {
        val sampleShow =
            ScheduleShow(
                id = 1,
                showId = 10,
                originalImage = "",
                mediumImage = "",
                language = "English",
                name = "Severance",
                officialSite = null,
                premiered = "2022-02-18",
                runtime = "55",
                status = "Running",
                summary = "Office thriller",
                type = "Scripted",
                updated = "2026-12-01",
                url = "",
            )

        composeTestRule.setContent {
            ScheduleContent(
                yesterdayShowsList = emptyList(),
                todayShowsList = listOf(sampleShow),
                tomorrowShowsList = emptyList(),
                isLoading = false,
                onNavigate = {},
            )
        }

        composeTestRule.onNodeWithTag("schedule_empty_state").assertDoesNotExist()
        composeTestRule.onNodeWithText("Severance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("schedule_export_ical_button").assertIsDisplayed()
    }

    @Test
    fun scheduleContent_exportButtonClick_invokesCallback() {
        var exportClicked = false
        val sampleShow =
            ScheduleShow(
                id = 2,
                showId = 20,
                originalImage = "",
                mediumImage = "",
                language = "English",
                name = "Silo",
                officialSite = null,
                premiered = "2023-05-05",
                runtime = "50",
                status = "Running",
                summary = "Sci-fi mystery",
                type = "Scripted",
                updated = "2026-12-01",
                url = "",
            )

        composeTestRule.setContent {
            ScheduleContent(
                yesterdayShowsList = emptyList(),
                todayShowsList = listOf(sampleShow),
                tomorrowShowsList = emptyList(),
                isLoading = false,
                onNavigate = {},
                onExportCalendar = { exportClicked = true },
            )
        }

        composeTestRule.onNodeWithTag("schedule_export_ical_button").performClick()
        assertTrue(exportClicked)
    }
}
