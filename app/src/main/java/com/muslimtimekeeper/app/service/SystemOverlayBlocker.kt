package com.muslimtimekeeper.app.service

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioAttributes
import android.util.DisplayMetrics
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.text.InputType
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.*
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.core.AdhkarData
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.Strings
import com.muslimtimekeeper.app.ui.AdhanWaveView
import com.muslimtimekeeper.app.ui.BeadTasbeehView
import java.util.Locale

/**
 * True System-Level Frosted-Glass Overlay Lock using WindowManager (TYPE_APPLICATION_OVERLAY).
 * Features:
 * - Realistic falling-bead Tasbeeh (BeadTasbeehView)
 * - Voice-recorder Adhan Sound Wave (AdhanWaveView)
 * - Built-in Arabic/English Voice Reader (TextToSpeech) for children on Post-Prayer Adhkar
 * - Emergency phone calls always accessible
 */
class SystemOverlayBlocker(
    private val context: Context,
    private val store: PrefsStore,
    private val onPrayerUnlocked: () -> Unit,
    private val onPhoneUnlocked: () -> Unit,
    private val onBedtimeUnlocked: () -> Unit,
    private val onAdhkarCompleted: () -> Unit
) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val handler = Handler(Looper.getMainLooper())
    private var overlayView: View? = null
    private var currentMode: String? = null
    private var mediaPlayer: MediaPlayer? = null
    private var waveView: AdhanWaveView? = null
    private var tts: TextToSpeech? = null
    private var voiceEnabled: Boolean = true
    private var timerTv: TextView? = null
    private var endMillis: Long = 0L

    val isShowing: Boolean get() = overlayView != null

    private val countdownRunnable = object : Runnable {
        override fun run() {
            val targetMs = if (currentMode == "PRAYER_BAN") store.prayerBanUntilMs else endMillis
            val rem = ((targetMs - System.currentTimeMillis()) / 1000L).toInt()
            if (rem <= 0) {
                if (currentMode == "PRAYER_BAN") store.prayerBanUntilMs = 0L
                hide()
                return
            }
            if (currentMode == "PRAYER_BAN" || rem >= 3600) {
                val h = rem / 3600
                val m = (rem % 3600) / 60
                val s = rem % 60
                timerTv?.text = String.format("%02d:%02d:%02d", h, m, s)
            } else {
                timerTv?.text = String.format("%02d:%02d", rem / 60, rem % 60)
            }
            handler.postDelayed(this, 1000L)
        }
    }

    fun canDrawOverlay(): Boolean = Settings.canDrawOverlays(context)

    private fun glassCardBg(fillHex: String, strokeHex: String, radius: Float = 28f): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(fillHex))
            cornerRadius = radius
            setStroke(2, Color.parseColor(strokeHex))
        }
    }

    private fun initTtsAndSpeak(ar: Boolean, initialText: String) {
        stopTts()
        try {
            tts = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val loc = if (ar) Locale("ar", "EG") else Locale.US
                    val res = tts?.setLanguage(loc)
                    if (ar && (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED)) {
                        tts?.setLanguage(Locale("ar"))
                    }
                    tts?.setSpeechRate(0.88f)
                    if (voiceEnabled) speakDhikr(initialText)
                }
            }
        } catch (_: Exception) { }
    }

    private fun vibrateOverlayDhikr(completed: Boolean) {
        try {
            val vib: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vib == null || !vib.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (completed) {
                    vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 120L, 65L, 160L), -1))
                } else {
                    vib.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else {
                @Suppress("DEPRECATION")
                if (completed) vib.vibrate(longArrayOf(0L, 120L, 65L, 160L), -1) else vib.vibrate(18L)
            }
        } catch (_: Exception) { }
    }

    private fun speakDhikr(text: String) {
        if (!voiceEnabled) return
        try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dhikr_${System.currentTimeMillis()}")
        } catch (_: Exception) { }
    }

    private fun stopTts() {
        try {
            tts?.stop()
            tts?.shutdown()
            tts = null
        } catch (_: Exception) { }
    }

    fun show(mode: String, reason: String, prayerEndMillis: Long = 0L, blockedPkg: String = "") {
        if (!canDrawOverlay()) return
        if (overlayView != null && currentMode == mode) return
        hide()

        currentMode = mode
        endMillis = prayerEndMillis
        val ar = store.isArabic
        val isPrayer = (mode == "PRAYER_LOCK")
        val isAdhkar = (mode == "ADHKAR_LOCK")
        val isBedtime = (mode == "BEDTIME_LOCK")
        val isBan = (mode == "PRAYER_BAN")

        val bgColors = when {
            isPrayer || isAdhkar -> intArrayOf(Color.parseColor("#CC081526"), Color.parseColor("#DD0F2438"), Color.parseColor("#EE070E1A"))
            isBedtime -> intArrayOf(Color.parseColor("#CC0F172A"), Color.parseColor("#DD1E1B4B"), Color.parseColor("#EE070B14"))
            else -> intArrayOf(Color.parseColor("#CC2A0C12"), Color.parseColor("#DD180A0E"), Color.parseColor("#EE070B14"))
        }

        val scroll = object : ScrollView(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
                    stopAdhan()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            isFillViewport = true
            isFocusableInTouchMode = true
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, bgColors)
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(44, 52, 44, 52)
        }

        val logo = ImageView(context).apply {
            setImageResource(R.drawable.app_logo)
            layoutParams = LinearLayout.LayoutParams(144, 144).apply { bottomMargin = 14 }
        }

        val title = TextView(context).apply {
            text = when (mode) {
                "PRAYER_LOCK" -> "🕌  $reason"
                "ADHKAR_LOCK" -> Strings.tr(store.appLanguage, "📿  أذكار بعد الصلاة", "📿  Post-Prayer Adhkar")
                "BEDTIME_LOCK" -> Strings.tr(store.appLanguage, "🌙  وضع النوم التلقائي", "🌙  Bedtime Lock")
                "PRAYER_BAN" -> Strings.tr(store.appLanguage, "⛔  تبنيد الهاتف 4 ساعات", "⛔  4-Hour Phone Ban")
                "APP_BLOCKED" -> Strings.get(ar, "app_blocked_title")
                else -> Strings.get(ar, "phone_locked_title")
            }
            textSize = 23f
            setTypeface(null, Typeface.BOLD)
            setTextColor(
                when {
                    isPrayer || isAdhkar -> Color.parseColor("#F59E0B")
                    isBedtime -> Color.parseColor("#818CF8")
                    else -> Color.parseColor("#F87171")
                }
            )
            gravity = Gravity.CENTER
        }

        val sub = TextView(context).apply {
            text = when {
                isPrayer -> Strings.get(ar, "prayer_verse")
                isAdhkar -> Strings.tr(store.appLanguage, "يرجى قراءة أذكار بعد الصلاة لفتح الموبايل", "Please read Post-Prayer Adhkar to unlock your phone")
                else -> reason
            }
            textSize = 14f
            setTextColor(Color.parseColor("#E2E8F0"))
            gravity = Gravity.CENTER
            setPadding(0, 10, 0, 14)
        }

        root.addView(logo)
        root.addView(title)
        root.addView(sub)

        if (isBan) {
            val banCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = glassCardBg("#663B0A12", "#FFEF4444", 26f)
                setPadding(28, 22, 28, 22)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 8; bottomMargin = 16
                }
            }
            banCard.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "⏳ الوقت المتبقي لفتح الهاتف تلقائياً (س : د : ث)", "⏳ Time Remaining Until Auto-Unlock (H:M:S)")
                textSize = 13.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FDE68A"))
                gravity = Gravity.CENTER
                setPadding(0, 0, 0, 8)
            })
            val initRem = ((endMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            timerTv = TextView(context).apply {
                text = String.format("%02d:%02d:%02d", initRem / 3600L, (initRem % 3600L) / 60L, initRem % 60L)
                textSize = 46f
                setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
                setTextColor(Color.parseColor("#FCA5A5"))
                gravity = Gravity.CENTER
            }
            banCard.addView(timerTv)
            root.addView(banCard)
        }

        if (isPrayer) {
            timerTv = TextView(context).apply {
                text = "${store.prayerDurationMinutes}:00"
                textSize = 40f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F59E0B"))
                gravity = Gravity.CENTER
            }
            root.addView(timerTv)

            // Live Adhan Sound Wave
            waveView = AdhanWaveView(context).apply {
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 76).apply {
                    topMargin = 6; bottomMargin = 10
                }
            }
            root.addView(waveView)

            val btnMute = Button(context).apply {
                text = Strings.tr(store.appLanguage, "🔇 كتم صوت الإقامة (أو اضغط زر الصوت/الباور)", "🔇 Mute Iqama (or press Power/Vol)")
                setBackgroundColor(Color.parseColor("#44334155"))
                setTextColor(Color.WHITE)
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = 10
                }
                setOnClickListener { stopAdhan() }
            }
            root.addView(btnMute)
        }

        if (isAdhkar) {
            val items = AdhkarData.postPrayerAdhkar
            var idx = 0
            var left = items[0].targetCount
            voiceEnabled = true

            val adhkarCard = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = glassCardBg("#55102A3E", "#5538BDF8", 30f)
                setPadding(26, 22, 26, 22)
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 6; bottomMargin = 14
                }
            }
            val stepTv = TextView(context).apply {
                text = "${idx + 1} / ${items.size}"
                textSize = 13f
                setTextColor(Color.parseColor("#7DD3FC"))
                gravity = Gravity.CENTER
            }
            val dhikrTv = TextView(context).apply {
                text = if (ar) items[0].arText else items[0].enText
                textSize = 17.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setPadding(0, 10, 0, 10)
            }
            val remTv = TextView(context).apply {
                text = Strings.tr(store.appLanguage, "المتبقي: $left", "Remaining: $left")
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#F59E0B"))
                gravity = Gravity.CENTER
            }

            // Voice Controls Row (Auto-read for Kids + Replay)
            val voiceRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 8; bottomMargin = 8
                }
            }
            val btnSpeak = Button(context).apply {
                text = Strings.tr(store.appLanguage, "🔊 استماع للذكر", "🔊 Listen")
                setBackgroundColor(Color.parseColor("#0284C7"))
                setTextColor(Color.WHITE)
                isAllCaps = false
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 8 }
                setOnClickListener {
                    voiceEnabled = true
                    speakDhikr(if (ar) items[idx].arText else items[idx].enText)
                }
            }
            val btnToggleVoice = Button(context).apply {
                text = Strings.tr(store.appLanguage, "🔇 كتم القراءة", "🔇 Mute Voice")
                setBackgroundColor(Color.parseColor("#44334155"))
                setTextColor(Color.WHITE)
                isAllCaps = false
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener {
                    voiceEnabled = !voiceEnabled
                    if (!voiceEnabled) tts?.stop()
                    text = if (voiceEnabled) (Strings.tr(store.appLanguage, "🔇 كتم القراءة", "🔇 Mute Voice")) else (Strings.tr(store.appLanguage, "🔊 تفعيل القراءة", "🔊 Unmute Voice"))
                }
            }
            val btnPrevDhikr = Button(context).apply {
                text = Strings.tr(store.appLanguage, "↩️ السابق", "↩️ Prev")
                setBackgroundColor(Color.parseColor("#B45309"))
                setTextColor(Color.WHITE)
                isAllCaps = false
                textSize = 12.5f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f).apply { marginEnd = 6 }
                setOnClickListener {
                    if (left < items[idx].targetCount) {
                        left = items[idx].targetCount
                    } else if (idx > 0) {
                        idx--
                        left = items[idx].targetCount
                        stepTv.text = "${idx + 1} / ${items.size}"
                        val prevText = if (ar) items[idx].arText else items[idx].enText
                        dhikrTv.text = prevText
                        speakDhikr(prevText)
                    }
                    remTv.text = Strings.tr(store.appLanguage, "المتبقي: $left", "Remaining: $left")
                    vibrateOverlayDhikr(false)
                }
            }
            voiceRow.addView(btnPrevDhikr)
            voiceRow.addView(btnSpeak)
            voiceRow.addView(btnToggleVoice)

            // Realistic Falling-Bead Tasbeeh for counting Adhkar!
            val beadView = BeadTasbeehView(context).apply {
                beadTheme = store.selectedBeadTheme
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 240)
            }

            fun advanceDhikr() {
                left--
                if (left <= 0) {
                    vibrateOverlayDhikr(true)
                    idx++
                    if (idx >= items.size) {
                        Toast.makeText(
                            context,
                            Strings.tr(store.appLanguage, "تقبّل الله طاعتك! تم فتح الهاتف.", "May Allah accept your prayers! Phone unlocked."),
                            Toast.LENGTH_LONG
                        ).show()
                        hide()
                        onAdhkarCompleted()
                        return
                    }
                    left = items[idx].targetCount
                    stepTv.text = "${idx + 1} / ${items.size}"
                    val nextText = if (ar) items[idx].arText else items[idx].enText
                    dhikrTv.text = nextText
                    speakDhikr(nextText)
                } else {
                    vibrateOverlayDhikr(false)
                }
                remTv.text = Strings.tr(store.appLanguage, "المتبقي: $left", "Remaining: $left")
            }

            beadView.onBeadTapped = { advanceDhikr() }

            val hintTv = TextView(context).apply {
                text = Strings.tr(store.appLanguage, "اضغط على حبات السبحة لتنزيل حبة مع كل ذكر", "Tap the prayer beads to drop a bead for each Dhikr")
                textSize = 11.5f
                setTextColor(Color.parseColor("#94A3B8"))
                gravity = Gravity.CENTER
            }

            adhkarCard.addView(stepTv)
            adhkarCard.addView(dhikrTv)
            adhkarCard.addView(remTv)
            adhkarCard.addView(voiceRow)
            adhkarCard.addView(beadView)
            adhkarCard.addView(hintTv)
            root.addView(adhkarCard)

            initTtsAndSpeak(ar, if (ar) items[0].arText else items[0].enText)
        }

        val errTv = TextView(context).apply {
            text = ""
            textSize = 13f
            setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER
            setPadding(0, 4, 0, 6)
        }

        val pinIn = EditText(context).apply {
            hint = Strings.get(ar, "auth_msg")
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            background = glassCardBg("#55121C30", "#55475569", 22f)
            setPadding(28, 22, 28, 22)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                topMargin = 8; bottomMargin = 8
            }
        }

        val btnUnlock = Button(context).apply {
            text = Strings.get(ar, "parent_unlock")
            setBackgroundColor(Color.parseColor("#0284C7"))
            setTextColor(Color.WHITE)
            isAllCaps = false
            textSize = 14.5f
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            setOnClickListener {
                if (store.verifyPin(pinIn.text.toString())) {
                    hide()
                    when (mode) {
                        "PRAYER_LOCK" -> onPrayerUnlocked()
                        "ADHKAR_LOCK" -> onAdhkarCompleted()
                        "BEDTIME_LOCK" -> onBedtimeUnlocked()
                        "PHONE_LOCK" -> onPhoneUnlocked()
                        "PRAYER_BAN" -> { store.prayerBanUntilMs = 0L }
                    }
                } else {
                    errTv.text = Strings.get(ar, "wrong_pin")
                    pinIn.text.clear()
                }
            }
        }

        root.addView(pinIn)
        root.addView(errTv)
        root.addView(btnUnlock)

        if (mode == "PHONE_LOCK" || mode == "PRAYER_LOCK" || mode == "ADHKAR_LOCK" || mode == "BEDTIME_LOCK" || mode == "PRAYER_BAN") {
            val btnCalls = Button(context).apply {
                text = Strings.get(ar, "open_calls")
                setBackgroundColor(Color.parseColor("#0EA5E9"))
                setTextColor(Color.WHITE)
                isAllCaps = false
                textSize = 14.5f
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 12
                }
                setOnClickListener {
                    hide()
                    try {
                        context.startActivity(Intent(Intent.ACTION_DIAL).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        })
                    } catch (_: Exception) { }
                }
            }
            root.addView(btnCalls)
        } else if (mode == "APP_BLOCKED") {
            if (blockedPkg.isNotEmpty() && store.canUseFiveMinGrace(blockedPkg)) {
                val btnGrace = Button(context).apply {
                    text = Strings.tr(store.appLanguage, "⏳ 5 دقائق احتياطي (لإنهاء ما تفعله — مرة واحدة اليوم)", "⏳ +5 Min Emergency Grace (Once Today)")
                    setBackgroundColor(Color.parseColor("#D97706"))
                    setTextColor(Color.WHITE)
                    isAllCaps = false
                    textSize = 14f
                    setTypeface(null, Typeface.BOLD)
                    layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                        topMargin = 12
                    }
                    setOnClickListener {
                        if (store.grantFiveMinGrace(blockedPkg)) {
                            Toast.makeText(
                                context,
                                Strings.tr(store.appLanguage, "⏳ تم منحك 5 دقائق احتياطي لإنهاء عملك بسرعة!", "⏳ Granted 5 extra minutes!"),
                                Toast.LENGTH_LONG
                            ).show()
                            hide()
                        }
                    }
                }
                root.addView(btnGrace)
            }
            val btnHome = Button(context).apply {
                text = Strings.get(ar, "go_home")
                setBackgroundColor(Color.parseColor("#44334155"))
                setTextColor(Color.WHITE)
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = 12
                }
                setOnClickListener {
                    hide()
                    context.startActivity(Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_HOME)
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    })
                }
            }
            root.addView(btnHome)
        }

        scroll.addView(root)

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        @Suppress("DEPRECATION")
        scroll.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )

        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(dm)
        val fullW = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) wm.currentWindowMetrics.bounds.width() else dm.widthPixels
        val fullH = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) wm.currentWindowMetrics.bounds.height() else dm.heightPixels

        val params = WindowManager.LayoutParams(
            fullW,
            fullH,
            type,
            (WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_FULLSCREEN or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                if (isPrayer || isAdhkar) WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON else 0),
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        try {
            wm.addView(scroll, params)
            overlayView = scroll
            if (isPrayer && store.iqamaAudioEnabled) playAdhan()
            if ((isPrayer || isBan) && endMillis > System.currentTimeMillis()) {
                handler.post(countdownRunnable)
            }
        } catch (_: Exception) {
            overlayView = null
        }
    }

    fun hide() {
        handler.removeCallbacks(countdownRunnable)
        stopAdhan()
        stopTts()
        overlayView?.let {
            try { wm.removeView(it) } catch (_: Exception) { }
        }
        overlayView = null
        waveView = null
        currentMode = null
    }

    private fun playAdhan() {
        try {
            stopAdhan()
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            val afd = context.resources.openRawResourceFd(R.raw.iqama)
            mp.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
            afd.close()
            mp.prepare()
            mp.start()
            mediaPlayer = mp
            waveView?.isPlayingWave = true
            mp.setOnCompletionListener { waveView?.isPlayingWave = false }
        } catch (_: Exception) { }
    }

    fun stopAdhan() {
        try { context.startService(android.content.Intent(context, GuardianService::class.java).apply { action = "ACTION_STOP_ADHAN" }) } catch (_: Exception) { }
        try {
            mediaPlayer?.stop(); mediaPlayer?.release(); mediaPlayer = null
            waveView?.isPlayingWave = false
        } catch (_: Exception) { }
    }
}
