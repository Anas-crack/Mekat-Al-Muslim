package com.muslimtimekeeper.app.ui.compose.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.getValue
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
 * Draws a curved festive bunting garland with colorful pastel triangles.
 */
fun DrawScope.drawEidBunting(
    start: Offset,
    control: Offset,
    end: Offset,
    flagCount: Int = 6,
    flagSize: Float = 16f
) {
    val stringPath = Path().apply {
        moveTo(start.x, start.y)
        quadraticBezierTo(control.x, control.y, end.x, end.y)
    }
    drawPath(stringPath, color = Color(0xFF9FB8B4), style = Stroke(width = 1.4f))

    for (i in 0 until flagCount) {
        val t0 = (i + 0.12f) / flagCount.toFloat()
        val t1 = (i + 0.88f) / flagCount.toFloat()
        val tm = (t0 + t1) / 2f

        fun quadPt(t: Float): Offset {
            val u = 1f - t
            return Offset(
                u * u * start.x + 2f * u * t * control.x + t * t * end.x,
                u * u * start.y + 2f * u * t * control.y + t * t * end.y
            )
        }

        val p0 = quadPt(t0)
        val p1 = quadPt(t1)
        val pm = quadPt(tm)
        val tip = Offset(pm.x, pm.y + flagSize)

        val tri = Path().apply {
            moveTo(p0.x, p0.y)
            lineTo(p1.x, p1.y)
            lineTo(tip.x, tip.y)
            close()
        }
        drawPath(tri, color = EidBuntingColors[i % EidBuntingColors.size])
    }
}

/**
 * Draws a floating pastel Eid balloon with glossy highlight and gentle wavy string.
 */
fun DrawScope.drawEidBalloon(
    cx: Float,
    cy: Float,
    radius: Float,
    color: Color,
    stringLen: Float = 38f
) {
    // Curved string
    val str = Path().apply {
        moveTo(cx, cy + radius * 1.15f)
        cubicTo(
            cx - radius * 0.35f, cy + radius * 1.15f + stringLen * 0.35f,
            cx + radius * 0.35f, cy + radius * 1.15f + stringLen * 0.70f,
            cx - radius * 0.10f, cy + radius * 1.15f + stringLen
        )
    }
    drawPath(str, color = Color(0xFFA5B5B2), style = Stroke(width = 1.3f, cap = StrokeCap.Round))

    // Balloon knot
    val knot = Path().apply {
        moveTo(cx, cy + radius * 1.05f)
        lineTo(cx - radius * 0.18f, cy + radius * 1.22f)
        lineTo(cx + radius * 0.18f, cy + radius * 1.22f)
        close()
    }
    drawPath(knot, color = color)

    // Balloon oval body
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f), color, color.copy(alpha = 0.90f)),
            center = Offset(cx - radius * 0.28f, cy - radius * 0.30f),
            radius = radius * 1.35f
        ),
        topLeft = Offset(cx - radius * 0.88f, cy - radius * 1.08f),
        size = Size(radius * 1.76f, radius * 2.16f)
    )
    // Crisp specular shine
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(cx - radius * 0.52f, cy - radius * 0.68f),
        size = Size(radius * 0.28f, radius * 0.50f)
    )
}

/**
 * Draws a cute flat-vector plate of powdered-sugar Eid Kahk & biscuits.
 */
