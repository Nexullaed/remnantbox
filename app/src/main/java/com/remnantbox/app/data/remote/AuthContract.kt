package com.remnantbox.app.data.remote

/**
 * The JSON names the app sends to the server. If your Ktor data classes use different names, change them HERE
 * and nowhere else. See docs/auth-api-contract.md for the full request/response shapes the app expects.
 */
object AuthContract {
    const val PATH_REGISTER = "/auth/register"
    const val PATH_VERIFY = "/auth/verify"
    const val PATH_RESEND_VERIFICATION = "/auth/resend-verification"
    const val PATH_LOGIN = "/auth/login"
    const val PATH_REFRESH = "/auth/refresh"
    const val PATH_LOGOUT = "/auth/logout"
    const val PATH_FORGOT_PASSWORD = "/auth/forgot-password"
    const val PATH_RESET_PASSWORD = "/auth/reset-password"
    const val PATH_ME = "/me"

    const val FIELD_USERNAME = "userName"
    const val FIELD_EMAIL = "email"
    const val FIELD_PASSWORD = "password"
    const val FIELD_LOGIN_IDENTIFIER = "identifier"
    const val FIELD_DEVICE_NAME = "deviceName"
    const val FIELD_CODE = "code"
    const val FIELD_NEW_PASSWORD = "newPassword"
    const val FIELD_REFRESH_TOKEN = "refreshToken"
}
