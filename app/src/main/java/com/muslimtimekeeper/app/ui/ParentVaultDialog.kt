package com.muslimtimekeeper.app.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.Window
import android.view.animation.PathInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.PrefsStore
import kotlin.math.*

/**
 * Clean, Zero-Overlap Dark Sci-Fi / Cyberpunk Biometric Vault Gate (بوابة الخزنة الرقمية):
 * Exact mechanical timing & motion choreography:
 *   1. gearRotation: 0° -> 180° (900ms, FastOutSlowIn)
 *   2. boltRetract:  0dp -> 18dp (500ms, 4 radial hydraulic bolts retracting inward)
 *   3. doorOpenFraction: 0f -> 1f (1100ms, delay 650ms, CubicBezier(0.77f, 0f, 0.175f, 1f))
 *      Twin #0F172A heavy doors slide apart left & right while the centered cyan/emerald wheel
 *      fades smoothly (alpha = 1f - doorOpenFraction) revealing the Parental Command Center.
 */
object ParentVaultDialog {

    fun show(
        context: Context,
        store: PrefsStore,
        titleText: String,
        subtitleText: String,
        onCancel: (() -> Unit)? = null,
        onUnlocked: () -> Unit
    ) {
        val dm = context.resources.displayMetrics
        fun dp(v: Int): Int = (v * dm.density).toInt()
        fun dpf(v: Float): Float = v * dm.density
        val ar = store.isArabic

        val dlg = Dialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.setCancelable(true)

        var handled = false
        var isUnlocking = false
        val enteredPin = StringBuilder()

        // Exact animation properties matching the requested specification
        var gearRotation = 0f       // 0f -> 180f (900ms)
        var boltRetractDp = 0f      // 0f -> 18f  (500ms)
        var doorOpenFraction = 0f   // 0f -> 1f   (1100ms, delay 650ms)
        var ecgPhase = 0f
        var hudColor = Color.parseColor("#06B6D4") // Cyan standby -> Emerald #10B981 verified -> Red #EF4444 error

        val root = FrameLayout(context).apply {
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.parseColor("#020617"))
        }

