package com.aditya.moneyish.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        MonthlyBudgetEntity::class,
        AppSettingEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class MoneyishDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        const val NAME = "moneyish.db"

        /**
         * v1 → v2: categories.id became AUTOINCREMENT (user-created rows now
         * get ids above the seeds). SQLite can't alter a PK in place, so the
         * table is rebuilt and copied — user data survives.
         */
        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `_new_categories` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        "`name` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`isUserCreated` INTEGER NOT NULL)",
                )
                db.execSQL(
                    "INSERT INTO `_new_categories` (`id`,`name`,`type`,`isUserCreated`) " +
                        "SELECT `id`,`name`,`type`,`isUserCreated` FROM `categories`",
                )
                db.execSQL("DROP TABLE `categories`")
                db.execSQL("ALTER TABLE `_new_categories` RENAME TO `categories`")
            }
        }

        val ALL_MIGRATIONS = arrayOf<androidx.room.migration.Migration>(MIGRATION_1_2)
    }
}

/**
 * Seeds the starter categories with STABLE IDs on first run. The UI and
 * transactions reference these IDs; user-created categories continue
 * after them. Never hardcode category names in the UI.
 */
object CategorySeed {

    // Stable expense IDs 1..15, income IDs 100..101.
    val ALL: List<CategoryEntity> = listOf(
        seeded(1, "Food & Dining"),
        seeded(2, "Groceries"),
        seeded(3, "Transport"),
        seeded(4, "Fuel"),
        seeded(5, "Shopping"),
        seeded(6, "Bills & Utilities"),
        seeded(7, "Rent"),
        seeded(8, "Subscriptions"),
        seeded(9, "Health"),
        seeded(10, "Entertainment"),
        seeded(11, "Travel"),
        seeded(12, "Education"),
        seeded(13, "Transfers"),
        seeded(14, "Savings & Investments"),
        seeded(15, "Other"),
        CategoryEntity(id = 100, name = "Salary", type = "INCOME", isUserCreated = false),
        CategoryEntity(id = 101, name = "Other income", type = "INCOME", isUserCreated = false),
    )

    private fun seeded(id: Long, name: String) =
        CategoryEntity(id = id, name = name, type = "EXPENSE", isUserCreated = false)

    fun onCreate(db: SupportSQLiteDatabase) {
        ALL.forEach { c ->
            db.execSQL(
                "INSERT INTO categories (id, name, type, isUserCreated) VALUES (?, ?, ?, ?)",
                arrayOf(c.id, c.name, c.type, if (c.isUserCreated) 1 else 0),
            )
        }
    }
}
