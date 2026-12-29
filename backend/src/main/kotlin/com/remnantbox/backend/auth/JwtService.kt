package com.remnantbox.backend.auth

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import java.util.Date
import java.util.UUID

object JwtService {

    private val secret = System.getenv("JWT_SECRET")
        ?: error("JWT_SECRET environment variable is missing")

    private const val ISSUER = "remnantbox-api"
    private const val AUDIENCE = "remnantbox-android"
    private const val EXPIRATION = 15 * 60 * 1000L

    private val algorithm = Algorithm.HMAC256(secret)

    fun createAccessToken(userId: UUID, sessionId: UUID): String {
        val now = System.currentTimeMillis()
        val tokenId = UUID.randomUUID().toString()

        return JWT.create()
            .withIssuer(ISSUER)
            .withAudience(AUDIENCE)
            .withSubject(userId.toString())
	    .withClaim("sid", sessionId.toString())
            .withJWTId(tokenId)
            .withIssuedAt(Date(now))
            .withExpiresAt(Date(now + EXPIRATION))
            .sign(algorithm)
    }

    fun verifier() =
        JWT.require(algorithm)
            .withIssuer(ISSUER)
            .withAudience(AUDIENCE)
            .build()
}
