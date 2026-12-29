package com.remnantbox.backend.auth

import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class OtpPurpose {
    EMAIL_VERIFICATION,
    PASSWORD_RESET
}

object OtpSecurity {

    private val secureRandom = SecureRandom()

    private val hmacSecret: ByteArray by lazy {
        val secret = System.getenv("OTP_HMAC_SECRET")
            ?: error("OTP_HMAC_SECRET environment variable is missing")

        val bytes = secret.toByteArray(StandardCharsets.UTF_8)

        require(bytes.size >= 32) {
            "OTP_HMAC_SECRET must contain at least 32 bytes"
        }

        bytes
    }

    fun generateCode(): String {
        return String.format(
            Locale.ROOT,
            "%06d",
            secureRandom.nextInt(1_000_000)
        )
    }

    fun isValidCodeFormat(code: String): Boolean {
        return code.length == 6 && code.all { it in '0'..'9' }
    }

    fun hashCode(
        userId: UUID,
        purpose: OtpPurpose,
        code: String
    ): String {
        require(isValidCodeFormat(code)) {
            "OTP must contain exactly six digits"
        }

        val mac = Mac.getInstance("HmacSHA256")

        mac.init(
            SecretKeySpec(hmacSecret, "HmacSHA256")
        )

        val input = "${purpose.name}:$userId:$code"

        return mac.doFinal(
            input.toByteArray(StandardCharsets.UTF_8)
        ).joinToString("") { "%02x".format(it) }
    }
}
