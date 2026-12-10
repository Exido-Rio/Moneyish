package com.aditya.moneyish.core.database

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class TransactionWithCategory(
    @Embedded val transaction: TransactionEntity,
    @Embedded(prefix = "cat_") val category: CategoryEntity,
)

data class CategoryTotal(
    val categoryId: Long,
    val categoryName: String,
    val totalMinor: Long,
)

data class RecentNote(
    val note: String,
    val categoryId: Long,
    val type: String,
    val lastUsed: Long,
)

@Dao
interface TransactionDao {

    @Upsert
    suspend fun upsert(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun byId(id: Long): TransactionEntity?

    @Query(
        """
        SELECT t.*, c.id AS cat_id, c.name AS cat_name, c.type AS cat_type, c.isUserCreated AS cat_isUserCreated, c.icon AS cat_icon
        FROM transactions t INNER JOIN categories c ON c.id = t.categoryId
        ORDER BY t.timestamp DESC LIMIT :limit
        """,
    )
    fun observeRecentWithCategory(limit: Int): Flow<List<TransactionWithCategory>>

    @Query(
        """
        SELECT t.*, c.id AS cat_id, c.name AS cat_name, c.type AS cat_type, c.isUserCreated AS cat_isUserCreated, c.icon AS cat_icon
        FROM transactions t INNER JOIN categories c ON c.id = t.categoryId
        WHERE t.timestamp BETWEEN :startMillis AND :endMillis
        ORDER BY t.timestamp DESC
        """,
    )
    fun observeBetweenWithCategory(startMillis: Long, endMillis: Long): Flow<List<TransactionWithCategory>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observeById(id: Long): Flow<TransactionEntity?>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE type = :type AND timestamp BETWEEN :startMillis AND :endMillis
        """,
    )
    fun observeSumBetween(type: String, startMillis: Long, endMillis: Long): Flow<Long>

    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE type = :type AND timestamp BETWEEN :startMillis AND :endMillis
        """,
    )
    suspend fun sumBetween(type: String, startMillis: Long, endMillis: Long): Long

    @Query("SELECT COALESCE(SUM(amountMinor), 0) FROM transactions WHERE type = :type")
    fun observeSumAllTime(type: String): Flow<Long>

    @Query("SELECT * FROM transactions ORDER BY timestamp ASC")
    suspend fun all(): List<TransactionEntity>

