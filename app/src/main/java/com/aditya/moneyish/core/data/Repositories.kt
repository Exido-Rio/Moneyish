package com.aditya.moneyish.core.data

import com.aditya.moneyish.core.database.AppSettingEntity
import com.aditya.moneyish.core.database.CategoryDao
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillDao
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.MonthlyBudgetEntity
import com.aditya.moneyish.core.database.BudgetDao
import com.aditya.moneyish.core.database.SettingKeys
import com.aditya.moneyish.core.database.SettingsDao
import com.aditya.moneyish.core.database.CategoryTotal
import com.aditya.moneyish.core.database.TransactionDao
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class TransactionRepository(private val dao: TransactionDao) {
    fun observeRecent(limit: Int = 50): Flow<List<TransactionWithCategory>> =
        dao.observeRecentWithCategory(limit)

    suspend fun byId(id: Long): TransactionEntity? = dao.byId(id)

    suspend fun save(entity: TransactionEntity): Long = dao.upsert(entity)

    suspend fun delete(id: Long) = dao.deleteById(id)

    fun observeMonthTotal(type: TransactionType, startMillis: Long, endMillis: Long): Flow<Long> =
        dao.observeSumBetween(type.name, startMillis, endMillis)

    fun observeAllTimeTotal(type: TransactionType): Flow<Long> = dao.observeSumAllTime(type.name)

    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>> =
        dao.observeBetween(startMillis, endMillis)

    fun observeBetweenWithCategory(startMillis: Long, endMillis: Long): Flow<List<TransactionWithCategory>> =
        dao.observeBetweenWithCategory(startMillis, endMillis)

    fun observeCategoryTotals(startMillis: Long, endMillis: Long): Flow<List<CategoryTotal>> =
        dao.observeCategoryTotalsBetween(startMillis, endMillis)

    fun observeRecentNotes(): Flow<List<com.aditya.moneyish.core.database.RecentNote>> =
        dao.observeRecentNotes()

    fun observeCount(): Flow<Int> = dao.observeCount()

    fun observeEarliestTimestamp(): Flow<Long?> = dao.observeEarliestTimestamp()

    suspend fun findByUtrRef(utrRef: String): TransactionEntity? = dao.findByUtrRef(utrRef)

    suspend fun findByExternalRef(externalRef: String): TransactionEntity? = dao.findByExternalRef(externalRef)

    suspend fun findRecentCapturedMatches(
        startMillis: Long,
        endMillis: Long,
        amountMinor: Long,
    ): List<TransactionEntity> = dao.findRecentCapturedMatches(startMillis, endMillis, amountMinor)

    suspend fun clearCaptureFlag(id: Long) =
        dao.clearCaptureFlag(id, System.currentTimeMillis())

    suspend fun setOneOffAndClearFlag(id: Long, isOneOff: Boolean) =
        dao.setOneOffAndClearFlag(id, isOneOff, System.currentTimeMillis())

    suspend fun updateCapturedDetails(
        id: Long,
        note: String,
        utrRef: String?,
        externalRef: String?,
    ) = dao.updateCapturedDetails(id, note, utrRef, externalRef, System.currentTimeMillis())

    suspend fun cleanLegacyCapturedNotes(scrubber: (String) -> String): Int {
        val now = System.currentTimeMillis()
        var updatedCount = 0
        dao.allCaptured().forEach { tx ->
            val current = tx.note?.trim().orEmpty()
            if (current.isNotEmpty()) {
                val cleaned = scrubber(current).ifBlank {
                    if (tx.type == TransactionType.INCOME.name) "Received" else "Payment"
                }
                if (cleaned != current) {
                    dao.updateNote(tx.id, cleaned, now)
                    updatedCount++
                }
            }
        }
        return updatedCount
    }
}

class CategoryRepository(private val dao: CategoryDao) {
    fun observeByType(type: TransactionType): Flow<List<CategoryEntity>> =
        dao.observeByType(type.name)

    fun observeAll(): Flow<List<CategoryEntity>> = dao.observeAll()

    suspend fun byNameForType(name: String, type: TransactionType): CategoryEntity? =
        dao.byNameForType(name, type.name)

