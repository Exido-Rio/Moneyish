package com.aditya.moneyish.core.money

import com.aditya.moneyish.core.database.TransactionWithCategory

data class SpendBreakdown(
    val everydaySpend: Long,
    val oneOffSpend: Long,
    val totalOut: Long,
    val netThisMonth: Long,
)

object SpendBreakdownCalculator {

    fun calculate(
        monthTransactions: List<TransactionWithCategory>,
        monthIncomeMinor: Long = 0L,
    ): SpendBreakdown {
        val expenseTx = monthTransactions.filter {
            it.transaction.type == TransactionType.EXPENSE.name && it.transaction.amountMinor > 0L
        }
        val everydaySpend = expenseTx.filter { !it.transaction.isOneOff }.sumOf { it.transaction.amountMinor }
        val oneOffSpend = expenseTx.filter { it.transaction.isOneOff }.sumOf { it.transaction.amountMinor }
        val totalOut = everydaySpend + oneOffSpend
        val netThisMonth = monthIncomeMinor - totalOut
        return SpendBreakdown(
            everydaySpend = everydaySpend,
            oneOffSpend = oneOffSpend,
            totalOut = totalOut,
            netThisMonth = netThisMonth,
        )
    }
}

