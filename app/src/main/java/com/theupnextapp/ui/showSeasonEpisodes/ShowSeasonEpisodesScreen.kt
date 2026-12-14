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

package com.theupnextapp.ui.showSeasonEpisodes

import android.os.Build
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.theupnextapp.core.designsystem.ui.components.ShimmerSeasonEpisodes
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick
import com.theupnextapp.core.designsystem.ui.theme.LocalHideSpoilers
import com.theupnextapp.domain.ShowSeasonEpisode
import com.theupnextapp.domain.ShowSeasonEpisodesArg
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.renderInSharedTransitionOverlayIfAvailable
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import org.jsoup.Jsoup

@ExperimentalMaterial3Api
@Composable
fun ShowSeasonEpisodesScreen(
    viewModel: ShowSeasonEpisodesViewModel = hiltViewModel(),
    showSeasonEpisodesArg: ShowSeasonEpisodesArg,
    onNavigate: (Destinations) -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(showSeasonEpisodesArg) {
        viewModel.selectedSeason(showSeasonEpisodesArg)
    }

    val seasonNumber = viewModel.seasonNumber.collectAsStateWithLifecycle()

    val episodeList = viewModel.episodes.collectAsStateWithLifecycle()

    val isLoading = viewModel.isLoading.collectAsStateWithLifecycle()

    val isAuthorizedOnTrakt = viewModel.isAuthorizedOnTrakt.collectAsStateWithLifecycle()

    ReportDrawnWhen {
        !episodeList.value.isNullOrEmpty() || isLoading.value == false
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column {
            Box(modifier = Modifier.fillMaxSize()) {
                seasonNumber.value?.let { season ->
                    episodeList.value?.let { episodes ->
                        ShowSeasonEpisodes(
                            showId = showSeasonEpisodesArg.showId,
                            showTraktId = showSeasonEpisodesArg.showTraktId,
                            showTitle = showSeasonEpisodesArg.showTitle,
                            showImageUrl = showSeasonEpisodesArg.showImageUrl,
                            seasonNumber = season,
                            list = episodes,
                            onToggleWatched = { episode ->
                                viewModel.onToggleWatched(episode)
                            },
                            onMarkSeasonWatched = {
                                viewModel.markSeasonAsWatched()
                            },
                            onMarkSeasonUnwatched = {
                                viewModel.markSeasonAsUnwatched()
                            },
                            isAuthorizedOnTrakt = isAuthorizedOnTrakt.value,
                            onEpisodeClick = { episode ->
                                val showTraktId = showSeasonEpisodesArg.showTraktId
                                val season = episode.season
                                val number = episode.number
                                if (showTraktId != null && season != null && number != null) {
                                    onNavigate(
                                        Destinations.EpisodeDetail(
                                            showTraktId = showTraktId,
                                            seasonNumber = season,
                                            episodeNumber = number,
                                            showTitle = showSeasonEpisodesArg.showTitle,
                                            showId = showSeasonEpisodesArg.showId,
                                            imdbID = showSeasonEpisodesArg.imdbID,
                                            isAuthorizedOnTrakt = showSeasonEpisodesArg.isAuthorizedOnTrakt,
                                            showImageUrl = showSeasonEpisodesArg.showImageUrl,
                                            showBackgroundUrl = showSeasonEpisodesArg.showBackgroundUrl,
                                            episodeImageUrl = episode.originalImageUrl, // Inject specific episode image
                                            isWatched = episode.isWatched,
                                            source = "season_episodes",
                                        ),
                                    )
                                }
                            },
                            onShowTitleClick = {
                                onNavigate(
                                    Destinations.ShowDetail(
                                        source = "season_episodes",
                                        showId = showSeasonEpisodesArg.showId?.toString(),
                                        showTitle = showSeasonEpisodesArg.showTitle,
                                        showImageUrl = showSeasonEpisodesArg.showImageUrl,
                                        showBackgroundUrl = showSeasonEpisodesArg.showBackgroundUrl,
                                        imdbID = showSeasonEpisodesArg.imdbID,
                                        isAuthorizedOnTrakt = showSeasonEpisodesArg.isAuthorizedOnTrakt,
                                        showTraktId = showSeasonEpisodesArg.showTraktId,
                                    ),
                                )
                            },
                            onBackClick = onBack,
                        )
                    }
                }

                if (isLoading.value == true) {
                    ShimmerSeasonEpisodes(modifier = Modifier.padding(top = 70.dp))
                }
            }
        }
    }
}

