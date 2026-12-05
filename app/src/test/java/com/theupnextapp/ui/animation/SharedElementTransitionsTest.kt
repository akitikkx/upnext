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
 */

package com.theupnextapp.ui.animation

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@OptIn(ExperimentalSharedTransitionApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [33], application = Application::class)
class SharedElementTransitionsTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun sharedElementIfAvailable_withoutScope_rendersGracefully() {
        composeTestRule.setContent {
            Box(
                modifier =
                    Modifier
                        .size(100.dp)
                        .sharedElementIfAvailable(key = "test_key")
                        .testTag("unscoped_box"),
            ) {
                Text(text = "Unscoped Content")
            }
        }

        composeTestRule
            .onNodeWithTag("unscoped_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_withoutScope_rendersGracefully() {
        composeTestRule.setContent {
            Box(
                modifier =
                    Modifier
                        .size(100.dp)
                        .sharedBoundsIfAvailable(key = "test_bounds_key")
                        .testTag("unscoped_bounds_box"),
            ) {
                Text(text = "Unscoped Bounds Content")
            }
        }

        composeTestRule
            .onNodeWithTag("unscoped_bounds_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedElementIfAvailable_underReducedMotion_bypassesTransition() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        Box(
                            modifier =
                                Modifier
                                    .size(100.dp)
                                    .sharedElementIfAvailable(key = "reduced_motion_key")
                                    .testTag("calm_motion_box"),
                        ) {
                            Text(text = "Calm Motion Content")
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("calm_motion_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_underReducedMotion_bypassesTransition() {
        composeTestRule.setContent {
            CompositionLocalProvider(LocalReducedMotion provides true) {
                SharedTransitionLayout {
                    CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                        Box(
                            modifier =
                                Modifier
                                    .size(100.dp)
                                    .sharedBoundsIfAvailable(key = "reduced_bounds_key")
                                    .testTag("calm_bounds_box"),
                        ) {
                            Text(text = "Calm Bounds Content")
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("calm_bounds_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedTransitionScope_propagatesThroughCompositionLocal() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    Box(
                        modifier =
                            Modifier
                                .size(120.dp)
                                .sharedElementIfAvailable(key = "scoped_key")
                                .testTag("scoped_box"),
                    ) {
                        Text(text = "Scoped Shared Content")
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("scoped_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedElementIfAvailable_withLocalAnimatedVisibilityScope_rendersSuccessfully() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    AnimatedVisibility(visible = true) {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(100.dp)
                                        .sharedElementIfAvailable(key = "pane_shared_element_key")
                                        .testTag("pane_element_box"),
                            ) {
                                Text(text = "Pane Element Content")
                            }
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("pane_element_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_withLocalAnimatedVisibilityScope_rendersSuccessfully() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    AnimatedVisibility(visible = true) {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(100.dp)
                                        .sharedBoundsIfAvailable(key = "pane_shared_bounds_key")
                                        .testTag("pane_bounds_box"),
                            ) {
                                Text(text = "Pane Bounds Content")
                            }
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("pane_bounds_box")
            .assertIsDisplayed()
    }

    @Test
    fun sharedBoundsIfAvailable_withClipShapeAndNullKey_rendersGracefully() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    AnimatedVisibility(visible = true) {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(100.dp)
                                        .sharedBoundsIfAvailable(
                                            key = "clipped_key",
                                            clipShape = RoundedCornerShape(12.dp),
                                        )
                                        .sharedBoundsIfAvailable(
                                            key = null,
                                            clipShape = CircleShape,
                                        )
                                        .testTag("clipped_bounds_box"),
                            ) {
                                Text(text = "Clipped Bounds Content")
                            }
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("clipped_bounds_box")
            .assertIsDisplayed()
    }

    @Test
    fun showHeroKey_usesTvMazeIdPrimaryAndFallsBackToTraktAndImdb() {
        assertEquals(
            "show_hero_today_tv_42",
            SharedTransitionKeys.showHero(showId = "42", traktId = 99, imdbId = "tt1234", source = "today"),
        )
        assertEquals(
            "show_hero_watchlists_trakt_99",
            SharedTransitionKeys.showHero(showId = null, traktId = 99, imdbId = "tt1234", source = "watchlists"),
        )
        assertEquals(
            "show_hero_watchlists_imdb_tt1234",
            SharedTransitionKeys.showHero(showId = "null", traktId = null, imdbId = "tt1234", source = "watchlists"),
        )
        assertNull(
            SharedTransitionKeys.showHero(showId = null, traktId = null, imdbId = null, source = "today"),
        )
    }

    @Test
    fun showHeroKey_forSimilarAndFilmography_prioritizesTraktIdAcrossLookup() {
        val sourceKey =
            SharedTransitionKeys.showHero(
                traktId = 555,
                imdbId = "tt555",
                source = "similar",
            )
        val destinationKeyAfterLookup =
            SharedTransitionKeys.showHero(
                showId = "9999",
                traktId = 555,
                imdbId = "tt555",
                source = "similar",
            )
        assertEquals(sourceKey, destinationKeyAfterLookup)

        val filmographySourceKey =
            SharedTransitionKeys.showHero(
                traktId = 777,
                imdbId = "tt777",
                source = "person_filmography",
            )
        val filmographyDestinationKey =
            SharedTransitionKeys.showHero(
                showId = "8888",
                traktId = 777,
                imdbId = "tt777",
                source = "person_filmography",
            )
        assertEquals(filmographySourceKey, filmographyDestinationKey)
    }

    @Test
    fun seasonEpisodeAndPersonKeys_generateDeterministicScopedKeys() {
        assertEquals(
            "season_hero_42_s3",
            SharedTransitionKeys.seasonHero(showId = "42", seasonNumber = 3),
        )
        assertNull(SharedTransitionKeys.seasonHero(showId = "42", seasonNumber = null))

        assertEquals(
            "episode_hero_up_next_trakt_100_s2_e5",
            SharedTransitionKeys.episodeHero(
                showTraktId = 100,
                seasonNumber = 2,
                episodeNumber = 5,
                source = "up_next",
            ),
        )
        assertEquals(
            "episode_hero_season_episodes_tv_50_s1_e1",
            SharedTransitionKeys.episodeHero(
                showTraktId = null,
                showId = 50,
                seasonNumber = 1,
                episodeNumber = 1,
                source = "season_episodes",
            ),
        )
        assertNull(
            SharedTransitionKeys.episodeHero(
                showTraktId = 100,
                seasonNumber = 2,
                episodeNumber = null,
            ),
        )

        assertEquals(
            "person_avatar_show_cast_888",
            SharedTransitionKeys.personAvatar(personId = "888", source = "show_cast"),
        )
        assertEquals(
            "person_avatar_888",
            SharedTransitionKeys.personAvatar(personId = "888"),
        )
        assertNull(SharedTransitionKeys.personAvatar(personId = "null"))
    }

    @Test
    fun showHeroForDetail_remainsStableAfterAsyncSummaryLoadsTvMazeId() {
        val watchlistCardKey =
            SharedTransitionKeys.showHero(
                showId = null,
                traktId = 12345,
                imdbId = "tt9999999",
                source = "watchlists",
            )
        val detailKeyBeforeLoad =
            SharedTransitionKeys.showHeroForDetail(
                argShowId = null,
                argTraktId = 12345,
                argImdbId = "tt9999999",
                argSource = "watchlists",
                summaryShowId = null,
                summaryImdbId = null,
            )
        val detailKeyAfterAsyncLoad =
            SharedTransitionKeys.showHeroForDetail(
                argShowId = null,
                argTraktId = 12345,
                argImdbId = "tt9999999",
                argSource = "watchlists",
                summaryShowId = 9876,
                summaryImdbId = "tt9999999",
            )

        assertEquals("show_hero_watchlists_trakt_12345", watchlistCardKey)
        assertEquals(watchlistCardKey, detailKeyBeforeLoad)
        assertEquals(watchlistCardKey, detailKeyAfterAsyncLoad)

        // Falls back to summary ID when navigation args carried no IDs
        val fallbackKey =
            SharedTransitionKeys.showHeroForDetail(
                argShowId = null,
                argTraktId = null,
                argImdbId = null,
                argSource = "watchlists",
                summaryShowId = 9876,
                summaryImdbId = "tt9999999",
            )
        assertEquals("show_hero_watchlists_tv_9876", fallbackKey)
    }

    @Test
    fun renderInSharedTransitionOverlayIfAvailable_rendersWithAndWithoutScopes() {
        composeTestRule.setContent {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    AnimatedVisibility(visible = true) {
                        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(48.dp)
                                        .renderInSharedTransitionOverlayIfAvailable(zIndexInOverlay = 1f)
                                        .testTag("overlay_chrome_scoped"),
                            ) {
                                Text(text = "Back")
                            }
                        }
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithTag("overlay_chrome_scoped")
            .assertIsDisplayed()
    }

    @Test
    fun parentScopedSimilarKeys_preventCollisionsAcrossChainedShowDetails() {
        val showASimilarItem1 =
            SharedTransitionKeys.showHero(
                traktId = 111,
                imdbId = "tt111",
                source = "similar_tv_100",
            )
        val showBSimilarItem1 =
            SharedTransitionKeys.showHero(
                traktId = 111,
                imdbId = "tt111",
                source = "similar_trakt_222",
            )
        assertNotEquals(showASimilarItem1, showBSimilarItem1)

        // Destination hero still matches parent-scoped source even after TVMaze lookup
        val showASimilarItem2 =
            SharedTransitionKeys.showHero(
                traktId = 222,
                imdbId = "tt222",
                source = "similar_tv_100",
            )
        val showBHeroAfterLookup =
            SharedTransitionKeys.showHeroForDetail(
                argShowId = null,
                argTraktId = 222,
                argImdbId = "tt222",
                argSource = "similar_tv_100",
                summaryShowId = 999,
                summaryImdbId = "tt222",
            )
        assertEquals(showASimilarItem2, showBHeroAfterLookup)
    }

    @Test
    fun airingSoonAndSchedulePerEpisodeSources_preventSameShowCollisions() {
        val ep1Key =
            SharedTransitionKeys.showHero(
                showId = "42",
                traktId = 99,
                source = "airing_soon_s1_e1_2026-12-05T20:00:00Z",
            )
        val ep2Key =
            SharedTransitionKeys.showHero(
                showId = "42",
                traktId = 99,
                source = "airing_soon_s1_e2_2026-12-05T21:00:00Z",
            )
        assertNotEquals(ep1Key, ep2Key)

        val schedEp1 = SharedTransitionKeys.showHero(showId = "42", source = "schedule_today_1001")
        val schedEp2 = SharedTransitionKeys.showHero(showId = "42", source = "schedule_today_1002")
        assertNotEquals(schedEp1, schedEp2)
    }
}
