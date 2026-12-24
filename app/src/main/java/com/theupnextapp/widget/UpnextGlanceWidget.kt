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

import android.content.Context
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.theupnextapp.MainActivity
import com.theupnextapp.R
import dagger.hilt.android.EntryPointAccessors
import timber.log.Timber

internal data class WidgetStrings(
    val titleUpNext: String,
    val titleYourWatchlist: String,
    val titleTonightOnTv: String,
    val emptyMessage: String,
    val emptyTraktMessage: String,
    val refreshContentDescription: String,
)

class UpnextGlanceWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode =
        SizeMode.Responsive(
            setOf(
                COMPACT_SIZE,
                EXPANDED_SIZE,
            ),
        )

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val state =
            runCatching {
                val entryPoint =
                    EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        UpnextWidgetEntryPoint::class.java,
                    )
                UpnextWidgetDataProvider(
                    dashboardRepository = entryPoint.dashboardRepository(),
                    traktRepository = entryPoint.traktRepository(),
                ).loadWidgetState()
            }.getOrElse { error ->
                Timber.w(error, "Failed to load Upnext widget data")
                UpnextWidgetState(
                    mode = UpnextWidgetMode.TONIGHT_ON_TV,
                    items = emptyList(),
                )
            }

        val strings =
            WidgetStrings(
                titleUpNext = context.getString(R.string.widget_title_up_next),
                titleYourWatchlist = context.getString(R.string.widget_title_your_watchlist),
                titleTonightOnTv = context.getString(R.string.widget_title_tonight_on_tv),
                emptyMessage = context.getString(R.string.widget_empty_message),
                emptyTraktMessage = context.getString(R.string.widget_empty_trakt_message),
                refreshContentDescription = context.getString(R.string.widget_refresh_content_description),
            )

        provideContent {
            GlanceTheme {
                UpnextWidgetContent(
                    state = state,
                    strings = strings,
                )
            }
        }
    }

    companion object {
        private val COMPACT_SIZE = DpSize(180.dp, 110.dp)
        private val EXPANDED_SIZE = DpSize(280.dp, 220.dp)
    }
}

@OptIn(
    ExperimentalAnimationApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
)
@Composable
internal fun UpnextWidgetContent(
    state: UpnextWidgetState,
    strings: WidgetStrings,
) {
    val headerTitle =
        when (state.mode) {
            UpnextWidgetMode.TRAKT_UP_NEXT -> strings.titleUpNext
            UpnextWidgetMode.TRAKT_WATCHLIST -> strings.titleYourWatchlist
            UpnextWidgetMode.TONIGHT_ON_TV -> strings.titleTonightOnTv
        }
    val emptyStateText =
        when (state.mode) {
            UpnextWidgetMode.TRAKT_UP_NEXT,
            UpnextWidgetMode.TRAKT_WATCHLIST,
            -> strings.emptyTraktMessage
            UpnextWidgetMode.TONIGHT_ON_TV -> strings.emptyMessage
        }

    Column(
        modifier =
            GlanceModifier
                .fillMaxSize()
                .background(GlanceTheme.colors.widgetBackground)
                .cornerRadius(16.dp)
                .padding(12.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                    GlanceModifier
                        .defaultWeight()
                        .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_baseline_queue_play_next_24),
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.primary),
                    modifier = GlanceModifier.size(20.dp),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = headerTitle,
                    maxLines = 1,
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
            }
            Box(
                modifier =
                    GlanceModifier
                        .size(32.dp)
                        .cornerRadius(16.dp)
                        .clickable(actionRunCallback<RefreshWidgetActionCallback>()),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_widget_refresh),
                    contentDescription = strings.refreshContentDescription,
                    colorFilter = ColorFilter.tint(GlanceTheme.colors.onSurfaceVariant),
                    modifier = GlanceModifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        if (state.items.isEmpty()) {
            Box(
                modifier =
                    GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emptyStateText,
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 13.sp,
                        ),
                )
            }
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(
                    items = state.items,
                    itemId = { item -> item.id.hashCode().toLong() },
                ) { item ->
                    Box(modifier = GlanceModifier.fillMaxWidth().padding(bottom = 6.dp)) {
                        WidgetEpisodeRow(item = item)
                    }
                }
            }
        }
    }
}

@OptIn(
    ExperimentalAnimationApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
)
@Composable
private fun WidgetEpisodeRow(item: WidgetEpisodeItem) {
    Column(
        modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(GlanceTheme.colors.secondaryContainer)
                .cornerRadius(10.dp)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(
            text = item.showTitle,
            maxLines = 1,
            style =
                TextStyle(
                    color = GlanceTheme.colors.onSecondaryContainer,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
        )
        if (item.subtitle.isNotBlank()) {
            Text(
                text = item.subtitle,
                maxLines = 1,
                style =
                    TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
            )
        }
    }
}

class RefreshWidgetActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        runCatching {
            UpnextGlanceWidget().update(context, glanceId)
        }.onFailure { error ->
            Timber.w(error, "Failed to refresh Upnext widget")
        }
    }
}