@Suppress("MagicNumber")
@ExperimentalMaterial3Api
@Composable
fun ShowSeasonEpisodes(
    showId: Int? = null,
    showTraktId: Int? = null,
    showTitle: String? = null,
    showImageUrl: String? = null,
    seasonNumber: Int,
    list: List<ShowSeasonEpisode>,
    onToggleWatched: (ShowSeasonEpisode) -> Unit = {},
    onEpisodeClick: (ShowSeasonEpisode) -> Unit = {},
    onMarkSeasonWatched: () -> Unit = {},
    onMarkSeasonUnwatched: () -> Unit = {},
    isAuthorizedOnTrakt: Boolean = false,
    onShowTitleClick: () -> Unit = {},
    onBackClick: () -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                val seasonHeroKey =
                    SharedTransitionKeys.seasonHero(
                        showId = showId?.toString(),
                        traktId = showTraktId,
                        seasonNumber = seasonNumber,
                    )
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
                                    key = seasonHeroKey,
                                    alignment = Alignment.TopCenter,
                                ),
                    ) {
                        showImageUrl?.let { url ->
                            Image(
                                painter =
                                    rememberAsyncImagePainter(
                                        ImageRequest.Builder(LocalContext.current)
                                            .data(url)
                                            .crossfade(true)
                                            .build(),
                                    ),
                                contentDescription = showTitle,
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
                            text = stringResource(id = R.string.show_detail_season_and_number, seasonNumber.toString()),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            if (isAuthorizedOnTrakt && list.isNotEmpty()) {
                item {
                    val allWatched = list.all { it.isWatched }
                    val buttonText = if (allWatched) stringResource(id = R.string.btn_mark_season_unwatched) else stringResource(id = R.string.btn_mark_season_watched)
                    val buttonIcon = if (allWatched) Icons.Outlined.CheckCircle else Icons.Filled.CheckCircle

                    FilledTonalButton(
                        onClick = {
                            if (allWatched) {
                                onMarkSeasonUnwatched()
                            } else {
                                onMarkSeasonWatched()
                            }
                        },
                        modifier =
                            Modifier
                                .widthIn(max = 600.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = buttonIcon,
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(text = buttonText, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(
                items = list,
                key = { "${it.season}_${it.number}_${it.id}" },
            ) { episode ->
                Box(modifier = Modifier.animateItem().padding(horizontal = 8.dp)) {
                    ShowSeasonEpisodeCard(
                        item = episode,
                        showId = showId,
                        showTraktId = showTraktId,
                        onToggleWatched = onToggleWatched,
                        onEpisodeClick = onEpisodeClick,
                        isAuthorizedOnTrakt = isAuthorizedOnTrakt,
                    )
                }
            }
        }
    }
}

@ExperimentalMaterial3Api
@Composable
fun ShowSeasonEpisodeCard(
    item: ShowSeasonEpisode,
    showId: Int? = null,
    showTraktId: Int? = null,
    onToggleWatched: (ShowSeasonEpisode) -> Unit = {},
    onEpisodeClick: (ShowSeasonEpisode) -> Unit = {},
    isAuthorizedOnTrakt: Boolean = false,
) {
    val hideSpoilers = LocalHideSpoilers.current
    var isSpoilerRevealed by remember(item.id, item.isWatched) { mutableStateOf(false) }
    val shouldMaskSpoiler = hideSpoilers && !item.isWatched && !isSpoilerRevealed

    Card(
        shape = MaterialTheme.shapes.large,
        colors =
            CardDefaults.cardColors(
                containerColor = Color.Transparent,
            ),
        elevation =
            CardDefaults.cardElevation(
                defaultElevation = 0.dp,
            ),
        modifier =
            Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .padding(8.dp)
                .bounceClick { onEpisodeClick(item) },
    ) {
        Column(
            verticalArrangement = Arrangement.Top,
            horizontalAlignment = Alignment.Start,
        ) {
            item.originalImageUrl?.let { url ->
                val episodeKey =
                    SharedTransitionKeys.episodeHero(
                        showTraktId = showTraktId,
                        showId = showId,
                        seasonNumber = item.season,
                        episodeNumber = item.number,
                        source = "season_episodes",
                    )
                EpisodeStillImage(
                    url = url,
                    episodeKey = episodeKey,
                    isSpoilerHidden = shouldMaskSpoiler,
                )
            }

            Column(
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.padding(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (item.number.toString().isNotEmpty()) {
                        Text(
                            text = stringResource(id = R.string.show_detail_episode_and_number, item.number.toString()),
                            modifier = Modifier.padding(4.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (isAuthorizedOnTrakt) {
                        AnimatedWatchedToggleButton(
                            isWatched = item.isWatched,
                            onToggle = { onToggleWatched(item) },
                            contentDescription =
                                if (item.isWatched) {
                                    stringResource(R.string.episode_mark_unwatched)
                                } else {
                                    stringResource(R.string.episode_mark_watched)
                                },
                            modifier = Modifier.testTag("season_episode_watched_button_${item.number}"),
                        )
                    }
                }

                item.name?.let {
                    if (item.name.toString().isNotEmpty()) {
                        Text(
                            text = it,
                            modifier =
                                Modifier
                                    .padding(start = 4.dp)
                                    .fillMaxWidth(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                item.summary?.let {
                    if (it.isNotEmpty()) {
                        if (shouldMaskSpoiler) {
                            EpisodeSpoilerSummaryPrompt(
                                episodeNumber = item.number,
                                onReveal = { isSpoilerRevealed = true },
                            )
                        } else {
                            Text(
                                text = Jsoup.parse(it).text(),
                                modifier =
                                    Modifier
                                        .padding(
                                            start = 4.dp,
                                            top = 4.dp,
                                            bottom = 2.dp,
                                        )
                                        .fillMaxWidth(),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                val airstamp = item.airstamp
                if (!airstamp.isNullOrEmpty()) {
                    val date = DateUtils.getDisplayDate(airstamp)
                    if (date != null) {
                        Text(
                            text =
                                stringResource(
                                    R.string.show_detail_air_date_general,
                                    date,
                                ),
                            modifier =
                                Modifier
                                    .padding(4.dp)
                                    .fillMaxWidth(),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }

                if (isAuthorizedOnTrakt && item.isWatched) {
                    Text(
                        text = stringResource(R.string.episode_watched),
                        modifier =
                            Modifier
                                .padding(4.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeStillImage(
    url: String,
    episodeKey: String?,
    isSpoilerHidden: Boolean,
) {
    val posterHeight = dimensionResource(id = R.dimen.show_season_episode_poster_height)
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(posterHeight)
                .sharedBoundsIfAvailable(
                    key = episodeKey,
                    clipShape = MaterialTheme.shapes.large,
                )
                .clip(MaterialTheme.shapes.large),
        contentAlignment = Alignment.Center,
    ) {
        val imageModifier =
            if (isSpoilerHidden && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.fillMaxSize().blur(20.dp)
            } else {
                Modifier.fillMaxSize()
            }
        PosterImage(
            url = url,
            modifier = imageModifier,
        )
        if (isSpoilerHidden) {
            val scrimColor =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Color.Black.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.96f)
                }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(scrimColor),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = CircleShape,
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(id = R.string.spoiler_hidden_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeSpoilerSummaryPrompt(
    episodeNumber: Int?,
    onReveal: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onReveal()
        },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp)
                .testTag("episode_spoiler_reveal_${episodeNumber ?: 0}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(id = R.string.spoiler_tap_to_reveal),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
