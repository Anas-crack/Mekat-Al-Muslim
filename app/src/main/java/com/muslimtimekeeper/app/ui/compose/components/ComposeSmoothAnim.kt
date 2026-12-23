package com.muslimtimekeeper.app.ui.compose.components

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Wall-clock 60fps staggered entrance animation for Compose cards & sections.
 * Immune to Android Animator Duration Scale = 0x and Battery Saver!
 */
fun Modifier.miqatSmoothEnter(
    delayMs: Long = 0L,
    durationMs: Long = 320L,
    slideY: Dp = 18.dp,
    startScale: Float = 0.965f
): Modifier = composed {
    var progress by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val originNs = System.nanoTime()
        val delayNs = delayMs * 1_000_000L
        val durNs = durationMs.coerceAtLeast(16L) * 1_000_000L
        while (true) {
            val elapsed = System.nanoTime() - originNs - delayNs
            if (elapsed >= 0L) {
                val raw = (elapsed.toFloat() / durNs).coerceIn(0f, 1f)
                val inv = 1f - raw
                progress = 1f - inv * inv * inv
                if (raw >= 1f) break
            }
            delay(16L)
        }
    }
    this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * slideY.toPx()
        val sc = startScale + (1f - startScale) * progress
        scaleX = sc
        scaleY = sc
    }
}
