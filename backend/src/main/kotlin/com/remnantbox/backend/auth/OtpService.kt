package com.remnantbox.backend.auth

import com.remnantbox.backend.db.DatabaseFactory
import java.security.MessageDigest
import java.sql.Connection
import java.util.UUID

data class OtpIssueResult(
    val userId: UUID,
    val email: String,
    val code: String
)

object OtpService {

    private fun tableName(purpose: OtpPurpose): String {
        return when (purpose) {
            OtpPurpose.EMAIL_VERIFICATION -> "email_verification_otps"
            OtpPurpose.PASSWORD_RESET -> "password_reset_otps"
        }
    }

    fun issue(
        rawEmail: String,
        purpose: OtpPurpose
    ): OtpIssueResult? {

        val cleanEmail = rawEmail.trim().lowercase()

        if (cleanEmail.isBlank() || cleanEmail.length > 255) {
            return null
        }

        val table = tableName(purpose)

        return DatabaseFactory.dataSource.connection.use { connection ->

            val previousAutoCommit = connection.autoCommit
            connection.autoCommit = false

            try {
                // 1. Find and lock the eligible account.
                val user = connection.prepareStatement(
                    """
                    SELECT id, email
                    FROM users
                    WHERE LOWER(email) = ?
                      AND is_active = TRUE
                      ${if (purpose == OtpPurpose.EMAIL_VERIFICATION) "AND email_verified_at IS NULL" else ""}
                    FOR UPDATE
                    """.trimIndent()
                ).use { statement ->

                    statement.setString(1, cleanEmail)

                    statement.executeQuery().use { rs ->
                        if (rs.next()) {
                            Pair(
                                rs.getObject("id", UUID::class.java),
                                rs.getString("email")
                            )
                        } else {
                            null
                        }
                    }
                }

                if (user == null) {
                    connection.rollback()
                    return@use null
                }

                val userId = user.first
                val email = user.second

                // 2. Enforce a 60-second resend cooldown.
                val recentlyIssued = connection.prepareStatement(
                    """
                    SELECT 1
                    FROM $table
                    WHERE user_id = ?
                      AND created_at > CURRENT_TIMESTAMP - INTERVAL '60 seconds'
                    LIMIT 1
                    """.trimIndent()
                ).use { statement ->

                    statement.setObject(1, userId)

                    statement.executeQuery().use { rs ->
                        rs.next()
                    }
                }

                if (recentlyIssued) {
                    connection.rollback()
                    return@use null
                }

                // 3. Invalidate previous unused OTPs.
                connection.prepareStatement(
                    """
                    UPDATE $table
                    SET used_at = CURRENT_TIMESTAMP
                    WHERE user_id = ?
                      AND used_at IS NULL
                    """.trimIndent()
                ).use { statement ->

                    statement.setObject(1, userId)
                    statement.executeUpdate()
                }

                // 4. Generate a new six-digit OTP.
                val code = OtpSecurity.generateCode()

                val codeHash = OtpSecurity.hashCode(
                    userId,
                    purpose,
                    code
                )

                // 5. Store the HMAC hash with a 10-minute expiry.
                connection.prepareStatement(
                    """
                    INSERT INTO $table (
                        user_id,
                        code_hash,
                        expires_at
                    )
                    VALUES (
                        ?,
                        ?,
                        CURRENT_TIMESTAMP + INTERVAL '10 minutes'
                    )
                    """.trimIndent()
                ).use { statement ->

                    statement.setObject(1, userId)
                    statement.setString(2, codeHash)
                    statement.executeUpdate()
                }

                connection.commit()

                OtpIssueResult(
                    userId = userId,
                    email = email,
                    code = code
                )

            } catch (exception: Exception) {
                connection.rollback()
                throw exception

            } finally {
                connection.autoCommit = previousAutoCommit
            }
        }
    }

