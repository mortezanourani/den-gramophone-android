package com.gramophone.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gramophone.app.R
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.Artist
import com.gramophone.app.data.model.ArtistReleaseItem
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.Track
import com.gramophone.app.data.model.formatDuration
import com.gramophone.app.ui.components.ArcFadedCoverBackdrop
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

@Composable
fun ArtistDetailScreen(
    artist: Artist?,
    releases: List<ArtistReleaseItem>,
    playbackState: PlaybackState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onPlaySingle: (Track) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val albumLabel = stringResource(R.string.label_album)
    val singleLabel = stringResource(R.string.label_single)
    val trackSingleFmt = stringResource(R.string.format_track_count_single)
    val trackPluralFmt = stringResource(R.string.format_track_count)
    val albumSingleFmt = stringResource(R.string.format_album_count_single)
    val albumPluralFmt = stringResource(R.string.format_album_count)
    val singleCountOneFmt = stringResource(R.string.format_single_count_single)
    val singleCountPluralFmt = stringResource(R.string.format_single_count)
    val playCd = stringResource(R.string.cd_play)
    val pauseCd = stringResource(R.string.cd_pause)

    val subtitle = artist?.let { a ->
        val albumCount = releases.count { it is ArtistReleaseItem.AlbumRelease }
        val singleCount = releases.count { it is ArtistReleaseItem.SingleRelease }
        val albumPart = if (albumCount == 1) albumSingleFmt else albumPluralFmt.format(albumCount)
        val singlePart = if (singleCount == 1) singleCountOneFmt else singleCountPluralFmt.format(singleCount)
        when {
            albumCount > 0 && singleCount > 0 -> "$albumPart • $singlePart"
            albumCount > 0 -> albumPart
            singleCount > 0 -> singlePart
            else -> if (a.trackCount == 1) trackSingleFmt else trackPluralFmt.format(a.trackCount)
        }
    }

    val wheelItems = remember(releases, playbackState.currentTrack, playbackState.isPlaying) {
        releases.map { release ->
            when (release) {
                is ArtistReleaseItem.AlbumRelease -> {
                    val album = release.album
                    val count = if (album.trackCount == 1) trackSingleFmt else trackPluralFmt.format(album.trackCount)
                    val yearSuffix = if (album.year > 0) " • ${album.year}" else ""
                    val isThisAlbumPlaying = playbackState.isPlaying &&
                        playbackState.currentTrack?.albumId == album.id
                    OrbitalWheelItem(
                        key = release.key,
                        title = album.title,
                        subtitle = "$albumLabel • $count$yearSuffix",
                        badge = OrbitalBadge.Artwork(
                            uri = album.artworkUri,
                            fallbackIcon = Icons.Rounded.Album,
                        ),
                        action = OrbitalAction(
                            icon = if (isThisAlbumPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isThisAlbumPlaying) pauseCd else playCd,
                            testTag = "artist_album_play_${album.id}",
                            onClick = {
                                if (isThisAlbumPlaying) onTogglePlayPause() else onPlayAlbum(album)
                            },
                        ),
                    )
                }
                is ArtistReleaseItem.SingleRelease -> {
                    val track = release.track
                    OrbitalWheelItem(
                        key = release.key,
                        title = track.title,
                        subtitle = "$singleLabel • ${formatDuration(track.durationMs)}",
                        subtitleIsMono = true,
                        badge = OrbitalBadge.Artwork(
                            uri = track.artworkUri,
                            fallbackIcon = Icons.Rounded.MusicNote,
                        ),
                        // Per spec: single tracks play directly with NO secondary action button
                        action = null,
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        ArcFadedCoverBackdrop(artworkUri = artist?.artworkUri)

        Column(modifier = Modifier.fillMaxSize()) {
            GramophoneHeader(
                title = artist?.name ?: stringResource(R.string.unknown_artist),
                subtitle = subtitle,
                leading = HeaderLeading.BACK,
                onLeadingClick = onBack,
                onSettingsClick = onOpenSettings,
            )

            OrbitalWheel(
                items = wheelItems,
                onActiveItemClick = { _, index ->
                    when (val release = releases.getOrNull(index)) {
                        is ArtistReleaseItem.AlbumRelease -> onAlbumClick(release.album.id)
                        is ArtistReleaseItem.SingleRelease -> onPlaySingle(release.track)
                        null -> Unit
                    }
                },
                emptyContent = {
                    LibraryEmptyState(
                        title = stringResource(R.string.empty_artist_releases_title),
                        icon = Icons.Rounded.Person,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
