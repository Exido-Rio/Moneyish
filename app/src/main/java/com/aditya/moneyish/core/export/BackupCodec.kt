package com.aditya.moneyish.core.export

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
) {
    companion object { const val SCHEMA_VERSION = 1 }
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
