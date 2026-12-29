package com.muslimtimekeeper.app.ui.compose.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.ui.compose.theme.RamadanBgBottom
import com.muslimtimekeeper.app.ui.compose.theme.RamadanBgMid
import com.muslimtimekeeper.app.ui.compose.theme.RamadanBgTop
import com.muslimtimekeeper.app.ui.compose.theme.RamadanCardDark
import com.muslimtimekeeper.app.ui.compose.theme.RamadanCardElevated
import com.muslimtimekeeper.app.ui.compose.theme.RamadanGold
import com.muslimtimekeeper.app.ui.compose.theme.RamadanGoldLight
import com.muslimtimekeeper.app.ui.compose.theme.RamadanTextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val RamadanNightBackgroundBrush: Brush = Brush.verticalGradient(
    colors = listOf(RamadanBgTop, RamadanBgMid, RamadanBgBottom)
)

/**
 * Wall-clock 60fps animation timer (immune to Android Animator Duration Scale = 0x!).
 */
@Composable
private fun rememberRamadanWallClockSeconds(): Float {
    var sec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNs = System.nanoTime()
        while (true) {
            sec = (System.nanoTime() - startNs) / 1_000_000_000f
            delay(16L)
        }
    }
    return sec
}

/**
 * Draws a grand, animated hanging Islamic brass lantern (v5.7.3):
 * - Smoothly swings like a hanging pendulum around its ceiling anchor (`rotate`).
 * - Features a realistic multi-layer flickering candle/fire flame inside.
 * - Radiates a warm breathing golden aura glow around the glass chamber.
 */
