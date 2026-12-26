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
    val normalizedText: String,
    val words: List<String>
)

/**
 * High-accuracy Arabic-normalized Quran verse search engine over assets/quran/quran_mushaf_pages.json.
 * - Normalizes Uthmani script to modern standard Arabic spelling so users can type naturally without tashkeel.
 * - Enforces strict sequential word/phrase matching: typing "إن الله مع الذين اتقوا" matches ONLY verses
 *   where those words appear in order (never dumping unrelated "إن الله ..." verses).
 * - Returns empty list when a word is misspelled or no verse matches, so the UI can clearly notify the user.
 */
object QuranVerseSearchHelper {

    @Volatile
    private var cachedIndex: List<QuranAyahMatch>? = null

    fun normalizeArabic(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val code = ch.code
            // Strip Arabic harakat/tashkeel, Quranic annotation marks, small high signs, tatweel, dagger alif
            if (code in 0x064B..0x065F ||
                code in 0x0610..0x061A ||
                code in 0x06D6..0x06ED ||
                code == 0x0640 ||
                code == 0x0670 ||
                code == 0x06DD ||
                code == 0x06DE ||
                code == 0x06DF ||
                code == 0x06E0
            ) {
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
        return sb.toString()
            // Common Uthmani -> Modern Arabic orthographic equivalences
            .replace("الصلوه", "الصلاه")
            .replace("صلوه", "صلاه")
            .replace("الزكوه", "الزكاه")
            .replace("زكوه", "زكاه")
            .replace("الحيوه", "الحياه")
            .replace("حيوه", "حياه")
            .replace("السموت", "السماوات")
            .replace("سموت", "سماوات")
            .replace("الرحمان", "الرحمن")
            .replace("العلمين", "العالمين")
            .replace("الملئكه", "الملائكه")
            .replace("الشيطن", "الشيطان")
            .replace("الصراط", "الصرط")
            .replace("صراط", "صرط")
            .replace(Regex("\\s+"), " ")
            .trim()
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
                        val norm = normalizeArabic(t)
                        val words = norm.split(" ").filter { it.isNotEmpty() }
                        list.add(
                            QuranAyahMatch(
                                surahNum = s,
                                surahName = sn,
                                ayahNum = a,
                                pageNum = page,
                                juzNum = j,
                                text = t,
                                normalizedText = norm,
                                words = words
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

    /**
     * Checks if queryWords appear sequentially (in exact order) as consecutive words in ayahWords,
     * allowing the last typed word to be a prefix while the user is still typing it.
     */
    private fun matchesConsecutiveWords(ayahWords: List<String>, queryWords: List<String>): Boolean {
        if (queryWords.isEmpty() || queryWords.size > ayahWords.size) return false
        val maxStart = ayahWords.size - queryWords.size
        for (start in 0..maxStart) {
            var ok = true
            for (k in queryWords.indices) {
                val aw = ayahWords[start + k]
                val qw = queryWords[k]
                val isLast = (k == queryWords.lastIndex)
                val match = if (isLast) {
                    aw == qw || aw.startsWith(qw)
                } else {
                    aw == qw || (qw.length >= 3 && aw == "و$qw")
                }
                if (!match) {
                    ok = false
                    break
                }
            }
            if (ok) return true
        }
        return false
    }

    /**
     * Checks if all queryWords appear in exact order within the Ayah (even with 1-2 words skipped in between).
     */
    private fun matchesOrderedSubsequence(ayahWords: List<String>, queryWords: List<String>): Boolean {
        if (queryWords.size < 2 || queryWords.size > ayahWords.size) return false
        var pos = 0
        for (k in queryWords.indices) {
            val qw = queryWords[k]
            val isLast = (k == queryWords.lastIndex)
            var found = false
            while (pos < ayahWords.size) {
                val aw = ayahWords[pos]
                pos++
                val ok = if (isLast) (aw == qw || aw.startsWith(qw)) else (aw == qw || (qw.length >= 3 && aw == "و$qw"))
                if (ok) {
                    found = true
                    break
                }
            }
            if (!found) return false
        }
        return true
    }

    fun search(context: Context, query: String, limit: Int = 40): List<QuranAyahMatch> {
        val normQ = normalizeArabic(query)
        if (normQ.length < 2) return emptyList()
        val queryWords = normQ.split(" ").filter { it.isNotEmpty() }
        if (queryWords.isEmpty()) return emptyList()

        val index = ensureIndex(context)
        val exactPhraseHits = ArrayList<QuranAyahMatch>()
        val orderedSeqHits = ArrayList<QuranAyahMatch>()

        for (item in index) {
            if (matchesConsecutiveWords(item.words, queryWords)) {
                exactPhraseHits.add(item)
                if (exactPhraseHits.size >= limit) break
            } else if (queryWords.size >= 3 && orderedSeqHits.size < limit && matchesOrderedSubsequence(item.words, queryWords)) {
                orderedSeqHits.add(item)
            }
        }
        return if (exactPhraseHits.isNotEmpty()) {
            exactPhraseHits.take(limit)
        } else {
            orderedSeqHits.take(limit)
        }
    }
}
