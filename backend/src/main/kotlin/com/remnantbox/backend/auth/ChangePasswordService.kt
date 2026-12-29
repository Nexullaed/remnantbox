package com.remnantbox.backend.auth

import com.remnantbox.backend.db.DatabaseFactory
import com.remnantbox.backend.security.PasswordHasher
import java.util.UUID

sealed interface ChangePasswordResult {
    data object Success : ChangePasswordResult
    data object InvalidCurrentPassword : ChangePasswordResult
    data object InvalidNewPassword : ChangePasswordResult
    data object SamePassword : ChangePasswordResult
    data object AccountUnavailable : ChangePasswordResult
}

object ChangePasswordService {

    fun changePassword(
        userId: UUID,
        currentPassword: String,
        newPassword: String
    ): ChangePasswordResult {

        if (currentPassword.isBlank() || currentPassword.length > 128) {
            return ChangePasswordResult.InvalidCurrentPassword
        }

        if (newPassword.length < 8 || newPassword.length > 128) {
            return ChangePasswordResult.InvalidNewPassword
        }

        if (currentPassword == newPassword) {
            return ChangePasswordResult.SamePassword
        }

        return DatabaseFactory.dataSource.connection.use { connection ->
            val previousAutoCommit = connection.autoCommit
            connection.autoCommit = false

            try {
                var currentPasswordHash: String? = null

                connection.prepareStatement(
                    """
                    SELECT password_hash
                    FROM users
                    WHERE id = ?
                      AND is_active = TRUE
                    FOR UPDATE
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setObject(1, userId)

                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            currentPasswordHash = rs.getString("password_hash")
                        }
                    }
                }

                val storedHash = currentPasswordHash ?: run {
                    connection.rollback()
                    return@use ChangePasswordResult.AccountUnavailable
                }

                if (!PasswordHasher.verify(currentPassword, storedHash)) {
                    connection.rollback()
                    return@use ChangePasswordResult.InvalidCurrentPassword
                }

                if (PasswordHasher.verify(newPassword, storedHash)) {
                    connection.rollback()
                    return@use ChangePasswordResult.SamePassword
                }

                val newPasswordHash = PasswordHasher.hash(newPassword)

                connection.prepareStatement(
                    """
                    UPDATE users
                    SET password_hash = ?,
                        updated_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                      AND is_active = TRUE
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setString(1, newPasswordHash)
                    stmt.setObject(2, userId)

                    if (stmt.executeUpdate() != 1) {
                        connection.rollback()
                        return@use ChangePasswordResult.AccountUnavailable
                    }
                }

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
                ChangePasswordResult.Success

            } catch (ex: Exception) {
                connection.rollback()
                throw ex
            } finally {
                connection.autoCommit = previousAutoCommit
            }
        }
    }
}
