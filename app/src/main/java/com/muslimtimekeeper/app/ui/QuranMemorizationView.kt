package com.muslimtimekeeper.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.QuranData
import android.util.JsonReader
import java.io.File
import java.io.InputStreamReader
import kotlin.math.abs

/**
 * Authentic 604-Page Madinah Mushaf Memorization & Voice Self-Review:
 * - Renders the exact 604 Mushaf pages with ornate Surah headers, Bismillah, and Ayah medallions.
 * - Supports horizontal swipe (left/right) AND ◀ / ▶ buttons to flip pages 1..604 smoothly.
 * - Lets user pick Surah + From Ayah + To Ayah.
 * - When hiding or recording with mic, masks ONLY the selected Ayah range with an opaque
 *   sage-green cover (#CFE0CC) while keeping the Ayah numbers ﴿١﴾ ﴿٢﴾ visible and leaving all
 *   other verses/headers on the page readable.
 * - Stopping recording immediately reveals the masked verses + shows an audio player for self-review.
 */
object QuranMemorizationView {

    data class PageAyah(val surah: Int, val surahName: String, val ayah: Int, val juz: Int, val text: String)

    @Volatile
    private var cachedPages: Map<Int, List<PageAyah>>? = null

    private fun loadPagesAsync(context: Context, onLoaded: (Map<Int, List<PageAyah>>, String?) -> Unit) {
        val existing = cachedPages
        if (existing != null && existing.isNotEmpty()) {
            onLoaded(existing, null)
            return
        }
        Thread {
            val map = HashMap<Int, List<PageAyah>>(604)
            var errMsg: String? = null
            try {
                context.assets.open("quran/quran_mushaf_pages.json").use { ins ->
                    JsonReader(InputStreamReader(ins, Charsets.UTF_8)).use { jr ->
                        jr.beginObject()
                        while (jr.hasNext()) {
                            val pNum = jr.nextName().toIntOrNull()
                            if (pNum == null) {
                                jr.skipValue()
                                continue
                            }
                            val list = ArrayList<PageAyah>(16)
                            jr.beginArray()
                            while (jr.hasNext()) {
                                var s = 1; var sn = ""; var a = 1; var j = 1; var t = ""
                                jr.beginObject()
                                while (jr.hasNext()) {
                                    when (jr.nextName()) {
                                        "s" -> s = jr.nextInt()
                                        "sn" -> sn = jr.nextString()
                                        "a" -> a = jr.nextInt()
                                        "j" -> j = jr.nextInt()
                                        "t" -> t = jr.nextString()
                                        else -> jr.skipValue()
                                    }
                                }
                                jr.endObject()
                                list.add(PageAyah(s, sn, a, j, t))
                            }
                            jr.endArray()
                            map[pNum] = list
                        }
                        jr.endObject()
                    }
                }
            } catch (e: Exception) {
                errMsg = e.message ?: "Error loading Quran"
            }
            if (map.isNotEmpty()) cachedPages = map
            Handler(Looper.getMainLooper()).post { onLoaded(map, errMsg) }
        }.start()
    }

