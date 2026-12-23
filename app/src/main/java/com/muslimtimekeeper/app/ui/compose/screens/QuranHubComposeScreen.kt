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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.components.miqatSmoothEnter
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors

private data class QuranHubOption(
    val subTabId: Int,
    val emoji: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val badgeAr: String,
    val badgeEn: String,
    val featured: Boolean = false
)

/**
 * Clean Modern Islamic Minimalist Quran Hub Screen (matching the Adhkar Hub UX):
 * User chooses between Madinah Mushaf, Smart Memorization, Sahih Hadith, or Khatmah Plan,
 * and can return to this Hub cleanly at any time.
 */
@Composable
fun QuranHubComposeScreen(
    store: PrefsStore,
    onSelectSubTab: (Int) -> Unit // 0=Mushaf, 2=Memorization, 3=Hadith, 1=Khatmah
) {
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current
    val scrollState = rememberScrollState()

    val options = buildList {
        add(
            QuranHubOption(
                subTabId = 0,
                emoji = "📖",
                titleAr = "مصحف المدينة المنورة",
                titleEn = "Madinah Mushaf",
                descAr = "القراءة بالرسم العثماني (604 صفحة) مع الاستماع الصوتي والتفسير والانتقال السريع",
                descEn = "604-page authentic Uthmanic Mushaf with audio recitation & tafsir",
                badgeAr = "صفحة ${store.lastMushafPage.coerceIn(1, 604)}",
                badgeEn = "Page ${store.lastMushafPage.coerceIn(1, 604)}",
                featured = true
            )
        )
        add(
            QuranHubOption(
                subTabId = 2,
                emoji = "🎙️",
                titleAr = "نظام الحفظ الذكي والتسميع",
                titleEn = "Smart Quran Memorization",
                descAr = "احفظ الآيات بكتابة رقم الآية مباشرة مع التكرار الصوتي والتسميع التفاعلي",
                descEn = "Memorize verses by exact Ayah range with audio repeat & testing",
                badgeAr = "تحفيظ وتسميع",
                badgeEn = "Memorize"
            )
        )
        if (store.khatmahSystemEnabled) {
            val khBadgeAr = if (store.khatmahActive) "ختمة نشطة ✅" else "ابدأ ختمتك"
            val khBadgeEn = if (store.khatmahActive) "Active ✅" else "Start Plan"
            add(
                QuranHubOption(
                    subTabId = 1,
                    emoji = "📅",
                    titleAr = "الختمات والورد اليومي",
                    titleEn = "Quran Khatmah Plans",
                    descAr = "خطط لختم القرآن الكريم بحساب دقيق لعدد الصفحات اليومية ونقاط الطاعة",
                    descEn = "Track your daily Quran completion plan & earn obedience points",
                    badgeAr = khBadgeAr,
                    badgeEn = khBadgeEn
                )
            )
        }
        add(
            QuranHubOption(
                subTabId = 3,
                emoji = "📜",
                titleAr = "الأحاديث النبوية الصحيحة",
                titleEn = "Sahih Hadith Library",
                descAr = "موسوعة الأحاديث الصحيحة من البخاري ومسلم ورياض الصالحين مع البحث الفوري",
                descEn = "Authentic Hadith collections from Bukhari & Muslim with search",
                badgeAr = "صحيح وموثّق",
                badgeEn = "Verified"
            )
        )
    }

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
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            Column {
                Text(
                    text = if (isAr) "✦ القرآن الكريم والعلوم الشرعية" else "✦ Holy Quran & Hadith",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isAr) "اختر القسم المناسب للقراءة أو الحفظ أو متابعة ختمتك بكل تركيز"
                    else "Choose Mushaf reading, memorization, Khatmah, or Sahih Hadith",
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.goldLight
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        options.forEachIndexed { idx, opt ->
            MiqatSurfaceCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
                    .miqatSmoothEnter(delayMs = (idx + 1) * 65L),
                onClick = { onSelectSubTab(opt.subTabId) },
                cornerRadius = 22.dp,
                containerColor = if (opt.featured) extra.warmCardBg else MaterialTheme.colorScheme.surface,
                borderColor = if (opt.featured) extra.gold.copy(alpha = 0.75f) else extra.cardBorder,
                borderWidth = if (opt.featured) 1.4.dp else 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                if (opt.featured) MaterialTheme.colorScheme.primary
                                else extra.pillIndicator
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = opt.emoji, fontSize = 25.sp)
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isAr) opt.titleAr else opt.titleEn,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isAr) opt.descAr else opt.descEn,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = extra.subtleText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = extra.gold.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, extra.gold.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = if (isAr) opt.badgeAr else opt.badgeEn,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = extra.gold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = extra.gold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
