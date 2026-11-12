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
        "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge", // Kotak 811
        "com.msf.kbank.mobile",                   // Kotak Mobile Banking
    )

    // Match amount patterns like ₹746, ₹ 746.50, Rs. 746, Rs 746, INR 746.00
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:₹|Rs\.?|INR)\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex to extract merchant/recipient for EXPENSES after "to", "at", "towards", "for"
    private val RECIPIENT_AFTER_KEYWORD = Pattern.compile(
        """(?:to|at|towards|for)\s+(?:vpa\s+)?([A-Za-z0-9\s&'@_.-]{2,35}?)(?:\s+(?:via|using|from|on|ref|is|successful|successful\.|has|ref\s*no|upi\s*ref|dated|a/c)|\.|$)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex to extract sender for INCOME after "from", "by"
    private val SENDER_AFTER_KEYWORD = Pattern.compile(
        """(?:from|by)\s+(?:vpa\s+)?([A-Za-z0-9\s&'@_.-]{2,35}?)(?:\s+(?:via|using|to|on|ref|is|successful|successful\.|has|ref\s*no|upi\s*ref|dated|a/c)|\.|$)""",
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
        return lower.contains("kotak") || lower.contains("upi") || lower.contains("pay") || lower.contains("bank")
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

        // 3. Extract note (Receiver for Expense, Sender for Income)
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
        val pattern = if (isIncome) SENDER_AFTER_KEYWORD else RECIPIENT_AFTER_KEYWORD
        val matcher = pattern.matcher(combined)
        if (matcher.find()) {
            val candidate = matcher.group(1)?.trim()
            if (!candidate.isNullOrBlank() && candidate.length > 1 && !candidate.equals("you", ignoreCase = true)) {
                return cleanNote(candidate)
            }
        }

        // Fallback: Try extracting from title if title contains the name
        val titleClean = title.replace(AMOUNT_PATTERN.toRegex(), "").trim()
        if (titleClean.isNotBlank() && titleClean.length in 2..35) {
            val stripped = if (isIncome) {
                titleClean
                    .replace(Regex("""^(?:received|credited|refunded)\s+(?:from\s+|by\s+)?""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s+(?:sent you|credited to your|has sent).*$""", RegexOption.IGNORE_CASE), "")
                    .trim()
            } else {
                titleClean
                    .replace(Regex("""^(?:paid|sent|payment|debited|spent)\s+(?:to\s+|at\s+|for\s+)?""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s+(?:successful|completed|via upi).*$""", RegexOption.IGNORE_CASE), "")
                    .trim()
            }
            if (stripped.isNotBlank() && stripped.length > 1 && !stripped.equals("successful", ignoreCase = true)) {
                return cleanNote(stripped)
            }
        }

        return ""
    }

    private fun cleanNote(raw: String): String {
        var cleaned = raw.trim()
            .replace(Regex("""[.,;:|#]+$"""), "")
            .replace(Regex("""\s+"""), " ")

        // Handle VPA like swiggy@icici or rahul@okhdfcbank
        if (cleaned.contains("@")) {
            val prefix = cleaned.substringBefore("@").trim()
            val strippedDigits = prefix.replace(Regex("""[0-9._-]+$"""), "").trim()
            if (strippedDigits.length >= 2 && !strippedDigits.all { it.isDigit() }) {
                cleaned = strippedDigits.replace(".", " ")
            } else if (prefix.isNotBlank()) {
                cleaned = prefix
            }
        }

        // Strip "vpa" prefix if extracted
        cleaned = cleaned.replace(Regex("""^(?:vpa\s+)""", RegexOption.IGNORE_CASE), "").trim()

        return cleaned.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
            }
    }
}
