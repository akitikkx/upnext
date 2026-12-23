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

import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.google.firebase.perf.FirebasePerformance
import com.google.firebase.perf.metrics.Trace
import com.theupnextapp.common.utils.TraktAuthManager
import com.theupnextapp.common.utils.TraktConstants
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.domain.TraktUserListItem
import com.theupnextapp.domain.isTraktAccessTokenValid
import com.theupnextapp.repository.TraktRepository
import com.theupnextapp.ui.common.BaseTraktViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

enum class WatchlistSortOption {
    ADDED,
    TITLE,
    RELEASE_YEAR,
    RATING,
}

@HiltViewModel
class TraktAccountViewModel
    @Inject
    constructor(
        private val traktRepository: TraktRepository,
        workManager: WorkManager,
        val traktAuthManager: TraktAuthManager,
    ) : BaseTraktViewModel(
            traktRepository,
            workManager,
            traktAuthManager,
        ) {
        // General loading state for initial connection/authorization processes
        val isLoadingConnection: StateFlow<Boolean> = traktRepository.isLoading

        // Specific loading state for fetching watchlist shows
        val isLoadingWatchlistShows: StateFlow<Boolean> = traktRepository.isLoadingWatchlistShows

        val userCustomLists: StateFlow<List<TraktUserList>> =
            traktRepository.traktUserCustomLists.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

        private val _selectedListTraktId = MutableStateFlow<Int?>(null)
        val selectedListTraktId: StateFlow<Int?> = _selectedListTraktId.asStateFlow()

        @OptIn(ExperimentalCoroutinesApi::class)
        private val selectedListRawShows: Flow<List<TraktUserListItem>> =
            _selectedListTraktId.flatMapLatest { listId ->
                if (listId == null) {
                    traktRepository.traktWatchlistShows
                } else {
                    traktRepository.getCustomListItems(listId)
                }
            }

        private val _watchlistSearchQuery = MutableStateFlow("")
        val watchlistSearchQuery: StateFlow<String> = _watchlistSearchQuery.asStateFlow()

        private val _watchlistSortOption = MutableStateFlow(WatchlistSortOption.ADDED)
        val watchlistSortOption: StateFlow<WatchlistSortOption> = _watchlistSortOption.asStateFlow()

        private val _watchlistStatusFilter = MutableStateFlow<String?>(null)
        val watchlistStatusFilter: StateFlow<String?> = _watchlistStatusFilter.asStateFlow()

        // Available status values derived from the raw watchlist data
        val availableStatuses: StateFlow<List<String>> =
            selectedListRawShows.map { shows ->
                shows
                    .mapNotNull { it.status }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .sorted()
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

        // Total count before filtering (for "X of Y" badge)
        val totalWatchlistCount: StateFlow<Int> =
            selectedListRawShows.map { shows ->
                shows.distinctBy { it.traktID }.size
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = 0,
            )

        // Watchlist shows data
        val watchlistShows: StateFlow<List<TraktUserListItem>> =
            combine(
                selectedListRawShows,
                _watchlistSearchQuery,
                _watchlistSortOption,
                _watchlistStatusFilter,
            ) { shows, query, sortOption, statusFilter ->
                var filteredList = shows.distinctBy { it.traktID }

                if (query.isNotBlank()) {
                    filteredList =
                        filteredList.filter {
                            it.title?.contains(query, ignoreCase = true) == true
                        }
                }

                if (statusFilter != null) {
                    filteredList =
                        filteredList.filter {
                            it.status.equals(statusFilter, ignoreCase = true)
                        }
                }

                filteredList =
                    when (sortOption) {
                        WatchlistSortOption.ADDED -> filteredList
                        WatchlistSortOption.TITLE -> filteredList.sortedBy { it.title }
                        WatchlistSortOption.RELEASE_YEAR -> filteredList.sortedByDescending { it.year?.toIntOrNull() ?: 0 }
                        WatchlistSortOption.RATING -> filteredList.sortedByDescending { it.rating ?: 0.0 }
                    }

                filteredList
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList(),
            )

        fun onSelectList(traktId: Int?) {
            _selectedListTraktId.value = traktId
            if (traktId != null) {
                viewModelScope.launch {
                    val token = traktRepository.getTraktAccessTokenSync()?.access_token ?: traktAccessToken.firstOrNull()?.access_token
                    if (!token.isNullOrEmpty()) {
                        traktRepository.refreshCustomListItems(token, traktId)
                    }
                }
            }
        }

        fun onSearchQueryChange(query: String) {
            _watchlistSearchQuery.value = query
        }

        fun onSortOptionChange(option: WatchlistSortOption) {
            _watchlistSortOption.value = option
        }

        fun onStatusFilterChange(status: String?) {
            _watchlistStatusFilter.value = status
        }

        // Error state specifically for loading watchlist shows
        val watchlistShowsError: StateFlow<String?> = traktRepository.watchlistShowsError

        // Combined loading state for the screen (true if either connection or watchlists are loading)
        val isScreenLoading: StateFlow<Boolean> =
            combine(
                isLoadingConnection,
                isLoadingWatchlistShows,
            ) { connectionLoading, watchlistsLoading ->
                connectionLoading || watchlistsLoading
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = false,
            )

        private val _uiState = MutableStateFlow(TraktAccountUiState())
        val uiState: StateFlow<TraktAccountUiState> = _uiState.asStateFlow()

        private val _openCustomTab = Channel<String>()
        val openCustomTab = _openCustomTab.receiveAsFlow()

        val watchlistShowsEmpty: StateFlow<Boolean> =
            watchlistShows
                .map { it.isEmpty() }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = true,
                )

        init {
            viewModelScope.launch {
                traktAccessToken.collect { token ->
                    if (token != null && token.isTraktAccessTokenValid()) {
                        token.access_token?.let {
                            traktRepository.refreshWatchlist(it)
                            traktRepository.refreshUserCustomLists(it)
                        }
                    }
                }
            }
            viewModelScope.launch {
                var trace: Trace? = null
                isScreenLoading.collect { loading ->
                    if (loading) {
                        if (trace == null) {
                            try {
                                trace = FirebasePerformance.getInstance().newTrace("trakt_account_data_load")
                                trace?.start()
                            } catch (e: Exception) {
                                // Ignored in unit tests
                            }
                        }
                    } else {
                        try {
                            trace?.stop()
                        } catch (e: Exception) {
                            // Ignored
                        }
                        trace = null
                    }
                }
            }
        }

        private val _isCreatingCustomList = MutableStateFlow(false)
        val isCreatingCustomList: StateFlow<Boolean> = _isCreatingCustomList.asStateFlow()

        private val _isDeletingCustomList = MutableStateFlow(false)
        val isDeletingCustomList: StateFlow<Boolean> = _isDeletingCustomList.asStateFlow()

        private val _customListFeedback = MutableStateFlow<String?>(null)
        val customListFeedback: StateFlow<String?> = _customListFeedback.asStateFlow()

        fun clearCustomListFeedback() {
            _customListFeedback.value = null
        }

        fun onCreateCustomList(
            name: String,
            description: String? = null,
            privacy: String = "private",
        ) {
            val trimmedName = name.trim()
            if (trimmedName.isEmpty()) return
            viewModelScope.launch {
                val token = traktRepository.getTraktAccessTokenSync()?.access_token ?: traktAccessToken.firstOrNull()?.access_token
                if (token.isNullOrEmpty()) return@launch

                _isCreatingCustomList.value = true
                val result =
                    traktRepository.createCustomList(
                        token = token,
                        name = trimmedName,
                        description = description,
                        privacy = privacy,
                    )
                result
                    .onSuccess { createdList ->
                        createdList.traktId?.let { _selectedListTraktId.value = it }
                    }
                    .onFailure { error ->
                        _customListFeedback.value = error.message ?: "Failed to create custom list"
                    }
                _isCreatingCustomList.value = false
            }
        }

        fun onDeleteCustomList(listTraktId: Int) {
            if (_isDeletingCustomList.value) return
            viewModelScope.launch {
                val token = traktRepository.getTraktAccessTokenSync()?.access_token ?: traktAccessToken.firstOrNull()?.access_token
                if (token.isNullOrEmpty()) return@launch

                _isDeletingCustomList.value = true
                if (_selectedListTraktId.value == listTraktId) {
                    _selectedListTraktId.value = null
                }
                val result =
                    traktRepository.deleteCustomList(
                        token = token,
                        listTraktId = listTraktId,
                    )
                result.onFailure { error ->
                    _customListFeedback.value = error.message ?: "Failed to delete custom list"
                }
                _isDeletingCustomList.value = false
            }
        }

        fun onRemoveFromWatchlistClick(traktId: Int) {
            viewModelScope.launch {
                val token = traktRepository.getTraktAccessTokenSync()?.access_token ?: traktAccessToken.firstOrNull()?.access_token
                if (!token.isNullOrEmpty()) {
                    val selectedListId = _selectedListTraktId.value
                    if (selectedListId == null) {
                        traktRepository.removeFromWatchlist(traktId, token)
                    } else {
                        val result = traktRepository.removeShowFromCustomList(token, selectedListId, traktId)
                        result.onFailure { error ->
                            _customListFeedback.value = error.message ?: "Failed to remove show from list"
                        }
                    }
                }
            }
        }

        private val _isPullRefreshing = MutableStateFlow(false)
        val isPullRefreshing: StateFlow<Boolean> = _isPullRefreshing.asStateFlow()

        fun onRefreshWatchlist() {
            viewModelScope.launch {
                val token = traktRepository.getTraktAccessTokenSync()?.access_token ?: traktAccessToken.firstOrNull()?.access_token
                if (!token.isNullOrEmpty()) {
                    _isPullRefreshing.value = true
                    val listId = _selectedListTraktId.value
                    if (listId == null) {
                        traktRepository.refreshWatchlist(token)
                    } else {
                        traktRepository.refreshCustomListItems(token, listId)
                    }
                    traktRepository.refreshUserCustomLists(token)
                    _isPullRefreshing.value = false
                }
            }
        }

        fun onSilentRefreshWatchlist() {
            viewModelScope.launch {
                val token = traktRepository.getTraktAccessTokenSync()?.access_token ?: traktAccessToken.firstOrNull()?.access_token
                if (!token.isNullOrEmpty()) {
                    val listId = _selectedListTraktId.value
                    if (listId == null) {
                        traktRepository.refreshWatchlist(token)
                    } else {
                        traktRepository.refreshCustomListItems(token, listId)
                    }
                    traktRepository.refreshUserCustomLists(token)
                }
            }
        }

        fun onConnectToTraktClick() {
            viewModelScope.launch {
                _openCustomTab.send(TraktConstants.TRAKT_AUTH_URL)
            }
        }

        fun onDisconnectFromTraktClick() {
            _uiState.value = _uiState.value.copy(confirmDisconnectFromTrakt = true)
        }

        fun onDisconnectFromTraktRefused() {
            _uiState.value = _uiState.value.copy(confirmDisconnectFromTrakt = false)
        }

        fun onDisconnectConfirm() {
            _uiState.value =
                _uiState.value.copy(
                    isDisconnecting = true,
                    confirmDisconnectFromTrakt = false,
                    disconnectionError = null,
                )
            viewModelScope.launch {
                try {
                    traktRepository.clearWatchlist()

                    val currentToken = traktAccessToken.value
                    val accessToken = currentToken?.access_token
                    if (accessToken != null) {
                        val result = traktRepository.revokeTraktAccessToken(accessToken)

                        if (result.isFailure) {
                            Timber.e(
                                "Failed to revoke Trakt access token during disconnect. Result: $result",
                            )
                            _uiState.value =
                                _uiState.value.copy(
                                    disconnectionError = TraktConnectionError.DISCONNECT_FAILED.message,
                                )
                        }
                    } else {
                        Timber.w("Attempted to disconnect without a valid access token.")
                        _uiState.value =
                            _uiState.value.copy(
                                disconnectionError = TraktConnectionError.DISCONNECT_FAILED.message, // Or a more specific error
                            )
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Error during disconnection process.")
                    _uiState.value =
                        _uiState.value.copy(
                            disconnectionError = TraktConnectionError.DISCONNECT_FAILED.message,
                        )
                } finally {
                    _uiState.value = _uiState.value.copy(isDisconnecting = false)
                }
            }
        }

        fun onCodeReceived(code: String?) {
            if (!code.isNullOrEmpty()) {
                _uiState.value = _uiState.value.copy(connectionError = null)
                viewModelScope.launch {
                    val result = traktRepository.getTraktAccessToken(code)
                    if (result.isFailure) {
                        Timber.e(
                            "Failed to get Trakt access token with code. Result: $result",
                        )
                        _uiState.value =
                            _uiState.value.copy(
                                connectionError = TraktConnectionError.TOKEN_EXCHANGE_FAILED.message,
                            )
                    }
                }
            } else {
                _uiState.value =
                    _uiState.value.copy(
                        connectionError = TraktConnectionError.INVALID_AUTH_CODE.message,
                    )
            }
        }

        fun clearConnectionError() {
            _uiState.value = _uiState.value.copy(connectionError = null)
        }

        fun clearDisconnectionError() {
            _uiState.value = _uiState.value.copy(disconnectionError = null)
        }

        fun clearWatchlistShowsError() {
            // This is tricky because watchlistShowsError comes directly from the repository.
            // The repository would need a method to clear its own error.
            // For now, the UI can just choose to hide the error after a timeout or user action.
            // Or, if truly needed, add:
            // viewModelScope.launch { traktRepository.clearWatchlistShowsError() }
            // And implement `clearWatchlistShowsError()` in TraktRepository/Impl
        }
    }
