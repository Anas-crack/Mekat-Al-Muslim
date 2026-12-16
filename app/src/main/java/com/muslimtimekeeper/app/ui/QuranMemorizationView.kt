package com.muslimtimekeeper.app.ui

import android.Manifest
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
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.QuranData
import java.io.File

/**
 * Authentic Madinah Mushaf Memorization & Voice Self-Review (الحفظ على نفس صفحات المصحف):
 * - Uses the EXACT same King Fahd Complex Madinah Mushaf pages (1..604) already downloaded in the app.
 * - Lets you pick any Surah or Page, optionally adjust a verse-hiding curtain, and tap Record.
 * - While recording via microphone, the Mushaf page is hidden so you recite from memory.
 * - Stopping recording immediately reveals the Mushaf page AND shows an inline audio player so you
 *   listen back to your recitation while following along on the Mushaf page to catch any mistake.
 */
object QuranMemorizationView {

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
        var currentPage = store.lastMushafPage.coerceIn(1, 604)
        var manualHide = false

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        // 1. Controls Card (Surah Picker + Page Navigation + Record & Self-Review)
        val ctrlCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(cardBgCol, "#10B981", 18f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        }
        ctrlCard.addView(TextView(context).apply {
            text = if (ar) "🎙️ الحفظ والتسميع على صفحات المصحف الشريف" else "🎙️ Mushaf Page Memorization & Voice Review"
            textSize = 15f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
        })
        ctrlCard.addView(TextView(context).apply {
            text = if (ar) "اختر السورة أو الصفحة، احفظ الآيات ثم اضغط «ابدأ التسميع» لإخفاء الصفحة وتسجيل صوتك. عند الإيقاف تظهر الصفحة فوراً لتسمع تسجيلك وتراجع أخطاءك."
            else "Pick any Surah/page, tap Record to hide the page while reciting, then stop to reveal the page and replay your voice."
            textSize = 12f; setTextColor(txtMuted); setPadding(0, dp(3), 0, dp(10))
        })

        // Surah Picker + Page Info Row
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

        // Record Button + Quick Toggle Hide Row
        val actionRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val recBtn = TextView(context).apply {
            text = if (ar) "🎙️ ابدأ التسميع (إخفاء الصفحة)" else "🎙️ Record (Hide Page)"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#059669", "#10B981", 12f); setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.5f).apply { marginEnd = dp(6) }
        }
        val hideToggleBtn = TextView(context).apply {
            text = if (ar) "🙈 إخفاء" else "🙈 Hide"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#D97706", "#F59E0B", 12f); setPadding(dp(10), dp(12), dp(10), dp(12))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f)
        }
        actionRow.addView(recBtn); actionRow.addView(hideToggleBtn)
        ctrlCard.addView(actionRow)

        val recTimerTv = TextView(context).apply {
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER; visibility = View.GONE; setPadding(0, dp(6), 0, 0)
        }
        ctrlCard.addView(recTimerTv)

