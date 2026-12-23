package com.theupnextapp.repository.fakes

import com.theupnextapp.database.DatabaseTraktAccess
import com.theupnextapp.domain.TableUpdate
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.TraktCast
import com.theupnextapp.domain.TraktCheckInStatus
import com.theupnextapp.domain.TraktMostAnticipated
import com.theupnextapp.domain.TraktPopularShows
import com.theupnextapp.domain.TraktRelatedShows
import com.theupnextapp.domain.TraktShowRating
import com.theupnextapp.domain.TraktShowStats
import com.theupnextapp.domain.TraktTrendingShows
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.domain.TraktUserListItem
import com.theupnextapp.domain.TraktUserStats
import com.theupnextapp.domain.WatchHistoryItem
import com.theupnextapp.domain.WatchHistorySyncResult
import com.theupnextapp.network.models.trakt.NetworkTraktHistoryResponse
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponse
import com.theupnextapp.network.models.trakt.NetworkTraktPersonResponse
import com.theupnextapp.network.models.trakt.NetworkTraktPersonShowCreditsResponse
import com.theupnextapp.network.models.trakt.NetworkTraktPlaybackResponse
import com.theupnextapp.network.models.trakt.NetworkTraktRecommendationsResponse
import com.theupnextapp.network.models.trakt.NetworkTraktShowProgressResponse
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowsResponse
import com.theupnextapp.network.models.trakt.TraktHistoryPage
import com.theupnextapp.repository.TraktRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlin.Result

class FakeTraktRepository : TraktRepository {
    override val providerId: String = "trakt"
    override val isAuthorized: StateFlow<Boolean> = MutableStateFlow(false)

    private val _trendingShows = MutableStateFlow<List<com.theupnextapp.domain.TrendingShow>>(emptyList())
    override val trendingShows: Flow<List<com.theupnextapp.domain.TrendingShow>> = _trendingShows.asStateFlow()

    override val popularShows: Flow<List<TraktPopularShows>> get() = traktPopularShows
    override val mostAnticipatedShows: Flow<List<TraktMostAnticipated>> get() = traktMostAnticipatedShows

    override suspend fun refreshTrendingShows() {}
    override suspend fun refreshPopularShows() {}
    override suspend fun refreshMostAnticipatedShows() {}

    override fun tableUpdate(tableName: String): Flow<TableUpdate?> = flowOf(null)

    private val _traktPopularShows = MutableStateFlow<List<TraktPopularShows>>(emptyList())
    override val traktPopularShows: Flow<List<TraktPopularShows>> = _traktPopularShows.asStateFlow()

    private val _traktTrendingShows = MutableStateFlow<List<TraktTrendingShows>>(emptyList())
    override val traktTrendingShows: Flow<List<TraktTrendingShows>> = _traktTrendingShows.asStateFlow()

    private val _traktMostAnticipatedShows = MutableStateFlow<List<TraktMostAnticipated>>(emptyList())
    override val traktMostAnticipatedShows: Flow<List<TraktMostAnticipated>> = _traktMostAnticipatedShows.asStateFlow()

    private val _traktWatchlistShows = MutableStateFlow<List<TraktUserListItem>>(emptyList())
    override val traktWatchlistShows: Flow<List<TraktUserListItem>> = _traktWatchlistShows.asStateFlow()

    private val _watchHistory = MutableStateFlow<List<WatchHistoryItem>>(emptyList())
    override val watchHistory: Flow<List<WatchHistoryItem>> = _watchHistory.asStateFlow()

    private val _isLoadingWatchHistory = MutableStateFlow(false)
    override val isLoadingWatchHistory: StateFlow<Boolean> = _isLoadingWatchHistory.asStateFlow()

    private val _watchHistoryError = MutableStateFlow<String?>(null)
    override val watchHistoryError: StateFlow<String?> = _watchHistoryError.asStateFlow()

    private val _traktAccessToken = MutableStateFlow<TraktAccessToken?>(null)
    override val traktAccessToken: StateFlow<TraktAccessToken?> = _traktAccessToken.asStateFlow()

    override suspend fun getTraktAccessTokenSync(): TraktAccessToken? = _traktAccessToken.value

    private val _isLoading = MutableStateFlow(false)
    override val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingTraktTrending = MutableStateFlow(false)
    override val isLoadingTraktTrending: StateFlow<Boolean> = _isLoadingTraktTrending.asStateFlow()
    override val isLoadingTrending: StateFlow<Boolean> get() = isLoadingTraktTrending

    private val _isLoadingTraktPopular = MutableStateFlow(false)
    override val isLoadingTraktPopular: StateFlow<Boolean> = _isLoadingTraktPopular.asStateFlow()

