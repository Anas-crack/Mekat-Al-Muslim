package com.muslimtimekeeper.app.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.*
import com.muslimtimekeeper.app.core.PrefsStore

/**
 * Interactive Metallic Safe / Vault Door dialog for Parental Control PIN.
 * Displays a realistic circular steel vault with rotating 4-spoke wheel handle,
 * 4 retracting locking bolts, LED status ring, and 3D door-swing unlock animation.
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

        val dlg = Dialog(context)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.setCancelable(true)

        var handled = false
        var isUnlocking = false

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(22), dp(20), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.parseColor("#0F172A"), Color.parseColor("#1E293B"), Color.parseColor("#0B1120"))
            ).apply {
                cornerRadius = dpf(24f)
                setStroke(dp(2), Color.parseColor("#475569"))
            }
        }

        // Top metallic vault badge
        root.addView(TextView(context).apply {
            text = titleText.ifBlank { if (ar) "🔐 خزنة تحكم الأبوة" else "🔐 Parental Control Vault" }
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F8FAFC"))
            gravity = Gravity.CENTER
        })

        root.addView(TextView(context).apply {
            text = subtitleText.ifBlank {
                if (ar) "أدخل الرقم السري للأبوة لفتح الخزنة وإدارة التحكم"
                else "Enter Parental PIN to unlock the vault"
            }
            textSize = 12f
            setTextColor(Color.parseColor("#94A3B8"))
            gravity = Gravity.CENTER
            setPadding(0, dp(4), 0, dp(14))
        })

        // Custom Canvas Metallic Safe / Vault Door View
        val vaultFrame = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(168), dp(168)).apply {
                bottomMargin = dp(14)
            }
            clipChildren = false
        }

        // Glowing interior revealed when the steel door swings open
        val interiorView = TextView(context).apply {
            text = "🔓"
            textSize = 44f
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#064E3B"), Color.parseColor("#10B981"))
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(3), Color.parseColor("#34D399"))
            }
            layoutParams = FrameLayout.LayoutParams(dp(136), dp(136), Gravity.CENTER)
            alpha = 0f
        }
        vaultFrame.addView(interiorView)

        var wheelAngleDeg = 0f
        var boltRetract = 0f // 0 = locked outward, 1 = retracted inward
        var ledColor = Color.parseColor("#F59E0B") // Amber locked -> Emerald unlocked -> Red error

        val doorView = object : View(context) {
            private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val doorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(3f)
            }
            private val ledPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dpf(4.5f)
            }
            private val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.FILL
            }
            private val boltStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                style = Paint.Style.STROKE
                strokeWidth = dpf(1.4f)
            }
            private val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                style = Paint.Style.STROKE
                strokeWidth = dpf(6f)
                strokeCap = Paint.Cap.ROUND
            }
            private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val rivetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
            }

            override fun onDraw(canvas: Canvas) {
                super.onDraw(canvas)
                val cx = width / 2f
                val cy = height / 2f
                val outerR = minOf(width, height) * 0.46f
                val doorR = outerR * 0.85f

                // Outer armored casing
                framePaint.shader = RadialGradient(
                    cx - outerR * 0.25f, cy - outerR * 0.25f, outerR * 1.4f,
                    intArrayOf(Color.parseColor("#64748B"), Color.parseColor("#334155"), Color.parseColor("#0F172A")),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, outerR, framePaint)

                // 4 steel locking bolts (slide inward as boltRetract goes 0 -> 1)
                val boltLen = dpf(18f)
                val boltHalfH = dpf(5.5f)
                val boltOffset = doorR - dpf(4f) - boltRetract * dpf(16f)
                for (angle in floatArrayOf(0f, 90f, 180f, 270f)) {
                    canvas.save()
                    canvas.rotate(angle, cx, cy)
                    val rect = RectF(cx + boltOffset - boltLen * 0.4f, cy - boltHalfH, cx + boltOffset + boltLen * 0.6f, cy + boltHalfH)
                    canvas.drawRoundRect(rect, dpf(3f), dpf(3f), boltPaint)
                    canvas.drawRoundRect(rect, dpf(3f), dpf(3f), boltStroke)
                    canvas.restore()
                }

                // Brushed circular vault door
                doorPaint.shader = LinearGradient(
                    cx - doorR, cy - doorR, cx + doorR, cy + doorR,
                    intArrayOf(Color.parseColor("#475569"), Color.parseColor("#1E293B"), Color.parseColor("#334155")),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, doorR, doorPaint)

                // Glowing LED status ring
                ledPaint.color = ledColor
                canvas.drawCircle(cx, cy, doorR * 0.90f, ledPaint)

                // 8 perimeter steel rivets
                for (i in 0 until 8) {
                    val rad = Math.toRadians(i * 45.0 + 22.5)
                    val rx = cx + (Math.cos(rad) * doorR * 0.76f).toFloat()
                    val ry = cy + (Math.sin(rad) * doorR * 0.76f).toFloat()
                    canvas.drawCircle(rx, ry, dpf(2.8f), rivetPaint)
                }

                // Rotating 4-spoke stainless steel vault wheel
                canvas.save()
                canvas.rotate(wheelAngleDeg, cx, cy)
                val wheelR = doorR * 0.48f
                rimPaint.color = Color.parseColor("#CBD5E1")
                rimPaint.strokeWidth = dpf(5.5f)
                canvas.drawCircle(cx, cy, wheelR, rimPaint)

                for (a in floatArrayOf(0f, 90f, 180f, 270f)) {
                    val rad = Math.toRadians(a.toDouble())
                    val ex = cx + (Math.cos(rad) * wheelR).toFloat()
                    val ey = cy + (Math.sin(rad) * wheelR).toFloat()
                    canvas.drawLine(cx, cy, ex, ey, spokePaint)
                }

                // Center steel cap
                hubPaint.shader = RadialGradient(
                    cx - dpf(4f), cy - dpf(4f), dpf(16f),
                    intArrayOf(Color.parseColor("#F8FAFC"), Color.parseColor("#94A3B8"), Color.parseColor("#334155")),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawCircle(cx, cy, dpf(13f), hubPaint)
                canvas.restore()
            }
        }.apply {
            layoutParams = FrameLayout.LayoutParams(dp(168), dp(168), Gravity.CENTER)
            cameraDistance = 5200f * dm.density
        }
        vaultFrame.addView(doorView)
        root.addView(vaultFrame)

        // Status feedback label
        val statusTv = TextView(context).apply {
            text = if (ar) "🔒 الخزنة مقفولة" else "🔒 Vault Locked"
            textSize = 12.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#F59E0B"))
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(statusTv)

        // PIN Input field
        val pinInput = EditText(context).apply {
            hint = if (ar) "••••  الرقم السري للأبوة" else "••••  Parental PIN"
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 18f
            setTypeface(null, Typeface.BOLD)
            gravity = Gravity.CENTER
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#0B1120"))
                cornerRadius = dpf(14f)
                setStroke(dp(1), Color.parseColor("#38BDF8"))
            }
            setPadding(dp(16), dp(12), dp(16), dp(12))
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        root.addView(pinInput)

        // Action Buttons Row
        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val cancelBtn = TextView(context).apply {
            text = if (ar) "إلغاء" else "Cancel"
            textSize = 13.5f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#CBD5E1"))
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#334155"))
                cornerRadius = dpf(12f)
            }
            setPadding(dp(12), dp(11), dp(12), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.9f).apply {
                marginEnd = dp(8)
            }
            setOnClickListener {
                if (isUnlocking) return@setOnClickListener
                handled = true
                dlg.dismiss()
                onCancel?.invoke()
            }
        }

        val unlockBtn = TextView(context).apply {
            text = if (ar) "🔓 فتح الخزنة" else "🔓 Unlock Vault"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.parseColor("#059669"), Color.parseColor("#10B981"))
            ).apply { cornerRadius = dpf(12f) }
            setPadding(dp(14), dp(11), dp(14), dp(11))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.4f)
        }

        fun playUnlockAnimationAndFinish() {
            isUnlocking = true
            handled = true
            pinInput.isEnabled = false
            unlockBtn.isEnabled = false
            cancelBtn.isEnabled = false
            ledColor = Color.parseColor("#10B981")
            statusTv.text = if (ar) "✅ تم التحقق — جاري فتح الخزنة..." else "✅ Verified — Opening Vault..."
            statusTv.setTextColor(Color.parseColor("#34D399"))
            doorView.invalidate()

            // Phase 1: Spin wheel 360° & retract 4 steel bolts
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 440L
                interpolator = AccelerateDecelerateInterpolator()
                addUpdateListener { anim ->
                    val t = anim.animatedValue as Float
                    wheelAngleDeg = t * 360f
                    boltRetract = t
                    doorView.invalidate()
                }
                addListener(object : AnimatorListenerAdapter() {
                    override fun onAnimationEnd(animation: Animator) {
                        // Phase 2: Swing steel door open in 3D perspective & reveal glowing emerald interior
                        interiorView.animate().alpha(1f).setDuration(260L).start()
                        doorView.pivotX = dpf(12f)
                        doorView.pivotY = doorView.height / 2f
                        doorView.animate()
                            .rotationY(-82f)
                            .alpha(0.25f)
                            .setDuration(380L)
                            .setInterpolator(OvershootInterpolator(0.7f))
                            .withEndAction {
                                if (dlg.isShowing) dlg.dismiss()
                                onUnlocked()
                            }
                            .start()
                    }
                })
                start()
            }
        }

        fun playWrongPinShake() {
            ledColor = Color.parseColor("#EF4444")
            statusTv.text = if (ar) "❌ الرقم السري غير صحيح!" else "❌ Wrong PIN!"
            statusTv.setTextColor(Color.parseColor("#F87171"))
            doorView.invalidate()
            pinInput.text.clear()
            ObjectAnimator.ofFloat(vaultFrame, "translationX", 0f, -dpf(14f), dpf(14f), -dpf(10f), dpf(10f), -dpf(5f), 0f).apply {
                duration = 380L
                start()
            }
            vaultFrame.postDelayed({
                if (!isUnlocking) {
                    ledColor = Color.parseColor("#F59E0B")
                    doorView.invalidate()
                }
            }, 900L)
        }

        unlockBtn.setOnClickListener {
            if (isUnlocking) return@setOnClickListener
            val entered = pinInput.text.toString().trim()
            if (store.verifyPin(entered)) {
                playUnlockAnimationAndFinish()
            } else {
                playWrongPinShake()
            }
        }

        btnRow.addView(cancelBtn)
        btnRow.addView(unlockBtn)
        root.addView(btnRow)

        dlg.setContentView(root)
        dlg.window?.setLayout((dm.widthPixels * 0.90).toInt(), WindowManager.LayoutParams.WRAP_CONTENT)
        dlg.setOnDismissListener {
            if (!handled) onCancel?.invoke()
        }
        dlg.show()
    }
}
