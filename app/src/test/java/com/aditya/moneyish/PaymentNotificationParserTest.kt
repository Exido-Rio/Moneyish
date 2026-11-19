package com.aditya.moneyish

import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.notifications.PaymentNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PaymentNotificationParserTest {

    private val kotakPkg = "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge"
    private val gpayPkg = "com.google.android.apps.nbu.paisa.user"

    @Test
    fun rejectsFdApprovedOffer() {
        // User reported issue: "fd approved offer 56600"
        val parsed1 = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak Bank",
            text = "fd approved offer 56600",
        )
        assertNull("Raw 'fd approved offer 56600' must be rejected", parsed1)

        val parsed2 = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak 811",
            text = "FD approved offer Rs 56600. Avail now at special interest rate 7.5%!",
        )
        assertNull("FD approved offer with Rs must be rejected", parsed2)

        val parsed3 = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak 811",
            text = "Pre-approved offer of Rs. 56,600 on Fixed Deposit",
        )
        assertNull("Pre-approved FD offer must be rejected", parsed3)
    }

    @Test
    fun rejectsPromotionalAndLoanOffers() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Kotak Bank",
                text = "Pre-approved personal loan offer of Rs. 2,00,000. Apply now on Kotak App",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Kotak 811",
                text = "Special offer: Get personal loan up to Rs 200000 instantly!",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Card Alert",
                text = "Credit card limit increased to Rs 150000. Enjoy higher spending power",
            ),
        )
    }

    @Test
    fun rejectsOtpAndSecurityAlerts() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Kotak Bank",
                text = "OTP for transaction of Rs 500 at Amazon is 123456. Do not share with anyone.",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Security Alert",
                text = "Never share your secret code or MPIN for Rs. 1000 payment",
            ),
        )
    }

    @Test
    fun rejectsUnpaidBillDuesAndReminders() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Bill Reminder",
                text = "Your bill of Rs 1499 is due on 15 Nov. Pay before due date to avoid late fee.",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "PhonePe",
                text = "Rahul has requested Rs 500 from you on PhonePe",
            ),
        )
    }

    @Test
    fun rejectsFailedAndDeclinedTransactions() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Kotak Bank",
                text = "Txn of Rs 400 at Cafe failed due to technical timeout.",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Kotak Bank",
                text = "Your transaction was declined: Rs 999 at Zara due to insufficient funds.",
            ),
        )
    }

    @Test
    fun rejectsPureBalanceAlerts() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Kotak Bank",
                text = "Your A/c balance is Rs. 15,200 as of 12-Nov.",
            ),
        )
    }

    @Test
    fun acceptsValidExpenses() {
        // Kotak SMS with available balance at end
        val kotakDebit = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak 811",
            text = "Kotak: Rs 746.00 debited from A/c XX1234 on 12-Nov-26 towards Swiggy. Avail Bal: Rs 14,254.00",
        )
        assertNotNull(kotakDebit)
        assertEquals(74600L, kotakDebit!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, kotakDebit.type)
        assertEquals("Swiggy", kotakDebit.note)

        // Google Pay
        val gpayDebit = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Paid ₹350 to McDonald's",
            text = "Completed · Axis Bank",
        )
        assertNotNull(gpayDebit)
        assertEquals(35000L, gpayDebit!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, gpayDebit.type)
        assertEquals("McDonald's", gpayDebit.note)

        // PhonePe
        val phonepeDebit = PaymentNotificationParser.parse(
            packageName = "com.phonepe.app",
            title = "PhonePe",
            text = "Payment to Uber ₹161 successful",
        )
        assertNotNull(phonepeDebit)
        assertEquals(16100L, phonepeDebit!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, phonepeDebit.type)
        assertEquals("Uber", phonepeDebit.note)
    }

    @Test
    fun acceptsValidIncome() {
        val income = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Google Pay",
            text = "Received ₹500 from Sneha",
        )
        assertNotNull(income)
        assertEquals(50000L, income!!.amountMinor)
        assertEquals(TransactionType.INCOME, income.type)
        assertEquals("Sneha", income.note)

        val salary = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak Bank",
            text = "Kotak: Rs 25,000.00 credited to A/c XX1234 on 12-Nov-26 from ACME Corp",
        )
        assertNotNull(salary)
        assertEquals(2500000L, salary!!.amountMinor)
        assertEquals(TransactionType.INCOME, salary.type)
        assertEquals("ACME Corp", salary.note)
    }

    @Test
    fun acceptsRealDebitEvenWithPromoFooter() {
        val debitWithFooter = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "HDFC Bank",
            text = "Rs 350.00 debited from A/c XX1234 to Zomato. Avail pre-approved loan at bit.ly/bank",
        )
        assertNotNull(debitWithFooter)
        assertEquals(35000L, debitWithFooter!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, debitWithFooter.type)
        assertEquals("Zomato", debitWithFooter.note)
    }
}