    /** Returns the new id, or -1 when a category with this name already exists. */
    suspend fun addUserCategory(name: String, type: TransactionType, icon: String?): Long {
        val trimmed = name.trim()
        if (dao.byNameForType(trimmed, type.name) != null) return -1L
        return dao.upsert(
            CategoryEntity(id = 0, name = trimmed, type = type.name, isUserCreated = true, icon = icon),
        )
    }
}

class BudgetRepository(private val dao: BudgetDao) {
    fun observeForMonth(monthKey: String): Flow<MonthlyBudgetEntity?> = dao.observeForMonth(monthKey)

    suspend fun setBudget(monthKey: String, amountMinor: Long, currencyCode: String) {
        dao.upsert(MonthlyBudgetEntity(monthKey, amountMinor, currencyCode))
    }
}

class SettingsRepository(private val dao: SettingsDao) {

    fun observeHomeCurrency(): Flow<String> =
        dao.observeValue(SettingKeys.HOME_CURRENCY).map { it ?: SettingKeys.DEFAULT_HOME_CURRENCY }

    fun observeOpeningBalanceMinor(): Flow<Long> =
        dao.observeValue(SettingKeys.OPENING_BALANCE_MINOR).map { it?.toLongOrNull() ?: 0L }

    suspend fun setHomeCurrency(code: String) = put(SettingKeys.HOME_CURRENCY, code)

    suspend fun setOpeningBalanceMinor(minor: Long) =
        put(SettingKeys.OPENING_BALANCE_MINOR, minor.toString())

    fun observeHomeRingMode(): Flow<String> =
        dao.observeValue(SettingKeys.HOME_RING_MODE).map { it ?: SettingKeys.DEFAULT_HOME_RING_MODE }

    suspend fun setHomeRingMode(mode: String) = put(SettingKeys.HOME_RING_MODE, mode)

    fun observeAutoCaptureEnabled(): Flow<Boolean> =
        dao.observeValue(SettingKeys.AUTO_CAPTURE_ENABLED).map { it?.toBooleanStrictOrNull() ?: false }

    suspend fun setAutoCaptureEnabled(enabled: Boolean) =
        put(SettingKeys.AUTO_CAPTURE_ENABLED, enabled.toString())

    fun observeReadTextEnabled(): Flow<Boolean> =
        dao.observeValue(SettingKeys.READ_TEXT_ENABLED).map { it?.toBooleanStrictOrNull() ?: false }

    suspend fun setReadTextEnabled(enabled: Boolean) =
        put(SettingKeys.READ_TEXT_ENABLED, enabled.toString())

    fun observeRemindersEnabled(): Flow<Boolean> =
        dao.observeValue(SettingKeys.REMINDERS_ENABLED).map { it?.toBooleanStrictOrNull() ?: false }

    suspend fun setRemindersEnabled(enabled: Boolean) =
        put(SettingKeys.REMINDERS_ENABLED, enabled.toString())

    fun observeHideAmountsWidgets(): Flow<Boolean> =
        dao.observeValue(SettingKeys.HIDE_AMOUNTS_WIDGETS).map { it?.toBooleanStrictOrNull() ?: false }

    suspend fun setHideAmountsWidgets(hide: Boolean) =
        put(SettingKeys.HIDE_AMOUNTS_WIDGETS, hide.toString())

    fun observeAppLockEnabled(): Flow<Boolean> =
        dao.observeValue(SettingKeys.APP_LOCK_ENABLED).map { it?.toBooleanStrictOrNull() ?: false }

    suspend fun setAppLockEnabled(enabled: Boolean) =
        put(SettingKeys.APP_LOCK_ENABLED, enabled.toString())

    fun observeAppLockTimeoutSeconds(): Flow<Int> =
        dao.observeValue(SettingKeys.APP_LOCK_TIMEOUT_SECONDS).map { it?.toIntOrNull() ?: 0 }

    suspend fun setAppLockTimeoutSeconds(seconds: Int) =
        put(SettingKeys.APP_LOCK_TIMEOUT_SECONDS, seconds.toString())

    fun observeBillReminderDaysAhead(): Flow<Int> =
        dao.observeValue(SettingKeys.BILL_REMINDER_DAYS_AHEAD).map { it?.toIntOrNull() ?: 2 }

