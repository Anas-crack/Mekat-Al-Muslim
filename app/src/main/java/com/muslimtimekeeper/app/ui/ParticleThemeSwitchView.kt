package com.muslimtimekeeper.app.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Context
import android.graphics.*
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.View
import android.view.Window
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Particle Morphing Day/Night Switch (Calm Eye-Friendly Palette + Right-Facing Crescent + 2 Stars):
 * - progress = 0f -> Dark Night (glowing indigo rounded-square thumb on LEFT with C-shaped Crescent Moon + 2 little stars)
 * - progress = 0.5f -> Mid-flight particle burst swirling into stars
 * - progress = 1f -> Calm Warm Daylight (soft warm sandstone/cream — zero harsh white glare — with radiating particle Sun)
 */
class ParticleThemeSwitchView(
    context: Context,
    initialIsLight: Boolean = false
) : View(context) {

    var progress: Float = if (initialIsLight) 1f else 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    private data class Dot(
        val moonX: Float, val moonY: Float,
        val sunX: Float, val sunY: Float,
        val burstAngle: Float, val burstDist: Float,
        val sizeScale: Float,
        val isStar: Boolean = false
    )

    private val dots: List<Dot>
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val trackBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val thumbBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rectF = RectF()
    private val thumbRect = RectF()

    init {
        val rng = Random(2026)
        val list = mutableListOf<Dot>()

        // 34 crescent particles: curved back on the LEFT (angles 55°..305°), open bite facing RIGHT (proper C-crescent!)
        val moonPts = mutableListOf<Pair<Float, Float>>()
        for (i in 0 until 18) {
            // Outer left arc (from bottom-right 52° around left 180° to top-right 308°)
            val a = Math.toRadians(52.0 + (i / 17.0) * 256.0)
            moonPts.add((cos(a).toFloat() * 0.31f - 0.02f) to (sin(a).toFloat() * 0.31f))
        }
        for (i in 0 until 16) {
            // Inner bite arc shifted right so the crescent is plump on the left and opens cleanly to the right
            val a = Math.toRadians(68.0 + (i / 15.0) * 224.0)
            moonPts.add((cos(a).toFloat() * 0.23f + 0.08f) to (sin(a).toFloat() * 0.25f))
        }
        // 2 crisp little stars positioned neatly at the upper-right of the crescent!
        moonPts.add(0.16f to -0.18f)
        moonPts.add(0.27f to -0.05f)

        val sunPts = mutableListOf<Pair<Float, Float>>()
        for (i in 0 until 16) {
            val a = (i / 16.0) * 2.0 * PI
            val r = if (i % 2 == 0) 0.17f else 0.09f
            sunPts.add((cos(a).toFloat() * r) to (sin(a).toFloat() * r))
        }
        for (i in 0 until 20) {
            val rayIdx = i % 10
            val ring = if (i < 10) 0.28f else 0.36f
            val a = (rayIdx / 10.0) * 2.0 * PI
            sunPts.add((cos(a).toFloat() * ring) to (sin(a).toFloat() * ring))
        }

        for (i in 0 until 36) {
            val mp = moonPts[i]
            val sp = sunPts[i]
            val star = (i >= 34)
            list.add(
                Dot(
                    moonX = mp.first,
                    moonY = mp.second,
                    sunX = sp.first,
                    sunY = sp.second,
                    burstAngle = rng.nextFloat() * (2f * PI.toFloat()),
                    burstDist = 0.22f + rng.nextFloat() * 0.34f,
                    sizeScale = if (star) 1.35f else (0.78f + rng.nextFloat() * 0.55f),
                    isStar = star
                )
            )
        }
        dots = list
    }

    fun animateTo(targetLight: Boolean, durationMs: Long = 720L, onEnd: (() -> Unit)? = null) {
        val target = if (targetLight) 1f else 0f
        ValueAnimator.ofFloat(progress, target).apply {
            duration = durationMs
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener { progress = it.animatedValue as Float }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    onEnd?.invoke()
                }
            })
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val p = progress
        val pad = h * 0.08f
        val trackR = h * 0.34f

        // 1. Pill Track Background (Dark Obsidian -> Calm Warm Sandstone, zero harsh glare)
        rectF.set(pad, pad, w - pad, h - pad)
        val trackCol = lerpColor(Color.parseColor("#0D1018"), Color.parseColor("#CFC8B8"), p)
        trackPaint.color = trackCol
        canvas.drawRoundRect(rectF, trackR, trackR, trackPaint)

        trackBorderPaint.strokeWidth = (h * 0.025f).coerceAtLeast(1f)
        trackBorderPaint.color = lerpColor(Color.parseColor("#2A334A"), Color.parseColor("#A89E8B"), p)
        canvas.drawRoundRect(rectF, trackR, trackR, trackBorderPaint)

        // 2. Sliding Rounded-Square Thumb
        val thumbSize = h - pad * 2.4f
        val leftX = pad * 1.2f
        val rightX = w - pad * 1.2f - thumbSize
        val thumbX = leftX + (rightX - leftX) * p
        val thumbY = (h - thumbSize) / 2f
        val thumbCx = thumbX + thumbSize / 2f
        val thumbCy = thumbY + thumbSize / 2f
        val thumbCorner = thumbSize * 0.28f

        // Soft Ambient Glow (Indigo in Night -> Calm Warm Amber in Day)
        val glowR = thumbSize * 0.85f
        val glowCol = lerpColor(Color.parseColor("#6366F1"), Color.parseColor("#D97706"), p)
        glowPaint.shader = RadialGradient(
            thumbCx, thumbCy, glowR,
            intArrayOf(
                Color.argb(125, Color.red(glowCol), Color.green(glowCol), Color.blue(glowCol)),
                Color.argb(36, Color.red(glowCol), Color.green(glowCol), Color.blue(glowCol)),
                Color.TRANSPARENT
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(thumbCx, thumbCy, glowR, glowPaint)

        // Thumb Glass Fill (Calm matte warm ivory in Daylight, never blinding white)
        thumbRect.set(thumbX, thumbY, thumbX + thumbSize, thumbY + thumbSize)
        val tTop = lerpColor(Color.parseColor("#1E2438"), Color.parseColor("#E5DEC9"), p)
        val tBot = lerpColor(Color.parseColor("#111624"), Color.parseColor("#CBBFA5"), p)
        thumbPaint.shader = LinearGradient(thumbX, thumbY, thumbX, thumbY + thumbSize, tTop, tBot, Shader.TileMode.CLAMP)
        canvas.drawRoundRect(thumbRect, thumbCorner, thumbCorner, thumbPaint)

        thumbBorderPaint.strokeWidth = (h * 0.03f).coerceAtLeast(1.2f)
        thumbBorderPaint.color = lerpColor(Color.parseColor("#818CF8"), Color.parseColor("#B45309"), p)
        canvas.drawRoundRect(thumbRect, thumbCorner, thumbCorner, thumbBorderPaint)

        // 3. Morphing Star/Dust Particles (Right-Facing Crescent + 2 Stars <-> Swirl <-> Sun)
        val burst = sin(p * PI).toFloat()
        val dotBaseR = (thumbSize * 0.032f).coerceAtLeast(1.2f)
        val dotColor = lerpColor(Color.parseColor("#F1F5F9"), Color.parseColor("#78350F"), p)

        for (dot in dots) {
            val baseX = dot.moonX + (dot.sunX - dot.moonX) * p
            val baseY = dot.moonY + (dot.sunY - dot.moonY) * p
            val swirlX = cos(dot.burstAngle + p * 2.4f) * dot.burstDist * burst
            val swirlY = sin(dot.burstAngle + p * 2.4f) * dot.burstDist * burst

            val px = thumbCx + (baseX + swirlX) * thumbSize
            val py = thumbCy + (baseY + swirlY) * thumbSize
            dotPaint.color = if (dot.isStar && p < 0.35f) Color.parseColor("#FDE68A") else dotColor
            dotPaint.alpha = (255 - (burst * 55f)).toInt().coerceIn(140, 255)
            val r = dotBaseR * dot.sizeScale * (1f + burst * 0.22f)
            if (dot.isStar && p < 0.25f) {
                // Draw a tiny 4-point star sparkle for the 2 stars!
                val sLen = r * 1.9f
                dotPaint.strokeWidth = (r * 0.85f).coerceAtLeast(1f)
                canvas.drawLine(px - sLen, py, px + sLen, py, dotPaint)
                canvas.drawLine(px, py - sLen, px, py + sLen, dotPaint)
                canvas.drawCircle(px, py, r * 0.65f, dotPaint)
            } else {
                canvas.drawCircle(px, py, r, dotPaint)
            }
        }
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

/**
 * Center-screen magnified showcase animation when switching between Day and Night mode.
 */
object ParticleThemeShowcaseDialog {
    fun playTransition(context: Context, switchingToLight: Boolean, onApplyTheme: () -> Unit) {
        val dlg = Dialog(context, android.R.style.Theme_Translucent_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dlg.setCancelable(false)

        val d = context.resources.displayMetrics.density
        fun dp(v: Int): Int = (v * d).toInt()

        // Calm dim backdrop (no harsh white flash!)
        val root = FrameLayout(context).apply {
            setBackgroundColor(Color.parseColor(if (switchingToLight) "#88141A26" else "#880B111E"))
            alpha = 0f
        }

        val bigSwitch = ParticleThemeSwitchView(context, initialIsLight = !switchingToLight).apply {
            scaleX = 0.55f
            scaleY = 0.55f
            alpha = 0f
        }
        root.addView(bigSwitch, FrameLayout.LayoutParams(dp(230), dp(112), Gravity.CENTER))
        dlg.setContentView(root)
        dlg.show()

        root.animate().alpha(1f).setDuration(180L).start()
        bigSwitch.animate()
            .scaleX(1f).scaleY(1f).alpha(1f)
            .setDuration(240L)
            .setInterpolator(OvershootInterpolator(1.25f))
            .withEndAction {
                bigSwitch.animateTo(switchingToLight, durationMs = 760L) {
                    onApplyTheme()
                    bigSwitch.postDelayed({
                        root.animate().alpha(0f).setDuration(220L).withEndAction {
                            try { if (dlg.isShowing) dlg.dismiss() } catch (_: Exception) { }
                        }.start()
                    }, 220L)
                }
            }
            .start()
    }
}
