package com.muslimtimekeeper.app.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LinkedScheduleTask(
    val id: String,
    val title: String,
    val timeLabel: String,
    val isDone: Boolean,
    val isFromSchedule: Boolean = true
)

data class MonthlyRewardsUiState(
    val totalPoints: Int = 30,
    val targetPoints: Int = 40,
    val completedWeeks: Set<Int> = setOf(1, 2, 3),
    val currentWeek: Int = 4,
    val linkedTasks: List<LinkedScheduleTask> = emptyList(),
    val isPendingParentReview: Boolean = false,
    val hasUnreadParentNotification: Boolean = false,
    val secretGiftTitle: String = "هدية شهرية مميزة ومصروف إضافي 🎉",
    val isGiftHiddenUntilComplete: Boolean = true,
    val isGiftOpened: Boolean = false,
    val showCelebrationOverlay: Boolean = false,
    val isPreviewCelebration: Boolean = false
) {
    val completedTaskCount: Int
        get() = linkedTasks.count { it.isDone }

    val totalTaskCount: Int
        get() = linkedTasks.size

    val isAllTasksDone: Boolean
        get() = linkedTasks.isNotEmpty() && linkedTasks.all { it.isDone }

    val isMonthComplete: Boolean
        get() = totalPoints >= targetPoints

    val remainingWeeks: Int
        get() = (4 - completedWeeks.size).coerceAtLeast(0)

    val canRevealGiftTextToChild: Boolean
        get() = !isGiftHiddenUntilComplete || isMonthComplete

    val canParentGrantPoints: Boolean
        get() = !isMonthComplete && isPendingParentReview && !completedWeeks.contains(currentWeek)
}