fun DrawScope.drawEidKahkPlate(cx: Float, cy: Float, scale: Float = 1f) {
    val w = 54f * scale
    val h = 22f * scale
    // Soft plate shadow
    drawOval(
        color = Color(0xFF9EB4B8).copy(alpha = 0.24f),
        topLeft = Offset(cx - w * 0.95f, cy + h * 0.30f),
        size = Size(w * 1.9f, h * 0.95f)
    )
    // Ceramic plate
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

    // Kahk cookie helper (golden cookie + powdered sugar snow)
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
        // Powdered sugar top
        drawOval(
            color = Color.White.copy(alpha = 0.88f),
            topLeft = Offset(kx - kr * 0.72f, ky - kr * 0.55f),
            size = Size(kr * 1.44f, kr * 0.82f)
        )
    }

    // Back row of kahk
    drawKahk(cx - 20f * scale, cy - 3f * scale, 13f * scale)
    drawKahk(cx + 18f * scale, cy - 4f * scale, 12.5f * scale)
    drawKahk(cx - 2f * scale, cy - 10f * scale, 14f * scale)
    // Front kahk
    drawKahk(cx - 12f * scale, cy + 5f * scale, 13f * scale)

    // Ridged Eid Biscuit on right side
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
    // Teapot body (warm cream/coral)
    val tx = cx + 12f * scale
    val ty = cy - 4f * scale
    drawCircle(
        color = Color(0xFFFBE7D6),
        radius = 16f * scale,
        center = Offset(tx, ty)
    )
    drawCircle(
        color = Color(0xFFC79573),
        radius = 16f * scale,
        center = Offset(tx, ty),
        style = Stroke(width = 1.4f * scale)
    )
    // Teapot lid & knob
    drawOval(
        color = Color(0xFFF4A261),
        topLeft = Offset(tx - 8f * scale, ty - 18f * scale),
        size = Size(16f * scale, 5f * scale)
    )
    drawCircle(color = Color(0xFFC79573), radius = 3f * scale, center = Offset(tx, ty - 20f * scale))
    // Teapot handle
    drawArc(
        color = Color(0xFFC79573),
        startAngle = -70f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(tx + 10f * scale, ty - 9f * scale),
        size = Size(12f * scale, 18f * scale),
        style = Stroke(width = 2.2f * scale, cap = StrokeCap.Round)
    )
    // Teapot spout
    val spout = Path().apply {
        moveTo(tx - 15f * scale, ty + 2f * scale)
        quadraticBezierTo(tx - 24f * scale, ty - 2f * scale, tx - 26f * scale, ty - 10f * scale)
    }
    drawPath(spout, color = Color(0xFFC79573), style = Stroke(width = 3.2f * scale, cap = StrokeCap.Round))

    // Mint teacup on left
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
    drawOval(
        color = Color(0xFFD99546),
        topLeft = Offset(ux - 11f * scale, uy - 2f * scale),
        size = Size(22f * scale, 6f * scale)
    )
    drawArc(
        color = Color(0xFF4B8E85),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(ux - 12f * scale, uy - 10f * scale),
        size = Size(24f * scale, 22f * scale),
        style = Stroke(width = 1.4f * scale)
    )
    // Steam wisps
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
 * Home Top Header matching Reference Image 1 (33657.jpg):
 * - Soft pastel sky-blue gradient with colorful bunting & pastel balloons
 * - App logo & "ميقات المسلم" on right
 * - "عيد فطر سعيد" + Hijri date beside cute flat-vector Kahk & Biscuits plate
 */
