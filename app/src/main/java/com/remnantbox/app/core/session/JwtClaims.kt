package com.remnantbox.app.core.session

import java.io.ByteArrayOutputStream
import org.json.JSONException
import org.json.JSONObject

/**
 * Reads the two things we need from an access token: who it is for and when it expires.
 *
 * This is for convenience only (deciding when to refresh, knowing the user id). It does NOT verify the
 * signature and is never used to grant anything: the server checks every token on every request.
 */
object JwtClaims {

    data class Claims(val subject: String?, val expiresAtSeconds: Long?)

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private val SUBJECT_KEYS = listOf("sub", "userId", "uid", "id")

    fun parse(token: String): Claims? {
        val parts = token.split('.')
        if (parts.size != 3) return null
        val payload = decodeBase64Url(parts[1]) ?: return null
        return try {
            val json = JSONObject(String(payload, Charsets.UTF_8))
            val subject = SUBJECT_KEYS
                .map { key -> if (json.isNull(key)) "" else json.optString(key, "") }
                .firstOrNull { it.isNotEmpty() }
            val expiry = json.optLong("exp", -1L).takeIf { it > 0L }
            Claims(subject, expiry)
        } catch (e: JSONException) {
            null
        }
    }

    /** True if the token is expired, about to expire, or cannot be read. */
    fun needsRefresh(token: String, nowMillis: Long, skewSeconds: Long = 30L): Boolean {
        val expiry = parse(token)?.expiresAtSeconds ?: return true
        return nowMillis / 1000L + skewSeconds >= expiry
    }

    internal fun decodeBase64Url(text: String): ByteArray? {
        val clean = text.trimEnd('=')
        if (clean.isEmpty()) return null
        val out = ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            val value = ALPHABET.indexOf(ch)
            if (value < 0) return null
            buffer = ((buffer shl 6) or value) and 0xFFFFFF
            bits += 6
            if (bits >= 8) {
                bits -= 8
                out.write((buffer shr bits) and 0xFF)
            }
        }
        return out.toByteArray()
    }
}