/**
 * Shared reactive StateFlow ViewModel for the Monthly Rewards & Prize Points System.
 * Directly linked to the app's real Schedule tasks (PrefsStore.getScheduleItems / saveScheduleItems)
 * so there are zero dummy tasks: checking a task in Schedule or Rewards stays 100% in sync.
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

    private fun readRealScheduleTasks(store: PrefsStore): List<LinkedScheduleTask> {
        val today = todayKey()
        val items = store.getScheduleItems().filter { it.enabled }
        if (items.isNotEmpty()) {
            return items.map { item ->
                val done = item.doneDate == today || (item.statusDate == today && item.statusState == "done")
                LinkedScheduleTask(
                    id = item.id,
                    title = item.title.ifBlank { "مهمة في الجدول" },
                    timeLabel = formatTime12(item.hour, item.minute),
                    isDone = done,
                    isFromSchedule = true
                )
            }
        }
        // Fallback synced with real app state if the user hasn't added custom schedule rows yet
        val prayerKeys = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
        val prayersDoneCount = prayerKeys.count { store.getPrayerTaskStatus(today, it) == "done" }
        val prayerAllDone = store.monthlyRewardsPrayerDone || prayersDoneCount >= 5
        val adhkarDone = store.monthlyRewardsAdhkarDone || store.lastAdhkarCompletedKey.contains(today)
        val studyDone = store.monthlyRewardsStudyDone

        return listOf(
            LinkedScheduleTask("core_prayer", "المحافظة على الصلوات ($prayersDoneCount/5)", "الصلوات الخمس", prayerAllDone, false),
            LinkedScheduleTask("core_adhkar", "أذكار الصباح والمساء", "ورد الأذكار", adhkarDone, false),
            LinkedScheduleTask("core_study", "مهام المذاكرة والدروس", "جدول اليوم", studyDone, false)
        )
    }

    fun bind(store: PrefsStore) {
        boundStore = store
        val weeks = store.monthlyRewardsCompletedWeeksCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..4 }
            .toSet()

        val computedCurrentWeek = (1..4).firstOrNull { it !in weeks } ?: 4
        val realTasks = readRealScheduleTasks(store)
        val allDone = realTasks.isNotEmpty() && realTasks.all { it.isDone }
        val pending = (store.monthlyRewardsPendingReview || allDone) && store.monthlyRewardsPoints < 40

        _uiState.value = MonthlyRewardsUiState(
            totalPoints = store.monthlyRewardsPoints,
            targetPoints = 40,
            completedWeeks = weeks,
            currentWeek = computedCurrentWeek,
            linkedTasks = realTasks,
            isPendingParentReview = pending,
            hasUnreadParentNotification = pending,
            secretGiftTitle = store.monthlyRewardsGiftText,
            isGiftHiddenUntilComplete = store.monthlyRewardsGiftHidden,
            isGiftOpened = store.monthlyRewardsGiftOpened,
            showCelebrationOverlay = false,
            isPreviewCelebration = false
        )
    }

    fun refreshFromSchedule() {
        val store = boundStore ?: return
        bind(store)
    }

    private fun persist(state: MonthlyRewardsUiState) {
        val store = boundStore ?: return
        store.monthlyRewardsPoints = state.totalPoints
        store.monthlyRewardsCompletedWeeksCsv = state.completedWeeks.sorted().joinToString(",")
        store.monthlyRewardsPendingReview = state.isPendingParentReview
        store.monthlyRewardsGiftText = state.secretGiftTitle
        store.monthlyRewardsGiftHidden = state.isGiftHiddenUntilComplete
        store.monthlyRewardsGiftOpened = state.isGiftOpened
    }

    /**
     * Toggles a real schedule task directly in PrefsStore.daily_schedule_json (or core fallback)
     * and dispatches an instant internal notification to the Parent Dashboard once all tasks are done.
     */
    fun toggleLinkedTask(taskId: String) {
        val store = boundStore ?: return
        val today = todayKey()
        val currentState = _uiState.value
        if (currentState.isMonthComplete) return

        val scheduleItems = store.getScheduleItems()
        val idx = scheduleItems.indexOfFirst { it.id == taskId }
        if (idx >= 0) {
            val item = scheduleItems[idx]
            val currentlyDone = item.doneDate == today || (item.statusDate == today && item.statusState == "done")
            scheduleItems[idx] = if (currentlyDone) {
                item.copy(doneDate = "", statusDate = "", statusState = "")
            } else {
                item.copy(doneDate = today, statusDate = today, statusState = "done")
            }
            store.saveScheduleItems(scheduleItems)
        } else {
            when (taskId) {
                "core_prayer" -> store.monthlyRewardsPrayerDone = !store.monthlyRewardsPrayerDone
                "core_adhkar" -> store.monthlyRewardsAdhkarDone = !store.monthlyRewardsAdhkarDone
                "core_study" -> store.monthlyRewardsStudyDone = !store.monthlyRewardsStudyDone
            }
        }

        val updatedTasks = readRealScheduleTasks(store)
        val nowPending = updatedTasks.isNotEmpty() && updatedTasks.all { it.isDone }

        _uiState.update { cur ->
            val next = cur.copy(
                linkedTasks = updatedTasks,
                isPendingParentReview = nowPending,
                hasUnreadParentNotification = nowPending
            )
            persist(next)
            next
        }
    }

    fun grantWeeklyTenPoints() {
        val store = boundStore ?: return
        _uiState.update { current ->
            if (!current.canParentGrantPoints) return@update current
            val newPoints = (current.totalPoints + 10).coerceAtMost(current.targetPoints)
            val newCompletedWeeks = current.completedWeeks + current.currentWeek
            val nextWeek = (1..4).firstOrNull { it !in newCompletedWeeks } ?: 4

            // Reset core fallback checkboxes for next week
            store.monthlyRewardsPrayerDone = false
            store.monthlyRewardsAdhkarDone = false
            store.monthlyRewardsStudyDone = false

            val next = current.copy(
                totalPoints = newPoints,
                completedWeeks = newCompletedWeeks,
                currentWeek = nextWeek,
                isPendingParentReview = false,
                hasUnreadParentNotification = false
            )
            persist(next)
            next
        }
    }

    fun updateSecretGiftText(newText: String) {
        _uiState.update { current ->
            val next = current.copy(secretGiftTitle = newText)
            persist(next)
            next
        }
    }

    fun setGiftHiddenUntilComplete(hidden: Boolean) {
        _uiState.update { current ->
            val next = current.copy(isGiftHiddenUntilComplete = hidden)
            persist(next)
            next
        }
    }

    fun markParentNotificationSeen() {
        _uiState.update { it.copy(hasUnreadParentNotification = false) }
    }

    fun openUnlockedGift() {
        _uiState.update { current ->
            if (!current.isMonthComplete) return@update current
            val next = current.copy(
                isGiftOpened = true,
                showCelebrationOverlay = true,
                isPreviewCelebration = false
            )
            persist(next)
            next
        }
    }

    fun triggerGiftPreview() {
        _uiState.update { current ->
            current.copy(
                showCelebrationOverlay = true,
                isPreviewCelebration = true
            )
        }
    }

    fun dismissCelebrationOverlay() {
        _uiState.update { current ->
            current.copy(
                showCelebrationOverlay = false,
                isPreviewCelebration = false
            )
        }
    }

    fun resetForNewMonth() {
        val store = boundStore ?: return
        store.monthlyRewardsPrayerDone = false
        store.monthlyRewardsAdhkarDone = false
        store.monthlyRewardsStudyDone = false
        _uiState.update { current ->
            val next = current.copy(
                totalPoints = 0,
                completedWeeks = emptySet(),
                currentWeek = 1,
                linkedTasks = readRealScheduleTasks(store),
                isPendingParentReview = false,
                hasUnreadParentNotification = false,
                isGiftOpened = false,
                showCelebrationOverlay = false,
                isPreviewCelebration = false
            )
            persist(next)
            next
        }
    }
}