    private fun toArabicDigits(n: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return n.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

    @SuppressLint("ClickableViewAccessibility")
    fun build(activity: Activity, store: PrefsStore): View {
        val context: Context = activity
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

        val uiHandler = Handler(Looper.getMainLooper())
        val recFile = File(context.cacheDir, "mushaf_mem_recitation.3gp")
        var recorder: MediaRecorder? = null
        var player: MediaPlayer? = null
        var isRecording = false
        var isPlaying = false
        var recStartMs = 0L

        var pagesMap: Map<Int, List<PageAyah>> = emptyMap()
        var currentPage = store.lastMushafPage.coerceIn(1, 604)
        var selectedSurah = QuranData.getSurahForPage(currentPage).number
        var fromAyah = 1
        var toAyah = minOf(5, QuranData.surahs[selectedSurah - 1].ayahs)
        var maskSelected = false

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // 1. Controls Card (Surah + From/To Ayah + Mic Record & Selective Hide)
        val ctrlCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(cardBgCol, "#10B981", 18f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        ctrlCard.addView(TextView(context).apply {
            text = if (ar) "🎙️ الحفظ والتسميع على المصحف الشريف" else "🎙️ Mushaf Memorization & Voice Review"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
        })
        ctrlCard.addView(TextView(context).apply {
            text = if (ar) "حدد السورة والآيات (من – إلى)، ثم اضغط «ابدأ التسميع» لتُظلَّل الآيات المحددة فقط بلون أخضر هادئ مع بقاء أرقامها ظاهرة، وعند الإيقاف تظهر فوراً لتسمع تسجيلك."
            else "Select Surah & Ayah range (From–To), tap Record to mask only those verses while keeping numbers visible, then stop to review your voice."
            textSize = 12f; setTextColor(txtMuted); setPadding(0, dp(3), 0, dp(10))
        })

        // Surah + Page flip row
        val navRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val prevPageBtn = TextView(context).apply {
            text = "◀"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#334155", "#475569", 10f); setPadding(dp(14), dp(9), dp(14), dp(9))
        }
        val surahBtn = TextView(context).apply {
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary); gravity = Gravity.CENTER
            background = boxBg(inputBgCol, "#38BDF8", 10f); setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(6); marginEnd = dp(6) }
        }
        val nextPageBtn = TextView(context).apply {
            text = "▶"; textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#334155", "#475569", 10f); setPadding(dp(14), dp(9), dp(14), dp(9))
        }
        navRow.addView(prevPageBtn); navRow.addView(surahBtn); navRow.addView(nextPageBtn)
        ctrlCard.addView(navRow)

        // From Ayah -> To Ayah Selector Row
        val rangeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        }
        val fromAyahBtn = TextView(context).apply {
            text = "من آية: $fromAyah ▾"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary); gravity = Gravity.CENTER
            background = boxBg(inputBgCol, "#10B981", 10f); setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val toAyahBtn = TextView(context).apply {
            text = "إلى آية: $toAyah ▾"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary); gravity = Gravity.CENTER
            background = boxBg(inputBgCol, "#10B981", 10f); setPadding(dp(10), dp(9), dp(10), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        rangeRow.addView(fromAyahBtn); rangeRow.addView(toAyahBtn)
        ctrlCard.addView(rangeRow)

        // Record & Selective Hide Toggle Row
        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        }
        val recBtn = TextView(context).apply {
            text = if (ar) "🎙️ ابدأ التسميع (إخفاء المحدد)" else "🎙️ Record (Mask Range)"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#059669", "#10B981", 12f); setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.45f).apply { marginEnd = dp(6) }
        }
        val hideToggleBtn = TextView(context).apply {
            text = if (ar) "👁️ إخفاء المحدد" else "👁️ Mask"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#D97706", "#F59E0B", 12f); setPadding(dp(10), dp(11), dp(10), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.85f)
        }
        actionRow.addView(recBtn); actionRow.addView(hideToggleBtn)
        ctrlCard.addView(actionRow)

        val recTimerTv = TextView(context).apply {
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER; visibility = View.GONE; setPadding(0, dp(6), 0, 0)
        }
        ctrlCard.addView(recTimerTv)

