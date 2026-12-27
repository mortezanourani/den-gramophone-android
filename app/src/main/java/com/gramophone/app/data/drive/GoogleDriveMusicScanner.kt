package com.gramophone.app.data.drive

import android.app.PendingIntent
import android.content.Context
import android.util.Log
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.gramophone.app.data.model.Track
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.Instant

private const val TAG = "DriveMusicScanner"
private const val FOLDER_MIME = "application/vnd.google-apps.folder"
private const val DRIVE_ID_TAG = 0x4000_0000_0000_0000L

private val AUDIO_EXTENSIONS = setOf(
    "mp3", "flac", "m4a", "alac", "wav", "ogg", "opus", "aac", "wma",
)

sealed interface DriveScanResult {
    data class Success(val tracks: List<Track>) : DriveScanResult
    data class NeedsResolution(val pendingIntent: PendingIntent) : DriveScanResult
    data class Error(val message: String) : DriveScanResult
}

/**
 * Authorizes read-only Google Drive access and scans ONLY the top-level `Music` directory
 * (and subfolders inside `Music/`) — ignoring audio files located elsewhere in Drive.
 */
class GoogleDriveMusicScanner(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val authClient = Identity.getAuthorizationClient(appContext)

    suspend fun authorizeAndScan(
        unknownArtist: String,
        unknownAlbum: String,
    ): DriveScanResult = withContext(Dispatchers.IO) {
        try {
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(DriveAuthTokenStore.DRIVE_READONLY_SCOPE)))
                .build()
            val result = authClient.authorize(request).await()
            if (result.hasResolution()) {
                val pendingIntent = result.pendingIntent
                return@withContext if (pendingIntent != null) {
                    DriveScanResult.NeedsResolution(pendingIntent)
                } else {
                    DriveScanResult.Error("Google Drive authorization requires user confirmation.")
                }
            }
            val token = result.accessToken
            if (token.isNullOrBlank()) {
                return@withContext DriveScanResult.Error("Google Drive access token unavailable.")
            }
            DriveAuthTokenStore.accessToken = token
            scanMusicDirectory(token, unknownArtist, unknownAlbum)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Google Drive authorization/scan failed: ${e.message}", e)
            DriveScanResult.Error(e.message ?: "Google Drive scan failed.")
        }
    }

    suspend fun scanWithExistingToken(
        token: String,
        unknownArtist: String,
        unknownAlbum: String,
    ): DriveScanResult = withContext(Dispatchers.IO) {
        DriveAuthTokenStore.accessToken = token
        scanMusicDirectory(token, unknownArtist, unknownAlbum)
    }

    fun clearToken() {
        DriveAuthTokenStore.accessToken = null
    }

    private fun scanMusicDirectory(
        accessToken: String,
        unknownArtist: String,
        unknownAlbum: String,
    ): DriveScanResult {
        return try {
            val musicFolders = listFiles(
                accessToken = accessToken,
                query = "'root' in parents and mimeType = '$FOLDER_MIME' and name = 'Music' and trashed = false",
            )
            if (musicFolders.isEmpty()) {
                Log.i(TAG, "No top-level Music directory found in Google Drive.")
                return DriveScanResult.Success(emptyList())
            }

            data class FolderEntry(val id: String, val pathSegments: List<String>)

            val queue = ArrayDeque<FolderEntry>()
            val visitedFolders = mutableSetOf<String>()
            musicFolders.forEach { folder ->
                if (visitedFolders.add(folder.id)) {
                    queue.add(FolderEntry(folder.id, emptyList()))
                }
            }

            val tracks = mutableListOf<Track>()

            while (queue.isNotEmpty()) {
                val current = queue.removeFirst()
                val children = listFiles(
                    accessToken = accessToken,
                    query = "'${escapeDriveQuery(current.id)}' in parents and trashed = false",
                )

                for (entry in children) {
                    if (entry.mimeType == FOLDER_MIME) {
                        if (visitedFolders.add(entry.id)) {
                            queue.add(
                                FolderEntry(
                                    id = entry.id,
                                    pathSegments = current.pathSegments + entry.name.trim(),
                                ),
                            )
                        }
                    } else if (isAudioFile(entry.name, entry.mimeType)) {
                        tracks.add(
                            buildDriveTrack(
                                entry = entry,
                                relativeFolders = current.pathSegments,
                                unknownArtist = unknownArtist,
                                unknownAlbum = unknownAlbum,
                            ),
                        )
                    }
                }
            }

            DriveScanResult.Success(tracks)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed scanning Google Drive Music directory: ${e.message}", e)
            DriveScanResult.Error(e.message ?: "Failed scanning Google Drive Music directory.")
        }
    }

    private data class DriveFileEntry(
        val id: String,
        val name: String,
        val mimeType: String,
        val modifiedTimeSec: Long,
        val thumbnailLink: String?,
    )

    private fun listFiles(accessToken: String, query: String): List<DriveFileEntry> {
        val entries = mutableListOf<DriveFileEntry>()
        var pageToken: String? = null

        do {
            val encodedQuery = URLEncoder.encode(query, StandardCharsets.UTF_8.name())
            val encodedFields = URLEncoder.encode(
                "nextPageToken,files(id,name,mimeType,modifiedTime,thumbnailLink)",
                StandardCharsets.UTF_8.name(),
            )
            val urlBuilder = StringBuilder(
                "https://www.googleapis.com/drive/v3/files" +
                    "?q=$encodedQuery&pageSize=100&fields=$encodedFields&supportsAllDrives=false",
            )
            if (!pageToken.isNullOrBlank()) {
                urlBuilder.append("&pageToken=")
                    .append(URLEncoder.encode(pageToken, StandardCharsets.UTF_8.name()))
            }

            val connection = (URL(urlBuilder.toString()).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 20_000
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Accept", "application/json")
            }

            try {
                val code = connection.responseCode
                val body = if (code in 200..299) {
                    connection.inputStream.bufferedReader().use { it.readText() }
                } else {
                    val errorBody = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                    throw IllegalStateException("Google Drive API HTTP $code: ${errorBody.take(240)}")
                }

                val json = JSONObject(body)
                val files = json.optJSONArray("files")
                if (files != null) {
                    for (i in 0 until files.length()) {
                        val obj = files.getJSONObject(i)
                        val modifiedSec = obj.optString("modifiedTime").let { iso ->
                            runCatching { Instant.parse(iso).epochSecond }.getOrDefault(0L)
                        }
                        entries.add(
                            DriveFileEntry(
                                id = obj.getString("id"),
                                name = obj.optString("name"),
                                mimeType = obj.optString("mimeType"),
                                modifiedTimeSec = modifiedSec,
                                thumbnailLink = obj.optString("thumbnailLink").takeIf { it.isNotBlank() },
                            ),
                        )
                    }
                }
                pageToken = json.optString("nextPageToken").takeIf { it.isNotBlank() }
            } finally {
                connection.disconnect()
            }
        } while (!pageToken.isNullOrBlank())

        return entries
    }

    private fun isAudioFile(name: String, mimeType: String): Boolean {
        if (mimeType.startsWith("audio/", ignoreCase = true)) return true
        val ext = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return ext in AUDIO_EXTENSIONS
    }

    private fun buildDriveTrack(
        entry: DriveFileEntry,
        relativeFolders: List<String>,
        unknownArtist: String,
        unknownAlbum: String,
    ): Track {
        val cleanFolders = relativeFolders.filter { it.isNotBlank() }
        val artistName = when {
            cleanFolders.size >= 2 -> cleanFolders[cleanFolders.size - 2]
            else -> unknownArtist
        }
        val albumName = when {
            cleanFolders.isNotEmpty() -> cleanFolders.last()
            else -> unknownAlbum
        }

        val baseName = entry.name.substringBeforeLast('.', missingDelimiterValue = entry.name).trim()
        val parsed = parseTrackPrefix(baseName)
        val trackTitle = parsed.title.ifBlank { baseName.ifBlank { unknownAlbum } }

        val artistId = stableDriveId("artist:${artistName.lowercase()}")
        val albumId = stableDriveId("album:${artistName.lowercase()}|${albumName.lowercase()}")
        val trackId = stableDriveId("file:${entry.id}")

        return Track(
            id = trackId,
            title = trackTitle,
            artist = artistName,
            artistId = artistId,
            album = albumName,
            albumId = albumId,
            durationMs = 0L,
            trackNumber = parsed.trackNumber,
            discNumber = 1,
            year = 0,
            dateAddedSec = entry.modifiedTimeSec,
            contentUri = "https://www.googleapis.com/drive/v3/files/${entry.id}?alt=media",
            artworkUri = entry.thumbnailLink,
        )
    }

    private data class ParsedFileName(val trackNumber: Int, val title: String)

    private fun parseTrackPrefix(baseName: String): ParsedFileName {
        val match = Regex("""^(\d{1,3})\s*[-._)]\s*(.+)$""").find(baseName)
            ?: Regex("""^(\d{1,2})\s+(.+)$""").find(baseName)
        return if (match != null) {
            val number = match.groupValues[1].toIntOrNull() ?: 0
            val title = match.groupValues[2].trim()
            ParsedFileName(trackNumber = number.coerceAtLeast(0), title = title)
        } else {
            ParsedFileName(trackNumber = 0, title = baseName)
        }
    }

    private fun escapeDriveQuery(value: String): String =
        value.replace("\\", "\\\\").replace("'", "\\'")

    private fun stableDriveId(key: String): Long {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(StandardCharsets.UTF_8))
        var hash = 0L
        for (i in 0 until 8) {
            hash = (hash shl 8) or (digest[i].toLong() and 0xFFL)
        }
        return (hash and 0x3FFF_FFFF_FFFF_FFFFL) or DRIVE_ID_TAG
    }
}
