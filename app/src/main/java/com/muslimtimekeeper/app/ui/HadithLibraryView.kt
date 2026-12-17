package com.muslimtimekeeper.app.ui

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.widget.*
import com.muslimtimekeeper.app.core.HadithBookNames
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.Strings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * On-Demand Downloadable Sahih Hadith Library (الأحاديث النبوية الصحيحة):
 * - Works just like the Mushaf downloader: user chooses to download Sahih al-Bukhari (7,580 hadiths)
 *   and/or Sahih Muslim (7,360 hadiths) separately on demand from verified canonical CDN mirrors.
 * - Saved locally as compact .json.gz in filesDir/hadith/ so once downloaded it works 100% OFFLINE!
 */
object HadithLibraryView {

    data class HadithEntry(val number: Int, val bookId: String, val text: String, val plain: String)
    data class HadithCollection(
        val key: String,
        val titleAr: String,
        val sourceLabel: String,
        val sections: Map<String, String>,
        val hadiths: List<HadithEntry>
    )

    private val cache = mutableMapOf<String, HadithCollection>()
    private val tashkeelRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

    private fun stripArabicDiacritics(s: String): String =
        tashkeelRegex.replace(s, "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي')

    private fun bookFile(context: Context, key: String): File {
        val dir = File(context.filesDir, "hadith")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$key.json.gz")
    }

    private fun isBookDownloaded(context: Context, key: String): Boolean {
        val f = bookFile(context, key)
        return f.exists() && f.length() > 10_000L
    }

    private fun downloadUrlsFor(key: String): List<String> = listOf(
        "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-$key.min.json",
        "https://raw.githubusercontent.com/fawazahmed0/hadith-api/1/editions/ara-$key.min.json"
    )

    private fun downloadBookAsync(
        context: Context,
        key: String,
        onProgress: (Int, String) -> Unit,
        onFinished: (Boolean, String) -> Unit
    ) {
        val ui = Handler(Looper.getMainLooper())
        Thread {
            var rawJson: String? = null
            var lastErr = ""
            for (uStr in downloadUrlsFor(key)) {
                try {
                    ui.post { onProgress(10, "جاري الاتصال بالسيرفر...") }
                    val conn = (URL(uStr).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20_000
                        readTimeout = 45_000
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    if (conn.responseCode == 200) {
                        val total = conn.contentLength.coerceAtLeast(1)
                        val buf = ByteArray(16384)
                        val out = java.io.ByteArrayOutputStream()
                        var readTotal = 0
                        conn.inputStream.use { ins ->
                            while (true) {
                                val r = ins.read(buf)
                                if (r <= 0) break
                                out.write(buf, 0, r)
                                readTotal += r
                                val pct = if (total > 1000) ((readTotal * 75L) / total).toInt().coerceIn(10, 82) else 45
                                ui.post { onProgress(pct, "جاري التحميل... ${(readTotal / 1024)} KB") }
                            }
                        }
                        rawJson = out.toString("UTF-8")
                        break
                    } else {
                        lastErr = "HTTP ${conn.responseCode}"
                    }
                } catch (e: Exception) {
                    lastErr = e.message ?: "Network error"
                }
            }

            if (rawJson.isNullOrBlank()) {
                ui.post { onFinished(false, "تعذر التحميل ($lastErr) — تأكد من اتصال الإنترنت") }
                return@Thread
            }

            try {
                ui.post { onProgress(86, "جاري فهرسة الأحاديث وحفظها للعمل بدون إنترنت...") }
                val root = JSONObject(rawJson)
                val meta = root.optJSONObject("metadata")
                val sections = meta?.optJSONObject("sections") ?: JSONObject()
                val arr = root.getJSONArray("hadiths")
                val compactArr = JSONArray()
                for (i in 0 until arr.length()) {
                    val h = arr.getJSONObject(i)
                    val txt = h.optString("text", "").trim()
                    if (txt.isEmpty()) continue
                    val ref = h.optJSONObject("reference")
                    compactArr.put(JSONObject().apply {
                        put("n", h.optInt("hadithnumber", i + 1))
                        put("s", ref?.optString("book", "") ?: "")
                        put("t", txt)
                    })
                }
                val compactObj = JSONObject().apply {
                    put("name", if (key == "bukhari") "صحيح البخاري" else "صحيح مسلم")
                    put("source", if (key == "bukhari") "صحيح البخاري (الجامع الصحيح)" else "صحيح مسلم (المسند الصحيح)")
                    put("sections", sections)
                    put("hadiths", compactArr)
                }
                val target = bookFile(context, key)
                val tmp = File(target.parentFile, "$key.tmp")
                GZIPOutputStream(FileOutputStream(tmp)).use { gz ->
                    gz.write(compactObj.toString().toByteArray(Charsets.UTF_8))
                }
                if (target.exists()) target.delete()
                tmp.renameTo(target)
                synchronized(cache) { cache.remove(key) }
                ui.post {
                    onProgress(100, "تم التحميل بنجاح!")
                    onFinished(true, "تم تحميل ${compactArr.length()} حديث صحيح بنجاح!")
                }
            } catch (e: Exception) {
                ui.post { onFinished(false, "خطأ في الحفظ: ${e.message}") }
            }
        }.start()
    }

    private fun loadLocalCollectionAsync(context: Context, key: String, onLoaded: (HadithCollection?) -> Unit) {
        synchronized(cache) {
            cache[key]?.let { onLoaded(it); return }
        }
        val f = bookFile(context, key)
        if (!f.exists() || f.length() < 10_000L) {
            onLoaded(null)
            return
        }
        Thread {
            var loaded: HadithCollection? = null
            try {
                GZIPInputStream(FileInputStream(f)).bufferedReader(Charsets.UTF_8).use { reader ->
                    val root = JSONObject(reader.readText())
                    val secObj = root.optJSONObject("sections")
                    val secMap = LinkedHashMap<String, String>()
                    if (secObj != null) {
                        val rawKeys = mutableListOf<String>()
                        val keys = secObj.keys()
                        while (keys.hasNext()) rawKeys.add(keys.next())
                        rawKeys.sortWith(compareBy({ it.toIntOrNull() ?: Int.MAX_VALUE }, { it }))
                        for (k in rawKeys) {
                            val v = secObj.optString(k, "").trim()
                            if (v.isNotEmpty() || (key == "muslim" && k == "0")) {
                                secMap[k] = v
                            }
                        }
                    }
                    val arr = root.getJSONArray("hadiths")
                    val items = ArrayList<HadithEntry>(arr.length())
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        val txt = o.optString("t", "").trim()
                        if (txt.isNotEmpty()) {
                            items.add(HadithEntry(o.optInt("n", i + 1), o.optString("s", ""), txt, stripArabicDiacritics(txt)))
                        }
                    }
                    loaded = HadithCollection(
                        key = key,
                        titleAr = root.optString("name", if (key == "bukhari") "صحيح البخاري" else "صحيح مسلم"),
                        sourceLabel = root.optString("source", if (key == "bukhari") "صحيح البخاري (الجامع الصحيح)" else "صحيح مسلم (المسند الصحيح)"),
                        sections = secMap,
                        hadiths = items
                    )
                    synchronized(cache) { cache[key] = loaded!! }
                }
            } catch (_: Exception) { }
            Handler(Looper.getMainLooper()).post { onLoaded(loaded) }
        }.start()
    }

    fun build(context: Context, store: PrefsStore): View {
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        fun dpf(v: Float): Float = v * dm.density
        val ar = store.isArabic
        val isDark = store.isDarkMode
        val txtPrimary = if (isDark) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val txtMuted = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")
        val cardBgCol = if (isDark) "#111C2E" else "#FFFFFF"
        val inputBgCol = if (isDark) "#1E293B" else "#F1F5F9"

        fun boxBg(fillHex: String, strokeHex: String, rad: Float = 16f) = GradientDrawable().apply {
            setColor(Color.parseColor(fillHex)); cornerRadius = dpf(rad); setStroke(dp(1), Color.parseColor(strokeHex))
        }
        fun gradBtn(c1: String, c2: String, rad: Float = 12f) = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dpf(rad) }

        var activeKey = "bukhari"
        var activeCollection: HadithCollection? = null
        var selectedBookId: String? = null
        var searchQuery = ""
        var filteredList: List<HadithEntry> = emptyList()
        var pageIndex = 0
        val pageSize = 20

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // Top Switcher Card (Bukhari / Muslim — each downloadable separately!)
        val ctrlCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(cardBgCol, "#10B981", 18f)
            setPadding(dp(14), dp(14), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        ctrlCard.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "📜 موسوعة الأحاديث النبوية (تحميل اختياري للعمل بدون إنترنت)", "📜 Sahih Hadith Library (Downloadable Offline Books)")
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
        })
        ctrlCard.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "اختر تحميل صحيح البخاري وحده أو صحيح مسلم وحده أو كليهما — وبعد التحميل يعمل الكتاب بالكامل بدون إنترنت مع توثيق المصادر والأرقام.", "Download Sahih al-Bukhari or Sahih Muslim separately — works 100% offline with verified sources.")
            textSize = 12f; setTextColor(txtMuted); setPadding(0, dp(4), 0, dp(10))
        })

        val bookSwitchRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val bukhariBtn = TextView(context).apply {
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val muslimBtn = TextView(context).apply {
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER; setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bookSwitchRow.addView(bukhariBtn); bookSwitchRow.addView(muslimBtn)
        ctrlCard.addView(bookSwitchRow)
        root.addView(ctrlCard)

        // Dynamic Body Container (shows either Download Card OR Search + Hadith Reader!)
        val bodyCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        root.addView(bodyCol)

        fun updateSwitchLabels() {
            val bDown = isBookDownloaded(context, "bukhari")
            val mDown = isBookDownloaded(context, "muslim")
            bukhariBtn.text = if (bDown) "📗 صحيح البخاري ✅" else "📗 صحيح البخاري ⬇️"
            muslimBtn.text = if (mDown) "📘 صحيح مسلم ✅" else "📘 صحيح مسلم ⬇️"
            val isB = (activeKey == "bukhari")
            bukhariBtn.background = if (isB) gradBtn("#059669", "#10B981", 12f) else boxBg(inputBgCol, "#475569", 12f)
            bukhariBtn.setTextColor(if (isB) Color.WHITE else txtPrimary)
            muslimBtn.background = if (!isB) gradBtn("#0284C7", "#0EA5E9", 12f) else boxBg(inputBgCol, "#475569", 12f)
            muslimBtn.setTextColor(if (!isB) Color.WHITE else txtPrimary)
        }

        lateinit var renderBookState: () -> Unit

        fun showDownloadPrompt(key: String) {
            bodyCol.removeAllViews()
            val titleAr = if (key == "bukhari") "صحيح البخاري كاملاً (7,580 حديثاً)" else "صحيح مسلم كاملاً (7,360 حديثاً)"
            val sizeNote = if (key == "bukhari") "الحجم بعد الضغط ≈ 1.4 ميجابايت فقط" else "الحجم بعد الضغط ≈ 1.1 ميجابايت فقط"
            val dlCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = boxBg(cardBgCol, "#0EA5E9", 18f)
                setPadding(dp(18), dp(20), dp(18), dp(20))
                gravity = Gravity.CENTER_HORIZONTAL
            }
            dlCard.addView(TextView(context).apply {
                text = if (key == "bukhari") "📗" else "📘"; textSize = 42f; gravity = Gravity.CENTER
            })
            dlCard.addView(TextView(context).apply {
                text = titleAr; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary); gravity = Gravity.CENTER
                setPadding(0, dp(6), 0, dp(4))
            })
            dlCard.addView(TextView(context).apply {
                text = "الكتاب غير محمّل بعد على جهازك.\n$sizeNote — بعد التحميل يعمل بدون إنترنت تماماً."
                textSize = 12.5f; setTextColor(txtMuted); gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(14))
            })
            val progBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100; progress = 0; visibility = View.GONE
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(10)).apply { bottomMargin = dp(8) }
            }
            val progTv = TextView(context).apply {
                textSize = 12f; setTextColor(Color.parseColor("#38BDF8")); gravity = Gravity.CENTER; visibility = View.GONE
                setPadding(0, 0, 0, dp(8))
            }
            val dlBtn = TextView(context).apply {
                text = "⬇️ تحميل $titleAr الآن"
                textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = gradBtn("#059669", "#10B981", 14f)
                setPadding(dp(16), dp(13), dp(16), dp(13))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            dlBtn.setOnClickListener {
                dlBtn.isEnabled = false
                dlBtn.alpha = 0.6f
                progBar.visibility = View.VISIBLE
                progTv.visibility = View.VISIBLE
                downloadBookAsync(
                    context = context,
                    key = key,
                    onProgress = { pct, msg ->
                        progBar.progress = pct
                        progTv.text = "$msg ($pct%)"
                    },
                    onFinished = { ok, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        if (ok) {
                            updateSwitchLabels()
                            renderBookState()
                        } else {
                            dlBtn.isEnabled = true
                            dlBtn.alpha = 1f
                        }
                    }
                )
            }
            dlCard.addView(progBar); dlCard.addView(progTv); dlCard.addView(dlBtn)
            bodyCol.addView(dlCard)
        }

        fun showReaderUi(col: HadithCollection) {
            bodyCol.removeAllViews()
            selectedBookId = null
            searchQuery = ""
            pageIndex = 0
            filteredList = col.hadiths

            val searchIn = EditText(context).apply {
                hint = Strings.tr(store.appLanguage, "🔍 ابحث بكلمة (مثل: النية، الصلاة، بر الوالدين) أو رقم الحديث...", "🔍 Search keyword or hadith number...")
                setHintTextColor(txtMuted); setTextColor(txtPrimary); textSize = 13.5f
                background = boxBg(inputBgCol, "#38BDF8", 12f); setPadding(dp(12), dp(10), dp(12), dp(10))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            bodyCol.addView(searchIn)

            val filterRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
            }
            val chapterBtn = TextView(context).apply {
                text = "📚 كل الأبواب (${col.sections.size}) ▾"
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = gradBtn("#0284C7", "#0EA5E9", 10f); setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
            }
            val delBtn = TextView(context).apply {
                text = "🗑️ حذف الكتاب"
                textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                background = gradBtn("#B91C1C", "#DC2626", 10f); setPadding(dp(10), dp(8), dp(10), dp(8))
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle("حذف ${col.titleAr}؟")
                        .setMessage("سيتم حذف نسخة الكتاب من جهازك ويمكنك إعادة تحميله في أي وقت.")
                        .setPositiveButton("حذف") { _, _ ->
                            bookFile(context, col.key).delete()
                            synchronized(cache) { cache.remove(col.key) }
                            updateSwitchLabels()
                            renderBookState()
                        }
                        .setNegativeButton("إلغاء", null)
                        .show()
                }
            }
            filterRow.addView(chapterBtn); filterRow.addView(delBtn)
            bodyCol.addView(filterRow)

            val countTv = TextView(context).apply {
                textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
                setPadding(dp(2), 0, dp(2), dp(6))
            }
            bodyCol.addView(countTv)

            val listCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            bodyCol.addView(listCol)

            val pagerRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER; setPadding(0, dp(8), 0, dp(12)) }
            val prevBtn = TextView(context).apply {
                text = "◀ السابق"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradBtn("#334155", "#475569", 10f); setPadding(dp(16), dp(9), dp(16), dp(9))
            }
            val pageTv = TextView(context).apply {
                textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary); setPadding(dp(16), 0, dp(16), 0)
            }
            val nextBtn = TextView(context).apply {
                text = "التالي ▶"; textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                background = gradBtn("#059669", "#10B981", 10f); setPadding(dp(16), dp(9), dp(16), dp(9))
            }
            pagerRow.addView(prevBtn); pagerRow.addView(pageTv); pagerRow.addView(nextBtn)
            bodyCol.addView(pagerRow)

            fun renderPage() {
                listCol.removeAllViews()
                val total = filteredList.size
                val totalPages = maxOf(1, (total + pageSize - 1) / pageSize)
                pageIndex = pageIndex.coerceIn(0, totalPages - 1)
                countTv.text = "النتائج: $total حديث موثق من ${col.titleAr}"
                pageTv.text = "${pageIndex + 1} / $totalPages"
                if (total == 0) {
                    listCol.addView(TextView(context).apply {
                        text = "لا توجد أحاديث مطابقة للبحث."; textSize = 13.5f; setTextColor(txtMuted); gravity = Gravity.CENTER; setPadding(dp(12), dp(24), dp(12), dp(24))
                    })
                    return
                }
                val start = pageIndex * pageSize
                val end = minOf(start + pageSize, total)
                for (i in start until end) {
                    val h = filteredList[i]
                    val bookName = HadithBookNames.resolve(col.key, h.bookId, col.sections[h.bookId].orEmpty(), store.appLanguage)
                    val hCard = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        background = boxBg(cardBgCol, if (col.key == "bukhari") "#10B981" else "#38BDF8", 16f)
                        setPadding(dp(14), dp(12), dp(14), dp(12))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(9) }
                    }
                    val badgeRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                    badgeRow.addView(TextView(context).apply {
                        text = "✅ ${col.titleAr} • حديث رقم ${h.number}"
                        textSize = 12f; setTypeface(null, Typeface.BOLD)
                        setTextColor(if (col.key == "bukhari") Color.parseColor("#10B981") else Color.parseColor("#38BDF8"))
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    })
                    badgeRow.addView(TextView(context).apply {
                        text = "📋 نسخ"; textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                        background = gradBtn("#334155", "#475569", 8f); setPadding(dp(8), dp(4), dp(8), dp(4))
                        setOnClickListener {
                            val txtCopy = "${h.text}\n\n— المصدر: ${col.sourceLabel}، حديث رقم (${h.number})${if (bookName.isNotEmpty()) "، كتاب: $bookName" else ""}"
                            (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Hadith", txtCopy))
                            Toast.makeText(context, "✅ تم نسخ الحديث بالمصدر", Toast.LENGTH_SHORT).show()
                        }
                    })
                    hCard.addView(badgeRow)
                    if (bookName.isNotEmpty()) {
                        hCard.addView(TextView(context).apply {
                            text = "📖 $bookName"; textSize = 11.5f; setTextColor(Color.parseColor("#F59E0B")); setPadding(0, dp(4), 0, dp(4))
                        })
                    }
                    hCard.addView(TextView(context).apply {
                        text = h.text; textSize = 15.5f; setTextColor(txtPrimary); setLineSpacing(dpf(5f), 1.25f); setPadding(0, dp(4), 0, 0)
                    })
                    hCard.addView(TextView(context).apply {
                        text = "المصدر الموثق: ${col.sourceLabel} — رقم الحديث: ${h.number} (صحيح)"
                        textSize = 11f; setTextColor(txtMuted); setPadding(0, dp(8), 0, 0)
                    })
                    listCol.addView(hCard)
                }
            }

            fun applyFilter() {
                val q = stripArabicDiacritics(searchQuery.trim())
                val qNum = searchQuery.trim().toIntOrNull()
                filteredList = col.hadiths.filter { h ->
                    (selectedBookId == null || h.bookId == selectedBookId) && when {
                        q.isEmpty() -> true
                        qNum != null -> (h.number == qNum || h.plain.contains(q, ignoreCase = true))
                        else -> h.plain.contains(q, ignoreCase = true)
                    }
                }
                pageIndex = 0
                renderPage()
            }

            chapterBtn.setOnClickListener {
                val entries = col.sections.entries.map {
                    it.key to HadithBookNames.resolve(col.key, it.key, it.value, store.appLanguage)
                }
                val allLbl = Strings.tr(store.appLanguage, "📚 كل الأبواب (${col.hadiths.size})", "📚 All Chapters (${col.hadiths.size})")
                val labels = mutableListOf(allLbl)
                labels.addAll(entries.map { "${it.first}. ${it.second}" })
                AlertDialog.Builder(context)
                    .setTitle(Strings.tr(store.appLanguage, "اختر الباب من ${col.titleAr}", "Choose Chapter — ${col.titleAr}"))
                    .setItems(labels.toTypedArray()) { _, which ->
                        if (which == 0) {
                            selectedBookId = null
                            chapterBtn.text = Strings.tr(store.appLanguage, "📚 كل الأبواب (${col.sections.size}) ▾", "📚 All Chapters (${col.sections.size}) ▾")
                        } else {
                            val p = entries[which - 1]
                            selectedBookId = p.first
                            chapterBtn.text = "📖 ${p.second} ▾"
                        }
                        applyFilter()
                    }
                    .show()
            }

            searchIn.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { searchQuery = s?.toString() ?: ""; applyFilter() }
                override fun afterTextChanged(s: Editable?) {}
            })
            prevBtn.setOnClickListener { if (pageIndex > 0) { pageIndex--; renderPage() } }
            nextBtn.setOnClickListener {
                val totalPages = maxOf(1, (filteredList.size + pageSize - 1) / pageSize)
                if (pageIndex + 1 < totalPages) { pageIndex++; renderPage() }
            }
            renderPage()
        }

        renderBookState = {
            updateSwitchLabels()
            if (!isBookDownloaded(context, activeKey)) {
                showDownloadPrompt(activeKey)
            } else {
                bodyCol.removeAllViews()
                bodyCol.addView(TextView(context).apply {
                    text = "⏳ جاري فتح الكتاب..."; textSize = 14f; setTextColor(txtMuted); gravity = Gravity.CENTER; setPadding(dp(12), dp(28), dp(12), dp(28))
                })
                val k = activeKey
                loadLocalCollectionAsync(context, k) { col ->
                    if (activeKey != k) return@loadLocalCollectionAsync
                    if (col != null) {
                        activeCollection = col
                        showReaderUi(col)
                    } else {
                        showDownloadPrompt(k)
                    }
                }
            }
        }

        bukhariBtn.setOnClickListener { activeKey = "bukhari"; renderBookState() }
        muslimBtn.setOnClickListener { activeKey = "muslim"; renderBookState() }

        renderBookState()
        return root
    }
}
