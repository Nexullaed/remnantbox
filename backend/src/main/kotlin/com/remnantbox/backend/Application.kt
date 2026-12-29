package com.remnantbox.backend

import com.remnantbox.backend.auth.OtpSecurity
import io.ktor.server.plugins.PayloadTooLargeException
import com.remnantbox.backend.auth.AccessTokenRevocationService
import com.remnantbox.backend.auth.ChangePasswordRequest
import com.remnantbox.backend.auth.ChangePasswordResult
import com.remnantbox.backend.auth.ChangePasswordService
import com.auth0.jwt.JWT
import com.remnantbox.backend.auth.ForgotPasswordResult
import com.remnantbox.backend.auth.PasswordResetService
import com.remnantbox.backend.auth.ResetPasswordResult
import com.remnantbox.backend.auth.AuthRateLimiter
import com.remnantbox.backend.auth.JwtService
import com.remnantbox.backend.auth.LoginResult
import com.remnantbox.backend.auth.LoginService
import com.remnantbox.backend.auth.RefreshRotationResult
import com.remnantbox.backend.auth.RefreshTokenService
import com.remnantbox.backend.auth.RegisterRequest
import com.remnantbox.backend.auth.RegistrationResult
import com.remnantbox.backend.auth.RegistrationService
import com.remnantbox.backend.auth.ResendVerificationResult
import com.remnantbox.backend.auth.VerificationTokenService
import com.remnantbox.backend.db.DatabaseFactory
import com.remnantbox.backend.services.EmailService
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.auth.*
import io.ktor.server.auth.jwt.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.calllogging.*
import io.ktor.server.plugins.bodylimit.RequestBodyLimit
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import org.slf4j.event.Level
import java.util.UUID

@Serializable
data class RegisterResponse(
    val message: String,
    val userId: String? = null,
    val emailSent: Boolean = true
)

@Serializable
data class VerifyEmailRequest(
    val email: String,
    val code: String
)

@Serializable
data class ResendVerificationRequest(
    val email: String
)

@Serializable
data class ForgotPasswordRequest(
    val email: String
)

@Serializable
data class ResetPasswordRequest(
    val email: String,
    val code: String,
    val newPassword: String
)

@Serializable
data class LoginRequest(
    val identifier: String,
    val password: String,
    val deviceName: String? = null
)

@Serializable
data class LoginResponse(
    val message: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresInSeconds: Long = 900
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
    val deviceName: String? = null
)

@Serializable
data class LogoutRequest(
    val refreshToken: String
)

@Serializable
data class CurrentUserResponse(
    val id: String,
    val userName: String,
    val email: String,
    val emailVerified: Boolean
)

@Serializable
data class SessionResponse(
    val id: String,
    val deviceName: String?,
    val createdAt: String,
    val expiresAt: String
)

@Serializable
data class ApiMessageResponse(
    val message: String
)

@Serializable
data class ErrorResponse(
    val error: String,
    val message: String
)

fun main() {
    DatabaseFactory.init()
    AccessTokenRevocationService.startCleanupScheduler()

    embeddedServer(
        Netty,
        host = "127.0.0.1",
        port = 8080
    ) {
        configurePlugins()
        configureRouting()
    }.start(wait = true)
}

