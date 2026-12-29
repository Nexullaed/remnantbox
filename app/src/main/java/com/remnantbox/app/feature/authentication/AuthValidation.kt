package com.remnantbox.app.feature.authentication

/**
 * The same rules the server applies, checked on the phone first so students get instant feedback and
 * we don't waste a rate-limited request on something that would be rejected. The server stays the authority.
 */
object AuthValidation {
    const val USERNAME_MIN = 3
    const val USERNAME_MAX = 30
    const val PASSWORD_MIN = 8
    const val PASSWORD_MAX = 128
    const val EMAIL_MAX = 254
    const val OTP_LENGTH = 6

    private val USERNAME = Regex("^[A-Za-z0-9_]{$USERNAME_MIN,$USERNAME_MAX}$")
    private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    private val OTP_CODE = Regex("^\\d{$OTP_LENGTH}$")

    fun isValidUsername(value: String): Boolean = USERNAME.matches(value)

    fun isValidEmail(value: String): Boolean = value.length <= EMAIL_MAX && EMAIL.matches(value)

    fun isValidNewPassword(value: String): Boolean = value.length in PASSWORD_MIN..PASSWORD_MAX

 fun isValidOtpCode(value: String): Boolean = OTP_CODE.matches(value)

    /** A login identifier is either a username or an email; the server decides which. */
    fun isValidIdentifier(value: String): Boolean = value.isNotEmpty() && value.length <= EMAIL_MAX

    /** For logging in we only check it is present: an old password may not meet today's rules. */
    fun isValidLoginPassword(value: String): Boolean = value.isNotEmpty() && value.length <= PASSWORD_MAX
}
