package com.muslimtimekeeper.app.ui

import com.muslimtimekeeper.app.core.Strings

import android.app.AlertDialog
import android.app.DatePickerDialog
import java.io.ByteArrayOutputStream
import android.util.Base64
import android.net.Uri
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.app.Dialog
import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.*
import com.muslimtimekeeper.app.core.MuslimAiEngine
import com.muslimtimekeeper.app.core.PrefsStore
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.*

/**
 * Exam Mode & Study Hub (وضع الامتحان والمذاكرة) — v4.7.0
 * - Grade Dropdown Picker (4th Primary -> 3rd Secondary) + automatic Term detection.
 * - Strictly honors Exam Start Date (does not lock before exams begin) & auto-disables after end date.
 * - Clearly shows Facebook 60-minute timer alongside detected locked games & TikTok.
 * - Searches & plays YouTube Videos & Playlists + Google Curriculum Search 100% INSIDE the app via WebView!
 * - Curriculum-focused AI Tutor with voice mic + instant in-app Google verification button.
 */
object ExamModeDialog {

    data class ExamDayEntry(
        val dateMs: Long,
        val dateLabel: String,
        val dayName: String,
        val subjects: String
    )

    data class InAppMediaResult(
        val id: String,
        val title: String,
        val channel: String,
        val meta: String,
        val isPlaylist: Boolean
    )

    val GRADE_OPTIONS_AR = arrayOf(
        "الصف الرابع الابتدائي",
        "الصف الخامس الابتدائي",
        "الصف السادس الابتدائي",
        "الصف الأول الإعدادي",
        "الصف الثاني الإعدادي",
        "الصف الثالث الإعدادي",
        "الصف الأول الثانوي",
        "الصف الثاني الثانوي",
        "الصف الثالث الثانوي"
    )

    val GRADE_OPTIONS_EN = arrayOf(
        "Grade 4 (Primary)",
        "Grade 5 (Primary)",
        "Grade 6 (Primary)",
        "Grade 7 (Prep 1)",
        "Grade 8 (Prep 2)",
        "Grade 9 (Prep 3)",
        "Grade 10 (Sec 1)",
        "Grade 11 (Sec 2)",
        "Grade 12 (Sec 3)"
    )

    fun detectCurrentTerm(isAr: Boolean): String {
        val month = Calendar.getInstance().get(Calendar.MONTH) // 0=Jan .. 11=Dec
        val isTerm1 = (month >= Calendar.SEPTEMBER || month <= Calendar.JANUARY)
        return if (isAr) {
            if (isTerm1) "الترم الأول" else "الترم الثاني"
        } else {
            if (isTerm1) "Term 1" else "Term 2"
        }
    }

    private val WEEKDAYS_AR = arrayOf("", "الأحد", "الإثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val WEEKDAYS_EN = arrayOf("", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")

    private val GAME_OR_ENTERTAINMENT_KEYWORDS = listOf(
        "pubg", "tencent.ig", "freefire", "garena", "subwaysurf", "kiloo", "supercell",
        "clash", "brawlstars", "roblox", "minecraft", "mobile.legends", "callofduty",
        "activision", "easports", "fifa", "konami", "pes", "gameloft", "candycrush",
        "dreamleague", "amongus", "ludo", "chess.com", "8ballpool", "miniclip",
        "musically", "ss.android.ugc", "tiktok", "kwai", "likee", "snapchat", "netflix", "shahid"
    )

