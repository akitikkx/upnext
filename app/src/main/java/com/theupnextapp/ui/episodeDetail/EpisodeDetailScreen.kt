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
 */

package com.theupnextapp.ui.episodeDetail

import androidx.activity.compose.ReportDrawnWhen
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.components.CastMember
import com.theupnextapp.core.designsystem.ui.modifiers.bounceScale
import com.theupnextapp.core.designsystem.ui.theme.LocalHideSpoilers
import com.theupnextapp.domain.EpisodeDetail
import com.theupnextapp.domain.EpisodeDetailArg
import com.theupnextapp.domain.EpisodePeople
import com.theupnextapp.domain.TraktCast
import com.theupnextapp.domain.TraktCrew
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.renderInSharedTransitionOverlayIfAvailable
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import com.valentinilk.shimmer.shimmer
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("MagicNumber")
@Composable
fun EpisodeDetailScreen(
    episodeDetailArg: EpisodeDetailArg?,
    onNavigate: (Destinations) -> Unit,
    onBack: () -> Unit,
    onNavigateToShowDetail: (EpisodeDetailArg) -> Unit = {},
    viewModel: EpisodeDetailViewModel = hiltViewModel<EpisodeDetailViewModel, EpisodeDetailViewModel.Factory>(
        creationCallback = { factory ->
            factory.create(
                route = Destinations.EpisodeDetail(
                    showTraktId = episodeDetailArg?.showTraktId ?: 0,
                    seasonNumber = episodeDetailArg?.seasonNumber ?: 0,
                    episodeNumber = episodeDetailArg?.episodeNumber ?: 0,
                    showTitle = episodeDetailArg?.showTitle,
                    showId = episodeDetailArg?.showId,
                    imdbID = episodeDetailArg?.imdbID,
                    isAuthorizedOnTrakt = episodeDetailArg?.isAuthorizedOnTrakt ?: false,
                    showImageUrl = episodeDetailArg?.showImageUrl,
                    showBackgroundUrl = episodeDetailArg?.showBackgroundUrl,
                    episodeImageUrl = episodeDetailArg?.episodeImageUrl,
                )
            )
        }
    ),
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    ReportDrawnWhen {
        uiState.episodeDetail?.title != null || uiState.isLoading == false
    }

    LaunchedEffect(uiState.checkInStatus) {
        uiState.checkInStatus?.message?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearCheckInStatus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(bottom = paddingValues.calculateBottomPadding()),
        ) {
            val backdropUrl = episodeDetailArg?.episodeImageUrl ?: episodeDetailArg?.showBackgroundUrl ?: episodeDetailArg?.showImageUrl
            val episodeKey =
                SharedTransitionKeys.episodeHero(
                    showTraktId = episodeDetailArg?.showTraktId,
                    showId = episodeDetailArg?.showId,
                    seasonNumber = episodeDetailArg?.seasonNumber,
                    episodeNumber = episodeDetailArg?.episodeNumber,
                    source = episodeDetailArg?.source,
                )
            val hideSpoilers = LocalHideSpoilers.current
            var isSpoilerRevealed by remember(
                episodeDetailArg?.seasonNumber,
                episodeDetailArg?.episodeNumber,
                uiState.isWatched,
            ) {
                mutableStateOf(false)
            }
            val shouldMaskSpoiler = hideSpoilers && !uiState.isWatched && !isSpoilerRevealed

            EpisodeBackdrop(
                backdropUrl = backdropUrl,
                episodeKey = episodeKey,
                scrollOffset = scrollState.value,
                isSpoilerHidden = shouldMaskSpoiler,
            )

            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = paddingValues.calculateTopPadding()),
            ) {
                when {
                    uiState.error != null && uiState.episodeDetail?.title == null -> {
                        Text(
                            text = stringResource(R.string.error_fetching_episode_details),
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    uiState.episodeDetail != null -> {
                        Column(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(scrollState),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(modifier = Modifier.height(if (!backdropUrl.isNullOrEmpty()) 140.dp else 16.dp))

                            val episodeScope = episodePeopleScope(episodeDetailArg)

                            EpisodeSummaryCard(
                                episodeDetailArg = episodeDetailArg,
                                episodeDetail = uiState.episodeDetail,
                                uriHandler = uriHandler,
                                isLoading = uiState.isLoading,
                                isCheckingIn = uiState.isCheckingIn,
                                isCheckInSuccessful = uiState.isCheckInSuccessful,
                                isAuthorizedOnTrakt = uiState.isAuthorizedOnTrakt,
                                isWatched = uiState.isWatched,
                                isSpoilerHidden = shouldMaskSpoiler,
                                onRevealSpoiler = { isSpoilerRevealed = true },
                                canNavigatePrevious = uiState.canNavigatePrevious,
                                canNavigateNext = uiState.canNavigateNext,
                                onPreviousEpisodeClick = {
                                    viewModel.getPreviousEpisodeRoute()?.let { onNavigate(it) }
                                },
                                onNextEpisodeClick = {
                                    viewModel.getNextEpisodeRoute()?.let { onNavigate(it) }
                                },
                                onCheckInClick = { viewModel.onCheckIn() },
                                onCancelCheckInClick = { viewModel.onCancelCheckIn() },
                                onToggleWatchedClick = { viewModel.onToggleWatched() },
                                onNavigateToShowDetail = onNavigateToShowDetail,
                                modifier = Modifier.renderInSharedTransitionOverlayIfAvailable(zIndexInOverlay = 0.5f),
                            )

                            EpisodePeopleSection(
                                isPeopleLoading = uiState.isPeopleLoading,
                                episodePeople = uiState.episodePeople,
                                episodeScope = episodeScope,
                                onNavigate = onNavigate,
                            )

                            Spacer(modifier = Modifier.height(32.dp))
                        }
                    }
                }
            }

            IconButton(
                onClick = onBack,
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
                    contentDescription = stringResource(id = R.string.back_arrow_content_description),
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun EpisodePeopleSection(
    isPeopleLoading: Boolean,
    episodePeople: EpisodePeople?,
    episodeScope: String,
    onNavigate: (Destinations) -> Unit,
) {
    if (isPeopleLoading) {
        PersonPlaceholderRow(title = stringResource(id = R.string.show_detail_cast_list))
        Spacer(modifier = Modifier.height(16.dp))
        PersonPlaceholderRow(title = stringResource(id = R.string.episode_detail_guest_stars))
        Spacer(modifier = Modifier.height(16.dp))
        PersonPlaceholderRow(title = stringResource(id = R.string.episode_detail_crew))
        return
    }

    episodePeople?.cast?.takeIf { it.isNotEmpty() }?.let { cast ->
        val castSource = "episode_cast_$episodeScope"
        CastRow(cast = cast, source = castSource) {
            navigateToPersonDetail(it.traktId?.toString(), it.name, it.originalImageUrl, castSource, onNavigate)
        }
    }
    episodePeople?.guestStars?.takeIf { it.isNotEmpty() }?.let { guestStars ->
        val guestSource = "episode_guest_$episodeScope"
        GuestStarsRow(guestStars = guestStars, source = guestSource) {
            navigateToPersonDetail(it.traktId?.toString(), it.name, it.originalImageUrl, guestSource, onNavigate)
        }
    }
    episodePeople?.crew?.takeIf { it.isNotEmpty() }?.let { crew ->
        val crewSource = "episode_crew_$episodeScope"
        CrewRow(crew = crew, source = crewSource) {
            navigateToPersonDetail(it.traktId?.toString(), it.name, it.originalImageUrl, crewSource, onNavigate)
        }
    }
}

private fun navigateToPersonDetail(
    personId: String?,
    personName: String?,
    personImageUrl: String?,
    source: String,
    onNavigate: (Destinations) -> Unit,
) {
    if (personId != null && !personName.isNullOrEmpty()) {
        onNavigate(
            Destinations.PersonDetail(
                personId = personId,
                personName = personName,
                personImageUrl = personImageUrl,
                source = source,
            ),
        )
    }
}

private fun episodePeopleScope(arg: EpisodeDetailArg?): String {
    val showKey = arg?.showTraktId ?: arg?.showId ?: "ep"
    val season = arg?.seasonNumber ?: 0
    val episode = arg?.episodeNumber ?: 0
    return "${showKey}_s${season}_e$episode"
}

@Composable
fun CastRow(
    cast: List<TraktCast>,
    source: String = "episode_cast",
    onPersonClick: (TraktCast) -> Unit,
) {
    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            text = stringResource(id = R.string.show_detail_cast_list),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(cast) { star ->
                CastMember(
                    name = star.name,
                    role = star.character,
                    originalImageUrl = star.originalImageUrl,
                    imageModifier =
                        Modifier.sharedBoundsIfAvailable(
                            key = SharedTransitionKeys.personAvatar(
                                personId = star.traktId?.toString(),
                                source = source,
                            ),
                            clipShape = CircleShape,
                        ),
                    onClick = { onPersonClick(star) },
                )
            }
        }
    }
}

@Composable
fun GuestStarsRow(
    guestStars: List<TraktCast>,
    source: String = "episode_guest",
    onPersonClick: (TraktCast) -> Unit,
) {
    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            text = stringResource(id = R.string.episode_detail_guest_stars),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(guestStars) { star ->
                CastMember(
                    name = star.name,
                    role = star.character,
                    originalImageUrl = star.originalImageUrl,
                    imageModifier =
                        Modifier.sharedBoundsIfAvailable(
                            key = SharedTransitionKeys.personAvatar(
                                personId = star.traktId?.toString(),
                                source = source,
                            ),
                            clipShape = CircleShape,
                        ),
                    onClick = { onPersonClick(star) },
                )
            }
        }
    }
}

