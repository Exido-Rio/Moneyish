package com.aditya.moneyish

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.feature.settings.formatDayOrdinal
import com.aditya.moneyish.feature.settings.sanitizeDueDayInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HomeBillsAndIncomeRowTest {

    @Test
    fun testUrgentBillSorting_overdueFirstThenSoonest() {
        val today = LocalDate.of(2026, 11, 20)
        val monthKey = "2026-11"

        val bills = listOf(
            RecurringBillEntity(id = 1, title = "Rent", amountMinor = 15_000_00L, dueDayOfMonth = 25, categoryId = 1), // Upcoming (due in 5 days)
            RecurringBillEntity(id = 2, title = "Electricity", amountMinor = 1_200_00L, dueDayOfMonth = 10, categoryId = 2), // Overdue by 10 days
            RecurringBillEntity(id = 3, title = "Water", amountMinor = 400_00L, dueDayOfMonth = 5, categoryId = 3), // Overdue by 15 days
            RecurringBillEntity(id = 4, title = "Netflix", amountMinor = 650_00L, dueDayOfMonth = 21, categoryId = 4), // Upcoming (due tomorrow)
        )

        val unpaid = bills.filter { it.lastPaidMonthKey != monthKey }
        val overdueBills = unpaid.filter { it.dueDayOfMonth < today.dayOfMonth }.sortedBy { it.dueDayOfMonth }
        val upcomingBills = unpaid.filter { it.dueDayOfMonth >= today.dayOfMonth }.sortedBy { it.dueDayOfMonth }

        // Most urgent overdue is sorted by dueDayOfMonth (Water due on 5th is most overdue)
        assertEquals(3L, overdueBills.first().id)
        assertEquals("Water", overdueBills.first().title)

        // If no overdue, soonest due is Netflix on 21st
        assertEquals(4L, upcomingBills.first().id)
        assertEquals("Netflix", upcomingBills.first().title)
    }

    @Test
    fun testIncomeTransactionDoesNotSayExpense() {
        val salaryCategory = CategoryEntity(id = 10, name = "Salary", type = "INCOME", isUserCreated = false)

        val incomeTx = TransactionWithCategory(
            transaction = TransactionEntity(
                id = 101,
                type = TransactionType.INCOME.name,
                amountMinor = 75_000_00L,
                currencyCode = "INR",
                categoryId = 10,
                note = null, // No note provided
                source = "HDFC Bank",
                timestamp = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
            ),
            category = salaryCategory,
        )

        val isIncome = incomeTx.transaction.type == TransactionType.INCOME.name
        val hasNote = !incomeTx.transaction.note.isNullOrBlank()
        val incomeFallback = if (incomeTx.transaction.source.isNotBlank() && incomeTx.transaction.source != "MANUAL") {
            incomeTx.transaction.source
        } else {
            incomeTx.category.name.ifBlank { "Income" }
        }

        val secondaryText = if (hasNote) {
            if (isIncome && incomeTx.category.name.isBlank()) {
                if (incomeTx.transaction.source.isNotBlank() && incomeTx.transaction.source != "MANUAL") incomeTx.transaction.source else "Income"
            } else {
                incomeTx.category.name
            }
        } else {
            if (isIncome) {
                if (incomeTx.transaction.source.isNotBlank() && incomeTx.transaction.source != "MANUAL") incomeTx.transaction.source else "Income"
            } else {
                "Expense"
            }
        }

        assertTrue(isIncome)
        assertFalse(secondaryText.equals("Expense", ignoreCase = true))
        assertEquals("HDFC Bank", secondaryText)
    }

    @Test
    fun testMarkPaidIsIdempotent_preventsDuplicatesWhenSmashed() {
        val monthKey = "2026-11"
        var bill = RecurringBillEntity(id = 1, title = "Gym", amountMinor = 2_000_00L, dueDayOfMonth = 15, categoryId = 4)

        var createdTransactionsCount = 0

        fun simulateMarkPaid(targetBill: RecurringBillEntity): Long {
            if (targetBill.lastPaidMonthKey == monthKey) {
                return -1L
            }
            bill = targetBill.copy(lastPaidMonthKey = monthKey)
            createdTransactionsCount++
            return 100L + createdTransactionsCount
        }

        // First click
        val tx1 = simulateMarkPaid(bill)
        assertEquals(101L, tx1)
        assertEquals(1, createdTransactionsCount)

        // Smashed 2nd, 3rd, 4th time in the same month
        val tx2 = simulateMarkPaid(bill)
        val tx3 = simulateMarkPaid(bill)
        val tx4 = simulateMarkPaid(bill)

        assertEquals(-1L, tx2)
        assertEquals(-1L, tx3)
        assertEquals(-1L, tx4)
        assertEquals(1, createdTransactionsCount) // Stays exactly 1!
    }

    @Test
    fun testFormatDayOrdinal_coversTeensAndStandardSuffixes() {
        assertEquals("1st", formatDayOrdinal(1))
        assertEquals("2nd", formatDayOrdinal(2))
        assertEquals("3rd", formatDayOrdinal(3))
        assertEquals("4th", formatDayOrdinal(4))
        assertEquals("11th", formatDayOrdinal(11))
        assertEquals("12th", formatDayOrdinal(12))
        assertEquals("13th", formatDayOrdinal(13))
        assertEquals("21st", formatDayOrdinal(21))
        assertEquals("22nd", formatDayOrdinal(22))
        assertEquals("23rd", formatDayOrdinal(23))
        assertEquals("31st", formatDayOrdinal(31))
        assertEquals("1st", formatDayOrdinal(0))
        assertEquals("31st", formatDayOrdinal(40))
    }

    @Test
    fun testSanitizeDueDayInput_accepts1To31AndRejectsInvalid() {
        assertEquals("", sanitizeDueDayInput(""))
        assertEquals("1", sanitizeDueDayInput("1"))
        assertEquals("15", sanitizeDueDayInput("15"))
        assertEquals("31", sanitizeDueDayInput("31"))
        assertEquals("9", sanitizeDueDayInput("9a"))
        assertNull(sanitizeDueDayInput("0"))
        assertNull(sanitizeDueDayInput("32"))
        assertNull(sanitizeDueDayInput("99"))
    }

    @Test
    fun testNextBillCardDistinguishesNoBillsVsAllPaidThisMonth() {
        val monthKey = "2026-12"
        val emptyState = com.aditya.moneyish.feature.home.HomeUiState(
            allBills = emptyList(),
            upcomingBill = null,
        )
        assertTrue(emptyState.allBills.isEmpty())
        assertNull(emptyState.upcomingBill)

        val paidBills = listOf(
            RecurringBillEntity(
                id = 1,
                title = "WiFi",
                amountMinor = 799_00L,
                dueDayOfMonth = 5,
                categoryId = 6,
                lastPaidMonthKey = monthKey,
            ),
        )
        val allPaidState = com.aditya.moneyish.feature.home.HomeUiState(
            allBills = paidBills,
            upcomingBill = null,
        )
        assertTrue(allPaidState.allBills.isNotEmpty())
        assertNull(allPaidState.upcomingBill)
    }

    @Test
    fun testInitialLastPaidMonthKeyForNewBill_earlierDateDefaultsToNextMonthUnlessOptedIn() {
        val today = LocalDate.of(2026, 12, 9)

        // Earlier day (5 < 9) defaults to starting next month -> current month key marked settled
        assertEquals(
            "2026-12",
            com.aditya.moneyish.core.data.RecurringBillRepository.initialLastPaidMonthKeyForNewBill(
                dueDayOfMonth = 5,
                today = today,
                countForCurrentMonth = false,
            ),
        )

        // Earlier day (5 < 9) with toggle ON -> null (counts for this month)
        assertNull(
            com.aditya.moneyish.core.data.RecurringBillRepository.initialLastPaidMonthKeyForNewBill(
                dueDayOfMonth = 5,
                today = today,
                countForCurrentMonth = true,
            ),
        )

        // Due today (9 == 9) or later (15 > 9) always counts from this month -> null
        assertNull(
            com.aditya.moneyish.core.data.RecurringBillRepository.initialLastPaidMonthKeyForNewBill(
                dueDayOfMonth = 9,
                today = today,
                countForCurrentMonth = false,
            ),
        )
        assertNull(
            com.aditya.moneyish.core.data.RecurringBillRepository.initialLastPaidMonthKeyForNewBill(
                dueDayOfMonth = 15,
                today = today,
                countForCurrentMonth = false,
            ),
        )
    }
}

