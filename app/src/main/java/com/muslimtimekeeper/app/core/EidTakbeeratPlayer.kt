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
import java.net.URL

/**
 * Real Eid Takbeerat Audio Player (v5.7.1):
 * - Downloads a high-quality Eid Takbeerat MP3 once from verified public-domain archives
 *   (handling HTTP 301/302/307/308 redirects automatically) and caches it locally in filesDir.
 * - Plays immediately offline on all subsequent taps with seamless looping.
 * - Exposes reactive Compose state (`isPlaying`, `isLoading`, `isCached`) for Home UI sync.
 */
object EidTakbeeratPlayer {

    private val candidateUrls = listOf(
        // 1. Sheikh Yusuf Othman Al-Kurdi — Crisp, melodious Eid Takbeerat (~786 KB, fast download, loops seamlessly)
        "https://archive.org/download/20240119_20240119_2359/401%20%D8%A5%D8%A8%D8%AF%D8%A7%D8%B9%20%D9%81%D9%8A%20%D8%AA%D9%83%D8%A8%D9%8A%D8%B1%D8%A7%D8%AA%20%D8%A7%D9%84%D8%B9%D9%8A%D8%AF%20%D8%A8%D8%B5%D9%88%D8%AA%20%D9%8A%D9%88%D8%B3%D9%81%20%D8%B9%D8%AB%D9%85%D8%A7%D9%86.mp3",
        // 2. Fallback: Reciter Muhammad Al-Ghazali — Eid Takbeerat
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
        return File(dir, "eid_takbeerat_v1.mp3")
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
            val ok = downloadWithFallback(localFile)
            mainHandler.post {
                isLoading = false
                if (ok && localFile.exists() && localFile.length() > 16_384L) {
                    playLocalFile(appCtx, localFile, isArabic)
                } else {
                    Toast.makeText(
                        appCtx,
                        if (isArabic) "تأكد من اتصال الإنترنت لتحميل صوت تكبيرات العيد أول مرة"
                        else "Please connect to the internet to download Eid Takbeerat audio",
                        Toast.LENGTH_LONG
                    ).show()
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
            // If cached file was somehow corrupted, delete it so next tap re-downloads cleanly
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

    private fun downloadWithFallback(destFile: File): Boolean {
        val tmpFile = File(destFile.parentFile, "${destFile.name}.tmp")
        for (rawUrl in candidateUrls) {
            try {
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
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = false
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android; MiqatAlMuslim)")
            }
            try {
                val code = conn.responseCode
                if (code in 301..303 || code == 307 || code == 308) {
                    val loc = conn.getHeaderField("Location") ?: return false
                    currentUrl = URL(URL(currentUrl), loc).toString()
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
