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

package com.theupnextapp.widget

import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.domain.TraktUserListItem
import com.theupnextapp.domain.isTraktAccessTokenValid
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponseItem
import com.theupnextapp.network.models.trakt.NetworkTraktPlaybackResponse
import com.theupnextapp.repository.DashboardRepository
import com.theupnextapp.repository.TraktRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

@EntryPoint
@InstallIn(SingletonComponent::class)
interface UpnextWidgetEntryPoint {
    fun dashboardRepository(): DashboardRepository

    fun traktRepository(): TraktRepository
}

enum class UpnextWidgetMode {
    TRAKT_UP_NEXT,
    TRAKT_WATCHLIST,
    TONIGHT_ON_TV,
}

data class WidgetEpisodeItem(
    val id: String,
    val showTitle: String,
    val subtitle: String,
)

data class UpnextWidgetState(
    val mode: UpnextWidgetMode,
    val items: List<WidgetEpisodeItem>,
)

class UpnextWidgetDataProvider(
    private val dashboardRepository: DashboardRepository,
    private val traktRepository: TraktRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
) {
    suspend fun loadWidgetState(maxItems: Int = MAX_WIDGET_ITEMS): UpnextWidgetState {
        return withContext(Dispatchers.IO) {
            val token = runCatching { traktRepository.getTraktAccessTokenSync() }.getOrNull()
            if (token != null && token.isTraktAccessTokenValid() && !token.access_token.isNullOrBlank()) {
                val accessToken = token.access_token.orEmpty()
                val traktItems = loadTraktItems(accessToken, maxItems)
                if (traktItems.isNotEmpty()) {
                    return@withContext UpnextWidgetState(
                        mode = UpnextWidgetMode.TRAKT_UP_NEXT,
                        items = traktItems,
                    )
                }

                val watchlistShows =
                    runCatching { traktRepository.traktWatchlistShows.firstOrNull().orEmpty() }
                        .getOrDefault(emptyList())
                val watchlistItems =
                    watchlistShows
                        .mapNotNull { it.toWidgetItem() }
                        .distinctBy { it.id }
                        .take(maxItems)
                if (watchlistItems.isNotEmpty()) {
                    return@withContext UpnextWidgetState(
                        mode = UpnextWidgetMode.TRAKT_WATCHLIST,
                        items = watchlistItems,
                    )
                }

                return@withContext UpnextWidgetState(
                    mode = UpnextWidgetMode.TRAKT_UP_NEXT,
                    items = emptyList(),
                )
            }

            val todayShows = runCatching { dashboardRepository.todayShows.firstOrNull().orEmpty() }.getOrDefault(emptyList())
            val tonightItems =
                todayShows
                    .mapNotNull { it.toWidgetItem() }
                    .distinctBy { it.id }
                    .take(maxItems)

            UpnextWidgetState(
                mode = UpnextWidgetMode.TONIGHT_ON_TV,
                items = tonightItems,
            )
        }
    }

    private suspend fun loadTraktItems(
        accessToken: String,
        maxItems: Int,
    ): List<WidgetEpisodeItem> {
        val todayIso = todayProvider().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val scheduleItems =
            runCatching {
                traktRepository.getTraktMySchedule(
                    token = accessToken,
                    startDate = todayIso,
                    days = UPCOMING_SCHEDULE_DAYS,
                ).getOrNull().orEmpty()
            }.getOrDefault(emptyList())
                .filter { it.episode?.season != 0 }
                .mapNotNull { it.toWidgetItem() }
                .distinctBy { it.id }
                .take(maxItems)

        if (scheduleItems.isNotEmpty()) {
            return scheduleItems
        }

        return runCatching {
            traktRepository.getTraktPlaybackProgress(accessToken).getOrNull().orEmpty()
        }.getOrDefault(emptyList())
            .mapNotNull { it.toWidgetItem() }
            .distinctBy { it.id }
            .take(maxItems)
    }

    private fun NetworkTraktMyScheduleResponseItem.toWidgetItem(): WidgetEpisodeItem? {
        val title = show?.title?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        val season = episode?.season
        val number = episode?.number
        val episodeCode =
            if (season != null && number != null) {
                String.format(Locale.US, "S%02dE%02d", season, number)
            } else {
                null
            }
        val episodeTitle = episode?.title?.trim().takeIf { !it.isNullOrEmpty() }
        val airDateLabel = formatAirDate(first_aired)

        val subtitleParts =
            listOfNotNull(
                episodeCode,
                episodeTitle ?: airDateLabel,
            )
        val subtitle = subtitleParts.joinToString(separator = " · ")
        val itemId =
            episode?.ids?.trakt?.toString()
                ?: "${show?.ids?.trakt ?: title}-${episodeCode.orEmpty()}"

        return WidgetEpisodeItem(
            id = "trakt-$itemId",
            showTitle = title,
            subtitle = subtitle,
        )
    }

    private fun NetworkTraktPlaybackResponse.toWidgetItem(): WidgetEpisodeItem? {
        val title = show?.title?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        val season = episode?.season
        val number = episode?.number
        val episodeCode =
            if (season != null && number != null) {
                String.format(Locale.US, "S%02dE%02d", season, number)
            } else {
                null
            }
        val episodeTitle = episode?.title?.trim().takeIf { !it.isNullOrEmpty() }
        val progressPercent = progress?.toInt()?.takeIf { it > 0 }?.let { "$it%" }
        val subtitle =
            listOfNotNull(
                episodeCode,
                episodeTitle,
                progressPercent,
            ).joinToString(separator = " · ")
        val itemId = "${show?.ids?.trakt ?: title}-${episodeCode.orEmpty()}"

        return WidgetEpisodeItem(
            id = "playback-$itemId",
            showTitle = title,
            subtitle = subtitle,
        )
    }

    private fun TraktUserListItem.toWidgetItem(): WidgetEpisodeItem? {
        val showTitle = title?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        val subtitle =
            listOfNotNull(
                network?.trim()?.takeIf { it.isNotEmpty() },
                status?.trim()?.takeIf { it.isNotEmpty() },
                year?.trim()?.takeIf { it.isNotEmpty() && it != "0" },
            ).joinToString(separator = " · ")
        val itemId = traktID?.toString() ?: id?.toString() ?: showTitle

        return WidgetEpisodeItem(
            id = "watchlist-$itemId",
            showTitle = showTitle,
            subtitle = subtitle,
        )
    }

    private fun ScheduleShow.toWidgetItem(): WidgetEpisodeItem? {
        val title = name?.trim().takeIf { !it.isNullOrEmpty() } ?: return null
        val subtitle =
            listOfNotNull(
                type?.trim()?.takeIf { it.isNotEmpty() },
                runtime?.trim()?.takeIf { it.isNotEmpty() }?.let { "${it}m" },
            ).joinToString(separator = " · ")

        return WidgetEpisodeItem(
            id = "today-$id",
            showTitle = title,
            subtitle = subtitle,
        )
    }

    private fun formatAirDate(firstAired: String?): String? {
        if (firstAired.isNullOrBlank()) return null
        return try {
            val instant = Instant.parse(firstAired)
            val localDate = instant.atZone(ZoneId.systemDefault()).toLocalDate()
            localDate.format(AIR_DATE_FORMATTER)
        } catch (_: DateTimeParseException) {
            null
        }
    }

    companion object {
        const val MAX_WIDGET_ITEMS = 15
        private const val UPCOMING_SCHEDULE_DAYS = 14
        private val AIR_DATE_FORMATTER: DateTimeFormatter =
            DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
    }
}
