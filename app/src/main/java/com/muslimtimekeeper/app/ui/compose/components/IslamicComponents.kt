package com.muslimtimekeeper.app.ui.compose.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.R
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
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
    content: @Composable ColumnScope.() -> Unit
) {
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
            .height(172.dp)
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Vertical emerald gradient backdrop
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(darkGreen, midGreen, Color(0xFF0E6A51))
                )
            )

            // Subtle geometric 8-point Islamic star accents in top corners
            fun drawIslamicStar(cx: Float, cy: Float, radius: Float, alpha: Float) {
                val starPath = Path()
                val points = 16
                for (i in 0 until points) {
                    val r = if (i % 2 == 0) radius else radius * 0.56f
                    val angle = (i * 22.5) * Math.PI / 180.0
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

            // Delicate pointed Mosque Arch frame line inside header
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

            // Bottom subtle golden trim arc
            val bottomTrim = Path().apply {
                moveTo(0f, h - 3f)
                quadraticBezierTo(w * 0.5f, h - 18f, w, h - 3f)
            }
            drawPath(
                path = bottomTrim,
                color = goldColor.copy(alpha = 0.55f),
                style = Stroke(width = 2.5f)
            )
            // Soft bottom highlight blend
            drawRect(
                color = bgBelow.copy(alpha = 0.04f),
                topLeft = Offset(0f, h - 4f),
                size = Size(w, 4f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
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

                // Location Pill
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
                    color = goldColor.copy(alpha = 0.20f),
                    border = BorderStroke(1.dp, goldColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "✦ ميقات المسلم",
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
 * Prominent Next-Prayer Card with animated Golden Circular Progress Countdown drawn via Canvas.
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
        targetValue = progressFraction.coerceIn(0.03f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "prayerProgress"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCardClick() },
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, extra.gold.copy(alpha = 0.55f)),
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
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.4f))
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

                Spacer(modifier = Modifier.width(12.dp))

                // Circular Progress Countdown Ring
                Box(
                    modifier = Modifier.size(106.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 8.dp.toPx()
                        val pad = strokeW / 2f
                        val arcSize = Size(size.width - strokeW, size.height - strokeW)
                        val topLeft = Offset(pad, pad)

                        // Track circle
                        drawArc(
                            color = Color.White.copy(alpha = 0.16f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        // Golden progress arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(extra.gold, extra.goldLight, extra.gold)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = countdownHms,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 14.sp,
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
