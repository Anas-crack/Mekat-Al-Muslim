package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class SkyPrayerPhase(val key: String, val nameAr: String, val nameEn: String) {
    FAJR("Fajr", "الفجر", "Fajr"),
    DHUHR("Dhuhr", "الظهر", "Dhuhr"),
    ASR("Asr", "العصر", "Asr"),
    MAGHRIB("Maghrib", "المغرب", "Maghrib"),
    ISHA("Isha", "العشاء", "Isha");

    companion object {
        fun fromKey(k: String): SkyPrayerPhase = values().firstOrNull { it.key.equals(k, ignoreCase = true) } ?: DHUHR
    }
}

private data class SkyPaletteSpec(
    val top: Color,
    val mid: Color,
    val low: Color,
    val horizon: Color,
    val hillColor: Color,
    val mosqueSilhouette: Color,
    val windowGlowAlpha: Float,
    val starsAlpha: Float,
    val birdsAlpha: Float,
    val cloudsAlpha: Float,
    val celestialXFrac: Float, // 0..1 across width
    val celestialYFrac: Float  // 0..1 down height
)

private fun paletteForPhase(phase: SkyPrayerPhase): SkyPaletteSpec = when (phase) {
    SkyPrayerPhase.FAJR -> SkyPaletteSpec(
        top = Color(0xFF0A1329),
        mid = Color(0xFF1A2F5C),
        low = Color(0xFF2B4670),
        horizon = Color(0xFF3E5E88),
        hillColor = Color(0xFF0E1B33),
        mosqueSilhouette = Color(0xFF060D1A),
        windowGlowAlpha = 0.92f,
        starsAlpha = 0.72f,
        birdsAlpha = 0.12f,
        cloudsAlpha = 0.14f,
        celestialXFrac = 0.76f,
        celestialYFrac = 0.25f
    )
    SkyPrayerPhase.DHUHR -> SkyPaletteSpec(
        top = Color(0xFF1D74C8),
        mid = Color(0xFF58A8EB),
        low = Color(0xFF8AC8F5),
        horizon = Color(0xFFA7D8F8),
        hillColor = Color(0xFF144E3E),
        mosqueSilhouette = Color(0xFF083A2E),
        windowGlowAlpha = 0.0f,
        starsAlpha = 0.0f,
        birdsAlpha = 0.85f,
        cloudsAlpha = 0.78f,
        celestialXFrac = 0.50f,
        celestialYFrac = 0.22f
    )
    SkyPrayerPhase.ASR -> SkyPaletteSpec(
        top = Color(0xFF2E6FA8),
        mid = Color(0xFF7AA8C7),
        low = Color(0xFFCBB89D),
        horizon = Color(0xFFE8C99B),
        hillColor = Color(0xFF1F3E35),
        mosqueSilhouette = Color(0xFF132B24),
        windowGlowAlpha = 0.08f,
        starsAlpha = 0.0f,
        birdsAlpha = 0.90f,
        cloudsAlpha = 0.65f,
        celestialXFrac = 0.26f,
        celestialYFrac = 0.30f
    )
    SkyPrayerPhase.MAGHRIB -> SkyPaletteSpec(
        top = Color(0xFF2E1A47),
        mid = Color(0xFFB84233),
        low = Color(0xFFF08A3C),
        horizon = Color(0xFFF7C66E),
        hillColor = Color(0xFF241628),
        mosqueSilhouette = Color(0xFF110C18),
        windowGlowAlpha = 0.85f,
        starsAlpha = 0.24f,
        birdsAlpha = 0.82f,
        cloudsAlpha = 0.42f,
        celestialXFrac = 0.22f,
        celestialYFrac = 0.53f
    )
    SkyPrayerPhase.ISHA -> SkyPaletteSpec(
        top = Color(0xFF060B18),
        mid = Color(0xFF101E38),
        low = Color(0xFF1B2D4F),
        horizon = Color(0xFF22365A),
        hillColor = Color(0xFF0B1426),
        mosqueSilhouette = Color(0xFF060D1A),
        windowGlowAlpha = 1.0f,
        starsAlpha = 0.95f,
        birdsAlpha = 0.0f,
        cloudsAlpha = 0.08f,
        celestialXFrac = 0.74f,
        celestialYFrac = 0.24f
    )
}

/**
 * Dynamic Mosque Sky Header + Zero-Overlap Interactive Prayer Countdown & 5-Prayer Selector.
 * Drawn 100% with Jetpack Compose Canvas, Path, and Brush (Zero external static images).
 */
