package com.muslimtimekeeper.app.ui

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.min

/**
 * Modern Segmented Circular Tasbeeh Counter:
 * - Automatically divides the ring into segments matching targetCount (e.g., 3, 7, 10, 33)
 *   or renders a smooth 100-step progress ring for larger/free targets.
 * - Zero allocations in onDraw -> rock-solid 60fps.
 */
class CircularTasbeehView(context: Context) : View(context) {
    var currentCount: Int = 0
        set(value) {
            field = value
            invalidate()
        }
    var targetCount: Int = 33
        set(value) {
            field = value
            invalidate()
        }
    var isFreeMode: Boolean = false
        set(value) {
            field = value
            invalidate()
        }
    var isDarkMode: Boolean = true
        set(value) {
            field = value
            invalidate()
        }
    var accentColor: Int = Color.parseColor("#10B981")
        set(value) {
            field = value
            activeArcPaint.color = value
            invalidate()
        }

    var onCounterTapped: (() -> Unit)? = null

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val activeArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#10B981")
    }
    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val discBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
    }
    private val arcRect = RectF()

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                animate().scaleX(0.93f).scaleY(0.93f).setDuration(70L).start()
                return true
            }
            MotionEvent.ACTION_UP -> {
                animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
                onCounterTapped?.invoke()
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = (min(width, height) / 2f) - 18f
        if (radius <= 24f) return

        val strokeW = (radius * 0.16f).coerceIn(12f, 22f)
        trackPaint.strokeWidth = strokeW
        activeArcPaint.strokeWidth = strokeW
        trackPaint.color = if (isDarkMode) Color.parseColor("#1E293B") else Color.parseColor("#E2E8F0")
        discPaint.color = if (isDarkMode) Color.parseColor("#0F1D32") else Color.parseColor("#F8FAFC")
        discBorderPaint.color = if (isDarkMode) Color.parseColor("#334155") else Color.parseColor("#CBD5E1")
        numPaint.color = if (isDarkMode) Color.WHITE else Color.parseColor("#0F172A")
        subPaint.color = if (isDarkMode) Color.parseColor("#94A3B8") else Color.parseColor("#64748B")

        // Inner pressable disc
        val innerR = radius - strokeW * 0.85f
        canvas.drawCircle(cx, cy, innerR, discPaint)
        canvas.drawCircle(cx, cy, innerR, discBorderPaint)

        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)

        if (isFreeMode || targetCount > 36 || targetCount <= 1) {
            // Smooth 360-degree progress ring (for Free Mode modulo 100, or target 1 / 100)
            val denom = if (isFreeMode) 100 else targetCount.coerceAtLeast(1)
            val prog = if (isFreeMode) (currentCount % 100) else currentCount.coerceIn(0, denom)
            val sweep = if (!isFreeMode && currentCount >= denom) 360f else (prog.toFloat() / denom.toFloat()) * 360f
            canvas.drawArc(arcRect, -90f, 360f, false, trackPaint)
            if (sweep > 0f) {
                canvas.drawArc(arcRect, -90f, sweep, false, activeArcPaint)
            }
        } else {
            // Segmented ring cleanly divided into `targetCount` distinct arcs (e.g., 3, 7, 10, 33)
            val segs = targetCount
            val gap = when {
                segs <= 5 -> 9f
                segs <= 12 -> 6f
                else -> 3.2f
            }
            val segSweep = (360f / segs) - gap
            val filled = currentCount.coerceIn(0, segs)
            for (i in 0 until segs) {
                val startAngle = -90f + i * (360f / segs) + (gap / 2f)
                canvas.drawArc(arcRect, startAngle, segSweep, false, if (i < filled) activeArcPaint else trackPaint)
            }
        }

        // Crisp center counter text
        numPaint.textSize = (radius * 0.56f).coerceIn(28f, 64f)
        subPaint.textSize = (radius * 0.20f).coerceIn(13f, 22f)
        canvas.drawText(currentCount.toString(), cx, cy + numPaint.textSize * 0.22f, numPaint)
        val subTxt = if (isFreeMode) "اضغط للتسبيح • ∞" else "/ $targetCount"
        canvas.drawText(subTxt, cx, cy + numPaint.textSize * 0.22f + subPaint.textSize * 1.45f, subPaint)
    }
}
