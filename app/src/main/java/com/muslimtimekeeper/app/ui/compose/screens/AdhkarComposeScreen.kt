package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.ui.draw.scale
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.viewinterop.AndroidView
import com.muslimtimekeeper.app.ui.BeadTasbeehView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.AdhkarData
import com.muslimtimekeeper.app.core.FreeTasbeehData
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.TasbeehItem
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


/**
 * In-memory session cache used ONLY to preserve the current Adhkar position across a live
 * Dark <-> Light theme toggle. Cleared automatically on app exit (onStop) and fresh launch,
 * and reset fresh every time repeatable Adhkar (Post-Prayer, Salawat, Hisn chapters) are entered.
 */
object AdhkarLiveSessionCache {
    var activeSectionId: Int? = null
    var activeHisnChapterId: Int? = null
    var preserveOnNextCompose: Boolean = false
    val sessionIndex = mutableMapOf<Int, Int>()
    val sessionCounts = mutableMapOf<Int, MutableList<Int>>()

    fun clearSection(sectionId: Int) {
        sessionIndex.remove(sectionId)
        sessionCounts.remove(sectionId)
    }

    fun clearAllOnAppExit() {
        activeSectionId = null
        activeHisnChapterId = null
        preserveOnNextCompose = false
        sessionIndex.clear()
        sessionCounts.clear()
    }
}

data class AdhkarSectionDef(
    val id: Int,
    val emoji: String,
    val titleAr: String,
    val titleEn: String,
    val subtitleAr: String,
    val subtitleEn: String,
    val items: List<TasbeehItem>
)

/**
 * Lag-free Modern Islamic Minimalist Adhkar Hub & Focused Dhikr Reader + Free Tasbeeh.
 * - Starts on a clean Hub where the user picks an Adhkar section or Free Tasbeeh.
 * - Entering a section shows ONE focused Dhikr + Hadith/Evidence card on top,
 *   and a dedicated smooth Emerald & Gold circular counter dock at the bottom (GPU-only animation, zero lag).
 */
@Composable
fun AdhkarComposeScreen(
    store: PrefsStore,
    initialSectionId: Int? = null, // null = Hub, 0..6 = Dhikr Section, -1 = Free Tasbeeh
    onOpenSpecialSection: (Int) -> Unit // 8=Ta'atak, 10=Dua, 11=Hadith, 12=OnThisDay, 13=Badges
) {
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current

    val sections = remember {
        listOf(
            AdhkarSectionDef(0, "🌅", "أذكار الصباح", "Morning Adhkar", "حصنك مع إشراقة اليوم", "Morning remembrance", AdhkarData.morningAdhkar),
            AdhkarSectionDef(1, "🌆", "أذكار المساء", "Evening Adhkar", "سكينة وحفظ عند المساء", "Evening remembrance", AdhkarData.eveningAdhkar),
            AdhkarSectionDef(2, "🕌", "أذكار بعد الصلاة", "Post-Prayer", "التسبيح والأذكار عقب الفريضة", "After obligatory prayer", AdhkarData.postPrayerAdhkarTasbeeh),
            AdhkarSectionDef(3, "🌙", "أذكار النوم", "Sleep Adhkar", "طمأنينة قبل المنام", "Before bedtime", AdhkarData.sleepAdhkar),
            AdhkarSectionDef(4, "☀️", "أذكار الاستيقاظ", "Waking Up", "بداية مباركة لليوم", "Upon waking up", AdhkarData.wakingAdhkar),
            AdhkarSectionDef(5, "🛡️", "حصن المسلم", "Hisn Al-Muslim", "أذكار اليوم والليلة المختارة", "Daily fortress", AdhkarData.hisnSimpleAdhkar),
            AdhkarSectionDef(6, "💚", "الصلاة على النبي ﷺ", "Salawat", "صيغ الصلاة على الحبيب ﷺ", "Blessings upon the Prophet", AdhkarData.salawatWird)
        )
    }

    val isRestoringTheme = remember { AdhkarLiveSessionCache.preserveOnNextCompose }
    val restoredSection: Int? = when {
        isRestoringTheme -> AdhkarLiveSessionCache.activeSectionId
        initialSectionId != null -> initialSectionId
        else -> null
    }
    val restoredHisnChapter: Int? = if (isRestoringTheme) AdhkarLiveSessionCache.activeHisnChapterId else null
    LaunchedEffect(Unit) {
        AdhkarLiveSessionCache.preserveOnNextCompose = false
    }

    var activeSectionId by remember(initialSectionId) { mutableStateOf(restoredSection) }
    var activeHisnChapterId by remember(initialSectionId) { mutableStateOf(restoredHisnChapter) }

    fun updateActiveSection(sec: Int?) {
        // Repeatable sections (Post-Prayer=2, Waking=4, Hisn=5, Salawat=6) ALWAYS start fresh from 0 when opened from Hub
        if (sec != null && sec in listOf(2, 4, 5, 6)) {
            AdhkarLiveSessionCache.clearSection(sec)
        }
        activeSectionId = sec
        activeHisnChapterId = null
        AdhkarLiveSessionCache.activeSectionId = sec
        AdhkarLiveSessionCache.activeHisnChapterId = null
        store.activeAdhkarSectionId = sec ?: -2
    }

    when (val secId = activeSectionId) {
        null -> {
            AdhkarHubView(
                isAr = isAr,
                sections = sections,
                onSelectSection = { updateActiveSection(it) },
                onOpenFreeTasbeeh = { updateActiveSection(-1) },
                onOpenSpecialSection = onOpenSpecialSection
            )
        }
        -1 -> {
            FreeTasbeehComposeView(
                store = store,
                isAr = isAr,
                onBack = { updateActiveSection(null) }
            )
        }
        5 -> {
            // Organized Hisn Al-Muslim Chapters (حصن المسلم مقسّم لأقسام واضحة)
            val chosenCh = AdhkarData.hisnChapters.firstOrNull { it.id == activeHisnChapterId }
            if (chosenCh == null) {
                HisnAlMuslimChaptersView(
                    isAr = isAr,
                    chapters = AdhkarData.hisnChapters,
                    onBack = { updateActiveSection(null) },
                    onSelectChapter = { chId ->
                        AdhkarLiveSessionCache.clearSection(chId)
                        activeHisnChapterId = chId
                        AdhkarLiveSessionCache.activeHisnChapterId = chId
                    }
                )
            } else {
                val chapterSection = AdhkarSectionDef(
                    id = chosenCh.id,
                    emoji = chosenCh.emoji,
                    titleAr = chosenCh.titleAr,
                    titleEn = chosenCh.titleEn,
                    subtitleAr = chosenCh.subtitleAr,
                    subtitleEn = chosenCh.subtitleEn,
                    items = chosenCh.items
                )
                FocusedDhikrReaderView(
                    store = store,
                    isAr = isAr,
                    section = chapterSection,
                    backLabelAr = "أقسام الحصن",
                    backLabelEn = "Chapters",
                    onBack = {
                        activeHisnChapterId = null
                        AdhkarLiveSessionCache.activeHisnChapterId = null
                    }
                )
            }
        }
        else -> {
            val section = sections.firstOrNull { it.id == secId } ?: sections.first()
            FocusedDhikrReaderView(
                store = store,
                isAr = isAr,
                section = section,
                onBack = { updateActiveSection(null) }
            )
        }
    }
}

