package com.aditya.moneyish.feature.insights

import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Savings goal data model.
 * Matches Image 1 & Image 2 ("Cherapunji Gin", ₹200 of ₹3,500, ₹1,650 a month, Jan 2027).
 */
@Serializable
data class SavingsGoal(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long = 0L,
    val monthlyPaceMinor: Long = 0L,
    val targetDateMonthYear: String = "Jan 2027",
    val isPinned: Boolean = false,
) {
    val progressPercent: Int
        get() = if (targetAmountMinor > 0) {
            ((savedAmountMinor.toDouble() / targetAmountMinor) * 100).toInt().coerceIn(0, 100)
        } else 0

    val remainingMinor: Long
        get() = maxOf(0L, targetAmountMinor - savedAmountMinor)

    /**
     * Quarter milestone stops: 25%, 50%, 75%, 100%
     */
    val milestones: List<Long>
        get() = listOf(
            (targetAmountMinor * 0.25).toLong(),
            (targetAmountMinor * 0.50).toLong(),
            (targetAmountMinor * 0.75).toLong(),
            targetAmountMinor,
        )

    val nextStopMinor: Long
        get() = milestones.firstOrNull { it > savedAmountMinor } ?: targetAmountMinor

    val awayFromNextStopMinor: Long
        get() = maxOf(0L, nextStopMinor - savedAmountMinor)
}

enum class InsightsTabType(val label: String) {
    GOALS("GOALS"),
    CAPS("CAPS"),
    QUIT("QUIT"),
}

@Serializable
data class CategoryCap(
    val id: String = UUID.randomUUID().toString(),
    val categoryId: Long = 1L,
    val categoryName: String = "Food",
    val limitMinor: Long = 5_000_00L,
    val spentMinor: Long = 0L,
    val isPinned: Boolean = false,
)

@Serializable
data class QuitTracker(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startDateMillis: Long = System.currentTimeMillis(),
    val dailyCostMinor: Long = 100_00L,
    val isPinned: Boolean = false,
) {
    val daysClean: Int
        get() {
            val diff = (System.currentTimeMillis() - startDateMillis).coerceAtLeast(0L)
            return (diff / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(1)
        }

    val savedAmountMinor: Long
        get() = (daysClean.toLong() * dailyCostMinor)
}

@Serializable
data class FinancialHabit(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val targetPillAmountMinor: Long = 0L,
    val lastCompletedDateEpochDay: Long = -1L,
    val streakDays: Int = 0,
    val isPinned: Boolean = false,
) {
    fun isCompletedToday(todayEpochDay: Long = java.time.LocalDate.now().toEpochDay()): Boolean {
        return lastCompletedDateEpochDay == todayEpochDay
    }
}
