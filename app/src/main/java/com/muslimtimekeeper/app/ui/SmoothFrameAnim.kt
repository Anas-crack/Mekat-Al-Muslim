package com.muslimtimekeeper.app.ui

import android.os.SystemClock
import android.view.View

/**
 * Display-VSync frame animation helper driven by SystemClock.uptimeMillis() + View.postOnAnimation.
 * Unlike Android ValueAnimator / ViewPropertyAnimator, this NEVER snaps to 0ms when Battery Saver
 * or Android's Animator Duration Scale is turned down or off.
 */
object SmoothFrameAnim {

    fun easeOutCubic(t: Float): Float {
        val inv = 1f - t.coerceIn(0f, 1f)
        return 1f - inv * inv * inv
    }

    fun easeOutBack(t: Float, tension: Float = 1.45f): Float {
        val u = t.coerceIn(0f, 1f) - 1f
        return u * u * ((tension + 1f) * u + tension) + 1f
    }

    fun easeInCubic(t: Float): Float {
        val u = t.coerceIn(0f, 1f)
        return u * u * u
    }

    fun run(
        view: View,
        durationMs: Long,
        delayMs: Long = 0L,
        onUpdate: (rawT: Float) -> Unit,
        onEnd: (() -> Unit)? = null
    ) {
        val startAt = SystemClock.uptimeMillis() + delayMs
        val dur = durationMs.coerceAtLeast(16L).toFloat()
        val runnable = object : Runnable {
            override fun run() {
                val now = SystemClock.uptimeMillis()
                if (now < startAt) {
                    view.postOnAnimation(this)
                    return
                }
                val rawT = ((now - startAt) / dur).coerceIn(0f, 1f)
                onUpdate(rawT)
                if (rawT < 1f) {
                    view.postOnAnimation(this)
                } else {
                    onEnd?.invoke()
                }
            }
        }
        view.postOnAnimation(runnable)
    }
}
