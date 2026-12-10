package com.aditya.moneyish.core.money

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Money primitives. Amounts are stored as minor units (Long, e.g. paise);
 * expenses and incomes are distinguished by [TransactionType], not by sign —
 * no Float/Double anywhere.
 *
 * Display always uses the en-IN locale so Indian digit grouping (1,00,000)
 * applies regardless of device locale. Fraction digits come from
 * java.util.Currency (INR 2, JPY 0). Rounding happens at display only.
 */
object Money {

    /** Fixed display locale — Indian grouping by design decision. */
    val DISPLAY_LOCALE: Locale = Locale("en", "IN")

    fun defaultFractionDigits(currencyCode: String): Int =
        Currency.getInstance(currencyCode).defaultFractionDigits.let { if (it < 0) 2 else it }

    /** Currency symbol for [currencyCode] (e.g. "₹", "$"), falling back to code. */
    fun currencySymbol(currencyCode: String): String =
        runCatching { Currency.getInstance(currencyCode).getSymbol(DISPLAY_LOCALE) }
            .getOrDefault(currencyCode)

    /**
     * Filters numeric amount input to digits + at most one decimal separator, capped at
     * [defaultFractionDigits] decimal places. Returns null when the decimal constraints are exceeded.
     */
    fun sanitizeAmountInput(raw: String, currencyCode: String): String? {
        val maxDecimals = defaultFractionDigits(currencyCode)
        val filtered = raw.filter { it.isDigit() || (maxDecimals > 0 && it == '.') }
        val dotCount = filtered.count { it == '.' }
        if (dotCount > 1) return null
        if (dotCount == 1) {
            val decimalPart = filtered.substringAfter('.')
            if (decimalPart.length > maxDecimals) return null
        }
        return filtered
    }

    /**
     * Parse user input ("1234.5", "1,234.50") into minor units using the
     * currency's default fraction digits. Returns null if invalid.
     */
    fun parseToMinor(input: String, currencyCode: String): Long? {
        val cleaned = input.trim().replace(",", "").replace("₹", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        val decimal = runCatching { BigDecimal(cleaned) }.getOrNull() ?: return null
        if (decimal.signum() < 0) return null
        val scale = defaultFractionDigits(currencyCode)
        return decimal.movePointRight(scale).setScale(0, RoundingMode.HALF_UP)
            .runCatching { longValueExact() }.getOrNull()
    }

    /** Format minor units as currency text, e.g. ₹1,23,456.78 / ¥123,456. */
    fun formatMinor(minor: Long, currencyCode: String): String {
        val format = NumberFormat.getCurrencyInstance(DISPLAY_LOCALE)
        val scale = defaultFractionDigits(currencyCode)
        format.currency = Currency.getInstance(currencyCode)
        format.minimumFractionDigits = scale
        format.maximumFractionDigits = scale
        return format.format(
            BigDecimal(minor).movePointLeft(scale),
        )
    }

    /**
     * Compact display: drops the fraction when it's exactly zero
     * (₹45 instead of ₹45.00). ₹40.50 keeps its decimals.
     */
    fun formatMinorCompact(minor: Long, currencyCode: String): String {
        val full = formatMinor(minor, currencyCode)
        val separator = java.text.DecimalFormatSymbols(DISPLAY_LOCALE).decimalSeparator
        val cut = full.lastIndexOf(separator)
        return if (cut >= 0 && full.drop(cut + 1).all { it == '0' }) {
            full.take(cut)
        } else {
            full
        }
    }

    /**
     * Format minor units as whole number currency text, dropping paise/decimals (e.g. ₹1,23,456).
     * Ideal for summary dashboards, cards, budgets, and daily pace values.
     */
    fun formatMinorWhole(minor: Long, currencyCode: String): String {
        val scale = defaultFractionDigits(currencyCode)
        val major = BigDecimal(minor).movePointLeft(scale).setScale(0, RoundingMode.HALF_UP)
        val format = NumberFormat.getCurrencyInstance(DISPLAY_LOCALE)
        format.currency = Currency.getInstance(currencyCode)
        format.minimumFractionDigits = 0
        format.maximumFractionDigits = 0
        return format.format(major)
    }

    /** Plain decimal string without symbol, e.g. "1234.50" or "500". */
    fun formatDecimal(minor: Long, currencyCode: String): String {
        return BigDecimal(minor).movePointLeft(defaultFractionDigits(currencyCode)).stripTrailingZeros().toPlainString()
    }

    /**
     * Convert an amount from a source currency to home-currency minor units
     * using a manually entered rate (decimal text, up to 6dp), via BigDecimal.
     * Rate semantics: 1 unit of source currency = [rate] units of home currency.
     */
    fun convertMinor(amountMinor: Long, sourceCurrencyCode: String, rate: String, homeCurrencyCode: String): Long {
        require(amountMinor >= 0) { "amountMinor must be non-negative" }
        val sourceDigits = defaultFractionDigits(sourceCurrencyCode)
        val homeDigits = defaultFractionDigits(homeCurrencyCode)
        val amountMajor = BigDecimal(amountMinor).movePointLeft(sourceDigits)
        val homeMajor = amountMajor.multiply(BigDecimal(rate))
        return homeMajor.movePointRight(homeDigits).setScale(0, RoundingMode.HALF_UP)
            .longValueExact()
    }
}

enum class TransactionType { EXPENSE, INCOME }
