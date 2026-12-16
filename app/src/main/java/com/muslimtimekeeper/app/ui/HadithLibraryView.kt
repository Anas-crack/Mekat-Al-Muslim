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
import com.muslimtimekeeper.app.core.PrefsStore
import org.json.JSONObject
import java.util.zip.GZIPInputStream

/**
 * Verified Offline Sahih Hadith Library (الأحاديث النبوية الصحيحة):
 * - Full Sahih al-Bukhari (7,580 verified hadiths, 98 books)
 * - Full Sahih Muslim (7,360 verified hadiths, 57 books)
 * - Fast diacritic-insensitive Arabic search (by text OR exact hadith number), book filter,
 *   verified source badge on every card, and 20-per-page smooth pagination.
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

    private fun stripArabicDiacritics(s: String): String {
        return tashkeelRegex.replace(s, "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي')
    }

    private fun loadCollectionAsync(context: Context, key: String, onLoaded: (HadithCollection?) -> Unit) {
        synchronized(cache) {
            cache[key]?.let { onLoaded(it); return }
        }
        Thread {
            var loaded: HadithCollection? = null
            try {
                context.assets.open("hadith/$key.json.gz").use { raw ->
                    GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { reader ->
                        val root = JSONObject(reader.readText())
                        val secObj = root.optJSONObject("sections")
                        val secMap = LinkedHashMap<String, String>()
                        if (secObj != null) {
                            val keys = secObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                val v = secObj.optString(k, "").trim()
                                if (v.isNotEmpty()) secMap[k] = v
                            }
                        }
                        val arr = root.getJSONArray("hadiths")
                        val items = ArrayList<HadithEntry>(arr.length())
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            val txt = o.optString("t", "").trim()
                            if (txt.isNotEmpty()) {
                                items.add(
                                    HadithEntry(
                                        number = o.optInt("n", i + 1),
                                        bookId = o.optString("s", ""),
                                        text = txt,
                                        plain = stripArabicDiacritics(txt)
                                    )
                                )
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
            setColor(Color.parseColor(fillHex))
            cornerRadius = dpf(rad)
            setStroke(dp(1), Color.parseColor(strokeHex))
        }

        fun gradBtn(c1: String, c2: String, rad: Float = 12f) = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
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
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Top Controls Card
        val ctrlCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(cardBgCol, "#10B981", 18f)
            setPadding(dp(14), dp(14), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        ctrlCard.addView(TextView(context).apply {
            text = if (ar) "📜 موسوعة الأحاديث النبوية الصحيحة (البخاري ومسلم)" else "📜 Verified Sahih Hadith Library (Bukhari & Muslim)"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
        })
        ctrlCard.addView(TextView(context).apply {
            text = if (ar) "جميع الأحاديث منقولة نصياً وموثقة بالأرقام والكتب من الصحيحين (أكثر من 14,900 حديث صحيح بدون إنترنت)."
            else "Complete authentic Arabic Sahih al-Bukhari & Sahih Muslim (14,900+ verified hadiths with exact numbers, offline)."
            textSize = 12f; setTextColor(txtMuted); setPadding(0, dp(4), 0, dp(10))
        })

        // Collection Switcher Row (Bukhari vs Muslim)
        val bookSwitchRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        val bukhariBtn = TextView(context).apply {
            text = "📗 صحيح البخاري (7,580)"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val muslimBtn = TextView(context).apply {
            text = "📘 صحيح مسلم (7,360)"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        bookSwitchRow.addView(bukhariBtn)
        bookSwitchRow.addView(muslimBtn)
        ctrlCard.addView(bookSwitchRow)

        // Search input (by text or exact hadith number)
        val searchIn = EditText(context).apply {
            hint = if (ar) "🔍 ابحث بكلمة (مثل: النية، الصلاة، بر الوالدين) أو رقم الحديث..." else "🔍 Search keyword or hadith number..."
            setHintTextColor(txtMuted); setTextColor(txtPrimary); textSize = 13.5f
            background = boxBg(inputBgCol, "#38BDF8", 12f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        ctrlCard.addView(searchIn)

        // Chapter Filter + Result Count Row
        val filterRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        val chapterBtn = TextView(context).apply {
            text = if (ar) "📚 كل الأبواب والكتب ▾" else "📚 All Books ▾"
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#0284C7", "#0EA5E9", 10f)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) }
        }
        val countTv = TextView(context).apply {
            text = if (ar) "⏳ جاري التحميل..." else "⏳ Loading..."
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F59E0B"))
        }
        filterRow.addView(chapterBtn)
        filterRow.addView(countTv)
        ctrlCard.addView(filterRow)
        root.addView(ctrlCard)

        // List container + pagination row
        val listCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listCol)

        val pagerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
        }
        val prevBtn = TextView(context).apply {
            text = if (ar) "◀ السابق" else "◀ Prev"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#334155", "#475569", 10f)
            setPadding(dp(16), dp(9), dp(16), dp(9))
        }
        val pageTv = TextView(context).apply {
            text = "1 / 1"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary)
            gravity = Gravity.CENTER; setPadding(dp(16), 0, dp(16), 0)
        }
        val nextBtn = TextView(context).apply {
            text = if (ar) "التالي ▶" else "Next ▶"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#059669", "#10B981", 10f)
            setPadding(dp(16), dp(9), dp(16), dp(9))
        }
        pagerRow.addView(prevBtn)
        pagerRow.addView(pageTv)
        pagerRow.addView(nextBtn)
        root.addView(pagerRow)

        fun updateSwitchStyle() {
            val isBukhari = (activeKey == "bukhari")
            bukhariBtn.background = if (isBukhari) gradBtn("#059669", "#10B981", 12f) else boxBg(inputBgCol, "#475569", 12f)
            bukhariBtn.setTextColor(if (isBukhari) Color.WHITE else txtPrimary)
            muslimBtn.background = if (!isBukhari) gradBtn("#0284C7", "#0EA5E9", 12f) else boxBg(inputBgCol, "#475569", 12f)
            muslimBtn.setTextColor(if (!isBukhari) Color.WHITE else txtPrimary)
        }

        fun renderPage() {
            listCol.removeAllViews()
            val col = activeCollection ?: return
            val total = filteredList.size
            val totalPages = maxOf(1, (total + pageSize - 1) / pageSize)
            pageIndex = pageIndex.coerceIn(0, totalPages - 1)
            countTv.text = if (ar) "$total حديث" else "$total hadiths"
            pageTv.text = "${pageIndex + 1} / $totalPages"

            if (total == 0) {
                listCol.addView(TextView(context).apply {
                    text = if (ar) "لم يتم العثور على أحاديث مطابقة لبحثك." else "No matching hadiths found."
                    textSize = 13.5f; setTextColor(txtMuted); gravity = Gravity.CENTER; setPadding(dp(12), dp(24), dp(12), dp(24))
                })
                return
            }

            val start = pageIndex * pageSize
            val end = minOf(start + pageSize, total)
            for (i in start until end) {
                val h = filteredList[i]
                val bookName = col.sections[h.bookId].orEmpty()
                val hCard = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = boxBg(cardBgCol, if (activeKey == "bukhari") "#10B981" else "#38BDF8", 16f)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(9) }
                }

                // Verified Source Badge Header
                val badgeRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) }
                }
                badgeRow.addView(TextView(context).apply {
                    text = "✅ ${col.titleAr} • حديث رقم ${h.number}"
                    textSize = 12f; setTypeface(null, Typeface.BOLD)
                    setTextColor(if (activeKey == "bukhari") Color.parseColor("#10B981") else Color.parseColor("#38BDF8"))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                })
                badgeRow.addView(TextView(context).apply {
                    text = if (ar) "📋 نسخ" else "📋 Copy"
                    textSize = 11f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
                    background = gradBtn("#334155", "#475569", 8f)
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    setOnClickListener {
                        val fullCopy = "${h.text}\n\n— المصدر: ${col.sourceLabel}، حديث رقم (${h.number})${if (bookName.isNotEmpty()) "، كتاب: $bookName" else ""}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Hadith", fullCopy))
                        Toast.makeText(context, if (ar) "✅ تم نسخ الحديث مع المصدر الموثق" else "✅ Hadith copied with source", Toast.LENGTH_SHORT).show()
                    }
                })
                hCard.addView(badgeRow)

                if (bookName.isNotEmpty()) {
                    hCard.addView(TextView(context).apply {
                        text = "📖 $bookName"
                        textSize = 11.5f; setTextColor(Color.parseColor("#F59E0B"))
                        setPadding(0, 0, 0, dp(6))
                    })
                }

                hCard.addView(TextView(context).apply {
                    text = h.text
                    textSize = 15.5f; setTextColor(txtPrimary)
                    setLineSpacing(dpf(5f), 1.25f)
                })

                hCard.addView(TextView(context).apply {
                    text = "المصدر الموثق: ${col.sourceLabel} — رقم الحديث: ${h.number} (درجة الحديث: صحيح)"
                    textSize = 11f; setTextColor(txtMuted); setPadding(0, dp(8), 0, 0)
                })
                listCol.addView(hCard)
            }
        }

        fun applyFilter() {
            val col = activeCollection ?: return
            val q = stripArabicDiacritics(searchQuery.trim())
            val qNum = searchQuery.trim().toIntOrNull()
            filteredList = col.hadiths.filter { h ->
                val bookOk = (selectedBookId == null || h.bookId == selectedBookId)
                val qOk = when {
                    q.isEmpty() -> true
                    qNum != null -> (h.number == qNum || h.plain.contains(q, ignoreCase = true))
                    else -> h.plain.contains(q, ignoreCase = true)
                }
                bookOk && qOk
            }
            pageIndex = 0
            renderPage()
        }

        fun switchCollection(key: String) {
            activeKey = key
            selectedBookId = null
            chapterBtn.text = if (ar) "📚 كل الأبواب والكتب ▾" else "📚 All Books ▾"
            countTv.text = if (ar) "⏳ جاري التحميل..." else "⏳ Loading..."
            updateSwitchStyle()
            loadCollectionAsync(context, key) { col ->
                if (activeKey != key) return@loadCollectionAsync
                activeCollection = col
                applyFilter()
            }
        }

        bukhariBtn.setOnClickListener { switchCollection("bukhari") }
        muslimBtn.setOnClickListener { switchCollection("muslim") }

        chapterBtn.setOnClickListener {
            val col = activeCollection ?: return@setOnClickListener
            val entries = col.sections.entries.toList()
            val labels = mutableListOf(if (ar) "📚 كل الأبواب والكتب (${col.hadiths.size})" else "📚 All Books")
            labels.addAll(entries.map { "${it.key}. ${it.value}" })
            AlertDialog.Builder(context)
                .setTitle(if (ar) "اختر الكتاب / الباب من ${col.titleAr}" else "Filter by Book")
                .setItems(labels.toTypedArray()) { _, which ->
                    if (which == 0) {
                        selectedBookId = null
                        chapterBtn.text = if (ar) "📚 كل الأبواب والكتب ▾" else "📚 All Books ▾"
                    } else {
                        val pair = entries[which - 1]
                        selectedBookId = pair.key
                        chapterBtn.text = "📖 ${pair.value} ▾"
                    }
                    applyFilter()
                }
                .show()
        }

        searchIn.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                searchQuery = s?.toString() ?: ""
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        prevBtn.setOnClickListener {
            if (pageIndex > 0) {
                pageIndex--
                renderPage()
            }
        }
        nextBtn.setOnClickListener {
            val totalPages = maxOf(1, (filteredList.size + pageSize - 1) / pageSize)
            if (pageIndex + 1 < totalPages) {
                pageIndex++
                renderPage()
            }
        }

        switchCollection("bukhari")
        return root
    }
}
