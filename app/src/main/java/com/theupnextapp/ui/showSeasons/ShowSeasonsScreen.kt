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

package com.theupnextapp.ui.showSeasons

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.theupnextapp.R
import com.theupnextapp.common.utils.DateUtils
import com.theupnextapp.core.designsystem.ui.components.AnimatedWatchedToggleButton
import com.theupnextapp.core.designsystem.ui.components.PosterImage
import com.theupnextapp.core.designsystem.ui.components.ShimmerSeasons
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick
import com.theupnextapp.core.designsystem.ui.modifiers.bounceScale
import com.theupnextapp.domain.ShowDetailArg
import com.theupnextapp.domain.ShowSeason
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.renderInSharedTransitionOverlayIfAvailable
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable

@ExperimentalMaterial3Api
@Composable
fun ShowSeasonsScreen(
    viewModel: ShowSeasonsViewModel = hiltViewModel(),
    showDetailArg: ShowDetailArg,
    onNavigate: (Destinations) -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(showDetailArg) {
        viewModel.setSelectedShow(showDetailArg)
    }

    val showSeasonsList = viewModel.showSeasons.collectAsStateWithLifecycle()

    val isLoading = viewModel.isLoading.collectAsStateWithLifecycle()

    ReportDrawnWhen {
        !showSeasonsList.value.isNullOrEmpty() || isLoading.value == false
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxSize()) {
                showSeasonsList.value?.let {
                    ShowSeasons(
                        showId = showDetailArg.showId,
                        showTraktId = showDetailArg.showTraktId,
                        imdbId = showDetailArg.imdbID,
                        source = showDetailArg.source,
                        showTitle = showDetailArg.showTitle,
                        showBackgroundUrl = showDetailArg.showBackgroundUrl ?: showDetailArg.showImageUrl,
                        list = it,
                        isAuthorizedOnTrakt = showDetailArg.isAuthorizedOnTrakt == true,
                        onShowTitleClick = {
                            onNavigate(
                                Destinations.ShowDetail(
                                    source = "seasons",
                                    showId = showDetailArg.showId,
                                    showTitle = showDetailArg.showTitle,
                                    showImageUrl = showDetailArg.showImageUrl,
                                    showBackgroundUrl = showDetailArg.showBackgroundUrl,
                                    imdbID = showDetailArg.imdbID,
                                    isAuthorizedOnTrakt = showDetailArg.isAuthorizedOnTrakt,
                                    showTraktId = showDetailArg.showTraktId,
                                ),
                            )
                        },
                        onBackClick = onBack,
                        onToggleWatched = { season ->
                            viewModel.onToggleSeasonWatched(season)
                        },
                    ) { showSeason ->
                        onNavigate(
                            Destinations.ShowSeasonEpisodes(
                                showId = showDetailArg.showId?.toInt(),
                                seasonNumber = showSeason.seasonNumber,
                                imdbID = showDetailArg.imdbID,
                                isAuthorizedOnTrakt = showDetailArg.isAuthorizedOnTrakt ?: false,
                                showTraktId = showDetailArg.showTraktId,
                                showTitle = showDetailArg.showTitle,
                                showImageUrl = showSeason.originalImageUrl ?: showDetailArg.showImageUrl,
                                showBackgroundUrl = showDetailArg.showBackgroundUrl,
                            ),
                        )
                    }
                }

                if (isLoading.value == true) {
                    ShimmerSeasons(modifier = Modifier.padding(top = 70.dp))
                }
            }
        }
    }
}

@Suppress("MagicNumber")
@ExperimentalMaterial3Api
@Composable
fun ShowSeasons(
    showId: String? = null,
    showTraktId: Int? = null,
    imdbId: String? = null,
    source: String? = null,
    showTitle: String? = null,
    showBackgroundUrl: String? = null,
    list: List<ShowSeason>,
    isAuthorizedOnTrakt: Boolean = false,
    onShowTitleClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
    onToggleWatched: (ShowSeason) -> Unit = {},
    onClick: (item: ShowSeason) -> Unit,
) {
    val showHeroKey =
        SharedTransitionKeys.showHero(
            showId = showId,
            traktId = showTraktId,
            imdbId = imdbId,
            source = source,
        )

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(260.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .sharedBoundsIfAvailable(
                                key = showHeroKey,
                                alignment = Alignment.TopCenter,
                            ),
                ) {
                    showBackgroundUrl?.let { url ->
                        Image(
                            painter =
                                rememberAsyncImagePainter(
                                    ImageRequest.Builder(LocalContext.current)
                                        .data(url)
                                        .crossfade(true)
                                        .build(),
                                ),
                            contentDescription = showTitle ?: "Show background backdrop",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors =
                                            listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.background.copy(alpha = 0.5f),
                                                MaterialTheme.colorScheme.background,
                                            ),
                                    ),
                                ),
                    )
                }
                IconButton(
                    onClick = onBackClick,
                    modifier =
                        Modifier
                            .renderInSharedTransitionOverlayIfAvailable(zIndexInOverlay = 1f)
                            .padding(
                                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                                start = 16.dp,
                            )
                            .background(color = Color.Black.copy(alpha = 0.5f), shape = CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
                Column(
                    modifier =
                        Modifier
                            .align(Alignment.BottomStart)
                            .renderInSharedTransitionOverlayIfAvailable(zIndexInOverlay = 1f)
                            .padding(16.dp),
                ) {
                    showTitle?.let { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.minimumInteractiveComponentSize().clickable { onShowTitleClick() },
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.btn_show_detail_seasons),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                    )
                }
            }
        }
        items(
            items = list,
            key = { it.seasonNumber ?: it.hashCode() },
        ) { showSeason ->
            Box(
                modifier =
                    Modifier
                        .animateItem()
                        .padding(horizontal = 8.dp),
            ) {
                ShowSeasonCard(
                    item = showSeason,
                    showId = showId,
                    showTraktId = showTraktId,
                    fallbackImageUrl = showBackgroundUrl,
                    isAuthorizedOnTrakt = isAuthorizedOnTrakt,
                    onToggleWatched = { onToggleWatched(showSeason) },
                ) {
                    onClick(showSeason)
                }
            }
        }
    }
}

