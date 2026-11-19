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

    // 1. Hard Reject: Security OTPs, declined/failed, unpaid bill reminders, incoming payment requests
    private val HARD_REJECT_PATTERNS = listOf(
        Pattern.compile(
            """\b(?:otp|one time password|verification code|secret code|m-?pin|mpin|security code|auth code|do not share|never share)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:declined|failed|unsuccessful|cancelled|canceled|rejected|could not be processed|transaction failure|txn failed)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:bill generated|due date|is due on|payment due|amount due|minimum due|total due|pay before|pay by|reminder to pay|upcoming bill|to avoid late fee)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:requested money|collect request|approve request|mandate created|autopay scheduled|request to pay)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
    )

    // 2. Promotional & Offers Reject (FD offers, loan offers, card offers, marketing pitches)
    private val PROMO_OFFER_PATTERNS = listOf(
        Pattern.compile(
            """\b(?:approved offer|pre-?approved|pre-?qualified|special offer|festive offer|exclusive offer|limited period offer)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:fd approved|fd offer|fixed deposit offer|invest in fd|open fd|open a fixed deposit|term deposit offer)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:instant loan|personal loan|home loan|car loan|loan offer|apply for (?:a )?loan|eligible for loan|get instant loan)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:credit card offer|card offer|pre-?approved card|credit limit increased?|upgrade your card|annual fee waiver)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:offer of|avail now|apply now|claim now|congratulations|congrats|you are eligible|now eligible|win up to|flat \d+% off|scratch card)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        Pattern.compile(
            """\b(?:interest rate of|earn \d+%\s*p\.a\.|returns of \d+%|grow your money|investment opportunity)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
    )

    // Explicit completed banking debit clause (allows real transactions that have a marketing footer at the end)
    private val EXPLICIT_BANK_DEBIT_CLAUSE = Pattern.compile(
        """\b(?:debited from|debited for|debited by|has been debited|paid to|paid at|paid for|spent at|spent on|transferred to|withdrawn from)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    // 3. Positive Debit / Expense Action Verbs
    private val DEBIT_ACTION_PATTERN = Pattern.compile(
        """\b(?:debited|paid|spent|sent|transferred|withdrawn|purchase|deducted|auto-?debited|charged)\b|""" +
        """\b(?:payment (?:of|to|for|is|successful|completed)|paid successfully|txn (?:successful|completed)|transfer (?:successful|completed)|money sent)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    // 4. Positive Credit / Income Action Verbs
    private val CREDIT_ACTION_PATTERN = Pattern.compile(
        """\b(?:credited|received|refunded|deposited|cashback)\b|""" +
        """\b(?:money received|credit received)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    // 5. Amount Extraction Patterns
    // Priority: Amount immediately anchored to a transaction action verb
    private val ACTION_ANCHORED_AMOUNT = Pattern.compile(
        """(?:debited|paid|spent|sent|credited|received|refunded|deposited|transferred|withdrawn|charged|deducted|txn of|payment of)\s+(?:by|for|with|of)?\s*(?:₹|Rs\.?|INR)\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)|""" +
        """(?:₹|Rs\.?|INR)\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)\s+(?:has been\s+)?(?:debited|credited|paid|spent|sent|received|refunded|deposited|transferred|withdrawn|deducted)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Fallback amount pattern
    private val AMOUNT_PATTERN = Pattern.compile(
        """(?:₹|Rs\.?|INR)\s*([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex to extract merchant/recipient for EXPENSES after "to", "at", "towards", "for"
    private val RECIPIENT_AFTER_KEYWORD = Pattern.compile(
        """(?:to|at|towards|for)\s+(?:vpa\s+)?([A-Za-z0-9\s&'@_.-]{2,35}?)(?:\s+(?:₹|Rs\.?|INR)\s*[0-9]+|\s+(?:via|using|from|on|ref|is|successful|has|ref\s*no|upi\s*ref|dated|a/c)|\.|$)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex to extract sender for INCOME after "from", "by"
    private val SENDER_AFTER_KEYWORD = Pattern.compile(
        """(?:from|by)\s+(?:vpa\s+)?([A-Za-z0-9\s&'@_.-]{2,35}?)(?:\s+(?:₹|Rs\.?|INR)\s*[0-9]+|\s+(?:via|using|to|on|ref|is|successful|has|ref\s*no|upi\s*ref|dated|a/c)|\.|$)""",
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

        // 1. Hard Reject: Security OTPs, declined/failed, unpaid bill dues, incoming payment requests
        for (pattern in HARD_REJECT_PATTERNS) {
            if (pattern.matcher(combined).find()) return null
        }

        // 2. Positive action verification: Must contain an explicit debit or credit action verb
        val hasCredit = CREDIT_ACTION_PATTERN.matcher(combined).find()
        val hasDebit = DEBIT_ACTION_PATTERN.matcher(combined).find()

        // Reject non-transactional alerts (e.g. balance inquiry, account updates, generic ads)
        if (!hasCredit && !hasDebit) return null

        // 3. Promotional & Pre-approved Offers Filter (e.g. "FD approved offer 56600")
        for (pattern in PROMO_OFFER_PATTERNS) {
            if (pattern.matcher(combined).find()) {
                // If it contains promo/offer keywords, only allow if there is an explicit completed debit clause
                // (e.g. "Rs 350 debited from A/c XX1234 to Zomato. Avail loan at...")
                if (!EXPLICIT_BANK_DEBIT_CLAUSE.matcher(combined).find()) {
                    return null
                }
            }
        }

        // 4. Extract amount: prioritize action-anchored amount to avoid matching available balance
        val anchorMatcher = ACTION_ANCHORED_AMOUNT.matcher(combined)
        val amountStr = if (anchorMatcher.find()) {
            anchorMatcher.group(1) ?: anchorMatcher.group(2)
        } else {
            val fallbackMatcher = AMOUNT_PATTERN.matcher(combined)
            var candidate: String? = null
            while (fallbackMatcher.find()) {
                val matchStart = fallbackMatcher.start()
                val prefix = combined.substring(0, matchStart).lowercase()
                val isBalanceAmount = prefix.contains("bal:") || prefix.contains("balance:") ||
                    prefix.contains("avail bal") || prefix.contains("available balance") ||
                    prefix.contains("credit limit")
                if (!isBalanceAmount) {
                    candidate = fallbackMatcher.group(1)
                    break
                }
            }
            candidate
        }?.replace(",", "") ?: return null

        val minor = Money.parseToMinor(amountStr, "INR") ?: return null
        if (minor <= 0L) return null

        // 5. Determine type (INCOME vs EXPENSE)
        val type = if (hasCredit) TransactionType.INCOME else TransactionType.EXPENSE

        // 6. Extract note (Receiver for Expense, Sender for Income)
        var note = extractNote(combined, safeTitle, safeText, hasCredit)
        if (note.isBlank()) {
            note = if (hasCredit) "Received" else "Payment"
        }

        // 7. Generate deduplication key (hash of amount, note and timestamp truncated to 1 minute)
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
            val isAppName = titleClean.equals("PhonePe", true) || titleClean.equals("Google Pay", true) ||
                titleClean.equals("Paytm", true) || titleClean.equals("BHIM", true) || titleClean.equals("CRED", true)
            if (stripped.isNotBlank() && stripped.length > 1 && !stripped.equals("successful", ignoreCase = true) && !isAppName) {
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
