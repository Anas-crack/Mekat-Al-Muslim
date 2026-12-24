package com.muslimtimekeeper.app.core

import java.util.Calendar

data class SmartDayPlanSummary(
    val dayDow: Int,
    val targetDayDow: Int,
    val lessonMinutesToday: Int,
    val prayerMinutesToday: Int,
    val eveningFreeMinutes: Int,
    val todayLessons: List<String>,
    val targetStudySubjects: List<String>,
    val plannedStudyMinutes: Int,
    val isExamDoubled: Boolean,
    val isSameDayMode: Boolean,
    val generatedCount: Int
)

object SmartStudyScheduler {

    const val SMART_PREFIX = "smart_study_"

    private val ALL_DAYS = listOf(
        Calendar.SATURDAY,
        Calendar.SUNDAY,
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY,
        Calendar.FRIDAY
    )

    private val NON_STUDY_KEYWORDS = listOf(
        "نوم", "استيقاظ", "فطار", "غداء", "عشاء", "أكل", "طعام",
        "ركوب", "مواصلات", "ذهاب", "رجوع", "جيم", "نادي", "لعب", "راحة", "استراحة",
        "sleep", "wake", "breakfast", "lunch", "dinner", "gym", "rest", "break"
    )

    fun nextDayOfWeek(dow: Int): Int {
        val idx = ALL_DAYS.indexOf(dow)
        if (idx < 0) return Calendar.SUNDAY
        return ALL_DAYS[(idx + 1) % ALL_DAYS.size]
    }

    fun arabicDayName(dow: Int): String = when (dow) {
        Calendar.SATURDAY -> "السبت"
        Calendar.SUNDAY -> "الأحد"
        Calendar.MONDAY -> "الاثنين"
        Calendar.TUESDAY -> "الثلاثاء"
        Calendar.WEDNESDAY -> "الأربعاء"
        Calendar.THURSDAY -> "الخميس"
        Calendar.FRIDAY -> "الجمعة"
        else -> "الغد"
    }

    fun englishDayName(dow: Int): String = when (dow) {
        Calendar.SATURDAY -> "Saturday"
        Calendar.SUNDAY -> "Sunday"
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        else -> "Tomorrow"
    }

    fun isSmartStudyItem(item: ScheduleItem): Boolean {
        if (item.id.startsWith("manual_")) return false
        return item.id.startsWith(SMART_PREFIX) ||
            item.title.startsWith("🧠 مذاكرة:") ||
            item.title.startsWith("🔥 مراجعة مضاعفة") ||
            item.title.startsWith("🧠 Study:") ||
            item.title.startsWith("🧠 Review:") ||
            item.title.startsWith("🔥 Intensive")
    }

    private fun isLikelyNonStudyRoutine(title: String): Boolean {
        val low = title.trim().lowercase()
        if (low.isBlank()) return true
        return NON_STUDY_KEYWORDS.any { kw -> low == kw || low.startsWith("$kw ") }
    }

    private fun extractCleanSubjectName(rawTitle: String): String {
        var s = rawTitle.trim()
        val prefixes = listOf(
            "درس ", "حصة ", "مادة ", "محاضرة ", "مذاكرة ", "مراجعة ",
            "📚 ", "📖 ", "✏️ ", "🧠 ", "🔥 ", "Lesson ", "Class "
        )
        var changed = true
        while (changed) {
            changed = false
            for (p in prefixes) {
                if (s.startsWith(p, ignoreCase = true)) {
                    s = s.substring(p.length).trim()
                    changed = true
                }
            }
        }
        return s.ifBlank { rawTitle.trim() }
    }

    private fun itemDurationMinutes(item: ScheduleItem): Int {
        val startMin = item.hour * 60 + item.minute
        if (item.endHour >= 0 && item.endMinute >= 0) {
            val endMin = item.endHour * 60 + item.endMinute
            if (endMin > startMin) return (endMin - startMin).coerceIn(15, 600)
        }
        return 60
    }

    private fun getPrayerBusyIntervals(store: PrefsStore): Pair<List<Pair<Int, Int>>, Int> {
        val prayers = PrayerCalculator.calculateToday(store.latitude, store.longitude, store.timezoneOffset)
        val pDur = store.prayerDurationMinutes.coerceIn(15, 45)
        val intervals = mutableListOf<Pair<Int, Int>>()
        var ishaEndMin = 20 * 60 + 15
        for ((key, cal) in prayers) {
            val sMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val eMin = (sMin + pDur).coerceAtMost(23 * 60 + 55)
            intervals.add(Pair(sMin, eMin))
            if (key == "Isha") {
                ishaEndMin = eMin
            }
        }
        return Pair(intervals, ishaEndMin)
    }

