package com.aditya.moneyish.core.data

import android.content.Context
import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.PinnedItemDao
import com.aditya.moneyish.core.database.PinnedItemEntity
import com.aditya.moneyish.core.database.SettingKeys
import com.aditya.moneyish.core.database.SettingsDao
import com.aditya.moneyish.core.widget.WidgetUpdater
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.InsightsTabType
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.util.UUID

private val jsonFormat = Json { ignoreUnknownKeys = true; prettyPrint = false }

class GoalRepository(
    private val settingsDao: SettingsDao,
    private val pinnedItemDao: PinnedItemDao? = null,
    private val appContext: Context? = null,
) {

    private companion object {
        const val KEY_GOALS = SettingKeys.KEY_GOALS
        const val KEY_CAPS = SettingKeys.KEY_CAPS
        const val KEY_QUIT = SettingKeys.KEY_QUIT
        const val KEY_HABITS = SettingKeys.KEY_HABITS
        const val KEY_PINNED_TAB = SettingKeys.KEY_PINNED_TAB
        const val KEY_NOTE_PINNED = SettingKeys.KEY_NOTE_PINNED
        const val KEY_BOARD_ORDER = SettingKeys.KEY_BOARD_ORDER
        const val MAX_PINNED_ITEMS = 3
    }

    // 1. Savings Goals
    fun observeGoals(): Flow<List<SavingsGoal>> =
        settingsDao.observeValue(KEY_GOALS).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<SavingsGoal>>(raw) }
                    .getOrDefault(emptyList())
            }
        }

    suspend fun saveGoals(goals: List<SavingsGoal>) {
        val serialized = jsonFormat.encodeToString(goals)
        settingsDao.put(AppSettingEntity(KEY_GOALS, serialized))
        syncPinnedItems()
    }

    suspend fun addMoneyToGoal(goalId: String, amountMinor: Long) {
        val current = observeGoals().first()
        val updated = current.map {
            if (it.id == goalId) {
                it.copy(savedAmountMinor = (it.savedAmountMinor + amountMinor).coerceIn(0L, it.targetAmountMinor))
            } else it
        }
        saveGoals(updated)
    }

    suspend fun createGoal(
        name: String,
        targetMinor: Long,
        monthlyPaceMinor: Long,
        targetDate: String,
        savedMinor: Long = 0L,
        pinToBoard: Boolean? = null,
    ): SavingsGoal {
        val current = observeGoals().first()
        val canPin = countTotalPinned() < MAX_PINNED_ITEMS
        val shouldPin = if (pinToBoard != null) (pinToBoard && canPin) else canPin
        val newGoal = SavingsGoal(
            id = UUID.randomUUID().toString(),
            name = name,
            targetAmountMinor = targetMinor,
            savedAmountMinor = savedMinor.coerceIn(0L, targetMinor.coerceAtLeast(0L)),
            monthlyPaceMinor = monthlyPaceMinor,
            targetDateMonthYear = targetDate,
            isPinned = shouldPin,
        )
        saveGoals(current + newGoal)
        return newGoal
    }

    suspend fun togglePinGoal(goalId: String) {
        val current = observeGoals().first()
        val target = current.firstOrNull { it.id == goalId } ?: return
        val updated = current.map {
            if (it.id == goalId) it.copy(isPinned = !it.isPinned) else it
        }
        saveGoals(updated)
    }

    suspend fun deleteGoal(goalId: String) {
        val current = observeGoals().first()
        saveGoals(current.filter { it.id != goalId })
        pinnedItemDao?.delete("GOAL", goalId)
    }

    suspend fun reorderGoals(fromIndex: Int, toIndex: Int) {
        val current = observeGoals().first().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveGoals(current)
        }
    }

    suspend fun reorderGoals(fromId: String, toId: String) {
        val current = observeGoals().first().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveGoals(current)
        }
    }

    // 2. Category Caps (Limits)
    fun observeCaps(): Flow<List<CategoryCap>> =
        settingsDao.observeValue(KEY_CAPS).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<CategoryCap>>(raw) }
                    .getOrDefault(emptyList())
            }
        }

    suspend fun saveCaps(caps: List<CategoryCap>) {
        val serialized = jsonFormat.encodeToString(caps)
        settingsDao.put(AppSettingEntity(KEY_CAPS, serialized))
        syncPinnedItems()
    }

    suspend fun addCap(
        categoryId: Long,
        categoryName: String,
        limitMinor: Long,
        pinToBoard: Boolean? = null,
    ): CategoryCap {
        val existingList = observeCaps().first()
        val current = existingList.filter { it.categoryId != categoryId }
        val replacedWasPinned = existingList.any { it.categoryId == categoryId && it.isPinned }
        val canPin = replacedWasPinned || countTotalPinned() < MAX_PINNED_ITEMS
        val shouldPin = if (pinToBoard != null) (pinToBoard && canPin) else canPin
        val newCap = CategoryCap(
            id = UUID.randomUUID().toString(),
            categoryId = categoryId,
            categoryName = categoryName,
            limitMinor = limitMinor,
            spentMinor = 0L,
            isPinned = shouldPin,
        )
        saveCaps(current + newCap)
        return newCap
    }

    suspend fun togglePinCap(capId: String) {
        val current = observeCaps().first()
        val target = current.firstOrNull { it.id == capId } ?: return
        val updated = current.map {
            if (it.id == capId) it.copy(isPinned = !it.isPinned) else it
        }
        saveCaps(updated)
    }

    suspend fun deleteCap(capId: String) {
        val current = observeCaps().first()
        saveCaps(current.filter { it.id != capId })
        pinnedItemDao?.delete("CAP", capId)
    }

    suspend fun reorderCaps(fromIndex: Int, toIndex: Int) {
        val current = observeCaps().first().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveCaps(current)
        }
    }

    suspend fun reorderCaps(fromId: String, toId: String) {
        val current = observeCaps().first().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveCaps(current)
        }
    }

    // 3. Habit Trackers (Quit)
    fun observeQuitTrackers(): Flow<List<QuitTracker>> =
        settingsDao.observeValue(KEY_QUIT).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<QuitTracker>>(raw) }
                    .getOrDefault(emptyList())
            }
        }

    suspend fun saveQuitTrackers(trackers: List<QuitTracker>) {
        val serialized = jsonFormat.encodeToString(trackers)
        settingsDao.put(AppSettingEntity(KEY_QUIT, serialized))
        syncPinnedItems()
    }

    suspend fun addQuitTracker(
        title: String,
        startDateMillis: Long,
        dailyCostMinor: Long,
        pinToBoard: Boolean? = null,
    ): QuitTracker {
        val current = observeQuitTrackers().first()
        val canPin = countTotalPinned() < MAX_PINNED_ITEMS
        val shouldPin = if (pinToBoard != null) (pinToBoard && canPin) else canPin
        val newTracker = QuitTracker(
            id = UUID.randomUUID().toString(),
            title = title,
            startDateMillis = startDateMillis,
            dailyCostMinor = dailyCostMinor,
            isPinned = shouldPin,
        )
        saveQuitTrackers(current + newTracker)
        return newTracker
    }

    suspend fun resetQuitTracker(trackerId: String) {
        val current = observeQuitTrackers().first()
        val updated = current.map {
            if (it.id == trackerId) it.copy(startDateMillis = System.currentTimeMillis()) else it
        }
        saveQuitTrackers(updated)
    }

    suspend fun togglePinQuit(trackerId: String) {
        val current = observeQuitTrackers().first()
        val target = current.firstOrNull { it.id == trackerId } ?: return
        val updated = current.map {
            if (it.id == trackerId) it.copy(isPinned = !it.isPinned) else it
        }
        saveQuitTrackers(updated)
    }

    suspend fun deleteQuitTracker(trackerId: String) {
        val current = observeQuitTrackers().first()
        saveQuitTrackers(current.filter { it.id != trackerId })
        pinnedItemDao?.delete("QUIT", trackerId)
    }

    suspend fun reorderQuitTrackers(fromIndex: Int, toIndex: Int) {
        val current = observeQuitTrackers().first().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveQuitTrackers(current)
        }
    }

    suspend fun reorderQuitTrackers(fromId: String, toId: String) {
        val current = observeQuitTrackers().first().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveQuitTrackers(current)
        }
    }

    // 4. Financial Habits (Money Pills)
    fun observeHabits(): Flow<List<FinancialHabit>> =
        settingsDao.observeValue(KEY_HABITS).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<FinancialHabit>>(raw) }
                    .getOrDefault(emptyList())
            }
        }

    suspend fun saveHabits(habits: List<FinancialHabit>) {
        val serialized = jsonFormat.encodeToString(habits)
        settingsDao.put(AppSettingEntity(KEY_HABITS, serialized))
        syncPinnedItems()
    }

    suspend fun addHabit(title: String, targetPillAmountMinor: Long) {
        val current = observeHabits().first()
        val shouldPin = countTotalPinned() < 3
        val newHabit = FinancialHabit(
            id = UUID.randomUUID().toString(),
            title = title,
            targetPillAmountMinor = targetPillAmountMinor,
            lastCompletedDateEpochDay = -1L,
            streakDays = 0,
            isPinned = shouldPin,
        )
        saveHabits(current + newHabit)
    }

    suspend fun toggleHabitToday(habitId: String) {
        val current = observeHabits().first()
        val todayEpochDay = LocalDate.now().toEpochDay()
        val updated = current.map { habit ->
            if (habit.id == habitId) {
                if (habit.lastCompletedDateEpochDay == todayEpochDay) {
                    // Unmark today
                    habit.copy(
                        lastCompletedDateEpochDay = todayEpochDay - 2L,
                        streakDays = (habit.streakDays - 1).coerceAtLeast(0),
                    )
                } else {
                    // Mark today
                    val wasYesterday = habit.lastCompletedDateEpochDay == todayEpochDay - 1L
                    val newStreak = if (wasYesterday) habit.streakDays + 1 else 1
                    habit.copy(
                        lastCompletedDateEpochDay = todayEpochDay,
                        streakDays = newStreak,
                    )
                }
            } else habit
        }
        saveHabits(updated)
    }

    suspend fun togglePinHabit(habitId: String) {
        val current = observeHabits().first()
        val target = current.firstOrNull { it.id == habitId } ?: return
        val updated = current.map {
            if (it.id == habitId) it.copy(isPinned = !it.isPinned) else it
        }
        saveHabits(updated)
    }

    suspend fun deleteHabit(habitId: String) {
        val current = observeHabits().first()
        saveHabits(current.filter { it.id != habitId })
        pinnedItemDao?.delete("HABIT", habitId)
    }

    suspend fun reorderHabits(fromIndex: Int, toIndex: Int) {
        val current = observeHabits().first().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveHabits(current)
        }
    }

    suspend fun reorderHabits(fromId: String, toId: String) {
        val current = observeHabits().first().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveHabits(current)
        }
    }

    suspend fun setPin(type: String, id: String, isPinned: Boolean) {
        when (type) {
            "GOAL" -> {
                val current = observeGoals().first()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveGoals(updated)
            }
            "CAP" -> {
                val current = observeCaps().first()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveCaps(updated)
            }
            "QUIT" -> {
                val current = observeQuitTrackers().first()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveQuitTrackers(updated)
            }
            "HABIT" -> {
                val current = observeHabits().first()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveHabits(updated)
            }
        }
    }

    suspend fun swapPinned(
        unpinType: String,
        unpinId: String,
        pinType: String,
        pinId: String,
    ) {
        // 1. Explicitly unpin the replaced item
        when (unpinType) {
            "GOAL" -> {
                val current = observeGoals().first()
                val updated = current.map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_GOALS, serialized))
            }
            "CAP" -> {
                val current = observeCaps().first()
                val updated = current.map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_CAPS, serialized))
            }
            "QUIT" -> {
                val current = observeQuitTrackers().first()
                val updated = current.map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_QUIT, serialized))
            }
            "HABIT" -> {
                val current = observeHabits().first()
                val updated = current.map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_HABITS, serialized))
            }
        }

        // 2. Explicitly pin the incoming item
        when (pinType) {
            "GOAL" -> {
                val current = observeGoals().first()
                val updated = current.map { if (it.id == pinId) it.copy(isPinned = true) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_GOALS, serialized))
            }
            "CAP" -> {
                val current = observeCaps().first()
                val updated = current.map { if (it.id == pinId) it.copy(isPinned = true) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_CAPS, serialized))
            }
            "QUIT" -> {
                val current = observeQuitTrackers().first()
                val updated = current.map { if (it.id == pinId) it.copy(isPinned = true) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_QUIT, serialized))
            }
            "HABIT" -> {
                val current = observeHabits().first()
                val updated = current.map { if (it.id == pinId) it.copy(isPinned = true) else it }
                val serialized = jsonFormat.encodeToString(updated)
                settingsDao.put(AppSettingEntity(KEY_HABITS, serialized))
            }
        }

        // 3. Preserve slot position in board order, then atomically sync all pinned items
        val oldKey = "$unpinType:$unpinId"
        val newKey = "$pinType:$pinId"
        val currentOrder = observeBoardOrder().first()
        if (oldKey in currentOrder) {
            val replaced = currentOrder.map { if (it == oldKey) newKey else it }.distinct()
            settingsDao.put(AppSettingEntity(KEY_BOARD_ORDER, jsonFormat.encodeToString(replaced)))
        }
        syncPinnedItems()
    }

    // 5. Pinned Item Synchronization & Cross-Type Board Ordering
    fun observeBoardOrder(): Flow<List<String>> =
        settingsDao.observeValue(KEY_BOARD_ORDER).map { raw ->
            if (raw.isNullOrBlank()) {
                emptyList()
            } else {
                runCatching { jsonFormat.decodeFromString<List<String>>(raw) }
                    .getOrDefault(emptyList())
            }
        }

    suspend fun reorderBoardItems(
        fromType: String,
        fromId: String,
        toType: String,
        toId: String,
    ) {
        val fromKey = "$fromType:$fromId"
        val toKey = "$toType:$toId"
        if (fromKey == toKey) return

        val ordered = computeNormalizedBoardOrder().toMutableList()
        val fromIdx = ordered.indexOf(fromKey)
        val toIdx = ordered.indexOf(toKey)
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val moved = ordered.removeAt(fromIdx)
            ordered.add(toIdx, moved)
            settingsDao.put(AppSettingEntity(KEY_BOARD_ORDER, jsonFormat.encodeToString(ordered)))
        }

        if (fromType == toType) {
            when (fromType) {
                "GOAL" -> reorderGoals(fromId, toId)
                "CAP" -> reorderCaps(fromId, toId)
                "QUIT" -> reorderQuitTrackers(fromId, toId)
                "HABIT" -> reorderHabits(fromId, toId)
            }
        } else {
            syncPinnedItems()
        }
    }

    private suspend fun computeNormalizedBoardOrder(): List<String> {
        val activeKeys = buildList {
            observeGoals().first().filter { it.isPinned }.forEach { add("GOAL:${it.id}") }
            observeCaps().first().filter { it.isPinned }.forEach { add("CAP:${it.id}") }
            observeQuitTrackers().first().filter { it.isPinned }.forEach { add("QUIT:${it.id}") }
            observeHabits().first().filter { it.isPinned }.forEach { add("HABIT:${it.id}") }
        }
        val activeSet = activeKeys.toHashSet()
        val saved = observeBoardOrder().first()
        val kept = saved.filter { it in activeSet }.distinct()
        val keptSet = kept.toHashSet()
        val appended = activeKeys.filter { it !in keptSet }
        return kept + appended
    }

    private suspend fun countTotalPinned(): Int {
        val g = observeGoals().first().count { it.isPinned }
        val c = observeCaps().first().count { it.isPinned }
        val q = observeQuitTrackers().first().count { it.isPinned }
        val h = observeHabits().first().count { it.isPinned }
        return g + c + q + h
    }

    private suspend fun syncPinnedItems() {
        val normalized = computeNormalizedBoardOrder()
        val saved = observeBoardOrder().first()
        if (normalized != saved) {
            settingsDao.put(AppSettingEntity(KEY_BOARD_ORDER, jsonFormat.encodeToString(normalized)))
        }

        val dao = pinnedItemDao
        if (dao != null) {
            dao.clearAll()
            normalized.forEachIndexed { pos, key ->
                val sep = key.indexOf(':')
                if (sep > 0) {
                    val type = key.substring(0, sep)
                    val id = key.substring(sep + 1)
                    dao.upsert(PinnedItemEntity(type, id, pos))
                }
            }
        }

        appContext?.let { WidgetUpdater.updateAll(it) }
    }

    // 6. Pinned Tab & Note State (Insights backward compat)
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