        // LAYER 0: Twin Mechanical Sliding Doors (#0F172A) + Subtle Tech Grid
        val doorsContainer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        fun makeDoorLeaf(isLeft: Boolean): View = object : View(context) {
            private val bgPaint = Paint().apply { color = Color.parseColor("#0F172A") }
            private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1606B6D4")
                strokeWidth = dpf(1f)
            }
            private val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6606B6D4")
                strokeWidth = dpf(2.5f)
            }
            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat(); val h = height.toFloat()
                canvas.drawRect(0f, 0f, w, h, bgPaint)
                val step = dpf(30f)
                var x = 0f; while (x < w) { canvas.drawLine(x, 0f, x, h, gridPaint); x += step }
                var y = 0f; while (y < h) { canvas.drawLine(0f, y, w, y, gridPaint); y += step }
                val seamX = if (isLeft) w - dpf(1.5f) else dpf(1.5f)
                canvas.drawLine(seamX, 0f, seamX, h, seamPaint)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        }

        val leftDoor = makeDoorLeaf(true)
        val rightDoor = makeDoorLeaf(false)
        doorsContainer.addView(leftDoor)
        doorsContainer.addView(rightDoor)
        root.addView(doorsContainer)

        // LAYER 1: Properly Spaced Scrollable Vertical Layout (ZERO text/element overlap on any screen!)
        val scroll = ScrollView(context).apply {
            isFillViewport = true
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val uiCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(28), dp(20), dp(20))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        }

        // 1. Clean Header
        uiCol.addView(TextView(context).apply {
            text = titleText.ifBlank { if (ar) "🛡️ بوابة الخزنة الرقمية" else "🛡️ Biometric Vault Gate" }
            textSize = 19f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        uiCol.addView(TextView(context).apply {
            text = subtitleText.ifBlank { if (ar) "أدخل رمز الأبوة لفتح لوحة التحكم" else "Enter Parental PIN to open Dashboard" }
            textSize = 12.5f; setTextColor(Color.parseColor("#94A3B8")); gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(14))
        })

        // 2. Dedicated Centered Mechanical Wheel, 4 Hydraulic Bolts & Live ECG Canvas (220dp x 220dp — never overlaps text!)
        val wheelView = object : View(context) {
            private val outerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(4.5f)
            }
            private val innerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2f)
                pathEffect = DashPathEffect(floatArrayOf(dpf(8f), dpf(6f)), 0f)
            }
            private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
            }
            private val gearToothPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(4f)
                strokeCap = Paint.Cap.ROUND
            }
            private val coreBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#091124")
            }
            private val fpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2f)
                strokeCap = Paint.Cap.ROUND
            }
            private val ecgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.2f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            private val ecgPath = Path()

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val cx = width / 2f
                val cy = height / 2f
                val r = minOf(width, height) * 0.41f

                // Rotating Mechanical Wheel + Gear Teeth + 4 Hydraulic Bolts
                canvas.save()
                canvas.rotate(gearRotation, cx, cy)

                // 16 clean outer mechanical gear teeth
                gearToothPaint.color = Color.argb(170, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                for (i in 0 until 16) {
                    val a = Math.toRadians(i * 22.5)
                    val x1 = cx + (cos(a) * (r + dpf(2f))).toFloat()
                    val y1 = cy + (sin(a) * (r + dpf(2f))).toFloat()
                    val x2 = cx + (cos(a) * (r + dpf(10f))).toFloat()
                    val y2 = cy + (sin(a) * (r + dpf(10f))).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, gearToothPaint)
                }

                // Core dark disk & main cyan/emerald ring
                canvas.drawCircle(cx, cy, r, coreBgPaint)
                outerRingPaint.color = hudColor
                canvas.drawCircle(cx, cy, r, outerRingPaint)

                // Dashed inner HUD ring
                innerRingPaint.color = Color.argb(150, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                canvas.drawCircle(cx, cy, r * 0.80f, innerRingPaint)

                // 4 Radial Hydraulic Locking Bolts (retract inward 0dp -> 18dp)
                boltPaint.color = Color.parseColor("#10B981")
                val boltW = dpf(12f)
                val boltH = dpf(20f)
                val retractPx = dpf(boltRetractDp)
                for (deg in floatArrayOf(0f, 90f, 180f, 270f)) {
                    canvas.save()
                    canvas.rotate(deg, cx, cy)
                    val topY = cy - r - dpf(4f) + retractPx
                    val rect = RectF(cx - boltW / 2f, topY, cx + boltW / 2f, topY + boltH)
                    canvas.drawRoundRect(rect, dpf(3f), dpf(3f), boltPaint)
                    canvas.restore()
                }
                canvas.restore()

                // Static upright Biometric Fingerprint + Live ECG Wave inside center
                fpPaint.color = hudColor
                val fpCy = cy - dpf(14f)
                for (ri in 1..4) {
                    val rr = dpf(6.5f * ri)
                    val oval = RectF(cx - rr, fpCy - rr * 1.1f, cx + rr, fpCy + rr * 1.1f)
                    canvas.drawArc(oval, -150f + ri * 8f, 190f - ri * 6f, false, fpPaint)
                }

                // Live ECG heartbeat wave
                ecgPaint.color = hudColor
                ecgPath.reset()
                val waveW = r * 1.32f
                val waveLeft = cx - waveW / 2f
                val waveY = cy + dpf(26f)
                val pts = 56
                for (i in 0..pts) {
                    val u = i.toFloat() / pts
                    val px = waveLeft + u * waveW
                    val ph = (u * 2.0f + ecgPhase) % 1.0f
                    val amp = when {
                        ph in 0.20f..0.26f -> -dpf(3.5f) * sin(((ph - 0.20f) / 0.06f) * PI).toFloat()
                        ph in 0.30f..0.34f -> dpf(4.5f) * sin(((ph - 0.30f) / 0.04f) * PI).toFloat()
                        ph in 0.34f..0.40f -> -dpf(18f) * sin(((ph - 0.34f) / 0.06f) * PI).toFloat()
                        ph in 0.40f..0.45f -> dpf(7.5f) * sin(((ph - 0.40f) / 0.05f) * PI).toFloat()
                        ph in 0.52f..0.60f -> -dpf(5f) * sin(((ph - 0.52f) / 0.08f) * PI).toFloat()
                        else -> 0f
                    }
                    if (i == 0) ecgPath.moveTo(px, waveY + amp) else ecgPath.lineTo(px, waveY + amp)
                }
                canvas.drawPath(ecgPath, ecgPaint)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(dp(220), dp(220)).apply {
                bottomMargin = dp(12)
            }
        }
        uiCol.addView(wheelView)

        // 3. Status Indicator Pill
        val statusTv = TextView(context).apply {
            text = if (ar) "💠 بانتظار التحقق من الرمز السري" else "💠 Awaiting PIN Verification"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#06B6D4"))
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(6), dp(14), dp(10))
        }
        uiCol.addView(statusTv)

        // 4. Clean PIN Dots Box
        val dotsTv = TextView(context).apply {
            text = "○   ○   ○   ○"
            textSize = 22f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#06B6D4"))
            }
            setPadding(dp(20), dp(9), dp(20), dp(9))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(14)
            }
        }
        uiCol.addView(dotsTv)

        fun refreshDots() {
            val len = enteredPin.length
            val count = maxOf(4, len)
            dotsTv.text = (0 until count).joinToString("   ") { if (it < len) "●" else "○" }
        }

        // Continuous 60fps ECG wave animator
        val ecgAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2200L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                ecgPhase = (ecgPhase + 0.018f) % 1.0f
                wheelView.invalidate()
            }
        }

        val keypadContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        fun playUnlockSequence() {
            if (isUnlocking) return
            isUnlocking = true
            handled = true
            wheelView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

            // Phase 1: Turn Biometric & ECG Emerald Green + Confirm Identity
            hudColor = Color.parseColor("#10B981")
            statusTv.text = if (ar) "✅ تم التحقق من الهوية — جاري فتح الخزنة..." else "✅ Identity Verified — Opening Vault..."
            statusTv.setTextColor(Color.parseColor("#10B981"))
            dotsTv.setTextColor(Color.parseColor("#10B981"))
            wheelView.invalidate()

            // Fade keypad cleanly out of the way
            keypadContainer.animate().alpha(0f).setDuration(350L).start()
            dotsTv.animate().alpha(0f).setDuration(350L).start()

            // 1. Gear rotation: 0 -> 180 deg in 900ms (FastOutSlowIn)
            ValueAnimator.ofFloat(0f, 180f).apply {
                duration = 900L
                interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
                addUpdateListener {
                    gearRotation = it.animatedValue as Float
                    wheelView.invalidate()
                }
                start()
            }

            // 2. Hydraulic bolt retraction: 0dp -> 18dp in 500ms
            ValueAnimator.ofFloat(0f, 18f).apply {
                duration = 500L
                addUpdateListener {
                    boltRetractDp = it.animatedValue as Float
                    wheelView.invalidate()
                }
                start()
            }

            // 3. Twin doors slide apart: 0f -> 1f in 1100ms, delay 650ms, CubicBezier(0.77, 0, 0.175, 1)
            ValueAnimator.ofFloat(0f, 1f).apply {
                startDelay = 650L
                duration = 1100L
                interpolator = PathInterpolator(0.77f, 0f, 0.175f, 1f)
                addUpdateListener { anim ->
                    doorOpenFraction = anim.animatedValue as Float
                    val doorW = leftDoor.width.toFloat()
                    leftDoor.translationX = -doorW * doorOpenFraction
                    rightDoor.translationX = doorW * doorOpenFraction
                    wheelView.alpha = (1f - doorOpenFraction).coerceIn(0f, 1f)
                    statusTv.alpha = (1f - doorOpenFraction * 1.4f).coerceIn(0f, 1f)
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        ecgAnimator.cancel()
                        if (dlg.isShowing) dlg.dismiss()
                        onUnlocked()
                    }
                })
                start()
            }
        }

        fun playWrongPin() {
            hudColor = Color.parseColor("#EF4444")
            statusTv.text = if (ar) "❌ الرمز السري غير صحيح" else "❌ Wrong PIN"
            statusTv.setTextColor(Color.parseColor("#F87171"))
            enteredPin.clear()
            refreshDots()
            wheelView.invalidate()
            ObjectAnimator.ofFloat(dotsTv, "translationX", 0f, -dpf(12f), dpf(12f), -dpf(8f), dpf(8f), 0f).apply {
                duration = 340L
                start()
            }
            dotsTv.postDelayed({
                if (!isUnlocking) {
                    hudColor = Color.parseColor("#06B6D4")
                    statusTv.text = if (ar) "💠 بانتظار التحقق من الرمز السري" else "💠 Awaiting PIN Verification"
                    statusTv.setTextColor(Color.parseColor("#06B6D4"))
                    wheelView.invalidate()
                }
            }, 1000L)
        }

        // 5. Clean 3x4 Numeric Keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("⌫", "0", "✓")
        )
        for (r in rows) {
            val rowLayout = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(8)
                }
            }
            for (key in r) {
                val isOk = (key == "✓")
                val isDel = (key == "⌫")
                rowLayout.addView(TextView(context).apply {
                    text = key
                    textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(when { isOk -> Color.parseColor("#059669"); isDel -> Color.parseColor("#334155"); else -> Color.parseColor("#1E293B") })
                        cornerRadius = dpf(12f)
                        setStroke(dp(1), Color.parseColor(if (isOk) "#10B981" else "#334155"))
                    }
                    setPadding(0, dp(11), 0, dp(11))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = dp(4); marginEnd = dp(4)
                    }
                    setOnClickListener {
                        if (isUnlocking) return@setOnClickListener
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        when (key) {
                            "⌫" -> { if (enteredPin.isNotEmpty()) enteredPin.deleteCharAt(enteredPin.length - 1); refreshDots() }
                            "✓" -> if (store.verifyPin(enteredPin.toString())) playUnlockSequence() else playWrongPin()
                            else -> if (enteredPin.length < 8) {
                                enteredPin.append(key); refreshDots()
                                if (store.verifyPin(enteredPin.toString())) playUnlockSequence()
                            }
                        }
                    }
                })
            }
            keypadContainer.addView(rowLayout)
        }

        // Cancel button
        keypadContainer.addView(TextView(context).apply {
            text = if (ar) "✕ إلغاء" else "✕ Cancel"
            textSize = 13.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER; setPadding(dp(12), dp(8), dp(12), dp(6))
            setOnClickListener {
                if (isUnlocking) return@setOnClickListener
                handled = true; ecgAnimator.cancel(); dlg.dismiss(); onCancel?.invoke()
            }
        })

        uiCol.addView(keypadContainer)
        scroll.addView(uiCol)
        root.addView(scroll)

        dlg.setContentView(root)
        dlg.setOnDismissListener {
            ecgAnimator.cancel()
            if (!handled) onCancel?.invoke()
        }
        dlg.show()
        ecgAnimator.start()
    }
}
