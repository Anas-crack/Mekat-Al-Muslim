package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.components.EidMosqueDynamicHeader
import com.muslimtimekeeper.app.ui.compose.components.RamadanCornerOrnamentsOverlay
import com.muslimtimekeeper.app.ui.compose.components.drawEidKahkPlate
import com.muslimtimekeeper.app.ui.compose.components.RamadanMosqueNightHeader
import com.muslimtimekeeper.app.ui.compose.components.RamadanNightBackgroundBrush
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
import com.muslimtimekeeper.app.ui.compose.theme.LocalSeasonalTheme
import com.muslimtimekeeper.app.ui.compose.theme.RamadanBgTop
import com.muslimtimekeeper.app.ui.compose.theme.RamadanCardDark
import com.muslimtimekeeper.app.ui.compose.theme.RamadanCardElevated
import com.muslimtimekeeper.app.ui.compose.theme.RamadanGold
import com.muslimtimekeeper.app.ui.compose.theme.RamadanGoldLight
import com.muslimtimekeeper.app.ui.compose.theme.RamadanTextSecondary
import com.muslimtimekeeper.app.ui.compose.theme.EidBorderSoft
import com.muslimtimekeeper.app.ui.compose.theme.EidCardWhite
import com.muslimtimekeeper.app.ui.compose.theme.EidCoralLight
import com.muslimtimekeeper.app.ui.compose.theme.EidCoralPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidCreamBg
import com.muslimtimekeeper.app.ui.compose.theme.EidMintLight
import com.muslimtimekeeper.app.ui.compose.theme.EidMintPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidTextPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidTextSecondary
import com.muslimtimekeeper.app.ui.compose.theme.SeasonalTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.PI
import kotlin.math.abs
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
    val hillBack: Color,
    val hillFront: Color,
    val mosqueSilhouette: Color,
    val windowGlowAlpha: Float,
    val windowBaseColor: Color,
    val starsAlpha: Float,
    val birdsAlpha: Float,
    val birdsColor: Color,
    val cloudsAlpha: Float,
    val cloudColor: Color,
    val celestialXFrac: Float,
    val celestialYFrac: Float,
    val celestialRadiusDp: Float
)

/**
 * Exact visual palettes matching the 5 reference prayer scenes:
 * Fajr (indigo-purple night + full silver moon), Dhuhr (azure + centered 3D golden sun + doves),
 * Asr (teal-to-amber + left 3D sun behind cloud), Maghrib (plum-to-fiery-orange + low left sun),
 * Isha (deep emerald-navy night + left golden crescent moon).
 */
private fun paletteForPhase(phase: SkyPrayerPhase): SkyPaletteSpec = when (phase) {
    SkyPrayerPhase.FAJR -> SkyPaletteSpec(
        top = Color(0xFF091426),
        mid = Color(0xFF152042),
        low = Color(0xFF2D2756),
        horizon = Color(0xFF4D4279),
        hillBack = Color(0xFF2A264E),
        hillFront = Color(0xFF1C1C3D),
        mosqueSilhouette = Color(0xFF070E1A),
        windowGlowAlpha = 0.96f,
        windowBaseColor = Color(0xFFF6D25B),
        starsAlpha = 0.85f,
        birdsAlpha = 0.16f,
        birdsColor = Color(0xFF202A44),
        cloudsAlpha = 0.06f,
        cloudColor = Color(0xFFB7C4E0),
        celestialXFrac = 0.68f,
        celestialYFrac = 0.28f,
        celestialRadiusDp = 24f
    )
    SkyPrayerPhase.DHUHR -> SkyPaletteSpec(
        top = Color(0xFF196DB3),
        mid = Color(0xFF3E95D6),
        low = Color(0xFF79BFEA),
        horizon = Color(0xFFAADAF2),
        hillBack = Color(0xFF7EBBD9),
        hillFront = Color(0xFF4E8C7D),
        mosqueSilhouette = Color(0xFF0E3D31),
        windowGlowAlpha = 0.0f,
        windowBaseColor = Color(0xFF3E5F47),
        starsAlpha = 0.0f,
        birdsAlpha = 0.88f,
        birdsColor = Color(0xFF1B3A42),
        cloudsAlpha = 0.90f,
        cloudColor = Color(0xFFECF7FC),
        celestialXFrac = 0.50f,
        celestialYFrac = 0.27f,
        celestialRadiusDp = 29f
    )
    SkyPrayerPhase.ASR -> SkyPaletteSpec(
        top = Color(0xFF2A6A85),
        mid = Color(0xFF60969F),
        low = Color(0xFFAEAD8E),
        horizon = Color(0xFFE4B56C),
        hillBack = Color(0xFF9F997A),
        hillFront = Color(0xFF5D5F4E),
        mosqueSilhouette = Color(0xFF172C26),
        windowGlowAlpha = 0.12f,
        windowBaseColor = Color(0xFF5D6A44),
        starsAlpha = 0.0f,
        birdsAlpha = 0.86f,
        birdsColor = Color(0xFF1C2D32),
        cloudsAlpha = 0.82f,
        cloudColor = Color(0xFFDDD8BE),
        celestialXFrac = 0.21f,
        celestialYFrac = 0.36f,
        celestialRadiusDp = 28f
    )
    SkyPrayerPhase.MAGHRIB -> SkyPaletteSpec(
        top = Color(0xFF2A1442),
        mid = Color(0xFF6B2852),
        low = Color(0xFFC24C44),
        horizon = Color(0xFFED9640),
        hillBack = Color(0xFF91524B),
        hillFront = Color(0xFF4F2B38),
        mosqueSilhouette = Color(0xFF130D1E),
        windowGlowAlpha = 0.98f,
        windowBaseColor = Color(0xFFF6C652),
        starsAlpha = 0.22f,
        birdsAlpha = 0.72f,
        birdsColor = Color(0xFF23132B),
        cloudsAlpha = 0.62f,
        cloudColor = Color(0xFFBC7B78),
        celestialXFrac = 0.27f,
        celestialYFrac = 0.56f,
        celestialRadiusDp = 30f
    )
    SkyPrayerPhase.ISHA -> SkyPaletteSpec(
        top = Color(0xFF06151E),
        mid = Color(0xFF0C222B),
        low = Color(0xFF112C35),
        horizon = Color(0xFF19353B),
        hillBack = Color(0xFF142D32),
        hillFront = Color(0xFF0D2024),
        mosqueSilhouette = Color(0xFF050B0F),
        windowGlowAlpha = 1.0f,
        windowBaseColor = Color(0xFFF8D65E),
        starsAlpha = 0.95f,
        birdsAlpha = 0.0f,
        birdsColor = Color(0xFF050B0F),
        cloudsAlpha = 0.05f,
        cloudColor = Color(0xFF284852),
        celestialXFrac = 0.30f,
        celestialYFrac = 0.23f,
        celestialRadiusDp = 21f
    )
}

