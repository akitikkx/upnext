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

import android.appwidget.AppWidgetManager
import android.content.Intent
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.theupnextapp.core.designsystem.ui.theme.UpnextTheme
import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.ui.schedule.IcalExporter
import com.theupnextapp.ui.schedule.ScheduleContent
import com.theupnextapp.widget.UpnextGlanceWidgetReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
)
@RunWith(AndroidJUnit4::class)
class ScheduleExportAndWidgetDeviceTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun scheduleExportButton_isAccessibleAndInvokesCallback() {
        var exported = false
        val sampleShow =
            ScheduleShow(
                id = 101,
                showId = 202,
                originalImage = null,
                mediumImage = null,
                language = "English",
                name = "Severance",
                officialSite = null,
                premiered = "2022-02-18",
                runtime = "55",
                status = "Running",
                summary = "Thriller",
                type = "Scripted",
                updated = null,
                url = null,
            )

        composeTestRule.setContent {
            UpnextTheme {
                ScheduleContent(
                    yesterdayShowsList = emptyList(),
                    todayShowsList = listOf(sampleShow),
                    tomorrowShowsList = emptyList(),
                    isLoading = false,
                    onNavigate = {},
                    onExportCalendar = { exported = true },
                )
            }
        }

        composeTestRule
            .onNodeWithTag("schedule_export_ical_button")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        composeTestRule.waitForIdle()
        assertTrue(exported)
    }

    @Test
    fun icalExporter_writesFileAndCreatesValidFileProviderShareIntent() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val sampleShow =
            ScheduleShow(
                id = 501,
                showId = 601,
                originalImage = null,
                mediumImage = null,
                language = "English",
                name = "Silo",
                officialSite = null,
                premiered = "2023-05-05",
                runtime = "50",
                status = "Running",
                summary = "<p>Mystery inside the silo</p>",
                type = "Scripted",
                updated = null,
                url = null,
            )

        val events =
            IcalExporter.fromScheduleShows(
                todayShows = listOf(sampleShow),
                tomorrowShows = emptyList(),
                todayDate = LocalDate.of(2026, 12, 14),
            )
        val ics = IcalExporter.generateIcs(events)
        val file = IcalExporter.writeIcsToCacheFile(context, ics)

        assertTrue(file.exists())
        assertTrue(file.readText().contains("SUMMARY:Silo"))

        val chooserIntent =
            IcalExporter.createShareIntent(
                context = context,
                icsFile = file,
                chooserTitle = "Export TV Schedule",
                shareSubject = "Upnext TV Schedule (.ics)",
            )
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        @Suppress("DEPRECATION")
        val targetIntent = chooserIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertNotNull(targetIntent)
        assertEquals("text/calendar", targetIntent?.type)
        assertTrue((targetIntent?.flags ?: 0) and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
    }

    @Test
    fun glanceWidgetReceiver_isRegisteredWithAppWidgetManager() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = AppWidgetManager.getInstance(context)
        val expectedClassName = UpnextGlanceWidgetReceiver::class.java.name
        val registered =
            manager.installedProviders.any { info ->
                info.provider.packageName == context.packageName &&
                    info.provider.className == expectedClassName
            }

        assertTrue(
            "Expected $expectedClassName to be registered in AppWidgetManager",
            registered,
        )
    }
}
