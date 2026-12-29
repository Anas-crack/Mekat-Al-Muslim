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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.muslimtimekeeper.app.ui.compose.theme.EidBorderSoft
import com.muslimtimekeeper.app.ui.compose.theme.EidCardWhite
import com.muslimtimekeeper.app.ui.compose.theme.EidCoralLight
import com.muslimtimekeeper.app.ui.compose.theme.EidCoralPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidCreamBg
import com.muslimtimekeeper.app.ui.compose.theme.EidMintLight
import com.muslimtimekeeper.app.ui.compose.theme.EidMintPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidPeachPastel
import com.muslimtimekeeper.app.ui.compose.theme.EidSkyLight
import com.muslimtimekeeper.app.ui.compose.theme.EidSkyPastel
import com.muslimtimekeeper.app.ui.compose.theme.EidTextPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidTextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val EidBuntingColors = listOf(
    Color(0xFFF28482), // Pastel Coral Pink
    Color(0xFFF6BD60), // Soft Apricot Yellow
    Color(0xFF84D2C5), // Soft Mint
    Color(0xFF8ECAE6), // Pastel Sky
    Color(0xFFF4A261)  // Warm Peach
)

/**
 * Wall-clock 60fps animation timer (immune to Android Animator Duration Scale = 0x!).
 */
@Composable
private fun rememberWallClockSeconds(): Float {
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
 * Draws an animated curved festive bunting garland whose flags gently sway in the breeze.
 */
fun DrawScope.drawEidBunting(
    start: Offset,
    control: Offset,
    end: Offset,
    flagCount: Int = 6,
    flagSize: Float = 16f,
    animSec: Float = 0f,
    phaseOffset: Float = 0f
) {
    val sagOsc = sin(animSec * 2.1f + phaseOffset) * 3.5f
    val animControl = Offset(control.x, control.y + sagOsc)

    val stringPath = Path().apply {
        moveTo(start.x, start.y)
        quadraticBezierTo(animControl.x, animControl.y, end.x, end.y)
    }
    drawPath(stringPath, color = Color(0xFF8FA8A4), style = Stroke(width = 1.5f))

    for (i in 0 until flagCount) {
        val t0 = (i + 0.10f) / flagCount.toFloat()
        val t1 = (i + 0.90f) / flagCount.toFloat()
        val tm = (t0 + t1) / 2f

        fun quadPt(t: Float): Offset {
            val u = 1f - t
            return Offset(
                u * u * start.x + 2f * u * t * animControl.x + t * t * end.x,
                u * u * start.y + 2f * u * t * animControl.y + t * t * end.y
            )
        }

        val p0 = quadPt(t0)
        val p1 = quadPt(t1)
        val pm = quadPt(tm)
        val flutterX = sin(animSec * 3.4f + i * 0.9f + phaseOffset) * (flagSize * 0.24f)
        val flutterY = cos(animSec * 2.6f + i * 0.7f + phaseOffset) * (flagSize * 0.08f)
        val tip = Offset(pm.x + flutterX, pm.y + flagSize + flutterY)

        val tri = Path().apply {
            moveTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
            lineTo(tip.x, tip.y)
            close()
        }
        drawPath(tri, color = EidBuntingColors[i % EidBuntingColors.size])
        drawPath(tri, color = Color.White.copy(alpha = 0.25f), style = Stroke(width = 0.7f))
    }
}

/**
 * Draws a floating pastel Eid balloon with glossy highlight and animated wavy string.
 */
fun DrawScope.drawEidBalloon(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    stringLen: Float = 38f,
    animSec: Float = 0f,
    seed: Float = 0f
) {
    val tailWave = sin(animSec * 3.0f + seed) * (radius * 0.32f)
    val str = Path().apply {
        moveTo(cx, cy + radius * 1.15f)
        cubicTo(
            cx - radius * 0.35f + tailWave, cy + radius * 1.15f + stringLen * 0.35f,
            cx + radius * 0.35f - tailWave, cy + radius * 1.15f + stringLen * 0.70f,
            cx + tailWave * 0.7f, cy + radius * 1.15f + stringLen
        )
    }
    drawPath(str, color = Color(0xFF94ABA8), style = Stroke(width = 1.3f, cap = StrokeCap.Round))

    // Balloon knot
    val knot = Path().apply {
        moveTo(cx, cy + radius * 1.04f)
        lineTo(cx - radius * 0.18f, cy + radius * 1.22f)
        lineTo(cx + radius * 0.18f, cy + radius * 1.22f)
        close()
    }
    drawPath(knot, color = color)

    // Balloon oval body
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.60f), color, color.copy(alpha = 0.90f)),
            center = Offset(cx - radius * 0.28f, cy - radius * 0.30f),
            radius = (radius * 1.35f).coerceAtLeast(1f)
        ),
        topLeft = Offset(cx - radius * 0.88f, cy - radius * 1.08f),
        size = Size(radius * 1.76f, radius * 2.16f)
    )
    // Specular shine
    drawOval(
        color = Color.White.copy(alpha = 0.62f),
        topLeft = Offset(cx - radius * 0.52f, cy - radius * 0.68f),
        size = Size(radius * 0.28f, radius * 0.52f)
    )
}

/**
 * Draws an animated nighttime firework rocket + radial starburst explosion.
 */
private fun DrawScope.drawEidFirework(
    cx: Float,
    cy: Float,
    maxRadius: Float,
    cycleProgress: Float, // 0f..1f
    primaryColor: Color,
    secondaryColor: Color,
    rayCount: Int = 14
) {
    if (cycleProgress < 0.22f) {
        // Ascending glowing rocket trail
        val t = cycleProgress / 0.22f
        val startY = cy + maxRadius * 2.1f
        val curY = startY + (cy - startY) * t
        val tailY = curY + maxRadius * 0.45f
        drawLine(
            brush = Brush.verticalGradient(listOf(Color.White, primaryColor, Color.Transparent), startY = curY, endY = tailY),
            start = Offset(cx, curY),
            end = Offset(cx, tailY),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(Color.White, 2.8.dp.toPx(), Offset(cx, curY))
    } else {
        // Radial starburst + gravity-falling embers
        val bt = ((cycleProgress - 0.22f) / 0.78f).coerceIn(0f, 1f)
        val easeOut = 1f - (1f - bt) * (1f - bt)
        val alpha = (1f - bt * bt).coerceIn(0f, 1f)
        val curR = maxRadius * easeOut
        val gravityY = bt * bt * maxRadius * 0.36f

        // Center flash at burst start
        if (bt < 0.25f) {
            val flashAlpha = ((1f - bt / 0.25f) * 0.85f).coerceIn(0f, 1f)
            val flashR = (maxRadius * 0.55f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = flashAlpha), primaryColor.copy(alpha = (flashAlpha * 0.5f).coerceIn(0f, 1f)), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = flashR
                ),
                radius = flashR,
                center = Offset(cx, cy)
            )
        }

        // Outer & inner spark rays
        for (i in 0 until rayCount) {
            val angle = (i * (360.0 / rayCount)) * PI / 180.0
            val cosA = cos(angle).toFloat()
            val sinA = sin(angle).toFloat()
            val pOuter = Offset(cx + cosA * curR, cy + sinA * curR + gravityY)
            val pInner = Offset(cx + cosA * curR * 0.48f, cy + sinA * curR * 0.48f + gravityY * 0.6f)
            val sparkCol = if (i % 2 == 0) primaryColor else secondaryColor

            drawLine(
                color = sparkCol.copy(alpha = alpha * 0.90f),
                start = pInner,
                end = pOuter,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha),
                radius = 2.2.dp.toPx(),
                center = pOuter
            )

            // Secondary inner ring embers
            val pMid = Offset(cx + cosA * curR * 0.62f, cy + sinA * curR * 0.62f + gravityY * 0.85f)
            drawCircle(
                color = secondaryColor.copy(alpha = alpha * 0.85f),
                radius = 1.6.dp.toPx(),
                center = pMid
            )
        }
    }
}