@ExperimentalMaterial3Api
@Composable
fun ShowSeasonCard(
    item: ShowSeason,
    showId: String? = null,
    showTraktId: Int? = null,
    fallbackImageUrl: String? = null,
    isAuthorizedOnTrakt: Boolean = false,
    onToggleWatched: () -> Unit = {},
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .bounceClick(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.defaultMinSize(minHeight = 120.dp),
        ) {
            val imageUrl = item.originalImageUrl ?: fallbackImageUrl
            imageUrl?.let { url ->
                val seasonKey =
                    SharedTransitionKeys.seasonHero(
                        showId = showId,
                        traktId = showTraktId,
                        seasonNumber = item.seasonNumber,
                    )
                PosterImage(
                    url = url,
                    modifier =
                        Modifier
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .width(dimensionResource(id = R.dimen.compose_search_poster_width))
                            .height(dimensionResource(id = R.dimen.compose_search_poster_height))
                            .sharedBoundsIfAvailable(
                                key = seasonKey,
                                clipShape = RoundedCornerShape(8.dp),
                                alignment = Alignment.TopCenter,
                            ),
                    alignment = Alignment.TopCenter,
                )
            }
            Column(
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.padding(8.dp),
            ) {
                if (item.seasonNumber.toString().isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text =
                                stringResource(
                                    R.string.show_detail_season_and_number,
                                    item.seasonNumber.toString(),
                                ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isAuthorizedOnTrakt) {
                            AnimatedWatchedToggleButton(
                                isWatched = item.isWatched == true,
                                onToggle = onToggleWatched,
                                contentDescription = if (item.isWatched == true) "Watched" else "Mark as watched",
                                modifier = Modifier.testTag("season_watched_toggle_${item.seasonNumber}"),
                            )
                        }
                    }
                }

                val episodeCount = item.episodeCount
                if (episodeCount != null && episodeCount > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = stringResource(R.string.show_detail_season_count, episodeCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                val premiereDate = item.premiereDate
                if (!premiereDate.isNullOrEmpty()) {
                    val date = DateUtils.getDisplayDate(premiereDate)
                    if (date != null) {
                        val isPremiereFuture = DateUtils.isDateInFuture(premiereDate)
                        val premiereStringRes =
                            if (isPremiereFuture) {
                                R.string.show_detail_season_premieres_date
                            } else {
                                R.string.show_detail_season_premiere_date
                            }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(premiereStringRes, date),
                            modifier = Modifier.padding(horizontal = 2.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                val endDate = item.endDate
                if (!endDate.isNullOrEmpty()) {
                    val date = DateUtils.getDisplayDate(endDate)
                    if (date != null) {
                        val isEndFuture = DateUtils.isDateInFuture(endDate)
                        val endStringRes =
                            if (isEndFuture) {
                                R.string.show_detail_season_ending_date
                            } else {
                                R.string.show_detail_season_end_date
                            }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(endStringRes, date),
                            modifier = Modifier.padding(horizontal = 2.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (isAuthorizedOnTrakt) {
                    Button(
                        onClick = onToggleWatched,
                        modifier =
                            Modifier
                                .padding(top = 8.dp)
                                .bounceScale()
                                .testTag("season_watched_button_${item.seasonNumber}"),
                        colors =
                            if (item.isWatched == true) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            } else {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            },
                    ) {
                        Text(
                            text = if (item.isWatched == true) stringResource(id = R.string.btn_mark_season_unwatched) else stringResource(id = R.string.btn_mark_season_watched),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}
