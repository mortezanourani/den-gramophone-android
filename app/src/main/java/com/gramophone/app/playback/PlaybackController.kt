package com.gramophone.app.playback

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.RepeatModeOption
import com.gramophone.app.data.model.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PlaybackController(
    context: Context,
    private val scope: CoroutineScope,
    private val onTrackStarted: (Track) -> Unit,
) {
    private val appContext = context.applicationContext
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var lastReportedTrackId: Long? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
        }
    }

    init {
        val token = SessionToken(
            appContext,
            ComponentName(appContext, GramophonePlaybackService::class.java),
        )
        val future = MediaController.Builder(appContext, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { controller ->
                    mediaController = controller
                    controller.addListener(playerListener)
                    syncFromPlayer(controller)
                    startProgressTicker()
                }
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    fun playTracks(
        tracks: List<Track>,
        startIndex: Int = 0,
        shuffle: Boolean = false,
    ) {
        val controller = mediaController ?: return
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val mediaItems = tracks.map(::trackToMediaItem)
        controller.shuffleModeEnabled = shuffle
        controller.setMediaItems(mediaItems, safeIndex, 0L)
        controller.prepare()
        controller.play()
        syncFromPlayer(controller)
        val startedTrack = tracks.getOrNull(safeIndex)
        if (startedTrack != null) {
            lastReportedTrackId = startedTrack.id
            onTrackStarted(startedTrack)
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.mediaItemCount == 0) return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
        syncFromPlayer(controller)
    }

    fun seekToFraction(fraction: Float) {
        val controller = mediaController ?: return
        val duration = controller.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
        if (duration <= 0L) return
        val targetMs = (duration * fraction.coerceIn(0f, 1f)).toLong()
        controller.seekTo(targetMs)
        _playbackState.update { it.copy(positionMs = targetMs) }
    }

    fun skipToQueueIndex(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.seekToDefaultPosition(index)
        controller.prepare()
        controller.play()
        syncFromPlayer(controller)
    }

    fun removeFromQueue(index: Int) {
        val controller = mediaController ?: return
        if (index !in 0 until controller.mediaItemCount) return
        controller.removeMediaItem(index)
        syncFromPlayer(controller)
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = _playbackState.value.repeatMode.next()
        controller.repeatMode = when (next) {
            RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
            RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
            RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
        }
        syncFromPlayer(controller)
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
        syncFromPlayer(controller)
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null && controller.isPlaying) {
                    val duration = controller.duration.takeIf { it > 0L }
                        ?: _playbackState.value.durationMs
                    _playbackState.update {
                        it.copy(
                            positionMs = controller.currentPosition.coerceAtLeast(0L),
                            durationMs = duration.coerceAtLeast(0L),
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun syncFromPlayer(player: Player) {
        val queue = (0 until player.mediaItemCount).mapNotNull { index ->
            mediaItemToTrack(player.getMediaItemAt(index))
        }
        val currentIdx = player.currentMediaItemIndex.takeIf { it in queue.indices } ?: -1
        val currentTrack = queue.getOrNull(currentIdx)
        if (currentTrack != null && player.isPlaying && currentTrack.id != lastReportedTrackId) {
            lastReportedTrackId = currentTrack.id
            onTrackStarted(currentTrack)
        }
        val duration = player.duration.takeIf { it > 0L } ?: currentTrack?.durationMs ?: 0L
        val repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatModeOption.ALL
            Player.REPEAT_MODE_ONE -> RepeatModeOption.ONE
            else -> RepeatModeOption.OFF
        }
        _playbackState.value = PlaybackState(
            queue = queue,
            currentIndex = currentIdx,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration.coerceAtLeast(0L),
            repeatMode = repeatMode,
            shuffleEnabled = player.shuffleModeEnabled,
        )
    }

    private fun trackToMediaItem(track: Track): MediaItem {
        val extras = Bundle().apply {
            putLong(EXTRA_TRACK_ID, track.id)
            putLong(EXTRA_ARTIST_ID, track.artistId)
            putLong(EXTRA_ALBUM_ID, track.albumId)
            putLong(EXTRA_DURATION_MS, track.durationMs)
            putInt(EXTRA_TRACK_NUMBER, track.trackNumber)
            putInt(EXTRA_DISC_NUMBER, track.discNumber)
            putInt(EXTRA_YEAR, track.year)
            putLong(EXTRA_DATE_ADDED_SEC, track.dateAddedSec)
            putString(EXTRA_CONTENT_URI, track.contentUri)
            putString(EXTRA_ARTWORK_URI, track.artworkUri)
        }
        val metadata = MediaMetadata.Builder()
            .setTitle(track.title)
            .setArtist(track.artist)
            .setAlbumTitle(track.album)
            .setArtworkUri(track.artworkUri?.toUri())
            .setTrackNumber(track.trackNumber.takeIf { it > 0 })
            .setExtras(extras)
            .build()
        return MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(track.contentUri.toUri())
            .setMediaMetadata(metadata)
            .build()
    }

    private fun mediaItemToTrack(item: MediaItem): Track? {
        val meta = item.mediaMetadata
        val extras = meta.extras ?: return null
        val id = extras.getLong(EXTRA_TRACK_ID, 0L)
        if (id == 0L) return null
        return Track(
            id = id,
            title = meta.title?.toString().orEmpty(),
            artist = meta.artist?.toString().orEmpty(),
            artistId = extras.getLong(EXTRA_ARTIST_ID, 0L),
            album = meta.albumTitle?.toString().orEmpty(),
            albumId = extras.getLong(EXTRA_ALBUM_ID, 0L),
            durationMs = extras.getLong(EXTRA_DURATION_MS, 0L),
            trackNumber = extras.getInt(EXTRA_TRACK_NUMBER, 0),
            discNumber = extras.getInt(EXTRA_DISC_NUMBER, 1),
            year = extras.getInt(EXTRA_YEAR, 0),
            dateAddedSec = extras.getLong(EXTRA_DATE_ADDED_SEC, 0L),
            contentUri = extras.getString(EXTRA_CONTENT_URI).orEmpty(),
            artworkUri = extras.getString(EXTRA_ARTWORK_URI),
        )
    }

    fun release() {
        progressJob?.cancel()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        controllerFuture = null
    }

    private companion object {
        const val EXTRA_TRACK_ID = "track_id"
        const val EXTRA_ARTIST_ID = "artist_id"
        const val EXTRA_ALBUM_ID = "album_id"
        const val EXTRA_DURATION_MS = "duration_ms"
        const val EXTRA_TRACK_NUMBER = "track_number"
        const val EXTRA_DISC_NUMBER = "disc_number"
        const val EXTRA_YEAR = "year"
        const val EXTRA_DATE_ADDED_SEC = "date_added_sec"
        const val EXTRA_CONTENT_URI = "content_uri"
        const val EXTRA_ARTWORK_URI = "artwork_uri"
    }
}