@Composable
fun EidHomeTopHeader(
    hijriDate: String,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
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

            // Colorful bunting garlands across top corners
            drawEidBunting(Offset(0f, h * 0.30f), Offset(w * 0.22f, h * 0.44f), Offset(w * 0.42f, h * 0.20f), flagCount = 5, flagSize = 14.dp.toPx())
            drawEidBunting(Offset(w * 0.58f, h * 0.20f), Offset(w * 0.78f, h * 0.44f), Offset(w, h * 0.30f), flagCount = 5, flagSize = 14.dp.toPx())

            // Floating pastel balloons on left & right edges
            drawEidBalloon(w * 0.14f, h * 0.46f, 14.dp.toPx(), Color(0xFFF28482), stringLen = 30.dp.toPx())
            drawEidBalloon(w * 0.08f, h * 0.64f, 12.dp.toPx(), Color(0xFF8ECAE6), stringLen = 24.dp.toPx())
            drawEidBalloon(w * 0.86f, h * 0.46f, 14.dp.toPx(), Color(0xFFF6BD60), stringLen = 30.dp.toPx())
            drawEidBalloon(w * 0.92f, h * 0.64f, 12.dp.toPx(), Color(0xFF84D2C5), stringLen = 24.dp.toPx())

            // Confetti dots
            drawCircle(EidCoralPrimary.copy(alpha = 0.65f), 2.5.dp.toPx(), Offset(w * 0.28f, h * 0.26f))
            drawCircle(EidMintPrimary.copy(alpha = 0.65f), 2.5.dp.toPx(), Offset(w * 0.70f, h * 0.24f))
            drawCircle(Color(0xFFF6BD60), 2.2.dp.toPx(), Offset(w * 0.48f, h * 0.34f))

            // Cute Kahk & Biscuits plate on left/end side
            drawEidKahkPlate(w * 0.24f, h * 0.76f, scale = 0.74.dp.toPx() / 1f.coerceAtLeast(1f) * 1.15f)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top bar: App Logo + Name (Right in RTL)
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

            // Greeting + Hijri Date aligned neatly beside the Kahk plate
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
 * Eid Hero Card matching Reference Image 1 (33657.jpg):
 * - Mint Teal #2A9D8F card (24.dp corners) with colorful corner bunting & confetti
 * - Clean white circular countdown ring drawn with Canvas
 * - Two translucent pills below for Prayer Time & "تكبيرات العيد"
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

            // Colorful bunting in top corners
            drawEidBunting(Offset(0f, 34.dp.toPx()), Offset(w * 0.16f, 22.dp.toPx()), Offset(w * 0.34f, 0f), flagCount = 4, flagSize = 13.dp.toPx())
            drawEidBunting(Offset(w * 0.66f, 0f), Offset(w * 0.84f, 22.dp.toPx()), Offset(w, 34.dp.toPx()), flagCount = 4, flagSize = 13.dp.toPx())

            // Confetti sparkles
            drawCircle(Color(0xFFF6BD60), 2.5.dp.toPx(), Offset(w * 0.14f, h * 0.60f))
            drawCircle(Color(0xFF8ECAE6), 2.5.dp.toPx(), Offset(w * 0.86f, h * 0.56f))
            drawCircle(Color(0xFFF28482), 2.2.dp.toPx(), Offset(w * 0.22f, h * 0.28f))
            drawCircle(Color(0xFFF6BD60), 2.2.dp.toPx(), Offset(w * 0.78f, h * 0.26f))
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

            // Clean White Circular Progress Ring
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

            // Two soft translucent pills below countdown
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
 * Five Prayers Row matching Reference Image 1 (33657.jpg):
 * 5 separate rounded white cards; upcoming prayer filled completely with Coral #F4A261 & white text.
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
 * Bottom "تكبيرات العيد" card matching Reference Image 1 (33657.jpg).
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
 * Dynamic Eid Mosque Sky Header matching Reference Image 2 (33658.jpg):
 * - Dynamically transitions sky colors & celestial body (Sun/Moon/Stars) by prayer phase!
 * - Clean white sunlit mosque with grand central dome, side domes, 2 tall minarets & palm trees
 * - Colorful bunting garlands & floating pastel balloons in the sky
 * - Zero-overlap title in upper sky
 */
@Composable
fun EidMosqueDynamicHeader(
    phaseKey: String,
    isAr: Boolean,
    hijriDate: String,
    cityName: String,
    modifier: Modifier = Modifier
) {
    val isNightPhase = phaseKey.equals("Isha", ignoreCase = true) || phaseKey.equals("Fajr", ignoreCase = true)
    val targetTop = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFF4A6FA5)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFFBEE3F8)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFFD6EAF8)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFFF6B89E)
        else -> Color(0xFF1F3A5F) // Isha pastel twilight
    }
    val targetBottom = when {
        phaseKey.equals("Fajr", ignoreCase = true) -> Color(0xFFF8D8C8)
        phaseKey.equals("Dhuhr", ignoreCase = true) -> Color(0xFFFDEBD0)
        phaseKey.equals("Asr", ignoreCase = true) -> Color(0xFFFDE0B8)
        phaseKey.equals("Maghrib", ignoreCase = true) -> Color(0xFFFCE3B4)
        else -> Color(0xFF3E5F8A)
    }
    val skyTop by animateColorAsState(targetTop, tween(650), label = "eidSkyTop")
    val skyBottom by animateColorAsState(targetBottom, tween(650), label = "eidSkyBottom")
    val celestialYFrac by animateFloatAsState(
        targetValue = when {
            phaseKey.equals("Fajr", ignoreCase = true) -> 0.44f
            phaseKey.equals("Dhuhr", ignoreCase = true) -> 0.22f
            phaseKey.equals("Asr", ignoreCase = true) -> 0.30f
            phaseKey.equals("Maghrib", ignoreCase = true) -> 0.48f
            else -> 0.24f
        },
        animationSpec = tween(650),
        label = "eidCelestialY"
    )
    val celestialXFrac by animateFloatAsState(
        targetValue = when {
            phaseKey.equals("Fajr", ignoreCase = true) -> 0.26f
            phaseKey.equals("Dhuhr", ignoreCase = true) -> 0.50f
            phaseKey.equals("Asr", ignoreCase = true) -> 0.72f
            phaseKey.equals("Maghrib", ignoreCase = true) -> 0.78f
            else -> 0.28f
        },
        animationSpec = tween(650),
        label = "eidCelestialX"
    )

    val inf = rememberInfiniteTransition(label = "eidFloat")
    val floatOffset by inf.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "balloonFloat"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(276.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(skyTop, skyBottom)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Celestial body (Sun for day/sunset, Crescent + stars for Fajr/Isha)
            val cx = w * celestialXFrac
            val cy = h * celestialYFrac
            if (isNightPhase) {
                // Soft stars
                val starCoords = listOf(0.18f to 0.16f, 0.36f to 0.12f, 0.65f to 0.14f, 0.82f to 0.18f, 0.45f to 0.28f)
                starCoords.forEach { (sx, sy) ->
                    drawCircle(Color(0xFFFFF8DC).copy(alpha = 0.85f), 2.dp.toPx(), Offset(w * sx, h * sy))
                }
                drawRamadanCrescent(cx, cy, 13.dp.toPx(), maskColor = skyTop)
            } else {
                // Soft sunlit halo & sun
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF7D6).copy(alpha = 0.85f), Color(0xFFFDEBD0).copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 34.dp.toPx()
                    ),
                    radius = 34.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(Color(0xFFFFF3C4), 13.dp.toPx(), Offset(cx, cy))
            }

            // Floating pastel balloons
            drawEidBalloon(w * 0.18f, h * 0.22f + floatOffset, 12.dp.toPx(), Color(0xFF84D2C5), stringLen = 26.dp.toPx())
            drawEidBalloon(w * 0.11f, h * 0.34f - floatOffset, 10.dp.toPx(), Color(0xFFF28482), stringLen = 22.dp.toPx())
            drawEidBalloon(w * 0.82f, h * 0.20f - floatOffset, 12.dp.toPx(), Color(0xFFF4A261), stringLen = 26.dp.toPx())
            drawEidBalloon(w * 0.90f, h * 0.32f + floatOffset, 11.dp.toPx(), Color(0xFFF6BD60), stringLen = 24.dp.toPx())

            // Colorful bunting stretched across minarets
            drawEidBunting(Offset(w * 0.24f, h * 0.56f), Offset(w * 0.38f, h * 0.63f), Offset(w * 0.50f, h * 0.56f), flagCount = 5, flagSize = 9.dp.toPx())
            drawEidBunting(Offset(w * 0.50f, h * 0.56f), Offset(w * 0.62f, h * 0.63f), Offset(w * 0.76f, h * 0.56f), flagCount = 5, flagSize = 9.dp.toPx())

            // Sunny Courtyard Floor
            val courtY = h * 0.87f
            drawRect(
                brush = Brush.verticalGradient(
                    colors = if (isNightPhase) listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8)) else listOf(Color(0xFFFBF3E4), Color(0xFFF2DFC4)),
                    startY = courtY,
                    endY = h
                ),
                topLeft = Offset(0f, courtY),
                size = Size(w, h - courtY)
            )

            // CLEAN WHITE EID MOSQUE SILHOUETTE
            val wallColor = if (isNightPhase) Color(0xFFEAF0F6) else Color(0xFFFFFDF9)
            val wallShade = if (isNightPhase) Color(0xFFCBD5E1) else Color(0xFFEDE2D1)
            val outline = Color(0xFFBBA88D)
            val archFill = if (isNightPhase) Color(0xFFFFE599) else Color(0xFFB59E84)
            val roofY = h * 0.66f

            // Minarets
            fun drawWhiteMinaret(mx: Float) {
                val mw = 7.dp.toPx()
                val mTop = h * 0.36f
                drawRect(wallColor, Offset(mx - mw, mTop + 14.dp.toPx()), Size(mw * 2f, courtY - (mTop + 14.dp.toPx())))
                drawRect(outline, Offset(mx - mw, mTop + 14.dp.toPx()), Size(mw * 2f, courtY - (mTop + 14.dp.toPx())), style = Stroke(1.dp.toPx()))
                drawRect(wallShade, Offset(mx - mw * 1.35f, mTop + 22.dp.toPx()), Size(mw * 2.7f, 4.dp.toPx()))
                val cone = Path().apply {
                    moveTo(mx, mTop)
                    lineTo(mx + mw, mTop + 14.dp.toPx())
                    lineTo(mx - mw, mTop + 14.dp.toPx())
                    close()
                }
                drawPath(cone, color = wallShade)
                drawLine(EidCoralPrimary, Offset(mx, mTop - 7.dp.toPx()), Offset(mx, mTop), strokeWidth = 1.5.dp.toPx())
            }
            drawWhiteMinaret(w * 0.24f)
            drawWhiteMinaret(w * 0.76f)

            // Side Domes
            fun drawWhiteDome(cxD: Float, rD: Float, baseY: Float) {
                val p = Path().apply {
                    moveTo(cxD - rD, baseY)
                    cubicTo(cxD - rD, baseY - rD * 1.1f, cxD - rD * 0.25f, baseY - rD * 1.3f, cxD, baseY - rD * 1.5f)
                    cubicTo(cxD + rD * 0.25f, baseY - rD * 1.3f, cxD + rD, baseY - rD * 1.1f, cxD + rD, baseY)
                    close()
                }
                drawPath(p, brush = Brush.horizontalGradient(listOf(wallColor, wallShade), startX = cxD - rD, endX = cxD + rD))
                drawPath(p, color = outline, style = Stroke(1.dp.toPx()))
            }
            drawWhiteDome(w * 0.36f, 18.dp.toPx(), roofY + 2.dp.toPx())
            drawWhiteDome(w * 0.64f, 18.dp.toPx(), roofY + 2.dp.toPx())

            // Grand Central White Dome
            val domeR = 32.dp.toPx()
            drawWhiteDome(w * 0.50f, domeR, roofY + 2.dp.toPx())
            val spireBase = roofY + 2.dp.toPx() - domeR * 1.5f
            drawLine(EidCoralPrimary, Offset(w * 0.50f, spireBase - 10.dp.toPx()), Offset(w * 0.50f, spireBase), strokeWidth = 1.8.dp.toPx())
            drawCircle(EidCoralPrimary, 2.8.dp.toPx(), Offset(w * 0.50f, spireBase - 11.dp.toPx()))

            // Main Mosque Wall
            drawRect(wallColor, Offset(w * 0.14f, roofY), Size(w * 0.72f, courtY - roofY))
            drawRect(outline, Offset(w * 0.14f, roofY), Size(w * 0.72f, courtY - roofY), style = Stroke(1.1.dp.toPx()))

            // Arched Doorway & Symmetrical Arches
            fun drawMosqueArch(ax: Float, aw: Float, ah: Float) {
                val p = Path().apply {
                    moveTo(ax - aw / 2f, courtY)
                    lineTo(ax - aw / 2f, courtY - ah * 0.62f)
                    quadraticBezierTo(ax, courtY - ah * 1.15f, ax + aw / 2f, courtY - ah * 0.62f)
                    lineTo(ax + aw / 2f, courtY)
                    close()
                }
                drawPath(p, color = archFill)
            }
            drawMosqueArch(w * 0.50f, 22.dp.toPx(), 32.dp.toPx())
            listOf(0.22f, 0.30f, 0.38f, 0.62f, 0.70f, 0.78f).forEach { f ->
                drawMosqueArch(w * f, 11.dp.toPx(), 20.dp.toPx())
            }

            // Two Flanking Palm Trees
            fun drawPalm(px: Float, baseY: Float) {
                drawLine(Color(0xFF9C7B5C), Offset(px, baseY), Offset(px, baseY - 34.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
                val top = Offset(px, baseY - 34.dp.toPx())
                val angles = listOf(-150.0, -110.0, -70.0, -30.0, 15.0, 165.0)
                angles.forEach { deg ->
                    val rad = deg * PI / 180.0
                    val end = Offset(top.x + (22.dp.toPx() * cos(rad)).toFloat(), top.y + (16.dp.toPx() * sin(rad)).toFloat())
                    drawLine(Color(0xFF4F9D69), top, end, strokeWidth = 3.5.dp.toPx(), cap = StrokeCap.Round)
                }
            }
            drawPalm(w * 0.08f, courtY + 2.dp.toPx())
            drawPalm(w * 0.92f, courtY + 2.dp.toPx())
        }

        // Clean Non-Overlapping Upper Sky Title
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
                color = if (isNightPhase) Color(0xFFFFF3C4) else EidMintPrimary,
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
 * Adhkar Top Header matching Reference Image 3 (33659.jpg):
 * - Warm vanilla cream #FFFDF9, colorful bunting & confetti
 * - Centered app badge + "ميقات المسلم"
 * - Kahk & biscuits on one side, Teapot & cup on the other
 * - "أذكار وتكبيرات العيد" + "عيد مبارك • تقبل الله منا ومنكم"
 */
@Composable
fun EidAdhkarTopHeader(
    title: String,
    subtitle: String,
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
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

            drawEidBunting(Offset(0f, h * 0.42f), Offset(w * 0.14f, h * 0.34f), Offset(w * 0.26f, h * 0.18f), flagCount = 3, flagSize = 10.dp.toPx())
            drawEidBunting(Offset(w * 0.74f, h * 0.18f), Offset(w * 0.86f, h * 0.34f), Offset(w, h * 0.42f), flagCount = 3, flagSize = 10.dp.toPx())

            // Confetti dots
            drawCircle(EidCoralPrimary, 2.5.dp.toPx(), Offset(w * 0.22f, h * 0.24f))
            drawCircle(EidMintPrimary, 2.5.dp.toPx(), Offset(w * 0.78f, h * 0.24f))
            drawCircle(Color(0xFFF6BD60), 2.5.dp.toPx(), Offset(w * 0.15f, h * 0.86f))
            drawCircle(Color(0xFF8ECAE6), 2.5.dp.toPx(), Offset(w * 0.85f, h * 0.86f))

            // Kahk plate on one side, Teapot & cup on the other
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
 * Clean Joyful Eid Circular Counter Ring matching Reference Image 3 (33659.jpg):
 * Progressive Mint Teal (#2A9D8F) or Coral (#F4A261) ring with checkmark badge upon completion.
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

            // Pure white interior disc
            drawCircle(color = EidCardWhite, radius = radius, center = center)

            // Soft pastel track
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

            // Active progress arc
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
