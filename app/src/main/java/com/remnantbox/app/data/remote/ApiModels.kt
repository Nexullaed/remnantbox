package com.remnantbox.app.data.remote

/** The result of a call to the server: a value, or a clear reason it failed. Never an exception. */
sealed interface ApiResult<out T> {
    data class Success<T>(val value: T) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/** Everything that can go wrong, in terms the UI can explain to a student. */
sealed interface ApiError {
    /** No usable server address in this build. */
    data object NotConfigured : ApiError

    /** Offline, timed out, or the secure connection failed. */
    data object Network : ApiError

    data object InvalidCredentials : ApiError
    data object EmailNotVerified : ApiError
    data object AccountInactive : ApiError
   data object InvalidOrExpiredCode : ApiError
    data object TooManyAttempts : ApiError

    /** An access or refresh token was rejected. */
    data object Unauthorized : ApiError

    data class Validation(val message: String?) : ApiError
    data class Conflict(val message: String?) : ApiError
    data class Server(val status: Int) : ApiError
}

/** True when the server is telling us our stored session can no longer be used. */
fun ApiError.invalidatesSession(): Boolean =
    this == ApiError.Unauthorized ||
        this == ApiError.AccountInactive
