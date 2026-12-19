package com.muslimtimekeeper.app.ui

import com.muslimtimekeeper.app.core.Strings

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.AlertDialog
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.PrefsStore

/**
 * Islamic Emerald & Gold Parental Gate (بوابة تسجيل دخول ولي الأمر):
 * - Matches the refined emerald-and-gold Islamic visual identity:
 *     Deep emerald header (#0D4A3A -> #073327) with golden mosque domes & minarets silhouette,
 *     crescent emblem, "ميقات المسلم", "إدارة الأبناء والمتابعة" pill badge,
 *     graceful Islamic ogee arch curve into warm ivory (#FAF7F0) login panel.
 * - Supports BOTH:
 *     1. Parental PIN (with show/hide eye toggle & lock icon)
 *     2. Exact Voice Passphrase (بصمة الكلمة الصوتية):
 *        Father records a secret clear word (e.g. "افتح"). When unlocking, spoken text must match
 *        the saved passphrase EXACTLY (normalized); e.g. "افتح يا سمسم" is rejected if saved word is "افتح".
 * - Smooth Islamic arch gate opening animation upon verification.
 */
object ParentVaultDialog {

    private val tashkeelRegex = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]")

    private fun normalizeSpeechWord(raw: String): String {
        return tashkeelRegex.replace(raw, "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ة', 'ه').replace('ى', 'ي')
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
    }

    fun show(
        context: Context,
        store: PrefsStore,
        titleText: String,
        subtitleText: String,
        onVoiceRequest: (((String) -> Unit) -> Unit)? = null,
        onCancel: (() -> Unit)? = null,
        onUnlocked: () -> Unit
    ) {
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        fun dpf(v: Float): Float = v * dm.density
        val ar = store.isArabic

        val EMERALD_DARK = Color.parseColor("#0B4635")
        val EMERALD_DEEP = Color.parseColor("#073125")
        val GOLD = Color.parseColor("#C9A24D")
        val GOLD_LIGHT = Color.parseColor("#E6C87A")
        val IVORY = Color.parseColor("#FAF7F0")
        val INK_EMERALD = Color.parseColor("#0B4635")
        val INK_MUTED = Color.parseColor("#475569")

        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setCancelable(true)

        var handled = false
        var isUnlocking = false
        var pinVisible = false

        val root = FrameLayout(context).apply {
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(EMERALD_DEEP)
        }

        // Scrollable full-screen container for clean proportions on all phones
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val mainCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(IVORY)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // 1. Emerald & Gold Islamic Mosque Arch Header Canvas
        val headerFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(250)
            )
        }

        val headerBgCanvas = object : View(context) {
            private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val domePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2f)
                color = GOLD_LIGHT
            }
            private val archPath = Path()
            private val outerArchPath = Path()

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                if (w <= 0f || h <= 0f) return

                // Sky-to-Emerald warm cream top corner glow
                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.parseColor("#E6D8B5"), EMERALD_DARK, EMERALD_DEEP),
                    floatArrayOf(0f, 0.34f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, bgPaint)

                // Stylized Islamic mosque domes & minarets on left & right sides
                domePaint.color = Color.parseColor("#660B4635")
                // Left dome + minaret
                canvas.drawCircle(w * 0.14f, h * 0.36f, dpf(30f), domePaint)
                canvas.drawRect(w * 0.04f, h * 0.14f, w * 0.075f, h * 0.56f, domePaint)
                canvas.drawRect(w * 0.01f, h * 0.36f, w * 0.25f, h * 0.62f, domePaint)
                // Right dome + minaret
                domePaint.color = Color.parseColor("#66C9A24D")
                canvas.drawCircle(w * 0.86f, h * 0.36f, dpf(30f), domePaint)
                canvas.drawRect(w * 0.925f, h * 0.14f, w * 0.96f, h * 0.56f, domePaint)
                canvas.drawRect(w * 0.75f, h * 0.36f, w * 0.99f, h * 0.62f, domePaint)

                // Main deep emerald Islamic pointed arch filling center
                outerArchPath.reset()
                outerArchPath.moveTo(0f, h)
                outerArchPath.lineTo(0f, h * 0.42f)
                outerArchPath.cubicTo(w * 0.18f, h * 0.38f, w * 0.36f, h * 0.16f, w * 0.50f, dpf(14f))
                outerArchPath.cubicTo(w * 0.64f, h * 0.16f, w * 0.82f, h * 0.38f, w, h * 0.42f)
                outerArchPath.lineTo(w, h)
                outerArchPath.close()

                bgPaint.shader = LinearGradient(
                    0f, 0f, 0f, h,
                    intArrayOf(Color.parseColor("#0F5742"), EMERALD_DARK, EMERALD_DEEP),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawPath(outerArchPath, bgPaint)

                // Gold trimmed arch border
                linePaint.color = GOLD_LIGHT
                linePaint.strokeWidth = dpf(2.2f)
                canvas.drawPath(outerArchPath, linePaint)

                // Bottom Ivory Ogee Arch transition curve
                archPath.reset()
                archPath.moveTo(0f, h)
                archPath.lineTo(0f, h * 0.89f)
                archPath.cubicTo(w * 0.22f, h * 0.89f, w * 0.38f, h * 0.78f, w * 0.50f, h * 0.68f)
                archPath.cubicTo(w * 0.62f, h * 0.78f, w * 0.78f, h * 0.89f, w, h * 0.89f)
                archPath.lineTo(w, h)
                archPath.close()

                val ivoryPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = IVORY }
                canvas.drawPath(archPath, ivoryPaint)
                linePaint.color = GOLD
                linePaint.strokeWidth = dpf(2.5f)
                canvas.drawPath(archPath, linePaint)
            }
        }
        headerFrame.addView(headerBgCanvas, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Emblem & Brand Title centered inside the Emerald Arch
        val brandCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(34), dp(16), dp(12))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP)
        }
        val emblemTv = TextView(context).apply {
            text = "☪"
            textSize = 36f
            setTextColor(GOLD_LIGHT)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#083326"))
                setStroke(dp(2.5f.toInt()), GOLD_LIGHT)
            }
            layoutParams = LinearLayout.LayoutParams(dp(66), dp(66)).apply { bottomMargin = dp(8) }
        }
        brandCol.addView(emblemTv)
        brandCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "ميقات المسلم", "Miqat Al-Muslim")
            textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(GOLD_LIGHT); gravity = Gravity.CENTER
        })
        brandCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "✦ إدارة الأبناء والمتابعة ✦", "✦ Parental Management ✦")
            textSize = 12f; setTypeface(null, Typeface.BOLD); setTextColor(IVORY); gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#40000000"))
                cornerRadius = dpf(20f)
                setStroke(dp(1), GOLD)
            }
            setPadding(dp(14), dp(4), dp(14), dp(4))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(6) }
        })
        headerFrame.addView(brandCol)
        mainCol.addView(headerFrame)

        // 2. Warm Ivory Login Form Body
        val formCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(6), dp(24), dp(26))
        }

        formCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "تسجيل دخول ولي الأمر", "Parent Sign In")
            textSize = 23f; setTypeface(null, Typeface.BOLD); setTextColor(INK_EMERALD); gravity = Gravity.CENTER
        })
        formCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "تابع صلوات، أذكار، وحفظ أبنائك بكل يسر", "Manage prayers, adhkar, and Quran progress easily")
            textSize = 13f; setTextColor(INK_MUTED); gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(16))
        })

        // Status Feedback Label
        val statusTv = TextView(context).apply {
            text = ""
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(dp(8), dp(2), dp(8), dp(10))
        }
        formCol.addView(statusTv)

        fun showStatus(msg: String, colorHex: String) {
            statusTv.text = msg
            statusTv.setTextColor(Color.parseColor(colorHex))
            statusTv.visibility = View.VISIBLE
        }

        // Gold-Bordered PIN Field with Lock Icon & Eye Toggle
        val pinBox = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dpf(14f)
                setStroke(dp(1.5f.toInt()), GOLD)
            }
            setPadding(dp(14), dp(4), dp(14), dp(4))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(54)).apply {
                bottomMargin = dp(14)
            }
        }
        pinBox.addView(TextView(context).apply {
            text = "🔒"; textSize = 18f; setPadding(0, 0, dp(8), 0)
        })
        val pinInput = EditText(context).apply {
            hint = Strings.tr(store.appLanguage, "رمز المرور السري (PIN)", "Parental PIN")
            setHintTextColor(Color.parseColor("#94A3B8"))
            setTextColor(INK_EMERALD)
            textSize = 16f; setTypeface(null, Typeface.BOLD)
            background = null
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val eyeBtn = TextView(context).apply {
            text = "👁️"; textSize = 18f; setPadding(dp(8), dp(6), dp(4), dp(6))
            setOnClickListener {
                pinVisible = !pinVisible
                pinInput.inputType = if (pinVisible) {
                    InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_NORMAL
                } else {
                    InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                }
                pinInput.setSelection(pinInput.text.length)
            }
        }
        pinBox.addView(pinInput)
        pinBox.addView(eyeBtn)
        formCol.addView(pinBox)

        // Show default PIN (1234) hint ONLY if the parent has NOT changed it yet!
        if (store.isUsingDefaultPin()) {
            formCol.addView(TextView(context).apply {
                text = Strings.tr(
                    store.appLanguage,
                    "🔑 كلمة المرور الافتراضية لأول مرة: 1234 (يمكنك تغييرها من الإعدادات لحماية طفلك)",
                    "🔑 Default first-time PIN: 1234 (change it anytime in Settings)"
                )
                textSize = 11.5f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#92400E"))
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#FEF3C7"))
                    cornerRadius = dpf(10f)
                    setStroke(dp(1), GOLD)
                }
                setPadding(dp(10), dp(7), dp(10), dp(7))
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(12)
                }
            })
        }

        // Smooth Islamic Gate Opening Animation
        fun playEmeraldGateUnlock(message: String) {
            if (isUnlocking) return
            isUnlocking = true
            handled = true
            showStatus(message, "#059669")
            emblemTv.animate().scaleX(1.22f).scaleY(1.22f).rotation(360f).setDuration(550L).start()
            ValueAnimator.ofFloat(0f, 1f).apply {
                startDelay = 280L
                duration = 620L
                interpolator = DecelerateInterpolator(1.6f)
                addUpdateListener { anim ->
                    val t = anim.animatedValue as Float
                    headerFrame.translationY = -headerFrame.height * t * 0.85f
                    formCol.translationY = formCol.height * t * 0.55f
                    mainCol.alpha = (1f - t).coerceIn(0f, 1f)
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        if (dlg.isShowing) dlg.dismiss()
                        onUnlocked()
                    }
                })
                start()
            }
        }

        fun shakePinError(msg: String) {
            showStatus(msg, "#DC2626")
            ObjectAnimator.ofFloat(pinBox, "translationX", 0f, -dpf(14f), dpf(14f), -dpf(10f), dpf(10f), 0f).apply {
                duration = 340L; start()
            }
        }

        // Primary Pill Emerald Button ("دخول لإدارة الأبناء")
        val loginBtn = TextView(context).apply {
            text = Strings.tr(store.appLanguage, "دخول لإدارة الأبناء", "Enter Parental Dashboard")
            textSize = 16.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(EMERALD_DARK, Color.parseColor("#0F684E"))
            ).apply {
                cornerRadius = dpf(28f)
                setStroke(dp(2), GOLD)
            }
            setPadding(dp(20), dp(14), dp(20), dp(14))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(18)
            }
            setOnClickListener {
                if (isUnlocking) return@setOnClickListener
                val entered = pinInput.text.toString().trim()
                if (store.verifyPin(entered)) {
                    playEmeraldGateUnlock(Strings.tr(store.appLanguage, "✅ تم التحقق — جاري فتح لوحة الأبناء...", "✅ Verified — Opening Dashboard..."))
                } else {
                    pinInput.text.clear()
                    shakePinError(Strings.tr(store.appLanguage, "❌ رمز المرور غير صحيح، حاول مرة أخرى", "❌ Wrong PIN, please try again"))
                }
            }
        }
        formCol.addView(loginBtn)

        // Exact Voice Passphrase Login Option (بصمة الكلمة الصوتية)
        val hasVoicePass = store.parentVoicePassphrase.isNotBlank()
        val voiceCard = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#F1ECE0"))
                cornerRadius = dpf(16f)
                setStroke(dp(1), GOLD)
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }
        voiceCard.addView(TextView(context).apply {
            text = "🎙️"; textSize = 22f; setPadding(0, 0, dp(10), 0)
        })
        val voiceTv = TextView(context).apply {
            text = if (hasVoicePass) {
                Strings.tr(store.appLanguage, "تسجيل الدخول بالكلمة الصوتية السرية", "Unlock with Secret Voice Word")
            } else {
                Strings.tr(store.appLanguage, "إعداد كلمة صوتية سرية للدخول بالميكروفون", "Set Secret Voice Passphrase")
            }
            textSize = 14f; setTypeface(null, Typeface.BOLD); setTextColor(INK_EMERALD)
        }
        voiceCard.addView(voiceTv)

        fun triggerVoiceUnlock() {
            if (onVoiceRequest == null) {
                Toast.makeText(context, Strings.tr(store.appLanguage, "⚠️ ميزة الصوت غير متاحة حالياً", "⚠️ Voice unavailable"), Toast.LENGTH_SHORT).show()
                return
            }
            val savedNorm = normalizeSpeechWord(store.parentVoicePassphrase)
            if (savedNorm.isBlank()) {
                // First-time setup: verify PIN first or let parent record secret word
                showStatus(Strings.tr(store.appLanguage, "🎙️ انطق كلمتك السرية بوضوح الآن لحفظها...", "🎙️ Speak your secret word clearly to save it..."), "#0B4635")
                onVoiceRequest.invoke { spoken ->
                    val norm = normalizeSpeechWord(spoken)
                    if (norm.length < 2) {
                        showStatus(Strings.tr(store.appLanguage, "⚠️ الكلمة غير واضحة — يرجى التسجيل مرة أخرى", "⚠️ Unclear word — please try again"), "#DC2626")
                    } else {
                        AlertDialog.Builder(context)
                            .setTitle(Strings.tr(store.appLanguage, "🎙️ تأكيد الكلمة الصوتية السرية", "🎙️ Confirm Voice Passphrase"))
                            .setMessage(Strings.tr(store.appLanguage, "هل تريد حفظ «$spoken» ككلمة سرية صوتية؟\nلن تفتح اللوحة إلا إذا نُطقت نفس هذه الكلمة بالضبط.", "Save \"$spoken\" as your exact secret voice word?"))
                            .setPositiveButton(Strings.tr(store.appLanguage, "حفظ وتفعيل", "Save")) { _, _ ->
                                store.parentVoicePassphrase = norm
                                voiceTv.text = Strings.tr(store.appLanguage, "تسجيل الدخول بالكلمة الصوتية السرية", "Unlock with Secret Voice Word")
                                showStatus(Strings.tr(store.appLanguage, "✅ تم حفظ الكلمة الصوتية السرية بنجاح!", "✅ Voice passphrase saved!"), "#059669")
                            }
                            .setNegativeButton(Strings.tr(store.appLanguage, "إعادة التسجيل", "Retry")) { _, _ -> triggerVoiceUnlock() }
                            .show()
                    }
                }
            } else {
                // Strict Exact Match verification!
                showStatus(Strings.tr(store.appLanguage, "🎙️ انطق الكلمة السرية بالضبط الآن...", "🎙️ Speak your exact secret word now..."), "#0B4635")
                onVoiceRequest.invoke { spoken ->
                    val norm = normalizeSpeechWord(spoken)
                    when {
                        norm.length < 2 -> {
                            showStatus(Strings.tr(store.appLanguage, "⚠️ الكلمة غير واضحة — يرجى المحاولة مرة أخرى", "⚠️ Unclear speech — please try again"), "#DC2626")
                        }
                        norm == savedNorm -> {
                            playEmeraldGateUnlock(Strings.tr(store.appLanguage, "✅ تطابقت الكلمة الصوتية — جاري فتح اللوحة...", "✅ Voice word matched — Opening..."))
                        }
                        else -> {
                            shakePinError(Strings.tr(store.appLanguage, "❌ الكلمة «$spoken» غير مطابقة للكلمة السرية!", "❌ \"$spoken\" does not match your secret word!"))
                        }
                    }
                }
            }
        }
        voiceCard.setOnClickListener { triggerVoiceUnlock() }
        formCol.addView(voiceCard)
        formCol.addView(TextView(context).apply {
            text = Strings.tr(
                store.appLanguage,
                "📶 البصمة الصوتية تدعم العمل بدون إنترنت (عند توفر حزمة الصوت على جهازك)",
                "📶 Voice passphrase supports offline recognition (when device voice pack is installed)"
            )
            textSize = 10.5f
            setTextColor(INK_MUTED)
            gravity = Gravity.CENTER
            setPadding(dp(8), 0, dp(8), dp(8))
        })

        // Small option to change/reset Voice Passphrase (only after PIN confirmation)
        if (hasVoicePass) {
            formCol.addView(TextView(context).apply {
                text = Strings.tr(store.appLanguage, "تغيير الكلمة الصوتية السرية (يتطلب رمز PIN)", "Change voice passphrase (requires PIN)")
                textSize = 11.5f; setTextColor(INK_MUTED); gravity = Gravity.CENTER; setPadding(dp(8), dp(2), dp(8), dp(10))
                setOnClickListener {
                    if (store.verifyPin(pinInput.text.toString().trim())) {
                        store.parentVoicePassphrase = ""
                        voiceTv.text = Strings.tr(store.appLanguage, "إعداد كلمة صوتية سرية للدخول بالميكروفون", "Set Secret Voice Passphrase")
                        showStatus(Strings.tr(store.appLanguage, "اضغط على زر الميكروفون لتسجيل كلمة جديدة", "Tap the mic button to record a new word"), "#0B4635")
                    } else {
                        shakePinError(Strings.tr(store.appLanguage, "اكتب رمز PIN الصحيح أولاً لتغيير الكلمة الصوتية", "Enter valid PIN first to reset voice word"))
                    }
                }
            })
        }

        // Bottom Gold Ornament Divider + Cancel Link
        formCol.addView(TextView(context).apply {
            text = "──────  ✦  ──────"
            textSize = 13f; setTextColor(GOLD); gravity = Gravity.CENTER; setPadding(0, dp(6), 0, dp(8))
        })
        formCol.addView(TextView(context).apply {
            text = Strings.tr(store.appLanguage, "إلغاء والعودة للتطبيق", "Cancel & Return")
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(INK_EMERALD); gravity = Gravity.CENTER
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener {
                if (isUnlocking) return@setOnClickListener
                handled = true
                dlg.dismiss()
                onCancel?.invoke()
            }
        })

        mainCol.addView(formCol)
        scroll.addView(mainCol)
        root.addView(scroll)

        dlg.setContentView(root)
        dlg.setOnDismissListener {
            if (!handled) onCancel?.invoke()
        }
        dlg.show()
    }
}
