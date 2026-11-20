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
}