/**
 * Draws a cute flat-vector plate of powdered-sugar Eid Kahk & biscuits.
 */
fun DrawScope.drawEidKahkPlate(cx: Float, cy: Float, scale: Float = 1f) {
    val w = 54f * scale
    val h = 22f * scale
    drawOval(
        color = Color(0xFF9EB4B8).copy(alpha = 0.24f),
        topLeft = Offset(cx - w * 0.95f, cy + h * 0.30f),
        size = Size(w * 1.9f, h * 0.95f)
    )
    drawOval(
        color = Color.White,
        topLeft = Offset(cx - w, cy),
        size = Size(w * 2f, h)
    )
    drawOval(
        color = Color(0xFFB7D2DB),
        topLeft = Offset(cx - w, cy),
        size = Size(w * 2f, h),
        style = Stroke(width = 1.6f * scale)
    )

    fun drawKahk(kx: Float, ky: Float, kr: Float) {
        drawOval(
            color = Color(0xFFE3B778),
            topLeft = Offset(kx - kr, ky - kr * 0.72f),
            size = Size(kr * 2f, kr * 1.44f)
        )
        drawOval(
            color = Color(0xFFC6924E),
            topLeft = Offset(kx - kr, ky - kr * 0.72f),
            size = Size(kr * 2f, kr * 1.44f),
            style = Stroke(width = 1.2f * scale)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.88f),
            topLeft = Offset(kx - kr * 0.72f, ky - kr * 0.55f),
            size = Size(kr * 1.44f, kr * 0.82f)
        )
    }

    drawKahk(cx - 20f * scale, cy - 3f * scale, 13f * scale)
    drawKahk(cx + 18f * scale, cy - 4f * scale, 12.5f * scale)
    drawKahk(cx - 2f * scale, cy - 10f * scale, 14f * scale)
    drawKahk(cx - 12f * scale, cy + 5f * scale, 13f * scale)

    val bx = cx + 10f * scale
    val by = cy + 1f * scale
    drawRoundRect(
        color = Color(0xFFF0C67F),
        topLeft = Offset(bx, by),
        size = Size(24f * scale, 13f * scale),
        cornerRadius = CornerRadius(3f * scale, 3f * scale)
    )
    drawRoundRect(
        color = Color(0xFFC58F46),
        topLeft = Offset(bx, by),
        size = Size(24f * scale, 13f * scale),
        cornerRadius = CornerRadius(3f * scale, 3f * scale),
        style = Stroke(width = 1.1f * scale)
    )
    for (r in 1..3) {
        drawLine(
            color = Color(0xFFD5A157),
            start = Offset(bx + 3f * scale, by + r * 3.2f * scale),
            end = Offset(bx + 21f * scale, by + r * 3.2f * scale),
            strokeWidth = 1f * scale
        )
    }
}

/**
 * Draws a cute flat-vector Eid Teapot & Steaming Mint Teacup.
 */
