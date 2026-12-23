/*
 * MIT License
 *
 * Copyright (c) 2024 Ahmed Tikiwa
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

package com.theupnextapp.datasource

import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.squareup.moshi.Moshi
import com.theupnextapp.common.utils.models.DatabaseTables
import com.theupnextapp.database.DatabaseCustomList
import com.theupnextapp.database.DatabaseCustomListItem
import com.theupnextapp.database.DatabaseWatchlistShows
import com.theupnextapp.database.TraktDao
import com.theupnextapp.database.UpnextDao
import com.theupnextapp.database.asDomainModel
import com.theupnextapp.domain.ShowSeasonEpisode
import com.theupnextapp.domain.TraktCheckInStatus
import com.theupnextapp.domain.TraktUserList
import com.theupnextapp.domain.TraktUserStats
import com.theupnextapp.network.TraktService
import com.theupnextapp.network.TvMazeService
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListRequest
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListRequestShow
import com.theupnextapp.network.models.trakt.NetworkTraktAddShowToListRequestShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktCheckInRequest
import com.theupnextapp.network.models.trakt.NetworkTraktCheckInRequestEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktCheckInRequestShow
import com.theupnextapp.network.models.trakt.NetworkTraktCheckInRequestShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktCreateCustomListRequest
import com.theupnextapp.network.models.trakt.NetworkTraktHistoryResponse
import com.theupnextapp.network.models.trakt.NetworkTraktMyScheduleResponse
import com.theupnextapp.network.models.trakt.NetworkTraktPlaybackResponse
import com.theupnextapp.network.models.trakt.NetworkTraktRatingRequest
import com.theupnextapp.network.models.trakt.NetworkTraktRatingShow
import com.theupnextapp.network.models.trakt.NetworkTraktRatingShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktRecommendationsResponse
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListRequest
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListRequestShow
import com.theupnextapp.network.models.trakt.NetworkTraktRemoveShowFromListRequestShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktShowProgressResponse
import com.theupnextapp.network.models.trakt.NetworkTraktUserListItemResponse
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedEpisode
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedSeason
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowInfo
import com.theupnextapp.network.models.trakt.NetworkTraktWatchedShowsResponse
import com.theupnextapp.network.models.trakt.NetworkTraktWatchlistRequest
import com.theupnextapp.network.models.trakt.NetworkTraktWatchlistRequestShow
import com.theupnextapp.network.models.trakt.NetworkTraktWatchlistRequestShowIds
import com.theupnextapp.network.models.trakt.NetworkTraktWatchlistResponse
import com.theupnextapp.network.models.trakt.TraktConflictErrorResponse
import com.theupnextapp.network.models.trakt.TraktErrorResponse
import com.theupnextapp.network.models.trakt.TraktHistoryPage
import com.theupnextapp.network.models.trakt.asDatabaseModel
import com.theupnextapp.network.models.trakt.asDomainModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody
import retrofit2.HttpException
import java.nio.charset.Charset
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

open class TraktAccountDataSource
@Inject
constructor(
    private val traktDao: TraktDao,
    private val traktService: TraktService,
    private val moshi: Moshi,
    upnextDao: UpnextDao,
    tvMazeService: TvMazeService,
    firebaseCrashlytics: FirebaseCrashlytics,
) : BaseTraktDataSource(upnextDao, tvMazeService, firebaseCrashlytics) {
    private val traktConflictErrorAdapter = moshi.adapter(TraktConflictErrorResponse::class.java)
    private val completedShowsCache = ConcurrentHashMap.newKeySet<Int>()
    private val showProgressCache = ConcurrentHashMap<Int, Pair<Long, NetworkTraktShowProgressResponse>>()
    private val watchlistImageDispatcher = Dispatchers.IO.limitedParallelism(MAX_CONCURRENT_TVMAZE_REQUESTS)
    private val progressFetchDispatcher = Dispatchers.IO.limitedParallelism(MAX_CONCURRENT_PROGRESS_REQUESTS)

    fun invalidateShowProgressCache(traktId: Int) {
        completedShowsCache.remove(traktId)
        showProgressCache.remove(traktId)
    }

    suspend fun refreshWatchlistShows(token: String): Result<Unit> {
        if (token.isEmpty()) {
            val message = "Cannot refresh watchlist shows: token is empty."
            logTraktException(message)
            return Result.failure(IllegalArgumentException(message))
        }

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val fetchResult = fetchAndStoreWatchlistShows(token)
                if (fetchResult.isSuccess) {
                    // 4. Update table timestamp
                    logTableUpdateTimestamp(DatabaseTables.TABLE_FAVORITE_SHOWS.tableName)
                    Result.success(Unit)
                } else {
                    val error =
                        fetchResult.exceptionOrNull()
                            ?: Exception("Unknown error fetching watchlist show items.")
                    Result.failure(error)
                }
            } catch (e: Exception) {
                logTraktException("Error refreshing watchlist shows", e)
                Result.failure(e)
            }
        }
    }

    private suspend fun fetchAndStoreWatchlistShows(
        token: String,
    ): Result<Unit> {
        val bearerToken = formatBearerToken(token)

        return try {
            val watchlistItemsResponse =
                traktService.getWatchlistAsync(
                    token = bearerToken,
                    limit = 1000,
                ).await()

            handleTraktWatchlistResponse(watchlistItemsResponse)
            logTableUpdateTimestamp(DatabaseTables.TABLE_FAVORITE_SHOWS.tableName)
            Result.success(Unit)
        } catch (e: HttpException) {
            val errorBody = e.response()?.errorBody()?.stringSuspending()
            val detailedMessage = "HTTP error fetching native watchlist show items: ${e.code()} - $errorBody"
            logTraktException(detailedMessage, e)
            val userMessage = parseTraktApiError(errorBody, "Server error fetching watchlist items.", moshi)
            Result.failure(Exception(userMessage, e))
        } catch (e: Exception) {
            logTraktException("Error fetching and storing items from native Trakt Watchlist", e)
            Result.failure(e)
        }
    }

    private suspend fun handleTraktWatchlistResponse(watchlistResponse: NetworkTraktWatchlistResponse?) {
        if (watchlistResponse == null) {
            traktDao.deleteAllWatchlistShows()
            return
        }

        val showsFromNetworkTraktIds = watchlistResponse.map { it.show.ids.trakt }.toSet()

        val showsToInsertOrUpdateInDb = withContext(Dispatchers.IO) {
            coroutineScope {
                watchlistResponse.map { networkListItem ->
                    async(watchlistImageDispatcher) {
                        val traktId = networkListItem.show.ids.trakt
                        var dbShow = networkListItem.asDatabaseModel()
                        val existingLocalShow = traktDao.getWatchlistShowByTraktId(traktId)

                        val needsImageFetch =
                            existingLocalShow == null ||
                                existingLocalShow.originalImageUrl.isNullOrEmpty() ||
                                existingLocalShow.mediumImageUrl.isNullOrEmpty() ||
                                existingLocalShow.tvMazeID == null

                        if (needsImageFetch && !networkListItem.show.ids.imdb.isNullOrEmpty()) {
                            delay(WATCHLIST_IMAGE_REQUEST_SPACING_MS)
                            val (tvMazeIdResult, poster, heroImage) = getImages(networkListItem.show.ids.imdb)
                            dbShow =
                                dbShow.copy(
                                    originalImageUrl = poster ?: existingLocalShow?.originalImageUrl,
                                    mediumImageUrl = heroImage ?: existingLocalShow?.mediumImageUrl,
                                    tvMazeID = tvMazeIdResult ?: existingLocalShow?.tvMazeID,
                                )
                        } else {
                            dbShow =
                                dbShow.copy(
                                    originalImageUrl = existingLocalShow?.originalImageUrl,
                                    mediumImageUrl = existingLocalShow?.mediumImageUrl,
                                    tvMazeID = existingLocalShow?.tvMazeID,
                                )
                        }
                        dbShow
                    }
                }.awaitAll()
            }
        }

        val localWatchlistTraktIds = traktDao.getAllWatchlistShowTraktIds()
        val idsToDelete = localWatchlistTraktIds.filterNot { showsFromNetworkTraktIds.contains(it) }

        if (idsToDelete.isNotEmpty()) {
            traktDao.deleteWatchlistShowsByTraktIds(idsToDelete)
        }

        if (showsToInsertOrUpdateInDb.isNotEmpty()) {
            traktDao.insertAllWatchlistShows(*showsToInsertOrUpdateInDb.toTypedArray())
        }
    }



    suspend fun getWatchlist(token: String): Result<NetworkTraktWatchlistResponse> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getWatchlistAsync(bearerToken).await()
                Result.success(response)
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to fetch watchlist.", moshi)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error fetching watchlist", e)
                Result.failure(e)
            }
        }
    }

    suspend fun addToWatchlist(
        traktId: Int,
        token: String,
    ): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request = NetworkTraktWatchlistRequest(
                    shows = listOf(
                        NetworkTraktWatchlistRequestShow(
                            ids = NetworkTraktWatchlistRequestShowIds(trakt = traktId)
                        )
                    )
                )

                val response = traktService.addToWatchlistAsync(bearerToken, request).await()
                if (response.added.shows == 1 || response.existing.shows == 1) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to add show to watchlist. Trakt response: $response"))
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to add to watchlist.", moshi)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error adding to watchlist", e)
                Result.failure(e)
            }
        }
    }

    suspend fun removeFromWatchlist(
        traktId: Int,
        token: String,
    ): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request = NetworkTraktWatchlistRequest(
                    shows = listOf(
                        NetworkTraktWatchlistRequestShow(
                            ids = NetworkTraktWatchlistRequestShowIds(trakt = traktId)
                        )
                    )
                )

                val response = traktService.removeFromWatchlistAsync(bearerToken, request).await()
                if (response.deleted.shows == 1 || (response.not_found.shows?.any { it.ids.trakt == traktId } == true)) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to remove show from watchlist."))
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to remove from watchlist.", moshi)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error removing from watchlist", e)
                Result.failure(e)
            }
        }
    }

    suspend fun checkInToShow(
        showTraktId: Int,
        seasonNumber: Int,
        episodeNumber: Int,
        token: String?,
    ): TraktCheckInStatus {
        if (token.isNullOrEmpty()) {
            return TraktCheckInStatus(message = "Authentication token is missing.")
        }

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request =
                    NetworkTraktCheckInRequest(
                        show =
                        NetworkTraktCheckInRequestShow(
                            ids = NetworkTraktCheckInRequestShowIds(trakt = showTraktId),
                            title = null,
                            year = null,
                        ),
                        episode =
                        NetworkTraktCheckInRequestEpisode(
                            season = seasonNumber,
                            number = episodeNumber,
                        ),
                    )

                val checkInApiResponse = traktService.checkInAsync(bearerToken, request).await()
                checkInApiResponse.asDomainModel()
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.string()
                if (e.code() == HTTP_CONFLICT && errorBody != null) {
                    try {
                        val conflictResponse = traktConflictErrorAdapter.fromJson(errorBody)
                        if (conflictResponse?.expiresAt != null) {
                            TraktCheckInStatus(
                                message = "Check-in conflict. Expires at: ${conflictResponse.expiresAt}",
                            )
                        } else {
                            TraktCheckInStatus(message = "Check-in conflict (Code 409).")
                        }
                    } catch (parseEx: Exception) {
                        TraktCheckInStatus(message = "Check-in conflict (Code 409).")
                    }
                } else {
                    val msg =
                        when (e.code()) {
                            401 -> "Unauthorized."
                            else -> "Check-in failed with Code ${e.code()}"
                        }
                    TraktCheckInStatus(message = msg)
                }
            } catch (e: Exception) {
                logTraktException("Generic error during Trakt check-in.", e)
                TraktCheckInStatus(message = "An unexpected error occurred.")
            }
        }
    }

    suspend fun cancelCheckIn(token: String?): Result<Unit> {
        if (token.isNullOrEmpty()) {
            return Result.failure(IllegalArgumentException("Authentication token is missing."))
        }

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.cancelCheckInAsync(bearerToken).await()
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to cancel check-in. HTTP ${response.code()}"))
                }
            } catch (e: HttpException) {
                Result.failure(Exception("Failed to cancel check-in.", e))
            } catch (e: Exception) {
                logTraktException("Generic error during Trakt check-in cancellation.", e)
                Result.failure(e)
            }
        }
    }

    suspend fun rateShow(
        imdbId: String,
        rating: Int,
        token: String?,
    ): Result<Unit> {
        if (token.isNullOrEmpty()) {
            return Result.failure(IllegalArgumentException("Authentication token is missing."))
        }

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request =
                    NetworkTraktRatingRequest(
                        shows =
                            listOf(
                                NetworkTraktRatingShow(
                                    rating = rating,
                                    ids = NetworkTraktRatingShowIds(imdb = imdbId),
                                ),
                            ),
                    )
                val response = traktService.rateShowAsync(bearerToken, request).await()
                if (response.isSuccessful) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to rate show (Code ${response.code()})"))
                }
            } catch (e: HttpException) {
                Result.failure(Exception("Failed to rate show.", e))
            } catch (e: Exception) {
                logTraktException("Generic error during Trakt show rating.", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getUserShowRating(
        imdbId: String,
        token: String?,
    ): Int? {
        if (token.isNullOrEmpty()) return null

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val ratings = traktService.getUserShowRatingsAsync(bearerToken).await()
                ratings.firstOrNull { it.show?.ids?.imdb == imdbId }?.rating
            } catch (e: Exception) {
                logTraktException("Error fetching user show rating", e)
                null
            }
        }
    }

    suspend fun getTraktMySchedule(
        token: String,
        startDate: String,
        days: Int,
    ): Result<NetworkTraktMyScheduleResponse> {
        if (token.isEmpty()) {
            return Result.failure(IllegalArgumentException("Token is empty"))
        }

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getMyCalendarAsync(bearerToken, startDate, days).await()
                Result.success(response)
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to fetch calendar.", moshi)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error fetching calendar", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getTraktPlaybackProgress(token: String): Result<List<NetworkTraktPlaybackResponse>> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val pausedDeferred = traktService.getPlaybackProgressAsync(bearerToken)
                val watchedDeferred = traktService.getWatchedShowsAsync(bearerToken)

                val pausedItems: List<NetworkTraktPlaybackResponse> = try {
                    pausedDeferred.await()
                } catch (e: Exception) {
                    emptyList<NetworkTraktPlaybackResponse>()
                }
                val watchedShowsResponse: List<NetworkTraktWatchedShowsResponse> = try {
                    watchedDeferred.await()
                } catch (e: Exception) {
                    emptyList<NetworkTraktWatchedShowsResponse>()
                }

                val candidateShows = watchedShowsResponse
                    .sortedByDescending { it.lastUpdatedAt ?: it.lastWatchedAt ?: "" }
                    .filter { showItem ->
                        val traktId = showItem.show?.ids?.trakt
                        traktId != null && !completedShowsCache.contains(traktId)
                    }
                    .take(MAX_CANDIDATE_SHOWS)

                val now = System.currentTimeMillis()
                val progressDeferreds = candidateShows.mapNotNull { showItem ->
                    showItem.show?.ids?.trakt?.let { traktId ->
                        async(progressFetchDispatcher) {
                            val cached = showProgressCache[traktId]
                            if (cached != null && (now - cached.first) < SHOW_PROGRESS_CACHE_TTL_MS) {
                                Pair(showItem, cached.second)
                            } else {
                                try {
                                    val progress = traktService.getShowProgressAsync(
                                        token = bearerToken,
                                        id = traktId.toString(),
                                    ).await()
                                    showProgressCache[traktId] = Pair(System.currentTimeMillis(), progress)
                                    if (progress.nextEpisode == null &&
                                        (progress.completed ?: 0) >= (progress.aired ?: 0) &&
                                        (progress.aired ?: 0) > 0
                                    ) {
                                        completedShowsCache.add(traktId)
                                    }
                                    Pair(showItem, progress)
                                } catch (e: Exception) {
                                    null
                                }
                            }
                        }
                    }
                }

                val progressResults = progressDeferreds.awaitAll().filterNotNull()
                val upNextItems = mutableListOf<NetworkTraktPlaybackResponse>()
                val pausedShowIds = pausedItems.mapNotNull { it.show?.ids?.trakt }.toSet()
                
                upNextItems.addAll(pausedItems)

                for ((watchedShow, progress) in progressResults) {
                    val traktId = watchedShow.show?.ids?.trakt
                    if (traktId != null && !pausedShowIds.contains(traktId)) {
                        val nextEp = progress.nextEpisode
                        if (nextEp != null) {
                            val computedProgress = if ((progress.aired ?: 0) > 0 && progress.completed != null) {
                                (progress.completed!!.toFloat() / progress.aired!!.toFloat()) * 100f
                            } else {
                                0f
                            }
                            upNextItems.add(
                                NetworkTraktPlaybackResponse(
                                    progress = computedProgress,
                                    action = null,
                                    type = "episode",
                                    show = watchedShow.show,
                                    episode = nextEp
                                )
                            )
                        }
                    }
                }
                
                Result.success(upNextItems.take(20))
            } catch (e: Exception) {
                logTraktException("Error fetching playback progress", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getTraktWatchedShows(token: String): Result<List<NetworkTraktWatchedShowsResponse>> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getWatchedShowsAsync(bearerToken).await()
                Result.success(response)
            } catch (e: Exception) {
                logTraktException("Error fetching watched shows", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getTraktRecentHistory(
        token: String,
        page: Int = 1,
        limit: Int = 20,
        startAt: String? = null,
        endAt: String? = null,
    ): Result<TraktHistoryPage> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getRecentHistoryAsync(
                    token = bearerToken,
                    page = page,
                    limit = limit,
                    startAt = startAt,
                    endAt = endAt,
                ).await()
                if (response.isSuccessful) {
                    val body = response.body().orEmpty()
                    val totalItemCount = response.headers()["x-pagination-item-count"]?.toIntOrNull()
                    val totalPageCount = response.headers()["x-pagination-page-count"]?.toIntOrNull()
                    Result.success(
                        TraktHistoryPage(
                            items = body,
                            totalItemCount = totalItemCount,
                            totalPageCount = totalPageCount,
                        ),
                    )
                } else {
                    val error = Exception("Failed to fetch recent history (Code ${response.code()})")
                    logTraktException("Error fetching recent history", error)
                    Result.failure(error)
                }
            } catch (e: Exception) {
                logTraktException("Error fetching recent history", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getTraktShowProgress(token: String, showId: String): Result<NetworkTraktShowProgressResponse> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getShowProgressAsync(bearerToken, showId).await()
                Result.success(response)
            } catch (e: Exception) {
                logTraktException("Error fetching show progress", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getTraktRecommendations(token: String): Result<NetworkTraktRecommendationsResponse> {
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getRecommendationsAsync(token = bearerToken).await()
                Result.success(response)
            } catch (e: Exception) {
                logTraktException("Error fetching recommendations", e)
                Result.failure(e)
            }
        }
    }

    private fun formatBearerToken(token: String): String {
        return if (token.startsWith("Bearer ", ignoreCase = true)) {
            token
        } else {
            "Bearer $token"
        }
    }

    private suspend fun ResponseBody?.stringSuspending(charset: Charset = Charsets.UTF_8): String? {
        return this?.source()?.use { source ->
            withContext(Dispatchers.IO) {
                source.request(Long.MAX_VALUE)
                source.buffer.clone().readString(charset)
            }
        }
    }

    private fun parseTraktApiError(
        errorBodyString: String?,
        defaultMessage: String,
        moshi: Moshi,
    ): String {
        if (errorBodyString.isNullOrBlank()) return defaultMessage
        return try {
            val errorAdapter = moshi.adapter(TraktErrorResponse::class.java)
            val traktError = errorAdapter.fromJson(errorBodyString)
            traktError?.errorDescription ?: traktError?.error ?: defaultMessage
        } catch (e: Exception) {
            defaultMessage
        }
    }

    suspend fun refreshUserCustomLists(token: String): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getUserCustomListsAsync(
                    token = bearerToken,
                    userSlug = "me",
                ).await()

                val lists = response.mapNotNull { item ->
                    val traktId = item.ids?.trakt
                    if (traktId != null && traktId > 0) {
                        DatabaseCustomList(
                            traktId = traktId,
                            slug = item.ids.slug,
                            name = item.name.orEmpty(),
                            description = item.description,
                            itemCount = item.item_count ?: 0,
                            updatedAt = item.updated_at,
                            likes = item.likes ?: 0,
                        )
                    } else {
                        null
                    }
                }

                traktDao.insertCustomLists(lists)
                val activeIds = lists.map { it.traktId }
                if (activeIds.isNotEmpty()) {
                    traktDao.deleteMissingCustomLists(activeIds)
                } else {
                    traktDao.clearCustomLists()
                }
                Result.success(Unit)
            } catch (e: Exception) {
                logTraktException("Error refreshing user custom lists", e)
                Result.failure(e)
            }
        }
    }

    suspend fun refreshCustomListItems(token: String, listTraktId: Int): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getCustomListItemsAsync(
                    token = bearerToken,
                    userSlug = "me",
                    traktId = listTraktId.toString(),
                    limit = 1000,
                ).await()

                val items = response.mapNotNull { networkItem ->
                    val show = networkItem.show
                    val traktId = show?.ids?.trakt
                    if (traktId != null && traktId > 0) {
                        DatabaseCustomListItem(
                            listTraktId = listTraktId,
                            traktID = traktId,
                            id = networkItem.id,
                            title = show.title,
                            year = show.year?.toString(),
                            mediumImageUrl = show.mediumImageUrl,
                            originalImageUrl = show.originalImageUrl,
                            imdbID = show.ids.imdb,
                            slug = show.ids.slug,
                            tmdbID = show.ids.tmdb,
                            tvdbID = show.ids.tvdb,
                            tvMazeID = show.ids.tvMazeID,
                            network = null,
                            status = null,
                            rating = null,
                            rank = networkItem.rank,
                            listedAt = networkItem.listed_at,
                        )
                    } else {
                        null
                    }
                }

                traktDao.insertCustomListItems(items)
                val activeIds = items.map { it.traktID }
                if (activeIds.isNotEmpty()) {
                    traktDao.deleteMissingCustomListItems(listTraktId, activeIds)
                } else {
                    traktDao.clearCustomListItems(listTraktId)
                }
                Result.success(Unit)
            } catch (e: Exception) {
                logTraktException("Error refreshing custom list items for list $listTraktId", e)
                Result.failure(e)
            }
        }
    }

    suspend fun createCustomList(
        token: String,
        name: String,
        description: String? = null,
        privacy: String = "private",
    ): Result<TraktUserList> {
        val trimmedName = name.trim()
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        if (trimmedName.isEmpty()) return Result.failure(IllegalArgumentException("List name cannot be empty"))

        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request =
                    NetworkTraktCreateCustomListRequest(
                        name = trimmedName,
                        description = description?.trim().orEmpty(),
                        privacy = privacy,
                    )
                val response =
                    traktService.createCustomListAsync(
                        token = bearerToken,
                        userSlug = "me",
                        createCustomListRequest = request,
                    ).await()

                val traktId =
                    response.ids?.trakt
                        ?: return@withContext Result.failure(Exception("Trakt did not return an ID for the new list."))

                val dbList =
                    DatabaseCustomList(
                        traktId = traktId,
                        slug = response.ids.slug,
                        name = response.name ?: trimmedName,
                        description = response.description,
                        itemCount = response.item_count ?: 0,
                        updatedAt = response.updated_at,
                        likes = response.likes ?: 0,
                    )
                traktDao.insertCustomList(dbList)
                Result.success(dbList.asDomainModel())
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to create custom list.", moshi)
                logTraktException("HTTP error creating custom list: $userMessage", e)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error creating custom list", e)
                Result.failure(e)
            }
        }
    }

    suspend fun deleteCustomList(
        token: String,
        listTraktId: Int,
    ): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response =
                    traktService.deleteCustomListAsync(
                        token = bearerToken,
                        userSlug = "me",
                        traktId = listTraktId.toString(),
                    ).await()
                if (response.isSuccessful || response.code() == HTTP_NOT_FOUND) {
                    Result.success(Unit)
                } else {
                    val errorBody = response.errorBody()?.stringSuspending()
                    val userMessage = parseTraktApiError(errorBody, "Failed to delete custom list.", moshi)
                    Result.failure(Exception(userMessage))
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to delete custom list.", moshi)
                logTraktException("HTTP error deleting custom list $listTraktId: $userMessage", e)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error deleting custom list $listTraktId", e)
                Result.failure(e)
            }
        }
    }

    suspend fun addShowToCustomList(
        token: String,
        listTraktId: Int,
        showTraktId: Int,
    ): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request =
                    NetworkTraktAddShowToListRequest(
                        shows =
                            listOf(
                                NetworkTraktAddShowToListRequestShow(
                                    ids = NetworkTraktAddShowToListRequestShowIds(trakt = showTraktId),
                                ),
                            ),
                    )
                val response =
                    traktService.addShowToCustomListAsync(
                        token = bearerToken,
                        userSlug = "me",
                        traktId = listTraktId.toString(),
                        networkTraktAddShowToListRequest = request,
                    ).await()
                if (response.added.shows >= 1 || response.existing.shows >= 1) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to add show to custom list."))
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to add show to custom list.", moshi)
                logTraktException("HTTP error adding show $showTraktId to list $listTraktId: $userMessage", e)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error adding show $showTraktId to custom list $listTraktId", e)
                Result.failure(e)
            }
        }
    }

    suspend fun removeShowFromCustomList(
        token: String,
        listTraktId: Int,
        showTraktId: Int,
    ): Result<Unit> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val request =
                    NetworkTraktRemoveShowFromListRequest(
                        shows =
                            listOf(
                                NetworkTraktRemoveShowFromListRequestShow(
                                    ids = NetworkTraktRemoveShowFromListRequestShowIds(trakt = showTraktId),
                                ),
                            ),
                    )
                val response =
                    traktService.removeShowFromCustomListAsync(
                        token = bearerToken,
                        userSlug = "me",
                        traktId = listTraktId.toString(),
                        networkTraktRemoveShowFromListRequest = request,
                    ).await()
                if (
                    response.deleted.shows >= 1 ||
                    response.not_found.shows?.any { it.ids.trakt == showTraktId } == true
                ) {
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("Failed to remove show from custom list."))
                }
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to remove show from custom list.", moshi)
                logTraktException("HTTP error removing show $showTraktId from list $listTraktId: $userMessage", e)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error removing show $showTraktId from custom list $listTraktId", e)
                Result.failure(e)
            }
        }
    }

    suspend fun getUserStats(token: String): Result<TraktUserStats> {
        if (token.isEmpty()) return Result.failure(IllegalArgumentException("Token is empty"))
        return withContext(Dispatchers.IO) {
            try {
                val bearerToken = formatBearerToken(token)
                val response = traktService.getUserStatsAsync(bearerToken).await()
                Result.success(response.asDomainModel())
            } catch (e: HttpException) {
                val errorBody = e.response()?.errorBody()?.stringSuspending()
                val userMessage = parseTraktApiError(errorBody, "Failed to load watch stats.", moshi)
                logTraktException("HTTP error fetching Trakt user stats: $userMessage", e)
                Result.failure(Exception(userMessage, e))
            } catch (e: Exception) {
                logTraktException("Error fetching Trakt user stats", e)
                Result.failure(e)
            }
        }
    }

    companion object {
        const val FAVORITES_LIST_NAME = "Upnext Favorites"
        const val MAX_CANDIDATE_SHOWS = 12
        const val SHOW_PROGRESS_CACHE_TTL_MS = 5 * 60 * 1000L
        private const val MAX_CONCURRENT_TVMAZE_REQUESTS = 3
        private const val MAX_CONCURRENT_PROGRESS_REQUESTS = 3
        private const val WATCHLIST_IMAGE_REQUEST_SPACING_MS = 200L
        private const val HTTP_NOT_FOUND = 404
        private const val HTTP_CONFLICT = 409
    }
}
