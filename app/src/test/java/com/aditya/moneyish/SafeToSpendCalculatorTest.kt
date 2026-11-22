package com.aditya.moneyish

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.SafeToSpendCalculator
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeToSpendCalculatorTest {

    private val dummyCategory = CategoryEntity(
        id = 1,
        name = "Food",
        type = "EXPENSE",
        isUserCreated = false,
        icon = "food",
    )

    private fun expense(
        id: Long = 1L,
        amountMinor: Long,
        timestamp: Long,
        isOneOff: Boolean = false,
        source: String = "MANUAL",
        note: String? = null,
    ) = TransactionWithCategory(
        transaction = TransactionEntity(
            id = id,
            type = "EXPENSE",
            amountMinor = amountMinor,
            currencyCode = "INR",
            categoryId = dummyCategory.id,
            timestamp = timestamp,
            createdAt = timestamp,
            updatedAt = timestamp,
            isOneOff = isOneOff,
            source = source,
            note = note,
        ),
        category = dummyCategory,
    )

    // 1. pool0 = ₹262 with 10 days left and nothing used: allowance 26, left 26, fromTomorrow 29.
    @Test
    fun testScenario1_pool262_10DaysLeft_nothingUsed() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 262_00L,
            spendBeforeTodayMinor = 0L,
            reservedBills0Minor = 0L,
            usedTodayMinor = 0L,
            unpaidBillsNowMinor = 0L,
            daysLeftIncludingToday = 10,
        )

        assertEquals(262_00L, calc.pool0Minor)
        assertEquals(26_00L, calc.todaysAllowanceMinor)
        assertEquals(26_00L, calc.displayedAllowanceMinor)
        assertEquals(0L, calc.usedTodayMinor)
        assertEquals(26_00L, calc.leftTodayMinor)
        assertFalse(calc.isOverToday)
        assertEquals(0L, calc.overTodayMinor)
        assertEquals(29_00L, calc.fromTomorrowMinor) // floor(262 / 9) = 29
    }

    // 2. Same day with ₹100 used: "₹74 over today", fromTomorrow 18.
    @Test
    fun testScenario2_pool262_10DaysLeft_100Used() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 262_00L,
            spendBeforeTodayMinor = 0L,
            reservedBills0Minor = 0L,
            usedTodayMinor = 100_00L,
            unpaidBillsNowMinor = 0L,
            daysLeftIncludingToday = 10,
        )

        assertEquals(26_00L, calc.todaysAllowanceMinor)
        assertEquals(100_00L, calc.usedTodayMinor)
        assertEquals(-74_00L, calc.leftTodayMinor)
        assertTrue(calc.isOverToday)
        assertEquals(74_00L, calc.overTodayMinor) // 100 - 26 = 74
        assertEquals(162_00L, calc.poolNowMinor)
        assertEquals(18_00L, calc.fromTomorrowMinor) // floor(162 / 9) = 18
    }

    // 3. ₹10 used: left 16.
    @Test
    fun testScenario3_pool262_10DaysLeft_10Used() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 262_00L,
            spendBeforeTodayMinor = 0L,
            reservedBills0Minor = 0L,
            usedTodayMinor = 10_00L,
            unpaidBillsNowMinor = 0L,
            daysLeftIncludingToday = 10,
        )

        assertEquals(26_00L, calc.todaysAllowanceMinor)
        assertEquals(10_00L, calc.usedTodayMinor)
        assertEquals(16_00L, calc.leftTodayMinor)
        assertFalse(calc.isOverToday)
        assertEquals(0L, calc.overTodayMinor)
    }

    // 4. A bill of ₹500 reserved at the start of the day and paid today: the allowance and usedToday are unchanged.
    @Test
    fun testScenario4_bill500ReservedAtStartAndPaidToday() {
        val startOfToday = 1_700_000_000_000L
        val monthKey = "2026-11"

        // Bill created before start of today, marked paid today
        val bill = RecurringBillEntity(
            id = 1L,
            title = "Electricity",
            amountMinor = 500_00L,
            dueDayOfMonth = 15,
            lastPaidMonthKey = monthKey,
            lastPaidTimestamp = startOfToday + 3600_000L,
            createdAt = startOfToday - 86400_000L,
        )

        // Transaction created when bill was paid
        val billTx = expense(
            id = 1L,
            amountMinor = 500_00L,
            timestamp = startOfToday + 3600_000L,
            source = "RECURRING_BILL",
            note = "Electricity",
        )

        // Everyday expense made today of ₹20
        val everydayTx = expense(
            id = 2L,
            amountMinor = 20_00L,
            timestamp = startOfToday + 7200_000L,
        )

        val calc = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 1_000_00L,
            monthTransactions = listOf(billTx, everydayTx),
            bills = listOf(bill),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )

        // Reserved bills at start of day was ₹500
        assertEquals(500_00L, calc.reservedBills0Minor)
        // Pool0 = 1000 - 500 = 500. Allowance = 500 / 10 = ₹50
        assertEquals(50_00L, calc.todaysAllowanceMinor)
        // Used today EXCLUDES the paid reserved bill; only ₹20
        assertEquals(20_00L, calc.usedTodayMinor)
        // Left today = 50 - 20 = 30
        assertEquals(30_00L, calc.leftTodayMinor)
    }

    // 5. A new bill added today: the allowance is unchanged, fromTomorrow goes down.
    @Test
    fun testScenario5_newBillAddedToday() {
        val startOfToday = 1_700_000_000_000L
        val monthKey = "2026-11"

        // Bill created TODAY (createdAt >= startOfToday)
        val newBill = RecurringBillEntity(
            id = 2L,
            title = "Internet",
            amountMinor = 300_00L,
            dueDayOfMonth = 20,
            createdAt = startOfToday + 1000L, // Added today
        )

        val calc = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 1_000_00L,
            monthTransactions = emptyList(),
            bills = listOf(newBill),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )

        // Not in reservedBills0 because it was added today!
        assertEquals(0L, calc.reservedBills0Minor)
        // Allowance is unchanged: 1000 / 10 = ₹100
        assertEquals(100_00L, calc.todaysAllowanceMinor)
        // poolNow subtracts unpaidBillsNow (300): 1000 - 0 - 300 = 700
        assertEquals(700_00L, calc.poolNowMinor)
        // fromTomorrow goes down: floor(700 / 9) = ₹77 (without new bill it would be 1000 / 9 = ₹111)
        assertEquals(77_00L, calc.fromTomorrowMinor)
    }

    // 6. Bills larger than the pool: allowance 0 with the bills message and no negative figure.
    @Test
    fun testScenario6_billsLargerThanPool() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 300_00L,
            spendBeforeTodayMinor = 100_00L,
            reservedBills0Minor = 500_00L, // Bills 500 > pool 200
            usedTodayMinor = 0L,
            unpaidBillsNowMinor = 500_00L,
            daysLeftIncludingToday = 10,
        )

        assertEquals(0L, calc.todaysAllowanceMinor)
        assertEquals(0L, calc.leftTodayMinor)
        assertFalse(calc.isOverToday)
        assertTrue(calc.billsCoverRemainder)
        assertFalse(calc.budgetUsedUp)
    }

    // 7. Budget used up this month.
    @Test
    fun testScenario7_budgetUsedUp() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 500_00L,
            spendBeforeTodayMinor = 550_00L, // Already spent more than budget
            reservedBills0Minor = 0L,
            usedTodayMinor = 0L,
            unpaidBillsNowMinor = 0L,
            daysLeftIncludingToday = 5,
        )

        assertEquals(0L, calc.todaysAllowanceMinor)
        assertEquals(0L, calc.leftTodayMinor)
        assertTrue(calc.budgetUsedUp)
        assertFalse(calc.billsCoverRemainder)
    }

    // 8. Last day of the month: no fromTomorrow line.
    @Test
    fun testScenario8_lastDayOfMonth_noFromTomorrow() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 100_00L,
            spendBeforeTodayMinor = 0L,
            reservedBills0Minor = 0L,
            usedTodayMinor = 20_00L,
            unpaidBillsNowMinor = 0L,
            daysLeftIncludingToday = 1, // Last day!
        )

        assertEquals(100_00L, calc.todaysAllowanceMinor)
        assertEquals(80_00L, calc.leftTodayMinor)
        assertNull(calc.fromTomorrowMinor) // null on last day!
    }

    // 9. The 1st of the month.
    @Test
    fun testScenario9_firstDayOfMonth() {
        val calc = SafeToSpendCalculator.calculate(
            everydayBudgetMinor = 3_000_00L,
            spendBeforeTodayMinor = 0L,
            reservedBills0Minor = 0L,
            usedTodayMinor = 0L,
            unpaidBillsNowMinor = 0L,
            daysLeftIncludingToday = 30,
        )

        assertEquals(100_00L, calc.todaysAllowanceMinor) // 3000 / 30 = 100
        assertEquals(100_00L, calc.leftTodayMinor)
        assertEquals(103_00L, calc.fromTomorrowMinor) // floor(3000 / 29) = 103
    }

    // 10. Midnight rollover and timezone change.
    @Test
    fun testScenario10_midnightRolloverAndTimezone() {
        val zoneKolkata = ZoneId.of("Asia/Kolkata")
        val zoneUtc = ZoneId.of("UTC")
        val date = LocalDate.of(2026, 11, 15)

        val startKolkata = Periods.toMillis(date, zoneKolkata)
        val startUtc = Periods.toMillis(date, zoneUtc)

        // Start times differ by timezone offset
        assertTrue(startKolkata != startUtc)

        // Midnight rollover to next day (16th)
        val nextDate = date.plusDays(1)
        val nextStartKolkata = Periods.toMillis(nextDate, zoneKolkata)
        assertEquals(86400_000L, nextStartKolkata - startKolkata)
    }

    // 11. Editing or deleting a transaction made today recalculates correctly.
    @Test
    fun testScenario11_editingOrDeletingTransactionMadeToday() {
        val startOfToday = 1_700_000_000_000L
        val monthKey = "2026-11"

        // Initial transaction made today of ₹100
        val tx100 = expense(id = 1L, amountMinor = 100_00L, timestamp = startOfToday + 5000L)

        val calcBefore = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 262_00L,
            monthTransactions = listOf(tx100),
            bills = emptyList(),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )
        assertEquals(100_00L, calcBefore.usedTodayMinor)
        assertTrue(calcBefore.isOverToday)
        assertEquals(74_00L, calcBefore.overTodayMinor)

        // Edited transaction to ₹50
        val tx50 = expense(id = 1L, amountMinor = 50_00L, timestamp = startOfToday + 5000L)
        val calcAfterEdit = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 262_00L,
            monthTransactions = listOf(tx50),
            bills = emptyList(),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )
        assertEquals(50_00L, calcAfterEdit.usedTodayMinor)
        assertTrue(calcAfterEdit.isOverToday)
        assertEquals(24_00L, calcAfterEdit.overTodayMinor)

        // Deleted transaction (empty)
        val calcAfterDelete = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 262_00L,
            monthTransactions = emptyList(),
            bills = emptyList(),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )
        assertEquals(0L, calcAfterDelete.usedTodayMinor)
        assertFalse(calcAfterDelete.isOverToday)
        assertEquals(26_00L, calcAfterDelete.leftTodayMinor)
    }

    // 12. A back-dated earlier transaction changes today's allowance, which is expected.
    @Test
    fun testScenario12_backdatedTransactionChangesAllowance() {
        val startOfToday = 1_700_000_000_000L
        val monthKey = "2026-11"

        val calcNoEarlier = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 500_00L,
            monthTransactions = emptyList(),
            bills = emptyList(),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )
        assertEquals(50_00L, calcNoEarlier.todaysAllowanceMinor)

        // Add back-dated transaction from yesterday
        val yesterdayTx = expense(id = 1L, amountMinor = 100_00L, timestamp = startOfToday - 3600_000L)
        val calcWithEarlier = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 500_00L,
            monthTransactions = listOf(yesterdayTx),
            bills = emptyList(),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )
        // Pool is now 500 - 100 = 400. Allowance = 400 / 10 = ₹40
        assertEquals(40_00L, calcWithEarlier.todaysAllowanceMinor)
    }

    // 13. A set-aside payment made today changes nothing.
    @Test
    fun testScenario13_setAsidePaymentMadeTodayChangesNothing() {
        val startOfToday = 1_700_000_000_000L
        val monthKey = "2026-11"

        // One-off transaction (set-aside) made today
        val oneOffTx = expense(
            id = 1L,
            amountMinor = 2_000_00L,
            timestamp = startOfToday + 1000L,
            isOneOff = true,
        )

        val calc = SafeToSpendCalculator.calculateFromData(
            everydayBudgetMinor = 262_00L,
            monthTransactions = listOf(oneOffTx),
            bills = emptyList(),
            startOfTodayMillis = startOfToday,
            daysLeftIncludingToday = 10,
            daysInMonth = 30,
            currentMonthKey = monthKey,
        )

        // Allowance and usedToday are unchanged!
        assertEquals(26_00L, calc.todaysAllowanceMinor)
        assertEquals(0L, calc.usedTodayMinor)
        assertEquals(26_00L, calc.leftTodayMinor)
    }

    // Backward compatibility tests for calculateSafeToSpendPerDay
    @Test
    fun testCalculateSafeToSpendPerDay_withBillsSetAside() {
        val res = SafeToSpendCalculator.calculateSafeToSpendPerDay(
            everydayBudgetLeft = 10_000_00L,
            unpaidBillsDueThisMonth = 2_000_00L,
            daysLeftIncludingToday = 10,
        )
        assertEquals(800_00L, res.safeToSpendPerDayMinor)
        assertFalse(res.billsCoverRemainder)
        assertTrue(res.hasBudget)
    }

    @Test
    fun testCalculateSafeToSpendPerDay_wholeRupeesOnly() {
        val res = SafeToSpendCalculator.calculateSafeToSpendPerDay(
            everydayBudgetLeft = 5_000_00L,
            unpaidBillsDueThisMonth = 1_234_00L,
            daysLeftIncludingToday = 7,
        )
        assertEquals(538_00L, res.safeToSpendPerDayMinor)
        assertEquals(0L, res.safeToSpendPerDayMinor % 100L)
    }
}