@Composable
private fun AdhkarHubView(
    isAr: Boolean,
    sections: List<AdhkarSectionDef>,
    onSelectSection: (Int) -> Unit,
    onOpenFreeTasbeeh: () -> Unit,
    onOpenSpecialSection: (Int) -> Unit
) {
    val extra = LocalMiqatColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(extra.headerDark, extra.headerMid)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "✦ الأذكار والسبحة" else "✦ Adhkar & Tasbeeh",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isAr) "اختر القسم لتلاوة كل ذكر مع دليله وعدّاده بهدوء وسلاسة"
                        else "Choose a category for focused remembrance",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.goldLight
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = extra.gold.copy(alpha = 0.20f),
                    border = BorderStroke(1.2.dp, extra.gold),
                    modifier = Modifier
                        .size(48.dp)
                        .clickable { onOpenFreeTasbeeh() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(text = "📿", fontSize = 22.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Featured Free Tasbeeh Card
        MiqatSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onOpenFreeTasbeeh() },
            cornerRadius = 22.dp,
            containerColor = extra.warmCardBg,
            borderColor = extra.gold.copy(alpha = 0.70f),
            borderWidth = 1.3.dp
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
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "📿", fontSize = 21.sp)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAr) "السبحة الإلكترونية الحرة" else "Digital Tasbeeh Counter",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isAr) "سبّح بحرية (33 • 99 • مفتوح) بعداد زمردي ذهبي سلس"
                        else "Free tasbeeh counter (33 • 99 • Open)",
                        style = MaterialTheme.typography.bodySmall,
                        color = extra.subtleText
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = extra.gold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = if (isAr) "أقسام الأذكار اليومية" else "Daily Adhkar Categories",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
        )

        // 2-Column Grid of Adhkar Sections
        val pairs = sections.chunked(2)
        pairs.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { sec ->
                    MiqatSurfaceCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectSection(sec.id) },
                        cornerRadius = 20.dp,
                        containerColor = MaterialTheme.colorScheme.surface,
                        borderColor = extra.cardBorder
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(extra.pillIndicator),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = sec.emoji, fontSize = 21.sp)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isAr) sec.titleAr else sec.titleEn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = extra.gold.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = if (isAr) "${sec.items.size} أذكار" else "${sec.items.size} items",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extra.gold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (isAr) "أدوات ومكتبات إسلامية" else "Islamic Tools & Libraries",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
        )

        val specialTools = listOf(
            Triple(11, "📚", if (isAr) "البخاري ومسلم" else "Sahih Hadith"),
            Triple(10, "🤲", if (isAr) "جوامع الدعاء" else "Duas"),
            Triple(8, "⭐", if (isAr) "طاعتك اليومية" else "Ta'atak"),
            Triple(12, "📜", if (isAr) "حدث في مثل هذا اليوم" else "On This Day"),
            Triple(13, "🏆", if (isAr) "الأوسمة والرتب" else "Badges & Ranks")
        )
        specialTools.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (catId, emoji, label) ->
                    MiqatSurfaceCard(
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSpecialSection(catId) },
                        cornerRadius = 18.dp,
                        containerColor = extra.warmCardBg,
                        borderColor = extra.gold.copy(alpha = 0.40f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = emoji, fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

/**
 * Focused, Ultra-Smooth Single-Dhikr Reader:
 * - Top: Back button, Title, Progress pill, Reset
 * - Middle: Dedicated scrollable card with Dhikr text + Hadith/Evidence (الدليل)
 * - Bottom: Separate Smooth Emerald & Gold Circular Counter + Previous/Next controls
 */
@Composable
private fun FocusedDhikrReaderView(
    store: PrefsStore,
    isAr: Boolean,
    section: AdhkarSectionDef,
    backLabelAr: String = "الأذكار",
    backLabelEn: String = "Back",
    onBack: () -> Unit
) {
    val extra = LocalMiqatColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val items = section.items
    if (items.isEmpty()) {
        onBack()
        return
    }

    val cachedCounts = AdhkarLiveSessionCache.sessionCounts[section.id]
    val wasAlreadyCompleted = cachedCounts != null && cachedCounts.size == items.size &&
        items.indices.all { cachedCounts[it] >= items[it].target.coerceAtLeast(1) }
    val initCountsList = if (cachedCounts != null && cachedCounts.size == items.size && !wasAlreadyCompleted) {
        cachedCounts.toList()
    } else {
        List(items.size) { 0 }
    }
    val initIndex = if (cachedCounts != null && cachedCounts.size == items.size && !wasAlreadyCompleted) {
        (AdhkarLiveSessionCache.sessionIndex[section.id] ?: 0).coerceIn(0, items.lastIndex)
    } else {
        0
    }
    var currentIndex by remember(section.id) { mutableIntStateOf(initIndex) }
    val counts = remember(section.id) {
        mutableStateListOf<Int>().apply { addAll(initCountsList) }
    }

    val safeIndex = currentIndex.coerceIn(0, items.lastIndex)
    val item = items[safeIndex]
    val curCount = counts[safeIndex]
    val target = item.target.coerceAtLeast(1)
    val isDone = curCount >= target
    val completedTotal = items.indices.count { counts[it] >= items[it].target.coerceAtLeast(1) }

    var showIndexDrawer by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // 1. Top Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.cardBorder),
                modifier = Modifier.clickable { onBack() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isAr) backLabelAr else backLabelEn,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${section.emoji} ${if (isAr) section.titleAr else section.titleEn}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isAr) "الذكر ${safeIndex + 1} من ${items.size}  •  اكتمل $completedTotal"
                    else "${safeIndex + 1} of ${items.size}  •  $completedTotal done",
                    style = MaterialTheme.typography.labelSmall,
                    color = extra.gold
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                    border = BorderStroke(1.dp, extra.gold),
                    modifier = Modifier.clickable { showIndexDrawer = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatListNumbered,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "الفهرس" else "Index",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extra.warmCardBg,
                    border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.5f)),
                    modifier = Modifier.clickable {
                        counts[safeIndex] = 0
                        AdhkarLiveSessionCache.sessionCounts[section.id] = counts.toMutableList()
                        store.setAdhkarItemCount(section.id, safeIndex, 0)
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = if (isAr) "تصفير" else "Reset",
                        tint = extra.gold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp).size(16.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Overall Section Progress Bar
        val sectionProgress = (completedTotal.toFloat() / items.size.toFloat()).coerceIn(0f, 1f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(extra.gold.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(sectionProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, extra.gold)))
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Dedicated Dhikr Text & Evidence Card (Completely Separate from Counter!)
        MiqatSurfaceCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            cornerRadius = 24.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            borderColor = if (isDone) extra.gold else extra.cardBorder,
            borderWidth = if (isDone) 1.5.dp else 1.dp
        ) {
            AnimatedContent(
                targetState = safeIndex,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "dhikrCardAnim",
                modifier = Modifier.fillMaxSize()
            ) { idx ->
                val curItem = items[idx]
                val dhikrScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(dhikrScroll)
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isAr) curItem.textAr else curItem.textEn,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 19.sp,
                            lineHeight = 33.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val fadl = if (isAr) curItem.fadlAr else curItem.fadlEn
                    if (fadl.isNotBlank()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extra.warmCardBg,
                            border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(
                                    text = if (isAr) "✦ الدليل والفضل" else "✦ Hadith & Virtue",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = extra.gold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = fadl,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                    color = extra.subtleText
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Dedicated Bottom Counter Dock (Previous • Big Emerald-Gold Circle • Next)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Previous Button
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.cardBorder),
                modifier = Modifier
                    .width(86.dp)
                    .clickable(enabled = safeIndex > 0) {
                        if (safeIndex > 0) {
                            currentIndex = safeIndex - 1
                            AdhkarLiveSessionCache.sessionIndex[section.id] = currentIndex
                        }
                    }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (safeIndex > 0) MaterialTheme.colorScheme.primary else extra.subtleText.copy(alpha = 0.4f)
                    )
                    Text(
                        text = if (isAr) "السابق" else "Prev",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (safeIndex > 0) MaterialTheme.colorScheme.onSurface else extra.subtleText.copy(alpha = 0.4f)
                    )
                }
            }

            // Switchable Realistic Sliding Beads (📿 سبحة خرز) OR Circular Counter (⭕ الدائرة)
            SwitchableBeadOrCircleTasbeeh(
                store = store,
                isAr = isAr,
                count = curCount,
                target = target,
                isOpenTarget = false,
                topLabel = if (isDone) (if (isAr) "اكتمل الذكر ✓" else "Completed ✓")
                else (if (isAr) "اضغط للتسبيح" else "Tap to count"),
                bottomLabel = if (isAr) "الهدف $target" else "Target $target",
                circleSize = 148.dp,
                beadHeight = 132.dp,
                onTap = {
                    if (curCount < target) {
                        val nextVal = curCount + 1
                        counts[safeIndex] = nextVal
                        AdhkarLiveSessionCache.sessionCounts[section.id] = counts.toMutableList()
                        AdhkarLiveSessionCache.sessionIndex[section.id] = safeIndex
                        store.totalTasbeehCount = store.totalTasbeehCount + 1
                        if (nextVal == target) {
                            val allCompletedNow = items.indices.all { idx ->
                                val c = if (idx == safeIndex) nextVal else counts[idx]
                                c >= items[idx].target.coerceAtLeast(1)
                            }
                            if (allCompletedNow) {
                                val (missionId, missionMsgAr, missionMsgEn) = when {
                                    section.id == 0 -> Triple("morning_adhkar", "☀️ ما شاء الله! أتممت أذكار الصباح (+5 نقاط في طاعتك)", "☀️ Morning Adhkar complete! (+5 pts)")
                                    section.id == 1 -> Triple("evening_adhkar", "🌆 ما شاء الله! أتممت أذكار المساء (+5 نقاط في طاعتك)", "🌆 Evening Adhkar complete! (+5 pts)")
                                    section.id == 2 -> Triple("post_prayer_adhkar", "🕌 ما شاء الله! أتممت أذكار بعد الصلاة (+5 نقاط)", "🕌 Post-Prayer Adhkar complete! (+5 pts)")
                                    section.id == 3 -> Triple("sleep_adhkar", "🌙 ما شاء الله! أتممت أذكار النوم (+5 نقاط في طاعتك)", "🌙 Sleep Adhkar complete! (+5 pts)")
                                    section.id == 4 -> Triple("waking_adhkar", "🌅 ما شاء الله! أتممت أذكار الاستيقاظ (+5 نقاط)", "🌅 Waking Adhkar complete! (+5 pts)")
                                    section.id == 6 -> Triple("salawat_wird", "💚 ما شاء الله! أتممت ورد الصلاة على النبي ﷺ (+5 نقاط)", "💚 Salawat Wird complete! (+5 pts)")
                                    section.id >= 100 -> Triple("hisn_adhkar", "🛡️ ما شاء الله! أتممت باباً من حصن المسلم (+5 نقاط)", "🛡️ Hisn Al-Muslim chapter complete! (+5 pts)")
                                    else -> Triple("", "", "")
                                }
                                if (missionId.isNotEmpty() && store.completeDailyMissionOnce(missionId, 5)) {
                                    Toast.makeText(context, if (isAr) missionMsgAr else missionMsgEn, Toast.LENGTH_LONG).show()
                                }
                            }
                            if (safeIndex < items.lastIndex) {
                                scope.launch {
                                    delay(360L)
                                    if (currentIndex == safeIndex) {
                                        currentIndex = safeIndex + 1
                                        AdhkarLiveSessionCache.sessionIndex[section.id] = currentIndex
                                    }
                                }
                            }
                        }
                    } else if (safeIndex < items.lastIndex) {
                        currentIndex = safeIndex + 1
                        AdhkarLiveSessionCache.sessionIndex[section.id] = currentIndex
                    }
                }
            )

            // Next Button
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isDone && safeIndex < items.lastIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, if (isDone) extra.gold else extra.cardBorder),
                modifier = Modifier
                    .width(86.dp)
                    .clickable(enabled = safeIndex < items.lastIndex) {
                        if (safeIndex < items.lastIndex) {
                            currentIndex = safeIndex + 1
                            AdhkarLiveSessionCache.sessionIndex[section.id] = currentIndex
                        }
                    }
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = when {
                            safeIndex >= items.lastIndex -> extra.subtleText.copy(alpha = 0.4f)
                            isDone -> Color.White
                            else -> MaterialTheme.colorScheme.primary
                        }
                    )
                    Text(
                        text = if (isAr) "التالي" else "Next",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            safeIndex >= items.lastIndex -> extra.subtleText.copy(alpha = 0.4f)
                            isDone -> Color.White
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                }
            }
        }
    }

    // Stylish Sliding Dhikr Index Drawer (درج فهرس الأذكار للقفز لأي ذكر فوراً)
    DhikrIndexDrawerOverlay(
        visible = showIndexDrawer,
        isAr = isAr,
        title = if (isAr) "📋 فهرس ${section.titleAr} (${items.size})" else "📋 ${section.titleEn} Index (${items.size})",
        items = items,
        selectedIndex = safeIndex,
        completedMask = items.indices.map { i -> counts.getOrElse(i) { 0 } >= items[i].target.coerceAtLeast(1) },
        savedCounts = null,
        onDismiss = { showIndexDrawer = false },
        onSelect = { idx ->
            currentIndex = idx
            AdhkarLiveSessionCache.sessionIndex[section.id] = idx
            showIndexDrawer = false
        }
    )
    }
}