@Composable
fun CrewRow(
    crew: List<TraktCrew>,
    source: String = "episode_crew",
    onPersonClick: (TraktCrew) -> Unit,
) {
    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            text = stringResource(id = R.string.episode_detail_crew),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(crew) { member ->
                CastMember(
                    name = member.name,
                    role = member.job,
                    originalImageUrl = member.originalImageUrl,
                    imageModifier =
                        Modifier.sharedBoundsIfAvailable(
                            key = SharedTransitionKeys.personAvatar(
                                personId = member.traktId?.toString(),
                                source = source,
                            ),
                            clipShape = CircleShape,
                        ),
                    onClick = { onPersonClick(member) },
                )
            }
        }
    }
}

@Suppress("MagicNumber")
@Composable
fun PersonPlaceholderRow(title: String) {
    Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(4) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(100.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .height(100.dp)
                                .width(100.dp)
                                .shimmer()
                                .background(MaterialTheme.colorScheme.surfaceVariant, shape = CircleShape),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier =
                            Modifier
                                .height(14.dp)
                                .fillMaxWidth(0.8f)
                                .shimmer()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier =
                            Modifier
                                .height(12.dp)
                                .fillMaxWidth(0.6f)
                                .shimmer()
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                    )
                }
            }
        }
    }
}