    suspend fun setBillReminderDaysAhead(days: Int) =
        put(SettingKeys.BILL_REMINDER_DAYS_AHEAD, days.toString())

    fun observeBillReminderLateAlert(): Flow<Boolean> =
        dao.observeValue(SettingKeys.BILL_REMINDER_LATE_ALERT).map { it?.toBooleanStrictOrNull() ?: true }

    suspend fun setBillReminderLateAlert(enabled: Boolean) =
        put(SettingKeys.BILL_REMINDER_LATE_ALERT, enabled.toString())

    fun observeThemeMode(): Flow<String> =
        dao.observeValue(SettingKeys.THEME_MODE).map { it ?: "DARK" }

    suspend fun setThemeMode(mode: String) =
        put(SettingKeys.THEME_MODE, mode)

    fun observeLiquidGlassEnabled(): Flow<Boolean> =
        dao.observeValue(SettingKeys.LIQUID_GLASS_ENABLED).map {
            com.aditya.moneyish.core.design.LIQUID_GLASS_FEATURE_ENABLED &&
                (it?.toBooleanStrictOrNull() ?: false)
        }

    suspend fun setLiquidGlassEnabled(enabled: Boolean) =
        put(SettingKeys.LIQUID_GLASS_ENABLED, enabled.toString())

    fun observeLiquidGlassConfig(): Flow<com.aditya.moneyish.core.design.LiquidGlassConfig> =
        kotlinx.coroutines.flow.combine(
            observeLiquidGlassEnabled(),
            dao.observeValue(SettingKeys.LIQUID_GLASS_CONFIG),
        ) { enabled, raw ->
            val base = if (raw.isNullOrBlank()) {
                com.aditya.moneyish.core.design.LiquidGlassConfig()
            } else {
                runCatching {
                    glassJson.decodeFromString<com.aditya.moneyish.core.design.LiquidGlassConfig>(raw).clamped()
                }.getOrDefault(com.aditya.moneyish.core.design.LiquidGlassConfig())
            }
            base.copy(enabled = enabled).clamped()
        }

    suspend fun setLiquidGlassConfig(config: com.aditya.moneyish.core.design.LiquidGlassConfig) {
        val clamped = config.clamped()
        put(SettingKeys.LIQUID_GLASS_CONFIG, glassJson.encodeToString(clamped))
        put(SettingKeys.LIQUID_GLASS_ENABLED, clamped.enabled.toString())
    }

    private companion object {
        val glassJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    }

    fun observeStickyNotesRail(): Flow<String> =
        dao.observeValue(SettingKeys.STICKY_NOTES_RAIL).map { it ?: "RIGHT" }

    suspend fun setStickyNotesRail(side: String) =
        put(SettingKeys.STICKY_NOTES_RAIL, side)

    fun observeLastBackupTimestamp(): Flow<Long?> =
        dao.observeValue(SettingKeys.LAST_BACKUP_TIMESTAMP).map { it?.toLongOrNull() }

    suspend fun setLastBackupTimestamp(timestamp: Long) =
        put(SettingKeys.LAST_BACKUP_TIMESTAMP, timestamp.toString())

    fun observeAutoBackupEnabled(): Flow<Boolean> =
        dao.observeValue(SettingKeys.AUTO_BACKUP_ENABLED).map { it?.toBooleanStrictOrNull() ?: true }

    suspend fun setAutoBackupEnabled(enabled: Boolean) =
        put(SettingKeys.AUTO_BACKUP_ENABLED, enabled.toString())

    fun observeLastAutoBackupTimestamp(): Flow<Long?> =
        dao.observeValue(SettingKeys.LAST_AUTO_BACKUP_TIMESTAMP).map { it?.toLongOrNull() }

    suspend fun setLastAutoBackupTimestamp(timestamp: Long) =
        put(SettingKeys.LAST_AUTO_BACKUP_TIMESTAMP, timestamp.toString())

    fun observeCapturedPackages(): Flow<Set<String>> =
        dao.observeValue(SettingKeys.CAPTURED_PACKAGES).map { raw ->
            val effective = if (raw == null || raw == SettingKeys.OLD_DEFAULT_PACKAGES) {
                ""
            } else {
                raw
            }
            effective.split(",")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }

