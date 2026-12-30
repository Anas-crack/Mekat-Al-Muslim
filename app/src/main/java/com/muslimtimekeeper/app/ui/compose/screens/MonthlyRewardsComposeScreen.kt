package com.muslimtimekeeper.app.ui.compose.screens

import android.content.Context
import android.view.Window
import androidx.activity.ComponentDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.muslimtimekeeper.app.core.LinkedScheduleTask
import com.muslimtimekeeper.app.core.MonthlyRewardsUiState
import com.muslimtimekeeper.app.core.MonthlyRewardsViewModel
import com.muslimtimekeeper.app.core.PrefsStore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// Exact Color Tokens
private val WarmCreamBg = Color(0xFFF7F3EB)
private val EmeraldDark = Color(0xFF06382B)
private val EmeraldMid = Color(0xFF0C5944)
private val EmeraldVelvet = Color(0xFF083D2F)
private val GoldPrimary = Color(0xFFD4AF37)
private val GoldBright = Color(0xFFF3E5AB)
private val GoldDeep = Color(0xFFB58B22)
private val PureWhiteCard = Color(0xFFFFFFFF)
private val GiftPaperCream = Color(0xFFFDF9F0)
private val ActiveWeekCream = Color(0xFFF6EBD4)
private val TextEmeraldDark = Color(0xFF0F2D24)
private val TextMutedWarm = Color(0xFF5C6B64)
private val AlertRed = Color(0xFFD9383A)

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
            IslamicGeometricWatermark(modifier = Modifier.fillMaxSize())

            Column(modifier = Modifier.fillMaxSize()) {
                RewardsIslamicArchHeader(
                    subtitle = if (isParentTab) "لوحة ولي الأمر — منح الجوائز" else "متابعة جوائز الأبناء",
                    onBack = onBack
                )

                RoleSwitcherBar(
                    isParentTab = isParentTab,
                    hasNotification = state.hasUnreadParentNotification || state.isPendingParentReview,
                    onSelectChild = {
                        isParentTab = false
                        MonthlyRewardsViewModel.refreshFromSchedule()
                    },
                    onSelectParent = {
                        isParentTab = true
                        MonthlyRewardsViewModel.refreshFromSchedule()
                        MonthlyRewardsViewModel.markParentNotificationSeen()
                    }
                )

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

            // Full-Screen 6-Stage Cinematic Gift Opening Overlay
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
// SUBTLE ISLAMIC GEOMETRIC PATTERN BACKGROUND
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
            .height(114.dp)
            .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldMid)))
    ) {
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
                style = Stroke(width = 2.5.dp.toPx())
            )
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
                    .padding(start = 10.dp, top = 14.dp)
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
                .padding(top = 14.dp),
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
// ROLE SWITCHER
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
// CHILD REWARDS SCREEN
// =========================================================================
@Composable
private fun ChildRewardsScreenContent(state: MonthlyRewardsUiState) {
    MonthlyPointsRingCard(state = state)

    if (!state.isMonthComplete) {
        ChildScheduleLinkedTasksCard(state = state)
    }

    WeeklyProgressSection(state = state)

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
        state.isPendingParentReview -> "أتممت مهام الجدول للأسبوع ${state.currentWeek}! بانتظار موافقة ولي الأمر 🔔"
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
                verticalAlignment = Alignment.CenterVertically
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

                    drawArc(
                        color = Color(0xFFEBE4D5),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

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
private fun ChildScheduleLinkedTasksCard(state: MonthlyRewardsUiState) {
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مهام الجدول للأسبوع ${state.currentWeek}",
                        color = TextEmeraldDark,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "مرتبطة مباشرة بجدولك الحقيقي في التطبيق",
                        color = TextMutedWarm,
                        fontSize = 11.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (state.isAllTasksDone) EmeraldMid else ActiveWeekCream
                ) {
                    Text(
                        text = "${state.completedTaskCount} / ${state.totalTaskCount}",
                        color = if (state.isAllTasksDone) GoldBright else GoldDeep,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.linkedTasks.forEach { task ->
                    ScheduleTaskRow(
                        task = task,
                        onToggle = { MonthlyRewardsViewModel.toggleLinkedTask(task.id) }
                    )
                }
            }

            if (state.isPendingParentReview) {
                Text(
                    text = "🔔 تم إتمام مهام الجدول وإرسال إشعار فوري لولي الأمر لمنحك 10 نقاط!",
                    color = EmeraldMid,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ScheduleTaskRow(
    task: LinkedScheduleTask,
    onToggle: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onToggle() },
        shape = RoundedCornerShape(14.dp),
        color = if (task.isDone) EmeraldDark else WarmCreamBg,
        border = BorderStroke(1.dp, if (task.isDone) GoldPrimary else GoldPrimary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (task.isDone) GoldBright else TextMutedWarm,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = task.title,
                    color = if (task.isDone) Color.White else TextEmeraldDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Text(
                text = task.timeLabel,
                color = if (task.isDone) GoldBright else TextMutedWarm,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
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
            WeekProgressRowCard(weekNumber = week, isCompleted = isCompleted, isCurrent = isCurrent)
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
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(17.dp))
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
                    Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(22.dp))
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
                Icon(Icons.Rounded.LockClock, contentDescription = null, tint = TextMutedWarm, modifier = Modifier.size(20.dp))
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
        Canvas(modifier = Modifier.matchParentSize()) {
            val inset = 12.dp.toPx()
            val corner = 26.dp.toPx()
            val c = GoldPrimary.copy(alpha = 0.65f)
            drawRoundRect(
                color = GoldPrimary.copy(alpha = 0.35f),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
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
            GiftChest3DStage(
                lidOpenFraction = 0f,
                keyInsertFraction = 0f,
                keyTurnDegrees = 0f,
                shackleLiftFraction = 0f,
                glowAlpha = 0.18f,
                showKey = false,
                modifier = Modifier.size(width = 176.dp, height = 148.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "هدية الشهر السرية",
                color = GoldBright,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold
            )

            Spacer(modifier = Modifier.height(4.dp))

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
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDark),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("🎁 افتح هديتك الآن!", fontWeight = FontWeight.ExtraBold)
                    }
                }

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
    if (state.isPendingParentReview) {
        ParentWeeklyCompleteBanner(weekNumber = state.currentWeek)
    }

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
                    "مهام الجدول الفعلية للأسبوع ${state.currentWeek}:"
                },
                color = TextMutedWarm,
                fontSize = 13.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.linkedTasks.forEach { t ->
                    ParentTaskStatusRow(title = "${t.title} (${t.timeLabel})", completed = t.isDone)
                }
            }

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
                        else -> "بانتظار إتمام مهام الجدول (${state.completedTaskCount}/${state.totalTaskCount})"
                    },
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }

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
                    text = "مهام الجدول للأسبوع $weekNumber مكتملة — بانتظار مراجعتك ومنح النقاط.",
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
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
                fontSize = 13.sp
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
// 3/4 GOLDEN GIFT CHEST + EMERALD VELVET INTERIOR + RIGHT-SIDE PADLOCK & KEY
// =========================================================================
@Composable
private fun GiftChest3DStage(
    lidOpenFraction: Float,
    keyInsertFraction: Float,
    keyTurnDegrees: Float,
    shackleLiftFraction: Float,
    glowAlpha: Float,
    showKey: Boolean,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density

    // Single shared coordinate Box for Chest + Velvet Interior + Hinged Lid + Right-Side Padlock + Horizontal Key
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        // Layer 1: Soft Focused Golden Glow (strictly capped <= 0.35f) + 3/4 Metallic Chest Body + Emerald Velvet Interior
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.44f
            val baseTop = h * 0.44f
            val boxW = w * 0.50f
            val boxH = h * 0.40f
            val bevel = w * 0.08f
            val boxLeft = cx - boxW / 2f
            val boxRight = cx + boxW / 2f

            // Stage 4: Soft focused golden halo around open chest interior (alpha <= 0.35f)
            val safeGlow = glowAlpha.coerceIn(0f, 0.35f)
            if (safeGlow > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GoldBright.copy(alpha = safeGlow),
                            GoldPrimary.copy(alpha = safeGlow * 0.45f),
                            Color.Transparent
                        ),
                        center = Offset(cx, baseTop + boxH * 0.15f),
                        radius = w * 0.46f
                    ),
                    radius = w * 0.46f,
                    center = Offset(cx, baseTop + boxH * 0.15f)
                )
            }

            // Emerald Velvet Interior (#083D2F) visible inside top opening as lid opens
            val interiorPath = Path().apply {
                moveTo(boxLeft + bevel * 0.45f, baseTop - bevel * 0.55f)
                lineTo(boxRight + bevel * 0.45f, baseTop - bevel * 0.55f)
                lineTo(boxRight, baseTop + 4.dp.toPx())
                lineTo(boxLeft, baseTop + 4.dp.toPx())
                close()
            }
            drawPath(interiorPath, color = EmeraldVelvet)
            drawPath(
                interiorPath,
                color = GoldPrimary.copy(alpha = 0.75f),
                style = Stroke(width = 1.6.dp.toPx())
            )

            // 3/4 Right Side Wall (depth face)
            val rightFace = Path().apply {
                moveTo(boxRight, baseTop)
                lineTo(boxRight + bevel, baseTop - bevel * 0.72f)
                lineTo(boxRight + bevel, baseTop + boxH - bevel * 0.72f)
                lineTo(boxRight, baseTop + boxH)
                close()
            }
            drawPath(
                rightFace,
                brush = Brush.verticalGradient(listOf(GoldPrimary, GoldDeep, Color(0xFF7D5C12)))
            )

            // Front Beveled Metallic Gold Face
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(GoldBright, GoldPrimary, GoldDeep),
                    start = Offset(boxLeft, baseTop),
                    end = Offset(boxRight, baseTop + boxH)
                ),
                topLeft = Offset(boxLeft, baseTop),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            // Beveled inner metallic highlight border
            drawRoundRect(
                color = GoldBright.copy(alpha = 0.65f),
                topLeft = Offset(boxLeft + 3.dp.toPx(), baseTop + 3.dp.toPx()),
                size = Size(boxW - 6.dp.toPx(), boxH - 6.dp.toPx()),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Vertical Center Ribbon
            drawRect(
                brush = Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldDeep)),
                topLeft = Offset(cx - boxW * 0.11f, baseTop),
                size = Size(boxW * 0.22f, boxH)
            )
        }

        // Layer 2 (Stage 3): Hinged Lid rotating backward around top hinge (TransformOrigin(0.5f, 0f), cameraDistance = 12 * density)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    cameraDistance = 12f * density
                    transformOrigin = TransformOrigin(0.5f, 0.36f)
                    rotationX = -110f * lidOpenFraction
                }
        ) {
            val w = size.width
            val h = size.height
            val cx = w * 0.44f
            val lidW = w * 0.54f
            val lidH = h * 0.13f
            val bevel = w * 0.08f
            val lidLeft = cx - lidW / 2f
            val lidTop = h * 0.33f

            // 3/4 Top surface of lid
            val lidTopFace = Path().apply {
                moveTo(lidLeft, lidTop)
                lineTo(lidLeft + bevel, lidTop - bevel * 0.65f)
                lineTo(lidLeft + lidW + bevel, lidTop - bevel * 0.65f)
                lineTo(lidLeft + lidW, lidTop)
                close()
            }
            drawPath(
                lidTopFace,
                brush = Brush.horizontalGradient(listOf(GoldPrimary, GoldBright, GoldPrimary))
            )

            // Front bevel of lid
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(GoldDeep, GoldBright, GoldPrimary, GoldDeep)),
                topLeft = Offset(lidLeft, lidTop),
                size = Size(lidW, lidH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )

            // Ribbon Bow on Top of Lid
            val bowLeft = Path().apply {
                moveTo(cx + bevel * 0.4f, lidTop - bevel * 0.25f)
                cubicTo(cx - 22.dp.toPx(), lidTop - 24.dp.toPx(), cx - 28.dp.toPx(), lidTop - 2.dp.toPx(), cx + bevel * 0.4f, lidTop)
            }
            val bowRight = Path().apply {
                moveTo(cx + bevel * 0.4f, lidTop - bevel * 0.25f)
                cubicTo(cx + 26.dp.toPx(), lidTop - 24.dp.toPx(), cx + 32.dp.toPx(), lidTop - 2.dp.toPx(), cx + bevel * 0.4f, lidTop)
            }
            drawPath(bowLeft, color = GoldBright, style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round))
            drawPath(bowRight, color = GoldBright, style = Stroke(width = 3.8.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(color = GoldPrimary, radius = 4.5.dp.toPx(), center = Offset(cx + bevel * 0.4f, lidTop - 2.dp.toPx()))
        }

        // Layer 3 (Stages 1 & 2): Right-Side Metallic Golden Padlock + Straight Horizontal Key Insertion & 90° Turn
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.44f
            val boxRight = cx + w * 0.25f
            val lockCenterX = boxRight + w * 0.045f
            val lockCenterY = h * 0.62f
            val lockW = 26.dp.toPx()
            val lockH = 24.dp.toPx()

            val lockFade = (1f - lidOpenFraction * 1.4f).coerceIn(0f, 1f)
            if (lockFade > 0.02f) {
                // Lifting Shackle (Stage 2 unlock motion)
                val shackleLiftPx = 7.dp.toPx() * shackleLiftFraction
                drawArc(
                    color = GoldBright.copy(alpha = lockFade),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(lockCenterX - lockW * 0.30f, lockCenterY - lockH * 0.85f - shackleLiftPx),
                    size = Size(lockW * 0.60f, lockH * 0.78f),
                    style = Stroke(width = 3.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Metallic Padlock Body on the RIGHT side of the box
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(GoldBright.copy(alpha = lockFade), GoldPrimary.copy(alpha = lockFade), GoldDeep.copy(alpha = lockFade))
                    ),
                    topLeft = Offset(lockCenterX - lockW / 2f, lockCenterY - lockH * 0.36f),
                    size = Size(lockW, lockH),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                // Keyhole on right side of padlock
                drawCircle(
                    color = EmeraldDark.copy(alpha = lockFade),
                    radius = 3.2.dp.toPx(),
                    center = Offset(lockCenterX, lockCenterY + lockH * 0.05f)
                )
                drawRect(
                    color = EmeraldDark.copy(alpha = lockFade),
                    topLeft = Offset(lockCenterX - 1.4.dp.toPx(), lockCenterY + lockH * 0.06f),
                    size = Size(2.8.dp.toPx(), 6.dp.toPx())
                )

                // Stage 2: Ornate Golden Key gliding in a 100% straight horizontal line into the keyhole & turning 90°
                if (showKey) {
                    val startTipX = w * 0.96f
                    val endTipX = lockCenterX + 2.dp.toPx()
                    val tipX = startTipX + (endTipX - startTipX) * keyInsertFraction
                    val keyY = lockCenterY + lockH * 0.08f // 100% straight horizontal alignment with keyhole!
                    val shaftLen = 30.dp.toPx()

                    rotate(degrees = keyTurnDegrees, pivot = Offset(tipX, keyY)) {
                        // Key shaft
                        drawLine(
                            brush = Brush.horizontalGradient(listOf(GoldBright, GoldPrimary, GoldDeep)),
                            start = Offset(tipX, keyY),
                            end = Offset(tipX + shaftLen, keyY),
                            strokeWidth = 3.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        // Key teeth entering lock
                        drawLine(
                            color = GoldBright.copy(alpha = lockFade),
                            start = Offset(tipX + 4.dp.toPx(), keyY),
                            end = Offset(tipX + 4.dp.toPx(), keyY + 5.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx()
                        )
                        drawLine(
                            color = GoldBright.copy(alpha = lockFade),
                            start = Offset(tipX + 9.dp.toPx(), keyY),
                            end = Offset(tipX + 9.dp.toPx(), keyY + 4.dp.toPx()),
                            strokeWidth = 2.4.dp.toPx()
                        )
                        // Ornate Key Bow (Handle)
                        drawCircle(
                            color = GoldPrimary.copy(alpha = lockFade),
                            radius = 9.dp.toPx(),
                            center = Offset(tipX + shaftLen + 8.dp.toPx(), keyY),
                            style = Stroke(width = 3.2.dp.toPx())
                        )
                        drawCircle(
                            color = GoldBright.copy(alpha = lockFade),
                            radius = 3.dp.toPx(),
                            center = Offset(tipX + shaftLen + 8.dp.toPx(), keyY)
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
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
// 6-STAGE CINEMATIC GIFT OPENING + TWO-WAVE CONFETTI + FIRST-PERSON DIVE
// =========================================================================
private data class ConfettiParticle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spinSpeed: Float,
    val isStar: Boolean,
    val wave: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CinematicGiftRevealOverlay(
    giftText: String,
    isPreview: Boolean,
    onDismiss: () -> Unit
) {
    // Coroutine + Animatable choreography across all 6 sequential stages
    val boxAppearAnim = remember { Animatable(0.86f) }
    val keyInsertAnim = remember { Animatable(0f) }
    val keyTurnAnim = remember { Animatable(0f) }
    val shackleLiftAnim = remember { Animatable(0f) }
    val lidOpenAnim = remember { Animatable(0f) }
    val glowAnim = remember { Animatable(0f) }
    val wave1Anim = remember { Animatable(0f) }
    val wave2Anim = remember { Animatable(0f) }
    val diveScaleAnim = remember { Animatable(1f) }
    val diveTranslateYAnim = remember { Animatable(0f) }
    val paperAlphaAnim = remember { Animatable(0f) }
    var revealedWordCount by remember { mutableIntStateOf(0) }

    val displayGiftText = remember(giftText, isPreview) {
        val clean = giftText.trim().ifBlank { "هدية شهرية مميزة من ولي الأمر" }
        if (isPreview) "$clean (معاينة)" else clean
    }
    val words = remember(displayGiftText) {
        displayGiftText.split(Regex("\\s+")).filter { it.isNotBlank() }
    }

    val particles = remember {
        val palette = listOf(GoldBright, GoldPrimary, EmeraldMid, Color(0xFFFFD166), Color(0xFF4ECDC4), Color(0xFFFF8A65), Color.White)
        List(84) { idx ->
            ConfettiParticle(
                angle = -165f + Random.nextFloat() * 150f, // upward celebratory fan
                speed = 240f + Random.nextFloat() * 440f,
                size = 6f + Random.nextFloat() * 9f,
                color = palette[idx % palette.size],
                spinSpeed = (Random.nextFloat() - 0.5f) * 560f,
                isStar = idx % 3 == 0,
                wave = if (idx < 44) 1 else 2
            )
        }
    }

    LaunchedEffect(Unit) {
        // STAGE 1: Full Box Framing (centered, crisp 3/4 view)
        boxAppearAnim.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        delay(220)

        // STAGE 2: Side Key Horizontal Insertion -> 90° Turn -> Shackle Unlock
        keyInsertAnim.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        delay(80)
        launch { keyTurnAnim.animateTo(90f, tween(320, easing = FastOutSlowInEasing)) }
        delay(120)
        shackleLiftAnim.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium))
        delay(160)

        // STAGE 3: Hinged Lid Open Backward (-110° around top hinge, stays fully visible)
        launch {
            lidOpenAnim.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
        }

        // STAGE 4: Soft Focused Golden Glow (alpha <= 0.35f)
        launch {
            delay(140)
            glowAnim.animateTo(0.34f, tween(500, easing = FastOutSlowInEasing))
        }

        // STAGE 5: Two-Wave Canvas Confetti Burst
        launch {
            delay(180)
            wave1Anim.animateTo(1f, tween(1850, easing = FastOutSlowInEasing))
        }
        launch {
            delay(500)
            wave2Anim.animateTo(1f, tween(1850, easing = FastOutSlowInEasing))
        }

        delay(700)

        // STAGE 6: First-Person Dive into Emerald Velvet Interior + Word-by-Word Gift Paper Reveal
        launch { diveScaleAnim.animateTo(1.38f, tween(650, easing = FastOutSlowInEasing)) }
        launch { diveTranslateYAnim.animateTo(-70f, tween(650, easing = FastOutSlowInEasing)) }
        delay(280)
        paperAlphaAnim.animateTo(1f, tween(420))

        // Reveal gift text word by word
        for (i in 1..words.size) {
            revealedWordCount = i
            delay(135)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xF5041D16), EmeraldVelvet.copy(alpha = 0.97f), Color(0xF5031712))
                )
            )
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center
    ) {
        // Two-Wave Confetti Burst Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val origin = Offset(size.width / 2f, size.height * 0.43f)
            fun drawWave(progress: Float, waveId: Int) {
                if (progress <= 0.01f) return
                val fade = (1f - (progress - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
                for (p in particles) {
                    if (p.wave != waveId) continue
                    val rad = p.angle * PI / 180.0
                    val dist = p.speed * progress
                    val gravity = 390f * progress * progress
                    val px = origin.x + (cos(rad) * dist).toFloat()
                    val py = origin.y + (sin(rad) * dist).toFloat() + gravity
                    val col = p.color.copy(alpha = fade)
                    rotate(degrees = p.spinSpeed * progress, pivot = Offset(px, py)) {
                        if (p.isStar) {
                            drawFourPointStar(Offset(px, py), p.size, col)
                        } else {
                            drawRoundRect(
                                color = col,
                                topLeft = Offset(px - p.size / 2f, py - p.size / 2f),
                                size = Size(p.size, p.size * 1.45f),
                                cornerRadius = CornerRadius(2f, 2f)
                            )
                        }
                    }
                }
            }
            drawWave(wave1Anim.value, 1)
            drawWave(wave2Anim.value, 2)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Framed 3/4 Golden Gift Chest with First-Person Dive Transform
            GiftChest3DStage(
                lidOpenFraction = lidOpenAnim.value,
                keyInsertFraction = keyInsertAnim.value,
                keyTurnDegrees = keyTurnAnim.value,
                shackleLiftFraction = shackleLiftAnim.value,
                glowAlpha = glowAnim.value,
                showKey = true,
                modifier = Modifier
                    .size(width = 252.dp, height = 212.dp)
                    .graphicsLayer {
                        val s = boxAppearAnim.value * diveScaleAnim.value
                        scaleX = s
                        scaleY = s
                        translationY = diveTranslateYAnim.value
                    }
            )

            // Stage 6: Warm Cream Gift Paper (#FDF9F0) with Word-by-Word Reveal
            if (paperAlphaAnim.value > 0.02f) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = paperAlphaAnim.value
                            translationY = (1f - paperAlphaAnim.value) * 28f
                        },
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = GiftPaperCream),
                    border = BorderStroke(1.8.dp, GoldPrimary),
                    elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Ornate Golden Emblem
                        Surface(
                            shape = CircleShape,
                            color = EmeraldDark,
                            border = BorderStroke(1.5.dp, GoldPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.padding(10.dp).size(24.dp)
                            )
                        }

                        Text(
                            text = "✦ هدية الشهر السرية ✦",
                            color = GoldDeep,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        // Word-by-Word Animated Reveal (Fade In + Slight Slide Up)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            words.forEachIndexed { idx, word ->
                                val visible = idx < revealedWordCount
                                val wordAlpha by animateFloatAsState(
                                    targetValue = if (visible) 1f else 0f,
                                    animationSpec = tween(260),
                                    label = "wordAlpha_$idx"
                                )
                                val wordOffsetY by animateFloatAsState(
                                    targetValue = if (visible) 0f else 14f,
                                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                                    label = "wordSlide_$idx"
                                )
                                Text(
                                    text = word,
                                    color = TextEmeraldDark,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.graphicsLayer {
                                        alpha = wordAlpha
                                        translationY = wordOffsetY
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldDark,
                                contentColor = GoldBright
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text(
                                text = "ممتاز، شكراً!",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
