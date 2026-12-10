package com.aditya.moneyish

import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.SettingsDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

class GoalRepositoryConcurrencyTest {

    private class DelayedFakeSettingsDao : SettingsDao {
        private val store = MutableStateFlow<Map<String, String>>(emptyMap())

        override fun observeValue(key: String): Flow<String?> =
            store.map { it[key] }

        override suspend fun value(key: String): String? {
            delay(5.milliseconds)
            return store.value[key]
        }

        override suspend fun put(setting: AppSettingEntity) {
            delay(5.milliseconds)
            synchronized(this) {
                val map = store.value.toMutableMap()
                map[setting.key] = setting.value
                store.value = map
            }
        }

        override suspend fun clearAll() {
            store.value = emptyMap()
        }

        override suspend fun all(): List<AppSettingEntity> =
            store.value.map { AppSettingEntity(it.key, it.value) }
    }

    @Test
    fun concurrentAddMoneyToGoal_doesNotLoseContributions() = runBlocking {
        val dao = DelayedFakeSettingsDao()
        val repository = GoalRepository(settingsDao = dao)

        val goal = repository.createGoal(
            name = "Emergency Fund",
            targetMinor = 100_000_00L,
            monthlyPaceMinor = 5_000_00L,
            targetDate = "Dec 2027",
        )

        val increments = 25
        val deltaMinor = 100_00L

        coroutineScope {
            repeat(increments) {
                launch(Dispatchers.Default) {
                    repository.addMoneyToGoal(goal.id, deltaMinor)
                }
            }
        }

        val updated = repository.observeGoals().first().single { it.id == goal.id }
        assertEquals(increments * deltaMinor, updated.savedAmountMinor)
    }

    @Test
    fun concurrentCreateGoal_preservesAllGoalsAndThreePinLimit() = runBlocking {
        val dao = DelayedFakeSettingsDao()
        val repository = GoalRepository(settingsDao = dao)

        coroutineScope {
            repeat(6) { idx ->
                launch(Dispatchers.Default) {
                    repository.createGoal(
                        name = "Goal $idx",
                        targetMinor = 10_000_00L,
                        monthlyPaceMinor = 1_000_00L,
                        targetDate = "Dec 2027",
                    )
                }
            }
        }

        val goals = repository.observeGoals().first()
        assertEquals(6, goals.size)
        assertEquals(3, goals.count { it.isPinned })
    }
}
