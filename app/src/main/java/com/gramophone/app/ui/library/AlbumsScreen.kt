package com.gramophone.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gramophone.app.R
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.LibrarySnapshot
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.ui.components.AudioPermissionPrompt
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

@Composable
fun AlbumsScreen(
    library: LibrarySnapshot,
    playbackState: PlaybackState,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackSingleFmt = stringResource(R.string.format_track_count_single)
    val trackPluralFmt = stringResource(R.string.format_track_count)
    val playCd = stringResource(R.string.cd_play)
    val pauseCd = stringResource(R.string.cd_pause)

    val wheelItems = remember(library.albums, playbackState.currentTrack, playbackState.isPlaying) {
        library.albums.map { album ->
            val countLabel = if (album.trackCount == 1) {
                trackSingleFmt
            } else {
                trackPluralFmt.format(album.trackCount)
            }
            val isThisAlbumPlaying = playbackState.isPlaying &&
                playbackState.currentTrack?.albumId == album.id
            OrbitalWheelItem(
                key = "album_${album.id}",
                title = album.title,
                subtitle = "${album.artist} • $countLabel",
                badge = OrbitalBadge.Artwork(
                    uri = album.artworkUri,
                    fallbackIcon = Icons.Rounded.Album,
                ),
                action = OrbitalAction(
                    icon = if (isThisAlbumPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isThisAlbumPlaying) pauseCd else playCd,
                    testTag = "album_play_button_${album.id}",
                    onClick = {
                        if (isThisAlbumPlaying) onTogglePlayPause() else onPlayAlbum(album)
                    },
                ),
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GramophoneHeader(
            title = stringResource(R.string.title_albums),
            leading = HeaderLeading.BACK,
            onLeadingClick = onBack,
            onSettingsClick = onOpenSettings,
        )

        if (!hasAudioPermission) {
            Box(
                modifier = Modifier.weight(1f).fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                AudioPermissionPrompt(
                    onRequestPermission = onRequestPermission,
                    onOpenSettings = onOpenAppSettings,
                )
            }
        } else {
            OrbitalWheel(
                items = wheelItems,
                onActiveItemClick = { _, index ->
                    library.albums.getOrNull(index)?.let { onAlbumClick(it.id) }
                },
                emptyContent = {
                    LibraryEmptyState(
                        title = stringResource(R.string.empty_albums_title),
                        subtitle = stringResource(R.string.empty_library_body),
                        icon = Icons.Rounded.Album,
                        actionLabel = stringResource(R.string.action_rescan),
                        onActionClick = onRescan,
                        isLoading = library.isScanning,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
