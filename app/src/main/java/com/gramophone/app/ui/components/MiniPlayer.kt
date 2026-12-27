package com.gramophone.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gramophone.app.R
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.RepeatModeOption
import com.gramophone.app.ui.theme.GramophoneTheme

@Composable
fun MiniPlayer(
    playbackState: PlaybackState,
    onTitleClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekFraction: (Float) -> Unit,
    onRepeatClick: () -> Unit,
    onShuffleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentTrack = playbackState.currentTrack
    val titleText = if (currentTrack != null) {
        "${currentTrack.title} — ${currentTrack.artist}"
    } else {
        stringResource(R.string.mini_player_idle)
    }

    val openDescription = stringResource(R.string.cd_open_now_playing)
    val brandBlue = GramophoneTheme.extendedColors.brandChromium
    val trackBgColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mini_player"),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = if (currentTrack != null) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (currentTrack != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClick = onTitleClick,
                    )
                    .semantics { contentDescription = openDescription }
                    .padding(vertical = 4.dp, horizontal = 4.dp)
                    .testTag("mini_player_title"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) {
                            Icons.Rounded.Pause
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playbackState.isPlaying) R.string.cd_pause else R.string.cd_play,
                        ),
                        tint = if (currentTrack != null) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp),
                    )
                }

                GlowingProgressBar(
                    progress = playbackState.progressFraction,
                    enabled = currentTrack != null,
                    trackColor = trackBgColor,
                    accentColor = brandBlue,
                    onSeekFraction = onSeekFraction,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .padding(horizontal = 6.dp),
                )

                val repeatIcon = if (playbackState.repeatMode == RepeatModeOption.ONE) {
                    Icons.Rounded.RepeatOne
                } else {
                    Icons.Rounded.Repeat
                }
                val repeatDesc = when (playbackState.repeatMode) {
                    RepeatModeOption.OFF -> R.string.cd_repeat_off
                    RepeatModeOption.ALL -> R.string.cd_repeat_all
                    RepeatModeOption.ONE -> R.string.cd_repeat_one
                }
                IconButton(
                    onClick = onRepeatClick,
                    modifier = Modifier.testTag("mini_player_repeat"),
                ) {
                    Icon(
                        imageVector = repeatIcon,
                        contentDescription = stringResource(repeatDesc),
                        tint = if (playbackState.repeatMode != RepeatModeOption.OFF) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onShuffleClick,
                    modifier = Modifier.testTag("mini_player_shuffle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.cd_shuffle),
                        tint = if (playbackState.shuffleEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GlowingProgressBar(
    progress: Float,
    enabled: Boolean,
    trackColor: Color,
    accentColor: Color,
    onSeekFraction: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progress) }
    val displayProgress = if (isDragging) dragProgress else progress
    val seekLabel = stringResource(R.string.cd_seek_bar)

    Canvas(
        modifier = modifier
            .semantics { contentDescription = seekLabel }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onSeekFraction(fraction)
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragProgress = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragProgress = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeekFraction(dragProgress)
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            }
            .testTag("mini_player_progress"),
    ) {
        val cy = size.height / 2f
        val trackThickness = 2.dp.toPx()
        val endX = (size.width * displayProgress.coerceIn(0f, 1f)).coerceIn(0f, size.width)

        // Inactive slim 2dp track
        drawLine(
            color = trackColor,
            start = Offset(0f, cy),
            end = Offset(size.width, cy),
            strokeWidth = trackThickness,
            cap = StrokeCap.Round,
        )

        if (displayProgress > 0f || enabled) {
            // Active slim 2dp track
            drawLine(
                color = accentColor,
                start = Offset(0f, cy),
                end = Offset(endX, cy),
                strokeWidth = trackThickness,
                cap = StrokeCap.Round,
            )

            // Glowing Chromium Blue indicator dot
            val glowRadius = if (isDragging) 12.dp.toPx() else 9.dp.toPx()
            val dotRadius = if (isDragging) 4.5.dp.toPx() else 3.5.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to accentColor.copy(alpha = 0.50f),
                    0.5f to accentColor.copy(alpha = 0.22f),
                    1.0f to Color.Transparent,
                    center = Offset(endX, cy),
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = Offset(endX, cy),
            )
            drawCircle(
                color = accentColor,
                radius = dotRadius,
                center = Offset(endX, cy),
            )
        }
    }
}
