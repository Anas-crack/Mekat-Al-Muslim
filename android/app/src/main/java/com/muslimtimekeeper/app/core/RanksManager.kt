package com.muslimtimekeeper.app.core

import android.content.Context

data class BadgeDef(
    val level: Int,
    val indexInLevel: Int,    // 1..4
    val requiredInLevel: Int, // 225, 500, 725, 1000
    val requiredTotal: Int,   // Cumulative: L1=225..1000, L2=1225..2000, L3=2225..3000...
    val titleAr: String,
    val titleEn: String,
    val reqAr: String,
    val reqEn: String,
    val drawableName: String
)

data class LevelDef(
    val level: Int,
    val nameAr: String,
    val nameEn: String,
    val badges: List<BadgeDef>
)

object RanksManager {
    const val MAX_LEVEL = 10
    const val POINTS_PER_LEVEL = 1000
    val BADGE_THRESHOLDS = listOf(225, 500, 725, 1000)

    val levels: List<LevelDef> = listOf(
        LevelDef(
            1, "البداية والانطلاق", "Beginning & Launch",
            listOf(
                BadgeDef(1, 1, 225, 225, "وسام الخطوة الأولى", "First Step Medallion", "اجمع 225 نقطة طاعة من الصلوات والأذكار", "Earn 225 obedience points", "badge_l1_1"),
                BadgeDef(1, 2, 500, 500, "وسام فاتحة الكتاب", "Al-Fatiha Shield", "اجمع 500 نقطة بالمداومة على الورد اليومي", "Earn 500 obedience points", "badge_l1_2"),
                BadgeDef(1, 3, 725, 725, "وسام لسان رطب", "Moist Tongue Shield", "اجمع 725 نقطة بالذكر والتسبيح المستمر", "Earn 725 obedience points", "badge_l1_3"),
                BadgeDef(1, 4, 1000, 1000, "وسام العزم الجديد", "New Resolve Shield", "أكمل 1000 نقطة لختم المستوى الأول", "Reach 1000 points to complete Level 1", "badge_l1_4")
            )
        ),
        LevelDef(
            2, "التأسيس وبناء العادة", "Foundation & Habit Building",
            listOf(
                BadgeDef(2, 1, 225, 1225, "وسام محافظ على الفروض", "Guardian of Prayers", "اجمع 1225 نقطة بالمحافظة على الصلوات الخمس", "Reach 1225 total obedience points", "badge_l2_1"),
                BadgeDef(2, 2, 500, 1500, "وسام رفيق الآيات", "Companion of Verses", "اجمع 1500 نقطة بالمداومة على تلاوة القرآن", "Reach 1500 total obedience points", "badge_l2_2"),
                BadgeDef(2, 3, 725, 1725, "وسام حصن المسلم", "Fortress of the Muslim", "اجمع 1725 نقطة بالتحصن بالأذكار والأدعية", "Reach 1725 total obedience points", "badge_l2_3"),
                BadgeDef(2, 4, 1000, 2000, "وسام السلسلة الأولى", "First Streak Shield", "أكمل 2000 نقطة لختم المستوى الثاني", "Reach 2000 points to complete Level 2", "badge_l2_4")
            )
        ),
        LevelDef(
            3, "الثبات والمداومة", "Steadfastness & Consistency",
            listOf(
                BadgeDef(3, 1, 225, 2225, "وسام مبكر إلى الصلاة", "Early to Prayer", "اجمع 2225 نقطة بالتبكير إلى الصلوات", "Reach 2225 total obedience points", "badge_l3_1"),
                BadgeDef(3, 2, 500, 2500, "وسام تالي بالليل", "Night Reciter", "اجمع 2500 نقطة بتلاوة القرآن في جوف الليل", "Reach 2500 total obedience points", "badge_l3_2"),
                BadgeDef(3, 3, 725, 2725, "وسام المسبح بحمده", "Constant Glorifier", "اجمع 2725 نقطة بالمداومة على التسبيح والحمد", "Reach 2725 total obedience points", "badge_l3_3"),
                BadgeDef(3, 4, 1000, 3000, "وسام خطى ثابتة", "Steadfast Steps", "أكمل 3000 نقطة لختم المستوى الثالث", "Reach 3000 points to complete Level 3", "badge_l3_4")
            )
        ),
        LevelDef(
            4, "الهمة العالية", "High Aspiration",
            listOf(
                BadgeDef(4, 1, 225, 3225, "وسام فجر الصادقين", "Dawn of the Truthful", "اجمع 3225 نقطة بالمحافظة على الفجر والصلوات", "Reach 3225 total obedience points", "badge_l4_1"),
                BadgeDef(4, 2, 500, 3500, "وسام نور الصدور", "Light of Hearts", "اجمع 3500 نقطة بالخشوع والتدبر والطاعة", "Reach 3500 total obedience points", "badge_l4_2"),
                BadgeDef(4, 3, 725, 3725, "وسام الذاكرين كثيراً", "Abundant Rememberers", "اجمع 3725 نقطة بكثرة الذكر وتلاوة القرآن", "Reach 3725 total obedience points", "badge_l4_3"),
                BadgeDef(4, 4, 1000, 4000, "وسام درع الإرادة", "Shield of Willpower", "أكمل 4000 نقطة لختم المستوى الرابع", "Reach 4000 points to complete Level 4", "badge_l4_4")
            )
        ),
        LevelDef(
            5, "الإتقان والارتقاء", "Excellence & Elevation",
            listOf(
                BadgeDef(5, 1, 225, 4225, "وسام عماد الدين", "Pillar of Faith", "اجمع 4225 نقطة بإتقان الصلاة والعبادات", "Reach 4225 total obedience points", "badge_l5_1"),
                BadgeDef(5, 2, 500, 4500, "وسام صاحب السورتين", "Companion of the Two Surahs", "اجمع 4500 نقطة بالمداومة على القرآن الكريم", "Reach 4500 total obedience points", "badge_l5_2"),
                BadgeDef(5, 3, 725, 4725, "وسام المستغفرين بالأسحار", "Seekers of Forgiveness at Dawn", "اجمع 4725 نقطة بالاستغفار والقيام في الأسحار", "Reach 4725 total obedience points", "badge_l5_3"),
                BadgeDef(5, 4, 1000, 5000, "وسام نجم الشهر", "Star of the Month", "أكمل 5000 نقطة لختم المستوى الخامس", "Reach 5000 points to complete Level 5", "badge_l5_4")
            )
        ),
        LevelDef(
            6, "التنافس في الخيرات", "Competing in Good Deeds",
            listOf(
                BadgeDef(6, 1, 225, 5225, "وسام الرواتب والسنن", "Sunnah Prayers Shield", "اجمع 5225 نقطة بالمحافظة على السنن الرواتب", "Reach 5225 total obedience points", "badge_l6_1"),
                BadgeDef(6, 2, 500, 5500, "وسام نصف الطريق", "Halfway Milestone", "اجمع 5500 نقطة بالثبات على تلاوة القرآن", "Reach 5500 total obedience points", "badge_l6_2"),
                BadgeDef(6, 3, 725, 5725, "وسام جلاء القلوب", "Polisher of Hearts", "اجمع 5725 نقطة بمداومة الذكر والتسبيح", "Reach 5725 total obedience points", "badge_l6_3"),
                BadgeDef(6, 4, 1000, 6000, "وسام المعرفي المثابر", "Persevering Seeker", "أكمل 6000 نقطة لختم المستوى السادس", "Reach 6000 points to complete Level 6", "badge_l6_4")
            )
        ),
        LevelDef(
            7, "أهل القرآن والقيام", "People of Quran & Night Prayer",
            listOf(
                BadgeDef(7, 1, 225, 6225, "وسام قيام الليل", "Night Prayer Shield", "اجمع 6225 نقطة بقيام الليل والمناجاة", "Reach 6225 total obedience points", "badge_l7_1"),
                BadgeDef(7, 2, 500, 6500, "وسام الختمة الأولى", "First Khatmah Shield", "اجمع 6500 نقطة بالاجتهاد في ختم القرآن", "Reach 6500 total obedience points", "badge_l7_2"),
                BadgeDef(7, 3, 725, 6725, "وسام الذكر المطلق", "Unceasing Dhikr Shield", "اجمع 6725 نقطة بكثرة الذكر في كل حال", "Reach 6725 total obedience points", "badge_l7_3"),
                BadgeDef(7, 4, 1000, 7000, "وسام صانع الأثر", "Impact Maker Shield", "أكمل 7000 نقطة لختم المستوى السابع", "Reach 7000 points to complete Level 7", "badge_l7_4")
            )
        ),
        LevelDef(
            8, "صفوة المداومين", "Elite of Consistency",
            listOf(
                BadgeDef(8, 1, 225, 7225, "وسام قلب معلق بالمساجد", "Heart Attached to Mosques", "اجمع 7225 نقطة بالمحافظة الدائمة على الصلاة", "Reach 7225 total obedience points", "badge_l8_1"),
                BadgeDef(8, 2, 500, 7500, "وسام الماهر بالقرآن", "Master of the Quran", "اجمع 7500 نقطة بالارتقاء في تلاوة القرآن", "Reach 7500 total obedience points", "badge_l8_2"),
                BadgeDef(8, 3, 725, 7725, "وسام حارس الأوقات", "Guardian of Time", "اجمع 7725 نقطة بحفظ الأوقات والطاعات", "Reach 7725 total obedience points", "badge_l8_3"),
                BadgeDef(8, 4, 1000, 8000, "وسام قدوة التطبيق", "Role Model Shield", "أكمل 8000 نقطة لختم المستوى الثامن", "Reach 8000 points to complete Level 8", "badge_l8_4")
            )
        ),
        LevelDef(
            9, "قمم الطاعات", "Summits of Obedience",
            listOf(
                BadgeDef(9, 1, 225, 8225, "وسام البردين", "Guardian of Fajr & Asr", "اجمع 8225 نقطة بالمحافظة على البردين والصلوات", "Reach 8225 total obedience points", "badge_l9_1"),
                BadgeDef(9, 2, 500, 8500, "وسام سفير القرآن", "Ambassador of the Quran", "اجمع 8500 نقطة بالصحبة الدائمة لكتاب الله", "Reach 8500 total obedience points", "badge_l9_2"),
                BadgeDef(9, 3, 725, 8725, "وسام ذاكر في كل حين", "Rememberer at Every Moment", "اجمع 8725 نقطة بذكر الله على كل حال", "Reach 8725 total obedience points", "badge_l9_3"),
                BadgeDef(9, 4, 1000, 9000, "وسام نصف العام", "Half-Year Devotion Shield", "أكمل 9000 نقطة لختم المستوى التاسع", "Reach 9000 points to complete Level 9", "badge_l9_4")
            )
        ),
        LevelDef(
            10, "التاج والريادة", "Crown & Leadership",
            listOf(
                BadgeDef(10, 1, 225, 9225, "وسام قرة العين", "Coolness of the Eyes", "اجمع 9225 نقطة بجعل الصلاة قرة عينك", "Reach 9225 total obedience points", "badge_l10_1"),
                BadgeDef(10, 2, 500, 9500, "وسام صاحب التاج", "Bearer of the Crown", "اجمع 9500 نقطة بصحبة القرآن الكريم والعمل به", "Reach 9500 total obedience points", "badge_l10_2"),
                BadgeDef(10, 3, 725, 9725, "وسام الذاكر المستدام", "Perpetual Rememberer", "اجمع 9725 نقطة بمداومة الذكر والتسبيح المستدام", "Reach 9725 total obedience points", "badge_l10_3"),
                BadgeDef(10, 4, 1000, 10000, "وسام العام الذهبي", "Golden Year Legend", "أكمل 10000 نقطة لتحقيق القمة وختم جميع المستويات العشرة!", "Reach 10000 points — Master of all 10 levels!", "badge_l10_4")
            )
        )
    )

