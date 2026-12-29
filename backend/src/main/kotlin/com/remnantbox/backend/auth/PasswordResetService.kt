package com.remnantbox.backend.auth

import com.remnantbox.backend.db.DatabaseFactory
import com.remnantbox.backend.security.PasswordHasher
import java.util.Locale
import java.util.UUID

sealed interface ForgotPasswordResult {
    data class CodeGenerated(
        val userId: UUID,
        val email: String,
        val code: String
    ) : ForgotPasswordResult

    data object NoActionNeeded : ForgotPasswordResult
}

sealed interface ResetPasswordResult {
    data object Success : ResetPasswordResult
    data object InvalidPassword : ResetPasswordResult
    data object InvalidOrExpiredCode : ResetPasswordResult
}

object PasswordResetService {

    /**
     * Issues a six-digit password-reset OTP.
     */
    fun requestReset(rawEmail: String): ForgotPasswordResult {

        val cleanEmail = rawEmail.trim().lowercase(Locale.ROOT)

        if (cleanEmail.isBlank() || cleanEmail.length > 255) {
            return ForgotPasswordResult.NoActionNeeded
        }

        val result = OtpService.issue(
            cleanEmail,
            OtpPurpose.PASSWORD_RESET
        ) ?: return ForgotPasswordResult.NoActionNeeded

        return ForgotPasswordResult.CodeGenerated(
            userId = result.userId,
            email = result.email,
            code = result.code
        )
    }

    /**
     * Resets a password using a six-digit OTP.
     */
    fun resetPassword(
        rawEmail: String,
        rawCode: String,
        newPassword: String
    ): ResetPasswordResult {

        val cleanEmail = rawEmail.trim().lowercase(Locale.ROOT)
        val cleanCode = rawCode.trim()

        if (newPassword.length < 8 || newPassword.length > 128) {
            return ResetPasswordResult.InvalidPassword
        }

        if (
            cleanEmail.isBlank() ||
            cleanEmail.length > 255 ||
            !OtpSecurity.isValidCodeFormat(cleanCode)
        ) {
            return ResetPasswordResult.InvalidOrExpiredCode
        }

        // Hash the new password before opening the database transaction.
        val newPasswordHash = PasswordHasher.hash(newPassword)

        return DatabaseFactory.dataSource.connection.use { connection ->

            val previousAutoCommit = connection.autoCommit
            connection.autoCommit = false

            try {

                // 1. Find the active account associated with the email.
                val userId = connection.prepareStatement(
                    """
                    SELECT id
                    FROM users
                    WHERE LOWER(email) = ?
                      AND is_active = TRUE
                    """.trimIndent()
                ).use { stmt ->

                    stmt.setString(1, cleanEmail)

                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            rs.getObject("id", UUID::class.java)
                        } else {
                            null
                        }
                    }
                }

                if (userId == null) {
                    connection.commit()
                    return@use ResetPasswordResult.InvalidOrExpiredCode
                }

                // 2. Validate and consume the OTP.
                // This also increments incorrect-attempt counters.
                val consumed = OtpService.consume(
                    connection = connection,
                    userId = userId,
                    purpose = OtpPurpose.PASSWORD_RESET,
                    rawCode = cleanCode
                )

                if (!consumed) {
                    // Commit so incorrect OTP attempts are not lost.
                    connection.commit()
                    return@use ResetPasswordResult.InvalidOrExpiredCode
                }

                // 3. Update the password and verify the email.
                val updatedRows = connection.prepareStatement(
                    """
                    UPDATE users
                    SET password_hash = ?,
                        email_verified_at = COALESCE(
                            email_verified_at,
                            CURRENT_TIMESTAMP
                        ),
                        updated_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                      AND is_active = TRUE
                    """.trimIndent()
                ).use { stmt ->

                    stmt.setString(1, newPasswordHash)
                    stmt.setObject(2, userId)
                    stmt.executeUpdate()
                }

                if (updatedRows != 1) {
                    connection.rollback()
                    return@use ResetPasswordResult.InvalidOrExpiredCode
                }

                // 4. Revoke ALL active refresh sessions.
                connection.prepareStatement(
                    """
                    UPDATE refresh_tokens
                    SET revoked_at = CURRENT_TIMESTAMP
                    WHERE user_id = ?
                      AND revoked_at IS NULL
                    """.trimIndent()
                ).use { stmt ->

                    stmt.setObject(1, userId)
                    stmt.executeUpdate()
                }

                connection.commit()

                ResetPasswordResult.Success

            } catch (ex: Exception) {

                connection.rollback()
                throw ex

            } finally {

                connection.autoCommit = previousAutoCommit
            }
        }
    }
}
