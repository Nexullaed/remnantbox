package com.remnantbox.app.core.session

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Keeps the student's tokens and profile in EncryptedSharedPreferences (AES-256, key held in the
 * Android Keystore). Tokens are never put in Room, plain preferences, logs or saved UI state.
 *
 * Writes use commit() (not apply()) on purpose: the server rotates the refresh token on every refresh and
 * treats reuse of an old one as theft. If the app were killed before a new token reached the disk, the next
 * start would send the old token and sign the student out everywhere.
 *
 * Call every method that changes the session from a background thread (the repositories do).
 */
class SessionManager(
    private val context: Context,
    scope: CoroutineScope,
) {
    private val lock = Any()
    private var prefs: SharedPreferences? = null

    @Volatile private var accessTokenCache: String? = null
    @Volatile private var refreshTokenCache: String? = null

    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    init {
        scope.launch(Dispatchers.IO) { load() }
    }

    fun accessToken(): String? = accessTokenCache

    fun refreshToken(): String? = refreshTokenCache

    /** Stores a fresh login: both tokens and the profile. */
    fun signIn(tokens: AuthTokens, user: UserProfile) {
        synchronized(lock) {
            accessTokenCache = tokens.accessToken
            refreshTokenCache = tokens.refreshToken
            prefs?.edit()
                ?.putString(KEY_ACCESS, tokens.accessToken)
                ?.putString(KEY_REFRESH, tokens.refreshToken)
                ?.putString(KEY_USER_ID, user.userId)
                ?.putString(KEY_USERNAME, user.username)
                ?.putString(KEY_EMAIL, user.email)
                ?.commit()
            _state.value = SessionState.SignedIn(user)
        }
    }

    /** Stores a rotated token pair after a refresh. The signed-in state does not change. */
    fun updateTokens(tokens: AuthTokens) {
        synchronized(lock) {
            accessTokenCache = tokens.accessToken
            refreshTokenCache = tokens.refreshToken
            prefs?.edit()
                ?.putString(KEY_ACCESS, tokens.accessToken)
                ?.putString(KEY_REFRESH, tokens.refreshToken)
                ?.commit()
        }
    }

    fun updateUser(user: UserProfile) {
        synchronized(lock) {
            if (_state.value !is SessionState.SignedIn) return
            prefs?.edit()
                ?.putString(KEY_USER_ID, user.userId)
                ?.putString(KEY_USERNAME, user.username)
                ?.putString(KEY_EMAIL, user.email)
                ?.commit()
            _state.value = SessionState.SignedIn(user)
        }
    }

    /** Forgets the session on this device. Local study data stays; it belongs to the account and returns on the next login. */
    fun signOut(sessionExpired: Boolean = false) {
        synchronized(lock) {
            accessTokenCache = null
            refreshTokenCache = null
            prefs?.edit()?.clear()?.commit()
            _state.value = SessionState.SignedOut(sessionExpired)
        }
    }

    /** Called once the "your session expired" notice has been shown, so it is not shown again. */
    fun acknowledgeSessionExpired() {
        synchronized(lock) {
            val current = _state.value
            if (current is SessionState.SignedOut && current.sessionExpired) {
                _state.value = SessionState.SignedOut(sessionExpired = false)
            }
        }
    }

    private fun load() {
        synchronized(lock) {
            val opened = openPrefs()
            prefs = opened
            val access = opened?.getString(KEY_ACCESS, null)
            val refresh = opened?.getString(KEY_REFRESH, null)
            val userId = opened?.getString(KEY_USER_ID, null)
            val username = opened?.getString(KEY_USERNAME, null)
            val email = opened?.getString(KEY_EMAIL, null)
            if (access != null && refresh != null && userId != null && username != null && email != null) {
                accessTokenCache = access
                refreshTokenCache = refresh
                _state.value = SessionState.SignedIn(UserProfile(userId, username, email))
            } else {
                _state.value = SessionState.SignedOut()
            }
        }
    }

    /** If the encrypted file or key is unreadable (for example after a device restore), start clean rather than crash. */
    private fun openPrefs(): SharedPreferences? {
        return try {
            createPrefs()
        } catch (e: Exception) {
            context.deleteSharedPreferences(PREFS_FILE)
            try {
                createPrefs()
            } catch (e2: Exception) {
                null
            }
        }
    }

    private fun createPrefs(): SharedPreferences {
        val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
        return EncryptedSharedPreferences.create(
            PREFS_FILE,
            masterKeyAlias,
            context,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    companion object {
        const val PREFS_FILE = "remnant_session"
        private const val KEY_ACCESS = "access_token"
        private const val KEY_REFRESH = "refresh_token"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
    }
}
