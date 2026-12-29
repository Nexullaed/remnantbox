package com.remnantbox.app.data.repository

import com.remnantbox.app.core.session.JwtClaims
import com.remnantbox.app.core.session.SessionManager
import com.remnantbox.app.core.session.SessionState
import com.remnantbox.app.core.session.UserProfile
import com.remnantbox.app.data.remote.ApiError
import com.remnantbox.app.data.remote.ApiResult
import com.remnantbox.app.data.remote.AuthApiClient
import com.remnantbox.app.data.remote.LoginResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Everything the app does with accounts. ViewModels talk to this, never to HTTP or storage directly. */
class AuthRepository(
    private val api: AuthApiClient,
    private val sessions: SessionManager,
    private val appScope: CoroutineScope,
    private val deviceName: String,
) {
    val sessionState: StateFlow<SessionState> = sessions.state

    /** False in a build with no (valid) server address: the app then runs in guest mode only. */
    val isAvailable: Boolean get() = api.isConfigured

    suspend fun register(username: String, email: String, password: String): ApiResult<Unit> =
        api.register(username, email, password)

    suspend fun verifyEmail(email: String, code: String): ApiResult<Unit> =
    api.verifyEmail(email, code)

    suspend fun resendVerification(email: String): ApiResult<Unit> = api.resendVerification(email)

    suspend fun forgotPassword(email: String): ApiResult<Unit> = api.forgotPassword(email)

    suspend fun resetPassword(
    email: String,
    code: String,
    newPassword: String,
): ApiResult<Unit> = api.resetPassword(email, code, newPassword)

    /** Logs in and saves the session (encrypted) so the next app start goes straight to Home. */
    suspend fun login(identifier: String, password: String): ApiResult<UserProfile> =
        withContext(Dispatchers.IO) {
            when (val result = api.login(identifier, password, deviceName)) {
                is ApiResult.Failure -> result
                is ApiResult.Success -> completeLogin(identifier, result.value)
            }
        }

    private suspend fun completeLogin(identifier: String, login: LoginResponse): ApiResult<UserProfile> {
        val claims = JwtClaims.parse(login.tokens.accessToken)
        val userId = login.user.userId ?: claims?.subject
            ?: return ApiResult.Failure(ApiError.Server(UNEXPECTED_RESPONSE))

        val typedEmail = if (identifier.contains('@')) identifier else ""
        val typedName = if (identifier.contains('@')) identifier.substringBefore('@') else identifier
        val provisional = UserProfile(
            userId = userId,
            username = login.user.username ?: typedName,
            email = login.user.email ?: typedEmail,
        )
        sessions.signIn(login.tokens, provisional)

        // The server did not tell us the full profile at login: fetch it (the student is already signed in).
        if (login.user.username == null || login.user.email == null) {
            val me = api.me()
            if (me is ApiResult.Success) {
                sessions.updateUser(
                    provisional.copy(
                        username = me.value.username ?: provisional.username,
                        email = me.value.email ?: provisional.email,
                    ),
                )
            }
        }
        val current = sessions.state.value
        return ApiResult.Success(if (current is SessionState.SignedIn) current.user else provisional)
    }

    /**
     * Signs out on this device immediately (works offline), then tells the server in the background so the
     * refresh token is revoked. Local study data is kept for the next login.
     */
    fun logout() {
        appScope.launch(Dispatchers.IO) {
            val refresh = sessions.refreshToken()
            val access = sessions.accessToken()
            sessions.signOut()
            if (refresh != null) api.logout(refresh, access)
        }
    }

    /**
     * At app start: if the 15-minute access token has expired, quietly get a new pair. Offline is fine (the
     * student stays signed in); only a server rejection signs them out.
     */
    suspend fun refreshSessionIfNeeded() {
        withContext(Dispatchers.IO) {
            val access = sessions.accessToken()
            if (access != null && sessions.refreshToken() != null &&
                JwtClaims.needsRefresh(access, System.currentTimeMillis())
            ) {
                api.refreshTokens(staleAccessToken = access)
            }
        }
    }

    fun acknowledgeSessionExpired() {
        sessions.acknowledgeSessionExpired()
    }

    private companion object {
        const val UNEXPECTED_RESPONSE = 0
    }
}
