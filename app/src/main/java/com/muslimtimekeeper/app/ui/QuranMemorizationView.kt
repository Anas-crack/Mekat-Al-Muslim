package com.muslimtimekeeper.app.ui

import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.EditText

import com.muslimtimekeeper.app.core.Strings

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.*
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
import android.text.style.ReplacementSpan
import android.util.JsonReader
import android.view.*
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.QuranData
import java.io.File
import java.io.InputStreamReader
import kotlin.math.abs

/**
 * Full-Screen Madinah Mushaf Memorization & Self-Review (الحفظ والتسميع):
 * - Opens in true Full-Screen reading mode directly (with a clean inline launcher card inside the tab too).
 * - Floating bottom control bar (Surah, From/To Ayah, Mask Toggle, Mic Record, Audio Replay)
 *   auto-hides after 5 seconds of inactivity; tapping the page brings it right back!
 * - Reliable page flipping: horizontal swipe anywhere on the page OR tap left/right edges!
 * - Selective opaque sage-green masking (#CFE0CC): ONLY the verse words are hidden —
 *   every single Ayah medallion (١)(٢)(٣) stays crisp, circular, and 100% VISIBLE inside the block!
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
                            if (pNum == null) { jr.skipValue(); continue }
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

    /**
     * Draws a crisp circular Ayah medallion with the Arabic-Indic verse number so it is ALWAYS
     * 100% legible even when surrounded by the solid sage-green memorization mask!
     */
    private class AyahMedallionSpan(
        private val numberText: String,
        private val density: Float,
        private val isMaskedContext: Boolean
    ) : ReplacementSpan() {
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMaskedContext) Color.parseColor("#E8F2E6") else Color.parseColor("#FAF0D7")
            style = Paint.Style.FILL
        }
        private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMaskedContext) Color.parseColor("#2F5A35") else Color.parseColor("#8C6226")
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * density
        }
        private val bgMaskPaint = Paint().apply {
            color = Color.parseColor("#CFE0CC")
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMaskedContext) Color.parseColor("#1B4332") else Color.parseColor("#5C4018")
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 11.5f * density
        }

        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            return (30f * density).toInt()
        }

        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint
        ) {
            val slotW = 30f * density
            if (isMaskedContext) {
                canvas.drawRect(x, top.toFloat(), x + slotW, bottom.toFloat(), bgMaskPaint)
            }
            val cx = x + slotW / 2f
            val cy = (top + bottom) / 2f
            val r = 11f * density
            canvas.drawCircle(cx, cy, r, fillPaint)
            canvas.drawCircle(cx, cy, r, ringPaint)
            val fm = textPaint.fontMetrics
            val ty = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(numberText, cx, ty, textPaint)
        }
    }

    /**
     * Draws a 100% opaque sage-green block over a single masked word without drawing any letter pixels,
     * preserving exact word width and natural line wrapping while keeping AyahMedallionSpan 100% visible!
     */
    private class MaskedWordSpan(maskColor: Int) : ReplacementSpan() {
        private val fillPaint = Paint().apply {
            color = maskColor
            style = Paint.Style.FILL
        }

        override fun getSize(paint: Paint, text: CharSequence?, start: Int, end: Int, fm: Paint.FontMetricsInt?): Int {
            if (text == null || end <= start) return 0
            return paint.measureText(text, start, end).toInt().coerceAtLeast(1)
        }

        override fun draw(
            canvas: Canvas, text: CharSequence?, start: Int, end: Int,
            x: Float, top: Int, y: Int, bottom: Int, paint: Paint
        ) {
            if (text == null || end <= start) return
            val w = paint.measureText(text, start, end)
            // Slight 1px horizontal overlap prevents hairline seams between consecutive words
            canvas.drawRect(x - 1f, top.toFloat(), x + w + 1f, bottom.toFloat(), fillPaint)
        }
    }

    /** Inline launcher card inside the Quran tab that opens the Full-Screen Memorization Mushaf. */
    fun build(activity: Activity, store: PrefsStore): View {
        val context: Context = activity
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        fun dpf(v: Float): Float = v * dm.density
        val ar = store.isArabic
        val isDark = store.isDarkMode
        val cardBgCol = if (isDark) "#111C2E" else "#FFFFFF"
        val txtPrimary = if (isDark) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        val txtMuted = if (isDark) Color.parseColor("#94A3B8") else Color.parseColor("#475569")

        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                setColor(Color.parseColor(cardBgCol))
                cornerRadius = dpf(20f)
                setStroke(dp(1), Color.parseColor("#10B981"))
            }
            setPadding(dp(20), dp(26), dp(20), dp(26))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        card.addView(TextView(context).apply {
            text = "📖"
            textSize = 48f
            gravity = Gravity.CENTER
        })
        card.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "وضع الحفظ والتسميع بملء الشاشة", "Full-Screen Memorization Mode")
            textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary); gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(6))
        })
        card.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "• يفتح المصحف بملء الشاشة لراحة العين والتركيز.\n• شريط التحكم (تحديد الآيات، الإخفاء، التسجيل) يظهر بالأسفل ويختفي تلقائياً بعد 5 ثوانٍ.\n• اضغط في المنتصف لإظهاره، واسحب أو اضغط الحواف لتقليب الصفحات بسلاسة.\n• أرقام الآيات تبقى ظاهرة بوضوح تام داخل الغطاء الأخضر.", "Opens in full-screen with auto-hiding controls (5s), effortless page flipping, and crisp visible Ayah numbers inside the sage-green mask.")
            textSize = 13f; setTextColor(txtMuted); gravity = Gravity.CENTER
            setLineSpacing(dpf(4f), 1.2f)
            setPadding(0, 0, 0, dp(18))
        })
        card.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "📖 فتح مصحف الحفظ بملء الشاشة الآن", "📖 Open Full-Screen Memorization")
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#059669"), Color.parseColor("#10B981"))
            ).apply { cornerRadius = dpf(14f) }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnClickListener { openFullScreen(activity, store) }
        })
        return card
    }

    @SuppressLint("ClickableViewAccessibility")
    fun openFullScreen(activity: Activity, store: PrefsStore) {
        val context: Context = activity
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        fun dpf(v: Float): Float = v * dm.density
        val ar = store.isArabic

        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)

        val uiHandler = Handler(Looper.getMainLooper())
        val recFile = File(context.cacheDir, "mushaf_mem_recitation.3gp")
        var recorder: MediaRecorder? = null
        var player: MediaPlayer? = null
        var isRecording = false
        var isPlaying = false
        var recStartMs = 0L

        val mushafFont: Typeface? = try {
            Typeface.createFromAsset(context.assets, "fonts/uthmanic_hafs.ttf")
        } catch (_: Exception) { null }
        var pagesMap: Map<Int, List<PageAyah>> = emptyMap()
        var currentPage = store.lastMushafPage.coerceIn(1, 604)
        var selectedSurah = QuranData.getSurahForPage(currentPage).number
        var fromAyah = 1
        var toAyah = minOf(5, QuranData.surahs[selectedSurah - 1].ayahs)
        var maskSelected = false
        var controlsVisible = true

        val MASK_SAGE = Color.parseColor("#CFE0CC")
        val INK_DARK = Color.parseColor("#1E293B")
        val PARCHMENT = Color.parseColor("#FDF8EE")

        fun boxBg(fillHex: String, strokeHex: String, rad: Float = 12f) = GradientDrawable().apply {
            setColor(Color.parseColor(fillHex)); cornerRadius = dpf(rad); setStroke(dp(1), Color.parseColor(strokeHex))
        }
        fun gradBtn(c1: String, c2: String, rad: Float = 12f) = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dpf(rad) }

        val root = FrameLayout(context).apply {
            setBackgroundColor(PARCHMENT)
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        // 1. Full-Screen Parchment Mushaf Reader with Reliable Swipe & Edge-Tap Flipping
        val pageScroll = ScrollView(context).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val pageCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(18), dp(14), dp(120))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val topStrip = TextView(context).apply {
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#785A28"))
            gravity = Gravity.CENTER
            background = boxBg("#F3EAD3", "#C7A66B", 10f)
            setPadding(dp(10), dp(6), dp(10), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        val contentCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        pageCol.addView(topStrip)
        pageCol.addView(contentCol)
        pageScroll.addView(pageCol)
        root.addView(pageScroll)

        // 2. Floating Top Minimal Close Button (auto-hides with bottom bar)
        val topCloseBtn = TextView(context).apply {
            text = "✕ إغلاق"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            background = boxBg("#CC0F172A", "#C7A66B", 18f)
            setPadding(dp(14), dp(7), dp(14), dp(7))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            ).apply { topMargin = dp(14); marginEnd = dp(14) }
            setOnClickListener { dlg.dismiss() }
        }
        root.addView(topCloseBtn)

        // 3. Auto-Hiding Floating Bottom Control Bar (auto-hides after 5 seconds!)
        val bottomBar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#F00B1628"), Color.parseColor("#F80F172A"))
            ).apply {
                cornerRadius = dpf(18f)
                setStroke(dp(1), Color.parseColor("#C7A66B"))
            }
            setPadding(dp(10), dp(10), dp(10), dp(10))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            ).apply {
                marginStart = dp(10); marginEnd = dp(10); bottomMargin = dp(12)
            }
        }

        // Row 1: Prev | Surah | Next
        val row1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
        }
        val prevBtn = TextView(context).apply {
            text = "◀"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#334155", "#475569", 10f); setPadding(dp(13), dp(7), dp(13), dp(7))
        }
        val surahBtn = TextView(context).apply {
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = boxBg("#1E293B", "#38BDF8", 10f); setPadding(dp(8), dp(7), dp(8), dp(7))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(5); marginEnd = dp(5) }
        }
        val nextBtn = TextView(context).apply {
            text = "▶"; textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#334155", "#475569", 10f); setPadding(dp(13), dp(7), dp(13), dp(7))
        }
        row1.addView(prevBtn); row1.addView(surahBtn); row1.addView(nextBtn)
        bottomBar.addView(row1)

        // Row 2: Fast Direct-Typing From Ayah | To Ayah + Apply
        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
        }
        val fromLbl = TextView(context).apply {
            text = "من آية:"; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(dp(2), 0, dp(4), 0)
        }
        val fromAyahEt = EditText(context).apply {
            setText(fromAyah.toString())
            hint = "1"
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_NEXT
            maxLines = 1
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            background = boxBg("#1E293B", "#10B981", 9f); setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val toLbl = TextView(context).apply {
            text = "إلى آية:"; textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(dp(2), 0, dp(4), 0)
        }
        val toAyahEt = EditText(context).apply {
            setText(toAyah.toString())
            hint = "5"
            inputType = InputType.TYPE_CLASS_NUMBER
            imeOptions = EditorInfo.IME_ACTION_DONE
            maxLines = 1
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); setHintTextColor(Color.parseColor("#64748B"))
            gravity = Gravity.CENTER
            background = boxBg("#1E293B", "#10B981", 9f); setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val applyRangeBtn = TextView(context).apply {
            text = "✓ تحديد"
            textSize = 11.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#0F766E", "#14B8A6", 9f); setPadding(dp(10), dp(7), dp(10), dp(7))
        }
        row2.addView(fromLbl); row2.addView(fromAyahEt); row2.addView(toLbl); row2.addView(toAyahEt); row2.addView(applyRangeBtn)
        bottomBar.addView(row2)

        // Row 3: Record | Mask Toggle | Replay
        val row3 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val recBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "🎙️ تسميع", "🎙️ Record")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#059669", "#10B981", 10f); setPadding(dp(8), dp(9), dp(8), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f).apply { marginEnd = dp(5) }
        }
        val hideBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "👁️ إخفاء", "👁️ Mask")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#D97706", "#F59E0B", 10f); setPadding(dp(8), dp(9), dp(8), dp(9))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(5) }
        }
        val playBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "▶️ استماع", "▶️ Play")
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#0284C7", "#38BDF8", 10f); setPadding(dp(8), dp(9), dp(8), dp(9))
            visibility = if (recFile.exists() && recFile.length() > 300L) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        row3.addView(recBtn); row3.addView(hideBtn); row3.addView(playBtn)
        bottomBar.addView(row3)

        val recTimerTv = TextView(context).apply {
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#FCA5A5"))
            gravity = Gravity.CENTER; visibility = View.GONE; setPadding(0, dp(4), 0, 0)
        }
        bottomBar.addView(recTimerTv)
        root.addView(bottomBar)

        // Auto-Hide Controls Runnable (5 seconds after last interaction, unless recording or playing!)
        val autoHideRunnable = Runnable {
            if (!isRecording && !isPlaying && controlsVisible && !fromAyahEt.hasFocus() && !toAyahEt.hasFocus()) {
                controlsVisible = false
                bottomBar.animate().alpha(0f).translationY(dpf(80f)).setDuration(260L).withEndAction {
                    if (!controlsVisible) bottomBar.visibility = View.GONE
                }.start()
                topCloseBtn.animate().alpha(0f).setDuration(220L).withEndAction {
                    if (!controlsVisible) topCloseBtn.visibility = View.GONE
                }.start()
            }
        }

        fun resetAutoHideTimer() {
            uiHandler.removeCallbacks(autoHideRunnable)
            if (!controlsVisible) {
                controlsVisible = true
                bottomBar.visibility = View.VISIBLE
                topCloseBtn.visibility = View.VISIBLE
                bottomBar.animate().alpha(1f).translationY(0f).setDuration(200L).start()
                topCloseBtn.animate().alpha(1f).setDuration(180L).start()
            }
            if (!isRecording && !isPlaying) {
                uiHandler.postDelayed(autoHideRunnable, 5000L)
            }
        }

        fun renderPage() {
            val sInfo = QuranData.surahs[(selectedSurah - 1).coerceIn(0, QuranData.surahs.lastIndex)]
            fromAyah = fromAyah.coerceIn(1, sInfo.ayahs)
            toAyah = toAyah.coerceIn(fromAyah, sInfo.ayahs)
            if (!fromAyahEt.hasFocus()) fromAyahEt.setText(fromAyah.toString())
            if (!toAyahEt.hasFocus()) toAyahEt.setText(toAyah.toString())
            val pSurah = QuranData.getSurahForPage(currentPage)
            surahBtn.text = "سورة ${pSurah.nameAr} • ص $currentPage ▾"

            val shouldMask = isRecording || maskSelected
            hideBtn.text = if (maskSelected) (Strings.tr(store.appLanguage, "👁️ إظهار", "👁️ Show")) else (Strings.tr(store.appLanguage, "👁️ إخفاء", "👁️ Mask"))
            hideBtn.background = if (maskSelected) gradBtn("#0284C7", "#0EA5E9", 10f) else gradBtn("#D97706", "#F59E0B", 10f)

            val entries = pagesMap[currentPage]
            if (entries.isNullOrEmpty()) {
                contentCol.removeAllViews()
                contentCol.addView(TextView(context).apply {
                    text = "⏳ جاري فتح صفحة المصحف..."; textSize = 15f; setTextColor(INK_DARK); gravity = Gravity.CENTER; setPadding(0, dp(40), 0, dp(40))
                })
                return
            }

            val juz = entries.firstOrNull()?.juz ?: QuranData.getJuzForPage(currentPage)
            topStrip.text = "📖 ${pSurah.nameAr}   •   الجزء ${toArabicDigits(juz)}   •   صفحة ${toArabicDigits(currentPage)} / ٦٠٤"
            contentCol.removeAllViews()

            var idx = 0
            while (idx < entries.size) {
                val curS = entries[idx].surah
                val curSName = entries[idx].surahName
                val group = mutableListOf<PageAyah>()
                while (idx < entries.size && entries[idx].surah == curS) {
                    group.add(entries[idx])
                    idx++
                }

                if (group.first().ayah == 1) {
                    contentCol.addView(TextView(context).apply {
                        text = "۞  $curSName  ۞"
                        textSize = 16f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#5C4018"))
                        gravity = Gravity.CENTER
                        background = boxBg("#EFE2C4", "#C7A66B", 10f)
                        setPadding(dp(10), dp(7), dp(10), dp(7))
                        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                            topMargin = dp(4); bottomMargin = dp(6)
                        }
                    })
                    if (curS != 1 && curS != 9) {
                        contentCol.addView(TextView(context).apply {
                            text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ"
                            textSize = 20f; typeface = mushafFont ?: Typeface.DEFAULT_BOLD; setTextColor(INK_DARK)
                            gravity = Gravity.CENTER; setPadding(0, dp(2), 0, dp(8))
                        })
                    }
                }

                val ssb = SpannableStringBuilder()
                for (ay in group) {
                    val isMasked = shouldMask && (ay.surah == selectedSurah) && (ay.ayah in fromAyah..toAyah)
                    if (isMasked) {
                        val words = ay.text.trim().split(' ').filter { it.isNotBlank() }
                        for (wIdx in words.indices) {
                            val w = words[wIdx]
                            if (w.isEmpty()) continue
                            val ws = ssb.length
                            ssb.append(w)
                            val we = ssb.length
                            ssb.setSpan(MaskedWordSpan(MASK_SAGE), ws, we, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                            val spS = ssb.length
                            ssb.append(" ")
                            val spE = ssb.length
                            ssb.setSpan(BackgroundColorSpan(MASK_SAGE), spS, spE, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        }
                    } else {
                        ssb.append(ay.text).append(" ")
                    }
                    // Circular Ayah medallion rendered by custom ReplacementSpan — ALWAYS 100% VISIBLE!
                    val sNum = ssb.length
                    ssb.append(" ")
                    val eNum = ssb.length
                    ssb.setSpan(AyahMedallionSpan(toArabicDigits(ay.ayah), dm.density, isMasked), sNum, eNum, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    val sGap = ssb.length
                    ssb.append(" ")
                    val eGap = ssb.length
                    if (isMasked) {
                        ssb.setSpan(BackgroundColorSpan(MASK_SAGE), sGap, eGap, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                }

                contentCol.addView(TextView(context).apply {
                    text = ssb
                    textSize = 23f
                    if (mushafFont != null) typeface = mushafFont
                    setTextColor(INK_DARK)
                    gravity = Gravity.CENTER
                    setLineSpacing(dpf(10f), 1.42f)
                    setPadding(dp(2), dp(2), dp(2), dp(10))
                })
            }
        }

        fun syncSurahToCurrentPageIfNeeded(forceResetRange: Boolean = false) {
            val entries = pagesMap[currentPage] ?: return
            if (entries.isEmpty()) return
            val hasSelected = entries.any { it.surah == selectedSurah }
            if (!hasSelected || forceResetRange) {
                val firstSurah = entries.first().surah
                val surahEntries = entries.filter { it.surah == firstSurah }
                selectedSurah = firstSurah
                fromAyah = surahEntries.first().ayah
                toAyah = surahEntries.last().ayah
            }
        }

        fun goToPage(page: Int) {
            currentPage = page.coerceIn(1, 604)
            store.lastMushafPage = currentPage
            syncSurahToCurrentPageIfNeeded(forceResetRange = false)
            pageScroll.scrollTo(0, 0)
            renderPage()
            resetAutoHideTimer()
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
            pageScroll.scrollTo(0, 0)
            renderPage()
            resetAutoHideTimer()
        }

        // Ultra-Reliable Swipe + Center Tap Detection via direct touch coordinate tracking (never sticks!)
        var downX = 0f
        var downY = 0f
        var downTime = 0L
        pageScroll.setOnTouchListener { _, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = ev.rawX
                    downY = ev.rawY
                    downTime = System.currentTimeMillis()
                }
                MotionEvent.ACTION_UP -> {
                    val dx = ev.rawX - downX
                    val dy = ev.rawY - downY
                    val dt = System.currentTimeMillis() - downTime
                    if (abs(dx) > dpf(38f) && abs(dx) > abs(dy) * 1.15f) {
                        // Swipe right -> next page (Arabic RTL), swipe left -> previous page
                        if (dx > 0) goToPage(currentPage + 1) else goToPage(currentPage - 1)
                        return@setOnTouchListener true
                    } else if (abs(dx) < dpf(14f) && abs(dy) < dpf(14f) && dt < 350L) {
                        val w = root.width.toFloat().coerceAtLeast(1f)
                        when {
                            ev.rawX < w * 0.16f -> goToPage(currentPage + 1) // Left edge tap -> next page
                            ev.rawX > w * 0.84f -> goToPage(currentPage - 1) // Right edge tap -> prev page
                            else -> {
                                // Center tap toggles control bar visibility & resets 5s timer
                                if (controlsVisible && !isRecording && !isPlaying) {
                                    uiHandler.removeCallbacks(autoHideRunnable)
                                    controlsVisible = false
                                    bottomBar.animate().alpha(0f).translationY(dpf(80f)).setDuration(220L).withEndAction {
                                        if (!controlsVisible) bottomBar.visibility = View.GONE
                                    }.start()
                                    topCloseBtn.animate().alpha(0f).setDuration(200L).withEndAction {
                                        if (!controlsVisible) topCloseBtn.visibility = View.GONE
                                    }.start()
                                } else {
                                    resetAutoHideTimer()
                                }
                            }
                        }
                    }
                }
            }
            false
        }

        val timerTick = object : Runnable {
            override fun run() {
                if (isRecording) {
                    val sec = ((System.currentTimeMillis() - recStartMs) / 1000L).toInt()
                    recTimerTv.text = String.format("🔴 جاري التسميع... %02d:%02d", sec / 60, sec % 60)
                    uiHandler.postDelayed(this, 400L)
                }
            }
        }

        fun stopPlayback() {
            isPlaying = false
            try { player?.stop() } catch (_: Exception) { }
            try { player?.release() } catch (_: Exception) { }
            player = null
            playBtn.text = Strings.tr(store.appLanguage, "▶️ استماع", "▶️ Play")
            playBtn.background = gradBtn("#0284C7", "#38BDF8", 10f)
            resetAutoHideTimer()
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
            recBtn.text = Strings.tr(store.appLanguage, "🎙️ تسميع", "🎙️ Record")
            recBtn.background = gradBtn("#059669", "#10B981", 10f)
            playBtn.visibility = if (recFile.exists() && recFile.length() > 300L) View.VISIBLE else View.GONE
            renderPage()
            resetAutoHideTimer()
        }

        fun startRecording() {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.RECORD_AUDIO), 4401)
                Toast.makeText(context, "🎙️ اسمح بإذن الميكروفون ثم اضغط «تسميع» مرة أخرى", Toast.LENGTH_LONG).show()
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
                syncSurahToCurrentPageIfNeeded(forceResetRange = false)
                isRecording = true
                recStartMs = System.currentTimeMillis()
                uiHandler.removeCallbacks(autoHideRunnable)
                playBtn.visibility = View.GONE
                recBtn.text = Strings.tr(store.appLanguage, "⏹️ إيقاف", "⏹️ Stop")
                recBtn.background = gradBtn("#DC2626", "#EF4444", 10f)
                recTimerTv.visibility = View.VISIBLE
                renderPage()
                uiHandler.post(timerTick)
            } catch (e: Exception) {
                isRecording = false
                renderPage()
                Toast.makeText(context, "⚠️ تعذر تشغيل الميكروفون: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        recBtn.setOnClickListener { if (isRecording) stopRecording() else startRecording() }
        hideBtn.setOnClickListener {
            if (isRecording) return@setOnClickListener
            syncSurahToCurrentPageIfNeeded(forceResetRange = false)
            val sInfH = QuranData.surahs[(selectedSurah - 1).coerceIn(0, QuranData.surahs.lastIndex)]
            fromAyahEt.text.toString().trim().toIntOrNull()?.let { fromAyah = it.coerceIn(1, sInfH.ayahs) }
            toAyahEt.text.toString().trim().toIntOrNull()?.let { toAyah = it.coerceIn(fromAyah, sInfH.ayahs) }
            fromAyahEt.clearFocus(); toAyahEt.clearFocus()
            maskSelected = !maskSelected
            renderPage()
            resetAutoHideTimer()
        }
        playBtn.setOnClickListener {
            if (isPlaying) stopPlayback()
            else if (recFile.exists() && recFile.length() > 300L) {
                try {
                    val mp = MediaPlayer().apply {
                        setDataSource(recFile.absolutePath)
                        setOnCompletionListener { uiHandler.post { stopPlayback() } }
                        prepare()
                        start()
                    }
                    player = mp
                    isPlaying = true
                    uiHandler.removeCallbacks(autoHideRunnable)
                    playBtn.text = Strings.tr(store.appLanguage, "⏸️ إيقاف", "⏸️ Pause")
                    playBtn.background = gradBtn("#D97706", "#F59E0B", 10f)
                } catch (_: Exception) { stopPlayback() }
            }
        }

        prevBtn.setOnClickListener { if (currentPage > 1) goToPage(currentPage - 1) }
        nextBtn.setOnClickListener { if (currentPage < 604) goToPage(currentPage + 1) }

        surahBtn.setOnClickListener {
            val items = QuranData.surahs.map { "${it.number}. سورة ${it.nameAr} (${it.ayahs} آية • ص ${it.startPage})" }.toTypedArray()
            AlertDialog.Builder(context)
                .setTitle("اختر السورة للحفظ")
                .setItems(items) { _, which ->
                    val s = QuranData.surahs[which]
                    selectedSurah = s.number
                    fromAyah = 1
                    toAyah = minOf(5, s.ayahs)
                    goToPage(s.startPage)
                }
                .show()
        }
        fun applyTypedAyahRange(jumpToStart: Boolean = true) {
            val sInfo = QuranData.surahs[(selectedSurah - 1).coerceIn(0, QuranData.surahs.lastIndex)]
            val fVal = fromAyahEt.text.toString().trim().toIntOrNull()?.coerceIn(1, sInfo.ayahs) ?: fromAyah
            val tVal = toAyahEt.text.toString().trim().toIntOrNull()?.coerceIn(fVal, sInfo.ayahs) ?: maxOf(fVal, toAyah)
            fromAyah = fVal
            toAyah = tVal
            fromAyahEt.clearFocus()
            toAyahEt.clearFocus()
            if (jumpToStart) jumpToAyahPage(selectedSurah, fromAyah) else renderPage()
        }
        applyRangeBtn.setOnClickListener { applyTypedAyahRange(jumpToStart = true) }
        toAyahEt.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                applyTypedAyahRange(jumpToStart = true)
                true
            } else false
        }

        dlg.setOnDismissListener {
            uiHandler.removeCallbacks(autoHideRunnable)
            if (isRecording) stopRecording()
            if (isPlaying) stopPlayback()
        }

        dlg.setContentView(root)
        dlg.show()
        resetAutoHideTimer()

        loadPagesAsync(context) { loaded, err ->
            if (loaded.isNotEmpty()) {
                pagesMap = loaded
                syncSurahToCurrentPageIfNeeded(forceResetRange = false)
                renderPage()
            } else {
                contentCol.removeAllViews()
                contentCol.addView(TextView(context).apply {
                    text = "⚠️ تعذر فتح المصحف: ${err ?: "غير متاح"}"
                    textSize = 14f; setTextColor(Color.parseColor("#DC2626")); gravity = Gravity.CENTER; setPadding(dp(12), dp(30), dp(12), dp(30))
                })
            }
        }
    }
}
