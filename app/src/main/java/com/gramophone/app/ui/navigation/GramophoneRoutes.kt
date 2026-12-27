package com.gramophone.app.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object StartRoute

@Serializable
data object HomeRoute

@Serializable
data object AlbumsRoute

@Serializable
data class AlbumDetailRoute(val albumId: Long)

@Serializable
data object ArtistsRoute

@Serializable
data class ArtistDetailRoute(val artistId: Long)

@Serializable
data object RecentlyAddedRoute

@Serializable
data object RecentlyPlayedRoute

@Serializable
data object NowPlayingRoute

@Serializable
data object SettingsRoute
