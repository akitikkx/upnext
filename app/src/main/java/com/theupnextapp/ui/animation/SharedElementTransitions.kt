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

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
val DefaultSharedElementSpring: BoundsTransform =
    BoundsTransform { _, _ ->
        spring(
            dampingRatio = 0.88f,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = Rect.VisibilityThreshold,
        )
    }

/**
 * Canonical shared transition keys used across the entire app to guarantee deterministic,
 * collision-free matching between source cards and destination heroes regardless of whether
 * TVMaze, Trakt, or IMDB IDs are available on Frame 1.
 */
object SharedTransitionKeys {
    fun showHero(
        showId: String? = null,
        traktId: Int? = null,
        imdbId: String? = null,
        source: String? = null,
    ): String? {
        val normalizedSource = source?.takeIf { it.isNotBlank() }
        val preferTraktOrImdb =
            normalizedSource != null &&
                (normalizedSource.startsWith("similar") || normalizedSource.startsWith("person_filmography"))
        val canonicalId =
            if (preferTraktOrImdb) {
                traktId?.takeIf { it > 0 }?.let { "trakt_$it" }
                    ?: imdbId?.takeIf { it.isNotBlank() && it != "null" }?.let { "imdb_$it" }
                    ?: showId?.takeIf { it.isNotBlank() && it != "null" }?.let { "tv_$it" }
            } else {
                showId?.takeIf { it.isNotBlank() && it != "null" }?.let { "tv_$it" }
                    ?: traktId?.takeIf { it > 0 }?.let { "trakt_$it" }
                    ?: imdbId?.takeIf { it.isNotBlank() && it != "null" }?.let { "imdb_$it" }
            } ?: return null
        return if (normalizedSource != null) {
            "show_hero_${normalizedSource}_$canonicalId"
        } else {
            "show_hero_$canonicalId"
        }
    }

    /**
     * Resolves a stable [showHero] key for detail screens that never mutates when asynchronous
     * summary data (such as a TVMaze ID lookup) arrives after Frame 1. Always derives the key
     * from the originating navigation arguments first so both forward and return transitions match
     * the source list card 100%, falling back to loaded summary IDs only if the arguments had none.
     */
    fun showHeroForDetail(
        argShowId: String? = null,
        argTraktId: Int? = null,
        argImdbId: String? = null,
        argSource: String? = null,
        summaryShowId: Int? = null,
        summaryImdbId: String? = null,
    ): String? =
        showHero(
            showId = argShowId,
            traktId = argTraktId,
            imdbId = argImdbId,
            source = argSource,
        ) ?: showHero(
            showId = summaryShowId?.takeIf { it > 0 }?.toString(),
            traktId = argTraktId,
            imdbId = summaryImdbId,
            source = argSource,
        )

    fun seasonHero(
        showId: String? = null,
        traktId: Int? = null,
        seasonNumber: Int?,
    ): String? {
        val season = seasonNumber ?: return null
        val showKey =
            showId?.takeIf { it.isNotBlank() && it != "null" }
                ?: traktId?.takeIf { it > 0 }?.toString()
                ?: "show"
        return "season_hero_${showKey}_s$season"
    }

    fun episodeHero(
        showTraktId: Int? = null,
        showId: Int? = null,
        seasonNumber: Int?,
        episodeNumber: Int?,
        source: String? = null,
    ): String? {
        val season = seasonNumber ?: return null
        val episode = episodeNumber ?: return null
        val showKey =
            showTraktId?.takeIf { it > 0 }?.let { "trakt_$it" }
                ?: showId?.takeIf { it > 0 }?.let { "tv_$it" }
                ?: "show"
        val normalizedSource = source?.takeIf { it.isNotBlank() }
        return if (normalizedSource != null) {
            "episode_hero_${normalizedSource}_${showKey}_s${season}_e$episode"
        } else {
            "episode_hero_${showKey}_s${season}_e$episode"
        }
    }

    fun personAvatar(
        personId: String?,
        source: String? = null,
    ): String? {
        val id = personId?.takeIf { it.isNotBlank() && it != "null" } ?: return null
        val normalizedSource = source?.takeIf { it.isNotBlank() }
        return if (normalizedSource != null) {
            "person_avatar_${normalizedSource}_$id"
        } else {
            "person_avatar_$id"
        }
    }

