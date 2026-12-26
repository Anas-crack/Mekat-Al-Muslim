package com.muslimtimekeeper.app.core

import android.content.Context
import org.json.JSONObject

data class QuranAyahMatch(
    val surahNum: Int,
    val surahName: String,
    val ayahNum: Int,
    val pageNum: Int,
    val juzNum: Int,
    val text: String,
    val normalizedText: String
)

/**
 * Fast, Arabic-normalized Quran verse search engine over assets/quran/quran_mushaf_pages.json.
 * Supports searching by partial verse text without diacritics/tashkeel or exact hamza spelling
 * (e.g. "ان المتقين عند ربهم جنات النعيم") and jumping straight to the Mushaf page.
 */
object QuranVerseSearchHelper {

    @Volatile
    private var cachedIndex: List<QuranAyahMatch>? = null

    fun normalizeArabic(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            // Strip Arabic harakat/tashkeel, Quranic annotation marks, tatweel, dagger alif
            if (code in 0x064B..0x065F || code in 0x0610..0x061A || code in 0x06D6..0x06ED || code == 0x0640 || code == 0x0670) {
                continue
            }
            when (ch) {
                'أ', 'إ', 'آ', 'ٱ', 'ٲ', 'ٳ' -> sb.append('ا')
                'ة' -> sb.append('ه')
                'ى', 'ئ', 'ي', 'ی' -> sb.append('ي')
                'ؤ' -> sb.append('و')
                'ک' -> sb.append('ك')
                '،', '؟', '.', ',', '!', ':', ';', '«', '»', '(', ')', '-', '_', '﴿', '﴾' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun ensureIndex(context: Context): List<QuranAyahMatch> {
        cachedIndex?.let { return it }
        synchronized(this) {
            cachedIndex?.let { return it }
            val list = ArrayList<QuranAyahMatch>(6300)
            try {
                val raw = context.assets.open("quran/quran_mushaf_pages.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(raw)
                for (page in 1..604) {
                    val arr = root.optJSONArray(page.toString()) ?: continue
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val t = obj.optString("t", "").trim()
                        if (t.isEmpty()) continue
                        val s = obj.optInt("s", 1)
                        val sn = obj.optString("sn", "")
                        val a = obj.optInt("a", 1)
                        val j = obj.optInt("j", 1)
                        list.add(
                            QuranAyahMatch(
                                surahNum = s,
                                surahName = sn,
                                ayahNum = a,
                                pageNum = page,
                                juzNum = j,
                                text = t,
                                normalizedText = normalizeArabic(t)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
            }
            cachedIndex = list
            return list
        }
    }

    fun search(context: Context, query: String, limit: Int = 50): List<QuranAyahMatch> {
        val normQ = normalizeArabic(query)
        if (normQ.length < 2) return emptyList()
        val index = ensureIndex(context)
        val exactHits = ArrayList<QuranAyahMatch>()
        val tokenHits = ArrayList<QuranAyahMatch>()
        val tokens = normQ.split(" ").filter { it.length >= 2 }

        for (item in index) {
            if (item.normalizedText.contains(normQ)) {
                exactHits.add(item)
                if (exactHits.size >= limit) break
            } else if (tokens.size >= 2 && tokens.all { item.normalizedText.contains(it) }) {
                if (tokenHits.size < limit) tokenHits.add(item)
            }
        }
        return (exactHits + tokenHits).take(limit)
    }
}
