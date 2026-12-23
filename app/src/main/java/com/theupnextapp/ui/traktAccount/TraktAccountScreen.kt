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

package com.theupnextapp.ui.traktAccount

import android.content.Context
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator // Changed from Linear
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.components.ShimmerSeasonEpisodes
import com.theupnextapp.domain.TraktAuthState
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.domain.TraktUserListItem
import com.theupnextapp.navigation.Destinations
import com.theupnextapp.ui.components.CreateCustomListDialog
import com.theupnextapp.ui.components.DeleteCustomListDialog
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3WindowSizeClassApi::class,
    ExperimentalFoundationApi::class,
    ExperimentalAnimationApi::class,
    ExperimentalComposeUiApi::class,
    ExperimentalCoroutinesApi::class,
)
@Composable
fun TraktAccountScreen(
    viewModel: TraktAccountViewModel = hiltViewModel(),
    onNavigate: (Destinations) -> Unit,
    code: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    val watchlistLazyListState = rememberLazyListState()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val traktAuthState by viewModel.traktAuthState.collectAsStateWithLifecycle()
    val isAuthorizedOnTrakt by viewModel.isAuthorizedOnTrakt.collectAsStateWithLifecycle()
    val watchlistShowsList by viewModel.watchlistShows.collectAsStateWithLifecycle()
    val isLoadingConnection by viewModel.isLoadingConnection.collectAsStateWithLifecycle()
    val isLoadingWatchlists by viewModel.isLoadingWatchlistShows.collectAsStateWithLifecycle()
    val watchlistShowsError by viewModel.watchlistShowsError.collectAsStateWithLifecycle()
    val isWatchlistShowsEmpty by viewModel.watchlistShowsEmpty.collectAsStateWithLifecycle()
    val watchlistSearchQuery by viewModel.watchlistSearchQuery.collectAsStateWithLifecycle()
    val watchlistSortOption by viewModel.watchlistSortOption.collectAsStateWithLifecycle()
    val watchlistStatusFilter by viewModel.watchlistStatusFilter.collectAsStateWithLifecycle()
    val availableStatuses by viewModel.availableStatuses.collectAsStateWithLifecycle()
    val totalWatchlistCount by viewModel.totalWatchlistCount.collectAsStateWithLifecycle()
    val userCustomLists by viewModel.userCustomLists.collectAsStateWithLifecycle()
    val selectedListTraktId by viewModel.selectedListTraktId.collectAsStateWithLifecycle()
    val isPullRefreshing by viewModel.isPullRefreshing.collectAsStateWithLifecycle()
    val isCreatingCustomList by viewModel.isCreatingCustomList.collectAsStateWithLifecycle()
    val isDeletingCustomList by viewModel.isDeletingCustomList.collectAsStateWithLifecycle()
    val customListFeedback by viewModel.customListFeedback.collectAsStateWithLifecycle()
    var showCreateListDialog by rememberSaveable { mutableStateOf(false) }
    var listPendingDelete by remember { mutableStateOf<TraktUserList?>(null) }

    val onRefreshWatchlist = {
        viewModel.onRefreshWatchlist()
    }

    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.onSilentRefreshWatchlist()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel, context) {
        viewModel.openCustomTab.collect { url ->
            launchCustomTab(context, url)
        }
    }

    // Handle deep link code for authorization
    LaunchedEffect(key1 = code, key2 = isAuthorizedOnTrakt) {
        if (!code.isNullOrEmpty() && !isAuthorizedOnTrakt) {
            viewModel.onCodeReceived(code)
        }
    }

    TraktAccountSnackbarEffects(
        connectionError = uiState.connectionError,
        disconnectionError = uiState.disconnectionError,
        watchlistShowsError = watchlistShowsError,
        customListFeedback = customListFeedback,
        snackbarHostState = snackbarHostState,
        onClearConnectionError = viewModel::clearConnectionError,
        onClearDisconnectionError = viewModel::clearDisconnectionError,
        onClearCustomListFeedback = viewModel::clearCustomListFeedback,
    )

    Scaffold(
        topBar = {}, // Empty TopAppBar as MainScreen handles the title
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.fillMaxSize(),
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            AccountContent(
                traktAuthState = traktAuthState,
                watchlistShowsList = watchlistShowsList,
                isWatchlistShowsEmpty = isWatchlistShowsEmpty,
                isLoadingConnection = isLoadingConnection,
                isLoadingWatchlists = isLoadingWatchlists,
                isPullRefreshing = isPullRefreshing,
                isDisconnecting = uiState.isDisconnecting,
                watchlistSearchQuery = watchlistSearchQuery,
                watchlistSortOption = watchlistSortOption,
                watchlistLazyListState = watchlistLazyListState,
                onSearchQueryChange = viewModel::onSearchQueryChange,
                onSortOptionChange = viewModel::onSortOptionChange,
                watchlistStatusFilter = watchlistStatusFilter,
                availableStatuses = availableStatuses,
                totalWatchlistCount = totalWatchlistCount,
                userCustomLists = userCustomLists,
                selectedListTraktId = selectedListTraktId,
                onSelectList = viewModel::onSelectList,
                onCreateCustomListClick = { showCreateListDialog = true },
                onDeleteCustomListClick = { listPendingDelete = it },
                onStatusFilterChange = viewModel::onStatusFilterChange,
                onRefreshWatchlist = onRefreshWatchlist,
                contentPadding = contentPadding,
                onConnectToTraktClick = {
                    viewModel.onConnectToTraktClick()
                },
                onWatchlistClick = { item ->
                    val listSource = selectedListTraktId?.let { "custom_list_$it" } ?: "watchlists"
                    onNavigate(
                        Destinations.ShowDetail(
                            source = listSource,
                            showId = item.tvMazeID?.toString(),
                            showTitle = item.title,
                            showImageUrl = item.originalImageUrl,
                            showBackgroundUrl = item.mediumImageUrl,
                            imdbID = item.imdbID,
                            isAuthorizedOnTrakt = null,
                            showTraktId = item.traktID,
                        ),
                    )
                },
                onWatchHistoryClick = { onNavigate(Destinations.WatchHistory) },
                onWatchStatsClick = { onNavigate(Destinations.Stats) },
                onRemoveItem = { item ->
                    item.traktID?.let { traktId ->
                        viewModel.onRemoveFromWatchlistClick(traktId)
                    }
                },
                onLogoutClick = { viewModel.onDisconnectFromTraktClick() },
            )

            TraktAccountDialogs(
                confirmDisconnectFromTrakt = uiState.confirmDisconnectFromTrakt,
                onDisconnectDismissed = { viewModel.onDisconnectFromTraktRefused() },
                onDisconnectConfirmed = { viewModel.onDisconnectConfirm() },
                showCreateListDialog = showCreateListDialog,
                isCreatingCustomList = isCreatingCustomList,
                onDismissCreateList = { showCreateListDialog = false },
                onCreateCustomList = { name, description, privacy ->
                    showCreateListDialog = false
                    viewModel.onCreateCustomList(
                        name = name,
                        description = description,
                        privacy = privacy,
                    )
                },
                listPendingDelete = listPendingDelete,
                isDeletingCustomList = isDeletingCustomList,
                onDismissDeleteList = { listPendingDelete = null },
                onConfirmDeleteList = { traktId ->
                    viewModel.onDeleteCustomList(traktId)
                    listPendingDelete = null
                },
            )
        }
    }
}