    private fun buildDefaultBadges(lvl: Int, namesAr: List<String>): List<BadgeDef> {
        val base = (lvl - 1) * POINTS_PER_LEVEL
        val fallbackDrawables = listOf("badge_l9_1", "badge_l9_2", "badge_l9_3", "badge_l9_4")
        return BADGE_THRESHOLDS.mapIndexed { idx, req ->
            val n = idx + 1
            val cum = base + req
            BadgeDef(
                level = lvl,
                indexInLevel = n,
                requiredInLevel = req,
                requiredTotal = cum,
                titleAr = namesAr.getOrElse(idx) { "وسام $n" },
                titleEn = "Level $lvl Badge $n",
                reqAr = "اجمع $cum نقطة طاعة إجمالية",
                reqEn = "Reach $cum total points",
                drawableName = fallbackDrawables[idx]
            )
        }
    }

    /**
     * Level Progression Rule:
     * User stays in current level until unlocking the FIRST badge of the next level (1225, 2225, 3225, 4225...).
     */
    fun getCurrentLevel(totalPoints: Int): Int {
        val pts = totalPoints.coerceAtLeast(0)
        if (pts < 1225) return 1
        return (((pts - 225) / POINTS_PER_LEVEL) + 1).coerceIn(1, MAX_LEVEL)
    }

