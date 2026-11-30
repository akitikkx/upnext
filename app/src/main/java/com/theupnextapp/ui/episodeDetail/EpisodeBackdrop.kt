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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.theupnextapp.R
import com.theupnextapp.ui.animation.sharedElementIfAvailable

@Composable
fun EpisodeBackdrop(
    backdropUrl: String?,
    episodeKey: String? = null,
) {
    if (!backdropUrl.isNullOrEmpty()) {
        AsyncImage(
            model =
                ImageRequest.Builder(LocalContext.current)
                    .data(backdropUrl)
                    .crossfade(true)
                    .build(),
            contentDescription = stringResource(id = R.string.episode_detail_show_backdrop),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .then(
                        if (episodeKey != null) {
                            Modifier.sharedElementIfAvailable(key = episodeKey)
                        } else {
                            Modifier
                        },
                    ),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(350.dp)
                    .background(
                        Brush.verticalGradient(
                            colors =
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.background,
                                ),
                            startY = 100f,
                        ),
                    ),
        )
    }
}
