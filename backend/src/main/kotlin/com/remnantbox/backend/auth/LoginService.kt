package com.remnantbox.backend.auth

import com.remnantbox.backend.db.DatabaseFactory
import com.remnantbox.backend.security.PasswordHasher
import java.util.UUID

sealed class LoginResult {
    data class Success(val userId: UUID) : LoginResult()
    data object InvalidCredentials : LoginResult()
    data object EmailNotVerified : LoginResult()
    data object AccountInactive : LoginResult()
}

object LoginService {
    // Pre-computed dummy Argon2id hash to equalize response timing when user is not found
    private val DUMMY_HASH = PasswordHasher.hash("DummyPasswordForTimingProtection!2026")

    fun login(identifier: String, password: String): LoginResult {
        val normalizedIdentifier = identifier.trim().lowercase()
        if (normalizedIdentifier.isBlank() || password.isBlank() || password.length > 128) {
            return LoginResult.InvalidCredentials
        }

        val user = DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                SELECT id, password_hash, email_verified_at, is_active
                FROM users
                WHERE LOWER(user_name) = ?
                   OR LOWER(email) = ?
                LIMIT 1
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, normalizedIdentifier)
                statement.setString(2, normalizedIdentifier)

                statement.executeQuery().use { result ->
                    if (!result.next()) {
                        null
                    } else {
                        UserLoginData(
                            id = result.getObject("id", UUID::class.java),
                            passwordHash = result.getString("password_hash"),
                            emailVerified = result.getTimestamp("email_verified_at") != null,
                            isActive = result.getBoolean("is_active")
                        )
                    }
                }
            }
        }

        if (user == null) {
            PasswordHasher.verify(password, DUMMY_HASH)
            return LoginResult.InvalidCredentials
        }

        if (!PasswordHasher.verify(password, user.passwordHash)) {
            return LoginResult.InvalidCredentials
        }

        if (!user.isActive) {
            return LoginResult.AccountInactive
        }

        if (!user.emailVerified) {
            return LoginResult.EmailNotVerified
        }

        return LoginResult.Success(user.id)
    }

    private data class UserLoginData(
        val id: UUID,
        val passwordHash: String,
        val emailVerified: Boolean,
        val isActive: Boolean
    )
}