    fun getLevelStartPoints(level: Int): Int {
        val l = level.coerceIn(1, MAX_LEVEL)
        return if (l == 1) 0 else (l - 1) * POINTS_PER_LEVEL + 225
    }

    fun getLevelEndPoints(level: Int): Int {
        val l = level.coerceIn(1, MAX_LEVEL)
        return if (l >= MAX_LEVEL) MAX_LEVEL * POINTS_PER_LEVEL else l * POINTS_PER_LEVEL + 225
    }

    fun getPointsInCurrentLevel(totalPoints: Int): Int {
        val pts = totalPoints.coerceAtLeast(0)
        if (pts >= MAX_LEVEL * POINTS_PER_LEVEL) return POINTS_PER_LEVEL
        return pts % POINTS_PER_LEVEL
    }

    fun getCurrentLevelDef(totalPoints: Int): LevelDef {
        val lvl = getCurrentLevel(totalPoints)
        return levels[lvl - 1]
    }

    fun getActiveBadge(totalPoints: Int): BadgeDef {
        val pts = totalPoints.coerceAtLeast(0)
        val allBadges = levels.flatMap { it.badges }
        return allBadges.lastOrNull { pts >= it.requiredTotal } ?: levels.first().badges.first()
    }

    fun getNextTotalThreshold(totalPoints: Int): Int {
        val pts = totalPoints.coerceAtLeast(0)
        val allThresholds = levels.flatMap { it.badges }.map { it.requiredTotal }
        return allThresholds.firstOrNull { it > pts } ?: (MAX_LEVEL * POINTS_PER_LEVEL)
    }

