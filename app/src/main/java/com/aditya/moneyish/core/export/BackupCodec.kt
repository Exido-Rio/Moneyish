package com.aditya.moneyish.core.export

import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * On-disk JSON schema for export/import (the encrypted database cannot move
 * between phones). Versioned with [BackupDto.schemaVersion]; decoding a file
 * with a higher version is rejected, never guessed at.
 */
@Serializable
data class BackupDto(
    val schemaVersion: Int = SCHEMA_VERSION,
    @SerialName("exportedAtEpochMillis") val exportedAt: Long,
    val homeCurrencyCode: String,
    val openingBalanceMinor: Long,
    val monthlyBudgets: List<BudgetDto> = emptyList(),
    val userCategories: List<CategoryDto> = emptyList(),
    val transactions: List<TransactionDto> = emptyList(),
    val recurringBills: List<RecurringBillDto> = emptyList(),
    val goals: List<SavingsGoal> = emptyList(),
    val caps: List<CategoryCap> = emptyList(),
    val quitTrackers: List<QuitTracker> = emptyList(),
    val habits: List<FinancialHabit> = emptyList(),
    val pinnedItems: List<PinnedItemDto> = emptyList(),
    val appSettings: Map<String, String> = emptyMap(),
) {
    companion object { const val SCHEMA_VERSION = 2 }
}

@Serializable
data class BudgetDto(
    val monthKey: String,
    val amountMinor: Long,
    val currencyCode: String,
)

@Serializable
data class CategoryDto(
    val id: Long,
    val name: String,
    val type: String,
    val icon: String? = null,
)

@Serializable
data class TransactionDto(
    val type: String,
    val amountMinor: Long,
    val currencyCode: String,
    val fxRate: String? = null,
    val categoryId: Long,
    val note: String? = null,
    val timestamp: Long,
    val source: String = "MANUAL",
    val externalRef: String? = null,
    val isOneOff: Boolean = false,
    val captureFlag: String? = null,
    val utrRef: String? = null,
)

@Serializable
data class RecurringBillDto(
    val id: Long = 0,
    val title: String,
    val amountMinor: Long,
    val dueDayOfMonth: Int,
    val categoryId: Long = 6L,
    val accountName: String = "Bank",
    val lastPaidMonthKey: String? = null,
    val createdAt: Long = 0L,
    val lastPaidTimestamp: Long? = null,
)

@Serializable
data class PinnedItemDto(
    val type: String,
    val refId: String,
    val position: Int = 0,
)

object BackupCodec {

    val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = false
        encodeDefaults = true
    }

    fun encode(data: BackupDto): String = json.encodeToString(BackupDto.serializer(), data)

    fun decode(text: String): BackupDto {
        val data = json.decodeFromString(BackupDto.serializer(), text)
        require(data.schemaVersion <= BackupDto.SCHEMA_VERSION) {
            "Backup schema v${data.schemaVersion} is newer than this app supports (v${BackupDto.SCHEMA_VERSION})"
        }
        return data
    }
}
