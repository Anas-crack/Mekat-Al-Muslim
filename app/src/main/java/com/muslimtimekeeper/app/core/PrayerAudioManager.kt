package com.muslimtimekeeper.app.core

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.muslimtimekeeper.app.R
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class PrayerAudioPreset(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val url: String? // null = built-in raw resource
)

object PrayerAudioManager {

    val adhanPresets: List<PrayerAudioPreset> = listOf(
        PrayerAudioPreset(
            id = "default",
            titleAr = "الأذان الافتراضي (المدمج)",
            titleEn = "Default Built-in Adhan",
            subtitleAr = "يعمل بدون إنترنت دائماً",
            subtitleEn = "Always works offline",
            url = null
        ),
        PrayerAudioPreset(
            id = "makkah",
            titleAr = "أذان المسجد الحرام (الشيخ علي ملا)",
            titleEn = "Makkah Grand Mosque (Ali Mulla)",
            subtitleAr = "التسجيل الأصلي • يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Authentic recording • Cached offline",
            url = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Ali_Ibn_Ahmad_Mala_1_-_Al_Haram_Al_Maki_%28%D8%B9%D9%84%D9%8A_%D8%A8%D9%86_%D8%A3%D8%AD%D9%85%D8%AF_%D9%85%D9%84%D8%A7_-_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D9%83%D9%8A%29.mp3"
        ),
        PrayerAudioPreset(
            id = "madinah",
            titleAr = "أذان المسجد النبوي الشريف",
            titleEn = "Madinah Prophet's Mosque",
            subtitleAr = "التسجيل الأصلي • يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Authentic recording • Cached offline",
            url = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Adhan_Al_Haram_Al_Madani_-_Al_Madinah_1_%28%D8%A3%D8%B0%D8%A7%D9%86_%D8%A7%D9%84%D8%AD%D8%B1%D9%85_%D8%A7%D9%84%D9%85%D8%AF%D9%86%D9%8A_-_%D8%A7%D9%84%D9%85%D8%AF%D9%8A%D9%86%D8%A9_%D8%A7%D9%84%D9%85%D9%86%D9%88%D8%B1%D8%A9%29.mp3"
        ),
        PrayerAudioPreset(
            id = "afasy",
            titleAr = "الشيخ مشاري راشد العفاسي",
            titleEn = "Sheikh Mishary Al-Afasy",
            subtitleAr = "التسجيل الأصلي • يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Authentic recording • Cached offline",
            url = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Mishary_Al_Afasy_-_HQ_%28%D9%85%D8%B4%D8%A7%D8%B1%D9%8A_%D8%A7%D9%84%D8%B9%D9%81%D8%A7%D8%B3%D9%8A%29.mp3"
        ),
        PrayerAudioPreset(
            id = "abdulbasit",
            titleAr = "الشيخ عبد الباسط عبد الصمد",
            titleEn = "Sheikh Abdul Basit Abdus-Samad",
            subtitleAr = "التسجيل الأصلي • يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Authentic recording • Cached offline",
            url = "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/Abdulbasit_Abdusamad_1_-_Egypt_%28%D8%B9%D8%A8%D8%AF_%D8%A7%D9%84%D8%A8%D8%A7%D8%B3%D8%B7_%D8%B9%D8%A8%D8%AF_%D8%A7%D9%84%D8%B5%D9%85%D8%AF_-_%D9%85%D8%B5%D8%B1%29.mp3"
        )
    )

    val iqamaPresets: List<PrayerAudioPreset> = listOf(
        PrayerAudioPreset(
            id = "default",
            titleAr = "الإقامة الافتراضية (الشيخ الحصري)",
            titleEn = "Default Built-in Iqama (El-Hosary)",
            subtitleAr = "تعمل بدون إنترنت دائماً",
            subtitleEn = "Always works offline",
            url = null
        ),
        PrayerAudioPreset(
            id = "makkah_iqama",
            titleAr = "إقامة المسجد الحرام",
            titleEn = "Makkah Haram Iqama",
            subtitleAr = "تُحمَّل مرة واحدة وتُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://archive.org/download/iqamah_athan/iqamah.mp3"
        ),
        PrayerAudioPreset(
            id = "madinah_iqama",
            titleAr = "إقامة المسجد النبوي",
            titleEn = "Madinah Mosque Iqama",
            subtitleAr = "تُحمَّل مرة واحدة وتُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://archive.org/download/AdzanAroundTheWorld/iqama.mp3"
        )
    )

