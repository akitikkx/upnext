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

package com.theupnextapp.repository

import com.theupnextapp.database.DatabaseTraktAccess
import com.theupnextapp.domain.ShowSeasonEpisode
import com.theupnextapp.domain.TableUpdate
import com.theupnextapp.domain.TraktAccessToken
import com.theupnextapp.domain.TraktCast
import com.theupnextapp.domain.TraktCheckInStatus
import com.theupnextapp.domain.TraktMostAnticipated
import com.theupnextapp.domain.TraktPopularShows
import com.theupnextapp.domain.TraktRelatedShows
import com.theupnextapp.domain.TraktShowRating
import com.theupnextapp.domain.TrackingProvider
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface TraktRepository : TrackingProvider {
    fun tableUpdate(tableName: String): Flow<TableUpdate?>

    val traktPopularShows: Flow<List<TraktPopularShows>>
    val traktTrendingShows: Flow<List<TraktTrendingShows>>
    val traktMostAnticipatedShows: Flow<List<TraktMostAnticipated>>
    val traktWatchlistShows: Flow<List<TraktUserListItem>>
    val watchHistory: Flow<List<WatchHistoryItem>>
    val traktAccessToken: StateFlow<TraktAccessToken?>
    suspend fun getTraktAccessTokenSync(): TraktAccessToken?

    // StateFlows for UI state
    val isLoading: StateFlow<Boolean>
    val isLoadingTraktTrending: StateFlow<Boolean>
    val isLoadingTraktPopular: StateFlow<Boolean>
    val isLoadingTraktMostAnticipated: StateFlow<Boolean>
    val isLoadingWatchHistory: StateFlow<Boolean>
    val watchHistoryError: StateFlow<String?>

    val traktShowRating: StateFlow<TraktShowRating?>
    val traktShowStats: StateFlow<TraktShowStats?>
    val watchlistShow: StateFlow<TraktUserListItem?>

    val traktUserCustomLists: Flow<List<TraktUserList>>

    val isLoadingWatchlistShows: StateFlow<Boolean>

    val watchlistShowsError: StateFlow<String?>

    val isLoadingUserCustomLists: StateFlow<Boolean>

    val userCustomListsError: StateFlow<String?>

    val traktCheckInEvent: SharedFlow<TraktCheckInStatus>

    // Authentication
    suspend fun getTraktAccessToken(code: String): Result<TraktAccessToken>

    @Deprecated(
        "Use revokeTraktAccessToken(token: String) instead",
        ReplaceWith("revokeTraktAccessToken(traktAccessToken.access_token ?: \"\")"),
    )
    suspend fun revokeTraktAccessToken(traktAccessToken: TraktAccessToken)

    suspend fun revokeTraktAccessToken(token: String): Result<Unit>

    suspend fun getTraktAccessRefreshToken(refreshToken: String?): Result<TraktAccessToken>

    fun getTraktAccessTokenRaw(): DatabaseTraktAccess?

    fun isAuthorizedOnTrakt(): StateFlow<Boolean>

    // Watchlist Management
    suspend fun refreshWatchlist(token: String): Result<Unit>

    suspend fun addToWatchlist(
        traktId: Int,
        imdbID: String,
        token: String,
        title: String? = null,
        originalImageUrl: String? = null,
        mediumImageUrl: String? = null,
        tvMazeID: Int? = null,
        tmdbID: Int? = null,
        year: String? = null,
        network: String? = null,
        status: String? = null,
        rating: Double? = null,
    ): Result<Unit>

    suspend fun removeFromWatchlist(
        traktId: Int,
        token: String,
    ): Result<Unit>

    @Deprecated("Use refreshWatchlist instead", ReplaceWith("refreshWatchlist(token)"))
    suspend fun refreshFavoriteShows(
        forceRefresh: Boolean = false,
        token: String?,
    )

    @Deprecated("Use refreshWatchlist instead")
    suspend fun refreshFavoriteShows(token: String): Result<Unit>

    @Deprecated("Use addToWatchlist instead")
    suspend fun addShowToFavorites(
        imdbId: String,
        token: String,
    ): Result<Unit>

    @Deprecated("Use addToWatchlist instead")
    suspend fun addShowToList(
        imdbID: String?,
        token: String?,
    )

    @Deprecated("Use removeFromWatchlist instead")
    suspend fun removeShowFromList(
        traktId: Int?,
        imdbID: String?,
        token: String?,
    )

    suspend fun checkIfShowIsOnWatchlist(imdbID: String?)

    fun getWatchlistShowFlow(imdbID: String): Flow<TraktUserListItem?>

    @Deprecated("Use removeFromWatchlist instead")
    suspend fun removeShowFromFavorites(
        traktId: Int,
        imdbId: String,
        token: String,
    ): Result<Unit>

    suspend fun clearWatchlist()

    // Custom Lists Management
    fun getCustomListItems(listTraktId: Int): Flow<List<TraktUserListItem>>
    fun getCustomListIdsForShow(showTraktId: Int): Flow<Set<Int>>
    suspend fun refreshUserCustomLists(token: String): Result<Unit>
    suspend fun refreshCustomListItems(token: String, listTraktId: Int): Result<Unit>
    suspend fun createCustomList(
        token: String,
        name: String,
        description: String? = null,
        privacy: String = "private",
    ): Result<TraktUserList>
    suspend fun deleteCustomList(
        token: String,
        listTraktId: Int,
    ): Result<Unit>
    suspend fun addShowToCustomList(
        token: String,
        listTraktId: Int,
        showTraktId: Int,
        title: String? = null,
        originalImageUrl: String? = null,
        mediumImageUrl: String? = null,
        imdbID: String? = null,
        tvMazeID: Int? = null,
        year: String? = null,
        network: String? = null,
        status: String? = null,
        rating: Double? = null,
    ): Result<Unit>
    suspend fun removeShowFromCustomList(
        token: String,
        listTraktId: Int,
        showTraktId: Int,
    ): Result<Unit>

    // Public lists refresh
    suspend fun refreshTraktTrendingShows(forceRefresh: Boolean)

    suspend fun refreshTraktPopularShows(forceRefresh: Boolean)

    suspend fun refreshTraktMostAnticipatedShows(forceRefresh: Boolean)

    // Show Details
    suspend fun getTraktShowRating(imdbID: String?)

    suspend fun getTraktShowStats(imdbID: String?)

    suspend fun getTraktShowCertification(imdbID: String): Result<String?>

    suspend fun getRegionalTrendingShows(countryCode: String): Result<List<TraktTrendingShows>>

    // Check-in
    suspend fun checkInToShow(
        showTraktId: Int,
        seasonNumber: Int,
        episodeNumber: Int,
    )

    suspend fun cancelCheckIn()

    suspend fun rateShow(imdbId: String, rating: Int): Result<Unit>

    suspend fun getUserShowRating(imdbId: String): Int?

    suspend fun getTraktIdLookup(imdbID: String): Result<Int?>

    suspend fun getTraktPersonSummary(id: String): Result<NetworkTraktPersonResponse>

    suspend fun getTraktPersonShowCredits(id: String): Result<NetworkTraktPersonShowCreditsResponse>

    suspend fun getTraktPersonIdLookup(tvMazeId: String): Result<Int?>

    suspend fun getTraktPersonIdSearch(name: String): Result<Int?>

    suspend fun getTraktMySchedule(token: String, startDate: String, days: Int): Result<NetworkTraktMyScheduleResponse>

    suspend fun getShowCast(imdbID: String): Result<List<TraktCast>>

    suspend fun getRelatedShows(imdbID: String): Result<List<TraktRelatedShows>>

    suspend fun getTraktPlaybackProgress(token: String): Result<List<NetworkTraktPlaybackResponse>>

    suspend fun getTraktWatchedShows(token: String): Result<List<NetworkTraktWatchedShowsResponse>>

    suspend fun getTraktShowProgress(token: String, showId: String): Result<NetworkTraktShowProgressResponse>

    suspend fun getTraktRecentHistory(
        token: String,
        page: Int = 1,
        limit: Int = 20,
        startAt: String? = null,
        endAt: String? = null,
    ): Result<TraktHistoryPage>

    suspend fun syncWatchHistory(forceFull: Boolean = false): Result<WatchHistorySyncResult>

    suspend fun loadOlderWatchHistory(): Result<WatchHistorySyncResult>

    suspend fun clearWatchHistory()

    suspend fun getTraktRecommendations(token: String): Result<NetworkTraktRecommendationsResponse>

    suspend fun getTraktUserStats(token: String): Result<TraktUserStats>

    fun invalidateShowProgress(traktId: Int)
}