fun DrawScope.drawRamadanLantern(
    cx: Float,
    topY: Float,
    chainLength: Float,
    scale: Float = 1f,
    glowPulse: Float = 1f,
    animSec: Float = 0f,
    phaseOffset: Float = 0f
) {
    val gold = RamadanGold
    val goldBright = RamadanGoldLight
    val swingDeg = sin(animSec * 1.65f + phaseOffset) * 6.5f
    val flicker = (0.86f + 0.14f * sin(animSec * 11.5f + phaseOffset * 2.1f) +
            0.08f * cos(animSec * 17.3f + phaseOffset)).coerceIn(0.70f, 1.15f)
    val glowStrength = (glowPulse * flicker).coerceIn(0.65f, 1.25f)

    rotate(degrees = swingDeg, pivot = Offset(cx, topY)) {
        val bodyTop = topY + chainLength
        val w = 26f * scale
        val h = 40f * scale

        // Dotted hanging brass chain
        drawLine(
            color = gold.copy(alpha = 0.85f),
            start = Offset(cx, topY),
            end = Offset(cx, bodyTop),
            strokeWidth = 1.9f * scale,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f * scale, 2.5f * scale), 0f)
        )
        // Top hanging ring
        drawCircle(
            color = goldBright,
            radius = 3.8f * scale,
            center = Offset(cx, bodyTop),
            style = Stroke(width = 1.8f * scale)
        )

        val glassCenterY = bodyTop + 15f * scale + h * 0.36f

        // 1. Wide Outer Breathing Golden Aura Glow
        val outerGlowR = (w * 3.1f * (0.95f + 0.08f * sin(animSec * 2.6f + phaseOffset))).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD54F).copy(alpha = (0.42f * glowStrength).coerceIn(0f, 1f)),
                    Color(0xFFFFA726).copy(alpha = (0.20f * glowStrength).coerceIn(0f, 1f)),
                    gold.copy(alpha = (0.07f * glowStrength).coerceIn(0f, 1f)),
                    Color.Transparent
                ),
                center = Offset(cx, glassCenterY),
                radius = outerGlowR
            ),
            radius = outerGlowR,
            center = Offset(cx, glassCenterY)
        )

        // 2. Ornate Pointed Brass Dome Cap
        val capPath = Path().apply {
            moveTo(cx, bodyTop + 1.5f * scale)
            cubicTo(
                cx + w * 0.38f, bodyTop + 5f * scale,
                cx + w * 0.68f, bodyTop + 10.5f * scale,
                cx + w * 0.82f, bodyTop + 15f * scale
            )
            lineTo(cx - w * 0.82f, bodyTop + 15f * scale)
            cubicTo(
                cx - w * 0.68f, bodyTop + 10.5f * scale,
                cx - w * 0.38f, bodyTop + 5f * scale,
                cx, bodyTop + 1.5f * scale
            )
            close()
        }
        drawPath(
            capPath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF9C7619), goldBright, Color(0xFF9C7619)),
                startX = cx - w * 0.82f,
                endX = cx + w * 0.82f
            )
        )
        drawPath(capPath, color = goldBright.copy(alpha = 0.85f), style = Stroke(width = 1.1f * scale))

        // 3. Translucent Glowing Glass Lantern Chamber
        val bodyRectTop = bodyTop + 15f * scale
        val bodyRectBottom = bodyRectTop + h * 0.72f
        val bodyPath = Path().apply {
            moveTo(cx - w * 0.72f, bodyRectTop)
            lineTo(cx + w * 0.72f, bodyRectTop)
            lineTo(cx + w * 0.56f, bodyRectBottom)
            lineTo(cx - w * 0.56f, bodyRectBottom)
            close()
        }
        drawPath(
            path = bodyPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF8DC),
                    Color(0xFFFFCA28).copy(alpha = 0.95f),
                    Color(0xFFD48B1A).copy(alpha = 0.92f)
                ),
                center = Offset(cx, glassCenterY),
                radius = (h * 0.68f).coerceAtLeast(1f)
            )
        )

        // 4. REAL FLICKERING MULTI-LAYER FIRE/CANDLE FLAME INSIDE!
        val flameBaseY = bodyRectBottom - 3.5f * scale
        val flameSwayX = sin(animSec * 9.2f + phaseOffset) * 1.9f * scale
        val flameH = (h * 0.44f * flicker).coerceAtLeast(4f)
        val flameW = w * 0.30f

        // Outer orange-amber flame teardrop
        val outerFlame = Path().apply {
            moveTo(cx, flameBaseY)
            cubicTo(
                cx - flameW, flameBaseY - flameH * 0.22f,
                cx - flameW * 0.75f + flameSwayX * 0.5f, flameBaseY - flameH * 0.68f,
                cx + flameSwayX, flameBaseY - flameH
            )
            cubicTo(
                cx + flameW * 0.75f + flameSwayX * 0.5f, flameBaseY - flameH * 0.68f,
                cx + flameW, flameBaseY - flameH * 0.22f,
                cx, flameBaseY
            )
            close()
        }
        drawPath(
            outerFlame,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFF6D00), Color(0xFFFFAB00), Color(0xFFFFE082)),
                startY = flameBaseY - flameH,
                endY = flameBaseY
            )
        )

        // Inner bright white-gold flame core
        val innerH = flameH * 0.62f
        val innerW = flameW * 0.52f
        val innerFlame = Path().apply {
            moveTo(cx, flameBaseY - 1.2f * scale)
            cubicTo(
                cx - innerW, flameBaseY - innerH * 0.25f,
                cx - innerW * 0.6f + flameSwayX * 0.35f, flameBaseY - innerH * 0.72f,
                cx + flameSwayX * 0.6f, flameBaseY - innerH
            )
            cubicTo(
                cx + innerW * 0.6f + flameSwayX * 0.35f, flameBaseY - innerH * 0.72f,
                cx + innerW, flameBaseY - innerH * 0.25f,
                cx, flameBaseY - 1.2f * scale
            )
            close()
        }
        drawPath(innerFlame, color = Color(0xFFFFFDE7).copy(alpha = 0.96f))

        // 5. Ornate Brass Frame & Arched Ribs over the glass
        drawPath(bodyPath, color = Color(0xFF7D5A12), style = Stroke(width = 2.0f * scale))
        drawLine(
            color = Color(0xFF5A3F0B).copy(alpha = 0.78f),
            start = Offset(cx - w * 0.26f, bodyRectTop),
            end = Offset(cx - w * 0.20f, bodyRectBottom),
            strokeWidth = 1.4f * scale
        )
        drawLine(
            color = Color(0xFF5A3F0B).copy(alpha = 0.78f),
            start = Offset(cx + w * 0.26f, bodyRectTop),
            end = Offset(cx + w * 0.20f, bodyRectBottom),
            strokeWidth = 1.4f * scale
        )
        // Small brass candle holder pedestal inside bottom
        drawRect(
            color = Color(0xFF6B4C0E),
            topLeft = Offset(cx - w * 0.16f, flameBaseY),
            size = Size(w * 0.32f, 3.2f * scale)
        )

        // 6. Sculpted Brass Base & Pointed Finial
        val basePath = Path().apply {
            moveTo(cx - w * 0.64f, bodyRectBottom)
            lineTo(cx + w * 0.64f, bodyRectBottom)
            lineTo(cx + w * 0.28f, bodyRectBottom + 7.5f * scale)
            lineTo(cx, bodyRectBottom + 13.5f * scale)
            lineTo(cx - w * 0.28f, bodyRectBottom + 7.5f * scale)
            close()
        }
        drawPath(
            basePath,
            brush = Brush.horizontalGradient(
                colors = listOf(Color(0xFF9C7619), goldBright, Color(0xFF9C7619)),
                startX = cx - w * 0.64f,
                endX = cx + w * 0.64f
            )
        )
        drawCircle(goldBright, 2.2f * scale, Offset(cx, bodyRectBottom + 14.5f * scale))
    }
}

/**
 * Draws a luminous golden crescent moon with subtle outer halo.
 */
fun DrawScope.drawRamadanCrescent(
    cx: Float,
    cy: Float,
    radius: Float,
    maskColor: Color = RamadanBgTop
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(RamadanGoldLight.copy(alpha = 0.34f), RamadanGold.copy(alpha = 0.10f), Color.Transparent),
            center = Offset(cx, cy),
            radius = radius * 2.1f
        ),
        radius = radius * 2.1f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(RamadanGoldLight, RamadanGold),
            start = Offset(cx - radius, cy - radius),
            end = Offset(cx + radius, cy + radius)
        ),
        radius = radius,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = maskColor,
        radius = radius * 0.84f,
        center = Offset(cx + radius * 0.36f, cy - radius * 0.18f)
    )
}

/**
 * Draws a crisp 4-point Islamic sparkle star.
 */
fun DrawScope.drawFourPointStar(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color = RamadanGoldLight
) {
    val inner = radius * 0.24f
    val path = Path().apply {
        moveTo(cx, cy - radius)
        lineTo(cx + inner, cy - inner)
        lineTo(cx + radius, cy)
        lineTo(cx + inner, cy + inner)
        lineTo(cx, cy + radius)
        lineTo(cx - inner, cy + inner)
        lineTo(cx - radius, cy)
        lineTo(cx - inner, cy - inner)
        close()
    }
    drawPath(path, color = color)
}

