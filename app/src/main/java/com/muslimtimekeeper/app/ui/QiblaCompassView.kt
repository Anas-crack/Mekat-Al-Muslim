package com.muslimtimekeeper.app.ui

import android.content.Context
import android.graphics.*
import android.view.View
import com.muslimtimekeeper.app.R
import kotlin.math.abs
import kotlin.math.min

/**
 * Studio-Grade Layered Islamic Qibla Compass (60fps Hardware-Accelerated):
 * Draws three crisp pre-rendered PNG layers (dial, ornate frame, terracotta Kaaba arrow)
 * with smooth rotation and zero overlapping text or per-frame allocations.
 */
class QiblaCompassView(context: Context) : View(context) {
    var azimuthDeg: Float = 0f
        set(value) {
            if (abs(field - value) >= 0.35f) {
                field = value
                invalidate()
            }
        }
    var qiblaBearingDeg: Float = 136.5f
        set(value) {
            field = value
            invalidate()
        }

    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val alignedRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 8f
        color = Color.parseColor("#10B981")
    }
    private val dstRect = RectF()

    private val frameBmp: Bitmap? by lazy {
        try { BitmapFactory.decodeResource(resources, R.drawable.qibla_frame) } catch (_: Exception) { null }
    }
    private val dialBmp: Bitmap? by lazy {
        try { BitmapFactory.decodeResource(resources, R.drawable.qibla_dial) } catch (_: Exception) { null }
    }
    private val arrowBmp: Bitmap? by lazy {
        try { BitmapFactory.decodeResource(resources, R.drawable.qibla_arrow) } catch (_: Exception) { null }
    }

    fun isAlignedToQibla(): Boolean {
        val diff = ((qiblaBearingDeg - azimuthDeg + 540f) % 360f) - 180f
        return abs(diff) <= 6f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val size = min(width, height).toFloat()
        if (size <= 40f) return
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        dstRect.set(left, top, left + size, top + size)

        // Exact compass center matching the pre-rendered 512x512 layers (CX=0.50, CY=0.54)
        val cx = left + size * 0.50f
        val cy = top + size * 0.54f

        // 1. Rotating Emerald Degree Dial + Mandala + Black North Needle
        dialBmp?.let { bmp ->
            canvas.save()
            canvas.rotate(-azimuthDeg, cx, cy)
            canvas.drawBitmap(bmp, null, dstRect, bmpPaint)
            canvas.restore()
        }

        // 2. Fixed Ornate Charcoal Bezel + Golden Finial Crown + Gold Ring + Sun/Moon
        frameBmp?.let { bmp ->
            canvas.drawBitmap(bmp, null, dstRect, bmpPaint)
        }

        // Subtle emerald halo when perfectly aligned to Qibla
        if (isAlignedToQibla()) {
            canvas.drawCircle(cx, cy, size * 0.435f, alignedRingPaint)
        }

        // 3. Rotating Terracotta-Crimson Kaaba & Minarets Qibla Pointer
        arrowBmp?.let { bmp ->
            canvas.save()
            canvas.rotate(qiblaBearingDeg - azimuthDeg, cx, cy)
            canvas.drawBitmap(bmp, null, dstRect, bmpPaint)
            canvas.restore()
        }
    }
}
