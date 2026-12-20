package com.muslimtimekeeper.app.ui.compose.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import android.graphics.Bitmap
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable Modern Islamic Minimalist Card with 22.dp rounded corners and delicate border.
 */
@Composable
fun MiqatSurfaceCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = LocalMiqatColors.current.cardBorder,
    borderWidth: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = 2.dp
        ) {
            Column(content = content)
        }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(cornerRadius),
            color = containerColor,
            border = BorderStroke(borderWidth, borderColor),
            shadowElevation = 2.dp
        ) {
            Column(content = content)
        }
    }
}

/**
 * Pure Jetpack Compose Canvas Header with Mosque Arch silhouette, subtle Islamic geometric stars,
 * vertical emerald gradient, Hijri & Gregorian dates, and location pill.
 */
@Composable
fun IslamicArchHeader(
    greeting: String,
    hijriDate: String,
    gregorianDate: String,
    locationLabel: String,
    onLocationClick: () -> Unit,
    userAvatarBitmap: Bitmap? = null,
    userInitial: String = "أ",
    onAvatarClick: () -> Unit = {},
    activeSeason: String = "NORMAL",
    modifier: Modifier = Modifier
) {
    val extra = LocalMiqatColors.current
    val goldColor = extra.gold
    val goldLight = extra.goldLight
    val darkGreen = extra.headerDark
    val midGreen = extra.headerMid
    val bgBelow = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(166.dp)
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val gradColors = when (activeSeason) {
                "RAMADAN" -> listOf(Color(0xFF0A1026), Color(0xFF142748), Color(0xFF0C4B3B))
                "EID" -> listOf(Color(0xFF074232), Color(0xFF0E664E), Color(0xFF1A8465))
                else -> listOf(darkGreen, midGreen, Color(0xFF0E6A51))
            }
            drawRect(brush = Brush.verticalGradient(colors = gradColors))

            if (activeSeason == "RAMADAN") {
                // Hanging Golden Ramadan Fanous Lanterns + Glowing Crescent
                fun drawFanous(fx: Float, cordLen: Float) {
                    drawLine(goldLight.copy(alpha = 0.70f), Offset(fx, 0f), Offset(fx, cordLen), strokeWidth = 2f)
                    val glowCy = cordLen + 18f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x66F5D77A), Color.Transparent),
                            center = Offset(fx, glowCy),
                            radius = 30f
                        ),
                        radius = 30f,
                        center = Offset(fx, glowCy)
                    )
                    val lp = Path().apply {
                        moveTo(fx, cordLen)
                        lineTo(fx + 10f, cordLen + 9f)
                        lineTo(fx + 7f, cordLen + 26f)
                        lineTo(fx, cordLen + 32f)
                        lineTo(fx - 7f, cordLen + 26f)
                        lineTo(fx - 10f, cordLen + 9f)
                        close()
                    }
                    drawPath(lp, color = goldColor.copy(alpha = 0.82f))
                    drawPath(lp, color = goldLight, style = Stroke(width = 1.5f))
                }
                drawFanous(w * 0.22f, 22f)
                drawFanous(w * 0.78f, 26f)
                // Crescent Moon
                drawCircle(color = goldLight.copy(alpha = 0.85f), radius = 14f, center = Offset(w * 0.50f, 34f))
                drawCircle(color = Color(0xFF0E1B37), radius = 12f, center = Offset(w * 0.50f - 6f, 31f))
            } else if (activeSeason == "EID") {
                // Festive Golden Confetti Sparkles
                for (i in 0 until 12) {
                    val sx = w * (0.08f + (i * 0.078f))
                    val sy = 18f + ((i * 29) % 70).toFloat()
                    drawCircle(color = goldLight.copy(alpha = 0.45f), radius = if (i % 2 == 0) 4f else 2.5f, center = Offset(sx, sy))
                }
            }

            fun drawIslamicStar(cx: Float, cy: Float, radius: Float, alpha: Float) {
                val starPath = Path()
                val points = 16
                for (i in 0 until points) {
                    val r = if (i % 2 == 0) radius else radius * 0.56f
                    val angle = (i * 22.5) * PI / 180.0
                    val x = cx + (r * cos(angle)).toFloat()
                    val y = cy + (r * sin(angle)).toFloat()
                    if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
                }
                starPath.close()
                drawPath(starPath, color = goldLight.copy(alpha = alpha), style = Stroke(width = 1.5f))
                drawCircle(color = goldColor.copy(alpha = alpha * 0.6f), radius = radius * 0.25f, center = Offset(cx, cy), style = Stroke(width = 1.2f))
            }

            drawIslamicStar(w * 0.12f, h * 0.26f, 44f, 0.14f)
            drawIslamicStar(w * 0.88f, h * 0.24f, 52f, 0.13f)
            drawIslamicStar(w * 0.50f, h * 0.12f, 28f, 0.09f)

            val archPath = Path().apply {
                moveTo(w * 0.05f, h)
                lineTo(w * 0.05f, h * 0.50f)
                cubicTo(w * 0.14f, h * 0.22f, w * 0.34f, h * 0.12f, w * 0.50f, h * 0.06f)
                cubicTo(w * 0.66f, h * 0.12f, w * 0.86f, h * 0.22f, w * 0.95f, h * 0.50f)
                lineTo(w * 0.95f, h)
            }
            drawPath(
                path = archPath,
                color = goldColor.copy(alpha = 0.26f),
                style = Stroke(width = 2.2f)
            )

            val bottomTrim = Path().apply {
                moveTo(0f, h - 3f)
                quadraticBezierTo(w * 0.5f, h - 18f, w, h - 3f)
            }
            drawPath(
                path = bottomTrim,
                color = goldColor.copy(alpha = 0.55f),
                style = Stroke(width = 2.5f)
            )
            drawRect(
                color = bgBelow.copy(alpha = 0.04f),
                topLeft = Offset(0f, h - 4f),
                size = Size(w, 4f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // User Profile Photo Avatar (circular with Gold border)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.8.dp, goldColor, CircleShape)
                        .clickable { onAvatarClick() },
                    contentAlignment = Alignment.Center
                ) {
                    if (userAvatarBitmap != null) {
                        Image(
                            bitmap = userAvatarBitmap.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = userInitial,
                            style = MaterialTheme.typography.titleLarge,
                            color = goldLight
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = hijriDate,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = goldLight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onLocationClick() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            tint = goldLight,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = locationLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 120.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = gregorianDate,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.80f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = goldColor.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.58f))
                ) {
                    Text(
                        text = when (activeSeason) { "RAMADAN" -> "🌙 رمضان كريم • ميقات المسلم"; "EID" -> "🎉 عيد مبارك • ميقات المسلم"; else -> "✦ ميقات المسلم" },
                        style = MaterialTheme.typography.labelSmall,
                        color = goldLight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Prominent Next-Prayer Card with Golden Liquid-Droplet Ripple Countdown Ring drawn via Canvas.
 * Pure Gold (#D4AF37 / #F3E5AB) animated droplet waves & shimmering leading bead — ZERO blue!
 */
@Composable
fun CircularPrayerCountdownCard(
    nextPrayerLabel: String,
    nextPrayerName: String,
    nextPrayerExactTime: String,
    countdownHms: String,
    progressFraction: Float,
    onCardClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalMiqatColors.current
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0.04f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "prayerProgress"
    )

    // Golden droplet ripple & gentle liquid wave animation
    val infinite = rememberInfiniteTransition(label = "goldDroplet")
    val ripple1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple1"
    )
    val ripple2 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple2"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.3.dp, extra.gold.copy(alpha = 0.65f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(extra.headerDark, extra.headerMid)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextPrayerLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.goldLight
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = nextPrayerName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extra.gold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = extra.goldLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = nextPrayerExactTime,
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Golden Droplet Animated Countdown Ring
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val outerMaxR = size.minDimension / 2f
                        val ringR = outerMaxR - 10.dp.toPx()
                        val strokeW = 7.dp.toPx()

                        // 1. Expanding golden droplet ripple waves
                        val r1 = ringR * (0.78f + 0.28f * ripple1)
                        drawCircle(
                            color = extra.gold.copy(alpha = (1f - ripple1) * 0.35f),
                            radius = r1,
                            center = Offset(cx, cy),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        val r2 = ringR * (0.78f + 0.28f * ripple2)
                        drawCircle(
                            color = extra.goldLight.copy(alpha = (1f - ripple2) * 0.28f),
                            radius = r2,
                            center = Offset(cx, cy),
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        // 2. Subtle golden liquid inner glow wave
                        val innerR = ringR - strokeW * 0.75f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    extra.gold.copy(alpha = 0.22f),
                                    extra.gold.copy(alpha = 0.06f),
                                    Color.Transparent
                                ),
                                center = Offset(cx + cos(wavePhase) * 4f, cy + sin(wavePhase) * 4f),
                                radius = innerR
                            ),
                            radius = innerR,
                            center = Offset(cx, cy)
                        )

                        // 3. Base gold track
                        val arcTopLeft = Offset(cx - ringR, cy - ringR)
                        val arcSize = Size(ringR * 2f, ringR * 2f)
                        drawArc(
                            color = extra.goldLight.copy(alpha = 0.18f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        // 4. Active golden progress sweep
                        val sweep = 360f * animatedProgress
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFB8860B),
                                    extra.gold,
                                    extra.goldLight,
                                    extra.gold
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )

                        // 5. Shimmering golden droplet bead at tip of progress arc
                        val tipAngleRad = (-90.0 + sweep) * PI / 180.0
                        val tipX = cx + (ringR * cos(tipAngleRad)).toFloat()
                        val tipY = cy + (ringR * sin(tipAngleRad)).toFloat()
                        drawCircle(
                            color = extra.goldLight.copy(alpha = 0.45f),
                            radius = 6.5.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                        drawCircle(
                            color = extra.goldLight,
                            radius = 3.8.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = countdownHms,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                        Text(
                            text = "المتبقي",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = extra.goldLight
                        )
                    }
                }
            }
        }
    }
}