    private val _isLoadingTraktMostAnticipated = MutableStateFlow(false)
    override val isLoadingTraktMostAnticipated: StateFlow<Boolean> = _isLoadingTraktMostAnticipated.asStateFlow()

    private val _traktShowRating = MutableStateFlow<TraktShowRating?>(null)
    override val traktShowRating: StateFlow<TraktShowRating?> = _traktShowRating.asStateFlow()

    private val _traktShowStats = MutableStateFlow<TraktShowStats?>(null)
    override val traktShowStats: StateFlow<TraktShowStats?> = _traktShowStats.asStateFlow()

    private val _watchlistShow = MutableStateFlow<TraktUserListItem?>(null)
    override val watchlistShow: StateFlow<TraktUserListItem?> = _watchlistShow.asStateFlow()

    private val _traktUserCustomLists = MutableStateFlow<List<TraktUserList>>(emptyList())
    override val traktUserCustomLists: Flow<List<TraktUserList>> = _traktUserCustomLists.asStateFlow()

    val customListItemsFlowMap = mutableMapOf<Int, MutableStateFlow<List<TraktUserListItem>>>()
    override fun getCustomListItems(listTraktId: Int): Flow<List<TraktUserListItem>> =
        customListItemsFlowMap.getOrPut(listTraktId) { MutableStateFlow(emptyList()) }

    var refreshUserCustomListsResult: Result<Unit> = Result.success(Unit)
    var refreshUserCustomListsCallCount = 0
        private set

    override suspend fun refreshUserCustomLists(token: String): Result<Unit> {
        refreshUserCustomListsCallCount++
        return refreshUserCustomListsResult
    }

    var refreshCustomListItemsResult: Result<Unit> = Result.success(Unit)
    var refreshCustomListItemsCallCount = 0
        private set

    override suspend fun refreshCustomListItems(token: String, listTraktId: Int): Result<Unit> {
        refreshCustomListItemsCallCount++
        return refreshCustomListItemsResult
    }

    private val _isLoadingWatchlistShows = MutableStateFlow(false)
    override val isLoadingWatchlistShows: StateFlow<Boolean> = _isLoadingWatchlistShows.asStateFlow()

    private val _watchlistShowsError = MutableStateFlow<String?>(null)
    override val watchlistShowsError: StateFlow<String?> = _watchlistShowsError.asStateFlow()

    private val _isLoadingUserCustomLists = MutableStateFlow(false)
    override val isLoadingUserCustomLists: StateFlow<Boolean> = _isLoadingUserCustomLists.asStateFlow()

    private val _userCustomListsError = MutableStateFlow<String?>(null)
    override val userCustomListsError: StateFlow<String?> = _userCustomListsError.asStateFlow()

    private val _traktCheckInEvent = MutableSharedFlow<TraktCheckInStatus>()
    override val traktCheckInEvent: SharedFlow<TraktCheckInStatus> = _traktCheckInEvent.asSharedFlow()

    // Test helper to control isAuthorized
    private val _isAuthorized = MutableStateFlow(false)

    override fun isAuthorizedOnTrakt(): StateFlow<Boolean> = _isAuthorized.asStateFlow()

    // Results mapping
    var getAccessTokenResult: Result<TraktAccessToken> = Result.failure(Exception("Not implemented"))

    override suspend fun getTraktAccessToken(code: String): Result<TraktAccessToken> = getAccessTokenResult

    override suspend fun revokeTraktAccessToken(traktAccessToken: TraktAccessToken) {}

    var revokeTokenResult: Result<Unit> = Result.success(Unit)

    override suspend fun revokeTraktAccessToken(token: String): Result<Unit> = revokeTokenResult

    var getRefreshTokenResult: Result<TraktAccessToken> = Result.failure(Exception("Not implemented"))

    override suspend fun getTraktAccessRefreshToken(refreshToken: String?): Result<TraktAccessToken> = getRefreshTokenResult

    override fun getTraktAccessTokenRaw(): DatabaseTraktAccess? = null

    var refreshWatchlistResult: Result<Unit> = Result.success(Unit)
    var refreshWatchlistCallCount = 0
        private set

    override suspend fun refreshWatchlist(token: String): Result<Unit> {
        refreshWatchlistCallCount++
        return refreshWatchlistResult
    }

    var addToWatchlistResult: Result<Unit> = Result.success(Unit)