fun DrawScope.drawEidTeapotAndCup(cx: Float, cy: Float, scale: Float = 1f) {
    val tx = cx + 12f * scale
    val ty = cy - 4f * scale
    drawCircle(color = Color(0xFFFBE7D6), radius = 16f * scale, center = Offset(tx, ty))
    drawCircle(color = Color(0xFFC79573), radius = 16f * scale, center = Offset(tx, ty), style = Stroke(width = 1.4f * scale))
    drawOval(color = Color(0xFFF4A261), topLeft = Offset(tx - 8f * scale, ty - 18f * scale), size = Size(16f * scale, 5f * scale))
    drawCircle(color = Color(0xFFC79573), radius = 3f * scale, center = Offset(tx, ty - 20f * scale))
    drawArc(
        color = Color(0xFFC79573),
        startAngle = -70f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(tx + 10f * scale, ty - 9f * scale),
        size = Size(12f * scale, 18f * scale),
        style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
    )
    val spout = Path().apply {
        moveTo(tx - 15f * scale, ty + 2f * scale)
        quadraticBezierTo(tx - 24f * scale, ty - 2f * scale, tx - 26f * scale, ty - 10f * scale)
    }
    drawPath(spout, color = Color(0xFFC79573), style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round))

    val ux = cx - 18f * scale
    val uy = cy + 12f * scale
    drawArc(
        color = Color(0xFFA7DCD2),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(ux - 12f * scale, uy - 10f * scale),
        size = Size(24f * scale, 22f * scale)
    )
    drawOval(color = Color(0xFFD99546), topLeft = Offset(ux - 11f * scale, uy - 2f * scale), size = Size(22f * scale, 6f * scale))
    drawArc(
        color = Color(0xFF4B8E85),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(ux - 12f * scale, uy - 10f * scale),
        size = Size(24f * scale, 22f * scale),
        style = Stroke(width = 1.4f * scale)
    )
    for (s in -1..1) {
        drawLine(
            color = Color(0xFF9EB4B8).copy(alpha = 0.65f),
            start = Offset(ux + s * 4.5f * scale, uy - 6f * scale),
            end = Offset(ux + s * 4.5f * scale + 1.5f * scale, uy - 14f * scale),
            strokeWidth = 1.3f * scale,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Animated Home Top Header (33657.jpg):
 * - Swaying colorful bunting garlands + continuously rising & swaying pastel balloons!
 * - App logo & "ميقات المسلم" on right + "عيد فطر سعيد" + Hijri date + Kahk plate
 */
@Composable
fun EidHomeTopHeader(
    hijriDate: String,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
    val animSec = rememberWallClockSeconds()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EidSkyLight, Color(0xFFF3F8FB), EidCreamBg)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Animated swaying colorful bunting garlands
            drawEidBunting(
                Offset(0f, h * 0.30f), Offset(w * 0.22f, h * 0.44f), Offset(w * 0.42f, h * 0.20f),
                flagCount = 5, flagSize = 14.dp.toPx(), animSec = animSec, phaseOffset = 0f
            )
            drawEidBunting(
                Offset(w * 0.58f, h * 0.20f), Offset(w * 0.78f, h * 0.44f), Offset(w, h * 0.30f),
                flagCount = 5, flagSize = 14.dp.toPx(), animSec = animSec, phaseOffset = 1.6f
            )

            // Continuously rising & gently swaying pastel balloons!
            val balloons = listOf(
                Triple(0.13f, 0.00f, Color(0xFFF28482)),
                Triple(0.06f, 0.42f, Color(0xFF8ECAE6)),
                Triple(0.87f, 0.20f, Color(0xFFF6BD60)),
                Triple(0.93f, 0.68f, Color(0xFF84D2C5))
            )
            balloons.forEachIndexed { idx, (baseX, phase, col) ->
                val cycle = ((animSec * 0.14f + phase) % 1f)
                val by = h * (1.15f - cycle * 1.45f)
                val bx = w * baseX + sin(animSec * 1.8f + idx * 1.7f) * 9.dp.toPx()
                drawEidBalloon(bx, by, (12f + (idx % 2) * 2f).dp.toPx(), col, stringLen = 26.dp.toPx(), animSec = animSec, seed = idx * 1.3f)
            }

            // Twinkling confetti dots
            val sparkle = (0.55f + 0.45f * sin(animSec * 3.5f)).coerceIn(0.05f, 1f)
            drawCircle(EidCoralPrimary.copy(alpha = sparkle), 2.5.dp.toPx(), Offset(w * 0.28f, h * 0.26f))
            drawCircle(EidMintPrimary.copy(alpha = (1f - sparkle * 0.4f).coerceIn(0.05f, 1f)), 2.5.dp.toPx(), Offset(w * 0.70f, h * 0.24f))
            drawCircle(Color(0xFFF6BD60).copy(alpha = sparkle), 2.2.dp.toPx(), Offset(w * 0.48f, h * 0.34f))

            // Cute Kahk & Biscuits plate
            drawEidKahkPlate(w * 0.24f, h * 0.76f, scale = 0.74.dp.toPx() * 1.15f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(EidCardWhite)
                        .border(1.3.dp, EidCoralPrimary.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.app_logo),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isAr) "ميقات المسلم" else "Miqat Al-Muslim",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp
                    ),
                    color = EidTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 90.dp, start = 16.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (isAr) "عيد فطر سعيد" else "Eid Mubarak",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp
                    ),
                    color = EidTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = hijriDate,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    color = EidTextSecondary
                )
            }
        }
    }
}

/**
 * Animated Eid Hero Card (33657.jpg):
 * - Swaying corner bunting flags & twinkling confetti sparkles!
 * - Mint Teal #2A9D8F card + clean white circular countdown ring + live Takbeerat pill
 */
