package com.gramophone.app.ui.nowplaying

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.gramophone.app.R
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.formatTrackIndex
import com.gramophone.app.ui.components.ArcFadedCoverBackdrop
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

@Composable
fun NowPlayingScreen(
    playbackState: PlaybackState,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    onQueueItemClick: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onGoToAlbum: (Long) -> Unit,
    onGoToArtist: (Long) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val queueActionsCd = stringResource(R.string.cd_queue_actions)
    val goToAlbumLabel = stringResource(R.string.action_go_to_album)
    val goToArtistLabel = stringResource(R.string.action_go_to_artist)
    val removeLabel = stringResource(R.string.action_remove_from_queue)

    val wheelItems = remember(playbackState.queue, playbackState.currentIndex) {
        playbackState.queue.mapIndexed { index, track ->
            OrbitalWheelItem(
                key = "queue_${track.id}_$index",
                title = track.title,
                subtitle = "${track.album} • ${track.artist}",
                badge = OrbitalBadge.NumberBadge(formatTrackIndex(index + 1)),
                activeAccent = index == playbackState.currentIndex,
                action = OrbitalAction(
                    icon = Icons.Rounded.MoreVert,
                    contentDescription = queueActionsCd,
                    testTag = "queue_actions_button_$index",
                    onClick = {},
                ),
                actionMenuContent = { expanded, onDismissMenu ->
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = onDismissMenu,
                        shape = MaterialTheme.shapes.medium,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        DropdownMenuItem(
                            text = { Text(goToAlbumLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Album,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onDismissMenu()
                                onGoToAlbum(track.albumId)
                            },
                            modifier = Modifier.testTag("queue_action_go_to_album"),
                        )
                        DropdownMenuItem(
                            text = { Text(goToArtistLabel) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                onDismissMenu()
                                onGoToArtist(track.artistId)
                            },
                            modifier = Modifier.testTag("queue_action_go_to_artist"),
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = removeLabel,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                onDismissMenu()
                                onRemoveFromQueue(index)
                            },
                            modifier = Modifier.testTag("queue_action_remove"),
                        )
                    }
                },
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ArcFadedCoverBackdrop(artworkUri = playbackState.currentTrack?.artworkUri)

        Column(modifier = Modifier.fillMaxSize()) {
            GramophoneHeader(
                title = stringResource(R.string.title_now_playing),
                leading = HeaderLeading.DISMISS_DOWN,
                onLeadingClick = onDismiss,
                onSettingsClick = onOpenSettings,
            )

            OrbitalWheel(
                items = wheelItems,
                initialIndex = playbackState.currentIndex.coerceAtLeast(0),
                focusedIndexOverride = playbackState.currentIndex.takeIf { it >= 0 },
                onActiveItemClick = { _, index ->
                    if (index == playbackState.currentIndex) {
                        onTogglePlayPause()
                    } else {
                        onQueueItemClick(index)
                    }
                },
                emptyContent = {
                    LibraryEmptyState(
                        title = stringResource(R.string.empty_queue_title),
                        subtitle = stringResource(R.string.empty_queue_body),
                        icon = Icons.Rounded.QueueMusic,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
