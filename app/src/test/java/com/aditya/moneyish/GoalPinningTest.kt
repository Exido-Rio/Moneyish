package com.aditya.moneyish

import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.SettingsDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalPinningTest {

    private class FakeSettingsDao : SettingsDao {
        private val store = MutableStateFlow<Map<String, String>>(emptyMap())

        override fun observeValue(key: String): Flow<String?> =
            store.map { it[key] }

        override suspend fun value(key: String): String? =
            store.value[key]

        override suspend fun put(setting: AppSettingEntity) {
            val map = store.value.toMutableMap()
            map[setting.key] = setting.value
            store.value = map
        }

        override suspend fun clearAll() {
            store.value = emptyMap()
        }

        override suspend fun all(): List<AppSettingEntity> =
            store.value.map { AppSettingEntity(it.key, it.value) }
    }

    @Test
    fun testFourthCreatedGoalIsNotAutoPinnedWhenThreeAreAlreadyPinned() = runBlocking {
        val dao = FakeSettingsDao()
        val repository = GoalRepository(settingsDao = dao)

        // 1. Create 3 goals - all should be pinned
        repository.createGoal("Goal 1", 1000_00L, 100_00L, "May 2027")
        repository.createGoal("Goal 2", 2000_00L, 200_00L, "Jun 2027")
        repository.createGoal("Goal 3", 3000_00L, 300_00L, "Jul 2027")

        val goalsAfter3 = repository.observeGoals().first()
        assertEquals(3, goalsAfter3.size)
        assertTrue("Goal 1 should be pinned", goalsAfter3[0].isPinned)
        assertTrue("Goal 2 should be pinned", goalsAfter3[1].isPinned)
        assertTrue("Goal 3 should be pinned", goalsAfter3[2].isPinned)

        // 2. Create 4th goal - should NOT be auto pinned because 3 are already on the board
        repository.createGoal("Goal 4", 4000_00L, 400_00L, "Aug 2027")

        val goalsAfter4 = repository.observeGoals().first()
        assertEquals(4, goalsAfter4.size)
        assertFalse("Goal 4 must NOT be auto-pinned when 3 items are already pinned", goalsAfter4[3].isPinned)

        // Pinned count should still be 3
        val pinnedCount = goalsAfter4.count { it.isPinned }
        assertEquals(3, pinnedCount)
    }

    @Test
    fun testMixOfGoalCapAndQuitTrackersRespectsThreePinLimit() = runBlocking {
        val dao = FakeSettingsDao()
        val repository = GoalRepository(settingsDao = dao)

        // 1 Goal pinned
        repository.createGoal("Goal 1", 1000_00L, 100_00L, "May 2027")
        // 1 Cap pinned
        repository.addCap(1L, "Food", 5000_00L)
        // 1 Quit tracker pinned
        repository.addQuitTracker("Cigarette", System.currentTimeMillis(), 15_00L)

        // 3 are now pinned across types
        val g1 = repository.observeGoals().first().first()
        val c1 = repository.observeCaps().first().first()
        val q1 = repository.observeQuitTrackers().first().first()

        assertTrue(g1.isPinned)
        assertTrue(c1.isPinned)
        assertTrue(q1.isPinned)

        // Creating another goal should NOT be pinned
        repository.createGoal("Goal 2", 2000_00L, 200_00L, "Jun 2027")
        val g2 = repository.observeGoals().first().last()
        assertFalse("Goal 2 should not be pinned when 3 items are already pinned across board", g2.isPinned)

        // Creating another cap should NOT be pinned
        repository.addCap(2L, "Transport", 3000_00L)
        val c2 = repository.observeCaps().first().last()
        assertFalse("Cap 2 should not be pinned when 3 items are already pinned across board", c2.isPinned)
    }
}