    override suspend fun addToWatchlist(
        traktId: Int,
        imdbID: String,
        token: String,
        title: String?,
        originalImageUrl: String?,
        mediumImageUrl: String?,
        tvMazeID: Int?,
        tmdbID: Int?,
        year: String?,
        network: String?,
        status: String?,
        rating: Double?,
    ): Result<Unit> = addToWatchlistResult

    var removeFromWatchlistResult: Result<Unit> = Result.success(Unit)
    var lastRemovedTraktId: Int? = null
        private set
    var removeFromWatchlistCallCount = 0
        private set

    override suspend fun removeFromWatchlist(
        traktId: Int,
        token: String,
    ): Result<Unit> {
        removeFromWatchlistCallCount++
        lastRemovedTraktId = traktId
        return removeFromWatchlistResult
    }

    override suspend fun refreshFavoriteShows(
        forceRefresh: Boolean,
        token: String?,
    ) {}

    override suspend fun refreshFavoriteShows(token: String): Result<Unit> = Result.success(Unit)

    override suspend fun addShowToFavorites(
        imdbId: String,
        token: String,
    ): Result<Unit> = Result.success(Unit)

    override suspend fun addShowToList(
        imdbID: String?,
        token: String?,
    ) {}

    override suspend fun removeShowFromList(
        traktId: Int?,
        imdbID: String?,
        token: String?,
    ) {}

    override suspend fun checkIfShowIsOnWatchlist(imdbID: String?) {}

    val watchlistShowFlowMap = mutableMapOf<String, MutableStateFlow<TraktUserListItem?>>()
    override fun getWatchlistShowFlow(imdbID: String): Flow<TraktUserListItem?> =
        watchlistShowFlowMap.getOrPut(imdbID) { MutableStateFlow(null) }

    override suspend fun removeShowFromFavorites(
        traktId: Int,
        imdbId: String,
        token: String,
    ): Result<Unit> =
        Result.success(
            Unit,
        )

    override suspend fun clearWatchlist() {}

    override suspend fun refreshTraktTrendingShows(forceRefresh: Boolean) {}

    override suspend fun refreshTraktPopularShows(forceRefresh: Boolean) {}

    override suspend fun refreshTraktMostAnticipatedShows(forceRefresh: Boolean) {}

    override suspend fun getTraktShowRating(imdbID: String?) {}

    override suspend fun getTraktShowStats(imdbID: String?) {}

    override suspend fun checkInToShow(
        showTraktId: Int,
        seasonNumber: Int,
        episodeNumber: Int,
    ) {}

    override suspend fun cancelCheckIn() {}

    var rateShowCalls = mutableListOf<Pair<String, Int>>()
    var rateShowResult: Result<Unit> = Result.success(Unit)

    override suspend fun rateShow(
        imdbId: String,
        rating: Int,
    ): Result<Unit> {
        rateShowCalls.add(imdbId to rating)
        return rateShowResult
    }

    var fakeUserShowRating: Int? = null

    override suspend fun getUserShowRating(imdbId: String): Int? = fakeUserShowRating

    override suspend fun getTraktIdLookup(imdbID: String): Result<Int?> = Result.success(null)

    var personSummaryResult: Result<NetworkTraktPersonResponse> =
        Result.success(
            NetworkTraktPersonResponse(name = "Fake", ids = null, biography = null, birthday = null, death = null, birthplace = null, homepage = null, gender = null, known_for_department = null, social_ids = null),
        )

    override suspend fun getTraktPersonSummary(id: String): Result<NetworkTraktPersonResponse> = personSummaryResult

    var personCreditsResult: Result<NetworkTraktPersonShowCreditsResponse> =
        Result.success(
            NetworkTraktPersonShowCreditsResponse(cast = emptyList()),
        )

    override suspend fun getTraktPersonShowCredits(id: String): Result<NetworkTraktPersonShowCreditsResponse> = personCreditsResult

    override suspend fun getTraktPersonIdLookup(tvMazeId: String): Result<Int?> = Result.success(null)

    override suspend fun getTraktPersonIdSearch(name: String): Result<Int?> = Result.success(null)

    override suspend fun getTraktMySchedule(
        token: String,
        startDate: String,
        days: Int,
    ): Result<NetworkTraktMyScheduleResponse> =
        Result.success(
            NetworkTraktMyScheduleResponse(),
        )

    var showCastResult: Result<List<TraktCast>> = Result.success(emptyList())

    override suspend fun getShowCast(imdbID: String): Result<List<TraktCast>> = showCastResult

    var relatedShowsResult: Result<List<TraktRelatedShows>> = Result.success(emptyList())

    override suspend fun getRelatedShows(imdbID: String): Result<List<TraktRelatedShows>> = relatedShowsResult

    var certificationResult: Result<String?> = Result.success(null)