/**
 * Subtle golden corner filigree ornament overlay for Ramadan cards.
 */
@Composable
fun RamadanCornerOrnamentsOverlay(
    modifier: Modifier = Modifier,
    accentAlpha: Float = 0.55f
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val len = 24.dp.toPx()
        val inset = 7.dp.toPx()
        val c = RamadanGold.copy(alpha = accentAlpha)
        val stroke = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)

        fun drawCorner(ox: Float, oy: Float, dx: Float, dy: Float) {
            val p = Path().apply {
                moveTo(ox, oy + dy * len)
                lineTo(ox, oy + dy * 4.dp.toPx())
                quadraticBezierTo(ox, oy, ox + dx * 4.dp.toPx(), oy)
                lineTo(ox + dx * len, oy)
            }
            drawPath(p, color = c, style = stroke)
            drawCircle(color = RamadanGoldLight.copy(alpha = accentAlpha), radius = 2.dp.toPx(), center = Offset(ox + dx * 6.dp.toPx(), oy + dy * 6.dp.toPx()))
        }

        drawCorner(inset, inset, 1f, 1f)
        drawCorner(size.width - inset, inset, -1f, 1f)
        drawCorner(inset, size.height - inset, 1f, -1f)
        drawCorner(size.width - inset, size.height - inset, -1f, -1f)
    }
}

/**
 * Top bar matching Reference Image 1 (33315.jpg):
 * Right (in RTL): App Logo + "ميقات المسلم"
 * Left (in RTL): "رمضان كريم" + Hijri Date
 */
@Composable
fun RamadanHomeTopBar(
    hijriDate: String,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xFF071B1E), Color(0xFF0A2B26), Color(0xFF071B1E))
                )
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Right side in RTL: App logo badge + App name
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(RamadanCardElevated)
                    .border(1.4.dp, RamadanGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                )
            }
            Text(
                text = if (isAr) "ميقات المسلم" else "Miqat Al-Muslim",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                ),
                color = RamadanGoldLight
            )
        }

        // Left side in RTL: Ramadan Kareem + Hijri Date
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (isAr) "رمضان كريم" else "Ramadan Kareem",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp
                ),
                color = RamadanGoldLight
            )
            Text(
                text = hijriDate,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = RamadanTextSecondary
            )
        }
    }
}

/**
 * Hero Card matching Reference Image 1 (33315.jpg):
 * - Ornate pointed Islamic arch border (#D4AF37)
 * - Hanging lanterns, dotted chains, luminous crescent & twinkling stars
 * - Glowing golden Circular Progress Ring with radial tick marks & live countdown
 * - Directly below: Imsak (Fajr) & Iftar (Maghrib) times
 */
