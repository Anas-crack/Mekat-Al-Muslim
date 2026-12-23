package com.muslimtimekeeper.app.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Touch-transparent seasonal Hero Card frame:
 * - Clips neatly inside the Hero Card's rounded corners.
 * - "RAMADAN": Draped twinkling golden fairy lights across the top edge, gently swaying
 *   golden Ramadan lanterns (Fanoos) on both sides, and softly rotating 8-pointed Islamic stars & crescent.
 * - "EID": Colorful festive Eid bunting along the top edge, softly rotating/bobbing Kahk,
 *   Eidiya, golden crescent, and sparkling fireworks along the edges without obscuring text.
 */
class SeasonalOverlayView(context: Context) : View(context) {
    var seasonMode: String = "NORMAL" // "NORMAL", "RAMADAN", "EID"
        set(value) {
            field = value
            visibility = if (value == "NORMAL") GONE else VISIBLE
            invalidate()
        }

    private var animT = 0f
    private var lastMs = 0L

    private val wirePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.4f
        color = Color.parseColor("#F59E0B")
    }
    private val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F59E0B")
    }
    private val lightPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val flagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val starStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.2f
        color = Color.parseColor("#FDE68A")
    }
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }

    init {
        isClickable = false
        isFocusable = false
        visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (seasonMode == "NORMAL") return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val now = System.currentTimeMillis()
        if (lastMs == 0L) lastMs = now
        val dt = ((now - lastMs).coerceIn(0L, 60L)) / 1000f
        lastMs = now
        animT = (animT + dt) % 3600f

        val clip = Path().apply { addRoundRect(RectF(0f, 0f, w, h), 44f, 44f, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)

        if (seasonMode == "RAMADAN") {
            drawRamadanCardDecor(canvas, w, h)
        } else if (seasonMode == "EID") {
            drawEidCardDecor(canvas, w, h)
        }

        canvas.restore()
        postInvalidateOnAnimation()
    }

    private fun drawRamadanCardDecor(canvas: Canvas, w: Float, h: Float) {
        // 1. Draped golden fairy-light garland across the very top edge of the Hero Card
        val cord = Path().apply {
            moveTo(0f, 8f)
            quadTo(w * 0.25f, 38f, w * 0.50f, 12f)
            quadTo(w * 0.75f, 38f, w, 8f)
        }
        canvas.drawPath(cord, wirePaint)

        for (i in 1..11) {
            val t = i / 12f
            val bx = w * t
            val by = if (t <= 0.5f) {
                val u = t * 2f
                (1 - u) * (1 - u) * 8f + 2 * (1 - u) * u * 38f + u * u * 12f
            } else {
                val u = (t - 0.5f) * 2f
                (1 - u) * (1 - u) * 12f + 2 * (1 - u) * u * 38f + u * u * 8f
            }
            val tw = 0.55f + 0.45f * sin(animT * 3.4f + i * 1.1f)
            val bulbCol = if (i % 2 == 0) Color.parseColor("#FDE047") else Color.parseColor("#38BDF8")
            glowPaint.shader = RadialGradient(
                bx, by + 5f, 14f * tw,
                intArrayOf(Color.argb((145 * tw).toInt(), Color.red(bulbCol), Color.green(bulbCol), Color.blue(bulbCol)), Color.TRANSPARENT),
                null, Shader.TileMode.CLAMP
            )
            canvas.drawCircle(bx, by + 5f, 14f * tw, glowPaint)
            lightPaint.color = bulbCol
            canvas.drawCircle(bx, by + 5f, 4f, lightPaint)
        }

        // 2. Gently swaying Ramadan Lanterns (Fanoos) framing the left & right outer edges of the card
        val swayL = sin(animT * 1.7f) * 6f
        val swayR = sin(animT * 1.7f + 1.5f) * 6f
        drawLantern(canvas, w * 0.065f, 6f, 54f, swayL, 0.92f)
        drawLantern(canvas, w * 0.935f, 6f, 64f, swayR, 0.92f)

        // 3. Softly rotating golden 8-pointed Islamic stars in subtle corner margins (never covering text!)
        val spinDeg = (animT * 28f) % 360f
        drawRotatingStar(canvas, w * 0.14f, 44f, 14f, spinDeg)
        drawRotatingStar(canvas, w * 0.86f, 44f, 14f, -spinDeg)
    }

    private fun drawRotatingStar(canvas: Canvas, cx: Float, cy: Float, r: Float, deg: Float) {
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(deg)
        starStroke.alpha = 185
        canvas.drawRect(-r * 0.7f, -r * 0.7f, r * 0.7f, r * 0.7f, starStroke)
        canvas.rotate(45f)
        canvas.drawRect(-r * 0.7f, -r * 0.7f, r * 0.7f, r * 0.7f, starStroke)
        canvas.drawCircle(0f, 0f, 3.2f, goldPaint)
        canvas.restore()
    }

    private fun drawLantern(canvas: Canvas, anchorX: Float, anchorY: Float, chainLen: Float, angleDeg: Float, scale: Float) {
        canvas.save()
        canvas.translate(anchorX, anchorY)
        canvas.rotate(angleDeg)
        canvas.scale(scale, scale)

        canvas.drawLine(0f, 0f, 0f, chainLen, wirePaint)

        val pulse = 0.75f + 0.25f * sin(animT * 2.6f + anchorX)
        glowPaint.shader = RadialGradient(
            0f, chainLen + 24f, 34f * pulse,
            intArrayOf(Color.argb((155 * pulse).toInt(), 251, 191, 36), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawCircle(0f, chainLen + 24f, 34f * pulse, glowPaint)

        canvas.drawArc(RectF(-11f, chainLen, 11f, chainLen + 14f), 180f, 180f, true, goldPaint)
        val body = Path().apply {
            moveTo(-11f, chainLen + 9f)
            lineTo(11f, chainLen + 9f)
            lineTo(14f, chainLen + 26f)
            lineTo(8f, chainLen + 40f)
            lineTo(-8f, chainLen + 40f)
            lineTo(-14f, chainLen + 26f)
            close()
        }
        canvas.drawPath(body, goldPaint)
        lightPaint.color = Color.parseColor("#FEF08A")
        canvas.drawRoundRect(RectF(-7f, chainLen + 14f, 7f, chainLen + 35f), 5f, 5f, lightPaint)
        canvas.drawCircle(0f, chainLen + 43f, 3.2f, goldPaint)
        canvas.restore()
    }

    private fun drawEidCardDecor(canvas: Canvas, w: Float, h: Float) {
        // 1. Festive Colorful Bunting Flags across the top edge of the Hero Card
        val cord = Path().apply {
            moveTo(0f, 8f)
            quadTo(w * 0.5f, 38f, w, 8f)
        }
        canvas.drawPath(cord, wirePaint)
        val flagCols = intArrayOf(
            Color.parseColor("#10B981"),
            Color.parseColor("#F59E0B"),
            Color.parseColor("#38BDF8"),
            Color.parseColor("#EC4899"),
            Color.parseColor("#A855F7")
        )
        for (i in 0..9) {
            val t1 = i / 10f
            val t2 = (i + 1) / 10f
            val x1 = w * t1
            val x2 = w * t2
            val xm = (x1 + x2) / 2f
            val y1 = (1 - t1) * (1 - t1) * 8f + 2 * (1 - t1) * t1 * 38f + t1 * t1 * 8f
            val y2 = (1 - t2) * (1 - t2) * 8f + 2 * (1 - t2) * t2 * 38f + t2 * t2 * 8f
            val sway = sin(animT * 2.4f + i) * 2.8f
            val tri = Path().apply {
                moveTo(x1 + 3f, y1)
                lineTo(x2 - 3f, y2)
                lineTo(xm + sway, (y1 + y2) / 2f + 18f)
                close()
            }
            flagPaint.color = flagCols[i % flagCols.size]
            canvas.drawPath(tri, flagPaint)
        }

        // 2. Gently rotating/bobbing Eid motifs (Kahk, Eidiya, Crescent, Sparkles) framing outer corners!
        val rot = sin(animT * 2.0f) * 14f
        val spin = (animT * 36f) % 360f
        drawRotatingStar(canvas, w * 0.14f, 46f, 12f, spin)
        drawRotatingStar(canvas, w * 0.86f, 46f, 12f, -spin)

        canvas.save()
        canvas.translate(w * 0.075f, 82f)
        canvas.rotate(rot)
        emojiPaint.textSize = 30f
        canvas.drawText("🍪", 0f, 10f, emojiPaint)
        canvas.restore()

        canvas.save()
        canvas.translate(w * 0.925f, 82f)
        canvas.rotate(-rot)
        emojiPaint.textSize = 30f
        canvas.drawText("💵", 0f, 10f, emojiPaint)
        canvas.restore()
    }
}