    private fun audioDir(context: Context): File {
        val dir = File(context.filesDir, "prayer_audio")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun presetCacheFile(context: Context, presetId: String): File {
        return File(audioDir(context), "preset_v2_${presetId}.mp3")
    }

    fun currentLabel(store: PrefsStore, isIqama: Boolean): String {
        val ar = store.isArabic
        val mode = if (isIqama) store.iqamaAudioMode else store.adhanAudioMode
        if (mode == "custom_file") {
            val path = if (isIqama) store.iqamaCustomPath else store.adhanCustomPath
            val f = if (path.isNotBlank()) File(path) else null
            return if (f != null && f.exists() && f.length() > 1024L) {
                if (ar) "📂 ملف صوتي مخصص من الهاتف" else "📂 Custom Phone Audio File"
            } else {
                if (ar) "الصوت الافتراضي (المدمج)" else "Default Built-in Audio"
            }
        }
        val list = if (isIqama) iqamaPresets else adhanPresets
        val preset = list.firstOrNull { it.id == mode } ?: list.first()
        return if (ar) preset.titleAr else preset.titleEn
    }

    fun resolveAudioFile(context: Context, store: PrefsStore, isIqama: Boolean): File? {
        val mode = if (isIqama) store.iqamaAudioMode else store.adhanAudioMode
        if (mode == "default" || mode.isBlank()) return null
        if (mode == "custom_file") {
            val p = if (isIqama) store.iqamaCustomPath else store.adhanCustomPath
            if (p.isNotBlank()) {
                val f = File(p)
                if (f.exists() && f.length() > 1024L) return f
            }
            return null
        }
        val cached = presetCacheFile(context, mode)
        if (cached.exists() && cached.length() > 2048L) return cached
        return null
    }

    fun copyPickedAudioUri(context: Context, uri: Uri, isIqama: Boolean): String? {
        return try {
            val target = File(audioDir(context), if (isIqama) "custom_iqama_audio.mp3" else "custom_adhan_audio.mp3")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { out ->
                    input.copyTo(out)
                }
            } ?: return null
            if (target.exists() && target.length() > 1024L) target.absolutePath else null
        } catch (_: Exception) {
            null
        }
    }

    fun downloadPresetSync(context: Context, preset: PrayerAudioPreset): Boolean {
        val initialUrl = preset.url ?: return true
        val target = presetCacheFile(context, preset.id)
        if (target.exists() && target.length() > 4096L) return true
        val tmp = File(audioDir(context), "tmp_v2_${preset.id}.mp3")
        return try {
            var currentUrl = initialUrl
            var conn: HttpURLConnection? = null
            var hops = 0
            while (hops < 6) {
                conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 25_000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", "MiqatAlMuslim/5.4.8 (Android)")
                    setRequestProperty("Accept", "audio/mpeg, audio/*, */*")
                }
                val code = conn.responseCode
                if (code in 300..399) {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) return false
                    currentUrl = URL(URL(currentUrl), loc).toString()
                    hops++
                    continue
                }
                break
            }
            val finalConn = conn ?: return false
            if (finalConn.responseCode in 200..299) {
                finalConn.inputStream.use { input ->
                    FileOutputStream(tmp).use { out ->
                        input.copyTo(out)
                    }
                }
                finalConn.disconnect()
                if (tmp.exists() && tmp.length() > 4096L) {
                    if (target.exists()) target.delete()
                    tmp.renameTo(target)
                    true
                } else {
                    tmp.delete()
                    false
                }
            } else {
                finalConn.disconnect()
                false
            }
        } catch (_: Exception) {
            try { tmp.delete() } catch (_: Exception) { }
            false
        }
    }

    /**
     * Builds and prepares a MediaPlayer for the selected Adhan or Iqama audio,
     * with automatic guaranteed fallback to built-in R.raw.adhan / R.raw.iqama.
     */
    fun prepareMediaPlayer(
        context: Context,
        store: PrefsStore,
        isIqama: Boolean,
        usage: Int = AudioAttributes.USAGE_MEDIA
    ): MediaPlayer? {
        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val customFile = resolveAudioFile(context, store, isIqama)
        if (customFile != null) {
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(attrs)
                mp.setDataSource(customFile.absolutePath)
                mp.setVolume(1.0f, 1.0f)
                mp.prepare()
                return mp
            } catch (_: Exception) {
                // Fall through cleanly to built-in raw resource
            }
        }
        return try {
            val rawRes = if (isIqama) R.raw.iqama else R.raw.adhan
            val mp = MediaPlayer()
            mp.setAudioAttributes(attrs)
            val afd = context.resources.openRawResourceFd(rawRes)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.setVolume(1.0f, 1.0f)
            mp.prepare()
            mp
        } catch (_: Exception) {
            null
        }
    }
}
