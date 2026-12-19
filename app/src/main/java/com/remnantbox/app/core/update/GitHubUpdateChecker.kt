package com.remnantbox.app.core.update

import com.remnantbox.app.data.model.TextSanitizer
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Asks GitHub for the latest published release and compares it with the installed version.
 *
 * Safety rules:
 *  - Only ever talks to https://api.github.com, for one validated "owner/repo".
 *  - Never follows redirects, caps response size and time.
 *  - Never downloads or installs anything: it only returns a github.com page to open in the browser.
 *    Android itself refuses an update that was not signed with the same key as the installed app.
 *  - Any failure (offline, rate limit, bad JSON) quietly means "no update", so the app stays offline-first.
 */
class GitHubUpdateChecker private constructor(
    private val repo: String,
    private val currentVersionName: String,
) {

    suspend fun check(): AppUpdate? = withContext(Dispatchers.IO) {
        try {
            val body = fetchLatestRelease()
            if (body == null) null else parseRelease(body)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun fetchLatestRelease(): String? {
        val connection = URL("https://api.github.com/repos/$repo/releases/latest")
            .openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "RemnantBox-Android")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null

            val reader = connection.inputStream.bufferedReader(Charsets.UTF_8)
            val buffer = CharArray(BUFFER_SIZE)
            val text = StringBuilder()
            while (true) {
                val count = reader.read(buffer)
                if (count < 0) break
                text.append(buffer, 0, count)
                if (text.length > MAX_RESPONSE_CHARS) return null
            }
            return text.toString()
        } finally {
            connection.disconnect()
        }
    }

    private fun parseRelease(body: String): AppUpdate? {
        val json = JSONObject(body)
        if (json.optBoolean("draft", false) || json.optBoolean("prerelease", false)) return null

        val tag = json.optString("tag_name", "")
        if (!VersionComparator.isNewer(tag, currentVersionName)) return null

        val pageUrl = json.optString("html_url", "")
        if (!isTrustedReleasePage(pageUrl)) return null

        val notes = TextSanitizer.singleLine(json.optString("body", "")).take(MAX_NOTES_CHARS)
        return AppUpdate(
            versionName = tag.removePrefix("v").removePrefix("V"),
            releaseUrl = pageUrl,
            notes = notes,
        )
    }

    private fun isTrustedReleasePage(url: String): Boolean =
        url.lowercase().startsWith("https://github.com/${repo.lowercase()}/")

    companion object {
        private const val TIMEOUT_MILLIS = 8_000
        private const val BUFFER_SIZE = 8_192
        private const val MAX_RESPONSE_CHARS = 262_144
        private const val MAX_NOTES_CHARS = 160
        private val REPO_PATTERN = Regex("^[A-Za-z0-9_.-]{1,100}/[A-Za-z0-9_.-]{1,100}$")

        /** Returns null (update check off) unless [repo] looks exactly like "owner/repository". */
        fun createOrNull(repo: String, currentVersionName: String): GitHubUpdateChecker? {
            val clean = repo.trim()
            if (!REPO_PATTERN.matches(clean) || clean.contains("..")) return null
            return GitHubUpdateChecker(clean, currentVersionName)
        }
    }
}