@Composable
private fun TraktAccountSnackbarEffects(
    connectionError: String?,
    disconnectionError: String?,
    watchlistShowsError: String?,
    customListFeedback: String?,
    snackbarHostState: SnackbarHostState,
    onClearConnectionError: () -> Unit,
    onClearDisconnectionError: () -> Unit,
    onClearCustomListFeedback: () -> Unit,
) {
    LaunchedEffect(connectionError) {
        connectionError?.let { error ->
            snackbarHostState.showSnackbar(message = error, duration = SnackbarDuration.Long)
            onClearConnectionError()
        }
    }
    LaunchedEffect(disconnectionError) {
        disconnectionError?.let { error ->
            snackbarHostState.showSnackbar(message = error, duration = SnackbarDuration.Long)
            onClearDisconnectionError()
        }
    }
    LaunchedEffect(watchlistShowsError) {
        watchlistShowsError?.let { error ->
            snackbarHostState.showSnackbar(
                message = "Error loading watchlists: $error",
                duration = SnackbarDuration.Long,
            )
        }
    }
    LaunchedEffect(customListFeedback) {
        customListFeedback?.let { message ->
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
            onClearCustomListFeedback()
        }
    }
}

@Composable
private fun TraktAccountDialogs(
    confirmDisconnectFromTrakt: Boolean,
    onDisconnectDismissed: () -> Unit,
    onDisconnectConfirmed: () -> Unit,
    showCreateListDialog: Boolean,
    isCreatingCustomList: Boolean,
    onDismissCreateList: () -> Unit,
    onCreateCustomList: (name: String, description: String?, privacy: String) -> Unit,
    listPendingDelete: TraktUserList?,
    isDeletingCustomList: Boolean,
    onDismissDeleteList: () -> Unit,
    onConfirmDeleteList: (Int) -> Unit,
) {
    if (confirmDisconnectFromTrakt) {
        DisconnectTraktDialog(
            onDismissed = onDisconnectDismissed,
            onConfirmed = onDisconnectConfirmed,
        )
    }

    if (showCreateListDialog) {
        CreateCustomListDialog(
            isCreating = isCreatingCustomList,
            onDismiss = onDismissCreateList,
            onCreate = onCreateCustomList,
        )
    }

    listPendingDelete?.let { listToDelete ->
        DeleteCustomListDialog(
            listName = listToDelete.name,
            isDeleting = isDeletingCustomList,
            onDismiss = onDismissDeleteList,
            onConfirmDelete = {
                listToDelete.traktId?.let(onConfirmDeleteList)
            },
        )
    }
}

