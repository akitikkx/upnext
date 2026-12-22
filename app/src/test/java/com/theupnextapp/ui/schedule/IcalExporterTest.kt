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

import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleEpisodeIds
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponseItem
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleShow
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleShowIds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class IcalExporterTest {
    @Test
    fun generateIcs_withTraktScheduleItems_producesRfc5545UtcEventsWithCrlf() {
        val traktItems =
            listOf(
                NetworkTraktMyScheduleResponseItem(
                    first_aired = "2026-12-15T02:00:00.000Z",
                    episode =
                        NetworkTraktMyScheduleEpisode(
                            season = 2,
                            number = 1,
                            title = "Hello, Ms. Cobel",
                            ids = NetworkTraktMyScheduleEpisodeIds(trakt = 9001, tvdb = null, imdb = null, tmdb = null),
                        ),
                    show =
                        NetworkTraktMyScheduleShow(
                            title = "Severance",
                            year = 2022,
                            ids = NetworkTraktMyScheduleShowIds(trakt = 101, slug = "severance", tvdb = null, imdb = "tt11280740", tmdb = null),
                        ),
                ),
            )

        val events = IcalExporter.fromTraktMySchedule(traktItems)
        val ics =
            IcalExporter.generateIcs(
                events = events,
                now = Instant.parse("2026-12-14T12:00:00Z"),
            )

        assertEquals(1, events.size)
        assertTrue(ics.contains("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.contains("VERSION:2.0\r\n"))
        assertTrue(ics.contains("DTSTAMP:20261214T120000Z\r\n"))
        assertTrue(ics.contains("UID:trakt-ep-9001@theupnextapp.com\r\n"))
        assertTrue(ics.contains("DTSTART:20261215T020000Z\r\n"))
        assertTrue(ics.contains("DTEND:20261215T030000Z\r\n"))
        assertTrue(ics.contains("SUMMARY:Severance — S02E01 · Hello\\, Ms. Cobel\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
    }

    @Test
    fun generateIcs_withScheduleShows_emitsAllDayEventsAndStripsHtml() {
        val todayShow =
            ScheduleShow(
                id = 42,
                showId = 10,
                originalImage = null,
                mediumImage = null,
                language = "English",
                name = "Silo",
                officialSite = null,
                premiered = "2023-05-05",
                runtime = "50",
                status = "Running",
                summary = "<p>Life inside a <b>massive</b> silo; secrets &amp; lies.</p>",
                type = "Scripted",
                updated = null,
                url = "https://www.tvmaze.com/episodes/42",
            )
        val tomorrowShow =
            ScheduleShow(
                id = 43,
                showId = 11,
                originalImage = null,
                mediumImage = null,
                language = "English",
                name = "Slow Horses",
                officialSite = null,
                premiered = "2022-04-01",
                runtime = "45",
                status = "Running",
                summary = null,
                type = "Scripted",
                updated = null,
                url = null,
            )

        val events =
            IcalExporter.fromScheduleShows(
                todayShows = listOf(todayShow),
                tomorrowShows = listOf(tomorrowShow),
                todayDate = LocalDate.of(2026, 12, 14),
            )
        val ics =
            IcalExporter.generateIcs(
                events = events,
                now = Instant.parse("2026-12-14T12:00:00Z"),
            )

        assertEquals(2, events.size)
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261214\r\n"))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20261215\r\n"))
        assertTrue(ics.contains("DTSTART;VALUE=DATE:20261215\r\n"))
        assertTrue(ics.contains("DTEND;VALUE=DATE:20261216\r\n"))
        assertTrue(ics.contains("SUMMARY:Silo\r\n"))
        assertTrue(ics.contains("DESCRIPTION:Life inside a massive silo\\; secrets & lies.\r\n"))
        assertTrue(ics.contains("URL:https://www.tvmaze.com/episodes/42\r\n"))
        assertFalse(ics.contains("<p>"))
        assertFalse(ics.contains("<b>"))
    }

    @Test
    fun escapeText_escapesSpecialRfc5545Characters() {
        val escaped = IcalExporter.escapeText("A, B; C\\D\nLine2")
        assertEquals("A\\, B\\; C\\\\D\\nLine2", escaped)
    }

    @Test
    fun foldLine_foldsLinesLongerThan75Octets() {
        val longLine = "DESCRIPTION:" + "a".repeat(120)
        val folded = IcalExporter.foldLine(longLine)
        val segments = folded.split("\r\n")

        assertTrue(segments.size >= 2)
        assertTrue(segments.first().toByteArray(Charsets.UTF_8).size <= 75)
        segments.drop(1).forEach { segment ->
            assertTrue(segment.startsWith(" "))
            assertTrue(segment.toByteArray(Charsets.UTF_8).size <= 75)
        }
    }

    @Test
    fun generateIcs_withEmptyEvents_producesValidEmptyCalendar() {
        val ics = IcalExporter.generateIcs(emptyList(), now = Instant.parse("2026-12-14T12:00:00Z"))
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n"))
        assertTrue(ics.endsWith("END:VCALENDAR\r\n"))
        assertFalse(ics.contains("BEGIN:VEVENT"))
    }
}
