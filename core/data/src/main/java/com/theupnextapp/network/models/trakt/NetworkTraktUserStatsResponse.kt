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

package com.theupnextapp.network.models.trakt

import com.theupnextapp.domain.TraktUserStats

data class NetworkTraktUserStatsResponse(
    val shows: NetworkTraktUserStatsShows? = null,
    val episodes: NetworkTraktUserStatsEpisodes? = null,
    val ratings: NetworkTraktUserStatsRatings? = null,
    val lists: NetworkTraktUserStatsLists? = null,
    val watchlist: NetworkTraktUserStatsWatchlist? = null,
)

data class NetworkTraktUserStatsShows(
    val watched: Int? = null,
    val collected: Int? = null,
    val ratings: Int? = null,
    val comments: Int? = null,
)

data class NetworkTraktUserStatsEpisodes(
    val plays: Int? = null,
    val watched: Int? = null,
    val minutes: Int? = null,
    val collected: Int? = null,
    val ratings: Int? = null,
    val comments: Int? = null,
)

data class NetworkTraktUserStatsRatings(
    val total: Int? = null,
    val distribution: Map<String, Int>? = null,
)

data class NetworkTraktUserStatsLists(
    val personal: Int? = null,
    val collaborated: Int? = null,
    val liked: Int? = null,
)

data class NetworkTraktUserStatsWatchlist(
    val movies: Int? = null,
    val shows: Int? = null,
    val seasons: Int? = null,
    val episodes: Int? = null,
)

fun NetworkTraktUserStatsResponse.asDomainModel(): TraktUserStats {
    val parsedDistribution =
        ratings?.distribution
            ?.entries
            ?.mapNotNull { (key, value) ->
                val score = key.toIntOrNull()
                if (score != null && score in 1..MAX_TRAKT_RATING && value >= 0) {
                    score to value
                } else {
                    null
                }
            }
            ?.toMap()
            .orEmpty()

    return TraktUserStats(
        episodesPlays = episodes?.plays ?: 0,
        episodesWatched = episodes?.watched ?: 0,
        episodesMinutes = episodes?.minutes ?: 0,
        episodesCollected = episodes?.collected ?: 0,
        episodesRatings = episodes?.ratings ?: 0,
        showsWatched = shows?.watched ?: 0,
        showsCollected = shows?.collected ?: 0,
        showsRatings = shows?.ratings ?: 0,
        ratingsTotal = ratings?.total ?: 0,
        ratingsDistribution = parsedDistribution,
        watchlistShows = watchlist?.shows ?: 0,
        personalLists = lists?.personal ?: 0,
    )
}

private const val MAX_TRAKT_RATING = 10
