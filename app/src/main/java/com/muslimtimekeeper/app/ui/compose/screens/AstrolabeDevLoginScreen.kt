package com.muslimtimekeeper.app.ui.compose.screens

import android.app.Dialog
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.text.style.TextOverflow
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
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val ObsBg = Color(0xFF04140F)
private val ObsEmeraldDark = Color(0xFF0B3328)
private val ObsEmeraldAccent = Color(0xFF149672)
private val BrassGold = Color(0xFFD4AF37)
private val BrassLight = Color(0xFFF5D77A)
private val BrassDark = Color(0xFF8C6D1F)
private val ErrorRed = Color(0xFFEF4444)

private data class AstroSectorDef(
    val index: Int,
    val deg: Int,
    val labelAr: String
)

private val ASTRO_SECTORS_12 = listOf(
    AstroSectorDef(1, 0, "القطب"),
    AstroSectorDef(2, 30, "الفرقد"),
    AstroSectorDef(3, 60, "النسر"),
    AstroSectorDef(4, 90, "المشرق"),
    AstroSectorDef(5, 120, "الثريا"),
    AstroSectorDef(6, 150, "الجوزاء"),
    AstroSectorDef(7, 180, "سهيل"),
    AstroSectorDef(8, 210, "الشعرى"),
    AstroSectorDef(9, 240, "الميزان"),
    AstroSectorDef(10, 270, "المغرب"),
    AstroSectorDef(11, 300, "السماك"),
    AstroSectorDef(12, 330, "العقرب")
)