@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
@Composable
internal fun AccountContent(
    traktAuthState: TraktAuthState,
    watchlistShowsList: List<TraktUserListItem>,
    isWatchlistShowsEmpty: Boolean,
    isLoadingConnection: Boolean,
    isLoadingWatchlists: Boolean,
    isDisconnecting: Boolean,
    watchlistSearchQuery: String,
    watchlistSortOption: WatchlistSortOption,
    watchlistLazyListState: LazyListState,
    isPullRefreshing: Boolean = false,
    onSearchQueryChange: (String) -> Unit,
    onSortOptionChange: (WatchlistSortOption) -> Unit,
    watchlistStatusFilter: String? = null,
    availableStatuses: List<String> = emptyList(),
    totalWatchlistCount: Int = 0,
    userCustomLists: List<TraktUserList> = emptyList(),
    selectedListTraktId: Int? = null,
    onSelectList: (Int?) -> Unit = {},
    onCreateCustomListClick: (() -> Unit)? = null,
    onDeleteCustomListClick: ((TraktUserList) -> Unit)? = null,
    onStatusFilterChange: (String?) -> Unit = {},
    onRefreshWatchlist: () -> Unit,
    onConnectToTraktClick: () -> Unit,
    onWatchlistClick: (item: TraktUserListItem) -> Unit,
    onWatchHistoryClick: () -> Unit = {},
    onWatchStatsClick: () -> Unit = {},
    onRemoveItem: (item: TraktUserListItem) -> Unit,
    onLogoutClick: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (isLoadingConnection || isDisconnecting) {
            CircularProgressIndicator(modifier = Modifier.padding(16.dp))
            if (isLoadingConnection) Text(text = stringResource(R.string.trakt_connecting_text))
            if (isDisconnecting) Text(text = stringResource(R.string.trakt_disconnecting_text))
        } else {
            when (traktAuthState) {
                TraktAuthState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.padding(16.dp))
                }

                TraktAuthState.LoggedOut -> {
                    ConnectToTrakt(onClick = onConnectToTraktClick)
                }

                TraktAuthState.LoggedIn -> {
                    PullToRefreshBox(
                        isRefreshing = isPullRefreshing,
                        onRefresh = onRefreshWatchlist,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    ) {
                        if (isWatchlistShowsEmpty && isLoadingWatchlists && !isPullRefreshing && userCustomLists.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(contentPadding),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxHeight().widthIn(max = 600.dp).verticalScroll(rememberScrollState()),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp),
                                        horizontalAlignment = Alignment.Start,
                                    ) {
                                        TraktProfileHeader(onLogoutClick = onLogoutClick)
                                        Spacer(modifier = Modifier.height(16.dp))
                                        AccountQuickLinksSection(
                                            onWatchHistoryClick = onWatchHistoryClick,
                                            onWatchStatsClick = onWatchStatsClick,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }

                                    ShimmerSeasonEpisodes(modifier = Modifier.padding(top = 32.dp))
                                }
                            }
                        } else {
                            WatchlistListContent(
                                watchlistItems = watchlistShowsList,
                                watchlistSearchQuery = watchlistSearchQuery,
                                watchlistSortOption = watchlistSortOption,
                                lazyListState = watchlistLazyListState,
                                onSearchQueryChange = onSearchQueryChange,
                                onSortOptionChange = onSortOptionChange,
                                statusFilter = watchlistStatusFilter,
                                availableStatuses = availableStatuses,
                                totalWatchlistCount = totalWatchlistCount,
                                userCustomLists = userCustomLists,
                                selectedListTraktId = selectedListTraktId,
                                onSelectList = onSelectList,
                                onCreateCustomListClick = onCreateCustomListClick,
                                onDeleteCustomListClick = onDeleteCustomListClick,
                                isLoading = isLoadingWatchlists,
                                isPullRefreshing = isPullRefreshing,
                                onStatusFilterChange = onStatusFilterChange,
                                modifier = Modifier.fillMaxSize(),
                                header = {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp),
                                        horizontalAlignment = Alignment.Start,
                                    ) {
                                        TraktProfileHeader(onLogoutClick = onLogoutClick)
                                        Spacer(modifier = Modifier.height(16.dp))
                                        AccountQuickLinksSection(
                                            onWatchHistoryClick = onWatchHistoryClick,
                                            onWatchStatsClick = onWatchStatsClick,
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                    }
                                },
                                onItemClick = onWatchlistClick,
                                onRemoveItem = onRemoveItem,
                                contentPadding = contentPadding,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountQuickLinksSection(
    onWatchHistoryClick: () -> Unit,
    onWatchStatsClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AccountQuickLinkCard(
            icon = Icons.Default.History,
            title = stringResource(R.string.trakt_account_history_title),
            description = stringResource(R.string.trakt_account_history_desc),
            onClick = onWatchHistoryClick,
            modifier = Modifier.testTag("account_watch_history_card"),
        )
        AccountQuickLinkCard(
            icon = Icons.Default.BarChart,
            title = stringResource(R.string.trakt_account_stats_title),
            description = stringResource(R.string.trakt_account_stats_desc),
            onClick = onWatchStatsClick,
            modifier = Modifier.testTag("account_watch_stats_card"),
        )
    }
}

