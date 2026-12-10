package com.aditya.moneyish.core.export

import androidx.room.withTransaction
import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.MonthlyBudgetEntity
import com.aditya.moneyish.core.database.MoneyishDatabase
import com.aditya.moneyish.core.database.PinnedItemEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.SettingKeys
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Builds backup JSON from the database and restores from it. Import REPLACES
 * all data (the user flow is: export → wipe → import). Seeded categories are
 * re-created by the DB seed callback with their stable IDs; only
 * user-created categories travel inside the file.
 *
 * Backs up:
 * - Transactions & Budgets
 * - User Categories (with icons)
 * - Recurring Bills & Subscriptions
 * - Goals, Category Caps, Quit Trackers & Habits
 * - Pinned Items & App Settings
 */
class BackupManager(private val database: MoneyishDatabase) {

    private val transactionDao get() = database.transactionDao()
    private val categoryDao get() = database.categoryDao()
    private val budgetDao get() = database.budgetDao()
    private val settingsDao get() = database.settingsDao()
    private val recurringBillDao get() = database.recurringBillDao()
    private val pinnedItemDao get() = database.pinnedItemDao()

    private val jsonHelper = Json { ignoreUnknownKeys = true; prettyPrint = false }

    suspend fun buildBackup(): BackupDto {
        val settings = settingsDao.all().associate { it.key to it.value }

        val goals = settings[SettingKeys.KEY_GOALS]?.let { raw ->
            runCatching { jsonHelper.decodeFromString<List<SavingsGoal>>(raw) }.getOrNull()
        } ?: emptyList()

        val caps = settings[SettingKeys.KEY_CAPS]?.let { raw ->
            runCatching { jsonHelper.decodeFromString<List<CategoryCap>>(raw) }.getOrNull()
        } ?: emptyList()

        val quitTrackers = settings[SettingKeys.KEY_QUIT]?.let { raw ->
            runCatching { jsonHelper.decodeFromString<List<QuitTracker>>(raw) }.getOrNull()
        } ?: emptyList()

        val habits = settings[SettingKeys.KEY_HABITS]?.let { raw ->
            runCatching { jsonHelper.decodeFromString<List<FinancialHabit>>(raw) }.getOrNull()
        } ?: emptyList()

        val recurringBills = recurringBillDao.all().map {
            RecurringBillDto(
                id = it.id,
                title = it.title,
                amountMinor = it.amountMinor,
                dueDayOfMonth = it.dueDayOfMonth,
                categoryId = it.categoryId,
                accountName = it.accountName,
                lastPaidMonthKey = it.lastPaidMonthKey,
                createdAt = it.createdAt,
                lastPaidTimestamp = it.lastPaidTimestamp,
            )
        }

        val pinnedItems = pinnedItemDao.observeAll().first().map {
            PinnedItemDto(
                type = it.type,
                refId = it.refId,
                position = it.position,
            )
        }

        // Filter out transient runtime timestamps from settings map
        val transientKeys = setOf(
            SettingKeys.LAST_BACKUP_TIMESTAMP,
            SettingKeys.LAST_AUTO_BACKUP_TIMESTAMP,
        )
        val filteredSettings = settings.filterKeys { it !in transientKeys }

        return BackupDto(
            schemaVersion = BackupDto.SCHEMA_VERSION,
            exportedAt = System.currentTimeMillis(),
            homeCurrencyCode = settings[SettingKeys.HOME_CURRENCY] ?: SettingKeys.DEFAULT_HOME_CURRENCY,
            openingBalanceMinor = settings[SettingKeys.OPENING_BALANCE_MINOR]?.toLongOrNull() ?: 0L,
            monthlyBudgets = budgetDao.all().map { BudgetDto(it.monthKey, it.amountMinor, it.currencyCode) },
            userCategories = categoryDao.observeAll().first()
                .filter { it.isUserCreated }
                .map { CategoryDto(it.id, it.name, it.type, it.icon) },
            transactions = transactionDao.all().map {
                TransactionDto(
                    type = it.type,
                    amountMinor = it.amountMinor,
                    currencyCode = it.currencyCode,
                    fxRate = it.fxRate,
                    categoryId = it.categoryId,
                    note = it.note,
                    timestamp = it.timestamp,
                    source = it.source,
                    externalRef = it.externalRef,
                    isOneOff = it.isOneOff,
                    captureFlag = it.captureFlag,
                    utrRef = it.utrRef,
                )
            },
            recurringBills = recurringBills,
            goals = goals,
            caps = caps,
            quitTrackers = quitTrackers,
            habits = habits,
            pinnedItems = pinnedItems,
            appSettings = filteredSettings,
        )
    }

