package com.aditya.moneyish

import com.aditya.moneyish.core.money.SafeToSpendCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class BudgetPerMonthTest {

    data class MockMonthlyBudget(
        val monthKey: String,
        val amountPaise: Long,
        val currencyCode: String = "INR",
    )

    class MockBudgetStorage {
        private val budgets = mutableMapOf<String, MockMonthlyBudget>()

        fun setBudget(monthKey: String, amountPaise: Long, currencyCode: String = "INR") {
            budgets[monthKey] = MockMonthlyBudget(monthKey, amountPaise, currencyCode)
        }

        fun getBudget(monthKey: String): MockMonthlyBudget? = budgets[monthKey]
    }

    @Test
    fun testMidMonthBudgetChangeFrom1_5LTo3LRecalculatesImmediatelyAndPreservesPastMonths() {
        val storage = MockBudgetStorage()

        // October budget is set to 1.5L (₹1,50,000)
        storage.setBudget("2026-10", 150_000_00L)

        // November budget is initially set to 1.5L (₹1,50,000)
        storage.setBudget("2026-11", 150_000_00L)

        // Mid-month: Day 15 of 30 (16 days left including today)
        // User has spent ₹50,000 so far, ₹2,000 today
        val spentTotalPaise = 50_000_00L
        val spentTodayPaise = 2_000_00L
        val daysLeft = 16

        // Initial November state with 1.5L budget
        val novBudgetInitial = storage.getBudget("2026-11")!!.amountPaise
        val leftInitial = novBudgetInitial - spentTotalPaise // 1,00,000 left
        val resultInitial = SafeToSpendCalculator.calculate(
            leftPaise = leftInitial,
            spentTodayPaise = spentTodayPaise,
            daysLeftInMonth = daysLeft,
            budgetPaise = novBudgetInitial,
        )

        // Allowance with 1.5L = (100,000 + 2,000) / 16 = 102,000 / 16 = 6,375/day
        // Safe today = 6,375 - 2,000 = 4,375
        assertEquals(6_375_00L, resultInitial.allowancePaise)
        assertEquals(4_375_00L, resultInitial.safeTodayPaise)

        // --- USER CHANGES BUDGET MID-MONTH TO 3L (₹3,00,000) ---
        storage.setBudget("2026-11", 300_000_00L)

        val novBudgetUpdated = storage.getBudget("2026-11")!!.amountPaise
        assertEquals(300_000_00L, novBudgetUpdated)

        val leftUpdated = novBudgetUpdated - spentTotalPaise // 2,50,000 left
        val resultUpdated = SafeToSpendCalculator.calculate(
            leftPaise = leftUpdated,
            spentTodayPaise = spentTodayPaise,
            daysLeftInMonth = daysLeft,
            budgetPaise = novBudgetUpdated,
        )

        // Allowance with 3L = (250,000 + 2,000) / 16 = 252,000 / 16 = 15,750/day
        // Safe today = 15,750 - 2,000 = 13,750
        assertEquals(15_750_00L, resultUpdated.allowancePaise)
        assertEquals(13_750_00L, resultUpdated.safeTodayPaise)

        // Verify past month (October) remained untouched at 1.5L!
        val octBudget = storage.getBudget("2026-10")!!.amountPaise
        assertEquals(150_000_00L, octBudget)
        assertNotEquals(octBudget, novBudgetUpdated)
    }
}

