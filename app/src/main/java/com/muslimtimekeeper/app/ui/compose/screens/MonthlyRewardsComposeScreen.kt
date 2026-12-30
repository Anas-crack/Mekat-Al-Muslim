package com.muslimtimekeeper.app.ui.compose.screens

import android.content.Context
import android.view.Window
import androidx.activity.ComponentDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.muslimtimekeeper.app.core.LinkedScheduleTask
import com.muslimtimekeeper.app.core.MonthlyRewardsUiState
import com.muslimtimekeeper.app.core.MonthlyRewardsViewModel
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.RevealStage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// =========================================================================
// EXACT COLOR TOKENS
// =========================================================================
private val WarmCreamBg = Color(0xFFF7F3EB)
private val EmeraldDark = Color(0xFF06382B)
private val EmeraldMid = Color(0xFF0C5944)
private val MintAccent = Color(0xFF16A37A)
private val GoldPrimary = Color(0xFFD4AF37)
private val GoldBright = Color(0xFFF3E5AB)
private val GoldDeep = Color(0xFF9E7B1B)
private val RibbonRed = Color(0xFFB91C1C)
private val RibbonHighlight = Color(0xFFDC2626)
private val RibbonShadow = Color(0xFF7F1D1D)
private val SkyTop = Color(0xFF071E24)
private val SkyMid = Color(0xFF0E3B3E)
private val SkyHorizon = Color(0xFF2C4A3E)
private val MarbleLight = Color(0xFFF4EDE0)
private val MarbleMid = Color(0xFFE6DAC4)
private val MarbleShadow = Color(0xFFC8B99E)
private val DoorWood = Color(0xFF0A3C30)
private val PureWhiteCard = Color(0xFFFFFFFF)
private val CertificateCream = Color(0xFFFDF9F0)
private val ActiveWeekCream = Color(0xFFF5ECD8)
private val TextDarkEmerald = Color(0xFF0F2D24)
private val TextMutedWarm = Color(0xFF5A6B64)
private val AlertRed = Color(0xFFDC2626)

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
    // 0 = لوحة ولي الأمر, 1 = واجهة الابن, 2 = تجربة فتح الهدية
    var selectedTab by remember { mutableIntStateOf(if (initialParentMode) 0 else 1) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Scaffold(
            containerColor = WarmCreamBg,
            topBar = {
                // Fixed Top Navigation outside zoomable/animated layers (high zIndex)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(30f),
                    color = EmeraldDark,
                    shadowElevation = 6.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (onBack != null) {
                                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowForwardIos,
                                        contentDescription = "رجوع",
                                        tint = GoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.width(34.dp))
                            }
                            Text(
                                text = "ميقات المسلم • الجوائز الشهرية",
                                color = GoldBright,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.width(34.dp))
                        }

                        // Fixed 3-Tab Switcher Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.08f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FixedTopTabPill(
                                modifier = Modifier.weight(1f),
                                label = "لوحة ولي الأمر",
                                selected = selectedTab == 0,
                                showRedDot = state.parentAlertPending,
                                onClick = {
                                    MonthlyRewardsViewModel.refreshFromSchedule()
                                    selectedTab = 0
                                }
                            )
                            FixedTopTabPill(
                                modifier = Modifier.weight(1f),
                                label = "واجهة الابن",
                                selected = selectedTab == 1,
                                showRedDot = false,
                                onClick = {
                                    MonthlyRewardsViewModel.refreshFromSchedule()
                                    selectedTab = 1
                                }
                            )
                            FixedTopTabPill(
                                modifier = Modifier.weight(1f),
                                label = "تجربة فتح الهدية",
                                selected = selectedTab == 2,
                                showRedDot = false,
                                onClick = {
                                    MonthlyRewardsViewModel.resetRevealStage()
                                    selectedTab = 2
                                }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(WarmCreamBg)
            ) {
                if (selectedTab != 2) {
                    IslamicGeometricWatermark(modifier = Modifier.fillMaxSize())
                }

                when (selectedTab) {
                    0 -> ParentDashboardScreen(
                        state = state,
                        onOpenReveal = {
                            MonthlyRewardsViewModel.resetRevealStage()
                            selectedTab = 2
                        }
                    )
                    1 -> ChildDashboardScreen(
                        state = state,
                        onOpenReveal = {
                            MonthlyRewardsViewModel.resetRevealStage()
                            selectedTab = 2
                        }
                    )
                    else -> MosqueRibbonRevealScreen(
                        state = state,
                        onCloseToChild = {
                            MonthlyRewardsViewModel.resetRevealStage()
                            selectedTab = 1
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FixedTopTabPill(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    showRedDot: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "dotPulse")
    val dotScale by infinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
        label = "dotScale"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) GoldPrimary else Color.Transparent)
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = if (selected) EmeraldDark else GoldBright,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 12.sp,
                maxLines = 1
            )
            if (showRedDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .graphicsLayer { scaleX = dotScale; scaleY = dotScale }
                        .clip(CircleShape)
                        .background(AlertRed)
                )
            }
        }
    }
}

