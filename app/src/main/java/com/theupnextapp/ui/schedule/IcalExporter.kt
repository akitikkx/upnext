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

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponseItem
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale

data class CalendarEpisodeEvent(
    val uid: String,
    val summary: String,
    val description: String? = null,
    val startInstant: Instant? = null,
    val allDayDate: LocalDate? = null,
    val durationMinutes: Int = IcalExporter.DEFAULT_DURATION_MINUTES,
    val url: String? = null,
)

object IcalExporter {
    const val DEFAULT_DURATION_MINUTES = 60
    const val EXPORT_FILE_NAME = "upnext_schedule.ics"
    private const val CALENDAR_CACHE_DIR = "calendar"
    private const val PRODID = "-//Upnext//TV Series Manager//EN"
    private const val DEFAULT_CALENDAR_NAME = "Upnext TV Schedule"
    private const val CRLF = "\r\n"
    private const val MAX_LINE_OCTETS = 75
    private const val CONTINUATION_PREFIX_OCTETS = 1

    private val utcDateTimeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.US)
            .withZone(ZoneOffset.UTC)

    private val basicDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyyMMdd", Locale.US)

    private val htmlTagRegex = Regex("<[^>]*>")
    private val whitespaceRegex = Regex("\\s+")

    fun fromScheduleShows(
        todayShows: List<ScheduleShow>,
        tomorrowShows: List<ScheduleShow>,
        todayDate: LocalDate = LocalDate.now(),
    ): List<CalendarEpisodeEvent> {
        val tomorrowDate = todayDate.plusDays(1)
        val todayEvents = todayShows.mapNotNull { show -> show.toCalendarEvent(todayDate) }
        val tomorrowEvents = tomorrowShows.mapNotNull { show -> show.toCalendarEvent(tomorrowDate) }
        return (todayEvents + tomorrowEvents).distinctBy { it.uid }
    }

    fun fromTraktMySchedule(
        items: List<NetworkTraktMyScheduleResponseItem>,
    ): List<CalendarEpisodeEvent> {
        return items.mapNotNull { item ->
            val showTitle = item.show?.title?.trim().takeIf { !it.isNullOrEmpty() } ?: return@mapNotNull null
            val firstAired = item.first_aired?.trim().takeIf { !it.isNullOrEmpty() } ?: return@mapNotNull null
            val startInstant = parseIsoInstant(firstAired) ?: return@mapNotNull null
            val season = item.episode?.season
            val number = item.episode?.number
            val episodeTitle = item.episode?.title?.trim().takeIf { !it.isNullOrEmpty() }
            val episodeCode =
                if (season != null && number != null) {
                    String.format(Locale.US, "S%02dE%02d", season, number)
                } else {
                    null
                }

            val summary =
                buildString {
                    append(showTitle)
                    if (episodeCode != null) {
                        append(" — ")
                        append(episodeCode)
                    }
                    if (episodeTitle != null) {
                        append(if (episodeCode != null) " · " else " — ")
                        append(episodeTitle)
                    }
                }

            val traktEpisodeId = item.episode?.ids?.trakt
            val traktShowId = item.show?.ids?.trakt
            val uid =
                when {
                    traktEpisodeId != null -> "trakt-ep-$traktEpisodeId@theupnextapp.com"
                    traktShowId != null && episodeCode != null ->
                        "trakt-$traktShowId-$episodeCode@theupnextapp.com"
                    else -> "trakt-${showTitle.hashCode()}-${startInstant.epochSecond}@theupnextapp.com"
                }

            CalendarEpisodeEvent(
                uid = uid,
                summary = summary,
                description = episodeTitle ?: showTitle,
                startInstant = startInstant,
                durationMinutes = DEFAULT_DURATION_MINUTES,
            )
        }.distinctBy { it.uid }
    }

    fun generateIcs(
        events: List<CalendarEpisodeEvent>,
        calendarName: String = DEFAULT_CALENDAR_NAME,
        now: Instant = Instant.now(),
    ): String {
        val dtStamp = utcDateTimeFormatter.format(now)
        val lines = mutableListOf<String>()
        lines.add("BEGIN:VCALENDAR")
        lines.add("VERSION:2.0")
        lines.add("PRODID:$PRODID")
        lines.add("CALSCALE:GREGORIAN")
        lines.add("METHOD:PUBLISH")
        lines.add("X-WR-CALNAME:${escapeText(calendarName)}")

        events.forEach { event ->
            val startInstant = event.startInstant
            val allDayDate = event.allDayDate
            if (startInstant == null && allDayDate == null) return@forEach

            lines.add("BEGIN:VEVENT")
            lines.add("UID:${escapeText(event.uid)}")
            lines.add("DTSTAMP:$dtStamp")

            if (startInstant != null) {
                val safeMinutes =
                    if (event.durationMinutes > 0) event.durationMinutes else DEFAULT_DURATION_MINUTES
                val endInstant = startInstant.plus(safeMinutes.toLong(), ChronoUnit.MINUTES)
                lines.add("DTSTART:${utcDateTimeFormatter.format(startInstant)}")
                lines.add("DTEND:${utcDateTimeFormatter.format(endInstant)}")
            } else if (allDayDate != null) {
                val nextDay = allDayDate.plusDays(1)
                lines.add("DTSTART;VALUE=DATE:${basicDateFormatter.format(allDayDate)}")
                lines.add("DTEND;VALUE=DATE:${basicDateFormatter.format(nextDay)}")
            }

            lines.add("SUMMARY:${escapeText(event.summary)}")
            event.description?.takeIf { it.isNotBlank() }?.let { desc ->
                lines.add("DESCRIPTION:${escapeText(desc)}")
            }
            event.url?.takeIf { it.isNotBlank() }?.let { eventUrl ->
                lines.add("URL:$eventUrl")
            }
            lines.add("CATEGORIES:TV")
            lines.add("END:VEVENT")
        }

        lines.add("END:VCALENDAR")
        return lines.joinToString(separator = CRLF, postfix = CRLF) { foldLine(it) }
    }

    fun writeIcsToCacheFile(
        context: Context,
        icsContent: String,
        fileName: String = EXPORT_FILE_NAME,
    ): File {
        val exportDir = File(context.cacheDir, CALENDAR_CACHE_DIR)
        if (!exportDir.exists()) {
            exportDir.mkdirs()
        }
        val file = File(exportDir, fileName)
        file.writeText(icsContent, Charsets.UTF_8)
        return file
    }

    fun createShareIntent(
        context: Context,
        icsFile: File,
        chooserTitle: String,
        shareSubject: String,
    ): Intent {
        val uri =
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                icsFile,
            )
        val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/calendar"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                clipData = ClipData.newRawUri(shareSubject, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    internal fun escapeText(value: String): String {
        return value
            .replace("\\", "\\\\")
            .replace("\r\n", "\\n")
            .replace("\n", "\\n")
            .replace("\r", "\\n")
            .replace(";", "\\;")
            .replace(",", "\\,")
    }

    internal fun stripHtml(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned =
            raw.replace(htmlTagRegex, " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace(whitespaceRegex, " ")
                .trim()
        return cleaned.ifEmpty { null }
    }

    internal fun foldLine(line: String): String {
        if (line.toByteArray(Charsets.UTF_8).size <= MAX_LINE_OCTETS) {
            return line
        }
        val result = StringBuilder()
        var currentBytes = 0
        var isFirstSegment = true
        for (ch in line) {
            val charBytes = ch.toString().toByteArray(Charsets.UTF_8).size
            val limit =
                if (isFirstSegment) {
                    MAX_LINE_OCTETS
                } else {
                    MAX_LINE_OCTETS - CONTINUATION_PREFIX_OCTETS
                }
            if (currentBytes + charBytes > limit) {
                result.append(CRLF).append(' ')
                currentBytes = 0
                isFirstSegment = false
            }
            result.append(ch)
            currentBytes += charBytes
        }
        return result.toString()
    }

    private fun ScheduleShow.toCalendarEvent(date: LocalDate): CalendarEpisodeEvent? {
        val title = name?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        val parsedRuntime = runtime?.trim()?.toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_DURATION_MINUTES
        return CalendarEpisodeEvent(
            uid = "tvmaze-ep-$id-${basicDateFormatter.format(date)}@theupnextapp.com",
            summary = title,
            description = stripHtml(summary),
            allDayDate = date,
            durationMinutes = parsedRuntime,
            url = url?.trim().takeIf { !it.isNullOrEmpty() },
        )
    }

    private fun parseIsoInstant(value: String): Instant? {
        return try {
            Instant.parse(value)
        } catch (_: DateTimeParseException) {
            null
        }
    }
}
