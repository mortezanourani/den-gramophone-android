package com.gramophone.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gramophone.app.ui.theme.GramophoneTheme

/**
 * Renders the arc-faded album/artist cover backdrop behind the orbital wheel
 * on Album Detail, Artist Detail, and Now Playing screens.
 */
@Composable
fun ArcFadedCoverBackdrop(
    artworkUri: String?,
    modifier: Modifier = Modifier,
) {
    val isDark = GramophoneTheme.extendedColors.isDark
    val surfaceColor = MaterialTheme.colorScheme.surface
    val fallbackTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.10f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Box(
            modifier = Modifier
                .size(560.dp)
                .offset(x = 175.dp)
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                .drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.radialGradient(
                            0.00f to Color.Black,
                            0.30f to Color.Black,
                            0.54f to Color.Black.copy(alpha = 0.68f),
                            0.74f to Color.Black.copy(alpha = 0.28f),
                            0.90f to Color.Black.copy(alpha = 0.05f),
                            0.99f to Color.Transparent,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                },
        ) {
            if (!artworkUri.isNullOrBlank()) {
                AsyncImage(
                    model = artworkUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(if (isDark) 0.58f else 0.72f),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                0.0f to fallbackTint,
                                0.65f to MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.22f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                )
            }
        }

        // Gentle left-edge surface wash so wheel typography stays high-contrast over bright art
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to surfaceColor.copy(alpha = if (isDark) 0.85f else 0.88f),
                        0.38f to surfaceColor.copy(alpha = if (isDark) 0.42f else 0.36f),
                        0.75f to Color.Transparent,
                    ),
                ),
        )
    }
}
