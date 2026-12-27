package com.gramophone.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.gramophone.app.R
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.Artist
import com.gramophone.app.data.model.MixedLibraryItem
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.Track
import com.gramophone.app.ui.components.AudioPermissionPrompt
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

@Composable
fun RecentlyAddedScreen(
    items: List<MixedLibraryItem>,
    playbackState: PlaybackState,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onShuffleArtist: (Artist) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MixedOrbitalLibraryScreen(
        title = stringResource(R.string.title_recently_added),
        items = items,
        playbackState = playbackState,
        hasAudioPermission = hasAudioPermission,
        isScanning = isScanning,
        emptyIcon = Icons.Rounded.NewReleases,
        emptyTitle = stringResource(R.string.empty_recently_added_title),
        emptySubtitle = stringResource(R.string.empty_library_body),
        emptyActionLabel = stringResource(R.string.action_rescan),
        onEmptyAction = onRescan,
        onRequestPermission = onRequestPermission,
        onOpenAppSettings = onOpenAppSettings,
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        onAlbumClick = onAlbumClick,
        onArtistClick = onArtistClick,
        onPlayAlbum = onPlayAlbum,
        onPlayTrack = onPlayTrack,
        onShuffleArtist = onShuffleArtist,
        onTogglePlayPause = onTogglePlayPause,
        modifier = modifier,
    )
}

@Composable
fun RecentlyPlayedScreen(
    items: List<MixedLibraryItem>,
    playbackState: PlaybackState,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onShuffleArtist: (Artist) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MixedOrbitalLibraryScreen(
        title = stringResource(R.string.title_recently_played),
        items = items,
        playbackState = playbackState,
        hasAudioPermission = hasAudioPermission,
        isScanning = false,
        emptyIcon = Icons.Rounded.History,
        emptyTitle = stringResource(R.string.empty_recently_played_title),
        emptySubtitle = stringResource(R.string.empty_recently_played_body),
        emptyActionLabel = null,
        onEmptyAction = null,
        onRequestPermission = onRequestPermission,
        onOpenAppSettings = onOpenAppSettings,
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        onAlbumClick = onAlbumClick,
        onArtistClick = onArtistClick,
        onPlayAlbum = onPlayAlbum,
        onPlayTrack = onPlayTrack,
        onShuffleArtist = onShuffleArtist,
        onTogglePlayPause = onTogglePlayPause,
        modifier = modifier,
    )
}

@Composable
private fun MixedOrbitalLibraryScreen(
    title: String,
    items: List<MixedLibraryItem>,
    playbackState: PlaybackState,
    hasAudioPermission: Boolean,
    isScanning: Boolean,
    emptyIcon: ImageVector,
    emptyTitle: String,
    emptySubtitle: String,
    emptyActionLabel: String?,
    onEmptyAction: (() -> Unit)?,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onPlayAlbum: (Album) -> Unit,
    onPlayTrack: (Track) -> Unit,
    onShuffleArtist: (Artist) -> Unit,
    onTogglePlayPause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playCd = stringResource(R.string.cd_play)
    val pauseCd = stringResource(R.string.cd_pause)
    val shuffleCd = stringResource(R.string.cd_shuffle_artist)

    val wheelItems = remember(items, playbackState.currentTrack, playbackState.isPlaying) {
        items.map { item ->
            val fallbackIcon = when (item) {
                is MixedLibraryItem.AlbumItem -> Icons.Rounded.Album
                is MixedLibraryItem.ArtistItem -> Icons.Rounded.Person
                is MixedLibraryItem.TrackItem -> Icons.Rounded.MusicNote
            }
            val action = when (item) {
                is MixedLibraryItem.AlbumItem -> {
                    val isPlaying = playbackState.isPlaying &&
                        playbackState.currentTrack?.albumId == item.album.id
                    OrbitalAction(
                        icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) pauseCd else playCd,
                        testTag = "mixed_play_${item.key}",
                        onClick = { if (isPlaying) onTogglePlayPause() else onPlayAlbum(item.album) },
                    )
                }
                is MixedLibraryItem.ArtistItem -> OrbitalAction(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = shuffleCd,
                    testTag = "mixed_shuffle_${item.key}",
                    onClick = { onShuffleArtist(item.artist) },
                )
                is MixedLibraryItem.TrackItem -> null
            }
            OrbitalWheelItem(
                key = item.key,
                title = item.title,
                subtitle = item.subtitle,
                badge = OrbitalBadge.Artwork(uri = item.artworkUri, fallbackIcon = fallbackIcon),
                action = action,
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GramophoneHeader(
            title = title,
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
                onActiveItemClick = { wheelItem, _ ->
                    when (val item = items.firstOrNull { it.key == wheelItem.key }) {
                        is MixedLibraryItem.AlbumItem -> onAlbumClick(item.album.id)
                        is MixedLibraryItem.ArtistItem -> onArtistClick(item.artist.id)
                        is MixedLibraryItem.TrackItem -> onPlayTrack(item.track)
                        null -> Unit
                    }
                },
                emptyContent = {
                    LibraryEmptyState(
                        title = emptyTitle,
                        subtitle = emptySubtitle,
                        icon = emptyIcon,
                        actionLabel = emptyActionLabel,
                        onActionClick = onEmptyAction,
                        isLoading = isScanning,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
