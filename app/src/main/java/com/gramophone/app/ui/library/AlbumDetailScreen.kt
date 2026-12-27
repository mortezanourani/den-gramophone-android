package com.gramophone.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gramophone.app.R
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.formatDuration
import com.gramophone.app.data.model.formatTrackIndex
import com.gramophone.app.ui.components.ArcFadedCoverBackdrop
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

@Composable
fun AlbumDetailScreen(
    album: Album?,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onTrackClick: (Album, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wheelItems = remember(album, playbackState.currentTrack?.id) {
        album?.tracks?.mapIndexed { idx, track ->
            OrbitalWheelItem(
                key = "album_track_${track.id}",
                title = track.title,
                subtitle = "${track.artist} • ${formatDuration(track.durationMs)}",
                badge = OrbitalBadge.NumberBadge(formatTrackIndex(idx + 1)),
                subtitleIsMono = true,
                activeAccent = playbackState.currentTrack?.id == track.id,
                // Per spec: no per-track overflow menu on Album Detail
                action = null,
            )
        }.orEmpty()
    }

    val initialTrackIndex = remember(album?.id, playbackState.currentTrack?.id) {
        val currentId = playbackState.currentTrack?.id
        val matchingIdx = album?.tracks?.indexOfFirst { it.id == currentId } ?: -1
        when {
            matchingIdx >= 0 -> matchingIdx
            album != null && album.tracks.isNotEmpty() -> (album.tracks.size / 2).coerceAtMost(3)
            else -> 0
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ArcFadedCoverBackdrop(artworkUri = album?.artworkUri)

        Column(modifier = Modifier.fillMaxSize()) {
            GramophoneHeader(
                title = album?.title ?: stringResource(R.string.unknown_album),
                leading = HeaderLeading.BACK,
                subtitlePrefixLink = album?.artist,
                subtitle = album?.year?.takeIf { it > 0 }?.toString(),
                onSubtitleLinkClick = album?.let { a -> { onArtistClick(a.artistId) } },
                onLeadingClick = onBack,
                onSettingsClick = onOpenSettings,
            )

            OrbitalWheel(
                items = wheelItems,
                initialIndex = initialTrackIndex,
                onActiveItemClick = { _, index ->
                    if (album != null && index in album.tracks.indices) {
                        onTrackClick(album, index)
                    }
                },
                emptyContent = {
                    LibraryEmptyState(
                        title = stringResource(R.string.empty_album_tracks_title),
                        icon = Icons.Rounded.Album,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
