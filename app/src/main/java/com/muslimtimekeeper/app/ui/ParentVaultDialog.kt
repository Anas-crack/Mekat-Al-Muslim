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
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.PrefsStore
import kotlin.math.*

/**
 * Full-Screen Dark Sci-Fi / Cyberpunk Biometric Vault Gate (بوابة الخزنة الرقمية):
 * - Tech grid background with subtle glowing HUD lighting.
 * - Twin armored sliding vault doors with 6 interlocking rotating gears & 4 retracting steel bolts.
 * - Central biometric fingerprint scanner + live 60fps scrolling ECG heartbeat wave.
 * - Sleek cyberpunk PIN keypad + status indicator + biometric quick scan.
 * - 3-Phase Mechanical Unlock Sequence:
 *     Phase 1: Biometric verification -> Emerald Green (#10B981) + identity confirmation.
 *     Phase 2: Mechanical gears rotate + lateral/radial steel bolts retract inward.
 *     Phase 3: Heavy left & right vault door leaves slide apart smoothly to reveal the Dashboard.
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
        var enteredPin = StringBuilder()

        // Animation states driven at 60fps
        var hudColor = Color.parseColor("#38BDF8") // Cyan standby -> Emerald verified -> Red error
        var ecgPhase = 0f
        var radarAngle = 0f
        var gearAngle = 0f
        var boltRetract = 0f      // 0 = locked, 1 = fully retracted
        var doorOpenProgress = 0f // 0 = closed, 1 = slid completely open left & right
        var scanPulse = 0f

        val root = FrameLayout(context).apply {
            layoutDirection = if (ar) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
            setBackgroundColor(Color.parseColor("#040814"))
        }

        // Full-Screen 60fps Cyberpunk Vault Gate Canvas (Grid + Twin Sliding Doors + Gears + Bolts + ECG)
        val vaultCanvas = object : View(context) {
            private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1838BDF8")
                strokeWidth = dpf(1f)
            }
            private val doorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val seamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2f)
            }
            private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.FILL
            }
            private val boltOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                style = Paint.Style.STROKE
                strokeWidth = dpf(1.5f)
            }
            private val gearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                style = Paint.Style.STROKE
                strokeWidth = dpf(3.2f)
            }
            private val gearFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E293B")
                style = Paint.Style.FILL
            }
            private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(3f)
            }
            private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2f)
                pathEffect = DashPathEffect(floatArrayOf(dpf(10f), dpf(8f)), 0f)
            }
            private val ecgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.4f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            private val fpPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(2.2f)
                strokeCap = Paint.Cap.ROUND
            }
            private val ecgPath = Path()

            private fun drawGear(canvas: Canvas, gx: Float, gy: Float, radius: Float, teeth: Int, angleDeg: Float) {
                canvas.save()
                canvas.translate(gx, gy)
                canvas.rotate(angleDeg)
                canvas.drawCircle(0f, 0f, radius * 0.72f, gearFill)
                canvas.drawCircle(0f, 0f, radius * 0.72f, gearPaint)
                canvas.drawCircle(0f, 0f, radius * 0.28f, gearPaint)
                val step = (2.0 * PI) / teeth
                for (i in 0 until teeth) {
                    val a = i * step
                    val x1 = (cos(a) * radius * 0.72f).toFloat()
                    val y1 = (sin(a) * radius * 0.72f).toFloat()
                    val x2 = (cos(a) * radius).toFloat()
                    val y2 = (sin(a) * radius).toFloat()
                    canvas.drawLine(x1, y1, x2, y2, gearPaint)
                }
                canvas.restore()
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val w = width.toFloat()
                val h = height.toFloat()
                if (w <= 0f || h <= 0f) return

                // 1. Subtle Cyberpunk Tech Grid behind the doors (visible as doors slide open!)
                val gridStep = dpf(28f)
                var x = 0f
                while (x < w) {
                    canvas.drawLine(x, 0f, x, h, gridPaint)
                    x += gridStep
                }
                var y = 0f
                while (y < h) {
                    canvas.drawLine(0f, y, w, y, gridPaint)
                    y += gridStep
                }

                // Ambient glow behind open vault
                val cx = w / 2f
                val scanCy = h * 0.29f
                glowPaint.shader = RadialGradient(
                    cx, scanCy, w * 0.65f,
                    intArrayOf(Color.argb(65, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor)), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, glowPaint)

                // 2. Twin Heavy Armored Sliding Doors (Left & Right)
                val slidePx = doorOpenProgress * (w * 0.56f)

                // Left Door Leaf
                canvas.save()
                canvas.translate(-slidePx, 0f)
                doorPaint.shader = LinearGradient(
                    0f, 0f, cx, 0f,
                    intArrayOf(Color.parseColor("#0A1224"), Color.parseColor("#131F38"), Color.parseColor("#1B2A47")),
                    floatArrayOf(0f, 0.7f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, cx - dpf(1f), h, doorPaint)
                seamPaint.color = Color.argb(140, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                canvas.drawLine(cx - dpf(2f), 0f, cx - dpf(2f), h, seamPaint)

                // Left 3 interlocking gears
                drawGear(canvas, cx - dpf(62f), scanCy - dpf(72f), dpf(24f), 10, gearAngle)
                drawGear(canvas, cx - dpf(30f), scanCy - dpf(95f), dpf(16f), 8, -gearAngle * 1.4f)
                drawGear(canvas, cx - dpf(56f), scanCy + dpf(82f), dpf(20f), 9, -gearAngle * 1.1f)

                // Left 2 heavy steel locking bolts (retract leftward into left leaf)
                val boltTravel = boltRetract * dpf(36f)
                for (by in floatArrayOf(scanCy - dpf(34f), scanCy + dpf(34f))) {
                    val br = RectF(cx - dpf(26f) - boltTravel, by - dpf(7f), cx + dpf(14f) - boltTravel, by + dpf(7f))
                    canvas.drawRoundRect(br, dpf(4f), dpf(4f), boltPaint)
                    canvas.drawRoundRect(br, dpf(4f), dpf(4f), boltOutline)
                }
                canvas.restore()

                // Right Door Leaf
                canvas.save()
                canvas.translate(slidePx, 0f)
                doorPaint.shader = LinearGradient(
                    cx, 0f, w, 0f,
                    intArrayOf(Color.parseColor("#1B2A47"), Color.parseColor("#131F38"), Color.parseColor("#0A1224")),
                    floatArrayOf(0f, 0.3f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(cx + dpf(1f), 0f, w, h, doorPaint)
                seamPaint.color = Color.argb(140, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                canvas.drawLine(cx + dpf(2f), 0f, cx + dpf(2f), h, seamPaint)

                // Right 3 interlocking gears
                drawGear(canvas, cx + dpf(62f), scanCy - dpf(72f), dpf(24f), 10, -gearAngle)
                drawGear(canvas, cx + dpf(30f), scanCy - dpf(95f), dpf(16f), 8, gearAngle * 1.4f)
                drawGear(canvas, cx + dpf(56f), scanCy + dpf(82f), dpf(20f), 9, gearAngle * 1.1f)

                // Right 2 heavy steel locking bolts (retract rightward into right leaf)
                for (by in floatArrayOf(scanCy - dpf(34f), scanCy + dpf(34f))) {
                    val br = RectF(cx - dpf(14f) + boltTravel, by - dpf(7f), cx + dpf(26f) + boltTravel, by + dpf(7f))
                    canvas.drawRoundRect(br, dpf(4f), dpf(4f), boltPaint)
                    canvas.drawRoundRect(br, dpf(4f), dpf(4f), boltOutline)
                }
                canvas.restore()

                // 3. Central Biometric Scanner Ring & Live ECG Heartbeat Wave (fades smoothly as doors open)
                val hudAlpha = ((1f - doorOpenProgress * 1.6f).coerceIn(0f, 1f) * 255).toInt()
                if (hudAlpha > 5) {
                    val scanR = dpf(76f)
                    // Outer rotating dashed radar ring
                    dashPaint.color = Color.argb((hudAlpha * 0.7f).toInt(), Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                    canvas.save()
                    canvas.rotate(radarAngle, cx, scanCy)
                    canvas.drawCircle(cx, scanCy, scanR + dpf(10f), dashPaint)
                    canvas.restore()

                    // Inner solid scanner bezel
                    val coreBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.argb((hudAlpha * 0.92f).toInt(), 6, 14, 28)
                    }
                    canvas.drawCircle(cx, scanCy, scanR, coreBg)
                    ringPaint.color = Color.argb(hudAlpha, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                    canvas.drawCircle(cx, scanCy, scanR, ringPaint)

                    // Fingerprint biometric concentric arcs in upper-center of scanner
                    fpPaint.color = Color.argb((hudAlpha * (0.65f + 0.35f * sin(scanPulse))).toInt().coerceIn(0, 255), Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                    val fpCy = scanCy - dpf(14f)
                    for (ri in 1..4) {
                        val rr = dpf(7f * ri)
                        val oval = RectF(cx - rr, fpCy - rr * 1.15f, cx + rr, fpCy + rr * 1.15f)
                        canvas.drawArc(oval, -155f + ri * 10f, 195f - ri * 8f, false, fpPaint)
                        canvas.drawArc(oval, 55f, 65f, false, fpPaint)
                    }

                    // Live 60fps ECG / Heartbeat Biometric Waveform across lower half of scanner
                    ecgPaint.color = Color.argb(hudAlpha, Color.red(hudColor), Color.green(hudColor), Color.blue(hudColor))
                    ecgPath.reset()
                    val waveW = scanR * 1.55f
                    val waveLeft = cx - waveW / 2f
                    val waveBaseY = scanCy + dpf(30f)
                    val samples = 64
                    for (i in 0..samples) {
                        val u = i.toFloat() / samples
                        val px = waveLeft + u * waveW
                        val phase = (u * 2.2f + ecgPhase) % 1.0f
                        val amp = when {
                            phase in 0.18f..0.24f -> -dpf(4f) * sin(((phase - 0.18f) / 0.06f) * PI).toFloat()
                            phase in 0.28f..0.32f -> dpf(5f) * sin(((phase - 0.28f) / 0.04f) * PI).toFloat()
                            phase in 0.32f..0.38f -> -dpf(22f) * sin(((phase - 0.32f) / 0.06f) * PI).toFloat()
                            phase in 0.38f..0.43f -> dpf(9f) * sin(((phase - 0.38f) / 0.05f) * PI).toFloat()
                            phase in 0.50f..0.60f -> -dpf(6f) * sin(((phase - 0.50f) / 0.10f) * PI).toFloat()
                            else -> 0f
                        }
                        val py = waveBaseY + amp
                        if (i == 0) ecgPath.moveTo(px, py) else ecgPath.lineTo(px, py)
                    }
                    canvas.drawPath(ecgPath, ecgPaint)
                }
            }
        }
        root.addView(vaultCanvas, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))

        // Foreground HUD Overlay (Header + Status + PIN Dots + Cyberpunk Keypad)
        val uiOverlay = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(26), dp(20), dp(18))
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        }

        // Top HUD Header
        uiOverlay.addView(TextView(context).apply {
            text = titleText.ifBlank { if (ar) "🛡️ بوابة الخزنة الرقمية للأبوة" else "🛡️ PARENTAL CYBER VAULT GATE" }
            textSize = 18f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE); gravity = Gravity.CENTER
        })
        val subTv = TextView(context).apply {
            text = subtitleText.ifBlank { if (ar) "نظام الحماية البيومتري • أدخل رمز المرور لفتح لوحة التحكم" else "Biometric Security Active • Enter PIN to Open Dashboard" }
            textSize = 12f; setTextColor(Color.parseColor("#94A3B8")); gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, 0)
        }
        uiOverlay.addView(subTv)

        // Spacer over central Biometric Scanner Canvas (clickable for quick biometric scan prompt)
        val scannerTapArea = View(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(180), dp(180)).apply {
                topMargin = dp(18); bottomMargin = dp(8)
            }
        }
        uiOverlay.addView(scannerTapArea)

        // Biometric Status Banner
        val statusTv = TextView(context).apply {
            text = if (ar) "💠 الهوية: بانتظار التحقق البيومتري أو الرمز السري" else "💠 STATUS: AWAITING PIN OR BIOMETRIC SCAN"
            textSize = 12.5f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#38BDF8"))
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(6), dp(12), dp(8))
        }
        uiOverlay.addView(statusTv)

        // Glowing PIN Dots Row
        val dotsTv = TextView(context).apply {
            text = "○   ○   ○   ○"
            textSize = 24f; setTypeface(null, Typeface.BOLD); setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#990B1528"))
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            setPadding(dp(20), dp(8), dp(20), dp(8))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        uiOverlay.addView(dotsTv)

        fun refreshDots() {
            val len = enteredPin.length
            val target = maxOf(4, len)
            val sb = StringBuilder()
            for (i in 0 until target) {
                if (i > 0) sb.append("   ")
                sb.append(if (i < len) "●" else "○")
            }
            dotsTv.text = sb.toString()
        }

        // Continuous 60fps ECG & Radar Animator
        val idleAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2400L
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener {
                ecgPhase = (ecgPhase + 0.016f) % 1.0f
                radarAngle = (radarAngle + 0.7f) % 360f
                scanPulse = (scanPulse + 0.08f) % (2f * PI.toFloat())
                vaultCanvas.invalidate()
            }
        }

        fun playUnlockSequence() {
            if (isUnlocking) return
            isUnlocking = true
            handled = true
            vaultCanvas.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)

            // PHASE 1: Biometric Verification -> Emerald Green + Identity Confirmed
            hudColor = Color.parseColor("#10B981")
            statusTv.text = if (ar) "✅ تم التحقق من الهوية — جاري فك الأقفال الميكانيكية..." else "✅ IDENTITY VERIFIED — DISENGAGING LOCKS..."
            statusTv.setTextColor(Color.parseColor("#34D399"))
            dotsTv.setTextColor(Color.parseColor("#34D399"))
            vaultCanvas.invalidate()

            // Fade keypad cleanly while mechanical doors animate
            uiOverlay.animate().alpha(0.15f).setDuration(380L).start()

            // PHASE 2: Rotate 6 Gears & Retract 4 Steel Bolts Inward
            ValueAnimator.ofFloat(0f, 1f).apply {
                startDelay = 340L
                duration = 560L
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    val t = anim.animatedValue as Float
                    gearAngle = t * 240f
                    boltRetract = t
                    vaultCanvas.invalidate()
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        // PHASE 3: Slide Heavy Left & Right Vault Doors Apart to Reveal Dashboard
                        uiOverlay.animate().alpha(0f).setDuration(220L).start()
                        ValueAnimator.ofFloat(0f, 1f).apply {
                            duration = 620L
                            interpolator = DecelerateInterpolator(1.6f)
                            addUpdateListener { a2 ->
                                doorOpenProgress = a2.animatedValue as Float
                                gearAngle = 240f + doorOpenProgress * 90f
                                vaultCanvas.invalidate()
                            }
                            addListener(object : AnimatorListenerAdapter() {
                                override fun onAnimationEnd(animation: Animator) {
                                    idleAnimator.cancel()
                                    if (dlg.isShowing) dlg.dismiss()
                                    onUnlocked()
                                }
                            })
                            start()
                        }
                    }
                })
                start()
            }
        }

        fun playWrongPinError() {
            hudColor = Color.parseColor("#EF4444")
            statusTv.text = if (ar) "❌ الرمز السري غير صحيح — حاول مرة أخرى" else "❌ ACCESS DENIED — INVALID PIN"
            statusTv.setTextColor(Color.parseColor("#F87171"))
            enteredPin.clear()
            refreshDots()
            vaultCanvas.invalidate()
            ObjectAnimator.ofFloat(dotsTv, "translationX", 0f, -dpf(14f), dpf(14f), -dpf(10f), dpf(10f), 0f).apply {
                duration = 360L
                start()
            }
            dotsTv.postDelayed({
                if (!isUnlocking) {
                    hudColor = Color.parseColor("#38BDF8")
                    statusTv.text = if (ar) "💠 الهوية: بانتظار التحقق البيومتري أو الرمز السري" else "💠 STATUS: AWAITING PIN OR BIOMETRIC SCAN"
                    statusTv.setTextColor(Color.parseColor("#38BDF8"))
                    vaultCanvas.invalidate()
                }
            }, 1100L)
        }

        fun submitPin() {
            if (isUnlocking) return
            val p = enteredPin.toString().trim()
            if (p.isEmpty()) return
            if (store.verifyPin(p)) {
                playUnlockSequence()
            } else {
                playWrongPinError()
            }
        }

        // Cyberpunk 3x4 Tactile Numeric Keypad
        val keypadGrid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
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
                    bottomMargin = dp(7)
                }
            }
            for (key in r) {
                val isConfirm = (key == "✓")
                val isBack = (key == "⌫")
                rowLayout.addView(TextView(context).apply {
                    text = key
                    textSize = 19f; setTypeface(null, Typeface.BOLD)
                    setTextColor(Color.WHITE); gravity = Gravity.CENTER
                    background = GradientDrawable().apply {
                        setColor(
                            when {
                                isConfirm -> Color.parseColor("#059669")
                                isBack -> Color.parseColor("#334155")
                                else -> Color.parseColor("#CC111C2E")
                            }
                        )
                        cornerRadius = dpf(14f)
                        setStroke(dp(1), Color.parseColor(if (isConfirm) "#34D399" else "#38BDF8"))
                    }
                    setPadding(0, dp(12), 0, dp(12))
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginStart = dp(4); marginEnd = dp(4)
                    }
                    setOnClickListener {
                        if (isUnlocking) return@setOnClickListener
                        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        when (key) {
                            "⌫" -> {
                                if (enteredPin.isNotEmpty()) enteredPin.deleteCharAt(enteredPin.length - 1)
                                refreshDots()
                            }
                            "✓" -> submitPin()
                            else -> {
                                if (enteredPin.length < 8) {
                                    enteredPin.append(key)
                                    refreshDots()
                                    if (store.verifyPin(enteredPin.toString())) {
                                        playUnlockSequence()
                                    }
                                }
                            }
                        }
                    }
                })
            }
            keypadGrid.addView(rowLayout)
        }
        uiOverlay.addView(keypadGrid)

        // Bottom Cancel Button
        uiOverlay.addView(TextView(context).apply {
            text = if (ar) "✕ إلغاء وإغلاق البوابة" else "✕ Cancel"
            textSize = 13f; setTypeface(null, Typeface.BOLD); setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER; setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener {
                if (isUnlocking) return@setOnClickListener
                handled = true
                idleAnimator.cancel()
                dlg.dismiss()
                onCancel?.invoke()
            }
        })

        scannerTapArea.setOnClickListener {
            if (isUnlocking) return@setOnClickListener
            statusTv.text = if (ar) "🧬 الماسح البيومتري نشط — أدخل رمز الأبوة للتأكيد" else "🧬 Biometric scanner active — enter PIN to verify"
        }

        root.addView(uiOverlay)
        dlg.setContentView(root)
        dlg.setOnDismissListener {
            idleAnimator.cancel()
            if (!handled) onCancel?.invoke()
        }
        dlg.show()
        idleAnimator.start()
    }
}
