package com.gramophone.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.gramophone.app.R
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.Artist
import com.gramophone.app.data.model.LibrarySnapshot
import com.gramophone.app.data.model.Track
import com.gramophone.app.ui.components.GramophoneHeader
import com.gramophone.app.ui.components.HeaderLeading
import com.gramophone.app.ui.components.LibraryEmptyState
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem
import com.gramophone.app.ui.theme.PillShape

private enum class SearchScope(val labelRes: Int) {
    ALL(R.string.search_scope_all),
    TRACKS(R.string.search_scope_tracks),
    ALBUMS(R.string.search_scope_albums),
    ARTISTS(R.string.search_scope_artists),
}

private sealed interface SearchResultEntry {
    val key: String
    val title: String
    val subtitle: String
    val artworkUri: String?

    data class TrackResult(val track: Track) : SearchResultEntry {
        override val key: String = "sr_track_${track.id}"
        override val title: String = track.title
        override val subtitle: String = "Track • ${track.artist}"
        override val artworkUri: String? = track.artworkUri
    }

    data class AlbumResult(val album: Album) : SearchResultEntry {
        override val key: String = "sr_album_${album.id}"
        override val title: String = album.title
        override val subtitle: String = "Album • ${album.artist}"
        override val artworkUri: String? = album.artworkUri
    }

    data class ArtistResult(val artist: Artist) : SearchResultEntry {
        override val key: String = "sr_artist_${artist.id}"
        override val title: String = artist.name
        val count = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums"
        override val subtitle: String = "Artist • $count"
        override val artworkUri: String? = artist.artworkUri
    }
}

@Composable
fun HomeScreen(
    library: LibrarySnapshot,
    onOpenAlbums: () -> Unit,
    onOpenArtists: () -> Unit,
    onOpenRecentlyPlayed: () -> Unit,
    onOpenRecentlyAdded: () -> Unit,
    onOpenSettings: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onTrackPlay: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchOpen by remember { mutableStateOf(false) }

    val albumsTitle = stringResource(R.string.home_albums_title)
    val albumsSubtitle = stringResource(R.string.home_albums_subtitle)
    val artistsTitle = stringResource(R.string.home_artists_title)
    val artistsSubtitle = stringResource(R.string.home_artists_subtitle)
    val recPlayedTitle = stringResource(R.string.home_recently_played_title)
    val recPlayedSubtitle = stringResource(R.string.home_recently_played_subtitle)
    val recAddedTitle = stringResource(R.string.home_recently_added_title)
    val recAddedSubtitle = stringResource(R.string.home_recently_added_subtitle)
    val searchTitle = stringResource(R.string.home_search_title)
    val searchSubtitle = stringResource(R.string.home_search_subtitle)
    val openCd = stringResource(R.string.cd_open_home)

    val wheelItems = remember(
        albumsTitle,
        artistsTitle,
        recPlayedTitle,
        recAddedTitle,
        searchTitle,
    ) {
        listOf(
            OrbitalWheelItem(
                key = "home_albums",
                title = albumsTitle,
                subtitle = albumsSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Album),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = openCd,
                    testTag = "home_albums_action",
                    onClick = onOpenAlbums,
                ),
            ),
            OrbitalWheelItem(
                key = "home_artists",
                title = artistsTitle,
                subtitle = artistsSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Person),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = openCd,
                    testTag = "home_artists_action",
                    onClick = onOpenArtists,
                ),
            ),
            OrbitalWheelItem(
                key = "home_recently_played",
                title = recPlayedTitle,
                subtitle = recPlayedSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.History),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = openCd,
                    testTag = "home_recently_played_action",
                    onClick = onOpenRecentlyPlayed,
                ),
            ),
            OrbitalWheelItem(
                key = "home_recently_added",
                title = recAddedTitle,
                subtitle = recAddedSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.NewReleases),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = openCd,
                    testTag = "home_recently_added_action",
                    onClick = onOpenRecentlyAdded,
                ),
            ),
            OrbitalWheelItem(
                key = "home_search",
                title = searchTitle,
                subtitle = searchSubtitle,
                badge = OrbitalBadge.IconBadge(Icons.Rounded.Search),
                activeAccent = true,
                action = OrbitalAction(
                    icon = Icons.Rounded.Search,
                    contentDescription = searchTitle,
                    testTag = "home_search_action",
                    onClick = { searchOpen = true },
                ),
            ),
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            GramophoneHeader(
                title = stringResource(R.string.app_name),
                leading = HeaderLeading.HOME_LOGO,
                onSettingsClick = onOpenSettings,
            )

            OrbitalWheel(
                items = wheelItems,
                initialIndex = 2, // Matches Home Screen/screen.png ("Recently Played" centered)
                onActiveItemClick = { item, _ ->
                    when (item.key) {
                        "home_albums" -> onOpenAlbums()
                        "home_artists" -> onOpenArtists()
                        "home_recently_played" -> onOpenRecentlyPlayed()
                        "home_recently_added" -> onOpenRecentlyAdded()
                        "home_search" -> searchOpen = true
                    }
                },
                modifier = Modifier.weight(1f),
            )
        }

        AnimatedVisibility(
            visible = searchOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            BackHandler(enabled = searchOpen) { searchOpen = false }
            HomeSearchOverlay(
                library = library,
                onClose = { searchOpen = false },
                onAlbumClick = { albumId ->
                    searchOpen = false
                    onAlbumClick(albumId)
                },
                onArtistClick = { artistId ->
                    searchOpen = false
                    onArtistClick(artistId)
                },
                onTrackClick = { track ->
                    searchOpen = false
                    onTrackPlay(track)
                },
            )
        }
    }
}