/**
 * Dynamic Mosque Sky Header + Zero-Overlap Interactive Prayer Countdown & 5-Prayer Selector.
 * Uses wall-clock 60fps animation loops so sky transitions, 3D sun/moon glow, drifting clouds,
 * and flying doves always animate smoothly regardless of system Animator Duration Scale.
 */
@Composable
fun PrayerSkyComposeHeaderAndSelector(
    store: PrefsStore,
    modifier: Modifier = Modifier
) {
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current

    // Gentle staggered entrance animation when opening Prayer tab
    var enter0 by remember { mutableFloatStateOf(0f) }
    var enter1 by remember { mutableFloatStateOf(0f) }
    var enter2 by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val t0 = System.nanoTime()
        while (true) {
            val ms = (System.nanoTime() - t0) / 1_000_000f
            fun prog(delayMs: Float, durMs: Float): Float {
                val u = ((ms - delayMs) / durMs).coerceIn(0f, 1f)
                val inv = 1f - u
                return 1f - inv * inv * inv
            }
            enter0 = prog(0f, 320f)
            enter1 = prog(75f, 320f)
            enter2 = prog(145f, 320f)
            if (enter2 >= 1f) break
            delay(16L)
        }
    }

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
        val dhuhrMs = prayerTimesMap["Dhuhr"]?.timeInMillis ?: 0L
        val asrMs = prayerTimesMap["Asr"]?.timeInMillis ?: 0L
        val maghribMs = prayerTimesMap["Maghrib"]?.timeInMillis ?: 0L
        val ishaMs = prayerTimesMap["Isha"]?.timeInMillis ?: 0L
        val twoHoursMs = 2L * 60L * 60L * 1000L
        val approachMs = 15L * 60_000L

        // v5.5.0 Smart 2-Hour Window:
        // After a prayer starts, keep it active for up to 2 hours (or until approaching the next prayer).
        // Once 2 hours have elapsed (e.g. Dhuhr + 2h -> Asr, Isha + 2h -> tomorrow's Fajr), advance automatically!
        val fajrEnd = minOf(sunriseMs, fajrMs + twoHoursMs)
        val dhuhrEnd = minOf(asrMs - approachMs, dhuhrMs + twoHoursMs)
        val asrEnd = minOf(maghribMs - approachMs, asrMs + twoHoursMs)
        val maghribEnd = minOf(ishaMs - approachMs, maghribMs + twoHoursMs)
        val ishaEnd = ishaMs + twoHoursMs

        when {
            nowMs < fajrEnd -> SkyPrayerPhase.FAJR
            nowMs < dhuhrEnd -> SkyPrayerPhase.DHUHR
            nowMs < asrEnd -> SkyPrayerPhase.ASR
            nowMs < maghribEnd -> SkyPrayerPhase.MAGHRIB
            nowMs < ishaEnd -> SkyPrayerPhase.ISHA
            else -> SkyPrayerPhase.FAJR // 2 hours after Isha -> upcoming Fajr of the new day
        }
    }
    var manualSelectedPhase by remember { mutableStateOf<SkyPrayerPhase?>(null) }
    val selectedPhase = manualSelectedPhase ?: liveActivePhase

    val ishaMsToday = prayerTimesMap["Isha"]?.timeInMillis ?: Long.MAX_VALUE
    val rawSelectedMs = prayerTimesMap[selectedPhase.key]?.timeInMillis
    // v5.5.0 Fix: After Isha has passed, selecting/viewing Fajr targets TOMORROW's Fajr (+24h), never today's passed Fajr!
    val selectedPrayerMs = if (selectedPhase == SkyPrayerPhase.FAJR && rawSelectedMs != null && nowMs > ishaMsToday) {
        rawSelectedMs + 86_400_000L
    } else {
        rawSelectedMs
    }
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

    val isRamadanTheme = LocalSeasonalTheme.current == SeasonalTheme.RAMADAN
    val isEidTheme = LocalSeasonalTheme.current == SeasonalTheme.EID
    val nextUpcomingPhase = remember(prayerTimesMap, nowMs / 30_000L) {
        SkyPrayerPhase.values().firstOrNull { phase ->
            val ms = prayerTimesMap[phase.key]?.timeInMillis
            ms != null && ms > nowMs
        } ?: SkyPrayerPhase.FAJR
    }

    fun formatArTime(ms: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = ms }
        val hr24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        val isPm = hr24 >= 12
        val hr12 = when {
            hr24 == 0 -> 12
            hr24 > 12 -> hr24 - 12
            else -> hr24
        }
        val suffix = if (isAr) (if (isPm) "م" else "ص") else (if (isPm) "PM" else "AM")
        return String.format(Locale.US, "%02d:%02d %s", hr12, min, suffix)
    }

    if (isRamadanTheme) {
        val fajrMs = prayerTimesMap["Fajr"]?.timeInMillis
        val imsakStr = fajrMs?.let { formatArTime(it) } ?: "--:--"
        val suhoorStr = fajrMs?.let { formatArTime(it - 30L * 60_000L) } ?: "--:--"

        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(RamadanNightBackgroundBrush)
        ) {
            // 1. Dynamic Royal Ramadan Mosque Header (changes sky & sun/moon smoothly by selected prayer!)
            RamadanMosqueNightHeader(
                isAr = isAr,
                hijriDate = hijriLabel,
                cityName = store.cityName.ifBlank { if (isAr) "القاهرة" else "Cairo" },
                phaseKey = selectedPhase.key,
                modifier = Modifier.graphicsLayer {
                    alpha = enter0
                    translationY = (1f - enter0) * 16.dp.toPx()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Main Ramadan Prayer Times Card with Golden Corners, Glowing Countdown Capsule & 5 Rows
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = enter1
                        translationY = (1f - enter1) * 18.dp.toPx()
                    },
                shape = RoundedCornerShape(24.dp),
                color = RamadanCardDark,
                border = BorderStroke(1.4.dp, RamadanGold.copy(alpha = 0.72f))
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    RamadanCornerOrnamentsOverlay(modifier = Modifier.matchParentSize(), accentAlpha = 0.65f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isAr) "مواقيت الصلاة في رمضان" else "Ramadan Prayer Times",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            ),
                            color = RamadanGoldLight
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        // Glowing Golden Countdown Capsule
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            border = BorderStroke(1.3.dp, RamadanGoldLight)
                        ) {
                            Box(
                                modifier = Modifier
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color(0xFFB58824), RamadanGoldLight, Color(0xFFC99B2E))
                                        )
                                    )
                                    .padding(horizontal = 20.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val capLabel = if (isAr) {
                                    if (isUpcoming) "🌙 ${selectedPhase.nameAr} بعد $hmsText"
                                    else "🌙 مرّ على ${selectedPhase.nameAr} $hmsText"
                                } else {
                                    if (isUpcoming) "🌙 ${selectedPhase.nameEn} in $hmsText"
                                    else "🌙 ${selectedPhase.nameEn} +$hmsText"
                                }
                                Text(
                                    text = capLabel,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RamadanBgTop
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 5 Separate Rounded Prayer Rows (Selected/Upcoming highlighted in warm gold!)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SkyPrayerPhase.values().forEach { phase ->
                                val isSelected = (phase == selectedPhase)
                                val isNextUpcoming = (phase == nextUpcomingPhase)
                                val pMs = prayerTimesMap[phase.key]?.timeInMillis
                                val pTimeStr = pMs?.let { formatArTime(it) } ?: "--:--"
                                val iconEmoji = when (phase) {
                                    SkyPrayerPhase.FAJR -> "🌅"
                                    SkyPrayerPhase.DHUHR -> "☀️"
                                    SkyPrayerPhase.ASR -> "🌤️"
                                    SkyPrayerPhase.MAGHRIB -> "🏮"
                                    SkyPrayerPhase.ISHA -> "🌙"
                                }

                                Surface(
                                    onClick = { manualSelectedPhase = phase },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) Color.Transparent else RamadanCardElevated,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.6.dp else 1.dp,
                                        color = if (isSelected) RamadanGoldLight else RamadanGold.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isSelected) {
                                                    Modifier.background(
                                                        Brush.horizontalGradient(
                                                            colors = listOf(Color(0xFF8C6B20), Color(0xFFB58C2E), Color(0xFF7D5D19))
                                                        )
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(text = iconEmoji, fontSize = 19.sp)
                                            Text(
                                                text = if (isAr) phase.nameAr else phase.nameEn,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                ),
                                                color = if (isSelected) RamadanGoldLight else Color.White
                                            )
                                            if (isNextUpcoming) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = RamadanGold.copy(alpha = 0.25f),
                                                    border = BorderStroke(0.8.dp, RamadanGoldLight)
                                                ) {
                                                    Text(
                                                        text = if (isAr) "القادمة" else "Next",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 10.sp
                                                        ),
                                                        color = RamadanGoldLight,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = pTimeStr,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) RamadanGoldLight else Color.White.copy(alpha = 0.92f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Compact Bottom Strip: Suhoor & Imsak
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = RamadanCardDark,
                border = BorderStroke(1.1.dp, RamadanGold.copy(alpha = 0.60f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAr) "سحور اليوم: $suhoorStr" else "Suhoor: $suhoorStr",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = RamadanGoldLight
                    )
                    Text(text = "•", color = RamadanGold, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isAr) "الإمساك: $imsakStr" else "Imsak: $imsakStr",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = RamadanGoldLight
                    )
                }
            }
        }
    } else if (isEidTheme) {
        val sunriseMs = prayerTimesMap["Sunrise"]?.timeInMillis ?: prayerTimesMap["Fajr"]?.timeInMillis?.plus(95L * 60_000L)
        val eidPrayerStr = sunriseMs?.let { formatArTime(it + 15L * 60_000L) } ?: "06:15 ص"

        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(EidCreamBg)
        ) {
            // 1. Dynamic Eid Mosque Header (sky changes by prayer time + white sunlit mosque + palms + bunting + balloons)
            EidMosqueDynamicHeader(
                phaseKey = selectedPhase.key,
                isAr = isAr,
                hijriDate = hijriLabel,
                cityName = store.cityName.ifBlank { if (isAr) "القاهرة" else "Cairo" },
                modifier = Modifier.graphicsLayer {
                    alpha = enter0
                    translationY = (1f - enter0) * 16.dp.toPx()
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. White Rounded Prayer Card titled "مواقيت الصلاة في العيد"
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = enter1
                        translationY = (1f - enter1) * 18.dp.toPx()
                    },
                shape = RoundedCornerShape(24.dp),
                color = EidCardWhite,
                border = BorderStroke(1.dp, EidBorderSoft),
                shadowElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isAr) "مواقيت الصلاة في العيد" else "Eid Prayer Times",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp
                        ),
                        color = EidTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    // Light Mint geometric divider ornament
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.width(36.dp).height(1.2.dp).background(EidMintPrimary.copy(alpha = 0.35f)))
                        Text(text = "❖", color = EidMintPrimary, fontSize = 13.sp)
                        Box(modifier = Modifier.width(36.dp).height(1.2.dp).background(EidMintPrimary.copy(alpha = 0.35f)))
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Soft Peach Countdown Capsule with Sun Icon
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EidCoralLight,
                        border = BorderStroke(1.dp, EidCoralPrimary.copy(alpha = 0.35f))
                    ) {
                        val capLabel = if (isAr) {
                            if (isUpcoming) "☀️ ${selectedPhase.nameAr} بعد $hmsText"
                            else "☀️ مرّ على ${selectedPhase.nameAr} $hmsText"
                        } else {
                            if (isUpcoming) "☀️ ${selectedPhase.nameEn} in $hmsText"
                            else "☀️ ${selectedPhase.nameEn} +$hmsText"
                        }
                        Text(
                            text = capLabel,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EidTextPrimary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 5 Separate White Rounded Prayer Rows (Selected/Upcoming highlighted in Mint Light + Mint Border)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SkyPrayerPhase.values().forEach { phase ->
                            val isSelected = (phase == selectedPhase)
                            val isNextUpcoming = (phase == nextUpcomingPhase)
                            val pMs = prayerTimesMap[phase.key]?.timeInMillis
                            val pTimeStr = pMs?.let { formatArTime(it) } ?: "--:--"
                            val iconEmoji = when (phase) {
                                SkyPrayerPhase.FAJR -> "🌅"
                                SkyPrayerPhase.DHUHR -> "☀️"
                                SkyPrayerPhase.ASR -> "🌤️"
                                SkyPrayerPhase.MAGHRIB -> "🌇"
                                SkyPrayerPhase.ISHA -> "🌙"
                            }

                            Surface(
                                onClick = { manualSelectedPhase = phase },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) EidMintLight else EidCardWhite,
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) EidMintPrimary else EidBorderSoft
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(text = iconEmoji, fontSize = 19.sp)
                                        Text(
                                            text = if (isAr) phase.nameAr else phase.nameEn,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            ),
                                            color = EidTextPrimary
                                        )
                                        if (isSelected || isNextUpcoming) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(EidMintPrimary)
                                            )
                                        }
                                    }
                                    Text(
                                        text = pTimeStr,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) EidMintPrimary else EidTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Cute Bottom Pill Card: Eid Prayer Time with Kahk & Tea Icon
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = EidCardWhite,
                border = BorderStroke(1.dp, EidBorderSoft),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "🍪☕", fontSize = 18.sp)
                        Text(
                            text = if (isAr) "صلاة العيد: $eidPrayerStr" else "Eid Prayer: $eidPrayerStr",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            ),
                            color = EidTextPrimary
                        )
                    }
                    Text(
                        text = if (isAr) "عيد مبارك ✨" else "Eid Mubarak ✨",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = EidMintPrimary
                    )
                }
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. INDEPENDENT DYNAMIC MOSQUE SKY HEADER (282.dp, 3D-shaded sun/moon, clouds & doves)
            DynamicMosqueSkyCanvas(
                phase = selectedPhase,
                hijriDate = hijriLabel,
                cityName = store.cityName.ifBlank { if (isAr) "القاهرة" else "Cairo" },
                phaseTitle = if (isAr) "صلاة ${selectedPhase.nameAr}" else "${selectedPhase.nameEn} Prayer",
                liveClockText = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(nowMs)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(282.dp)
                    .graphicsLayer {
                        alpha = enter0
                        translationY = (1f - enter0) * 18.dp.toPx()
                    }
                    .clip(RoundedCornerShape(24.dp))
            )

            // Subtle golden bottom divider accent matching the screenshots
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .height(2.dp)
                    .graphicsLayer { alpha = enter0 * 0.85f }
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0xFFD4AF37), Color.Transparent)
                        )
                    )
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2. ZERO-OVERLAP INTERACTIVE COUNTDOWN CARD (22.dp corners)
            MiqatSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = enter1
                        translationY = (1f - enter1) * 20.dp.toPx()
                    },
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

            // 3. VERTICAL PRAYER TIMES LIST MATCHING REFERENCE SCREENSHOT (32767.jpg)
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .graphicsLayer {
                        alpha = enter2
                        translationY = (1f - enter2) * 14.dp.toPx()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "مواقيت الصلاة اليوم" else "Today's Prayer Times",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.5.sp
                    ),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isAr) "اضغط على أي صلاة للمعاينة" else "Tap any prayer to preview",
                    style = MaterialTheme.typography.labelMedium,
                    color = extra.subtleText
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = enter2
                        translationY = (1f - enter2) * 18.dp.toPx()
                    },
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                val isDark = store.isDarkMode
                SkyPrayerPhase.values().forEach { phase ->
                    val isSelected = (phase == selectedPhase)
                    val isNextUpcoming = (phase == nextUpcomingPhase)
                    val pMs = prayerTimesMap[phase.key]?.timeInMillis
                    val pTimeStr = pMs?.let { formatArTime(it) } ?: "--:--"
                    val isNowWindow = pMs != null && abs(nowMs - pMs) <= 15L * 60_000L
                    val isPassed = pMs != null && !isNowWindow && pMs < nowMs

                    val iconEmoji = when (phase) {
                        SkyPrayerPhase.FAJR -> "🌕"
                        SkyPrayerPhase.DHUHR -> "☀️"
                        SkyPrayerPhase.ASR -> "🌤️"
                        SkyPrayerPhase.MAGHRIB -> "🌇"
                        SkyPrayerPhase.ISHA -> "🌙"
                    }

                    val cardFill = when {
                        isSelected && isDark -> Color(0xFF282814)
                        isSelected && !isDark -> Color(0xFFFFFBEB)
                        isDark -> Color(0xFF0C221D)
                        else -> Color.White
                    }
                    val cardBorder = if (isSelected) Color(0xFFD4AF37) else extra.cardBorder

                    val iconBoxBg = when {
                        isSelected && isDark -> Color(0xFF3A371A)
                        isSelected && !isDark -> Color(0xFFFEF3C7)
                        isDark -> Color(0xFF16322B)
                        else -> Color(0xFFF3F6F4)
                    }

                    val statusText = when {
                        isNowWindow -> if (isAr) "الآن" else "Now"
                        isPassed -> if (isAr) "مضت" else "Passed"
                        else -> if (isAr) "قادمة" else "Upcoming"
                    }
                    val statusBg = when {
                        isNowWindow -> if (isDark) Color(0xFF3F3B1B) else Color(0xFFFEF3C7)
                        isPassed -> if (isDark) Color(0xFF1F302C) else Color(0xFFEFF2F4)
                        else -> if (isDark) Color(0xFF0E3D31) else Color(0xFFD1FAE5)
                    }
                    val statusFg = when {
                        isNowWindow -> if (isDark) Color(0xFFF5D77A) else Color(0xFFB45309)
                        isPassed -> extra.subtleText
                        else -> if (isDark) Color(0xFF34D399) else Color(0xFF059669)
                    }

                    Surface(
                        onClick = { manualSelectedPhase = phase },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = cardFill,
                        border = BorderStroke(
                            width = if (isSelected) 1.8.dp else 1.dp,
                            color = cardBorder
                        ),
                        shadowElevation = if (isSelected) 4.dp else 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Rounded-square prayer icon tile
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(iconBoxBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = iconEmoji,
                                        fontSize = 22.sp
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = if (isAr) phase.nameAr else phase.nameEn,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isNextUpcoming) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color(0xFF0F766E)
                                            ) {
                                                Text(
                                                    text = if (isAr) "القادمة" else "Next",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 10.5.sp
                                                    ),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = pTimeStr,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = extra.subtleText
                                    )
                                }
                            }

                            // Status Pill ("مضت" / "الآن" / "قادمة")
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = statusBg
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    ),
                                    color = statusFg,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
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
    liveClockText: String,
    modifier: Modifier = Modifier
) {
    val target = remember(phase) { paletteForPhase(phase) }

    // Smooth wall-clock sky transition (680ms ease-in-out)
    var topCol by remember { mutableStateOf(target.top) }
    var midCol by remember { mutableStateOf(target.mid) }
    var lowCol by remember { mutableStateOf(target.low) }
    var horCol by remember { mutableStateOf(target.horizon) }
    var hillBackCol by remember { mutableStateOf(target.hillBack) }
    var hillFrontCol by remember { mutableStateOf(target.hillFront) }
    var mosqueCol by remember { mutableStateOf(target.mosqueSilhouette) }
    var winBaseCol by remember { mutableStateOf(target.windowBaseColor) }
    var birdCol by remember { mutableStateOf(target.birdsColor) }
    var cloudCol by remember { mutableStateOf(target.cloudColor) }

    var windowGlow by remember { mutableFloatStateOf(target.windowGlowAlpha) }
    var starsAlpha by remember { mutableFloatStateOf(target.starsAlpha) }
    var birdsAlpha by remember { mutableFloatStateOf(target.birdsAlpha) }
    var cloudsAlpha by remember { mutableFloatStateOf(target.cloudsAlpha) }
    var celX by remember { mutableFloatStateOf(target.celestialXFrac) }
    var celY by remember { mutableFloatStateOf(target.celestialYFrac) }
    var celR by remember { mutableFloatStateOf(target.celestialRadiusDp) }

    LaunchedEffect(target) {
        val sTop = topCol; val sMid = midCol; val sLow = lowCol; val sHor = horCol
        val sHB = hillBackCol; val sHF = hillFrontCol; val sMosque = mosqueCol
        val sWB = winBaseCol; val sBC = birdCol; val sCC = cloudCol
        val sWin = windowGlow; val sStars = starsAlpha; val sBirds = birdsAlpha
        val sClouds = cloudsAlpha; val sCelX = celX; val sCelY = celY; val sCelR = celR
        val startNs = System.nanoTime()
        val durNs = 680_000_000L
        while (true) {
            val raw = ((System.nanoTime() - startNs).toFloat() / durNs).coerceIn(0f, 1f)
            val t = if (raw < 0.5f) 4f * raw * raw * raw else 1f - ((-2f * raw + 2f) * (-2f * raw + 2f) * (-2f * raw + 2f)) / 2f
            topCol = lerp(sTop, target.top, t)
            midCol = lerp(sMid, target.mid, t)
            lowCol = lerp(sLow, target.low, t)
            horCol = lerp(sHor, target.horizon, t)
            hillBackCol = lerp(sHB, target.hillBack, t)
            hillFrontCol = lerp(sHF, target.hillFront, t)
            mosqueCol = lerp(sMosque, target.mosqueSilhouette, t)
            winBaseCol = lerp(sWB, target.windowBaseColor, t)
            birdCol = lerp(sBC, target.birdsColor, t)
            cloudCol = lerp(sCC, target.cloudColor, t)
            windowGlow = sWin + (target.windowGlowAlpha - sWin) * t
            starsAlpha = sStars + (target.starsAlpha - sStars) * t
            birdsAlpha = sBirds + (target.birdsAlpha - sBirds) * t
            cloudsAlpha = sClouds + (target.cloudsAlpha - sClouds) * t
            celX = sCelX + (target.celestialXFrac - sCelX) * t
            celY = sCelY + (target.celestialYFrac - sCelY) * t
            celR = sCelR + (target.celestialRadiusDp - sCelR) * t
            if (raw >= 1f) break
            delay(16L)
        }
    }

    // Continuous wall-clock animation clock (ALWAYS runs smoothly for clouds, doves, stars, and glow!)
    var animSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val originNs = System.nanoTime()
        while (true) {
            animSec = ((System.nanoTime() - originNs) / 1_000_000_000.0).toFloat()
            delay(20L)
        }
    }

    val cloudDrift = (animSec / 34f) % 1f
    val cloudDriftSlow = (animSec / 48f) % 1f
    val birdFlight = (animSec / 14f) % 1f
    val wingFlap = animSec * (2f * PI.toFloat() / 0.78f)
    val starTwinkle = (sin(animSec * 2.1f) * 0.5f + 0.5f)
    val haloBreath = (sin(animSec * 1.4f) * 0.5f + 0.5f)

    val starCoords = remember {
        listOf(
            Triple(0.09f, 0.17f, 2.0f), Triple(0.18f, 0.30f, 1.8f), Triple(0.26f, 0.13f, 2.5f),
            Triple(0.38f, 0.24f, 1.9f), Triple(0.45f, 0.14f, 2.2f), Triple(0.56f, 0.22f, 2.1f),
            Triple(0.62f, 0.11f, 2.4f), Triple(0.79f, 0.18f, 2.0f), Triple(0.88f, 0.27f, 1.7f),
            Triple(0.13f, 0.40f, 1.5f), Triple(0.42f, 0.36f, 2.1f), Triple(0.72f, 0.39f, 1.8f),
            Triple(0.85f, 0.43f, 2.2f), Triple(0.32f, 0.43f, 1.6f), Triple(0.51f, 0.32f, 1.5f)
        )
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // 1. Multi-stop Atmospheric Sky Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    0.0f to topCol,
                    0.42f to midCol,
                    0.75f to lowCol,
                    1.0f to horCol
                )
            )

            // 2. Twinkling Stars (Fajr, Maghrib, Isha)
            if (starsAlpha > 0.02f) {
                starCoords.forEachIndexed { idx, (fx, fy, r) ->
                    val tw = if (idx % 2 == 0) (0.45f + 0.55f * starTwinkle) else (0.95f - 0.5f * starTwinkle)
                    val sAlpha = (starsAlpha * tw).coerceIn(0f, 1f)
                    val sx = w * fx
                    val sy = h * fy
                    val sr = r * density * 0.68f
                    drawCircle(
                        color = Color(0xFFFFFCE8).copy(alpha = sAlpha * 0.28f),
                        radius = sr * 2.1f,
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = Color(0xFFFFFCE8).copy(alpha = sAlpha),
                        radius = sr,
                        center = Offset(sx, sy)
                    )
                }
            }

            // 3. Soft 3D-Shaded Celestial Body (Full Silver Moon, Golden Sun, or Crescent Moon)
            val cx = w * celX
            val cy = h * celY
            val rad = celR.dp.toPx()

            when (phase) {
                SkyPrayerPhase.FAJR -> {
                    // Outer silver-white halo breathing softly
                    val haloR = rad * (2.2f + 0.14f * haloBreath)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x66E4EDFF), Color(0x22C7D6FA), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(cx, cy)
                    )
                    // 3D spherical silver-white full moon
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFFFFF), Color(0xFFEAF0FA), Color(0xFFC2CDE3)),
                            center = Offset(cx - rad * 0.28f, cy - rad * 0.28f),
                            radius = rad * 1.45f
                        ),
                        radius = rad,
                        center = Offset(cx, cy)
                    )
                    // Subtle soft lunar craters
                    drawCircle(Color(0x269AA8C7), radius = rad * 0.22f, center = Offset(cx - rad * 0.22f, cy - rad * 0.08f))
                    drawCircle(Color(0x209AA8C7), radius = rad * 0.14f, center = Offset(cx + rad * 0.24f, cy + rad * 0.22f))
                    drawCircle(Color(0x1E9AA8C7), radius = rad * 0.10f, center = Offset(cx - rad * 0.06f, cy + rad * 0.34f))
                }
                SkyPrayerPhase.ISHA -> {
                    // Soft warm crescent halo
                    val haloR = rad * (2.3f + 0.16f * haloBreath)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x55FFF2B2), Color(0x18F5D77A), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(cx, cy)
                    )
                    // 3D pale-gold crescent moon (exact silhouette from Isha screenshot)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF8CE), Color(0xFFF3DE92)),
                            center = Offset(cx, cy),
                            radius = rad * 1.15f
                        ),
                        radius = rad,
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = lerp(topCol, midCol, 0.25f),
                        radius = rad * 0.84f,
                        center = Offset(cx + rad * 0.34f, cy - rad * 0.26f)
                    )
                }
                else -> {
                    // Subtle 3D-shaded spherical Sun with multi-layered atmospheric glow
                    val isSunset = (phase == SkyPrayerPhase.MAGHRIB)
                    val isAsr = (phase == SkyPrayerPhase.ASR)
                    val haloInner = when {
                        isSunset -> Color(0xBBFFA347)
                        isAsr -> Color(0x88FFE69E)
                        else -> Color(0xAAFFE98F)
                    }
                    val haloMid = when {
                        isSunset -> Color(0x55E95D42)
                        isAsr -> Color(0x33FFD178)
                        else -> Color(0x44FFD96B)
                    }
                    val haloR = rad * (2.45f + 0.12f * haloBreath)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(haloInner, haloMid, Color.Transparent),
                            center = Offset(cx, cy),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(cx, cy)
                    )
                    // Spherical 3D shading (bright soft top-left highlight -> warm saturated bottom-right rim)
                    val sunHighlight = if (isSunset) Color(0xFFFFF8CE) else Color(0xFFFFF7B8)
                    val sunMid = if (isSunset) Color(0xFFFBE185) else Color(0xFFFCE283)
                    val sunRim = if (isSunset) Color(0xFFF4AF54) else Color(0xFFF2C85B)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(sunHighlight, sunMid, sunRim),
                            center = Offset(cx - rad * 0.28f, cy - rad * 0.28f),
                            radius = rad * 1.55f
                        ),
                        radius = rad,
                        center = Offset(cx, cy)
                    )
                }
            }

            // 4. Fluffy Rounded Drifting Clouds (matching the crisp modern vector style in screenshots)
            if (cloudsAlpha > 0.04f) {
                fun drawFluffyPillCloud(baseFrac: Float, drift: Float, yFrac: Float, scale: Float, alphaMul: Float) {
                    val travel = w + 180.dp.toPx()
                    val xPos = ((w * baseFrac + drift * travel) % travel) - 90.dp.toPx()
                    val yPos = h * yFrac
                    val cw = 64.dp.toPx() * scale
                    val ch = 22.dp.toPx() * scale
                    val cc = cloudCol.copy(alpha = (cloudsAlpha * alphaMul).coerceIn(0f, 1f))
                    // Base flat-bottomed pill
                    drawRoundRect(
                        color = cc,
                        topLeft = Offset(xPos, yPos),
                        size = Size(cw, ch),
                        cornerRadius = CornerRadius(ch / 2f, ch / 2f)
                    )
                    // Left puff
                    drawCircle(cc, radius = ch * 0.72f, center = Offset(xPos + cw * 0.30f, yPos + ch * 0.05f))
                    // Right bigger puff
                    drawCircle(cc, radius = ch * 0.90f, center = Offset(xPos + cw * 0.62f, yPos - ch * 0.14f))
                }
                drawFluffyPillCloud(0.14f, cloudDrift, 0.38f, 1.05f, 0.92f)
                drawFluffyPillCloud(0.66f, cloudDriftSlow, 0.25f, 1.18f, 0.88f)
                drawFluffyPillCloud(0.42f, (cloudDrift + 0.52f) % 1f, 0.48f, 0.74f, 0.45f)
            }

            // 5. Animated Flying Doves / Birds (graceful curved wings drifting across the sky)
            if (birdsAlpha > 0.05f) {
                val flock = listOf(
                    Triple(0.00f, 0.23f, 1.05f),
                    Triple(0.08f, 0.27f, 0.82f),
                    Triple(0.16f, 0.21f, 0.92f),
                    Triple(0.24f, 0.30f, 0.74f),
                    Triple(0.32f, 0.25f, 0.86f)
                )
                flock.forEachIndexed { idx, (lag, yFrac, sc) ->
                    val progress = (birdFlight + lag) % 1f
                    val bx = w * (1.14f - progress * 1.28f)
                    val by = h * yFrac + sin(wingFlap * 0.5f + idx * 1.4f) * 3.5.dp.toPx()
                    val span = 8.5.dp.toPx() * sc
                    val flap = sin(wingFlap + idx * 1.15f) * 4.2.dp.toPx() * sc
                    val bp = Path().apply {
                        moveTo(bx - span, by - flap)
                        quadraticBezierTo(bx - span * 0.48f, by - 5.dp.toPx() * sc - flap * 0.25f, bx, by + 1.dp.toPx())
                        quadraticBezierTo(bx + span * 0.48f, by - 5.dp.toPx() * sc - flap * 0.25f, bx + span, by - flap)
                    }
                    drawPath(
                        bp,
                        color = birdCol.copy(alpha = birdsAlpha),
                        style = Stroke(width = 2.0.dp.toPx() * sc, cap = StrokeCap.Round)
                    )
                }
            }

            // 6. Dual-Layer Rolling Hills (subtle depth behind Mosque)
            val backHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.76f)
                quadraticBezierTo(w * 0.18f, h * 0.65f, w * 0.38f, h * 0.74f)
                quadraticBezierTo(w * 0.66f, h * 0.82f, w, h * 0.68f)
                lineTo(w, h)
                close()
            }
            drawPath(backHill, color = hillBackCol.copy(alpha = 0.65f))

            val frontHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.81f)
                quadraticBezierTo(w * 0.28f, h * 0.72f, w * 0.56f, h * 0.79f)
                quadraticBezierTo(w * 0.82f, h * 0.85f, w, h * 0.76f)
                lineTo(w, h)
                close()
            }
            drawPath(frontHill, color = hillFrontCol.copy(alpha = 0.78f))

            // 7. ICONIC MOSQUE SILHOUETTE (exact proportions from reference screenshots)
            val baseTop = h * 0.78f
            val mosqueBody = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseTop + 14.dp.toPx())
                lineTo(w * 0.14f, baseTop + 14.dp.toPx())
                lineTo(w * 0.14f, baseTop)
                lineTo(w * 0.20f, baseTop)
                lineTo(w * 0.20f, baseTop - 16.dp.toPx())
                lineTo(w * 0.80f, baseTop - 16.dp.toPx())
                lineTo(w * 0.80f, baseTop)
                lineTo(w * 0.86f, baseTop)
                lineTo(w * 0.86f, baseTop + 14.dp.toPx())
                lineTo(w, baseTop + 14.dp.toPx())
                lineTo(w, h)
                close()
            }
            drawPath(mosqueBody, color = mosqueCol)

            fun drawGoldCrescentFinial(fx: Float, fy: Float, radiusPx: Float) {
                drawLine(Color(0xFFD9B64E), Offset(fx, fy + radiusPx * 2.1f), Offset(fx, fy + radiusPx * 0.5f), strokeWidth = 1.6.dp.toPx())
                drawCircle(Color(0xFFEBC95D), radius = radiusPx, center = Offset(fx, fy))
                drawCircle(lerp(lowCol, midCol, 0.45f), radius = radiusPx * 0.82f, center = Offset(fx + radiusPx * 0.34f, fy - radiusPx * 0.18f))
            }

            // Central Grand Bulbous Dome
            val domeCx = w * 0.50f
            val domeHalfW = w * 0.155f
            val domeBaseY = baseTop - 16.dp.toPx()
            val domeTopY = domeBaseY - 58.dp.toPx()
            val centralDome = Path().apply {
                moveTo(domeCx - domeHalfW, domeBaseY + 2f)
                cubicTo(
                    domeCx - domeHalfW * 1.15f, domeBaseY - 34.dp.toPx(),
                    domeCx - domeHalfW * 0.42f, domeTopY + 5.dp.toPx(),
                    domeCx, domeTopY
                )
                cubicTo(
                    domeCx + domeHalfW * 0.42f, domeTopY + 5.dp.toPx(),
                    domeCx + domeHalfW * 1.15f, domeBaseY - 34.dp.toPx(),
                    domeCx + domeHalfW, domeBaseY + 2f
                )
                close()
            }
            drawPath(centralDome, color = mosqueCol)
            drawGoldCrescentFinial(domeCx, domeTopY - 10.dp.toPx(), 4.2.dp.toPx())

            // Two Side Rounded Domes (seated completely flush inside the 0.20..0.80 upper roof)
            fun drawSideDome(sideCx: Float) {
                val sw = w * 0.062f
                val sBase = domeBaseY
                val sTop = sBase - 24.dp.toPx()
                val sd = Path().apply {
                    moveTo(sideCx - sw, sBase + 4.dp.toPx())
                    lineTo(sideCx - sw, sBase)
                    cubicTo(sideCx - sw * 1.04f, sBase - 15.dp.toPx(), sideCx - sw * 0.36f, sTop + 2.dp.toPx(), sideCx, sTop)
                    cubicTo(sideCx + sw * 0.36f, sTop + 2.dp.toPx(), sideCx + sw * 1.04f, sBase - 15.dp.toPx(), sideCx + sw, sBase)
                    lineTo(sideCx + sw, sBase + 4.dp.toPx())
                    close()
                }
                drawPath(sd, color = mosqueCol)
                drawCircle(Color(0xFFEBC95D), radius = 1.9.dp.toPx(), center = Offset(sideCx, sTop - 3.dp.toPx()))
            }
            drawSideDome(w * 0.285f)
            drawSideDome(w * 0.715f)

            // Two Tall Flanking Minarets with Dual Balconies & Gold Crescents
            fun drawMinaret(mx: Float) {
                val mw = 8.dp.toPx()
                val mTop = baseTop - 86.dp.toPx()
                val spireTop = mTop - 16.dp.toPx()
                drawRect(mosqueCol, topLeft = Offset(mx - mw, mTop), size = Size(mw * 2f, h - mTop))
                // Upper & lower balconies
                drawRoundRect(mosqueCol, Offset(mx - mw * 1.48f, mTop + 12.dp.toPx()), Size(mw * 2.96f, 5.dp.toPx()), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                drawRoundRect(mosqueCol, Offset(mx - mw * 1.38f, mTop + 42.dp.toPx()), Size(mw * 2.76f, 5.dp.toPx()), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                // Conical minaret roof
                val spire = Path().apply {
                    moveTo(mx - mw * 1.02f, mTop)
                    lineTo(mx, spireTop)
                    lineTo(mx + mw * 1.02f, mTop)
                    close()
                }
                drawPath(spire, color = mosqueCol)
                drawGoldCrescentFinial(mx, spireTop - 8.dp.toPx(), 2.8.dp.toPx())
            }
            drawMinaret(w * 0.145f)
            drawMinaret(w * 0.855f)

            // 8. SYMMETRICAL ROUNDED GLOWING WINDOWS (matching reference rhythm)
            val winY = h - 22.dp.toPx()
            fun drawPillWindow(wx: Float, wy: Float, ww: Float, wh: Float) {
                if (windowGlow > 0.2f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFF6D25B).copy(alpha = 0.28f * windowGlow), Color.Transparent),
                            center = Offset(wx, wy),
                            radius = wh * 1.05f
                        ),
                        radius = wh * 1.05f,
                        center = Offset(wx, wy)
                    )
                }
                drawRoundRect(
                    color = winBaseCol,
                    topLeft = Offset(wx - ww / 2f, wy - wh / 2f),
                    size = Size(ww, wh),
                    cornerRadius = CornerRadius(ww / 2f, ww / 2f)
                )
            }

            // Center grand doorway
            drawPillWindow(w * 0.50f, winY + 1.dp.toPx(), 9.dp.toPx(), 18.dp.toPx())
            // Left & right symmetrical pill windows
            for (fx in listOf(0.24f, 0.295f, 0.35f, 0.42f, 0.58f, 0.65f, 0.705f, 0.76f)) {
                drawPillWindow(w * fx, winY, 5.2.dp.toPx(), 11.dp.toPx())
            }
        }

        // Top Clean Translucent Badges (zero overlap with mosque dome/minarets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x6604140F),
                border = BorderStroke(1.dp, Color(0x66D4AF37))
            ) {
                Text(
                    text = "📍 $cityName",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFF5E6B0),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0x6604140F),
                border = BorderStroke(1.dp, Color(0x55D4AF37))
            ) {
                Text(
                    text = liveClockText,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
