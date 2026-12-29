package com.remnantbox.app.data.remote

import com.remnantbox.app.core.session.AuthTokens
import org.json.JSONException
import org.json.JSONObject

/**
 * Reads server JSON leniently: both camelCase and snake_case names are accepted, and values may sit at the top
 * level or inside a "data", "tokens" or "user" object. Anything missing simply comes back null.
 */
object AuthJson {

    data class PartialUser(val userId: String?, val username: String?, val email: String?)
    data class ErrorBody(val code: String?, val message: String?)

    private val NESTED = listOf("data", "tokens", "user")

    fun parseObject(text: String): JSONObject? =
        try {
            JSONObject(text)
        } catch (e: JSONException) {
            null
        }

    fun parseTokens(body: String): AuthTokens? {
        val root = parseObject(body) ?: return null
        val access = findString(root, "accessToken", "access_token") ?: return null
        val refresh = findString(root, "refreshToken", "refresh_token") ?: return null
        return AuthTokens(accessToken = access, refreshToken = refresh)
    }

    fun parseUser(body: String): PartialUser {
        val root = parseObject(body) ?: return PartialUser(null, null, null)
        return PartialUser(
            userId = findString(root, "userId", "user_id", "id", "uuid"),
            username = findString(root, "username", "userName", "displayName"),
            email = findString(root, "email"),
        )
    }

    fun parseError(body: String?): ErrorBody {
        val root = body?.let { parseObject(it) } ?: return ErrorBody(null, null)
        val errorObject = root.optJSONObject("error")
        val source = errorObject ?: root
        val code = stringAt(source, "code")
            ?: stringAt(source, "errorCode")
            ?: stringAt(source, "error_code")
            ?: (if (errorObject == null) stringAt(root, "error") else null)
        val message = stringAt(source, "message")
            ?: stringAt(source, "detail")
            ?: stringAt(source, "error_description")
        return ErrorBody(code = code?.uppercase(), message = message?.take(MAX_MESSAGE_CHARS))
    }

    /** Looks at the top level first, then inside "data", "tokens" and "user". */
    fun findString(root: JSONObject, vararg names: String): String? {
        for (name in names) {
            stringAt(root, name)?.let { return it }
        }
        for (nestedName in NESTED) {
            val child = root.optJSONObject(nestedName) ?: continue
            for (name in names) {
                stringAt(child, name)?.let { return it }
            }
        }
        return null
    }

    private fun stringAt(obj: JSONObject, name: String): String? {
        if (obj.isNull(name)) return null
        val value = obj.opt(name)
        return if (value is String && value.isNotEmpty()) value else null
    }

    private const val MAX_MESSAGE_CHARS = 200
}

/** Turns an HTTP status plus the server's error code into one of our [ApiError]s. */
object ApiErrorMapper {
    fun map(status: Int, body: AuthJson.ErrorBody): ApiError =
        when (body.code) {
            "INVALID_CREDENTIALS" -> ApiError.InvalidCredentials
            "EMAIL_NOT_VERIFIED" -> ApiError.EmailNotVerified
            "ACCOUNT_INACTIVE" -> ApiError.AccountInactive
           "INVALID_OR_EXPIRED_CODE" -> ApiError.InvalidOrExpiredCode 
           "TOO_MANY_ATTEMPTS", "RATE_LIMITED" -> ApiError.TooManyAttempts
            else -> when {
                status == 429 -> ApiError.TooManyAttempts
                status == 401 -> ApiError.Unauthorized
                status == 409 -> ApiError.Conflict(body.message)
                status in 400..499 -> ApiError.Validation(body.message)
                else -> ApiError.Server(status)
            }
        }
}
