package com.remnantbox.app.core.session

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JwtClaimsTest {

    private val withExpiry =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIzZjJiOGMxZS0xMTExLTQyMjItODMzMy0xMjM0NTY3ODlhYmMiLCJleHAiOjIwMDAwMDAwMDAsImlzcyI6InJlbW5hbnQifQ.sig"
    private val withoutExpiry =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ1c2VyLXdpdGhvdXQtZXhwaXJ5In0.sig"
    private val alternativeClaim =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJ1c2VySWQiOiJhbHQtY2xhaW0taWQiLCJleHAiOjEwMDB9.sig"

    @Test
    fun readsSubjectAndExpiry() {
        val claims = JwtClaims.parse(withExpiry)
        assertEquals("3f2b8c1e-1111-4222-8333-123456789abc", claims?.subject)
        assertEquals(2_000_000_000L, claims?.expiresAtSeconds)
    }

    @Test
    fun acceptsAnAlternativeUserIdClaim() {
        assertEquals("alt-claim-id", JwtClaims.parse(alternativeClaim)?.subject)
    }

    @Test
    fun missingExpiryIsNull() {
        val claims = JwtClaims.parse(withoutExpiry)
        assertEquals("user-without-expiry", claims?.subject)
        assertNull(claims?.expiresAtSeconds)
    }

    @Test
    fun garbageIsNotAToken() {
        assertNull(JwtClaims.parse(""))
        assertNull(JwtClaims.parse("not-a-jwt"))
        assertNull(JwtClaims.parse("a.b"))
        assertNull(JwtClaims.parse("a.!!!.c"))
        assertNull(JwtClaims.parse("a.bm90IGpzb24.c")) // payload decodes to "not json"
    }

    @Test
    fun refreshIsNeededOnlyNearOrAfterExpiry() {
        val farFuture = 1_000_000_000_000L // 2001, well before the token's 2033 expiry
        assertFalse(JwtClaims.needsRefresh(withExpiry, nowMillis = farFuture))

        val justBefore = (2_000_000_000L - 10L) * 1000L // inside the 30 second safety margin
        assertTrue(JwtClaims.needsRefresh(withExpiry, nowMillis = justBefore))

        val after = 2_000_000_100L * 1000L
        assertTrue(JwtClaims.needsRefresh(withExpiry, nowMillis = after))
    }

    @Test
    fun unreadableOrExpiryLessTokensAreRefreshed() {
        assertTrue(JwtClaims.needsRefresh("garbage", nowMillis = 0L))
        assertTrue(JwtClaims.needsRefresh(withoutExpiry, nowMillis = 0L))
    }

    @Test
    fun base64UrlDecodingHandlesPaddingAndRejectsBadCharacters() {
        assertEquals("foo", String(JwtClaims.decodeBase64Url("Zm9v")!!))
        assertEquals("foob", String(JwtClaims.decodeBase64Url("Zm9vYg")!!))
        assertEquals("foob", String(JwtClaims.decodeBase64Url("Zm9vYg==")!!))
        assertNull(JwtClaims.decodeBase64Url("Zm9v!"))
        assertNull(JwtClaims.decodeBase64Url(""))
    }
}