    suspend fun setCapturedPackages(packages: Set<String>) =
        put(SettingKeys.CAPTURED_PACKAGES, packages.joinToString(","))

    suspend fun addCapturedPackage(pkg: String) {
        val current = observeCapturedPackages().first()
        setCapturedPackages(current + pkg.trim())
    }

    suspend fun removeCapturedPackage(pkg: String) {
        val current = observeCapturedPackages().first()
        setCapturedPackages(current - pkg.trim())
    }

    fun observeDefaultCaptureAccount(): Flow<String> =
        dao.observeValue(SettingKeys.DEFAULT_CAPTURE_ACCOUNT)
            .map { it ?: SettingKeys.DEFAULT_CAPTURE_ACCOUNT_DEFAULT }

    suspend fun setDefaultCaptureAccount(account: String) =
        put(SettingKeys.DEFAULT_CAPTURE_ACCOUNT, account)

    suspend fun snapshotSettings(): Map<String, String> = dao.all().associate { it.key to it.value }

    suspend fun restoreSettings(values: Map<String, String>) {
        values.forEach { (k, v) -> dao.put(AppSettingEntity(k, v)) }
    }

    fun observeOnboardingCompleted(): Flow<Boolean> =
        dao.observeValue(SettingKeys.ONBOARDING_COMPLETED).map { it?.toBooleanStrictOrNull() ?: false }

    suspend fun isOnboardingCompletedOnce(): Boolean =
        dao.value(SettingKeys.ONBOARDING_COMPLETED)?.toBooleanStrictOrNull() ?: false

    suspend fun setOnboardingCompleted(completed: Boolean) =
        put(SettingKeys.ONBOARDING_COMPLETED, completed.toString())

    private suspend fun put(key: String, value: String) = dao.put(AppSettingEntity(key, value))
}

class RecurringBillRepository(
    private val dao: RecurringBillDao,
    private val transactionRepository: TransactionRepository,
) {
    fun observeAll(): Flow<List<RecurringBillEntity>> = dao.observeAll()

    suspend fun byId(id: Long): RecurringBillEntity? = dao.byId(id)

    suspend fun save(bill: RecurringBillEntity): Long = dao.upsert(bill)

    suspend fun delete(id: Long) = dao.deleteById(id)

    suspend fun markPaid(bill: RecurringBillEntity, monthKey: String, currencyCode: String): Long {
        val current = dao.byId(bill.id) ?: bill
        // Idempotency guard: never create duplicate expense if already marked paid for this month
        if (current.lastPaidMonthKey == monthKey) {
            return -1L
        }
        val now = System.currentTimeMillis()
        dao.markPaidForMonth(bill.id, monthKey, now)
        return transactionRepository.save(
            TransactionEntity(
                id = 0,
                type = TransactionType.EXPENSE.name,
                amountMinor = bill.amountMinor,
                currencyCode = currencyCode,
                categoryId = bill.categoryId,
                note = bill.title,
                timestamp = now,
                createdAt = now,
                updatedAt = now,
                source = "RECURRING_BILL",
            ),
        )
    }

    suspend fun unmarkPaid(billId: Long, previousMonthKey: String?, transactionId: Long) {
        dao.markPaidForMonth(billId, previousMonthKey, null)
        transactionRepository.delete(transactionId)
    }

    suspend fun all(): List<RecurringBillEntity> = dao.all()

    companion object {
        /**
         * Determines the initial [RecurringBillEntity.lastPaidMonthKey] when creating a bill.
         * If [dueDayOfMonth] is already earlier than [today].dayOfMonth and the user did not
         * opt in to [countForCurrentMonth], the bill starts from next month by marking the
         * current month as settled (with `lastPaidTimestamp = null`).
         */
        fun initialLastPaidMonthKeyForNewBill(
            dueDayOfMonth: Int,
            today: java.time.LocalDate = java.time.LocalDate.now(),
            countForCurrentMonth: Boolean = false,
        ): String? {
            val clampedDue = dueDayOfMonth.coerceIn(1, 31)
            val isEarlierThisMonth = clampedDue < today.dayOfMonth
            return if (isEarlierThisMonth && !countForCurrentMonth) {
                com.aditya.moneyish.core.money.Periods.monthKey(today)
            } else {
                null
            }
        }
    }
}
