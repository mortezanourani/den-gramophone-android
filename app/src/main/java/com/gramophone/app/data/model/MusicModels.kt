package com.gramophone.app.data.model

import kotlinx.serialization.Serializable

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val discNumber: Int,
    val year: Int,
    val dateAddedSec: Long,
    val contentUri: String,
    val artworkUri: String?,
) {
    val hasTrackNumber: Boolean get() = trackNumber > 0
}

data class Album(
    val id: Long,
    val title: String,
    val artist: String,
    val artistId: Long,
    val year: Int,
    val dateAddedSec: Long,
    val artworkUri: String?,
    val tracks: List<Track>,
) {
    val trackCount: Int get() = tracks.size
}

data class Artist(
    val id: Long,
    val name: String,
    val albumCount: Int,
    val singleCount: Int,
    val trackCount: Int,
    val artworkUri: String?,
    val latestDateAddedSec: Long,
)

data class LibrarySnapshot(
    val tracks: List<Track> = emptyList(),
    val albums: List<Album> = emptyList(),
    val artists: List<Artist> = emptyList(),
    val isScanning: Boolean = false,
    val hasScannedOnce: Boolean = false,
)

enum class RecentItemType {
    ALBUM,
    ARTIST,
    TRACK,
}

@Serializable
data class RecentEntry(
    val type: String,
    val itemId: Long,
    val timestampMs: Long,
) {
    val itemType: RecentItemType
        get() = RecentItemType.entries.firstOrNull { it.name == type } ?: RecentItemType.TRACK
}

sealed interface ArtistReleaseItem {
    val key: String
    val title: String
    val artworkUri: String?
    val dateAddedSec: Long

    data class AlbumRelease(val album: Album) : ArtistReleaseItem {
        override val key: String = "album_${album.id}"
        override val title: String = album.title
        override val artworkUri: String? = album.artworkUri
        override val dateAddedSec: Long = album.dateAddedSec
    }

    data class SingleRelease(val track: Track) : ArtistReleaseItem {
        override val key: String = "single_${track.id}"
        override val title: String = track.title
        override val artworkUri: String? = track.artworkUri
        override val dateAddedSec: Long = track.dateAddedSec
    }
}

sealed interface MixedLibraryItem {
    val key: String
    val title: String
    val subtitle: String
    val artworkUri: String?
    val timestamp: Long

    data class AlbumItem(val album: Album, override val timestamp: Long) : MixedLibraryItem {
        override val key: String = "mixed_album_${album.id}"
        override val title: String = album.title
        override val subtitle: String = "Album • ${album.artist}"
        override val artworkUri: String? = album.artworkUri
    }

    data class ArtistItem(val artist: Artist, override val timestamp: Long) : MixedLibraryItem {
        override val key: String = "mixed_artist_${artist.id}"
        override val title: String = artist.name
        val countLabel: String = if (artist.albumCount == 1) "1 album" else "${artist.albumCount} albums"
        override val subtitle: String = "Artist • $countLabel"
        override val artworkUri: String? = artist.artworkUri
    }

    data class TrackItem(val track: Track, override val timestamp: Long) : MixedLibraryItem {
        override val key: String = "mixed_track_${track.id}"
        override val title: String = track.title
        override val subtitle: String = "Track • ${track.artist}"
        override val artworkUri: String? = track.artworkUri
    }
}

enum class RepeatModeOption {
    OFF,
    ALL,
    ONE;

    fun next(): RepeatModeOption = when (this) {
        OFF -> ALL
        ALL -> ONE
        ONE -> OFF
    }
}

data class PlaybackState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val shuffleEnabled: Boolean = false,
) {
    val currentTrack: Track?
        get() = queue.getOrNull(currentIndex)

    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

/**
 * Sorts album tracks by disc + track number when defined;
 * falls back to alphabetical order by title when track numbers are not defined.
 */
fun sortAlbumTracks(tracks: List<Track>): List<Track> {
    val anyHasTrackNumber = tracks.any { it.hasTrackNumber }
    return if (!anyHasTrackNumber) {
        tracks.sortedBy { it.title.lowercase() }
    } else {
        tracks.sortedWith(
            compareBy<Track>(
                { if (it.hasTrackNumber) 0 else 1 },
                { if (it.hasTrackNumber) it.discNumber else 0 },
                { if (it.hasTrackNumber) it.trackNumber else 0 },
                { it.title.lowercase() },
            ),
        )
    }
}

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms.coerceAtLeast(0L)) / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}

fun formatTrackIndex(oneBasedIndex: Int): String =
    "%02d".format(oneBasedIndex.coerceAtLeast(0))
