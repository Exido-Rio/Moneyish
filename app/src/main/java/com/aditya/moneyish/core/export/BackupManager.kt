package com.aditya.moneyish.core.export

import androidx.room.withTransaction
import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.MonthlyBudgetEntity
import com.aditya.moneyish.core.database.MoneyishDatabase
import com.aditya.moneyish.core.database.SettingKeys
import com.aditya.moneyish.core.database.TransactionEntity
import kotlinx.coroutines.flow.first

/**
 * Builds backup JSON from the database and restores from it. Import REPLACES
 * all data (the user flow is: export → wipe → import). Seeded categories are
 * re-created by the DB seed callback with their stable IDs; only
 * user-created categories travel inside the file.
 */
class BackupManager(private val database: MoneyishDatabase) {

    private val transactionDao get() = database.transactionDao()
    private val categoryDao get() = database.categoryDao()
    private val budgetDao get() = database.budgetDao()
    private val settingsDao get() = database.settingsDao()

    suspend fun buildBackup(): BackupDto {
        val settings = settingsDao.all().associate { it.key to it.value }
        return BackupDto(
            exportedAt = System.currentTimeMillis(),
            homeCurrencyCode = settings[SettingKeys.HOME_CURRENCY] ?: SettingKeys.DEFAULT_HOME_CURRENCY,
            openingBalanceMinor = settings[SettingKeys.OPENING_BALANCE_MINOR]?.toLongOrNull() ?: 0L,
            monthlyBudgets = budgetDao.all().map { BudgetDto(it.monthKey, it.amountMinor, it.currencyCode) },
            userCategories = categoryDao.observeAll().first()
                .filter { it.isUserCreated }
                .map { CategoryDto(it.id, it.name, it.type) },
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
                )
            },
        )
    }

    suspend fun restore(text: String) {
        val backup = BackupCodec.decode(text)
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
                )
            },
            budgets = backup.monthlyBudgets.map {
                MonthlyBudgetEntity(it.monthKey, it.amountMinor, it.currencyCode)
            },
            userCategories = backup.userCategories.map {
                CategoryEntity(id = it.id, name = it.name, type = it.type, isUserCreated = true)
            },
            settings = buildMap {
                put(SettingKeys.HOME_CURRENCY, backup.homeCurrencyCode)
                put(SettingKeys.OPENING_BALANCE_MINOR, backup.openingBalanceMinor.toString())
            },
        )
    }

    /** Wipes all user data; seeded categories stay. Used by "Wipe data". */
    suspend fun wipeAll() {
        replaceAll(transactions = emptyList(), budgets = emptyList(), userCategories = emptyList(), settings = emptyMap())
    }

    /** Replace-all inside one Room transaction: a mid-restore failure can never half-wipe. */
    private suspend fun replaceAll(
        transactions: List<TransactionEntity>,
        budgets: List<MonthlyBudgetEntity>,
        userCategories: List<CategoryEntity>,
        settings: Map<String, String>,
    ) = database.withTransaction {
        transactionDao.clearAll()
        budgetDao.clearAll()
        categoryDao.clearUserCreated()
        settingsDao.clearAll()
        categoryDao.insertAll(userCategories)
        budgets.forEach { budgetDao.upsert(it) }
        transactions.forEach { transactionDao.upsert(it) }
        settings.forEach { (k, v) -> settingsDao.put(AppSettingEntity(k, v)) }
    }
}
