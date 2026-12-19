package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.RanksManager
import com.muslimtimekeeper.app.ui.compose.components.CircularPrayerCountdownCard
import com.muslimtimekeeper.app.ui.compose.components.IslamicArchHeader
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class HomeQuickAction(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit
)

@Composable
fun HomeComposeScreen(
    store: PrefsStore,
    userAvatarBitmap: Bitmap? = null,
    onAvatarClick: () -> Unit = {},
    onOpenQuran: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenTasbeeh: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenPrayerTab: () -> Unit,
    onOpenMuslimAi: () -> Unit,
    onOpenBadges: () -> Unit,
    onOpenManage: () -> Unit,
    onOpenDemoTour: () -> Unit
) {
    val context = LocalContext.current
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current

    // Live 1-second tick for real-time countdown
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val hijriDate = remember(nowMs / 60_000L, isAr) {
        PrayerCalculator.formatHijriDate(isAr, store.hijriOffsetDays)
    }
    val gregorianDate = remember(nowMs / 60_000L, isAr) {
        val loc = if (isAr) Locale("ar", "EG") else Locale.US
        SimpleDateFormat("EEEE، d MMMM yyyy", loc).format(Date(nowMs))
    }

    val prayerMap = remember(nowMs / 60_000L, store.latitude, store.longitude, store.timezoneOffset) {
        PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
    }
    val progressInfo = remember(nowMs / 1000L, store.latitude, store.longitude, store.timezoneOffset, isAr) {
        PrayerCalculator.getPrayerProgressWindow(store.latitude, store.longitude, store.timezoneOffset, isAr)
    }
    val remainingMs = (progressInfo.nextMillis - nowMs).coerceAtLeast(0L)
    val totalWindowMs = (progressInfo.nextMillis - progressInfo.prevMillis).coerceAtLeast(1L)
    val elapsedFrac = ((nowMs - progressInfo.prevMillis).toFloat() / totalWindowMs.toFloat()).coerceIn(0.04f, 1f)
    val countdownHms = PrayerCalculator.formatCountdownHms(remainingMs)
    val nextExactTime = PrayerCalculator.formatExactTime(progressInfo.nextMillis, isAr)

    // Current rank shield, level, badge & progress bar
    val pts = store.obediencePoints
    val level = RanksManager.getCurrentLevel(pts)
    val levelDef = RanksManager.getCurrentLevelDef(pts)
    val badge = RanksManager.getActiveBadge(pts)
    val badgeTitle = if (isAr) badge.titleAr else badge.titleEn
    val levelName = if (isAr) levelDef.nameAr else levelDef.nameEn
    val nextThreshold = RanksManager.getNextTotalThreshold(pts).coerceAtLeast(1)
    val levelStart = RanksManager.getLevelStartPoints(level)
    val levelSpan = (nextThreshold - levelStart).coerceAtLeast(1)
    val rankProgressTarget = ((pts - levelStart).toFloat() / levelSpan.toFloat()).coerceIn(0.05f, 1f)
    val animatedRankProgress by animateFloatAsState(
        targetValue = rankProgressTarget,
        animationSpec = tween(700, easing = FastOutSlowInEasing),
        label = "rankProgress"
    )
    val shieldResId = remember(badge.drawableName) {
        RanksManager.getDrawableResId(context, badge.drawableName)
    }

    // Daily Ayah / Hadith
    val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val dailyWisdomsAr = listOf(
        "﴿إِنَّ الصَّلَاةَ كَانَتْ عَلَى الْمُؤْمِنِينَ كِتَابًا مَّوْقُوتًا﴾" to "سورة النساء — آية 103",
        "﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾" to "سورة الرعد — آية 28",
        "«أحبُّ الأعمال إلى الله أدومُها وإن قلَّ»" to "رواه البخاري ومسلم",
        "﴿وَمَن يَتَّقِ اللَّهَ يَجْعَل لَّهُ مَخْرَجًا * وَيَرْزُقْهُ مِنْ حَيْثُ لَا يَحْتَسِبُ﴾" to "سورة الطلاق — آية 2-3",
        "«من سلك طريقاً يلتمس فيه علماً سهّل الله له به طريقاً إلى الجنة»" to "رواه مسلم"
    )
    val dailyWisdomsEn = listOf(
        "\"Indeed, prayer has been decreed upon the believers a decree of specified times.\"" to "Surah An-Nisa 4:103",
        "\"Unquestionably, by the remembrance of Allah hearts are assured.\"" to "Surah Ar-Ra'd 13:28",
        "\"The most beloved deeds to Allah are those done consistently, even if small.\"" to "Sahih al-Bukhari & Muslim"
    )
    val (wisdomText, wisdomRef) = if (isAr) {
        dailyWisdomsAr[dayIdx % dailyWisdomsAr.size]
    } else {
        dailyWisdomsEn[dayIdx % dailyWisdomsEn.size]
    }

    val quickActions = listOf(
        HomeQuickAction(if (isAr) "المصحف" else "Quran", Icons.Rounded.MenuBook, Color(0xFF0C5944), onOpenQuran),
        HomeQuickAction(if (isAr) "الأذكار" else "Adhkar", Icons.Rounded.AutoAwesome, Color(0xFFB45309), onOpenAdhkar),
        HomeQuickAction(if (isAr) "السبحة" else "Tasbeeh", Icons.Rounded.Adjust, Color(0xFFD4AF37), onOpenTasbeeh),
        HomeQuickAction(if (isAr) "القبلة" else "Qibla", Icons.Rounded.Explore, Color(0xFF0F766E), onOpenQibla),
        HomeQuickAction(if (isAr) "مسلم AI" else "Muslim AI", Icons.Rounded.Psychology, Color(0xFF0C5944), onOpenMuslimAi),
        HomeQuickAction(if (isAr) "الجدول" else "Schedule", Icons.Rounded.CalendarMonth, Color(0xFFB45309), onOpenSchedule),
        HomeQuickAction(if (isAr) "الأوسمة" else "Badges", Icons.Rounded.EmojiEvents, Color(0xFFD4AF37), onOpenBadges),
        HomeQuickAction(if (isAr) "الرقابة" else "Control", Icons.Rounded.Shield, Color(0xFF047857), onOpenManage)
    )

    val greeting = if (isAr) {
        val nm = store.userName.ifBlank { "أخي المسلم" }
        "السلام عليكم، $nm"
    } else {
        val nm = store.userName.ifBlank { "Friend" }
        "Assalamu Alaikum, $nm"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp)
    ) {
        // 1. Islamic Arch Emerald Header
        IslamicArchHeader(
            greeting = greeting,
            hijriDate = hijriDate,
            gregorianDate = gregorianDate,
            locationLabel = store.cityName.ifBlank { if (isAr) "القاهرة" else "Cairo" },
            onLocationClick = onOpenPrayerTab,
            userAvatarBitmap = userAvatarBitmap,
            userInitial = store.userName.trim().firstOrNull()?.toString() ?: "أ",
            onAvatarClick = onAvatarClick
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // 2. TOP HERO CARD 1: Real Rank Shield Image + Level + Obedience Points + Golden Progress
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBadges() },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.3.dp, extra.gold.copy(alpha = 0.65f)),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Glowing Golden Halo + Actual Rank Shield Drawable Image!
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        extra.gold.copy(alpha = 0.32f),
                                        extra.goldLight.copy(alpha = 0.14f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(1.8.dp, extra.gold, CircleShape)
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (shieldResId != 0) {
                            Image(
                                painter = painterResource(id = shieldResId),
                                contentDescription = badgeTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MilitaryTech,
                                contentDescription = badgeTitle,
                                tint = extra.gold,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = extra.gold.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = if (isAr) "المستوى $level / 10" else "Level $level / 10",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.gold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = extra.pillIndicator,
                                modifier = Modifier.clickable { onOpenDemoTour() }
                            ) {
                                Text(
                                    text = if (isAr) "🎓 الديمو" else "🎓 Tour",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$badgeTitle • $levelName",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val remainingToNext = (nextThreshold - pts).coerceAtLeast(0)
                        Text(
                            text = if (isAr) "⭐ نقاط الطاعة: $pts   •   📿 التسبيحات: ${store.totalTasbeehCount}"
                            else "⭐ Points: $pts   •   📿 Tasbeeh: ${store.totalTasbeehCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.subtleText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (remainingToNext > 0) {
                                    if (isAr) "🎯 فاضل لك $remainingToNext نقطة على الدرع القادم"
                                    else "🎯 $remainingToNext pts left for next shield"
                                } else {
                                    if (isAr) "🏆 وصلت لأعلى درع في التطبيق!"
                                    else "🏆 Max shield achieved!"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = extra.gold
                            )
                            Text(
                                text = "$pts/$nextThreshold",
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.subtleText
                            )
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        // Golden progress bar toward next rank
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(extra.gold.copy(alpha = 0.18f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedRankProgress)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(Color(0xFFB8860B), extra.gold, extra.goldLight)
                                        )
                                    )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. TOP HERO CARD 2: Next Prayer Card with Golden Liquid-Droplet Circular Countdown
            CircularPrayerCountdownCard(
                nextPrayerLabel = if (isAr) "الصلاة القادمة" else "Next Prayer",
                nextPrayerName = progressInfo.nextName,
                nextPrayerExactTime = nextExactTime,
                countdownHms = countdownHms,
                progressFraction = elapsedFrac,
                onCardClick = onOpenPrayerTab
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 4. Five Daily Prayers Row (Active/Next prayer highlighted with Gold border!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isAr) "مواقيت الصلوات الخمس" else "Daily Prayer Times",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (isAr) "عرض الكل ←" else "View All →",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onOpenPrayerTab() }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val fiveKeys = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                fiveKeys.forEach { key ->
                    val cal = prayerMap[key]
                    val pName = PrayerCalculator.localizedName(key, isAr)
                    val pTime = if (cal != null) PrayerCalculator.formatExactTime(cal.timeInMillis, isAr) else "--:--"
                    val isNext = progressInfo.nextName.equals(pName, ignoreCase = true)

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenPrayerTab() },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isNext) extra.pillIndicator else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isNext) 1.6.dp else 1.dp,
                            color = if (isNext) extra.gold else extra.cardBorder
                        ),
                        shadowElevation = if (isNext) 3.dp else 1.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = pName,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isNext) MaterialTheme.colorScheme.primary else extra.subtleText,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = pTime.replace(" ص", "").replace(" م", "").replace(" AM", "").replace(" PM", ""),
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                                color = if (isNext) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Quick Actions Grid (2 rows x 4 rounded soft cards)
            Text(
                text = if (isAr) "الوصول السريع" else "Quick Actions",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(10.dp))

            for (rowIdx in 0..1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (colIdx in 0..3) {
                        val action = quickActions[rowIdx * 4 + colIdx]
                        MiqatSurfaceCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { action.onClick() },
                            cornerRadius = 18.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(action.tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.title,
                                        tint = action.tint,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = action.title,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (rowIdx == 0) Spacer(modifier = Modifier.height(10.dp))
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Daily Ayah / Hadith Card (Warm Cream + Subtle Gold Border)
            MiqatSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp,
                containerColor = extra.warmCardBg,
                borderColor = extra.gold.copy(alpha = 0.60f),
                borderWidth = 1.2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoStories,
                            contentDescription = null,
                            tint = extra.gold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAr) "آية وحديث اليوم" else "Daily Ayah & Hadith",
                            style = MaterialTheme.typography.titleSmall,
                            color = extra.gold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = wisdomText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.5.sp,
                            lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "— $wisdomRef —",
                        style = MaterialTheme.typography.labelMedium,
                        color = extra.subtleText
                    )
                }
            }
        }
    }
}
