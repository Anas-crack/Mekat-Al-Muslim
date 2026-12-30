package com.muslimtimekeeper.app.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class RevealStage {
    FULL_MOSQUE,
    ZOOMED_RIBBON,
    RIBBON_CUT,
    DOORS_OPENING,
    ENTERING_LIGHT,
    CERTIFICATE
}

data class LinkedScheduleTask(
    val id: String,
    val title: String,
    val subtitle: String,
    val isDone: Boolean,
    val isFromOriginalSchedule: Boolean = true
)

data class MonthlyRewardsUiState(
    val childName: String = "عمر",
    val secretGiftText: String = "مصروف شهري مميز + رحلة للملاهي",
    val isGiftHidden: Boolean = true,
    val completedWeeks: Int = 3,
    val targetPoints: Int = 40,
    val linkedTasks: List<LinkedScheduleTask> = emptyList(),
    val hasOriginalScheduleItems: Boolean = false,
    val parentAlertPending: Boolean = false,
    val revealStage: RevealStage = RevealStage.FULL_MOSQUE
) {
    val totalPoints: Int
        get() = (completedWeeks * 10).coerceIn(0, targetPoints)

    val currentWeek: Int
        get() = (completedWeeks + 1).coerceAtMost(4)

    val remainingWeeks: Int
        get() = (4 - completedWeeks).coerceAtLeast(0)

    val isGiftUnlocked: Boolean
        get() = totalPoints >= targetPoints

    val completedTaskCount: Int
        get() = linkedTasks.count { it.isDone }

    val totalTaskCount: Int
        get() = linkedTasks.size

    val isAllTasksDone: Boolean
        get() = linkedTasks.isNotEmpty() && linkedTasks.all { it.isDone }

    val canParentGrantPoints: Boolean
        get() = !isGiftUnlocked && parentAlertPending
}

/**
 * Shared reactive StateFlow ViewModel for Monthly Rewards & Interactive Mosque Ribbon Reveal.
 * Directly synchronized with the app's original Schedule (PrefsStore.getScheduleItems / saveScheduleItems).
 */
object MonthlyRewardsViewModel {
    private val _uiState = MutableStateFlow(MonthlyRewardsUiState())
    val uiState: StateFlow<MonthlyRewardsUiState> = _uiState.asStateFlow()

    @Volatile
    private var boundStore: PrefsStore? = null

    private fun todayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun formatTime12(hour: Int, minute: Int): String {
        val period = if (hour < 12) "ص" else "م"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return String.format(Locale.US, "%02d:%02d %s", h12, minute, period)
    }

    private fun readOriginalScheduleTasks(store: PrefsStore): Pair<List<LinkedScheduleTask>, Boolean> {
        val today = todayKey()
        val scheduleItems = store.getScheduleItems().filter { it.enabled }
        if (scheduleItems.isNotEmpty()) {
            val mapped = scheduleItems.map { item ->
                val done = item.doneDate == today || (item.statusDate == today && item.statusState == "done")
                LinkedScheduleTask(
                    id = item.id,
                    title = item.title.ifBlank { "مهمة في الجدول" },
                    subtitle = "الجدول الأصلي • ${formatTime12(item.hour, item.minute)}",
                    isDone = done,
                    isFromOriginalSchedule = true
                )
            }
            return mapped to true
        }

        // Core app-synced fallback only if the user has not added custom items in Schedule yet
        val prayerKeys = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        val prayersDoneCount = prayerKeys.count { store.getPrayerTaskStatus(today, it) == "done" }
        val prayerDone = store.monthlyRewardsPrayerDone || prayersDoneCount >= 5
        val adhkarDone = store.monthlyRewardsAdhkarDone || store.lastAdhkarCompletedKey.contains(today)
        val studyDone = store.monthlyRewardsStudyDone

        val fallback = listOf(
            LinkedScheduleTask("core_prayer", "الصلاة", "إتمام الصلوات الخمس في أوقاتها ($prayersDoneCount/5)", prayerDone, false),
            LinkedScheduleTask("core_adhkar", "الأذكار", "أذكار الصباح والمساء", adhkarDone, false),
            LinkedScheduleTask("core_study", "الدروس", "الحضور والمذاكرة بدون غياب", studyDone, false)
        )
        return fallback to false
    }

    fun bind(store: PrefsStore) {
        boundStore = store
        val completedW = (store.monthlyRewardsPoints / 10).coerceIn(0, 4)
        val (tasks, hasOriginal) = readOriginalScheduleTasks(store)
        val allDone = tasks.isNotEmpty() && tasks.all { it.isDone }
        val pending = (store.monthlyRewardsPendingReview || allDone) && completedW < 4

        _uiState.value = MonthlyRewardsUiState(
            childName = store.monthlyRewardsChildName,
            secretGiftText = store.monthlyRewardsGiftText.ifBlank { "مصروف شهري مميز + رحلة للملاهي" },
            isGiftHidden = store.monthlyRewardsGiftHidden,
            completedWeeks = completedW,
            targetPoints = 40,
            linkedTasks = tasks,
            hasOriginalScheduleItems = hasOriginal,
            parentAlertPending = pending,
            revealStage = RevealStage.FULL_MOSQUE
        )
    }