    private fun computeFreeGaps(
        windowStart: Int,
        windowEnd: Int,
        busy: List<Pair<Int, Int>>
    ): List<Pair<Int, Int>> {
        if (windowEnd <= windowStart) return emptyList()
        val sorted = busy
            .map { Pair(it.first.coerceIn(windowStart, windowEnd), it.second.coerceIn(windowStart, windowEnd)) }
            .filter { it.second > it.first }
            .sortedBy { it.first }

        val merged = mutableListOf<Pair<Int, Int>>()
        for (iv in sorted) {
            if (merged.isEmpty() || iv.first > merged.last().second) {
                merged.add(iv)
            } else {
                val last = merged.removeAt(merged.size - 1)
                merged.add(Pair(last.first, maxOf(last.second, iv.second)))
            }
        }

        val gaps = mutableListOf<Pair<Int, Int>>()
        var cursor = windowStart
        for (iv in merged) {
            if (iv.first > cursor) {
                gaps.add(Pair(cursor, iv.first))
            }
            cursor = maxOf(cursor, iv.second)
        }
        if (cursor < windowEnd) {
            gaps.add(Pair(cursor, windowEnd))
        }
        return gaps
    }

    /**
     * Strictly reads ONLY the user's actual saved lessons in `manualItems` for the exact day.
     * Never injects hardcoded subjects and never leaks empty-day items into other days.
     */
    fun planDay(
        store: PrefsStore,
        dayDow: Int,
        manualItems: List<ScheduleItem>,
        isAr: Boolean
    ): Pair<SmartDayPlanSummary, List<ScheduleItem>> {
        val isSameDayMode = (store.smartStudyTimingMode == "SAME_DAY")
        val targetDow = if (isSameDayMode) dayDow else nextDayOfWeek(dayDow)

        // Strictly match items explicitly assigned to dayDow / targetDow
        val todayManual = manualItems.filter { it.enabled && it.days.isNotEmpty() && dayDow in it.days }
        val targetManual = manualItems.filter {
            it.enabled && it.days.isNotEmpty() && targetDow in it.days && !isLikelyNonStudyRoutine(it.title)
        }

        val todayLessonNames = todayManual
            .filter { !isLikelyNonStudyRoutine(it.title) }
            .map { extractCleanSubjectName(it.title) }
            .filter { it.isNotBlank() }
            .distinct()

        val targetSubjects = targetManual
            .map { extractCleanSubjectName(it.title) }
            .filter { it.isNotBlank() }
            .distinct()

        val (prayerIntervals, ishaEndMin) = getPrayerBusyIntervals(store)
        val prayerMinutesTotal = prayerIntervals.sumOf { (it.second - it.first).coerceAtLeast(0) }

        val lessonIntervals = todayManual.map { item ->
            val s = item.hour * 60 + item.minute
            val e = (s + itemDurationMinutes(item)).coerceAtMost(23 * 60 + 55)
            Pair(s, e)
        }
        val lessonMinutesTotal = lessonIntervals.sumOf { (it.second - it.first).coerceAtLeast(0) }
        val allBusy = prayerIntervals + lessonIntervals

        val isExamDoubled = store.smartStudyExamBoost || store.isExamModeCurrentlyActive() || store.examModeActive

        val nightStart = (ishaEndMin + 5).coerceAtMost(22 * 60)
        val nightEnd = 23 * 60 + 30
        val nightGaps = computeFreeGaps(nightStart, nightEnd, allBusy)
        val eveningGaps = computeFreeGaps(16 * 60, nightStart, allBusy)

        val eveningFreeTotal = nightGaps.sumOf { it.second - it.first } +
            eveningGaps.sumOf { it.second - it.first }

        if (targetSubjects.isEmpty()) {
            return Pair(
                SmartDayPlanSummary(
                    dayDow = dayDow,
                    targetDayDow = targetDow,
                    lessonMinutesToday = lessonMinutesTotal,
                    prayerMinutesToday = prayerMinutesTotal,
                    eveningFreeMinutes = eveningFreeTotal,
                    todayLessons = todayLessonNames,
                    targetStudySubjects = emptyList(),
                    plannedStudyMinutes = 0,
                    isExamDoubled = isExamDoubled,
                    isSameDayMode = isSameDayMode,
                    generatedCount = 0
                ),
                emptyList()
            )
        }

        val basePerSubject = if (isExamDoubled) 85 else 45
        val breakMin = 10

        val candidateGaps = if (isExamDoubled) {
            (eveningGaps + nightGaps).filter { (it.second - it.first) >= 25 }.toMutableList()
        } else {
            (nightGaps + eveningGaps.reversed()).filter { (it.second - it.first) >= 25 }.toMutableList()
        }

        val totalAvailableMin = candidateGaps.sumOf { it.second - it.first }
        val usableBudget = (totalAvailableMin - (targetSubjects.size * breakMin)).coerceAtLeast(targetSubjects.size * 20)
        val perSubjectMin = minOf(basePerSubject, usableBudget / targetSubjects.size).coerceIn(20, if (isExamDoubled) 95 else 50)

        val generated = mutableListOf<ScheduleItem>()
        val targetDayLbl = if (isAr) arabicDayName(targetDow) else englishDayName(targetDow)

        var gapIdx = 0
        var gapCursor = if (candidateGaps.isNotEmpty()) candidateGaps[0].first else nightStart

        for ((subIdx, subject) in targetSubjects.withIndex()) {
            var placedStart = -1
            var placedEnd = -1

            while (gapIdx < candidateGaps.size) {
                val gapEnd = candidateGaps[gapIdx].second
                if (gapCursor + 20 <= gapEnd) {
                    val actualDur = minOf(perSubjectMin, gapEnd - gapCursor)
                    placedStart = gapCursor
                    placedEnd = gapCursor + actualDur
                    gapCursor = placedEnd + breakMin
                    break
                } else {
                    gapIdx++
                    if (gapIdx < candidateGaps.size) {
                        gapCursor = candidateGaps[gapIdx].first
                    }
                }
            }

            if (placedStart < 0) {
                placedStart = (nightStart + subIdx * 35).coerceAtMost(23 * 60)
                placedEnd = (placedStart + 30).coerceAtMost(23 * 60 + 45)
            }

            val title = if (isAr) {
                if (isSameDayMode) {
                    if (isExamDoubled) "🔥 مراجعة مضاعفة (2×): $subject (دروس اليوم $targetDayLbl)"
                    else "🧠 مذاكرة: $subject (مراجعة دروس اليوم)"
                } else {
                    if (isExamDoubled) "🔥 مراجعة مضاعفة (2×): $subject (استعداداً لغدٍ $targetDayLbl)"
                    else "🧠 مذاكرة: $subject (استعداداً ليوم $targetDayLbl)"
                }
            } else {
                if (isSameDayMode) {
                    if (isExamDoubled) "🔥 Intensive Review (2×): $subject (Today)"
                    else "🧠 Review: $subject (Today's lesson)"
                } else {
                    if (isExamDoubled) "🔥 Intensive Study (2×): $subject (for $targetDayLbl)"
                    else "🧠 Study: $subject (for $targetDayLbl)"
                }
            }

            generated.add(
                ScheduleItem(
                    id = "${SMART_PREFIX}${dayDow}_${subIdx}",
                    title = title,
                    hour = (placedStart / 60).coerceIn(0, 23),
                    minute = (placedStart % 60).coerceIn(0, 59),
                    enabled = true,
                    days = listOf(dayDow),
                    endHour = (placedEnd / 60).coerceIn(0, 23),
                    endMinute = (placedEnd % 60).coerceIn(0, 59)
                )
            )
        }

        val totalPlanned = generated.sumOf { itemDurationMinutes(it) }
        return Pair(
            SmartDayPlanSummary(
                dayDow = dayDow,
                targetDayDow = targetDow,
                lessonMinutesToday = lessonMinutesTotal,
                prayerMinutesToday = prayerMinutesTotal,
                eveningFreeMinutes = eveningFreeTotal,
                todayLessons = todayLessonNames,
                targetStudySubjects = targetSubjects,
                plannedStudyMinutes = totalPlanned,
                isExamDoubled = isExamDoubled,
                isSameDayMode = isSameDayMode,
                generatedCount = generated.size
            ),
            generated
        )
    }

