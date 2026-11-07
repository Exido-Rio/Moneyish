package com.aditya.moneyish

import com.aditya.moneyish.core.export.BackupCodec
import com.aditya.moneyish.core.export.BackupDto
import com.aditya.moneyish.core.export.BudgetDto
import com.aditya.moneyish.core.export.CategoryDto
import com.aditya.moneyish.core.export.TransactionDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCodecTest {

    private val backup = BackupDto(
        exportedAt = 1_000L,
        homeCurrencyCode = "INR",
        openingBalanceMinor = 50_000L,
        monthlyBudgets = listOf(BudgetDto("2026-11", 500_000L, "INR")),
        userCategories = listOf(CategoryDto(500, "Pets", "EXPENSE")),
        transactions = listOf(
            TransactionDto(
                type = "EXPENSE",
                amountMinor = 4_500L,
                currencyCode = "INR",
                fxRate = null,
                categoryId = 1,
                note = "Egg",
                timestamp = 1_500L,
                source = "MANUAL",
                externalRef = null,
            ),
            TransactionDto(
                type = "EXPENSE",
                amountMinor = 1_000L,
                currencyCode = "USD",
                fxRate = "83.123456",
                categoryId = 11,
                note = null,
                timestamp = 1_600L,
                source = "MANUAL",
                externalRef = null,
            ),
        ),
    )

    @Test
    fun `encode decode round-trip preserves all fields`() {
        val restored = BackupCodec.decode(BackupCodec.encode(backup))
        assertEquals(backup, restored)
    }

    @Test
    fun `rejects newer schema versions`() {
        val newer = backup.copy(schemaVersion = BackupDto.SCHEMA_VERSION + 1)
        val text = BackupCodec.encode(newer)
        assertThrows(IllegalArgumentException::class.java) { BackupCodec.decode(text) }
    }

    @Test
    fun `accepts older schema versions`() {
        val older = backup.copy(schemaVersion = 0)
        val restored = BackupCodec.decode(BackupCodec.encode(older))
        assertEquals(0, restored.schemaVersion)
    }

    @Test
    fun `rejects unknown fields by default`() {
        // typo-proof: importing a hand-edited file with a wrong field name fails loudly
        val text = """
            {"schemaVersion":1,"exportedAtEpochMillis":1,"homeCurencyCode":"INR","openingBalanceMinor":0}
        """.trimIndent()
        assertThrows(Exception::class.java) { BackupCodec.decode(text) }
    }
}
