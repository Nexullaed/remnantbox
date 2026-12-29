package com.remnantbox.backend.auth

import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import com.remnantbox.backend.db.DatabaseFactory
import java.sql.Timestamp
import java.time.Instant

object AccessTokenRevocationService {
	
	    private val cleanupExecutor =
        Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "access-token-cleanup").apply {
                isDaemon = true
            }
        }

    fun startCleanupScheduler() {
        cleanupExecutor.scheduleAtFixedRate(
            {
                try {
                    val deleted = cleanupExpired()

                    if (deleted > 0) {
                        println("Access-token cleanup: removed $deleted expired records.")
                    }
                } catch (exception: Exception) {
                    System.err.println(
                        "Access-token cleanup failed: ${exception.message}"
                    )
                }
            },
            15,
            15,
            TimeUnit.MINUTES
        )
    }
	
    fun revoke(jti: String, expiresAt: Instant) {
        DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                INSERT INTO revoked_access_tokens (jti, expires_at)
                VALUES (?, ?)
                ON CONFLICT (jti) DO NOTHING
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, jti)
                statement.setTimestamp(2, Timestamp.from(expiresAt))
                statement.executeUpdate()
            }
        }
    }

    fun isRevoked(jti: String): Boolean {
        DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                SELECT EXISTS (
                    SELECT 1
                    FROM revoked_access_tokens
                    WHERE jti = ?
                      AND expires_at > CURRENT_TIMESTAMP
                )
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                statement.setString(1, jti)

                statement.executeQuery().use { result ->
                    result.next()
                    return result.getBoolean(1)
                }
            }
        }
    }

    fun cleanupExpired(): Int {
        DatabaseFactory.dataSource.connection.use { connection ->
            val sql = """
                DELETE FROM revoked_access_tokens
                WHERE expires_at <= CURRENT_TIMESTAMP
            """.trimIndent()

            connection.prepareStatement(sql).use { statement ->
                return statement.executeUpdate()
            }
        }
    }
}
