package com.aditya.moneyish.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A transaction (expense or income). Amounts are minor units (Long).
 * Currency fields exist from day one for travel mode:
 * - [currencyCode]: ISO 4217 of the amount as spent.
 * - [fxRate]: optional manual rate as decimal text (up to 6dp), meaning
 *   1 unit of [currencyCode] = N units of the home currency. Never Double.
 */
@Entity(
    tableName = "transactions",
    indices = [
        Index("timestamp"),
        Index("categoryId"),
        Index(value = ["externalRef"], unique = false),
        Index(value = ["utrRef"], unique = false),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // TransactionType.EXPENSE / INCOME
    val amountMinor: Long,
    val currencyCode: String,
    val fxRate: String? = null,
    val categoryId: Long,
    val note: String? = null,
    val timestamp: Long,
    val createdAt: Long,
    val updatedAt: Long,
    val source: String = "MANUAL", // MANUAL / CAPTURE
    val externalRef: String? = null, // dedupe key for capture
    val isOneOff: Boolean = false,
    val captureFlag: String? = null, // "DUPLICATE", "SELF_TRANSFER", "NEEDS_CATEGORY", or null
    val utrRef: String? = null,
)

/**
 * Categories are seeded with stable IDs in the database callback
 * (never hardcoded in the UI); users can add their own — user rows insert
 * with id=0 so SQLite auto-assigns the next id (always above the seeds).
 * [icon] is an optional icon key ("food", "car", …) chosen at creation.
 */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // TransactionType
    val isUserCreated: Boolean,
    val icon: String? = null,
)

/** Monthly budget for the home currency, keyed "2026-11". */
@Entity(tableName = "monthly_budgets")
data class MonthlyBudgetEntity(
    @PrimaryKey val monthKey: String,
    val amountMinor: Long,
    val currencyCode: String,
)

/**
 * Recurring bill / subscription reminder entity.
 * Tracks regular expenses like mobile recharge, broadband, rent, utilities.
 */
@Entity(tableName = "recurring_bills")
data class RecurringBillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountMinor: Long,
    val dueDayOfMonth: Int,
    val categoryId: Long = 6L,
    val accountName: String = "Bank",
    val lastPaidMonthKey: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val lastPaidTimestamp: Long? = null,
)

/** Tiny key-value settings (home currency, opening balance, …). */
@Entity(tableName = "app_settings")
data class AppSettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

/**
 * Pinned item entity: pinned_items(type, refId, position).
 * Pins selected goals, caps, habits, or quit trackers onto Control & Insights (max 3).
 */
@Entity(tableName = "pinned_items", primaryKeys = ["type", "refId"])
data class PinnedItemEntity(
    val type: String, // "GOAL", "CAP", "QUIT", "HABIT"
    val refId: String,
    val position: Int = 0,
)

object SettingKeys {
    const val HOME_CURRENCY = "home_currency_code"
    const val OPENING_BALANCE_MINOR = "opening_balance_minor"
    const val DEFAULT_HOME_CURRENCY = "INR"
    const val HOME_RING_MODE = "home_ring_mode"
    const val DEFAULT_HOME_RING_MODE = "LEFT_TO_SPEND"
    const val AUTO_CAPTURE_ENABLED = "auto_capture_enabled"
    const val READ_TEXT_ENABLED = "read_text_enabled"
    const val REMINDERS_ENABLED = "reminders_enabled"
    const val HIDE_AMOUNTS_WIDGETS = "hide_amounts_widgets"
    const val CAPTURED_PACKAGES = "captured_packages"
    const val DEFAULT_CAPTURED_PACKAGES = ""
    const val OLD_DEFAULT_PACKAGES =
        "com.google.android.apps.nbu.paisa.user,com.phonepe.app,net.one97.paytm,com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge,com.msf.kbank.mobile,com.dreamplug.androidapp,in.org.npci.upiapp,in.amazon.mShop.android.shopping"
    const val DEFAULT_CAPTURE_ACCOUNT = "default_capture_account"
    const val DEFAULT_CAPTURE_ACCOUNT_DEFAULT = "Bank"
    const val APP_LOCK_ENABLED = "app_lock_enabled"
    const val APP_LOCK_TIMEOUT_SECONDS = "app_lock_timeout_seconds"
    const val BILL_REMINDER_DAYS_AHEAD = "bill_reminder_days_ahead"
    const val BILL_REMINDER_LATE_ALERT = "bill_reminder_late_alert"
    const val THEME_MODE = "theme_mode"
    const val LIQUID_GLASS_ENABLED = "liquid_glass_enabled"
    const val LIQUID_GLASS_CONFIG = "liquid_glass_config_json"
    const val STICKY_NOTES_RAIL = "sticky_notes_rail"
    const val LAST_BACKUP_TIMESTAMP = "last_backup_timestamp"
    const val AUTO_BACKUP_ENABLED = "auto_backup_enabled"
    const val LAST_AUTO_BACKUP_TIMESTAMP = "last_auto_backup_timestamp"
    const val KEY_GOALS = "insights_savings_goals_json"
    const val KEY_CAPS = "insights_category_caps_json"
    const val KEY_QUIT = "insights_quit_trackers_json"
    const val KEY_HABITS = "insights_financial_habits_json"
    const val KEY_PINNED_TAB = "insights_active_pinned_tab"
    const val KEY_NOTE_PINNED = "insights_note_pinned_state"
    const val KEY_BOARD_ORDER = "focus_pinned_board_order"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
}
