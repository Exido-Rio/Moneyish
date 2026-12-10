package com.aditya.moneyish

import com.aditya.moneyish.core.export.BackupCodec
import com.aditya.moneyish.core.export.BackupCrypto
import com.aditya.moneyish.core.export.BackupDto
import com.aditya.moneyish.core.export.BudgetDto
import com.aditya.moneyish.core.export.CategoryDto
import com.aditya.moneyish.core.export.PinnedItemDto
import com.aditya.moneyish.core.export.RecurringBillDto
import com.aditya.moneyish.core.export.TransactionDto
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.FinancialHabit
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class BackupCodecTest {

    private lateinit var ephemeralTestKey: SecretKey

    @Before
    fun setUpTestKey() {
        ephemeralTestKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        BackupCrypto.testKeyProvider = { ephemeralTestKey }
    }

    @After
    fun tearDownTestKey() {
        BackupCrypto.testKeyProvider = null
    }

    private val backup = BackupDto(
        schemaVersion = BackupDto.SCHEMA_VERSION,
        exportedAt = 1_000L,
        homeCurrencyCode = "INR",
        openingBalanceMinor = 50_000L,
        monthlyBudgets = listOf(BudgetDto("2026-11", 500_000L, "INR")),
        userCategories = listOf(CategoryDto(500, "Pets", "EXPENSE", "paw")),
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
        recurringBills = listOf(
            RecurringBillDto(
                id = 1L,
                title = "Wifi",
                amountMinor = 701_00L,
                dueDayOfMonth = 15,
                categoryId = 6L,
                accountName = "Bank",
            )
        ),
        goals = listOf(
            SavingsGoal(
                id = "goal-1",
                name = "Pixel 11",
                targetAmountMinor = 12_000_00L,
                savedAmountMinor = 1_000_00L,
                monthlyPaceMinor = 1_833_00L,
                targetDateMonthYear = "May 2027",
                isPinned = true,
            )
        ),
        caps = listOf(
            CategoryCap(
                id = "cap-1",
                categoryId = 6L,
                categoryName = "Housing",
                limitMinor = 2_000_00L,
                spentMinor = 1_750_00L,
                isPinned = true,
            )
        ),
        quitTrackers = listOf(
            QuitTracker(
                id = "quit-1",
                title = "Cigarette",
                startDateMillis = 1700000000000L,
                dailyCostMinor = 15_00L,
                isPinned = true,
            )
        ),
        habits = listOf(
            FinancialHabit(
                id = "habit-1",
                title = "Cook dinner",
                targetPillAmountMinor = 50_00L,
                streakDays = 5,
                isPinned = false,
            )
        ),
        pinnedItems = listOf(
            PinnedItemDto(type = "GOAL", refId = "goal-1", position = 0),
            PinnedItemDto(type = "CAP", refId = "cap-1", position = 1),
            PinnedItemDto(type = "QUIT", refId = "quit-1", position = 2),
        ),
        appSettings = mapOf(
            "home_ring_mode" to "LEFT_TO_SPEND",
            "theme_mode" to "DARK",
        ),
    )

    @Test
    fun `encode decode round-trip preserves all fields including goals bills and habits`() {
        val restored = BackupCodec.decode(BackupCodec.encode(backup))
        assertEquals(backup, restored)
        assertEquals(1, restored.goals.size)
        assertEquals("Pixel 11", restored.goals[0].name)
        assertEquals(1, restored.recurringBills.size)
        assertEquals("Wifi", restored.recurringBills[0].title)
        assertEquals(1, restored.caps.size)
        assertEquals(1, restored.quitTrackers.size)
        assertEquals(1, restored.habits.size)
        assertEquals(3, restored.pinnedItems.size)
    }

    @Test
    fun `backward compatible decoding of schema v1 json without goals or bills`() {
        val v1Json = """
            {
              "schemaVersion": 1,
              "exportedAtEpochMillis": 1000,
              "homeCurrencyCode": "INR",
              "openingBalanceMinor": 50000,
              "monthlyBudgets": [
                {
                  "monthKey": "2026-11",
                  "amountMinor": 500000,
                  "currencyCode": "INR"
                }
              ],
              "userCategories": [
                {
                  "id": 500,
                  "name": "Pets",
                  "type": "EXPENSE"
                }
              ],
              "transactions": []
            }
        """.trimIndent()

        val decoded = BackupCodec.decode(v1Json)
        assertEquals(1, decoded.schemaVersion)
        assertEquals("INR", decoded.homeCurrencyCode)
        assertEquals(1, decoded.userCategories.size)
        assertEquals(null, decoded.userCategories[0].icon)
        assertTrue(decoded.goals.isEmpty())
        assertTrue(decoded.recurringBills.isEmpty())
        assertTrue(decoded.caps.isEmpty())
        assertTrue(decoded.quitTrackers.isEmpty())
        assertTrue(decoded.habits.isEmpty())
        assertTrue(decoded.pinnedItems.isEmpty())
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

    @Test
    fun `backup crypto encrypts and decrypts payload correctly`() {
        val plainText = BackupCodec.encode(backup)
        val plainBytes = plainText.toByteArray(Charsets.UTF_8)

        val encryptedBytes = BackupCrypto.encrypt(plainBytes)
        assertTrue(BackupCrypto.isEncrypted(encryptedBytes))
        assertTrue(encryptedBytes.size > plainBytes.size)

        val decryptedBytes = BackupCrypto.decrypt(encryptedBytes)
        val restoredText = decryptedBytes.toString(Charsets.UTF_8)
        assertEquals(plainText, restoredText)

        val restoredBackup = BackupCodec.decode(restoredText)
        assertEquals(backup, restoredBackup)
    }

    @Test
    fun `backup crypto transparently passes unencrypted payload`() {
        val plainBytes = "{\"test\":123}".toByteArray(Charsets.UTF_8)
        assertFalse(BackupCrypto.isEncrypted(plainBytes))
        val output = BackupCrypto.decrypt(plainBytes)
        assertEquals("{\"test\":123}", output.toString(Charsets.UTF_8))
    }

    @Test
    fun `backup crypto fails closed when no keystore or test key provider is available`() {
        val plainBytes = "{\"test\":123}".toByteArray(Charsets.UTF_8)
        val encryptedBytes = BackupCrypto.encrypt(plainBytes)

        BackupCrypto.testKeyProvider = null
        assertThrows(Exception::class.java) { BackupCrypto.encrypt(plainBytes) }
        assertThrows(Exception::class.java) { BackupCrypto.decrypt(encryptedBytes) }
    }

    @Test
    fun `backup crypto requires minimum encrypted header size for snapshot detection`() {
        assertEquals(32, BackupCrypto.MIN_ENCRYPTED_BYTES)

        val emptyEncrypted = BackupCrypto.encrypt(ByteArray(0))
        assertEquals(BackupCrypto.MIN_ENCRYPTED_BYTES, emptyEncrypted.size)
        assertTrue(BackupCrypto.isEncrypted(emptyEncrypted))

        val payloadEncrypted = BackupCrypto.encrypt("{\"ok\":true}".toByteArray(Charsets.UTF_8))
        // A 20-byte prefix (old snapshot probe size) is insufficient for AES-GCM IV + tag
        assertFalse(BackupCrypto.isEncrypted(payloadEncrypted.copyOf(20)))
        assertFalse(BackupCrypto.isEncrypted(payloadEncrypted.copyOf(BackupCrypto.MIN_ENCRYPTED_BYTES - 1)))
        assertTrue(BackupCrypto.isEncrypted(payloadEncrypted.copyOf(BackupCrypto.MIN_ENCRYPTED_BYTES)))
    }

    @Test
    fun `round-trips utrRef and captureFlag and remains backward compatible without them`() {
        val capturedTx = TransactionDto(
            type = "EXPENSE",
            amountMinor = 49_900L,
            currencyCode = "INR",
            fxRate = null,
            categoryId = 8L,
            note = "Commudle",
            timestamp = 2_000L,
            source = "AUTO_KOTAK",
            externalRef = "utr_432109876543",
            utrRef = "432109876543",
            captureFlag = "DUPLICATE",
        )
        val withCapture = backup.copy(transactions = backup.transactions + capturedTx)
        val decoded = BackupCodec.decode(BackupCodec.encode(withCapture))
        assertEquals(withCapture, decoded)
        assertEquals("432109876543", decoded.transactions.last().utrRef)
        assertEquals("DUPLICATE", decoded.transactions.last().captureFlag)

        val v2WithoutCaptureMeta = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMillis": 1000,
              "homeCurrencyCode": "INR",
              "openingBalanceMinor": 0,
              "transactions": [
                {
                  "type": "EXPENSE",
                  "amountMinor": 35000,
                  "currencyCode": "INR",
                  "categoryId": 1,
                  "note": "Swiggy",
                  "timestamp": 1700000000000,
                  "source": "AUTO_GPAY"
                }
              ]
            }
        """.trimIndent()
        val legacyDecoded = BackupCodec.decode(v2WithoutCaptureMeta)
        assertEquals(1, legacyDecoded.transactions.size)
        assertEquals(null, legacyDecoded.transactions[0].utrRef)
        assertEquals(null, legacyDecoded.transactions[0].captureFlag)
    }
}
