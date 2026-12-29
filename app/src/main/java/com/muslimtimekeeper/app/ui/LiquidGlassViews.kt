package com.muslimtimekeeper.app.ui

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.TextView

class WaterRippleOverlay(context: Context) : View(context) {
    fun triggerRipple(x: Float, y: Float, isDark: Boolean = true) { /* lightweight no-op */ }
}

/**
 * 3D Curved-Notch Floating Sphere Glass Bottom Navigation Bar:
 * - Frosted 3D glass pill dock with subtle top sheen, bottom thickness bevel, and sliding U-notch
 * - 3D glossy floating sphere bubble with cast shadow & specular dome highlight
 * - Separate Icon + Label views so ONLY the icon floats into the 3D sphere while the label sits cleanly underneath!
 */
class LiquidGlassNavBar(
    context: Context,
    private val isDarkMode: Boolean,
    private val isRtl: Boolean,
    private val labels: List<String>,
    private val seasonTheme: String = "NORMAL",
    private val customTabIcons: Map<Int, Int> = emptyMap(),
    private val onTabSelected: (Int) -> Unit
) : FrameLayout(context) {

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun dpi(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    val tabViews: List<TextView>
    private val iconViews: List<android.view.View>
    private val labelViews: List<TextView>

    private var selectedIndex = 0
    private var bubbleX = 0f
    private var isDragging = false
    private var slideAnim: ValueAnimator? = null

    private val barPath = Path()
    private val barShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val barBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val barBevelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bubbleShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleFillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleGlossPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bubbleRimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val bottomLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }

    private val bubbleLight: Int = when (seasonTheme) {
        "RAMADAN" -> Color.parseColor("#FDE68A")
        "EID" -> Color.parseColor("#6ED4C6")
        else -> Color.parseColor("#4EC59B")
    }
    private val bubbleMid: Int = when (seasonTheme) {
        "RAMADAN" -> Color.parseColor("#D4A136")
        "EID" -> Color.parseColor("#2A9D8F")
        else -> Color.parseColor("#2A8A6E")
    }
    private val bubbleDeep: Int = when (seasonTheme) {
        "RAMADAN" -> Color.parseColor("#784C0C")
        "EID" -> Color.parseColor("#1A6E64")
        else -> Color.parseColor("#134E42")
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
        val icList = mutableListOf<android.view.View>()
        val lbList = mutableListOf<TextView>()

        for (idx in labels.indices) {
            val rawLabel = labels[idx]
            val cleanTitle = rawLabel.replace(Regex("^[^\\p{L}\\p{N}]+"), "").trim().ifEmpty { rawLabel }
            val icon = icons.getOrElse(idx) { "•" }

            val slot = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                clipChildren = false
                clipToPadding = false
                setPadding(dpi(1), 0, dpi(1), dpi(9))
                layoutParams = LinearLayout.LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            }

            val customRes = customTabIcons[idx]
            val icTv: android.view.View = if (customRes != null) {
                ImageView(context).apply {
                    setImageResource(customRes)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    layoutParams = LinearLayout.LayoutParams(dpi(23), dpi(23))
                }
            } else {
                TextView(context).apply {
                    text = icon
                    gravity = Gravity.CENTER
                    textSize = 15.5f
                    includeFontPadding = false
                }
            }

            val lbTv = TextView(context).apply {
                text = cleanTitle
                gravity = Gravity.CENTER
                textSize = 9.2f
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                includeFontPadding = false
                setPadding(0, dpi(3), 0, 0)
            }

            slot.addView(icTv)
            slot.addView(lbTv)
            icList.add(icTv)
            lbList.add(lbTv)
            row.addView(slot)
        }

        iconViews = icList
        labelViews = lbList
        tabViews = lbList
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
            val barTop = dp(20f)
            barPaint.shader = LinearGradient(
                0f, barTop, 0f, h.toFloat(),
                when (seasonTheme) {
                    "RAMADAN" -> Color.parseColor("#EB12223C")
                    "EID" -> Color.parseColor("#F5FAF5EC")
                    else -> Color.parseColor(if (isDarkMode) "#E0192940" else "#F5F7F1E5")
                },
                when (seasonTheme) {
                    "RAMADAN" -> Color.parseColor("#F5070E1D")
                    "EID" -> Color.parseColor("#FAF0E7D8")
                    else -> Color.parseColor(if (isDarkMode) "#EE0B1424" else "#FAEDE3D0")
                },
                Shader.TileMode.CLAMP
            )
            barBorderPaint.strokeWidth = dp(1.4f)
            barBorderPaint.color = when (seasonTheme) {
                "RAMADAN" -> Color.parseColor("#BBD4AF37")
                "EID" -> Color.parseColor("#AA2A9D8F")
                else -> Color.parseColor(if (isDarkMode) "#7794A3B8" else "#AAA89980")
            }
            barBevelPaint.strokeWidth = dp(2.2f)
            barBevelPaint.color = Color.argb(if (isDarkMode) 75 else 110, 0, 0, 0)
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
        val effectiveDark = seasonTheme == "RAMADAN" || (isDarkMode && seasonTheme != "EID")
        val idleColor = if (effectiveDark) Color.parseColor("#CBD5E1") else Color.parseColor("#4B635B")
        val selLabelColor = when (seasonTheme) {
            "RAMADAN" -> Color.parseColor("#FDE68A")
            "EID" -> Color.parseColor("#2A9D8F")
            else -> if (isDarkMode) Color.parseColor("#6EE7B7") else Color.parseColor("#0C5944")
        }
        for (idx in iconViews.indices) {
            val isSel = (idx == selectedIndex)
            val ic = iconViews[idx]
            val lb = labelViews[idx]

            lb.setTextColor(if (isSel) selLabelColor else idleColor)
            lb.setTypeface(null, if (isSel) Typeface.BOLD else Typeface.NORMAL)

            // ONLY the icon floats up cleanly into the 3D sphere; label stays neatly seated below!
            val targetIconY = if (isSel) -dp(26f) else 0f
            val targetIconScale = if (isSel) 1.15f else 0.96f
            val targetLabelY = if (isSel) dp(1f) else 0f

            if (animate) {
                ic.animate().cancel()
                ic.animate().translationY(targetIconY).scaleX(targetIconScale).scaleY(targetIconScale)
                    .setDuration(230L).setInterpolator(OvershootInterpolator(1.25f)).start()
                lb.animate().cancel()
                lb.animate().translationY(targetLabelY).setDuration(180L).start()
            } else {
                ic.translationY = targetIconY
                ic.scaleX = targetIconScale
                ic.scaleY = targetIconScale
                lb.translationY = targetLabelY
            }
        }
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val count = labels.size.coerceAtLeast(1)
        val slotW = (width.toFloat() / count.toFloat()).coerceAtLeast(1f)
        val touchedIdx = (event.x / slotW).toInt().coerceIn(0, count - 1)
        when (event.action) {
            MotionEvent.ACTION_DOWN -> { isDragging = true; return true }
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
        val barTop = dp(20f)
        val barBot = h - dp(3f)
        val barH = barBot - barTop
        val r = barH / 2f

        val cx = bubbleX.coerceIn(padX + r + dp(4f), w - padX - r - dp(4f))
        val notchHalf = dp(27f)
        val notchDepth = dp(19f)

        // 1. Build Frosted 3D Glass Pill Path with Smooth Concave U-Notch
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
        barPath.arcTo(RectF(w - padX - 2 * r, barTop, w - padX, barBot), -90f, 180f, false)
        barPath.lineTo(padX + r, barBot)
        barPath.arcTo(RectF(padX, barTop, padX + 2 * r, barBot), 90f, 180f, false)
        barPath.close()

        // Soft 3D drop shadow underneath the pill bar
        canvas.save()
        canvas.translate(0f, dp(2.5f))
        barShadowPaint.color = Color.argb(if (isDarkMode) 95 else 55, 0, 0, 0)
        canvas.drawPath(barPath, barShadowPaint)
        canvas.restore()

        canvas.drawPath(barPath, barPaint)
        canvas.drawPath(barPath, barBorderPaint)

        // 2. Subtle bottom center gesture bar line
        bottomLinePaint.strokeWidth = dp(2.2f)
        bottomLinePaint.color = Color.argb(if (isDarkMode) 100 else 110, 255, 255, 255)
        canvas.drawLine(w * 0.40f, barBot - dp(4f), w * 0.60f, barBot - dp(4f), bottomLinePaint)

        // 3. Elevated 3D Glossy Sphere Bubble centered cleanly above the label!
        val bubR = dp(18.5f)
        val bubCy = barTop + dp(1f)

        // Cast 3D shadow inside the concave dip
        bubbleShadowPaint.shader = RadialGradient(
            cx, bubCy + dp(5f), bubR * 1.45f,
            intArrayOf(Color.argb(125, 0, 0, 0), Color.TRANSPARENT),
            null,
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, bubCy + dp(5f), bubR * 1.45f, bubbleShadowPaint)

        // 3D Spherical Radial Shading (offset top-left light source!)
        bubbleFillPaint.shader = RadialGradient(
            cx - bubR * 0.32f, bubCy - bubR * 0.35f, bubR * 1.35f,
            intArrayOf(bubbleLight, bubbleMid, bubbleDeep),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, bubCy, bubR, bubbleFillPaint)

        // 3D Specular Glass Highlight Dome (top-left gloss reflection)
        bubbleGlossPaint.shader = LinearGradient(
            cx, bubCy - bubR, cx, bubCy,
            Color.argb(150, 255, 255, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP
        )
        canvas.drawOval(
            RectF(cx - bubR * 0.62f, bubCy - bubR * 0.86f, cx + bubR * 0.62f, bubCy - bubR * 0.12f),
            bubbleGlossPaint
        )

        // Crisp 3D rim
        bubbleRimPaint.strokeWidth = dp(1.4f)
        bubbleRimPaint.color = Color.argb(215, 255, 255, 255)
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
        neonHex: String = "#D4AF37",
        cornerDp: Int = 22
    ): GradientDrawable {
        val d = context.resources.displayMetrics.density
        val c1 = Color.parseColor(if (isDark) "#0E2A22" else "#FBF7EE")
        val c2 = Color.parseColor(if (isDark) "#091F19" else "#F3ECDF")
        val unifiedHex = when (neonHex.uppercase()) {
            "#38BDF8", "#0284C7", "#0EA5E9", "#60A5FA" -> "#D4AF37"
            "#10B981", "#059669" -> if (isDark) "#22A07B" else "#0C5944"
            else -> neonHex
        }
        val strokeCol = try { Color.parseColor(unifiedHex) } catch (_: Exception) { Color.parseColor("#D4AF37") }
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply {
            cornerRadius = cornerDp * d
            setStroke((1.2f * d).toInt().coerceAtLeast(1), strokeCol)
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
                    Color.parseColor("#66D4AF37"),
                    Color.parseColor("#44F5D061"),
                    Color.parseColor("#00071A15")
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