@Composable
fun RamadanHeroArchCard(
    titleLabel: String,
    subtitleLabel: String,
    countdownHms: String,
    remainingReadable: String,
    progressFraction: Float,
    imsakTime: String,
    iftarTime: String,
    isAr: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animSec = rememberRamadanWallClockSeconds()
    val glowPulse = (0.95f + 0.16f * sin(animSec * 2.4f)).coerceIn(0.75f, 1.15f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF071B2A), Color(0xFF092A25), RamadanCardDark)
                )
            )
            .clickable { onClick() }
    ) {
        // Canvas layer: Dotted garlands, hanging lanterns, crescent, stars & ornate pointed Islamic arch
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Subtle twinkling stars
            drawFourPointStar(w * 0.25f, h * 0.14f, 4.5.dp.toPx(), RamadanGoldLight.copy(alpha = 0.85f))
            drawFourPointStar(w * 0.74f, h * 0.12f, 5.dp.toPx(), RamadanGoldLight.copy(alpha = 0.85f))
            drawFourPointStar(w * 0.16f, h * 0.28f, 3.5.dp.toPx(), RamadanGold.copy(alpha = 0.75f))
            drawFourPointStar(w * 0.84f, h * 0.27f, 3.5.dp.toPx(), RamadanGold.copy(alpha = 0.75f))
            drawCircle(RamadanGoldLight.copy(alpha = 0.65f), 1.8.dp.toPx(), Offset(w * 0.40f, h * 0.08f))
            drawCircle(RamadanGoldLight.copy(alpha = 0.65f), 1.8.dp.toPx(), Offset(w * 0.61f, h * 0.09f))

            // Crescent moon near upper left/right
            drawRamadanCrescent(w * 0.31f, h * 0.11f, 11.dp.toPx(), maskColor = Color(0xFF071B2A))

            // Top dotted garlands
            val leftGarland = Path().apply {
                moveTo(0f, h * 0.06f)
                quadraticBezierTo(w * 0.18f, h * 0.12f, w * 0.36f, 0f)
            }
            val rightGarland = Path().apply {
                moveTo(w, h * 0.06f)
                quadraticBezierTo(w * 0.82f, h * 0.12f, w * 0.64f, 0f)
            }
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 5f), 0f)
            drawPath(leftGarland, color = RamadanGold.copy(alpha = 0.55f), style = Stroke(1.3.dp.toPx(), pathEffect = dashEffect))
            drawPath(rightGarland, color = RamadanGold.copy(alpha = 0.55f), style = Stroke(1.3.dp.toPx(), pathEffect = dashEffect))

            // 4 Large, Swinging Glowing Lanterns with flickering flames flanking the pointed arch!
            drawRamadanLantern(w * 0.095f, 0f, h * 0.13f, scale = 1.18f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 0.0f)
            drawRamadanLantern(w * 0.215f, 0f, h * 0.075f, scale = 0.88f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 1.4f)
            drawRamadanLantern(w * 0.785f, 0f, h * 0.075f, scale = 0.88f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 2.7f)
            drawRamadanLantern(w * 0.905f, 0f, h * 0.13f, scale = 1.18f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 4.1f)

            // Ornate pointed Islamic arch frame
            val pad = 8.dp.toPx()
            val archApexY = 18.dp.toPx()
            val shoulderY = h * 0.25f
            val archPath = Path().apply {
                moveTo(w * 0.5f, archApexY)
                cubicTo(w * 0.40f, archApexY + 26.dp.toPx(), w * 0.24f, shoulderY - 12.dp.toPx(), w * 0.18f, shoulderY)
                quadraticBezierTo(pad, shoulderY + 12.dp.toPx(), pad, shoulderY + 42.dp.toPx())
                lineTo(pad, h - 22.dp.toPx())
                quadraticBezierTo(pad, h - pad, 24.dp.toPx(), h - pad)
                lineTo(w - 24.dp.toPx(), h - pad)
                quadraticBezierTo(w - pad, h - pad, w - pad, h - 22.dp.toPx())
                lineTo(w - pad, shoulderY + 42.dp.toPx())
                quadraticBezierTo(w - pad, shoulderY + 12.dp.toPx(), w * 0.82f, shoulderY)
                cubicTo(w * 0.76f, shoulderY - 12.dp.toPx(), w * 0.60f, archApexY + 26.dp.toPx(), w * 0.5f, archApexY)
                close()
            }
            drawPath(
                path = archPath,
                color = RamadanGold.copy(alpha = 0.82f),
                style = Stroke(width = 1.8.dp.toPx())
            )
            // Subtle inner gold parallel outline
            drawRoundRect(
                color = RamadanGold.copy(alpha = 0.14f),
                topLeft = Offset(pad + 5.dp.toPx(), shoulderY + 34.dp.toPx()),
                size = Size(w - (pad + 5.dp.toPx()) * 2, h - (shoulderY + 34.dp.toPx()) - pad - 5.dp.toPx()),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx())
            )
        }

        // Foreground Content inside the pointed arch
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 64.dp, bottom = 22.dp, start = 20.dp, end = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp
                ),
                color = RamadanGoldLight,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = RamadanTextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Glowing Golden Circular Progress Ring with Radial Ticks
            Box(
                modifier = Modifier.size(176.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension / 2f - 8.dp.toPx()
                    val tickInner = outerRadius - 12.dp.toPx()
                    val tickOuter = outerRadius - 5.dp.toPx()

                    // Soft radial inner emerald glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0E3931), Color(0xFF08221D), Color.Transparent),
                            center = center,
                            radius = outerRadius + 8.dp.toPx()
                        ),
                        radius = outerRadius + 8.dp.toPx(),
                        center = center
                    )

                    // Outer subtle ring
                    drawCircle(
                        color = RamadanGold.copy(alpha = 0.25f),
                        radius = outerRadius + 4.dp.toPx(),
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // 48 radial watch tick marks
                    for (i in 0 until 48) {
                        val angleRad = (i * 7.5 - 90.0) * PI / 180.0
                        val isMajor = (i % 4 == 0)
                        val r0 = if (isMajor) tickInner - 3.dp.toPx() else tickInner
                        val p0 = Offset(center.x + (r0 * cos(angleRad)).toFloat(), center.y + (r0 * sin(angleRad)).toFloat())
                        val p1 = Offset(center.x + (tickOuter * cos(angleRad)).toFloat(), center.y + (tickOuter * sin(angleRad)).toFloat())
                        drawLine(
                            color = if (isMajor) RamadanGoldLight.copy(alpha = 0.78f) else RamadanGold.copy(alpha = 0.40f),
                            start = p0,
                            end = p1,
                            strokeWidth = if (isMajor) 1.8.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Base ring track
                    val arcSize = Size(outerRadius * 2f, outerRadius * 2f)
                    val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
                    drawArc(
                        color = RamadanGold.copy(alpha = 0.18f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 5.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Glowing golden sweep arc
                    val sweep = (progressFraction.coerceIn(0.05f, 1f)) * 360f
                    drawArc(
                        color = RamadanGold.copy(alpha = (0.30f * glowPulse).coerceIn(0f, 1f)),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(RamadanGold, RamadanGoldLight, RamadanGold)
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = countdownHms,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RamadanGoldLight,
                        letterSpacing = 1.sp
                    )
                    if (remainingReadable.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = remainingReadable,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = RamadanTextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Imsak & Iftar row directly below the circular ring
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(text = "🌙", fontSize = 13.sp)
                    Text(
                        text = if (isAr) "الإمساك: $imsakTime" else "Imsak: $imsakTime",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        ),
                        color = RamadanGoldLight
                    )
                }
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(RamadanGold.copy(alpha = 0.35f))
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(text = "🌇", fontSize = 13.sp)
                    Text(
                        text = if (isAr) "الإفطار: $iftarTime" else "Iftar: $iftarTime",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        ),
                        color = RamadanGoldLight
                    )
                }
            }
        }
    }
}

