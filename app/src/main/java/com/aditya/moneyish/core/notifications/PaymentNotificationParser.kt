package com.aditya.moneyish.core.notifications

import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import java.util.regex.Pattern

data class ParsedNotification(
    val amountMinor: Long,
    val currencyCode: String,
    val note: String,
    val type: TransactionType,
    val externalRef: String,
)

object PaymentNotificationParser {

    private val KNOWN_PAYMENT_PACKAGES = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "com.dreamplug.androidapp",               // CRED
        "in.org.npci.upiapp",                     // BHIM
        "com.samsung.android.spay",               // Samsung Pay
        "in.amazon.mShop.android.shopping",       // Amazon Pay
    )

    // Match amount patterns like ₹746, ₹ 746.50, Rs. 746, Rs 746, INR 746.00
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:₹|Rs\.?|INR)\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex to extract merchant/recipient after "to", "at", "towards", "for"
    private val RECIPIENT_AFTER_KEYWORD = Pattern.compile(
        """(?:to|at|towards)\s+([A-Za-z0-9\s&'.-]{2,30}?)(?:\s+(?:via|using|from|on|ref|is|successful|successful\.|has)|\.|$)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex for income indicator
    private val INCOME_PATTERN = Pattern.compile(
        """\b(?:received|credited|refunded|cashback|deposited)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    fun isPaymentApp(packageName: String): Boolean {
        if (KNOWN_PAYMENT_PACKAGES.contains(packageName)) return true
        val lower = packageName.lowercase()
        return lower.contains("upi") || lower.contains("pay") || lower.contains("bank")
    }

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
        notificationTime: Long = System.currentTimeMillis(),
    ): ParsedNotification? {
        val safeTitle = title?.trim().orEmpty()
        val safeText = text?.trim().orEmpty()
        val combined = "$safeTitle $safeText".trim()
        if (combined.isEmpty()) return null

        // 1. Extract amount
        val matcher = AMOUNT_PATTERN.matcher(combined)
        if (!matcher.find()) return null

        val amountStr = matcher.group(1)?.replace(",", "") ?: return null
        val minor = Money.parseToMinor(amountStr, "INR") ?: return null
        if (minor <= 0L) return null

        // 2. Determine type (INCOME vs EXPENSE)
        val isIncome = INCOME_PATTERN.matcher(combined).find()
        val type = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE

        // 3. Extract note / merchant name
        var note = extractNote(combined, safeTitle, safeText, isIncome)
        if (note.isBlank()) {
            note = if (isIncome) "Received" else "Payment"
        }

        // 4. Generate deduplication key (hash of amount, note and timestamp truncated to 1 minute)
        val timeMinute = notificationTime / 60_000
        val externalRef = "notif_${minor}_${note.lowercase().replace(" ", "_")}_$timeMinute"

        return ParsedNotification(
            amountMinor = minor,
            currencyCode = "INR",
            note = note.take(50),
            type = type,
            externalRef = externalRef,
        )
    }

    private fun extractNote(combined: String, title: String, text: String, isIncome: Boolean): String {
        // Try recipient regex
        val recipientMatcher = RECIPIENT_AFTER_KEYWORD.matcher(combined)
        if (recipientMatcher.find()) {
            val candidate = recipientMatcher.group(1)?.trim()
            if (!candidate.isNullOrBlank() && candidate.length > 1 && !candidate.equals("you", ignoreCase = true)) {
                return cleanNote(candidate)
            }
        }

        // Try extracting from title if title is e.g. "Paid to Coffee Day" or "Starbucks"
        val titleClean = title.replace(AMOUNT_PATTERN.toRegex(), "").trim()
        if (titleClean.isNotBlank() && titleClean.length in 2..30) {
            val stripped = titleClean
                .replace(Regex("""^(?:paid|sent|payment|debited|received)\s+(?:to\s+|from\s+)?""", RegexOption.IGNORE_CASE), "")
                .trim()
            if (stripped.isNotBlank() && stripped.length > 1 && !stripped.equals("successful", ignoreCase = true)) {
                return cleanNote(stripped)
            }
        }

        return ""
    }

    private fun cleanNote(raw: String): String {
        return raw.trim()
            .replace(Regex("""[.,;:]+$"""), "")
            .replace(Regex("""\s+"""), " ")
    }
}

