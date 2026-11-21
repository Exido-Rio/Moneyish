package com.aditya.moneyish

import com.aditya.moneyish.core.money.SafeToSpendCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeToSpendCalculatorTest {

    @Test
    fun testUserSpecScenario1() {
        // (6,980 left, 20 spent today, 19 days) -> 348.42 (34842 paise)
        val result = SafeToSpendCalculator.calculate(
            leftPaise = 6_980_00L,
            spentTodayPaise = 20_00L,
            daysLeftInMonth = 19,
            budgetPaise = 10_000_00L,
        )

        assertEquals(348_42L, result.safeTodayPaise)
        assertEquals(368_42L, result.allowancePaise)
        assertFalse(result.isOverToday)
        assertTrue(result.hasBudget)
    }

    @Test
    fun testUserSpecScenario2() {
        // (1,49,784, 0, 11) -> 13,616.72 (1361672 paise)
        val result = SafeToSpendCalculator.calculate(
            leftPaise = 149_784_00L,
            spentTodayPaise = 0L,
            daysLeftInMonth = 11,
            budgetPaise = 300_000_00L,
        )

        assertEquals(13_616_72L, result.safeTodayPaise)
        assertEquals(13_616_72L, result.allowancePaise)
        assertFalse(result.isOverToday)
        assertTrue(result.hasBudget)
    }

    @Test
    fun testLastDayEqualsLeft() {
        // Last day (daysLeft = 1) -> safeToday = left
        val result = SafeToSpendCalculator.calculate(
            leftPaise = 4_500_00L,
            spentTodayPaise = 500_00L,
            daysLeftInMonth = 1,
            budgetPaise = 10_000_00L,
        )

        assertEquals(4_500_00L, result.safeTodayPaise)
        assertFalse(result.isOverToday)
    }

    @Test
    fun testOverAllowanceShowsZeroAndNextDayProjection() {
        // Allowance = (1000 + 4000) / 5 = 1000. Spent today = 4000.
        // Over by 3000. Next day projection = left (1000) / 4 days = 250/day.
        val result = SafeToSpendCalculator.calculate(
            leftPaise = 1_000_00L,
            spentTodayPaise = 4_000_00L,
            daysLeftInMonth = 5,
            budgetPaise = 10_000_00L,
        )

        assertEquals(0L, result.safeTodayPaise)
        assertTrue(result.isOverToday)
        assertEquals(3_000_00L, result.overTodayPaise)
        assertEquals(250_00L, result.tomorrowDailyPaise)
    }

    @Test
    fun testEmptyOrNoBudget() {
        val resultNull = SafeToSpendCalculator.calculate(
            leftPaise = null,
            spentTodayPaise = 0L,
            daysLeftInMonth = 10,
            budgetPaise = null,
        )
        assertFalse(resultNull.hasBudget)

        val resultZeroBudget = SafeToSpendCalculator.calculate(
            leftPaise = 0L,
            spentTodayPaise = 0L,
            daysLeftInMonth = 10,
            budgetPaise = 0L,
        )
        assertFalse(resultZeroBudget.hasBudget)
    }

    @Test
    fun testCalculateSafeToSpendPerDay_withBillsSetAside() {
        // ₹10,000 left, ₹2,000 unpaid bills due this month, 10 days left
        // (10,000 - 2,000) / 10 = ₹800/day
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
        // ₹5,000 left, ₹1,234 unpaid bills, 7 days left
        // (5,000 - 1,234) = ₹3,766 = 376600 paise.
        // 376600 / 7 = 53800 paise = ₹538 (538.00 rupees, no paise)
        val res = SafeToSpendCalculator.calculateSafeToSpendPerDay(
            everydayBudgetLeft = 5_000_00L,
            unpaidBillsDueThisMonth = 1_234_00L,
            daysLeftIncludingToday = 7,
        )
        assertEquals(538_00L, res.safeToSpendPerDayMinor)
        assertEquals(0L, res.safeToSpendPerDayMinor % 100L) // Whole rupees only!
    }

    @Test
    fun testCalculateSafeToSpendPerDay_billsCoverRemainder() {
        // ₹3,000 left, but ₹5,000 of bills due this month
        // safe is 0, billsCoverRemainder is true, never negative
        val res = SafeToSpendCalculator.calculateSafeToSpendPerDay(
            everydayBudgetLeft = 3_000_00L,
            unpaidBillsDueThisMonth = 5_000_00L,
            daysLeftIncludingToday = 10,
        )
        assertEquals(0L, res.safeToSpendPerDayMinor)
        assertTrue(res.billsCoverRemainder)
    }

    @Test
    fun testCalculateSafeToSpendPerDay_overBudgetNeverNegative() {
        // -₹2,000 left (already over budget), ₹1,000 bills
        val res = SafeToSpendCalculator.calculateSafeToSpendPerDay(
            everydayBudgetLeft = -2_000_00L,
            unpaidBillsDueThisMonth = 1_000_00L,
            daysLeftIncludingToday = 5,
        )
        assertEquals(0L, res.safeToSpendPerDayMinor)
    }
}

