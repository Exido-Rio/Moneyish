package com.aditya.moneyish

import androidx.compose.ui.graphics.Color
import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.design.components.CategoryArcSlice
import com.aditya.moneyish.core.money.SpendBreakdownCalculator
import com.aditya.moneyish.feature.home.buildCategoryRimSlices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToInt

class EverydaySpendGaugeTest {

    private val category = CategoryEntity(id = 1, name = "General", type = "EXPENSE", isUserCreated = false)

    @Test
    fun testOneOffDoesNotAffectEverydaySpendOrGaugeRemaining() {
        val everydayTx = TransactionWithCategory(
            transaction = TransactionEntity(
                id = 1,
                type = "EXPENSE",
                amountMinor = 2_000_00L,
                currencyCode = "INR",
                categoryId = 1,
                timestamp = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                isOneOff = false,
            ),
            category = category,
        )

        val initialBreakdown = SpendBreakdownCalculator.calculate(listOf(everydayTx))
        assertEquals(2_000_00L, initialBreakdown.everydaySpend)
        assertEquals(0L, initialBreakdown.oneOffSpend)
        assertEquals(2_000_00L, initialBreakdown.totalOut)

        val budget = 10_000_00L
        val rInitial = (budget - initialBreakdown.everydaySpend).toFloat() / budget.toFloat()
        assertEquals(0.80f, rInitial, 0.001f)

        // Now add a massive one-off purchase (e.g. flight/furniture of ₹50,000)
        val oneOffTx = TransactionWithCategory(
            transaction = TransactionEntity(
                id = 2,
                type = "EXPENSE",
                amountMinor = 50_000_00L,
                currencyCode = "INR",
                categoryId = 1,
                timestamp = System.currentTimeMillis(),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                isOneOff = true,
            ),
            category = category,
        )

        val updatedBreakdown = SpendBreakdownCalculator.calculate(listOf(everydayTx, oneOffTx))
        // Everyday spend remains unchanged!
        assertEquals(2_000_00L, updatedBreakdown.everydaySpend)
        // One-off spend captured separately
        assertEquals(50_000_00L, updatedBreakdown.oneOffSpend)
        assertEquals(52_000_00L, updatedBreakdown.totalOut)

        // R is unchanged: everyday budget - everyday spend
        val rUpdated = (budget - updatedBreakdown.everydaySpend).toFloat() / budget.toFloat()
        assertEquals(rInitial, rUpdated, 0.001f)

        // Ticks remain at 80% remaining, gauge is NOT drained
        val remainingFraction = rUpdated.coerceIn(0f, 1f)
        assertEquals(0.80f, remainingFraction, 0.001f)

        // Pace uses everyday spent fraction
        val spentFraction = (1f - rUpdated).coerceAtLeast(0f)
        assertEquals(0.20f, spentFraction, 0.001f)
    }

    @Test
    fun testPercentageRounding() {
        val pct1 = (0.018f * 100).roundToInt()
        assertEquals(2, pct1)

        val pct2 = (0.014f * 100).roundToInt()
        assertEquals(1, pct2)

        val pct3 = (0.456f * 100).roundToInt()
        assertEquals(46, pct3)
    }

    @Test
    fun testBuildCategoryRimSlices_top4CategoriesAnd5thOtherSegment() {
        val palette = listOf(
            Color(0xFFB0A6F7), // 0: Lavender
            Color(0xFF6FD6C8), // 1: Teal
            Color(0xFFD49AEE), // 2: Orchid
            Color(0xFF7FB2F0), // 3: Sky
            Color(0xFFE4D597), // 4: Sand (5th color for Other!)
        )
        val otherColor = Color(0xFF808088)

        // 7 categories
        val expenses = listOf(
            CategoryArcSlice(1, "Food", 40_00L, Color.Red),
            CategoryArcSlice(2, "Shopping", 30_00L, Color.Blue),
            CategoryArcSlice(3, "Transport", 20_00L, Color.Green),
            CategoryArcSlice(4, "Health", 15_00L, Color.Yellow),
            CategoryArcSlice(5, "Housing", 10_00L, Color.Magenta), // 5th category (belongs to Other)
            CategoryArcSlice(6, "Personal", 5_00L, Color.Cyan),     // 6th category (belongs to Other)
            CategoryArcSlice(7, "Miscellaneous", 2_00L, Color.Gray),// 7th category (belongs to Other)
        )

        val slices = buildCategoryRimSlices(expenses, palette, otherColor)

        // Produces exactly 5 segments: Top 4 colored segments + 1 "Other" segment
        assertEquals(5, slices.size)

        // Verify top 4 segments match first 4 palette colors
        assertEquals(1L, slices[0].categoryId)
        assertEquals(palette[0], slices[0].color)

        assertEquals(2L, slices[1].categoryId)
        assertEquals(palette[1], slices[1].color)

        assertEquals(3L, slices[2].categoryId)
        assertEquals(palette[2], slices[2].color)

        assertEquals(4L, slices[3].categoryId)
        assertEquals(palette[3], slices[3].color)

        // 5th segment is "Other", uses 5th palette color (Sand) and contains IDs 5, 6, 7
        assertNull(slices[4].categoryId)
        assertEquals("Other", slices[4].name)
        assertEquals(palette[4], slices[4].color)
        assertTrue(slices[4].otherCategoryIds.contains(5L))
        assertTrue(slices[4].otherCategoryIds.contains(6L))
        assertTrue(slices[4].otherCategoryIds.contains(7L))
    }
}