    fun personPhoto(
        personId: String?,
        index: Int,
    ): String = "person_photo_${personId.orEmpty()}_$index"
}

/**
 * Resolves the active [AnimatedVisibilityScope] for shared transitions.
 *
 * When a list-detail pane transition (`AnimatedPane`) is actively running, the pane's
 * [LocalAnimatedVisibilityScope] is preferred over [LocalNavAnimatedContentScope] so that
 * list cards in `listPane` and the first detail screen in `detailPane` animate in lockstep.
 * Once the detail pane is settled, intra-detail transitions automatically use [LocalNavAnimatedContentScope].
 */
@Composable
internal fun resolveActiveAnimatedVisibilityScope(): AnimatedVisibilityScope? {
    val navScope = runCatching { LocalNavAnimatedContentScope.current }.getOrNull()
    val paneScope = LocalAnimatedVisibilityScope.current
    return when {
        paneScope != null && paneScope.transition.currentState != paneScope.transition.targetState -> paneScope
        navScope != null -> navScope
        else -> paneScope
    }
}

/**
 * Applies a shared element transition when both [LocalSharedTransitionScope] and
 * a valid [AnimatedVisibilityScope] are present and [LocalReducedMotion] is false.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElementIfAvailable(
    key: Any?,
    boundsTransform: BoundsTransform = DefaultSharedElementSpring,
    clipShape: Shape? = null,
): Modifier {
    if (key == null || LocalReducedMotion.current) return this

    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedVisibilityScope = resolveActiveAnimatedVisibilityScope() ?: return this

    return with(sharedTransitionScope) {
        val state = rememberSharedContentState(key = key)
        if (clipShape != null) {
            this@sharedElementIfAvailable.sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                clipInOverlayDuringTransition = OverlayClip(clipShape),
            )
        } else {
            this@sharedElementIfAvailable.sharedElement(
                sharedContentState = state,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
            )
        }
    }
}

private const val OVERLAY_CHROME_ENTER_MS = 240
private const val OVERLAY_CHROME_EXIT_MS = 150

/**
 * Renders floating overlay chrome (such as back buttons and hero titles) above active shared
 * element transitions and smoothly crossfades it in/out so it never pops after the hero lands.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.renderInSharedTransitionOverlayIfAvailable(
    zIndexInOverlay: Float = 1f,
): Modifier {
    if (LocalReducedMotion.current) return this

    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedVisibilityScope = resolveActiveAnimatedVisibilityScope() ?: return this

    return with(sharedTransitionScope) {
        with(animatedVisibilityScope) {
            this@renderInSharedTransitionOverlayIfAvailable
                .renderInSharedTransitionScopeOverlay(zIndexInOverlay = zIndexInOverlay)
                .animateEnterExit(
                    enter = fadeIn(animationSpec = tween(durationMillis = OVERLAY_CHROME_ENTER_MS)),
                    exit = fadeOut(animationSpec = tween(durationMillis = OVERLAY_CHROME_EXIT_MS)),
                )
        }
    }
}

/**
 * Applies a shared bounds transition with smooth [ContentScale.Crop] scaling when
 * both [LocalSharedTransitionScope] and a valid [AnimatedVisibilityScope] are present
 * and [LocalReducedMotion] is false. Ideal for poster-to-backdrop and avatar-to-portrait
 * transitions where source and destination have different aspect ratios.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedBoundsIfAvailable(
    key: Any?,
    boundsTransform: BoundsTransform = DefaultSharedElementSpring,
    clipShape: Shape? = null,
    contentScale: ContentScale = ContentScale.Crop,
    alignment: Alignment = Alignment.Center,
): Modifier {
    if (key == null || LocalReducedMotion.current) return this

    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedVisibilityScope = resolveActiveAnimatedVisibilityScope() ?: return this

    return with(sharedTransitionScope) {
        val state = rememberSharedContentState(key = key)
        val resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(contentScale, alignment)
        if (clipShape != null) {
            this@sharedBoundsIfAvailable.sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
                clipInOverlayDuringTransition = OverlayClip(clipShape),
            )
        } else {
            this@sharedBoundsIfAvailable.sharedBounds(
                sharedContentState = state,
                animatedVisibilityScope = animatedVisibilityScope,
                boundsTransform = boundsTransform,
                resizeMode = resizeMode,
            )
        }
    }
}
