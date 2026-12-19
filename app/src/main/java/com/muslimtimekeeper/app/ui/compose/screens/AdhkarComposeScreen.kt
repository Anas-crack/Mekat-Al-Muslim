package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.AdhkarData
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.core.TasbeehItem
import com.muslimtimekeeper.app.ui.compose.components.GoldenDropletCounterButton
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors

data class AdhkarTabDef(
    val id: Int,
    val labelAr: String,
    val labelEn: String,
    val items: List<TasbeehItem>
)

@Composable
fun AdhkarComposeScreen(
    store: PrefsStore,
    initialTabId: Int = 0,
    onOpenSpecialSection: (Int) -> Unit // 8=Ta'atak, 9=FreeTasbeeh, 10=Dua, 11=Hadith, 12=OnThisDay, 13=Badges
) {
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current

    val tabs = remember {
        listOf(
            AdhkarTabDef(0, "🌅 الصباح", "🌅 Morning", AdhkarData.morningAdhkar),
            AdhkarTabDef(1, "🌆 المساء", "🌆 Evening", AdhkarData.eveningAdhkar),
            AdhkarTabDef(2, "🕌 بعد الصلاة", "🕌 Post-Prayer", AdhkarData.postPrayerAdhkarTasbeeh),
            AdhkarTabDef(3, "🌙 النوم", "🌙 Sleep", AdhkarData.sleepAdhkar),
            AdhkarTabDef(4, "☀️ الاستيقاظ", "☀️ Waking", AdhkarData.wakingAdhkar),
            AdhkarTabDef(5, "🛡️ حصن المسلم", "🛡️ Hisn", AdhkarData.hisnSimpleAdhkar),
            AdhkarTabDef(6, "💚 الصلاة على النبي", "💚 Salawat", AdhkarData.salawatWird)
        )
    }

    var selectedTabId by remember { mutableIntStateOf(initialTabId.coerceIn(0, tabs.lastIndex)) }
    val activeTab = tabs[selectedTabId]

    // Track per-tab per-item tap counts cleanly
    val countsMap = remember { mutableStateMapOf<String, Int>() }
    val completedInTab = activeTab.items.indices.count { idx ->
        (countsMap["${activeTab.id}_$idx"] ?: 0) >= activeTab.items[idx].target
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // 1. Top Quick-Access Strip for Special Tools (Free Tasbeeh, Hadith Library, Dua, Ta'atak, On This Day, Badges)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val specialTools = listOf(
                9 to (if (isAr) "📿 السبحة الحرة" else "📿 Free Tasbeeh"),
                11 to (if (isAr) "📚 البخاري ومسلم" else "📚 Hadith"),
                10 to (if (isAr) "🤲 الدعاء" else "🤲 Duas"),
                8 to (if (isAr) "⭐ طاعتك" else "⭐ Ta'atak"),
                12 to (if (isAr) "📜 حدث اليوم" else "📜 History"),
                13 to (if (isAr) "🏆 الأوسمة" else "🏆 Badges")
            )
            specialTools.forEach { (catId, label) ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = extra.warmCardBg,
                    border = BorderStroke(1.dp, extra.gold.copy(alpha = 0.55f)),
                    modifier = Modifier.clickable { onOpenSpecialSection(catId) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }

        // 2. Material 3 Chip Tabs for Adhkar Categories
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { tab ->
                val selected = tab.id == selectedTabId
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (selected) 1.4.dp else 1.dp,
                        color = if (selected) extra.gold else extra.cardBorder
                    ),
                    modifier = Modifier.clickable { selectedTabId = tab.id }
                ) {
                    Text(
                        text = if (isAr) tab.labelAr else tab.labelEn,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // 3. Progress Summary Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isAr) "اكتمل $completedInTab من ${activeTab.items.size} ذكراً"
                else "Completed $completedInTab of ${activeTab.items.size}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = if (isAr) "🔄 تصفير القسم" else "🔄 Reset",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = extra.gold,
                modifier = Modifier.clickable {
                    activeTab.items.indices.forEach { idx ->
                        countsMap.remove("${activeTab.id}_$idx")
                    }
                }
            )
        }

        // 4. Individual Adhkar Cards with Golden Droplet Circular Counter + Haptic Feedback
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(activeTab.items) { idx, item ->
                val key = "${activeTab.id}_$idx"
                val cur = countsMap[key] ?: 0
                val done = cur >= item.target

                MiqatSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp,
                    containerColor = if (done) extra.pillIndicator else MaterialTheme.colorScheme.surface,
                    borderColor = if (done) extra.gold else extra.cardBorder,
                    borderWidth = if (done) 1.4.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isAr) item.textAr else item.textEn,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.5.sp,
                                    lineHeight = 26.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            val fadl = if (isAr) item.fadlAr else item.fadlEn
                            if (fadl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "✦ $fadl",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.subtleText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        GoldenDropletCounterButton(
                            currentCount = cur,
                            targetCount = item.target,
                            onTap = {
                                if (cur < item.target) {
                                    countsMap[key] = cur + 1
                                    store.totalTasbeehCount = store.totalTasbeehCount + 1
                                    if (cur + 1 == item.target) {
                                        store.addObediencePoints(2)
                                    }
                                }
                            }
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
