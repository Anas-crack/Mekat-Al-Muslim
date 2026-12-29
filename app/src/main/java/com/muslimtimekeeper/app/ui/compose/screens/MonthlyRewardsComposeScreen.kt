package com.muslimtimekeeper.app.ui.compose.screens

import androidx.activity.ComponentDialog
import android.content.Context
import android.view.Window
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.MonthlyRewardsUiState
import com.muslimtimekeeper.app.core.MonthlyRewardsViewModel
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.RewardTaskType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Exact Color Tokens for Monthly Rewards System
private val WarmCreamBg = Color(0xFFF7F3EB)
private val EmeraldDark = Color(0xFF06382B)
private val EmeraldMid = Color(0xFF0C5944)
private val GoldPrimary = Color(0xFFD4AF37)
private val GoldBright = Color(0xFFF3E5AB)
private val GoldDeep = Color(0xFFB58B22)
private val PureWhiteCard = Color(0xFFFFFFFF)
private val ActiveWeekCream = Color(0xFFF6EBD4)
private val TextEmeraldDark = Color(0xFF0F2D24)
private val TextMutedWarm = Color(0xFF5C6B64)
private val AlertRed = Color(0xFFD9383A)

/**
 * Full-screen Dialog launcher so ParentCommandCenterDialog or any Activity can open
 * the Compose Monthly Rewards System directly on either Child or Parent view.
 */
object MonthlyRewardsDialog {
    fun show(context: Context, store: PrefsStore, startOnParentTab: Boolean = false) {
        MonthlyRewardsViewModel.bind(store)
        val dlg = ComponentDialog(context, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val composeView = ComposeView(context).apply {
            setContent {
                MonthlyRewardsRootScreen(
                    store = store,
                    initialParentMode = startOnParentTab,
                    onBack = { dlg.dismiss() }
                )
            }
        }
        dlg.setContentView(composeView)
        dlg.show()
    }
}

@Composable
fun MonthlyRewardsRootScreen(
    store: PrefsStore,
    initialParentMode: Boolean = false,
    onBack: (() -> Unit)? = null
) {
    LaunchedEffect(store) {
        MonthlyRewardsViewModel.bind(store)
    }

    val state by MonthlyRewardsViewModel.uiState.collectAsState()
    var isParentTab by remember { mutableStateOf(initialParentMode) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WarmCreamBg)
        ) {
            // Subtle Islamic Geometric Background Watermark (Canvas)
            IslamicGeometricWatermark(modifier = Modifier.fillMaxSize())

            Column(modifier = Modifier.fillMaxSize()) {
                // Islamic Emerald Arch Top Header
                RewardsIslamicArchHeader(
                    subtitle = if (isParentTab) "لوحة ولي الأمر — منح الجوائز" else "متابعة جوائز الأبناء",
                    onBack = onBack
                )

                // Segmented Role Switcher (Child View vs Parent Dashboard with live red badge)
                RoleSwitcherBar(
                    isParentTab = isParentTab,
                    hasNotification = state.hasUnreadParentNotification || state.isPendingParentReview,
                    onSelectChild = { isParentTab = false },
                    onSelectParent = {
                        isParentTab = true
                        MonthlyRewardsViewModel.markParentNotificationSeen()
                    }
                )

                // Main Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (isParentTab) {
                        ParentRewardsDashboardContent(state = state)
                    } else {
                        ChildRewardsScreenContent(state = state)
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            // Full-Screen Cinematic 3D Gift Opening + Confetti Celebration Overlay
            AnimatedVisibility(
                visible = state.showCelebrationOverlay,
                enter = fadeIn(tween(260)),
                exit = fadeOut(tween(220))
            ) {
                CinematicGiftRevealOverlay(
                    giftText = state.secretGiftTitle,
                    isPreview = state.isPreviewCelebration,
                    onDismiss = { MonthlyRewardsViewModel.dismissCelebrationOverlay() }
                )
            }
        }
    }
}

