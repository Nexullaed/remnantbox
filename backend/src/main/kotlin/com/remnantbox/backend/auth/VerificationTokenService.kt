package com.remnantbox.backend.auth

import com.remnantbox.backend.db.DatabaseFactory
import java.security.SecureRandom
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import java.util.UUID

object VerificationTokenService {
	private val secureRandom = SecureRandom()
	
	private fun hashToken(token: String): String {
	return MessageDigest.getInstance("SHA-256")
		.digest(token.toByteArray(StandardCharsets.UTF_8))
		.joinToString(""){"%02x".format(it) }
	}

	fun create(userId: UUID): String {
		val tokenBytes = ByteArray(32)

	secureRandom.nextBytes(tokenBytes)
	
		val rawToken = Base64.getUrlEncoder()
			.withoutPadding()
			.encodeToString(tokenBytes)

		val tokenHash = hashToken(rawToken)

DatabaseFactory.dataSource.connection.use { connection ->
	connection.autoCommit = false

	try {
		connection.prepareStatement( """ 
	UPDATE email_verification_tokens

		SET used_at = CURRENT_TIMESTAMP
		WHERE user_id = ? AND used_at IS NULL 
		""".trimIndent()
		).use { statement ->
	statement.setObject(1, userId)
	statement.executeUpdate()
	}

	connection.prepareStatement( 
	""" 
	INSERT INTO email_verification_tokens (user_id, token_hash, expires_at)
	VALUES (?, ?, CURRENT_TIMESTAMP + INTERVAL '30 minutes')
	""".trimIndent()
		).use { statement ->
	statement.setObject(1, userId)
	statement.setString(2, tokenHash)
	statement.executeUpdate()
	}

	connection.commit()
		} catch (exception: Exception) {
			connection.rollback()
			throw exception
		}
	}
	return rawToken
	}

	fun verify(rawToken: String):
		Boolean {
			if (rawToken.length !=43)
				return false
	

	val tokenHash = hashToken(rawToken)
	return DatabaseFactory.dataSource.connection.use conn@{ connection ->
		connection.autoCommit = false
		
	
	try {
	var userId: UUID? = null
	connection.prepareStatement( """ 
	SELECT user_id FROM email_verification_tokens
	WHERE token_hash = ?
	AND expires_at > CURRENT_TIMESTAMP
	AND used_at IS NULL FOR UPDATE
	""".trimIndent()
	).use { statement -> 
	statement.setString(1, tokenHash)

	statement.executeQuery().use { result ->
		if (result.next()) {
			userId = result.getObject("user_id", UUID::class.java)
		}
	}



	if (userId == null) {
	connection.rollback()
	return@conn false
	}

	connection.prepareStatement( """
	UPDATE users SET email_verified_at = CURRENT_TIMESTAMP
	WHERE id = ? AND email_verified_at IS NULL
	""".trimIndent() 
	).use { statement -> 
	statement.setObject(1, userId)
	if (statement.executeUpdate() != 1) {
	connection.rollback()
	return@conn false 
	}
}

connection.prepareStatement( """
UPDATE email_verification_tokens
SET used_at = CURRENT_TIMESTAMP
WHERE token_hash = ?
AND used_at IS NULL
""".trimIndent()
).use { statement -> 
statement.setString(1, tokenHash)
if (statement.executeUpdate() !=1) {
	connection.rollback()
	return@conn false
}
}

connection.commit()
	return@conn true
} catch (exception: Exception) { 
connection.rollback()
 throw exception
}
}
}
}
