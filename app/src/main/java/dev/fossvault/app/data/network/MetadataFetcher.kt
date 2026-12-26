package dev.fossvault.app.data.network

import android.net.Uri
import dev.fossvault.app.data.automation.LibraryAutomation
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.AutoTagRule
import dev.fossvault.app.data.model.BannedString
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class FetchedMetadata(
    val normalizedUrl: String,
    val name: String = "",
    val description: String = "",
    val iconUrl: String = "",
    val source: AppSource = AppSource.OTHER,
    val categorySuggestion: String? = null,
    val tags: List<String> = emptyList(),
    val license: String = "",
    val stars: Int = 0,
    val latestVersion: String = "",
    val apkSizeBytes: Long = 0L,
    val note: String = ""
)

class MetadataFetcher {
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetch(
        rawUrl: String,
        rules: List<AutoTagRule> = emptyList(),
        bannedStrings: List<BannedString> = emptyList()
    ): Result<FetchedMetadata> = withContext(Dispatchers.IO) {
        try {
            val url = normalizeUrl(rawUrl)
            val uri = Uri.parse(url)
            val host = uri.host?.lowercase().orEmpty()
            if (host.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a valid URL starting with https://"))
            }

            val baseResult = when {
                host == "github.com" || host == "www.github.com" -> fetchGitHub(uri, url)
                host == "gitlab.com" || host == "www.gitlab.com" -> fetchGitLab(uri, url)
                host == "codeberg.org" -> fetchCodeberg(uri, url)
                host == "f-droid.org" || host == "www.f-droid.org" -> fetchFDroid(uri, url)
                host == "apt.izzysoft.de" -> fetchIzzyOnDroid(uri, url)
                else -> fetchGeneric(uri, url)
            }

            // Apply user's auto-tag rules and banned title cleaner
            val ruleMatch = LibraryAutomation.evaluateRules(url, rules)
            val cleanedName = LibraryAutomation.cleanTitle(baseResult.name, bannedStrings)
            val mergedTags = (baseResult.tags.map { it.lowercase() } + ruleMatch.addedTags)
                .filter { it.isNotBlank() }
                .distinct()

            Result.success(
                baseResult.copy(
                    name = cleanedName,
                    source = ruleMatch.sourceOverride ?: baseResult.source,
                    categorySuggestion = ruleMatch.categoryOverride ?: baseResult.categorySuggestion,
                    tags = mergedTags
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) throw IllegalArgumentException("URL cannot be empty")
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    private fun fetchGitHub(uri: Uri, url: String): FetchedMetadata {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        if (segments.size < 2) {
            return fetchGeneric(uri, url).copy(source = AppSource.GITHUB)
        }
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        val apiUrl = "https://api.github.com/repos/$owner/$repo"
        val body = executeGet(apiUrl, accept = "application/vnd.github+json")
            ?: throw IllegalStateException("GitHub API returned an error or rate limit for $owner/$repo")

        val obj = json.parseToJsonElement(body).jsonObject
        val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val description = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val stars = obj["stargazers_count"]?.jsonPrimitive?.intOrNull ?: 0
        val avatar = obj["owner"]?.jsonObject?.get("avatar_url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val licenseObj = obj["license"] as? JsonObject
        val license = licenseObj?.get("spdx_id")?.jsonPrimitive?.contentOrNull
            ?.takeUnless { it.equals("NOASSERTION", ignoreCase = true) }
            .orEmpty()
        val topics = obj["topics"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            ?.take(5)
            .orEmpty()

        // Try fetching latest release tag & APK size (non-fatal)
        var latestVersion = ""
        var apkSizeBytes = 0L
        runCatching {
            val relBody = executeGet(
                "https://api.github.com/repos/$owner/$repo/releases/latest",
                accept = "application/vnd.github+json"
            )
            relBody?.let {
                val relObj = json.parseToJsonElement(it).jsonObject
                latestVersion = relObj["tag_name"]?.jsonPrimitive?.contentOrNull
                    ?.removePrefix("v").orEmpty()
                val apkSizes = relObj["assets"]?.jsonArray.orEmpty().mapNotNull { el ->
                    val a = el.jsonObject
                    val n = a["name"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                    val sz = a["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    if (n.endsWith(".apk") && sz > 0L) n to sz else null
                }
                apkSizeBytes = apkSizes.maxByOrNull { (n, _) ->
                    when {
                        n.contains("arm64") -> 3
                        n.contains("universal") -> 2
                        !n.contains("armeabi") && !n.contains("x86") -> 1
                        else -> 0
                    }
                }?.second ?: 0L
            }
        }

        return FetchedMetadata(
            normalizedUrl = "https://github.com/$owner/$repo",
            name = name.ifBlank { repo },
            description = description,
            iconUrl = avatar,
            source = AppSource.GITHUB,
            tags = topics,
            license = license,
            stars = stars,
            latestVersion = latestVersion,
            apkSizeBytes = apkSizeBytes,
            note = "Fetched from GitHub API"
        )
    }

    private fun fetchGitLab(uri: Uri, url: String): FetchedMetadata {
        val path = uri.pathSegments.filter { it.isNotBlank() }
        if (path.size < 2) {
            return fetchGeneric(uri, url).copy(source = AppSource.GITLAB)
        }
        val projectPath = path.takeWhile { it != "-" }.joinToString("/").removeSuffix(".git")
        val encoded = URLEncoder.encode(projectPath, "UTF-8")
        val body = executeGet("https://gitlab.com/api/v4/projects/$encoded")
            ?: throw IllegalStateException("GitLab API could not load $projectPath")

        val obj = json.parseToJsonElement(body).jsonObject
        val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val description = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val avatar = obj["avatar_url"]?.jsonPrimitive?.contentOrNull
            ?: obj["namespace"]?.jsonObject?.get("avatar_url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val stars = obj["star_count"]?.jsonPrimitive?.intOrNull ?: 0
        val topics = obj["topics"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            ?.take(5)
            .orEmpty()

        return FetchedMetadata(
            normalizedUrl = url,
            name = name.ifBlank { path.last() },
            description = description,
            iconUrl = avatar,
            source = AppSource.GITLAB,
            tags = topics,
            stars = stars,
            note = "Fetched from GitLab API"
        )
    }

    private fun fetchCodeberg(uri: Uri, url: String): FetchedMetadata {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        if (segments.size < 2) {
            return fetchGeneric(uri, url).copy(source = AppSource.CODEBERG)
        }
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")
        val body = executeGet("https://codeberg.org/api/v1/repos/$owner/$repo")
            ?: throw IllegalStateException("Codeberg API could not load $owner/$repo")

        val obj = json.parseToJsonElement(body).jsonObject
        val name = obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val description = obj["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val avatar = obj["avatar_url"]?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }
            ?: obj["owner"]?.jsonObject?.get("avatar_url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val stars = obj["stars_count"]?.jsonPrimitive?.intOrNull ?: 0
        val topics = obj["topics"]?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
            ?.take(5)
            .orEmpty()

        var latestVersion = ""
        var apkSizeBytes = 0L
        runCatching {
            val relBody = executeGet("https://codeberg.org/api/v1/repos/$owner/$repo/releases/latest")
            relBody?.let {
                val relObj = json.parseToJsonElement(it).jsonObject
                latestVersion = relObj["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v").orEmpty()
                apkSizeBytes = relObj["assets"]?.jsonArray.orEmpty().firstNotNullOfOrNull { el ->
                    val a = el.jsonObject
                    val n = a["name"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase()
                    val sz = a["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    if (n.endsWith(".apk") && sz > 0L) sz else null
                } ?: 0L
            }
        }

        return FetchedMetadata(
            normalizedUrl = "https://codeberg.org/$owner/$repo",
            name = name.ifBlank { repo },
            description = description,
            iconUrl = avatar,
            source = AppSource.CODEBERG,
            tags = topics,
            stars = stars,
            latestVersion = latestVersion,
            apkSizeBytes = apkSizeBytes,
            note = "Fetched from Codeberg API"
        )
    }

    private fun fetchFDroid(uri: Uri, url: String): FetchedMetadata {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        val pkgIdx = segments.indexOf("packages")
        val pkgId = if (pkgIdx != -1 && pkgIdx + 1 < segments.size) {
            segments[pkgIdx + 1].trimEnd('/')
        } else {
            return fetchGeneric(uri, url).copy(source = AppSource.FDROID)
        }

        val fallbackName = pkgId.substringAfterLast('.')
            .replaceFirstChar { it.uppercaseChar() }
        val iconUrl = "https://f-droid.org/repo/icons-640/$pkgId.png"

        var latestVersion = ""
        var apkSizeBytes = 0L
        runCatching {
            val apiBody = executeGet("https://f-droid.org/api/v1/packages/$pkgId")
            if (apiBody != null) {
                val obj = json.parseToJsonElement(apiBody).jsonObject
                val suggestedCode = obj["suggestedVersionCode"]?.jsonPrimitive?.intOrNull
                val packages = obj["packages"]?.jsonArray
                if (packages != null && packages.isNotEmpty()) {
                    val matched = packages.firstOrNull {
                        suggestedCode != null && it.jsonObject["versionCode"]?.jsonPrimitive?.intOrNull == suggestedCode
                    } ?: packages.first()
                    latestVersion = matched.jsonObject["versionName"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val vCode = matched.jsonObject["versionCode"]?.jsonPrimitive?.intOrNull
                    if (vCode != null) {
                        apkSizeBytes = executeHeadContentLength("https://f-droid.org/repo/${pkgId}_${vCode}.apk")
                    }
                }
            }
        }

        var name = fallbackName
        var description = ""
        var resolvedIcon = iconUrl
        var license = ""

        runCatching {
            val html = executeGet("https://f-droid.org/en/packages/$pkgId/")
            if (html != null) {
                extractMeta(html, "property", "og:title")?.let { if (it.isNotBlank()) name = it }
                extractBetween(html, "<h3 class=\"package-name\">", "</h3>")?.let {
                    val clean = stripHtml(it)
                    if (clean.isNotBlank()) name = clean
                }
                extractBetween(html, "<div class=\"package-summary\">", "</div>")?.let {
                    description = stripHtml(it)
                }
                if (description.isBlank()) {
                    description = extractMeta(html, "name", "description")
                        ?: extractMeta(html, "property", "og:description")
                        ?: ""
                }
                extractMeta(html, "property", "og:image")?.let {
                    if (it.startsWith("http")) resolvedIcon = it
                }
                Regex("License:\\s*<a[^>]*>([^<]+)</a>", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)?.let {
                        license = dev.fossvault.app.ui.components.shortLicense(stripHtml(it))
                    }
            }
        }

        return FetchedMetadata(
            normalizedUrl = "https://f-droid.org/packages/$pkgId/",
            name = name.ifBlank { fallbackName },
            description = description,
            iconUrl = resolvedIcon,
            source = AppSource.FDROID,
            license = license,
            latestVersion = latestVersion,
            apkSizeBytes = apkSizeBytes,
            note = if (description.isNotBlank()) "Fetched from F-Droid" else "F-Droid package detected — add description manually if needed"
        )
    }

    private fun fetchIzzyOnDroid(uri: Uri, url: String): FetchedMetadata {
        val pkgId = uri.pathSegments.lastOrNull().orEmpty()
        val html = runCatching { executeGet(url) }.getOrNull()
        val title = html?.let {
            extractMeta(it, "property", "og:title") ?: extractTitle(it)
        }.orEmpty().ifBlank { pkgId.substringAfterLast('.').replaceFirstChar { it.uppercase() } }
        val desc = html?.let {
            extractMeta(it, "name", "description") ?: extractMeta(it, "property", "og:description")
        }.orEmpty()
        val icon = html?.let { extractMeta(it, "property", "og:image") }
            ?.takeIf { it.startsWith("http") }
            ?: "https://www.google.com/s2/favicons?domain=apt.izzysoft.de&sz=128"

        return FetchedMetadata(
            normalizedUrl = url,
            name = title,
            description = desc,
            iconUrl = icon,
            source = AppSource.IZZYONDROID,
            note = "Fetched from IzzyOnDroid"
        )
    }

    private fun fetchGeneric(uri: Uri, url: String): FetchedMetadata {
        val host = uri.host?.removePrefix("www.").orEmpty()
        val fallbackName = host.substringBefore('.').replaceFirstChar { it.uppercase() }
        val html = runCatching { executeGet(url) }.getOrNull()

        val title = html?.let {
            extractMeta(it, "property", "og:title") ?: extractTitle(it)
        }.orEmpty().ifBlank { fallbackName }

        val desc = html?.let {
            extractMeta(it, "property", "og:description")
                ?: extractMeta(it, "name", "description")
        }.orEmpty()

        val icon = html?.let {
            val ogImg = extractMeta(it, "property", "og:image")
            val linkIcon = extractLinkIcon(it)
            resolveRelativeUrl(uri, linkIcon ?: ogImg)
        } ?: "https://www.google.com/s2/favicons?domain=$host&sz=128"

        return FetchedMetadata(
            normalizedUrl = url,
            name = title,
            description = desc,
            iconUrl = icon,
            source = AppSource.fromUrl(url),
            note = if (html != null) "Fetched page metadata" else "Could not reach page — filled hostname fallback"
        )
    }

    private fun executeGet(url: String, accept: String? = null): String? {
        val builder = Request.Builder()
            .url(url)
            .header("User-Agent", "FOSSVault-Android/1.0 (https://fossvault.dev)")
        if (accept != null) {
            builder.header("Accept", accept)
        }
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    private fun executeHeadContentLength(url: String): Long = runCatching {
        val req = Request.Builder()
            .url(url)
            .head()
            .header("User-Agent", "FOSSVault-Android/2.4")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) 0L
            else resp.header("Content-Length")?.toLongOrNull() ?: 0L
        }
    }.getOrDefault(0L)

    private fun extractMeta(html: String, attr: String, value: String): String? {
        val p1 = Pattern.compile(
            "<meta[^>]*$attr=[\"']${Pattern.quote(value)}[\"'][^>]*content=[\"']([^\"']*)[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE
        )
        val m1 = p1.matcher(html)
        if (m1.find()) return decodeHtmlEntities(m1.group(1).orEmpty().trim())

        val p2 = Pattern.compile(
            "<meta[^>]*content=[\"']([^\"']*)[\"'][^>]*$attr=[\"']${Pattern.quote(value)}[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE
        )
        val m2 = p2.matcher(html)
        if (m2.find()) return decodeHtmlEntities(m2.group(1).orEmpty().trim())
        return null
    }

    private fun extractTitle(html: String): String? {
        val m = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
            .matcher(html)
        return if (m.find()) decodeHtmlEntities(stripHtml(m.group(1).orEmpty())) else null
    }

    private fun extractLinkIcon(html: String): String? {
        val m = Pattern.compile(
            "<link[^>]*rel=[\"'](?:apple-touch-icon|shortcut icon|icon)[\"'][^>]*href=[\"']([^\"']+)[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE
        ).matcher(html)
        return if (m.find()) m.group(1)?.trim() else null
    }

    private fun extractBetween(html: String, start: String, end: String): String? {
        val sIdx = html.indexOf(start, ignoreCase = true)
        if (sIdx == -1) return null
        val contentStart = sIdx + start.length
        val eIdx = html.indexOf(end, contentStart, ignoreCase = true)
        if (eIdx == -1) return null
        return html.substring(contentStart, eIdx)
    }

    private fun resolveRelativeUrl(base: Uri, candidate: String?): String? {
        if (candidate.isNullOrBlank()) return null
        if (candidate.startsWith("http://") || candidate.startsWith("https://")) return candidate
        if (candidate.startsWith("//")) return "${base.scheme ?: "https"}:$candidate"
        val origin = "${base.scheme ?: "https"}://${base.host}"
        return if (candidate.startsWith("/")) "$origin$candidate" else "$origin/$candidate"
    }

    private fun stripHtml(raw: String): String =
        decodeHtmlEntities(raw.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim())

    private fun decodeHtmlEntities(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&#x27;", "'")
        .replace("&nbsp;", " ")
        .trim()
}
