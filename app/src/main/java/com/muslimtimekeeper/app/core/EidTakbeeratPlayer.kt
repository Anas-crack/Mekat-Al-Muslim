package com.muslimtimekeeper.app.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/**
 * Real Eid Takbeerat Audio Player (v5.7.3):
 * - Primary: Dynamically resolves the direct MP3 from MakkahLive (fast Cloudflare CDN, works reliably on Egyptian Wi-Fi).
 * - Secondary: Verified public-domain Eid Takbeerat MP3 archives with proper RFC-safe redirect URL encoding.
 * - Tertiary: Direct MediaPlayer HTTP streaming fallback if disk caching is interrupted.
 * - Caches locally in filesDir so all subsequent plays work instantaneously offline with seamless looping.
 */
object EidTakbeeratPlayer {

    private const val MAKKAH_LIVE_PAGE = "https://makkahlive.net/en/audio/eid-takbeer"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    private val fallbackDirectUrls = listOf(
        // Sheikh Yusuf Othman Al-Kurdi — Crisp, melodious Eid Takbeerat (~786 KB)
        "https://archive.org/download/20240119_20240119_2359/401%20%D8%A5%D8%A8%D8%AF%D8%A7%D8%B9%20%D9%81%D9%8A%20%D8%AA%D9%83%D8%A8%D9%8A%D8%B1%D8%A7%D8%AA%20%D8%A7%D9%84%D8%B9%D9%8A%D8%AF%20%D8%A8%D8%B5%D9%88%D8%AA%20%D9%8A%D9%88%D8%B3%D9%81%20%D8%B9%D8%AB%D9%85%D8%A7%D9%86.mp3",
        // Reciter Muhammad Al-Ghazali — Eid Takbeerat
        "https://archive.org/download/20240216_20240216_1434/402%202%20-%20%D8%AA%D9%83%D8%A8%D9%8A%D8%B1%D8%A7%D8%AA%20%D8%A7%D9%84%D8%B9%D9%8A%D8%AF.mp3"
    )

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mediaPlayer: MediaPlayer? = null

    var isPlaying by mutableStateOf(false)
        private set

    var isLoading by mutableStateOf(false)
        private set

