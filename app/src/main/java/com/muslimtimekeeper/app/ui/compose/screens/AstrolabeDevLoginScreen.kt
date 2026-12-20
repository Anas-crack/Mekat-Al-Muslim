package com.muslimtimekeeper.app.ui.compose.screens

import android.app.Dialog
import android.content.Context
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.ui.compose.theme.MiqatTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ObsBg = Color(0xFF04140F)
private val ObsEmeraldDark = Color(0xFF0B3328)
private val ObsEmeraldAccent = Color(0xFF149672)
private val BrassGold = Color(0xFFD4AF37)
private val BrassLight = Color(0xFFF5D77A)
private val BrassDark = Color(0xFF8C6D1F)
private val ErrorRed = Color(0xFFEF4444)

object AstrolabeDevLoginDialog {
    /**
     * Shows the full-screen Jetpack Compose Astronomical Astrolabe Developer Login screen.
     * Supports both PIN unlock (default 1448, changeable) & Astronomical Calibration (1.2s long-press + custom saved gesture).
     */
    fun show(
        activity: ComponentActivity,
        store: PrefsStore,
        recordGestureOnly: Boolean = false,
        onGestureRecorded: ((String) -> Unit)? = null,
        onUnlocked: () -> Unit = {}
    ) {
        val dlg = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(android.graphics.Color.parseColor("#04140F")))

        val composeView = ComposeView(activity).apply {
            setViewTreeLifecycleOwner(activity)
            setViewTreeSavedStateRegistryOwner(activity)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setContent {
                MiqatTheme(darkTheme = true, isRtl = true) {
                    AstrolabeDevLoginScreen(
                        store = store,
                        recordGestureOnly = recordGestureOnly,
                        onDismiss = { dlg.dismiss() },
                        onGestureRecorded = { pattern ->
                            store.devAstrolabeGesture = pattern
                            dlg.dismiss()
                            onGestureRecorded?.invoke(pattern)
                        },
                        onUnlocked = {
                            dlg.dismiss()
                            onUnlocked()
                        }
                    )
                }
            }
        }
        dlg.setContentView(composeView)
        dlg.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dlg.show()
    }
}

