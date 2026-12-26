package dev.fossvault.app.data.network

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import dev.fossvault.app.data.model.AppEntry
import dev.fossvault.app.data.model.AppSource
import dev.fossvault.app.data.model.DownloadedFile
import dev.fossvault.app.data.model.VaultSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.OutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class ReleaseAsset(
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long = 0L,
    val version: String = ""
)

class AppDownloader {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Resolves available APK release assets for a stored app entry, attaching user-configured
     * personal access tokens when required for GitHub, GitLab, or Codeberg.
     */
    suspend fun resolveApkAssets(
        entry: AppEntry,
        settings: VaultSettings
    ): Result<List<ReleaseAsset>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = entry.url.trim()
            if (url.lowercase().endsWith(".apk")) {
                val fileName = Uri.parse(url).lastPathSegment?.takeIf { it.isNotBlank() }
                    ?: "${entry.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")}.apk"
                return@runCatching listOf(ReleaseAsset(fileName, url, 0L, entry.latestVersion))
            }

            val uri = Uri.parse(url)
            val host = uri.host?.lowercase().orEmpty()
            when {
                host.contains("github.com") -> resolveGitHubAssets(uri, settings.githubToken)
                host.contains("f-droid.org") -> resolveFDroidAsset(uri)
                host.contains("gitlab.com") -> resolveGitLabAssets(uri, settings.gitlabToken)
                host.contains("codeberg.org") -> resolveCodebergAssets(uri, settings.codebergToken)
                else -> throw IllegalStateException("Direct APK download isn't supported for this host yet. Use OPEN to visit the page.")
            }
        }
    }

    private fun resolveGitHubAssets(uri: Uri, token: String): List<ReleaseAsset> {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        if (segments.size < 2) throw IllegalArgumentException("Invalid GitHub repository URL")
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")

        val req = Request.Builder()
            .url("https://api.github.com/repos/$owner/$repo/releases/latest")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "FOSSVault-Android/2.4")
            .apply {
                if (token.isNotBlank()) header("Authorization", "Bearer ${token.trim()}")
            }
            .build()

        client.newCall(req).execute().use { resp ->
            if (resp.code == 401 || resp.code == 403) {
                throw IllegalStateException("GitHub API denied access (HTTP ${resp.code}). Add a GitHub token in Downloads Settings.")
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("No latest release found on GitHub (HTTP ${resp.code})")
            }
            val body = resp.body?.string() ?: throw IllegalStateException("Empty GitHub response")
            val obj = json.parseToJsonElement(body).jsonObject
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v").orEmpty()
            val assets = obj["assets"]?.jsonArray.orEmpty().mapNotNull { el ->
                val a = el.jsonObject
                val name = a["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val dl = a["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val size = a["size"]?.jsonPrimitive?.longOrNull ?: 0L
                if (name.lowercase().endsWith(".apk") && dl.isNotBlank()) {
                    ReleaseAsset(name = name, downloadUrl = dl, sizeBytes = size, version = tag)
                } else null
            }
            if (assets.isEmpty()) {
                throw IllegalStateException("Latest GitHub release ($tag) contains no .apk files")
            }
            return assets.sortedByDescending { asset ->
                val n = asset.name.lowercase()
                when {
                    n.contains("arm64") -> 3
                    n.contains("universal") -> 2
                    !n.contains("armeabi") && !n.contains("x86") -> 1
                    else -> 0
                }
            }
        }
    }

    private fun resolveFDroidAsset(uri: Uri): List<ReleaseAsset> {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        val pkgIdx = segments.indexOf("packages")
        val pkgId = if (pkgIdx != -1 && pkgIdx + 1 < segments.size) {
            segments[pkgIdx + 1].trimEnd('/')
        } else {
            throw IllegalArgumentException("Could not parse F-Droid package ID from URL")
        }

        val req = Request.Builder()
            .url("https://f-droid.org/api/v1/packages/$pkgId")
            .header("User-Agent", "FOSSVault-Android/2.4")
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("F-Droid package API failed (HTTP ${resp.code})")
            }
            val body = resp.body?.string() ?: throw IllegalStateException("Empty F-Droid response")
            val obj = json.parseToJsonElement(body).jsonObject
            val suggestedCode = obj["suggestedVersionCode"]?.jsonPrimitive?.intOrNull
            val packages = obj["packages"]?.jsonArray.orEmpty()
            val chosen = packages.firstOrNull {
                suggestedCode != null && it.jsonObject["versionCode"]?.jsonPrimitive?.intOrNull == suggestedCode
            } ?: packages.firstOrNull()
                ?: throw IllegalStateException("No downloadable APK versions found on F-Droid")

            val versionCode = chosen.jsonObject["versionCode"]?.jsonPrimitive?.intOrNull
                ?: throw IllegalStateException("Missing versionCode in F-Droid metadata")
            val versionName = chosen.jsonObject["versionName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val fileName = "${pkgId}_${versionCode}.apk"
            return listOf(
                ReleaseAsset(
                    name = fileName,
                    downloadUrl = "https://f-droid.org/repo/$fileName",
                    version = versionName
                )
            )
        }
    }

    private fun resolveGitLabAssets(uri: Uri, token: String): List<ReleaseAsset> {
        val path = uri.pathSegments.filter { it.isNotBlank() }
        if (path.size < 2) throw IllegalArgumentException("Invalid GitLab project URL")
        val projectPath = path.takeWhile { it != "-" }.joinToString("/").removeSuffix(".git")
        val encoded = URLEncoder.encode(projectPath, "UTF-8")

        val req = Request.Builder()
            .url("https://gitlab.com/api/v4/projects/$encoded/releases")
            .header("User-Agent", "FOSSVault-Android/2.4")
            .apply {
                if (token.isNotBlank()) header("PRIVATE-TOKEN", token.trim())
            }
            .build()

        client.newCall(req).execute().use { resp ->
            if (resp.code == 401 || resp.code == 403) {
                throw IllegalStateException("GitLab denied access (HTTP ${resp.code}). Add a GitLab token in Downloads Settings.")
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("GitLab releases API failed (HTTP ${resp.code})")
            }
            val body = resp.body?.string() ?: throw IllegalStateException("Empty GitLab response")
            val releases = json.parseToJsonElement(body).jsonArray
            val latest = releases.firstOrNull()?.jsonObject
                ?: throw IllegalStateException("No releases found on GitLab")
            val tag = latest["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v").orEmpty()
            val links = latest["assets"]?.jsonObject?.get("links")?.jsonArray.orEmpty()
            val assets = links.mapNotNull { el ->
                val l = el.jsonObject
                val name = l["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val dl = l["direct_asset_url"]?.jsonPrimitive?.contentOrNull
                    ?: l["url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                if ((name.lowercase().endsWith(".apk") || dl.lowercase().contains(".apk")) && dl.isNotBlank()) {
                    ReleaseAsset(name = name.ifBlank { "$projectPath-$tag.apk" }, downloadUrl = dl, version = tag)
                } else null
            }
            if (assets.isEmpty()) throw IllegalStateException("Latest GitLab release contains no .apk assets")
            return assets
        }
    }

    private fun resolveCodebergAssets(uri: Uri, token: String): List<ReleaseAsset> {
        val segments = uri.pathSegments.filter { it.isNotBlank() }
        if (segments.size < 2) throw IllegalArgumentException("Invalid Codeberg repo URL")
        val owner = segments[0]
        val repo = segments[1].removeSuffix(".git")

        val req = Request.Builder()
            .url("https://codeberg.org/api/v1/repos/$owner/$repo/releases/latest")
            .header("User-Agent", "FOSSVault-Android/2.4")
            .apply {
                if (token.isNotBlank()) header("Authorization", "token ${token.trim()}")
            }
            .build()

        client.newCall(req).execute().use { resp ->
            if (resp.code == 401 || resp.code == 403) {
                throw IllegalStateException("Codeberg denied access (HTTP ${resp.code}). Add a Codeberg token in Downloads Settings.")
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("No latest release found on Codeberg (HTTP ${resp.code})")
            }
            val body = resp.body?.string() ?: throw IllegalStateException("Empty Codeberg response")
            val obj = json.parseToJsonElement(body).jsonObject
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull?.removePrefix("v").orEmpty()
            val assets = obj["assets"]?.jsonArray.orEmpty().mapNotNull { el ->
                val a = el.jsonObject
                val name = a["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val dl = a["browser_download_url"]?.jsonPrimitive?.contentOrNull.orEmpty()
                val size = a["size"]?.jsonPrimitive?.longOrNull ?: 0L
                if (name.lowercase().endsWith(".apk") && dl.isNotBlank()) {
                    ReleaseAsset(name = name, downloadUrl = dl, sizeBytes = size, version = tag)
                } else null
            }
            if (assets.isEmpty()) throw IllegalStateException("Latest Codeberg release ($tag) contains no .apk files")
            return assets
        }
    }

    /**
     * Streams an APK asset to either the user-selected SAF folder OR the public
     * Downloads/FOSSVault folder by default.
     */
    suspend fun downloadToStorage(
        context: Context,
        asset: ReleaseAsset,
        source: AppSource,
        settings: VaultSettings,
        onProgress: suspend (Int, Long) -> Unit
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        runCatching {
            val safeName = asset.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .let { if (it.lowercase().endsWith(".apk")) it else "$it.apk" }

            val reqBuilder = Request.Builder()
                .url(asset.downloadUrl)
                .header("User-Agent", "FOSSVault-Android/2.4")

            when (source) {
                AppSource.GITHUB -> if (settings.githubToken.isNotBlank()) {
                    reqBuilder.header("Authorization", "Bearer ${settings.githubToken.trim()}")
                }
                AppSource.GITLAB -> if (settings.gitlabToken.isNotBlank()) {
                    reqBuilder.header("PRIVATE-TOKEN", settings.gitlabToken.trim())
                }
                AppSource.CODEBERG -> if (settings.codebergToken.isNotBlank()) {
                    reqBuilder.header("Authorization", "token ${settings.codebergToken.trim()}")
                }
                else -> Unit
            }

            val destination = createDestination(context, safeName, settings.customDownloadTreeUri)
            var totalRead = 0L

            try {
                client.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("Download failed (HTTP ${resp.code})")
                    }
                    val body = resp.body ?: throw IllegalStateException("Empty download stream")
                    val contentLength = body.contentLength().takeIf { it > 0 } ?: asset.sizeBytes
                    val buffer = ByteArray(16 * 1024)
                    var lastReportedPct = -1

                    destination.outputStream.use { out ->
                        body.byteStream().use { input ->
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                out.write(buffer, 0, read)
                                totalRead += read
                                val pct = if (contentLength > 0) {
                                    ((totalRead * 100L) / contentLength).toInt().coerceIn(0, 99)
                                } else 0
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    onProgress(pct, totalRead)
                                }
                            }
                        }
                    }
                }
                onProgress(100, totalRead)
                destination.localUriString to totalRead
            } catch (e: Exception) {
                runCatching { deleteLocalFile(context, destination.localUriString) }
                throw e
            }
        }
    }

    private data class OutputDestination(val localUriString: String, val outputStream: OutputStream)

    private fun createDestination(
        context: Context,
        fileName: String,
        customTreeUriStr: String
    ): OutputDestination {
        // 1. Custom SAF folder chosen by user
        if (customTreeUriStr.isNotBlank()) {
            val treeUri = Uri.parse(customTreeUriStr)
            val docId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            val createdUri = DocumentsContract.createDocument(
                context.contentResolver,
                parentDocUri,
                "application/vnd.android.package-archive",
                fileName
            ) ?: throw IllegalStateException("Could not create file in custom download folder")
            val os = context.contentResolver.openOutputStream(createdUri)
                ?: throw IllegalStateException("Could not open output stream for custom folder")
            return OutputDestination(createdUri.toString(), os)
        }

        // 2. Default public Downloads/FOSSVault folder (Android 10+ MediaStore — zero permission needed!)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/vnd.android.package-archive")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FOSSVault")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Could not create entry in Downloads/FOSSVault")
            val os = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Could not open MediaStore stream")
            return OutputDestination(uri.toString(), os)
        }

        // 3. Fallback for Android 8–9
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "FOSSVault"
        ).apply { mkdirs() }
        val file = File(dir, fileName)
        return OutputDestination(Uri.fromFile(file).toString(), file.outputStream())
    }

    fun installApk(context: Context, item: DownloadedFile): Result<Unit> = runCatching {
        val rawUri = Uri.parse(item.localUri)
        val installUri = if (rawUri.scheme == "file") {
            val file = File(rawUri.path ?: error("Invalid file path"))
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        } else {
            rawUri
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(installUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun deleteLocalFile(context: Context, localUriStr: String) {
        if (localUriStr.isBlank()) return
        runCatching {
            val uri = Uri.parse(localUriStr)
            when (uri.scheme) {
                "file" -> File(uri.path.orEmpty()).delete()
                "content" -> {
                    if (DocumentsContract.isDocumentUri(context, uri)) {
                        DocumentsContract.deleteDocument(context.contentResolver, uri)
                    } else {
                        context.contentResolver.delete(uri, null, null)
                    }
                }
            }
        }
    }
}
