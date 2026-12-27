package com.gramophone.app.data.drive

/**
 * In-memory holder for the active Google Drive OAuth2 bearer token used by both
 * [GoogleDriveMusicScanner] and Media3's streaming data source inside playback service.
 */
object DriveAuthTokenStore {
    @Volatile
    var accessToken: String? = null

    const val DRIVE_READONLY_SCOPE = "https://www.googleapis.com/auth/drive.readonly"
    const val DRIVE_API_HOST = "www.googleapis.com"
}