@Composable
fun EidHeroCountdownCard(
    titleLabel: String,
    subtitleLabel: String,
    countdownHms: String,
    remainingReadable: String,
    progressFraction: Float,
    nextExactTime: String,
    isAr: Boolean,
    isTakbeeratPlaying: Boolean = false,
    isTakbeeratLoading: Boolean = false,
    onCardClick: () -> Unit,
    onTakbeeratClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animSec = rememberWallClockSeconds()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(24.dp), ambientColor = EidMintPrimary.copy(alpha = 0.25f))
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF289688), EidMintPrimary, Color(0xFF258E81))
                )
            )
            .clickable { onCardClick() }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Subtle Islamic rosette watermark in left & right edges
            drawCircle(Color.White.copy(alpha = 0.06f), 46.dp.toPx(), Offset(0f, h * 0.45f), style = Stroke(12.dp.toPx()))
            drawCircle(Color.White.copy(alpha = 0.06f), 46.dp.toPx(), Offset(w, h * 0.45f), style = Stroke(12.dp.toPx()))

            // Animated swaying bunting in top corners!
            drawEidBunting(
                Offset(0f, 36.dp.toPx()), Offset(w * 0.16f, 24.dp.toPx()), Offset(w * 0.34f, 0f),
                flagCount = 4, flagSize = 13.dp.toPx(), animSec = animSec, phaseOffset = 0.3f
            )
            drawEidBunting(
                Offset(w * 0.66f, 0f), Offset(w * 0.84f, 24.dp.toPx()), Offset(w, 36.dp.toPx()),
                flagCount = 4, flagSize = 13.dp.toPx(), animSec = animSec, phaseOffset = 2.0f
            )

            // Gently drifting confetti sparkles
            val driftY = sin(animSec * 2.2f) * 4.dp.toPx()
            val pulse = (0.55f + 0.45f * sin(animSec * 3.8f)).coerceIn(0.05f, 1f)
            drawCircle(Color(0xFFF6BD60).copy(alpha = pulse), 2.8.dp.toPx(), Offset(w * 0.14f, h * 0.60f + driftY))
            drawCircle(Color(0xFF8ECAE6).copy(alpha = (1f - pulse * 0.35f).coerceIn(0.05f, 1f)), 2.8.dp.toPx(), Offset(w * 0.86f, h * 0.56f - driftY))
            drawCircle(Color(0xFFF28482).copy(alpha = pulse), 2.5.dp.toPx(), Offset(w * 0.22f, h * 0.28f - driftY * 0.6f))
            drawCircle(Color(0xFFF6BD60).copy(alpha = (1f - pulse * 0.35f).coerceIn(0.05f, 1f)), 2.5.dp.toPx(), Offset(w * 0.78f, h * 0.26f + driftY * 0.6f))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = titleLabel,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 23.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.size(166.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 9.dp.toPx()
                    val r = size.minDimension / 2f - strokeW
                    val topLeft = Offset(size.width / 2f - r, size.height / 2f - r)
                    val arcSize = Size(r * 2f, r * 2f)

                    drawArc(
                        color = Color.White.copy(alpha = 0.24f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.White,
                        startAngle = -90f,
                        sweepAngle = (progressFraction.coerceIn(0.06f, 1f)) * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = countdownHms,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        letterSpacing = 1.sp
                    )
                    if (remainingReadable.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = remainingReadable,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = Color.White.copy(alpha = 0.90f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.20f)
                ) {
                    Text(
                        text = if (isAr) "موعد الصلاة: $nextExactTime" else "Prayer: $nextExactTime",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onTakbeeratClick() }
                ) {
                    Text(
                        text = when {
                            isTakbeeratLoading -> if (isAr) "جاري التحميل..." else "Loading..."
                            isTakbeeratPlaying -> if (isAr) "إيقاف التكبيرات ⏹️" else "Stop Takbeerat ⏹️"
                            else -> if (isAr) "تشغيل التكبيرات 🔊" else "Play Takbeerat 🔊"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

/**
 * Five Prayers Row matching Reference Image 1 (33657.jpg).
 */
@Composable
fun EidPrayerStripRow(
    prayers: List<Triple<String, String, Boolean>>,
    onOpenPrayerTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        prayers.forEach { (pName, pTime, isNext) ->
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onOpenPrayerTab() },
                shape = RoundedCornerShape(16.dp),
                color = if (isNext) EidCoralPrimary else EidCardWhite,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isNext) EidCoralPrimary else EidCoralPrimary.copy(alpha = 0.30f)
                ),
                shadowElevation = if (isNext) 4.dp else 1.dp
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 11.dp, horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = pName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        ),
                        color = if (isNext) Color.White else EidTextPrimary,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = pTime,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp
                        ),
                        color = if (isNext) Color.White.copy(alpha = 0.95f) else EidTextSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Real Interactive Eid Takbeerat Audio Card on Home Screen.
 */
@Composable
fun EidTakbeeratPromoCard(
    isAr: Boolean,
    isPlaying: Boolean,
    isLoading: Boolean,
    isCached: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        color = if (isPlaying) EidMintLight else EidCardWhite,
        border = BorderStroke(
            width = if (isPlaying) 1.6.dp else 1.3.dp,
            color = if (isPlaying) EidMintPrimary else EidCoralPrimary.copy(alpha = 0.45f)
        ),
        shadowElevation = if (isPlaying) 4.dp else 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isAr) "تكبيرات العيد المبارك 🔊" else "Eid Takbeerat Audio 🔊",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp
                    ),
                    color = EidTextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = when {
                        isLoading -> if (isAr) "جاري تحميل صوت تكبيرات العيد (يُحفظ للاستماع بدون إنترنت)..." else "Downloading Eid Takbeerat (cached offline)..."
                        isPlaying -> if (isAr) "التكبيرات تعمل الآن بصوت عذب • اضغط للإيقاف" else "Playing melodious Eid Takbeerat • Tap to stop"
                        isCached -> if (isAr) "جاهز بدون إنترنت • اضغط للاستماع لتكبيرات العيد" else "Ready offline • Tap to play Eid Takbeerat"
                        else -> if (isAr) "اضغط لتحميل وتشغيل صوت تكبيرات العيد مع العائلة" else "Tap to download & play Eid Takbeerat"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPlaying) EidMintPrimary else EidTextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (isPlaying) listOf(EidMintPrimary, Color(0xFF1E7E73))
                            else listOf(EidCoralPrimary, EidMintPrimary)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

/**
 * Grand Architectural Eid Mosque Dynamic Header (v5.7.2 — faithful to 33658.jpg!):
 * - Real 60fps wall-clock animation (immune to Android Animator Scale = 0x!)
 * - DAYTIME (Dhuhr, Asr, Maghrib): Pastel balloons continuously flying upward, drifting clouds, flapping doves, swaying bunting!
 * - NIGHTTIME (Fajr, Isha): Dazzling multi-burst animated Eid Fireworks launching & exploding in the starry night sky + warm golden-lit mosque arches!
 * - ARCHITECTURAL MOSQUE: Full-width layered white palace mosque with perspective-tiled courtyard, arched side colonnades,
 *   crenellated parapets, windowed dome drums, 5 shaded onion domes, 2 multi-balcony octagonal minarets, monumental recessed central iwan, and 4 lush palm trees!
 */
@Composable
fun EidMosqueDynamicHeader(
    phaseKey: String,
    isAr: Boolean,
    hijriDate: String,
    cityName: String,
    modifier: Modifier = Modifier
) {
    val animSec = rememberWallClockSeconds()
    val isNightPhase = phaseKey.equals("Isha", ignoreCase = true) || phaseKey.equals("Fajr", ignoreCase = true)
    val isSunset = phaseKey.equals("Maghrib", ignoreCase = true)

    val targetTop = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF1A2D50)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFFBEE3F8)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFFCDE5F7)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFFE69A8D)
        else -> Color(0xFF0E1D38) // Deep festive Isha sky so fireworks pop brilliantly!
    }
    val targetMid = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF39567E)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFFE3F2FA)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFFF6E2C8)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFFF6BE9A)
        else -> Color(0xFF1D3557)
    }
    val targetBottom = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF8C7A8A)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFFFDEBD0)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFFFCE1B6)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFFFDE5B4)
        else -> Color(0xFF2B4C73)
    }
    val skyTop by animateColorAsState(targetTop, tween(650), label = "eidSkyTop")
    val skyMid by animateColorAsState(targetMid, tween(650), label = "eidSkyMid")
    val skyBottom by animateColorAsState(targetBottom, tween(650), label = "eidSkyBottom")

    val celestialYFrac by animateFloatAsState(
        targetValue = when {
            phaseKey.equals("Fajr", ignoreCase = true) -> 0.34f
            phaseKey.equals("Dhuhr", ignoreCase = true) -> 0.22f
            phaseKey.equals("Asr", ignoreCase = true) -> 0.28f
            phaseKey.equals("Maghrib", ignoreCase = true) -> 0.42f
            else -> 0.22f
        },
        animationSpec = tween(650),
        label = "eidCelestialY"
    )
    val celestialXFrac by animateFloatAsState(
        targetValue = when {
            phaseKey.equals("Fajr", ignoreCase = true) -> 0.20f
            phaseKey.equals("Dhuhr", ignoreCase = true) -> 0.50f
            phaseKey.equals("Asr", ignoreCase = true) -> 0.74f
            phaseKey.equals("Maghrib", ignoreCase = true) -> 0.78f
            else -> 0.20f
        },
        animationSpec = tween(650),
        label = "eidCelestialX"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(292.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(skyTop, skyMid, skyBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. SKY ELEMENTS: Night Fireworks & Stars OR Daytime Drifting Clouds, Sun, Flying Balloons & Doves
            val celX = w * celestialXFrac
            val celY = h * celestialYFrac

            if (isNightPhase) {
                // Twinkling stars
                val stars = listOf(
                    Triple(0.10f, 0.14f, 2.2f), Triple(0.28f, 0.10f, 1.8f), Triple(0.42f, 0.24f, 2.0f),
                    Triple(0.62f, 0.12f, 2.4f), Triple(0.76f, 0.16f, 1.9f), Triple(0.89f, 0.12f, 2.2f),
                    Triple(0.15f, 0.30f, 1.8f), Triple(0.84f, 0.31f, 2.1f)
                )
                stars.forEachIndexed { i, (sx, sy, sr) ->
                    val tw = (0.45f + 0.55f * sin(animSec * 3.2f + i * 1.4f)).coerceIn(0.05f, 1f)
                    drawCircle(Color(0xFFFFF8DC).copy(alpha = tw), sr.dp.toPx(), Offset(w * sx, h * sy))
                }

                // Glowing Crescent
                drawRamadanCrescent(celX, celY, 13.dp.toPx(), maskColor = skyTop)

                // DAZZLING ANIMATED EID FIREWORKS AT NIGHT (4 staggered bursts across the sky!)
                val f1 = (animSec * 0.42f) % 1f
                val f2 = (animSec * 0.42f + 0.28f) % 1f
                val f3 = (animSec * 0.42f + 0.56f) % 1f
                val f4 = (animSec * 0.42f + 0.80f) % 1f
                drawEidFirework(w * 0.18f, h * 0.24f, 34.dp.toPx(), f1, Color(0xFFFFD166), Color(0xFFF28482), 14)
                drawEidFirework(w * 0.80f, h * 0.22f, 38.dp.toPx(), f2, Color(0xFF72EFDD), Color(0xFFFFF3B0), 16)
                drawEidFirework(w * 0.38f, h * 0.34f, 30.dp.toPx(), f3, Color(0xFFF4A261), Color(0xFFFFFFFF), 12)
                drawEidFirework(w * 0.66f, h * 0.32f, 32.dp.toPx(), f4, Color(0xFFFF8FAB), Color(0xFF8ECAE6), 14)
            } else {
                // Soft Sunlight Glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF8DC).copy(alpha = 0.85f), Color(0xFFFDEBD0).copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(celX, celY),
                        radius = 40.dp.toPx()
                    ),
                    radius = 40.dp.toPx(),
                    center = Offset(celX, celY)
                )
                drawCircle(if (isSunset) Color(0xFFFFCC80) else Color(0xFFFFF5CC), 13.dp.toPx(), Offset(celX, celY))

                // Soft Drifting Pastel Clouds
                fun drawSoftCloud(baseX: Float, speed: Float, cy: Float, sc: Float) {
                    val cx = ((baseX + animSec * speed) % 1.35f - 0.17f) * w
                    val col = Color.White.copy(alpha = if (isSunset) 0.45f else 0.72f)
                    drawOval(col, Offset(cx - 26f * sc, cy - 8f * sc), Size(52f * sc, 18f * sc))
                    drawCircle(col, 13f * sc, Offset(cx - 10f * sc, cy - 8f * sc))
                    drawCircle(col, 15f * sc, Offset(cx + 6f * sc, cy - 10f * sc))
                }
                drawSoftCloud(0.15f, 0.018f, h * 0.38f, 1.15f)
                drawSoftCloud(0.65f, 0.013f, h * 0.34f, 1.30f)
                drawSoftCloud(0.40f, 0.015f, h * 0.46f, 0.95f)

                // Graceful Flapping White Doves
                for (d in 0..2) {
                    val dx = ((0.18f + d * 0.24f + animSec * (0.045f + d * 0.006f)) % 1.25f - 0.12f) * w
                    val dy = h * (0.36f + d * 0.05f) + sin(animSec * 3.5f + d * 2f) * 4.dp.toPx()
                    val wing = sin(animSec * 9.0f + d * 2.1f) * 5.dp.toPx()
                    val dove = Path().apply {
                        moveTo(dx - 8.dp.toPx(), dy - wing)
                        quadraticBezierTo(dx - 3.dp.toPx(), dy - 4.dp.toPx(), dx, dy)
                        quadraticBezierTo(dx + 3.dp.toPx(), dy - 4.dp.toPx(), dx + 8.dp.toPx(), dy - wing)
                    }
                    drawPath(dove, color = Color.White.copy(alpha = 0.92f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                }

                // 6 CONTINUOUSLY FLYING PASTEL BALLOONS RISING INTO THE SKY!
                val dayBalloons = listOf(
                    Triple(0.10f, 0.05f, Color(0xFFF28482)),
                    Triple(0.19f, 0.55f, Color(0xFF84D2C5)),
                    Triple(0.32f, 0.28f, Color(0xFF8ECAE6)),
                    Triple(0.69f, 0.72f, Color(0xFFF6BD60)),
                    Triple(0.82f, 0.18f, Color(0xFFF4A261)),
                    Triple(0.90f, 0.62f, Color(0xFFF28482))
                )
                dayBalloons.forEachIndexed { idx, (bxFrac, phase, col) ->
                    val rise = (animSec * 0.11f + phase) % 1f
                    val by = h * (0.72f - rise * 0.92f)
                    val bx = w * bxFrac + sin(animSec * 1.9f + idx * 1.4f) * 10.dp.toPx()
                    drawEidBalloon(bx, by, (10.5f + (idx % 3) * 1.2f).dp.toPx(), col, stringLen = 24.dp.toPx(), animSec = animSec, seed = idx * 1.5f)
                }
            }

            // 2. PERSPECTIVE SUNLIT COURTYARD FLOOR (bottom 15%)
            val courtY = h * 0.85f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isNightPhase) listOf(Color(0xFF283E58), Color(0xFF1A2A40))
                    else listOf(Color(0xFFFAF1E2), Color(0xFFEFD9BE)),
                    startY = courtY,
                    endY = h
                ),
                topLeft = Offset(0f, courtY),
                size = Size(w, h - courtY)
            )
            // Perspective courtyard tile lines
            val tileLineCol = if (isNightPhase) Color(0xFF476484).copy(alpha = 0.45f) else Color(0xFFD5BE9F).copy(alpha = 0.60f)
            drawLine(tileLineCol, Offset(0f, courtY + 12.dp.toPx()), Offset(w, courtY + 12.dp.toPx()), 1.dp.toPx())
            drawLine(tileLineCol, Offset(0f, courtY + 26.dp.toPx()), Offset(w, courtY + 26.dp.toPx()), 1.dp.toPx())
            for (t in -3..3) {
                drawLine(tileLineCol, Offset(w * 0.5f + t * w * 0.11f, courtY), Offset(w * 0.5f + t * w * 0.21f, h), 1.dp.toPx())
            }

            // 3. GRAND MULTI-LAYERED ARCHITECTURAL WHITE MOSQUE (faithful to 33658.jpg!)
            val wallMain = if (isNightPhase) Color(0xFFD9E4F0) else Color(0xFFFFFDF8)
            val wallWarm = if (isNightPhase) Color(0xFFB8CBE0) else Color(0xFFF3E7D5)
            val wallDeep = if (isNightPhase) Color(0xFF8EA8C4) else Color(0xFFE3D2BA)
            val lineCol = if (isNightPhase) Color(0xFF5D7694) else Color(0xFFB8A084)
            val archShadow = if (isNightPhase) Color(0xFF334E6E) else Color(0xFF9F8871)
            val archInnerGlow = if (isNightPhase) Color(0xFFFFE082) else Color(0xFFC5AF95)
            val goldAccent = Color(0xFFD4AF37)

            val wingRoofY = h * 0.69f
            val iwanRoofY = h * 0.63f

            // Helper: Architectural Onion Dome seated on a windowed cylindrical drum
            fun drawArchitecturalDome(cxD: Float, radius: Float, drumBottomY: Float, isGrand: Boolean = false) {
                val drumH = radius * 0.34f
                val drumTopY = drumBottomY - drumH
                // Drum base
                drawRect(
                    brush = Brush.horizontalGradient(listOf(wallWarm, wallMain, wallDeep), startX = cxD - radius * 0.90f, endX = cxD + radius * 0.90f),
                    topLeft = Offset(cxD - radius * 0.90f, drumTopY),
                    size = Size(radius * 1.80f, drumH)
                )
                drawRect(lineCol, Offset(cxD - radius * 0.90f, drumTopY), Size(radius * 1.80f, drumH), style = Stroke(1.dp.toPx()))
                // Tiny arched windows around drum
                val winCount = if (isGrand) 7 else 5
                for (wi in 0 until winCount) {
                    val frac = (wi + 0.5f) / winCount - 0.5f
                    val wx = cxD + frac * radius * 1.50f
                    drawRoundRect(
                        color = if (isNightPhase) Color(0xFFFFE082) else archShadow.copy(alpha = 0.7f),
                        topLeft = Offset(wx - 2.dp.toPx(), drumTopY + drumH * 0.25f),
                        size = Size(4.dp.toPx(), drumH * 0.55f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                }
                // Bulbous Pointed Dome
                val apexY = drumTopY - radius * 1.38f
                val domePath = Path().apply {
                    moveTo(cxD - radius, drumTopY)
                    cubicTo(cxD - radius * 1.12f, drumTopY - radius * 0.82f, cxD - radius * 0.34f, apexY + radius * 0.24f, cxD, apexY)
                    cubicTo(cxD + radius * 0.34f, apexY + radius * 0.24f, cxD + radius * 1.12f, drumTopY - radius * 0.82f, cxD + radius, drumTopY)
                    close()
                }
                drawPath(
                    domePath,
                    brush = Brush.radialGradient(
                        colors = listOf(wallMain, wallWarm, wallDeep),
                        center = Offset(cxD - radius * 0.30f, drumTopY - radius * 0.72f),
                        radius = (radius * 1.65f).coerceAtLeast(1f)
                    )
                )
                drawPath(domePath, color = lineCol, style = Stroke(1.1.dp.toPx()))

                // Golden Finial Spire & Mini Crescent
                val spireTop = apexY - (if (isGrand) 14.dp.toPx() else 9.dp.toPx())
                drawLine(goldAccent, Offset(cxD, spireTop), Offset(cxD, apexY), strokeWidth = 1.6.dp.toPx())
                drawCircle(goldAccent, if (isGrand) 3.dp.toPx() else 2.dp.toPx(), Offset(cxD, spireTop - 1.5.dp.toPx()))
            }

            // Helper: Multi-Tier Architectural Minaret with Dual Balconies & Windows
            fun drawGrandMinaret(mx: Float, topFrac: Float) {
                val mTop = h * topFrac
                val baseW = 10.5.dp.toPx()
                val shaftW = 7.5.dp.toPx()
                val balc1Y = mTop + 44.dp.toPx()
                val balc2Y = mTop + 22.dp.toPx()

                // Lower base plinth
                drawRect(
                    brush = Brush.horizontalGradient(listOf(wallWarm, wallMain, wallDeep), startX = mx - baseW, endX = mx + baseW),
                    topLeft = Offset(mx - baseW, balc1Y + 26.dp.toPx()),
                    size = Size(baseW * 2f, courtY - (balc1Y + 26.dp.toPx()))
                )
                drawRect(lineCol, Offset(mx - baseW, balc1Y + 26.dp.toPx()), Size(baseW * 2f, courtY - (balc1Y + 26.dp.toPx())), style = Stroke(1.dp.toPx()))

                // Main octagonal shaft
                drawRect(
                    brush = Brush.horizontalGradient(listOf(wallWarm, wallMain, wallDeep), startX = mx - shaftW, endX = mx + shaftW),
                    topLeft = Offset(mx - shaftW, mTop + 12.dp.toPx()),
                    size = Size(shaftW * 2f, courtY - (mTop + 12.dp.toPx()))
                )
                drawRect(lineCol, Offset(mx - shaftW, mTop + 12.dp.toPx()), Size(shaftW * 2f, courtY - (mTop + 12.dp.toPx())), style = Stroke(1.dp.toPx()))

                // Dual carved balconies
                listOf(balc1Y, balc2Y).forEach { by ->
                    drawRoundRect(
                        color = wallWarm,
                        topLeft = Offset(mx - shaftW * 1.48f, by),
                        size = Size(shaftW * 2.96f, 5.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    drawRoundRect(
                        color = lineCol,
                        topLeft = Offset(mx - shaftW * 1.48f, by),
                        size = Size(shaftW * 2.96f, 5.5.dp.toPx()),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                        style = Stroke(1.dp.toPx())
                    )
                }

                // Glowing arched lantern windows on minaret
                val winCol = if (isNightPhase) Color(0xFFFFE082) else archShadow
                drawRoundRect(winCol, Offset(mx - 2.3.dp.toPx(), balc2Y + 8.dp.toPx()), Size(4.6.dp.toPx(), 10.dp.toPx()), CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()))
                drawRoundRect(winCol, Offset(mx - 2.3.dp.toPx(), balc1Y + 9.dp.toPx()), Size(4.6.dp.toPx(), 11.dp.toPx()), CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()))

                // Top cupola & golden finial
                val cone = Path().apply {
                    moveTo(mx, mTop)
                    cubicTo(mx + shaftW * 0.45f, mTop + 4.dp.toPx(), mx + shaftW, mTop + 8.dp.toPx(), mx + shaftW, mTop + 13.dp.toPx())
                    lineTo(mx - shaftW, mTop + 13.dp.toPx())
                    cubicTo(mx - shaftW, mTop + 8.dp.toPx(), mx - shaftW * 0.45f, mTop + 4.dp.toPx(), mx, mTop)
                    close()
                }
                drawPath(cone, brush = Brush.horizontalGradient(listOf(wallMain, wallDeep), startX = mx - shaftW, endX = mx + shaftW))
                drawPath(cone, color = lineCol, style = Stroke(1.dp.toPx()))
                drawLine(goldAccent, Offset(mx, mTop - 8.dp.toPx()), Offset(mx, mTop), strokeWidth = 1.5.dp.toPx())
                drawCircle(goldAccent, 2.dp.toPx(), Offset(mx, mTop - 9.dp.toPx()))
            }

            // A. Distant domes & tall flanking minarets
            drawArchitecturalDome(w * 0.14f, 16.dp.toPx(), wingRoofY + 2.dp.toPx())
            drawArchitecturalDome(w * 0.86f, 16.dp.toPx(), wingRoofY + 2.dp.toPx())
            drawGrandMinaret(w * 0.21f, 0.30f)
            drawGrandMinaret(w * 0.79f, 0.30f)

            // B. Mid-tier side domes flanking the central dome
            drawArchitecturalDome(w * 0.34f, 22.dp.toPx(), wingRoofY)
            drawArchitecturalDome(w * 0.66f, 22.dp.toPx(), wingRoofY)

            // C. Grand Central Bulbous Dome rising behind the monumental portal
            drawArchitecturalDome(w * 0.50f, 36.dp.toPx(), iwanRoofY + 2.dp.toPx(), isGrand = true)

            // D. Swaying Festive Bunting draped between minarets and central dome!
            drawEidBunting(
                Offset(0f, h * 0.54f), Offset(w * 0.10f, h * 0.58f), Offset(w * 0.21f, h * 0.52f),
                flagCount = 5, flagSize = 8.dp.toPx(), animSec = animSec, phaseOffset = 0.0f
            )
            drawEidBunting(
                Offset(w * 0.21f, h * 0.52f), Offset(w * 0.36f, h * 0.61f), Offset(w * 0.50f, h * 0.54f),
                flagCount = 6, flagSize = 9.dp.toPx(), animSec = animSec, phaseOffset = 1.1f
            )
            drawEidBunting(
                Offset(w * 0.50f, h * 0.54f), Offset(w * 0.64f, h * 0.61f), Offset(w * 0.79f, h * 0.52f),
                flagCount = 6, flagSize = 9.dp.toPx(), animSec = animSec, phaseOffset = 2.2f
            )
            drawEidBunting(
                Offset(w * 0.79f, h * 0.52f), Offset(w * 0.90f, h * 0.58f), Offset(w, h * 0.54f),
                flagCount = 5, flagSize = 8.dp.toPx(), animSec = animSec, phaseOffset = 3.3f
            )

            // E. Full-Width Side Colonnade Wings with Pointed Arches & Crenellated Parapets
            drawRect(
                brush = Brush.verticalGradient(listOf(wallMain, wallWarm), startY = wingRoofY, endY = courtY),
                topLeft = Offset(0f, wingRoofY),
                size = Size(w, courtY - wingRoofY)
            )
            drawLine(lineCol, Offset(0f, wingRoofY), Offset(w, wingRoofY), 1.3.dp.toPx())
            // Subtle decorative roof merlons along wings
            var mxPos = 6.dp.toPx()
            while (mxPos < w - 6.dp.toPx()) {
                drawRect(wallMain, Offset(mxPos, wingRoofY - 3.dp.toPx()), Size(5.dp.toPx(), 3.dp.toPx()))
                mxPos += 9.dp.toPx()
            }

            // Helper: Deep Pointed Islamic Archway with Recessed Interior
            fun drawPointedPortal(cxA: Float, aw: Float, ah: Float, isGrandPortal: Boolean = false) {
                val outer = Path().apply {
                    moveTo(cxA - aw / 2f, courtY)
                    lineTo(cxA - aw / 2f, courtY - ah * 0.58f)
                    cubicTo(cxA - aw / 2f, courtY - ah * 0.88f, cxA - aw * 0.16f, courtY - ah * 0.96f, cxA, courtY - ah)
                    cubicTo(cxA + aw * 0.16f, courtY - ah * 0.96f, cxA + aw / 2f, courtY - ah * 0.88f, cxA + aw / 2f, courtY - ah * 0.58f)
                    lineTo(cxA + aw / 2f, courtY)
                    close()
                }
                drawPath(outer, color = archShadow)
                // Inner glowing/shaded recessed arch
                val iw = aw * 0.76f
                val ih = ah * 0.84f
                val inner = Path().apply {
                    moveTo(cxA - iw / 2f, courtY)
                    lineTo(cxA - iw / 2f, courtY - ih * 0.58f)
                    cubicTo(cxA - iw / 2f, courtY - ih * 0.88f, cxA - iw * 0.16f, courtY - ih * 0.96f, cxA, courtY - ih)
                    cubicTo(cxA + iw * 0.16f, courtY - ih * 0.96f, cxA + iw / 2f, courtY - ih * 0.88f, cxA + iw / 2f, courtY - ih * 0.58f)
                    lineTo(cxA + iw / 2f, courtY)
                    close()
                }
                drawPath(
                    inner,
                    brush = Brush.verticalGradient(
                        colors = if (isNightPhase) listOf(Color(0xFFFFF1A8), Color(0xFFE0A838), Color(0xFF9C6B18))
                        else listOf(archShadow, archInnerGlow),
                        startY = courtY - ih,
                        endY = courtY
                    )
                )
                if (isGrandPortal) {
                    drawPath(outer, color = lineCol, style = Stroke(1.3.dp.toPx()))
                }
            }

            // Side colonnade arches (left & right wings)
            val wingArches = listOf(0.06f, 0.13f, 0.20f, 0.27f, 0.73f, 0.80f, 0.87f, 0.94f)
            wingArches.forEach { frac ->
                drawPointedPortal(w * frac, 16.dp.toPx(), 28.dp.toPx())
            }

            // F. Foreground Monumental Central Iwan (Facade Block protruding proudly!)
            val iwanLeft = w * 0.34f
            val iwanW = w * 0.32f
            drawRect(
                brush = Brush.verticalGradient(listOf(wallMain, wallWarm), startY = iwanRoofY, endY = courtY),
                topLeft = Offset(iwanLeft, iwanRoofY),
                size = Size(iwanW, courtY - iwanRoofY)
            )
            drawRect(lineCol, Offset(iwanLeft, iwanRoofY), Size(iwanW, courtY - iwanRoofY), style = Stroke(1.3.dp.toPx()))
            // Stepped cornice & recessed frame panel on central facade
            drawRect(wallDeep.copy(alpha = 0.45f), Offset(iwanLeft + 5.dp.toPx(), iwanRoofY + 5.dp.toPx()), Size(iwanW - 10.dp.toPx(), 4.dp.toPx()))
            // Grand Central Portal + Two Flanking Portal Arches
            drawPointedPortal(w * 0.50f, 30.dp.toPx(), 46.dp.toPx(), isGrandPortal = true)
            drawPointedPortal(w * 0.40f, 13.dp.toPx(), 26.dp.toPx())
            drawPointedPortal(w * 0.60f, 13.dp.toPx(), 26.dp.toPx())

            // G. Lush Shaded Palm Trees (2 tall outer palms + 2 medium inner courtyard palms)
            fun drawLushPalm(px: Float, baseY: Float, trunkH: Float, frondScale: Float, lean: Float) {
                val top = Offset(px + lean, baseY - trunkH)
                val trunk = Path().apply {
                    moveTo(px - 3.dp.toPx() * frondScale, baseY)
                    quadraticBezierTo(px + lean * 0.4f, baseY - trunkH * 0.5f, top.x - 1.5.dp.toPx() * frondScale, top.y)
                    lineTo(top.x + 1.5.dp.toPx() * frondScale, top.y)
                    quadraticBezierTo(px + lean * 0.4f + 2.dp.toPx(), baseY - trunkH * 0.5f, px + 3.dp.toPx() * frondScale, baseY)
                    close()
                }
                drawPath(trunk, color = Color(0xFF9E7B56))

                val sway = sin(animSec * 1.6f + px * 0.02f) * 2.5f
                val angles = listOf(-160.0, -130.0, -95.0, -55.0, -20.0, 18.0, 162.0)
                angles.forEachIndexed { idx, deg ->
                    val rad = deg * PI / 180.0
                    val len = (24.dp.toPx() * frondScale)
                    val ctrl = Offset(
                        top.x + (len * 0.55f * cos(rad)).toFloat() + sway * 0.5f,
                        top.y + (len * 0.40f * sin(rad)).toFloat() - 5.dp.toPx() * frondScale
                    )
                    val tip = Offset(
                        top.x + (len * cos(rad)).toFloat() + sway,
                        top.y + (len * sin(rad)).toFloat() + 6.dp.toPx() * frondScale
                    )
                    val frond = Path().apply {
                        moveTo(top.x, top.y)
                        quadraticBezierTo(ctrl.x, ctrl.y, tip.x, tip.y)
                    }
                    val leafCol = if (idx % 2 == 0) Color(0xFF3E8E5A) else Color(0xFF5FB075)
                    drawPath(frond, color = leafCol, style = Stroke(width = 4.dp.toPx() * frondScale, cap = StrokeCap.Round))
                }
            }
            drawLushPalm(w * 0.04f, courtY + 4.dp.toPx(), 54.dp.toPx(), 1.15f, 6.dp.toPx())
            drawLushPalm(w * 0.96f, courtY + 4.dp.toPx(), 54.dp.toPx(), 1.15f, -6.dp.toPx())
            drawLushPalm(w * 0.25f, courtY + 3.dp.toPx(), 28.dp.toPx(), 0.72f, 2.dp.toPx())
            drawLushPalm(w * 0.75f, courtY + 3.dp.toPx(), 28.dp.toPx(), 0.72f, -2.dp.toPx())
        }

        // Clean Non-Overlapping Upper Sky Title
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, start = 56.dp, end = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isAr) "ميقات المسلم" else "Miqat Al-Muslim",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                ),
                color = if (isNightPhase) Color.White else EidTextPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isAr) "مواقيت الصلاة • عيد الفطر المبارك" else "Prayer Times • Eid Al-Fitr",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp
                ),
                color = if (isNightPhase) Color(0xFFFFE599) else EidMintPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$cityName • $hijriDate",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = if (isNightPhase) Color.White.copy(alpha = 0.85f) else EidTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Animated Adhkar Top Header (33659.jpg) with swaying bunting, Kahk plate & Teapot.
 */