/**
 * Reusable Stylish Bottom-Sheet Index Drawer for Adhkar & 150 Free Tasbeeh
 */
@Composable
private fun DhikrIndexDrawerOverlay(
    visible: Boolean,
    isAr: Boolean,
    title: String,
    items: List<TasbeehItem>,
    selectedIndex: Int,
    completedMask: List<Boolean>?,
    savedCounts: ((Int) -> Int)?,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val extra = LocalMiqatColors.current
    var searchQuery by remember(visible) { mutableStateOf("") }

    if (visible) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.52f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )
    }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }, animationSpec = tween(260)),
        exit = slideOutVertically(targetOffsetY = { it }, animationSpec = tween(220)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, extra.gold.copy(alpha = 0.55f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.82f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { /* consume clicks inside sheet */ }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(44.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(extra.gold.copy(alpha = 0.5f))
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = CircleShape,
                            color = extra.warmCardBg,
                            modifier = Modifier.clickable { onDismiss() }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                tint = extra.gold,
                                modifier = Modifier.padding(6.dp).size(18.dp)
                            )
                        }
                    }

                    if (items.size > 6) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = if (isAr) "ابحث برقم الذكر أو كلماته..." else "Search by number or text...",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = extra.gold, modifier = Modifier.size(18.dp))
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val filtered = remember(items, searchQuery) {
                        val q = searchQuery.trim().lowercase()
                        items.mapIndexed { idx, item -> idx to item }.filter { (idx, item) ->
                            q.isEmpty() ||
                                "${idx + 1}".contains(q) ||
                                item.titleAr.lowercase().contains(q) ||
                                item.titleEn.lowercase().contains(q) ||
                                item.textAr.lowercase().contains(q) ||
                                item.textEn.lowercase().contains(q)
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 18.dp)
                    ) {
                        itemsIndexed(filtered, key = { _, pair -> pair.first }) { _, (origIdx, item) ->
                            val isSelected = (origIdx == selectedIndex)
                            val isItemDone = completedMask?.getOrNull(origIdx) == true
                            val savedCnt = savedCounts?.invoke(origIdx) ?: 0
                            val snippet = (if (isAr) item.textAr else item.textEn)
                                .replace("\n", " ")
                                .trim()
                                .let { if (it.length > 68) it.take(68) + "…" else it }

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    isItemDone -> Color(0xFF10B981).copy(alpha = 0.08f)
                                    else -> MaterialTheme.colorScheme.background
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) extra.gold else extra.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(origIdx) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isItemDone) Color(0xFF059669)
                                        else if (isSelected) MaterialTheme.colorScheme.primary
                                        else extra.warmCardBg,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = if (isItemDone) "✓" else "${origIdx + 1}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (isItemDone || isSelected) Color.White else extra.gold
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isAr) item.titleAr else item.titleEn,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = snippet,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extra.subtleText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = extra.warmCardBg
                                    ) {
                                        Text(
                                            text = if (savedCounts != null) {
                                                if (savedCnt > 0) "$savedCnt" else "×${item.target}"
                                            } else "×${item.target}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = extra.gold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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
}

/**
 * Free Digital Tasbeeh View styled directly with the Deep Emerald Circle + Golden Progress Ring
 * and smooth GPU-only ripple pulse.
 */
@Composable
private fun FreeTasbeehComposeView(
    store: PrefsStore,
    isAr: Boolean,
    onBack: () -> Unit
) {
    val extra = LocalMiqatColors.current
    val context = LocalContext.current
    val allDhikrs = remember { FreeTasbeehData.items150 }
    var selectedPhraseIdx by remember { mutableIntStateOf(store.freeTasbeehPhraseIdx.coerceIn(0, allDhikrs.lastIndex)) }
    var targetMode by remember { mutableIntStateOf(store.freeTasbeehTargetMode) }
    var count by remember { mutableIntStateOf(store.getFreeTasbeehCount(selectedPhraseIdx)) }
    var showDrawer by remember { mutableStateOf(false) }

    val currentItem = allDhikrs[selectedPhraseIdx]
    val quickIndices = remember { listOf(0, 1, 2, 3, 4, 20, 40, 9) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, extra.cardBorder),
                        modifier = Modifier.clickable { onBack() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isAr) "الأذكار" else "Back",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Text(
                        text = if (isAr) "📿 السبحة الحرة" else "📿 Free Tasbeeh",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.dp, extra.gold),
                        modifier = Modifier.clickable { showDrawer = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isAr) "150 ذكراً" else "150",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = extra.warmCardBg,
                        border = BorderStroke(1.2.dp, extra.gold),
                        modifier = Modifier.clickable { showDrawer = true }
                    ) {
                        Text(
                            text = if (isAr) "📋 فتح درج الأذكار (150) ▾" else "📋 Open 150 Dhikr Drawer ▾",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = extra.gold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                    quickIndices.forEach { idx ->
                        val item = allDhikrs[idx]
                        val sel = idx == selectedPhraseIdx
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (sel) extra.gold else extra.cardBorder),
                            modifier = Modifier.clickable {
                                selectedPhraseIdx = idx
                                store.freeTasbeehPhraseIdx = idx
                                count = store.getFreeTasbeehCount(idx)
                            }
                        ) {
                            Text(
                                text = if (isAr) item.titleAr.substringAfter(". ") else item.titleEn.substringAfter(". "),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDrawer = true }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isAr) currentItem.textAr else currentItem.textEn,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 17.sp,
                                lineHeight = 27.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isAr) "ذكر ${selectedPhraseIdx + 1} من 150 • اضغط لتغيير الذكر من الدرج"
                            else "Dhikr ${selectedPhraseIdx + 1} of 150 • Tap to choose from drawer",
                            style = MaterialTheme.typography.labelSmall,
                            color = extra.gold
                        )
                    }
                }
            }

            SwitchableBeadOrCircleTasbeeh(
                store = store,
                isAr = isAr,
                count = count,
                target = if (targetMode > 0) targetMode else 100,
                isOpenTarget = (targetMode == 0),
                topLabel = if (isAr) currentItem.titleAr.substringAfter(". ") else currentItem.titleEn.substringAfter(". "),
                bottomLabel = when (targetMode) {
                    33 -> if (isAr) "الهدف 33" else "Target 33"
                    99 -> if (isAr) "الهدف 99" else "Target 99"
                    else -> if (isAr) "تسبيح مفتوح ∞" else "Open ∞"
                },
                circleSize = 188.dp,
                beadHeight = 166.dp,
                onTap = {
                    val next = count + 1
                    count = if (targetMode > 0 && next > targetMode) 1 else next
                    store.setFreeTasbeehCount(selectedPhraseIdx, count)
                    store.freeTasbeehSavedCount = count
                    store.totalTasbeehCount = store.totalTasbeehCount + 1
                    val todayCnt = store.incrementTodayTasbeehCount()
                    if (todayCnt >= 100 && store.completeDailyMissionOnce("tasbeeh_100", 5)) {
                        Toast.makeText(
                            context,
                            if (isAr) "📿 ما شاء الله! أتممت 100 تسبيحة اليوم (+5 نقاط في طاعتك)"
                            else "📿 100 daily tasbeehs completed! (+5 pts in Ta'atak)",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val targets = listOf(
                        33 to "33",
                        99 to "99",
                        0 to (if (isAr) "مفتوح" else "Open")
                    )
                    targets.forEach { (valTarget, lbl) ->
                        val sel = targetMode == valTarget
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (sel) extra.gold else extra.cardBorder),
                            modifier = Modifier.clickable { targetMode = valTarget; store.freeTasbeehTargetMode = valTarget }
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extra.warmCardBg,
                    border = BorderStroke(1.2.dp, extra.gold.copy(alpha = 0.70f)),
                    modifier = Modifier.clickable {
                        count = 0
                        store.setFreeTasbeehCount(selectedPhraseIdx, 0)
                        store.freeTasbeehSavedCount = 0
                    }
                ) {
                    Text(
                        text = if (isAr) "تصفير العداد" else "Reset",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = extra.gold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        DhikrIndexDrawerOverlay(
            visible = showDrawer,
            isAr = isAr,
            title = if (isAr) "📿 درج السبحة الحرة (150 ذكراً)" else "📿 Free Tasbeeh Drawer (150 Dhikrs)",
            items = allDhikrs,
            selectedIndex = selectedPhraseIdx,
            completedMask = null,
            savedCounts = { idx -> store.getFreeTasbeehCount(idx) },
            onDismiss = { showDrawer = false },
            onSelect = { idx ->
                selectedPhraseIdx = idx
                store.freeTasbeehPhraseIdx = idx
                count = store.getFreeTasbeehCount(idx)
                showDrawer = false
            }
        )
    }
}

/**
 * Ultra-smooth, Zero-Lag Emerald & Gold Circular Tasbeeh Button:
 * - Uses graphicsLayer scale + tap-driven Animatable ripple (NO layout re-measure, NO infinite 60fps CPU burn).
 * - Deep Emerald circular body (#0C5944 -> #06382B) with Golden progress ring (#D4AF37 / #F3E5AB).
 */
@Composable
private fun SmoothEmeraldTasbeehCircle(
    count: Int,
    target: Int,
    topLabel: String,
    bottomLabel: String,
    circleSize: Dp,
    isOpenTarget: Boolean = false,
    onTap: () -> Unit
) {
    val extra = LocalMiqatColors.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val safeTarget = target.coerceAtLeast(1)
    val rawProgress = if (isOpenTarget) {
        ((count % 33).toFloat() / 33f).coerceIn(0f, 1f)
    } else {
        (count.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "tasbeehArc"
    )

    val scaleAnim = remember { Animatable(1f) }
    val rippleAnim = remember { Animatable(1f) }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .size(circleSize)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onTap()
                scope.launch {
                    scaleAnim.snapTo(0.95f)
                    scaleAnim.animateTo(1f, tween(130, easing = FastOutSlowInEasing))
                }
                scope.launch {
                    rippleAnim.snapTo(0f)
                    rippleAnim.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = size.minDimension / 2f
            val ringR = outerR - 8.dp.toPx()
            val strokeW = 7.dp.toPx()

            // Deep Emerald body
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF107157), Color(0xFF0C5944), Color(0xFF06382B)),
                    center = Offset(cx, cy - outerR * 0.22f),
                    radius = outerR * 1.15f
                ),
                radius = ringR - 2.dp.toPx(),
                center = Offset(cx, cy)
            )

            // Tap-triggered golden droplet ripple (only draws during tap animation!)
            val rVal = rippleAnim.value
            if (rVal < 0.99f) {
                drawCircle(
                    color = extra.goldLight.copy(alpha = (1f - rVal) * 0.42f),
                    radius = ringR * (0.35f + 0.65f * rVal),
                    center = Offset(cx, cy),
                    style = Stroke(width = 3.dp.toPx())
                )
            }

            // Base golden track
            val arcTopLeft = Offset(cx - ringR, cy - ringR)
            val arcSize = Size(ringR * 2f, ringR * 2f)
            drawArc(
                color = extra.goldLight.copy(alpha = 0.22f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Active golden progress arc
            if (animatedProgress > 0.001f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color(0xFFB8860B), extra.gold, extra.goldLight, extra.gold)
                    ),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = topLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = extra.goldLight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$count",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = if (circleSize >= 180.dp) 46.sp else 38.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = bottomLabel,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.80f)
            )
        }
    }
}