@Composable
fun PrayerSkyComposeHeaderAndSelector(
    store: PrefsStore,
    modifier: Modifier = Modifier
) {
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val prayerTimesMap = remember(store.latitude, store.longitude, store.timezoneOffset) {
        PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
    }

    val displayTimesMap = remember(store.latitude, store.longitude, store.timezoneOffset) {
        PrayerCalculator.calculateDisplayTimes(store.latitude, store.longitude, store.timezoneOffset)
    }

    val liveActivePhase = remember(prayerTimesMap, displayTimesMap, nowMs / 30_000L) {
        val fajrMs = prayerTimesMap["Fajr"]?.timeInMillis ?: 0L
        val sunriseMs = displayTimesMap["Sunrise"]?.timeInMillis ?: (fajrMs + 85L * 60_000L)
        val asrMs = prayerTimesMap["Asr"]?.timeInMillis ?: 0L
        val maghribMs = prayerTimesMap["Maghrib"]?.timeInMillis ?: 0L
        val ishaMs = prayerTimesMap["Isha"]?.timeInMillis ?: 0L
        val approachMs = 15L * 60_000L
        when {
            nowMs < fajrMs - approachMs -> SkyPrayerPhase.ISHA
            nowMs < sunriseMs -> SkyPrayerPhase.FAJR
            nowMs < asrMs - approachMs -> SkyPrayerPhase.DHUHR
            nowMs < maghribMs - approachMs -> SkyPrayerPhase.ASR
            nowMs < ishaMs - approachMs -> SkyPrayerPhase.MAGHRIB
            else -> SkyPrayerPhase.ISHA
        }
    }
    var manualSelectedPhase by remember { mutableStateOf<SkyPrayerPhase?>(null) }
    val selectedPhase = manualSelectedPhase ?: liveActivePhase

    val selectedPrayerMs = prayerTimesMap[selectedPhase.key]?.timeInMillis
    val diffMs = (selectedPrayerMs ?: nowMs) - nowMs
    val isUpcoming = diffMs >= 0L
    val absSec = abs(diffMs) / 1000L
    val hh = absSec / 3600L
    val mm = (absSec % 3600L) / 60L
    val ss = absSec % 60L
    val hmsText = String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss)

    val timeFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
    val hijriLabel = remember(store.hijriOffsetDays, isAr) {
        PrayerCalculator.formatHijriDate(isAr, store.hijriOffsetDays)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. INDEPENDENT DYNAMIC MOSQUE SKY HEADER (276.dp, ZERO OVERLAP!)
        DynamicMosqueSkyCanvas(
            phase = selectedPhase,
            hijriDate = hijriLabel,
            cityName = store.cityName.ifBlank { if (isAr) "القاهرة" else "Cairo" },
            phaseTitle = if (isAr) "صلاة ${selectedPhase.nameAr}" else "${selectedPhase.nameEn} Prayer",
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
                .clip(RoundedCornerShape(24.dp))
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 2. ZERO-OVERLAP INTERACTIVE COUNTDOWN CARD (22.dp corners)
        MiqatSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = extra.gold.copy(alpha = 0.65f),
            borderWidth = 1.3.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isUpcoming) Icons.Rounded.Schedule else Icons.Rounded.History,
                        contentDescription = null,
                        tint = extra.gold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAr) {
                            if (isUpcoming) "متبقي على صلاة ${selectedPhase.nameAr}"
                            else "مرّ على صلاة ${selectedPhase.nameAr} منذ"
                        } else {
                            if (isUpcoming) "Time until ${selectedPhase.nameEn}"
                            else "Elapsed since ${selectedPhase.nameEn}"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = hmsText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isUpcoming) MaterialTheme.colorScheme.onSurface else extra.gold,
                    letterSpacing = 2.sp
                )

                if (selectedPrayerMs != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val formattedTime = timeFmt.format(Date(selectedPrayerMs))
                    Text(
                        text = if (isAr) "موعد الأذان اليوم: $formattedTime" else "Adhan Today: $formattedTime",
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.subtleText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. INTERACTIVE 5-PRAYER SELECTOR ROW (Golden border #D4AF37 on active prayer)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SkyPrayerPhase.values().forEach { phase ->
                val isSelected = phase == selectedPhase
                val pMs = prayerTimesMap[phase.key]?.timeInMillis
                val pTimeStr = pMs?.let {
                    SimpleDateFormat("h:mm", Locale.US).format(Date(it))
                } ?: "--:--"
                val isPassed = pMs != null && pMs <= nowMs

                Surface(
                    onClick = { manualSelectedPhase = phase },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = if (isSelected) Color(0xFFD4AF37) else extra.cardBorder
                    ),
                    shadowElevation = if (isSelected) 4.dp else 1.dp
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isAr) phase.nameAr else phase.nameEn,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp
                            ),
                            color = if (isSelected) Color(0xFFF3E5AB) else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = pTimeStr,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isSelected -> Color.White
                                isPassed -> extra.subtleText
                                else -> MaterialTheme.colorScheme.primary
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DynamicMosqueSkyCanvas(
    phase: SkyPrayerPhase,
    hijriDate: String,
    cityName: String,
    phaseTitle: String,
    modifier: Modifier = Modifier
) {
    val target = remember(phase) { paletteForPhase(phase) }

    // Wall-clock 60fps smooth interpolation (immune to Android 0x Animator Duration Scale!)
    var topCol by remember { mutableStateOf(target.top) }
    var midCol by remember { mutableStateOf(target.mid) }
    var lowCol by remember { mutableStateOf(target.low) }
    var horCol by remember { mutableStateOf(target.horizon) }
    var hillCol by remember { mutableStateOf(target.hillColor) }
    var mosqueCol by remember { mutableStateOf(target.mosqueSilhouette) }

    var windowGlow by remember { mutableFloatStateOf(target.windowGlowAlpha) }
    var starsAlpha by remember { mutableFloatStateOf(target.starsAlpha) }
    var birdsAlpha by remember { mutableFloatStateOf(target.birdsAlpha) }
    var cloudsAlpha by remember { mutableFloatStateOf(target.cloudsAlpha) }
    var celX by remember { mutableFloatStateOf(target.celestialXFrac) }
    var celY by remember { mutableFloatStateOf(target.celestialYFrac) }

    LaunchedEffect(target) {
        val sTop = topCol; val sMid = midCol; val sLow = lowCol
        val sHor = horCol; val sHill = hillCol; val sMosque = mosqueCol
        val sWin = windowGlow; val sStars = starsAlpha; val sBirds = birdsAlpha
        val sClouds = cloudsAlpha; val sCelX = celX; val sCelY = celY
        val startNs = System.nanoTime()
        val durNs = 680_000_000L
        while (true) {
            val raw = ((System.nanoTime() - startNs).toFloat() / durNs).coerceIn(0f, 1f)
            // Smooth cubic ease-in-out
            val t = if (raw < 0.5f) 4f * raw * raw * raw else 1f - ((-2f * raw + 2f) * (-2f * raw + 2f) * (-2f * raw + 2f)) / 2f
            topCol = lerp(sTop, target.top, t)
            midCol = lerp(sMid, target.mid, t)
            lowCol = lerp(sLow, target.low, t)
            horCol = lerp(sHor, target.horizon, t)
            hillCol = lerp(sHill, target.hillColor, t)
            mosqueCol = lerp(sMosque, target.mosqueSilhouette, t)
            windowGlow = sWin + (target.windowGlowAlpha - sWin) * t
            starsAlpha = sStars + (target.starsAlpha - sStars) * t
            birdsAlpha = sBirds + (target.birdsAlpha - sBirds) * t
            cloudsAlpha = sClouds + (target.cloudsAlpha - sClouds) * t
            celX = sCelX + (target.celestialXFrac - sCelX) * t
            celY = sCelY + (target.celestialYFrac - sCelY) * t
            if (raw >= 1f) break
            delay(16L)
        }
    }

    val infinite = rememberInfiniteTransition(label = "skyAnim")
    val birdFlight by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(15000, easing = LinearEasing), RepeatMode.Restart),
        label = "birdFlight"
    )
    val wingFlap by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(720, easing = LinearEasing), RepeatMode.Restart),
        label = "wingFlap"
    )
    val cloudDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(34000, easing = LinearEasing), RepeatMode.Restart),
        label = "cloudDrift"
    )
    val starTwinkle by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "starTwinkle"
    )

    val starCoords = remember {
        listOf(
            Triple(0.10f, 0.14f, 2.2f), Triple(0.19f, 0.28f, 1.8f), Triple(0.27f, 0.11f, 2.6f),
            Triple(0.36f, 0.22f, 1.7f), Triple(0.45f, 0.14f, 2.1f), Triple(0.55f, 0.25f, 1.9f),
            Triple(0.63f, 0.12f, 2.5f), Triple(0.84f, 0.16f, 2.0f), Triple(0.91f, 0.29f, 1.8f),
            Triple(0.14f, 0.39f, 1.6f), Triple(0.41f, 0.35f, 2.0f), Triple(0.68f, 0.37f, 1.7f),
            Triple(0.87f, 0.41f, 2.2f), Triple(0.31f, 0.42f, 1.5f)
        )
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Multi-stop Sky Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(topCol, midCol, lowCol, horCol)
                )
            )

            // 2. Twinkling Stars (Fajr, Maghrib, Isha)
            if (starsAlpha > 0.02f) {
                starCoords.forEachIndexed { idx, (fx, fy, r) ->
                    val tw = if (idx % 2 == 0) starTwinkle else (1.55f - starTwinkle)
                    drawCircle(
                        color = Color(0xFFFFF8DC).copy(alpha = (starsAlpha * tw).coerceIn(0f, 1f)),
                        radius = r * density * 0.65f,
                        center = Offset(w * fx, h * fy)
                    )
                }
            }

            // 3. Celestial Body (Full Moon in Fajr, Sun in Dhuhr/Asr/Maghrib, Golden Crescent in Isha)
            val cx = w * celX
            val cy = h * celY
            when (phase) {
                SkyPrayerPhase.FAJR -> {
                    // Luminous Full Moon (بدر مضيء) with soft halo
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x99FFF7D6), Color(0x33D6E6FF), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = 52.dp.toPx()
                        ),
                        radius = 52.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(color = Color(0xFFFFFBE8), radius = 18.dp.toPx(), center = Offset(cx, cy))
                }
                SkyPrayerPhase.ISHA -> {
                    // Gleaming Golden Crescent Moon (هلال ذهبي لامع)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x66F5D77A), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = 44.dp.toPx()
                        ),
                        radius = 44.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    val moonR = 17.dp.toPx()
                    drawCircle(color = Color(0xFFF5D77A), radius = moonR, center = Offset(cx, cy))
                    drawCircle(color = topCol, radius = moonR * 0.86f, center = Offset(cx - moonR * 0.42f, cy - moonR * 0.14f))
                }
                else -> {
                    // Bright / Warm / Setting Sun with soft halo
                    val sunCore = if (phase == SkyPrayerPhase.MAGHRIB) Color(0xFFFFB74D) else Color(0xFFFFF5CC)
                    val sunHalo = if (phase == SkyPrayerPhase.MAGHRIB) Color(0x88FF7043) else Color(0x88FFE082)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(sunHalo, sunHalo.copy(alpha = 0.22f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = 64.dp.toPx()
                        ),
                        radius = 64.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(color = sunCore, radius = 21.dp.toPx(), center = Offset(cx, cy))
                }
            }

            // 4. Drifting Translucent Clouds
            if (cloudsAlpha > 0.03f) {
                val cloudColor = if (phase == SkyPrayerPhase.MAGHRIB) {
                    Color(0xFFFFD6A5).copy(alpha = cloudsAlpha * 0.45f)
                } else {
                    Color.White.copy(alpha = cloudsAlpha * 0.42f)
                }
                fun drawSoftCloud(baseX: Float, yFrac: Float, scale: Float) {
                    val xPos = ((baseX + cloudDrift * (w + 220f)) % (w + 220f)) - 110f
                    val yPos = h * yFrac
                    val r = 18.dp.toPx() * scale
                    drawCircle(cloudColor, radius = r, center = Offset(xPos, yPos))
                    drawCircle(cloudColor, radius = r * 1.25f, center = Offset(xPos + r * 0.9f, yPos - r * 0.25f))
                    drawCircle(cloudColor, radius = r * 0.95f, center = Offset(xPos + r * 1.9f, yPos))
                }
                drawSoftCloud(w * 0.12f, 0.24f, 1.05f)
                drawSoftCloud(w * 0.58f, 0.34f, 0.85f)
                drawSoftCloud(w * 0.85f, 0.19f, 0.72f)
            }

            // 5. Animated Curved V-Shaped Flying Birds (Right -> Left)
            if (birdsAlpha > 0.05f) {
                val birdColor = if (phase == SkyPrayerPhase.MAGHRIB) {
                    Color(0xFF23132B).copy(alpha = birdsAlpha)
                } else {
                    Color(0xFF0E2A36).copy(alpha = birdsAlpha * 0.82f)
                }
                val flock = listOf(
                    Triple(0.00f, 0.30f, 1.0f),
                    Triple(0.07f, 0.26f, 0.82f),
                    Triple(0.13f, 0.34f, 0.90f),
                    Triple(0.20f, 0.29f, 0.72f)
                )
                flock.forEachIndexed { idx, (lag, yFrac, sc) ->
                    val progress = (birdFlight + lag) % 1f
                    val bx = w * (1.12f - progress * 1.24f)
                    val by = h * yFrac + sin(wingFlap + idx) * 3.dp.toPx()
                    val wingSpan = 9.dp.toPx() * sc
                    val flapY = sin(wingFlap + idx * 1.1f).toFloat() * 4.2.dp.toPx() * sc
                    val birdPath = Path().apply {
                        moveTo(bx - wingSpan, by - flapY)
                        quadraticBezierTo(bx - wingSpan * 0.45f, by - 4.dp.toPx() * sc, bx, by)
                        quadraticBezierTo(bx + wingSpan * 0.45f, by - 4.dp.toPx() * sc, bx + wingSpan, by - flapY)
                    }
                    drawPath(birdPath, color = birdColor, style = Stroke(width = 1.8.dp.toPx() * sc, cap = StrokeCap.Round))
                }
            }

            // 6. Soft Background Rolling Hills (Depth Layer behind Mosque)
            val hillPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.76f)
                quadraticBezierTo(w * 0.25f, h * 0.67f, w * 0.52f, h * 0.74f)
                quadraticBezierTo(w * 0.78f, h * 0.80f, w, h * 0.71f)
                lineTo(w, h)
                close()
            }
            drawPath(hillPath, color = hillCol)

            // 7. SOLID SILHOUETTE MOSQUE (Central Dome + 2 Side Domes + 2 Tall Minarets + Arched Glowing Windows)
            val baseTop = h * 0.77f
            val mosqueBodyPath = Path().apply {
                // Base foundation
                moveTo(0f, h)
                lineTo(0f, baseTop + 14.dp.toPx())
                lineTo(w * 0.14f, baseTop + 14.dp.toPx())
                lineTo(w * 0.14f, baseTop)
                lineTo(w * 0.86f, baseTop)
                lineTo(w * 0.86f, baseTop + 14.dp.toPx())
                lineTo(w, baseTop + 14.dp.toPx())
                lineTo(w, h)
                close()
            }
            drawPath(mosqueBodyPath, color = mosqueCol)

            // Central Bulbous Dome
            val domeCenterX = w * 0.50f
            val domeHalfW = w * 0.145f
            val domeTopY = baseTop - 52.dp.toPx()
            val centralDome = Path().apply {
                moveTo(domeCenterX - domeHalfW, baseTop + 2f)
                cubicTo(
                    domeCenterX - domeHalfW * 1.18f, baseTop - 28.dp.toPx(),
                    domeCenterX - domeHalfW * 0.35f, domeTopY + 6.dp.toPx(),
                    domeCenterX, domeTopY
                )
                cubicTo(
                    domeCenterX + domeHalfW * 0.35f, domeTopY + 6.dp.toPx(),
                    domeCenterX + domeHalfW * 1.18f, baseTop - 28.dp.toPx(),
                    domeCenterX + domeHalfW, baseTop + 2f
                )
                close()
            }
            drawPath(centralDome, color = mosqueCol)
            // Central Dome Spire & Crescent
            drawLine(mosqueCol, Offset(domeCenterX, domeTopY), Offset(domeCenterX, domeTopY - 12.dp.toPx()), strokeWidth = 2.dp.toPx())
            drawCircle(color = Color(0xFFD4AF37), radius = 3.5.dp.toPx(), center = Offset(domeCenterX, domeTopY - 14.dp.toPx()))
            drawCircle(color = lowCol, radius = 2.7.dp.toPx(), center = Offset(domeCenterX - 1.5.dp.toPx(), domeTopY - 15.dp.toPx()))

            // Two Side Domes
            fun drawSideDome(cxSide: Float) {
                val sw = w * 0.075f
                val st = baseTop - 27.dp.toPx()
                val sd = Path().apply {
                    moveTo(cxSide - sw, baseTop + 2f)
                    cubicTo(cxSide - sw * 1.1f, baseTop - 15.dp.toPx(), cxSide - sw * 0.3f, st + 3.dp.toPx(), cxSide, st)
                    cubicTo(cxSide + sw * 0.3f, st + 3.dp.toPx(), cxSide + sw * 1.1f, baseTop - 15.dp.toPx(), cxSide + sw, baseTop + 2f)
                    close()
                }
                drawPath(sd, color = mosqueCol)
                drawLine(mosqueCol, Offset(cxSide, st), Offset(cxSide, st - 6.dp.toPx()), strokeWidth = 1.6.dp.toPx())
            }
            drawSideDome(w * 0.31f)
            drawSideDome(w * 0.69f)

            // Two Tall Flanking Minarets with Balconies & Conical Spires
            fun drawMinaret(mx: Float) {
                val mw = 9.dp.toPx()
                val mTop = baseTop - 86.dp.toPx()
                val spireTop = mTop - 18.dp.toPx()
                // Shaft
                drawRect(
                    color = mosqueCol,
                    topLeft = Offset(mx - mw, mTop),
                    size = Size(mw * 2f, h - mTop)
                )
                // Upper Balcony
                drawRect(
                    color = mosqueCol,
                    topLeft = Offset(mx - mw * 1.45f, mTop + 14.dp.toPx()),
                    size = Size(mw * 2.9f, 5.dp.toPx())
                )
                // Lower Balcony
                drawRect(
                    color = mosqueCol,
                    topLeft = Offset(mx - mw * 1.35f, mTop + 44.dp.toPx()),
                    size = Size(mw * 2.7f, 4.5.dp.toPx())
                )
                // Conical Spire
                val spire = Path().apply {
                    moveTo(mx - mw * 1.05f, mTop)
                    lineTo(mx, spireTop)
                    lineTo(mx + mw * 1.05f, mTop)
                    close()
                }
                drawPath(spire, color = mosqueCol)
                drawLine(mosqueCol, Offset(mx, spireTop), Offset(mx, spireTop - 7.dp.toPx()), strokeWidth = 1.6.dp.toPx())
                drawCircle(color = Color(0xFFD4AF37), radius = 2.4.dp.toPx(), center = Offset(mx, spireTop - 8.dp.toPx()))
            }
            drawMinaret(w * 0.16f)
            drawMinaret(w * 0.84f)

            // 8. ISLAMIC ARCH WINDOWS & DOORWAY (Lit in Warm Gold #F7D560 at Fajr/Maghrib/Isha)
            val darkWindowCol = Color(0xFF030811)
            val litWindowCol = Color(0xFFF7D560)
            val winFill = Color(
                red = darkWindowCol.red + (litWindowCol.red - darkWindowCol.red) * windowGlow,
                green = darkWindowCol.green + (litWindowCol.green - darkWindowCol.green) * windowGlow,
                blue = darkWindowCol.blue + (litWindowCol.blue - darkWindowCol.blue) * windowGlow,
                alpha = 1f
            )

            fun drawArchWindow(wx: Float, wyBottom: Float, halfW: Float, archH: Float) {
                if (windowGlow > 0.15f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFF7D560).copy(alpha = 0.34f * windowGlow), Color.Transparent),
                            center = Offset(wx, wyBottom - archH * 0.5f),
                            radius = archH * 0.95f
                        ),
                        radius = archH * 0.95f,
                        center = Offset(wx, wyBottom - archH * 0.5f)
                    )
                }
                val wp = Path().apply {
                    moveTo(wx - halfW, wyBottom)
                    lineTo(wx - halfW, wyBottom - archH * 0.55f)
                    quadraticBezierTo(wx - halfW, wyBottom - archH, wx, wyBottom - archH * 1.08f)
                    quadraticBezierTo(wx + halfW, wyBottom - archH, wx + halfW, wyBottom - archH * 0.55f)
                    lineTo(wx + halfW, wyBottom)
                    close()
                }
                drawPath(wp, color = winFill)
            }

            val winBottom = h - 10.dp.toPx()
            // Central Grand Arch Doorway
            drawArchWindow(w * 0.50f, winBottom, 11.dp.toPx(), 28.dp.toPx())
            // Side Arched Windows
            for (fx in listOf(0.25f, 0.33f, 0.41f, 0.59f, 0.67f, 0.75f)) {
                drawArchWindow(w * fx, winBottom - 2.dp.toPx(), 5.5.dp.toPx(), 17.dp.toPx())
            }
        }

        // Top Subtle Info Badges (Placed cleanly at top of sky, ZERO overlap with Mosque!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x6604140F),
                border = BorderStroke(1.dp, Color(0x66D4AF37))
            ) {
                Text(
                    text = "🕌 $phaseTitle",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x6604140F),
                border = BorderStroke(1.dp, Color(0x55F3E5AB))
            ) {
                Text(
                    text = "📍 $cityName",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF3E5AB),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
