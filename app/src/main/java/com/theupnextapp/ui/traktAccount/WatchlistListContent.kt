/*
 * MIT License
 *
 * Copyright (c) 2022 Ahmed Tikiwa
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */

package com.theupnextapp.ui.traktAccount

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ImageNotSupported
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.components.SectionHeadingText
import com.theupnextapp.core.designsystem.ui.components.ShimmerSeasonEpisodes
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick
import com.theupnextapp.core.designsystem.ui.modifiers.bounceScale
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.domain.TraktUserListItem
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongMethod")
@Composable
fun WatchlistListContent(
    watchlistItems: List<TraktUserListItem>,
    watchlistSearchQuery: String,
    watchlistSortOption: WatchlistSortOption,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (WatchlistSortOption) -> Unit,
    modifier: Modifier = Modifier,
    lazyListState: LazyListState = rememberLazyListState(),
    statusFilter: String? = null,
    availableStatuses: List<String> = emptyList(),
    totalWatchlistCount: Int = 0,
    userCustomLists: List<TraktUserList> = emptyList(),
    selectedListTraktId: Int? = null,
    onSelectList: (Int?) -> Unit = {},
    onCreateCustomListClick: (() -> Unit)? = null,
    onDeleteCustomListClick: ((TraktUserList) -> Unit)? = null,
    isLoading: Boolean = false,
    isPullRefreshing: Boolean = false,
    onStatusFilterChange: (String?) -> Unit = {},
    header: @Composable () -> Unit = {},
    onItemClick: (item: TraktUserListItem) -> Unit,
    onRemoveItem: (item: TraktUserListItem) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val coroutineScope = rememberCoroutineScope()
    val listSource = selectedListTraktId?.let { "custom_list_$it" } ?: "watchlists"
    val showScrollToTop by remember {
        derivedStateOf {
            lazyListState.firstVisibleItemIndex > 5
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxHeight().widthIn(max = 600.dp).testTag("watchlist_column"),
            state = lazyListState,
            contentPadding = PaddingValues(
                start = contentPadding.calculateStartPadding(LocalLayoutDirection.current),
                end = contentPadding.calculateEndPadding(LocalLayoutDirection.current),
                top = contentPadding.calculateTopPadding(),
                bottom = contentPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                header()
            }

            item {
                WatchlistHeaderControls(
                    userCustomLists = userCustomLists,
                    selectedListTraktId = selectedListTraktId,
                    onSelectList = onSelectList,
                    onCreateCustomListClick = onCreateCustomListClick,
                    onDeleteCustomListClick = onDeleteCustomListClick,
                    watchlistItemsSize = watchlistItems.size,
                    totalWatchlistCount = totalWatchlistCount,
                    watchlistSearchQuery = watchlistSearchQuery,
                    onSearchQueryChange = onSearchQueryChange,
                    watchlistSortOption = watchlistSortOption,
                    onSortOptionChange = onSortOptionChange,
                    availableStatuses = availableStatuses,
                    statusFilter = statusFilter,
                    onStatusFilterChange = onStatusFilterChange,
                )
            }

            if (watchlistItems.isEmpty()) {
                item {
                    if (isLoading && !isPullRefreshing) {
                        ShimmerSeasonEpisodes(modifier = Modifier.padding(top = 32.dp))
                    } else {
                        val selectedCustomList = userCustomLists.find { it.traktId == selectedListTraktId }
                        if (selectedCustomList != null) {
                            EmptyCustomListContent(
                                customList = selectedCustomList,
                                onDeleteClick = onDeleteCustomListClick?.let { callback -> { callback(selectedCustomList) } },
                            )
                        } else {
                            EmptyWatchlistContent()
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = watchlistItems,
                    key = { _, item -> "${selectedListTraktId ?: "watchlist"}_${item.traktID ?: item.id ?: item.hashCode()}" },
                ) { index, watchlistItem ->
                    val dismissState =
                        rememberSwipeToDismissBoxState(
                            confirmValueChange = { dismissValue ->
                                if (dismissValue == SwipeToDismissBoxValue.EndToStart || dismissValue == SwipeToDismissBoxValue.StartToEnd) {
                                    onRemoveItem(watchlistItem)
                                    true
                                } else {
                                    false
                                }
                            },
                        )

                    // Educational Peek Animation for the first item
                    val peekDelayMillis = 800L
                    val peekSlideOffset = -80f
                    val peekReturnDelayMillis = 600L
                    var peekOffset by remember { mutableFloatStateOf(0f) }
                    val animatedPeekOffset by animateFloatAsState(
                        targetValue = peekOffset,
                        animationSpec = tween(durationMillis = 400),
                        label = "peekAnimation",
                    )

                    if (index == 0) {
                        LaunchedEffect(selectedListTraktId) {
                            delay(peekDelayMillis)
                            peekOffset = peekSlideOffset // Slide left
                            delay(peekReturnDelayMillis)
                            peekOffset = 0f // Slide back
                        }
                    }

                    SwipeToDismissBox(
                        modifier = Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp),
                        state = dismissState,
                        backgroundContent = {
                            val isPeeking = animatedPeekOffset < -10f
                            val color =
                                when {
                                    dismissState.targetValue != SwipeToDismissBoxValue.Settled -> MaterialTheme.colorScheme.error
                                    isPeeking -> MaterialTheme.colorScheme.error
                                    else -> Color.Transparent
                                }
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(color)
                                        .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                if (dismissState.targetValue != SwipeToDismissBoxValue.Settled || isPeeking) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = stringResource(id = R.string.watchlist_remove_content_desc),
                                        tint = MaterialTheme.colorScheme.onError,
                                    )
                                }
                            }
                        },
                    ) {
                        Box(modifier = Modifier.offset(x = animatedPeekOffset.dp)) {
                            WatchlistListItemCard(
                                item = watchlistItem,
                                source = listSource,
                                onClick = { onItemClick(watchlistItem) },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(80.dp + contentPadding.calculateBottomPadding())) }
        }

        AnimatedVisibility(
            visible = showScrollToTop,
            enter = fadeIn() + scaleIn(initialScale = 0.8f),
            exit = fadeOut() + scaleOut(targetScale = 0.8f),
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(24.dp),
        ) {
            FloatingActionButton(
                onClick = {
                    coroutineScope.launch {
                        lazyListState.animateScrollToItem(0)
                    }
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowUpward,
                    contentDescription = stringResource(id = R.string.scroll_to_top),
                )
            }
        }
    }
}

@Composable
private fun EmptyCustomListContent(
    customList: TraktUserList,
    onDeleteClick: (() -> Unit)?,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .testTag("empty_custom_list_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(id = R.string.custom_lists_empty_title, customList.name),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(id = R.string.custom_lists_empty_message),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (onDeleteClick != null) {
            OutlinedButton(
                onClick = onDeleteClick,
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                modifier =
                    Modifier
                        .height(48.dp)
                        .testTag("empty_custom_list_delete_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.custom_lists_delete_button))
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun WatchlistHeaderControls(
    userCustomLists: List<TraktUserList>,
    selectedListTraktId: Int?,
    onSelectList: (Int?) -> Unit,
    onCreateCustomListClick: (() -> Unit)?,
    onDeleteCustomListClick: ((TraktUserList) -> Unit)?,
    watchlistItemsSize: Int,
    totalWatchlistCount: Int,
    watchlistSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    watchlistSortOption: WatchlistSortOption,
    onSortOptionChange: (WatchlistSortOption) -> Unit,
    availableStatuses: List<String>,
    statusFilter: String?,
    onStatusFilterChange: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isSearchVisible by remember { mutableStateOf(false) }
    var isSortMenuExpanded by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val currentCustomList = userCustomLists.find { it.traktId == selectedListTraktId }
    val currentListTitle = currentCustomList?.name ?: stringResource(id = R.string.title_favorites_list)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
    ) {
        if (userCustomLists.isNotEmpty() || onCreateCustomListClick != null) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = selectedListTraktId == null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectList(null)
                    },
                    label = { Text(stringResource(id = R.string.title_favorites_list)) },
                    modifier = Modifier.bounceScale(),
                )
                userCustomLists.forEach { customList ->
                    FilterChip(
                        selected = selectedListTraktId == customList.traktId,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectList(customList.traktId)
                        },
                        label = {
                            val count = customList.itemCount
                            val chipText = if (count > 0) "${customList.name} ($count)" else customList.name
                            Text(chipText)
                        },
                        modifier = Modifier.bounceScale(),
                    )
                }
                if (onCreateCustomListClick != null) {
                    AssistChip(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCreateCustomListClick()
                        },
                        label = { Text(stringResource(id = R.string.custom_lists_new_list_button)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        modifier = Modifier.testTag("create_custom_list_chip"),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SectionHeadingText(
                modifier = Modifier.weight(1f),
                text =
                    if (statusFilter != null || watchlistSearchQuery.isNotBlank()) {
                        "$currentListTitle ($watchlistItemsSize of $totalWatchlistCount)"
                    } else {
                        currentListTitle
                    },
            )
            Row(modifier = Modifier.padding(end = 16.dp)) {
                if (currentCustomList != null && onDeleteCustomListClick != null) {
                    IconButton(
                        onClick = { onDeleteCustomListClick(currentCustomList) },
                        modifier = Modifier.testTag("delete_custom_list_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(id = R.string.custom_lists_delete_button),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                IconButton(onClick = { isSearchVisible = !isSearchVisible }) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search Watchlist",
                    )
                }
                Box {
                    IconButton(onClick = { isSortMenuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Sort/Filter Watchlist",
                        )
                    }
                    DropdownMenu(
                        expanded = isSortMenuExpanded,
                        onDismissRequest = { isSortMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(id = R.string.watchlist_sort_recently_added),
                                    fontWeight = if (watchlistSortOption == WatchlistSortOption.ADDED) FontWeight.Bold else null,
                                )
                            },
                            onClick = {
                                onSortOptionChange(WatchlistSortOption.ADDED)
                                isSortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(id = R.string.watchlist_sort_title),
                                    fontWeight = if (watchlistSortOption == WatchlistSortOption.TITLE) FontWeight.Bold else null,
                                )
                            },
                            onClick = {
                                onSortOptionChange(WatchlistSortOption.TITLE)
                                isSortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(id = R.string.watchlist_sort_release_year),
                                    fontWeight = if (watchlistSortOption == WatchlistSortOption.RELEASE_YEAR) FontWeight.Bold else null,
                                )
                            },
                            onClick = {
                                onSortOptionChange(WatchlistSortOption.RELEASE_YEAR)
                                isSortMenuExpanded = false
                            },
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    stringResource(id = R.string.watchlist_sort_rating),
                                    fontWeight = if (watchlistSortOption == WatchlistSortOption.RATING) FontWeight.Bold else null,
                                )
                            },
                            onClick = {
                                onSortOptionChange(WatchlistSortOption.RATING)
                                isSortMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }
        val descriptionText =
            when {
                currentCustomList != null -> {
                    val customDesc =
                        currentCustomList.description?.takeIf { it.isNotBlank() }
                            ?: stringResource(id = R.string.trakt_custom_list_default_description)
                    "$customDesc\n${stringResource(id = R.string.custom_lists_swipe_hint)}"
                }
                else -> stringResource(id = R.string.watchlist_description)
            }
        Text(
            text = descriptionText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 8.dp),
        )

        AnimatedVisibility(visible = isSearchVisible) {
            OutlinedTextField(
                value = watchlistSearchQuery,
                onValueChange = onSearchQueryChange,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 12.dp),
                placeholder = { Text(stringResource(id = R.string.watchlist_search_placeholder)) },
                singleLine = true,
                trailingIcon = {
                    if (watchlistSearchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear Search")
                        }
                    }
                },
            )
        }

        // Status filter chips
        if (availableStatuses.isNotEmpty()) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(top = 8.dp)
                        .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onStatusFilterChange(null)
                    },
                    label = { Text(stringResource(id = R.string.watchlist_filter_all)) },
                    modifier = Modifier.bounceScale(),
                )
                availableStatuses.forEach { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStatusFilterChange(
                                if (statusFilter == status) null else status,
                            )
                        },
                        label = { Text(getLocalizedStatus(status)) },
                        modifier = Modifier.bounceScale(),
                    )
                }
            }
        }
    }
}