@Composable
private fun HisnAlMuslimChaptersView(
    isAr: Boolean,
    chapters: List<AdhkarData.HisnChapterDef>,
    onBack: () -> Unit,
    onSelectChapter: (Int) -> Unit
) {
    val extra = LocalMiqatColors.current
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Top Back Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extra.cardBorder),
                modifier = Modifier.clickable { onBack() }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isAr) "الأذكار" else "Back",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = if (isAr) "🛡️ أقسام حصن المسلم" else "🛡️ Hisn Al-Muslim Chapters",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.width(64.dp))
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(extra.headerDark, extra.headerMid)))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column {
                Text(
                    text = if (isAr) "اختر القسم المناسب من حصن المسلم" else "Select a Hisn Al-Muslim Chapter",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = if (isAr) "أذكار اليوم والليلة مقسّمة لأبواب واضحة بالأدلة الصحيحة من السنة"
                    else "Daily Prophetic supplications organized by clear chapters with authentic Hadith proofs",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFF3E5AB)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        var hisnQuery by remember { mutableStateOf("") }
        OutlinedTextField(
            value = hisnQuery,
            onValueChange = { hisnQuery = it },
            singleLine = true,
            placeholder = {
                Text(
                    text = if (isAr) "ابحث في أبواب وأذكار حصن المسلم (${chapters.size} باباً)..." else "Search Hisn Al-Muslim chapters & duas...",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = extra.gold, modifier = Modifier.size(18.dp))
            },
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )
        val filteredChapters = remember(chapters, hisnQuery) {
            val q = hisnQuery.trim().lowercase()
            if (q.isEmpty()) chapters else chapters.filter { ch ->
                ch.titleAr.lowercase().contains(q) ||
                    ch.titleEn.lowercase().contains(q) ||
                    ch.subtitleAr.lowercase().contains(q) ||
                    ch.items.any { it.titleAr.lowercase().contains(q) || it.textAr.lowercase().contains(q) || it.titleEn.lowercase().contains(q) }
            }
        }

        // Chapters List
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (ch in filteredChapters) {
                MiqatSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp,
                    borderColor = extra.gold.copy(alpha = 0.42f),
                    borderWidth = 1.dp,
                    onClick = { onSelectChapter(ch.id) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = ch.emoji, fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) ch.titleAr else ch.titleEn,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isAr) ch.subtitleAr else ch.subtitleEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.subtleText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extra.gold.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, extra.gold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = if (isAr) "${ch.items.size} أذكار" else "${ch.items.size}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
    }
}


