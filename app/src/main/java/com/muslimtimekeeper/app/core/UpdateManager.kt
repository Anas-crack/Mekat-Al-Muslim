package com.muslimtimekeeper.app.core

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val versionTag: String,
    val apkDownloadUrl: String,
    val releaseNotes: String,
    val apkSizeBytes: Long = -1L
)

data class UpdateCheckResult(
    val release: ReleaseInfo?,
    val error: String? = null,
    val latestRemoteTag: String? = null
)

object UpdateManager {
    const val DEFAULT_REPO = "Anas-crack/Mekat-Al-Muslim"

    fun getCurrentVersionName(context: Context): String {
        return try {
            val pInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            pInfo.versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
    }

    private fun extractVersionNums(tag: String): List<Int> {
        val m = Regex("\\d+(?:\\.\\d+)*").find(tag) ?: return listOf(0)
        return m.value.split(".").map { it.toIntOrNull() ?: 0 }
    }

    private fun compareVersions(a: String, b: String): Int {
        val aParts = extractVersionNums(a)
        val bParts = extractVersionNums(b)
        val len = maxOf(aParts.size, bParts.size)
        for (i in 0 until len) {
            val av = aParts.getOrElse(i) { 0 }
            val bv = bParts.getOrElse(i) { 0 }
            if (av != bv) return av.compareTo(bv)
        }
        return 0
    }

    private fun extractCandidate(json: JSONObject): ReleaseInfo? {
        if (json.optBoolean("draft", false)) return null
        val tagName = json.optString("tag_name", "").trim()
        val relName = json.optString("name", "").trim()
        val bestTag = when {
            tagName.isNotEmpty() && extractVersionNums(tagName).any { it > 0 } -> tagName
            relName.isNotEmpty() && extractVersionNums(relName).any { it > 0 } -> relName
            else -> tagName.ifEmpty { relName }
        }
        if (bestTag.isEmpty()) return null
        val assets = json.optJSONArray("assets") ?: return null
        var apkUrl = ""
        var apkSize = -1L
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            val name = a.optString("name", "")
            if (name.endsWith(".apk", ignoreCase = true)) {
                apkUrl = a.optString("browser_download_url", "")
                val sz = a.optLong("size", -1L)
                if (sz > 0L) apkSize = sz
                break
            }
        }
        if (apkUrl.isEmpty()) return null
        return ReleaseInfo(bestTag, apkUrl, json.optString("body", ""), apkSize)
    }

