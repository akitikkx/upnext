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

package com.theupnextapp.ui.explore

import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.components.PosterImage
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import com.theupnextapp.domain.TraktMostAnticipated
import com.theupnextapp.domain.TraktPopularShows
import com.theupnextapp.domain.TrendingShow
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import kotlinx.coroutines.ExperimentalCoroutinesApi

@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalCoroutinesApi
@ExperimentalMaterial3Api
@Composable
fun ExploreScreen(
    viewModel: ExploreViewModel = hiltViewModel(),
    onNavigate: (Destinations) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val popularShowsList by viewModel.popularShows.collectAsStateWithLifecycle()
    val trendingShowsList by viewModel.trendingShows.collectAsStateWithLifecycle()
    val mostAnticipatedShowsList by viewModel.mostAnticipatedShows.collectAsStateWithLifecycle()

    val isOverallLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isPullRefreshing by viewModel.isPullRefreshing.collectAsStateWithLifecycle()

    val onRefresh = {
        viewModel.checkAndRefreshAllExploreData(forceRefresh = true)
    }

    LaunchedEffect(Unit) {
        if (popularShowsList.isEmpty() && trendingShowsList.isEmpty() && mostAnticipatedShowsList.isEmpty()) {
            if (!isOverallLoading) {
                viewModel.checkAndRefreshAllExploreData(forceRefresh = false)
            }
        }
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val tabs =
        listOf(
            stringResource(id = R.string.title_trending_shows),
            stringResource(id = R.string.title_popular_shows),
            stringResource(id = R.string.title_anticipated_shows),
        )

    PullToRefreshBox(
        isRefreshing = isPullRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        Surface(modifier = Modifier.fillMaxSize()) {
            val currentList =
                when (selectedTabIndex) {
                    0 -> trendingShowsList
                    1 -> popularShowsList
                    2 -> mostAnticipatedShowsList
                    else -> emptyList<Any>()
                }

            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = contentPadding.calculateTopPadding()),
            ) {
                ScrollableTabRow(
                    selectedTabIndex = selectedTabIndex,
                    edgePadding = 16.dp,
                    containerColor = MaterialTheme.colorScheme.surface,
                    divider = {},
                ) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTabIndex == index,
                            onClick = { selectedTabIndex = index },
                            text = {
                                Text(
                                    text = title.uppercase(),
                                    fontWeight = if (selectedTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                )
                            },
                        )
                    }
                }

                if (isOverallLoading && !isPullRefreshing && currentList.isEmpty()) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                val isReducedMotion = LocalReducedMotion.current
                AnimatedContent(
                    targetState = selectedTabIndex,
                    transitionSpec = {
                        val enterDuration = if (isReducedMotion) 120 else 240
                        val exitDuration = if (isReducedMotion) 100 else 160
                        fadeIn(animationSpec = tween(durationMillis = enterDuration)) togetherWith
                            fadeOut(animationSpec = tween(durationMillis = exitDuration))
                    },
                    label = "ExploreTabContent",
                ) { tabIndex ->
                    val tabList =
                        when (tabIndex) {
                            0 -> trendingShowsList
                            1 -> popularShowsList
                            2 -> mostAnticipatedShowsList
                            else -> emptyList<Any>()
                        }
                    val tabSource = tabs[tabIndex].lowercase()

                    if (tabList.isEmpty() && !isOverallLoading) {
                        ExploreEmptyState(
                            modifier = Modifier.fillMaxSize(),
                            onRetry = onRefresh,
                        )
                    } else {
                        LazyColumn(
                            modifier =
                                Modifier
                                    .fillMaxSize()
                                    .testTag("explore_grid"),
                            contentPadding =
                                PaddingValues(
                                    start = 16.dp + contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                                    end = 16.dp + contentPadding.calculateEndPadding(LocalLayoutDirection.current),
                                    top = 16.dp,
                                    bottom = 16.dp + contentPadding.calculateBottomPadding(),
                                ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (tabList.isNotEmpty()) {
                                val heroShow = tabList.first()
                                val heroSource = "${tabSource}_hero"
                                item {
                                    FeaturedShowHero(
                                        item = heroShow,
                                        categoryName = tabs[tabIndex].uppercase(),
                                        source = heroSource,
                                        onClick = {
                                            val details = extractShowDetails(heroShow)
                                            viewModel.onShowClicked(
                                                title = details.title,
                                                source = tabSource,
                                                traktId = details.traktId,
                                            )
                                            navigateToShowDetails(heroShow, heroSource, onNavigate)
                                        },
                                    )
                                }
                            }

                            if (tabList.size > 1) {
                                item {
                                    val bentoItems = tabList.drop(1).take(5)
                                    val bentoSource = "${tabSource}_bento"
                                    BentoBoxGrid(
                                        items = bentoItems,
                                        source = bentoSource,
                                        onNavigate = onNavigate,
                                        onShowClicked = { item ->
                                            val details = extractShowDetails(item)
                                            viewModel.onShowClicked(
                                                title = details.title,
                                                source = tabSource,
                                                traktId = details.traktId,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    ReportDrawnWhen {
        trendingShowsList.isNotEmpty() ||
            popularShowsList.isNotEmpty() ||
            mostAnticipatedShowsList.isNotEmpty() ||
            !isOverallLoading
    }
}

@Composable
private fun BentoBoxGrid(
    items: List<Any>,
    source: String,
    onNavigate: (Destinations) -> Unit,
    onShowClicked: (Any) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (items.size >= 2) {
            // Row 1: Two portrait squares
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BentoCard(
                    item = items[0],
                    source = source,
                    onClick = {
                        onShowClicked(items[0])
                        navigateToShowDetails(items[0], source, onNavigate)
                    },
                    modifier = Modifier.weight(1f).height(220.dp),
                )
                BentoCard(
                    item = items[1],
                    source = source,
                    onClick = {
                        onShowClicked(items[1])
                        navigateToShowDetails(items[1], source, onNavigate)
                    },
                    modifier = Modifier.weight(1f).height(220.dp),
                )
            }
        } else if (items.size == 1) {
            BentoCard(
                item = items[0],
                source = source,
                onClick = {
                    onShowClicked(items[0])
                    navigateToShowDetails(items[0], source, onNavigate)
                },
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
        }

        if (items.size >= 3) {
            // Row 2: One wide rectangle
            BentoCard(
                item = items[2],
                source = source,
                onClick = {
                    onShowClicked(items[2])
                    navigateToShowDetails(items[2], source, onNavigate)
                },
                modifier = Modifier.fillMaxWidth().height(160.dp),
            )
        }

        if (items.size >= 5) {
            // Row 3: Two portrait squares
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BentoCard(
                    item = items[3],
                    source = source,
                    onClick = {
                        onShowClicked(items[3])
                        navigateToShowDetails(items[3], source, onNavigate)
                    },
                    modifier = Modifier.weight(1f).height(220.dp),
                )
                BentoCard(
                    item = items[4],
                    source = source,
                    onClick = {
                        onShowClicked(items[4])
                        navigateToShowDetails(items[4], source, onNavigate)
                    },
                    modifier = Modifier.weight(1f).height(220.dp),
                )
            }
        } else if (items.size == 4) {
            BentoCard(
                item = items[3],
                source = source,
                onClick = {
                    onShowClicked(items[3])
                    navigateToShowDetails(items[3], source, onNavigate)
                },
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BentoCard(
    item: Any,
    source: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val details = extractShowDetails(item)
    val heroKey =
        SharedTransitionKeys.showHero(
            showId = details.tvMazeId?.toString(),
            traktId = details.traktId,
            imdbId = details.imdbId,
            source = source,
        )

    Card(
        shape = MaterialTheme.shapes.large,
        modifier = modifier.bounceClick(onClick = onClick).testTag("explore_bento_card"),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!details.imageUrl.isNullOrEmpty()) {
                PosterImage(
                    url = details.imageUrl,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .sharedBoundsIfAvailable(
                                key = heroKey,
                                clipShape = MaterialTheme.shapes.large,
                            ),
                    height = Dp.Unspecified,
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)),
                                startY = 150f,
                            ),
                        ),
            )
            Text(
                text = details.title ?: "",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FeaturedShowHero(
    item: Any,
    categoryName: String,
    source: String,
    onClick: () -> Unit,
) {
    val details = extractShowDetails(item)
    val heroKey =
        SharedTransitionKeys.showHero(
            showId = details.tvMazeId?.toString(),
            traktId = details.traktId,
            imdbId = details.imdbId,
            source = source,
        )

    Card(
        shape = MaterialTheme.shapes.extraLarge,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(280.dp)
                .testTag("explore_hero_card")
                .bounceClick(onClick = onClick),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!details.imageUrl.isNullOrEmpty()) {
                PosterImage(
                    url = details.imageUrl,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .sharedBoundsIfAvailable(
                                key = heroKey,
                                clipShape = MaterialTheme.shapes.extraLarge,
                            ),
                    height = Dp.Unspecified,
                )
            }
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.95f)),
                                startY = 200f,
                            ),
                        ),
            )
            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp),
                ) {
                    Text(
                        text = categoryName,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                Text(
                    text = "TOP PICK",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                Text(
                    text = details.title ?: "Unknown",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
    }
}

private fun navigateToShowDetails(
    item: Any,
    source: String,
    onNavigate: (Destinations) -> Unit,
) {
    val match =
        when (item) {
            is TrendingShow ->
                listOf(
                    item.title,
                    item.originalImageUrl,
                    item.mediumImageUrl,
                    item.tvMazeID,
                    item.imdbID,
                    if (item.providerId == "trakt") item.id else null,
                )
            is TraktPopularShows -> listOf(item.title, item.originalImageUrl, item.mediumImageUrl, item.tvMazeID, item.imdbID, item.traktID)
            is TraktMostAnticipated ->
                listOf(
                    item.title,
                    item.originalImageUrl,
                    item.mediumImageUrl,
                    item.tvMazeID,
                    item.imdbID,
                    item.traktID,
                )
            else -> listOf(null, null, null, null, null, null)
        }

    val title = match[0] as? String
    val originalImageUrl = match[1] as? String
    val mediumImageUrl = match[2] as? String
    val tvMazeID = match[3] as? Int
    val imdbID = match[4] as? String
    val traktID = match[5] as? Int

    onNavigate(
        Destinations.ShowDetail(
            source = source,
            showId = (tvMazeID as? Int)?.toString(),
            showTitle = title as? String,
            showImageUrl = originalImageUrl as? String,
            showBackgroundUrl = mediumImageUrl as? String,
            imdbID = imdbID as? String,
            isAuthorizedOnTrakt = null,
            showTraktId = traktID as? Int,
        ),
    )
}

private data class ExtractedShowDetails(
    val title: String?,
    val traktId: Int?,
    val tvMazeId: Int?,
    val imdbId: String?,
    val imageUrl: String?,
)

private fun extractShowDetails(item: Any): ExtractedShowDetails =
    when (item) {
        is TrendingShow ->
            ExtractedShowDetails(
                title = item.title,
                traktId = if (item.providerId == "trakt") item.id else null,
                tvMazeId = item.tvMazeID,
                imdbId = item.imdbID,
                imageUrl = item.originalImageUrl ?: item.mediumImageUrl,
            )
        is TraktPopularShows ->
            ExtractedShowDetails(
                title = item.title,
                traktId = item.traktID,
                tvMazeId = item.tvMazeID,
                imdbId = item.imdbID,
                imageUrl = item.originalImageUrl ?: item.mediumImageUrl,
            )
        is TraktMostAnticipated ->
            ExtractedShowDetails(
                title = item.title,
                traktId = item.traktID,
                tvMazeId = item.tvMazeID,
                imdbId = item.imdbID,
                imageUrl = item.originalImageUrl ?: item.mediumImageUrl,
            )
        else -> ExtractedShowDetails(null, null, null, null, null)
    }

@Composable
private fun ExploreEmptyState(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Tv,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = R.string.explore_empty_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.explore_empty_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.explore_empty_retry_button))
            }
        }
    }
}
