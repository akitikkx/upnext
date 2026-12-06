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

package com.theupnextapp.repository

import com.theupnextapp.common.CrashlyticsHelper
import com.theupnextapp.database.UpnextDao
import com.theupnextapp.domain.EpisodeDetail
import com.theupnextapp.domain.EpisodePeople
import com.theupnextapp.domain.Result
import com.theupnextapp.domain.ShowCast
import com.theupnextapp.domain.ShowDetailSummary
import com.theupnextapp.domain.ShowNextEpisode
import com.theupnextapp.domain.ShowPreviousEpisode
import com.theupnextapp.domain.ShowSeason
import com.theupnextapp.domain.ShowSeasonEpisode
import com.theupnextapp.domain.TmdbWatchProvider
import com.theupnextapp.domain.TmdbWatchProviders
import com.theupnextapp.domain.TraktCast
import com.theupnextapp.domain.TraktCrew
import com.theupnextapp.domain.TraktSeason
import com.theupnextapp.domain.safeApiCall
import com.theupnextapp.network.TmdbService
import com.theupnextapp.network.TraktService
import com.theupnextapp.network.TvMazeService
import com.theupnextapp.network.models.tmdb.NetworkTmdbPersonImagesResponse
import com.theupnextapp.network.models.tmdb.NetworkTmdbPersonTvCreditsResponse
import com.theupnextapp.network.models.trakt.asDomainModel
import com.theupnextapp.network.models.tvmaze.NetworkTvMazeShowLookupResponse
import com.theupnextapp.network.models.tvmaze.asDomainModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import retrofit2.HttpException
import timber.log.Timber
import java.util.concurrent.ConcurrentHashMap