@Composable
private fun AccountQuickLinkCard(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DisconnectTraktDialog(
    onDismissed: () -> Unit,
    onConfirmed: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onDismissed() },
        title = {
            Text(
                text = stringResource(id = R.string.disconnect_from_trakt_dialog_title),
            )
        },
        text = {
            Text(
                text = stringResource(id = R.string.disconnect_from_trakt_dialog_message),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirmed() }) { // Changed to TextButton for Material 3
                Text(text = stringResource(id = R.string.disconnect_from_trakt_dialog_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismissed() }) { // Changed to TextButton for Material 3
                Text(text = stringResource(id = R.string.disconnect_from_trakt_dialog_cancel))
            }
        },
    )
}

@ExperimentalMaterial3WindowSizeClassApi
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
@Composable
fun ConnectToTrakt(onClick: () -> Unit) {
    val image: Painter = painterResource(id = R.drawable.ic_trakt_wide_red_white)
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
            ) {
                Image(
                    painter = image,
                    contentDescription = stringResource(id = R.string.trakt_logo_description),
                    modifier = Modifier.height(56.dp),
                )

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(id = R.string.trakt_unlock_personalization),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.trakt_connect_benefits),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onClick() },
                ) {
                    Text(
                        text = stringResource(id = R.string.connect_to_trakt_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

private fun launchCustomTab(
    context: Context,
    url: String,
) {
    val builder = CustomTabsIntent.Builder()
    val customTabsIntent = builder.build()
    customTabsIntent.launchUrl(context, Uri.parse(url))
}
