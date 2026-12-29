package com.remnantbox.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthJsonTest {

    @Test
    fun readsCamelCaseTokens() {
        val tokens = AuthJson.parseTokens("""{"accessToken":"A1","refreshToken":"R1"}""")
        assertEquals("A1", tokens?.accessToken)
        assertEquals("R1", tokens?.refreshToken)
    }

    @Test
    fun readsSnakeCaseTokensInsideData() {
        val tokens = AuthJson.parseTokens("""{"data":{"access_token":"A2","refresh_token":"R2"}}""")
        assertEquals("A2", tokens?.accessToken)
        assertEquals("R2", tokens?.refreshToken)
    }

    @Test
    fun missingOrBlankTokensAreRejected() {
        assertNull(AuthJson.parseTokens("""{"accessToken":"A1"}"""))
        assertNull(AuthJson.parseTokens("""{"accessToken":"","refreshToken":"R"}"""))
        assertNull(AuthJson.parseTokens("""{"accessToken":null,"refreshToken":"R"}"""))
        assertNull(AuthJson.parseTokens("not json"))
        assertNull(AuthJson.parseTokens(""))
    }

    @Test
    fun tokensAreNeverPrintedByToString() {
        val tokens = AuthJson.parseTokens("""{"accessToken":"SECRET-A","refreshToken":"SECRET-R"}""")
        assertNotNull(tokens)
        assertEquals("AuthTokens(hidden)", tokens.toString())
    }

    @Test
    fun readsUserFlatOrNested() {
        val nested = AuthJson.parseUser("""{"user":{"id":"u1","username":"ada","email":"ada@example.com"}}""")
        assertEquals(AuthJson.PartialUser("u1", "ada", "ada@example.com"), nested)

        val flat = AuthJson.parseUser("""{"userId":"u2","username":"bob"}""")
        assertEquals(AuthJson.PartialUser("u2", "bob", null), flat)

        // A numeric id is not a string id, so it is ignored rather than guessed.
        assertEquals(AuthJson.PartialUser(null, null, null), AuthJson.parseUser("""{"id":5}"""))
        assertEquals(AuthJson.PartialUser(null, null, null), AuthJson.parseUser("nonsense"))
    }

    @Test
    fun readsErrorCodeAndMessageInSeveralShapes() {
        assertEquals(
            AuthJson.ErrorBody("INVALID_CREDENTIALS", "Bad login"),
            AuthJson.parseError("""{"error":"invalid_credentials","message":"Bad login"}"""),
        )
        assertEquals(
            AuthJson.ErrorBody("EMAIL_NOT_VERIFIED", "Verify first"),
            AuthJson.parseError("""{"code":"EMAIL_NOT_VERIFIED","message":"Verify first"}"""),
        )
        assertEquals(
            AuthJson.ErrorBody("TOO_MANY_ATTEMPTS", "Slow down"),
            AuthJson.parseError("""{"error":{"code":"too_many_attempts","message":"Slow down"}}"""),
        )
        assertEquals(AuthJson.ErrorBody(null, null), AuthJson.parseError(null))
        assertEquals(AuthJson.ErrorBody(null, null), AuthJson.parseError("<html>502</html>"))
    }

    @Test
    fun errorMessagesAreCapped() {
        val long = "x".repeat(500)
        val body = AuthJson.parseError("""{"code":"VALIDATION","message":"$long"}""")
        assertEquals(200, body.message?.length)
    }

    @Test
    fun mapsCodesAndStatusesToErrors() {
        fun map(status: Int, json: String?) = ApiErrorMapper.map(status, AuthJson.parseError(json))

        assertEquals(ApiError.InvalidCredentials, map(401, """{"error":"INVALID_CREDENTIALS"}"""))
        assertEquals(ApiError.EmailNotVerified, map(403, """{"error":"EMAIL_NOT_VERIFIED"}"""))
        assertEquals(ApiError.AccountInactive, map(403, """{"error":"ACCOUNT_INACTIVE"}"""))
        assertEquals(ApiError.InvalidOrExpiredToken, map(400, """{"error":"INVALID_OR_EXPIRED_TOKEN"}"""))
        assertEquals(ApiError.TooManyAttempts, map(429, null))
        assertEquals(ApiError.TooManyAttempts, map(400, """{"error":"TOO_MANY_ATTEMPTS"}"""))
        assertEquals(ApiError.Unauthorized, map(401, null))
        assertEquals(ApiError.Conflict("Taken"), map(409, """{"message":"Taken"}"""))
        assertEquals(ApiError.Validation("Too short"), map(400, """{"message":"Too short"}"""))
        assertEquals(ApiError.Server(500), map(500, null))
    }

    @Test
    fun onlyRealRejectionsEndTheSession() {
        assertEquals(true, ApiError.Unauthorized.invalidatesSession())
        assertEquals(true, ApiError.InvalidOrExpiredToken.invalidatesSession())
        assertEquals(true, ApiError.AccountInactive.invalidatesSession())
        assertEquals(true, ApiError.Validation("bad").invalidatesSession())
        // Offline, rate limits and server hiccups must keep the student signed in.
        assertEquals(false, ApiError.Network.invalidatesSession())
        assertEquals(false, ApiError.TooManyAttempts.invalidatesSession())
        assertEquals(false, ApiError.Server(503).invalidatesSession())
        assertEquals(false, ApiError.NotConfigured.invalidatesSession())
    }

    @Test
    fun serverAddressRules() {
        assertEquals("https://api.example.com", AuthApiClient.normalizeBaseUrl(" https://api.example.com/ ", false))
        assertEquals("https://api.example.com:8443", AuthApiClient.normalizeBaseUrl("https://api.example.com:8443", false))
        // Plain http only when cleartext is allowed (debug builds).
        assertNull(AuthApiClient.normalizeBaseUrl("http://192.168.1.100:8080", false))
        assertEquals("http://192.168.1.100:8080", AuthApiClient.normalizeBaseUrl("http://192.168.1.100:8080", true))
        // Empty, odd schemes, embedded logins, queries and fragments are refused.
        assertNull(AuthApiClient.normalizeBaseUrl("", true))
        assertNull(AuthApiClient.normalizeBaseUrl("ftp://example.com", true))
        assertNull(AuthApiClient.normalizeBaseUrl("https://user:pw@example.com", true))
        assertNull(AuthApiClient.normalizeBaseUrl("https://example.com?x=1", true))
        assertNull(AuthApiClient.normalizeBaseUrl("https://example.com#frag", true))
        assertNull(AuthApiClient.normalizeBaseUrl("example.com", true))
    }
}