    /**
     * Must be called inside an existing database transaction.
     *
     * Returns true when the OTP is valid and successfully consumed.
     * Returns false when it is invalid, expired, used, or exhausted.
     */
       fun consume(
        connection: Connection,
        userId: UUID,
        purpose: OtpPurpose,
        rawCode: String
    ): Boolean {

        val table = tableName(purpose)

        // 1. Lock the user first.
        // Issuing and consuming OTPs now use the same locking order.
        val userExists = connection.prepareStatement(
            """
            SELECT id
            FROM users
            WHERE id = ?
              AND is_active = TRUE
            FOR UPDATE
            """.trimIndent()
        ).use { statement ->

            statement.setObject(1, userId)

            statement.executeQuery().use { rs ->
                rs.next()
            }
        }

        if (!userExists) return false

        // 2. Lock the latest valid OTP.
        val otp = connection.prepareStatement(
            """
            SELECT id, code_hash
            FROM $table
            WHERE user_id = ?
              AND used_at IS NULL
              AND expires_at > CURRENT_TIMESTAMP
              AND attempts < 5
            ORDER BY created_at DESC
            LIMIT 1
            FOR UPDATE
            """.trimIndent()
        ).use { statement ->

            statement.setObject(1, userId)

            statement.executeQuery().use { rs ->
                if (rs.next()) {
                    Pair(
                        rs.getObject("id", UUID::class.java),
                        rs.getString("code_hash").trim()
                    )
                } else {
                    null
                }
            }
        } ?: return false

        val otpId = otp.first
        val storedHash = otp.second

        // 3. Check the submitted code.
        val matches = if (OtpSecurity.isValidCodeFormat(rawCode)) {

            val submittedHash = OtpSecurity.hashCode(
                userId,
                purpose,
                rawCode
            )

            MessageDigest.isEqual(
                storedHash.toByteArray(Charsets.UTF_8),
                submittedHash.toByteArray(Charsets.UTF_8)
            )

        } else {
            false
        }

        // 4. Incorrect code: increment attempts on this OTP only.
        if (!matches) {

            connection.prepareStatement(
                """
                UPDATE $table
                SET attempts = attempts + 1,
                    used_at = CASE
                        WHEN attempts + 1 >= 5
                        THEN CURRENT_TIMESTAMP
                        ELSE used_at
                    END
                WHERE id = ?
                  AND used_at IS NULL
                """.trimIndent()
            ).use { statement ->

                statement.setObject(1, otpId)
                statement.executeUpdate()
            }

            return false
        }

        // 5. Correct code: consume this OTP permanently.
        connection.prepareStatement(
            """
            UPDATE $table
            SET used_at = CURRENT_TIMESTAMP
            WHERE id = ?
              AND used_at IS NULL
            """.trimIndent()
        ).use { statement ->

            statement.setObject(1, otpId)

            if (statement.executeUpdate() != 1) {
                return false
            }
        }

        return true
    }
    /**
     * Retrieves the email address of an active, unverified user.
     */
    fun findEmailForUser(
        userId: UUID,
        purpose: OtpPurpose
    ): String? {

        if (purpose != OtpPurpose.EMAIL_VERIFICATION) {
            return null
        }

        return DatabaseFactory.dataSource.connection.use { connection ->

            connection.prepareStatement(
                """
                SELECT email
                FROM users
                WHERE id = ?
                  AND is_active = TRUE
                  AND email_verified_at IS NULL
                """.trimIndent()
            ).use { statement ->

                statement.setObject(1, userId)

                statement.executeQuery().use { rs ->
                    if (rs.next()) rs.getString("email") else null
                }
            }
        }
    }

    /**
     * Consumes a valid verification OTP and verifies the user's email
     * within one database transaction.
     */
    fun verifyEmail(
        rawEmail: String,
        rawCode: String
    ): Boolean {

        if (!OtpSecurity.isValidCodeFormat(rawCode)) {
            return false
        }

        return DatabaseFactory.dataSource.connection.use { connection ->

            val previousAutoCommit = connection.autoCommit
            connection.autoCommit = false

            try {

                // 1. Find the active, unverified account.
                val userId = connection.prepareStatement(
                    """
                    SELECT id
                    FROM users
                    WHERE LOWER(email) = ?
                      AND is_active = TRUE
                      AND email_verified_at IS NULL
                    """.trimIndent()
                ).use { statement ->

                    statement.setString(1, rawEmail)

                    statement.executeQuery().use { rs ->
                        if (rs.next()) {
                            rs.getObject("id", UUID::class.java)
                        } else {
                            null
                        }
                    }
                }

                if (userId == null) {
                    connection.rollback()
                    return@use false
                }

                // 2. Validate and consume the OTP.
                val consumed = consume(
                    connection,
                    userId,
                    OtpPurpose.EMAIL_VERIFICATION,
                    rawCode
                )

                if (!consumed) {
                    // Preserve the incorrect-attempt counter.
                    connection.commit()
                    return@use false
                }

                // 3. Mark the email as verified.
                connection.prepareStatement(
                    """
                    UPDATE users
                    SET email_verified_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                      AND email_verified_at IS NULL
                    """.trimIndent()
                ).use { statement ->

                    statement.setObject(1, userId)

                    if (statement.executeUpdate() != 1) {
                        connection.rollback()
                        return@use false
                    }
                }

                connection.commit()
                true

            } catch (exception: Exception) {
                connection.rollback()
                throw exception

            } finally {
                connection.autoCommit = previousAutoCommit
            }
        }
    }
}
