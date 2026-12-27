package com.gramophone.app.data.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.Artist
import com.gramophone.app.data.model.LibrarySnapshot
import com.gramophone.app.data.model.Track
import com.gramophone.app.data.model.sortAlbumTracks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object AudioPermissions {
    fun requiredReadAudioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    fun hasReadAudioPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            requiredReadAudioPermission(),
        ) == PackageManager.PERMISSION_GRANTED

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
}

class MediaStoreScanner(
    private val context: Context,
) {
    private val albumArtBaseUri = "content://media/external/audio/albumart".toUri()

    suspend fun scan(unknownArtist: String, unknownAlbum: String): LibrarySnapshot =
        withContext(Dispatchers.IO) {
            if (!AudioPermissions.hasReadAudioPermission(context)) {
                return@withContext LibrarySnapshot(isScanning = false, hasScannedOnce = true)
            }

            val tracks = mutableListOf<Track>()
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.ARTIST_ID,
                MediaStore.Audio.Media.ALBUM,
                MediaStore.Audio.Media.ALBUM_ID,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.TRACK,
                MediaStore.Audio.Media.YEAR,
                MediaStore.Audio.Media.DATE_ADDED,
            )
            val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"
            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

            val collectionUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            runCatching {
                context.contentResolver.query(
                    collectionUri,
                    projection,
                    selection,
                    null,
                    sortOrder,
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val artistIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST_ID)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                    val yearCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.YEAR)
                    val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val rawTitle = cursor.getString(titleCol).orEmpty().trim()
                        val rawArtist = cursor.getString(artistCol).orEmpty().trim()
                        val artist = if (rawArtist.isEmpty() || rawArtist == "<unknown>") unknownArtist else rawArtist
                        val artistId = cursor.getLong(artistIdCol)
                        val rawAlbum = cursor.getString(albumCol).orEmpty().trim()
                        val album = if (rawAlbum.isEmpty() || rawAlbum == "<unknown>") unknownAlbum else rawAlbum
                        val albumId = cursor.getLong(albumIdCol)
                        val durationMs = cursor.getLong(durationCol)
                        val rawTrack = cursor.getInt(trackCol)
                        val discNumber = if (rawTrack >= 1000) rawTrack / 1000 else 1
                        val trackNumber = if (rawTrack >= 1000) rawTrack % 1000 else rawTrack
                        val year = cursor.getInt(yearCol)
                        val dateAddedSec = cursor.getLong(dateAddedCol)
                        val contentUri = ContentUris.withAppendedId(collectionUri, id).toString()
                        val artworkUri = if (albumId > 0L) {
                            ContentUris.withAppendedId(albumArtBaseUri, albumId).toString()
                        } else {
                            null
                        }

                        tracks.add(
                            Track(
                                id = id,
                                title = rawTitle.ifEmpty { unknownAlbum },
                                artist = artist,
                                artistId = artistId,
                                album = album,
                                albumId = albumId,
                                durationMs = durationMs,
                                trackNumber = trackNumber.coerceAtLeast(0),
                                discNumber = discNumber.coerceAtLeast(1),
                                year = year.coerceAtLeast(0),
                                dateAddedSec = dateAddedSec,
                                contentUri = contentUri,
                                artworkUri = artworkUri,
                            ),
                        )
                    }
                }
            }

            val albums = tracks
                .groupBy { it.albumId }
                .map { (albumId, albumTracks) ->
                    val sortedTracks = sortAlbumTracks(albumTracks)
                    val first = sortedTracks.first()
                    Album(
                        id = albumId,
                        title = first.album,
                        artist = first.artist,
                        artistId = first.artistId,
                        year = sortedTracks.maxOf { it.year },
                        dateAddedSec = sortedTracks.maxOf { it.dateAddedSec },
                        artworkUri = first.artworkUri,
                        tracks = sortedTracks,
                    )
                }
                .sortedBy { it.title.lowercase() }

            val artists = tracks
                .groupBy { it.artistId }
                .map { (artistId, artistTracks) ->
                    val artistAlbums = albums.filter { it.artistId == artistId }
                    val multiTrackAlbums = artistAlbums.count { it.trackCount >= 2 }
                    val singleTracks = artistAlbums.count { it.trackCount == 1 }
                    val latest = artistTracks.maxByOrNull { it.dateAddedSec } ?: artistTracks.first()
                    Artist(
                        id = artistId,
                        name = latest.artist,
                        albumCount = multiTrackAlbums.ifZero { artistAlbums.size },
                        singleCount = singleTracks,
                        trackCount = artistTracks.size,
                        artworkUri = artistTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                        latestDateAddedSec = artistTracks.maxOf { it.dateAddedSec },
                    )
                }
                .sortedBy { it.name.lowercase() }

            LibrarySnapshot(
                tracks = tracks,
                albums = albums,
                artists = artists,
                isScanning = false,
                hasScannedOnce = true,
            )
        }

    private fun Int.ifZero(fallback: () -> Int): Int = if (this == 0) fallback() else this
}