        // Self-Review Audio Player Bar (visible after stopping recording)
        val playBar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(if (isDark) "#0B2938" else "#E0F2FE", "#38BDF8", 12f)
            setPadding(dp(10), dp(10), dp(10), dp(10))
            visibility = if (recFile.exists() && recFile.length() > 300L) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
        }
        val playBtn = TextView(context).apply {
            text = if (ar) "▶️ استمع لتسميعك وراجع أخطاءك على الصفحة" else "▶️ Play Your Recitation & Check Page"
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

        // 2. Exact Madinah Mushaf Page Viewer Frame + Hide Curtain Overlay
        val pageFrame = FrameLayout(context).apply {
            background = boxBg("#FFFDF5", "#D97706", 16f)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(520))
        }
        val mushafImg = ImageView(context).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val pageLoadingTv = TextView(context).apply {
            text = if (ar) "⏳ جاري عرض صفحة المصحف..." else "⏳ Loading Mushaf page..."
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#0F172A"))
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        val hideCurtain = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F50B1628"))
            setPadding(dp(20), dp(20), dp(20), dp(20))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }
        hideCurtain.addView(TextView(context).apply {
            text = "🙈"; textSize = 48f; gravity = Gravity.CENTER
        })
        hideCurtain.addView(TextView(context).apply {
            text = if (ar) "صفحة المصحف مخفية الآن للتسميع من حفظك\n\n🎙️ اقرأ بصوت مسموع، وعندما تنتهي اضغط «إيقاف التسميع» لتظهر الصفحة فوراً وتسمع تسجيلك."
            else "Mushaf page is hidden while you recite from memory.\nTap Stop to reveal the page and replay your voice."
            textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399"))
            gravity = Gravity.CENTER; setPadding(0, dp(10), 0, 0)
        })

        pageFrame.addView(mushafImg)
        pageFrame.addView(pageLoadingTv)
        pageFrame.addView(hideCurtain)
        root.addView(pageFrame)

        fun updateCurtainVisibility() {
            val hidden = isRecording || manualHide
            hideCurtain.visibility = if (hidden) View.VISIBLE else View.GONE
            hideToggleBtn.text = if (manualHide) (if (ar) "👁️ إظهار" else "👁️ Show") else (if (ar) "🙈 إخفاء" else "🙈 Hide")
        }

        fun loadPage(page: Int) {
            currentPage = page.coerceIn(1, 604)
            store.lastMushafPage = currentPage
            val s = QuranData.getSurahForPage(currentPage)
            surahBtn.text = "📖 سورة ${s.nameAr} • صفحة $currentPage ▾"
            val instant = QuranData.getCachedPageInstant(context, currentPage)
            if (instant?.bitmap != null) {
                mushafImg.setImageBitmap(instant.bitmap)
                pageLoadingTv.visibility = View.GONE
                return
            }
            pageLoadingTv.visibility = View.VISIBLE
            pageLoadingTv.text = if (ar) "⏳ جاري تحميل صفحة $currentPage..." else "⏳ Loading page $currentPage..."
            val targetP = currentPage
            Thread {
                val res = QuranData.loadMushafPage(context, targetP)
                uiHandler.post {
                    if (currentPage != targetP) return@post
                    if (res.bitmap != null) {
                        mushafImg.setImageBitmap(res.bitmap)
                        pageLoadingTv.visibility = View.GONE
                    } else {
                        pageLoadingTv.text = res.fallbackText ?: (if (ar) "⚠️ تعذر تحميل الصفحة — تحقق من الإنترنت أو حمّل المصحف من تابة المصحف" else "⚠️ Failed to load page")
                    }
                }
            }.start()
        }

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
            playBtn.text = if (ar) "▶️ استمع لتسميعك وراجع أخطاءك على الصفحة" else "▶️ Play Your Recitation & Check Page"
            playBtn.background = gradBtn("#0284C7", "#38BDF8", 10f)
        }

        fun stopRecording() {
            if (!isRecording) return
            isRecording = false
            manualHide = false
            uiHandler.removeCallbacks(timerTick)
            try { recorder?.stop() } catch (_: Exception) { }
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            recTimerTv.visibility = View.GONE
            recBtn.text = if (ar) "🎙️ ابدأ التسميع من جديد (إخفاء الصفحة)" else "🎙️ Record Again (Hide Page)"
            recBtn.background = gradBtn("#059669", "#10B981", 12f)
            updateCurtainVisibility()
            val okFile = recFile.exists() && recFile.length() > 300L
            playBar.visibility = if (okFile) View.VISIBLE else View.GONE
            Toast.makeText(
                context,
                if (okFile) "✅ تم إيقاف التسجيل وإظهار الصفحة — اضغط «استمع لتسميعك» للمراجعة!" else "⚠️ التسجيل قصير جداً، جرّب مرة أخرى",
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
                recBtn.text = if (ar) "⏹️ إيقاف التسميع وإظهار الصفحة" else "⏹️ Stop & Reveal Page"
                recBtn.background = gradBtn("#DC2626", "#EF4444", 12f)
                recTimerTv.visibility = View.VISIBLE
                updateCurtainVisibility()
                uiHandler.post(timerTick)
            } catch (e: Exception) {
                isRecording = false
                updateCurtainVisibility()
                Toast.makeText(context, "⚠️ تعذر تشغيل الميكروفون: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }

        recBtn.setOnClickListener { if (isRecording) stopRecording() else startRecording() }
        hideToggleBtn.setOnClickListener {
            if (isRecording) return@setOnClickListener
            manualHide = !manualHide
            updateCurtainVisibility()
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

        prevPageBtn.setOnClickListener { if (currentPage > 1) loadPage(currentPage - 1) }
        nextPageBtn.setOnClickListener { if (currentPage < 604) loadPage(currentPage + 1) }
        surahBtn.setOnClickListener {
            val items = QuranData.surahs.map { "${it.number}. سورة ${it.nameAr} (ص ${it.startPage})" }.toTypedArray()
            AlertDialog.Builder(context)
                .setTitle(if (ar) "اختر السورة للحفظ" else "Choose Surah")
                .setItems(items) { _, which -> loadPage(QuranData.surahs[which].startPage) }
                .show()
        }

        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                if (isRecording) stopRecording()
                if (isPlaying) stopPlayback()
            }
        })

        loadPage(currentPage)
        return root
    }
}