@Composable
fun EidAdhkarTopHeader(
    title: String,
    subtitle: String,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
    val animSec = rememberWallClockSeconds()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(EidCreamBg)
            .border(1.dp, EidBorderSoft, RoundedCornerShape(24.dp))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            drawEidBunting(
                Offset(0f, h * 0.42f), Offset(w * 0.14f, h * 0.34f), Offset(w * 0.26f, h * 0.18f),
                flagCount = 3, flagSize = 10.dp.toPx(), animSec = animSec, phaseOffset = 0f
            )
            drawEidBunting(
                Offset(w * 0.74f, h * 0.18f), Offset(w * 0.86f, h * 0.34f), Offset(w, h * 0.42f),
                flagCount = 3, flagSize = 10.dp.toPx(), animSec = animSec, phaseOffset = 1.5f
            )

            val pulse = (0.55f + 0.45f * sin(animSec * 3.4f)).coerceIn(0.05f, 1f)
            drawCircle(EidCoralPrimary.copy(alpha = pulse), 2.5.dp.toPx(), Offset(w * 0.22f, h * 0.24f))
            drawCircle(EidMintPrimary.copy(alpha = (1f - pulse * 0.4f).coerceIn(0.05f, 1f)), 2.5.dp.toPx(), Offset(w * 0.78f, h * 0.24f))
            drawCircle(Color(0xFFF6BD60), 2.5.dp.toPx(), Offset(w * 0.15f, h * 0.86f))
            drawCircle(Color(0xFF8ECAE6), 2.5.dp.toPx(), Offset(w * 0.85f, h * 0.86f))

            drawEidKahkPlate(w * 0.13f, h * 0.68f, scale = 0.65f * density / 2.2f)
            drawEidTeapotAndCup(w * 0.86f, h * 0.68f, scale = 0.85f * density / 2.2f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 18.dp, start = 58.dp, end = 58.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(EidCardWhite)
                    .border(1.4.dp, EidMintPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isAr) "ميقات المسلم" else "Miqat Al-Muslim",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = EidMintPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp
                ),
                color = EidTextPrimary,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = EidCoralPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Clean Joyful Eid Circular Counter Ring (33659.jpg).
 */
@Composable
fun EidCircularCounterRing(
    count: Int,
    target: Int,
    topLabel: String,
    bottomLabel: String,
    useCoral: Boolean = false,
    circleSize: Dp = 156.dp,
    onTap: () -> Unit
) {
    val safeTarget = target.coerceAtLeast(1)
    val isDone = count >= safeTarget
    val progress = (count.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    val ringColor = if (isDone || !useCoral) EidMintPrimary else EidCoralPrimary
    val trackColor = if (useCoral && !isDone) EidCoralLight else EidMintLight

    Box(
        modifier = Modifier
            .size(circleSize)
            .clip(CircleShape)
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeW = 9.dp.toPx()
            val radius = size.minDimension / 2f - strokeW

            drawCircle(color = EidCardWhite, radius = radius, center = center)

            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            if (progress > 0f) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                ),
                color = if (isDone) EidMintPrimary else EidTextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count / $safeTarget",
                fontFamily = FontFamily.Monospace,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ringColor
            )
            Spacer(modifier = Modifier.height(3.dp))
            if (isDone) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(EidMintPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Text(
                    text = bottomLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = EidTextSecondary
                )
            }
        }
    }
}
