package com.muslimtimekeeper.app.ui

import android.Manifest
import android.app.Activity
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
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.muslimtimekeeper.app.core.PrefsStore
import org.json.JSONArray
import java.io.File
import java.util.zip.GZIPInputStream

/**
 * Interactive Quran Memorization & Self-Review (الحفظ والتسميع الصوتي):
 * - User picks Surah + From Ayah + To Ayah from the full 114-surah Uthmani Quran (offline).
 * - Tapping Record hides the ayat so the user recites from memory into the microphone.
 * - Stopping recording immediately reveals the ayat + shows an inline audio player so the user
 *   can listen back to their own voice while reading the ayat to spot any mistake.
 */
object QuranMemorizationView {

    data class SurahText(val number: Int, val nameAr: String, val nameEn: String, val ayat: List<String>)

    @Volatile
    private var cachedSurahs: List<SurahText>? = null

    private fun loadQuranAsync(context: Context, onLoaded: (List<SurahText>) -> Unit) {
        val existing = cachedSurahs
        if (existing != null) {
            onLoaded(existing)
            return
        }
        Thread {
            val list = mutableListOf<SurahText>()
            try {
                context.assets.open("quran/quran_uthmani.json.gz").use { raw ->
                    GZIPInputStream(raw).bufferedReader(Charsets.UTF_8).use { reader ->
                        val arr = JSONArray(reader.readText())
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            val aArr = o.getJSONArray("a")
                            val ayat = ArrayList<String>(aArr.length())
                            for (j in 0 until aArr.length()) {
                                ayat.add(aArr.getString(j).replace("\uFEFF", "").trim())
                            }
                            list.add(SurahText(o.getInt("n"), o.getString("ar"), o.getString("en"), ayat))
                        }
                    }
                }
            } catch (_: Exception) { }
            cachedSurahs = list
            Handler(Looper.getMainLooper()).post { onLoaded(list) }
        }.start()
    }

    private fun toArabicDigits(n: Int): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return n.toString().map { if (it in '0'..'9') map[it - '0'] else it }.joinToString("")
    }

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
            setColor(Color.parseColor(fillHex))
            cornerRadius = dpf(rad)
            setStroke(dp(1), Color.parseColor(strokeHex))
        }

        fun gradBtn(c1: String, c2: String, rad: Float = 14f) = GradientDrawable(
            GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(Color.parseColor(c1), Color.parseColor(c2))
        ).apply { cornerRadius = dpf(rad) }

        val uiHandler = Handler(Looper.getMainLooper())
        val recFile = File(context.cacheDir, "quran_mem_recitation.m4a")
        var recorder: MediaRecorder? = null
        var player: MediaPlayer? = null
        var isRecording = false
        var isPlaying = false
        var hasRecording = recFile.exists() && recFile.length() > 512L
        var recStartMs = 0L

        var surahs: List<SurahText> = emptyList()
        var selectedSurahIdx = 0
        var fromAyah = 1
        var toAyah = 3

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // Header Card
        val hdrCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(cardBgCol, "#10B981", 18f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        hdrCard.addView(TextView(context).apply {
            text = if (ar) "🎙️ الحفظ والتسميع الصوتي للقرآن الكريم" else "🎙️ Quran Memorization & Voice Self-Review"
            textSize = 15.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#10B981"))
        })
        hdrCard.addView(TextView(context).apply {
            text = if (ar) "اختر السورة ونطاق الآيات، اقرأها جيداً ثم اضغط «ابدأ التسميع» لتختفي الآيات وتسجل صوتك. عند الإيقاف تعود الآيات فوراً لتسمع تسجيلك وتراجع أخطاءك بنفسك."
            else "Pick a Surah and Ayah range, memorize it, then tap Record to hide the verses while you recite. Stop recording to reveal the verses and replay your voice to check mistakes."
            textSize = 12f; setTextColor(txtMuted); setPadding(0, dp(4), 0, dp(10))
        })

        // Surah Picker Button
        val surahBtn = TextView(context).apply {
            text = if (ar) "⏳ جاري تحميل المصحف..." else "⏳ Loading Quran..."
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary)
            background = boxBg(inputBgCol, "#38BDF8", 12f)
            setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        }
        hdrCard.addView(surahBtn)

        // From / To Ayah Row
        val rangeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(6) }
        }
        val fromIn = EditText(context).apply {
            setText("1"); inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary)
            background = boxBg(inputBgCol, "#64748B", 10f)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val toIn = EditText(context).apply {
            setText("3"); inputType = InputType.TYPE_CLASS_NUMBER
            gravity = Gravity.CENTER; textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(txtPrimary)
            background = boxBg(inputBgCol, "#64748B", 10f)
            setPadding(dp(8), dp(8), dp(8), dp(8))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(6) }
        }
        val applyBtn = TextView(context).apply {
            text = if (ar) "عرض الآيات" else "Show"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#0284C7", "#0EA5E9", 10f)
            setPadding(dp(14), dp(10), dp(14), dp(10))
        }
        rangeRow.addView(TextView(context).apply {
            text = if (ar) "من آية:" else "From:"; textSize = 12.5f; setTextColor(txtMuted); setPadding(0, 0, dp(4), 0)
        })
        rangeRow.addView(fromIn)
        rangeRow.addView(TextView(context).apply {
            text = if (ar) "إلى آية:" else "To:"; textSize = 12.5f; setTextColor(txtMuted); setPadding(dp(4), 0, dp(4), 0)
        })
        rangeRow.addView(toIn)
        rangeRow.addView(applyBtn)
        hdrCard.addView(rangeRow)
        root.addView(hdrCard)

        // Microphone Record / Stop Card
        val recCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(cardBgCol, "#F59E0B", 18f)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        val recBtn = TextView(context).apply {
            text = if (ar) "🎙️ ابدأ التسميع (إخفاء الآيات)" else "🎙️ Start Reciting (Hide Verses)"
            textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#059669", "#10B981", 14f)
            setPadding(dp(14), dp(13), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val recTimerTv = TextView(context).apply {
            text = ""
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER; visibility = View.GONE
            setPadding(0, dp(6), 0, 0)
        }
        recCard.addView(recBtn)
        recCard.addView(recTimerTv)

        // Self-Review Audio Playback Bar (appears after stopping recording)
        val playBar = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(if (isDark) "#0B2938" else "#E0F2FE", "#38BDF8", 14f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            visibility = if (hasRecording) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
        }
        val playBtn = TextView(context).apply {
            text = if (ar) "▶️ استمع لتسميعك وراجع أخطاءك مع الآيات" else "▶️ Play Your Recitation & Review"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = gradBtn("#0284C7", "#38BDF8", 12f)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
        val playProgress = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = 0
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(8)).apply { topMargin = dp(8) }
        }
        playBar.addView(playBtn)
        playBar.addView(playProgress)
        recCard.addView(playBar)
        root.addView(recCard)

        // Ayat Display Card (auto-hides during recording, auto-reappears on stop!)
        val ayatCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = boxBg(if (isDark) "#0E1D19" else "#FEFCE8", "#D97706", 18f)
            setPadding(dp(16), dp(16), dp(16), dp(18))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        val ayatHeaderTv = TextView(context).apply {
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#D97706"))
            gravity = Gravity.CENTER; setPadding(0, 0, 0, dp(10))
        }
        val ayatBodyTv = TextView(context).apply {
            textSize = 21f; setTextColor(txtPrimary)
            gravity = Gravity.CENTER
            setLineSpacing(dpf(8f), 1.35f)
        }
        val hiddenBannerTv = TextView(context).apply {
            text = if (ar) "🙈 الآيات مخفية الآن أثناء التسميع\n\n🎙️ اقرأ من حفظك بصوت مسموع، وعندما تنتهي اضغط «إيقاف التسميع» لتظهر الآيات وتراجع تسجيلك."
            else "🙈 Verses are hidden while reciting\n\n🎙️ Recite from memory, then tap Stop to reveal the verses and replay your voice."
            textSize = 14.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#34D399"))
            gravity = Gravity.CENTER; setPadding(dp(12), dp(30), dp(12), dp(30))
            visibility = View.GONE
        }
        ayatCard.addView(ayatHeaderTv)
        ayatCard.addView(ayatBodyTv)
        ayatCard.addView(hiddenBannerTv)
        root.addView(ayatCard)

        fun renderSelectedAyat() {
            if (surahs.isEmpty()) return
            val s = surahs[selectedSurahIdx.coerceIn(0, surahs.lastIndex)]
            val maxA = s.ayat.size
            fromAyah = (fromIn.text.toString().toIntOrNull() ?: 1).coerceIn(1, maxA)
            toAyah = (toIn.text.toString().toIntOrNull() ?: minOf(3, maxA)).coerceIn(fromAyah, maxA)
            fromIn.setText(fromAyah.toString())
            toIn.setText(toAyah.toString())
            surahBtn.text = "📖 ${s.number}. ${s.nameAr} (${s.ayat.size} آية)  ▾"
            ayatHeaderTv.text = if (ar) "${s.nameAr}  •  الآيات ($fromAyah – $toAyah)" else "${s.nameAr} (${s.nameEn}) • Ayat $fromAyah–$toAyah"
            val sb = StringBuilder()
            for (idx in (fromAyah - 1) until toAyah) {
                sb.append(s.ayat[idx]).append("  ﴿").append(toArabicDigits(idx + 1)).append("﴾  ")
            }
            ayatBodyTv.text = sb.toString().trim()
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
            playBtn.text = if (ar) "▶️ استمع لتسميعك وراجع أخطاءك مع الآيات" else "▶️ Play Your Recitation & Review"
            playBtn.background = gradBtn("#0284C7", "#38BDF8", 12f)
        }

        fun stopRecording() {
            if (!isRecording) return
            isRecording = false
            uiHandler.removeCallbacks(timerTick)
            try { recorder?.stop() } catch (_: Exception) { }
            try { recorder?.release() } catch (_: Exception) { }
            recorder = null
            recTimerTv.visibility = View.GONE
            recBtn.text = if (ar) "🎙️ ابدأ التسميع من جديد (إخفاء الآيات)" else "🎙️ Record Again (Hide Verses)"
            recBtn.background = gradBtn("#059669", "#10B981", 14f)
            // Immediately reveal the ayat so user can compare!
            ayatBodyTv.visibility = View.VISIBLE
            hiddenBannerTv.visibility = View.GONE
            hasRecording = recFile.exists() && recFile.length() > 512L
            playBar.visibility = if (hasRecording) View.VISIBLE else View.GONE
            Toast.makeText(
                context,
                if (ar) "✅ تم إيقاف التسجيل وإظهار الآيات — اضغط «استمع لتسميعك» للمراجعة!" else "✅ Recording saved — verses revealed for review!",
                Toast.LENGTH_SHORT
            ).show()
        }

        fun startRecording() {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(activity, arrayOf(Manifest.permission.RECORD_AUDIO), 4401)
                Toast.makeText(
                    context,
                    if (ar) "🎙️ من فضلك اسمح بإذن الميكروفون ثم اضغط «ابدأ التسميع» مرة أخرى" else "🎙️ Please allow Microphone permission and tap Record again",
                    Toast.LENGTH_LONG
                ).show()
                return
            }
            stopPlayback()
            try {
                if (recFile.exists()) recFile.delete()
                val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                mr.setAudioSource(MediaRecorder.AudioSource.MIC)
                mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                mr.setAudioEncodingBitRate(96000)
                mr.setAudioSamplingRate(44100)
                mr.setOutputFile(recFile.absolutePath)
                mr.prepare()
                mr.start()
                recorder = mr
                isRecording = true
                recStartMs = System.currentTimeMillis()
                // Hide the ayat immediately during recitation!
                ayatBodyTv.visibility = View.GONE
                hiddenBannerTv.visibility = View.VISIBLE
                playBar.visibility = View.GONE
                recBtn.text = if (ar) "⏹️ إيقاف التسميع وإظهار الآيات" else "⏹️ Stop Reciting & Reveal Verses"
                recBtn.background = gradBtn("#DC2626", "#EF4444", 14f)
                recTimerTv.visibility = View.VISIBLE
                uiHandler.post(timerTick)
            } catch (e: Exception) {
                isRecording = false
                ayatBodyTv.visibility = View.VISIBLE
                hiddenBannerTv.visibility = View.GONE
                Toast.makeText(context, if (ar) "⚠️ تعذر تشغيل الميكروفون: ${e.message}" else "⚠️ Mic error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }

        recBtn.setOnClickListener {
            if (isRecording) stopRecording() else startRecording()
        }

        playBtn.setOnClickListener {
            if (isPlaying) {
                stopPlayback()
            } else if (recFile.exists() && recFile.length() > 512L) {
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
                    playBtn.background = gradBtn("#D97706", "#F59E0B", 12f)
                    uiHandler.post(playTick)
                } catch (_: Exception) {
                    stopPlayback()
                }
            }
        }

        surahBtn.setOnClickListener {
            if (surahs.isEmpty()) return@setOnClickListener
            val items = surahs.map { "${it.number}. ${it.nameAr} (${it.ayat.size} آية)" }.toTypedArray()
            android.app.AlertDialog.Builder(context)
                .setTitle(if (ar) "اختر السورة للحفظ" else "Choose Surah")
                .setItems(items) { _, which ->
                    selectedSurahIdx = which
                    fromIn.setText("1")
                    toIn.setText(minOf(5, surahs[which].ayat.size).toString())
                    renderSelectedAyat()
                }
                .show()
        }

        applyBtn.setOnClickListener { renderSelectedAyat() }

        root.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {}
            override fun onViewDetachedFromWindow(v: View) {
                if (isRecording) stopRecording()
                if (isPlaying) stopPlayback()
            }
        })

        loadQuranAsync(context) { loaded ->
            surahs = loaded
            renderSelectedAyat()
        }

        return root
    }
}
