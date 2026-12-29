package com.remnantbox.backend.auth

import com.remnantbox.backend.db.DatabaseFactory
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID

sealed interface RefreshRotationResult {
    data class Rotated(
    val userId: UUID,
    val sessionId: UUID,
    val newRefreshToken: String
) : RefreshRotationResult
    data object InvalidOrExpired : RefreshRotationResult
    data object TokenReuseDetected : RefreshRotationResult
    data object AccountInactive : RefreshRotationResult
}

object RefreshTokenService {

    private val secureRandom = SecureRandom()

    private fun hashToken(token: String): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(token.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    private fun generateTokenPair(): Pair<String, String> {
        val tokenBytes = ByteArray(32)
        secureRandom.nextBytes(tokenBytes)

        val rawToken = Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(tokenBytes)

        return rawToken to hashToken(rawToken)
    }

    fun create(userId: UUID, deviceName: String? = null): Pair<UUID, String> {
        val sessionId = UUID.randomUUID()
        val (rawToken, tokenHash) = generateTokenPair()

        DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                INSERT INTO refresh_tokens
                (user_id, session_id, token_hash, device_name, expires_at)
                VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP + INTERVAL '30 days')
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                statement.setObject(1, userId)
                statement.setObject(2, sessionId)
                statement.setString(3, tokenHash)
                statement.setString(4, deviceName)
                statement.executeUpdate()
            }
        }

        return sessionId to rawToken
    }

    fun rotate(rawToken: String, deviceName: String? = null): RefreshRotationResult {
        if (rawToken.length != 43) {
            return RefreshRotationResult.InvalidOrExpired
        }

        val incomingHash = hashToken(rawToken)
        val (newRawToken, newTokenHash) = generateTokenPair()

        return DatabaseFactory.dataSource.connection.use conn@{ connection ->
            val previousAutoCommit = connection.autoCommit
            connection.autoCommit = false

            try {
                // 1. Lock the token row and inspect status + user active state
                var tokenId: UUID? = null
                var userId: UUID? = null
                var sessionId: UUID? = null
                    var isRevoked = false
                var isExpired = false
                var isActive = false
                var existingDevice: String? = null

                connection.prepareStatement(
                    """
                    SELECT rt.id,
                           rt.user_id,
                           rt.session_id,
                           rt.device_name,
                           (rt.revoked_at IS NOT NULL) AS is_revoked,
                           (rt.expires_at <= CURRENT_TIMESTAMP) AS is_expired,
                           u.is_active
                    FROM refresh_tokens rt
                    JOIN users u ON u.id = rt.user_id
                    WHERE rt.token_hash = ?
                    FOR UPDATE OF rt
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setString(1, incomingHash)
                    stmt.executeQuery().use { rs ->
                        if (rs.next()) {
                            tokenId = rs.getObject("id", UUID::class.java)
                            userId = rs.getObject("user_id", UUID::class.java)
                            sessionId = rs.getObject("session_id", UUID::class.java)
                            existingDevice = rs.getString("device_name")
                            isRevoked = rs.getBoolean("is_revoked")
                            isExpired = rs.getBoolean("is_expired")
                            isActive = rs.getBoolean("is_active")
                        }
                    }
                }

                val targetUserId = userId ?: run {
                    connection.rollback()
                    return@conn RefreshRotationResult.InvalidOrExpired
                }

                val targetSessionId = sessionId ?: run {
                    connection.rollback()
                    return@conn RefreshRotationResult.InvalidOrExpired
                }

                // 2. Reuse detection: if an already-revoked token is replayed, revoke ALL sessions for this user
                if (isRevoked) {
                    connection.prepareStatement(
                        """
                        UPDATE refresh_tokens
                        SET revoked_at = CURRENT_TIMESTAMP
                        WHERE user_id = ? AND revoked_at IS NULL
                        """.trimIndent()
                    ).use { stmt ->
                        stmt.setObject(1, targetUserId)
                        stmt.executeUpdate()
                    }
                    connection.commit()
                    return@conn RefreshRotationResult.TokenReuseDetected
                }

                if (isExpired) {
                    connection.rollback()
                    return@conn RefreshRotationResult.InvalidOrExpired
                }

                if (!isActive) {
                    connection.rollback()
                    return@conn RefreshRotationResult.AccountInactive
                }

                // 3. Revoke the consumed refresh token
                connection.prepareStatement(
                    """
                    UPDATE refresh_tokens
                    SET revoked_at = CURRENT_TIMESTAMP
                    WHERE id = ?
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setObject(1, tokenId)
                    stmt.executeUpdate()
                }

                // 4. Issue the rotated replacement token
                val finalDevice = deviceName?.trim()?.take(100)?.ifBlank { null } ?: existingDevice
                connection.prepareStatement(
                    """
                    INSERT INTO refresh_tokens (user_id, session_id, token_hash, device_name, expires_at)
                    VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP + INTERVAL '30 days')
                    """.trimIndent()
                ).use { stmt ->
                    stmt.setObject(1, targetUserId)
                    stmt.setObject(2, targetSessionId)
                    stmt.setString(3, newTokenHash)
                    stmt.setString(4, finalDevice)
                    stmt.executeUpdate()
                }

                connection.commit()
                RefreshRotationResult.Rotated(targetUserId, targetSessionId, newRawToken)
            } catch (ex: Exception) {
                connection.rollback()
                throw ex
            } finally {
                connection.autoCommit = previousAutoCommit
            }
        }
    }

    fun revoke(rawToken: String): Boolean {
        if (rawToken.length != 43) {
            return false
        }

        val tokenHash = hashToken(rawToken)

        return DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                UPDATE refresh_tokens
                SET revoked_at = CURRENT_TIMESTAMP
                WHERE token_hash = ?
                  AND revoked_at IS NULL
                  AND expires_at > CURRENT_TIMESTAMP
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, tokenHash)
                statement.executeUpdate() == 1
            }
        }
    }

    fun revokeAllForUser(userId: UUID): Int {
        return DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                UPDATE refresh_tokens
                SET revoked_at = CURRENT_TIMESTAMP
                WHERE user_id = ?
                  AND revoked_at IS NULL
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                statement.setObject(1, userId)
                statement.executeUpdate()
            }
        }
    }
}