    private fun fetchText(urlStr: String, acceptHeader: String = "application/vnd.github+json"): Pair<Int, String?> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                useCaches = false
                setRequestProperty("Accept", acceptHeader)
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "MuslimTimeKeeper-Android/5.4")
                connectTimeout = 9000
                readTimeout = 12000
            }
            val code = conn.responseCode
            val txt = if (code in 200..299) conn.inputStream.bufferedReader().readText() else null
            Pair(code, txt)
        } catch (e: Exception) {
            Pair(-1, e.message)
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    /**
     * Fast zero-rate-limit check using GitHub's /releases/latest HTTP 302 redirect,
     * enriched with exact APK asset URL + byte size from GitHub API or expanded_assets HTML.
     */
    private fun checkViaWebRedirect(cleanRepo: String): ReleaseInfo? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://github.com/$cleanRepo/releases/latest").openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", "MuslimTimeKeeper-Android/5.4")
                connectTimeout = 8000
                readTimeout = 8000
            }
            val code = conn.responseCode
            val loc = conn.getHeaderField("Location") ?: ""
            if (code in 300..399 && loc.contains("/releases/tag/")) {
                val tag = loc.substringAfter("/releases/tag/").substringBefore("?").trim()
                if (tag.isNotEmpty()) {
                    // Try tag API first to get exact browser_download_url, byte size & release notes
                    try {
                        val (apiCode, apiBody) = fetchText("https://api.github.com/repos/$cleanRepo/releases/tags/$tag")
                        if (apiCode == 200 && !apiBody.isNullOrBlank()) {
                            extractCandidate(JSONObject(apiBody))?.let { return it }
                        }
                    } catch (_: Exception) { }

                    // Fallback: parse expanded_assets HTML with text/html Accept header
                    var apkUrl = "https://github.com/$cleanRepo/releases/download/$tag/app-release.apk"
                    try {
                        val (_, assetsHtml) = fetchText(
                            "https://github.com/$cleanRepo/releases/expanded_assets/$tag",
                            acceptHeader = "text/html,application/xhtml+xml,*/*"
                        )
                        if (!assetsHtml.isNullOrBlank()) {
                            val m = Regex("href=\"(/[^\"]+\\.apk)\"").find(assetsHtml)
                            if (m != null) {
                                apkUrl = "https://github.com" + m.groupValues[1]
                            }
                        }
                    } catch (_: Exception) { }
                    ReleaseInfo(tag, apkUrl, "", -1L)
                } else null
            } else null
        } catch (_: Exception) {
            null
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
    }

    fun checkLatestReleaseDetailed(context: Context, ownerRepo: String): UpdateCheckResult {
        val cleanRepo = ownerRepo.trim()
            .ifBlank { DEFAULT_REPO }
            .removePrefix("https://github.com/")
            .removePrefix("http://github.com/")
            .trim('/')
        if (!cleanRepo.contains("/")) return UpdateCheckResult(null, "Invalid repository name")
        val current = getCurrentVersionName(context)

        // 1. Fast zero-rate-limit Web Redirect probe (< 1s!)
        val webLatest = checkViaWebRedirect(cleanRepo)
        if (webLatest != null) {
            return if (compareVersions(webLatest.versionTag, current) > 0) {
                UpdateCheckResult(webLatest, null, webLatest.versionTag)
            } else {
                UpdateCheckResult(null, null, webLatest.versionTag)
            }
        }

        // 2. Fallback to GitHub API /releases/latest + /releases
        val candidates = mutableListOf<ReleaseInfo>()
        val (code1, body1) = fetchText("https://api.github.com/repos/$cleanRepo/releases/latest")
        if (code1 == 200 && body1 != null) {
            try { extractCandidate(JSONObject(body1))?.let { candidates.add(it) } } catch (_: Exception) { }
        }
        if (candidates.isEmpty()) {
            val (codeList, bodyList) = fetchText("https://api.github.com/repos/$cleanRepo/releases?per_page=8")
            if (codeList == 200 && bodyList != null) {
                try {
                    val arr = JSONArray(bodyList)
                    for (i in 0 until arr.length()) {
                        extractCandidate(arr.getJSONObject(i))?.let { candidates.add(it) }
                    }
                } catch (_: Exception) { }
            } else if (code1 != 200) {
                return UpdateCheckResult(null, if (code1 == -1) "No internet connection" else "GitHub HTTP $code1")
            }
        }

        if (candidates.isEmpty()) return UpdateCheckResult(null, null, null)
        val highest = candidates.maxWithOrNull { a, b -> compareVersions(a.versionTag, b.versionTag) }!!
        return if (compareVersions(highest.versionTag, current) > 0) {
            UpdateCheckResult(highest, null, highest.versionTag)
        } else {
            UpdateCheckResult(null, null, highest.versionTag)
        }
    }

    fun checkLatestRelease(context: Context, ownerRepo: String): ReleaseInfo? {
        return checkLatestReleaseDetailed(context, ownerRepo).release
    }

    private fun openWithRedirects(startUrl: String): HttpURLConnection {
        var currentUrl = startUrl
        for (hop in 0..9) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                useCaches = false
                setRequestProperty("User-Agent", "MuslimTimeKeeper-Android/5.4")
                setRequestProperty("Accept", "application/octet-stream, */*")
                setRequestProperty("Accept-Encoding", "identity")
                setRequestProperty("Connection", "keep-alive")
                connectTimeout = 20000
                readTimeout = 120000
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw Exception("Empty redirect")
                currentUrl = URL(URL(currentUrl), loc).toString()
                continue
            }
            return conn
        }
        throw Exception("Too many redirects")
    }

    fun needsInstallPermission(context: Context): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()
    }

    fun openInstallPermissionSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val i = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(i)
        }
    }

    fun downloadAndInstallApk(
        context: Context,
        apkUrl: String,
        expectedTotalBytes: Long = -1L,
        cancelCheck: (() -> Boolean)? = null,
        onProgress: ((downloadedBytes: Long, totalBytes: Long, speedBytesPerSec: Long) -> Unit)? = null
    ): Pair<Boolean, String?> {
        return try {
            // Clean up any stale cached APKs to avoid lock/parse conflicts
            try {
                context.cacheDir.listFiles()?.forEach { f ->
                    if (f.isFile && f.name.endsWith(".apk", ignoreCase = true)) {
                        f.delete()
                    }
                }
            } catch (_: Exception) { }

            val outFile = File(context.cacheDir, "miqat_update_${System.currentTimeMillis()}.apk")
            val conn = openWithRedirects(apkUrl)
            if (conn.responseCode !in 200..299) {
                val c = conn.responseCode
                conn.disconnect()
                return Pair(false, "HTTP $c")
            }
            val headerTotal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                conn.contentLengthLong
            } else {
                conn.contentLength.toLong()
            }
            val totalBytes = when {
                headerTotal > 0L -> headerTotal
                expectedTotalBytes > 0L -> expectedTotalBytes
                else -> -1L
            }
            onProgress?.invoke(0L, totalBytes, 0L)
            val startMs = System.currentTimeMillis()
            var lastEmitMs = startMs
            var lastEmitBytes = 0L
            var smoothedSpeed = 0L
            var downloaded = 0L
            val buf = ByteArray(64 * 1024)
            BufferedInputStream(conn.inputStream, 64 * 1024).use { input ->
                BufferedOutputStream(FileOutputStream(outFile), 64 * 1024).use { output ->
                    while (true) {
                        if (cancelCheck?.invoke() == true) {
                            try { conn.disconnect() } catch (_: Exception) { }
                            try { outFile.delete() } catch (_: Exception) { }
                            return Pair(false, "Cancelled")
                        }
                        val read = input.read(buf)
                        if (read == -1) break
                        output.write(buf, 0, read)
                        downloaded += read
                        val now = System.currentTimeMillis()
                        val dtMs = now - lastEmitMs
                        if (dtMs >= 120L) {
                            val instSpeed = (((downloaded - lastEmitBytes) * 1000.0) / dtMs.coerceAtLeast(1L)).toLong()
                            val avgSec = ((now - startMs).coerceAtLeast(150L)) / 1000.0
                            val avgSpeed = (downloaded / avgSec).toLong()
                            smoothedSpeed = if (smoothedSpeed <= 0L) {
                                maxOf(instSpeed, avgSpeed, 1L)
                            } else {
                                ((smoothedSpeed * 0.45) + (instSpeed * 0.40) + (avgSpeed * 0.15)).toLong().coerceAtLeast(1L)
                            }
                            onProgress?.invoke(downloaded, totalBytes, smoothedSpeed)
                            lastEmitMs = now
                            lastEmitBytes = downloaded
                        }
                    }
                    output.flush()
                }
            }
            val finalTotal = if (totalBytes > 0L) totalBytes else downloaded
            val totalSec = ((System.currentTimeMillis() - startMs).coerceAtLeast(150L)) / 1000.0
            onProgress?.invoke(downloaded, finalTotal, (downloaded / totalSec).toLong().coerceAtLeast(1L))
            conn.disconnect()

            val isValidApk = outFile.exists() && outFile.length() >= 200_000L && run {
                try {
                    val hdr = ByteArray(2)
                    outFile.inputStream().use { it.read(hdr) }
                    hdr[0] == 'P'.code.toByte() && hdr[1] == 'K'.code.toByte()
                } catch (_: Exception) { false }
            }
            if (!isValidApk) {
                try {
                    val bIntent = Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(bIntent)
                    return Pair(true, null)
                } catch (_: Exception) {
                    return Pair(false, "Downloaded file invalid (${outFile.length()} bytes)")
                }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                clipData = ClipData.newRawUri("", uri)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            Pair(true, null)
        } catch (e: Exception) {
            Pair(false, e.message ?: "Install error")
        }
    }
}
