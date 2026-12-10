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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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

    private val mutationMutex = Mutex()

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

    private inline fun <reified T> decodeList(raw: String?): List<T> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { jsonFormat.decodeFromString<List<T>>(raw) }.getOrDefault(emptyList())
    }

    private suspend fun readGoalsLocked(): List<SavingsGoal> =
        decodeList(settingsDao.value(KEY_GOALS))

    private suspend fun readCapsLocked(): List<CategoryCap> =
        decodeList(settingsDao.value(KEY_CAPS))

    private suspend fun readQuitTrackersLocked(): List<QuitTracker> =
        decodeList(settingsDao.value(KEY_QUIT))

    private suspend fun readHabitsLocked(): List<FinancialHabit> =
        decodeList(settingsDao.value(KEY_HABITS))

    private suspend fun readBoardOrderLocked(): List<String> =
        decodeList(settingsDao.value(KEY_BOARD_ORDER))

    // 1. Savings Goals
    fun observeGoals(): Flow<List<SavingsGoal>> =
        settingsDao.observeValue(KEY_GOALS).map { raw -> decodeList(raw) }

    suspend fun saveGoals(goals: List<SavingsGoal>) = mutationMutex.withLock {
        saveGoalsLocked(goals)
    }

    private suspend fun saveGoalsLocked(goals: List<SavingsGoal>) {
        val serialized = jsonFormat.encodeToString(goals)
        settingsDao.put(AppSettingEntity(KEY_GOALS, serialized))
        syncPinnedItemsLocked()
    }

    suspend fun addMoneyToGoal(goalId: String, amountMinor: Long) = mutationMutex.withLock {
        val current = readGoalsLocked()
        val updated = current.map {
            if (it.id == goalId) {
                it.copy(savedAmountMinor = (it.savedAmountMinor + amountMinor).coerceIn(0L, it.targetAmountMinor))
            } else it
        }
        saveGoalsLocked(updated)
    }

    suspend fun createGoal(
        name: String,
        targetMinor: Long,
        monthlyPaceMinor: Long,
        targetDate: String,
        savedMinor: Long = 0L,
        pinToBoard: Boolean? = null,
    ): SavingsGoal = mutationMutex.withLock {
        val current = readGoalsLocked()
        val canPin = countTotalPinnedLocked() < MAX_PINNED_ITEMS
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
        saveGoalsLocked(current + newGoal)
        newGoal
    }

    suspend fun togglePinGoal(goalId: String) = mutationMutex.withLock {
        val current = readGoalsLocked()
        if (current.none { it.id == goalId }) return@withLock
        val updated = current.map {
            if (it.id == goalId) it.copy(isPinned = !it.isPinned) else it
        }
        saveGoalsLocked(updated)
    }

    suspend fun deleteGoal(goalId: String) = mutationMutex.withLock {
        val current = readGoalsLocked()
        saveGoalsLocked(current.filter { it.id != goalId })
        pinnedItemDao?.delete("GOAL", goalId)
    }

    suspend fun reorderGoals(fromIndex: Int, toIndex: Int) = mutationMutex.withLock {
        val current = readGoalsLocked().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveGoalsLocked(current)
        }
    }

    suspend fun reorderGoals(fromId: String, toId: String) = mutationMutex.withLock {
        reorderGoalsLocked(fromId, toId)
    }

    private suspend fun reorderGoalsLocked(fromId: String, toId: String) {
        val current = readGoalsLocked().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveGoalsLocked(current)
        }
    }

    // 2. Category Caps (Limits)
    fun observeCaps(): Flow<List<CategoryCap>> =
        settingsDao.observeValue(KEY_CAPS).map { raw -> decodeList(raw) }

    suspend fun saveCaps(caps: List<CategoryCap>) = mutationMutex.withLock {
        saveCapsLocked(caps)
    }

    private suspend fun saveCapsLocked(caps: List<CategoryCap>) {
        val serialized = jsonFormat.encodeToString(caps)
        settingsDao.put(AppSettingEntity(KEY_CAPS, serialized))
        syncPinnedItemsLocked()
    }

    suspend fun addCap(
        categoryId: Long,
        categoryName: String,
        limitMinor: Long,
        pinToBoard: Boolean? = null,
    ): CategoryCap = mutationMutex.withLock {
        val existingList = readCapsLocked()
        val current = existingList.filter { it.categoryId != categoryId }
        val replacedWasPinned = existingList.any { it.categoryId == categoryId && it.isPinned }
        val canPin = replacedWasPinned || countTotalPinnedLocked() < MAX_PINNED_ITEMS
        val shouldPin = if (pinToBoard != null) (pinToBoard && canPin) else canPin
        val newCap = CategoryCap(
            id = UUID.randomUUID().toString(),
            categoryId = categoryId,
            categoryName = categoryName,
            limitMinor = limitMinor,
            spentMinor = 0L,
            isPinned = shouldPin,
        )
        saveCapsLocked(current + newCap)
        newCap
    }

    suspend fun togglePinCap(capId: String) = mutationMutex.withLock {
        val current = readCapsLocked()
        if (current.none { it.id == capId }) return@withLock
        val updated = current.map {
            if (it.id == capId) it.copy(isPinned = !it.isPinned) else it
        }
        saveCapsLocked(updated)
    }

    suspend fun deleteCap(capId: String) = mutationMutex.withLock {
        val current = readCapsLocked()
        saveCapsLocked(current.filter { it.id != capId })
        pinnedItemDao?.delete("CAP", capId)
    }

    suspend fun reorderCaps(fromIndex: Int, toIndex: Int) = mutationMutex.withLock {
        val current = readCapsLocked().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveCapsLocked(current)
        }
    }

    suspend fun reorderCaps(fromId: String, toId: String) = mutationMutex.withLock {
        reorderCapsLocked(fromId, toId)
    }

    private suspend fun reorderCapsLocked(fromId: String, toId: String) {
        val current = readCapsLocked().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveCapsLocked(current)
        }
    }

    // 3. Habit Trackers (Quit)
    fun observeQuitTrackers(): Flow<List<QuitTracker>> =
        settingsDao.observeValue(KEY_QUIT).map { raw -> decodeList(raw) }

    suspend fun saveQuitTrackers(trackers: List<QuitTracker>) = mutationMutex.withLock {
        saveQuitTrackersLocked(trackers)
    }

    private suspend fun saveQuitTrackersLocked(trackers: List<QuitTracker>) {
        val serialized = jsonFormat.encodeToString(trackers)
        settingsDao.put(AppSettingEntity(KEY_QUIT, serialized))
        syncPinnedItemsLocked()
    }

    suspend fun addQuitTracker(
        title: String,
        startDateMillis: Long,
        dailyCostMinor: Long,
        pinToBoard: Boolean? = null,
    ): QuitTracker = mutationMutex.withLock {
        val current = readQuitTrackersLocked()
        val canPin = countTotalPinnedLocked() < MAX_PINNED_ITEMS
        val shouldPin = if (pinToBoard != null) (pinToBoard && canPin) else canPin
        val newTracker = QuitTracker(
            id = UUID.randomUUID().toString(),
            title = title,
            startDateMillis = startDateMillis,
            dailyCostMinor = dailyCostMinor,
            isPinned = shouldPin,
        )
        saveQuitTrackersLocked(current + newTracker)
        newTracker
    }

    suspend fun resetQuitTracker(trackerId: String) = mutationMutex.withLock {
        val current = readQuitTrackersLocked()
        val updated = current.map {
            if (it.id == trackerId) it.copy(startDateMillis = System.currentTimeMillis()) else it
        }
        saveQuitTrackersLocked(updated)
    }

    suspend fun togglePinQuit(trackerId: String) = mutationMutex.withLock {
        val current = readQuitTrackersLocked()
        if (current.none { it.id == trackerId }) return@withLock
        val updated = current.map {
            if (it.id == trackerId) it.copy(isPinned = !it.isPinned) else it
        }
        saveQuitTrackersLocked(updated)
    }

    suspend fun deleteQuitTracker(trackerId: String) = mutationMutex.withLock {
        val current = readQuitTrackersLocked()
        saveQuitTrackersLocked(current.filter { it.id != trackerId })
        pinnedItemDao?.delete("QUIT", trackerId)
    }

    suspend fun reorderQuitTrackers(fromIndex: Int, toIndex: Int) = mutationMutex.withLock {
        val current = readQuitTrackersLocked().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveQuitTrackersLocked(current)
        }
    }

    suspend fun reorderQuitTrackers(fromId: String, toId: String) = mutationMutex.withLock {
        reorderQuitTrackersLocked(fromId, toId)
    }

    private suspend fun reorderQuitTrackersLocked(fromId: String, toId: String) {
        val current = readQuitTrackersLocked().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveQuitTrackersLocked(current)
        }
    }

    // 4. Financial Habits (Money Pills)
    fun observeHabits(): Flow<List<FinancialHabit>> =
        settingsDao.observeValue(KEY_HABITS).map { raw -> decodeList(raw) }

    suspend fun saveHabits(habits: List<FinancialHabit>) = mutationMutex.withLock {
        saveHabitsLocked(habits)
    }

    private suspend fun saveHabitsLocked(habits: List<FinancialHabit>) {
        val serialized = jsonFormat.encodeToString(habits)
        settingsDao.put(AppSettingEntity(KEY_HABITS, serialized))
        syncPinnedItemsLocked()
    }

    suspend fun addHabit(title: String, targetPillAmountMinor: Long) = mutationMutex.withLock {
        val current = readHabitsLocked()
        val shouldPin = countTotalPinnedLocked() < MAX_PINNED_ITEMS
        val newHabit = FinancialHabit(
            id = UUID.randomUUID().toString(),
            title = title,
            targetPillAmountMinor = targetPillAmountMinor,
            lastCompletedDateEpochDay = -1L,
            streakDays = 0,
            isPinned = shouldPin,
        )
        saveHabitsLocked(current + newHabit)
    }

    suspend fun toggleHabitToday(habitId: String) = mutationMutex.withLock {
        val current = readHabitsLocked()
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
        saveHabitsLocked(updated)
    }

    suspend fun togglePinHabit(habitId: String) = mutationMutex.withLock {
        val current = readHabitsLocked()
        if (current.none { it.id == habitId }) return@withLock
        val updated = current.map {
            if (it.id == habitId) it.copy(isPinned = !it.isPinned) else it
        }
        saveHabitsLocked(updated)
    }

    suspend fun deleteHabit(habitId: String) = mutationMutex.withLock {
        val current = readHabitsLocked()
        saveHabitsLocked(current.filter { it.id != habitId })
        pinnedItemDao?.delete("HABIT", habitId)
    }

    suspend fun reorderHabits(fromIndex: Int, toIndex: Int) = mutationMutex.withLock {
        val current = readHabitsLocked().toMutableList()
        if (fromIndex in current.indices && toIndex in current.indices) {
            val item = current.removeAt(fromIndex)
            current.add(toIndex, item)
            saveHabitsLocked(current)
        }
    }

    suspend fun reorderHabits(fromId: String, toId: String) = mutationMutex.withLock {
        reorderHabitsLocked(fromId, toId)
    }

    private suspend fun reorderHabitsLocked(fromId: String, toId: String) {
        val current = readHabitsLocked().toMutableList()
        val fromIdx = current.indexOfFirst { it.id == fromId }
        val toIdx = current.indexOfFirst { it.id == toId }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val item = current.removeAt(fromIdx)
            current.add(toIdx, item)
            saveHabitsLocked(current)
        }
    }

    suspend fun setPin(type: String, id: String, isPinned: Boolean) = mutationMutex.withLock {
        when (type) {
            "GOAL" -> {
                val current = readGoalsLocked()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveGoalsLocked(updated)
            }
            "CAP" -> {
                val current = readCapsLocked()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveCapsLocked(updated)
            }
            "QUIT" -> {
                val current = readQuitTrackersLocked()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveQuitTrackersLocked(updated)
            }
            "HABIT" -> {
                val current = readHabitsLocked()
                val updated = current.map { if (it.id == id) it.copy(isPinned = isPinned) else it }
                saveHabitsLocked(updated)
            }
        }
    }

    suspend fun swapPinned(
        unpinType: String,
        unpinId: String,
        pinType: String,
        pinId: String,
    ) = mutationMutex.withLock {
        // 1. Explicitly unpin the replaced item
        when (unpinType) {
            "GOAL" -> {
                val updated = readGoalsLocked().map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                settingsDao.put(AppSettingEntity(KEY_GOALS, jsonFormat.encodeToString(updated)))
            }
            "CAP" -> {
                val updated = readCapsLocked().map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                settingsDao.put(AppSettingEntity(KEY_CAPS, jsonFormat.encodeToString(updated)))
            }
            "QUIT" -> {
                val updated = readQuitTrackersLocked().map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                settingsDao.put(AppSettingEntity(KEY_QUIT, jsonFormat.encodeToString(updated)))
            }
            "HABIT" -> {
                val updated = readHabitsLocked().map { if (it.id == unpinId) it.copy(isPinned = false) else it }
                settingsDao.put(AppSettingEntity(KEY_HABITS, jsonFormat.encodeToString(updated)))
            }
        }

        // 2. Explicitly pin the incoming item
        when (pinType) {
            "GOAL" -> {
                val updated = readGoalsLocked().map { if (it.id == pinId) it.copy(isPinned = true) else it }
                settingsDao.put(AppSettingEntity(KEY_GOALS, jsonFormat.encodeToString(updated)))
            }
            "CAP" -> {
                val updated = readCapsLocked().map { if (it.id == pinId) it.copy(isPinned = true) else it }
                settingsDao.put(AppSettingEntity(KEY_CAPS, jsonFormat.encodeToString(updated)))
            }
            "QUIT" -> {
                val updated = readQuitTrackersLocked().map { if (it.id == pinId) it.copy(isPinned = true) else it }
                settingsDao.put(AppSettingEntity(KEY_QUIT, jsonFormat.encodeToString(updated)))
            }
            "HABIT" -> {
                val updated = readHabitsLocked().map { if (it.id == pinId) it.copy(isPinned = true) else it }
                settingsDao.put(AppSettingEntity(KEY_HABITS, jsonFormat.encodeToString(updated)))
            }
        }

        // 3. Preserve slot position in board order, then atomically sync all pinned items
        val oldKey = "$unpinType:$unpinId"
        val newKey = "$pinType:$pinId"
        val currentOrder = readBoardOrderLocked()
        if (oldKey in currentOrder) {
            val replaced = currentOrder.map { if (it == oldKey) newKey else it }.distinct()
            settingsDao.put(AppSettingEntity(KEY_BOARD_ORDER, jsonFormat.encodeToString(replaced)))
        }
        syncPinnedItemsLocked()
    }

    // 5. Pinned Item Synchronization & Cross-Type Board Ordering
    fun observeBoardOrder(): Flow<List<String>> =
        settingsDao.observeValue(KEY_BOARD_ORDER).map { raw -> decodeList(raw) }

    suspend fun reorderBoardItems(
        fromType: String,
        fromId: String,
        toType: String,
        toId: String,
    ) = mutationMutex.withLock {
        val fromKey = "$fromType:$fromId"
        val toKey = "$toType:$toId"
        if (fromKey == toKey) return@withLock

        val ordered = computeNormalizedBoardOrderLocked().toMutableList()
        val fromIdx = ordered.indexOf(fromKey)
        val toIdx = ordered.indexOf(toKey)
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val moved = ordered.removeAt(fromIdx)
            ordered.add(toIdx, moved)
            settingsDao.put(AppSettingEntity(KEY_BOARD_ORDER, jsonFormat.encodeToString(ordered)))
        }

        if (fromType == toType) {
            when (fromType) {
                "GOAL" -> reorderGoalsLocked(fromId, toId)
                "CAP" -> reorderCapsLocked(fromId, toId)
                "QUIT" -> reorderQuitTrackersLocked(fromId, toId)
                "HABIT" -> reorderHabitsLocked(fromId, toId)
            }
        } else {
            syncPinnedItemsLocked()
        }
    }

    private suspend fun computeNormalizedBoardOrderLocked(): List<String> {
        val activeKeys = buildList {
            readGoalsLocked().filter { it.isPinned }.forEach { add("GOAL:${it.id}") }
            readCapsLocked().filter { it.isPinned }.forEach { add("CAP:${it.id}") }
            readQuitTrackersLocked().filter { it.isPinned }.forEach { add("QUIT:${it.id}") }
            readHabitsLocked().filter { it.isPinned }.forEach { add("HABIT:${it.id}") }
        }
        val activeSet = activeKeys.toHashSet()
        val saved = readBoardOrderLocked()
        val kept = saved.filter { it in activeSet }.distinct()
        val keptSet = kept.toHashSet()
        val appended = activeKeys.filter { it !in keptSet }
        return kept + appended
    }

    private suspend fun countTotalPinnedLocked(): Int {
        val g = readGoalsLocked().count { it.isPinned }
        val c = readCapsLocked().count { it.isPinned }
        val q = readQuitTrackersLocked().count { it.isPinned }
        val h = readHabitsLocked().count { it.isPinned }
        return g + c + q + h
    }

    private suspend fun syncPinnedItemsLocked() {
        val normalized = computeNormalizedBoardOrderLocked()
        val saved = readBoardOrderLocked()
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