fun Application.configurePlugins() {
    install(ContentNegotiation) {
        json()
    }

    install(Authentication) {
        jwt("auth-jwt") {
            realm = "remnantbox-api"
            verifier(JwtService.verifier())
            validate { credential ->
                val subject = credential.payload.subject
                val sessionClaim = credential.payload.getClaim("sid").asString()
                val jti = credential.payload.id

                val userId = try {
                    subject?.let { UUID.fromString(it) }
                } catch (_: IllegalArgumentException) {
                    null
                }

                val sessionId = try {
                    sessionClaim?.let { UUID.fromString(it) }
                } catch (_: IllegalArgumentException) {
                    null
                }

                if (userId == null || sessionId == null || jti.isNullOrBlank()) {
                    null
                } else {
                    val valid = withContext(Dispatchers.IO) {
                        val revoked = AccessTokenRevocationService.isRevoked(jti)

                        if (revoked) {
                            false
                        } else {
                            DatabaseFactory.dataSource.connection.use { connection ->
                                connection.prepareStatement(
                                    """
                                    SELECT EXISTS (
                                        SELECT 1
                                        FROM refresh_tokens rt
                                        JOIN users u ON u.id = rt.user_id
                                        WHERE rt.user_id = ?
                                          AND rt.session_id = ?
                                          AND rt.revoked_at IS NULL
                                          AND rt.expires_at > CURRENT_TIMESTAMP
                                          AND u.is_active = TRUE
                                    )
                                    """.trimIndent()
                                ).use { stmt ->
                                    stmt.setObject(1, userId)
                                    stmt.setObject(2, sessionId)

                                    stmt.executeQuery().use { rs ->
                                        rs.next() && rs.getBoolean(1)
                                    }
                                }
                            }
                        }
                    }

                    if (valid) JWTPrincipal(credential.payload) else null
                }
            }
            challenge { _, _ ->
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ErrorResponse(
                        error = "UNAUTHORIZED",
                        message = "Access token is missing, invalid, or expired."
                    )
                )
            }
        }
    }

    install(CallLogging) {
        level = Level.INFO
        format { call ->
            val status = call.response.status()
            val method = call.request.httpMethod.value
            val path = call.request.path()
            "$method $path -> $status"
        }
    }

    install(StatusPages) {
	exception<PayloadTooLargeException> { call, _ ->
    call.respond(
        HttpStatusCode.PayloadTooLarge,
        ErrorResponse(
            error = "PAYLOAD_TOO_LARGE",
            message = "Request body exceeds the allowed size."
        )
    )
}

        exception<CancellationException> { _, cause ->
            throw cause
        }

        exception<BadRequestException> { call, cause ->
            call.application.environment.log.warn("Bad request: ${cause.message}")
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(
                    error = "BAD_REQUEST",
                    message = "Invalid request payload or parameters."
                )
            )
        }

        exception<Throwable> { call, cause ->
            if (cause is CancellationException) throw cause

            call.application.environment.log.error("Unhandled server error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(
                    error = "INTERNAL_SERVER_ERROR",
                    message = "An unexpected error occurred. Please try again later."
                )
            )
        }
    }
}