@Composable
private fun HomeSearchOverlay(
    library: LibrarySnapshot,
    onClose: () -> Unit,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onTrackClick: (Track) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.ALL) }

    val results by remember(query, scope, library) {
        derivedStateOf {
            val q = query.trim().lowercase()
            val tracks = if (scope == SearchScope.ALL || scope == SearchScope.TRACKS) {
                library.tracks
                    .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q) }
                    .take(25)
                    .map { SearchResultEntry.TrackResult(it) }
            } else emptyList()

            val albums = if (scope == SearchScope.ALL || scope == SearchScope.ALBUMS) {
                library.albums
                    .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
                    .take(20)
                    .map { SearchResultEntry.AlbumResult(it) }
            } else emptyList()

            val artists = if (scope == SearchScope.ALL || scope == SearchScope.ARTISTS) {
                library.artists
                    .filter { q.isEmpty() || it.name.lowercase().contains(q) }
                    .take(20)
                    .map { SearchResultEntry.ArtistResult(it) }
            } else emptyList()

            albums + artists + tracks
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_search_overlay"),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    singleLine = true,
                    shape = PillShape,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { query = "" },
                                modifier = Modifier.testTag("search_clear_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.search_clear),
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_input"),
                )

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("search_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.search_close),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(SearchScope.entries) { item ->
                    FilterChip(
                        selected = scope == item,
                        onClick = { scope = item },
                        shape = PillShape,
                        label = { Text(stringResource(item.labelRes)) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("search_scope_${item.name.lowercase()}"),
                    )
                }
            }

            if (results.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LibraryEmptyState(
                        title = stringResource(R.string.search_empty_title),
                        subtitle = stringResource(R.string.search_empty_subtitle),
                        icon = Icons.Rounded.Search,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(results, key = { it.key }) { result ->
                        Surface(
                            shape = PillShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    when (result) {
                                        is SearchResultEntry.AlbumResult -> onAlbumClick(result.album.id)
                                        is SearchResultEntry.ArtistResult -> onArtistClick(result.artist.id)
                                        is SearchResultEntry.TrackResult -> onTrackClick(result.track)
                                    }
                                }
                                .testTag("search_result_${result.key}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (!result.artworkUri.isNullOrBlank()) {
                                        AsyncImage(
                                            model = result.artworkUri,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = when (result) {
                                                is SearchResultEntry.AlbumResult -> Icons.Rounded.Album
                                                is SearchResultEntry.ArtistResult -> Icons.Rounded.Person
                                                is SearchResultEntry.TrackResult -> Icons.Rounded.MusicNote
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = result.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
