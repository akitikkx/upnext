package com.theupnextapp.core.designsystem.ui.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.theupnextapp.core.designsystem.ui.components.AnimatedWatchedToggleButton
import com.theupnextapp.core.designsystem.ui.modifiers.bounceClick

@Suppress("MagicNumber")
@Composable
fun UpNextEpisodeCard(
    showTitle: String,
    episodeInfo: String? = null,
    airDateRibbon: String? = null,
    progressPercentage: Float? = null,
    isWatched: Boolean = false,
    imageUrl: String?,
    modifier: Modifier = Modifier,
    imageModifier: Modifier = Modifier,
    markWatchedContentDescription: String = "Mark as watched",
    onCardClick: () -> Unit = {},
    onMarkAsWatchedClick: () -> Unit = {},
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        modifier =
            modifier
                .bounceClick(onClick = onCardClick),
    ) {
        Column {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(2f / 3f),
            ) {
                // Background image
                AsyncImage(
                    model =
                        ImageRequest.Builder(LocalContext.current)
                            .data(imageUrl)
                            .crossfade(true)
                            .build(),
                    contentDescription = showTitle,
                    contentScale = ContentScale.Crop,
                    modifier = imageModifier.fillMaxSize(),
                )

                // Quick Action Overlay Layer
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                ) {
                    if (airDateRibbon != null) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 4.dp, bottomEnd = 8.dp, bottomStart = 2.dp, topEnd = 2.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.95f),
                            modifier = Modifier.align(Alignment.TopStart),
                        ) {
                            Text(
                                text = airDateRibbon,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            modifier = Modifier.size(40.dp),
                        ) {}
                        AnimatedWatchedToggleButton(
                            isWatched = isWatched,
                            onToggle = onMarkAsWatchedClick,
                            contentDescription = markWatchedContentDescription,
                            modifier = Modifier.size(48.dp).testTag("mark_watched_card_button"),
                            iconSize = 22.dp,
                        )
                    }
                }

                // Docked Linear Progress Indicator along the bottom edge of thumbnail
                if (progressPercentage != null && progressPercentage > 0f) {
                    LinearProgressIndicator(
                        progress = { (progressPercentage / 100f).coerceIn(0f, 1f) },
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    )
                }
            }

            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
            ) {
                Text(
                    text = showTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (episodeInfo != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = episodeInfo,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