@Composable
fun WatchlistListItemCard(
    item: TraktUserListItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    source: String = "watchlists",
) {
    Card(
        modifier =
            modifier
                .fillMaxWidth()
                .height(140.dp)
                .minimumInteractiveComponentSize()
                .bounceClick(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Poster Image
            Box(
                modifier =
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(2f / 3f)
                        .sharedBoundsIfAvailable(
                            key = SharedTransitionKeys.showHero(
                                showId = item.tvMazeID?.toString(),
                                traktId = item.traktID,
                                imdbId = item.imdbID,
                                source = source,
                            ),
                            clipShape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
                        )
                        .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                        .background(Color.DarkGray),
            ) {
                if (item.originalImageUrl != null) {
                    AsyncImage(
                        model =
                            ImageRequest.Builder(LocalContext.current)
                                .data(item.originalImageUrl)
                                .crossfade(true)
                                .build(),
                        contentDescription = item.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.ImageNotSupported,
                        contentDescription = stringResource(id = R.string.watchlist_no_image_content_desc),
                        modifier =
                            Modifier
                                .align(Alignment.Center)
                                .size(32.dp),
                        tint = Color.LightGray,
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Show Details
            Column(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = item.title ?: stringResource(id = R.string.title_unknown),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(4.dp))

                val yearText = if (item.year != null && item.year != "0") item.year.toString() else ""
                val networkText = item.network ?: ""

                val topMeta = listOf(yearText, networkText).filter { it.isNotEmpty() }.joinToString(" • ")
                if (topMeta.isNotEmpty()) {
                    Text(
                        text = topMeta,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                val statusText = getLocalizedStatus(item.status)
                val rating = item.rating
                val ratingText = if (rating != null && rating > 0.0) String.format(Locale.getDefault(), "★ %.1f", rating) else ""

                val bottomMeta = listOf(statusText, ratingText).filter { it.isNotEmpty() }.joinToString(" • ")
                if (bottomMeta.isNotEmpty()) {
                    Text(
                        text = bottomMeta,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun getLocalizedStatus(status: String?): String {
    if (status == null) return ""
    return when (status.lowercase(Locale.ROOT)) {
        "returning series" -> stringResource(R.string.status_returning_series)
        "in production" -> stringResource(R.string.status_in_production)
        "planned" -> stringResource(R.string.status_planned)
        "canceled" -> stringResource(R.string.status_canceled)
        "ended" -> stringResource(R.string.status_ended)
        else -> status
    }
}
