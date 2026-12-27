package com.gramophone.app.ui.navigation

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.gramophone.app.data.media.AudioPermissions
import com.gramophone.app.data.preferences.ThemeMode
import com.gramophone.app.ui.GramophoneViewModel
import com.gramophone.app.ui.components.MiniPlayer
import com.gramophone.app.ui.home.HomeScreen
import com.gramophone.app.ui.library.AlbumDetailScreen
import com.gramophone.app.ui.library.AlbumsScreen
import com.gramophone.app.ui.library.ArtistDetailScreen
import com.gramophone.app.ui.library.ArtistsScreen
import com.gramophone.app.ui.library.RecentlyAddedScreen
import com.gramophone.app.ui.library.RecentlyPlayedScreen
import com.gramophone.app.ui.nowplaying.NowPlayingScreen
import com.gramophone.app.ui.settings.SettingsScreen
import com.gramophone.app.ui.start.StartScreen

@Composable
fun GramophoneApp(
    viewModel: GramophoneViewModel,
    themeMode: ThemeMode,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val library by viewModel.library.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAddedItems.collectAsStateWithLifecycle()
    val recentlyPlayed by viewModel.recentlyPlayedItems.collectAsStateWithLifecycle()
    val hasAudioPermission by viewModel.hasAudioPermission.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val googleAuthState by viewModel.googleAuthState.collectAsStateWithLifecycle()
    val driveTrackCount by viewModel.driveTrackCount.collectAsStateWithLifecycle()
    val driveAuthPendingIntent by viewModel.driveAuthPendingIntent.collectAsStateWithLifecycle()

    val driveAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.handleDriveAuthorizationResult(result.data)
    }

    LaunchedEffect(driveAuthPendingIntent) {
        val pendingIntent = driveAuthPendingIntent ?: return@LaunchedEffect
        viewModel.consumeDriveAuthPendingIntent()
        runCatching {
            driveAuthLauncher.launch(IntentSenderRequest.Builder(pendingIntent.intentSender).build())
        }
    }

    LaunchedEffect(googleAuthState.errorMessage) {
        val message = googleAuthState.errorMessage ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        viewModel.clearAuthError()
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshPermissionsAndScan()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshNotificationPermission()
    }

    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    val requestAudioPermission: () -> Unit = {
        audioPermissionLauncher.launch(AudioPermissions.requiredReadAudioPermission())
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val isStartScreen = currentDestination?.hasRoute<StartRoute>() == true
    val isNowPlaying = currentDestination?.hasRoute<NowPlayingRoute>() == true

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (!isStartScreen) {
                            Modifier.windowInsetsPadding(WindowInsets.statusBars)
                        } else {
                            Modifier
                        },
                    ),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = StartRoute,
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                    popEnterTransition = { fadeIn() },
                    popExitTransition = { fadeOut() },
                ) {
                    composable<StartRoute> {
                        StartScreen(
                            onOpenHome = {
                                navController.navigate(HomeRoute) {
                                    popUpTo<StartRoute> { inclusive = true }
                                }
                            },
                        )
                    }

                    composable<HomeRoute> {
                        HomeScreen(
                            library = library,
                            onOpenAlbums = { navController.navigate(AlbumsRoute) },
                            onOpenArtists = { navController.navigate(ArtistsRoute) },
                            onOpenRecentlyPlayed = { navController.navigate(RecentlyPlayedRoute) },
                            onOpenRecentlyAdded = { navController.navigate(RecentlyAddedRoute) },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onAlbumClick = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onArtistClick = { artistId ->
                                viewModel.recordArtistVisited(artistId)
                                navController.navigate(ArtistDetailRoute(artistId))
                            },
                            onTrackPlay = { track -> viewModel.playSingleTrack(track) },
                        )
                    }

                    composable<AlbumsRoute> {
                        AlbumsScreen(
                            library = library,
                            playbackState = playbackState,
                            hasAudioPermission = hasAudioPermission,
                            onRequestPermission = requestAudioPermission,
                            onOpenAppSettings = openAppSettings,
                            onRescan = viewModel::scanLibrary,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onAlbumClick = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onPlayAlbum = { album -> viewModel.playAlbum(album) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                        )
                    }

                    composable<AlbumDetailRoute> { entry ->
                        val route = entry.toRoute<AlbumDetailRoute>()
                        val album = library.albums.firstOrNull { it.id == route.albumId }
                        AlbumDetailScreen(
                            album = album,
                            playbackState = playbackState,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onArtistClick = { artistId ->
                                viewModel.recordArtistVisited(artistId)
                                navController.navigate(ArtistDetailRoute(artistId))
                            },
                            onTrackClick = { selectedAlbum, trackIdx ->
                                viewModel.playAlbum(selectedAlbum, startTrackIndex = trackIdx)
                            },
                        )
                    }

                    composable<ArtistsRoute> {
                        ArtistsScreen(
                            library = library,
                            hasAudioPermission = hasAudioPermission,
                            onRequestPermission = requestAudioPermission,
                            onOpenAppSettings = openAppSettings,
                            onRescan = viewModel::scanLibrary,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onArtistClick = { artistId ->
                                viewModel.recordArtistVisited(artistId)
                                navController.navigate(ArtistDetailRoute(artistId))
                            },
                            onShuffleArtist = viewModel::shuffleArtist,
                        )
                    }

                    composable<ArtistDetailRoute> { entry ->
                        val route = entry.toRoute<ArtistDetailRoute>()
                        val artist = library.artists.firstOrNull { it.id == route.artistId }
                        val releases = viewModel.getArtistReleases(route.artistId)
                        ArtistDetailScreen(
                            artist = artist,
                            releases = releases,
                            playbackState = playbackState,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onAlbumClick = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onPlayAlbum = { album -> viewModel.playAlbum(album) },
                            onPlaySingle = { track -> viewModel.playSingleTrack(track) },
                            onTogglePlayPause = viewModel::togglePlayPause,
                        )
                    }

                    composable<RecentlyAddedRoute> {
                        RecentlyAddedScreen(
                            items = recentlyAdded,
                            playbackState = playbackState,
                            hasAudioPermission = hasAudioPermission,
                            isScanning = library.isScanning,
                            onRequestPermission = requestAudioPermission,
                            onOpenAppSettings = openAppSettings,
                            onRescan = viewModel::scanLibrary,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onAlbumClick = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onArtistClick = { artistId ->
                                viewModel.recordArtistVisited(artistId)
                                navController.navigate(ArtistDetailRoute(artistId))
                            },
                            onPlayAlbum = { album -> viewModel.playAlbum(album) },
                            onPlayTrack = { track -> viewModel.playSingleTrack(track) },
                            onShuffleArtist = viewModel::shuffleArtist,
                            onTogglePlayPause = viewModel::togglePlayPause,
                        )
                    }

                    composable<RecentlyPlayedRoute> {
                        RecentlyPlayedScreen(
                            items = recentlyPlayed,
                            playbackState = playbackState,
                            hasAudioPermission = hasAudioPermission,
                            onRequestPermission = requestAudioPermission,
                            onOpenAppSettings = openAppSettings,
                            onBack = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onAlbumClick = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onArtistClick = { artistId ->
                                viewModel.recordArtistVisited(artistId)
                                navController.navigate(ArtistDetailRoute(artistId))
                            },
                            onPlayAlbum = { album -> viewModel.playAlbum(album) },
                            onPlayTrack = { track -> viewModel.playSingleTrack(track) },
                            onShuffleArtist = viewModel::shuffleArtist,
                            onTogglePlayPause = viewModel::togglePlayPause,
                        )
                    }

                    composable<NowPlayingRoute> {
                        NowPlayingScreen(
                            playbackState = playbackState,
                            onDismiss = { navController.popBackStack() },
                            onOpenSettings = { navController.navigate(SettingsRoute) },
                            onQueueItemClick = viewModel::skipToQueueIndex,
                            onTogglePlayPause = viewModel::togglePlayPause,
                            onGoToAlbum = { albumId ->
                                navController.navigate(AlbumDetailRoute(albumId))
                            },
                            onGoToArtist = { artistId ->
                                viewModel.recordArtistVisited(artistId)
                                navController.navigate(ArtistDetailRoute(artistId))
                            },
                            onRemoveFromQueue = viewModel::removeFromQueue,
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            themeMode = themeMode,
                            hasAudioPermission = hasAudioPermission,
                            hasNotificationPermission = hasNotificationPermission,
                            isDriveConnected = googleAuthState.isSignedIn,
                            isDriveAuthLoading = googleAuthState.isLoading,
                            driveUserName = googleAuthState.displayName,
                            driveUserEmail = googleAuthState.email,
                            driveTrackCount = driveTrackCount,
                            onDriveAuthClick = {
                                if (!googleAuthState.isLoading) {
                                    if (googleAuthState.isSignedIn) {
                                        viewModel.signOutGoogle()
                                    } else {
                                        viewModel.signInWithGoogle(context)
                                    }
                                }
                            },
                            onThemeModeChange = viewModel::setThemeMode,
                            onRequestAudioAccess = {
                                if (hasAudioPermission) {
                                    openAppSettings()
                                } else {
                                    requestAudioPermission()
                                }
                            },
                            onRequestNotifications = requestNotificationPermission,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }

            if (!isStartScreen) {
                MiniPlayer(
                    playbackState = playbackState,
                    onTitleClick = {
                        if (!isNowPlaying) {
                            navController.navigate(NowPlayingRoute)
                        }
                    },
                    onPlayPauseClick = viewModel::togglePlayPause,
                    onSeekFraction = viewModel::seekToFraction,
                    onRepeatClick = viewModel::cycleRepeatMode,
                    onShuffleClick = viewModel::toggleShuffle,
                )
            }
        }
    }
}
