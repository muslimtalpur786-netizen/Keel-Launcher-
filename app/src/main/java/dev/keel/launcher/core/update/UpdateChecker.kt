package dev.keel.launcher.core.update

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateCheckResult(
    val ok: Boolean,
    val hasUpdate: Boolean,
    val releaseName: String,
    val apkUrl: String?,
    val releaseUrl: String?,
    val message: String,
)

/** Opt-in single-repo GitHub Releases checker with strict owner/repo validation. */
object UpdateChecker {
    private const val PREFS = "keel_updater"
    private const val KEY_REPO = "github_repo"
    const val DEFAULT_REPO = ""
    private val REPO_PATTERN = Regex("^[A-Za-z0-9._-]+/[A-Za-z0-9._-]+$")
    private val VERSION_PART = Regex("[^0-9]")

    fun normalizeRepo(raw: String): String? {
        val cleaned = raw.trim()
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .removePrefix("github.com/")
            .removeSuffix(".git")
            .trim('/')
        return if (REPO_PATTERN.matches(cleaned)) cleaned else null
    }

    fun getSavedRepo(ctx: Context): String {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_REPO, null)
        return normalizeRepo(saved ?: DEFAULT_REPO) ?: ""
    }

    fun saveRepo(ctx: Context, raw: String): Boolean {
        val normalized = normalizeRepo(raw) ?: return false
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_REPO, normalized).apply()
        return true
    }

    fun clearRepo(ctx: Context) {
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_REPO, "").apply()
    }

    /** Returns true when latestTag is strictly newer than currentVersion (semver digits). */
    fun isNewerVersion(currentVersion: String, latestTag: String): Boolean {
        val cur = parseParts(currentVersion)
        val lat = parseParts(latestTag)
        if (cur.isEmpty() || lat.isEmpty()) return false
        val len = maxOf(cur.size, lat.size)
        for (i in 0 until len) {
            val a = cur.getOrElse(i) { 0 }
            val b = lat.getOrElse(i) { 0 }
            if (b != a) return b > a
        }
        return false
    }

    private fun parseParts(raw: String): List<Int> {
        val core = raw.trim().removePrefix("v").removePrefix("V").split("-", " ").firstOrNull() ?: return emptyList()
        return core.split(".").mapNotNull { it.replace(VERSION_PART, "").toIntOrNull() }
    }

    fun parseReleaseJson(jsonText: String, currentVersion: String): UpdateCheckResult = try {
        val obj = JSONObject(jsonText)
        val tag = obj.optString("tag_name", "").trim()
        val name = obj.optString("name", tag.ifEmpty { "latest" }).trim()
        val htmlUrl = obj.optString("html_url", "").takeIf { it.startsWith("https://github.com/") }
        val published = obj.optString("published_at", "").take(10)
        var apkUrl: String? = null
        val assets = obj.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                val dl = asset.optString("browser_download_url", "")
                if (assetName.endsWith(".apk", ignoreCase = true) && dl.startsWith("https://github.com/")) {
                    apkUrl = dl
                    break
                }
            }
        }
        val semverNewer = isNewerVersion(currentVersion, tag) || isNewerVersion(currentVersion, name)
        val rolling = tag.equals("latest", ignoreCase = true)
        val msg = when {
            semverNewer -> "New version ${name} is ready (${published.ifEmpty { "GitHub Release" }})."
            rolling -> "Rolling release ${name} published ${published.ifEmpty { "recently" }}. Tap to download the latest build."
            else -> "You are on ${currentVersion}. Latest release is ${name}."
        }
        UpdateCheckResult(
            ok = true,
            hasUpdate = semverNewer || rolling,
            releaseName = name,
            apkUrl = apkUrl,
            releaseUrl = htmlUrl,
            message = msg,
        )
    } catch (e: Exception) {
        UpdateCheckResult(false, false, "", null, null, "Could not parse GitHub release response.")
    }

    fun checkLatest(repoSlug: String, currentVersion: String): UpdateCheckResult {
        val slug = normalizeRepo(repoSlug)
            ?: return UpdateCheckResult(false, false, "", null, null, "Invalid repo. Use owner/repo format.")
        var conn: HttpURLConnection? = null
        return try {
            val endpoint = URL("https://api.github.com/repos/${slug}/releases/latest")
            conn = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "KeelLauncher/${currentVersion}")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val hint = if (code == 404) "No GitHub Release published yet in ${slug}." else "GitHub returned HTTP ${code}."
                return UpdateCheckResult(false, false, "", null, "https://github.com/${slug}/releases", hint)
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseReleaseJson(body, currentVersion)
        } catch (e: Exception) {
            UpdateCheckResult(false, false, "", null, "https://github.com/${slug}/releases", "Network check failed: ${e.javaClass.simpleName}")
        } finally {
            conn?.disconnect()
        }
    }
}