// =========================================================================
// SUBTLE ISLAMIC GEOMETRIC PATTERN BACKGROUND (PURE CANVAS)
// =========================================================================
@Composable
private fun IslamicGeometricWatermark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val step = 110.dp.toPx()
        val strokeColor = GoldPrimary.copy(alpha = 0.08f)
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2

        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * step + if (r % 2 == 1) step / 2f else 0f
                val cy = r * step
                val rad = step * 0.34f
                val path = Path()
                for (i in 0 until 8) {
                    val outerAngle = (i * 45.0) * PI / 180.0
                    val innerAngle = (i * 45.0 + 22.5) * PI / 180.0
                    val ox = cx + (cos(outerAngle) * rad).toFloat()
                    val oy = cy + (sin(outerAngle) * rad).toFloat()
                    val ix = cx + (cos(innerAngle) * rad * 0.56f).toFloat()
                    val iy = cy + (sin(innerAngle) * rad * 0.56f).toFloat()
                    if (i == 0) path.moveTo(ox, oy) else path.lineTo(ox, oy)
                    path.lineTo(ix, iy)
                }
                path.close()
                drawPath(path, color = strokeColor, style = Stroke(width = 1.2.dp.toPx()))
            }
        }
    }
}

// =========================================================================
// ISLAMIC EMERALD ARCH HEADER
// =========================================================================
@Composable
private fun RewardsIslamicArchHeader(
    subtitle: String,
    onBack: (() -> Unit)?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp)
            .background(
                Brush.verticalGradient(listOf(EmeraldDark, EmeraldMid))
            )
    ) {
        // Golden Islamic Ogee Arch Outline
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val archPath = Path().apply {
                moveTo(w * 0.10f, h)
                lineTo(w * 0.10f, h * 0.56f)
                cubicTo(w * 0.10f, h * 0.22f, w * 0.34f, h * 0.16f, w * 0.50f, h * 0.04f)
                cubicTo(w * 0.66f, h * 0.16f, w * 0.90f, h * 0.22f, w * 0.90f, h * 0.56f)
                lineTo(w * 0.90f, h)
            }
            drawPath(
                path = archPath,
                brush = Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldPrimary, GoldDeep)),
                style = Stroke(width = 2.6.dp.toPx())
            )
            // Bottom golden hairline
            drawLine(
                brush = Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldDeep)),
                start = Offset(0f, h - 1.5.dp.toPx()),
                end = Offset(w, h - 1.5.dp.toPx()),
                strokeWidth = 3.dp.toPx()
            )
        }

        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp, top = 16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowForwardIos,
                    contentDescription = "رجوع",
                    tint = GoldBright,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "ميقات المسلم",
                color = GoldBright,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// =========================================================================
// ROLE SWITCHER (CHILD VIEW / PARENT DASHBOARD WITH PULSING BADGE)
// =========================================================================
@Composable
private fun RoleSwitcherBar(
    isParentTab: Boolean,
    hasNotification: Boolean,
    onSelectChild: () -> Unit,
    onSelectParent: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = RoundedCornerShape(16.dp),
        color = PureWhiteCard,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Child Tab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (!isParentTab) EmeraldDark else Color.Transparent)
                    .clickable { onSelectChild() }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "👦 واجهة الابن",
                    color = if (!isParentTab) GoldBright else TextEmeraldDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            // Parent Tab with Red Notification Badge
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isParentTab) EmeraldDark else Color.Transparent)
                    .clickable { onSelectParent() }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "🛡️ لوحة ولي الأمر",
                        color = if (isParentTab) GoldBright else TextEmeraldDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    if (hasNotification) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(AlertRed)
                        )
                    }
                }
            }
        }
    }
}

