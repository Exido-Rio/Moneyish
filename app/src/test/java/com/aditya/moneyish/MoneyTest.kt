package com.aditya.moneyish

import com.aditya.moneyish.core.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    @Test
    fun `parse simple rupees to paise`() {
        assertEquals(12345L, Money.parseToMinor("123.45", "INR"))
        assertEquals(100L, Money.parseToMinor("1", "INR"))
        assertEquals(0L, Money.parseToMinor("0", "INR"))
    }

    @Test
    fun `parse strips commas and spaces`() {
        assertEquals(123450L, Money.parseToMinor("1,234.50", "INR"))
        assertEquals(123450L, Money.parseToMinor(" 1234.50 ", "INR"))
    }

    @Test
    fun `parse rejects garbage and negatives`() {
        assertNull(Money.parseToMinor("abc", "INR"))
        assertNull(Money.parseToMinor("-5", "INR"))
        assertNull(Money.parseToMinor("", "INR"))
        assertNull(Money.parseToMinor("..", "INR"))
    }

    @Test
    fun `format uses indian grouping`() {
        // 1,23,456.78 in Indian grouping — not 123,456.78
        assertEquals("₹1,23,456.78", Money.formatMinor(12345678L, "INR"))
        assertEquals("₹12,34,567.89", Money.formatMinor(123456789L, "INR"))
        assertEquals("₹45", Money.formatMinor(4500L, "INR"))
    }

    @Test
    fun `jpy has zero fraction digits`() {
        assertEquals(0, Money.defaultFractionDigits("JPY"))
        assertEquals(123456, Money.parseToMinor("123456", "JPY"))
        assertTrue(Money.formatMinor(123456L, "JPY").contains("123,456"))
        assertTrue(!Money.formatMinor(123456L, "JPY").contains("."))
    }

    @Test
    fun `inr has two fraction digits`() {
        assertEquals(2, Money.defaultFractionDigits("INR"))
    }

    @Test
    fun `convert uses BigDecimal with manual rate`() {
        // 1 USD = 83.123456 INR; 100 USD = 8,312.3456 INR -> 831235 paise (HALF_UP on 8312.3456)
        val homeMinor = Money.convertMinor(
            amountMinor = 10000L, // 100.00 USD
            sourceCurrencyCode = "USD",
            rate = "83.123456",
            homeCurrencyCode = "INR",
        )
        assertEquals(831235L, homeMinor)
    }

    @Test
    fun `convert with jpy source`() {
        // 1000 JPY at 0.55 INR per JPY = 550 INR = 55000 paise
        assertEquals(55000L, Money.convertMinor(1000L, "JPY", "0.55", "INR"))
    }
}
