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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

val LocalAnimatedVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
val DefaultSharedElementSpring: BoundsTransform =
    BoundsTransform { _, _ ->
        spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMediumLow,
            visibilityThreshold = Rect.VisibilityThreshold,
        )
    }

/**
 * Applies a shared element transition when both [LocalSharedTransitionScope] and
 * a valid [AnimatedVisibilityScope] (either [LocalNavAnimatedContentScope] or
 * [LocalAnimatedVisibilityScope]) are present and [LocalReducedMotion] is false.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedElementIfAvailable(
    key: Any,
    boundsTransform: BoundsTransform = DefaultSharedElementSpring,
): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    if (isReducedMotion) return this

    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedVisibilityScope =
        runCatching { LocalNavAnimatedContentScope.current }.getOrNull()
            ?: LocalAnimatedVisibilityScope.current
            ?: return this

    return with(sharedTransitionScope) {
        this@sharedElementIfAvailable.sharedElement(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = boundsTransform,
        )
    }
}

/**
 * Applies a shared bounds transition when both [LocalSharedTransitionScope] and
 * a valid [AnimatedVisibilityScope] (either [LocalNavAnimatedContentScope] or
 * [LocalAnimatedVisibilityScope]) are present and [LocalReducedMotion] is false.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedBoundsIfAvailable(
    key: Any,
    boundsTransform: BoundsTransform = DefaultSharedElementSpring,
): Modifier {
    val isReducedMotion = LocalReducedMotion.current
    if (isReducedMotion) return this

    val sharedTransitionScope = LocalSharedTransitionScope.current ?: return this
    val animatedVisibilityScope =
        runCatching { LocalNavAnimatedContentScope.current }.getOrNull()
            ?: LocalAnimatedVisibilityScope.current
            ?: return this

    return with(sharedTransitionScope) {
        this@sharedBoundsIfAvailable.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = animatedVisibilityScope,
            boundsTransform = boundsTransform,
        )
    }
}
