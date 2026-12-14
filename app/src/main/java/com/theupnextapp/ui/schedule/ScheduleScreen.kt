/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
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

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.ReferenceDevices
import com.theupnextapp.core.designsystem.ui.components.SectionHeadingText
import com.theupnextapp.core.designsystem.ui.widgets.ListPosterCard
import com.theupnextapp.domain.ScheduleShow
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import com.theupnextapp.ui.components.EmptyState

@OptIn(
    ExperimentalMaterial3WindowSizeClassApi::class,
    ExperimentalMaterial3Api::class,
)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel = hiltViewModel(),
    onNavigate: (Destinations) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val yesterdayShowsList = viewModel.yesterdayShowsList.collectAsStateWithLifecycle()
    val todayShowsList = viewModel.todayShowsList.collectAsStateWithLifecycle()
    val tomorrowShowsList = viewModel.tomorrowShowsList.collectAsStateWithLifecycle()
    val isLoading = viewModel.isLoading.collectAsStateWithLifecycle()

    ScheduleContent(
        yesterdayShowsList = yesterdayShowsList.value,
        todayShowsList = todayShowsList.value,
        tomorrowShowsList = tomorrowShowsList.value,
        isLoading = isLoading.value == true,
        onNavigate = onNavigate,
        contentPadding = contentPadding,
    )

    ReportDrawnWhen {
        (
            !yesterdayShowsList.value.isNullOrEmpty() ||
                !tomorrowShowsList.value.isNullOrEmpty() ||
                !todayShowsList.value.isNullOrEmpty()
        ) || (isLoading.value == false)
    }
}

@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalMaterial3Api
@Composable
internal fun ScheduleContent(
    yesterdayShowsList: List<ScheduleShow>?,
    todayShowsList: List<ScheduleShow>?,
    tomorrowShowsList: List<ScheduleShow>?,
    isLoading: Boolean,
    onNavigate: (Destinations) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val scrollState = rememberScrollState()
    val hasAnyScheduleShows =
        !yesterdayShowsList.isNullOrEmpty() ||
            !todayShowsList.isNullOrEmpty() ||
            !tomorrowShowsList.isNullOrEmpty()

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .testTag("dashboard_list"),
        ) {
            // Show LinearProgressIndicator at the top if loading
            if (isLoading) {
                LinearProgressIndicator(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }

            if (!hasAnyScheduleShows && !isLoading) {
                EmptyState(
                    icon = Icons.Default.Tv,
                    title = stringResource(id = R.string.dashboard_no_tv_schedule),
                    message = stringResource(id = R.string.dashboard_no_tv_schedule_desc),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(contentPadding)
                            .padding(24.dp)
                            .testTag("schedule_empty_state"),
                )
            } else {
                // Scrollable content area
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .verticalScroll(scrollState)
                            .padding(
                                top = 8.dp + contentPadding.calculateTopPadding(),
                                bottom = contentPadding.calculateBottomPadding(),
                            ),
                ) {
                    // Yesterday Shows
                    yesterdayShowsList?.let { list ->
                        if (list.isNotEmpty()) {
                            ShowsRow(
                                list = list,
                                rowTitle = stringResource(id = R.string.title_yesterday_shows),
                                source = "schedule_yesterday",
                            ) {
                                onNavigate(
                                    Destinations.ShowDetail(
                                        source = "schedule_yesterday_${it.id}",
                                        showId = it.showId.toString(),
                                        showTitle = it.name,
                                        showImageUrl = it.originalImage,
                                        showBackgroundUrl = it.mediumImage,
                                        imdbID = null,
                                        isAuthorizedOnTrakt = null,
                                        showTraktId = null,
                                    ),
                                )
                            }
                        }
                    }

                    // Today Shows
                    todayShowsList?.let { list ->
                        if (list.isNotEmpty()) {
                            ShowsRow(
                                list = list,
                                rowTitle = stringResource(id = R.string.title_today_shows),
                                source = "schedule_today",
                            ) {
                                onNavigate(
                                    Destinations.ShowDetail(
                                        source = "schedule_today_${it.id}",
                                        showId = it.showId.toString(),
                                        showTitle = it.name,
                                        showImageUrl = it.originalImage,
                                        showBackgroundUrl = it.mediumImage,
                                        imdbID = null,
                                        isAuthorizedOnTrakt = null,
                                        showTraktId = null,
                                    ),
                                )
                            }
                        }
                    }

                    // Tomorrow Shows
                    tomorrowShowsList?.let { list ->
                        if (list.isNotEmpty()) {
                            ShowsRow(
                                list = list,
                                rowTitle = stringResource(id = R.string.title_tomorrow_shows),
                                source = "schedule_tomorrow",
                            ) {
                                onNavigate(
                                    Destinations.ShowDetail(
                                        source = "schedule_tomorrow_${it.id}",
                                        showId = it.showId.toString(),
                                        showTitle = it.name,
                                        showImageUrl = it.originalImage,
                                        showBackgroundUrl = it.mediumImage,
                                        imdbID = null,
                                        isAuthorizedOnTrakt = null,
                                        showTraktId = null,
                                    ),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(contentPadding.calculateBottomPadding() + 16.dp))
                }
            }
        }
    }
}

// ShowsRow and PreviewProvider remain the same
@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalMaterial3Api
@Composable
fun ShowsRow(
    list: List<ScheduleShow>,
    rowTitle: String,
    modifier: Modifier = Modifier,
    source: String? = null,
    onClick: (item: ScheduleShow) -> Unit,
) {
    val state = rememberLazyListState()

    Column(modifier = modifier) {
        SectionHeadingText(text = rowTitle)

        LazyRow(
            state = state,
            modifier = Modifier.padding(8.dp),
        ) {
            items(list) { show ->
                ListPosterCard(
                    itemName = show.name,
                    itemUrl = show.originalImage,
                    modifier = Modifier.testTag("show_item"),
                    imageModifier =
                        Modifier.sharedBoundsIfAvailable(
                            key = SharedTransitionKeys.showHero(
                                showId = show.showId.toString(),
                                source = source?.let { "${it}_${show.id}" },
                            ),
                            clipShape = MaterialTheme.shapes.large,
                        ),
                ) {
                    onClick(show)
                }
            }
        }
    }
}

@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalMaterial3Api
@ReferenceDevices
@Composable
private fun ShowsRowPreview(
    @PreviewParameter(ShowsRowPreviewProvider::class) shows: List<ScheduleShow>,
) {
    ShowsRow(
        list = shows,
        rowTitle = "Test Shows",
        onClick = {},
    )
}

internal class ShowsRowPreviewProvider : PreviewParameterProvider<List<ScheduleShow>> {
    override val values: Sequence<List<ScheduleShow>>
        get() =
            sequenceOf(
                MutableList(10) { index ->
                    ScheduleShow(
                        id = index,
                        showId = index, // Added showId for preview
                        originalImage = "",
                        mediumImage = "",
                        language = "",
                        name = "Show Name $index",
                        officialSite = "",
                        premiered = "",
                        runtime = "",
                        status = "",
                        summary = "Summary for show $index",
                        type = "",
                        updated = "",
                        url = "",
                    )
                },
            )
}
