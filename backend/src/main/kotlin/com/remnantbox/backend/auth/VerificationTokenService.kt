package com.remnantbox.backend.auth

import java.sql.Connection
import java.util.UUID

sealed interface ResendVerificationResult {
    data class CodeGenerated(
        val userId: UUID,
        val email: String,
        val code: String
    ) : ResendVerificationResult

    data object NoActionNeeded : ResendVerificationResult
}

object VerificationTokenService {

    /**
     * Issues the first verification OTP after registration.
     */
    fun create(userId: UUID): String? {

        val email = OtpService.findEmailForUser(
            userId,
            OtpPurpose.EMAIL_VERIFICATION
        ) ?: return null

        return OtpService.issue(
            email,
            OtpPurpose.EMAIL_VERIFICATION
        )?.code
    }

    /**
     * Issues a new verification OTP when the user requests a resend.
     */
    fun resendForEmail(rawEmail: String): ResendVerificationResult {

        val result = OtpService.issue(
            rawEmail,
            OtpPurpose.EMAIL_VERIFICATION
        ) ?: return ResendVerificationResult.NoActionNeeded

        return ResendVerificationResult.CodeGenerated(
            userId = result.userId,
            email = result.email,
            code = result.code
        )
    }

    /**
     * Verifies an email using the user's six-digit OTP.
     */
    fun verify(rawEmail: String, rawCode: String): Boolean {

        val cleanEmail = rawEmail.trim().lowercase()

        if (cleanEmail.isBlank() || cleanEmail.length > 255) {
            return false
        }

        if (!OtpSecurity.isValidCodeFormat(rawCode)) {
            return false
        }

        return OtpService.verifyEmail(
            cleanEmail,
            rawCode
        )
    }
}