    override suspend fun getTraktShowCertification(imdbID: String): Result<String?> = certificationResult

    var regionalTrendingResult: Result<List<TraktTrendingShows>> = Result.success(emptyList())

    override suspend fun getRegionalTrendingShows(countryCode: String): Result<List<TraktTrendingShows>> = regionalTrendingResult

    var playbackProgressResult: Result<List<NetworkTraktPlaybackResponse>> =
        Result.success(emptyList())

    override suspend fun getTraktPlaybackProgress(token: String): Result<List<NetworkTraktPlaybackResponse>> =
        playbackProgressResult

    override suspend fun getTraktWatchedShows(token: String): Result<List<NetworkTraktWatchedShowsResponse>> =
        Result.success(
            emptyList(),
        )

    override suspend fun getTraktShowProgress(
        token: String,
        showId: String,
    ): Result<NetworkTraktShowProgressResponse> =
        Result.success(
            NetworkTraktShowProgressResponse(aired = 1, completed = 1, lastWatchedAt = "", lastEpisode = null, nextEpisode = null),
        )

    var recentHistoryResult: Result<TraktHistoryPage> =
        Result.success(TraktHistoryPage(items = emptyList()))

    override suspend fun getTraktRecentHistory(
        token: String,
        page: Int,
        limit: Int,
        startAt: String?,
        endAt: String?,
    ): Result<TraktHistoryPage> =
        recentHistoryResult

    override suspend fun syncWatchHistory(forceFull: Boolean): Result<WatchHistorySyncResult> {
        return recentHistoryResult.map { page ->
            val mapped = page.items.mapNotNull { item ->
                val id = item.id ?: return@mapNotNull null
                val traktId = item.show?.ids?.trakt ?: return@mapNotNull null
                WatchHistoryItem(
                    historyId = id,
                    watchedAt = item.watchedAt.orEmpty(),
                    watchedAtEpochMillis = 0L,
                    showTraktId = traktId,
                    episodeTraktId = item.episode?.ids?.trakt,
                    showTvmazeId = null,
                    showImdbId = item.show?.ids?.imdb,
                    showTitle = item.show?.title.orEmpty(),
                    seasonNumber = item.episode?.season ?: 0,
                    episodeNumber = item.episode?.number ?: 0,
                    episodeTitle = item.episode?.title.orEmpty(),
                    episodeImageUrl = null,
                    showPosterUrl = null,
                )
            }
            if (forceFull) {
                _watchHistory.value = mapped
            } else {
                _watchHistory.value = (_watchHistory.value + mapped).distinctBy { it.historyId }
            }
            WatchHistorySyncResult(
                totalItemCount = page.totalItemCount,
                itemsFetchedCount = page.items.size,
            )
        }
    }

    override suspend fun loadOlderWatchHistory(): Result<WatchHistorySyncResult> {
        return recentHistoryResult.map { page ->
            val mapped = page.items.mapNotNull { item ->
                val id = item.id ?: return@mapNotNull null
                val traktId = item.show?.ids?.trakt ?: return@mapNotNull null
                WatchHistoryItem(
                    historyId = id,
                    watchedAt = item.watchedAt.orEmpty(),
                    watchedAtEpochMillis = 0L,
                    showTraktId = traktId,
                    episodeTraktId = item.episode?.ids?.trakt,
                    showTvmazeId = null,
                    showImdbId = item.show?.ids?.imdb,
                    showTitle = item.show?.title.orEmpty(),
                    seasonNumber = item.episode?.season ?: 0,
                    episodeNumber = item.episode?.number ?: 0,
                    episodeTitle = item.episode?.title.orEmpty(),
                    episodeImageUrl = null,
                    showPosterUrl = null,
                )
            }
            _watchHistory.value = (_watchHistory.value + mapped).distinctBy { it.historyId }
            WatchHistorySyncResult(
                totalItemCount = page.totalItemCount,
                itemsFetchedCount = page.items.size,
            )
        }
    }

    override suspend fun clearWatchHistory() {
        _watchHistory.value = emptyList()
    }

    fun setWatchHistory(items: List<WatchHistoryItem>) {
        _watchHistory.value = items
    }

    override suspend fun getTraktRecommendations(token: String): Result<NetworkTraktRecommendationsResponse> =
        Result.success(
            NetworkTraktRecommendationsResponse(),
        )

    // TEST HELPERS
    fun setIsAuthorized(authorized: Boolean) {
        _isAuthorized.value = authorized
    }

    fun setAccessToken(token: TraktAccessToken?) {
        _traktAccessToken.value = token
    }