    suspend fun restore(text: String) {
        val backup = BackupCodec.decode(text)

        val settingsMap = backup.appSettings.toMutableMap()
        settingsMap[SettingKeys.HOME_CURRENCY] = backup.homeCurrencyCode
        settingsMap[SettingKeys.OPENING_BALANCE_MINOR] = backup.openingBalanceMinor.toString()

        if (backup.goals.isNotEmpty()) {
            settingsMap[SettingKeys.KEY_GOALS] = jsonHelper.encodeToString(backup.goals)
        }
        if (backup.caps.isNotEmpty()) {
            settingsMap[SettingKeys.KEY_CAPS] = jsonHelper.encodeToString(backup.caps)
        }
        if (backup.quitTrackers.isNotEmpty()) {
            settingsMap[SettingKeys.KEY_QUIT] = jsonHelper.encodeToString(backup.quitTrackers)
        }
        if (backup.habits.isNotEmpty()) {
            settingsMap[SettingKeys.KEY_HABITS] = jsonHelper.encodeToString(backup.habits)
        }

        replaceAll(
            transactions = backup.transactions.map {
                TransactionEntity(
                    type = it.type,
                    amountMinor = it.amountMinor,
                    currencyCode = it.currencyCode,
                    fxRate = it.fxRate,
                    categoryId = it.categoryId,
                    note = it.note,
                    timestamp = it.timestamp,
                    createdAt = it.timestamp,
                    updatedAt = it.timestamp,
                    source = it.source,
                    externalRef = it.externalRef,
                    isOneOff = it.isOneOff,
                    captureFlag = it.captureFlag,
                    utrRef = it.utrRef,
                )
            },
            budgets = backup.monthlyBudgets.map {
                MonthlyBudgetEntity(it.monthKey, it.amountMinor, it.currencyCode)
            },
            userCategories = backup.userCategories.map {
                CategoryEntity(id = it.id, name = it.name, type = it.type, isUserCreated = true, icon = it.icon)
            },
            recurringBills = backup.recurringBills.map {
                RecurringBillEntity(
                    id = it.id,
                    title = it.title,
                    amountMinor = it.amountMinor,
                    dueDayOfMonth = it.dueDayOfMonth,
                    categoryId = it.categoryId,
                    accountName = it.accountName,
                    lastPaidMonthKey = it.lastPaidMonthKey,
                    createdAt = if (it.createdAt > 0) it.createdAt else System.currentTimeMillis(),
                    lastPaidTimestamp = it.lastPaidTimestamp,
                )
            },
            pinnedItems = backup.pinnedItems.map {
                PinnedItemEntity(
                    type = it.type,
                    refId = it.refId,
                    position = it.position,
                )
            },
            settings = settingsMap,
        )
    }

    /** Wipes all user data; seeded categories stay. Used by "Wipe data". */
    suspend fun wipeAll() {
        replaceAll(
            transactions = emptyList(),
            budgets = emptyList(),
            userCategories = emptyList(),
            recurringBills = emptyList(),
            pinnedItems = emptyList(),
            settings = emptyMap(),
        )
    }

    /** Replace-all inside one Room transaction: a mid-restore failure can never half-wipe. */
    private suspend fun replaceAll(
        transactions: List<TransactionEntity>,
        budgets: List<MonthlyBudgetEntity>,
        userCategories: List<CategoryEntity>,
        recurringBills: List<RecurringBillEntity>,
        pinnedItems: List<PinnedItemEntity>,
        settings: Map<String, String>,
    ) = database.withTransaction {
        transactionDao.clearAll()
        budgetDao.clearAll()
        categoryDao.clearUserCreated()
        recurringBillDao.clearAll()
        pinnedItemDao.clearAll()
        settingsDao.clearAll()
        categoryDao.insertAll(userCategories)
        budgets.forEach { budgetDao.upsert(it) }
        transactions.forEach { transactionDao.upsert(it) }
        recurringBills.forEach { recurringBillDao.upsert(it) }
        pinnedItems.forEach { pinnedItemDao.upsert(it) }
        settings.forEach { (k, v) -> settingsDao.put(AppSettingEntity(k, v)) }
    }
}
