package com.aditya.moneyish.core.data

import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.SettingsDao
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.InsightsTabType
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

private val jsonFormat = Json { ignoreUnknownKeys = true; prettyPrint = false }

class GoalRepository(private val settingsDao: SettingsDao) {

    private companion object {
        const val KEY_GOALS = "insights_savings_goals_json"
        const val KEY_CAPS = "insights_category_caps_json"
        const val KEY_QUIT = "insights_quit_trackers_json"
        const val KEY_PINNED_TAB = "insights_active_pinned_tab"
        const val KEY_NOTE_PINNED = "insights_note_pinned_state"
    }

    // 1. Savings Goals
    fun observeGoals(): Flow<List<SavingsGoal>> =
        settingsDao.observeValue(KEY_GOALS).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<SavingsGoal>>(raw) }
                    .getOrDefault(emptyList())
                    .filter { it.id != "goal_cherapunji_gin" }
            }
        }

    suspend fun saveGoals(goals: List<SavingsGoal>) {
        val serialized = jsonFormat.encodeToString(goals)
        settingsDao.put(AppSettingEntity(KEY_GOALS, serialized))
    }

    suspend fun addMoneyToGoal(goalId: String, amountMinor: Long) {
        val current = observeGoals().first()
        val updated = current.map {
            if (it.id == goalId) {
                it.copy(savedAmountMinor = (it.savedAmountMinor + amountMinor).coerceAtMost(it.targetAmountMinor))
            } else it
        }
        saveGoals(updated)
    }

    suspend fun createGoal(name: String, targetMinor: Long, monthlyPaceMinor: Long, targetDate: String) {
        val current = observeGoals().first()
        val newGoal = SavingsGoal(
            id = UUID.randomUUID().toString(),
            name = name,
            targetAmountMinor = targetMinor,
            savedAmountMinor = 0L,
            monthlyPaceMinor = monthlyPaceMinor,
            targetDateMonthYear = targetDate,
            isPinned = true,
        )
        saveGoals(current + newGoal)
    }

    suspend fun togglePinGoal(goalId: String) {
        val current = observeGoals().first()
        val updated = current.map {
            if (it.id == goalId) it.copy(isPinned = !it.isPinned) else it
        }
        saveGoals(updated)
    }

    suspend fun deleteGoal(goalId: String) {
        val current = observeGoals().first()
        saveGoals(current.filter { it.id != goalId })
    }

    // 2. Category Caps (Limits)
    fun observeCaps(): Flow<List<CategoryCap>> =
        settingsDao.observeValue(KEY_CAPS).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<CategoryCap>>(raw) }
                    .getOrDefault(emptyList())
                    .filter { it.id != "cap_food" }
            }
        }

    suspend fun saveCaps(caps: List<CategoryCap>) {
        val serialized = jsonFormat.encodeToString(caps)
        settingsDao.put(AppSettingEntity(KEY_CAPS, serialized))
    }

    suspend fun addCap(categoryId: Long, categoryName: String, limitMinor: Long) {
        val current = observeCaps().first().filter { it.categoryId != categoryId }
        val newCap = CategoryCap(
            id = UUID.randomUUID().toString(),
            categoryId = categoryId,
            categoryName = categoryName,
            limitMinor = limitMinor,
            spentMinor = 0L,
            isPinned = true,
        )
        saveCaps(current + newCap)
    }

    suspend fun deleteCap(capId: String) {
        val current = observeCaps().first()
        saveCaps(current.filter { it.id != capId })
    }

    // 3. Habit Trackers (Quit)
    fun observeQuitTrackers(): Flow<List<QuitTracker>> =
        settingsDao.observeValue(KEY_QUIT).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<QuitTracker>>(raw) }
                    .getOrDefault(emptyList())
                    .filter { it.id != "quit_habits" }
            }
        }

    suspend fun saveQuitTrackers(trackers: List<QuitTracker>) {
        val serialized = jsonFormat.encodeToString(trackers)
        settingsDao.put(AppSettingEntity(KEY_QUIT, serialized))
    }

    suspend fun addQuitTracker(title: String, startDateMillis: Long, dailyCostMinor: Long) {
        val current = observeQuitTrackers().first()
        val newTracker = QuitTracker(
            id = UUID.randomUUID().toString(),
            title = title,
            startDateMillis = startDateMillis,
            dailyCostMinor = dailyCostMinor,
            isPinned = true,
        )
        saveQuitTrackers(current + newTracker)
    }

    suspend fun deleteQuitTracker(trackerId: String) {
        val current = observeQuitTrackers().first()
        saveQuitTrackers(current.filter { it.id != trackerId })
    }

    // 4. Pinned Tab & Note State
    fun observePinnedTab(): Flow<InsightsTabType> =
        settingsDao.observeValue(KEY_PINNED_TAB).map { raw ->
            when (raw) {
                "CAPS" -> InsightsTabType.CAPS
                "QUIT" -> InsightsTabType.QUIT
                else -> InsightsTabType.GOALS
            }
        }

    suspend fun setPinnedTab(tab: InsightsTabType) {
        settingsDao.put(AppSettingEntity(KEY_PINNED_TAB, tab.name))
    }

    fun observeNotePinned(): Flow<Boolean> =
        settingsDao.observeValue(KEY_NOTE_PINNED).map { raw ->
            raw?.toBooleanStrictOrNull() ?: true
        }

    suspend fun setNotePinned(pinned: Boolean) {
        settingsDao.put(AppSettingEntity(KEY_NOTE_PINNED, pinned.toString()))
    }
}
