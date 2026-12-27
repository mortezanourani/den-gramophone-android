package com.gramophone.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.gramophone.app.R
import com.gramophone.app.data.model.Artist
import com.gramophone.app.data.model.LibrarySnapshot
import com.gramophone.app.ui.components.AudioPermissionPrompt
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

@Composable
fun ArtistsScreen(
    library: LibrarySnapshot,
    hasAudioPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRescan: () -> Unit,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onArtistClick: (Long) -> Unit,
    onShuffleArtist: (Artist) -> Unit,
    modifier: Modifier = Modifier,
) {
    val albumSingleFmt = stringResource(R.string.format_album_count_single)
    val albumPluralFmt = stringResource(R.string.format_album_count)
    val trackSingleFmt = stringResource(R.string.format_track_count_single)
    val trackPluralFmt = stringResource(R.string.format_track_count)
    val shuffleCd = stringResource(R.string.cd_shuffle_artist)

    val wheelItems = remember(library.artists) {
        library.artists.map { artist ->
            val albumsLabel = if (artist.albumCount == 1) albumSingleFmt else albumPluralFmt.format(artist.albumCount)
            val tracksLabel = if (artist.trackCount == 1) trackSingleFmt else trackPluralFmt.format(artist.trackCount)
            OrbitalWheelItem(
                key = "artist_${artist.id}",
                title = artist.name,
                subtitle = "$albumsLabel • $tracksLabel",
                badge = OrbitalBadge.Artwork(
                    uri = artist.artworkUri,
                    fallbackIcon = Icons.Rounded.Person,
                ),
                action = OrbitalAction(
                    icon = Icons.Rounded.Shuffle,
                    contentDescription = shuffleCd,
                    testTag = "artist_shuffle_button_${artist.id}",
                    onClick = { onShuffleArtist(artist) },
                ),
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        GramophoneHeader(
            title = stringResource(R.string.title_artists),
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
                    library.artists.getOrNull(index)?.let { onArtistClick(it.id) }
                },
                emptyContent = {
                    LibraryEmptyState(
                        title = stringResource(R.string.empty_artists_title),
                        subtitle = stringResource(R.string.empty_library_body),
                        icon = Icons.Rounded.Person,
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