/**
 * Interactive Golden Droplet Circular Counter for Adhkar & Tasbeeh cards.
 * Fills progressively in Gold -> Emerald on completion, with droplet ripple pulse & Haptic Feedback!
 */
@Composable
fun GoldenDropletCounterButton(
    currentCount: Int,
    targetCount: Int,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalMiqatColors.current
    val haptic = LocalHapticFeedback.current
    val completed = currentCount >= targetCount
    val progress = (currentCount.toFloat() / targetCount.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "dhikrProgress"
    )

    var tapPulseTrigger by remember { mutableIntStateOf(0) }
    val dropletScale by animateFloatAsState(
        targetValue = if (tapPulseTrigger % 2 == 0) 1f else 1.07f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "dropletBounce"
    )

    val infinite = rememberInfiniteTransition(label = "counterRipple")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counterPulse"
    )

    val ringColor = if (completed) MaterialTheme.colorScheme.primary else extra.gold

    Box(
        modifier = modifier
            .size((66 * dropletScale).dp)
            .clip(CircleShape)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                tapPulseTrigger++
                onTap()
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = (size.minDimension / 2f) - 5.dp.toPx()
            val strokeW = 5.dp.toPx()

            // Golden droplet pulse ring
            if (!completed) {
                drawCircle(
                    color = extra.gold.copy(alpha = (1f - pulse) * 0.34f),
                    radius = radius * (0.88f + 0.18f * pulse),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // Inner soft liquid tint
            drawCircle(
                color = ringColor.copy(alpha = if (completed) 0.18f else 0.10f),
                radius = radius - strokeW / 2f,
                center = Offset(cx, cy)
            )

            // Base track
            val topLeft = Offset(cx - radius, cy - radius)
            val arcSize = Size(radius * 2f, radius * 2f)
            drawArc(
                color = extra.gold.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active golden/emerald sweep
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }

        if (completed) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$currentCount",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "/$targetCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = extra.gold
                )
            }
        }
    }
}

