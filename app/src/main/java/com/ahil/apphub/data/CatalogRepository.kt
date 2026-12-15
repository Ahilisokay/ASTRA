package com.ahil.apphub.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Loads the hosted catalog and resolves every entry's newest build from the
 * corresponding GitHub repository's latest release.
 */
object CatalogRepository {

    const val CATALOG_URL =
        "https://raw.githubusercontent.com/Ahilisokay/ASTRA/refs/heads/main/apps.json"

    private const val GITHUB_API = "https://api.github.com"
    private const val GITHUB_ACCEPT = "application/vnd.github+json"
    private const val MAX_PARALLEL_RELEASES = 4

    private val REPO_PATTERN = Regex("^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")

    /** A raw catalog row; version data comes from GitHub, not from apps.json. */
    internal data class CatalogEntry(
        val packageName: String,
        val name: String,
        val tagline: String,
        val repo: String,
        val iconUrl: String? = null,
    )

    internal data class ReleaseInfo(
        val versionName: String,
        val versionCode: Long,
        val apkUrl: String,
    )

    suspend fun loadCatalog(): List<CatalogApp> = withContext(Dispatchers.IO) {
        val entries = parseCatalog(fetch(CATALOG_URL, "application/json", "Catalog"))
        if (entries.isEmpty()) return@withContext emptyList()

        // Resolve releases in parallel, but keep the GitHub API traffic modest.
        val gate = Semaphore(MAX_PARALLEL_RELEASES)
        val outcomes = coroutineScope {
            entries.map { entry ->
                async {
                    gate.withPermit {
                        runCatching { resolveLatestRelease(entry) }
                    }
                }
            }.awaitAll()
        }

        val apps = outcomes.mapNotNull { it.getOrNull() }
        if (apps.isEmpty()) {
            val failure = outcomes.firstNotNullOfOrNull { it.exceptionOrNull()?.message }
            throw IOException(failure ?: "No catalog app has a published APK release on GitHub.")
        }
        apps
    }

    private fun resolveLatestRelease(entry: CatalogEntry): CatalogApp? {
        if (!REPO_PATTERN.matches(entry.repo)) return null

        val release = resolveLatestReleaseViaWeb(entry.repo)
            ?: resolveLatestReleaseViaApi(entry.repo)
            ?: return null

        return CatalogApp(
            packageName = entry.packageName,
            name = entry.name,
            tagline = entry.tagline,
            versionCode = release.versionCode,
            versionName = release.versionName,
            apkUrl = release.apkUrl,
            iconUrl = entry.iconUrl,
            repo = entry.repo,
        )
    }

    private fun resolveLatestReleaseViaWeb(repo: String): ReleaseInfo? {
        val tag = resolveLatestTagViaWeb(repo) ?: return null
        val apkUrl = resolveApkUrlViaWeb(repo, tag) ?: return null
        val (versionName, versionCode) = parseReleaseTag(tag)
        if (versionName.isEmpty()) return null
        return ReleaseInfo(
            versionName = versionName,
            versionCode = versionCode,
            apkUrl = apkUrl,
        )
    }