@Composable
private fun IslamicGeometricWatermark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val step = 108.dp.toPx()
        val strokeColor = GoldPrimary.copy(alpha = 0.06f)
        val cols = (size.width / step).toInt() + 2
        val rows = (size.height / step).toInt() + 2
        for (r in 0..rows) {
            for (c in 0..cols) {
                val cx = c * step + if (r % 2 == 1) step / 2f else 0f
                val cy = r * step
                val rad = step * 0.34f
                val path = Path()
                for (i in 0 until 8) {
                    val oa = (i * 45.0) * PI / 180.0
                    val ia = (i * 45.0 + 22.5) * PI / 180.0
                    val ox = cx + (cos(oa) * rad).toFloat()
                    val oy = cy + (sin(oa) * rad).toFloat()
                    val ix = cx + (cos(ia) * rad * 0.56f).toFloat()
                    val iy = cy + (sin(ia) * rad * 0.56f).toFloat()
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
// TAB 1: PARENT DASHBOARD (EXCLUSIVE CONTROL FOR CHILD NAME & SECRET GIFT)
// =========================================================================
@Composable
private fun ParentDashboardScreen(
    state: MonthlyRewardsUiState,
    onOpenReveal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (state.parentAlertPending) {
            ParentNotificationBanner(childName = state.childName, weekNumber = state.currentWeek)
        }

        // Card 1: Grant Weekly Points
        Card(
            modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "منح نقاط الجوائز",
                        color = TextDarkEmerald,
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
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = if (state.hasOriginalScheduleItems) {
                        "مهام الجدول الأصلي للتطبيق للأسبوع ${state.currentWeek}:"
                    } else {
                        "مهام الأسبوع ${state.currentWeek} (يمكنك إضافة مهام مخصصة من تبويب الجدول):"
                    },
                    color = TextMutedWarm,
                    fontSize = 12.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.linkedTasks.forEach { t ->
                        ParentTaskRow(task = t)
                    }
                }

                if (state.isGiftUnlocked) {
                    Button(
                        onClick = onOpenReveal,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDark)
                    ) {
                        Icon(Icons.Rounded.Celebration, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("مشاهدة فتح الهدية (40 / 40) ✨", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                } else {
                    Button(
                        onClick = {
                            val unlockedNow = MonthlyRewardsViewModel.grantWeeklyTenPoints()
                            if (unlockedNow) onOpenReveal()
                        },
                        enabled = state.canParentGrantPoints,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldDark,
                            contentColor = GoldBright,
                            disabledContainerColor = Color(0xFFE0D9CB),
                            disabledContentColor = TextMutedWarm
                        )
                    ) {
                        Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.canParentGrantPoints) "منح 10 نقاط الآن" else "بانتظار إتمام الجدول (${state.completedTaskCount}/${state.totalTaskCount})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }

        // Card 2: Exclusive Secret Gift & Child Name Settings
        Card(
            modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(22.dp)),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "إعدادات الهدية واسم الابن (لولي الأمر فقط)",
                    color = TextDarkEmerald,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                OutlinedTextField(
                    value = state.childName,
                    onValueChange = { MonthlyRewardsViewModel.updateChildName(it) },
                    label = { Text("اسم الابن") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldMid,
                        unfocusedBorderColor = GoldPrimary.copy(alpha = 0.55f)
                    )
                )

                OutlinedTextField(
                    value = state.secretGiftText,
                    onValueChange = { MonthlyRewardsViewModel.updateSecretGiftText(it) },
                    label = { Text("هدية الشهر السرية") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldMid,
                        unfocusedBorderColor = GoldPrimary.copy(alpha = 0.55f)
                    )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(WarmCreamBg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "إخفاء الهدية عن الابن حتى إتمام 40 نقطة",
                        color = TextDarkEmerald,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = state.isGiftHidden,
                        onCheckedChange = { MonthlyRewardsViewModel.setGiftHidden(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = GoldBright, checkedTrackColor = EmeraldDark)
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("التقدم الشهري الحالي", color = TextMutedWarm, fontSize = 13.sp)
                        Text("${state.totalPoints} / ${state.targetPoints} نقطة", color = EmeraldDark, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                    LinearProgressIndicator(
                        progress = { (state.totalPoints / 40f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(99.dp)),
                        color = MintAccent,
                        trackColor = Color(0xFFE6DFD0)
                    )
                }

                OutlinedButton(
                    onClick = { MonthlyRewardsViewModel.resetForNewMonth() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDarkEmerald)
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إعادة تجربة الشهر", fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun ParentNotificationBanner(childName: String, weekNumber: Int) {
    val inf = rememberInfiniteTransition(label = "bell")
    val rot by inf.animateFloat(
        initialValue = -16f, targetValue = 16f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bellRot"
    )
    Card(
        modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = EmeraldDark),
        border = BorderStroke(1.5.dp, GoldPrimary)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(CircleShape).background(GoldPrimary.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = rot }
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أتمّ ابنك $childName جدول الأسبوع بالكامل!",
                    color = GoldBright,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "مهام الأسبوع $weekNumber مكتملة — بانتظار مراجعتك ومنح النقاط.",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun ParentTaskRow(task: LinkedScheduleTask) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (task.isDone) Color(0xFFE8F5EF) else WarmCreamBg)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                contentDescription = null,
                tint = if (task.isDone) MintAccent else TextMutedWarm,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(task.title, color = TextDarkEmerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(task.subtitle, color = TextMutedWarm, fontSize = 11.sp)
            }
        }
        Text(
            text = if (task.isDone) "مكتمل ✓" else "لم يكتمل",
            color = if (task.isDone) EmeraldMid else TextMutedWarm,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}

// =========================================================================
// TAB 2: CHILD DASHBOARD (STRICT PRIVACY — ZERO EDITING OR GIFT TEXT LEAK)
// =========================================================================
@Composable
private fun ChildDashboardScreen(
    state: MonthlyRewardsUiState,
    onOpenReveal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Emerald Islamic Arch Welcome Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.verticalGradient(listOf(EmeraldDark, EmeraldMid)))
                .border(1.4.dp, GoldPrimary, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val arch = Path().apply {
                    moveTo(w * 0.12f, h)
                    lineTo(w * 0.12f, h * 0.50f)
                    cubicTo(w * 0.12f, h * 0.18f, w * 0.36f, h * 0.14f, w * 0.50f, h * 0.05f)
                    cubicTo(w * 0.64f, h * 0.14f, w * 0.88f, h * 0.18f, w * 0.88f, h * 0.50f)
                    lineTo(w * 0.88f, h)
                }
                drawPath(arch, color = GoldBright.copy(alpha = 0.55f), style = Stroke(width = 1.8.dp.toPx()))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "أهلاً بك يا بطل، ${state.childName} 🌟",
                    color = GoldBright,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "واصل التزامك بجدولك اليومي لفتح هدية الشهر",
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 12.sp
                )
            }
        }

        // 2. Monthly Prize Points Ring Card
        ChildPointsRingCard(state = state)

        // 3. Current Week Tasks (Synced with Original App Schedule)
        if (!state.isGiftUnlocked) {
            Card(
                modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مهام الأسبوع ${state.currentWeek}",
                                color = TextDarkEmerald,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = if (state.hasOriginalScheduleItems) {
                                    "متزامنة تلقائياً مع الجدول الأصلي للتطبيق"
                                } else {
                                    "أضف مهامك في تبويب الجدول لتظهر هنا تلقائياً"
                                },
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
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    state.linkedTasks.forEach { task ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { MonthlyRewardsViewModel.toggleLinkedTask(task.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (task.isDone) EmeraldDark else WarmCreamBg,
                            border = BorderStroke(1.dp, if (task.isDone) GoldPrimary else GoldPrimary.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (task.isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = null,
                                    tint = if (task.isDone) GoldBright else TextMutedWarm,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        color = if (task.isDone) Color.White else TextDarkEmerald,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = task.subtitle,
                                        color = if (task.isDone) GoldBright.copy(alpha = 0.85f) else TextMutedWarm,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }

                    if (state.parentAlertPending) {
                        Text(
                            text = "🔔 أحسنت! تم إرسال إشعار فوري لولي الأمر لمراجعة الأسبوع ومنحك 10 نقاط.",
                            color = EmeraldMid,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. Weekly Progress (4 Weeks)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "تقدم الأسابيع (4 أسابيع)",
                color = TextDarkEmerald,
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold
            )
            for (w in 1..4) {
                val done = w <= state.completedWeeks
                val active = !done && w == state.currentWeek
                ChildWeekRow(week = w, isCompleted = done, isCurrent = active)
            }
        }

        // 5. Locked Secret Gift Card (NO 3D box — Mosque Gate emblem & strict privacy)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(8.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(EmeraldDark, Color(0xFF04261D))))
                .border(1.5.dp, GoldPrimary, RoundedCornerShape(24.dp))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 11.dp.toPx()
                drawRoundRect(
                    color = GoldPrimary.copy(alpha = 0.38f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary.copy(alpha = 0.16f))
                        .border(1.4.dp, GoldPrimary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isGiftUnlocked) Icons.Rounded.Mosque else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "هدية الشهر السرية",
                    color = GoldBright,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                // STRICT PRIVACY: Never leak secretGiftText before 40/40!
                Text(
                    text = if (state.isGiftUnlocked) {
                        "مبارك! بلغت 40 / 40 نقطة — باب الهدية مفتوح لك الآن 🎉"
                    } else {
                        "مقفلة حتى إتمام 40 نقطة وجدول الشهر"
                    },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )

                // Progress Pill
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("${state.totalPoints} / 40", color = GoldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Box(
                            modifier = Modifier
                                .width(84.dp)
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth((state.totalPoints / 40f).coerceIn(0.05f, 1f))
                                    .clip(RoundedCornerShape(99.dp))
                                    .background(Brush.horizontalGradient(listOf(GoldPrimary, GoldBright)))
                            )
                        }
                    }
                }

                if (state.isGiftUnlocked) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onOpenReveal,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = EmeraldDark),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("افتح هديتك الآن ✨", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
    }
}

@Composable
private fun ChildPointsRingCard(state: MonthlyRewardsUiState) {
    val sweep by animateFloatAsState(
        targetValue = (state.totalPoints / 40f).coerceIn(0f, 1f) * 360f,
        animationSpec = tween(950, easing = FastOutSlowInEasing),
        label = "ring"
    )
    val msg = when {
        state.isGiftUnlocked -> "ما شاء الله! أكملت 40 / 40 نقطة وجاهز لفتح هديتك!"
        state.remainingWeeks == 1 -> "متبقي أسبوع واحد لفتح الهدية!"
        else -> "متبقي ${state.remainingWeeks} أسابيع لفتح الهدية السرية!"
    }
    Card(
        modifier = Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(22.dp)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhiteCard),
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("نقاط الجوائز الشهرية", color = TextDarkEmerald, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.size(172.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val sw = 15.dp.toPx()
                    val pad = sw / 2f + 10.dp.toPx()
                    val sz = Size(size.width - pad * 2, size.height - pad * 2)
                    val tl = Offset(pad, pad)
                    val ctr = Offset(size.width / 2f, size.height / 2f)
                    drawArc(Color(0xFFEBE4D5), 0f, 360f, false, tl, sz, style = Stroke(sw, cap = StrokeCap.Round))
                    if (sweep > 1f) {
                        drawArc(
                            brush = Brush.sweepGradient(listOf(GoldBright, GoldPrimary, GoldDeep, GoldBright), ctr),
                            startAngle = -90f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = tl,
                            size = sz,
                            style = Stroke(sw, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${state.totalPoints} / 40", color = TextDarkEmerald, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Text("نقطة", color = TextMutedWarm, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(msg, color = GoldDeep, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ChildWeekRow(week: Int, isCompleted: Boolean, isCurrent: Boolean) {
    val shape = RoundedCornerShape(16.dp)
    Box(modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (isCompleted) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(Brush.horizontalGradient(listOf(EmeraldDark, EmeraldMid)))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(GoldPrimary), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(16.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text("الأسبوع $week (+10 ✓)", color = GoldBright, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        } else if (isCurrent) {
            Box(modifier = Modifier.fillMaxSize().clip(shape).background(ActiveWeekCream)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = GoldPrimary,
                        cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f))
                    )
                }
                Row(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.HourglassTop, contentDescription = null, tint = GoldDeep, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("الأسبوع $week (قيد الإنجاز)", color = GoldDeep, fontSize = 15.sp, fontWeight = FontWeight.Bold)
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
                Icon(Icons.Rounded.LockClock, contentDescription = null, tint = TextMutedWarm, modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text("الأسبوع $week (قادم)", color = TextMutedWarm, fontSize = 14.sp)
            }
        }
    }
}

// =========================================================================
// TAB 3: 2D ISLAMIC MOSQUE GATE + HORIZONTAL SATIN RED RIBBON + DRAGGABLE GOLDEN SCISSORS
// =========================================================================
private data class RibbonConfetti(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val spin: Float,
    val isStar: Boolean,
    val wave: Int
)

@Composable
private fun MosqueRibbonRevealScreen(
    state: MonthlyRewardsUiState,
    onCloseToChild: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val stage = state.revealStage

    // Camera & Stage Animatables
    val camScale = remember { Animatable(1f) }
    val camTranslateY = remember { Animatable(0f) }
    val ribbonSplitAnim = remember { Animatable(0f) }
    val cutSparksAnim = remember { Animatable(0f) }
    val doorOpenAnim = remember { Animatable(0f) }
    val portalGlowAnim = remember { Animatable(0f) }
    val enterFadeAnim = remember { Animatable(0f) }
    val confettiWave1 = remember { Animatable(0f) }
    val confettiWave2 = remember { Animatable(0f) }

    // Draggable Golden Scissors state (normalized 0f = right start, 1f = past center knot)
    var scissorProgress by remember { mutableFloatStateOf(0f) }
    val scissorBladeAngle = remember { Animatable(24f) }
    var cutTriggered by remember { mutableStateOf(false) }

    val confetti = remember {
        val cols = listOf(GoldBright, GoldPrimary, MintAccent, RibbonHighlight, Color(0xFFFFD166), Color.White)
        List(86) { idx ->
            RibbonConfetti(
                angle = -165f + Random.nextFloat() * 150f,
                speed = 250f + Random.nextFloat() * 440f,
                size = 6f + Random.nextFloat() * 9f,
                color = cols[idx % cols.size],
                spin = (Random.nextFloat() - 0.5f) * 560f,
                isStar = idx % 3 == 0,
                wave = if (idx < 44) 1 else 2
            )
        }
    }

    fun resetAllAnimations() {
        scope.launch {
            cutTriggered = false
            scissorProgress = 0f
            camScale.snapTo(1f)
            camTranslateY.snapTo(0f)
            ribbonSplitAnim.snapTo(0f)
            cutSparksAnim.snapTo(0f)
            doorOpenAnim.snapTo(0f)
            portalGlowAnim.snapTo(0f)
            enterFadeAnim.snapTo(0f)
            confettiWave1.snapTo(0f)
            confettiWave2.snapTo(0f)
            scissorBladeAngle.snapTo(24f)
            MonthlyRewardsViewModel.setRevealStage(RevealStage.FULL_MOSQUE)
        }
    }

    fun runCutToCertificateSequence() {
        if (cutTriggered) return
        cutTriggered = true
        scope.launch {
            // STAGE 3: RIBBON_CUT (140ms snip + haptic + sparks + 650ms ribbon halves falling)
            MonthlyRewardsViewModel.setRevealStage(RevealStage.RIBBON_CUT)
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scissorBladeAngle.animateTo(2f, tween(140, easing = FastOutSlowInEasing))
            launch { cutSparksAnim.animateTo(1f, tween(500)) }
            ribbonSplitAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))

            // STAGE 4: DOORS_OPENING (800ms symmetrical doors + warm golden light)
            MonthlyRewardsViewModel.setRevealStage(RevealStage.DOORS_OPENING)
            launch { portalGlowAnim.animateTo(1f, tween(750, easing = FastOutSlowInEasing)) }
            doorOpenAnim.animateTo(1f, tween(800, easing = FastOutSlowInEasing))

            // STAGE 5: ENTERING_LIGHT (2D camera push into glowing portal + 2-wave confetti)
            MonthlyRewardsViewModel.setRevealStage(RevealStage.ENTERING_LIGHT)
            launch { confettiWave1.animateTo(1f, tween(1850, easing = FastOutSlowInEasing)) }
            launch {
                delay(320)
                confettiWave2.animateTo(1f, tween(1850, easing = FastOutSlowInEasing))
            }
            launch { camScale.animateTo(3.35f, tween(850, easing = FastOutSlowInEasing)) }
            launch { camTranslateY.animateTo(-210f, tween(850, easing = FastOutSlowInEasing)) }
            enterFadeAnim.animateTo(1f, tween(780))

            // STAGE 6: CERTIFICATE
            MonthlyRewardsViewModel.setRevealStage(RevealStage.CERTIFICATE)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SkyTop)
            .clip(RectangleShape)
    ) {
        // LTR Stage for exact symmetrical 2D Mosque Architecture & Horizontal Scissors Drag
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Full 2D Architectural Mosque Scene with Camera Zoom
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = camScale.value
                            scaleY = camScale.value
                            translationY = camTranslateY.value
                        }
                ) {
                    drawArchitecturalMosque2D(
                        doorOpen = doorOpenAnim.value,
                        portalGlow = portalGlowAnim.value,
                        ribbonSplit = ribbonSplitAnim.value,
                        cutSparks = cutSparksAnim.value
                    )
                }

                // Warm Golden Transition Veil on ENTERING_LIGHT
                if (enterFadeAnim.value > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(EmeraldDark.copy(alpha = (enterFadeAnim.value * 0.78f).coerceIn(0f, 0.78f)))
                    )
                }

                // Interactive Draggable Golden Scissors Overlay during ZOOMED_RIBBON & RIBBON_CUT
                if (stage == RevealStage.ZOOMED_RIBBON || stage == RevealStage.RIBBON_CUT) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(stage) {
                                if (stage == RevealStage.ZOOMED_RIBBON) {
                                    detectDragGestures(
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            // Drag right-to-left (negative X increases progress 0 -> 1)
                                            val delta = -dragAmount.x / (size.width * 0.42f)
                                            scissorProgress = (scissorProgress + delta).coerceIn(0f, 1.15f)
                                            val targetAngle = if (scissorProgress > 0.65f) 34f else 22f
                                            scope.launch { scissorBladeAngle.snapTo(targetAngle) }
                                            if (scissorProgress >= 0.92f) {
                                                runCutToCertificateSequence()
                                            }
                                        }
                                    )
                                }
                            }
                    ) {
                        val stageW = constraints.maxWidth.toFloat()
                        val stageH = constraints.maxHeight.toFloat()
                        val ribbonY = stageH * 0.56f
                        val startX = stageW * 0.84f
                        val knotX = stageW * 0.50f
                        val curX = startX + (knotX - startX) * scissorProgress.coerceIn(0f, 1.05f)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Dashed Guide Track from Right to Center Knot
                            if (stage == RevealStage.ZOOMED_RIBBON) {
                                drawLine(
                                    color = GoldBright.copy(alpha = 0.85f),
                                    start = Offset(startX, ribbonY),
                                    end = Offset(knotX + 18.dp.toPx(), ribbonY),
                                    strokeWidth = 2.6.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                                )
                                // Leftward guide arrow near knot
                                val ax = knotX + 20.dp.toPx()
                                val arrow = Path().apply {
                                    moveTo(ax + 12.dp.toPx(), ribbonY - 8.dp.toPx())
                                    lineTo(ax, ribbonY)
                                    lineTo(ax + 12.dp.toPx(), ribbonY + 8.dp.toPx())
                                }
                                drawPath(arrow, color = GoldBright, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                            }

                            // Canvas-drawn Ornate Golden Scissors
                            val scissorAlpha = (1f - ribbonSplitAnim.value * 1.6f).coerceIn(0f, 1f)
                            if (scissorAlpha > 0.02f) {
                                drawGoldenScissors(
                                    pivot = Offset(curX, ribbonY),
                                    bladeHalfAngle = scissorBladeAngle.value,
                                    alpha = scissorAlpha
                                )
                            }
                        }
                    }
                }

                // Two-Wave Confetti Burst Canvas
                if (confettiWave1.value > 0.01f || confettiWave2.value > 0.01f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val origin = Offset(size.width / 2f, size.height * 0.45f)
                        fun drawWave(progress: Float, wId: Int) {
                            if (progress <= 0.01f) return
                            val fade = (1f - (progress - 0.65f).coerceAtLeast(0f) / 0.35f).coerceIn(0f, 1f)
                            for (p in confetti) {
                                if (p.wave != wId) continue
                                val rad = p.angle * PI / 180.0
                                val dist = p.speed * progress
                                val grav = 380f * progress * progress
                                val px = origin.x + (cos(rad) * dist).toFloat()
                                val py = origin.y + (sin(rad) * dist).toFloat() + grav
                                val c = p.color.copy(alpha = fade)
                                rotate(p.spin * progress, pivot = Offset(px, py)) {
                                    if (p.isStar) {
                                        drawFourPointStar(Offset(px, py), p.size, c)
                                    } else {
                                        drawRoundRect(c, Offset(px - p.size / 2f, py - p.size / 2f), Size(p.size, p.size * 1.45f), CornerRadius(2f, 2f))
                                    }
                                }
                            }
                        }
                        drawWave(confettiWave1.value, 1)
                        drawWave(confettiWave2.value, 2)
                    }
                }
            }
        }

        // Bottom Controls for FULL_MOSQUE and ZOOMED_RIBBON (RTL)
        if (stage == RevealStage.FULL_MOSQUE) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = {
                        scope.launch {
                            MonthlyRewardsViewModel.setRevealStage(RevealStage.ZOOMED_RIBBON)
                            launch { camScale.animateTo(2.2f, tween(750, easing = FastOutSlowInEasing)) }
                            camTranslateY.animateTo(-140f, tween(750, easing = FastOutSlowInEasing))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark, contentColor = GoldBright),
                    border = BorderStroke(1.5.dp, GoldPrimary)
                ) {
                    Text("اقترب من الباب وافتح الشريط ✨", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                }
            }
        } else if (stage == RevealStage.ZOOMED_RIBBON) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = EmeraldDark.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, GoldPrimary)
                ) {
                    Text(
                        text = "✂️ اسحب المقص لقص الشريط",
                        color = GoldBright,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            scissorProgress = 1f
                            runCutToCertificateSequence()
                        }
                    },
                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.8f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = EmeraldDark.copy(alpha = 0.65f),
                        contentColor = GoldBright
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("قص سريع ✂️", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }

        // STAGE 6: LUXURIOUS CREAM CERTIFICATE (RTL)
        AnimatedVisibility(
            visible = stage == RevealStage.CERTIFICATE,
            enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 5 },
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .shadow(14.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = CertificateCream),
                    border = BorderStroke(2.2.dp, GoldPrimary)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Double Golden Inner Frame & Corner Ornaments
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val inset = 10.dp.toPx()
                            drawRoundRect(
                                color = GoldPrimary.copy(alpha = 0.65f),
                                topLeft = Offset(inset, inset),
                                size = Size(size.width - inset * 2, size.height - inset * 2),
                                cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = EmeraldDark,
                                border = BorderStroke(1.6.dp, GoldPrimary)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WorkspacePremium,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.padding(12.dp).size(30.dp)
                                )
                            }

                            Text(
                                text = "ما شاء الله عليك يا ${state.childName}!",
                                color = EmeraldDark,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "أتممت جدول 4 أسابيع بانتظام وجمعت 40 / 40 نقطة",
                                color = TextMutedWarm,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )

                            // Prominent Gift Box Inside Certificate
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFFEAF5F0),
                                border = BorderStroke(1.5.dp, GoldPrimary)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "هديتك لهذا الشهر",
                                        color = GoldDeep,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = state.secretGiftText.ifBlank { "مصروف شهري مميز + رحلة للملاهي" },
                                        color = EmeraldDark,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                thickness = 1.dp,
                                color = GoldPrimary.copy(alpha = 0.55f)
                            )

                            Text(
                                text = "جزاكم الله خيراً على التزامك واجتهادك، وبارك الله فيك ونفع بك",
                                color = TextDarkEmerald,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Button(
                                onClick = onCloseToChild,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDark, contentColor = GoldBright)
                            ) {
                                Text("إغلاق والعودة", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                            }

                            OutlinedButton(
                                onClick = { resetAllAnimations() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, GoldPrimary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldDark)
                            ) {
                                Text("إعادة عرض الافتتاح", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2D ARCHITECTURAL MOSQUE DRAWING ENGINE (SYMMETRICAL AROUND centerX)
// =========================================================================
private fun DrawScope.drawArchitecturalMosque2D(
    doorOpen: Float,
    portalGlow: Float,
    ribbonSplit: Float,
    cutSparks: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val groundY = h * 0.72f

    // 1. Poetic Night/Twilight Sky Gradient + Stars + Thin Crescent + Soft Clouds
    drawRect(
        brush = Brush.verticalGradient(listOf(SkyTop, SkyMid, SkyHorizon)),
        size = Size(w, groundY + 12.dp.toPx())
    )
    // Stars
    val starCoords = listOf(
        0.12f to 0.08f, 0.24f to 0.14f, 0.36f to 0.06f, 0.64f to 0.09f,
        0.78f to 0.15f, 0.88f to 0.07f, 0.18f to 0.22f, 0.82f to 0.24f
    )
    for ((sx, sy) in starCoords) {
        drawFourPointStar(Offset(w * sx, h * sy), 3.dp.toPx(), GoldBright.copy(alpha = 0.75f))
    }
    // Thin Golden Crescent Moon
    val moonX = w * 0.82f
    val moonY = h * 0.11f
    drawCircle(GoldBright, radius = 15.dp.toPx(), center = Offset(moonX, moonY))
    drawCircle(SkyTop, radius = 13.dp.toPx(), center = Offset(moonX - 5.dp.toPx(), moonY - 3.dp.toPx()))

    // Translucent Soft Clouds
    drawCircle(Color.White.copy(alpha = 0.06f), radius = 48.dp.toPx(), center = Offset(w * 0.22f, h * 0.22f))
    drawCircle(Color.White.copy(alpha = 0.05f), radius = 58.dp.toPx(), center = Offset(w * 0.76f, h * 0.25f))

    // 2. Marble Courtyard + Perspective Lines + Steps
    drawRect(
        brush = Brush.verticalGradient(listOf(MarbleShadow, MarbleMid, MarbleLight)),
        topLeft = Offset(0f, groundY),
        size = Size(w, h - groundY)
    )
    for (i in -3..3) {
        drawLine(
            color = MarbleShadow.copy(alpha = 0.55f),
            start = Offset(cx + i * w * 0.06f, groundY),
            end = Offset(cx + i * w * 0.22f, h),
            strokeWidth = 1.dp.toPx()
        )
    }

    // 3. Symmetrical Twin Minarets (Left & Right)
    for (side in listOf(-1f, 1f)) {
        val mx = cx + side * w * 0.37f
        val mw = w * 0.052f
        val minTop = groundY - h * 0.44f
        // Square base
        drawRect(MarbleMid, Offset(mx - mw * 0.75f, groundY - h * 0.11f), Size(mw * 1.5f, h * 0.11f))
        // Cylindrical shaft
        drawRect(
            brush = Brush.horizontalGradient(listOf(MarbleShadow, MarbleLight, MarbleMid), mx - mw / 2f, mx + mw / 2f),
            topLeft = Offset(mx - mw / 2f, minTop + h * 0.06f),
            size = Size(mw, groundY - minTop - h * 0.06f)
        )
        // Two Muqarnas Balconies
        for (by in listOf(minTop + h * 0.13f, minTop + h * 0.24f)) {
            drawRect(MarbleShadow, Offset(mx - mw * 0.85f, by), Size(mw * 1.7f, 6.dp.toPx()))
            drawLine(GoldPrimary, Offset(mx - mw * 0.85f, by), Offset(mx + mw * 0.85f, by), 1.5.dp.toPx())
        }
        // Ribbed Top Dome + Golden Crescent
        val topDome = Path().apply {
            moveTo(mx - mw * 0.52f, minTop + h * 0.06f)
            quadraticBezierTo(mx, minTop - h * 0.01f, mx + mw * 0.52f, minTop + h * 0.06f)
            close()
        }
        drawPath(topDome, color = MarbleLight)
        drawLine(GoldPrimary, Offset(mx, minTop + 6.dp.toPx()), Offset(mx, minTop - 10.dp.toPx()), 2.dp.toPx())
        drawCircle(GoldBright, 3.dp.toPx(), Offset(mx, minTop - 11.dp.toPx()))
    }

    // 4. Symmetrical Side Colonnades (3 Pointed Arches per Side + Golden Lit Windows)
    val wingW = w * 0.24f
    val wingH = h * 0.17f
    for (side in listOf(-1f, 1f)) {
        val wx = if (side < 0) cx - w * 0.14f - wingW else cx + w * 0.14f
        drawRect(
            brush = Brush.verticalGradient(listOf(MarbleLight, MarbleMid), groundY - wingH, groundY),
            topLeft = Offset(wx, groundY - wingH),
            size = Size(wingW, wingH)
        )
        // Decorative frieze cornice
        drawLine(GoldPrimary, Offset(wx, groundY - wingH + 4.dp.toPx()), Offset(wx + wingW, groundY - wingH + 4.dp.toPx()), 1.5.dp.toPx())
        // 3 Pointed Arches
        val archStep = wingW / 3f
        for (a in 0 until 3) {
            val ax = wx + a * archStep + archStep * 0.14f
            val aw = archStep * 0.72f
            val ah = wingH * 0.62f
            val archPath = Path().apply {
                moveTo(ax, groundY)
                lineTo(ax, groundY - ah * 0.62f)
                quadraticBezierTo(ax + aw / 2f, groundY - ah * 1.15f, ax + aw, groundY - ah * 0.62f)
                lineTo(ax + aw, groundY)
                close()
            }
            drawPath(archPath, brush = Brush.verticalGradient(listOf(GoldBright.copy(alpha = 0.75f), GoldDeep.copy(alpha = 0.65f)), groundY - ah, groundY))
            drawPath(archPath, color = MarbleShadow, style = Stroke(1.2.dp.toPx()))
        }
    }

    // 5. Symmetrical Side Domes + Grand Central Ribbed Dome atop Arched Drum
    for (side in listOf(-1f, 1f)) {
        val sdx = cx + side * w * 0.22f
        val sdy = groundY - wingH
        val sdr = w * 0.085f
        val sdPath = Path().apply {
            moveTo(sdx - sdr, sdy)
            cubicTo(sdx - sdr, sdy - sdr * 1.1f, sdx - sdr * 0.3f, sdy - sdr * 1.35f, sdx, sdy - sdr * 1.5f)
            cubicTo(sdx + sdr * 0.3f, sdy - sdr * 1.35f, sdx + sdr, sdy - sdr * 1.1f, sdx + sdr, sdy)
            close()
        }
        drawPath(sdPath, brush = Brush.horizontalGradient(listOf(MarbleShadow, MarbleLight, MarbleMid), sdx - sdr, sdx + sdr))
        drawLine(GoldPrimary, Offset(sdx, sdy - sdr * 1.5f), Offset(sdx, sdy - sdr * 1.75f), 1.8.dp.toPx())
    }

    // Central Drum with Row of Glowing Arched Windows
    val drumW = w * 0.25f
    val drumH = h * 0.055f
    val drumTop = groundY - h * 0.285f
    drawRect(MarbleMid, Offset(cx - drumW / 2f, drumTop), Size(drumW, drumH))
    for (i in 0 until 7) {
        val winX = cx - drumW / 2f + drumW * (i + 0.5f) / 7f
        drawRoundRect(GoldBright.copy(alpha = 0.85f), Offset(winX - 3.dp.toPx(), drumTop + 7.dp.toPx()), Size(6.dp.toPx(), drumH - 12.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
    }

    // Grand Central Ribbed Dome
    val domeR = w * 0.145f
    val domeBaseY = drumTop + 2.dp.toPx()
    val mainDome = Path().apply {
        moveTo(cx - domeR, domeBaseY)
        cubicTo(cx - domeR * 1.05f, domeBaseY - domeR * 1.05f, cx - domeR * 0.35f, domeBaseY - domeR * 1.45f, cx, domeBaseY - domeR * 1.62f)
        cubicTo(cx + domeR * 0.35f, domeBaseY - domeR * 1.45f, cx + domeR * 1.05f, domeBaseY - domeR * 1.05f, cx + domeR, domeBaseY)
        close()
    }
    drawPath(mainDome, brush = Brush.horizontalGradient(listOf(MarbleShadow, MarbleLight, Color.White, MarbleMid), cx - domeR, cx + domeR))
    // Subtle vertical ribbing on dome
    for (rib in listOf(-0.55f, -0.25f, 0f, 0.25f, 0.55f)) {
        drawLine(MarbleShadow.copy(alpha = 0.45f), Offset(cx + domeR * rib, domeBaseY), Offset(cx + domeR * rib * 0.25f, domeBaseY - domeR * 1.38f), 1.dp.toPx())
    }
    // Golden Finial & Crescent
    drawLine(GoldPrimary, Offset(cx, domeBaseY - domeR * 1.60f), Offset(cx, domeBaseY - domeR * 1.92f), 2.5.dp.toPx())
    drawCircle(GoldBright, 4.5.dp.toPx(), Offset(cx, domeBaseY - domeR * 1.95f))

    // 6. Symmetrical Twin Palm Trees (Far Left & Right)
    for (side in listOf(-1f, 1f)) {
        val px = cx + side * w * 0.45f
        val ph = h * 0.14f
        drawLine(Color(0xFF5D4037), Offset(px, groundY), Offset(px - side * 5.dp.toPx(), groundY - ph), 5.dp.toPx())
        val top = Offset(px - side * 5.dp.toPx(), groundY - ph)
        for (ang in listOf(-2.5, -1.9, -1.2, -0.5, 0.1, 0.7)) {
            val end = Offset(top.x + (cos(ang) * 24.dp.toPx()).toFloat(), top.y + (sin(ang) * 18.dp.toPx()).toFloat() + 6.dp.toPx())
            drawLine(EmeraldMid, top, end, 2.8.dp.toPx(), cap = StrokeCap.Round)
        }
    }

    // 7. Grand Islamic Portal (Iwān) + Glowing Interior + Symmetrical Opening Wooden Doors
    val portalW = w * 0.30f
    val portalH = h * 0.24f
    val portalLeft = cx - portalW / 2f
    val portalTop = groundY - portalH

    drawRect(
        brush = Brush.verticalGradient(listOf(MarbleLight, MarbleMid), portalTop, groundY),
        topLeft = Offset(portalLeft, portalTop),
        size = Size(portalW, portalH)
    )
    drawRect(GoldPrimary, Offset(portalLeft + 4.dp.toPx(), portalTop + 4.dp.toPx()), Size(portalW - 8.dp.toPx(), portalH - 4.dp.toPx()), style = Stroke(1.8.dp.toPx()))

    // Recessed Pointed Arch Opening
    val doorW = portalW * 0.64f
    val doorH = portalH * 0.78f
    val doorLeft = cx - doorW / 2f
    val doorTop = groundY - doorH
    val archOpening = Path().apply {
        moveTo(doorLeft, groundY)
        lineTo(doorLeft, doorTop + doorH * 0.34f)
        quadraticBezierTo(cx, doorTop - doorH * 0.06f, doorLeft + doorW, doorTop + doorH * 0.34f)
        lineTo(doorLeft + doorW, groundY)
        close()
    }

    // Warm Golden Glowing Interior behind the doors
    drawPath(
        archOpening,
        brush = Brush.radialGradient(
            colors = listOf(
                GoldBright.copy(alpha = (0.35f + portalGlow * 0.60f).coerceAtMost(0.95f)),
                GoldPrimary.copy(alpha = (0.20f + portalGlow * 0.50f).coerceAtMost(0.70f)),
                EmeraldDark
            ),
            center = Offset(cx, groundY - doorH * 0.42f),
            radius = doorW * 1.15f
        )
    )

    // Symmetrical Left & Right Wooden Doors (#0A3C30) swinging outward via scaleX around outer edges
    val halfDoorW = doorW / 2f
    val visibleHalfW = halfDoorW * (1f - doorOpen * 0.88f).coerceAtLeast(0.08f)

    // Left Door Leaf (anchored at doorLeft)
    drawRect(DoorWood, Offset(doorLeft, doorTop + doorH * 0.28f), Size(visibleHalfW, doorH * 0.72f))
    drawRect(GoldPrimary, Offset(doorLeft + 2.dp.toPx(), doorTop + doorH * 0.32f), Size((visibleHalfW - 4.dp.toPx()).coerceAtLeast(1f), doorH * 0.64f), style = Stroke(1.2.dp.toPx()))
    if (visibleHalfW > 10.dp.toPx()) {
        drawCircle(GoldBright, 3.dp.toPx(), Offset(doorLeft + visibleHalfW - 6.dp.toPx(), groundY - doorH * 0.36f), style = Stroke(1.4.dp.toPx()))
    }

    // Right Door Leaf (anchored at doorLeft + doorW)
    val rightLeafX = doorLeft + doorW - visibleHalfW
    drawRect(DoorWood, Offset(rightLeafX, doorTop + doorH * 0.28f), Size(visibleHalfW, doorH * 0.72f))
    drawRect(GoldPrimary, Offset(rightLeafX + 2.dp.toPx(), doorTop + doorH * 0.32f), Size((visibleHalfW - 4.dp.toPx()).coerceAtLeast(1f), doorH * 0.64f), style = Stroke(1.2.dp.toPx()))
    if (visibleHalfW > 10.dp.toPx()) {
        drawCircle(GoldBright, 3.dp.toPx(), Offset(rightLeafX + 6.dp.toPx(), groundY - doorH * 0.36f), style = Stroke(1.4.dp.toPx()))
    }

    // Soft Golden Light Rays pouring out when doors open (moderate alpha, never blinding)
    if (portalGlow > 0.05f) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldBright.copy(alpha = 0.34f * portalGlow), Color.Transparent),
                center = Offset(cx, groundY - doorH * 0.42f),
                radius = doorW * 1.4f
            ),
            radius = doorW * 1.4f,
            center = Offset(cx, groundY - doorH * 0.42f)
        )
    }

    // Marble Steps at Portal Base
    drawRect(MarbleLight, Offset(portalLeft - 8.dp.toPx(), groundY), Size(portalW + 16.dp.toPx(), 6.dp.toPx()))
    drawRect(MarbleMid, Offset(portalLeft - 14.dp.toPx(), groundY + 6.dp.toPx()), Size(portalW + 28.dp.toPx(), 6.dp.toPx()))

    // 8. HORIZONTAL SATIN RED OPENING RIBBON + CENTRAL BOW (STRICTLY HORIZONTAL — NO PLUS SIGN!)
    val ribbonY = groundY - doorH * 0.38f
    val ribbonH = 11.dp.toPx()
    val halfRibbonW = portalW * 0.56f
    val rAlpha = (1f - ribbonSplit * 1.05f).coerceIn(0f, 1f)

    if (rAlpha > 0.02f) {
        val slideX = ribbonSplit * 46.dp.toPx()
        val dropY = ribbonSplit * 36.dp.toPx()
        val rot = ribbonSplit * 22f

        // Left Half of Satin Red Ribbon
        rotate(-rot, pivot = Offset(cx - halfRibbonW, ribbonY)) {
            val lx = cx - halfRibbonW - slideX
            drawRect(
                brush = Brush.verticalGradient(listOf(RibbonHighlight.copy(rAlpha), RibbonRed.copy(rAlpha), RibbonShadow.copy(rAlpha)), ribbonY - ribbonH / 2f + dropY, ribbonY + ribbonH / 2f + dropY),
                topLeft = Offset(lx, ribbonY - ribbonH / 2f + dropY),
                size = Size(halfRibbonW, ribbonH)
            )
            drawLine(GoldBright.copy(rAlpha), Offset(lx, ribbonY - ribbonH / 2f + dropY), Offset(lx + halfRibbonW, ribbonY - ribbonH / 2f + dropY), 1.dp.toPx())
            drawLine(GoldBright.copy(rAlpha), Offset(lx, ribbonY + ribbonH / 2f + dropY), Offset(lx + halfRibbonW, ribbonY + ribbonH / 2f + dropY), 1.dp.toPx())
        }

        // Right Half of Satin Red Ribbon
        rotate(rot, pivot = Offset(cx + halfRibbonW, ribbonY)) {
            val rx = cx + slideX
            drawRect(
                brush = Brush.verticalGradient(listOf(RibbonHighlight.copy(rAlpha), RibbonRed.copy(rAlpha), RibbonShadow.copy(rAlpha)), ribbonY - ribbonH / 2f + dropY, ribbonY + ribbonH / 2f + dropY),
                topLeft = Offset(rx, ribbonY - ribbonH / 2f + dropY),
                size = Size(halfRibbonW, ribbonH)
            )
            drawLine(GoldBright.copy(rAlpha), Offset(rx, ribbonY - ribbonH / 2f + dropY), Offset(rx + halfRibbonW, ribbonY - ribbonH / 2f + dropY), 1.dp.toPx())
            drawLine(GoldBright.copy(rAlpha), Offset(rx, ribbonY + ribbonH / 2f + dropY), Offset(rx + halfRibbonW, ribbonY + ribbonH / 2f + dropY), 1.dp.toPx())
        }

        // Central Multi-Layered Bow (splits & fades cleanly on cut)
        if (ribbonSplit < 0.25f) {
            val bAlpha = (1f - ribbonSplit * 4f).coerceIn(0f, 1f)
            // Slanted tails
            val tailL = Path().apply {
                moveTo(cx, ribbonY)
                lineTo(cx - 14.dp.toPx(), ribbonY + 24.dp.toPx())
                lineTo(cx - 5.dp.toPx(), ribbonY + 22.dp.toPx())
                close()
            }
            val tailR = Path().apply {
                moveTo(cx, ribbonY)
                lineTo(cx + 14.dp.toPx(), ribbonY + 24.dp.toPx())
                lineTo(cx + 5.dp.toPx(), ribbonY + 22.dp.toPx())
                close()
            }
            drawPath(tailL, RibbonShadow.copy(bAlpha))
            drawPath(tailR, RibbonShadow.copy(bAlpha))

            // Bow loops
            drawOval(RibbonRed.copy(bAlpha), Offset(cx - 22.dp.toPx(), ribbonY - 12.dp.toPx()), Size(22.dp.toPx(), 18.dp.toPx()))
            drawOval(RibbonRed.copy(bAlpha), Offset(cx, ribbonY - 12.dp.toPx()), Size(22.dp.toPx(), 18.dp.toPx()))
            drawOval(GoldBright.copy(bAlpha * 0.7f), Offset(cx - 22.dp.toPx(), ribbonY - 12.dp.toPx()), Size(22.dp.toPx(), 18.dp.toPx()), style = Stroke(1.dp.toPx()))
            drawOval(GoldBright.copy(bAlpha * 0.7f), Offset(cx, ribbonY - 12.dp.toPx()), Size(22.dp.toPx(), 18.dp.toPx()), style = Stroke(1.dp.toPx()))

            // Central Golden Clasp
            drawRoundRect(GoldPrimary.copy(bAlpha), Offset(cx - 6.dp.toPx(), ribbonY - 6.dp.toPx()), Size(12.dp.toPx(), 12.dp.toPx()), CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        }
    }

    // Golden Cut Sparks at Center Knot
    if (cutSparks in 0.01f..0.99f) {
        val spFade = (1f - cutSparks).coerceIn(0f, 1f)
        for (i in 0 until 12) {
            val ang = (i * 30.0) * PI / 180.0
            val dist = cutSparks * 38.dp.toPx()
            val sx = cx + (cos(ang) * dist).toFloat()
            val sy = ribbonY + (sin(ang) * dist).toFloat()
            drawFourPointStar(Offset(sx, sy), 4.5.dp.toPx() * spFade, GoldBright.copy(alpha = spFade))
        }
    }
}

private fun DrawScope.drawGoldenScissors(
    pivot: Offset,
    bladeHalfAngle: Float,
    alpha: Float
) {
    val bladeLen = 36.dp.toPx()
    val handleLen = 26.dp.toPx()

    // Upper Blade & Handle
    rotate(-bladeHalfAngle, pivot = pivot) {
        drawLine(GoldBright.copy(alpha), pivot, Offset(pivot.x - bladeLen, pivot.y), 4.5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(GoldPrimary.copy(alpha), pivot, Offset(pivot.x + handleLen, pivot.y - 6.dp.toPx()), 3.8.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(GoldPrimary.copy(alpha), 10.dp.toPx(), Offset(pivot.x + handleLen + 9.dp.toPx(), pivot.y - 10.dp.toPx()), style = Stroke(3.2.dp.toPx()))
    }
    // Lower Blade & Handle
    rotate(bladeHalfAngle, pivot = pivot) {
        drawLine(GoldPrimary.copy(alpha), pivot, Offset(pivot.x - bladeLen, pivot.y), 4.5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(GoldDeep.copy(alpha), pivot, Offset(pivot.x + handleLen, pivot.y + 6.dp.toPx()), 3.8.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(GoldPrimary.copy(alpha), 10.dp.toPx(), Offset(pivot.x + handleLen + 9.dp.toPx(), pivot.y + 10.dp.toPx()), style = Stroke(3.2.dp.toPx()))
    }
    // Pivot Screw
    drawCircle(GoldDeep.copy(alpha), 4.dp.toPx(), pivot)
    drawCircle(GoldBright.copy(alpha), 2.dp.toPx(), pivot)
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
