package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
    val elapsedFrac = ((nowMs - progressInfo.prevMillis).toFloat() / totalWindowMs.toFloat()).coerceIn(0.03f, 1f)
    val countdownHms = PrayerCalculator.formatCountdownHms(remainingMs)
    val nextExactTime = PrayerCalculator.formatExactTime(progressInfo.nextMillis, isAr)

    // Current rank & obedience stats
    val pts = store.obediencePoints
    val level = RanksManager.getCurrentLevel(pts)
    val badge = RanksManager.getActiveBadge(pts)
    val badgeTitle = if (isAr) badge.titleAr else badge.titleEn

    // Daily Ayah / Hadith rotating cleanly by day of year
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
        HomeQuickAction(if (isAr) "السبحة" else "Tasbeeh", Icons.Rounded.Adjust, Color(0xFF0284C7), onOpenTasbeeh),
        HomeQuickAction(if (isAr) "القبلة" else "Qibla", Icons.Rounded.Explore, Color(0xFF0F766E), onOpenQibla),
        HomeQuickAction(if (isAr) "مسلم AI" else "Muslim AI", Icons.Rounded.Psychology, Color(0xFF6D28D9), onOpenMuslimAi),
        HomeQuickAction(if (isAr) "الجدول" else "Schedule", Icons.Rounded.CalendarMonth, Color(0xFFBE123C), onOpenSchedule),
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
            onLocationClick = onOpenPrayerTab
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // 2. Prominent Next Prayer Card with Circular Golden Countdown
            CircularPrayerCountdownCard(
                nextPrayerLabel = if (isAr) "الصلاة القادمة" else "Next Prayer",
                nextPrayerName = progressInfo.nextName,
                nextPrayerExactTime = nextExactTime,
                countdownHms = countdownHms,
                progressFraction = elapsedFrac,
                onCardClick = onOpenPrayerTab
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Five Daily Prayers Row (Active/Next prayer highlighted with Gold border!)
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

            // 4. Quick Actions Grid (2 rows x 4 rounded soft cards)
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
                                        .background(action.tint.copy(alpha = 0.13f)),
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

            Spacer(modifier = Modifier.height(18.dp))

            // 5. Compact Rank & Obedience Status Card (connected to live RanksManager & PrefsStore)
            MiqatSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenBadges() },
                cornerRadius = 22.dp,
                borderColor = extra.gold.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(extra.gold.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MilitaryTech,
                            contentDescription = null,
                            tint = extra.gold,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAr) "المستوى $level • $badgeTitle" else "Level $level • $badgeTitle",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isAr) "نقاط الطاعة: $pts  •  التسبيحات: ${store.totalTasbeehCount}" else "Obedience: $pts pts  •  Tasbeeh: ${store.totalTasbeehCount}",
                            style = MaterialTheme.typography.bodySmall,
                            color = extra.subtleText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extra.pillIndicator,
                        modifier = Modifier.clickable { onOpenDemoTour() }
                    ) {
                        Text(
                            text = if (isAr) "🎓 الديمو" else "🎓 Tour",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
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
