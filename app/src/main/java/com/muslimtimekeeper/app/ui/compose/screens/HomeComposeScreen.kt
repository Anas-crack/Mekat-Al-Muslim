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
import com.muslimtimekeeper.app.core.EidTakbeeratPlayer
import com.muslimtimekeeper.app.core.PrayerCalculator
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.UsagePrecisionHelper
import com.muslimtimekeeper.app.core.RanksManager
import com.muslimtimekeeper.app.ui.compose.components.CircularPrayerCountdownCard
import com.muslimtimekeeper.app.ui.compose.components.IslamicArchHeader
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.components.EidHeroCountdownCard
import com.muslimtimekeeper.app.ui.compose.components.EidHomeTopHeader
import com.muslimtimekeeper.app.ui.compose.components.EidPrayerStripRow
import com.muslimtimekeeper.app.ui.compose.components.EidTakbeeratPromoCard
import com.muslimtimekeeper.app.ui.compose.components.RamadanHeroArchCard
import com.muslimtimekeeper.app.ui.compose.components.RamadanHomeTopBar
import com.muslimtimekeeper.app.ui.compose.components.RamadanNightBackgroundBrush
import com.muslimtimekeeper.app.ui.compose.components.RamadanPrayerStripCard
import com.muslimtimekeeper.app.ui.compose.components.miqatSmoothEnter
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
import com.muslimtimekeeper.app.ui.compose.theme.LocalSeasonalTheme
import com.muslimtimekeeper.app.ui.compose.theme.RamadanCardDark
import com.muslimtimekeeper.app.ui.compose.theme.RamadanCardElevated
import com.muslimtimekeeper.app.ui.compose.theme.RamadanGold
import com.muslimtimekeeper.app.ui.compose.theme.RamadanGoldLight
import com.muslimtimekeeper.app.ui.compose.theme.RamadanTextSecondary
import com.muslimtimekeeper.app.ui.compose.theme.EidCoralLight
import com.muslimtimekeeper.app.ui.compose.theme.EidCoralPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidCreamBg
import com.muslimtimekeeper.app.ui.compose.theme.EidMintLight
import com.muslimtimekeeper.app.ui.compose.theme.EidMintPrimary
import com.muslimtimekeeper.app.ui.compose.theme.EidTextPrimary
import com.muslimtimekeeper.app.ui.compose.theme.SeasonalTheme
import android.app.usage.UsageStatsManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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
    activeSeason: String = "NORMAL",
    onOpenQuran: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenTasbeeh: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenPrayerTab: () -> Unit,
    onOpenMuslimAi: () -> Unit,
    onOpenBadges: () -> Unit,
    onOpenManage: () -> Unit,
    onOpenDemoTour: () -> Unit,
    onOpenDailyReport: () -> Unit = {},
    onOpenWeeklyReport: () -> Unit = {}
) {
    val context = LocalContext.current
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current
    val isRamadanTheme = LocalSeasonalTheme.current == SeasonalTheme.RAMADAN
    val isEidTheme = LocalSeasonalTheme.current == SeasonalTheme.EID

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

    // Daily Islamic Fact (معلومة اليوم — تتجدد كل يوم بمعلومة دينية وتاريخية موثّقة)
    val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    val dailyFactsAr = listOf(
        Triple("شهر رجب الأصبّ", "يُعد شهر رجب أحد الأشهر الحرم الأربعة التي عظّمها الله، وسُمّي «الأصبّ» لأن الرحمة والمغفرة تُصبّ فيه صبّاً، كما كان العرب يعظّمونه ويتركون فيه القتال.", "الأشهر الحرم"),
        Triple("خالد بن الوليد — سيف الله المسلول", "صحابي جليل وقائد عسكري فذّ لقّبه النبي ﷺ بـ«سيف الله المسلول» في غزوة مؤتة، وخاض أكثر من مئة معركة في الإسلام ولم يُهزم في معركة قط.", "سير الصحابة"),
        Triple("أول مسجد بُني في الإسلام", "مسجد قُباء بالمدينة المنورة هو أول مسجد أُسس على التقوى في الإسلام؛ بناه النبي ﷺ بنفسه عند هجرته، والصلاة فيه تعدل أجر عمرة.", "المعالم الإسلامية"),
        Triple("أبو بكر الصديق رضي الله عنه", "أول من آمن من الرجال ورفيق النبي ﷺ في الغار والهجرة، وأول الخلفاء الراشدين؛ جمع القرآن الكريم في مصحف واحد حفظاً له للأمة.", "الخلفاء الراشدون"),
        Triple("عمر بن الخطاب — الفاروق", "ثاني الخلفاء الراشدين؛ لقّبه النبي ﷺ بـ«الفاروق» لأن الله فرّق به بين الحق والباطل، وهو أول من وضع التقويم الهجري وأنشأ الدواوين.", "الخلفاء الراشدون"),
        Triple("عثمان بن عفان — ذو النورين", "سُمّي بذي النورين لأنه تزوج ابنتَي النبي ﷺ رقية ثم أم كلثوم، وجهّز جيش العسرة من ماله، وجمع الأمة على مصحف واحد.", "الخلفاء الراشدون"),
        Triple("علي بن أبي طالب رضي الله عنه", "أول من أسلم من الفتيان وابن عم النبي ﷺ وزوج ابنته فاطمة؛ اشتُهر بالعلم والفصاحة والشجاعة وكان من أبرز قضاة الصحابة.", "الخلفاء الراشدون"),
        Triple("بلال بن رباح — مؤذن الرسول ﷺ", "أول مؤذن في الإسلام؛ صبر على أشد العذاب في مكة وهو يردد «أحدٌ أحد»، وشرّفه النبي ﷺ برفع الأذان فوق الكعبة يوم فتح مكة.", "سير الصحابة"),
        Triple("أم المؤمنين خديجة رضي الله عنها", "أول من آمن بالنبي ﷺ على الإطلاق؛ آزرته بنفسها ومالها في أصعب اللحظات، وبشّرها الله ببيت في الجنة من قصب لا صخب فيه ولا نصب.", "أمهات المؤمنين"),
        Triple("لماذا سُمّيت الفاتحة بأم الكتاب؟", "سُمّيت سورة الفاتحة «أم الكتاب» لأنها افتُتح بها القرآن الكريم، واشتملت بإيجاز بديع على مقاصد القرآن كلها: التوحيد والعبادة والدعاء.", "علوم القرآن"),
        Triple("غزوة بدر الكبرى", "وقعت في السابع عشر من رمضان في السنة الثانية للهجرة، وسماها الله «يوم الفرقان»؛ نصر الله فيها 313 مؤمناً على جيش يفوقهم عدداً وعدّة.", "السيرة النبوية"),
        Triple("الإمام البخاري وصحيحه", "قضى الإمام محمد بن إسماعيل البخاري 16 عاماً في جمع «صحيح البخاري» من بين 600 ألف حديث، ولم يضع فيه حديثاً إلا بعد التثبت الكامل.", "علماء الأمة"),
        Triple("سعد بن أبي وقاص رضي الله عنه", "أول من رمى بسهم في سبيل الله، وأحد العشرة المبشرين بالجنة، وقائد معركة القادسية التي فتحت أبواب المشرق للإسلام.", "سير الصحابة"),
        Triple("أبو عبيدة بن الجراح — أمين الأمة", "قال عنه النبي ﷺ: «لكل أمة أمين وأمين هذه الأمة أبو عبيدة بن الجراح»؛ قاد فتوحات الشام بتواضع وزهد ضربت بهما الأمثال.", "سير الصحابة"),
        Triple("صلاح الدين الأيوبي", "القائد المسلم الذي وحّد الصفوف وحرر بيت المقدس عام 583 هـ بعد انتصاره في حطين، وضرب أروع الأمثلة في العفو والرحمة عند المقدرة.", "التاريخ الإسلامي"),
        Triple("رحلة الإسراء والمعراج", "معجزة عظيمة أسرى الله فيها بنبيه ﷺ من المسجد الحرام إلى المسجد الأقصى ثم عُرج به إلى السماوات العلا، وفيها فُرضت الصلوات الخمس.", "السيرة النبوية"),
        Triple("سورة الإخلاص تعدل ثلث القرآن", "أخبر النبي ﷺ أن سورة الإخلاص تعدل ثلث القرآن الكريم في المعنى والأجر لأنها خالصة في توحيد الله وصفاته العليا.", "فضائل السور"),
        Triple("فضل يوم الجمعة وساعة الإجابة", "يوم الجمعة خير يوم طلعت عليه الشمس؛ فيه ساعة لا يوافقها عبد مسلم يسأل الله خيراً إلا أعطاه إياه، ويُستحب فيه الإكثار من الصلاة على النبي ﷺ وقراءة الكهف.", "الآداب والسنن"),
        Triple("أول ما نزل من القرآن الكريم", "أول آيات نزلت على النبي ﷺ في غار حراء كانت ﴿اقْرَأْ بِاسْمِ رَبِّكَ الَّذِي خَلَقَ﴾ لتجعل طلب العلم والقراءة أساس رسالة الإسلام.", "علوم القرآن"),
        Triple("عبد الرحمن بن عوف رضي الله عنه", "أحد العشرة المبشرين بالجنة؛ هاجر لا يملك شيئاً وقال «دلوني على السوق»، فبارك الله في تجارته حتى أنفق قوافل كاملة في سبيل الله.", "سير الصحابة"),
        Triple("سلمان الفارسي وصاحب فكرة الخندق", "رحل في طلب الحق عبر البلدان حتى التقى النبي ﷺ، وهو الذي أشار بحفر الخندق حول المدينة في غزوة الأحزاب لحمايتها.", "سير الصحابة"),
        Triple("معاذ بن جبل — أعلم الأمة بالحلال والحرام", "بعثه النبي ﷺ قاضياً ومعلماً إلى اليمن لشجاعته العلمية وفقهه العميق، وقال له: «يا معاذ والله إني لأحبك».", "سير الصحابة"),
        Triple("المسجد الأقصى — أولى القبلتين", "ثالث الحرمين الشريفين وأولى القبلتين ومسرى النبي ﷺ، والصلاة فيه مضاعفة الأجر وبارك الله فيه وما حوله.", "المعالم الإسلامية"),
        Triple("فضل صيام الأيام البيض", "صيام أيام 13 و14 و15 من كل شهر هجري سنة نبوية مباركة، أجرها كصيام الدهر كله لأن الحسنة بعشر أمثالها.", "الآداب والسنن")
    )
    val dailyFactsEn = listOf(
        Triple("The Sacred Month of Rajab", "Rajab is one of the four Sacred Months honored by Allah, known as Al-Asabb because mercy is poured abundantly during it.", "Sacred Months"),
        Triple("Khalid ibn al-Walid — Sword of Allah", "A legendary companion titled 'The Drawn Sword of Allah' by the Prophet (PBUH); he fought in over 100 battles and was never defeated.", "Companions"),
        Triple("Quba Mosque — First Mosque in Islam", "Built by the Prophet (PBUH) upon arriving in Madinah; praying two rak'ahs in Quba Mosque carries the reward of an Umrah.", "Islamic History"),
        Triple("Abu Bakr As-Siddiq (RA)", "The first adult male to accept Islam, companion of the Prophet in the cave during Hijrah, and the first Caliph who compiled the Quran.", "Caliphs"),
        Triple("Imam Al-Bukhari", "Spent 16 years compiling Sahih al-Bukhari with rigorous authentication from hundreds of thousands of narrations.", "Scholars")
    )
    val (factTitle, factBody, factCategory) = if (isAr) {
        dailyFactsAr[dayIdx % dailyFactsAr.size]
    } else {
        dailyFactsEn[dayIdx % dailyFactsEn.size]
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

    val rootModifier = when {
        isRamadanTheme -> Modifier
            .fillMaxSize()
            .background(RamadanNightBackgroundBrush)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp)
        isEidTheme -> Modifier
            .fillMaxSize()
            .background(EidCreamBg)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp)
        else -> Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 20.dp)
    }

    Column(modifier = rootModifier) {
        // 1. Top Header (Ramadan / Eid / Default Islamic Arch Header)
        when {
            isRamadanTheme -> RamadanHomeTopBar(hijriDate = hijriDate, isAr = isAr)
            isEidTheme -> EidHomeTopHeader(hijriDate = hijriDate, isAr = isAr)
            else -> IslamicArchHeader(
                greeting = greeting,
                hijriDate = hijriDate,
                gregorianDate = gregorianDate,
                locationLabel = store.cityName.ifBlank { if (isAr) "القاهرة" else "Cairo" },
                onLocationClick = onOpenPrayerTab,
                userAvatarBitmap = userAvatarBitmap,
                userInitial = store.userName.trim().firstOrNull()?.toString() ?: "أ",
                onAvatarClick = onAvatarClick,
                activeSeason = activeSeason
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            // v5.5.1: Optional Developer Announcement Banner (set via Developer Mode, app-level only)
            val devBanner = store.devAnnouncementBanner.trim()
            if (devBanner.isNotEmpty()) {
                MiqatSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    cornerRadius = 18.dp,
                    containerColor = Color(0xFF0E2A22),
                    borderColor = extra.gold.copy(alpha = 0.85f),
                    borderWidth = 1.4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "📢", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = devBanner,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 20.sp
                            ),
                            color = Color(0xFFF5D77A),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Legacy seasonal banner (only shown when neither Royal Ramadan nor Joyful Eid theme is active)
            if ((activeSeason == "EID" && !isEidTheme) || (activeSeason == "RAMADAN" && !isRamadanTheme)) {
                val isRamadan = activeSeason == "RAMADAN"
                val todayMap = remember(store.latitude, store.longitude, store.timezoneOffset) {
                    PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
                }
                val tFmt = remember { SimpleDateFormat("hh:mm a", Locale.US) }
                val fajrStr = todayMap["Fajr"]?.let { tFmt.format(it.time) } ?: "--:--"
                val maghribStr = todayMap["Maghrib"]?.let { tFmt.format(it.time) } ?: "--:--"

                MiqatSurfaceCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    cornerRadius = 22.dp,
                    containerColor = if (isRamadan) Color(0xFF10203A) else extra.warmCardBg,
                    borderColor = extra.gold.copy(alpha = 0.80f),
                    borderWidth = 1.4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = if (isRamadan) "🏮" else "🎊", fontSize = 30.sp)
                            Text(text = if (isRamadan) "🌙✨" else "🌟🕌", fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRamadan) {
                                    if (isAr) "رمضان كريم — شهر القرآن والرحمة 🌙" else "Ramadan Kareem — Month of Mercy 🌙"
                                } else {
                                    if (isAr) "عيد مبارك — تقبّل الله منّا ومنكم ✨" else "Eid Mubarak — Taqabbal Allahu Minna ✨"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isRamadan) Color(0xFFF5D77A) else Color(0xFF065F46)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isRamadan) {
                                    if (isAr) "🍽️ السحور (الفجر): $fajrStr   •   🌅 الإفطار (المغرب): $maghribStr"
                                    else "🍽️ Suhoor (Fajr): $fajrStr   •   🌅 Iftar (Maghrib): $maghribStr"
                                } else {
                                    if (isAr) "كل عام وأنتم بخير — أدام الله عليكم الفرحة والبركة والطاعة 🤲"
                                    else "Wishing you joy, peace, and endless blessings 🤲"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = if (isRamadan) Color.White.copy(alpha = 0.92f) else extra.subtleText
                            )
                            if (isRamadan) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (isAr) "«مَن صامَ رَمَضانَ إيمانًا واحتِسابًا غُفِرَ له ما تَقَدَّمَ مِن ذَنبِهِ»" else "“Whoever fasts Ramadan with faith and hope will be forgiven.”",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF34D399)
                                )
                            }
                        }
                    }
                }
            }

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

            // 3. TOP HERO CARD 2: Royal Ramadan Pointed-Arch Hero Card OR Default Circular Countdown
            val fiveKeys = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
            if (isRamadanTheme) {
                val fajrTimeStr = prayerMap["Fajr"]?.let { PrayerCalculator.formatExactTime(it.timeInMillis, isAr) } ?: "--:--"
                val maghribTimeStr = prayerMap["Maghrib"]?.let { PrayerCalculator.formatExactTime(it.timeInMillis, isAr) } ?: "--:--"
                val isMaghribNext = progressInfo.nextName.contains("المغرب") || progressInfo.nextName.equals("Maghrib", ignoreCase = true)
                val remHrs = (remainingMs / 3_600_000L).toInt()
                val remMins = ((remainingMs % 3_600_000L) / 60_000L).toInt()
                val remReadable = if (isAr) {
                    if (remHrs > 0) "$remHrs ساعة و $remMins دقيقة" else "$remMins دقيقة"
                } else {
                    if (remHrs > 0) "${remHrs}h ${remMins}m remaining" else "${remMins}m remaining"
                }
                RamadanHeroArchCard(
                    titleLabel = if (isMaghribNext) {
                        if (isAr) "الإفطار بعد" else "Iftar In"
                    } else {
                        if (isAr) "الصلاة القادمة: ${progressInfo.nextName}" else "Next: ${progressInfo.nextName}"
                    },
                    subtitleLabel = if (isMaghribNext) {
                        if (isAr) "المتبقي لموعد أذان المغرب ($nextExactTime)" else "Until Maghrib Adhan ($nextExactTime)"
                    } else {
                        if (isAr) "موعد الأذان: $nextExactTime" else "Adhan at $nextExactTime"
                    },
                    countdownHms = countdownHms,
                    remainingReadable = remReadable,
                    progressFraction = elapsedFrac,
                    imsakTime = fajrTimeStr,
                    iftarTime = maghribTimeStr,
                    isAr = isAr,
                    onClick = onOpenPrayerTab
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 4. Five Daily Prayers Royal Ramadan Strip (5 mini pointed-dome arches)
                val stripItems = fiveKeys.map { key ->
                    val cal = prayerMap[key]
                    val pName = PrayerCalculator.localizedName(key, isAr)
                    val pTime = if (cal != null) PrayerCalculator.formatExactTime(cal.timeInMillis, isAr) else "--:--"
                    val isNext = progressInfo.nextName.equals(pName, ignoreCase = true)
                    Triple(pName, pTime.replace(" AM", "").replace(" PM", ""), isNext)
                }
                RamadanPrayerStripCard(
                    prayers = stripItems,
                    onOpenPrayerTab = onOpenPrayerTab
                )
            } else if (isEidTheme) {
                val remHrs = (remainingMs / 3_600_000L).toInt()
                val remMins = ((remainingMs % 3_600_000L) / 60_000L).toInt()
                val remReadable = if (isAr) {
                    if (remHrs > 0) "$remHrs ساعة و $remMins دقيقة" else "$remMins دقيقة"
                } else {
                    if (remHrs > 0) "${remHrs}h ${remMins}m" else "${remMins}m"
                }
                EidHeroCountdownCard(
                    titleLabel = if (isAr) "الصلاة القادمة: ${progressInfo.nextName}" else "Next: ${progressInfo.nextName}",
                    subtitleLabel = if (isAr) "المتبقي لموعد أذان ${progressInfo.nextName}" else "Remaining until ${progressInfo.nextName}",
                    countdownHms = countdownHms,
                    remainingReadable = remReadable,
                    progressFraction = elapsedFrac,
                    nextExactTime = nextExactTime,
                    isAr = isAr,
                    isTakbeeratPlaying = EidTakbeeratPlayer.isPlaying,
                    isTakbeeratLoading = EidTakbeeratPlayer.isLoading,
                    onCardClick = onOpenPrayerTab,
                    onTakbeeratClick = { EidTakbeeratPlayer.toggle(context, isAr) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                val stripItems = fiveKeys.map { key ->
                    val cal = prayerMap[key]
                    val pName = PrayerCalculator.localizedName(key, isAr)
                    val pTime = if (cal != null) PrayerCalculator.formatExactTime(cal.timeInMillis, isAr) else "--:--"
                    val isNext = progressInfo.nextName.equals(pName, ignoreCase = true)
                    Triple(pName, pTime.replace(" AM", "").replace(" PM", ""), isNext)
                }
                EidPrayerStripRow(
                    prayers = stripItems,
                    onOpenPrayerTab = onOpenPrayerTab
                )
            } else {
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
                        val eidIsCoral = ((rowIdx + colIdx) % 2 == 1)
                        MiqatSurfaceCard(
                            modifier = Modifier
                                .weight(1f)
                                .miqatSmoothEnter(delayMs = (rowIdx * 4 + colIdx) * 32L + 40L)
                                .clickable { action.onClick() },
                            cornerRadius = 18.dp,
                            containerColor = when {
                                isRamadanTheme -> RamadanCardElevated
                                isEidTheme -> if (eidIsCoral) EidCoralLight else EidMintLight
                                else -> MaterialTheme.colorScheme.surface
                            },
                            borderColor = when {
                                isRamadanTheme -> RamadanGold.copy(alpha = 0.65f)
                                isEidTheme -> if (eidIsCoral) EidCoralPrimary.copy(alpha = 0.35f) else EidMintPrimary.copy(alpha = 0.35f)
                                else -> extra.cardBorder
                            },
                            borderWidth = if (isRamadanTheme) 1.1.dp else 1.dp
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
                                        .background(
                                            when {
                                                isRamadanTheme -> RamadanGold.copy(alpha = 0.16f)
                                                isEidTheme -> Color.White.copy(alpha = 0.85f)
                                                else -> action.tint.copy(alpha = 0.14f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = action.icon,
                                        contentDescription = action.title,
                                        tint = when {
                                            isRamadanTheme -> RamadanGoldLight
                                            isEidTheme -> if (eidIsCoral) EidCoralPrimary else EidMintPrimary
                                            else -> action.tint
                                        },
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

            if (isEidTheme) {
                Spacer(modifier = Modifier.height(14.dp))
                EidTakbeeratPromoCard(
                    isAr = isAr,
                    isPlaying = EidTakbeeratPlayer.isPlaying,
                    isLoading = EidTakbeeratPlayer.isLoading,
                    isCached = remember(EidTakbeeratPlayer.isLoading, EidTakbeeratPlayer.isPlaying) {
                        EidTakbeeratPlayer.isCached(context)
                    },
                    onClick = { EidTakbeeratPlayer.toggle(context, isAr) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 5.5. Restored Daily & Weekly App Usage Card (الاستهلاك اليومي والأسبوعي بالستايل الجديد)
            HomeDailyWeeklyUsageCard(
                store = store,
                isAr = isAr,
                onOpenDailyReport = onOpenDailyReport,
                onOpenWeeklyReport = onOpenWeeklyReport
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 6. Daily Islamic Fact Card (معلومة اليوم — Warm Cream + Gold Accent)
            MiqatSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .miqatSmoothEnter(delayMs = 190L),
                cornerRadius = 22.dp,
                containerColor = extra.warmCardBg,
                borderColor = extra.gold.copy(alpha = 0.65f),
                borderWidth = 1.2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isRamadanTheme) {
                                Text(text = "🏮", fontSize = 17.sp)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = null,
                                    tint = extra.gold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isRamadanTheme) (if (isAr) "معلومة رمضان اليوم" else "Ramadan Daily Insight")
                                else (if (isAr) "معلومة اليوم" else "Daily Islamic Fact"),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = extra.gold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extra.gold.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, extra.gold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "✦ $factCategory",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = factTitle,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = factBody,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 23.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}


private data class HomeAppUsageEntry(
    val packageName: String,
    val appName: String,
    val durationMs: Long
)

private data class HomeUsageSnapshot(
    val totalMs: Long,
    val totalAppsCount: Int,
    val topApps: List<HomeAppUsageEntry>
)

private fun formatHomeUsageDuration(ms: Long, isAr: Boolean): String {
    val totalMin = (ms / 60_000L).toInt().coerceAtLeast(0)
    val hrs = totalMin / 60
    val mins = totalMin % 60
    return if (isAr) {
        when {
            hrs > 0 && mins > 0 -> "$hrs س $mins د"
            hrs > 0 -> "$hrs ساعة"
            else -> "$mins دقيقة"
        }
    } else {
        when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> "${mins}m"
        }
    }
}

@Composable
private fun HomeDailyWeeklyUsageCard(
    store: PrefsStore,
    isAr: Boolean,
    onOpenDailyReport: () -> Unit,
    onOpenWeeklyReport: () -> Unit
) {
    val context = LocalContext.current
    val extra = LocalMiqatColors.current
    // 0 = Daily (اليوم), 1 = Weekly (آخر 7 أيام)
    var selectedPeriod by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<HomeUsageSnapshot?>(null) }

    // Auto-refresh every minute so Daily resets strictly at 12:00 AM and Weekly resets strictly Friday 12:00 AM
    var minuteBucket by remember { mutableLongStateOf(System.currentTimeMillis() / 60_000L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            minuteBucket = System.currentTimeMillis() / 60_000L
        }
    }

    LaunchedEffect(selectedPeriod, minuteBucket) {
        snapshot = withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val precise = if (selectedPeriod == 0) {
                UsagePrecisionHelper.queryDailyPrecise(context, store, now)
            } else {
                UsagePrecisionHelper.queryWeeklyFridayPrecise(context, store, now)
            }
            var totalMs = precise.totalMs
            if (selectedPeriod == 0) {
                // Only use phoneSecondsUsedToday if today hasn't rolled over
                val prefMs = store.phoneSecondsUsedToday.toLong() * 1000L
                if (totalMs == 0L && prefMs > 0L) totalMs = prefMs
            }

            val pm = context.packageManager
            val topEntries = precise.appDurationsMs.entries
                .sortedByDescending { it.value }
                .map { (pkg, ms) ->
                    val label = try {
                        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                    } catch (_: Exception) {
                        pkg.substringAfterLast('.')
                    }
                    HomeAppUsageEntry(pkg, label, ms)
                }

            HomeUsageSnapshot(
                totalMs = totalMs,
                totalAppsCount = precise.appDurationsMs.size,
                topApps = topEntries
            )
        }
    }

    MiqatSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        borderColor = extra.gold.copy(alpha = 0.48f),
        borderWidth = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Header Row + Detailed Report Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = extra.gold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isAr) "الاستهلاك اليومي والأسبوعي" else "Daily & Weekly Usage",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isAr) "وقت الشاشة وأكثر التطبيقات استخداماً" else "Screen time & top used apps",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.subtleText
                        )
                    }
                }

                Surface(
                    onClick = {
                        if (selectedPeriod == 0) onOpenDailyReport() else onOpenWeeklyReport()
                    },
                    shape = RoundedCornerShape(50),
                    color = extra.gold.copy(alpha = 0.16f),
                    border = BorderStroke(0.8.dp, extra.gold.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = if (isAr) "التقرير الكامل" else "Full Report",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Daily vs Weekly Toggle Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    0 to (if (isAr) "📅 الاستهلاك اليومي" else "📅 Daily Usage"),
                    1 to (if (isAr) "📆 الاستهلاك الأسبوعي" else "📆 Weekly Usage")
                )
                for ((idx, lbl) in tabs) {
                    val active = selectedPeriod == idx
                    Surface(
                        onClick = { selectedPeriod = idx },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(11.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent
                    ) {
                        Text(
                            text = lbl,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            ),
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val snap = snapshot
            if (snap == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = extra.gold,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(24.dp)
                    )
                }
            } else {
                // Summary Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    extra.gold.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(0.8.dp, extra.gold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (selectedPeriod == 0) {
                                if (isAr) "إجمالي استخدام الهاتف اليوم" else "Total Screen Time Today"
                            } else {
                                if (isAr) "إجمالي استخدام الهاتف هذا الأسبوع" else "Total Screen Time (7 Days)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.subtleText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatHomeUsageDuration(snap.totalMs, isAr),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, extra.gold.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "${snap.totalAppsCount}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = extra.gold
                            )
                            Text(
                                text = if (isAr) "تطبيق نشط" else "Active Apps",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = extra.subtleText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (snap.topApps.isEmpty()) {
                    Text(
                        text = if (isAr) "لا يوجد استهلاك تطبيقات مسجّل لهذه الفترة بعد (تأكد من تفعيل صلاحية الوصول للاستخدام)."
                        else "No app usage recorded for this period yet (ensure Usage Access permission is granted).",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    )
                } else {
                    var showAllApps by remember(selectedPeriod) { mutableStateOf(false) }
                    val visibleApps = if (showAllApps) snap.topApps else snap.topApps.take(5)
                    val remainingCount = (snap.topApps.size - 5).coerceAtLeast(0)
                    val maxAppMs = snap.topApps.first().durationMs.coerceAtLeast(1L)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for ((idx, item) in visibleApps.withIndex()) {
                            val frac = (item.durationMs.toFloat() / maxAppMs.toFloat()).coerceIn(0.06f, 1f)
                            val pct = if (snap.totalMs > 0L) ((item.durationMs * 100L) / snap.totalMs).toInt().coerceIn(1, 100) else 0
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "${idx + 1}.",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = extra.gold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = item.appName,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${formatHomeUsageDuration(item.durationMs, isAr)} ($pct%)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(frac)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(MaterialTheme.colorScheme.primary, extra.gold)
                                                )
                                            )
                                    )
                                }
                            }
                        }

                        if (remainingCount > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                onClick = { showAllApps = !showAllApps },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = extra.gold.copy(alpha = 0.14f),
                                border = BorderStroke(0.9.dp, extra.gold.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (showAllApps) {
                                            if (isAr) "إخفاء باقي التطبيقات (أعلى 5 فقط)" else "Show Less (Top 5 Only)"
                                        } else {
                                            if (isAr) "عرض باقي التطبيقات ($remainingCount)" else "Show Remaining Apps ($remainingCount)"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = if (showAllApps) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = extra.gold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
