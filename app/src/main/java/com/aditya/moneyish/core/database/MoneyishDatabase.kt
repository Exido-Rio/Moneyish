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
        RecurringBillEntity::class,
        PinnedItemEntity::class,
    ],
    version = 8,
    exportSchema = false,
)
abstract class MoneyishDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun budgetDao(): BudgetDao
    abstract fun settingsDao(): SettingsDao
    abstract fun recurringBillDao(): RecurringBillDao
    abstract fun pinnedItemDao(): PinnedItemDao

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

        /**
         * v2 → v3: curated category set with icons. Old fine-grained seeds are
         * merged into broad groups and existing transactions remapped:
         * Food(1)←[Food&Dining 1, Groceries 2] · Lifestyle(2)←[Subscriptions 8,
         * Entertainment 10] · Transport(3)←[Transport 3, Fuel 4, Travel 11] ·
         * Health(4)←[9] · Shopping(5)←[5] · Housing(6)←[Bills 6, Rent 7] ·
         * Financial(7)←[Transfers 13, Savings 14] · Miscellaneous(8)←[Education 12,
         * Other 15] · Income(100)←[Salary 100, Other income 101]. User-created
         * categories keep their ids; the table gains an `icon` column.
         */
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `categories` ADD COLUMN `icon` TEXT")
                db.execSQL(
                    "UPDATE `transactions` SET `categoryId` = CASE `categoryId`" +
                        " WHEN 1 THEN 1 WHEN 2 THEN 1" +
                        " WHEN 3 THEN 3 WHEN 4 THEN 3 WHEN 11 THEN 3" +
                        " WHEN 5 THEN 5" +
                        " WHEN 6 THEN 6 WHEN 7 THEN 6" +
                        " WHEN 8 THEN 2 WHEN 10 THEN 2" +
                        " WHEN 9 THEN 4" +
                        " WHEN 12 THEN 8 WHEN 15 THEN 8" +
                        " WHEN 13 THEN 7 WHEN 14 THEN 7" +
                        " WHEN 100 THEN 100 WHEN 101 THEN 100" +
                        " ELSE `categoryId` END" +
                        " WHERE `categoryId` IN (1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,100,101)",
                )
                db.execSQL("DELETE FROM `categories` WHERE `isUserCreated` = 0")
                db.execSQL(
                    "INSERT INTO `categories` (`id`,`name`,`type`,`isUserCreated`,`icon`) VALUES" +
                        " (1,'Food','EXPENSE',0,'food')," +
                        " (2,'Lifestyle','EXPENSE',0,'bubbles')," +
                        " (3,'Transport','EXPENSE',0,'car')," +
                        " (4,'Health','EXPENSE',0,'heart')," +
                        " (5,'Shopping','EXPENSE',0,'bag')," +
                        " (6,'Housing','EXPENSE',0,'home')," +
                        " (7,'Financial','EXPENSE',0,'money')," +
                        " (8,'Miscellaneous','EXPENSE',0,'dots')," +
                        " (100,'Income','INCOME',0,'money')",
                )
            }
        }

        /**
         * v3 → v4: recurring bills and subscription reminders.
         */
        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `recurring_bills` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`amountMinor` INTEGER NOT NULL, " +
                        "`dueDayOfMonth` INTEGER NOT NULL, " +
                        "`categoryId` INTEGER NOT NULL, " +
                        "`accountName` TEXT NOT NULL, " +
                        "`lastPaidMonthKey` TEXT, " +
                        "`createdAt` INTEGER NOT NULL)",
                )
            }
        }

        /**
         * v4 → v5: pinned_items(type, refId, position) table for Control & Insights pinned strip.
         */
        private val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `pinned_items` (" +
                        "`type` TEXT NOT NULL, " +
                        "`refId` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`type`, `refId`))",
                )
            }
        }

        /**
         * v5 → v6: transactions gain `isOneOff` flag (0 for regular everyday expense, 1 for one-off).
         */
        private val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `isOneOff` INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v6 → v7: recurring_bills gains `lastPaidTimestamp` to record when paid.
         */
        private val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `recurring_bills` ADD COLUMN `lastPaidTimestamp` INTEGER")
            }
        }

        /**
         * v7 → v8: transactions gain `captureFlag` and `utrRef` for structured duplicate/transfer
         * tagging and deterministic UTR deduplication, plus cleanup of legacy duplicate note prefixes.
         */
        private val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `captureFlag` TEXT")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `utrRef` TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_utrRef` ON `transactions` (`utrRef`)")
                db.execSQL(
                    "UPDATE `transactions` SET `captureFlag` = 'DUPLICATE', " +
                        "`note` = TRIM(SUBSTR(`note`, LENGTH('[Possible duplicate] ') + 1)) " +
                        "WHERE `note` LIKE '[Possible duplicate] %'",
                )
                db.execSQL(
                    "UPDATE `transactions` SET `captureFlag` = 'SELF_TRANSFER', " +
                        "`note` = TRIM(SUBSTR(`note`, LENGTH('[Possible transfer] ') + 1)) " +
                        "WHERE `note` LIKE '[Possible transfer] %'",
                )
            }
        }

        val ALL_MIGRATIONS = arrayOf<androidx.room.migration.Migration>(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
        )
    }
}

/**
 * Seeds the starter categories with STABLE IDs on first run. The UI and
 * transactions reference these IDs; user-created categories continue
 * after them. Never hardcode category names in the UI.
 */
object CategorySeed {

    // Broad groups with stable ids: 1..8 spent, 100 earned. Icons are keys
    // resolved by CategoryIcons.
    val ALL: List<CategoryEntity> = listOf(
        CategoryEntity(id = 1, name = "Food", type = "EXPENSE", isUserCreated = false, icon = "food"),
        CategoryEntity(id = 2, name = "Lifestyle", type = "EXPENSE", isUserCreated = false, icon = "bubbles"),
        CategoryEntity(id = 3, name = "Transport", type = "EXPENSE", isUserCreated = false, icon = "car"),
        CategoryEntity(id = 4, name = "Health", type = "EXPENSE", isUserCreated = false, icon = "heart"),
        CategoryEntity(id = 5, name = "Shopping", type = "EXPENSE", isUserCreated = false, icon = "bag"),
        CategoryEntity(id = 6, name = "Housing", type = "EXPENSE", isUserCreated = false, icon = "home"),
        CategoryEntity(id = 7, name = "Financial", type = "EXPENSE", isUserCreated = false, icon = "money"),
        CategoryEntity(id = 8, name = "Miscellaneous", type = "EXPENSE", isUserCreated = false, icon = "dots"),
        CategoryEntity(id = 100, name = "Income", type = "INCOME", isUserCreated = false, icon = "money"),
    )

    fun onCreate(db: SupportSQLiteDatabase) {
        ALL.forEach { c ->
            db.execSQL(
                "INSERT INTO categories (id, name, type, isUserCreated, icon) VALUES (?, ?, ?, ?, ?)",
                arrayOf(c.id, c.name, c.type, if (c.isUserCreated) 1 else 0, c.icon),
            )
        }
    }
}