@Composable
fun AstrolabeDevLoginScreen(
    store: PrefsStore,
    recordGestureOnly: Boolean = false,
    onDismiss: () -> Unit,
    onGestureRecorded: (String) -> Unit = {},
    onUnlocked: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val savedPin = remember { store.devAstrolabePin.ifBlank { "1448" } }
    val savedGesture = remember { store.devAstrolabeGesture.trim() }

    // 0 = PIN Tab, 1 = Astronomical Calibration Tab
    var activeTab by remember { mutableIntStateOf(if (recordGestureOnly) 1 else 0) }
    var enteredPin by remember { mutableStateOf("") }
    var targetAlidadeAngle by remember { mutableFloatStateOf(0f) }
    var terminalLog by remember {
        mutableStateOf(
            if (recordGestureOnly) "> REC.MODE :: اختر 3 أو 4 نجوم ثم اضغط مطولاً للحفظ"
            else "> ASTROLABE.SYS :: جاهز للمعايرة الفلكية"
        )
    }

    // Gesture nodes sequence (e.g., "0-90-270")
    var gestureSteps by remember { mutableStateOf<List<Int>>(emptyList()) }
    val calibrationProgress = remember { Animatable(0f) }
    var isCalibrating by remember { mutableStateOf(false) }

    // Feedback states
    var isError by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }

    // Smooth Alidade rotation
    val alidadeAngle by animateFloatAsState(
        targetValue = if (isSuccess) targetAlidadeAngle + 540f else targetAlidadeAngle,
        animationSpec = tween(durationMillis = if (isSuccess) 750 else 380, easing = FastOutSlowInEasing),
        label = "alidadeAngle"
    )

    // Continuous slow Rete rotation
    val infinite = rememberInfiniteTransition(label = "reteSpin")
    val reteAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 48000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reteAngle"
    )

    // Success expand & fade animation
    val successScale by animateFloatAsState(
        targetValue = if (isSuccess) 1.32f else 1f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "successScale"
    )
    val successAlpha by animateFloatAsState(
        targetValue = if (isSuccess) 0f else 1f,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "successAlpha"
    )

    fun triggerError(msg: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isError = true
        terminalLog = "> ERR :: $msg"
        scope.launch {
            for (d in listOf(-16f, 16f, -12f, 12f, -6f, 0f)) {
                shakeOffset.animateTo(d, tween(42))
            }
            delay(500)
            isError = false
            enteredPin = ""
            gestureSteps = emptyList()
            calibrationProgress.snapTo(0f)
        }
    }

    fun triggerSuccess(msg: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isSuccess = true
        terminalLog = "> OK :: $msg"
        scope.launch {
            delay(650)
            onUnlocked()
        }
    }

    fun onDigitPressed(digit: Int) {
        if (isSuccess || enteredPin.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val angle = (digit * 36f)
        targetAlidadeAngle = angle
        val nextPin = enteredPin + digit.toString()
        enteredPin = nextPin
        terminalLog = "> AZIMUTH ${angle.toInt()}° | INPUT [${"◆".repeat(nextPin.length)}${"◇".repeat(4 - nextPin.length)}]"

        if (nextPin.length == 4) {
            if (nextPin == savedPin || (savedPin == "1448" && nextPin == "1448")) {
                triggerSuccess("تم التحقق — جاري فتح مرصد المطور...")
            } else {
                triggerError("رمز المطور غير صحيح (${nextPin})")
            }
        }
    }

    val compassSectors = listOf(
        0 to "الشمال 0°",
        90 to "الشرق 90°",
        180 to "الجنوب 180°",
        270 to "الغرب 270°"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(ObsEmeraldDark, ObsBg, Color(0xFF020B08)),
                    radius = 1200f
                )
            )
            .graphicsLayer {
                scaleX = successScale
                scaleY = successScale
                alpha = successAlpha
            }
    ) {
        // Subtle Golden Astronomical Background Grid
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height * 0.30f
            val gridColor = BrassGold.copy(alpha = 0.06f)
            for (r in 1..6) {
                drawCircle(
                    color = gridColor,
                    radius = r * 115f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1f)
                )
            }
            for (deg in 0 until 360 step 30) {
                val rad = deg * PI / 180.0
                drawLine(
                    color = gridColor,
                    start = Offset(cx, cy),
                    end = Offset(cx + (cos(rad) * 900f).toFloat(), cy + (sin(rad) * 900f).toFloat()),
                    strokeWidth = 1f
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.07f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.40f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = BrassLight,
                        modifier = Modifier.padding(8.dp).size(20.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (recordGestureOnly) "🧭 تسجيل حركة الأسطرلاب" else "🔭 بوابة مرصد المطور",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = BrassLight
                    )
                    Text(
                        text = "MIQAT ASTROLABE SECURITY",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        color = ObsEmeraldAccent
                    )
                }

                Spacer(modifier = Modifier.size(36.dp))
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Realistic Compose Canvas Astronomical Astrolabe
            Box(
                modifier = Modifier
                    .size(248.dp)
                    .graphicsLayer { translationX = shakeOffset.value },
                contentAlignment = Alignment.Center
            ) {
                RealisticAstrolabeCanvas(
                    reteAngle = reteAngle,
                    alidadeAngle = alidadeAngle,
                    calibrationProgress = calibrationProgress.value,
                    isError = isError,
                    isSuccess = isSuccess,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Mini Monospace Terminal Status Bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xAA020D0A),
                border = BorderStroke(1.dp, if (isError) ErrorRed else BrassGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = terminalLog,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    color = when {
                        isError -> ErrorRed
                        isSuccess -> ObsEmeraldAccent
                        else -> BrassLight
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mode Switcher Tabs (PIN vs Astronomical Calibration)
            if (!recordGestureOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .border(1.dp, BrassGold.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(0 to "🔑 رمز المطور (PIN)", 1 to "🧭 المعايرة الفلكية")
                    tabs.forEach { (id, label) ->
                        val sel = activeTab == id
                        Surface(
                            onClick = {
                                activeTab = id
                                isError = false
                                terminalLog = if (id == 0) "> PIN.MODE :: أدخل رمز المطور"
                                else if (savedGesture.isNotEmpty()) "> GESTURE.MODE :: نفّذ حركتك ثم اضغط مطولاً"
                                else "> CALIB.MODE :: اضغط مطولاً 1.2 ثانية للمعايرة"
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) ObsEmeraldAccent.copy(alpha = 0.30f) else Color.Transparent,
                            border = if (sel) BorderStroke(1.dp, BrassGold) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) BrassLight else Color.White.copy(alpha = 0.65f),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 10.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            if (activeTab == 0 && !recordGestureOnly) {
                // === TAB 1: PIN MODE (4 Glowing Diamonds + Translucent Numeric Keypad) ===
                Row(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer { translationX = shakeOffset.value }
                ) {
                    for (i in 0 until 4) {
                        val filled = i < enteredPin.length
                        val diamondColor = when {
                            isError -> ErrorRed
                            isSuccess -> ObsEmeraldAccent
                            filled -> BrassLight
                            else -> BrassGold.copy(alpha = 0.28f)
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .rotate(45f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    if (filled || isError || isSuccess) diamondColor.copy(alpha = 0.85f)
                                    else Color.White.copy(alpha = 0.04f)
                                )
                                .border(1.5.dp, diamondColor, RoundedCornerShape(4.dp))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Translucent Glass Numeric Keypad
                val rows = listOf(
                    listOf(1, 2, 3),
                    listOf(4, 5, 6),
                    listOf(7, 8, 9)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.widthIn(max = 310.dp)
                ) {
                    rows.forEach { rowDigits ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowDigits.forEach { d ->
                                KeypadGlassButton(
                                    label = "$d",
                                    subAngle = "${d * 36}°",
                                    modifier = Modifier.weight(1f),
                                    onClick = { onDigitPressed(d) }
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Clear
                        KeypadGlassButton(
                            label = "C",
                            subAngle = "مسح",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                enteredPin = ""
                                targetAlidadeAngle = 0f
                                terminalLog = "> CLEARED :: 0°"
                            }
                        )
                        // 0
                        KeypadGlassButton(
                            label = "0",
                            subAngle = "0°",
                            modifier = Modifier.weight(1f),
                            onClick = { onDigitPressed(0) }
                        )
                        // Backspace
                        KeypadGlassButton(
                            label = "⌫",
                            subAngle = "حذف",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (enteredPin.isNotEmpty()) {
                                    enteredPin = enteredPin.dropLast(1)
                                }
                            }
                        )
                    }
                }
            } else {
                // === TAB 2: ASTRONOMICAL CALIBRATION (Custom Star Sequence + 1.2s Long-Press) ===
                Text(
                    text = when {
                        recordGestureOnly -> "اضغط على 3 أو 4 اتجاهات فلكية بالترتيب الذي تختاره، ثم اضغط مطولاً 1.2 ثانية لحفظ حركتك السرية:"
                        savedGesture.isNotEmpty() -> "نفّذ تسلسل النجوم السري الذي سجلته، ثم اضغط مطولاً 1.2 ثانية لفتح مرصد المطور:"
                        else -> "يمكنك اختيار اتجاهات فلكية أو الضغط المطول 1.2 ثانية مباشرة لإتمام المعايرة الفلكية:"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                    color = Color.White.copy(alpha = 0.80f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                // 4 Astronomical Compass Sector Buttons (Rotate Alidade & Record/Match Secret Sequence)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    compassSectors.forEach { (deg, lbl) ->
                        val countInSeq = gestureSteps.count { it == deg }
                        Surface(
                            onClick = {
                                if (gestureSteps.size < 6) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    gestureSteps = gestureSteps + deg
                                    targetAlidadeAngle = deg.toFloat()
                                    terminalLog = "> SEQ [${gestureSteps.joinToString("→") { "${it}°" }}]"
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (countInSeq > 0) ObsEmeraldAccent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(1.dp, if (countInSeq > 0) BrassLight else BrassGold.copy(alpha = 0.35f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "✦",
                                    color = BrassLight,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (gestureSteps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "التسلسل: ${gestureSteps.joinToString(" ➔ ") { "${it}°" }}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.5.sp,
                            color = BrassLight
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "مسح",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ErrorRed,
                            modifier = Modifier.clickable {
                                gestureSteps = emptyList()
                                terminalLog = "> SEQ CLEARED"
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 1.2-Second Long-Press Calibration Button (pointerInput)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = if (isCalibrating) listOf(BrassDark, BrassGold)
                                else listOf(ObsEmeraldDark, ObsEmeraldAccent)
                            )
                        )
                        .border(1.4.dp, BrassLight, RoundedCornerShape(18.dp))
                        .pointerInput(recordGestureOnly, savedGesture, gestureSteps) {
                            coroutineScope {
                                while (true) {
                                    awaitPointerEventScope {
                                        awaitFirstDown(requireUnconsumed = false)
                                    }
                                    isCalibrating = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    terminalLog = "> CALIBRATING :: 0% ..."
                                    val job = launch {
                                        calibrationProgress.snapTo(0f)
                                        calibrationProgress.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 1200, easing = LinearEasing)
                                        )
                                        if (calibrationProgress.value >= 0.99f) {
                                            val seqStr = gestureSteps.joinToString("-")
                                            if (recordGestureOnly) {
                                                if (gestureSteps.size < 3) {
                                                    triggerError("اختر 3 اتجاهات فلكية على الأقل قبل الحفظ")
                                                } else {
                                                    onGestureRecorded(seqStr)
                                                }
                                            } else {
                                                if (savedGesture.isEmpty() || seqStr == savedGesture) {
                                                    triggerSuccess("اكتملت المعايرة الفلكية — أهلاً بالمطور!")
                                                } else {
                                                    triggerError("حركة المعايرة غير مطابقة للتسلسل المحفوظ")
                                                }
                                            }
                                        }
                                    }
                                    awaitPointerEventScope {
                                        waitForUpOrCancellation()
                                    }
                                    isCalibrating = false
                                    if (job.isActive) {
                                        job.cancel()
                                        launch {
                                            calibrationProgress.animateTo(0f, tween(220))
                                        }
                                        if (!isSuccess && !isError) {
                                            terminalLog = "> HOLD 1.2s :: استمر بالضغط حتى تكتمل الحلقة"
                                        }
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = null,
                            tint = if (isCalibrating) ObsBg else BrassLight,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                isCalibrating -> "جاري المعايرة الفلكية... ${(calibrationProgress.value * 100).toInt()}%"
                                recordGestureOnly -> "اضغط مطولاً (1.2 ث) لحفظ الحركة السرية"
                                else -> "اضغط مطولاً (1.2 ث) لإتمام المعايرة والفتح"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isCalibrating) ObsBg else Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun KeypadGlassButton(
    label: String,
    subAngle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.30f))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BrassLight
            )
            Text(
                text = subAngle,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = ObsEmeraldAccent.copy(alpha = 0.90f)
            )
        }
    }
}

/**
 * Authentic Astronomical Astrolabe drawn 100% with Jetpack Compose Canvas:
 * 1. Kursi (Decorative Throne + Top Suspension Ring)
 * 2. Limb (Outer Graduated Rim with 360 degree tick marks + 0°, 90°, 180°, 270° labels)
 * 3. Tympan (Altitude Almucantar circles + Hour/Azimuth curves)
 * 4. Rete (Rotating Zodiac Ecliptic Ring + Star Pointers)
 * 5. Alidade (Rotating Sight-Rule pointing to each pressed digit/sector)
 * 6. Central Brass Pin + Calibration Progress Ring
 */
@Composable
private fun RealisticAstrolabeCanvas(
    reteAngle: Float,
    alidadeAngle: Float,
    calibrationProgress: Float,
    isError: Boolean,
    isSuccess: Boolean,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            color = android.graphics.Color.parseColor("#F5D77A")
            textAlign = Paint.Align.CENTER
            textSize = 24f
            typeface = android.graphics.Typeface.MONOSPACE
            isFakeBoldText = true
        }
    }

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height * 0.56f
        val outerR = size.minDimension * 0.40f
        val innerLimbR = outerR * 0.84f
        val accentStroke = when {
            isError -> ErrorRed
            isSuccess -> ObsEmeraldAccent
            else -> BrassGold
        }

        // 1. KURSI (Top decorative throne + hanging ring)
        val kursiTopY = cy - outerR - 22.dp.toPx()
        val ringCenterY = kursiTopY - 6.dp.toPx()
        drawCircle(
            color = BrassGold,
            radius = 9.dp.toPx(),
            center = Offset(cx, ringCenterY),
            style = Stroke(width = 2.6.dp.toPx())
        )
        val kursiPath = Path().apply {
            moveTo(cx - 24.dp.toPx(), cy - outerR + 4.dp.toPx())
            quadraticBezierTo(cx - 14.dp.toPx(), kursiTopY + 8.dp.toPx(), cx, kursiTopY)
            quadraticBezierTo(cx + 14.dp.toPx(), kursiTopY + 8.dp.toPx(), cx + 24.dp.toPx(), cy - outerR + 4.dp.toPx())
            close()
        }
        drawPath(
            path = kursiPath,
            brush = Brush.verticalGradient(listOf(BrassLight, BrassDark))
        )
        drawPath(
            path = kursiPath,
            color = BrassLight,
            style = Stroke(width = 1.4.dp.toPx())
        )

        // 2. OUTER MATER & LIMB (Graduated 360-degree brass ring)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0A2A21), Color(0xFF051812), Color(0xFF030E0B)),
                center = Offset(cx, cy),
                radius = outerR
            ),
            radius = outerR,
            center = Offset(cx, cy)
        )
        drawCircle(
            brush = Brush.sweepGradient(listOf(BrassDark, BrassGold, BrassLight, BrassGold, BrassDark)),
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 3.5.dp.toPx())
        )
        drawCircle(
            color = accentStroke.copy(alpha = 0.70f),
            radius = innerLimbR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )

        // 360 Degree Tick Marks on the Limb
        for (deg in 0 until 360) {
            val rad = (deg - 90.0) * PI / 180.0
            val isMajor = deg % 30 == 0
            val isMed = deg % 10 == 0
            val tickLen = when {
                isMajor -> outerR - innerLimbR - 2f
                isMed -> (outerR - innerLimbR) * 0.58f
                deg % 5 == 0 -> (outerR - innerLimbR) * 0.38f
                else -> (outerR - innerLimbR) * 0.20f
            }
            val rStart = outerR - 2.dp.toPx()
            val rEnd = rStart - tickLen
            drawLine(
                color = if (isMajor) BrassLight else if (isMed) BrassGold.copy(alpha = 0.75f) else BrassGold.copy(alpha = 0.32f),
                start = Offset(cx + (rStart * cos(rad)).toFloat(), cy + (rStart * sin(rad)).toFloat()),
                end = Offset(cx + (rEnd * cos(rad)).toFloat(), cy + (rEnd * sin(rad)).toFloat()),
                strokeWidth = if (isMajor) 2.2f else if (isMed) 1.4f else 0.7f
            )
        }

        // Cardinal Degree Labels (0°, 90°, 180°, 270°)
        val labelR = outerR + 13.dp.toPx()
        val cardinals = listOf(0 to "0°", 90 to "90°", 180 to "180°", 270 to "270°")
        drawContext.canvas.nativeCanvas.apply {
            for ((deg, txt) in cardinals) {
                if (deg == 0) continue // Kursi occupies 0° top; draw 0° slightly inside limb
                val rad = (deg - 90.0) * PI / 180.0
                val lx = cx + (labelR * cos(rad)).toFloat()
                val ly = cy + (labelR * sin(rad)).toFloat() + 8f
                drawText(txt, lx, ly, labelPaint)
            }
            drawText("0°", cx, cy - innerLimbR + 24f, labelPaint)
        }

        // 3. TYMPAN (Altitude Almucantar Circles & Hour Lines)
        val tympanColor = ObsEmeraldAccent.copy(alpha = 0.34f)
        for (i in 1..4) {
            val r = innerLimbR * (0.22f * i)
            val offsetY = -innerLimbR * 0.14f * (4 - i) / 3f
            drawCircle(
                color = tympanColor,
                radius = r,
                center = Offset(cx, cy + offsetY),
                style = Stroke(width = 1.1f)
            )
        }
        // Meridian & Horizon lines + Hour Arcs
        drawLine(tympanColor, Offset(cx - innerLimbR, cy), Offset(cx + innerLimbR, cy), strokeWidth = 1.2f)
        drawLine(tympanColor, Offset(cx, cy - innerLimbR), Offset(cx, cy + innerLimbR), strokeWidth = 1.2f)
        for (h in 1..3) {
            val hr = innerLimbR * (0.45f + h * 0.16f)
            drawArc(
                color = BrassGold.copy(alpha = 0.22f),
                startAngle = 25f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(cx - hr, cy - hr * 0.55f),
                size = Size(hr * 2f, hr * 1.55f),
                style = Stroke(width = 1.1f)
            )
        }

        // 4. RETE (Rotating Zodiac Ecliptic Ring + Star Pointers)
        rotate(degrees = reteAngle, pivot = Offset(cx, cy)) {
            val eclipticR = innerLimbR * 0.56f
            val eclipticCenter = Offset(cx, cy - innerLimbR * 0.18f)
            drawCircle(
                color = BrassGold.copy(alpha = 0.85f),
                radius = eclipticR,
                center = eclipticCenter,
                style = Stroke(width = 3.2.dp.toPx())
            )
            // 12 Zodiac divisions on ecliptic
            for (z in 0 until 12) {
                val rad = z * 30.0 * PI / 180.0
                drawLine(
                    color = BrassLight.copy(alpha = 0.8f),
                    start = Offset(eclipticCenter.x + ((eclipticR - 5f) * cos(rad)).toFloat(), eclipticCenter.y + ((eclipticR - 5f) * sin(rad)).toFloat()),
                    end = Offset(eclipticCenter.x + ((eclipticR + 5f) * cos(rad)).toFloat(), eclipticCenter.y + ((eclipticR + 5f) * sin(rad)).toFloat()),
                    strokeWidth = 1.6f
                )
            }
            // Star Pointers (مؤشرات النجوم)
            val starAngles = listOf(22f, 74f, 138f, 205f, 262f, 318f)
            for (sa in starAngles) {
                val rad = sa * PI / 180.0
                val baseR = innerLimbR * 0.82f
                val tipR = innerLimbR * 0.58f
                val bx = cx + (baseR * cos(rad)).toFloat()
                val by = cy + (baseR * sin(rad)).toFloat()
                val tx = cx + (tipR * cos(rad)).toFloat()
                val ty = cy + (tipR * sin(rad)).toFloat()
                drawLine(
                    color = BrassLight,
                    start = Offset(bx, by),
                    end = Offset(tx, ty),
                    strokeWidth = 2.4f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = BrassLight, radius = 3.2f, center = Offset(tx, ty))
            }
        }

        // 5. ALIDADE (Rotating Brass Sight-Rule pointing toward active digit/sector)
        rotate(degrees = alidadeAngle, pivot = Offset(cx, cy)) {
            val ruleLen = innerLimbR * 0.94f
            val alidadePath = Path().apply {
                moveTo(cx, cy - ruleLen)
                lineTo(cx + 6.dp.toPx(), cy - 12.dp.toPx())
                lineTo(cx + 6.dp.toPx(), cy + 12.dp.toPx())
                lineTo(cx, cy + ruleLen)
                lineTo(cx - 6.dp.toPx(), cy + 12.dp.toPx())
                lineTo(cx - 6.dp.toPx(), cy - 12.dp.toPx())
                close()
            }
            drawPath(
                path = alidadePath,
                brush = Brush.verticalGradient(listOf(BrassLight, BrassGold, BrassDark))
            )
            drawPath(
                path = alidadePath,
                color = BrassLight,
                style = Stroke(width = 1.2.dp.toPx())
            )
            // Glowing emerald sight-tip at top pointer
            drawCircle(
                color = if (isError) ErrorRed else ObsEmeraldAccent,
                radius = 4.dp.toPx(),
                center = Offset(cx, cy - ruleLen + 10.dp.toPx())
            )
        }

        // 6. CALIBRATION PROGRESS RING (1.2s Long-Press)
        if (calibrationProgress > 0.005f) {
            val progR = outerR + 5.dp.toPx()
            drawArc(
                brush = Brush.sweepGradient(listOf(BrassDark, BrassGold, BrassLight, ObsEmeraldAccent)),
                startAngle = -90f,
                sweepAngle = 360f * calibrationProgress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(cx - progR, cy - progR),
                size = Size(progR * 2f, progR * 2f),
                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 7. CENTRAL METALLIC PIN (القطب المركزي)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BrassLight, BrassGold, BrassDark),
                center = Offset(cx - 2f, cy - 2f),
                radius = 11.dp.toPx()
            ),
            radius = 9.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = ObsBg,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}