        // Inline Self-Review Audio Player
        val playBar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(if (isDark) "#0B2938" else "#E0F2FE", "#38BDF8", 12f)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            visibility = if (recFile.exists() && recFile.length() > 300L) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        val playBtn = TextView(context).apply {
            text = if (ar) "▶️ استمع لتسميعك وراجع أخطاءك" else "▶️ Play Recitation & Review"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#0284C7", "#38BDF8", 10f); setPadding(dp(10), dp(10), dp(10), dp(10))
        }
        val playProgress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(6) }
        }
        playBar.addView(playBtn); playBar.addView(playProgress)
        ctrlCard.addView(playBar)
        root.addView(ctrlCard)

        // 2. Authentic Cream Parchment Mushaf Page Container (Swipeable Left/Right!)
        val mushafPageCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#FDF8EE"))
                cornerRadius = dpf(16f)
                setStroke(dp(2), Color.parseColor("#C7A66B"))
            }
            setPadding(dp(14), dp(12), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // Top Mushaf Info Strip (Surah Name | Juz | Page)
        val pageTopStrip = TextView(context).apply {
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#785A28"))
            gravity = Gravity.CENTER
            background = boxBg("#F3EAD3", "#D4B982", 10f)
            setPadding(dp(10), dp(5), dp(10), dp(5))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        mushafPageCard.addView(pageTopStrip)

        // Dynamic Page Body (Surah ornate banners + Bismillah + Verses with selective opaque sage-green mask)
        val pageContentCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        mushafPageCard.addView(pageContentCol)

        // Bottom Page Footer hint
        val pageFooterTv = TextView(context).apply {
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#785A28"))
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, 0)
        }
        mushafPageCard.addView(pageFooterTv)
        root.addView(mushafPageCard)

        val MASK_SAGE = Color.parseColor("#CFE0CC") // Solid opaque sage green matching reference
        val INK_DARK = Color.parseColor("#1E293B")  // Crisp dark Mushaf ink

        fun renderMushafPage() {
            val sInfo = QuranData.surahs[(selectedSurah - 1).coerceIn(0, QuranData.surahs.lastIndex)]
            fromAyah = fromAyah.coerceIn(1, sInfo.ayahs)
            toAyah = toAyah.coerceIn(fromAyah, sInfo.ayahs)
            fromAyahBtn.text = "من آية: $fromAyah ▾"
            toAyahBtn.text = "إلى آية: $toAyah ▾"
            val pageSurah = QuranData.getSurahForPage(currentPage)
            surahBtn.text = "📖 سورة ${pageSurah.nameAr} • صفحة $currentPage ▾"

            val shouldMask = isRecording || maskSelected
            hideToggleBtn.text = if (maskSelected) (if (ar) "👁️ إظهار المحدد" else "👁️ Reveal") else (if (ar) "👁️ إخفاء المحدد" else "👁️ Mask")
            hideToggleBtn.background = if (maskSelected) gradBtn("#0284C7", "#0EA5E9", 12f) else gradBtn("#D97706", "#F59E0B", 12f)

            val entries = pagesMap[currentPage]
            if (entries.isNullOrEmpty()) {
                pageContentCol.removeAllViews()
                pageContentCol.addView(TextView(context).apply {
                    text = "⏳ جاري تحميل صفحات المصحف..."; textSize = 14f; setTextColor(INK_DARK); gravity = Gravity.CENTER; setPadding(0, dp(30), 0, dp(30))
                })
                return
            }

            val juzNum = entries.firstOrNull()?.juz ?: QuranData.getJuzForPage(currentPage)
            pageTopStrip.text = "📖 ${pageSurah.nameAr}   •   الجزء ${toArabicDigits(juzNum)}   •   صفحة ${toArabicDigits(currentPage)}"
            pageFooterTv.text = "◄  اسحب يميناً أو يساراً لتقليب الصفحات  (${currentPage} / 604)  ►"

            pageContentCol.removeAllViews()

            // Group contiguous verses by Surah on this page so multi-Surah pages render ornate headers cleanly
            var idx = 0
            while (idx < entries.size) {
                val curS = entries[idx].surah
                val curSName = entries[idx].surahName
                val group = mutableListOf<PageAyah>()
                while (idx < entries.size && entries[idx].surah == curS) {
                    group.add(entries[idx])
                    idx++
                }

                // If Ayah 1 is on this page, draw ornate Surah Banner + Bismillah (always visible!)
                if (group.first().ayah == 1) {
                    pageContentCol.addView(TextView(context).apply {
                        text = "۞  $curSName  ۞"
                        textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#5C4018"))
                        gravity = Gravity.CENTER
                        background = GradientDrawable().apply {
                            setColor(Color.parseColor("#EFE2C4"))
                            cornerRadius = dpf(10f)
                            setStroke(dp(1), Color.parseColor("#C7A66B"))
                        }
                        setPadding(dp(10), dp(7), dp(10), dp(7))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                            topMargin = dp(4); bottomMargin = dp(6)
                        }
                    })
                    if (curS != 1 && curS != 9) {
                        pageContentCol.addView(TextView(context).apply {
                            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                            textSize = 17.5f; setTypeface(null, Typeface.BOLD); setTextColor(INK_DARK)
                            gravity = Gravity.CENTER
                            setPadding(0, dp(2), 0, dp(8))
                        })
                    }
                }

                // Render continuous Mushaf paragraph with selective opaque sage-green mask ONLY on [fromAyah..toAyah]
                val ssb = SpannableStringBuilder()
                for (ay in group) {
                    val isTargeted = shouldMask && (ay.surah == selectedSurah) && (ay.ayah in fromAyah..toAyah)
                    val startTxt = ssb.length
                    ssb.append(ay.text).append(" ")
                    val endTxt = ssb.length
                    if (isTargeted) {
                        // Solid opaque sage-green background + identical text color = 100% hidden, zero bleed-through!
                        ssb.setSpan(BackgroundColorSpan(MASK_SAGE), startTxt, endTxt, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        ssb.setSpan(ForegroundColorSpan(MASK_SAGE), startTxt, endTxt, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    // Ayah medallion ﴿١﴾ stays clearly visible even when the verse words are masked!
                    val startNum = ssb.length
                    ssb.append("﴿").append(toArabicDigits(ay.ayah)).append("﴾ ")
                    val endNum = ssb.length
                    if (isTargeted) {
                        ssb.setSpan(BackgroundColorSpan(MASK_SAGE), startNum, endNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        ssb.setSpan(ForegroundColorSpan(Color.parseColor("#3F5E43")), startNum, endNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    } else {
                        ssb.setSpan(ForegroundColorSpan(Color.parseColor("#8C6226")), startNum, endNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }

                pageContentCol.addView(TextView(context).apply {
                    text = ssb
                    textSize = 20.5f
                    setTextColor(INK_DARK)
                    gravity = Gravity.CENTER
                    setLineSpacing(dpf(8f), 1.38f)
                    setPadding(dp(2), dp(2), dp(2), dp(8))
                })
            }
        }

        fun goToPage(page: Int) {
            currentPage = page.coerceIn(1, 604)
            store.lastMushafPage = currentPage
            renderMushafPage()
        }

        fun jumpToAyahPage(surahNum: Int, ayahNum: Int) {
            for (p in 1..604) {
                val list = pagesMap[p] ?: continue
                if (list.any { it.surah == surahNum && it.ayah == ayahNum }) {
                    currentPage = p
                    store.lastMushafPage = p
                    break
                }
            }
            renderMushafPage()
        }

        // Horizontal Swipe Gesture on the Mushaf page to flip pages!
        val swipeDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val dx = e2.x - e1.x
                val dy = e2.y - e1.y
                if (abs(dx) > abs(dy) && abs(dx) > dpf(45f)) {
                    // Arabic Mushaf flips right-to-left: swipe right -> next page, swipe left -> prev page
                    if (dx > 0) {
                        if (currentPage < 604) goToPage(currentPage + 1)
                    } else {
                        if (currentPage > 1) goToPage(currentPage - 1)
                    }
                    return true
                }
                return false
            }
        })
        mushafPageCard.setOnTouchListener { _, ev -> swipeDetector.onTouchEvent(ev) }

        val timerTick = object : Runnable {
            override fun run() {
                if (isRecording) {
                    val sec = ((System.currentTimeMillis() - recStartMs) / 1000L).toInt()
                    recTimerTv.text = String.format("🔴 جاري التسجيل... %02d:%02d", sec / 60, sec % 60)
                    uiHandler.postDelayed(this, 400L)
                }
            }
        }
        val playTick = object : Runnable {
            override fun run() {
                val p = player
                if (isPlaying && p != null) {
                    try {
                        val dur = p.duration.coerceAtLeast(1)
                        playProgress.progress = ((p.currentPosition * 100L) / dur).toInt().coerceIn(0, 100)
                        uiHandler.postDelayed(this, 200L)
                    } catch (_: Exception) { }
                }
            }
        }

        fun stopPlayback() {
            isPlaying = false
            uiHandler.removeCallbacks(playTick)
            try { player?.stop() } catch (_: Exception) { }
            try { player?.release() } catch (_: Exception) { }
            player = null
            playProgress.progress = 0
            playBtn.text = if (ar) "▶️ استمع لتسميعك وراجع أخطاءك" else "▶️ Play Recitation & Review"
            playBtn.background = gradBtn("#0284C7", "#38BDF8", 10f)
        }

        fun stopRecording() {
            if (!isRecording) return
            isRecording = false
            maskSelected = false
            uiHandler.removeCallbacks(timerTick)
            try { recorder?.stop() } catch (_: Exception) { }
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            recTimerTv.visibility = View.GONE
            recBtn.text = if (ar) "🎙️ ابدأ التسميع من جديد (إخفاء المحدد)" else "🎙️ Record Again"
            recBtn.background = gradBtn("#059669", "#10B981", 12f)
            renderMushafPage()
            val okFile = recFile.exists() && recFile.length() > 300L
            playBar.visibility = if (okFile) View.VISIBLE else View.GONE
            Toast.makeText(
                context,
                if (okFile) "✅ تم إيقاف التسجيل وإظهار الآيات — اضغط «استمع لتسميعك» للمراجعة!" else "⚠️ التسجيل قصير جداً، جرّب مرة أخرى",
                Toast.LENGTH_SHORT
            ).show()
        }

        fun startRecording() {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.RECORD_AUDIO), 4401)
                Toast.makeText(context, "🎙️ اسمح بإذن الميكروفون ثم اضغط «ابدأ التسميع» مرة أخرى", Toast.LENGTH_LONG).show()
                return
            }
            stopPlayback()
            try {
                if (recFile.exists()) recFile.delete()
                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                mr.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP)
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB)
                mr.setOutputFile(recFile.absolutePath)
                mr.prepare()
                mr.start()
                recorder = mr
                isRecording = true
                recStartMs = System.currentTimeMillis()
                playBar.visibility = View.GONE
                recBtn.text = if (ar) "⏹️ إيقاف التسميع وإظهار الآيات" else "⏹️ Stop & Reveal"
                recBtn.background = gradBtn("#DC2626", "#EF4444", 12f)
                recTimerTv.visibility = View.VISIBLE
                renderMushafPage()
                uiHandler.post(timerTick)
            } catch (e: Exception) {
                isRecording = false
                renderMushafPage()
                Toast.makeText(context, "⚠️ تعذر تشغيل الميكروفون: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        recBtn.setOnClickListener { if (isRecording) stopRecording() else startRecording() }
        hideToggleBtn.setOnClickListener {
            if (isRecording) return@setOnClickListener
            maskSelected = !maskSelected
            renderMushafPage()
        }
        playBtn.setOnClickListener {
            if (isPlaying) {
                stopPlayback()
            } else if (recFile.exists() && recFile.length() > 300L) {
                try {
                    val mp = MediaPlayer().apply {
                        setDataSource(recFile.absolutePath)
                        setOnCompletionListener { uiHandler.post { stopPlayback() } }
                        prepare()
                        start()
                    }
                    player = mp
                    isPlaying = true
                    playBtn.text = if (ar) "⏸️ إيقاف الاستماع" else "⏸️ Stop Playback"
                    playBtn.background = gradBtn("#D97706", "#F59E0B", 10f)
                    uiHandler.post(playTick)
                } catch (_: Exception) {
                    stopPlayback()
                }
            }
        }

        prevPageBtn.setOnClickListener { if (currentPage > 1) goToPage(currentPage - 1) }
        nextPageBtn.setOnClickListener { if (currentPage < 604) goToPage(currentPage + 1) }

        surahBtn.setOnClickListener {
            val items = QuranData.surahs.map { "${it.number}. سورة ${it.nameAr} (${it.ayahs} آية • ص ${it.startPage})" }.toTypedArray()
            AlertDialog.Builder(context)
                .setTitle(if (ar) "اختر السورة للحفظ" else "Choose Surah")
                .setItems(items) { _, which ->
                    val s = QuranData.surahs[which]
                    selectedSurah = s.number
                    fromAyah = 1
                    toAyah = minOf(5, s.ayahs)
                    goToPage(s.startPage)
                }
                .show()
        }

        fromAyahBtn.setOnClickListener {
            val sInfo = QuranData.surahs[(selectedSurah - 1).coerceIn(0, QuranData.surahs.lastIndex)]
            val nums = (1..sInfo.ayahs).map { "الآية $it" }.toTypedArray()
            AlertDialog.Builder(context)
                .setTitle("من آية (سورة ${sInfo.nameAr})")
                .setItems(nums) { _, which ->
                    fromAyah = which + 1
                    if (toAyah < fromAyah) toAyah = fromAyah
                    jumpToAyahPage(selectedSurah, fromAyah)
                }
                .show()
        }

        toAyahBtn.setOnClickListener {
            val sInfo = QuranData.surahs[(selectedSurah - 1).coerceIn(0, QuranData.surahs.lastIndex)]
            val nums = (fromAyah..sInfo.ayahs).map { "الآية $it" }.toTypedArray()
            AlertDialog.Builder(context)
                .setTitle("إلى آية (سورة ${sInfo.nameAr})")
                .setItems(nums) { _, which ->
                    toAyah = fromAyah + which
                    jumpToAyahPage(selectedSurah, fromAyah)
                }
                .show()
        }

        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                if (isRecording) stopRecording()
                if (isPlaying) stopPlayback()
            }
        })

        loadPagesAsync(context) { loaded, errMsg ->
            if (loaded.isNotEmpty()) {
                pagesMap = loaded
                renderMushafPage()
            } else {
                pageContentCol.removeAllViews()
                pageContentCol.addView(TextView(context).apply {
                    text = "⚠️ تعذر فتح صفحات المصحف: ${errMsg ?: "غير متاح"}"
                    textSize = 14f; setTextColor(Color.parseColor("#DC2626")); gravity = Gravity.CENTER
                    setPadding(dp(12), dp(28), dp(12), dp(28))
                })
            }
        }

        return root
    }
}