// =========================================================================
// CHILD REWARDS SCREEN (MATCHING 33755.jpg)
// =========================================================================
@Composable
private fun ChildRewardsScreenContent(state: MonthlyRewardsUiState) {
    // 1. Monthly Prize Points Card with Golden SweepGradient Ring
    MonthlyPointsRingCard(state = state)

    // 2. Interactive Current Week Tasks (Prayer, Adhkar, Study -> triggers Parent notification at 3/3)
    if (!state.isMonthComplete) {
        ChildWeeklyTasksCard(state = state)
    }

    // 3. Weekly Progress Section (4 Weeks)
    WeeklyProgressSection(state = state)

    // 4. Secret Monthly Gift Card (Dark Emerald + Gold Corner Ornaments + Canvas 3D Gift Box & Lock)
    SecretMonthlyGiftCard(state = state)
}

@Composable
private fun MonthlyPointsRingCard(state: MonthlyRewardsUiState) {
    val animatedSweep by animateFloatAsState(
        targetValue = (state.totalPoints.toFloat() / state.targetPoints.toFloat()).coerceIn(0f, 1f) * 360f,
        animationSpec = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
        label = "ringSweep"
    )

    val motivationalText = when {
        state.isMonthComplete -> "ما شاء الله! أكملت 40 نقطة وجاهز لفتح هدية الشهر 🎉"
        state.isPendingParentReview -> "أتممت مهام الأسبوع ${state.currentWeek}! بانتظار موافقة ولي الأمر 🔔"
        state.remainingWeeks == 1 -> "متبقي أسبوع واحد لفتح الهدية!"
        else -> "متبقي ${state.remainingWeeks} أسابيع لفتح هدية الشهر السرية!"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = GoldPrimary.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Icon(
                    imageVector = Icons.Rounded.WorkspacePremium,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "نقاط الجوائز الشهرية",
                    color = TextEmeraldDark,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Golden Circular Progress Ring (Canvas + SweepGradient)
            Box(
                modifier = Modifier.size(182.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 16.dp.toPx()
                    val pad = strokeW / 2f + 12.dp.toPx()
                    val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val ringRadius = arcSize.width / 2f

                    // Track
                    drawArc(
                        color = Color(0xFFEBE4D5),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    // Glowing Golden SweepGradient Arc
                    if (animatedSweep > 1f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(GoldBright, GoldPrimary, GoldDeep, GoldBright),
                                center = center
                            ),
                            startAngle = -90f,
                            sweepAngle = animatedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }

                    // 4 Week Milestone Dots along the ring (at 25%, 50%, 75%, 100%)
                    for (w in 1..4) {
                        val angleDeg = -90f + w * 90f
                        val rad = angleDeg * PI / 180.0
                        val px = center.x + (cos(rad) * ringRadius).toFloat()
                        val py = center.y + (sin(rad) * ringRadius).toFloat()
                        val achieved = state.totalPoints >= w * 10
                        drawCircle(
                            color = if (achieved) GoldDeep else Color(0xFFD5CBB8),
                            radius = 7.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = if (achieved) GoldBright else Color.White,
                            radius = 3.2.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }

                    // Sparkle stars flanking the ring
                    drawFourPointStar(Offset(size.width * 0.10f, size.height * 0.24f), 9.dp.toPx(), GoldPrimary)
                    drawFourPointStar(Offset(size.width * 0.90f, size.height * 0.72f), 8.dp.toPx(), GoldPrimary)
                    drawFourPointStar(Offset(size.width * 0.86f, size.height * 0.20f), 5.dp.toPx(), GoldBright)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.totalPoints} / ${state.targetPoints}",
                        color = TextEmeraldDark,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "نقطة",
                        color = TextMutedWarm,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = motivationalText,
                color = GoldDeep,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ChildWeeklyTasksCard(state: MonthlyRewardsUiState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "مهام الأسبوع ${state.currentWeek} (إتمامها = +10 نقاط)",
                    color = TextEmeraldDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (state.weekTasks.isAllDone) EmeraldMid else ActiveWeekCream
                ) {
                    Text(
                        text = "${state.weekTasks.completedCount} / 3",
                        color = if (state.weekTasks.isAllDone) GoldBright else GoldDeep,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskCheckChip(
                    modifier = Modifier.weight(1f),
                    label = "الصلاة",
                    checked = state.weekTasks.prayerDone,
                    onClick = { MonthlyRewardsViewModel.toggleChildTask(RewardTaskType.PRAYER) }
                )
                TaskCheckChip(
                    modifier = Modifier.weight(1f),
                    label = "الأذكار",
                    checked = state.weekTasks.adhkarDone,
                    onClick = { MonthlyRewardsViewModel.toggleChildTask(RewardTaskType.ADHKAR) }
                )
                TaskCheckChip(
                    modifier = Modifier.weight(1f),
                    label = "الدروس",
                    checked = state.weekTasks.studyDone,
                    onClick = { MonthlyRewardsViewModel.toggleChildTask(RewardTaskType.STUDY) }
                )
            }

            if (state.isPendingParentReview) {
                Text(
                    text = "🔔 تم إرسال إشعار فوري لولي الأمر لمراجعة الأسبوع ومنحك 10 نقاط!",
                    color = EmeraldMid,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TaskCheckChip(
    modifier: Modifier = Modifier,
    label: String,
    checked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = if (checked) EmeraldDark else WarmCreamBg,
        border = BorderStroke(1.dp, if (checked) GoldPrimary else GoldPrimary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (checked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (checked) GoldBright else TextMutedWarm,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (checked) Color.White else TextEmeraldDark,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun WeeklyProgressSection(state: MonthlyRewardsUiState) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EventAvailable,
                contentDescription = null,
                tint = GoldDeep,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "تقدم الأسابيع (4 أسابيع)",
                color = TextEmeraldDark,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        for (week in 1..4) {
            val isCompleted = week in state.completedWeeks
            val isCurrent = !isCompleted && week == state.currentWeek
            WeekProgressRowCard(
                weekNumber = week,
                isCompleted = isCompleted,
                isCurrent = isCurrent
            )
        }
    }
}

@Composable
private fun WeekProgressRowCard(
    weekNumber: Int,
    isCompleted: Boolean,
    isCurrent: Boolean
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        if (isCompleted) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(EmeraldDark, EmeraldMid)))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = EmeraldDark,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "الأسبوع $weekNumber (+10 ✓)",
                    color = GoldBright,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else if (isCurrent) {
            // Active In-Progress Week with Dashed Golden Border (Canvas)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(ActiveWeekCream)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = GoldPrimary,
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(
                            width = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = GoldDeep,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "الأسبوع $weekNumber (قيد الإنجاز)",
                        color = GoldDeep,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(PureWhiteCard)
                    .border(1.dp, GoldPrimary.copy(alpha = 0.25f), shape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.LockClock,
                    contentDescription = null,
                    tint = TextMutedWarm,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "الأسبوع $weekNumber (قادم)",
                    color = TextMutedWarm,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SecretMonthlyGiftCard(state: MonthlyRewardsUiState) {
    val progressRatio = (state.totalPoints.toFloat() / state.targetPoints.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.verticalGradient(listOf(EmeraldDark, Color(0xFF04261D))))
            .border(1.5.dp, GoldPrimary, RoundedCornerShape(24.dp))
    ) {
        // Golden Islamic Corner Ornaments (Canvas)
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 12.dp.toPx()
            val corner = 26.dp.toPx()
            val stroke = Stroke(width = 1.4.dp.toPx())
            val c = GoldPrimary.copy(alpha = 0.65f)

            // Inner decorative frame
            drawRoundRect(
                color = GoldPrimary.copy(alpha = 0.35f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = stroke
            )

            // Four corner accents
            val pts = listOf(
                Offset(inset, inset) to Offset(inset + corner, inset + corner),
                Offset(size.width - inset, inset) to Offset(size.width - inset - corner, inset + corner),
                Offset(inset, size.height - inset) to Offset(inset + corner, size.height - inset - corner),
                Offset(size.width - inset, size.height - inset) to Offset(size.width - inset - corner, size.height - inset - corner)
            )
            pts.forEach { (p1, p2) ->
                drawLine(c, p1, Offset(p2.x, p1.y), strokeWidth = 2.dp.toPx())
                drawLine(c, p1, Offset(p1.x, p2.y), strokeWidth = 2.dp.toPx())
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Hand-Crafted Golden Gift Box + Padlock (Pure Compose Canvas)
            GoldenGiftChestCanvas(
                isLocked = !state.isMonthComplete,
                modifier = Modifier.size(128.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "هدية الشهر السرية",
                color = GoldBright,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(4.dp))

            // STRICT PRIVACY RULE: Never show gift text if points < 40 and hidden switch is ON
            Text(
                text = when {
                    state.isMonthComplete -> "مبارك! اكتملت الـ 40 نقطة — اضغط لفتح هديتك 🎁"
                    state.canRevealGiftTextToChild -> "هديتك هذا الشهر: ${state.secretGiftTitle}"
                    else -> "مقفلة حتى إتمام 40 نقطة وجدول الشهر"
                },
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Mini Progress Pill (e.g. 30 / 40 نقطة + Lock icon)
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (state.isMonthComplete) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${state.totalPoints} / ${state.targetPoints} نقطة",
                        color = GoldBright,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .width(74.dp)
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progressRatio.coerceAtLeast(0.06f))
                                .clip(RoundedCornerShape(99.dp))
                                .background(Brush.horizontalGradient(listOf(GoldPrimary, GoldBright)))
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isMonthComplete) {
                    Button(
                        onClick = { MonthlyRewardsViewModel.openUnlockedGift() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = EmeraldDark
                        ),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("🎁 افتح هديتك الآن!", fontWeight = FontWeight.ExtraBold)
                    }
                }

                // Optional Preview / Developer Test Button
                OutlinedButton(
                    onClick = { MonthlyRewardsViewModel.triggerGiftPreview() },
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("تجربة فتح الهدية ✨", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =========================================================================
// PARENT REWARDS DASHBOARD
// =========================================================================
@Composable
private fun ParentRewardsDashboardContent(state: MonthlyRewardsUiState) {
    // 1. Top Notification Banner with Animated Glowing Bell
    if (state.isPendingParentReview) {
        ParentWeeklyCompleteBanner(weekNumber = state.currentWeek)
    }

    // 2. Award Prize Points Card (3 Tasks + "10 نقاط / أسبوع" Badge + "منح 10 نقاط الآن" Button)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "منح نقاط الجوائز",
                    color = TextEmeraldDark,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = ActiveWeekCream,
                    border = BorderStroke(1.dp, GoldPrimary)
                ) {
                    Text(
                        text = "10 نقاط / أسبوع",
                        color = GoldDeep,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = if (state.isMonthComplete) {
                    "أتمّ ابنك جميع أسابيع الشهر الأربعة (40 / 40 نقطة) بنجاح!"
                } else {
                    "حالة مهام الأسبوع ${state.currentWeek} الحالية:"
                },
                color = TextMutedWarm,
                fontSize = 13.sp
            )

            // 3 Weekly Tasks Status List
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ParentTaskStatusRow("الصلاة في أوقاتها", state.weekTasks.prayerDone)
                ParentTaskStatusRow("أذكار الصباح والمساء", state.weekTasks.adhkarDone)
                ParentTaskStatusRow("الدروس والمذاكرة اليومية", state.weekTasks.studyDone)
            }

            // Wide "منح 10 نقاط الآن" Button (disabled until child finishes 3/3 and disabled after grant)
            Button(
                onClick = { MonthlyRewardsViewModel.grantWeeklyTenPoints() },
                enabled = state.canParentGrantPoints,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldDark,
                    contentColor = GoldBright,
                    disabledContainerColor = Color(0xFFDCD6C8),
                    disabledContentColor = TextMutedWarm
                )
            ) {
                Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        state.isMonthComplete -> "تم اكتمال 40 نقطة لهذا الشهر ✓"
                        state.canParentGrantPoints -> "منح 10 نقاط الآن"
                        else -> "بانتظار إتمام الابن لمهام الأسبوع (${state.weekTasks.completedCount}/3)"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

    // 3. Secret Monthly Gift Card (OutlinedTextField + Switch + 40-Point Progress Bar)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = GoldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "الهدية الشهرية المخفية",
                    color = TextEmeraldDark,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            OutlinedTextField(
                value = state.secretGiftTitle,
                onValueChange = { MonthlyRewardsViewModel.updateSecretGiftText(it) },
                label = { Text("نص الهدية (مثال: مصروف شهري أو هدية عينية)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldMid,
                    unfocusedBorderColor = GoldPrimary.copy(alpha = 0.55f),
                    focusedLabelColor = EmeraldDark
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(WarmCreamBg)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مخفية عن الابن حتى الاكتمال",
                        color = TextEmeraldDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "لا يظهر النص للابن إلا بعد بلوغ 40 نقطة",
                        color = TextMutedWarm,
                        fontSize = 12.sp
                    )
                }
                Switch(
                    checked = state.isGiftHiddenUntilComplete,
                    onCheckedChange = { MonthlyRewardsViewModel.setGiftHiddenUntilComplete(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = GoldBright,
                        checkedTrackColor = EmeraldDark
                    )
                )
            }

            // Progress bar out of 40 points
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("تقدم الابن نحو الهدية", color = TextMutedWarm, fontSize = 13.sp)
                    Text(
                        "${state.totalPoints} / ${state.targetPoints} نقطة",
                        color = EmeraldDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { (state.totalPoints.toFloat() / state.targetPoints.toFloat()).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = GoldPrimary,
                    trackColor = Color(0xFFEBE4D5)
                )
            }

            // New Month Reset Button
            OutlinedButton(
                onClick = { MonthlyRewardsViewModel.resetForNewMonth() },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextEmeraldDark)
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("بدء شهر جديد (تصفير النقاط والأسابيع)", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ParentWeeklyCompleteBanner(weekNumber: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "bellAnim")
    val bellRotation by infiniteTransition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellSwing"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDark),
        border = BorderStroke(1.5.dp, GoldPrimary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(GoldPrimary.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier
                        .size(28.dp)
                        .graphicsLayer { rotationZ = bellRotation }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أتمّ ابنك جدول الأسبوع بالكامل!",
                    color = GoldBright,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "مهام الأسبوع $weekNumber مكتملة (3/3) — بانتظار مراجعتك ومنح النقاط.",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ParentTaskStatusRow(title: String, completed: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (completed) Color(0xFFEAF5F0) else WarmCreamBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                contentDescription = null,
                tint = if (completed) EmeraldMid else TextMutedWarm,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                color = TextEmeraldDark,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp
            )
        }
        Text(
            text = if (completed) "مكتمل ✓" else "قيد التنفيذ",
            color = if (completed) EmeraldMid else TextMutedWarm,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

// =========================================================================
// HAND-CRAFTED GOLDEN GIFT CHEST + PADLOCK (PURE COMPOSE CANVAS)
// =========================================================================
@Composable
private fun GoldenGiftChestCanvas(
    isLocked: Boolean,
    modifier: Modifier = Modifier,
    lidOpenFraction: Float = 0f
) {
    val density = LocalDensity.current.density
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Radial Golden Halo + Box Body + Padlock
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.56f

            // Radiant golden aura behind chest
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(GoldBright.copy(alpha = 0.45f), GoldPrimary.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.54f
                ),
                radius = w * 0.54f,
                center = Offset(cx, cy)
            )

            // Chest Base Body
            val boxW = w * 0.56f
            val boxH = h * 0.38f
            val boxLeft = cx - boxW / 2f
            val boxTop = cy - boxH * 0.25f

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(GoldBright, GoldPrimary, GoldDeep)),
                topLeft = Offset(boxLeft, boxTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
            )
            // Vertical Center Ribbon
            drawRect(
                brush = Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldDeep)),
                topLeft = Offset(cx - boxW * 0.12f, boxTop),
                size = Size(boxW * 0.24f, boxH)
            )

            // Sparkle Stars
            drawFourPointStar(Offset(w * 0.18f, h * 0.25f), 7.dp.toPx(), GoldBright)
            drawFourPointStar(Offset(w * 0.84f, h * 0.30f), 6.dp.toPx(), GoldBright)
            drawFourPointStar(Offset(w * 0.20f, h * 0.72f), 5.dp.toPx(), GoldPrimary)

            // Side Golden Padlock (fades as lid opens)
            val lockAlpha = (1f - lidOpenFraction * 1.8f).coerceIn(0f, 1f)
            if (isLocked && lockAlpha > 0.02f) {
                val lx = boxLeft + boxW - 4.dp.toPx()
                val ly = boxTop + boxH * 0.46f
                val lw = 24.dp.toPx()
                val lh = 22.dp.toPx()
                // Shackle
                drawArc(
                    color = GoldBright.copy(alpha = lockAlpha),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(lx - lw * 0.30f, ly - lh * 0.56f),
                    size = Size(lw * 0.60f, lh * 0.75f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
                // Lock body
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(GoldBright.copy(alpha = lockAlpha), GoldPrimary.copy(alpha = lockAlpha))
                    ),
                    topLeft = Offset(lx - lw / 2f, ly - lh * 0.15f),
                    size = Size(lw, lh),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                // Keyhole
                drawCircle(
                    color = EmeraldDark.copy(alpha = lockAlpha),
                    radius = 2.8.dp.toPx(),
                    center = Offset(lx, ly + lh * 0.26f)
                )
                drawRect(
                    color = EmeraldDark.copy(alpha = lockAlpha),
                    topLeft = Offset(lx - 1.3.dp.toPx(), ly + lh * 0.28f),
                    size = Size(2.6.dp.toPx(), 5.5.dp.toPx())
                )
            }
        }

        // 3D Perspective Lid with graphicsLayer + cameraDistance
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    cameraDistance = 14f * density
                    transformOrigin = TransformOrigin(0.5f, 0.42f)
                    rotationX = -115f * lidOpenFraction
                    translationY = -18f * lidOpenFraction
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val lidW = w * 0.62f
            val lidH = h * 0.15f
            val lidLeft = cx - lidW / 2f
            val lidTop = h * 0.34f

            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldPrimary, GoldDeep)),
                topLeft = Offset(lidLeft, lidTop),
                size = Size(lidW, lidH),
                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
            )

            // Ribbon Bow Loops on Top of Lid
            val bowPathLeft = Path().apply {
                moveTo(cx, lidTop + 2.dp.toPx())
                cubicTo(cx - 24.dp.toPx(), lidTop - 22.dp.toPx(), cx - 32.dp.toPx(), lidTop + 2.dp.toPx(), cx, lidTop + 4.dp.toPx())
            }
            val bowPathRight = Path().apply {
                moveTo(cx, lidTop + 2.dp.toPx())
                cubicTo(cx + 24.dp.toPx(), lidTop - 22.dp.toPx(), cx + 32.dp.toPx(), lidTop + 2.dp.toPx(), cx, lidTop + 4.dp.toPx())
            }
            drawPath(bowPathLeft, color = GoldBright, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            drawPath(bowPathRight, color = GoldBright, style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(color = GoldPrimary, radius = 5.dp.toPx(), center = Offset(cx, lidTop + 1.dp.toPx()))
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticBezierTo(center.x, center.y, center.x + radius, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y + radius)
        quadraticBezierTo(center.x, center.y, center.x - radius, center.y)
        quadraticBezierTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

// =========================================================================
// CINEMATIC 3D GIFT OPENING + CONFETTI BURST OVERLAY (PURE COMPOSE CANVAS)
// =========================================================================
private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spinSpeed: Float,
    val isDiamond: Boolean
)

@Composable
private fun CinematicGiftRevealOverlay(
    giftText: String,
    isPreview: Boolean,
    onDismiss: () -> Unit
) {
    val shakeAnim = remember { Animatable(0f) }
    val lidOpenAnim = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.75f) }
    val cardAlpha = remember { Animatable(0f) }

    val particles = remember {
        val palette = listOf(GoldBright, GoldPrimary, EmeraldMid, Color(0xFFFFD166), Color(0xFF4ECDC4), Color.White)
        List(72) {
            ConfettiParticle(
                angle = Random.nextFloat() * 360f,
                speed = 180f + Random.nextFloat() * 440f,
                size = 6f + Random.nextFloat() * 10f,
                color = palette[it % palette.size],
                spinSpeed = (Random.nextFloat() - 0.5f) * 520f,
                isDiamond = it % 3 == 0
            )
        }
    }

    LaunchedEffect(Unit) {
        // Phase 1: Anticipation tremble
        repeat(4) {
            shakeAnim.animateTo(if (it % 2 == 0) 9f else -9f, tween(70))
        }
        shakeAnim.animateTo(0f, tween(60))

        // Phase 2: 3D Lid Flips Open + Confetti Explosion simultaneously
        launch {
            lidOpenAnim.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        }
        launch {
            burstProgress.animateTo(1f, tween(durationMillis = 1900, easing = FastOutSlowInEasing))
        }

        // Phase 3: Reveal Secret Gift Card
        delay(280)
        launch { cardAlpha.animateTo(1f, tween(420)) }
        cardScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6041E17))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        // Full-Screen Celebratory Confetti & Golden Sparks Burst (Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = burstProgress.value
            if (t > 0.01f) {
                val origin = Offset(size.width / 2f, size.height * 0.44f)
                val fade = (1f - (t - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
                for (p in particles) {
                    val rad = p.angle * PI / 180.0
                    val dist = p.speed * t
                    val gravity = 280f * t * t
                    val px = origin.x + (cos(rad) * dist).toFloat()
                    val py = origin.y + (sin(rad) * dist).toFloat() + gravity
                    val c = p.color.copy(alpha = fade)
                    rotate(degrees = p.spinSpeed * t, pivot = Offset(px, py)) {
                        if (p.isDiamond) {
                            drawFourPointStar(Offset(px, py), p.size, c)
                        } else {
                            drawRoundRect(
                                color = c,
                                topLeft = Offset(px - p.size / 2f, py - p.size / 2f),
                                size = Size(p.size, p.size * 1.45f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            GoldenGiftChestCanvas(
                isLocked = true,
                lidOpenFraction = lidOpenAnim.value,
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer { rotationZ = shakeAnim.value }
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        alpha = cardAlpha.value
                    },
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(2.dp, GoldPrimary)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isPreview) "✨ معاينة فتح الهدية ✨" else "🎉 مبارك يا بطل! 🎉",
                        color = GoldDeep,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "هدية الشهر السرية",
                        color = EmeraldDark,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ActiveWeekCream,
                        border = BorderStroke(1.dp, GoldPrimary)
                    ) {
                        Text(
                            text = if (isPreview) "🎁 (وضع المعاينة) ستظهر هنا هديتك السرية عند إتمام 40 نقطة!" else giftText,
                            color = TextEmeraldDark,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldDark,
                            contentColor = GoldBright
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("الحمد لله — إغلاق", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
    }
}
