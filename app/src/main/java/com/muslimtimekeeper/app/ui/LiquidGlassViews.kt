package com.muslimtimekeeper.app.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class WaterRippleOverlay(context: Context) : View(context) {
    fun triggerRipple(x: Float, y: Float, isDark: Boolean = true) { /* lightweight no-op */ }
}

/**
 * Curved-Notch Floating Bubble Glass Bottom Navigation Bar (Matching Reference V10 Bottom Bar):
 * - Frosted glass pill dock with a live sliding cubic-bezier concave U-notch
 * - Glowing elevated circular bubble popping up out of the curved dip for the active tab
 * - Crisp bottom accent indicator line & strict Left-to-Right tab ordering
 */
class LiquidGlassNavBar(
    context: Context,
    private val isDarkMode: Boolean,
    private val isRtl: Boolean,
    private val labels: List<String>,
    private val seasonTheme: String = "NORMAL",
    private val onTabSelected: (Int) -> Unit
) : FrameLayout(context) {

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun dpi(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    val tabViews: List<TextView>
    private var selectedIndex = 0
    private var bubbleX = 0f
    private var isDragging = false

    private var slideAnim: ValueAnimator? = null

    private val barPath = Path()
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bubbleGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bottomLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    private val bubblePrimary: Int = when (seasonTheme) {
        "RAMADAN" -> Color.parseColor("#E8C068")
        "EID" -> Color.parseColor("#10B981")
        else -> Color.parseColor("#3D9B7E") // Rich frosted emerald-sage matching reference photo
    }
    private val bubbleDark: Int = when (seasonTheme) {
        "RAMADAN" -> Color.parseColor("#B87E25")
        "EID" -> Color.parseColor("#047857")
        else -> Color.parseColor("#1E6B58")
    }

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false
        layoutDirection = View.LAYOUT_DIRECTION_LTR

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            clipChildren = false
            clipToPadding = false
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        val icons = listOf("🏠", "📖", "📿", "📅", "🕌", "⚙️", "🤖")
        val created = mutableListOf<TextView>()

        for (idx in labels.indices) {
            val rawLabel = labels[idx]
            val cleanTitle = rawLabel.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim().ifEmpty { rawLabel }
            val icon = icons.getOrElse(idx) { "•" }

            val tv = TextView(context).apply {
                text = "$icon\n$cleanTitle"
                gravity = Gravity.CENTER
                textSize = 9.5f
                maxLines = 2
                setLineSpacing(0f, 1.0f)
                setPadding(dpi(1), dpi(2), dpi(1), dpi(8))
                layoutParams = LinearLayout.LayoutParams(0, dpi(56), 1f)
            }
            created.add(tv)
            row.addView(tv)
        }
        tabViews = created
        addView(row)
        updateTabColors(animate = false)
    }

    private fun slotCenterX(idx: Int): Float {
        val count = labels.size.coerceAtLeast(1)
        val slotW = width.toFloat() / count.toFloat()
        return idx * slotW + slotW / 2f
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0) {
            bubbleX = slotCenterX(selectedIndex)
            val barTop = dp(18f)
            barPaint.shader = LinearGradient(
                0f, barTop, 0f, h.toFloat(),
                when (seasonTheme) {
                    "RAMADAN" -> Color.parseColor("#E60F1C33")
                    "EID" -> Color.parseColor("#DD0B3529")
                    else -> Color.parseColor(if (isDarkMode) "#D9152236" else "#ECEDF2F7")
                },
                when (seasonTheme) {
                    "RAMADAN" -> Color.parseColor("#F0081020")
                    "EID" -> Color.parseColor("#E6061F17")
                    else -> Color.parseColor(if (isDarkMode) "#E80C1524" else "#F2DCE4EE")
                },
                Shader.TileMode.CLAMP
            )
            barBorderPaint.strokeWidth = dp(1.3f)
            barBorderPaint.color = when (seasonTheme) {
                "RAMADAN" -> Color.parseColor("#AAD4AF37")
                "EID" -> Color.parseColor("#9934D399")
                else -> Color.parseColor(if (isDarkMode) "#6694A3B8" else "#AA94A3B8")
            }
            invalidate()
        }
    }

    fun selectTab(index: Int, animate: Boolean = true) {
        val clamped = index.coerceIn(0, (labels.size - 1).coerceAtLeast(0))
        selectedIndex = clamped
        updateTabColors(animate)
        if (width <= 0) return

        val targetX = slotCenterX(clamped)
        slideAnim?.cancel()
        if (!animate) {
            bubbleX = targetX
            invalidate()
            return
        }
        slideAnim = ValueAnimator.ofFloat(bubbleX, targetX).apply {
            duration = 280L
            interpolator = OvershootInterpolator(0.9f)
            addUpdateListener { bubbleX = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun updateTabColors(animate: Boolean) {
        val idleColor = if (isDarkMode || seasonTheme == "RAMADAN") Color.parseColor("#CBD5E1") else Color.parseColor("#334155")
        val selColor = if (seasonTheme == "RAMADAN") Color.parseColor("#0A1124") else Color.WHITE
        tabViews.forEachIndexed { idx, tv ->
            val isSel = (idx == selectedIndex)
            tv.setTextColor(if (isSel) selColor else idleColor)
            tv.setTypeface(null, if (isSel) Typeface.BOLD else Typeface.NORMAL)
            val targetTy = if (isSel) -dp(13f) else 0f
            val targetScale = if (isSel) 1.06f else 0.94f
            if (animate) {
                tv.animate().cancel()
                tv.animate().translationY(targetTy).scaleX(targetScale).scaleY(targetScale)
                    .setDuration(220L).setInterpolator(OvershootInterpolator(1.2f)).start()
            } else {
                tv.translationY = targetTy
                tv.scaleX = targetScale
                tv.scaleY = targetScale
            }
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val count = labels.size.coerceAtLeast(1)
        val slotW = (width.toFloat() / count.toFloat()).coerceAtLeast(1f)
        val touchedIdx = (event.x / slotW).toInt().coerceIn(0, count - 1)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                isDragging = true
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                bubbleX = event.x.coerceIn(slotW / 2f, width - slotW / 2f)
                if (touchedIdx != selectedIndex) {
                    selectedIndex = touchedIdx
                    updateTabColors(animate = true)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                selectTab(touchedIdx, animate = true)
                onTabSelected(touchedIdx)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val padX = dp(2f)
        val barTop = dp(18f)
        val barBot = h - dp(2f)
        val barH = barBot - barTop
        val r = barH / 2f

        val cx = bubbleX.coerceIn(padX + r + dp(6f), w - padX - r - dp(6f))
        val notchHalf = dp(29f)
        val notchDepth = dp(21f)

        // 1. Build Frosted Glass Pill Path with Smooth Cubic-Bezier Concave Notch at cx
        barPath.reset()
        barPath.moveTo(padX + r, barTop)

        val leftNotch = (cx - notchHalf).coerceAtLeast(padX + r)
        val rightNotch = (cx + notchHalf).coerceAtMost(w - padX - r)

        barPath.lineTo(leftNotch, barTop)
        barPath.cubicTo(
            leftNotch + notchHalf * 0.45f, barTop,
            cx - notchHalf * 0.55f, barTop + notchDepth,
            cx, barTop + notchDepth
        )
        barPath.cubicTo(
            cx + notchHalf * 0.55f, barTop + notchDepth,
            rightNotch - notchHalf * 0.45f, barTop,
            rightNotch, barTop
        )

        barPath.lineTo(w - padX - r, barTop)
        // Right rounded pill end
        barPath.arcTo(RectF(w - padX - 2 * r, barTop, w - padX, barBot), -90f, 180f, false)
        barPath.lineTo(padX + r, barBot)
        // Left rounded pill end
        barPath.arcTo(RectF(padX, barTop, padX + 2 * r, barBot), 90f, 180f, false)
        barPath.close()

        canvas.drawPath(barPath, barPaint)
        canvas.drawPath(barPath, barBorderPaint)

        // 2. Subtle bottom center gesture bar line (matching reference V10 bar)
        bottomLinePaint.strokeWidth = dp(2.4f)
        bottomLinePaint.color = Color.argb(if (isDarkMode) 110 else 130, 255, 255, 255)
        canvas.drawLine(w * 0.38f, barBot - dp(5f), w * 0.62f, barBot - dp(5f), bottomLinePaint)

        // 3. Elevated Glowing Floating Circle Bubble centered in the concave notch
        val bubR = dp(19.5f)
        val bubCy = barTop + dp(3f)

        bubbleGlowPaint.shader = RadialGradient(
            cx, bubCy, bubR * 1.65f,
            intArrayOf(
                Color.argb(120, Color.red(bubblePrimary), Color.green(bubblePrimary), Color.blue(bubblePrimary)),
                Color.TRANSPARENT
            ),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, bubCy, bubR * 1.65f, bubbleGlowPaint)

        bubbleFillPaint.shader = LinearGradient(
            cx, bubCy - bubR, cx, bubCy + bubR,
            bubblePrimary, bubbleDark, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, bubCy, bubR, bubbleFillPaint)

        bubbleRimPaint.strokeWidth = dp(1.6f)
        bubbleRimPaint.color = Color.argb(200, 255, 255, 255)
        canvas.drawCircle(cx, bubCy, bubR, bubbleRimPaint)
    }

    override fun onDetachedFromWindow() {
        slideAnim?.cancel()
        super.onDetachedFromWindow()
    }
}

object NeonGlassStyle {
    fun curvedNeonCard(
        context: Context,
        isDark: Boolean,
        neonHex: String = "#38BDF8",
        cornerDp: Int = 22
    ): GradientDrawable {
        val d = context.resources.displayMetrics.density
        val c1 = Color.parseColor(if (isDark) "#B80F1E33" else "#E6FFFFFF")
        val c2 = Color.parseColor(if (isDark) "#B8091424" else "#E6F1F5F9")
        val strokeCol = try { Color.parseColor(neonHex) } catch (_: Exception) { Color.parseColor("#38BDF8") }
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply {
            cornerRadius = cornerDp * d
            setStroke((1.5f * d).toInt().coerceAtLeast(1), strokeCol)
        }
    }

    fun makeCircularBitmap(src: Bitmap): Bitmap {
        val size = minOf(src.width, src.height).coerceAtLeast(1)
        val xOff = (src.width - size) / 2
        val yOff = (src.height - size) / 2
        val squared = Bitmap.createBitmap(src, xOff, yOff, size, size)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, size, size)
        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(squared, rect, rect, paint)
        return out
    }
}


/**
 * Radial golden-cyan aura & subtle stars behind the Hero Shield (matching Showcase UI).
 */
class ShieldAuraBackdrop(context: Context) : View(context) {
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CCFDE047")
        style = Paint.Style.FILL
    }
    var isGoldTheme: Boolean = true

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            val cx = w / 2f
            val cy = h / 2f
            val r = (minOf(w, h) / 2f).coerceAtLeast(20f)
            glowPaint.shader = RadialGradient(
                cx, cy, r,
                intArrayOf(
                    Color.parseColor("#6638BDF8"),
                    Color.parseColor("#44F5D061"),
                    Color.parseColor("#0007101E")
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = minOf(width, height) / 2f
        if (r <= 10f) return
        canvas.drawCircle(cx, cy, r, glowPaint)
        // Subtle 4-point sparkles
        val pts = listOf(
            cx - r * 0.62f to cy - r * 0.45f,
            cx + r * 0.66f to cy - r * 0.35f,
            cx - r * 0.55f to cy + r * 0.48f,
            cx + r * 0.58f to cy + r * 0.42f
        )
        for ((sx, sy) in pts) {
            canvas.drawCircle(sx, sy, 3.2f, starPaint)
        }
    }
}

/**
 * Brushed Champagne-Gold Circular Progress Ring (e.g. "75% تقدمك اليومي").
 */
class GoldenRingProgressView(context: Context) : View(context) {
    var progressPct: Int = 0
        set(value) {
            field = value.coerceIn(0, 100)
            invalidate()
        }
    var labelText: String = "تقدمك اليومي"
        set(value) {
            field = value
            invalidate()
        }
    var isDarkMode: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            arcPaint.shader = SweepGradient(
                w / 2f, h / 2f,
                intArrayOf(
                    Color.parseColor("#B47B19"),
                    Color.parseColor("#F5D061"),
                    Color.parseColor("#FEF08A"),
                    Color.parseColor("#D4AF37")
                ),
                null
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val rad = (minOf(width, height) / 2f) - 14f
        if (rad <= 18f) return
        val sw = (rad * 0.17f).coerceIn(10f, 18f)
        trackPaint.strokeWidth = sw
        arcPaint.strokeWidth = sw
        trackPaint.color = if (isDarkMode) Color.parseColor("#2A3B54") else Color.parseColor("#CBD5E1")
        innerPaint.color = if (isDarkMode) Color.parseColor("#AA0B1728") else Color.parseColor("#CCFFFFFF")
        pctPaint.color = if (isDarkMode) Color.parseColor("#F8FAFC") else Color.parseColor("#0F172A")
        subPaint.color = if (isDarkMode) Color.parseColor("#F5D061") else Color.parseColor("#B45309")

        canvas.drawCircle(cx, cy, rad - sw * 0.6f, innerPaint)
        rect.set(cx - rad, cy - rad, cx + rad, cy + rad)
        canvas.drawArc(rect, -90f, 360f, false, trackPaint)
        val sweep = (progressPct / 100f) * 360f
        if (sweep > 0f) {
            canvas.drawArc(rect, -90f, sweep, false, arcPaint)
        }
        pctPaint.textSize = (rad * 0.46f).coerceIn(18f, 36f)
        subPaint.textSize = (rad * 0.18f).coerceIn(10f, 14f)
        canvas.drawText("$progressPct%", cx, cy + pctPaint.textSize * 0.16f, pctPaint)
        canvas.drawText(labelText, cx, cy + pctPaint.textSize * 0.16f + subPaint.textSize * 1.45f, subPaint)
    }
}
