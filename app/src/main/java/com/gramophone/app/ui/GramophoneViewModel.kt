package com.gramophone.app.ui

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.identity.Identity
import com.gramophone.app.R
import com.gramophone.app.data.auth.GoogleAuthManager
import com.gramophone.app.data.auth.GoogleAuthState
import com.gramophone.app.data.drive.DriveScanResult
import com.gramophone.app.data.drive.GoogleDriveMusicScanner
import com.gramophone.app.data.media.AudioPermissions
import com.gramophone.app.data.media.MediaStoreScanner
import com.gramophone.app.data.media.buildLibrarySnapshot
import com.gramophone.app.data.model.Album
import com.gramophone.app.data.model.Artist
import com.gramophone.app.data.model.ArtistReleaseItem
import com.gramophone.app.data.model.LibrarySnapshot
import com.gramophone.app.data.model.MixedLibraryItem
import com.gramophone.app.data.model.PlaybackState
import com.gramophone.app.data.model.RecentItemType
import com.gramophone.app.data.model.Track
import com.gramophone.app.data.preferences.DataStoreThemePreferencesRepository
import com.gramophone.app.data.preferences.ThemeMode
import com.gramophone.app.playback.PlaybackController
import com.gramophone.app.ui.theme.ThemeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "GramophoneVM"

class GramophoneViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val preferencesRepository = DataStoreThemePreferencesRepository(appContext)
    private val mediaStoreScanner = MediaStoreScanner(appContext)
    private val driveMusicScanner = GoogleDriveMusicScanner(appContext)
    private val googleAuthManager = GoogleAuthManager(appContext)

    val googleAuthState: StateFlow<GoogleAuthState> = googleAuthManager.state

    private val playbackController = PlaybackController(
        context = appContext,
        scope = viewModelScope,
        onTrackStarted = { track ->
            viewModelScope.launch {
                preferencesRepository.recordRecent(RecentItemType.TRACK, track.id)
            }
        },
    )

    val themeUiState: StateFlow<ThemeUiState> = preferencesRepository.themeMode
        .map<ThemeMode, ThemeUiState> { ThemeUiState.Success(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeUiState.Loading,
        )

    private val _hasAudioPermission = MutableStateFlow(AudioPermissions.hasReadAudioPermission(appContext))
    val hasAudioPermission: StateFlow<Boolean> = _hasAudioPermission.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(AudioPermissions.hasNotificationPermission(appContext))
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _localTracks = MutableStateFlow<List<Track>>(emptyList())
    private val _driveTracks = MutableStateFlow<List<Track>>(emptyList())
    val driveTrackCount: StateFlow<Int> = _driveTracks
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _isScanningLocal = MutableStateFlow(false)
    private val _isScanningDrive = MutableStateFlow(false)
    private val _hasScannedLocalOnce = MutableStateFlow(false)

    private val _driveAuthPendingIntent = MutableStateFlow<PendingIntent?>(null)
    val driveAuthPendingIntent: StateFlow<PendingIntent?> = _driveAuthPendingIntent.asStateFlow()

    val library: StateFlow<LibrarySnapshot> = combine(
        _localTracks,
        _driveTracks,
        _isScanningLocal,
        _isScanningDrive,
        _hasScannedLocalOnce,
    ) { local, drive, scanningLocal, scanningDrive, scannedLocalOnce ->
        buildLibrarySnapshot(
            tracks = local + drive,
            isScanning = scanningLocal || scanningDrive,
            hasScannedOnce = scannedLocalOnce,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibrarySnapshot())

    val playbackState: StateFlow<PlaybackState> = playbackController.playbackState

    val recentlyAddedItems: StateFlow<List<MixedLibraryItem>> = library
        .map { snapshot ->
            buildRecentlyAdded(
                snapshot = snapshot,
                unknownAlbum = appContext.getString(R.string.unknown_album),
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentlyPlayedItems: StateFlow<List<MixedLibraryItem>> = combine(
        library,
        preferencesRepository.recentEntries,
    ) { snapshot, recents ->
        val albumsById = snapshot.albums.associateBy { it.id }
        val artistsById = snapshot.artists.associateBy { it.id }
        val tracksById = snapshot.tracks.associateBy { it.id }
        recents.mapNotNull { entry ->
            when (entry.itemType) {
                RecentItemType.ALBUM -> albumsById[entry.itemId]?.let {
                    MixedLibraryItem.AlbumItem(it, entry.timestampMs)
                }
                RecentItemType.ARTIST -> artistsById[entry.itemId]?.let {
                    MixedLibraryItem.ArtistItem(it, entry.timestampMs)
                }
                RecentItemType.TRACK -> tracksById[entry.itemId]?.let {
                    MixedLibraryItem.TrackItem(it, entry.timestampMs)
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        refreshPermissionsAndScan()
        observeGoogleAuthForDriveSync()
    }

    private fun observeGoogleAuthForDriveSync() {
        viewModelScope.launch {
            googleAuthState
                .map { it.isSignedIn to it.uid }
                .distinctUntilChanged()
                .collect { (signedIn, _) ->
                    if (signedIn) {
                        scanGoogleDriveMusic()
                    } else {
                        driveMusicScanner.clearToken()
                        _driveTracks.value = emptyList()
                        _driveAuthPendingIntent.value = null
                    }
                }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun refreshPermissionsAndScan() {
        val audioGranted = AudioPermissions.hasReadAudioPermission(appContext)
        val notifGranted = AudioPermissions.hasNotificationPermission(appContext)
        _hasAudioPermission.value = audioGranted
        _hasNotificationPermission.value = notifGranted
        if (audioGranted) {
            scanLibrary()
        } else {
            _localTracks.value = emptyList()
            _isScanningLocal.value = false
            _hasScannedLocalOnce.value = true
        }
    }

    fun refreshNotificationPermission() {
        _hasNotificationPermission.value = AudioPermissions.hasNotificationPermission(appContext)
    }

    fun scanLibrary() {
        if (!_isScanningLocal.value) {
            viewModelScope.launch {
                _isScanningLocal.value = true
                val tracks = mediaStoreScanner.scanTracks(
                    unknownArtist = appContext.getString(R.string.unknown_artist),
                    unknownAlbum = appContext.getString(R.string.unknown_album),
                )
                _localTracks.value = tracks
                _isScanningLocal.value = false
                _hasScannedLocalOnce.value = true
            }
        }
        if (googleAuthState.value.isSignedIn) {
            scanGoogleDriveMusic()
        }
    }

    fun scanGoogleDriveMusic() {
        if (_isScanningDrive.value || !googleAuthState.value.isSignedIn) return
        viewModelScope.launch {
            _isScanningDrive.value = true
            val result = driveMusicScanner.authorizeAndScan(
                unknownArtist = appContext.getString(R.string.unknown_artist),
                unknownAlbum = appContext.getString(R.string.unknown_album),
            )
            handleDriveScanResult(result)
            _isScanningDrive.value = false
        }
    }

    fun consumeDriveAuthPendingIntent() {
        _driveAuthPendingIntent.value = null
    }

    fun handleDriveAuthorizationResult(data: Intent?) {
        if (data == null) return
        viewModelScope.launch {
            val token = runCatching {
                Identity.getAuthorizationClient(appContext)
                    .getAuthorizationResultFromIntent(data)
                    .accessToken
            }.onFailure {
                Log.w(TAG, "Failed extracting Drive authorization result: ${it.message}", it)
            }.getOrNull()

            if (!token.isNullOrBlank()) {
                _isScanningDrive.value = true
                val result = driveMusicScanner.scanWithExistingToken(
                    token = token,
                    unknownArtist = appContext.getString(R.string.unknown_artist),
                    unknownAlbum = appContext.getString(R.string.unknown_album),
                )
                handleDriveScanResult(result)
                _isScanningDrive.value = false
            }
        }
    }

    private fun handleDriveScanResult(result: DriveScanResult) {
        when (result) {
            is DriveScanResult.Success -> {
                _driveTracks.value = result.tracks
            }
            is DriveScanResult.NeedsResolution -> {
                _driveAuthPendingIntent.value = result.pendingIntent
            }
            is DriveScanResult.Error -> {
                Log.w(TAG, "Google Drive Music scan error: ${result.message}")
            }
        }
    }

    fun getAlbumById(albumId: Long): Album? =
        library.value.albums.firstOrNull { it.id == albumId }

    fun getArtistById(artistId: Long): Artist? =
        library.value.artists.firstOrNull { it.id == artistId }

    fun getArtistReleases(artistId: Long): List<ArtistReleaseItem> {
        val snapshot = library.value
        val artistAlbums = snapshot.albums.filter { it.artistId == artistId }
        val releases = mutableListOf<ArtistReleaseItem>()
        artistAlbums.forEach { album ->
            if (album.trackCount >= 2) {
                releases.add(ArtistReleaseItem.AlbumRelease(album))
            } else {
                album.tracks.forEach { single ->
                    releases.add(ArtistReleaseItem.SingleRelease(single))
                }
            }
        }
        return releases.sortedWith(
            compareByDescending<ArtistReleaseItem> { it.dateAddedSec }
                .thenBy { it.title.lowercase() },
        )
    }

    fun playAlbum(album: Album, startTrackIndex: Int = 0) {
        playbackController.playTracks(album.tracks, startIndex = startTrackIndex, shuffle = false)
        viewModelScope.launch {
            preferencesRepository.recordRecent(RecentItemType.ALBUM, album.id)
        }
    }

    fun playSingleTrack(track: Track) {
        val albumTracks = getAlbumById(track.albumId)?.tracks
        if (albumTracks != null && albumTracks.isNotEmpty()) {
            val idx = albumTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
            playbackController.playTracks(albumTracks, startIndex = idx, shuffle = false)
        } else {
            playbackController.playTracks(listOf(track), startIndex = 0, shuffle = false)
        }
    }

    fun shuffleArtist(artist: Artist) {
        val artistTracks = library.value.tracks.filter { it.artistId == artist.id }
        if (artistTracks.isNotEmpty()) {
            playbackController.playTracks(artistTracks, startIndex = 0, shuffle = true)
            viewModelScope.launch {
                preferencesRepository.recordRecent(RecentItemType.ARTIST, artist.id)
            }
        }
    }

    fun recordArtistVisited(artistId: Long) {
        viewModelScope.launch {
            preferencesRepository.recordRecent(RecentItemType.ARTIST, artistId)
        }
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekToFraction(fraction: Float) = playbackController.seekToFraction(fraction)
    fun skipToQueueIndex(index: Int) = playbackController.skipToQueueIndex(index)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun toggleShuffle() = playbackController.toggleShuffle()

    private fun buildRecentlyAdded(
        snapshot: LibrarySnapshot,
        unknownAlbum: String,
    ): List<MixedLibraryItem> {
        val albumItems = snapshot.albums
            .filterNot { isNoAlbumName(it.title, unknownAlbum) }
            .map { MixedLibraryItem.AlbumItem(it, it.dateAddedSec) }
        val artistItems = snapshot.artists
            .map { MixedLibraryItem.ArtistItem(it, it.latestDateAddedSec) }
        val ungroupedTrackItems = snapshot.tracks
            .filter { track -> track.albumId <= 0L || isNoAlbumName(track.album, unknownAlbum) }
            .map { MixedLibraryItem.TrackItem(it, it.dateAddedSec) }
        return (albumItems + artistItems + ungroupedTrackItems)
            .sortedByDescending { it.timestamp }
            .take(40)
    }

    private fun isNoAlbumName(albumName: String, unknownAlbum: String): Boolean {
        val trimmed = albumName.trim()
        return trimmed.isEmpty() ||
            trimmed.equals("<unknown>", ignoreCase = true) ||
            trimmed.equals(unknownAlbum, ignoreCase = true)
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            googleAuthManager.signInWithGoogle(activityContext)
        }
    }

    fun signOutGoogle() {
        viewModelScope.launch {
            driveMusicScanner.clearToken()
            _driveTracks.value = emptyList()
            _driveAuthPendingIntent.value = null
            googleAuthManager.signOut()
        }
    }

    fun clearAuthError() {
        googleAuthManager.clearError()
    }

    override fun onCleared() {
        googleAuthManager.release()
        playbackController.release()
        super.onCleared()
    }
}