fun Application.configureRouting() {
    routing {
	        install(RequestBodyLimit) {
            bodyLimit { call ->
                if (call.request.path().startsWith("/auth/")) {
                    16 * 1024L
                } else {
                    Long.MAX_VALUE
                }
            }
        }
        get("/") {
            call.respondText("Welcome to Remnant Box Backend!")
        }

        get("/health") {
            call.respondText("Remnant Box API is running!")
        }

        get("/health/database") {
            val isHealthy = withContext(Dispatchers.IO) {
                DatabaseFactory.dataSource.connection.use { connection ->
                    connection.createStatement().use { statement ->
                        statement.executeQuery("SELECT 1").use { query ->
                            query.next() && query.getInt(1) == 1
                        }
                    }
                }
            }

            if (isHealthy) {
                call.respondText("Remnant Box database connection is working!")
            } else {
                call.respond(HttpStatusCode.ServiceUnavailable, "Database test failed.")
            }
        }

        post("/auth/register") {

            val request: RegisterRequest = call.receive()

            val registrationResult = withContext(Dispatchers.IO) {
                RegistrationService.register(request)
            }

            when (registrationResult) {
                is RegistrationResult.Success -> {
                    val cleanEmail = request.email.trim().lowercase()


                    val verificationCode = withContext(Dispatchers.IO) {
                        VerificationTokenService.create(registrationResult.userId)
                    }

                    val emailSent = if (verificationCode != null) {
                        withContext(Dispatchers.IO) {
                            try {
                                EmailService().sendEmail(
                                    recipient = cleanEmail,
                                    subject = "Verify your Remnant Box account",
                                    htmlContent = buildVerificationEmailHtml(verificationCode)
                                )
                                true
                            } catch (ce: CancellationException) {
                                throw ce
                            } catch (ex: Exception) {
                                call.application.environment.log.error(
                                    "Account created for userId=${registrationResult.userId}, but verification email failed to send.",
                                    ex
                                )
                                false
                            }
                        }
                    } else {
                        call.application.environment.log.error(
                            "Account created for userId=${registrationResult.userId}, but verification code generation failed."
                        )
                        false
                    }

                    val responseMessage = if (emailSent) {
                        "Account created. Please check your email for verification."
                    } else {
                        "Account created, but we couldn't send the verification email right now. Please request a new verification email shortly."
                    }

                    call.respond(
                        HttpStatusCode.Created,
                        RegisterResponse(
                            message = responseMessage,
                            userId = registrationResult.userId.toString(),
                            emailSent = emailSent
                        )
                    )
                }

                RegistrationResult.InvalidUsername -> {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            error = "INVALID_USERNAME",
                            message = "Username must contain 3-30 letters, numbers, or underscores."
                        )
                    )
                }

                RegistrationResult.InvalidEmail -> {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            error = "INVALID_EMAIL",
                            message = "Please provide a valid email address."
                        )
                    )
                }

                RegistrationResult.InvalidPassword -> {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            error = "INVALID_PASSWORD",
                            message = "Password must contain 8-128 characters."
                        )
                    )
                }

                RegistrationResult.AccountAlreadyExists -> {
                    call.respond(
                        HttpStatusCode.Conflict,
                        ErrorResponse(
                            error = "ACCOUNT_ALREADY_EXISTS",
                            message = "Username or email is already registered."
                        )
                    )
                }
            }
        }

                post("/auth/verify") {
            val request: VerifyEmailRequest = call.receive()

            val cleanEmail = request.email.trim().lowercase()
            val code = request.code.trim()

            if (cleanEmail.isBlank() || cleanEmail.length > 255) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "INVALID_EMAIL",
                        message = "Please provide a valid email address."
                    )
                )
                return@post
            }

            if (!OtpSecurity.isValidCodeFormat(code)) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "INVALID_CODE",
                        message = "Verification code must contain exactly six digits."
                    )
                )
                return@post
            }

            val verified = withContext(Dispatchers.IO) {
                VerificationTokenService.verify(cleanEmail, code)
            }

            if (verified) {
                call.respond(
                    HttpStatusCode.OK,
                    ApiMessageResponse(
                        "Your Remnant Box email has been successfully verified!"
                    )
                )
            } else {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        error = "INVALID_OR_EXPIRED_CODE",
                        message = "Invalid, expired, or already-used verification code."
                    )
                )
            }
        }

                post("/auth/resend-verification") {
            val clientIp = call.request.local.remoteAddress
            val rateKey = "resend:$clientIp"

            if (AuthRateLimiter.isBlocked(
                    rateKey,
                    maxAttempts = 5,
                    windowMs = 15 * 60 * 1000L
                )
            ) {
                call.respond(
                    HttpStatusCode.TooManyRequests,
                    ErrorResponse(
                        "TOO_MANY_REQUESTS",
                        "Too many requests. Please wait before trying again."
                    )
                )
                return@post
            }

            AuthRateLimiter.recordAttempt(
                rateKey,
                windowMs = 15 * 60 * 1000L
            )

            val request: ResendVerificationRequest = call.receive()
            val cleanEmail = request.email.trim().lowercase()

            if (cleanEmail.isBlank() || cleanEmail.length > 255) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        "INVALID_EMAIL",
                        "Please provide a valid email address."
                    )
                )
                return@post
            }

            val result = withContext(Dispatchers.IO) {
                VerificationTokenService.resendForEmail(cleanEmail)
            }

            if (result is ResendVerificationResult.CodeGenerated) {
                withContext(Dispatchers.IO) {
                    try {
                        EmailService().sendEmail(
                            recipient = result.email,
                            subject = "Verify your Remnant Box account",
                            htmlContent = buildVerificationEmailHtml(result.code)
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (ex: Exception) {
                        call.application.environment.log.error(
                            "Failed to resend verification email for userId=${result.userId}",
                            ex
                        )
                    }
                }
            }

            call.respond(
                HttpStatusCode.OK,
                ApiMessageResponse(
                    "If an unverified account exists for that email, a verification email has been sent."
                )
            )
        }
	        post("/auth/forgot-password") {
            val clientIp = call.request.local.remoteAddress
            val rateKey = "forgot-password:$clientIp"

            if (AuthRateLimiter.isBlocked(
                    rateKey,
                    maxAttempts = 5,
                    windowMs = 15 * 60 * 1000L
                )
            ) {
                call.respond(
                    HttpStatusCode.TooManyRequests,
                    ErrorResponse(
                        "TOO_MANY_REQUESTS",
                        "Too many password reset requests. Please try again later."
                    )
                )
                return@post
            }

            AuthRateLimiter.recordAttempt(rateKey, windowMs = 15 * 60 * 1000L)

            val request: ForgotPasswordRequest = call.receive()
            val cleanEmail = request.email.trim().lowercase()

            if (cleanEmail.isBlank() || cleanEmail.length > 255) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("INVALID_EMAIL", "Please provide a valid email address.")
                )
                return@post
            }

            val result = withContext(Dispatchers.IO) {
                PasswordResetService.requestReset(cleanEmail)
            }

            if (result is ForgotPasswordResult.CodeGenerated) {
                withContext(Dispatchers.IO) {
                    try {
                        EmailService().sendEmail(
                            recipient = result.email,
                            subject = "Reset your Remnant Box password",
                            htmlContent = buildPasswordResetEmailHtml(result.code)
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (ex: Exception) {
                        call.application.environment.log.error(
                            "Failed to send password reset email for userId=${result.userId}",
                            ex
                        )
                    }
                }
            }

            call.respond(
                HttpStatusCode.OK,
                ApiMessageResponse(
                    "If an active account exists for that email, password reset instructions will be sent."
                )
            )
        }

        post("/auth/reset-password") {
            val request: ResetPasswordRequest = call.receive()

            if (request.newPassword.length !in 8..128) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        "INVALID_PASSWORD",
                        "Password must contain 8-128 characters."
                    )
                )
                return@post
            }

                        if (!OtpSecurity.isValidCodeFormat(request.code)) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse(
                        "INVALID_CODE",
                        "The verification code must contain exactly six digits."
                    )
                )
                return@post
            }

            val result = withContext(Dispatchers.IO) {
                PasswordResetService.resetPassword(
                    request.email,
                    request.code,
                    request.newPassword
                )
            }

            when (result) {
                ResetPasswordResult.Success -> {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiMessageResponse(
                            "Your password has been reset successfully. Please log in again."
                        )
                    )
                }
		                ResetPasswordResult.InvalidPassword -> {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            "INVALID_PASSWORD",
                            "Password must contain 8-128 characters."
                        )
                    )
                }


                ResetPasswordResult.InvalidOrExpiredCode -> {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            "INVALID_OR_EXPIRED_CODE",
                            "The password reset code is invalid, expired, or already used."
                        )
                    )
                }

            }
        }

        post("/auth/login") {
            val request: LoginRequest = call.receive()
            val normalizedId = request.identifier.trim().lowercase()
            val clientIp = call.request.local.remoteAddress
            val rateKey = "login:$clientIp:$normalizedId"
val ipRateKey = "login-ip:$clientIp"

            if (
    AuthRateLimiter.isBlocked(rateKey, maxAttempts = 5, windowMs = 15 * 60 * 1000L) ||
    AuthRateLimiter.isBlocked(ipRateKey, maxAttempts = 30, windowMs = 15 * 60 * 1000L)
) {
                call.respond(
                    HttpStatusCode.TooManyRequests,
                    ErrorResponse(
                        error = "TOO_MANY_ATTEMPTS",
                        message = "Too many failed login attempts. Please try again in 15 minutes."
                    )
                )
                return@post
            }

            val loginResult = withContext(Dispatchers.IO) {
                LoginService.login(request.identifier, request.password)
            }

            when (loginResult) {
                is LoginResult.Success -> {
                    AuthRateLimiter.reset(rateKey)
                    val safeDevice = request.deviceName?.trim()?.take(100)?.ifBlank { null }

                    val (sessionId, refreshToken) = withContext(Dispatchers.IO) {
                        RefreshTokenService.create(loginResult.userId, safeDevice)
                    }
                    val accessToken = JwtService.createAccessToken(loginResult.userId, sessionId)

                    call.respond(
                        HttpStatusCode.OK,
                        LoginResponse(
                            message = "Login successful.",
                            accessToken = accessToken,
                            refreshToken = refreshToken
                        )
                    )
                }

                LoginResult.InvalidCredentials -> {
                    AuthRateLimiter.recordAttempt(rateKey, windowMs = 15 * 60 * 1000L)
		AuthRateLimiter.recordAttempt(ipRateKey, windowMs = 15 * 60 * 1000L)
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse(
                            error = "INVALID_CREDENTIALS",
                            message = "Invalid username/email or password."
                        )
                    )
                }

                LoginResult.EmailNotVerified -> {
                    call.respond(
                        HttpStatusCode.Forbidden,
                        ErrorResponse(
                            error = "EMAIL_NOT_VERIFIED",
                            message = "Please verify your email address before logging in."
                        )
                    )
                }

                LoginResult.AccountInactive -> {
                    call.respond(
                        HttpStatusCode.Forbidden,
                        ErrorResponse(
                            error = "ACCOUNT_INACTIVE",
                            message = "This account is inactive."
                        )
                    )
                }
            }
        }

        post("/auth/refresh") {
            val request: RefreshRequest = call.receive()
            val rawToken = request.refreshToken.trim()

            if (rawToken.isBlank()) {
                call.respond(
                    HttpStatusCode.BadRequest,
                    ErrorResponse("MISSING_TOKEN", "Refresh token is required.")
                )
                return@post
            }

            val rotationResult = withContext(Dispatchers.IO) {
                RefreshTokenService.rotate(rawToken, request.deviceName)
            }

            when (rotationResult) {
                is RefreshRotationResult.Rotated -> {
                    val newAccessToken = JwtService.createAccessToken(
                        rotationResult.userId,
                        rotationResult.sessionId
                    )
                    call.respond(
                        HttpStatusCode.OK,
                        LoginResponse(
                            message = "Session refreshed.",
                            accessToken = newAccessToken,
                            refreshToken = rotationResult.newRefreshToken
                        )
                    )
                }

                RefreshRotationResult.TokenReuseDetected -> {
                    call.application.environment.log.warn("Security alert: revoked refresh token replay detected.")
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse(
                            error = "TOKEN_REUSE_DETECTED",
                            message = "Session compromised or already rotated. Please log in again."
                        )
                    )
                }

                RefreshRotationResult.InvalidOrExpired -> {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse(
                            error = "INVALID_REFRESH_TOKEN",
                            message = "Refresh token is invalid or expired."
                        )
                    )
                }

                RefreshRotationResult.AccountInactive -> {
                    call.respond(
                        HttpStatusCode.Forbidden,
                        ErrorResponse(
                            error = "ACCOUNT_INACTIVE",
                            message = "This account is inactive."
                        )
                    )
                }
            }
        }

        post("/auth/logout") {
    val request: LogoutRequest = call.receive()
    val rawToken = request.refreshToken.trim()

    // Revoke the refresh token.
    if (rawToken.isNotBlank()) {
        withContext(Dispatchers.IO) {
            RefreshTokenService.revoke(rawToken)
        }
    }

    // Revoke the access token.
    val authorizationHeader =
        call.request.headers[HttpHeaders.Authorization]

    if (authorizationHeader != null &&
        authorizationHeader.startsWith("Bearer ", ignoreCase = true)
    ) {
        val accessToken = authorizationHeader.substringAfter(" ").trim()

        try {
            val decodedToken = JwtService.verifier().verify(accessToken)
            val jti = decodedToken.id
            val expiresAt = decodedToken.expiresAt

            if (!jti.isNullOrBlank() && expiresAt != null) {
                withContext(Dispatchers.IO) {
                    AccessTokenRevocationService.revoke(
                        jti,
                        expiresAt.toInstant()
                    )
                }
            }
        } catch (_: Exception) {
            call.respond(
                HttpStatusCode.Unauthorized,
                ErrorResponse(
                    error = "INVALID_ACCESS_TOKEN",
                    message = "Access token is invalid or expired."
                )
            )
            return@post
        }
    }

    call.respond(
        HttpStatusCode.OK,
        ApiMessageResponse("Logged out successfully.")
    )
}

        authenticate("auth-jwt") {
            get("/me") {
                val principal: JWTPrincipal = call.principal()!!
                val userId = UUID.fromString(principal.payload.subject)

                val currentUser = withContext(Dispatchers.IO) {
                    DatabaseFactory.dataSource.connection.use { connection ->
                        connection.prepareStatement(
                            """
                            SELECT id, user_name, email, email_verified_at
                            FROM users
                            WHERE id = ?
                              AND is_active = TRUE
                            LIMIT 1
                            """.trimIndent()
                        ).use { stmt ->
                            stmt.setObject(1, userId)
                            stmt.executeQuery().use { rs ->
                                if (rs.next()) {
                                    CurrentUserResponse(
                                        id = rs.getObject("id", UUID::class.java).toString(),
                                        userName = rs.getString("user_name"),
                                        email = rs.getString("email"),
                                        emailVerified = rs.getTimestamp("email_verified_at") != null
                                    )
                                } else {
                                    null
                                }
                            }
                        }

                    }
                }

                if (currentUser == null) {
                    call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse("ACCOUNT_UNAVAILABLE", "Account not found or inactive.")
                    )
                } else {
                    call.respond(HttpStatusCode.OK, currentUser)
                }
            }

            get("/auth/sessions") {
                val principal: JWTPrincipal = call.principal()!!
                val userId = UUID.fromString(principal.payload.subject)

                val sessions = withContext(Dispatchers.IO) {
                    DatabaseFactory.dataSource.connection.use { connection ->
                        connection.prepareStatement(
                            """
                            SELECT session_id, device_name, created_at, expires_at
                            FROM refresh_tokens
                            WHERE user_id = ?
                              AND revoked_at IS NULL
                              AND expires_at > CURRENT_TIMESTAMP
                            ORDER BY created_at DESC
                            """.trimIndent()
                        ).use { stmt ->
                            stmt.setObject(1, userId)

                            stmt.executeQuery().use { rs ->
                                buildList {
                                    while (rs.next()) {
                                        add(
                                            SessionResponse(
                                                id = rs.getObject("session_id", UUID::class.java).toString(),
                                                deviceName = rs.getString("device_name"),
                                                createdAt = rs.getTimestamp("created_at").toInstant().toString(),
                                                expiresAt = rs.getTimestamp("expires_at").toInstant().toString()
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                call.respond(HttpStatusCode.OK, sessions)
            }

            delete("/auth/sessions/{sessionId}") {
                val principal: JWTPrincipal = call.principal()!!
                val userId = UUID.fromString(principal.payload.subject)

                val sessionId = try {
                    UUID.fromString(call.parameters["sessionId"])
                } catch (_: Exception) {
                    call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse("INVALID_SESSION_ID", "A valid session ID is required.")
                    )
                    return@delete
                }

                val revokedCount = withContext(Dispatchers.IO) {
                    DatabaseFactory.dataSource.connection.use { connection ->
                        connection.prepareStatement(
                            """
                            UPDATE refresh_tokens
                            SET revoked_at = CURRENT_TIMESTAMP
                            WHERE user_id = ?
                              AND session_id = ?
                              AND revoked_at IS NULL
                            """.trimIndent()
                        ).use { stmt ->
                            stmt.setObject(1, userId)
                            stmt.setObject(2, sessionId)
                            stmt.executeUpdate()
                        }
                    }
                }

                if (revokedCount > 0) {
                    call.respond(
                        HttpStatusCode.OK,
                        ApiMessageResponse("Session revoked successfully.")
                    )
                } else {
                    call.respond(
                        HttpStatusCode.NotFound,
                        ErrorResponse("SESSION_NOT_FOUND", "Active session not found.")
                    )
                }
            }

            delete("/auth/sessions") {
                val principal: JWTPrincipal = call.principal()!!
                val userId = UUID.fromString(principal.payload.subject)

                val revokedCount = withContext(Dispatchers.IO) {
                    RefreshTokenService.revokeAllForUser(userId)
                }

	            post("/auth/change-password") {
                val principal: JWTPrincipal = call.principal()!!
                val userId = UUID.fromString(principal.payload.subject)
                val request = call.receive<ChangePasswordRequest>()

                val result = withContext(Dispatchers.IO) {
                    ChangePasswordService.changePassword(
                        userId,
                        request.currentPassword,
                        request.newPassword
                    )
                }

                when (result) {
                    ChangePasswordResult.Success -> call.respond(
                        HttpStatusCode.OK,
                        ApiMessageResponse(
                            "Password changed successfully. Please sign in again."
                        )
                    )

                    ChangePasswordResult.InvalidCurrentPassword -> call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse(
                            "INVALID_CURRENT_PASSWORD",
                            "Current password is incorrect."
                        )
                    )

                    ChangePasswordResult.InvalidNewPassword -> call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            "INVALID_NEW_PASSWORD",
                            "New password must be between 8 and 128 characters."
                        )
                    )

                    ChangePasswordResult.SamePassword -> call.respond(
                        HttpStatusCode.BadRequest,
                        ErrorResponse(
                            "SAME_PASSWORD",
                            "New password must be different from the current password."
                        )
                    )

                    ChangePasswordResult.AccountUnavailable -> call.respond(
                        HttpStatusCode.Unauthorized,
                        ErrorResponse(
                            "ACCOUNT_UNAVAILABLE",
                            "Account not found or inactive."
                        )
                    )
                }
            }

                call.respond(
                    HttpStatusCode.OK,
                    ApiMessageResponse(
                        "All sessions revoked successfully. Revoked $revokedCount active refresh token(s)."
                    )
                )
            }
        }
    }
}

private fun buildVerificationEmailHtml(verificationCode: String): String {
    return """
        <html>
        <body>
            <h2>Welcome to Remnant Box!</h2>
            <p>Your account has been created successfully.</p>
            <p>Use this six-digit verification code to verify your email:</p>
            <h1>$verificationCode</h1>
            <p>This code expires in 10 minutes and can only be used once.</p>
            <p>If you did not create this account, you can ignore this email.</p>
            <p>Thank you for joining Remnant Box.</p>
        </body>
        </html>
    """.trimIndent()
}

private fun buildPasswordResetEmailHtml(resetCode: String): String {
    return """
        <html>
        <body>
            <h2>Remnant Box Password Reset</h2>
            <p>We received a request to reset your Remnant Box password.</p>
            <p>Enter this six-digit code in the Remnant Box app:</p>
            <h1>$resetCode</h1>
            <p>This code expires in 10 minutes and can only be used once.</p>
            <p>If you did not request this reset, you can safely ignore this email.</p>
            <p>Remnant Box Team</p>
        </body>
        </html>
    """.trimIndent()
}
