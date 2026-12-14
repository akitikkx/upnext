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

package com.theupnextapp.ui.episodeDetail

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.theupnextapp.R
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable

@Suppress("MagicNumber")
@Composable
fun EpisodeBackdrop(
    backdropUrl: String?,
    episodeKey: String? = null,
    scrollOffset: Int = 0,
    isSpoilerHidden: Boolean = false,
) {
    if (!backdropUrl.isNullOrEmpty()) {
        val isReducedMotion = LocalReducedMotion.current
        val parallaxOffset = if (isReducedMotion) 0f else scrollOffset * 0.35f

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .clipToBounds(),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .sharedBoundsIfAvailable(key = episodeKey),
            ) {
                val imageModifier =
                    if (isSpoilerHidden && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier
                            .fillMaxSize()
                            .blur(24.dp)
                            .graphicsLayer { translationY = parallaxOffset }
                    } else {
                        Modifier
                            .fillMaxSize()
                            .graphicsLayer { translationY = parallaxOffset }
                    }
                AsyncImage(
                    model =
                        ImageRequest.Builder(LocalContext.current)
                            .data(backdropUrl)
                            .crossfade(true)
                            .build(),
                    contentDescription = stringResource(id = R.string.episode_detail_show_backdrop),
                    modifier = imageModifier,
                    contentScale = ContentScale.Crop,
                )
                if (isSpoilerHidden) {
                    val maskAlpha = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 0.55f else 0.96f
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background.copy(alpha = maskAlpha)),
                    )
                }
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color.Black.copy(alpha = 0.35f),
                                    0.35f to Color.Transparent,
                                    1.0f to MaterialTheme.colorScheme.background,
                                ),
                            ),
                )
            }
        }
    }
}