    private fun resolveLatestTagViaWeb(repo: String): String? {
        val connection = (URL("https://github.com/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", "Astra/1.3 (Android)")
        }
        return try {
            val code = connection.responseCode
            val location = if (code in 300..399) connection.getHeaderField("Location") else null
            extractTagFromReleaseUrl(location)
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun extractTagFromReleaseUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val marker = "/releases/tag/"
        val idx = url.indexOf(marker)
        if (idx < 0) return null
        return url.substring(idx + marker.length)
            .substringBefore('?')
            .substringBefore('#')
            .trimEnd('/')
            .takeIf { it.isNotEmpty() }
    }

    private fun resolveApkUrlViaWeb(repo: String, tag: String): String? {
        val encodedTag = URLEncoder.encode(tag, "UTF-8").replace("+", "%20")
        val html = runCatching {
            fetch(
                url = "https://github.com/$repo/releases/expanded_assets/$encodedTag",
                accept = "text/html",
                what = "GitHub release assets",
            )
        }.getOrNull() ?: return null

        val pattern = Regex(
            """href=["'](/${Regex.escape(repo)}/releases/download/${Regex.escape(encodedTag)}/[^"']+\.apk)["']""",
            RegexOption.IGNORE_CASE,
        )
        val match = pattern.find(html)
            ?: Regex(
                """href=["'](/${Regex.escape(repo)}/releases/download/[^"']+\.apk)["']""",
                RegexOption.IGNORE_CASE,
            ).find(html)
            ?: return null

        return "https://github.com${match.groupValues[1]}"
    }

    private fun resolveLatestReleaseViaApi(repo: String): ReleaseInfo? {
        val body = fetch(
            url = "$GITHUB_API/repos/$repo/releases/latest",
            accept = GITHUB_ACCEPT,
            what = "GitHub release",
        )
        return parseLatestRelease(body)
    }

    internal fun parseCatalog(body: String): List<CatalogEntry> {
        val root = try {
            JSONObject(body)
        } catch (e: JSONException) {
            throw IOException("The catalog response was not valid JSON.", e)
        }
        val apps = root.optJSONArray("apps")
            ?: throw IOException("The catalog response is missing its \"apps\" array.")

        return buildList {
            for (index in 0 until apps.length()) {
                val item = apps.optJSONObject(index) ?: continue
                val packageName = item.optString("packageName").trim()
                val repo = item.optString("repo").trim()
                if (packageName.isEmpty() || repo.isEmpty()) continue

                add(
                    CatalogEntry(
                        packageName = packageName,
                        name = item.optString("name").trim().ifBlank { packageName },
                        tagline = item.optString("tagline").trim(),
                        repo = repo,
                        iconUrl = item.optString("iconUrl").trim().takeIf { it.isNotEmpty() },
                    ),
                )
            }
        }
    }

    internal fun parseLatestRelease(body: String): ReleaseInfo? {
        val root = try {
            JSONObject(body)
        } catch (_: JSONException) {
            return null
        }
        val tag = root.optString("tag_name").trim()
        if (tag.isEmpty()) return null

        val apkUrl = firstApkAssetUrl(root.optJSONArray("assets")) ?: return null
        val (versionName, versionCode) = parseReleaseTag(tag)
        if (versionName.isEmpty()) return null

        return ReleaseInfo(
            versionName = versionName,
            versionCode = versionCode,
            apkUrl = apkUrl,
        )
    }

    /**
     * `v1.1.0+2` -> `1.1.0` / 2, while legacy tags such as `v1.0.0` keep working
     * by defaulting the version code to 1.
     */
    internal fun parseReleaseTag(tag: String): Pair<String, Long> {
        val cleaned = tag.trim().removePrefix("v").removePrefix("V")
        val plus = cleaned.lastIndexOf('+')
        if (plus > 0 && plus < cleaned.lastIndex) {
            val versionCode = cleaned.substring(plus + 1).toLongOrNull()
            if (versionCode != null && versionCode > 0) {
                return cleaned.substring(0, plus) to versionCode
            }
        }
        return cleaned to 1L
    }

    private fun firstApkAssetUrl(assets: JSONArray?): String? {
        if (assets == null) return null
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url").trim()
            if (url.isNotEmpty() && name.endsWith(".apk", ignoreCase = true)) {
                return url
            }
        }
        return null
    }

    private fun fetch(url: String, accept: String, what: String): String {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = true
            setRequestProperty("Accept", accept)
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "Astra/1.1 (Android)")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                val body = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                throw IOException(httpErrorMessage(what, code, body))
            }
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun httpErrorMessage(what: String, code: Int, body: String): String {
        if (body.contains("rate limit", ignoreCase = true)) {
            return "GitHub API rate limit reached. Try again in a few minutes."
        }
        return when (code) {
            404 -> "$what not found (HTTP 404)."
            403 -> "GitHub refused the request (HTTP 403)."
            else -> "$what request failed (HTTP $code)."
        }
    }
}