    @Query("DELETE FROM transactions")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM transactions")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM transactions")
    fun observeCount(): Flow<Int>

    @Query("SELECT MIN(timestamp) FROM transactions")
    fun observeEarliestTimestamp(): Flow<Long?>

    @Query(
        """
        SELECT * FROM transactions
        WHERE timestamp BETWEEN :startMillis AND :endMillis
        ORDER BY timestamp ASC
        """,
    )
    fun observeBetween(startMillis: Long, endMillis: Long): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT t.categoryId AS categoryId, c.name AS categoryName,
               SUM(t.amountMinor) AS totalMinor
        FROM transactions t INNER JOIN categories c ON c.id = t.categoryId
        WHERE t.type = 'EXPENSE' AND t.timestamp BETWEEN :startMillis AND :endMillis
        GROUP BY t.categoryId ORDER BY totalMinor DESC
        """,
    )
    fun observeCategoryTotalsBetween(startMillis: Long, endMillis: Long): Flow<List<CategoryTotal>>

    @Query(
        """
        SELECT note, categoryId, type, MAX(timestamp) AS lastUsed
        FROM transactions
        WHERE note IS NOT NULL AND TRIM(note) != ''
        GROUP BY lower(trim(note)), type
        ORDER BY lastUsed DESC
        LIMIT 250
        """,
    )
    fun observeRecentNotes(): Flow<List<RecentNote>>

    @Query("SELECT * FROM transactions WHERE utrRef = :utrRef LIMIT 1")
    suspend fun findByUtrRef(utrRef: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE externalRef = :externalRef LIMIT 1")
    suspend fun findByExternalRef(externalRef: String): TransactionEntity?

    @Query(
        """
        SELECT * FROM transactions
        WHERE source = 'CAPTURE'
          AND amountMinor = :amountMinor
          AND timestamp BETWEEN :startMillis AND :endMillis
        ORDER BY timestamp DESC
        """,
    )
    suspend fun findRecentCapturedMatches(
        startMillis: Long,
        endMillis: Long,
        amountMinor: Long,
    ): List<TransactionEntity>

    @Query("UPDATE transactions SET captureFlag = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun clearCaptureFlag(id: Long, updatedAt: Long)

    @Query("UPDATE transactions SET isOneOff = :isOneOff, captureFlag = NULL, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setOneOffAndClearFlag(id: Long, isOneOff: Boolean, updatedAt: Long)

    @Query("UPDATE transactions SET note = :note, utrRef = COALESCE(:utrRef, utrRef), externalRef = COALESCE(:externalRef, externalRef), updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateCapturedDetails(
        id: Long,
        note: String,
        utrRef: String?,
        externalRef: String?,
        updatedAt: Long,
    )

    @Query("SELECT * FROM transactions WHERE source = 'CAPTURE' AND note IS NOT NULL")
    suspend fun allCaptured(): List<TransactionEntity>

    @Query("UPDATE transactions SET note = :note, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateNote(id: Long, note: String, updatedAt: Long)
}

@Dao
interface CategoryDao {

    @Query("SELECT * FROM categories ORDER BY type DESC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE type = :type ORDER BY name ASC")
    fun observeByType(type: String): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun byId(id: Long): CategoryEntity?

    @Query("SELECT * FROM categories WHERE type = :type AND lower(name) = lower(:name) LIMIT 1")
    suspend fun byNameForType(name: String, type: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int

    @Insert
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Upsert
    suspend fun upsert(category: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE isUserCreated = 1")
    suspend fun clearUserCreated()
}

@Dao
interface BudgetDao {

    @Query("SELECT * FROM monthly_budgets WHERE monthKey = :monthKey")
    fun observeForMonth(monthKey: String): Flow<MonthlyBudgetEntity?>

    @Query("SELECT * FROM monthly_budgets WHERE monthKey = :monthKey")
    suspend fun forMonth(monthKey: String): MonthlyBudgetEntity?

    @Upsert
    suspend fun upsert(budget: MonthlyBudgetEntity)

    @Query("DELETE FROM monthly_budgets")
    suspend fun clearAll()

    @Query("SELECT * FROM monthly_budgets")
    suspend fun all(): List<MonthlyBudgetEntity>
}

@Dao
interface SettingsDao {

    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    fun observeValue(key: String): Flow<String?>

    @Query("SELECT value FROM app_settings WHERE `key` = :key")
    suspend fun value(key: String): String?

    @Upsert
    suspend fun put(setting: AppSettingEntity)

    @Query("DELETE FROM app_settings")
    suspend fun clearAll()

    @Query("SELECT * FROM app_settings")
    suspend fun all(): List<AppSettingEntity>
}

@Dao
interface RecurringBillDao {

    @Query("SELECT * FROM recurring_bills ORDER BY dueDayOfMonth ASC")
    fun observeAll(): Flow<List<RecurringBillEntity>>

    @Query("SELECT * FROM recurring_bills WHERE id = :id")
    suspend fun byId(id: Long): RecurringBillEntity?

    @Upsert
    suspend fun upsert(bill: RecurringBillEntity): Long

    @Query("DELETE FROM recurring_bills WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE recurring_bills SET lastPaidMonthKey = :monthKey, lastPaidTimestamp = :timestamp WHERE id = :id")
    suspend fun markPaidForMonth(id: Long, monthKey: String?, timestamp: Long? = null)

    @Query("SELECT * FROM recurring_bills")
    suspend fun all(): List<RecurringBillEntity>

    @Query("DELETE FROM recurring_bills")
    suspend fun clearAll()
}

@Dao
interface PinnedItemDao {

    @Query("SELECT * FROM pinned_items ORDER BY position ASC")
    fun observeAll(): Flow<List<PinnedItemEntity>>

    @Query("SELECT * FROM pinned_items WHERE type = :type AND refId = :refId LIMIT 1")
    suspend fun get(type: String, refId: String): PinnedItemEntity?

    @Upsert
    suspend fun upsert(item: PinnedItemEntity)

    @Query("DELETE FROM pinned_items WHERE type = :type AND refId = :refId")
    suspend fun delete(type: String, refId: String)

    @Query("DELETE FROM pinned_items")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM pinned_items")
    fun observeCount(): Flow<Int>
}