    fun isFacebookInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return listOf("com.facebook.katana", "com.facebook.lite").any { pkg ->
            try { pm.getApplicationInfo(pkg, 0); true } catch (_: Exception) { false }
        }
    }

    fun detectInstalledGamesAndEntertainment(context: Context): List<String> {
        val found = mutableListOf<String>()
        try {
            val pm = context.packageManager
            val apps = pm.getInstalledApplications(0)
            for (ai in apps) {
                val pkg = ai.packageName.lowercase(Locale.US)
                if (pkg == context.packageName.lowercase(Locale.US)) continue
                val isGameFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ai.category == ApplicationInfo.CATEGORY_GAME
                } else {
                    @Suppress("DEPRECATION")
                    (ai.flags and ApplicationInfo.FLAG_IS_GAME) != 0
                }
                val isKnown = GAME_OR_ENTERTAINMENT_KEYWORDS.any { pkg.contains(it) }
                if (isGameFlag || isKnown) {
                    val lbl = try { pm.getApplicationLabel(ai).toString() } catch (_: Exception) { pkg.substringAfterLast('.') }
                    if (lbl.isNotBlank()) found.add(lbl)
                }
            }
        } catch (_: Exception) { }
        return found.distinct().sorted()
    }

    fun parseSchedule(json: String): List<ExamDayEntry> {
        val out = mutableListOf<ExamDayEntry>()
        if (json.isBlank()) return out
        try {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    ExamDayEntry(
                        dateMs = o.optLong("dateMs", 0L),
                        dateLabel = o.optString("dateLabel", ""),
                        dayName = o.optString("dayName", ""),
                        subjects = o.optString("subjects", "")
                    )
                )
            }
        } catch (_: Exception) { }
        return out
    }

    private fun serializeSchedule(list: List<ExamDayEntry>): String {
        val arr = JSONArray()
        for (e in list) {
            arr.put(JSONObject().apply {
                put("dateMs", e.dateMs)
                put("dateLabel", e.dateLabel)
                put("dayName", e.dayName)
                put("subjects", e.subjects)
            })
        }
        return arr.toString()
    }

    /**
     * Fetches real YouTube Playlists & Videos directly from YouTube search HTML (`ytInitialData`)
     * so the student can pick a playlist or video and play it right INSIDE the app!
     */
    private fun searchYouTubeInApp(query: String): List<InAppMediaResult> {
        val results = mutableListOf<InAppMediaResult>()
        var conn: HttpURLConnection? = null
        try {
            val enc = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://www.youtube.com/results?search_query=$enc")
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 9000
                readTimeout = 11000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                setRequestProperty("Accept-Language", "ar-EG,ar;q=0.9,en;q=0.8")
            }
            if (conn.responseCode !in 200..299) return results
            val html = conn.inputStream.bufferedReader(Charsets.UTF_8).readText()
            val marker = "var ytInitialData = "
            val startIdx = html.indexOf(marker)
            if (startIdx < 0) return results
            val jsonStart = startIdx + marker.length
            val endIdx = html.indexOf(";</script>", jsonStart)
            if (endIdx < 0) return results
            val rootObj = JSONObject(html.substring(jsonStart, endIdx))
            val sections = rootObj
                .optJSONObject("contents")
                ?.optJSONObject("twoColumnSearchResultsRenderer")
                ?.optJSONObject("primaryContents")
                ?.optJSONObject("sectionListRenderer")
                ?.optJSONArray("contents") ?: return results

            for (s in 0 until sections.length()) {
                val items = sections.optJSONObject(s)
                    ?.optJSONObject("itemSectionRenderer")
                    ?.optJSONArray("contents") ?: continue
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val pl = item.optJSONObject("playlistRenderer")
                    if (pl != null) {
                        val pid = pl.optString("playlistId", "")
                        val title = pl.optJSONObject("title")?.optString("simpleText", "") ?: ""
                        val ch = pl.optJSONObject("shortBylineText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text", "") ?: ""
                        val cnt = pl.optString("videoCount", "")
                        if (pid.isNotBlank() && title.isNotBlank()) {
                            results.add(InAppMediaResult(pid, title, ch, if (cnt.isNotBlank()) "$cnt فيديو" else "قائمة تشغيل", true))
                        }
                    }
                    val vid = item.optJSONObject("videoRenderer")
                    if (vid != null) {
                        val vidId = vid.optString("videoId", "")
                        val title = vid.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text", "") ?: ""
                        val ch = vid.optJSONObject("ownerText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text", "") ?: ""
                        val dur = vid.optJSONObject("lengthText")?.optString("simpleText", "") ?: ""
                        if (vidId.isNotBlank() && title.isNotBlank()) {
                            results.add(InAppMediaResult(vidId, title, ch, dur, false))
                        }
                    }
                    if (results.size >= 16) break
                }
                if (results.size >= 16) break
            }
        } catch (_: Exception) {
        } finally {
            try { conn?.disconnect() } catch (_: Exception) { }
        }
        // Put playlists first so student sees full course playlists at the top!
        return results.sortedByDescending { it.isPlaylist }
    }

    /**
     * Built-in Fullscreen In-App WebView Player / Browser (plays YouTube videos, playlists & Google search inside the app!).
     */
    fun openInAppBrowserOrPlayer(context: Context, title: String, url: String, isAr: Boolean) {
        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#050914")))
        dlg.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050914"))
        }

        val webView = WebView(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.loadsImagesAutomatically = true
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                    val u = request?.url?.toString() ?: return false
                    if (u.startsWith("http://") || u.startsWith("https://")) {
                        view?.loadUrl(u)
                        return true
                    }
                    return true
                }
            }
        }

        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#0F172A"))
            setPadding(dp(12), dp(12), dp(12), dp(10))
        }
        val backBtn = TextView(context).apply {
            text = if (isAr) "◀ رجوع" else "◀ Back"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            setPadding(dp(8), dp(6), dp(10), dp(6))
            setOnClickListener {
                if (webView.canGoBack()) webView.goBack() else dlg.dismiss()
            }
        }
        val titleTv = TextView(context).apply {
            text = title
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6); marginEnd = dp(6)
            }
        }
        val closeBtn = TextView(context).apply {
            text = "✕"
            textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F87171"))
            setPadding(dp(10), dp(4), dp(10), dp(4))
            setOnClickListener {
                try { webView.destroy() } catch (_: Exception) { }
                dlg.dismiss()
            }
        }
        topBar.addView(backBtn); topBar.addView(titleTv); topBar.addView(closeBtn)
        root.addView(topBar)
        root.addView(webView)

        dlg.setOnDismissListener {
            try { webView.destroy() } catch (_: Exception) { }
        }
        dlg.setContentView(root)
        dlg.show()
        webView.loadUrl(url)
    }


    private fun normalizeArabicDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (ch in s) {
            when (ch) {
                '٠' -> sb.append('0')
                '١' -> sb.append('1')
                '٢' -> sb.append('2')
                '٣' -> sb.append('3')
                '٤' -> sb.append('4')
                '٥' -> sb.append('5')
                '٦' -> sb.append('6')
                '٧' -> sb.append('7')
                '٨' -> sb.append('8')
                '٩' -> sb.append('9')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun encodeImageUriToJpegBytes(context: Context, uri: Uri): ByteArray? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 1280) sample *= 2
            val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decOpts) } ?: return null
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 78, baos)
            bmp.recycle()
            baos.toByteArray()
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeImageUriToBase64Jpeg(context: Context, uri: Uri): String? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            val maxDim = maxOf(opts.outWidth, opts.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxDim / sample > 1100) sample *= 2
            val decOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decOpts) } ?: return null
            val baos = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 72, baos)
            bmp.recycle()
            Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Parses either strict JSON array from Vision AI OR raw OCR text ("OCR_TEXT:...")
     * into structured ExamDayEntry items (date, dayName, subjects + optional exam hours).
     */
    private fun parseExtractedSchedule(raw: String, isAr: Boolean): List<ExamDayEntry> {
        val result = mutableListOf<ExamDayEntry>()
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val nowCal = Calendar.getInstance()
        val curYear = nowCal.get(Calendar.YEAR)

        if (raw.trim().startsWith("[")) {
            try {
                val arr = JSONArray(raw.trim())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val dStr = normalizeArabicDigits(o.optString("date", "").trim())
                    val c = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                    }
                    var parsedDate = false
                    try {
                        val d = dateFmt.parse(dStr)
                        if (d != null) { c.time = d; parsedDate = true }
                    } catch (_: Exception) {}
                    if (!parsedDate) {
                        c.add(Calendar.DAY_OF_YEAR, i + 1)
                    }
                    val dow = c.get(Calendar.DAY_OF_WEEK).coerceIn(1, 7)
                    val dayName = o.optString("day", "").ifBlank { if (isAr) WEEKDAYS_AR[dow] else WEEKDAYS_EN[dow] }
                    val subsArr = o.optJSONArray("subjects")
                    val subsList = mutableListOf<String>()
                    if (subsArr != null) {
                        for (j in 0 until subsArr.length()) {
                            val s = subsArr.optString(j, "").trim()
                            if (s.isNotEmpty()) subsList.add(s)
                        }
                    } else {
                        val s = o.optString("subjects", "").trim()
                        if (s.isNotEmpty()) subsList.add(s)
                    }
                    val timeHint = o.optString("time", "").trim()
                    val combined = buildString {
                        append(subsList.joinToString("، "))
                        if (timeHint.isNotBlank()) append(" ($timeHint)")
                    }.trim()
                    if (combined.isNotBlank()) {
                        result.add(ExamDayEntry(c.timeInMillis, dateFmt.format(c.time), dayName, combined))
                    }
                }
            } catch (_: Exception) {}
        }

        if (result.isNotEmpty()) return result.sortedBy { it.dateMs }

        // Fallback multi-line table-aware parser for official Arabic/English exam timetables
        val textBody = normalizeArabicDigits(raw.removePrefix("OCR_TEXT:").trim())
        val dayKeywords = listOf("السبت", "الأحد", "الاحد", "الإثنين", "الاثنين", "الثلاثاء", "الأربعاء", "الاربعاء", "الخميس", "الجمعة", "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday")
        val subjectKeywords = listOf(
            "القرآن", "قرآن", "عربي", "اللغة العربية", "لغة عربية", "رياضيات", "الرياضيات", "علوم", "العلوم",
            "دراسات", "الدراسات", "إنجليزي", "انجليزي", "اللغة الإنجليزية", "تكنولوجيا", "مهارات", "تربية دينية",
            "التربية الدينية", "فقه", "الفقه", "توحيد", "تفسير", "حديث", "نحو", "صرف", "أصول الدين", "اصول الدين",
            "مطالعة", "إنشاء", "انشاء", "إملاء", "خط", "حاسب", "فيزياء", "كيمياء", "أحياء", "جبر", "هندسة",
            "تاريخ", "جغرافيا", "فلسفة", "فرنسي", "ألماني", "Math", "English", "Science", "Arabic"
        )
        val dateRegex = Regex("(\\d{4})\\s*[-/.]\\s*(\\d{1,2})\\s*[-/.]\\s*(\\d{1,2})|(\\d{1,2})\\s*[-/.]\\s*(\\d{1,2})(?:\\s*[-/.]\\s*(\\d{2,4}))?")
        val timeRegex = Regex("(\\d{1,2}[:.]\\d{2}\\s*(?:[-–إلى]+\\s*\\d{1,2}[:.]\\d{2})?)")

        val allLines = textBody.lines().map { it.trim() }.filter { it.length >= 2 }
        var autoIdx = 0
        var idx = 0
        while (idx < allLines.size) {
            val line = allLines[idx]
            val mDate = dateRegex.find(line)
            val matchedDay = dayKeywords.firstOrNull { line.contains(it, ignoreCase = true) }
            if (mDate == null && matchedDay == null) {
                idx++
                continue
            }

            val combinedParts = mutableListOf(line)
            var look = idx + 1
            while (look < allLines.size && look <= idx + 4) {
                val nxt = allLines[look]
                val nxtHasDate = dateRegex.find(nxt) != null
                val nxtHasDay = dayKeywords.any { nxt.contains(it, ignoreCase = true) }
                if (nxtHasDate || nxtHasDay) break
                if (subjectKeywords.any { nxt.contains(it, ignoreCase = true) } || timeRegex.find(nxt) != null) {
                    combinedParts.add(nxt)
                    look++
                } else {
                    break
                }
            }
            val block = combinedParts.joinToString(" | ")
            idx = look

            val c = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val blockDate = mDate ?: dateRegex.find(block)
            if (blockDate != null) {
                try {
                    if (blockDate.groupValues[1].isNotEmpty()) {
                        val y = blockDate.groupValues[1].toInt()
                        val m = blockDate.groupValues[2].toInt().coerceIn(1, 12)
                        val d = blockDate.groupValues[3].toInt().coerceIn(1, 31)
                        c.set(y, m - 1, d)
                    } else {
                        val d = blockDate.groupValues[4].toInt().coerceIn(1, 31)
                        val m = blockDate.groupValues[5].toInt().coerceIn(1, 12)
                        val yRaw = blockDate.groupValues[6]
                        val y = when {
                            yRaw.length == 4 -> yRaw.toInt()
                            yRaw.length == 2 -> 2000 + yRaw.toInt()
                            else -> curYear
                        }
                        c.set(y, m - 1, d)
                    }
                } catch (_: Exception) {
                    c.add(Calendar.DAY_OF_YEAR, autoIdx + 1)
                }
            } else {
                c.add(Calendar.DAY_OF_YEAR, autoIdx + 1)
            }
            autoIdx++

            val timeMatch = timeRegex.find(block)?.value?.trim().orEmpty()
            var cleaned = block
            if (blockDate != null) cleaned = cleaned.replace(blockDate.value, " ")
            if (timeMatch.isNotEmpty()) cleaned = cleaned.replace(timeMatch, " ")
            if (matchedDay != null) cleaned = cleaned.replace(matchedDay, " ", ignoreCase = true)
            cleaned = cleaned.replace(Regex("[|\\t]+"), "، ")
                .replace(Regex("\\s{2,}"), " ")
                .trim(' ', '-', ':', '،', ',')
            val dow = c.get(Calendar.DAY_OF_WEEK).coerceIn(1, 7)
            val finalDay = matchedDay ?: (if (isAr) WEEKDAYS_AR[dow] else WEEKDAYS_EN[dow])
            val finalSubs = buildString {
                append(if (cleaned.isNotBlank()) cleaned else (if (isAr) "مادة الامتحان" else "Exam Subject"))
                if (timeMatch.isNotBlank()) append(" ($timeMatch)")
            }
            result.add(ExamDayEntry(c.timeInMillis, dateFmt.format(c.time), finalDay, finalSubs))
        }
        // Column-by-column fallback: if OCR listed all dates/days first and subjects separately below, pair them!
        val placeholderLabel = if (isAr) "مادة الامتحان" else "Exam Subject"
        if (result.isNotEmpty() && result.count { it.subjects.startsWith(placeholderLabel) } >= (result.size + 1) / 2) {
            val extractedSubjects = allLines.filter { ln ->
                val hasD = dateRegex.find(ln) != null || dayKeywords.any { ln.contains(it, ignoreCase = true) }
                !hasD && subjectKeywords.any { ln.contains(it, ignoreCase = true) }
            }.map { it.replace(Regex("[|\\t]+"), "، ").trim(' ', '-', ':', '،', ',') }
            if (extractedSubjects.isNotEmpty()) {
                val perDay = maxOf(1, (extractedSubjects.size + result.size - 1) / result.size)
                val paired = mutableListOf<ExamDayEntry>()
                for ((ri, entry) in result.withIndex()) {
                    val fromI = (ri * perDay).coerceAtMost(extractedSubjects.size)
                    val toI = ((ri + 1) * perDay).coerceAtMost(extractedSubjects.size)
                    val subsForDay = if (fromI < toI) extractedSubjects.subList(fromI, toI).joinToString("، ") else entry.subjects
                    paired.add(entry.copy(subjects = subsForDay))
                }
                return paired.sortedBy { it.dateMs }
            }
        }
        return result.sortedBy { it.dateMs }
    }

    fun show(
        context: Context,
        store: PrefsStore,
        onLaunchVoice: ((String) -> Unit) -> Unit,
        onPickExamImage: ((Uri) -> Unit) -> Unit = {},
        skipTargetPrompt: Boolean = false
    ) {
        // v5.5.3: Always ask "لنفسي أم لابني؟" FIRST before entering Exam Setup Wizard!
        if (!skipTargetPrompt && (!store.examSetupDone || store.examModeTarget.isBlank())) {
            val arAsk = store.isArabic
            val dm = context.resources.displayMetrics.density
            fun sdp(v: Int): Int = (v * dm).toInt()
            val askDlg = Dialog(context)
            askDlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
            askDlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

            val shell = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutDirection = if (arAsk) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
                setPadding(sdp(22), sdp(22), sdp(22), sdp(18))
                background = GradientDrawable(
                    GradientDrawable.Orientation.TOP_BOTTOM,
                    intArrayOf(Color.parseColor("#0B162C"), Color.parseColor("#0F233A"))
                ).apply {
                    cornerRadius = 24f * dm
                    setStroke(sdp(2), Color.parseColor("#D4AF37"))
                }
            }

            shell.addView(TextView(context).apply {
                text = "🎓"
                textSize = 36f
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, sdp(6))
            })
            shell.addView(TextView(context).apply {
                text = if (arAsk) "تفعيل وضع الامتحان والمذاكرة" else "Activate Exam & Study Mode"
                textSize = 18f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F5D77A"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, sdp(6))
            })
            shell.addView(TextView(context).apply {
                text = if (arAsk) {
                    "لمن تريد تفعيل وضع الامتحان وخطة لمّ المنهج؟\nاختر «لابني» لتنظيم مراجعة وجدول للأبناء، أو «لنفسي» لدراستك الخاصة."
                } else {
                    "Who would you like to enable Exam Mode and the study schedule for?"
                }
                textSize = 13f
                setTextColor(Color.parseColor("#CBD5E1"))
                gravity = Gravity.CENTER
                setLineSpacing(3f * dm, 1.15f)
                setPadding(0, 0, 0, sdp(18))
            })

            fun makeChoiceCard(emoji: String, title: String, subtitle: String, c1: String, c2: String, onClick: () -> Unit): LinearLayout {
                return LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(sdp(16), sdp(14), sdp(16), sdp(14))
                    background = GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
                    ).apply {
                        cornerRadius = 18f * dm
                        setStroke(sdp(1), Color.parseColor("#55FFFFFF"))
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = sdp(10) }
                    addView(TextView(context).apply {
                        text = emoji
                        textSize = 26f
                        setPadding(0, 0, sdp(12), 0)
                    })
                    val txtCol = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    }
                    txtCol.addView(TextView(context).apply {
                        text = title
                        textSize = 15f
                        setTypeface(null, Typeface.BOLD)
                        setTextColor(Color.WHITE)
                    })
                    txtCol.addView(TextView(context).apply {
                        text = subtitle
                        textSize = 11.5f
                        setTextColor(Color.parseColor("#E2E8F0"))
                        setPadding(0, sdp(2), 0, 0)
                    })
                    addView(txtCol)
                    setOnClickListener { onClick() }
                }
            }

            shell.addView(makeChoiceCard(
                emoji = "👦",
                title = if (arAsk) "تفعيل وضع الامتحان لابني" else "Enable for My Child",
                subtitle = if (arAsk) "تجهيز جدول الامتحانات وخطة مراجعة ومذاكرة لابنك" else "Set up exams timetable & revision plan for your child",
                c1 = "#047857",
                c2 = "#10B981"
            ) {
                store.examModeTarget = "child"
                askDlg.dismiss()
                show(context, store, onLaunchVoice, onPickExamImage, skipTargetPrompt = true)
            })

            shell.addView(makeChoiceCard(
                emoji = "👨‍🎓",
                title = if (arAsk) "تفعيل وضع الامتحان لنفسي" else "Enable for Myself",
                subtitle = if (arAsk) "تنظيم جدولك الدراسي وخطة لمّ المنهج الخاصة بك" else "Organize your own study schedule & catch-up plan",
                c1 = "#1D4ED8",
                c2 = "#0284C7"
            ) {
                store.examModeTarget = "self"
                askDlg.dismiss()
                show(context, store, onLaunchVoice, onPickExamImage, skipTargetPrompt = true)
            })

            shell.addView(TextView(context).apply {
                text = if (arAsk) "إلغاء" else "Cancel"
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#94A3B8"))
                gravity = Gravity.CENTER
                setPadding(sdp(12), sdp(10), sdp(12), sdp(6))
                setOnClickListener { askDlg.dismiss() }
            })

            askDlg.setContentView(shell)
            askDlg.window?.setLayout((context.resources.displayMetrics.widthPixels * 0.90f).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
            askDlg.show()
            return
        }
        val ar = store.isArabic
        val uiHandler = Handler(Looper.getMainLooper())
        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#070D19")))
        dlg.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dlg.window?.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        fun cardBg(strokeHex: String = "#38BDF8"): GradientDrawable = GradientDrawable().apply {
            setColor(Color.parseColor("#111B2E"))
            cornerRadius = dpf(18f)
            setStroke(dp(1), Color.parseColor(strokeHex))
        }

        fun inputBg(): GradientDrawable = GradientDrawable().apply {
            setColor(Color.parseColor("#18243A"))
            cornerRadius = dpf(12f)
            setStroke(dp(1), Color.parseColor("#334155"))
        }

        fun btnBg(c1: String, c2: String, radiusDp: Int = 14): GradientDrawable = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dpf(radiusDp.toFloat()) }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#070D19"))
            setPadding(dp(14), dp(18), dp(14), dp(14))
        }

        // Top Bar
        val topBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        topBar.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "📚 وضع الامتحان والمذاكرة الذكية", "📚 Exam Mode & Smart Study")
            textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        topBar.addView(TextView(context).apply {
            text = "✕"; textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#CBD5E1"))
            background = GradientDrawable().apply { setColor(Color.parseColor("#26FFFFFF")); cornerRadius = dpf(12f) }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnClickListener { dlg.dismiss() }
        })
        root.addView(topBar)

        val bodyHost = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        root.addView(bodyHost)

        val examAiHistory = mutableListOf<Triple<Boolean, String, String>>() // isUser, text, optional googleQuery
        var activeHubTab = 0

        lateinit var renderSetupWizard: () -> Unit
        lateinit var renderExamHub: () -> Unit

        // =================================================================
        // 1. FIRST-TIME SETUP WIZARD (Grade Dropdown, Age, Dates, Subjects)
        // =================================================================
        renderSetupWizard = {
            bodyHost.removeAllViews()
            val sc = ScrollView(context).apply { isFillViewport = true }
            val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(2), dp(4), dp(2), dp(24)) }

            val introCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; background = cardBg("#F59E0B"); setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }
            introCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🎯 إعداد جدول امتحاناتك (مرة واحدة)", "🎯 Exam Setup (One-Time)")
                textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
            })
            introCard.addView(TextView(context).apply {
                text = if (ar) {
                    "اختر صفّك الدراسي وتاريخ بداية الامتحانات وعدد الأيام. لن يتم قفل الألعاب إلا عند بداية تاريخ الامتحانات بالضبط، ويُغلق الوضع تلقائياً بعد آخر يوم!"
                } else {
                    "Pick your grade, exam start date, and days. Games will only lock once your exam start date arrives and auto-unlock when exams end!"
                }
                textSize = 12.5f; setTextColor(Color.parseColor("#CBD5E1")); setPadding(0, dp(4), 0, 0)
            })
            col.addView(introCard)

            val infoCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; background = cardBg("#38BDF8"); setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }

            // Grade Dropdown Picker (4th Primary -> 3rd Secondary)
            infoCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🎓 اختر الصف الدراسي:", "🎓 Select Your Grade:")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setPadding(0, 0, 0, dp(4))
            })
            val gradeOptions = if (ar) GRADE_OPTIONS_AR else GRADE_OPTIONS_EN
            val gradeSpinner = Spinner(context).apply {
                background = inputBg()
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(46)).apply { bottomMargin = dp(10) }
            }
            val spinnerAdapter = object : ArrayAdapter<String>(context, android.R.layout.simple_spinner_item, gradeOptions) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                    val v = super.getView(position, convertView, parent) as TextView
                    v.setTextColor(Color.WHITE); v.textSize = 14f; v.setTypeface(null, Typeface.BOLD)
                    return v
                }
                override fun getDropDownView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                    val v = super.getDropDownView(position, convertView, parent) as TextView
                    v.setTextColor(Color.WHITE); v.setBackgroundColor(Color.parseColor("#111B2E"))
                    v.setPadding(dp(14), dp(12), dp(14), dp(12)); v.textSize = 14f
                    return v
                }
            }
            gradeSpinner.adapter = spinnerAdapter
            val prevIdx = gradeOptions.indexOfFirst { it == store.examGrade }.takeIf { it >= 0 } ?: 5 // default Prep 3
            gradeSpinner.setSelection(prevIdx)
            infoCard.addView(gradeSpinner)

            // Education Track Selector: General (التعليم العام) vs Al-Azhar (التعليم الأزهري)
            infoCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🕌 نظام التعليم (عام / أزهر):", "🕌 Education Track (General / Azhar):")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setPadding(0, 0, 0, dp(4))
            })
            val setupTrackRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            val btnSetupGen = TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🏫 التعليم العام", "🏫 General")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(9), dp(8), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            }
            val btnSetupAzhar = TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🕌 التعليم الأزهري (أزهر)", "🕌 Al-Azhar")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(9), dp(8), dp(9))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            fun styleSetupTrack() {
                val isAz = (store.examEducationTrack == "AZHAR")
                btnSetupGen.background = if (!isAz) btnBg("#059669", "#10B981", 12) else inputBg()
                btnSetupGen.setTextColor(if (!isAz) Color.WHITE else Color.parseColor("#CBD5E1"))
                btnSetupAzhar.background = if (isAz) btnBg("#B45309", "#D4AF37", 12) else inputBg()
                btnSetupAzhar.setTextColor(if (isAz) Color.WHITE else Color.parseColor("#CBD5E1"))
            }
            btnSetupGen.setOnClickListener { store.examEducationTrack = "GENERAL"; styleSetupTrack() }
            btnSetupAzhar.setOnClickListener { store.examEducationTrack = "AZHAR"; styleSetupTrack() }
            styleSetupTrack()
            setupTrackRow.addView(btnSetupGen); setupTrackRow.addView(btnSetupAzhar)
            infoCard.addView(setupTrackRow)

            infoCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🎂 العمر (بالسنوات):", "🎂 Age:")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setPadding(0, 0, 0, dp(4))
            })
            val ageIn = EditText(context).apply {
                hint = Strings.tr(store.appLanguage, "مثال: 15", "e.g., 15")
                val prefillAge = if (store.examModeTarget == "child") store.examChildAge else store.userAge
                if (prefillAge > 0) setText(prefillAge.toString())
                inputType = InputType.TYPE_CLASS_NUMBER
                setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
                background = inputBg(); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            infoCard.addView(ageIn)

            val startCal = Calendar.getInstance().apply {
                if (store.examStartMs > 0L) timeInMillis = store.examStartMs else add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            var daysCount = store.examDaysCount.coerceIn(1, 30)
            val existingMap = parseSchedule(store.examScheduleJson).associateBy { it.dateLabel }.toMutableMap()
            val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)

            val dateRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            val startDateBtn = TextView(context).apply {
                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = btnBg("#0284C7", "#0EA5E9", 12); setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f).apply { marginEnd = dp(8) }
            }
            val daysIn = EditText(context).apply {
                hint = Strings.tr(store.appLanguage, "الأيام", "Days"); setText(daysCount.toString())
                inputType = InputType.TYPE_CLASS_NUMBER; gravity = Gravity.CENTER
                setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
                background = inputBg(); setPadding(dp(10), dp(10), dp(10), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
            }
            dateRow.addView(startDateBtn); dateRow.addView(daysIn)
            infoCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "📅 تاريخ بداية الامتحان وعدد الأيام:", "📅 Exam Start Date & Days:")
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setPadding(0, 0, 0, dp(4))
            })
            infoCard.addView(dateRow)

            val endSummaryTv = TextView(context).apply {
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399")); gravity = Gravity.CENTER
            }
            infoCard.addView(endSummaryTv)
            val targetBadge = when (store.examModeTarget) {
                "child" -> Strings.tr(store.appLanguage, "👦 الوضع الحالي: لابني — اضغط للتبديل (لنفسي / لابني)", "👦 Mode: For My Child — Tap to switch")
                "self" -> Strings.tr(store.appLanguage, "👨‍🎓 الوضع الحالي: لنفسي — اضغط للتبديل (لنفسي / لابني)", "👨‍🎓 Mode: For Myself — Tap to switch")
                else -> Strings.tr(store.appLanguage, "🎓 اختيار المستفيد (لنفسي أم لابني؟)", "🎓 Choose Target (Myself or My Child)")
            }
            col.addView(TextView(context).apply {
                text = targetBadge
                textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F5D77A")); gravity = Gravity.CENTER
                background = cardBg("#D4AF37"); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                setOnClickListener {
                    store.examModeTarget = ""
                    dlg.dismiss()
                    show(context, store, onLaunchVoice, onPickExamImage)
                }
            })
            col.addView(infoCard)

            val daysCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL; background = cardBg("#10B981"); setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            }
            daysCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "📝 مواد كل يوم من أيام الامتحانات:", "📝 Subjects for Each Exam Day:")
                textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399")); setPadding(0, 0, 0, dp(8))
            })
            val scanStatusTv = TextView(context).apply {
                text = Strings.tr(
                    store.appLanguage,
                    "✨ ارفع صورة واضحة لجدول الامتحانات وسيستخرج التطبيق التواريخ والأيام والمواد والساعات تلقائياً!",
                    "✨ Upload a clear photo of your exam timetable to auto-extract dates, days, subjects & hours!"
                )
                textSize = 11.5f; setTextColor(Color.parseColor("#94A3B8")); setPadding(0, 0, 0, dp(8))
            }
            val scanImgBtn = TextView(context).apply {
                text = Strings.tr(store.appLanguage, "📷 رفع صورة جدول الامتحانات (قراءة تلقائية)", "📷 Upload Timetable Photo (Auto-Read)")
                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = btnBg("#7C3AED", "#2563EB", 13); setPadding(dp(12), dp(11), dp(12), dp(11))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            if (store.devAiVisionEnabled) {
                daysCard.addView(scanImgBtn)
                daysCard.addView(scanStatusTv)
            }
            val daysContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            daysCard.addView(daysContainer)
            col.addView(daysCard)

            val dayInputs = mutableListOf<Triple<Long, Pair<String, String>, EditText>>()

            fun rebuildDayRows() {
                daysContainer.removeAllViews()
                dayInputs.clear()
                val startStr = dateFmt.format(startCal.time)
                startDateBtn.text = Strings.tr(store.appLanguage, "📅 البداية: $startStr", "📅 Start: $startStr")
                val endCal = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, (daysCount - 1).coerceAtLeast(0)) }
                val endStr = dateFmt.format(endCal.time)
                endSummaryTv.text = Strings.tr(store.appLanguage, "فترة الامتحانات: من $startStr حتى $endStr ($daysCount أيام)", "Period: $startStr to $endStr ($daysCount days)")

                for (i in 0 until daysCount) {
                    val c = (startCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, i) }
                    val dow = c.get(Calendar.DAY_OF_WEEK).coerceIn(1, 7)
                    val dName = if (ar) WEEKDAYS_AR[dow] else WEEKDAYS_EN[dow]
                    val dStr = dateFmt.format(c.time)

                    daysContainer.addView(TextView(context).apply {
                        text = Strings.tr(store.appLanguage, "اليوم ${i + 1} — يوم $dName ($dStr):", "Day ${i + 1} — $dName ($dStr):")
                        textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A")); setPadding(0, dp(4), 0, dp(3))
                    })
                    val subEt = EditText(context).apply {
                        hint = Strings.tr(store.appLanguage, "مثال: علوم، لغة عربية", "e.g., Science, English")
                        setText(existingMap[dStr]?.subjects ?: "")
                        setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
                        background = inputBg(); setPadding(dp(11), dp(8), dp(11), dp(8)); textSize = 13f
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                    }
                    daysContainer.addView(subEt)
                    dayInputs.add(Triple(c.timeInMillis, dStr to dName, subEt))
                }
            }

            startDateBtn.setOnClickListener {
                DatePickerDialog(
                    context,
                    { _, y, m, day ->
                        startCal.set(Calendar.YEAR, y); startCal.set(Calendar.MONTH, m); startCal.set(Calendar.DAY_OF_MONTH, day)
                        rebuildDayRows()
                    },
                    startCal.get(Calendar.YEAR), startCal.get(Calendar.MONTH), startCal.get(Calendar.DAY_OF_MONTH)
                ).show()
            }

            daysIn.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val v = s?.toString()?.trim()?.toIntOrNull()
                    if (v != null && v in 1..30 && v != daysCount) { daysCount = v; rebuildDayRows() }
                }
            })
            rebuildDayRows()

            scanImgBtn.setOnClickListener {
                onPickExamImage { pickedUri ->
                    scanImgBtn.isEnabled = false
                    scanImgBtn.alpha = 0.65f
                    scanStatusTv.text = Strings.tr(store.appLanguage, "⏳ جاري قراءة صورة الجدول واستخراج الأيام والمواد تلقائياً...", "⏳ Scanning timetable image...")
                    scanStatusTv.setTextColor(Color.parseColor("#FDE68A"))
                    Thread {
                        val jpegBytes = encodeImageUriToJpegBytes(context, pickedUri)
                        val b64 = if (jpegBytes != null) Base64.encodeToString(jpegBytes, Base64.NO_WRAP) else null
                        val curY = Calendar.getInstance().get(Calendar.YEAR)
                        val (rawExtracted, ocrErr) = if (jpegBytes != null && b64 != null) {
                            MuslimAiEngine.extractExamScheduleFromImageMultipart(jpegBytes, b64, curY, ar)
                        } else (null to (if (ar) "تعذّر فتح الصورة" else "Could not open image"))
                        val parsed = if (!rawExtracted.isNullOrBlank()) {
                            parseExtractedSchedule(rawExtracted, ar)
                        } else emptyList()

                        uiHandler.post {
                            scanImgBtn.isEnabled = true
                            scanImgBtn.alpha = 1f
                            if (parsed.isNotEmpty()) {
                                val firstEntry = parsed.first()
                                val lastEntry = parsed.last()
                                startCal.timeInMillis = firstEntry.dateMs
                                val spanDays = (((lastEntry.dateMs - firstEntry.dateMs) / 86_400_000L).toInt() + 1).coerceIn(parsed.size, 30)
                                daysCount = spanDays
                                daysIn.setText(daysCount.toString())
                                existingMap.clear()
                                for (entry in parsed) {
                                    existingMap[entry.dateLabel] = entry
                                }
                                rebuildDayRows()
                                scanStatusTv.text = Strings.tr(
                                    store.appLanguage,
                                    "✅ تم استخراج ${parsed.size} أيام امتحانات بنجاح (${firstEntry.dateLabel} ← ${lastEntry.dateLabel})! راجع المواد ثم اضغط حفظ.",
                                    "✅ Extracted ${parsed.size} exam days (${firstEntry.dateLabel} → ${lastEntry.dateLabel})! Review & save."
                                )
                                scanStatusTv.setTextColor(Color.parseColor("#34D399"))
                            } else {
                                scanStatusTv.text = Strings.tr(
                                    store.appLanguage,
                                    "⚠️ حدث خطأ مؤقت أثناء قراءة صورة الجدول. تأكد من وضوح الصورة واتصال الإنترنت ثم حاول مجدداً، أو أدخل المواد يدوياً بالأسفل.",
                                    "⚠️ A temporary error occurred while reading the timetable image. Please check image clarity and internet connection, or enter subjects below."
                                )
                                scanStatusTv.setTextColor(Color.parseColor("#FCA5A5"))
                            }
                        }
                    }.start()
                }
            }

            col.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "🚀 حفظ الجدول وجدولة وضع الامتحان", "🚀 Save Schedule & Enable Exam Mode")
                textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = btnBg("#059669", "#10B981", 16); setPadding(dp(16), dp(14), dp(16), dp(14))
                setOnClickListener {
                    val selectedGrade = gradeOptions[gradeSpinner.selectedItemPosition.coerceIn(0, gradeOptions.size - 1)]
                    val ageVal = ageIn.text.toString().trim().toIntOrNull()
                    if (ageVal != null && ageVal in 4..95) {
                        if (store.examModeTarget == "child") store.examChildAge = ageVal
                        else store.userAge = ageVal
                    }
                    val entries = dayInputs.map { (ms, pair, et) -> ExamDayEntry(ms, pair.first, pair.second, et.text.toString().trim()) }
                    val endCal = (startCal.clone() as Calendar).apply {
                        add(Calendar.DAY_OF_YEAR, (daysCount - 1).coerceAtLeast(0))
                        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
                    }
                    store.examGrade = selectedGrade
                    store.examStartMs = startCal.timeInMillis
                    store.examDaysCount = daysCount
                    store.examEndMs = endCal.timeInMillis
                    store.examScheduleJson = serializeSchedule(entries)
                    store.examSetupDone = true
                    store.examModeActive = true
                    val startMsg = if (System.currentTimeMillis() < startCal.timeInMillis) {
                        Strings.tr(store.appLanguage, "✅ تم حفظ الجدول! سيبدأ القفل التلقائي يوم ${dateFmt.format(startCal.time)}.", "✅ Saved! Auto-lock starts on ${dateFmt.format(startCal.time)}.")
                    } else {
                        Strings.tr(store.appLanguage, "✅ تم تفعيل وضع الامتحان وقفل الألعاب تلقائياً!", "✅ Exam Mode activated!")
                    }
                    Toast.makeText(context, startMsg, Toast.LENGTH_LONG).show()
                    activeHubTab = 0
                    renderExamHub()
                }
            })

            sc.addView(col)
            bodyHost.addView(sc)
        }

        // =================================================================
        // 2. EXAM MODE HUB (4 Tabs)
        // =================================================================
        renderExamHub = {
            bodyHost.removeAllViews()
            val hubCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

            val tabRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
            }
            val tabs = if (ar) listOf("🛡️ الحالة", "📅 المذاكرة", "🎬 فيديوهات", "🤖 مدرّس AI")
            else listOf("🛡️ Status", "📅 Study", "🎬 Videos", "🤖 AI Tutor")
            for (idx in tabs.indices) {
                val isSel = (activeHubTab == idx)
                tabRow.addView(TextView(context).apply {
                    text = tabs[idx]; textSize = 11.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                    setTextColor(if (isSel) Color.parseColor("#0A1124") else Color.parseColor("#CBD5E1"))
                    background = if (isSel) btnBg("#F5D061", "#D97706", 12) else inputBg()
                    setPadding(dp(4), dp(9), dp(4), dp(9))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(2); marginEnd = dp(2) }
                    setOnClickListener { activeHubTab = idx; renderExamHub() }
                })
            }
            hubCol.addView(tabRow)

            val scheduleList = parseSchedule(store.examScheduleJson)
            val currentTerm = detectCurrentTerm(ar)
            val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale.US)

            if (activeHubTab == 0) {
                // --- TAB 0: STATUS + FACEBOOK TIMER + DETECTED GAMES ---
                val sc = ScrollView(context)
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, dp(20)) }

                val isActiveNow = store.isExamModeCurrentlyActive()
                val isUpcoming = store.isExamModeScheduledUpcoming()
                val nowMs = System.currentTimeMillis()
                val statusBorder = when {
                    isActiveNow -> "#10B981"
                    isUpcoming -> "#F59E0B"
                    else -> "#64748B"
                }

                val statusCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; background = cardBg(statusBorder); setPadding(dp(14), dp(14), dp(14), dp(14))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                statusCard.addView(TextView(context).apply {
                    text = when {
                        isActiveNow -> Strings.tr(store.appLanguage, "🟢 وضع الامتحان نشط الآن", "🟢 Exam Mode is ACTIVE")
                        isUpcoming -> Strings.tr(store.appLanguage, "⏳ وضع الامتحان مجدول (لم تبدأ الامتحانات بعد)", "⏳ Exam Mode Scheduled (Upcoming)")
                        else -> Strings.tr(store.appLanguage, "⚪ وضع الامتحان متوقف / منتهي", "⚪ Exam Mode is OFF / Finished")
                    }
                    textSize = 15.5f; setTypeface(null, Typeface.BOLD)
                    setTextColor(when {
                        isActiveNow -> Color.parseColor("#34D399")
                        isUpcoming -> Color.parseColor("#FDE68A")
                        else -> Color.parseColor("#94A3B8")
                    })
                })

                val timingDetail = when {
                    isUpcoming -> {
                        val daysToStart = maxOf(1L, ((store.examStartMs - nowMs) / 86_400_000L) + 1L)
                        val startStr = dateFmt.format(Date(store.examStartMs))
                        Strings.tr(store.appLanguage, "📅 تبدأ الامتحانات يوم $startStr (بعد $daysToStart يوم) — الألعاب مفتوحة الآن ولن تُقفل إلا عند بداية الامتحانات!", "📅 Starts on $startStr (in $daysToStart day(s)) — Games remain unlocked until exam start date!")
                    }
                    isActiveNow -> {
                        val remDays = maxOf(0L, (store.examEndMs - nowMs) / 86_400_000L)
                        Strings.tr(store.appLanguage, "🎓 ${store.examGrade} ($currentTerm)  •  متبقي على نهاية الامتحانات: ${remDays + 1} يوم (يُغلق تلقائياً بعد الانتهاء)", "🎓 ${store.examGrade} ($currentTerm) • ${remDays + 1} day(s) left (auto-disables when done)")
                    }
                    else -> if (ar) "🎓 ${store.examGrade.ifBlank { "غير محدد" }} ($currentTerm)" else "🎓 ${store.examGrade}"
                }
                statusCard.addView(TextView(context).apply {
                    text = timingDetail; textSize = 12.5f; setTextColor(Color.parseColor("#E2E8F0")); setPadding(0, dp(5), 0, dp(10))
                })

                val btnRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                btnRow.addView(TextView(context).apply {
                    text = if (store.examModeActive) (Strings.tr(store.appLanguage, "⏹️ إيقاف الوضع", "⏹️ Turn Off")) else (Strings.tr(store.appLanguage, "▶️ تفعيل الوضع", "▶️ Turn On"))
                    textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = if (store.examModeActive) btnBg("#B91C1C", "#DC2626", 12) else btnBg("#059669", "#10B981", 12)
                    setPadding(dp(10), dp(10), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                    setOnClickListener {
                        store.examModeActive = !store.examModeActive
                        renderExamHub()
                    }
                })
                btnRow.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "✏️ تعديل الجدول والصف", "✏️ Edit Schedule")
                    textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = btnBg("#0284C7", "#0EA5E9", 12); setPadding(dp(10), dp(10), dp(10), dp(10))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener { renderSetupWizard() }
                })
                statusCard.addView(btnRow)

                // Sign Out / Full Reset button so student can completely exit Exam Mode & start fresh next time
                statusCard.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🚪 تسجيل خروج من وضع الامتحان", "🚪 Sign Out of Exam Mode")
                    textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5")); gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        cornerRadius = dpf(12f)
                        setColor(Color.parseColor("#2A1215"))
                        setStroke(dp(1), Color.parseColor("#EF4444"))
                    }
                    setPadding(dp(12), dp(10), dp(12), dp(10))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = dp(8)
                    }
                    setOnClickListener {
                        AlertDialog.Builder(context)
                            .setTitle(Strings.tr(store.appLanguage, "🚪 تسجيل الخروج من وضع الامتحان", "🚪 Sign Out of Exam Mode"))
                            .setMessage(
                                Strings.tr(store.appLanguage, "هل تريد تسجيل الخروج بالكامل من وضع الامتحان؟\nسيتم مسح الصف والجدول وفك قفل الألعاب، وعند الدخول مرة أخرى سيبدأ التسجيل من جديد.", "Sign out completely from Exam Mode?\nYour grade and schedule will be cleared, games unlocked, and next time you can register fresh.")
                            )
                            .setPositiveButton(Strings.tr(store.appLanguage, "نعم، تسجيل خروج", "Yes, Sign Out")) { _, _ ->
                                store.examSetupDone = false
                                store.examModeActive = false
                                store.examGrade = ""
                                store.examStartMs = 0L
                                store.examEndMs = 0L
                                store.examScheduleJson = "[]"
                                Toast.makeText(
                                    context,
                                    Strings.tr(store.appLanguage, "✅ تم تسجيل الخروج من وضع الامتحان بنجاح", "✅ Signed out of Exam Mode"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                dlg.dismiss()
                            }
                            .setNegativeButton(Strings.tr(store.appLanguage, "إلغاء", "Cancel"), null)
                            .show()
                    }
                })
                col.addView(statusCard)

                // Facebook 60-Min Timer Card (explicitly visible!)
                val fbInstalled = isFacebookInstalled(context)
                val fbUsedMin = if (store.examFbDateStr == store.todayStr()) store.examFbSecondsToday / 60 else 0
                val fbCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; background = cardBg("#38BDF8"); setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                fbCard.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "📘 فيسبوك (Facebook) — ⏱️ مؤقت ساعة يومياً", "📘 Facebook — ⏱️ 60-Minute Daily Timer")
                    textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
                })
                fbCard.addView(TextView(context).apply {
                    text = if (ar) {
                        val instTxt = if (fbInstalled) "مُثبّت على جهازك" else "غير مثبّت حالياً (سيُراقب تلقائياً عند تثبيته)"
                        "• الحالة: $instTxt\n• الاستخدام اليوم: $fbUsedMin / 60 دقيقة (المتبقي ${(60 - fbUsedMin).coerceAtLeast(0)} دقيقة)\n• ✅ يوتيوب، واتساب، ماسنجر: مفتوحة دائماً للدروس والتواصل."
                    } else {
                        "• Today: $fbUsedMin / 60 min used (${(60 - fbUsedMin).coerceAtLeast(0)}m remaining)\n• ✅ YouTube, WhatsApp, Messenger: Always open."
                    }
                    textSize = 12f; setTextColor(Color.parseColor("#E2E8F0")); setPadding(0, dp(4), 0, 0); setLineSpacing(dpf(2f), 1.15f)
                })
                col.addView(fbCard)

                // Detected Games & TikTok Card
                val detected = detectInstalledGamesAndEntertainment(context)
                val scanCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; background = cardBg("#EF4444"); setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                scanCard.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🎮 الألعاب والترفيه المكتشفة (تُقفل أيام الامتحان — ${detected.size}):", "🎮 Detected Games & Entertainment (${detected.size}):")
                    textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5")); setPadding(0, 0, 0, dp(6))
                })
                scanCard.addView(TextView(context).apply {
                    text = if (detected.isEmpty()) {
                        Strings.tr(store.appLanguage, "ممتاز! لم يتم العثور على ألعاب مثبتة حالياً.", "No games detected right now.")
                    } else {
                        detected.joinToString("  •  ") { "🔒 $it" }
                    }
                    textSize = 12f; setTextColor(Color.parseColor("#E2E8F0")); setLineSpacing(dpf(2f), 1.15f)
                })
                col.addView(scanCard)

                sc.addView(col)
                hubCol.addView(sc, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            } else if (activeHubTab == 1) {
                // --- TAB 1: NIGHT-BEFORE SMART STUDY SCHEDULE ---
                val sc = ScrollView(context)
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, dp(20)) }

                val tomorrowCal = Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, 1)
                    set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                }
                val nextExam = scheduleList.firstOrNull { it.dateMs >= tomorrowCal.timeInMillis && it.subjects.isNotBlank() }
                    ?: scheduleList.firstOrNull { it.subjects.isNotBlank() }

                val planCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; background = cardBg("#F59E0B"); setPadding(dp(14), dp(14), dp(14), dp(14))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
                }
                planCard.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🌙 جدول مذاكرة ليلة الامتحان القادم", "🌙 Night-Before Smart Study Plan")
                    textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
                })
                val planBodyTv = TextView(context).apply {
                    textSize = 12.5f; setTextColor(Color.parseColor("#E2E8F0")); setLineSpacing(dpf(3f), 1.15f); setPadding(0, dp(6), 0, dp(10))
                }
                if (nextExam != null) {
                    val subs = nextExam.subjects.split("،", ",", "+", "/").map { it.trim() }.filter { it.isNotBlank() }
                    val sb = StringBuilder()
                    if (ar) {
                        sb.append("📌 الامتحان القادم: يوم ${nextExam.dayName} (${nextExam.dateLabel})\n📚 المواد: ${nextExam.subjects}\n\n")
                        if (subs.size <= 1) {
                            val s1 = subs.firstOrNull() ?: nextExam.subjects
                            sb.append("⏰ 05:00 م – 06:30 م: مراجعة النقاط الأساسية والتعريفات في ($s1)\n")
                            sb.append("☕ 06:30 م – 07:00 م: صلاة المغرب + راحة وعشاء خفيف\n")
                            sb.append("⏰ 07:00 م – 08:30 م: مراجعة الأسئلة المهمة والتطبيقات في ($s1)\n")
                            sb.append("🕌 08:30 م – 08:50 م: صلاة العشاء + استراحة قصيرة\n")
                            sb.append("⏰ 08:50 م – 10:15 م: حل امتحانين سابقين لتثبيت المعلومة\n")
                            sb.append("😴 10:30 م: مراجعة الأخطاء والنوم مبكراً")
                        } else {
                            val s1 = subs[0]; val s2 = subs.drop(1).joinToString(" و ")
                            sb.append("⏰ 04:30 م – 06:15 م: لمّ ومراجعة شاملة لمادة ($s1)\n")
                            sb.append("☕ 06:15 م – 06:45 م: صلاة المغرب + راحة\n")
                            sb.append("⏰ 06:45 م – 08:30 م: لمّ ومراجعة شاملة لمادة ($s2)\n")
                            sb.append("🕌 08:30 م – 08:50 م: صلاة العشاء + استراحة\n")
                            sb.append("⏰ 08:50 م – 09:40 م: حل نموذج امتحان لمادة ($s1)\n")
                            sb.append("⏰ 09:40 م – 10:30 م: حل نموذج امتحان لمادة ($s2)\n")
                            sb.append("😴 10:45 م: النوم مبكراً للتركيز غداً")
                        }
                    } else {
                        sb.append("Next Exam: ${nextExam.dayName} (${nextExam.dateLabel}) — ${nextExam.subjects}\n")
                        sb.append("• 5:00-6:30 PM: Core review\n• 6:30-7:00 PM: Break\n• 7:00-8:30 PM: Practice\n• 8:45-10:15 PM: Past paper")
                    }
                    planBodyTv.text = sb.toString()
                    planCard.addView(planBodyTv)

                    // v5.5.0 Upgraded Study Catch-Up Robot controls (Mode + Daily Hours)
                    var selectedPlanMode = "night"
                    var selectedDailyHours = 6

                    val modeRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                    }
                    val modeOptions = listOf(
                        "full" to Strings.tr(store.appLanguage, "📚 منهج كامل", "📚 Full"),
                        "review" to Strings.tr(store.appLanguage, "📝 مراجعة نهائية", "📝 Final Review"),
                        "night" to Strings.tr(store.appLanguage, "🌙 ليلة الامتحان", "🌙 Night Before")
                    )
                    val modeBtns = mutableListOf<Pair<String, TextView>>()
                    fun refreshModeBtns() {
                        for ((k, tv) in modeBtns) {
                            val active = (k == selectedPlanMode)
                            tv.background = if (active) btnBg("#0284C7", "#0EA5E9", 10) else inputBg()
                            tv.setTextColor(if (active) Color.WHITE else Color.parseColor("#CBD5E1"))
                        }
                    }
                    for ((k, lbl) in modeOptions) {
                        val tv = TextView(context).apply {
                            text = lbl; textSize = 11f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                            setPadding(dp(6), dp(7), dp(6), dp(7))
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) }
                            setOnClickListener { selectedPlanMode = k; refreshModeBtns() }
                        }
                        modeBtns.add(k to tv); modeRow.addView(tv)
                    }
                    refreshModeBtns()
                    planCard.addView(modeRow)

                    val hoursRow = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                    }
                    val hourChoices = listOf(4, 6, 8)
                    val hourBtns = mutableListOf<Pair<Int, TextView>>()
                    fun refreshHourBtns() {
                        for ((h, tv) in hourBtns) {
                            val active = (h == selectedDailyHours)
                            tv.background = if (active) btnBg("#059669", "#10B981", 10) else inputBg()
                            tv.setTextColor(if (active) Color.WHITE else Color.parseColor("#CBD5E1"))
                        }
                    }
                    for (h in hourChoices) {
                        val tv = TextView(context).apply {
                            text = Strings.tr(store.appLanguage, "⏱️ $h ساعات/يوم", "⏱️ ${h}h/day")
                            textSize = 11f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
                            setPadding(dp(6), dp(6), dp(6), dp(6))
                            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(4) }
                            setOnClickListener { selectedDailyHours = h; refreshHourBtns() }
                        }
                        hourBtns.add(h to tv); hoursRow.addView(tv)
                    }
                    refreshHourBtns()
                    planCard.addView(hoursRow)

                    planCard.addView(TextView(context).apply {
                        text = Strings.tr(store.appLanguage, "🤖 تجهيز خطة لمّ المنهج بالروبوت المتقدم", "🤖 Generate Advanced Robot Study Plan")
                        textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                        background = btnBg("#7C3AED", "#8B5CF6", 12); setPadding(dp(12), dp(10), dp(12), dp(10))
                        setOnClickListener {
                            isEnabled = false; alpha = 0.6f
                            planBodyTv.text = Strings.tr(store.appLanguage, "🤖 جاري بناء خطة لمّ المنهج المربوطة بمواقيت الصلاة...", "🤖 Building prayer-aligned study plan...")
                            Thread {
                                val res = MuslimAiEngine.generateStudyPlan(
                                    grade = "${store.examGrade} ($currentTerm)",
                                    subjects = nextExam.subjects,
                                    isAr = ar,
                                    mode = selectedPlanMode,
                                    dailyHours = selectedDailyHours,
                                    track = store.examEducationTrack
                                )
                                uiHandler.post { planBodyTv.text = res; isEnabled = true; alpha = 1f }
                            }.start()
                        }
                    })
                } else {
                    planBodyTv.text = Strings.tr(store.appLanguage, "أضف مواد أيام الامتحانات من «تعديل الجدول» لتجهيز خطة المذاكرة.", "Add subjects in Edit Schedule.")
                    planCard.addView(planBodyTv)
                }
                col.addView(planCard)

                val ttCard = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; background = cardBg("#10B981"); setPadding(dp(14), dp(12), dp(14), dp(12)) }
                ttCard.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "📆 جدول الامتحانات الكامل:", "📆 Full Exam Timetable:")
                    textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399")); setPadding(0, 0, 0, dp(8))
                })
                for ((i, e) in scheduleList.withIndex()) {
                    ttCard.addView(TextView(context).apply {
                        text = if (ar) "يوم ${i + 1} • ${e.dayName} (${e.dateLabel}):  ${e.subjects.ifBlank { "إجازة / مراجعة" }}" else "Day ${i + 1} • ${e.dayName} (${e.dateLabel}): ${e.subjects}"
                        textSize = 12.5f; setTextColor(Color.WHITE); background = inputBg(); setPadding(dp(10), dp(8), dp(10), dp(8))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                    })
                }
                col.addView(ttCard)
                sc.addView(col)
                hubCol.addView(sc, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            } else if (activeHubTab == 2) {
                // --- TAB 2: IN-APP YOUTUBE VIDEOS & PLAYLISTS + IN-APP GOOGLE SEARCH ---
                val sc = ScrollView(context)
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, dp(20)) }

                val vidCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL; background = cardBg("#EF4444"); setPadding(dp(14), dp(14), dp(14), dp(14))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
                }
                vidCard.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🎬 فيديوهات وقوائم تشغيل الشرح (داخل التطبيق)", "🎬 In-App Video Lessons & Playlists")
                    textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5")); setPadding(0, 0, 0, dp(8))
                })

                val subjIn = EditText(context).apply {
                    hint = Strings.tr(store.appLanguage, "اسم المادة (مثال: علوم، رياضيات، لغة عربية)", "Subject (e.g., Science, Math)")
                    setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
                    background = inputBg(); setPadding(dp(12), dp(9), dp(12), dp(9))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
                }
                val lessonIn = EditText(context).apply {
                    hint = Strings.tr(store.appLanguage, "اسم الدرس أو مراجعة ليلة الامتحان (اختياري)", "Lesson / Topic (optional)")
                    setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
                    background = inputBg(); setPadding(dp(12), dp(9), dp(12), dp(9))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                }

                var selectedTerm = currentTerm
                val termRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                }
                val t1Btn = TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "📘 الترم الأول", "📘 Term 1"); textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                }
                val t2Btn = TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "📗 الترم الثاني", "📗 Term 2"); textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                fun styleTerms() {
                    val isT1 = selectedTerm.contains("الأول") || selectedTerm.contains("1")
                    t1Btn.background = if (isT1) btnBg("#059669", "#10B981", 12) else inputBg()
                    t1Btn.setTextColor(if (isT1) Color.WHITE else Color.parseColor("#CBD5E1"))
                    t2Btn.background = if (!isT1) btnBg("#059669", "#10B981", 12) else inputBg()
                    t2Btn.setTextColor(if (!isT1) Color.WHITE else Color.parseColor("#CBD5E1"))
                }
                t1Btn.setOnClickListener { selectedTerm = Strings.tr(store.appLanguage, "الترم الأول", "Term 1"); styleTerms() }
                t2Btn.setOnClickListener { selectedTerm = Strings.tr(store.appLanguage, "الترم الثاني", "Term 2"); styleTerms() }
                styleTerms()
                termRow.addView(t1Btn); termRow.addView(t2Btn)

                // Live General vs Azhar Track Toggle inside Video/Lesson Search
                val trackRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                }
                val trGenBtn = TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🏫 تعليم عام", "🏫 General")
                    textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                }
                val trAzharBtn = TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🕌 تعليم أزهري (أزهر)", "🕌 Al-Azhar")
                    textSize = 12f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(8), dp(8), dp(8))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                }
                val trackHintTv = TextView(context).apply {
                    textSize = 11.5f; setTypeface(null, Typeface.BOLD); setPadding(0, 0, 0, dp(6))
                }
                fun styleSearchTrack() {
                    val isAz = (store.examEducationTrack == "AZHAR")
                    trGenBtn.background = if (!isAz) btnBg("#059669", "#10B981", 12) else inputBg()
                    trGenBtn.setTextColor(if (!isAz) Color.WHITE else Color.parseColor("#CBD5E1"))
                    trAzharBtn.background = if (isAz) btnBg("#B45309", "#D4AF37", 12) else inputBg()
                    trAzharBtn.setTextColor(if (isAz) Color.WHITE else Color.parseColor("#CBD5E1"))
                    trackHintTv.setTextColor(if (isAz) Color.parseColor("#F5D77A") else Color.parseColor("#93C5FD"))
                    trackHintTv.text = if (isAz) {
                        if (ar) "🕌 وضع الأزهر نشط: سيتم إضافة «أزهر» تلقائياً بعد اسم كل مادة (مثال: عربي أزهر $selectedTerm)"
                        else "🕌 Al-Azhar Mode Active: «أزهر» is added automatically to every search"
                    } else {
                        if (ar) "🏫 وضع التعليم العام نشط: يبحث باسم المادة والصف والترم مباشرة"
                        else "🏫 General Education Mode Active"
                    }
                }
                trGenBtn.setOnClickListener { store.examEducationTrack = "GENERAL"; styleSearchTrack() }
                trAzharBtn.setOnClickListener { store.examEducationTrack = "AZHAR"; styleSearchTrack() }
                styleSearchTrack()
                trackRow.addView(trGenBtn); trackRow.addView(trAzharBtn)

                vidCard.addView(TextView(context).apply {
                    val trLbl = if (store.examEducationTrack == "AZHAR") (if (ar) "أزهر" else "Azhar") else (if (ar) "عام" else "General")
                    text = if (ar) "🎓 الصف: ${store.examGrade.ifBlank { "غير محدد" }} ($trLbl)" else "🎓 Grade: ${store.examGrade} ($trLbl)"
                    textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A")); setPadding(0, 0, 0, dp(6))
                })
                vidCard.addView(trackRow)
                vidCard.addView(trackHintTv)
                vidCard.addView(subjIn)
                vidCard.addView(lessonIn)
                vidCard.addView(termRow)

                // Quick subject chips (schedule subjects + Azhar/General curated chips)
                val schedSubs = scheduleList.flatMap { it.subjects.split("،", ",", "+", "/") }.map { it.trim() }.filter { it.isNotBlank() }
                val isPrimaryGrade = store.examGrade.contains("ابتدائي") || store.examGrade.contains("Primary", ignoreCase = true)
                val defaultTrackSubs = when {
                    isPrimaryGrade -> listOf("عربي", "قرآن كريم", "تربية دينية", "رياضيات", "علوم", "إنجليزي", "دراسات", "تكنولوجيا المعلومات")
                    store.examEducationTrack == "AZHAR" -> listOf("عربي", "فقه", "أصول الدين", "توحيد", "تفسير", "حديث", "نحو", "صرف", "قرآن كريم", "إنجليزي", "رياضيات", "علوم")
                    else -> listOf("عربي", "إنجليزي", "رياضيات", "علوم", "دراسات")
                }
                val allSubs = (schedSubs + defaultTrackSubs).distinct()
                if (allSubs.isNotEmpty()) {
                    val chipScroll = HorizontalScrollView(context).apply {
                        isHorizontalScrollBarEnabled = false
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                    }
                    val chipRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                    for (sub in allSubs) {
                        chipRow.addView(TextView(context).apply {
                            text = "📚 $sub"; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FDE68A"))
                            background = inputBg(); setPadding(dp(10), dp(6), dp(10), dp(6))
                            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
                            setOnClickListener { subjIn.setText(sub) }
                        })
                    }
                    chipScroll.addView(chipRow)
                    vidCard.addView(chipScroll)
                }

                val resultsCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

                fun buildQuery(): String {
                    val sub = subjIn.text.toString().trim()
                    val les = lessonIn.text.toString().trim()
                    val isAzhar = (store.examEducationTrack == "AZHAR")
                    val azharTag = if (isAzhar && !sub.contains("أزهر") && !sub.contains("ازهر") && !store.examGrade.contains("أزهر")) "أزهر" else ""
                    return listOf("شرح", sub, azharTag, store.examGrade, selectedTerm, les)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                }

                val searchRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                searchRow.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🔍 بحث فيديوهات وقوائم", "🔍 Search Videos")
                    textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = btnBg("#DC2626", "#EF4444", 12); setPadding(dp(10), dp(11), dp(10), dp(11))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.15f).apply { marginEnd = dp(6) }
                    setOnClickListener {
                        if (subjIn.text.toString().trim().isBlank()) {
                            Toast.makeText(context, Strings.tr(store.appLanguage, "⚠️ اكتب اسم المادة أولاً", "⚠️ Enter subject first"), Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        val q = buildQuery()
                        resultsCol.removeAllViews()
                        resultsCol.addView(TextView(context).apply {
                            text = Strings.tr(store.appLanguage, "⏳ جاري البحث عن قوائم التشغيل وفيديوهات الشرح داخل التطبيق...", "⏳ Searching playlists & videos in-app...")
                            textSize = 12.5f; setTextColor(Color.parseColor("#FDE68A")); gravity = Gravity.CENTER; setPadding(0, dp(16), 0, dp(16))
                        })
                        Thread {
                            val list = searchYouTubeInApp(q)
                            uiHandler.post {
                                resultsCol.removeAllViews()
                                if (list.isEmpty()) {
                                    resultsCol.addView(TextView(context).apply {
                                        text = Strings.tr(store.appLanguage, "لم تظهر نتائج مباشرة — اضغط الزر بالأسفل لفتح يوتيوب المدمج داخل التطبيق:", "Tap below to open embedded YouTube search inside the app:")
                                        textSize = 12f; setTextColor(Color.parseColor("#CBD5E1")); gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(8))
                                    })
                                    resultsCol.addView(TextView(context).apply {
                                        text = Strings.tr(store.appLanguage, "▶️ فتح نتائج البحث داخل التطبيق", "▶️ Open In-App Video Search")
                                        textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                                        background = btnBg("#059669", "#10B981", 12); setPadding(dp(12), dp(10), dp(12), dp(10))
                                        setOnClickListener {
                                            val u = "https://m.youtube.com/results?search_query=" + URLEncoder.encode(q, "UTF-8")
                                            openInAppBrowserOrPlayer(context, q, u, ar)
                                        }
                                    })
                                    return@post
                                }
                                for (item in list) {
                                    val rCard = LinearLayout(context).apply {
                                        orientation = LinearLayout.VERTICAL
                                        background = cardBg(if (item.isPlaylist) "#F59E0B" else "#38BDF8")
                                        setPadding(dp(12), dp(10), dp(12), dp(10))
                                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                                        setOnClickListener {
                                            val playUrl = if (item.isPlaylist) {
                                                "https://m.youtube.com/playlist?list=${item.id}"
                                            } else {
                                                "https://m.youtube.com/watch?v=${item.id}"
                                            }
                                            openInAppBrowserOrPlayer(context, item.title, playUrl, ar)
                                        }
                                    }
                                    val badge = if (item.isPlaylist) (Strings.tr(store.appLanguage, "📋 قائمة تشغيل كاملة", "📋 Playlist")) else (Strings.tr(store.appLanguage, "▶️ فيديو شرح", "▶️ Video"))
                                    rCard.addView(TextView(context).apply {
                                        text = "$badge  ${if (item.meta.isNotBlank()) "• ${item.meta}" else ""}"
                                        textSize = 11f; setTypeface(null, Typeface.BOLD)
                                        setTextColor(if (item.isPlaylist) Color.parseColor("#FDE68A") else Color.parseColor("#38BDF8"))
                                    })
                                    rCard.addView(TextView(context).apply {
                                        text = item.title; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setPadding(0, dp(3), 0, dp(2))
                                    })
                                    if (item.channel.isNotBlank()) {
                                        rCard.addView(TextView(context).apply {
                                            text = "👤 ${item.channel}"; textSize = 11.5f; setTextColor(Color.parseColor("#94A3B8"))
                                        })
                                    }
                                    resultsCol.addView(rCard)
                                }
                            }
                        }.start()
                    }
                })
                searchRow.addView(TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "🌐 جوجل جوه التطبيق", "🌐 In-App Google")
                    textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = btnBg("#0284C7", "#0EA5E9", 12); setPadding(dp(10), dp(11), dp(10), dp(11))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.85f)
                    setOnClickListener {
                        if (subjIn.text.toString().trim().isBlank()) {
                            Toast.makeText(context, Strings.tr(store.appLanguage, "⚠️ اكتب اسم المادة أولاً", "⚠️ Enter subject first"), Toast.LENGTH_SHORT).show()
                            return@setOnClickListener
                        }
                        val q = buildQuery()
                        val u = "https://www.google.com/search?q=" + URLEncoder.encode(q, "UTF-8")
                        openInAppBrowserOrPlayer(context, q, u, ar)
                    }
                })
                vidCard.addView(searchRow)

                col.addView(vidCard)
                col.addView(resultsCol)
                sc.addView(col)
                hubCol.addView(sc, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            } else {
                // --- TAB 3: SMART CURRICULUM-FOCUSED EXAM AI TUTOR ---
                val chatScroll = ScrollView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f).apply { bottomMargin = dp(8) }
                }
                val chatCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(2), dp(4), dp(2), dp(8)) }
                chatScroll.addView(chatCol)

                fun addBubble(isUser: Boolean, msg: String, googleQuery: String = "") {
                    val wrap = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = if (isUser) Gravity.END else Gravity.START
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
                    }
                    wrap.addView(TextView(context).apply {
                        text = msg; textSize = 13.5f; setTextColor(Color.WHITE); setLineSpacing(dpf(2f), 1.15f)
                        background = if (isUser) btnBg("#0284C7", "#0EA5E9", 16) else cardBg("#10B981")
                        setPadding(dp(13), dp(10), dp(13), dp(10))
                        setTextIsSelectable(true)
                        maxWidth = (context.resources.displayMetrics.widthPixels * 0.86f).toInt()
                    })
                    if (!isUser && googleQuery.isNotBlank()) {
                        wrap.addView(TextView(context).apply {
                            text = Strings.tr(store.appLanguage, "🔎 عرض الشرح الكامل من جوجل داخل التطبيق", "🔎 View Full Google Curriculum Results In-App")
                            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
                            setPadding(dp(6), dp(5), dp(6), dp(2))
                            setOnClickListener {
                                val u = "https://www.google.com/search?q=" + URLEncoder.encode(googleQuery, "UTF-8")
                                openInAppBrowserOrPlayer(context, googleQuery, u, ar)
                            }
                        })
                    }
                    chatCol.addView(wrap)
                    chatScroll.post { chatScroll.fullScroll(View.FOCUS_DOWN) }
                }

                if (examAiHistory.isEmpty()) {
                    addBubble(
                        false,
                        if (ar) {
                            "أهلاً بيك يا بطل! 🎓\nأنا مدرّسك الذكي لمنهج (${store.examGrade.ifBlank { "صفّك" }} — $currentTerm).\nاسألني أي سؤال في المنهج وهبحثلك في إطار صفّك والترم بدقة (أو اضغط 🎤 المايك واسألني بصوتك)!"
                        } else {
                            "Welcome! 🎓 I'm your curriculum tutor for (${store.examGrade} — $currentTerm). Ask any study question or tap 🎤!"
                        }
                    )
                } else {
                    for ((u, m, gq) in examAiHistory) addBubble(u, m, gq)
                }
                hubCol.addView(chatScroll)

                val inputBar = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    background = cardBg("#10B981"); setPadding(dp(8), dp(6), dp(8), dp(6))
                }
                val micBtn = TextView(context).apply {
                    text = "🎤"; textSize = 18f; gravity = Gravity.CENTER; background = btnBg("#7C3AED", "#8B5CF6", 14)
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dp(6) }
                }
                val qEt = EditText(context).apply {
                    hint = if (ar) "اسأل في منهج ${store.examGrade.ifBlank { "صفّك" }}..." else "Ask a curriculum question..."
                    setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
                    background = null; textSize = 13.5f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
                }
                val sendBtn = TextView(context).apply {
                    text = Strings.tr(store.appLanguage, "إرسال", "Send"); textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                    background = btnBg("#059669", "#10B981", 14); setPadding(dp(12), dp(9), dp(12), dp(9))
                }

                val subjHint = scheduleList.map { it.subjects }.filter { it.isNotBlank() }.joinToString("، ")

                fun sendExamQ(raw: String) {
                    val q = raw.trim()
                    if (q.length < 2) return
                    qEt.setText("")
                    examAiHistory.add(Triple(true, q, ""))
                    addBubble(true, q)
                    sendBtn.isEnabled = false; sendBtn.alpha = 0.6f
                    val trackTag = if (store.examEducationTrack == "AZHAR") "الأزهر الشريف" else "التعليم العام"
                    val fullGradeCtx = "${store.examGrade} ($trackTag) $currentTerm".trim()
                    val googleQ = "$q $fullGradeCtx المنهج المصري".trim()
                    Thread {
                        val ans = MuslimAiEngine.answerExamQuestion(q, fullGradeCtx, subjHint, ar)
                        uiHandler.post {
                            examAiHistory.add(Triple(false, ans, googleQ))
                            addBubble(false, ans, googleQ)
                            sendBtn.isEnabled = true; sendBtn.alpha = 1f
                        }
                    }.start()
                }

                sendBtn.setOnClickListener { sendExamQ(qEt.text.toString()) }
                micBtn.setOnClickListener {
                    onLaunchVoice { spoken ->
                        if (spoken.isNotBlank()) { qEt.setText(spoken); sendExamQ(spoken) }
                    }
                }
                inputBar.addView(micBtn); inputBar.addView(qEt); inputBar.addView(sendBtn)
                hubCol.addView(inputBar)
            }

            bodyHost.addView(hubCol)
        }

        if (!store.examSetupDone) renderSetupWizard() else renderExamHub()
        dlg.setContentView(root)
        dlg.show()
    }
}
