package com.remnantbox.app.core.session

/** The signed-in student, as shown in the app. */
data class UserProfile(
    val userId: String,
    val username: String,
    val email: String,
)

/** The pair of tokens the server issues. [toString] hides the values so they can never leak into a log. */
data class AuthTokens(
    val accessToken: String,
    val refreshToken: String,
) {
    override fun toString(): String = "AuthTokens(hidden)"
}

/** Who is using the app right now. A guest is simply [SignedOut] inside the main app. */
sealed interface SessionState {
    /** The encrypted session is still being read from the device. */
    data object Loading : SessionState

    /** [sessionExpired] is true when the server rejected our refresh token and we had to sign out. */
    data class SignedOut(val sessionExpired: Boolean = false) : SessionState

    data class SignedIn(val user: UserProfile) : SessionState
}