    fun getNextThreshold(totalPoints: Int): Int = getNextTotalThreshold(totalPoints)

    fun isLevelUnlocked(level: Int, totalPoints: Int): Boolean {
        return level <= getCurrentLevel(totalPoints)
    }

    fun getDrawableResId(context: Context, drawableName: String): Int {
        val resId = context.resources.getIdentifier(drawableName, "drawable", context.packageName)
        return if (resId != 0) resId else context.resources.getIdentifier("badge_l1_1", "drawable", context.packageName)
    }

    // === Ramadan Legendary / Grand Master Levels (5 Levels x 2000 pts = 10,000 pts -> 30-day Ramadan Economy!) ===
    const val RAMADAN_GM_POINTS_PER_LEVEL = 2000
    val RAMADAN_GM_THRESHOLDS = listOf(500, 1000, 1500, 2000)

    val ramadanGrandMasterLevels: List<LevelDef> = listOf(
        LevelDef(
            1, "جراند ماستر 1: هلال الخير", "Grand Master 1: Crescent of Good",
            listOf(
                BadgeDef(1, 1, 500, 500, "درع نية الصيام", "Fasting Intention Shield", "اجمع 500 نقطة رمضانية مع بداية الشهر الكريم", "Earn 500 Ramadan points", "badge_gm1_1"),
                BadgeDef(1, 2, 1000, 1000, "درع سحور البركة", "Blessed Suhoor Shield", "اجمع 1000 نقطة رمضانية بالمحافظة على السحور والفجر", "Earn 1000 Ramadan points", "badge_gm1_2"),
                BadgeDef(1, 3, 1500, 1500, "درع أول تراويح", "First Taraweeh Shield", "اجمع 1500 نقطة رمضانية بصلاة التراويح والذكر", "Earn 1500 Ramadan points", "badge_gm1_3"),
                BadgeDef(1, 4, 2000, 2000, "درع فرحة الإفطار", "Joy of Iftar Shield", "أكمل 2000 نقطة رمضانية لختم جراند ماستر 1", "Reach 2000 Ramadan points", "badge_gm1_4")
            )
        ),
        LevelDef(
            2, "جراند ماستر 2: نفحات الرحمة", "Grand Master 2: Breezes of Mercy",
            listOf(
                BadgeDef(2, 1, 500, 2500, "درع صائم محتسب", "Devoted Faster Shield", "اجمع 2500 نقطة رمضانية بالصيام والاحتساب", "Reach 2500 Ramadan points", "badge_gm2_1"),
                BadgeDef(2, 2, 1000, 3000, "درع ختمة رمضان الأولى", "First Ramadan Khatmah Shield", "اجمع 3000 نقطة رمضانية بتقدمك في الختمة", "Reach 3000 Ramadan points", "badge_gm2_2"),
                BadgeDef(2, 3, 1500, 3500, "درع دعوة لا تُرد", "Unanswered-Not Dua Shield", "اجمع 3500 نقطة رمضانية بالدعاء عند الإفطار", "Reach 3500 Ramadan points", "badge_gm2_3"),
                BadgeDef(2, 4, 2000, 4000, "درع كرم الصائمين", "Generosity Shield", "أكمل 4000 نقطة رمضانية لختم جراند ماستر 2", "Reach 4000 Ramadan points", "badge_gm2_4")
            )
        ),
        LevelDef(
            3, "جراند ماستر 3: نسائم المغفرة", "Grand Master 3: Breezes of Forgiveness",
            listOf(
                BadgeDef(3, 1, 500, 4500, "درع قيام التراويح الكامل", "Full Taraweeh Shield", "اجمع 4500 نقطة رمضانية بالمداومة على التراويح", "Reach 4500 Ramadan pts", "badge_gm3_1"),
                BadgeDef(3, 2, 1000, 5000, "درع في رحاب القرآن", "In the Shade of Quran", "اجمع 5000 نقطة رمضانية بتلاوة القرآن وتدبره", "Reach 5000 Ramadan pts", "badge_gm3_2"),
                BadgeDef(3, 3, 1500, 5500, "درع لسان صائم", "Fasting Tongue Shield", "اجمع 5500 نقطة رمضانية بحفظ اللسان وكثرة الذكر", "Reach 5500 Ramadan pts", "badge_gm3_3"),
                BadgeDef(3, 4, 2000, 6000, "درع همة منتصف الشهر", "Mid-Ramadan Resolve", "أكمل 6000 نقطة رمضانية لختم جراند ماستر 3", "Reach 6000 Ramadan pts", "badge_gm3_4")
            )
        ),
        LevelDef(
            4, "جراند ماستر 4: عتقاء النار", "Grand Master 4: Freed from Fire",
            listOf(
                BadgeDef(4, 1, 500, 6500, "درع إحياء الليالي الوترية", "Odd Nights Revival Shield", "اجمع 6500 نقطة رمضانية بإحياء الليالي الوترية", "Reach 6500 Ramadan pts", "badge_gm4_1"),
                BadgeDef(4, 2, 1000, 7000, "درع معتكف القلب", "Devoted Heart Shield", "اجمع 7000 نقطة رمضانية بالخشوع والاعتكاف", "Reach 7000 Ramadan pts", "badge_gm4_2"),
                BadgeDef(4, 3, 1500, 7500, "درع ختمة العشر الأواخر", "Last Ten Nights Khatmah", "اجمع 7500 نقطة رمضانية بختم القرآن في العشر الأواخر", "Reach 7500 Ramadan pts", "badge_gm4_3"),
                BadgeDef(4, 4, 2000, 8000, "درع التهجد الخاشع", "Humble Tahajjud Shield", "أكمل 8000 نقطة رمضانية لختم جراند ماستر 4", "Reach 8000 Ramadan pts", "badge_gm4_4")
            )
        ),
        LevelDef(
            5, "جراند ماستر 5: ليلة القدر", "Grand Master 5: Laylatul Qadr",
            listOf(
                BadgeDef(5, 1, 500, 8500, "درع مدرك ليلة القدر", "Laylatul Qadr Attainer", "اجمع 8500 نقطة رمضانية بإحياء ليلة القدر", "Reach 8500 Ramadan pts", "badge_gm5_1"),
                BadgeDef(5, 2, 1000, 9000, "درع سلطان التراويح والتهجد", "Master of Taraweeh & Tahajjud", "اجمع 9000 نقطة رمضانية بالقيام والتهجد", "Reach 9000 Ramadan pts", "badge_gm5_2"),
                BadgeDef(5, 3, 1500, 9500, "درع تاج الختمات الرمضانية", "Crown of Ramadan Khatmahs", "اجمع 9500 نقطة رمضانية بختمات القرآن في رمضان", "Reach 9500 Ramadan pts", "badge_gm5_3"),
                BadgeDef(5, 4, 2000, 10000, "درع فرحة العيد والقبول", "Joy of Eid & Acceptance", "أكمل 10000 نقطة رمضانية لختم جراند ماستر 5 الأسطوري!", "Reach 10000 Ramadan pts — Grand Master Legend!", "badge_gm5_4")
            )
        )
    )

    fun getCurrentRamadanGmLevel(gmPts: Int): Int {
        val pts = gmPts.coerceAtLeast(0)
        if (pts < 2500) return 1
        return (((pts - 500) / RAMADAN_GM_POINTS_PER_LEVEL) + 1).coerceIn(1, 5)
    }


    fun getEffectiveRamadanGmPoints(obediencePoints: Int, ramadanGmPoints: Int): Int {
        return maxOf(ramadanGmPoints, (obediencePoints - 10000).coerceAtLeast(0))
    }

    fun getActiveRamadanGmBadge(gmPts: Int): BadgeDef {
        val pts = gmPts.coerceAtLeast(0)
        val allGmBadges = ramadanGrandMasterLevels.flatMap { it.badges }
        return allGmBadges.lastOrNull { pts >= it.requiredTotal } ?: ramadanGrandMasterLevels.first().badges.first()
    }
}