    fun setWatchlistShows(shows: List<TraktUserListItem>) {
        _traktWatchlistShows.value = shows
    }

    fun setUserCustomLists(lists: List<TraktUserList>) {
        _traktUserCustomLists.value = lists
    }

    fun setCustomListItems(listTraktId: Int, items: List<TraktUserListItem>) {
        val flow = customListItemsFlowMap.getOrPut(listTraktId) { MutableStateFlow(emptyList()) }
        flow.value = items
    }

    private val customListIdsForShowMap = mutableMapOf<Int, MutableStateFlow<Set<Int>>>()
    var createCustomListResult: Result<TraktUserList> = Result.success(TraktUserList(traktId = 999, name = "New List"))
    var addShowToCustomListResult: Result<Unit> = Result.success(Unit)
    var removeShowFromCustomListResult: Result<Unit> = Result.success(Unit)
    var deleteCustomListResult: Result<Unit> = Result.success(Unit)
    val addedCustomListCalls = mutableListOf<Pair<Int, Int>>()
    val removedCustomListCalls = mutableListOf<Pair<Int, Int>>()
    val deletedCustomListCalls = mutableListOf<Int>()

    override fun getCustomListIdsForShow(showTraktId: Int): Flow<Set<Int>> =
        customListIdsForShowMap.getOrPut(showTraktId) { MutableStateFlow(emptySet()) }

    fun setCustomListIdsForShow(showTraktId: Int, listIds: Set<Int>) {
        customListIdsForShowMap.getOrPut(showTraktId) { MutableStateFlow(emptySet()) }.value = listIds
    }

    override suspend fun createCustomList(
        token: String,
        name: String,
        description: String?,
        privacy: String,
    ): Result<TraktUserList> {
        createCustomListResult.onSuccess { created ->
            _traktUserCustomLists.value = _traktUserCustomLists.value + created
        }
        return createCustomListResult
    }

    override suspend fun deleteCustomList(
        token: String,
        listTraktId: Int,
    ): Result<Unit> {
        deletedCustomListCalls.add(listTraktId)
        if (deleteCustomListResult.isSuccess) {
            _traktUserCustomLists.value = _traktUserCustomLists.value.filterNot { it.traktId == listTraktId }
        }
        return deleteCustomListResult
    }

    override suspend fun addShowToCustomList(
        token: String,
        listTraktId: Int,
        showTraktId: Int,
        title: String?,
        originalImageUrl: String?,
        mediumImageUrl: String?,
        imdbID: String?,
        tvMazeID: Int?,
        year: String?,
        network: String?,
        status: String?,
        rating: Double?,
    ): Result<Unit> {
        addedCustomListCalls.add(listTraktId to showTraktId)
        if (addShowToCustomListResult.isSuccess) {
            val flow = customListIdsForShowMap.getOrPut(showTraktId) { MutableStateFlow(emptySet()) }
            flow.value = flow.value + listTraktId
        }
        return addShowToCustomListResult
    }

    override suspend fun removeShowFromCustomList(
        token: String,
        listTraktId: Int,
        showTraktId: Int,
    ): Result<Unit> {
        removedCustomListCalls.add(listTraktId to showTraktId)
        if (removeShowFromCustomListResult.isSuccess) {
            val flow = customListIdsForShowMap.getOrPut(showTraktId) { MutableStateFlow(emptySet()) }
            flow.value = flow.value - listTraktId
        }
        return removeShowFromCustomListResult
    }

    fun setLoading(loading: Boolean) {
        _isLoading.value = loading
    }

    fun setTrendingShows(shows: List<com.theupnextapp.domain.TrendingShow>) {
        _trendingShows.value = shows
    }

    fun setPopularShows(shows: List<TraktPopularShows>) {
        _traktPopularShows.value = shows
    }

    fun setMostAnticipatedShows(shows: List<TraktMostAnticipated>) {
        _traktMostAnticipatedShows.value = shows
    }

    fun setLoadingTrending(loading: Boolean) {
        _isLoadingTraktTrending.value = loading
    }

    fun setLoadingPopular(loading: Boolean) {
        _isLoadingTraktPopular.value = loading
    }

    fun setLoadingMostAnticipated(loading: Boolean) {
        _isLoadingTraktMostAnticipated.value = loading
    }

    var userStatsResult: Result<TraktUserStats> = Result.success(TraktUserStats())

    override suspend fun getTraktUserStats(token: String): Result<TraktUserStats> = userStatsResult

    val invalidatedShowProgressIds = mutableListOf<Int>()

    override fun invalidateShowProgress(traktId: Int) {
        invalidatedShowProgressIds.add(traktId)
    }
}