@Composable
private fun SwitchableBeadOrCircleTasbeeh(
    store: PrefsStore,
    isAr: Boolean,
    count: Int,
    target: Int,
    isOpenTarget: Boolean,
    topLabel: String,
    bottomLabel: String,
    circleSize: Dp,
    beadHeight: Dp,
    onTap: () -> Unit
) {
    val extra = LocalMiqatColors.current
    var styleMode by remember { mutableIntStateOf(store.tasbeehStyleMode.coerceIn(0, 1)) }
    var beadThemeIdx by remember { mutableIntStateOf(store.selectedBeadTheme.coerceIn(0, 5)) }
    val latestOnTap by rememberUpdatedState(onTap)

    val beadPalette = remember {
        listOf(
            Triple("لؤلؤي", Color(0xFFFFFFFF), Color(0xFFB6ACA0)),
            Triple("ياقوتي", Color(0xFFBAE6FD), Color(0xFF0284C7)),
            Triple("زمردي", Color(0xFFA7F3D0), Color(0xFF059669)),
            Triple("كهرمان", Color(0xFFFEF08A), Color(0xFFD97706)),
            Triple("عقيق", Color(0xFFFECACA), Color(0xFFDC2626)),
            Triple("أونيكس", Color(0xFFA1A1AA), Color(0xFF18181B))
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        // Sleek 2-Mode Toggle: 📿 سبحة خرز (Real Falling Beads) vs ⭕ الدائرة (Button Ring)
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, extra.cardBorder)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val isBeads = (styleMode == 0)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isBeads) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier.clickable {
                        styleMode = 0
                        store.tasbeehStyleMode = 0
                    }
                ) {
                    Text(
                        text = if (isAr) "📿 سبحة خرز" else "📿 Beads",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isBeads) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (!isBeads) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier.clickable {
                        styleMode = 1
                        store.tasbeehStyleMode = 1
                    }
                ) {
                    Text(
                        text = if (isAr) "⭕ الدائرة" else "⭕ Circle",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (!isBeads) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (styleMode == 0) {
            // REAL Interactive Falling-Bead Tasbeeh (BeadTasbeehView — each tap slides a real 3D bead down the cord!)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, extra.gold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(beadHeight)
                ) {
                    AndroidView(
                        factory = { ctx ->
                            BeadTasbeehView(ctx).apply {
                                beadTheme = beadThemeIdx
                                onBeadTapped = { latestOnTap() }
                            }
                        },
                        update = { view ->
                            view.beadTheme = beadThemeIdx
                            view.onBeadTapped = { latestOnTap() }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Crisp live counter badge overlay (top-start)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, extra.gold),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isOpenTarget) "$count" else "$count / $target",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = bottomLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF5D77A)
                            )
                        }
                    }

                    // Subtle tap hint at bottom-end
                    Text(
                        text = if (isAr) "اضغط لسحب حبة 📿" else "Tap to slide bead 📿",
                        style = MaterialTheme.typography.labelSmall,
                        color = extra.subtleText,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 6 Realistic Bead Material Color Chips
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                beadPalette.forEachIndexed { idx, (_, lightCol, darkCol) ->
                    val sel = (idx == beadThemeIdx)
                    Box(
                        modifier = Modifier
                            .size(if (sel) 30.dp else 24.dp)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(lightCol, darkCol)))
                            .border(
                                width = if (sel) 2.2.dp else 1.dp,
                                color = if (sel) extra.gold else extra.cardBorder,
                                shape = CircleShape
                            )
                            .clickable {
                                beadThemeIdx = idx
                                store.selectedBeadTheme = idx
                            }
                    )
                }
            }
        } else {
            // Classic Smooth Emerald & Gold Circular Button Counter
            SmoothEmeraldTasbeehCircle(
                count = count,
                target = target,
                isOpenTarget = isOpenTarget,
                topLabel = topLabel,
                bottomLabel = bottomLabel,
                circleSize = circleSize,
                onTap = onTap
            )
        }
    }
}