/**
 * Five Prayers Strip matching Reference Image 1 (33315.jpg):
 * Single dark emerald card with 5 mini pointed-dome arches,
 * highlighting the upcoming prayer with a glowing golden arch & warm gold pill.
 */
@Composable
fun RamadanPrayerStripCard(
    prayers: List<Triple<String, String, Boolean>>, // (name, timeStr, isNext)
    onOpenPrayerTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenPrayerTab() },
        shape = RoundedCornerShape(20.dp),
        color = RamadanCardDark,
        border = BorderStroke(1.2.dp, RamadanGold.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            prayers.forEach { (pName, pTime, isNext) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Mini pointed-dome arch outline
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val domePath = Path().apply {
                            moveTo(w * 0.5f, 2.dp.toPx())
                            quadraticBezierTo(w * 0.14f, 14.dp.toPx(), 2.dp.toPx(), 26.dp.toPx())
                            lineTo(2.dp.toPx(), h - 6.dp.toPx())
                            quadraticBezierTo(2.dp.toPx(), h - 2.dp.toPx(), 8.dp.toPx(), h - 2.dp.toPx())
                            lineTo(w - 8.dp.toPx(), h - 2.dp.toPx())
                            quadraticBezierTo(w - 2.dp.toPx(), h - 2.dp.toPx(), w - 2.dp.toPx(), h - 6.dp.toPx())
                            lineTo(w - 2.dp.toPx(), 26.dp.toPx())
                            quadraticBezierTo(w * 0.86f, 14.dp.toPx(), w * 0.5f, 2.dp.toPx())
                            close()
                        }
                        if (isNext) {
                            drawPath(
                                path = domePath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(RamadanGold.copy(alpha = 0.28f), RamadanGold.copy(alpha = 0.08f))
                                )
                            )
                        }
                        drawPath(
                            path = domePath,
                            color = if (isNext) RamadanGoldLight else RamadanGold.copy(alpha = 0.42f),
                            style = Stroke(width = if (isNext) 1.6.dp.toPx() else 1.dp.toPx())
                        )
                    }

                    Column(
                        modifier = Modifier.padding(top = 12.dp, bottom = 6.dp, start = 2.dp, end = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = pName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Medium,
                                fontSize = 11.sp
                            ),
                            color = if (isNext) RamadanGoldLight else RamadanTextSecondary,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        if (isNext) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        Brush.horizontalGradient(listOf(RamadanGold, RamadanGoldLight))
                                    )
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = pTime,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.5.sp
                                    ),
                                    color = RamadanBgTop,
                                    maxLines = 1
                                )
                            }
                        } else {
                            Text(
                                text = pTime,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                ),
                                color = Color.White.copy(alpha = 0.90f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Night Sky Mosque Header matching Reference Image 2 (33316.jpg):
 * - Deep night sky gradient (#071526 -> #0F2D4A)
 * - Luminous crescent, twinkling stars, 4 hanging golden lanterns (2 left, 2 right)
 * - Detailed Mosque Silhouette with grand central dome, side domes, 4 minarets & warm golden-lit arched windows
 * - Clean non-overlapping title in the upper sky
 */
@Composable
fun RamadanMosqueNightHeader(
    isAr: Boolean,
    hijriDate: String,
    cityName: String,
    phaseKey: String = "Isha",
    modifier: Modifier = Modifier
) {
    val animSec = rememberRamadanWallClockSeconds()
    val glowPulse = (0.95f + 0.16f * sin(animSec * 2.5f)).coerceIn(0.75f, 1.15f)

    // Dynamic Prayer-Time Sky Palette (Fajr, Dhuhr, Asr, Maghrib, Isha)
    val isDayPhase = phaseKey.equals("Dhuhr", ignoreCase = true) || phaseKey.equals("Asr", ignoreCase = true)
    val isSunsetPhase = phaseKey.equals("Maghrib", ignoreCase = true)
    val showStars = phaseKey.equals("Fajr", ignoreCase = true) || phaseKey.equals("Maghrib", ignoreCase = true) || phaseKey.equals("Isha", ignoreCase = true)

    val targetTop = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF0B1D3A)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFF0D4F6B)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFF1A4B5C)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFF2B1B3D)
        else -> Color(0xFF061324)
    }
    val targetMid = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF1F3B63)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFF1B7A8C)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFF3E6E66)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFF7A3844)
        else -> Color(0xFF0B233E)
    }
    val targetLow = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF4F5D75)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFF4CA8A8)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFFC48B45)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFFD97736)
        else -> Color(0xFF103353)
    }
    val skyTop by animateColorAsState(targetTop, tween(650), label = "ramSkyTop")
    val skyMid by animateColorAsState(targetMid, tween(650), label = "ramSkyMid")
    val skyLow by animateColorAsState(targetLow, tween(650), label = "ramSkyLow")

    val celXFrac by animateFloatAsState(
        targetValue = when {
            phaseKey.equals("Fajr", ignoreCase = true) -> 0.28f
            phaseKey.equals("Dhuhr", ignoreCase = true) -> 0.50f
            phaseKey.equals("Asr", ignoreCase = true) -> 0.72f
            phaseKey.equals("Maghrib", ignoreCase = true) -> 0.76f
            else -> 0.34f
        },
        animationSpec = tween(650),
        label = "ramCelX"
    )
    val celYFrac by animateFloatAsState(
        targetValue = when {
            phaseKey.equals("Fajr", ignoreCase = true) -> 0.44f
            phaseKey.equals("Dhuhr", ignoreCase = true) -> 0.34f
            phaseKey.equals("Asr", ignoreCase = true) -> 0.40f
            phaseKey.equals("Maghrib", ignoreCase = true) -> 0.52f
            else -> 0.40f
        },
        animationSpec = tween(650),
        label = "ramCelY"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(274.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(skyTop, skyMid, skyLow, Color(0xFF081B2C))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Twinkling starfield (visible during Fajr, Maghrib & Isha)
            if (showStars) {
                val starAlpha = if (isSunsetPhase) 0.45f else 0.78f
                val stars = listOf(
                    Triple(0.18f, 0.14f, 3.5f), Triple(0.32f, 0.08f, 2.2f),
                    Triple(0.67f, 0.10f, 3.0f), Triple(0.81f, 0.17f, 2.5f),
                    Triple(0.28f, 0.30f, 3.2f), Triple(0.73f, 0.32f, 3.6f),
                    Triple(0.42f, 0.38f, 2.2f), Triple(0.60f, 0.36f, 2.4f)
                )
                stars.forEachIndexed { idx, (sx, sy, sr) ->
                    val tw = (starAlpha * (0.65f + 0.35f * sin(animSec * 3.1f + idx * 1.3f))).coerceIn(0.10f, 1f)
                    drawFourPointStar(w * sx, h * sy, sr.dp.toPx(), RamadanGoldLight.copy(alpha = tw))
                }
            }

            // Dynamic Celestial Body: Glowing Sun for Dhuhr/Asr/Maghrib, Luminous Crescent for Fajr/Isha
            val celCx = w * celXFrac
            val celCy = h * celYFrac
            if (isDayPhase || isSunsetPhase) {
                val sunCore = if (isSunsetPhase) Color(0xFFFFB74D) else Color(0xFFFFF3C4)
                val sunGlow = if (isSunsetPhase) Color(0xFFE65100) else RamadanGoldLight
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(sunCore.copy(alpha = 0.75f), sunGlow.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(celCx, celCy),
                        radius = 36.dp.toPx()
                    ),
                    radius = 36.dp.toPx(),
                    center = Offset(celCx, celCy)
                )
                drawCircle(color = sunCore, radius = 14.dp.toPx(), center = Offset(celCx, celCy))
            } else {
                drawRamadanCrescent(celCx, celCy, 13.dp.toPx(), maskColor = skyMid)
            }

            // 4 Large, Prominent, Swinging Glowing Sky Lanterns with flickering flames!
            drawRamadanLantern(w * 0.085f, 0f, h * 0.21f, scale = 1.32f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 0.2f)
            drawRamadanLantern(w * 0.205f, 0f, h * 0.12f, scale = 0.98f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 1.7f)
            drawRamadanLantern(w * 0.795f, 0f, h * 0.12f, scale = 0.98f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 3.0f)
            drawRamadanLantern(w * 0.915f, 0f, h * 0.21f, scale = 1.32f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 4.4f)

            // MOSQUE SILHOUETTE (seated cleanly in lower 46% of header — zero overlap with title!)
            val baseLine = h * 0.98f
            val roofY = h * 0.76f
            val mosqueBody = Color(0xFF0B2239)
            val mosqueHighlight = Color(0xFF143658)
            val goldLine = RamadanGold.copy(alpha = 0.72f)

            // Back horizon glow behind dome
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A4B75).copy(alpha = 0.45f), Color.Transparent),
                    center = Offset(w * 0.5f, roofY - 12.dp.toPx()),
                    radius = w * 0.36f
                ),
                radius = w * 0.36f,
                center = Offset(w * 0.5f, roofY - 12.dp.toPx())
            )

            // Minaret helper
            fun drawMinaret(mx: Float, topFrac: Float, mw: Float) {
                val mTop = h * topFrac
                drawRect(
                    brush = Brush.horizontalGradient(listOf(mosqueBody, mosqueHighlight, mosqueBody), startX = mx - mw, endX = mx + mw),
                    topLeft = Offset(mx - mw, mTop + 14.dp.toPx()),
                    size = Size(mw * 2f, baseLine - (mTop + 14.dp.toPx()))
                )
                // Balconies
                drawRect(goldLine, Offset(mx - mw * 1.35f, mTop + 20.dp.toPx()), Size(mw * 2.7f, 3.dp.toPx()))
                drawRect(goldLine, Offset(mx - mw * 1.3f, mTop + 42.dp.toPx()), Size(mw * 2.6f, 2.5.dp.toPx()))
                // Conical top
                val cone = Path().apply {
                    moveTo(mx, mTop)
                    lineTo(mx + mw * 0.95f, mTop + 14.dp.toPx())
                    lineTo(mx - mw * 0.95f, mTop + 14.dp.toPx())
                    close()
                }
                drawPath(cone, color = mosqueHighlight)
                drawLine(goldLine, Offset(mx, mTop - 7.dp.toPx()), Offset(mx, mTop), strokeWidth = 1.4.dp.toPx())
                // Glowing minaret window
                drawRoundRect(
                    color = RamadanGoldLight.copy(alpha = 0.85f),
                    topLeft = Offset(mx - mw * 0.32f, mTop + 26.dp.toPx()),
                    size = Size(mw * 0.64f, 9.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }

            // 4 Minarets (outer tall + inner medium)
            drawMinaret(w * 0.17f, 0.45f, 6.5.dp.toPx())
            drawMinaret(w * 0.27f, 0.56f, 5.dp.toPx())
            drawMinaret(w * 0.73f, 0.56f, 5.dp.toPx())
            drawMinaret(w * 0.83f, 0.45f, 6.5.dp.toPx())

            // Side Domes
            fun drawSideDome(cx: Float, radius: Float, baseY: Float) {
                val p = Path().apply {
                    moveTo(cx - radius, baseY)
                    cubicTo(cx - radius, baseY - radius * 1.15f, cx - radius * 0.25f, baseY - radius * 1.3f, cx, baseY - radius * 1.5f)
                    cubicTo(cx + radius * 0.25f, baseY - radius * 1.3f, cx + radius, baseY - radius * 1.15f, cx + radius, baseY)
                    close()
                }
                drawPath(p, brush = Brush.verticalGradient(listOf(mosqueHighlight, mosqueBody), startY = baseY - radius * 1.5f, endY = baseY))
                drawPath(p, color = goldLine.copy(alpha = 0.45f), style = Stroke(1.dp.toPx()))
            }
            drawSideDome(w * 0.36f, 20.dp.toPx(), roofY + 4.dp.toPx())
            drawSideDome(w * 0.64f, 20.dp.toPx(), roofY + 4.dp.toPx())

            // Grand Central Dome
            val domeR = 38.dp.toPx()
            val domeBaseY = roofY + 2.dp.toPx()
            val grandDome = Path().apply {
                moveTo(w * 0.5f - domeR, domeBaseY)
                cubicTo(w * 0.5f - domeR * 1.05f, domeBaseY - domeR * 1.1f, w * 0.5f - domeR * 0.26f, domeBaseY - domeR * 1.35f, w * 0.5f, domeBaseY - domeR * 1.55f)
                cubicTo(w * 0.5f + domeR * 0.26f, domeBaseY - domeR * 1.35f, w * 0.5f + domeR * 1.05f, domeBaseY - domeR * 1.1f, w * 0.5f + domeR, domeBaseY)
                close()
            }
            drawPath(
                grandDome,
                brush = Brush.verticalGradient(listOf(Color(0xFF1A476F), mosqueBody), startY = domeBaseY - domeR * 1.55f, endY = domeBaseY)
            )
            drawPath(grandDome, color = goldLine.copy(alpha = 0.65f), style = Stroke(1.3.dp.toPx()))
            // Dome golden spire & finial
            val spireTipY = domeBaseY - domeR * 1.55f - 12.dp.toPx()
            drawLine(RamadanGold, Offset(w * 0.5f, spireTipY), Offset(w * 0.5f, domeBaseY - domeR * 1.55f), strokeWidth = 1.8.dp.toPx())
            drawCircle(RamadanGoldLight, 3.dp.toPx(), Offset(w * 0.5f, spireTipY - 2.dp.toPx()))

            // Main Mosque Wall Body
            drawRect(
                brush = Brush.verticalGradient(listOf(mosqueHighlight, mosqueBody), startY = roofY, endY = baseLine),
                topLeft = Offset(w * 0.08f, roofY),
                size = Size(w * 0.84f, baseLine - roofY)
            )
            drawLine(goldLine.copy(alpha = 0.55f), Offset(w * 0.08f, roofY), Offset(w * 0.92f, roofY), strokeWidth = 1.4.dp.toPx())

            // Warm Golden-Lit Arched Windows & Grand Central Doorway
            fun drawArchedWindow(cx: Float, bottomY: Float, ww: Float, wh: Float, bright: Boolean = false) {
                val p = Path().apply {
                    moveTo(cx - ww / 2f, bottomY)
                    lineTo(cx - ww / 2f, bottomY - wh * 0.6f)
                    quadraticBezierTo(cx, bottomY - wh * 1.15f, cx + ww / 2f, bottomY - wh * 0.6f)
                    lineTo(cx + ww / 2f, bottomY)
                    close()
                }
                drawPath(
                    p,
                    brush = Brush.verticalGradient(
                        colors = if (bright) listOf(Color(0xFFFFF4C2), RamadanGold, Color(0xFFB57C18))
                        else listOf(RamadanGoldLight.copy(alpha = 0.92f), RamadanGold.copy(alpha = 0.80f)),
                        startY = bottomY - wh,
                        endY = bottomY
                    )
                )
            }

            // Grand central portal
            drawArchedWindow(w * 0.5f, baseLine - 2.dp.toPx(), 24.dp.toPx(), 34.dp.toPx(), bright = true)
            // Symmetrical glowing arches on left & right wings
            val wingOffsets = listOf(0.14f, 0.21f, 0.28f, 0.35f, 0.65f, 0.72f, 0.79f, 0.86f)
            wingOffsets.forEach { frac ->
                drawArchedWindow(w * frac, baseLine - 3.dp.toPx(), 11.dp.toPx(), 18.dp.toPx())
            }
        }

        // Clean Non-Overlapping Upper Sky Typography
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, start = 56.dp, end = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) "ميقات المسلم" else "Miqat Al-Muslim",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                ),
                color = RamadanGoldLight,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isAr) "مواقيت الصلاة • رمضان المبارك" else "Prayer Times • Ramadan Mubarak",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                ),
                color = RamadanGold.copy(alpha = 0.92f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$cityName • $hijriDate",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = RamadanTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Adhkar Top Header matching Reference Image 3 (33317.jpg):
 * - Ornate golden corner filigree, dotted chains, 4 hanging lanterns, crescent & stars
 * - Centered App Logo Badge (R.drawable.app_logo)
 * - Glowing golden title ("أذكار رمضان" or active section title)
 */
@Composable
fun RamadanAdhkarTopHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val animSec = rememberRamadanWallClockSeconds()
    val glowPulse = (0.95f + 0.16f * sin(animSec * 2.4f)).coerceIn(0.75f, 1.15f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF071A27), Color(0xFF092723), RamadanCardDark)
                )
            )
            .border(1.1.dp, RamadanGold.copy(alpha = 0.50f), RoundedCornerShape(24.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Top corner filigree curves
            val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            val leftFiligree = Path().apply {
                moveTo(0f, h * 0.45f)
                quadraticBezierTo(w * 0.06f, h * 0.14f, w * 0.24f, 0f)
            }
            val rightFiligree = Path().apply {
                moveTo(w, h * 0.45f)
                quadraticBezierTo(w * 0.94f, h * 0.14f, w * 0.76f, 0f)
            }
            drawPath(leftFiligree, color = RamadanGold.copy(alpha = 0.55f), style = stroke)
            drawPath(rightFiligree, color = RamadanGold.copy(alpha = 0.55f), style = stroke)

            // Dotted top chains
            val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 5f), 0f)
            drawLine(RamadanGold.copy(alpha = 0.45f), Offset(w * 0.16f, 0f), Offset(w * 0.35f, h * 0.18f), 1.2.dp.toPx(), pathEffect = dash)
            drawLine(RamadanGold.copy(alpha = 0.45f), Offset(w * 0.84f, 0f), Offset(w * 0.65f, h * 0.18f), 1.2.dp.toPx(), pathEffect = dash)

            // Crescent & stars
            drawRamadanCrescent(w * 0.31f, h * 0.26f, 9.dp.toPx(), maskColor = Color(0xFF082025))
            drawFourPointStar(w * 0.68f, h * 0.24f, 4.5.dp.toPx(), RamadanGoldLight)
            drawFourPointStar(w * 0.25f, h * 0.55f, 3.dp.toPx(), RamadanGold.copy(alpha = 0.8f))
            drawFourPointStar(w * 0.75f, h * 0.54f, 3.dp.toPx(), RamadanGold.copy(alpha = 0.8f))

            // 4 Large Swinging Glowing Lanterns with flickering flames!
            drawRamadanLantern(w * 0.095f, 0f, h * 0.20f, scale = 1.06f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 0.4f)
            drawRamadanLantern(w * 0.205f, 0f, h * 0.10f, scale = 0.78f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 1.9f)
            drawRamadanLantern(w * 0.795f, 0f, h * 0.10f, scale = 0.78f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 3.2f)
            drawRamadanLantern(w * 0.905f, 0f, h * 0.20f, scale = 1.06f, glowPulse = glowPulse, animSec = animSec, phaseOffset = 4.6f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 18.dp, start = 52.dp, end = 52.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Centered App Badge
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(RamadanCardElevated)
                    .border(1.6.dp, RamadanGold, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 24.sp
                ),
                color = RamadanGoldLight,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = RamadanTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Glowing Golden Circular Counter Ring matching Reference Image 3 (33317.jpg):
 * Progressive golden ring that fills smoothly as the user taps, with ornate top crown
 * and soft golden glow + checkmark upon completion.
 */
@Composable
fun RamadanCircularCounterRing(
    count: Int,
    target: Int,
    topLabel: String,
    bottomLabel: String,
    circleSize: Dp = 156.dp,
    onTap: () -> Unit
) {
    val safeTarget = target.coerceAtLeast(1)
    val isDone = count >= safeTarget
    val progress = (count.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .size(circleSize)
            .clip(CircleShape)
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 10.dp.toPx()

            // Outer golden halo (intensifies on completion)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        RamadanGoldLight.copy(alpha = if (isDone) 0.42f else 0.16f),
                        RamadanGold.copy(alpha = if (isDone) 0.22f else 0.06f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius + 10.dp.toPx()
                ),
                radius = radius + 10.dp.toPx(),
                center = center
            )

            // Deep emerald jewel interior
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF123C33), RamadanCardDark),
                    center = center,
                    radius = radius
                ),
                radius = radius,
                center = center
            )

            // Base golden track ring
            val arcRectTopLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = RamadanGold.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcRectTopLeft,
                size = arcSize,
                style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active glowing golden progress arc
            if (progress > 0f) {
                drawArc(
                    color = RamadanGold.copy(alpha = 0.30f),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcSize,
                    style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(RamadanGold, RamadanGoldLight, RamadanGold)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = arcRectTopLeft,
                    size = arcSize,
                    style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Small decorative golden crown dot at 12 o'clock
            drawCircle(
                color = RamadanGoldLight,
                radius = 3.5.dp.toPx(),
                center = Offset(center.x, center.y - radius - 2.dp.toPx())
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = if (isDone) RamadanGoldLight else RamadanTextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count / $safeTarget",
                fontFamily = FontFamily.Monospace,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = RamadanGoldLight
            )
            Spacer(modifier = Modifier.height(3.dp))
            if (isDone) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(RamadanGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = RamadanBgTop,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Text(
                    text = bottomLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = RamadanGold.copy(alpha = 0.85f)
                )
            }
        }
    }
}
