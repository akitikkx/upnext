package com.theupnextapp.ui.dashboard

import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.ReportDrawnWhen
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.theupnextapp.R
import com.theupnextapp.common.utils.TraktConstants
import com.theupnextapp.core.designsystem.ui.components.ShimmerAiringSoon
import com.theupnextapp.core.designsystem.ui.components.ShimmerPosterCardRow
import com.theupnextapp.core.designsystem.ui.components.ShimmerRecommended
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import com.theupnextapp.core.designsystem.ui.widgets.ListPosterCard
import com.theupnextapp.core.designsystem.ui.widgets.UpNextEpisodeCard
import com.theupnextapp.core.designsystem.ui.widgets.UpNextLandscapeCard
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import com.theupnextapp.ui.components.EmptyState
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.TimeZone
import kotlin.math.absoluteValue

@Suppress("LongMethod", "CyclomaticComplexMethod", "MagicNumber")
@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigate: (Destinations) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val context = LocalContext.current
    val traktAccessToken by viewModel.traktAccessToken.collectAsStateWithLifecycle()
    val isTraktBannerDismissed by viewModel.isTraktBannerDismissed.collectAsStateWithLifecycle()
    val upNextShows by viewModel.upNextShows.collectAsStateWithLifecycle()
    val upNextImages by viewModel.upNextImages.collectAsStateWithLifecycle()
    val isLoadingUpNext by viewModel.isLoadingUpNext.collectAsStateWithLifecycle()
    val markedEpisodeKeys by viewModel.markedEpisodeKeys.collectAsStateWithLifecycle()
    val undoEpisodeEvent by viewModel.undoEpisodeEvent.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val airingSoonShows by viewModel.airingSoonShows.collectAsStateWithLifecycle()
    val airingSoonImages by viewModel.airingSoonImages.collectAsStateWithLifecycle()
    val isLoadingAiringSoon by viewModel.isLoadingAiringSoon.collectAsStateWithLifecycle()

    val recentHistory by viewModel.recentHistory.collectAsStateWithLifecycle()
    val historyImages by viewModel.historyImages.collectAsStateWithLifecycle()
    val isLoadingHistory by viewModel.isLoadingHistory.collectAsStateWithLifecycle()

    val recommendedShows by viewModel.recommendedShows.collectAsStateWithLifecycle()
    val recommendedShowsImages by viewModel.recommendedShowsImages.collectAsStateWithLifecycle()
    val isLoadingRecommendations by viewModel.isLoadingRecommendations.collectAsStateWithLifecycle()

    val todayShows by viewModel.todayShows.collectAsState()
    val mostAnticipatedShows by viewModel.mostAnticipatedShows.collectAsState()
    val isLoadingTodayShows by viewModel.isLoadingTodayShows.collectAsStateWithLifecycle()
    val isLoadingMostAnticipated by viewModel.isLoadingMostAnticipated.collectAsState()

    val regionalTrendingShows by viewModel.regionalTrendingShows.collectAsStateWithLifecycle()
    val regionalTrendingShowsImages by viewModel.regionalTrendingShowsImages.collectAsStateWithLifecycle()
    val isLoadingRegionalTrending by viewModel.isLoadingRegionalTrending.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    LaunchedEffect(traktAccessToken) {
        traktAccessToken?.access_token?.let {
            viewModel.fetchDashboardData(it)
        }
    }

    val unknownTitle = stringResource(id = R.string.title_unknown)
    val undoActionLabel = stringResource(id = R.string.action_undo)
    val undoSnackbarMessage =
        undoEpisodeEvent?.let { event ->
            val episodeCode = String.format(Locale.US, "S%02dE%02d", event.season, event.number)
            val displayTitle = event.showTitle ?: unknownTitle
            stringResource(id = R.string.dashboard_marked_episode_watched, displayTitle, episodeCode)
        }

    LaunchedEffect(undoEpisodeEvent) {
        val event = undoEpisodeEvent ?: return@LaunchedEffect
        val message = undoSnackbarMessage ?: return@LaunchedEffect
        val result =
            snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undoActionLabel,
                withDismissAction = true,
                duration = SnackbarDuration.Short,
            )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.onUndoMarkEpisodeWatched(event)
        } else {
            viewModel.onUndoEventConsumed(event.eventId)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompactPane = maxWidth < 600.dp
        val carouselPageSize = if (isCompactPane) 260.dp else 340.dp
        val upNextPageSize = if (isCompactPane) 280.dp else 360.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("dashboard_list"),
            contentPadding = PaddingValues(
                start = 16.dp + contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                end = 16.dp + contentPadding.calculateEndPadding(LocalLayoutDirection.current),
                top = 16.dp + contentPadding.calculateTopPadding(),
                bottom = 16.dp + contentPadding.calculateBottomPadding()
            ),
        ) {
            if (traktAccessToken != null) {
                item {
                    Text(
                        text = stringResource(id = R.string.dashboard_my_upnext),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp),
                    )
                }
            }

            if (traktAccessToken == null) {
                item {
                    Text(
                        text = stringResource(id = R.string.dashboard_tonight_on_tv),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    if (isLoadingTodayShows && todayShows.isNullOrEmpty()) {
                        Box(modifier = Modifier.fillMaxWidth().height(400.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else if (!todayShows.isNullOrEmpty()) {
                        val pagerState = rememberPagerState(pageCount = { todayShows.orEmpty().size })
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(carouselPageSize),
                            pageSpacing = 16.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val show = todayShows.orEmpty().getOrNull(page) ?: return@HorizontalPager
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val scale =
                                lerp(
                                    start = 0.85f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )
                            val alphaOffset =
                                lerp(
                                    start = 0.5f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )

                            Box(
                                modifier =
                                    Modifier
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = alphaOffset
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                val todaySource = "today_${show.id}"
                                Card(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(2f / 3f)
                                            .testTag("dashboard_show_card")
                                            .bounceClick {
                                                val direction =
                                                    Destinations.ShowDetail(
                                                        source = todaySource,
                                                        showId = show.showId.toString(),
                                                        showTitle = show.name,
                                                        showImageUrl = show.originalImage,
                                                        showBackgroundUrl = show.mediumImage,
                                                    )
                                                onNavigate(direction)
                                            },
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        AsyncImage(
                                            model =
                                                ImageRequest.Builder(LocalContext.current)
                                                    .data(show.originalImage ?: show.mediumImage)
                                                    .crossfade(true)
                                                    .build(),
                                            contentDescription = show.name,
                                            contentScale = ContentScale.Crop,
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .sharedBoundsIfAvailable(
                                                        key = SharedTransitionKeys.showHero(
                                                            showId = show.showId.toString(),
                                                            source = todaySource,
                                                        ),
                                                        clipShape = MaterialTheme.shapes.extraLarge,
                                                    ),
                                        )
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(160.dp)
                                                    .align(Alignment.BottomCenter)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)),
                                                        ),
                                                    ),
                                        )
                                        Text(
                                            text = show.name ?: "",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        EmptyState(
                            icon = Icons.Default.Tv,
                            title = stringResource(id = R.string.dashboard_no_tv_schedule),
                            message = stringResource(id = R.string.dashboard_no_tv_schedule_desc),
                            modifier = Modifier.fillMaxWidth().height(250.dp).padding(16.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    val isReducedMotion = LocalReducedMotion.current
                    AnimatedVisibility(
                        visible = !isTraktBannerDismissed,
                        enter = if (isReducedMotion) EnterTransition.None else fadeIn() + expandVertically(),
                        exit = if (isReducedMotion) ExitTransition.None else fadeOut() + shrinkVertically(),
                    ) {
                        Column {
                            GuestConnectTraktCard(
                                isCompactPane = isCompactPane,
                                onConnectClick = {
                                    val builder = CustomTabsIntent.Builder()
                                    val customTabsIntent = builder.build()
                                    customTabsIntent.launchUrl(context, Uri.parse(TraktConstants.TRAKT_AUTH_URL))
                                },
                                onDismissClick = viewModel::onDismissTraktBanner,
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }

                    Text(
                        text = stringResource(id = R.string.dashboard_most_anticipated),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    if (isLoadingMostAnticipated && mostAnticipatedShows.isNullOrEmpty()) {
                        ShimmerPosterCardRow()
                    } else if (!mostAnticipatedShows.isNullOrEmpty()) {
                        LazyRow {
                            items(mostAnticipatedShows.orEmpty()) { show ->
                                ListPosterCard(
                                    itemName = show.title,
                                    itemUrl = show.originalImageUrl ?: show.mediumImageUrl,
                                    modifier = Modifier.testTag("anticipated_show_card"),
                                    imageModifier =
                                        Modifier.sharedBoundsIfAvailable(
                                            key = SharedTransitionKeys.showHero(
                                                showId = show.tvMazeID?.toString(),
                                                traktId = show.traktID,
                                                imdbId = show.imdbID,
                                                source = "anticipated",
                                            ),
                                            clipShape = MaterialTheme.shapes.large,
                                        ),
                                    onClick = {
                                        val direction =
                                            Destinations.ShowDetail(
                                                source = "anticipated",
                                                showId = show.tvMazeID?.toString(),
                                                showTitle = show.title,
                                                showImageUrl = show.originalImageUrl,
                                                showBackgroundUrl = show.mediumImageUrl,
                                                imdbID = show.imdbID,
                                                isAuthorizedOnTrakt = traktAccessToken != null,
                                                showTraktId = show.traktID,
                                            )
                                        onNavigate(direction)
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            } else {
                // Up Next Section (Personal Watch Progress Backlog)
                item {
                    Text(
                        text = stringResource(id = R.string.dashboard_up_next_to_watch),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    if (isLoadingUpNext && upNextShows.isNullOrEmpty()) {
                        ShimmerAiringSoon()
                    } else if (upNextShows.isNullOrEmpty()) {
                        EmptyState(
                            icon = Icons.Default.CheckCircle,
                            title = stringResource(id = R.string.dashboard_up_next_empty),
                            message = stringResource(id = R.string.dashboard_up_next_empty_desc),
                            modifier = Modifier.fillMaxWidth().height(220.dp).padding(16.dp).testTag("up_next_empty_state"),
                        )
                    } else {
                        val pagerState = rememberPagerState(pageCount = { upNextShows.orEmpty().size })
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(upNextPageSize),
                            pageSpacing = 16.dp,
                            modifier = Modifier.fillMaxWidth().testTag("up_next_pager"),
                        ) { page ->
                            val item = upNextShows.orEmpty().getOrNull(page) ?: return@HorizontalPager
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val scale =
                                lerp(
                                    start = 0.85f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )
                            val alphaOffset =
                                lerp(
                                    start = 0.5f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )

                            val imdbId = item.show?.ids?.imdb
                            val traktId = item.show?.ids?.trakt
                            val season = item.episode?.season
                            val number = item.episode?.number
                            val uniqueKey = "$traktId-${season ?: 0}-${number ?: 0}"
                            val extractedInfo = traktId?.let { upNextImages[uniqueKey] }
                            val imageUrl = extractedInfo?.imageUrl
                            val tvmazeId = extractedInfo?.tvmazeId

                            val progressRibbon =
                                item.progress?.let { p ->
                                    if (p > 0f) "${p.toInt()}% completed" else null
                                }
                            val episodeInfoText =
                                "${stringResource(id = R.string.dashboard_season_episode, season ?: 0, number ?: 0)} • ${item.episode?.title ?: stringResource(id = R.string.dashboard_tba)}"

                            Box(
                                modifier =
                                    Modifier
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = alphaOffset
                                        }
                                        .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                UpNextLandscapeCard(
                                    showTitle = item.show?.title ?: "Unknown",
                                    episodeInfo = episodeInfoText,
                                    airDateRibbon = progressRibbon,
                                    progressPercentage = item.progress,
                                    imageUrl = imageUrl,
                                    modifier = Modifier.fillMaxWidth().testTag("up_next_card_$page"),
                                    imageModifier =
                                        Modifier.sharedBoundsIfAvailable(
                                            key = SharedTransitionKeys.episodeHero(
                                                showTraktId = traktId,
                                                showId = tvmazeId,
                                                seasonNumber = season ?: 0,
                                                episodeNumber = number ?: 0,
                                                source = "up_next",
                                            ),
                                            clipShape = RoundedCornerShape(12.dp),
                                        ),
                                    onCardClick = {
                                        val direction =
                                            Destinations.EpisodeDetail(
                                                showTraktId = traktId ?: 0,
                                                seasonNumber = season ?: 0,
                                                episodeNumber = number ?: 0,
                                                showTitle = item.show?.title,
                                                showId = tvmazeId,
                                                imdbID = imdbId,
                                                isAuthorizedOnTrakt = true,
                                                showImageUrl = imageUrl,
                                                episodeImageUrl = imageUrl,
                                                isWatched = false,
                                                source = "up_next",
                                            )
                                        onNavigate(direction)
                                    },
                                    onMarkAsWatchedClick = {
                                        viewModel.onMarkEpisodeWatched(
                                            showTvMazeId = tvmazeId,
                                            imdbId = imdbId,
                                            showTraktId = traktId,
                                            season = season ?: 0,
                                            number = number ?: 0,
                                            showTitle = item.show?.title,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Airing Soon Section
                item {
                    Text(
                        text = stringResource(id = R.string.dashboard_airing_soon),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    if (isLoadingAiringSoon && airingSoonShows.isNullOrEmpty()) {
                        ShimmerAiringSoon()
                    } else if (airingSoonShows.isNullOrEmpty()) {
                        EmptyState(
                            icon = Icons.Default.EventNote,
                            title = stringResource(id = R.string.dashboard_nothing_airing_soon),
                            message = stringResource(id = R.string.dashboard_nothing_airing_soon_desc),
                            modifier = Modifier.fillMaxWidth().height(250.dp).padding(16.dp),
                        )
                    } else {
                        val pagerState = rememberPagerState(pageCount = { airingSoonShows.orEmpty().size })
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(carouselPageSize),
                            pageSpacing = 16.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val showResponse = airingSoonShows.orEmpty().toList().getOrNull(page) ?: return@HorizontalPager
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val scale =
                                lerp(
                                    start = 0.85f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )
                            val alphaOffset =
                                lerp(
                                    start = 0.5f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )

                            val imdbId = showResponse.show?.ids?.imdb
                            val traktId = showResponse.show?.ids?.trakt
                            val season = showResponse.episode?.season
                            val number = showResponse.episode?.number
                            val uniqueKey = "$traktId-${season ?: 0}-${number ?: 0}"
                            val extractedInfo = traktId?.let { airingSoonImages[uniqueKey] }
                            val imageUrl = extractedInfo?.imageUrl
                            val tvmazeId = extractedInfo?.tvmazeId

                            val airDateTxt =
                                try {
                                    showResponse.first_aired?.let {
                                        val zonedDateTime = ZonedDateTime.parse(it, DateTimeFormatter.ISO_ZONED_DATE_TIME)
                                        val timeMillis = zonedDateTime.toInstant().toEpochMilli()
                                        DateUtils.getRelativeTimeSpanString(
                                            timeMillis,
                                            System.currentTimeMillis(),
                                            DateUtils.MINUTE_IN_MILLIS,
                                            DateUtils.FORMAT_ABBREV_RELATIVE,
                                        ).toString()
                                    } ?: "TBA"
                                } catch (e: Exception) {
                                    "TBA"
                                }

                            val episodeInfoText = "${stringResource(id = R.string.dashboard_season_episode, showResponse.episode?.season ?: 0, showResponse.episode?.number ?: 0)} • ${showResponse.episode?.title ?: stringResource(id = R.string.dashboard_tba)}"
                            val airingSoonSource =
                                "airing_soon_s${season ?: 0}_e${number ?: 0}_${showResponse.first_aired ?: page}"

                            Box(
                                modifier =
                                    Modifier
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = alphaOffset
                                        }
                                        .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                val isEpisodeMarkedWatched = markedEpisodeKeys.contains(uniqueKey)
                                UpNextEpisodeCard(
                                    showTitle = showResponse.show?.title ?: "Unknown",
                                    episodeInfo = episodeInfoText,
                                    airDateRibbon = airDateTxt,
                                    isWatched = isEpisodeMarkedWatched,
                                    imageUrl = imageUrl,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .testTag("airing_soon_card_$page"),
                                    imageModifier =
                                        Modifier.sharedBoundsIfAvailable(
                                            key = SharedTransitionKeys.showHero(
                                                showId = tvmazeId?.toString(),
                                                traktId = traktId,
                                                imdbId = imdbId,
                                                source = airingSoonSource,
                                            ),
                                            clipShape = RoundedCornerShape(12.dp),
                                        ),
                                    onCardClick = {
                                        val direction =
                                            Destinations.ShowDetail(
                                                source = airingSoonSource,
                                                showId = tvmazeId?.toString(),
                                                showTitle = showResponse.show?.title,
                                                showImageUrl = imageUrl,
                                                showBackgroundUrl = null,
                                                imdbID = imdbId,
                                                isAuthorizedOnTrakt = traktAccessToken != null,
                                                showTraktId = traktId,
                                            )
                                        onNavigate(direction)
                                    },
                                    onMarkAsWatchedClick = {
                                        if (traktAccessToken != null) {
                                            if (isEpisodeMarkedWatched && traktId != null) {
                                                viewModel.onUndoMarkEpisodeWatched(
                                                    MarkedEpisodeUndoEvent(
                                                        showTraktId = traktId,
                                                        showTitle = showResponse.show?.title,
                                                        season = season ?: 0,
                                                        number = number ?: 0,
                                                    ),
                                                )
                                            } else {
                                                viewModel.onMarkEpisodeWatched(
                                                    showTvMazeId = tvmazeId,
                                                    imdbId = imdbId,
                                                    showTraktId = traktId,
                                                    season = season ?: 0,
                                                    number = number ?: 0,
                                                    showTitle = showResponse.show?.title,
                                                )
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Recent Activity Section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.dashboard_recent_activity),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        TextButton(
                            onClick = { onNavigate(Destinations.WatchHistory) },
                            modifier = Modifier.testTag("recent_activity_see_all_button"),
                        ) {
                            Text(stringResource(id = R.string.dashboard_recent_activity_see_all))
                        }
                    }

                    if (isLoadingHistory && recentHistory.isNullOrEmpty()) {
                        ShimmerPosterCardRow()
                    } else if (recentHistory.isNullOrEmpty()) {
                        EmptyState(
                            icon = Icons.Default.History,
                            title = stringResource(id = R.string.dashboard_no_recent_activity),
                            message = stringResource(id = R.string.dashboard_no_recent_activity_desc),
                            modifier = Modifier.fillMaxWidth().height(250.dp).padding(16.dp),
                        )
                    }
                }

                if (!recentHistory.isNullOrEmpty()) {
                    item {
                        // Recent Activity Carousel
                        LazyRow(
                            contentPadding = PaddingValues(end = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        ) {
                            items(recentHistory.orEmpty().take(5)) { historyItem ->
                                val traktId = historyItem.show?.ids?.trakt
                                val imdbId = historyItem.show?.ids?.imdb
                                val season = historyItem.episode?.season
                                val number = historyItem.episode?.number
                                val uniqueKey = "$traktId-${season ?: 0}-${number ?: 0}"
                                val extractedInfo = traktId?.let { historyImages[uniqueKey] }
                                val imageUrl = extractedInfo?.imageUrl
                                val tvmazeId = extractedInfo?.tvmazeId

                                val recentActivitySource = "recent_activity_${historyItem.id ?: uniqueKey}"

                                Column(
                                    modifier =
                                        Modifier
                                            .width(160.dp)
                                            .bounceClick {
                                                val direction =
                                                    Destinations.EpisodeDetail(
                                                        showTraktId = traktId ?: 0,
                                                        seasonNumber = season ?: 0,
                                                        episodeNumber = number ?: 0,
                                                        showTitle = historyItem.show?.title,
                                                        showId = tvmazeId,
                                                        imdbID = imdbId,
                                                        isAuthorizedOnTrakt = true,
                                                        showImageUrl = imageUrl,
                                                        episodeImageUrl = imageUrl,
                                                        isWatched = true,
                                                        source = recentActivitySource,
                                                    )
                                                onNavigate(direction)
                                            },
                                ) {
                                    AsyncImage(
                                        model =
                                            ImageRequest.Builder(LocalContext.current)
                                                .data(imageUrl)
                                                .crossfade(true)
                                                .build(),
                                        contentDescription = historyItem.show?.title ?: stringResource(id = R.string.dashboard_show_poster_desc),
                                        contentScale = ContentScale.Crop,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(16f / 9f)
                                                .sharedBoundsIfAvailable(
                                                    key = SharedTransitionKeys.episodeHero(
                                                        showTraktId = traktId,
                                                        showId = tvmazeId,
                                                        seasonNumber = season ?: 0,
                                                        episodeNumber = number ?: 0,
                                                        source = recentActivitySource,
                                                    ),
                                                    clipShape = RoundedCornerShape(8.dp),
                                                )
                                                .clip(RoundedCornerShape(8.dp)),
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = historyItem.show?.title ?: "Unknown Show",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(id = R.string.dashboard_season_episode, historyItem.episode?.season ?: 0, historyItem.episode?.number ?: 0),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(id = R.string.dashboard_watched),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }

                // Recommended for You Section
                item {
                    Text(
                        text = stringResource(id = R.string.dashboard_recommended_for_you),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    if (isLoadingRecommendations && recommendedShows.isNullOrEmpty()) {
                        ShimmerRecommended()
                    } else if (recommendedShows.isNullOrEmpty()) {
                        EmptyState(
                            icon = Icons.Default.Star,
                            title = stringResource(id = R.string.dashboard_recommended_for_you),
                            message = stringResource(id = R.string.recommendations_empty_state_text),
                            modifier = Modifier.fillMaxWidth().height(220.dp).padding(16.dp).testTag("recommended_empty_state"),
                        )
                    } else {
                        val pagerState = rememberPagerState(pageCount = { recommendedShows.orEmpty().size })
                        HorizontalPager(
                            state = pagerState,
                            pageSize = PageSize.Fixed(carouselPageSize),
                            pageSpacing = 16.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) { page ->
                            val show = recommendedShows.orEmpty().getOrNull(page) ?: return@HorizontalPager
                            val pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                            val scale =
                                lerp(
                                    start = 0.85f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )
                            val alphaOffset =
                                lerp(
                                    start = 0.5f,
                                    stop = 1f,
                                    fraction = 1f - pageOffset.absoluteValue.coerceIn(0f, 1f),
                                )

                            val traktId = show.ids?.trakt
                            val imdbId = show.ids?.imdb
                            val extractedInfo = traktId?.let { recommendedShowsImages[it.toString()] }
                            val imageUrl = extractedInfo?.imageUrl
                            val tvmazeId = extractedInfo?.tvmazeId

                            Box(
                                modifier =
                                    Modifier
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = alphaOffset
                                        },
                                contentAlignment = Alignment.Center,
                            ) {
                                Card(
                                    shape = MaterialTheme.shapes.extraLarge,
                                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(2f / 3f)
                                            .testTag("recommended_card_$page")
                                            .bounceClick {
                                                val direction =
                                                    Destinations.ShowDetail(
                                                        source = "recommended",
                                                        showId = tvmazeId?.toString(),
                                                        showTitle = show.title,
                                                        showImageUrl = imageUrl,
                                                        showBackgroundUrl = null,
                                                        imdbID = imdbId,
                                                        isAuthorizedOnTrakt = true,
                                                        showTraktId = traktId,
                                                    )
                                                onNavigate(direction)
                                            },
                                ) {
                                    Box(modifier = Modifier.fillMaxSize()) {
                                        AsyncImage(
                                            model =
                                                ImageRequest.Builder(LocalContext.current)
                                                    .data(imageUrl)
                                                    .crossfade(true)
                                                    .build(),
                                            contentDescription = show.title ?: stringResource(id = R.string.dashboard_show_poster_desc),
                                            contentScale = ContentScale.Crop,
                                            modifier =
                                                Modifier
                                                    .fillMaxSize()
                                                    .sharedBoundsIfAvailable(
                                                        key = SharedTransitionKeys.showHero(
                                                            showId = tvmazeId?.toString(),
                                                            traktId = traktId,
                                                            imdbId = imdbId,
                                                            source = "recommended",
                                                        ),
                                                        clipShape = MaterialTheme.shapes.extraLarge,
                                                    ),
                                        )
                                        Box(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .height(160.dp)
                                                    .align(Alignment.BottomCenter)
                                                    .background(
                                                        Brush.verticalGradient(
                                                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.9f)),
                                                        ),
                                                    ),
                                        )
                                        Text(
                                            text = show.title ?: "",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier =
                                                Modifier
                                                    .align(Alignment.BottomStart)
                                                    .padding(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            if (!regionalTrendingShows.isNullOrEmpty()) {
                item {
                    Text(
                        text = stringResource(id = R.string.dashboard_trending_near_you),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    LazyRow {
                        items(regionalTrendingShows.orEmpty()) { show ->
                            val extractedInfo = show.traktID?.let { regionalTrendingShowsImages[it.toString()] }
                            val imageUrl = extractedInfo?.imageUrl ?: show.originalImageUrl ?: show.mediumImageUrl
                            val tvmazeId = extractedInfo?.tvmazeId ?: show.tvMazeID

                            ListPosterCard(
                                itemName = show.title,
                                itemUrl = imageUrl,
                                modifier = Modifier.testTag("regional_trending_show_card"),
                                imageModifier =
                                    Modifier.sharedBoundsIfAvailable(
                                        key = SharedTransitionKeys.showHero(
                                            showId = tvmazeId?.toString(),
                                            traktId = show.traktID,
                                            imdbId = show.imdbID,
                                            source = "trending_near_you",
                                        ),
                                        clipShape = MaterialTheme.shapes.large,
                                    ),
                                onClick = {
                                    val direction =
                                        Destinations.ShowDetail(
                                            source = "trending_near_you",
                                            showId = tvmazeId?.toString(),
                                            showTitle = show.title,
                                            showImageUrl = imageUrl,
                                            showBackgroundUrl = show.mediumImageUrl,
                                            imdbID = show.imdbID,
                                            isAuthorizedOnTrakt = traktAccessToken != null,
                                            showTraktId = show.traktID,
                                        )
                                    onNavigate(direction)
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = contentPadding.calculateBottomPadding() + 8.dp)
                    .testTag("dashboard_snackbar_host"),
        )
    }

    ReportDrawnWhen {
        (
            !todayShows.isNullOrEmpty() ||
                !airingSoonShows.isNullOrEmpty() ||
                !mostAnticipatedShows.isNullOrEmpty() ||
                !recentHistory.isNullOrEmpty() ||
                !recommendedShows.isNullOrEmpty() ||
                !regionalTrendingShows.isNullOrEmpty()
        ) || !isLoading
    }
}

@Composable
private fun GuestConnectTraktCard(
    isCompactPane: Boolean,
    onConnectClick: () -> Unit,
    onDismissClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("guest_connect_trakt_card"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(
                onClick = onDismissClick,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .testTag("dismiss_trakt_banner_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(id = R.string.dashboard_dismiss_connect_trakt),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.75f),
                )
            }
            Box(
                modifier = Modifier.fillMaxWidth().padding(if (isCompactPane) 16.dp else 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!isCompactPane) {
                        Icon(
                            imageVector = Icons.Default.AccountBox,
                            contentDescription = stringResource(id = R.string.dashboard_connect_trakt_desc),
                            modifier = Modifier.padding(bottom = 8.dp),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(
                        stringResource(id = R.string.dashboard_unlock_personal_tracker),
                        style = if (isCompactPane) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        stringResource(id = R.string.dashboard_connect_trakt_body),
                        style = if (isCompactPane) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
                    )
                    Button(onClick = onConnectClick) {
                        Text(stringResource(id = R.string.dashboard_connect_trakt_desc))
                    }
                }
            }
        }
    }
}
