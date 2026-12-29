package com.remnantbox.app.data.remote

import com.remnantbox.app.core.session.AuthTokens
import com.remnantbox.app.core.session.SessionManager
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** What a successful login gives back: the tokens and whatever profile details the server included. */
data class LoginResponse(val tokens: AuthTokens, val user: AuthJson.PartialUser)

/**
 * Talks to the Ktor server over JSON. Every function returns an [ApiResult]; nothing throws.
 *
 * Safety rules:
 *  - Release builds only accept an https:// address. Plain http is allowed in debug builds only, and Android's
 *    network security config further limits that to the hosts you list there.
 *  - No redirects are followed, timeouts are short and responses are size-capped.
 *  - Tokens are only sent in the Authorization header, never in a URL, and are never logged.
 *  - Token refresh is serialised by a lock. The server rotates the refresh token on every use and treats a
 *    replayed old one as theft (revoking every session), so two refreshes must never run at once.
 */
class AuthApiClient(
    baseUrl: String,
    allowCleartext: Boolean,
    private val sessions: SessionManager,
) {
    private val base: String? = normalizeBaseUrl(baseUrl, allowCleartext)
    private val refreshMutex = Mutex()

    val isConfigured: Boolean get() = base != null

    // ---- Public endpoints ----------------------------------------------------------------------

    suspend fun register(username: String, email: String, password: String): ApiResult<Unit> =
        interpretUnit(
            send(
                "POST",
                AuthContract.PATH_REGISTER,
                JSONObject()
                    .put(AuthContract.FIELD_USERNAME, username)
                    .put(AuthContract.FIELD_EMAIL, email)
                    .put(AuthContract.FIELD_PASSWORD, password),
                null,
            ),
        )

    suspend fun verifyEmail(email: String, code: String): ApiResult<Unit> =
    interpretUnit(
        send(
            "POST",
            AuthContract.PATH_VERIFY,
            JSONObject()
                .put(AuthContract.FIELD_EMAIL, email)
                .put(AuthContract.FIELD_CODE, code),
            null,
        ),
    )

    suspend fun resendVerification(email: String): ApiResult<Unit> =
        interpretUnit(
            send(
                "POST",
                AuthContract.PATH_RESEND_VERIFICATION,
                JSONObject().put(AuthContract.FIELD_EMAIL, email),
                null,
            ),
        )

    suspend fun login(identifier: String, password: String, deviceName: String): ApiResult<LoginResponse> {
        val raw = send(
            "POST",
            AuthContract.PATH_LOGIN,
            JSONObject()
                .put(AuthContract.FIELD_LOGIN_IDENTIFIER, identifier)
                .put(AuthContract.FIELD_PASSWORD, password)
                .put(AuthContract.FIELD_DEVICE_NAME, deviceName),
            null,
        )
        val result = interpret(raw) { body ->
            val tokens = AuthJson.parseTokens(body)
            if (tokens == null) null else LoginResponse(tokens, AuthJson.parseUser(body))
        }
        // On the login call a bare 401 simply means "wrong username/email or password".
        if (result is ApiResult.Failure && result.error == ApiError.Unauthorized) {
            return ApiResult.Failure(ApiError.InvalidCredentials)
        }
        return result
    }

    suspend fun forgotPassword(email: String): ApiResult<Unit> =
        interpretUnit(
            send(
                "POST",
                AuthContract.PATH_FORGOT_PASSWORD,
                JSONObject().put(AuthContract.FIELD_EMAIL, email),
                null,
            ),
        )

    suspend fun resetPassword(
    email: String,
    code: String,
    newPassword: String,
): ApiResult<Unit> =
    interpretUnit(
        send(
            "POST",
            AuthContract.PATH_RESET_PASSWORD,
            JSONObject()
                .put(AuthContract.FIELD_EMAIL, email)
                .put(AuthContract.FIELD_CODE, code)
                .put(AuthContract.FIELD_NEW_PASSWORD, newPassword),
            null,
        ),
    )

    /** Best effort: tells the server to revoke this refresh token. The caller has already signed out locally. */
    suspend fun logout(refreshToken: String, accessToken: String?): ApiResult<Unit> =
        interpretUnit(
            send(
                "POST",
                AuthContract.PATH_LOGOUT,
                JSONObject().put(AuthContract.FIELD_REFRESH_TOKEN, refreshToken),
                accessToken,
            ),
        )

    // ---- Protected endpoints -------------------------------------------------------------------

    suspend fun me(): ApiResult<AuthJson.PartialUser> =
        authorized { accessToken ->
            interpret(send("GET", AuthContract.PATH_ME, null, accessToken)) { body -> AuthJson.parseUser(body) }
        }

    /**
     * Exchanges the stored refresh token for a new pair. [staleAccessToken] is the access token the caller just
     * used: if another call has already replaced it while we waited for the lock, we reuse that result instead of
     * refreshing again.
     */
    suspend fun refreshTokens(staleAccessToken: String?): ApiResult<AuthTokens> =
        refreshMutex.withLock {
            val currentAccess = sessions.accessToken()
            val currentRefresh = sessions.refreshToken()
            if (currentRefresh == null) {
                return@withLock ApiResult.Failure(ApiError.Unauthorized)
            }
            if (currentAccess != null && currentAccess != staleAccessToken) {
                return@withLock ApiResult.Success(AuthTokens(currentAccess, currentRefresh))
            }

            val result = interpret(
                send(
                    "POST",
                    AuthContract.PATH_REFRESH,
                    JSONObject().put(AuthContract.FIELD_REFRESH_TOKEN, currentRefresh),
                    null,
                ),
            ) { body -> AuthJson.parseTokens(body) }

            when (result) {
                is ApiResult.Success -> sessions.updateTokens(result.value)
                is ApiResult.Failure -> {
                    // Offline or a server hiccup keeps the session; only a real rejection ends it.
                    if (result.error.invalidatesSession()) sessions.signOut(sessionExpired = true)
                }
            }
            result
        }

    /** Runs [call] with the access token; on a 401 refreshes once and retries. */
    private suspend fun <T> authorized(call: suspend (accessToken: String) -> ApiResult<T>): ApiResult<T> {
        val token = sessions.accessToken() ?: return ApiResult.Failure(ApiError.Unauthorized)
        val first = call(token)
        if (first !is ApiResult.Failure || first.error != ApiError.Unauthorized) return first

        return when (val refreshed = refreshTokens(staleAccessToken = token)) {
            is ApiResult.Success -> call(refreshed.value.accessToken)
            is ApiResult.Failure -> refreshed
        }
    }

    // ---- HTTP plumbing -------------------------------------------------------------------------

    private class RawResponse(val status: Int, val body: String)

    private suspend fun send(
        method: String,
        path: String,
        body: JSONObject?,
        bearerToken: String?,
    ): ApiResult<RawResponse> = withContext(Dispatchers.IO) {
        val root = base ?: return@withContext ApiResult.Failure(ApiError.NotConfigured)
        try {
            val connection = URL(root + path).openConnection() as HttpURLConnection
            try {
                connection.requestMethod = method
                connection.connectTimeout = CONNECT_TIMEOUT_MILLIS
                connection.readTimeout = READ_TIMEOUT_MILLIS
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("Accept", "application/json")
                connection.setRequestProperty("User-Agent", "RemnantBox-Android")
                if (bearerToken != null) {
                    connection.setRequestProperty("Authorization", "Bearer $bearerToken")
                }
                if (body != null) {
                    val bytes = body.toString().toByteArray(Charsets.UTF_8)
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.setFixedLengthStreamingMode(bytes.size)
                    connection.outputStream.use { it.write(bytes) }
                }

                val status = connection.responseCode
                val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                val text = if (stream == null) "" else stream.use { readCapped(it) }
                if (text == null) {
                    ApiResult.Failure(ApiError.Server(status))
                } else {
                    ApiResult.Success(RawResponse(status, text))
                }
            } finally {
                connection.disconnect()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            ApiResult.Failure(ApiError.Network)
        } catch (e: RuntimeException) {
            ApiResult.Failure(ApiError.Network)
        }
    }

    /** Reads at most [MAX_RESPONSE_CHARS] characters; returns null if the response is larger. */
    private fun readCapped(stream: InputStream): String? {
        val reader = stream.bufferedReader(Charsets.UTF_8)
        val buffer = CharArray(BUFFER_SIZE)
        val text = StringBuilder()
        while (true) {
            val count = reader.read(buffer)
            if (count < 0) break
            text.append(buffer, 0, count)
            if (text.length > MAX_RESPONSE_CHARS) return null
        }
        return text.toString()
    }

    private fun interpretUnit(result: ApiResult<RawResponse>): ApiResult<Unit> =
        interpret(result) { Unit }

    private fun <T> interpret(result: ApiResult<RawResponse>, parse: (String) -> T?): ApiResult<T> =
        when (result) {
            is ApiResult.Failure -> result
            is ApiResult.Success -> {
                val raw = result.value
                if (raw.status in 200..299) {
                    val parsed = parse(raw.body)
                    if (parsed == null) {
                        ApiResult.Failure(ApiError.Server(raw.status))
                    } else {
                        ApiResult.Success(parsed)
                    }
                } else {
                    ApiResult.Failure(ApiErrorMapper.map(raw.status, AuthJson.parseError(raw.body)))
                }
            }
        }

    companion object {
        private const val CONNECT_TIMEOUT_MILLIS = 10_000
        private const val READ_TIMEOUT_MILLIS = 15_000
        private const val BUFFER_SIZE = 4_096
        private const val MAX_RESPONSE_CHARS = 262_144

        /**
         * Returns the server address without a trailing slash, or null if it is empty, malformed, carries a login,
         * query or fragment, or is plain http when [allowCleartext] is false.
         */
        fun normalizeBaseUrl(raw: String, allowCleartext: Boolean): String? {
            val trimmed = raw.trim().trimEnd('/')
            if (trimmed.isEmpty()) return null
            val uri = try {
                URI(trimmed)
            } catch (e: URISyntaxException) {
                return null
            }
            val scheme = uri.scheme?.lowercase() ?: return null
            if (uri.host.isNullOrEmpty()) return null
            if (uri.userInfo != null || uri.query != null || uri.fragment != null) return null
            return when {
                scheme == "https" -> trimmed
                scheme == "http" && allowCleartext -> trimmed
                else -> null
            }
        }
    }
}