    /**
     * Rebuilds all auto-generated study tasks across all 7 days strictly from the user's real manual lessons.
     */
    fun rebuildSmartStudySchedule(store: PrefsStore, isAr: Boolean): Int {
        val existingAll = store.getScheduleItems()
        val oldSmartById = existingAll.filter { isSmartStudyItem(it) }.associateBy { it.id }
        val manualOnly = existingAll.filterNot { isSmartStudyItem(it) }.toMutableList()

        val newSmartAll = mutableListOf<ScheduleItem>()
        for (dow in ALL_DAYS) {
            val (_, dayItems) = planDay(store, dow, manualOnly, isAr)
            for (item in dayItems) {
                val prev = oldSmartById[item.id]
                val preserved = if (prev != null && prev.title == item.title) {
                    item.copy(
                        doneDate = prev.doneDate,
                        statusDate = prev.statusDate,
                        statusState = prev.statusState
                    )
                } else item
                newSmartAll.add(preserved)
            }
        }

        val combined = manualOnly + newSmartAll
        store.saveScheduleItems(combined)
        return newSmartAll.size
    }

    fun clearSmartStudyTasks(store: PrefsStore): Int {
        val existingAll = store.getScheduleItems()
        val manualOnly = existingAll.filterNot { isSmartStudyItem(it) }
        val removed = existingAll.size - manualOnly.size
        store.saveScheduleItems(manualOnly)
        return removed
    }
}
