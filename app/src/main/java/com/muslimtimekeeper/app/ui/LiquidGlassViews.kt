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
import kotlin.math.abs

class WaterRippleOverlay(context: Context) : View(context) {
    fun triggerRipple(x: Float, y: Float, isDark: Boolean = true) { /* lightweight no-op */ }
}

/**
 * True iOS-26 Liquid Glass Floating Pill Bottom Navigation Bar (Pure Native Canvas, 60fps):
 * - Crystal-clear translucent floating glass dock
 * - Organic stretching & springing specular water-droplet indicator
 * - Drag/scrub finger across tabs with live droplet tracking
 * - Always Left-to-Right tab ordering (Home -> Quran -> Adhkar -> Schedule -> Prayer -> Manage -> AI)
 * - Seasonal Ramadan (Royal Purple & Gold) & Eid (Emerald & Gold) glass tinting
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
    private var leadX = 0f
    private var trailX = 0f
    private var isDragging = false
    private var magnify = 0f

    private var leadAnim: ValueAnimator? = null
    private var trailAnim: ValueAnimator? = null
    private var magAnim: ValueAnimator? = null

    private val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shellBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dropFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dropRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dropSpecPaint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val shellRect = RectF()
    private val dropRect = RectF()
    private val specRect = RectF()

    private val accentColor: Int = when (seasonTheme) {
        "RAMADAN" -> Color.parseColor("#F5D061")
        "EID" -> Color.parseColor("#34D399")
        else -> Color.parseColor(if (isDarkMode) "#38BDF8" else "#0284C7")
    }

    init {
        setWillNotDraw(false)
        clipChildren = false
        clipToPadding = false
        layoutDirection = View.LAYOUT_DIRECTION_LTR

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        }

        val icons = listOf("🏠", "📖", "📿", "📅", "🕌", "⚙️", "🤖")
        val created = mutableListOf<TextView>()

        // Strict Left-to-Right order (0 -> 1 -> 2 -> 3 -> 4 -> 5 -> 6)
        for (idx in labels.indices) {
            val rawLabel = labels[idx]
            val cleanTitle = rawLabel.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim().ifEmpty { rawLabel }
            val icon = icons.getOrElse(idx) { "•" }

            val tv = TextView(context).apply {
                text = "$icon\n$cleanTitle"
                gravity = Gravity.CENTER
                textSize = 9.5f
                maxLines = 2
                setLineSpacing(0f, 0.95f)
                setPadding(dpi(2), dpi(4), dpi(2), dpi(4))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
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
            val cx = slotCenterX(selectedIndex)
            leadX = cx
            trailX = cx
            shellRect.set(dp(1f), dp(1f), w - dp(1f), h - dp(1f))
            shellPaint.shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                when (seasonTheme) {
                    "RAMADAN" -> Color.parseColor("#D90A1628")
                    "EID" -> Color.parseColor("#CC0A3227")
                    else -> Color.parseColor(if (isDarkMode) "#BF0D1E36" else "#DCFFFFFF")
                },
                when (seasonTheme) {
                    "RAMADAN" -> Color.parseColor("#E6050D1A")
                    "EID" -> Color.parseColor("#DD051E17")
                    else -> Color.parseColor(if (isDarkMode) "#CC071222" else "#CCF0F9FF")
                },
                Shader.TileMode.CLAMP
            )
            shellBorderPaint.strokeWidth = dp(1.2f)
            shellBorderPaint.color = when (seasonTheme) {
                "RAMADAN" -> Color.parseColor("#AAD4AF37")
                "EID" -> Color.parseColor("#9934D399")
                else -> Color.parseColor(if (isDarkMode) "#557DD3FC" else "#6694A3B8")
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
        leadAnim?.cancel()
        trailAnim?.cancel()
        if (!animate) {
            leadX = targetX
            trailX = targetX
            invalidate()
            return
        }
        // Organic Liquid Glass gooey stretch: lead edge arrives faster, trailing edge follows smoothly
        leadAnim = ValueAnimator.ofFloat(leadX, targetX).apply {
            duration = 210L
            interpolator = DecelerateInterpolator(1.7f)
            addUpdateListener { leadX = it.animatedValue as Float; invalidate() }
            start()
        }
        trailAnim = ValueAnimator.ofFloat(trailX, targetX).apply {
            duration = 320L
            interpolator = OvershootInterpolator(1.1f)
            addUpdateListener { trailX = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun animateMagnify(target: Float) {
        magAnim?.cancel()
        magAnim = ValueAnimator.ofFloat(magnify, target).apply {
            duration = 150L
            addUpdateListener { magnify = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun updateTabColors(animate: Boolean) {
        val idleColor = if (isDarkMode) Color.parseColor("#CBD5E1") else Color.parseColor("#475569")
        tabViews.forEachIndexed { idx, tv ->
            val isSel = (idx == selectedIndex)
            tv.setTextColor(if (isSel) accentColor else idleColor)
            tv.setTypeface(null, if (isSel) Typeface.BOLD else Typeface.NORMAL)
            val s = if (isSel) 1.09f else 0.96f
            if (animate) {
                tv.animate().cancel()
                tv.animate().scaleX(s).scaleY(s).setDuration(170L).setInterpolator(OvershootInterpolator(1.4f)).start()
            } else {
                tv.scaleX = s; tv.scaleY = s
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
                animateMagnify(1f)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val clampedX = event.x.coerceIn(slotW / 2f, width - slotW / 2f)
                leadX = clampedX
                trailX = trailX + (clampedX - trailX) * 0.35f
                if (touchedIdx != selectedIndex) {
                    selectedIndex = touchedIdx
                    updateTabColors(animate = true)
                }
                invalidate()
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
                animateMagnify(0f)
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

        val corner = h / 2f
        // 1. Frosted Liquid Glass Pill Shell
        canvas.drawRoundRect(shellRect, corner, corner, shellPaint)
        canvas.drawRoundRect(shellRect, corner, corner, shellBorderPaint)

        // 2. Crystal Water-Droplet Specular Indicator (stretches organically between trailX & leadX)
        val count = labels.size.coerceAtLeast(1)
        val slotW = w / count.toFloat()
        val baseHalfW = (slotW * 0.44f) * (1f + 0.08f * magnify)
        val leftC = minOf(leadX, trailX)
        val rightC = maxOf(leadX, trailX)
        val stretch = abs(leadX - trailX)
        val dropH = (h - dp(10f)) * (1f + 0.06f * magnify) - (stretch * 0.04f).coerceAtMost(dp(4f))
        val cy = h / 2f

        dropRect.set(
            (leftC - baseHalfW).coerceAtLeast(dp(5f)),
            cy - dropH / 2f,
            (rightC + baseHalfW).coerceAtMost(w - dp(5f)),
            cy + dropH / 2f
        )
        val dropCorner = dropRect.height() / 2f

        // Crystal-clear translucent fill with subtle seasonal/glass tint
        dropFillPaint.color = when (seasonTheme) {
            "RAMADAN" -> Color.parseColor("#44F59E0B")
            "EID" -> Color.parseColor("#4410B981")
            else -> Color.parseColor(if (isDarkMode) "#3338BDF8" else "#280284C7")
        }
        canvas.drawRoundRect(dropRect, dropCorner, dropCorner, dropFillPaint)

        // Crisp refractive liquid-glass rim
        dropRimPaint.strokeWidth = dp(1.3f)
        dropRimPaint.color = when (seasonTheme) {
            "RAMADAN" -> Color.parseColor("#CCFDE68A")
            "EID" -> Color.parseColor("#CCA7F3D0")
            else -> Color.parseColor(if (isDarkMode) "#BBBAE6FD" else "#9938BDF8")
        }
        canvas.drawRoundRect(dropRect, dropCorner, dropCorner, dropRimPaint)

        // Top glossy water-droplet specular highlight
        specRect.set(
            dropRect.left + dp(10f),
            dropRect.top + dp(3f),
            dropRect.right - dp(10f),
            dropRect.top + dp(8f)
        )
        dropSpecPaint.color = Color.argb(if (isDarkMode) 95 else 140, 255, 255, 255)
        canvas.drawRoundRect(specRect, dp(4f), dp(4f), dropSpecPaint)
    }

    override fun onDetachedFromWindow() {
        leadAnim?.cancel()
        trailAnim?.cancel()
        magAnim?.cancel()
        super.onDetachedFromWindow()
    }
}

/**
 * Shared Neon-Glass styling helpers used across MainActivity dialogs, cards, and user avatars.
 */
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