    private fun cacheFile(context: Context): File {
        val dir = File(context.filesDir, "prayer_audio")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "eid_takbeerat_v2.mp3")
    }

    fun isCached(context: Context): Boolean {
        val f = cacheFile(context)
        return f.exists() && f.length() > 16_384L
    }

    fun toggle(context: Context, isArabic: Boolean = true) {
        if (isLoading) return
        if (isPlaying) {
            stop()
            return
        }

        val appCtx = context.applicationContext
        val localFile = cacheFile(appCtx)
        if (localFile.exists() && localFile.length() > 16_384L) {
            playLocalFile(appCtx, localFile, isArabic)
            return
        }

        isLoading = true
        Thread {
            val dynamicCandidates = buildCandidateUrlList()
            val downloaded = downloadFromList(dynamicCandidates, localFile)
            if (downloaded && localFile.exists() && localFile.length() > 16_384L) {
                mainHandler.post {
                    isLoading = false
                    playLocalFile(appCtx, localFile, isArabic)
                }
            } else {
                // Fallback: try direct MediaPlayer streaming on the first resolved candidate URL
                val streamUrl = dynamicCandidates.firstOrNull()
                if (!streamUrl.isNullOrBlank()) {
                    mainHandler.post {
                        playStreamFallback(appCtx, streamUrl, isArabic)
                    }
                } else {
                    mainHandler.post {
                        isLoading = false
                        Toast.makeText(
                            appCtx,
                            if (isArabic) "تعذّر تحميل صوت تكبيرات العيد، تأكد من اتصال الإنترنت وحاول مرة أخرى"
                            else "Could not download Eid Takbeerat audio. Please check your connection and retry.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }.start()
    }

    fun stop() {
        try {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        } catch (_: Throwable) {
        } finally {
            mediaPlayer = null
            isPlaying = false
        }
    }

    private fun playLocalFile(context: Context, file: File, isArabic: Boolean) {
        stop()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = true
                setOnErrorListener { _, _, _ ->
                    stop()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
            isPlaying = true
        } catch (_: Throwable) {
            try { file.delete() } catch (_: Throwable) {}
            stop()
            Toast.makeText(
                context,
                if (isArabic) "تعذّر تشغيل الصوت، اضغط مرة أخرى لإعادة المحاولة"
                else "Could not play audio, tap again to retry",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun playStreamFallback(context: Context, url: String, isArabic: Boolean) {
        stop()
        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(url)
                isLooping = true
                setOnPreparedListener { player ->
                    EidTakbeeratPlayer.isLoading = false
                    EidTakbeeratPlayer.isPlaying = true
                    player.start()
                }
                setOnErrorListener { _, _, _ ->
                    EidTakbeeratPlayer.isLoading = false
                    EidTakbeeratPlayer.stop()
                    Toast.makeText(
                        context,
                        if (isArabic) "تعذّر تحميل صوت تكبيرات العيد، حاول مرة أخرى بعد لحظة"
                        else "Could not load Eid Takbeerat audio, please try again shortly",
                        Toast.LENGTH_LONG
                    ).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (_: Throwable) {
            isLoading = false
            stop()
            Toast.makeText(
                context,
                if (isArabic) "تعذّر تحميل صوت تكبيرات العيد، حاول مرة أخرى بعد لحظة"
                else "Could not load Eid Takbeerat audio, please try again shortly",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * Resolves fast Cloudflare-hosted direct MP3 links from MakkahLive first,
     * followed by verified public archive mirrors.
     */
    private fun buildCandidateUrlList(): List<String> {
        val list = mutableListOf<String>()
        try {
            val extracted = extractMp3UrlsFromPage(MAKKAH_LIVE_PAGE)
            list.addAll(extracted)
        } catch (_: Throwable) {
        }
        list.addAll(fallbackDirectUrls)
        return list.distinct()
    }

    private fun extractMp3UrlsFromPage(pageUrl: String): List<String> {
        val results = mutableListOf<String>()
        val conn = (URL(pageUrl).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 10_000
            readTimeout = 12_000
            setRequestProperty("User-Agent", USER_AGENT)
            setRequestProperty("Accept", "text/html,application/xhtml+xml,*/*")
        }
        try {
            if (conn.responseCode !in 200..299) return results
            val html = conn.inputStream.bufferedReader().use { it.readText() }
            val regex = Regex("""(?:src|href)\s*=\s*["']([^"']+\.mp3(?:\?[^"']*)?)["']""", RegexOption.IGNORE_CASE)
            val base = URL(pageUrl)
            for (m in regex.findAll(html)) {
                val raw = m.groupValues[1].trim()
                if (raw.isNotEmpty()) {
                    val resolved = resolveSafeUrl(base, raw)
                    if (resolved != null) results.add(resolved)
                }
            }
            // Also match bare https://...mp3 in inline scripts/JSON
            val bareRegex = Regex("""https?://[^\s"'<>\\]+\.mp3(?:\?[^\s"'<>\\]*)?""", RegexOption.IGNORE_CASE)
            for (m in bareRegex.findAll(html)) {
                val candidate = m.value.trim()
                if (candidate.isNotEmpty()) results.add(candidate)
            }
        } finally {
            conn.disconnect()
        }
        return results.distinct()
    }

    private fun resolveSafeUrl(base: URL, location: String): String? {
        return try {
            val cleaned = location.trim().replace(" ", "%20")
            val resolved = URL(base, cleaned)
            URI(
                resolved.protocol,
                resolved.userInfo,
                resolved.host,
                resolved.port,
                resolved.path,
                resolved.query,
                resolved.ref
            ).toASCIIString()
        } catch (_: Throwable) {
            try {
                URL(base, location.trim().replace(" ", "%20")).toString()
            } catch (_: Throwable) {
                null
            }
        }
    }

    private fun downloadFromList(urls: List<String>, destFile: File): Boolean {
        val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
        for (rawUrl in urls) {
            try {
                if (tmpFile.exists()) tmpFile.delete()
                if (downloadSingleUrl(rawUrl, tmpFile) && tmpFile.length() > 16_384L) {
                    if (destFile.exists()) destFile.delete()
                    if (tmpFile.renameTo(destFile)) return true
                }
            } catch (_: Throwable) {
                try { tmpFile.delete() } catch (_: Throwable) {}
            }
        }
        return false
    }

    private fun downloadSingleUrl(startUrl: String, outFile: File): Boolean {
        var currentUrl = startUrl
        var redirects = 0
        while (redirects < 8) {
            val urlObj = URL(currentUrl)
            val conn = (urlObj.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "audio/mpeg, audio/*, */*")
                setRequestProperty("Referer", MAKKAH_LIVE_PAGE)
            }
            try {
                val code = conn.responseCode
                if (code in 301..303 || code == 307 || code == 308) {
                    val loc = conn.getHeaderField("Location") ?: return false
                    currentUrl = resolveSafeUrl(urlObj, loc) ?: return false
                    redirects++
                    continue
                }
                if (code !in 200..299) return false
                val cType = (conn.contentType ?: "").lowercase()
                if (cType.contains("text/html")) return false

                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { output ->
                        val buf = ByteArray(16_384)
                        var read: Int
                        while (input.read(buf).also { read = it } != -1) {
                            output.write(buf, 0, read)
                        }
                    }
                }
                return true
            } finally {
                conn.disconnect()
            }
        }
        return false
    }
}