val StarRatingColor = Color(0xFFFFC107)

@Composable
fun EpisodeSummaryCard(
    episodeDetailArg: EpisodeDetailArg?,
    episodeDetail: EpisodeDetail?,
    uriHandler: UriHandler,
    isLoading: Boolean = false,
    isCheckingIn: Boolean,
    isCheckInSuccessful: Boolean,
    isAuthorizedOnTrakt: Boolean,
    isWatched: Boolean = false,
    isSpoilerHidden: Boolean = false,
    onRevealSpoiler: () -> Unit = {},
    canNavigatePrevious: Boolean = false,
    canNavigateNext: Boolean = false,
    onPreviousEpisodeClick: () -> Unit = {},
    onNextEpisodeClick: () -> Unit = {},
    onCheckInClick: () -> Unit,
    onCancelCheckInClick: () -> Unit,
    onToggleWatchedClick: () -> Unit = {},
    onNavigateToShowDetail: (EpisodeDetailArg) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    ElevatedCard(
        modifier =
            modifier
                .widthIn(max = 840.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            episodeDetailArg?.showTitle?.let { showTitle ->
                Text(
                    text = showTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier =
                        Modifier.clickable {
                            episodeDetailArg.let { arg -> onNavigateToShowDetail(arg) }
                        },
                )
            }

            if (isLoading && episodeDetail?.title.isNullOrEmpty()) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxWidth(0.7f)
                            .height(28.dp)
                            .shimmer()
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                            ),
                )
            } else {
                Text(
                    text = episodeDetail?.title ?: stringResource(id = R.string.title_unknown),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                        stringResource(
                            id = R.string.episode_detail_season_episode,
                            episodeDetail?.season?.toString() ?: episodeDetailArg?.seasonNumber?.toString() ?: "",
                            episodeDetail?.number?.toString() ?: episodeDetailArg?.episodeNumber?.toString() ?: "",
                        ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )

                if (episodeDetail?.rating != null && episodeDetail.rating!! > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = StarRatingColor,
                            modifier = Modifier.padding(end = 4.dp).height(20.dp),
                        )
                        val scaledRating = ((episodeDetail.rating ?: 0.0) * 10).toInt()
                        val votes = episodeDetail.votes ?: 0
                        val votesString =
                            if (votes > 0) {
                                NumberFormat.getNumberInstance(
                                    Locale.getDefault(),
                                ).format(votes)
                            } else {
                                "0"
                            }
                        Text(
                            text = stringResource(id = R.string.episode_detail_rating_format, scaledRating, votesString),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onPreviousEpisodeClick,
                    enabled = canNavigatePrevious,
                    modifier = Modifier.bounceScale(),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(id = R.string.episode_detail_previous_episode),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(id = R.string.episode_detail_prev))
                }

                OutlinedButton(
                    onClick = onNextEpisodeClick,
                    enabled = canNavigateNext,
                    modifier = Modifier.bounceScale(),
                ) {
                    Text(text = stringResource(id = R.string.episode_detail_next))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = stringResource(id = R.string.episode_detail_next_episode),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            episodeDetail?.firstAired?.let { aired ->
                Text(
                    text = formatRelativeDate(LocalContext.current, aired),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                episodeDetail?.imdbId?.let { imdb ->
                    OutlinedButton(onClick = { uriHandler.openUri("https://www.imdb.com/title/$imdb") }) {
                        Text(stringResource(id = R.string.episode_detail_imdb))
                    }
                }
                episodeDetail?.tvdbId?.let { tvdb ->
                    OutlinedButton(onClick = { uriHandler.openUri("https://thetvdb.com/episodes/$tvdb") }) {
                        Text(stringResource(id = R.string.episode_detail_tvdb))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isAuthorizedOnTrakt) {
                EpisodeTraktActions(
                    isWatched = isWatched,
                    isCheckingIn = isCheckingIn,
                    isCheckInSuccessful = isCheckInSuccessful,
                    onToggleWatchedClick = onToggleWatchedClick,
                    onCheckInClick = onCheckInClick,
                    onCancelCheckInClick = onCancelCheckInClick,
                )
                Spacer(modifier = Modifier.height(16.dp))
            }

            EpisodeOverviewSection(
                overview = episodeDetail?.overview,
                isLoading = isLoading,
                isSpoilerHidden = isSpoilerHidden,
                onRevealSpoiler = onRevealSpoiler,
            )
        }
    }
}

@Composable
fun EpisodeTraktActions(
    isWatched: Boolean,
    isCheckingIn: Boolean,
    isCheckInSuccessful: Boolean,
    onToggleWatchedClick: () -> Unit,
    onCheckInClick: () -> Unit,
    onCancelCheckInClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isWatched) {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleWatchedClick()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .bounceScale()
                        .testTag("episode_toggle_watched_button"),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = stringResource(id = R.string.episode_mark_unwatched),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(id = R.string.episode_watched))
                }
            }
        } else {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleWatchedClick()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .bounceScale()
                        .testTag("episode_toggle_watched_button"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(id = R.string.episode_mark_watched),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(id = R.string.episode_mark_watched))
                }
            }
        }

        if (isCheckInSuccessful) {
            OutlinedButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCancelCheckInClick()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .bounceScale()
                        .testTag("episode_cancel_check_in_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            ) {
                if (isCheckingIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(24.dp).width(24.dp),
                        color = MaterialTheme.colorScheme.error,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = stringResource(id = R.string.show_detail_show_season_episode_trakt_check_in),
                            modifier = Modifier.padding(end = 8.dp),
                        )
                        Text(stringResource(id = R.string.episode_detail_cancel_checkin))
                    }
                }
            }
        } else {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckInClick()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .bounceScale()
                        .testTag("episode_check_in_button"),
                enabled = !isCheckingIn,
            ) {
                if (isCheckingIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.height(24.dp).width(24.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(stringResource(id = R.string.episode_detail_checkin))
                }
            }
        }
    }
}

@Suppress("MagicNumber")
@Composable
fun EpisodeOverviewSection(
    overview: String?,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    isSpoilerHidden: Boolean = false,
    onRevealSpoiler: () -> Unit = {},
) {
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(id = R.string.episode_detail_overview),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )

        if (isLoading && overview.isNullOrEmpty()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .shimmer()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                        ),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.9f)
                        .height(16.dp)
                        .shimmer()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                        ),
            )
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth(0.6f)
                        .height(16.dp)
                        .shimmer()
                        .background(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                        ),
            )
        } else if (isSpoilerHidden && !overview.isNullOrEmpty()) {
            Surface(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onRevealSpoiler()
                },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("episode_detail_spoiler_reveal"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.VisibilityOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(id = R.string.spoiler_hidden_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(id = R.string.spoiler_detail_tap_to_reveal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                }
            }
        } else {
            Text(
                text = overview ?: stringResource(id = R.string.no_overview_available),
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.5f,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
