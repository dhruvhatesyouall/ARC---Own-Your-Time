package com.arc.app.update

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject

internal object ArcReleases {
    private const val REPOSITORY = "dhruvhatesyouall/ARC---Own-Your-Time"
    const val REPOSITORY_URL = "https://github.com/$REPOSITORY"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$REPOSITORY/releases/latest"
    private const val MAX_RESPONSE_CHARS = 256 * 1024
    private val versionPattern = Regex(
        """[vV]?(\d+(?:\.\d+)*)(-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?"""
    )
    private val markdownLink = Regex("""\[([^]]+)]\([^)]+\)""")

    suspend fun latestFor(installed: String): ArcRelease? = withContext(Dispatchers.IO) {
        try {
            val connection = URL(LATEST_RELEASE_API).openConnection() as HttpURLConnection
            connection.connectTimeout = 4_000
            connection.readTimeout = 4_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "ARC-Android")
            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
                val body = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val output = StringBuilder()
                    val chunk = CharArray(4_096)
                    while (output.length <= MAX_RESPONSE_CHARS) {
                        val count = reader.read(chunk)
                        if (count == -1) break
                        output.append(chunk, 0, count)
                    }
                    if (output.length > MAX_RESPONSE_CHARS) return@withContext null
                    output.toString()
                }
                parseRelease(JSONObject(body), installed)
            } finally {
                connection.disconnect()
            }
        } catch (_: IOException) {
            null
        } catch (_: JSONException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private fun parseRelease(json: JSONObject, installed: String): ArcRelease? {
        if (json.optBoolean("draft", true) || json.optBoolean("prerelease", true)) return null
        val tag = json.optString("tag_name")
        if (!isNewerStable(tag, installed)) return null
        val url = json.optString("html_url")
        if (!isReleasePage(url)) return null
        val notes = if (json.isNull("body")) "" else json.optString("body")
        return ArcRelease(tag, summarize(notes), url)
    }

    internal fun summarize(notes: String): String {
        val summary = notes.lineSequence()
            .map { it.trim().trimStart('#', '-', '*', '>').trim() }
            .filter { it.isNotBlank() }
            .take(4)
            .joinToString("\n") { markdownLink.replace(it) { match -> match.groupValues[1] } }
        if (summary.isEmpty()) return "Open the GitHub release for details."
        return if (summary.length > 280) summary.take(279).trimEnd() + "…" else summary
    }

    internal fun isReleasePage(url: String): Boolean {
        val uri = try { URI(url) } catch (_: java.net.URISyntaxException) { return false }
        val prefix = "/$REPOSITORY/releases/tag/"
        val path = uri.rawPath ?: return false
        return uri.scheme == "https" && uri.host.equals("github.com", ignoreCase = true) &&
            uri.rawUserInfo == null && uri.port == -1 && path.startsWith(prefix, ignoreCase = true) &&
            path.length > prefix.length
    }

    internal fun isNewerStable(tag: String, installed: String): Boolean {
        val candidate = versionPattern.matchEntire(tag.trim()) ?: return false
        val local = versionPattern.matchEntire(installed.trim()) ?: return false
        if (candidate.groupValues[2].isNotEmpty()) return false
        val remoteParts = candidate.groupValues[1].split('.').map { it.toLongOrNull() ?: return false }
        val localParts = local.groupValues[1].split('.').map { it.toLongOrNull() ?: return false }
        for (index in 0 until maxOf(remoteParts.size, localParts.size)) {
            val comparison = remoteParts.getOrElse(index) { 0 }.compareTo(localParts.getOrElse(index) { 0 })
            if (comparison != 0) return comparison > 0
        }
        return local.groupValues[2].isNotEmpty()
    }
}

internal data class ArcRelease(val version: String, val summary: String, val url: String)

internal class LaunchUpdateCheck(private val context: Application) : AndroidViewModel(context) {
    private var started = false
    private val _available = MutableStateFlow<ArcRelease?>(null)
    val available = _available.asStateFlow()

    fun start() {
        if (started) return
        started = true
        viewModelScope.launch {
            val installed = withContext(Dispatchers.IO) {
                try {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
                    null
                }
            }
            if (installed != null) _available.value = ArcReleases.latestFor(installed)
        }
    }

    fun dismiss() {
        _available.value = null
    }
}
