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
            subtitleAr = "يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://www.islamcan.com/audio/adhan/azan1.mp3"
        ),
        PrayerAudioPreset(
            id = "madinah",
            titleAr = "أذان المسجد النبوي الشريف",
            titleEn = "Madinah Prophet's Mosque",
            subtitleAr = "يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://www.islamcan.com/audio/adhan/azan2.mp3"
        ),
        PrayerAudioPreset(
            id = "afasy",
            titleAr = "الشيخ مشاري راشد العفاسي",
            titleEn = "Sheikh Mishary Al-Afasy",
            subtitleAr = "يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://www.islamcan.com/audio/adhan/azan15.mp3"
        ),
        PrayerAudioPreset(
            id = "abdulbasit",
            titleAr = "الشيخ عبد الباسط عبد الصمد",
            titleEn = "Sheikh Abdul Basit",
            subtitleAr = "يُحمَّل مرة واحدة ويُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://www.islamcan.com/audio/adhan/azan6.mp3"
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
            titleAr = "إقامة الحرم المكي",
            titleEn = "Makkah Haram Iqama",
            subtitleAr = "تُحمَّل مرة واحدة وتُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://www.islamcan.com/audio/adhan/iqamah1.mp3"
        ),
        PrayerAudioPreset(
            id = "madinah_iqama",
            titleAr = "إقامة المسجد النبوي",
            titleEn = "Madinah Mosque Iqama",
            subtitleAr = "تُحمَّل مرة واحدة وتُحفظ محلياً",
            subtitleEn = "Downloaded once & cached offline",
            url = "https://www.islamcan.com/audio/adhan/iqamah2.mp3"
        )
    )

    private fun audioDir(context: Context): File {
        val dir = File(context.filesDir, "prayer_audio")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun presetCacheFile(context: Context, presetId: String): File {
        return File(audioDir(context), "preset_${presetId}.mp3")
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
        val urlStr = preset.url ?: return true
        val target = presetCacheFile(context, preset.id)
        if (target.exists() && target.length() > 4096L) return true
        val tmp = File(audioDir(context), "tmp_${preset.id}.mp3")
        return try {
            val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 15_000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "MiqatAlMuslim/5.4.5")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { input ->
                    FileOutputStream(tmp).use { out ->
                        input.copyTo(out)
                    }
                }
                conn.disconnect()
                if (tmp.exists() && tmp.length() > 4096L) {
                    if (target.exists()) target.delete()
                    tmp.renameTo(target)
                    true
                } else {
                    tmp.delete()
                    false
                }
            } else {
                conn.disconnect()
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
