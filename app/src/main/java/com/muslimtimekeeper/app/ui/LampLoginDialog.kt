package com.muslimtimekeeper.app.ui

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.DevAccount
import com.muslimtimekeeper.app.core.PrefsStore
import java.util.Locale

object LampLoginDialog {

    private fun normalizeArName(raw: String): String {
        return raw.trim()
            .replace(Regex("\\s+"), " ")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ى', 'ي')
            .replace('ة', 'ه')
    }

    private fun isValidNameForAccount(raw: String, acc: DevAccount): Boolean {
        val cleaned = raw.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isBlank()) return false
        if (acc.nameEn.isNotBlank()) {
            val targetEn = acc.nameEn.trim().replace(Regex("\\s+"), " ")
            if (cleaned.equals(targetEn, ignoreCase = true)) return true
        }
        if (acc.nameAr.isNotBlank()) {
            if (normalizeArName(cleaned) == normalizeArName(acc.nameAr)) return true
        }
        return false
    }

    fun show(context: Context, isArabic: Boolean, store: PrefsStore, onAuthenticated: (Int) -> Unit) {
        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.parseColor("#060912")))
        dlg.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()
        fun dpf(v: Float): Float = v * d

        var isLit = false
        var glowFactor = 0f
        var cordPullPx = 0f
        var selectedSlot = 0 // 0 = not chosen yet; must choose 1, 2, or 3!

        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor("#060912"))
        }

        val scroll = ScrollView(context).apply { isFillViewport = true }
        val contentCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(14), dp(20), dp(24))
        }

        val loginCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(16))
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#D9121A2B"))
                cornerRadius = dpf(24f)
                setStroke(dp(1), Color.parseColor("#77F5D061"))
            }
            alpha = 0f
            scaleX = 0.88f
            scaleY = 0.88f
            translationY = dpf(28f)
            visibility = View.INVISIBLE
            elevation = dpf(14f)
        }

        val lampView = object : View(context) {
            private val bgGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val conePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val standPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
            private val shadePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val cordPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeCap = Paint.Cap.ROUND
                strokeWidth = dpf(2f)
            }
            private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val hintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = dpf(11.5f)
            }

            private var dragStartY = 0f
            private var draggingCord = false

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                val cx = w / 2f

                if (glowFactor > 0.01f) {
                    val bulbY = h * 0.44f
                    bgGlowPaint.shader = RadialGradient(
                        cx, bulbY, w * 0.72f,
                        intArrayOf(
                            Color.argb((135 * glowFactor).toInt(), 255, 212, 130),
                            Color.argb((65 * glowFactor).toInt(), 217, 119, 6),
                            Color.TRANSPARENT
                        ),
                        floatArrayOf(0f, 0.45f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawCircle(cx, bulbY, w * 0.72f, bgGlowPaint)

                    val cone = Path().apply {
                        moveTo(cx - dpf(44f), h * 0.46f)
                        lineTo(cx + dpf(44f), h * 0.46f)
                        lineTo(cx + dpf(145f), h)
                        lineTo(cx - dpf(145f), h)
                        close()
                    }
                    conePaint.shader = LinearGradient(
                        cx, h * 0.46f, cx, h,
                        Color.argb((105 * glowFactor).toInt(), 253, 224, 132),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP
                    )
                    canvas.drawPath(cone, conePaint)
                }

                val shadeTopY = h * 0.14f
                val shadeBotY = h * 0.46f
                val baseY = h * 0.90f

                standPaint.strokeWidth = dpf(4.5f)
                standPaint.color = lerpColor(Color.parseColor("#2A3244"), Color.parseColor("#8C6D46"), glowFactor)
                canvas.drawLine(cx, shadeBotY - dpf(6f), cx, baseY, standPaint)

                standPaint.strokeWidth = dpf(3.8f)
                canvas.drawLine(cx, baseY - dpf(24f), cx - dpf(32f), h * 0.96f, standPaint)
                canvas.drawLine(cx, baseY - dpf(24f), cx + dpf(32f), h * 0.96f, standPaint)

                val shadePath = Path().apply {
                    moveTo(cx - dpf(34f), shadeTopY)
                    lineTo(cx + dpf(34f), shadeTopY)
                    lineTo(cx + dpf(58f), shadeBotY)
                    lineTo(cx - dpf(58f), shadeBotY)
                    close()
                }
                val topCol = lerpColor(Color.parseColor("#1D2433"), Color.parseColor("#FFF2CC"), glowFactor)
                val botCol = lerpColor(Color.parseColor("#131824"), Color.parseColor("#F59E0B"), glowFactor)
                shadePaint.shader = LinearGradient(cx, shadeTopY, cx, shadeBotY, topCol, botCol, Shader.TileMode.CLAMP)
                canvas.drawPath(shadePath, shadePaint)

                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = dpf(1.5f)
                    color = lerpColor(Color.parseColor("#3B465E"), Color.parseColor("#FDE68A"), glowFactor)
                }
                canvas.drawPath(shadePath, rimPaint)

                val cordBaseX = cx + dpf(26f)
                val cordBaseY = shadeBotY
                val knobY = cordBaseY + dpf(40f) + cordPullPx

                cordPaint.color = lerpColor(Color.parseColor("#64748B"), Color.parseColor("#FDE68A"), glowFactor)
                canvas.drawLine(cordBaseX, cordBaseY, cordBaseX, knobY, cordPaint)

                knobPaint.color = lerpColor(Color.parseColor("#94A3B8"), Color.parseColor("#F5D061"), glowFactor)
                canvas.drawCircle(cordBaseX, knobY, dpf(6.5f), knobPaint)

                hintPaint.color = if (isLit) Color.parseColor("#FDE68A") else Color.parseColor("#94A3B8")
                val hintStr = if (isLit) {
                    if (isArabic) "✨ تم إضاءة اللوحة — اسحب الحبل للإطفاء" else "✨ Light's ON — Pull cord to toggle"
                } else {
                    if (isArabic) "⬇️ اسحب الحبل أو اضغط على المصباح للإضاءة" else "⬇️ Pull cord or tap lamp to glow"
                }
                canvas.drawText(hintStr, cx, h * 0.99f, hintPaint)
            }

            override fun onTouchEvent(ev: MotionEvent): Boolean {
                when (ev.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { dragStartY = ev.y; draggingCord = true; return true }
                    MotionEvent.ACTION_MOVE -> {
                        if (draggingCord) {
                            cordPullPx = (ev.y - dragStartY).coerceIn(0f, dpf(54f))
                            invalidate()
                        }
                        return true
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        if (draggingCord) {
                            draggingCord = false
                            val pulledEnough = cordPullPx >= dpf(18f) || Math.abs(ev.y - dragStartY) < dpf(12f)
                            ValueAnimator.ofFloat(cordPullPx, 0f).apply {
                                duration = 260L
                                interpolator = OvershootInterpolator(1.6f)
                                addUpdateListener { cordPullPx = it.animatedValue as Float; invalidate() }
                                start()
                            }
                            if (pulledEnough) {
                                isLit = !isLit
                                val targetGlow = if (isLit) 1f else 0f
                                ValueAnimator.ofFloat(glowFactor, targetGlow).apply {
                                    duration = 420L
                                    interpolator = DecelerateInterpolator()
                                    addUpdateListener { glowFactor = it.animatedValue as Float; invalidate() }
                                    start()
                                }
                                if (isLit) {
                                    loginCard.visibility = View.VISIBLE
                                    loginCard.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
                                        .setDuration(380L).setInterpolator(OvershootInterpolator(1.08f)).start()
                                } else {
                                    loginCard.animate().alpha(0f).scaleX(0.88f).scaleY(0.88f).translationY(dpf(28f))
                                        .setDuration(240L).withEndAction { if (!isLit) loginCard.visibility = View.INVISIBLE }.start()
                                }
                            }
                        }
                        return true
                    }
                }
                return super.onTouchEvent(ev)
            }
        }

        contentCol.addView(lampView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(200)))

        loginCard.addView(TextView(context).apply {
            text = "🛠️ DEVELOPER MODE"
            textSize = 11f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F5D061"))
            gravity = Gravity.CENTER
            letterSpacing = 0.14f
        })
        loginCard.addView(TextView(context).apply {
            text = if (isArabic) "أهلاً بعودتك يا مطور" else "Welcome back."
            textSize = 20f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(2))
        })
        loginCard.addView(TextView(context).apply {
            text = if (isArabic) "هل أنت المطور الأول أم الثاني أم الثالث؟" else "Which developer slot are you (1, 2, or 3)?"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FDE68A"))
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(10))
        })

        // Developer Slot Selector Row (المطور 1 / المطور 2 / المطور 3)
        val slotRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
        val slotBtns = mutableListOf<TextView>()
        val slotLabels = if (isArabic) {
            listOf(1 to "المطور ١", 2 to "المطور ٢", 3 to "المطور ٣")
        } else {
            listOf(1 to "Dev #1", 2 to "Dev #2", 3 to "Dev #3")
        }

        fun updateSlotStyles() {
            for (i in slotBtns.indices) {
                val slotNum = i + 1
                val btn = slotBtns[i]
                val isSel = (selectedSlot == slotNum)
                btn.background = if (isSel) {
                    GradientDrawable(
                        GradientDrawable.Orientation.LEFT_RIGHT,
                        intArrayOf(Color.parseColor("#F5D061"), Color.parseColor("#D97706"))
                    ).apply { cornerRadius = dpf(12f) }
                } else {
                    GradientDrawable().apply {
                        setColor(Color.parseColor("#182238"))
                        cornerRadius = dpf(12f)
                        setStroke(dp(1), Color.parseColor("#44F5D061"))
                    }
                }
                btn.setTextColor(if (isSel) Color.parseColor("#0A1124") else Color.parseColor("#CBD5E1"))
            }
        }

        for ((slotNum, label) in slotLabels) {
            val tv = TextView(context).apply {
                text = label
                textSize = 12.5f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(10), dp(8), dp(10))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(3); marginEnd = dp(3)
                }
                setOnClickListener {
                    selectedSlot = slotNum
                    updateSlotStyles()
                }
            }
            slotBtns.add(tv)
            slotRow.addView(tv)
        }
        updateSlotStyles()
        loginCard.addView(slotRow)

        fun inputBg(): GradientDrawable = GradientDrawable().apply {
            setColor(Color.parseColor("#182238"))
            cornerRadius = dpf(14f)
            setStroke(dp(1), Color.parseColor("#44F5D061"))
        }

        loginCard.addView(TextView(context).apply {
            text = if (isArabic) "اسم المطور (عربي أو إنجليزي)" else "Developer Name (Arabic or English)"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(dp(4), 0, dp(4), dp(4))
        })
        val nameIn = EditText(context).apply {
            hint = if (isArabic) "اكتب الاسم هنا..." else "Enter name..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PERSON_NAME
            background = inputBg()
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }
        loginCard.addView(nameIn)

        loginCard.addView(TextView(context).apply {
            text = if (isArabic) "كلمة المرور" else "Passcode"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(dp(4), 0, dp(4), dp(4))
        })
        val passIn = EditText(context).apply {
            hint = "••••••••"
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            background = inputBg()
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        loginCard.addView(passIn)

        val errTv = TextView(context).apply {
            text = ""
            textSize = 12.5f
            setTextColor(Color.parseColor("#F87171"))
            gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, dp(8))
        }
        loginCard.addView(errTv)

        fun shakeError(msg: String) {
            errTv.text = msg
            ObjectAnimator.ofFloat(loginCard, "translationX", 0f, -14f, 14f, -10f, 10f, 0f).setDuration(320L).start()
        }

        val btnSignIn = Button(context).apply {
            text = if (isArabic) "🔓 دخول وتفعيل وضع المطور" else "🔓 Sign In"
            isAllCaps = false
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0A1124"))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#F5D061"), Color.parseColor("#D97706"))
            ).apply { cornerRadius = dpf(14f) }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
                bottomMargin = dp(8)
            }
            setOnClickListener {
                if (selectedSlot !in 1..3) {
                    shakeError(if (isArabic) "⚠️ اختر رقمك أولاً (المطور ١ أو ٢ أو ٣)" else "⚠️ Select your developer number first")
                    return@setOnClickListener
                }
                val acc = store.getDevAccount(selectedSlot)
                if (!acc.enabled || acc.passHash.isBlank() || (acc.nameAr.isBlank() && acc.nameEn.isBlank())) {
                    shakeError(if (isArabic) "❌ رقم المطور غير صحيح أو غير مفعّل" else "❌ Invalid or inactive developer slot")
                    return@setOnClickListener
                }
                val enteredName = nameIn.text.toString()
                val enteredPassHash = store.sha256DevPass(passIn.text.toString())

                if (!isValidNameForAccount(enteredName, acc)) {
                    shakeError(if (isArabic) "❌ اسم المطور لا يطابق رقم المطور المختار" else "❌ Developer name does not match slot #$selectedSlot")
                    return@setOnClickListener
                }
                if (enteredPassHash != acc.passHash) {
                    shakeError(if (isArabic) "❌ كلمة المرور غير صحيحة" else "❌ Incorrect passcode")
                    return@setOnClickListener
                }
                store.activeDeveloperSlot = selectedSlot
                dlg.dismiss()
                onAuthenticated(selectedSlot)
            }
        }
        loginCard.addView(btnSignIn)

        val btnCancel = TextView(context).apply {
            text = if (isArabic) "إغلاق" else "Close"
            textSize = 13f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(4))
            setOnClickListener { dlg.dismiss() }
        }
        loginCard.addView(btnCancel)

        contentCol.addView(loginCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(4)
        })

        val closeX = TextView(context).apply {
            text = "✕"
            textSize = 18f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            setOnClickListener { dlg.dismiss() }
        }

        scroll.addView(contentCol)
        root.addView(scroll, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        root.addView(closeX, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.TOP or Gravity.END).apply {
            topMargin = dp(12)
            marginEnd = dp(12)
        })

        dlg.setContentView(root)
        dlg.show()
    }

    private fun lerpColor(c1: Int, c2: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val a = (Color.alpha(c1) + (Color.alpha(c2) - Color.alpha(c1)) * f).toInt()
        val r = (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * f).toInt()
        val g = (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * f).toInt()
        val b = (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * f).toInt()
        return Color.argb(a, r, g, b)
    }
}
