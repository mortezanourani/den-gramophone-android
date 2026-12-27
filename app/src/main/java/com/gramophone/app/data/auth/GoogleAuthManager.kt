package com.gramophone.app.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.gramophone.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

data class GoogleAuthState(
    val isSignedIn: Boolean = false,
    val displayName: String? = null,
    val email: String? = null,
    val uid: String? = null,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Manages Google Sign-In / Sign-Out backed by Firebase Auth and Jetpack Credential Manager.
 * Uses FirebaseAuth.AuthStateListener as the single source of truth for session state.
 */
class GoogleAuthManager(context: Context) {
    private val appContext = context.applicationContext
    private val auth: FirebaseAuth = Firebase.auth
    private val credentialManager: CredentialManager = CredentialManager.create(appContext)

    private val _state = MutableStateFlow(auth.currentUser.toAuthState())
    val state: StateFlow<GoogleAuthState> = _state.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _state.update { current ->
            user.toAuthState(
                isLoading = false,
                errorMessage = if (user != null) null else current.errorMessage,
            )
        }
    }

    init {
        auth.addAuthStateListener(authStateListener)
    }

    suspend fun signInWithGoogle(activityContext: Context) {
        val activity = activityContext.findActivity() ?: run {
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = appContext.getString(R.string.settings_drive_auth_failed),
                )
            }
            return
        }

        val clientId = run {
            val resId = appContext.resources.getIdentifier(
                "default_web_client_id",
                "string",
                appContext.packageName,
            )
            if (resId != 0) {
                appContext.getString(resId).takeIf { it.isNotBlank() }
            } else {
                null
            }
        } ?: run {
            Log.e(TAG, "Missing default_web_client_id: enable Google Sign-In in Firebase Console and refresh google-services.json")
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = appContext.getString(R.string.settings_drive_missing_oauth),
                )
            }
            return
        }

        _state.update { it.copy(isLoading = true, errorMessage = null) }

        val googleOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                _state.update { auth.currentUser.toAuthState(isLoading = false, errorMessage = null) }
            } else {
                Log.w(TAG, "Unexpected credential type: ${credential.type}")
                _state.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = appContext.getString(R.string.settings_drive_auth_failed),
                    )
                }
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            _state.update { it.copy(isLoading = false) }
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credentials available: ${e.message}", e)
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = appContext.getString(R.string.settings_drive_auth_failed),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed: ${e.message}", e)
            _state.update {
                it.copy(
                    isLoading = false,
                    errorMessage = appContext.getString(R.string.settings_drive_auth_failed),
                )
            }
        }
    }

    suspend fun signOut() {
        _state.update { it.copy(isLoading = true, errorMessage = null) }
        withContext(NonCancellable) {
            auth.signOut()
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state on sign-out: ${e.message}", e)
            }
            _state.value = GoogleAuthState()
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        auth.removeAuthStateListener(authStateListener)
    }

    private fun FirebaseUser?.toAuthState(
        isLoading: Boolean = false,
        errorMessage: String? = null,
    ): GoogleAuthState = if (this == null) {
        GoogleAuthState(isSignedIn = false, isLoading = isLoading, errorMessage = errorMessage)
    } else {
        GoogleAuthState(
            isSignedIn = true,
            displayName = displayName?.takeIf { it.isNotBlank() },
            email = email?.takeIf { it.isNotBlank() },
            uid = uid,
            isLoading = isLoading,
            errorMessage = errorMessage,
        )
    }
}
