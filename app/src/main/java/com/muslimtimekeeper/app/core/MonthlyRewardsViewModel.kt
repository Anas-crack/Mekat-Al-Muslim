package com.muslimtimekeeper.app.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class RewardTaskType {
    PRAYER,
    ADHKAR,
    STUDY
}

data class WeeklyTasksState(
    val prayerDone: Boolean = false,
    val adhkarDone: Boolean = false,
    val studyDone: Boolean = false
) {
    val completedCount: Int
        get() = listOf(prayerDone, adhkarDone, studyDone).count { it }

    val isAllDone: Boolean
        get() = prayerDone && adhkarDone && studyDone
}

data class MonthlyRewardsUiState(
    val totalPoints: Int = 30,
    val targetPoints: Int = 40,
    val completedWeeks: Set<Int> = setOf(1, 2, 3),
    val currentWeek: Int = 4,
    val weekTasks: WeeklyTasksState = WeeklyTasksState(),
    val isPendingParentReview: Boolean = false,
    val hasUnreadParentNotification: Boolean = false,
    val secretGiftTitle: String = "هدية شهرية مميزة ومصروف إضافي 🎉",
    val isGiftHiddenUntilComplete: Boolean = true,
    val isGiftOpened: Boolean = false,
    val showCelebrationOverlay: Boolean = false,
    val isPreviewCelebration: Boolean = false
) {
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
 * Keeps Child Rewards Screen and Parent Rewards Dashboard synchronized in real time
 * while persisting seamlessly to PrefsStore without altering existing app ViewModels.
 */
object MonthlyRewardsViewModel {
    private val _uiState = MutableStateFlow(MonthlyRewardsUiState())
    val uiState: StateFlow<MonthlyRewardsUiState> = _uiState.asStateFlow()

    @Volatile
    private var boundStore: PrefsStore? = null

    fun bind(store: PrefsStore) {
        boundStore = store
        val weeks = store.monthlyRewardsCompletedWeeksCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 1..4 }
            .toSet()

        val computedCurrentWeek = (1..4).firstOrNull { it !in weeks } ?: 4
        val tasks = WeeklyTasksState(
            prayerDone = store.monthlyRewardsPrayerDone,
            adhkarDone = store.monthlyRewardsAdhkarDone,
            studyDone = store.monthlyRewardsStudyDone
        )
        val pending = store.monthlyRewardsPendingReview || (tasks.isAllDone && store.monthlyRewardsPoints < 40)

        _uiState.value = MonthlyRewardsUiState(
            totalPoints = store.monthlyRewardsPoints,
            targetPoints = 40,
            completedWeeks = weeks,
            currentWeek = computedCurrentWeek,
            weekTasks = tasks,
            isPendingParentReview = pending,
            hasUnreadParentNotification = pending,
            secretGiftTitle = store.monthlyRewardsGiftText,
            isGiftHiddenUntilComplete = store.monthlyRewardsGiftHidden,
            isGiftOpened = store.monthlyRewardsGiftOpened,
            showCelebrationOverlay = false,
            isPreviewCelebration = false
        )
    }

    private fun persist(state: MonthlyRewardsUiState) {
        val store = boundStore ?: return
        store.monthlyRewardsPoints = state.totalPoints
        store.monthlyRewardsCompletedWeeksCsv = state.completedWeeks.sorted().joinToString(",")
        store.monthlyRewardsPrayerDone = state.weekTasks.prayerDone
        store.monthlyRewardsAdhkarDone = state.weekTasks.adhkarDone
        store.monthlyRewardsStudyDone = state.weekTasks.studyDone
        store.monthlyRewardsPendingReview = state.isPendingParentReview
        store.monthlyRewardsGiftText = state.secretGiftTitle
        store.monthlyRewardsGiftHidden = state.isGiftHiddenUntilComplete
        store.monthlyRewardsGiftOpened = state.isGiftOpened
    }

    /**
     * Child toggles one of the 3 weekly tasks (Prayer, Adhkar, Study).
     * Reaching 3/3 automatically dispatches an immediate internal notification to Parent Dashboard.
     */
    fun toggleChildTask(taskType: RewardTaskType) {
        _uiState.update { current ->
            if (current.isMonthComplete) return@update current
            val updatedTasks = when (taskType) {
                RewardTaskType.PRAYER -> current.weekTasks.copy(prayerDone = !current.weekTasks.prayerDone)
                RewardTaskType.ADHKAR -> current.weekTasks.copy(adhkarDone = !current.weekTasks.adhkarDone)
                RewardTaskType.STUDY -> current.weekTasks.copy(studyDone = !current.weekTasks.studyDone)
            }
            val nowPending = updatedTasks.isAllDone
            val next = current.copy(
                weekTasks = updatedTasks,
                isPendingParentReview = nowPending,
                hasUnreadParentNotification = nowPending
            )
            persist(next)
            next
        }
    }

    /**
     * Parent clicks "منح 10 نقاط الآن" to award 10 points for the completed week.
     * Immediately updates Child screen via StateFlow and locks the grant button until next week.
     */
    fun grantWeeklyTenPoints() {
        _uiState.update { current ->
            if (!current.canParentGrantPoints) return@update current
            val newPoints = (current.totalPoints + 10).coerceAtMost(current.targetPoints)
            val newCompletedWeeks = current.completedWeeks + current.currentWeek
            val nextWeek = (1..4).firstOrNull { it !in newCompletedWeeks } ?: 4
            val next = current.copy(
                totalPoints = newPoints,
                completedWeeks = newCompletedWeeks,
                currentWeek = nextWeek,
                weekTasks = WeeklyTasksState(),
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
        _uiState.update { current ->
            val next = current.copy(
                totalPoints = 0,
                completedWeeks = emptySet(),
                currentWeek = 1,
                weekTasks = WeeklyTasksState(),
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
