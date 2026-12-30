package com.muslimtimekeeper.app.ui.compose.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.muslimtimekeeper.app.core.MonthlyRewardsViewModel
import com.muslimtimekeeper.app.core.PrefsStore
import com.muslimtimekeeper.app.ui.compose.components.MiqatSurfaceCard
import com.muslimtimekeeper.app.ui.compose.components.miqatSmoothEnter
import com.muslimtimekeeper.app.ui.compose.theme.LocalMiqatColors

private data class ManageHubOption(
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
 * Clean Modern Islamic Minimalist Management Hub Screen (exact visual language of QuranHubComposeScreen):
 * 0 = App Timers & Restrictions (مواقيت التطبيقات)
 * 1 = Network & Data Management (إدارة الشبكة والبيانات)
 * 3 = Children & Monthly Rewards (إدارة الأطفال والجوائز)
 * 2 = App Settings & Safety (إعدادات التطبيق والأمان)
 */
@Composable
fun ManageHubComposeScreen(
    store: PrefsStore,
    onSelectSubTab: (Int) -> Unit
) {
    LaunchedEffect(store) {
        MonthlyRewardsViewModel.bind(store)
    }

    val rewardsState by MonthlyRewardsViewModel.uiState.collectAsState()
    val isAr = store.isArabic
    val extra = LocalMiqatColors.current
    val scrollState = rememberScrollState()

    val rewardsBadgeAr = if (rewardsState.isPendingParentReview) {
        "🔔 بانتظار المراجعة • ${rewardsState.totalPoints}/40"
    } else {
        "${rewardsState.totalPoints} / ${rewardsState.targetPoints} نقطة"
    }
    val rewardsBadgeEn = if (rewardsState.isPendingParentReview) {
        "🔔 Pending Review • ${rewardsState.totalPoints}/40"
    } else {
        "${rewardsState.totalPoints} / ${rewardsState.targetPoints} pts"
    }

    val options = listOf(
        ManageHubOption(
            subTabId = 0,
            emoji = "📱",
            titleAr = "مواقيت التطبيقات",
            titleEn = "App Timers & Limits",
            descAr = "تحكم في أوقات استخدام التطبيقات والألعاب وحدود الشاشة اليومية بكل دقة",
            descEn = "Control app usage timers, screen limits, and daily restrictions",
            badgeAr = "إدارة التطبيقات",
            badgeEn = "Apps Control",
            featured = true
        ),
        ManageHubOption(
            subTabId = 1,
            emoji = "📶",
            titleAr = "إدارة الشبكة والبيانات",
            titleEn = "Network & Data Quota",
            descAr = "مراقبة استهلاك الإنترنت وتحديد حصص البيانات اليومية وقطع الإنترنت تلقائياً",
            descEn = "Monitor internet usage, set daily/monthly data quotas, and auto cut-off",
            badgeAr = "إدارة الشبكة",
            badgeEn = "Network"
        ),
        ManageHubOption(
            subTabId = 3,
            emoji = "🎁",
            titleAr = "إدارة الأطفال والجوائز",
            titleEn = "Children & Monthly Rewards",
            descAr = "متابعة جدول الأبناء ونقاط الجوائز الشهرية (40 نقطة) والهدية السرية ولوحة ولي الأمر",
            descEn = "Track child schedule tasks, monthly 40-point rewards, secret gift & parent dashboard",
            badgeAr = rewardsBadgeAr,
            badgeEn = rewardsBadgeEn
        ),
        ManageHubOption(
            subTabId = 2,
            emoji = "⚙️",
            titleAr = "إعدادات التطبيق والأمان",
            titleEn = "App Settings & Safety",
            descAr = "إعدادات المظهر والأذان والحماية والنسخ الاحتياطي والتحكم الكامل بالتطبيق",
            descEn = "Theme, Adhan, safety locks, backup settings, and full app configuration",
            badgeAr = "الإعدادات والأمان",
            badgeEn = "Settings"
        )
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Header Card matching QuranHubComposeScreen
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(horizontal = 18.dp, vertical = 18.dp)
                .miqatSmoothEnter(delayMs = 0L)
        ) {
            Column {
                Text(
                    text = if (isAr) "✦ الإدارة والتحكم الأسري" else "✦ Management & Family Control",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isAr) {
                        "اختر القسم المناسب لمواقيت التطبيقات أو الشبكة أو جوائز الأطفال أو الإعدادات"
                    } else {
                        "Choose the section for app timers, network, children rewards, or app settings"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.subtleText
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
                        Text(
                            text = if (isAr) opt.titleAr else opt.titleEn,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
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
