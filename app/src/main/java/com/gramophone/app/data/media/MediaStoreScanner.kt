package com.gramophone.app.data.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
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
import java.io.File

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

    /**
     * Scans only audio files inside the device's top-level `Music` directory
     * (and subfolders beneath `Music/`), ignoring audio elsewhere on the device.
     */
    suspend fun scanTracks(unknownArtist: String, unknownAlbum: String): List<Track> =
        withContext(Dispatchers.IO) {
            if (!AudioPermissions.hasReadAudioPermission(context)) {
                return@withContext emptyList()
            }

            val tracks = mutableListOf<Track>()
            val isQPlus = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ARTIST_ID)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.ALBUM_ID)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.TRACK)
                add(MediaStore.Audio.Media.YEAR)
                add(MediaStore.Audio.Media.DATE_ADDED)
                if (isQPlus) {
                    add(MediaStore.Audio.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    add(MediaStore.Audio.Media.DATA)
                }
            }.toTypedArray()

            val selection: String
            val selectionArgs: Array<String>?
            if (isQPlus) {
                selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
                    "${MediaStore.Audio.Media.DURATION} > 0 AND " +
                    "(${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ? OR " +
                    "${MediaStore.Audio.Media.RELATIVE_PATH} = ?)"
                selectionArgs = arrayOf("Music/%", "Music")
            } else {
                @Suppress("DEPRECATION")
                val dataCol = MediaStore.Audio.Media.DATA
                @Suppress("DEPRECATION")
                val musicDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val musicPrefix = musicDir.absolutePath.trimEnd(File.separatorChar) + File.separator
                selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
                    "${MediaStore.Audio.Media.DURATION} > 0 AND " +
                    "$dataCol LIKE ?"
                selectionArgs = arrayOf("$musicPrefix%")
            }

            val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"
            val collectionUri = if (isQPlus) {
                MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
            } else {
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            }

            runCatching {
                context.contentResolver.query(
                    collectionUri,
                    projection,
                    selection,
                    selectionArgs,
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
                    val pathCol = if (isQPlus) {
                        cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
                    } else {
                        @Suppress("DEPRECATION")
                        cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                    }

                    @Suppress("DEPRECATION")
                    val legacyMusicPrefix = if (!isQPlus) {
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                            .absolutePath
                            .replace('\\', '/')
                            .trimEnd('/') + "/"
                    } else {
                        ""
                    }

                    while (cursor.moveToNext()) {
                        val rawPath = if (pathCol >= 0) cursor.getString(pathCol).orEmpty() else ""
                        val inMusicDir = if (isQPlus) {
                            isInsideRelativeMusicDirectory(rawPath)
                        } else {
                            rawPath.replace('\\', '/').startsWith(legacyMusicPrefix, ignoreCase = true)
                        }
                        if (!inMusicDir) continue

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

            tracks
        }

    suspend fun scan(unknownArtist: String, unknownAlbum: String): LibrarySnapshot {
        val tracks = scanTracks(unknownArtist, unknownAlbum)
        return buildLibrarySnapshot(tracks, isScanning = false, hasScannedOnce = true)
    }

    private fun isInsideRelativeMusicDirectory(rawRelativePath: String): Boolean {
        val normalized = rawRelativePath.replace('\\', '/').trimStart('/')
        return normalized.equals("Music", ignoreCase = true) ||
            normalized.startsWith("Music/", ignoreCase = true)
    }
}

fun buildLibrarySnapshot(
    tracks: List<Track>,
    isScanning: Boolean,
    hasScannedOnce: Boolean,
): LibrarySnapshot {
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
                artworkUri = sortedTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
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
                albumCount = if (multiTrackAlbums == 0) artistAlbums.size else multiTrackAlbums,
                singleCount = singleTracks,
                trackCount = artistTracks.size,
                artworkUri = artistTracks.firstOrNull { it.artworkUri != null }?.artworkUri,
                latestDateAddedSec = artistTracks.maxOf { it.dateAddedSec },
            )
        }
        .sortedBy { it.name.lowercase() }

    return LibrarySnapshot(
        tracks = tracks,
        albums = albums,
        artists = artists,
        isScanning = isScanning,
        hasScannedOnce = hasScannedOnce,
    )
}
