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

package com.theupnextapp.ui.showDetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.theupnextapp.core.designsystem.ui.components.PosterImage
import com.theupnextapp.core.designsystem.ui.getWindowSizeClass
import com.theupnextapp.core.designsystem.ui.theme.LocalReducedMotion
import com.theupnextapp.domain.ShowDetailArg
import com.theupnextapp.domain.ShowDetailSummary
import com.theupnextapp.ui.animation.SharedTransitionKeys
import com.theupnextapp.ui.animation.renderInSharedTransitionOverlayIfAvailable
import com.theupnextapp.ui.animation.sharedBoundsIfAvailable
import com.theupnextapp.ui.showDetail.BackdropAndTitleConfig.backdropHeight

@Suppress("MagicNumber")
@ExperimentalMaterial3WindowSizeClassApi
@Composable
fun BackdropAndTitle(
    showDetailArgs: ShowDetailArg?,
    showSummary: ShowDetailSummary?,
    certification: String? = null,
    scrollOffset: Int = 0,
    onBack: () -> Unit,
) {
    val imageUrl: String? =
        if (showSummary?.summary == null) {
            showDetailArgs?.showImageUrl?.takeIf { it.isNotEmpty() }
                ?: showDetailArgs?.showBackgroundUrl?.takeIf { it.isNotEmpty() }
                ?: showSummary?.originalImageUrl?.takeIf { it.isNotEmpty() }
                ?: showSummary?.mediumImageUrl?.takeIf { it.isNotEmpty() }
        } else {
            showSummary.originalImageUrl?.takeIf { it.isNotEmpty() }
                ?: showDetailArgs?.showImageUrl?.takeIf { it.isNotEmpty() }
                ?: showDetailArgs?.showBackgroundUrl?.takeIf { it.isNotEmpty() }
                ?: showSummary.mediumImageUrl?.takeIf { it.isNotEmpty() }
        }

    val heroKey =
        SharedTransitionKeys.showHeroForDetail(
            argShowId = showDetailArgs?.showId,
            argTraktId = showDetailArgs?.showTraktId,
            argImdbId = showDetailArgs?.imdbID,
            argSource = showDetailArgs?.source,
            summaryShowId = showSummary?.id,
            summaryImdbId = showSummary?.imdbID,
        )
    val isReducedMotion = LocalReducedMotion.current
    val parallaxOffset = if (isReducedMotion) 0f else scrollOffset * 0.35f

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(backdropHeight)
                .clipToBounds(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .sharedBoundsIfAvailable(
                        key = heroKey,
                        alignment = Alignment.TopCenter,
                    ),
        ) {
            imageUrl?.let {
                PosterImage(
                    url = it,
                    height = backdropHeight,
                    alignment = Alignment.TopCenter,
                    modifier =
                        Modifier.graphicsLayer {
                            translationY = parallaxOffset
                        },
                )
            }

            // Top subtle scrim for back button readability + bottom cinematic fade into background
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.35f),
                                0.35f to Color.Transparent,
                                0.70f to MaterialTheme.colorScheme.background.copy(alpha = 0.45f),
                                1.0f to MaterialTheme.colorScheme.background,
                            ),
                        ),
            )
        }

        IconButton(
            onClick = onBack,
            modifier =
                Modifier
                    .renderInSharedTransitionOverlayIfAvailable(zIndexInOverlay = 1f)
                    .padding(
                        top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                        start = 16.dp,
                    )
                    .background(color = Color.Black.copy(alpha = 0.5f), shape = CircleShape),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
            )
        }
    }

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(modifier = Modifier.widthIn(max = 600.dp)) {
            showSummary?.name?.let { name ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(
                                start = 16.dp,
                                top = 8.dp,
                                end = 16.dp,
                            ),
                )
            }

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 16.dp,
                            top = 4.dp,
                            end = 16.dp,
                            bottom = 4.dp,
                        ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                showSummary?.status?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                if (!showSummary?.status.isNullOrEmpty() && !certification.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                }

                certification?.let { cert ->
                    Text(
                        text = cert,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@ExperimentalMaterial3WindowSizeClassApi
object BackdropAndTitleConfig {
    val backdropHeight: Dp
        @Composable
        get() =
            when (getWindowSizeClass()?.widthSizeClass) {
                WindowWidthSizeClass.Compact -> 250.dp
                WindowWidthSizeClass.Medium -> 280.dp
                else -> 290.dp
            }
}