    fun refreshFromSchedule() {
        val store = boundStore ?: return
        val (tasks, hasOriginal) = readOriginalScheduleTasks(store)
        val allDone = tasks.isNotEmpty() && tasks.all { it.isDone }
        _uiState.update { cur ->
            val pending = (cur.parentAlertPending || allDone) && !cur.isGiftUnlocked
            store.monthlyRewardsPendingReview = pending
            cur.copy(
                linkedTasks = tasks,
                hasOriginalScheduleItems = hasOriginal,
                parentAlertPending = pending
            )
        }
    }

    /**
     * Toggles a task directly in the app's original Schedule (PrefsStore.daily_schedule_json)
     * so Schedule Tab and Rewards Screen stay 100% synced in both directions.
     */
    fun toggleLinkedTask(taskId: String) {
        val store = boundStore ?: return
        val cur = _uiState.value
        if (cur.isGiftUnlocked) return

        val today = todayKey()
        val items = store.getScheduleItems()
        val idx = items.indexOfFirst { it.id == taskId }
        if (idx >= 0) {
            val item = items[idx]
            val currentlyDone = item.doneDate == today || (item.statusDate == today && item.statusState == "done")
            items[idx] = if (currentlyDone) {
                item.copy(doneDate = "", statusDate = "", statusState = "")
            } else {
                item.copy(doneDate = today, statusDate = today, statusState = "done")
            }
            store.saveScheduleItems(items)
        } else {
            when (taskId) {
                "core_prayer" -> store.monthlyRewardsPrayerDone = !store.monthlyRewardsPrayerDone
                "core_adhkar" -> store.monthlyRewardsAdhkarDone = !store.monthlyRewardsAdhkarDone
                "core_study" -> store.monthlyRewardsStudyDone = !store.monthlyRewardsStudyDone
            }
        }

        val (updatedTasks, hasOriginal) = readOriginalScheduleTasks(store)
        val nowPending = updatedTasks.isNotEmpty() && updatedTasks.all { it.isDone }
        store.monthlyRewardsPendingReview = nowPending

        _uiState.update { state ->
            state.copy(
                linkedTasks = updatedTasks,
                hasOriginalScheduleItems = hasOriginal,
                parentAlertPending = nowPending
            )
        }
    }

    fun grantWeeklyTenPoints(): Boolean {
        val store = boundStore ?: return false
        var unlockedNow = false
        _uiState.update { current ->
            if (!current.canParentGrantPoints) return@update current
            val nextWeeks = (current.completedWeeks + 1).coerceAtMost(4)
            unlockedNow = nextWeeks >= 4

            // Reset weekly task completion in original schedule for the fresh week
            store.monthlyRewardsPrayerDone = false
            store.monthlyRewardsAdhkarDone = false
            store.monthlyRewardsStudyDone = false
            val items = store.getScheduleItems()
            if (items.isNotEmpty()) {
                val cleared = items.map { it.copy(doneDate = "", statusDate = "", statusState = "") }
                store.saveScheduleItems(cleared)
            }

            store.monthlyRewardsPoints = nextWeeks * 10
            store.monthlyRewardsCompletedWeeksCsv = (1..nextWeeks).joinToString(",")
            store.monthlyRewardsPendingReview = false

            val (refreshedTasks, hasOriginal) = readOriginalScheduleTasks(store)
            current.copy(
                completedWeeks = nextWeeks,
                linkedTasks = refreshedTasks,
                hasOriginalScheduleItems = hasOriginal,
                parentAlertPending = false,
                revealStage = RevealStage.FULL_MOSQUE
            )
        }
        return unlockedNow
    }

    fun updateChildName(name: String) {
        val store = boundStore
        store?.monthlyRewardsChildName = name
        _uiState.update { it.copy(childName = name) }
    }

    fun updateSecretGiftText(newText: String) {
        val store = boundStore
        store?.monthlyRewardsGiftText = newText
        _uiState.update { it.copy(secretGiftText = newText) }
    }

    fun setGiftHidden(hidden: Boolean) {
        val store = boundStore
        store?.monthlyRewardsGiftHidden = hidden
        _uiState.update { it.copy(isGiftHidden = hidden) }
    }

    fun setRevealStage(stage: RevealStage) {
        _uiState.update { it.copy(revealStage = stage) }
    }

    fun resetRevealStage() {
        _uiState.update { it.copy(revealStage = RevealStage.FULL_MOSQUE) }
    }

    fun resetForNewMonth() {
        val store = boundStore ?: return
        store.monthlyRewardsPoints = 0
        store.monthlyRewardsCompletedWeeksCsv = ""
        store.monthlyRewardsPendingReview = false
        store.monthlyRewardsPrayerDone = false
        store.monthlyRewardsAdhkarDone = false
        store.monthlyRewardsStudyDone = false
        val items = store.getScheduleItems()
        if (items.isNotEmpty()) {
            store.saveScheduleItems(items.map { it.copy(doneDate = "", statusDate = "", statusState = "") })
        }
        val (tasks, hasOriginal) = readOriginalScheduleTasks(store)
        _uiState.update { cur ->
            cur.copy(
                completedWeeks = 0,
                linkedTasks = tasks,
                hasOriginalScheduleItems = hasOriginal,
                parentAlertPending = false,
                revealStage = RevealStage.FULL_MOSQUE
            )
        }
    }
}
