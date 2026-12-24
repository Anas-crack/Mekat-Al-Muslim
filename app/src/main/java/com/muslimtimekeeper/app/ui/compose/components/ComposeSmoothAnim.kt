package com.muslimtimekeeper.app.ui.compose.components

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Zero-recomposition GPU-layer wall-clock 60fps staggered entrance animation for Compose cards.
 * Reads animation state strictly inside graphicsLayer{} (draw phase only) for zero frame drops,
 * and uses System.nanoTime() so it stays smooth regardless of system Animator Duration Scale.
 */
fun Modifier.miqatSmoothEnter(
    delayMs: Long = 0L,
    durationMs: Long = 260L,
    slideY: Dp = 14.dp,
    startScale: Float = 0.97f
): Modifier = composed {
    val progressState = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val originNs = System.nanoTime()
        val delayNs = delayMs * 1_000_000L
        val durNs = durationMs.coerceAtLeast(16L) * 1_000_000L
        while (true) {
            val elapsed = System.nanoTime() - originNs - delayNs
            if (elapsed >= 0L) {
                val raw = (elapsed.toFloat() / durNs).coerceIn(0f, 1f)
                val inv = 1f - raw
                progressState.floatValue = 1f - inv * inv * inv
                if (raw >= 1f) break
            }
            delay(16L)
        }
    }
    this.graphicsLayer {
        val p = progressState.floatValue
        alpha = p
        translationY = (1f - p) * slideY.toPx()
        val sc = startScale + (1f - startScale) * p
        scaleX = sc
        scaleY = sc
    }
}