data class MiqatNavItem(
    val index: Int,
    val label: String,
    val icon: ImageVector?,
    val drawableRes: Int? = null
)

/**
 * Modern Material 3 Bottom Navigation Bar with rounded top corners, soft elevation,
 * and Emerald Pill Indicator for the active tab.
 */
@Composable
fun MiqatBottomNavBar(
    selectedTab: Int,
    isArabic: Boolean,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val extra = LocalMiqatColors.current
    val items = listOf(
        MiqatNavItem(0, if (isArabic) "الرئيسية" else "Home", Icons.Rounded.Home),
        MiqatNavItem(1, if (isArabic) "المصحف" else "Quran", Icons.Rounded.MenuBook),
        MiqatNavItem(2, if (isArabic) "الأذكار" else "Adhkar", Icons.Rounded.AutoAwesome),
        MiqatNavItem(3, if (isArabic) "الجدول" else "Plan", Icons.Rounded.CalendarMonth),
        MiqatNavItem(4, if (isArabic) "الصلاة" else "Prayer", Icons.Rounded.Mosque),
        MiqatNavItem(5, if (isArabic) "الإدارة" else "Admin", Icons.Rounded.AdminPanelSettings),
        MiqatNavItem(6, if (isArabic) "مسلم AI" else "AI", null, R.drawable.muslim_ai_badge)
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extra.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val active = selectedTab == item.index
                val pillColor by animateColorAsState(
                    targetValue = if (active) extra.pillIndicator else Color.Transparent,
                    animationSpec = tween(220),
                    label = "pillColor"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (active) MaterialTheme.colorScheme.primary else extra.subtleText,
                    animationSpec = tween(220),
                    label = "iconTint"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectTab(item.index) }
                        .padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(pillColor)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.drawableRes != null) {
                            Image(
                                painter = painterResource(id = item.drawableRes),
                                contentDescription = item.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                            )
                        } else if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (active) MaterialTheme.colorScheme.primary else extra.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
