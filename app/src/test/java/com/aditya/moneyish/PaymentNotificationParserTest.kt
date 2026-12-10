package com.aditya.moneyish

import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.notifications.ParseOutcome
import com.aditya.moneyish.core.notifications.ParseRejectReason
import com.aditya.moneyish.core.notifications.PaymentNotificationParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNotificationParserTest {

    private val kotakPkg = "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge"
    private val gpayPkg = "com.google.android.apps.nbu.paisa.user"
    private val phonePePkg = "com.phonepe.app"

    @Test
    fun rejectsFdApprovedOffer() {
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
    fun rejectsUnpaidBillDuesAndCollectRequests() {
        assertNull(
            PaymentNotificationParser.parse(
                packageName = kotakPkg,
                title = "Bill Reminder",
                text = "Your bill of Rs 1499 is due on 15 Nov. Pay before due date to avoid late fee.",
            ),
        )
        assertNull(
            PaymentNotificationParser.parse(
                packageName = phonePePkg,
                title = "PhonePe",
                text = "Rahul has requested money of Rs 500 from you on PhonePe",
            ),
        )
        val collectOutcome = PaymentNotificationParser.parseWithDiagnostics(
            packageName = gpayPkg,
            title = "Payment request",
            text = "Rahul sent you a payment request of ₹500",
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.BILL_DUE_OR_REQUEST),
            collectOutcome,
        )

        val approveOutcome = PaymentNotificationParser.parseWithDiagnostics(
            packageName = phonePePkg,
            title = "PhonePe",
            text = "Approve request of Rs 299 from Netflix",
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.BILL_DUE_OR_REQUEST),
            approveOutcome,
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
        val outcome = PaymentNotificationParser.parseWithDiagnostics(
            packageName = kotakPkg,
            title = "Kotak Bank",
            text = "Your A/c balance is Rs. 15,200 as of 12-Nov.",
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.NO_TRANSACTION_VERB),
            outcome,
        )
    }

    @Test
    fun acceptsValidExpenses() {
        val kotakDebit = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak 811",
            text = "Kotak: Rs 746.00 debited from A/c XX1234 on 12-Nov-26 towards Swiggy. Avail Bal: Rs 14,254.00",
        )
        assertNotNull(kotakDebit)
        assertEquals(74600L, kotakDebit!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, kotakDebit.type)
        assertEquals("Swiggy", kotakDebit.note)

        val gpayDebit = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Paid ₹350 to McDonald's",
            text = "Completed · Axis Bank",
        )
        assertNotNull(gpayDebit)
        assertEquals(35000L, gpayDebit!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, gpayDebit.type)
        assertEquals("McDonald's", gpayDebit.note)

        val phonepeDebit = PaymentNotificationParser.parse(
            packageName = phonePePkg,
            title = "PhonePe",
            text = "Payment to Uber ₹161 successful",
        )
        assertNotNull(phonepeDebit)
        assertEquals(16100L, phonepeDebit!!.amountMinor)
        assertEquals(TransactionType.EXPENSE, phonepeDebit.type)
        assertEquals("Uber", phonepeDebit.note)
    }

    @Test
    fun stripsTrailingStatusBoilerplateAndTyposFromMerchantNote() {
        val nitish = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak 811",
            text = "Paid ₹500 to Nitish singg debited sucesfully",
        )
        assertNotNull(nitish)
        assertEquals(TransactionType.EXPENSE, nitish!!.type)
        assertEquals(50000L, nitish.amountMinor)
        assertEquals("Nitish Singg", nitish.note)

        val nitishTitle = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Paid ₹500 to Nitish singg debited sucesfully",
            text = "Completed via UPI",
        )
        assertNotNull(nitishTitle)
        assertEquals("Nitish Singg", nitishTitle!!.note)

        val mamta = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Sent ₹370 to MAMTA SINGH",
            text = "Amount paid from XX1234",
        )
        assertNotNull(mamta)
        assertEquals(37000L, mamta!!.amountMinor)
        assertEquals("Mamta Singh", mamta.note)

        val nitishAsTitleOnly = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Nitish singg debited sucesfully",
            text = "₹500 debited from A/c XX1234",
        )
        assertNotNull(nitishAsTitleOnly)
        assertEquals(50000L, nitishAsTitleOnly!!.amountMinor)
        assertEquals("Nitish Singg", nitishAsTitleOnly.note)

        val commudleTitleNoise = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Commudle Amount Debited",
            text = "Paid ₹499 via UPI",
        )
        assertNotNull(commudleTitleNoise)
        assertEquals(49900L, commudleTitleNoise!!.amountMinor)
        assertEquals("Commudle", commudleTitleNoise.note)
    }

    @Test
    fun parsesMultilineBigTextInboxLinesAndExtractsUtr() {
        val parsed = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Paid ₹499 to Commudle",
            text = "Amount Debited: ₹499",
            bigText = "Paid ₹499 to Commudle\nAmount Debited: ₹499\nUPI Ref: 432109876543",
            lines = listOf("UPI Ref: 432109876543", "Avail Bal: ₹12,000"),
        )
        assertNotNull(parsed)
        assertEquals(TransactionType.EXPENSE, parsed!!.type)
        assertEquals(49900L, parsed.amountMinor)
        assertEquals("Commudle", parsed.note)
        assertEquals("432109876543", parsed.utrRef)
        assertEquals("utr_432109876543", parsed.externalRef)
    }

    @Test
    fun acceptsValidIncomeAndCashbackCredits() {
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

        val cashbackCredit = PaymentNotificationParser.parse(
            packageName = phonePePkg,
            title = "PhonePe",
            text = "Received ₹25 cashback on PhonePe",
        )
        assertNotNull(cashbackCredit)
        assertEquals(2500L, cashbackCredit!!.amountMinor)
        assertEquals(TransactionType.INCOME, cashbackCredit.type)
    }

    @Test
    fun classifiesMixedDirectionAndPromoFootersCorrectly() {
        val debitWithCreditedTo = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak Bank",
            text = "Rs 899 debited from A/c XX1234, credited to Swiggy via UPI",
        )
        assertNotNull(debitWithCreditedTo)
        assertEquals(TransactionType.EXPENSE, debitWithCreditedTo!!.type)
        assertEquals(89900L, debitWithCreditedTo.amountMinor)
        assertEquals("Swiggy", debitWithCreditedTo.note)

        val debitWithCashbackPromo = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Google Pay",
            text = "Paid ₹450 to Swiggy. Earn ₹25 cashback on your next order!",
        )
        assertNotNull(debitWithCashbackPromo)
        assertEquals(TransactionType.EXPENSE, debitWithCashbackPromo!!.type)
        assertEquals(45000L, debitWithCashbackPromo.amountMinor)
        assertEquals("Swiggy", debitWithCashbackPromo.note)

        val salaryWithLoanFooter = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak Bank",
            text = "Rs 25,000 credited to your A/c XX1234 from ACME Corp. Avail pre-approved loan of Rs 2,00,000!",
        )
        assertNotNull(salaryWithLoanFooter)
        assertEquals(TransactionType.INCOME, salaryWithLoanFooter!!.type)
        assertEquals(2500000L, salaryWithLoanFooter.amountMinor)
        assertEquals("ACME Corp", salaryWithLoanFooter.note)
    }

    @Test
    fun ignoresBalanceAndLimitAmountsBeforeTransactionAmount() {
        val availBalFirst = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Kotak 811",
            text = "Avail Bal: Rs 14,254.00. Payment to Swiggy Rs 500 completed",
        )
        assertNotNull(availBalFirst)
        assertEquals(50000L, availBalFirst!!.amountMinor)
        assertEquals("Swiggy", availBalFirst.note)

        val avlLimitFirst = PaymentNotificationParser.parse(
            packageName = "com.dreamplug.androidapp",
            title = "Card Alert",
            text = "Avl Lmt Rs 50,000. Spent Rs 1,200 at Amazon",
        )
        assertNotNull(avlLimitFirst)
        assertEquals(120000L, avlLimitFirst!!.amountMinor)
        assertEquals("Amazon", avlLimitFirst.note)
    }

    @Test
    fun supportsMultiCurrencyAmounts() {
        val usd = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Card Alert",
            text = "$24.50 paid to Netflix",
        )
        assertNotNull(usd)
        assertEquals("USD", usd!!.currencyCode)
        assertEquals(2450L, usd.amountMinor)
        assertEquals("Netflix", usd.note)

        val eur = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Card Alert",
            text = "€12.00 spent at Cafe Roma",
        )
        assertNotNull(eur)
        assertEquals("EUR", eur!!.currencyCode)
        assertEquals(1200L, eur.amountMinor)
        assertEquals("Cafe Roma", eur.note)

        val gbp = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Card Alert",
            text = "£18.75 paid to Boots",
        )
        assertNotNull(gbp)
        assertEquals("GBP", gbp!!.currencyCode)
        assertEquals(1875L, gbp.amountMinor)
        assertEquals("Boots", gbp.note)
    }

    @Test
    fun handlesVpaCleanupAndGenericTitleFallback() {
        val readableVpa = PaymentNotificationParser.parse(
            packageName = gpayPkg,
            title = "Google Pay",
            text = "Paid ₹120 to rahul.sharma@okhdfcbank via UPI",
        )
        assertNotNull(readableVpa)
        assertEquals("Rahul Sharma", readableVpa!!.note)

        val syntheticQrFallback = PaymentNotificationParser.parse(
            packageName = "net.one97.paytm",
            title = "Paytm",
            text = "Paid ₹80 to paytmqr28100505@paytm",
        )
        assertNotNull(syntheticQrFallback)
        assertTrue(syntheticQrFallback!!.note.isNotBlank())

        val genericTitle = PaymentNotificationParser.parse(
            packageName = kotakPkg,
            title = "Transaction Alert",
            text = "Rs 250.00 debited from A/c XX1234",
        )
        assertNotNull(genericTitle)
        assertEquals("Payment", genericTitle!!.note)
    }

    @Test
    fun scrubCapturedNoteRemovesLegacyPrefixesAndStatusNoise() {
        assertEquals(
            "Nitish Singg",
            PaymentNotificationParser.scrubCapturedNote("[Possible duplicate] Nitish singg debited sucesfully"),
        )
        assertEquals(
            "Commudle",
            PaymentNotificationParser.scrubCapturedNote("Commudle Amount Debited"),
        )
        assertEquals(
            "HDFC Bank",
            PaymentNotificationParser.scrubCapturedNote("[Possible transfer] HDFC Bank"),
        )
    }

    @Test
    fun parseWithDiagnosticsReportsSpecificRejectionReasons() {
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.EMPTY),
            PaymentNotificationParser.parseWithDiagnostics(kotakPkg, "", ""),
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.OTP_OR_SECURITY),
            PaymentNotificationParser.parseWithDiagnostics(kotakPkg, "Bank", "OTP 445566 for Rs 500"),
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.FAILED_OR_DECLINED),
            PaymentNotificationParser.parseWithDiagnostics(kotakPkg, "Bank", "Payment of Rs 500 failed"),
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.PROMO_OR_OFFER),
            PaymentNotificationParser.parseWithDiagnostics(kotakPkg, "Bank", "Pre-approved loan offer of Rs 50000"),
        )
        assertEquals(
            ParseOutcome.Rejected(ParseRejectReason.BALANCE_ONLY_OR_NO_AMOUNT),
            PaymentNotificationParser.parseWithDiagnostics(kotakPkg, "Bank", "Paid via UPI. Avail Bal: Rs 5,000"),
        )
    }
}