private fun shortestAngleDelta(fromDeg: Float, toDeg: Float): Float {
    var diff = (toDeg - fromDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}

object AstrolabeDevLoginDialog {
    /**
     * Full-screen Jetpack Compose Astronomical Astrolabe Developer Login screen.
     * Supports 3 developer profiles (1 Primary + 2 Backup), smooth 60fps wall-clock Astrolabe
     * needle rotation, tap & drag sector drawing, and 2.4s fingerprint-style long-press unlock.
     */
    fun show(
        activity: ComponentActivity,
        store: PrefsStore,
        targetSlot: Int = 1,
        recordGestureOnly: Boolean = false,
        onGestureRecorded: ((String) -> Unit)? = null,
        onUnlocked: (Int) -> Unit = {}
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
                        initialSlot = targetSlot,
                        recordGestureOnly = recordGestureOnly,
                        onDismiss = { dlg.dismiss() },
                        onGestureRecorded = { slot, pattern ->
                            store.setDevAstrolabeGesture(slot, pattern)
                            dlg.dismiss()
                            onGestureRecorded?.invoke(pattern)
                        },
                        onUnlocked = { slot ->
                            dlg.dismiss()
                            onUnlocked(slot)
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
    initialSlot: Int = 1,
    recordGestureOnly: Boolean = false,
    onDismiss: () -> Unit,
    onGestureRecorded: (Int, String) -> Unit = { _, _ -> },
    onUnlocked: (Int) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val availableDevs = remember {
        listOf(1, 2, 3).map { store.getDevAccount(it) }.filter { it.slot == 1 || it.enabled }
    }
    var selectedSlot by remember {
        mutableIntStateOf(
            if (recordGestureOnly) initialSlot.coerceIn(1, 3)
            else availableDevs.firstOrNull { it.slot == initialSlot }?.slot ?: 1
        )
    }

    val activeDev = remember(selectedSlot) { store.getDevAccount(selectedSlot) }
    val activeDevDisplay = remember(activeDev) {
        val nm = activeDev.nameAr.ifBlank { activeDev.nameEn }.ifBlank { "المطور #$selectedSlot" }
        val roleLbl = when (selectedSlot) {
            1 -> "المطور الأول"
            2 -> "المطور الثاني"
            else -> "المطور الثالث"
        }
        "$roleLbl • $nm"
    }

    val savedPin = remember(selectedSlot) { store.getDevAstrolabePin(selectedSlot) }
    val savedGesture = remember(selectedSlot) { store.getDevAstrolabeGesture(selectedSlot) }

    // 0 = PIN Tab, 1 = Astronomical Calibration Tab
    var activeTab by remember { mutableIntStateOf(if (recordGestureOnly) 1 else 0) }
    var enteredPin by remember { mutableStateOf("") }
    var targetAlidadeAngle by remember { mutableFloatStateOf(0f) }
    var activeHoverSectorDeg by remember { mutableStateOf<Int?>(null) }
    var lastDraggedSectorDeg by remember { mutableStateOf<Int?>(null) }
    var terminalLog by remember(selectedSlot, recordGestureOnly) {
        mutableStateOf(
            if (recordGestureOnly) "> REC [DEV#$selectedSlot] :: ارسم أو اضغط 3 إلى 6 قطاعات ثم اضغط مطولاً على البصمة"
            else "> ASTROLABE [DEV#$selectedSlot] :: اختر الباسورد أو ارسم شفرة الإسطرلاب"
        )
    }

    // Gesture nodes sequence (e.g., "0-120-240-30")
    var gestureSteps by remember(selectedSlot) { mutableStateOf<List<Int>>(emptyList()) }

    // Wall-clock 60fps animation states (100% immune to Android 0x Animator Duration Scale!)
    var enterProgress by remember { mutableFloatStateOf(0f) }
    var alidadeAngle by remember { mutableFloatStateOf(0f) }
    var reteAngle by remember { mutableFloatStateOf(0f) }
    var pulsePhase by remember { mutableFloatStateOf(0f) }
    var calibrationProgress by remember { mutableFloatStateOf(0f) }
    var isCalibrating by remember { mutableStateOf(false) }

    // Feedback states
    var isError by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    var shakeOffset by remember { mutableFloatStateOf(0f) }
    var successScale by remember { mutableFloatStateOf(1f) }
    var successAlpha by remember { mutableFloatStateOf(1f) }

    // Smooth wall-clock entrance animation when opening the Astrolabe panel (360ms ease-out)
    LaunchedEffect(Unit) {
        val t0 = System.nanoTime()
        val durNs = 360_000_000L
        while (true) {
            val raw = ((System.nanoTime() - t0).toFloat() / durNs).coerceIn(0f, 1f)
            val inv = 1f - raw
            enterProgress = 1f - inv * inv * inv
            if (raw >= 1f) break
            delay(16L)
        }
    }

    // Continuous 60fps wall-clock Astrolabe engine:
    // - Silky smooth Rete zodiac ring spin
    // - Smooth exponential-damping Alidade needle glide (never jumps/snaps!)
    // - Fingerprint pulse wave
    LaunchedEffect(Unit) {
        var lastNs = System.nanoTime()
        while (true) {
            val nowNs = System.nanoTime()
            val dt = ((nowNs - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
            lastNs = nowNs

            reteAngle = (reteAngle + dt * 7.5f) % 360f
            pulsePhase = (pulsePhase + dt * 3.8f) % (2f * PI.toFloat())

            if (isSuccess) {
                alidadeAngle += dt * 760f
            } else {
                val delta = shortestAngleDelta(alidadeAngle, targetAlidadeAngle)
                if (abs(delta) > 0.12f) {
                    val step = delta * (1f - kotlin.math.exp(-dt * 11.5f))
                    alidadeAngle += step
                } else {
                    alidadeAngle = targetAlidadeAngle
                }
            }
            delay(16L)
        }
    }

    fun triggerError(msg: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isError = true
        terminalLog = "> ERR :: $msg"
        scope.launch {
            val seq = listOf(-16f, 16f, -12f, 12f, -6f, 0f)
            for (targetShake in seq) {
                val startS = shakeOffset
                val t0 = System.nanoTime()
                while (true) {
                    val u = ((System.nanoTime() - t0) / 42_000_000f).coerceIn(0f, 1f)
                    shakeOffset = startS + (targetShake - startS) * u
                    if (u >= 1f) break
                    delay(12L)
                }
            }
            delay(480L)
            isError = false
            enteredPin = ""
            gestureSteps = emptyList()
            calibrationProgress = 0f
        }
    }

    fun triggerSuccess(msg: String) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isSuccess = true
        terminalLog = "> OK :: $msg"
        scope.launch {
            val t0 = System.nanoTime()
            val durNs = 620_000_000L
            while (true) {
                val raw = ((System.nanoTime() - t0).toFloat() / durNs).coerceIn(0f, 1f)
                val eased = raw * raw * (3f - 2f * raw)
                successScale = 1f + 0.30f * eased
                successAlpha = 1f - eased
                if (raw >= 1f) break
                delay(16L)
            }
            onUnlocked(selectedSlot)
        }
    }

    fun onSectorSelected(deg: Int) {
        if (isSuccess || gestureSteps.size >= 6) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        targetAlidadeAngle = deg.toFloat()
        activeHoverSectorDeg = deg
        val next = gestureSteps + deg
        gestureSteps = next
        val sec = ASTRO_SECTORS_12.firstOrNull { it.deg == deg }
        val lbl = sec?.labelAr ?: "$deg°"
        terminalLog = "> SECTOR ${sec?.index ?: 0} [$deg° $lbl] | SEQ [${next.joinToString("➔") { "${it}°" }}]"
    }

    fun onDigitPressed(digit: Int) {
        if (isSuccess || enteredPin.length >= 4) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val angle = (digit * 36f)
        targetAlidadeAngle = angle
        val nextPin = enteredPin + digit.toString()
        enteredPin = nextPin
        terminalLog = "> AZIMUTH ${angle.toInt()}° | PIN [${"◆".repeat(nextPin.length)}${"◇".repeat(4 - nextPin.length)}]"

        if (nextPin.length == 4) {
            if (savedPin.length == 4 && nextPin == savedPin) {
                triggerSuccess("أهلاً بك ($activeDevDisplay) — جاري الفتح...")
            } else if (selectedSlot == 1 && savedPin.isBlank() && nextPin == "1448") {
                triggerSuccess("أهلاً بك ($activeDevDisplay) — جاري الفتح...")
            } else {
                triggerError("رمز المطور #$selectedSlot غير صحيح")
            }
        }
    }

    fun evaluateCalibration() {
        val pattern = gestureSteps.joinToString("-")
        if (recordGestureOnly) {
            if (gestureSteps.size < 3) {
                triggerError("اختر 3 قطاعات على الأقل (حتى 6) لحفظ شفرة قوية")
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                terminalLog = "> SAVED [DEV#$selectedSlot] :: ${gestureSteps.joinToString(" ➔ ") { "${it}°" }}"
                onGestureRecorded(selectedSlot, pattern)
            }
        } else {
            if (savedGesture.isNotBlank()) {
                if (pattern == savedGesture) {
                    triggerSuccess("تطابق شفرة الإسطرلاب لـ ($activeDevDisplay)!")
                } else {
                    triggerError("شفرة الإسطرلاب غير مطابقة للمطور #$selectedSlot")
                }
            } else if (selectedSlot == 1) {
                triggerSuccess("تمت المعايرة الفلكية بنجاح — أهلاً بالمطور الأول!")
            } else {
                triggerError("المطور #$selectedSlot لم يسجل شفرة إسطرلاب بعد — استخدم الباسورد")
            }
        }
    }

    val combinedScale = (0.93f + 0.07f * enterProgress) * successScale
    val combinedAlpha = (enterProgress * successAlpha).coerceIn(0f, 1f)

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
                scaleX = combinedScale
                scaleY = combinedScale
                alpha = combinedAlpha
                translationX = shakeOffset
                translationY = (1f - enterProgress) * 28f
            }
    ) {
        // Astronomical Celestial Grid Background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.34f
            val gridColor = BrassGold.copy(alpha = 0.065f)
            for (r in 1..7) {
                drawCircle(
                    color = gridColor,
                    radius = r * (w * 0.14f),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1f)
                )
            }
            for (a in 0 until 12) {
                val rad = a * 30.0 * PI / 180.0
                drawLine(
                    color = gridColor,
                    start = Offset(cx, cy),
                    end = Offset(cx + (w * 1.1f * cos(rad)).toFloat(), cy + (w * 1.1f * sin(rad)).toFloat()),
                    strokeWidth = 1f
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar: Back + Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onDismiss,
                    shape = CircleShape,
                    color = ObsEmeraldDark.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "إغلاق",
                        tint = BrassLight,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (recordGestureOnly) "تسجيل شفرة الإسطرلاب" else "بوابة المرصد الفلكي",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        ),
                        color = BrassLight
                    )
                    Text(
                        text = activeDevDisplay,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = ObsEmeraldAccent
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = BrassGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "#$selectedSlot",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = BrassLight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Developer Profile Selector (1st / 2nd / 3rd Developer)
            if (!recordGestureOnly && availableDevs.size > 1) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    for (dev in availableDevs) {
                        val isSel = dev.slot == selectedSlot
                        val roleShort = when (dev.slot) {
                            1 -> "المطور ١"
                            2 -> "المطور ٢"
                            else -> "المطور ٣"
                        }
                        val dispName = dev.nameAr.ifBlank { dev.nameEn }
                        Surface(
                            onClick = {
                                if (!isSel) {
                                    selectedSlot = dev.slot
                                    enteredPin = ""
                                    gestureSteps = emptyList()
                                    isError = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) BrassGold.copy(alpha = 0.22f) else ObsEmeraldDark.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = if (isSel) 1.4.dp else 0.8.dp,
                                color = if (isSel) BrassLight else BrassGold.copy(alpha = 0.3f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (dev.slot == 1) Icons.Rounded.VerifiedUser else Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = if (isSel) BrassLight else ObsEmeraldAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "$roleShort: $dispName",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.5.sp
                                    ),
                                    color = if (isSel) BrassLight else Color.White.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Interactive 12-Sector Astrolabe Canvas:
            // Supports BOTH continuous finger drag-drawing AND direct sector tap!
            Box(
                modifier = Modifier
                    .size(246.dp)
                    .pointerInput(activeTab, recordGestureOnly, selectedSlot, gestureSteps) {
                        detectTapGestures { offset ->
                            if (activeTab == 1 || recordGestureOnly) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dist = hypot(dx, dy)
                                val minR = size.width * 0.14f
                                if (dist >= minR) {
                                    val rawDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI) + 90.0 + 360.0) % 360.0
                                    val snapped = (((rawDeg + 15.0) % 360.0) / 30.0).toInt().coerceIn(0, 11) * 30
                                    onSectorSelected(snapped)
                                }
                            }
                        }
                    }
                    .pointerInput(activeTab, recordGestureOnly, selectedSlot) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                if (activeTab == 1 || recordGestureOnly) {
                                    lastDraggedSectorDeg = null
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    if (hypot(dx, dy) >= size.width * 0.14f) {
                                        val rawDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI) + 90.0 + 360.0) % 360.0
                                        targetAlidadeAngle = rawDeg.toFloat()
                                        val snapped = (((rawDeg + 15.0) % 360.0) / 30.0).toInt().coerceIn(0, 11) * 30
                                        lastDraggedSectorDeg = snapped
                                        onSectorSelected(snapped)
                                    }
                                }
                            },
                            onDragEnd = { lastDraggedSectorDeg = null },
                            onDragCancel = { lastDraggedSectorDeg = null },
                            onDrag = { change, _ ->
                                if (activeTab == 1 || recordGestureOnly) {
                                    change.consume()
                                    val offset = change.position
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    if (hypot(dx, dy) >= size.width * 0.14f) {
                                        val rawDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI) + 90.0 + 360.0) % 360.0
                                        targetAlidadeAngle = rawDeg.toFloat()
                                        val snapped = (((rawDeg + 15.0) % 360.0) / 30.0).toInt().coerceIn(0, 11) * 30
                                        activeHoverSectorDeg = snapped
                                        if (snapped != lastDraggedSectorDeg) {
                                            lastDraggedSectorDeg = snapped
                                            onSectorSelected(snapped)
                                        }
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AstrolabeInstrumentCanvas(
                    reteAngle = reteAngle,
                    alidadeAngle = alidadeAngle,
                    calibrationProgress = calibrationProgress,
                    isError = isError,
                    isSuccess = isSuccess,
                    show12Sectors = (activeTab == 1 || recordGestureOnly),
                    selectedSequence = gestureSteps,
                    highlightedSectorDeg = activeHoverSectorDeg,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Monospace Astronomical Terminal Status
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF020E0A),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isError) ErrorRed.copy(alpha = 0.8f) else BrassGold.copy(alpha = 0.38f)
                )
            ) {
                Text(
                    text = terminalLog,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = if (isError) ErrorRed else if (isSuccess) ObsEmeraldAccent else BrassLight,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode Tabs: PIN vs Astronomical Calibration (hidden in recordGestureOnly mode)
            if (!recordGestureOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsEmeraldDark.copy(alpha = 0.65f))
                        .border(1.dp, BrassGold.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabs = listOf(0 to "🔑 الباسورد (PIN)", 1 to "🧭 شفرة الإسطرلاب (12 قطاع)")
                    for ((idx, label) in tabs) {
                        val sel = activeTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (sel) Brush.horizontalGradient(listOf(BrassDark, BrassGold))
                                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .clickable {
                                    activeTab = idx
                                    isError = false
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                ),
                                color = if (sel) ObsBg else BrassLight.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (activeTab == 0 && !recordGestureOnly) {
                // === TAB 0: 4-DIAMOND PIN + GLASS KEYPAD ===
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    for (i in 0 until 4) {
                        val filled = i < enteredPin.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer { rotationZ = 45f }
                                .background(
                                    color = when {
                                        isError -> ErrorRed
                                        filled -> BrassLight
                                        else -> ObsEmeraldDark.copy(alpha = 0.6f)
                                    },
                                    shape = RoundedCornerShape(3.dp)
                                )
                                .border(
                                    width = 1.4.dp,
                                    color = if (isError) ErrorRed else BrassGold,
                                    shape = RoundedCornerShape(3.dp)
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val rows = listOf(
                    listOf(1, 2, 3),
                    listOf(4, 5, 6),
                    listOf(7, 8, 9),
                    listOf(-1, 0, -2)
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(0.88f)
                ) {
                    for (row in rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (key in row) {
                                Surface(
                                    onClick = {
                                        when (key) {
                                            -1 -> {
                                                enteredPin = ""
                                                isError = false
                                                terminalLog = "> CLEAR :: تم مسح الإدخال"
                                            }
                                            -2 -> {
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                            else -> onDigitPressed(key)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    color = ObsEmeraldDark.copy(alpha = 0.62f),
                                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when (key) {
                                            -1 -> Text(
                                                text = "مسح",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = BrassLight.copy(alpha = 0.85f)
                                            )
                                            -2 -> Icon(
                                                imageVector = Icons.Rounded.Backspace,
                                                contentDescription = "حذف",
                                                tint = BrassLight,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            else -> Text(
                                                text = key.toString(),
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 20.sp
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // === TAB 1: 12-SECTOR ASTRONOMICAL CIPHER + DRAG DRAWING + FINGERPRINT HOLD ===
                Text(
                    text = if (recordGestureOnly) {
                        "اسحب بإصبعك على الإسطرلاب أو اضغط على القطاعات (من 3 إلى 6) ثم اضغط مطولاً على البصمة بالأسفل:"
                    } else if (savedGesture.isNotBlank()) {
                        "ارسم شفرة الإسطرلاب الخاصة بـ ($activeDevDisplay) ثم اضغط مطولاً على البصمة (2.4 ثانية) للفتح:"
                    } else {
                        "اضغط مطولاً على بصمة الإسطرلاب بالأسفل (2.4 ثانية) لفتح لوحة المطور:"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp, lineHeight = 18.sp),
                    color = BrassLight.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Current Entered Sequence Pill + Undo/Clear
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (gestureSteps.isEmpty()) "التسلسل: (0 / 6)"
                        else "التسلسل (${gestureSteps.size}/6): " + gestureSteps.joinToString(" ➔ ") { "${it}°" },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        ),
                        color = ObsEmeraldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (gestureSteps.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                onClick = {
                                    gestureSteps = gestureSteps.dropLast(1)
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = ObsEmeraldDark,
                                border = BorderStroke(0.8.dp, BrassGold.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "تراجع",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BrassLight,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                onClick = {
                                    gestureSteps = emptyList()
                                    activeHoverSectorDeg = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorRed.copy(alpha = 0.18f),
                                border = BorderStroke(0.8.dp, ErrorRed.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "مسح",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ErrorRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 12 Astronomical Sector Chips (3 rows x 4 columns)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (rowIdx in 0..2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            for (colIdx in 0..3) {
                                val sec = ASTRO_SECTORS_12[rowIdx * 4 + colIdx]
                                val stepPos = gestureSteps.indexOf(sec.deg)
                                val isPicked = stepPos >= 0
                                Surface(
                                    onClick = { onSectorSelected(sec.deg) },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isPicked) BrassGold.copy(alpha = 0.25f) else ObsEmeraldDark.copy(alpha = 0.58f),
                                    border = BorderStroke(
                                        width = if (isPicked) 1.3.dp else 0.8.dp,
                                        color = if (isPicked) BrassLight else BrassGold.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${sec.deg}°",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.5.sp
                                            ),
                                            color = if (isPicked) BrassLight else Color.White
                                        )
                                        Text(
                                            text = sec.labelAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = if (isPicked) ObsEmeraldAccent else BrassLight.copy(alpha = 0.72f),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // === IN-SCREEN FINGERPRINT SCANNER STYLE 2.4-SECOND LONG-PRESS PAD ===
                // Driven by real wall-clock System.nanoTime() so holding 2.4s ALWAYS works smoothly!
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .pointerInput(selectedSlot, recordGestureOnly, gestureSteps, savedGesture) {
                                coroutineScope {
                                    while (true) {
                                        awaitPointerEventScope {
                                            awaitFirstDown(requireUnconsumed = false)
                                        }
                                        isCalibrating = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val holdDurationNs = 2_400_000_000L // Real 2.4 seconds wall-clock hold
                                        var completed = false
                                        val holdJob = launch {
                                            val startNs = System.nanoTime()
                                            var ticked33 = false
                                            var ticked66 = false
                                            while (true) {
                                                val p = ((System.nanoTime() - startNs).toFloat() / holdDurationNs).coerceIn(0f, 1f)
                                                calibrationProgress = p
                                                if (!ticked33 && p >= 0.33f) {
                                                    ticked33 = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                if (!ticked66 && p >= 0.66f) {
                                                    ticked66 = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                                if (p >= 1f) {
                                                    completed = true
                                                    isCalibrating = false
                                                    evaluateCalibration()
                                                    break
                                                }
                                                delay(16L)
                                            }
                                        }
                                        awaitPointerEventScope {
                                            waitForUpOrCancellation()
                                        }
                                        if (!completed) {
                                            holdJob.cancel()
                                            isCalibrating = false
                                            val startDrain = calibrationProgress
                                            if (startDrain > 0.01f) {
                                                terminalLog = "> HOLD :: استمر بالضغط على البصمة (2.4 ثانية) دون رفع إصبعك"
                                                launch {
                                                    val dStart = System.nanoTime()
                                                    while (true) {
                                                        val u = ((System.nanoTime() - dStart) / 220_000_000f).coerceIn(0f, 1f)
                                                        calibrationProgress = startDrain * (1f - u)
                                                        if (u >= 1f) break
                                                        delay(16L)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val pulse = (sin(pulsePhase) * 0.5f + 0.5f)
                            // Outer ambient scanning glow
                            if (isCalibrating) {
                                val glowR = r * (0.86f + 0.14f * pulse)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(ObsEmeraldAccent.copy(alpha = 0.42f), BrassGold.copy(alpha = 0.16f), Color.Transparent),
                                        center = center,
                                        radius = glowR
                                    ),
                                    radius = glowR,
                                    center = center
                                )
                            }
                            // Dark scanner disc
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(if (isCalibrating) Color(0xFF124D3C) else ObsEmeraldDark, ObsBg),
                                    center = center,
                                    radius = r * 0.80f
                                ),
                                radius = r * 0.80f,
                                center = center
                            )
                            // Track ring
                            drawCircle(
                                color = BrassGold.copy(alpha = 0.30f),
                                radius = r * 0.84f,
                                center = center,
                                style = Stroke(width = 4.dp.toPx())
                            )
                            // Active 0% -> 100% golden-emerald circular fingerprint fill arc
                            if (calibrationProgress > 0.005f) {
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(ObsEmeraldAccent, BrassGold, BrassLight, ObsEmeraldAccent)),
                                    startAngle = -90f,
                                    sweepAngle = 360f * calibrationProgress.coerceIn(0f, 1f),
                                    useCenter = false,
                                    topLeft = Offset(center.x - r * 0.84f, center.y - r * 0.84f),
                                    size = Size(r * 1.68f, r * 1.68f),
                                    style = Stroke(width = 4.8.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Rounded.Fingerprint,
                            contentDescription = "بصمة الإسطرلاب",
                            tint = when {
                                isError -> ErrorRed
                                calibrationProgress > 0.85f -> BrassLight
                                isCalibrating -> ObsEmeraldAccent
                                else -> BrassGold
                            },
                            modifier = Modifier
                                .size(46.dp)
                                .graphicsLayer {
                                    val sc = if (isCalibrating) 1.04f + 0.06f * sin(pulsePhase) else 1f
                                    scaleX = sc
                                    scaleY = sc
                                }
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = when {
                            isCalibrating -> "جاري المسح... ${(calibrationProgress * 100).toInt()}%"
                            recordGestureOnly -> "اضغط مطولاً على البصمة (2.4 ثانية) لحفظ شفرة المطور #$selectedSlot"
                            else -> "اضغط مطولاً على البصمة (2.4 ثانية) لفتح لوحة المطور"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        ),
                        color = if (isCalibrating) ObsEmeraldAccent else BrassLight,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AstrolabeInstrumentCanvas(
    reteAngle: Float,
    alidadeAngle: Float,
    calibrationProgress: Float,
    isError: Boolean,
    isSuccess: Boolean,
    show12Sectors: Boolean,
    selectedSequence: List<Int>,
    highlightedSectorDeg: Int?,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#F5D77A")
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.MONOSPACE
        }
    }
    val sectorNumPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#D4AF37")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f + 6.dp.toPx()
        val outerR = (minOf(w, h) * 0.41f)
        val innerLimbR = outerR * 0.84f

        // 1. KURSI (Suspension Throne & Ring at Top)
        val kursiTop = cy - outerR - 20.dp.toPx()
        drawCircle(
            color = BrassGold,
            radius = 8.dp.toPx(),
            center = Offset(cx, kursiTop),
            style = Stroke(width = 2.6.dp.toPx())
        )
        val kursiPath = Path().apply {
            moveTo(cx - 18.dp.toPx(), cy - outerR + 3.dp.toPx())
            quadraticBezierTo(cx - 10.dp.toPx(), cy - outerR - 14.dp.toPx(), cx, kursiTop + 6.dp.toPx())
            quadraticBezierTo(cx + 10.dp.toPx(), cy - outerR - 14.dp.toPx(), cx + 18.dp.toPx(), cy - outerR + 3.dp.toPx())
            close()
        }
        drawPath(
            path = kursiPath,
            brush = Brush.verticalGradient(listOf(BrassLight, BrassGold, BrassDark))
        )

        // 2. MATER & LIMB (Outer Brass Body & 360° Tick Ring)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF0A2E23), ObsBg),
                center = Offset(cx, cy),
                radius = outerR
            ),
            radius = outerR,
            center = Offset(cx, cy)
        )
        drawCircle(
            brush = Brush.sweepGradient(
                colors = listOf(BrassDark, BrassGold, BrassLight, BrassGold, BrassDark)
            ),
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = 4.dp.toPx())
        )
        drawCircle(
            color = BrassGold.copy(alpha = 0.65f),
            radius = innerLimbR,
            center = Offset(cx, cy),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // 12-Sector Clear Visual Boundaries + Highlighted Wedge + Constellation Path
        if (show12Sectors) {
            if (highlightedSectorDeg != null) {
                drawArc(
                    color = ObsEmeraldAccent.copy(alpha = 0.28f),
                    startAngle = highlightedSectorDeg.toFloat() - 90f - 15f,
                    sweepAngle = 30f,
                    useCenter = true,
                    topLeft = Offset(cx - innerLimbR, cy - innerLimbR),
                    size = Size(innerLimbR * 2f, innerLimbR * 2f)
                )
            }
            for (s in 0 until 12) {
                val boundaryRad = ((s * 30.0 + 15.0) - 90.0) * PI / 180.0
                drawLine(
                    color = BrassGold.copy(alpha = 0.36f),
                    start = Offset(cx + (innerLimbR * 0.26f * cos(boundaryRad)).toFloat(), cy + (innerLimbR * 0.26f * sin(boundaryRad)).toFloat()),
                    end = Offset(cx + (innerLimbR * cos(boundaryRad)).toFloat(), cy + (innerLimbR * sin(boundaryRad)).toFloat()),
                    strokeWidth = 1.2f
                )
                val centerDeg = s * 30
                val centerRad = (centerDeg - 90.0) * PI / 180.0
                val dotR = innerLimbR * 0.74f
                val dx = cx + (dotR * cos(centerRad)).toFloat()
                val dy = cy + (dotR * sin(centerRad)).toFloat()
                val isSelected = selectedSequence.contains(centerDeg)
                drawCircle(
                    color = if (isSelected) BrassLight else BrassGold.copy(alpha = 0.45f),
                    radius = if (isSelected) 5.5.dp.toPx() else 3.dp.toPx(),
                    center = Offset(dx, dy)
                )
                drawContext.canvas.nativeCanvas.drawText(
                    "${s + 1}",
                    cx + (innerLimbR * 0.90f * cos(centerRad)).toFloat(),
                    cy + (innerLimbR * 0.90f * sin(centerRad)).toFloat() + 7f,
                    sectorNumPaint
                )
            }

            if (selectedSequence.size >= 2) {
                val dotR = innerLimbR * 0.74f
                for (i in 0 until selectedSequence.size - 1) {
                    val rad1 = (selectedSequence[i] - 90.0) * PI / 180.0
                    val rad2 = (selectedSequence[i + 1] - 90.0) * PI / 180.0
                    drawLine(
                        color = if (isError) ErrorRed else BrassLight.copy(alpha = 0.9f),
                        start = Offset(cx + (dotR * cos(rad1)).toFloat(), cy + (dotR * sin(rad1)).toFloat()),
                        end = Offset(cx + (dotR * cos(rad2)).toFloat(), cy + (dotR * sin(rad2)).toFloat()),
                        strokeWidth = 2.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Degree Ticks around the Limb
        for (deg in 0 until 360 step 5) {
            val rad = (deg - 90.0) * PI / 180.0
            val isMajor = deg % 30 == 0
            val isMed = deg % 15 == 0
            val tickInner = when {
                isMajor -> innerLimbR + 1.dp.toPx()
                isMed -> innerLimbR + 4.dp.toPx()
                else -> outerR - 6.dp.toPx()
            }
            val tickOuter = outerR - 2.dp.toPx()
            drawLine(
                color = if (isMajor) BrassLight else BrassGold.copy(alpha = 0.55f),
                start = Offset(cx + (tickInner * cos(rad)).toFloat(), cy + (tickInner * sin(rad)).toFloat()),
                end = Offset(cx + (tickOuter * cos(rad)).toFloat(), cy + (tickOuter * sin(rad)).toFloat()),
                strokeWidth = if (isMajor) 2.2f else if (isMed) 1.4f else 0.7f
            )
        }

        // Cardinal Degree Labels
        val labelR = outerR + 13.dp.toPx()
        val cardinals = listOf(90 to "90°", 180 to "180°", 270 to "270°")
        drawContext.canvas.nativeCanvas.apply {
            for ((deg, txt) in cardinals) {
                val rad = (deg - 90.0) * PI / 180.0
                val lx = cx + (labelR * cos(rad)).toFloat()
                val ly = cy + (labelR * sin(rad)).toFloat() + 8f
                drawText(txt, lx, ly, labelPaint)
            }
            if (!show12Sectors) {
                drawText("0°", cx, cy - innerLimbR + 24f, labelPaint)
            }
        }

        // 3. TYMPAN (Altitude Almucantar Circles)
        val tympanColor = ObsEmeraldAccent.copy(alpha = 0.30f)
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
        drawLine(tympanColor, Offset(cx - innerLimbR, cy), Offset(cx + innerLimbR, cy), strokeWidth = 1.1f)
        drawLine(tympanColor, Offset(cx, cy - innerLimbR), Offset(cx, cy + innerLimbR), strokeWidth = 1.1f)

        // 4. RETE (Smooth 60fps Rotating Zodiac Ecliptic Ring + Star Pointers)
        rotate(degrees = reteAngle, pivot = Offset(cx, cy)) {
            val eclipticR = innerLimbR * 0.54f
            val eclipticCenter = Offset(cx, cy - innerLimbR * 0.16f)
            drawCircle(
                color = BrassGold.copy(alpha = 0.78f),
                radius = eclipticR,
                center = eclipticCenter,
                style = Stroke(width = 2.8.dp.toPx())
            )
            val starAngles = listOf(22f, 74f, 138f, 205f, 262f, 318f)
            for (sa in starAngles) {
                val rad = sa * PI / 180.0
                val baseR = innerLimbR * 0.80f
                val tipR = innerLimbR * 0.56f
                drawLine(
                    color = BrassLight.copy(alpha = 0.8f),
                    start = Offset(cx + (baseR * cos(rad)).toFloat(), cy + (baseR * sin(rad)).toFloat()),
                    end = Offset(cx + (tipR * cos(rad)).toFloat(), cy + (tipR * sin(rad)).toFloat()),
                    strokeWidth = 2.2f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 5. ALIDADE (Silky 60fps Rotating Brass Sight-Rule)
        rotate(degrees = alidadeAngle, pivot = Offset(cx, cy)) {
            val ruleLen = innerLimbR * 0.92f
            val alidadePath = Path().apply {
                moveTo(cx, cy - ruleLen)
                lineTo(cx + 5.5.dp.toPx(), cy - 11.dp.toPx())
                lineTo(cx + 5.5.dp.toPx(), cy + 11.dp.toPx())
                lineTo(cx, cy + ruleLen)
                lineTo(cx - 5.5.dp.toPx(), cy + 11.dp.toPx())
                lineTo(cx - 5.5.dp.toPx(), cy - 11.dp.toPx())
                close()
            }
            drawPath(
                path = alidadePath,
                brush = Brush.verticalGradient(listOf(BrassLight, BrassGold, BrassDark))
            )
            drawPath(
                path = alidadePath,
                color = BrassLight,
                style = Stroke(width = 1.1.dp.toPx())
            )
            drawCircle(
                color = if (isError) ErrorRed else if (isSuccess) BrassLight else ObsEmeraldAccent,
                radius = 4.dp.toPx(),
                center = Offset(cx, cy - ruleLen + 9.dp.toPx())
            )
        }

        // 6. OUTER ASTROLABE PROGRESS RING (Synced with 2.4s Fingerprint Hold)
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

        // 7. CENTRAL METALLIC PIN
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BrassLight, BrassGold, BrassDark),
                center = Offset(cx - 2f, cy - 2f),
                radius = 10.dp.toPx()
            ),
            radius = 8.5.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = ObsBg,
            radius = 3.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}
