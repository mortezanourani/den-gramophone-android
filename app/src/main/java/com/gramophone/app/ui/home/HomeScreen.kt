package com.gramophone.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.gramophone.app.ui.components.OrbitalAction
import com.gramophone.app.ui.components.OrbitalBadge
import com.gramophone.app.ui.components.OrbitalWheel
import com.gramophone.app.ui.components.OrbitalWheelItem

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
    var isPillSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }

    val collapseSearch: () -> Unit = {
        isPillSearchOpen = false
        searchQuery = ""
    }

    BackHandler(enabled = isPillSearchOpen) {
        collapseSearch()
    }

    LaunchedEffect(isPillSearchOpen) {
        if (isPillSearchOpen) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val searchResults by remember(searchQuery, library) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val albums = library.albums
                .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) }
                .take(8)
                .map { SearchResultEntry.AlbumResult(it) }
            val artists = library.artists
                .filter { q.isEmpty() || it.name.lowercase().contains(q) }
                .take(8)
                .map { SearchResultEntry.ArtistResult(it) }
            val tracks = library.tracks
                .filter { q.isEmpty() || it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q) }
                .take(12)
                .map { SearchResultEntry.TrackResult(it) }
            albums + artists + tracks
        }
    }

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
    val searchPlaceholder = stringResource(R.string.search_placeholder)
    val searchCloseCd = stringResource(R.string.search_close)
    val searchEmptyTitle = stringResource(R.string.search_empty_title)
    val openCd = stringResource(R.string.cd_open_home)

    val wheelItems = remember(
        albumsTitle,
        artistsTitle,
        recPlayedTitle,
        recAddedTitle,
        searchTitle,
        isPillSearchOpen,
        searchQuery,
        searchResults,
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
                action = if (!isPillSearchOpen) {
                    OrbitalAction(
                        icon = Icons.Rounded.Search,
                        contentDescription = searchTitle,
                        testTag = "home_search_action",
                        onClick = { isPillSearchOpen = true },
                    )
                } else null,
                // Inline search input right inside the active pill (matching design/Home Screen/code.html)
                activePillContentOverride = if (isPillSearchOpen) {
                    {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_inline_search_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = searchPlaceholder,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = {
                                            when (val first = searchResults.firstOrNull()) {
                                                is SearchResultEntry.AlbumResult -> {
                                                    collapseSearch()
                                                    onAlbumClick(first.album.id)
                                                }
                                                is SearchResultEntry.ArtistResult -> {
                                                    collapseSearch()
                                                    onArtistClick(first.artist.id)
                                                }
                                                is SearchResultEntry.TrackResult -> {
                                                    collapseSearch()
                                                    onTrackPlay(first.track)
                                                }
                                                null -> Unit
                                            }
                                        },
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                        .testTag("pill_search_input"),
                                )
                            }

                            IconButton(
                                onClick = collapseSearch,
                                modifier = Modifier.testTag("pill_search_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = searchCloseCd,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                } else null,
                // Compact floating results dropdown anchored directly below the active pill
                activePillBottomOverlay = if (isPillSearchOpen) {
                    {
                        InlineSearchResultsCard(
                            results = searchResults,
                            emptyLabel = searchEmptyTitle,
                            onAlbumClick = { albumId ->
                                collapseSearch()
                                onAlbumClick(albumId)
                            },
                            onArtistClick = { artistId ->
                                collapseSearch()
                                onArtistClick(artistId)
                            },
                            onTrackClick = { track ->
                                collapseSearch()
                                onTrackPlay(track)
                            },
                        )
                    }
                } else null,
            ),
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        GramophoneHeader(
            title = stringResource(R.string.in_app_brand_name),
            leading = HeaderLeading.HOME_LOGO,
            onSettingsClick = onOpenSettings,
        )

        OrbitalWheel(
            items = wheelItems,
            initialIndex = 2, // Matches Home Screen/screen.png ("Recently Played" centered)
            onFocusedIndexChanged = { idx ->
                if (isPillSearchOpen && idx != 4) {
                    collapseSearch()
                }
            },
            onActiveItemClick = { item, _ ->
                when (item.key) {
                    "home_albums" -> onOpenAlbums()
                    "home_artists" -> onOpenArtists()
                    "home_recently_played" -> onOpenRecentlyPlayed()
                    "home_recently_added" -> onOpenRecentlyAdded()
                    "home_search" -> isPillSearchOpen = true
                }
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun InlineSearchResultsCard(
    results: List<SearchResultEntry>,
    emptyLabel: String,
    onAlbumClick: (Long) -> Unit,
    onArtistClick: (Long) -> Unit,
    onTrackClick: (Track) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.14f),
                spotColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.16f),
            )
            .testTag("pill_search_results"),
    ) {
        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = emptyLabel,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 208.dp)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(results, key = { it.key }) { result ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                when (result) {
                                    is SearchResultEntry.AlbumResult -> onAlbumClick(result.album.id)
                                    is SearchResultEntry.ArtistResult -> onArtistClick(result.artist.id)
                                    is SearchResultEntry.TrackResult -> onTrackClick(result.track)
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("pill_search_result_${result.key}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerLow),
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
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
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