class ShowDetailRepositoryImpl(
    upnextDao: UpnextDao,
    tvMazeService: TvMazeService,
    private val traktService: TraktService,
    private val tmdbService: TmdbService,
    private val crashlytics: CrashlyticsHelper,
) : BaseRepository(upnextDao = upnextDao, tvMazeService = tvMazeService), ShowDetailRepository {
    private val episodeDetailsCache = ConcurrentHashMap<String, EpisodeDetail>()
    private val episodePeopleCache = ConcurrentHashMap<String, EpisodePeople>()
    private val traktSeasonsCache = ConcurrentHashMap<Int, List<TraktSeason>>()
    private val watchProvidersCache = ConcurrentHashMap<String, TmdbWatchProviders>()
    private val personImageCache = ConcurrentHashMap<Int, String>()
    private val tmdbPersonImageDispatcher =
        Dispatchers.IO.limitedParallelism(MAX_CONCURRENT_TMDB_PERSON_REQUESTS)
    override fun getShowSummary(showId: Int): Flow<Result<ShowDetailSummary>> {
        return flow {
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tvMazeService.getShowSummaryAsync(showId.toString()).await().asDomainModel()
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getShowLookup(imdbId: String): Flow<Result<NetworkTvMazeShowLookupResponse>> {
        return flow {
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tvMazeService.getShowLookupAsync(imdbId).await()
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getPreviousEpisode(episodeRef: String?): Flow<Result<ShowPreviousEpisode>> {
        return flow {
            emit(Result.Loading(true))
            val previousEpisodeLink =
                episodeRef?.substring(
                    episodeRef.lastIndexOf("/") + 1,
                    episodeRef.length,
                )?.replace("/", "")

            if (!previousEpisodeLink.isNullOrEmpty()) {
                val response =
                    safeApiCall(Dispatchers.IO) {
                        tvMazeService.getPreviousEpisodeAsync(
                            previousEpisodeLink.replace("/", ""),
                        ).await().asDomainModel()
                    }

                when (response) {
                    is Result.NetworkError -> crashlytics.recordException(response.exception)
                    is Result.GenericError -> crashlytics.recordException(response.exception)
                    is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                    else -> { /* No action for Success or Loading */ }
                }

                emit(Result.Loading(false))
                emit(response)
            } else {
                emit(Result.Loading(false))
            }
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getNextEpisode(episodeRef: String?): Flow<Result<ShowNextEpisode>> {
        return flow {
            emit(Result.Loading(true))
            val nextEpisodeLink =
                episodeRef?.substring(
                    episodeRef.lastIndexOf("/") + 1,
                    episodeRef.length,
                )?.replace("/", "")

            if (!nextEpisodeLink.isNullOrEmpty()) {
                val response =
                    safeApiCall(Dispatchers.IO) {
                        tvMazeService.getNextEpisodeAsync(
                            nextEpisodeLink.replace("/", ""),
                        ).await().asDomainModel()
                    }

                when (response) {
                    is Result.NetworkError -> crashlytics.recordException(response.exception)
                    is Result.GenericError -> crashlytics.recordException(response.exception)
                    is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                    else -> { /* No action for Success or Loading */ }
                }

                emit(Result.Loading(false))
                emit(response)
            } else {
                emit(Result.Loading(false))
            }
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getShowCast(showId: Int): Flow<Result<List<ShowCast>>> {
        return flow {
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tvMazeService.getShowCastAsync(showId.toString()).await().asDomainModel()
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getShowSeasons(showId: Int): Flow<Result<List<ShowSeason>>> {
        return flow {
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tvMazeService.getShowSeasonsAsync(showId.toString()).await().asDomainModel()
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getTraktShowSeasons(traktId: Int): Flow<Result<List<TraktSeason>>> {
        return flow {
            val cached = traktSeasonsCache[traktId]
            if (cached != null) {
                emit(Result.Success(cached))
                return@flow
            }

            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    traktService.getShowSeasonsAsync(traktId.toString()).await().map { it.asDomainModel() }
                }

            when (response) {
                is Result.Success -> traktSeasonsCache[traktId] = response.data
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the trakt seasons repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getShowSeasonEpisodes(
        showId: Int,
        seasonNumber: Int,
    ): Flow<Result<List<ShowSeasonEpisode>>> {
        return flow {
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tvMazeService.getSeasonEpisodesAsync(showId.toString()).await().asDomainModel()
                        .filter { it.season == seasonNumber }
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getShowWatchProviders(
        imdbID: String?,
        tmdbID: Int?,
        countryCode: String,
    ): Flow<Result<TmdbWatchProviders>> {
        return flow {
            val resolvedCountry = countryCode.ifBlank { "US" }
            val cacheKey = "${tmdbID ?: imdbID}-$resolvedCountry"
            val cached = watchProvidersCache[cacheKey]
            if (cached != null) {
                emit(Result.Success(cached))
                return@flow
            }

            emit(Result.Loading(true))
            var targetTmdbId = tmdbID

            if (targetTmdbId == null) {
                if (imdbID.isNullOrBlank()) {
                    val emptyProviders = TmdbWatchProviders(
                        id = null,
                        providers = emptyList(),
                        countryCode = resolvedCountry,
                    )
                    emit(Result.Loading(false))
                    emit(Result.Success(emptyProviders))
                    return@flow
                }

                // Extract TMDb ID using Trakt idLookup
                val idLookupResponse = safeApiCall(Dispatchers.IO) {
                    traktService.idLookupAsync(idType = "imdb", id = imdbID).await()
                }
                if (idLookupResponse is Result.Success) {
                    targetTmdbId = idLookupResponse.data?.firstOrNull()?.show?.ids?.tmdb
                }

                // Fallback to getShowInfoAsync if lookup failed
                if (targetTmdbId == null) {
                    val fallbackResponse = safeApiCall(Dispatchers.IO) {
                        traktService.getShowInfoAsync(imdbID).await()
                    }
                    if (fallbackResponse is Result.Success) {
                        targetTmdbId = fallbackResponse.data?.ids?.tmdb
                    }
                }
            }

            if (targetTmdbId == null || targetTmdbId <= 0) {
                val emptyProviders = TmdbWatchProviders(
                    id = null,
                    providers = emptyList(),
                    countryCode = resolvedCountry,
                )
                emit(Result.Loading(false))
                emit(Result.Success(emptyProviders))
                return@flow
            }

            // With valid TMDb ID retrieved, fetch the providers
            val tmdbProvidersResponse = safeApiCall(Dispatchers.IO) {
                tmdbService.getShowWatchProvidersAsync(targetTmdbId).await()
            }

            when (tmdbProvidersResponse) {
                is Result.NetworkError -> crashlytics.recordException(tmdbProvidersResponse.exception)
                is Result.GenericError -> crashlytics.recordException(tmdbProvidersResponse.exception)
                is Result.Error -> tmdbProvidersResponse.exception?.let { crashlytics.recordException(it) }

                is Result.Success -> {
                    val results = tmdbProvidersResponse.data?.results ?: emptyMap()
                    val key = results.keys.firstOrNull { it.equals(resolvedCountry, ignoreCase = true) }
                    val countryNode = if (key != null) results[key] else null

                    val parsedProvidersList = mutableListOf<TmdbWatchProvider>()

                    countryNode?.flatrate?.forEach {
                        if (it.provider_id != null && it.provider_name != null && it.logo_path != null) {
                            parsedProvidersList.add(
                                TmdbWatchProvider(
                                    id = it.provider_id,
                                    name = it.provider_name,
                                    logoUrl = it.logo_path,
                                    tier = "Stream",
                                    displayPriority = it.display_priority ?: 999,
                                ),
                            )
                        }
                    }

                    countryNode?.free?.forEach {
                        if (it.provider_id != null && it.provider_name != null && it.logo_path != null) {
                            parsedProvidersList.add(
                                TmdbWatchProvider(
                                    id = it.provider_id,
                                    name = it.provider_name,
                                    logoUrl = it.logo_path,
                                    tier = "Free",
                                    displayPriority = it.display_priority ?: 999,
                                ),
                            )
                        }
                    }

                    countryNode?.ads?.forEach {
                        if (it.provider_id != null && it.provider_name != null && it.logo_path != null) {
                            parsedProvidersList.add(
                                TmdbWatchProvider(
                                    id = it.provider_id,
                                    name = it.provider_name,
                                    logoUrl = it.logo_path,
                                    tier = "Free with Ads",
                                    displayPriority = it.display_priority ?: 999,
                                ),
                            )
                        }
                    }

                    countryNode?.buy?.forEach {
                        if (it.provider_id != null && it.provider_name != null && it.logo_path != null) {
                            parsedProvidersList.add(
                                TmdbWatchProvider(
                                    id = it.provider_id,
                                    name = it.provider_name,
                                    logoUrl = it.logo_path,
                                    tier = "Buy",
                                    displayPriority = it.display_priority ?: 999,
                                ),
                            )
                        }
                    }

                    countryNode?.rent?.forEach {
                        if (it.provider_id != null && it.provider_name != null && it.logo_path != null) {
                            parsedProvidersList.add(
                                TmdbWatchProvider(
                                    id = it.provider_id,
                                    name = it.provider_name,
                                    logoUrl = it.logo_path,
                                    tier = "Rent",
                                    displayPriority = it.display_priority ?: 999,
                                ),
                            )
                        }
                    }

                    val sortedProviders = parsedProvidersList
                        .distinctBy { "${it.id}-${it.tier}" }
                        .sortedBy { it.displayPriority }

                    val domainProviders = TmdbWatchProviders(
                        id = targetTmdbId,
                        providers = sortedProviders,
                        link = countryNode?.link,
                        countryCode = resolvedCountry,
                    )

                    watchProvidersCache[cacheKey] = domainProviders
                    emit(Result.Loading(false))
                    emit(Result.Success(domainProviders))
                    return@flow
                }
                else -> {}
            }

            val emptyProviders = TmdbWatchProviders(
                id = targetTmdbId,
                providers = emptyList(),
                countryCode = resolvedCountry,
            )
            watchProvidersCache[cacheKey] = emptyProviders
            emit(Result.Loading(false))
            emit(Result.Success(emptyProviders))
        }
        .catch {
            crashlytics.recordException(it)
            emit(Result.Loading(false))
            emit(Result.Error(it, "An unexpected error occurred in the watch providers repository flow."))
        }
        .flowOn(Dispatchers.IO)
    }

    override fun getEpisodeDetails(
        traktId: Int,
        seasonNumber: Int,
        episodeNumber: Int,
    ): Flow<Result<EpisodeDetail>> {
        return flow {
            val cacheKey = "$traktId-$seasonNumber-$episodeNumber"
            val cached = episodeDetailsCache[cacheKey]
            if (cached != null) {
                emit(Result.Success(cached))
                return@flow
            }

            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    traktService.getEpisodeAsync(
                        id = traktId.toString(),
                        season = seasonNumber,
                        episode = episodeNumber,
                    ).await().asDomainModel()
                }

            when (response) {
                is Result.Success -> episodeDetailsCache[cacheKey] = response.data
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }.catch {
            crashlytics.recordException(it)
            emit(Result.Loading(false))
            emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
        }.flowOn(Dispatchers.IO)
    }

    override fun getEpisodePeople(
        traktId: Int,
        seasonNumber: Int,
        episodeNumber: Int,
    ): Flow<Result<EpisodePeople>> {
        return flow<Result<EpisodePeople>> {
            val cacheKey = "$traktId-$seasonNumber-$episodeNumber"
            val cached = episodePeopleCache[cacheKey]
            if (cached != null) {
                emit(Result.Success(cached))
                return@flow
            }

            try {
                emit(Result.Loading(true))
                val episodePeople = traktService.getEpisodePeopleAsync(
                    id = traktId.toString(),
                    season = seasonNumber,
                    episode = episodeNumber,
                ).await().asDomainModel()

                val uniqueTmdbIds =
                    buildSet {
                        episodePeople.cast?.mapNotNullTo(this) { it.tmdbId?.takeIf { id -> id > 0 } }
                        episodePeople.guestStars?.mapNotNullTo(this) { it.tmdbId?.takeIf { id -> id > 0 } }
                        episodePeople.crew?.mapNotNullTo(this) { it.tmdbId?.takeIf { id -> id > 0 } }
                    }
                val resolvedImages = fetchUniquePersonImages(uniqueTmdbIds)

                val result =
                    EpisodePeople(
                        cast =
                            episodePeople.cast?.map { star ->
                                val imagePath = star.tmdbId?.let { resolvedImages[it] }
                                if (imagePath != null) star.copy(originalImageUrl = imagePath) else star
                            },
                        guestStars =
                            episodePeople.guestStars?.map { star ->
                                val imagePath = star.tmdbId?.let { resolvedImages[it] }
                                if (imagePath != null) star.copy(originalImageUrl = imagePath) else star
                            },
                        crew =
                            episodePeople.crew?.map { member ->
                                val imagePath = member.tmdbId?.let { resolvedImages[it] }
                                if (imagePath != null) member.copy(originalImageUrl = imagePath) else member
                            },
                    )

                episodePeopleCache[cacheKey] = result
                emit(Result.Success(result))
                emit(Result.Loading(false))
            } catch (e: Exception) {
                crashlytics.recordException(e)
                emit(Result.Loading(false))
                emit(Result.Error(e, "An unexpected error occurred in the repository flow."))
            }
        }.flowOn(Dispatchers.IO)
    }

    private suspend fun fetchUniquePersonImages(tmdbIds: Set<Int>): Map<Int, String> {
        if (tmdbIds.isEmpty()) return emptyMap()
        val results = mutableMapOf<Int, String>()
        val idsToFetch = mutableListOf<Int>()

        tmdbIds.forEach { tmdbId ->
            val cached = personImageCache[tmdbId]
            if (cached != null) {
                if (cached.isNotEmpty()) {
                    results[tmdbId] = cached
                }
            } else {
                idsToFetch.add(tmdbId)
            }
        }

        if (idsToFetch.isNotEmpty()) {
            val fetched =
                coroutineScope {
                    idsToFetch.map { tmdbId ->
                        async(tmdbPersonImageDispatcher) {
                            fetchSinglePersonImage(tmdbId)
                        }
                    }.awaitAll()
                }
            fetched.forEach { (tmdbId, imagePath) ->
                if (!imagePath.isNullOrEmpty()) {
                    results[tmdbId] = imagePath
                }
            }
        }
        return results
    }

    private suspend fun fetchSinglePersonImage(tmdbId: Int): Pair<Int, String?> {
        return try {
            val imagesResponse = tmdbService.getPersonImagesAsync(tmdbId).await()
            val imagePath = imagesResponse.profiles?.firstOrNull()?.file_path.orEmpty()
            personImageCache[tmdbId] = imagePath
            tmdbId to imagePath.ifEmpty { null }
        } catch (e: HttpException) {
            if (e.code() == HTTP_NOT_FOUND) {
                personImageCache[tmdbId] = ""
            }
            Timber.d(e, "TMDB person image lookup failed (HTTP %d) for %d", e.code(), tmdbId)
            tmdbId to null
        } catch (e: Exception) {
            Timber.e(e, "Error fetching person images for %d", tmdbId)
            tmdbId to null
        }
    }

    override fun getPersonTvCredits(personId: Int): Flow<Result<NetworkTmdbPersonTvCreditsResponse>> {
        return flow {
            if (personId <= 0) {
                emit(Result.Success(NetworkTmdbPersonTvCreditsResponse(cast = emptyList(), id = null)))
                return@flow
            }
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tmdbService.getPersonTvCreditsAsync(personId).await()
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    override fun getPersonImages(personId: Int): Flow<Result<NetworkTmdbPersonImagesResponse>> {
        return flow {
            if (personId <= 0) {
                emit(Result.Success(NetworkTmdbPersonImagesResponse(id = null, profiles = emptyList())))
                return@flow
            }
            emit(Result.Loading(true))
            val response =
                safeApiCall(Dispatchers.IO) {
                    tmdbService.getPersonImagesAsync(personId).await()
                }

            when (response) {
                is Result.NetworkError -> crashlytics.recordException(response.exception)
                is Result.GenericError -> crashlytics.recordException(response.exception)
                is Result.Error -> response.exception?.let { crashlytics.recordException(it) }
                else -> { /* No action for Success or Loading */ }
            }

            emit(Result.Loading(false))
            emit(response)
        }
            .catch {
                crashlytics.recordException(it)
                emit(Result.Loading(false))
                emit(Result.Error(it, "An unexpected error occurred in the repository flow."))
            }
            .flowOn(Dispatchers.IO)
    }

    companion object {
        private const val MAX_CONCURRENT_TMDB_PERSON_REQUESTS = 4
        private const val HTTP_NOT_FOUND = 404
    }
}
