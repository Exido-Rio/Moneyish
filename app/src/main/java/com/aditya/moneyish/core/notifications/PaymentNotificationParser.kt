package com.aditya.moneyish.core.notifications

import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import java.util.Locale
import java.util.regex.Pattern

enum class ParseRejectReason(val label: String) {
    EMPTY("Empty notification text"),
    OTP_OR_SECURITY("Security / OTP message"),
    FAILED_OR_DECLINED("Failed, declined, or cancelled transaction"),
    BILL_DUE_OR_REQUEST("Unpaid bill reminder or collect request"),
    NO_TRANSACTION_VERB("No payment debit/credit action found"),
    PROMO_OR_OFFER("Promotional or pre-approved offer"),
    BALANCE_ONLY_OR_NO_AMOUNT("Balance/limit alert or no transaction amount"),
    INVALID_AMOUNT("Could not parse valid transaction amount"),
}

sealed class ParseOutcome {
    data class Success(val parsed: ParsedNotification) : ParseOutcome()
    data class Rejected(val reason: ParseRejectReason, val detail: String = reason.label) : ParseOutcome()
}

data class ParsedNotification(
    val amountMinor: Long,
    val currencyCode: String,
    val note: String,
    val type: TransactionType,
    val externalRef: String,
    val utrRef: String? = null,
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
        ParseRejectReason.OTP_OR_SECURITY to Pattern.compile(
            """\b(?:otp|one time password|verification code|secret code|m-?pin|mpin|security code|auth code|do not share|never share)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        ParseRejectReason.FAILED_OR_DECLINED to Pattern.compile(
            """\b(?:declined|failed|unsuccessful|cancelled|canceled|rejected|could not be processed|transaction failure|txn failed)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        ParseRejectReason.BILL_DUE_OR_REQUEST to Pattern.compile(
            """\b(?:bill generated|due date|is due on|payment due|amount due|minimum due|total due|pay before|pay by|reminder to pay|upcoming bill|to avoid late fee)\b""",
            Pattern.CASE_INSENSITIVE,
        ),
        ParseRejectReason.BILL_DUE_OR_REQUEST to Pattern.compile(
            """\b(?:requested money|collect request|approve request|mandate created|autopay scheduled|request to pay|payment request|sent (?:you )?(?:a )?request|requesting\s+(?:money|₹|rs\.?|inr|\$|€|£)?\s*[0-9]*)\b""",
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

    // Explicit completed banking debit/credit clauses (allow real txns that carry a marketing footer)
    private val EXPLICIT_BANK_DEBIT_CLAUSE = Pattern.compile(
        """\b(?:debited from|debited for|debited by|has been debited|paid to|paid at|paid for|spent at|spent on|transferred to|withdrawn from|deducted from)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    private val EXPLICIT_BANK_CREDIT_CLAUSE = Pattern.compile(
        """\b(?:credited to (?:your )?(?:a/c|ac|acct|account|bank|wallet)|credited in (?:your )?(?:a/c|ac|acct|account)|deposited in|deposited to|has been credited|received from|refunded to)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    // Promotional cashback/reward suffix attached to a primary debit/credit alert
    private val PROMO_SUFFIX_PATTERN = Pattern.compile(
        """(?:\.\s*|\|\s*|!\s*)(?:earn|win|get|unlock(?:ed)?|avail|apply|claim)\s+(?:[^.|!]{0,40}?\b)?(?:cashback|reward|rewards|discount|bonus|pre-?approved|loan|offer|scratch\s+card).*$""",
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

    private val STRONG_DEBIT_CUE = Pattern.compile(
        """\b(?:debited from|debited by|has been debited|paid to|paid at|spent at|spent on|withdrawn from|auto-?debited|deducted from|charged to|sent to|transferred to|amount debited|amount paid)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    private val STRONG_CREDIT_CUE = Pattern.compile(
        """\b(?:credited to (?:your )?(?:a/c|ac|acct|account|bank|wallet)|credited in|has been credited|deposited in|deposited to|received from|sent you|refunded to|cashback credited|cashback received|amount credited|money received)\b""",
        Pattern.CASE_INSENSITIVE,
    )

    private const val CURRENCY_GROUP = """(₹|Rs\.?|INR|\$|USD|€|EUR|£|GBP)"""
    private const val NUMBER_GROUP = """([0-9]+(?:,[0-9]+)*(?:\.[0-9]{1,2})?)"""
    private const val VERB_GROUP =
        """(debited|credited|paid|spent|sent|received|refunded|deposited|transferred|withdrawn|charged|deducted|txn of|payment of|amount debited|amount paid|amount credited)"""

    // 5. Amount Extraction Patterns
    // Priority: Amount immediately anchored to a transaction action verb
    private val ACTION_ANCHORED_AMOUNT = Pattern.compile(
        """$VERB_GROUP\s*(?::|by|for|with|of|is)?\s*$CURRENCY_GROUP\s*$NUMBER_GROUP|""" +
            """$CURRENCY_GROUP\s*$NUMBER_GROUP\s*(?:has been\s+)?$VERB_GROUP""",
        Pattern.CASE_INSENSITIVE,
    )

    // Fallback amount pattern
    private val AMOUNT_PATTERN = Pattern.compile(
        """$CURRENCY_GROUP\s*$NUMBER_GROUP""",
        Pattern.CASE_INSENSITIVE,
    )

    // Balance / limit / promo prefix immediately before an amount (checked on short lookback window)
    private val BALANCE_OR_PROMO_LOOKBACK = Pattern.compile(
        """(?:avl\.?\s*bal|avail\.?\s*bal|available\s+bal(?:ance)?|closing\s+bal(?:ance)?|total\s+bal(?:ance)?|\bbal(?:ance)?|credit\s+limit|avl\.?\s*lmt|\blmt\b|up\s*to|win|earn|save|min(?:imum)?\s+due|total\s+due)\s*[:\-]?\s*$""",
        Pattern.CASE_INSENSITIVE,
    )

    // Extract 12-digit NPCI UTR / UPI Ref / RRN when present
    private val UTR_PATTERN = Pattern.compile(
        """\b(?:utr|upi\s*ref(?:\s*no)?|ref(?:\s*no)?|rrn|txn\s*id|transaction\s*id)\b\s*(?:is|:|#|-)?\s*([A-Za-z0-9]{8,22})""",
        Pattern.CASE_INSENSITIVE,
    )

    private val STOP_WORDS_TAIL =
        """(?:amount(?:\s+(?:debited|credited|paid|spent|received))?|amt(?:\s+(?:debited|credited|paid))?|debited|credited|paid|spent|sent|received|transferred|successful(?:ly)?|sucesfully|succesfully|completed|confirmed|processed|done|via|using|through|with|from|on|in|ref(?:\s*no)?|upi(?:\s*(?:ref|id|txn|transaction))?|utr|rrn|txn(?:\s*id)?|transaction(?:\s*id)?|order|status|is|has|dated|date|a/c|ac|acct|account|card|avl|avail|available|bal|balance|if\s+not|not\s+you|call|http)"""

    // Regex to extract merchant/recipient for EXPENSES after word-bounded "to", "at", "towards", "for"
    private val RECIPIENT_AFTER_KEYWORD = Pattern.compile(
        """\b(?:to|at|towards|for)\s+(?:vpa\s+)?([A-Za-z0-9\s&'@_./-]{2,42}?)(?=\s*$CURRENCY_GROUP\s*[0-9]+|\s+$STOP_WORDS_TAIL\b|\.\s+(?:avail|avl|bal|earn|win|get|apply|claim|if|not|call|click|http)\b|\s*[|,;\n\r(]|$)""",
        Pattern.CASE_INSENSITIVE,
    )

    // Regex to extract sender for INCOME after word-bounded "from", "by"
    private val SENDER_AFTER_KEYWORD = Pattern.compile(
        """\b(?:from|by)\s+(?:vpa\s+)?([A-Za-z0-9\s&'@_./-]{2,42}?)(?=\s*$CURRENCY_GROUP\s*[0-9]+|\s+$STOP_WORDS_TAIL\b|\.\s+(?:avail|avl|bal|earn|win|get|apply|claim|if|not|call|click|http)\b|\s*[|,;\n\r(]|$)""",
        Pattern.CASE_INSENSITIVE,
    )

    private val GENERIC_NON_MERCHANTS = setOf(
        "you", "your", "a/c", "ac", "acct", "account", "your a/c", "your ac", "your account",
        "bank", "upi", "vpa", "merchant", "beneficiary", "payee", "sender",
        "amount debited", "amount paid", "amount credited", "amount spent",
        "transaction alert", "payment alert", "debit alert", "credit alert",
        "alert", "notification", "successful", "sucesfully", "successfully", "completed",
        "kotak", "kotak bank", "kotak 811", "hdfc", "hdfc bank", "sbi", "icici", "icici bank",
        "axis", "axis bank", "phonepe", "google pay", "gpay", "paytm", "bhim", "cred",
        "amazon pay", "samsung pay",
    )

    private val TRAILING_NOISE_REGEX = Regex(
        """(?:\s+(?:amount(?:\s+(?:debited|credited|paid|spent|received))?|amt(?:\s+(?:debited|credited|paid))?|debited|credited|paid|spent|sent|received|transferred|successful(?:ly)?|sucesfully|succesfully|completed|confirmed|processed|done|via\s+upi|upi\s+transaction|transaction|txn))+$""",
        RegexOption.IGNORE_CASE,
    )

    private val SYNTHETIC_VPA_PREFIX = Regex(
        """^(?:paytmqr\d+|q\d+|bharatpe\.\d+|gpay-\d+|\d{8,}|pos\.\d+)$""",
        RegexOption.IGNORE_CASE,
    )

    fun isPaymentApp(packageName: String): Boolean {
        if (KNOWN_PAYMENT_PACKAGES.contains(packageName)) return true
        val lower = packageName.lowercase(Locale.ROOT)
        return lower.contains("kotak") || lower.contains("upi") || lower.contains("pay") || lower.contains("bank")
    }

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
        notificationTime: Long = System.currentTimeMillis(),
        bigText: String? = null,
        lines: List<String> = emptyList(),
        defaultCurrency: String = "INR",
    ): ParsedNotification? = when (
        val outcome = parseWithDiagnostics(
            packageName = packageName,
            title = title,
            text = text,
            bigText = bigText,
            lines = lines,
            notificationTime = notificationTime,
            defaultCurrency = defaultCurrency,
        )
    ) {
        is ParseOutcome.Success -> outcome.parsed
        is ParseOutcome.Rejected -> null
    }

    fun parseWithDiagnostics(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String? = null,
        lines: List<String> = emptyList(),
        notificationTime: Long = System.currentTimeMillis(),
        defaultCurrency: String = "INR",
    ): ParseOutcome {
        val safeTitle = title?.trim().orEmpty()
        val bodyParts = buildList {
            val trimmedBig = bigText?.trim().orEmpty()
            val trimmedText = text?.trim().orEmpty()
            if (trimmedBig.isNotEmpty()) {
                add(trimmedBig)
                if (trimmedText.isNotEmpty() && !trimmedBig.contains(trimmedText, ignoreCase = true)) {
                    add(trimmedText)
                }
            } else if (trimmedText.isNotEmpty()) {
                add(trimmedText)
            }
            lines.map { it.trim() }.filter { it.isNotEmpty() }.forEach { line ->
                if (none { it.contains(line, ignoreCase = true) }) {
                    add(line)
                }
            }
        }

        val rawCombined = (listOf(safeTitle) + bodyParts)
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .trim()

        if (rawCombined.isEmpty()) {
            return ParseOutcome.Rejected(ParseRejectReason.EMPTY)
        }

        // Normalize line breaks into explicit segment delimiters so fields don't bleed together
        val segments = rawCombined
            .split(Regex("""[\r\n|]+"""))
            .map { it.replace(Regex("""\s+"""), " ").trim() }
            .filter { it.isNotEmpty() }

        val combined = segments.joinToString(" | ")

        // 1. Hard Reject: Security OTPs, declined/failed, unpaid bill dues, incoming payment requests
        for ((reason, pattern) in HARD_REJECT_PATTERNS) {
            if (pattern.matcher(combined).find()) {
                return ParseOutcome.Rejected(reason)
            }
        }

        // 2. Promotional & Pre-approved Offers Filter
        for (pattern in PROMO_OFFER_PATTERNS) {
            if (pattern.matcher(combined).find()) {
                val hasExplicitBankAction = EXPLICIT_BANK_DEBIT_CLAUSE.matcher(combined).find() ||
                    EXPLICIT_BANK_CREDIT_CLAUSE.matcher(combined).find()
                if (!hasExplicitBankAction) {
                    return ParseOutcome.Rejected(ParseRejectReason.PROMO_OR_OFFER)
                }
            }
        }

        // Strip trailing promotional cashback/offer footer ONLY when an earlier primary txn verb exists
        val scoringText = stripTrailingPromoIfPrimaryVerbExists(combined)

        // 3. Positive action verification: Must contain an explicit debit or credit action verb
        val hasCredit = CREDIT_ACTION_PATTERN.matcher(scoringText).find()
        val hasDebit = DEBIT_ACTION_PATTERN.matcher(scoringText).find()
        if (!hasCredit && !hasDebit) {
            return ParseOutcome.Rejected(ParseRejectReason.NO_TRANSACTION_VERB)
        }

        // 4. Extract amount + currency (prioritize action-anchored amount)
        val extractedAmount = extractPrimaryAmount(scoringText, defaultCurrency)
            ?: return ParseOutcome.Rejected(ParseRejectReason.BALANCE_ONLY_OR_NO_AMOUNT)

        val minor = Money.parseToMinor(extractedAmount.numberStr, extractedAmount.currencyCode)
            ?: return ParseOutcome.Rejected(ParseRejectReason.INVALID_AMOUNT)
        if (minor <= 0L) {
            return ParseOutcome.Rejected(ParseRejectReason.INVALID_AMOUNT)
        }

        // 5. Determine transaction direction using weighted cues & anchored verb
        val type = classifyDirection(scoringText, extractedAmount.anchoredVerb, hasDebit, hasCredit)
        val isIncome = type == TransactionType.INCOME

        // 6. Extract UTR / UPI Ref if present
        val utrRef = extractUtr(combined)

        // 7. Extract clean merchant/person note segment-by-segment (from promo-stripped text)
        val scoringSegments = scoringText
            .split(" | ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        var note = extractNote(scoringSegments, safeTitle, isIncome)
        if (note.isBlank()) {
            note = if (isIncome) "Received" else "Payment"
        }

        val timeMinute = notificationTime / 60_000
        val externalRef = if (utrRef != null) {
            "utr_${utrRef.lowercase(Locale.ROOT)}"
        } else {
            "notif_${minor}_${note.lowercase(Locale.ROOT).replace(" ", "_")}_$timeMinute"
        }

        return ParseOutcome.Success(
            ParsedNotification(
                amountMinor = minor,
                currencyCode = extractedAmount.currencyCode,
                note = note.take(50),
                type = type,
                externalRef = externalRef,
                utrRef = utrRef,
            ),
        )
    }

    /**
     * Post-capture scrubber useful for cleaning legacy captured notes (e.g.
     * "Nitish singg debited sucesfully", "Commudle Amount Debited", "[Possible duplicate] Swiggy").
     */
    fun scrubCapturedNote(rawNote: String): String {
        val withoutPrefix = rawNote
            .replace(Regex("""^\[(?:Possible duplicate|Possible transfer)]\s*""", RegexOption.IGNORE_CASE), "")
            .trim()
        return cleanNote(withoutPrefix)
    }

    private fun stripTrailingPromoIfPrimaryVerbExists(text: String): String {
        val promoMatcher = PROMO_SUFFIX_PATTERN.matcher(text)
        if (!promoMatcher.find()) return text
        val prefix = text.substring(0, promoMatcher.start()).trim()
        val prefixHasVerb = DEBIT_ACTION_PATTERN.matcher(prefix).find() ||
            CREDIT_ACTION_PATTERN.matcher(prefix).find()
        return if (prefixHasVerb) prefix else text
    }

    private data class ExtractedAmount(
        val numberStr: String,
        val currencyCode: String,
        val anchoredVerb: String? = null,
    )

    private fun extractPrimaryAmount(text: String, defaultCurrency: String): ExtractedAmount? {
        val anchorMatcher = ACTION_ANCHORED_AMOUNT.matcher(text)
        while (anchorMatcher.find()) {
            val verb = (anchorMatcher.group(1) ?: anchorMatcher.group(6))?.trim()
            val currencyToken = anchorMatcher.group(2) ?: anchorMatcher.group(4)
            val rawNumber = anchorMatcher.group(3) ?: anchorMatcher.group(5)
            if (rawNumber != null && !isPrecededByBalanceOrPromo(text, anchorMatcher.start())) {
                return ExtractedAmount(
                    numberStr = rawNumber.replace(",", ""),
                    currencyCode = mapCurrencyToken(currencyToken, defaultCurrency),
                    anchoredVerb = verb,
                )
            }
        }

        val fallbackMatcher = AMOUNT_PATTERN.matcher(text)
        while (fallbackMatcher.find()) {
            val matchStart = fallbackMatcher.start()
            if (!isPrecededByBalanceOrPromo(text, matchStart)) {
                val currencyToken = fallbackMatcher.group(1)
                val rawNumber = fallbackMatcher.group(2) ?: continue
                return ExtractedAmount(
                    numberStr = rawNumber.replace(",", ""),
                    currencyCode = mapCurrencyToken(currencyToken, defaultCurrency),
                    anchoredVerb = null,
                )
            }
        }
        return null
    }

    private fun isPrecededByBalanceOrPromo(text: String, matchStart: Int): Boolean {
        val windowStart = (matchStart - 32).coerceAtLeast(0)
        val lookback = text.substring(windowStart, matchStart)
        return BALANCE_OR_PROMO_LOOKBACK.matcher(lookback).find()
    }

    private fun mapCurrencyToken(token: String?, defaultCurrency: String): String {
        val normalized = token?.trim()?.uppercase(Locale.ROOT) ?: return defaultCurrency
        return when {
            normalized == "₹" || normalized.startsWith("RS") || normalized == "INR" -> "INR"
            normalized == "$" || normalized == "USD" -> "USD"
            normalized == "€" || normalized == "EUR" -> "EUR"
            normalized == "£" || normalized == "GBP" -> "GBP"
            else -> defaultCurrency
        }
    }

    private fun classifyDirection(
        text: String,
        anchoredVerb: String?,
        hasDebit: Boolean,
        hasCredit: Boolean,
    ): TransactionType {
        if (hasDebit && !hasCredit) return TransactionType.EXPENSE
        if (hasCredit && !hasDebit) return TransactionType.INCOME

        var debitScore = 0
        var creditScore = 0

        val verbLower = anchoredVerb?.lowercase(Locale.ROOT).orEmpty()
        when {
            verbLower.contains("debit") || verbLower.contains("paid") || verbLower.contains("spent") ||
                verbLower.contains("sent") || verbLower.contains("withdrawn") ||
                verbLower.contains("deducted") || verbLower.contains("charged") ||
                verbLower.contains("payment") || verbLower.contains("transferred") -> debitScore += 3
            verbLower.contains("credit") || verbLower.contains("received") ||
                verbLower.contains("refund") || verbLower.contains("deposit") -> creditScore += 3
        }

        if (STRONG_DEBIT_CUE.matcher(text).find()) debitScore += 3
        if (STRONG_CREDIT_CUE.matcher(text).find()) creditScore += 3

        // "credited to <merchant>" paired with "debited from" is an outward transfer/expense
        if (EXPLICIT_BANK_DEBIT_CLAUSE.matcher(text).find()) debitScore += 2
        if (EXPLICIT_BANK_CREDIT_CLAUSE.matcher(text).find()) creditScore += 2

        return if (creditScore > debitScore) TransactionType.INCOME else TransactionType.EXPENSE
    }

    private fun extractUtr(text: String): String? {
        val matcher = UTR_PATTERN.matcher(text)
        while (matcher.find()) {
            val candidate = matcher.group(1)?.trim().orEmpty()
            // Must contain at least 6 digits so words like "reference" aren't captured
            if (candidate.count { it.isDigit() } >= 6) {
                return candidate
            }
        }
        return null
    }

    private fun extractNote(segments: List<String>, title: String, isIncome: Boolean): String {
        val primaryPattern = if (isIncome) SENDER_AFTER_KEYWORD else RECIPIENT_AFTER_KEYWORD
        val secondaryPattern = if (isIncome) RECIPIENT_AFTER_KEYWORD else SENDER_AFTER_KEYWORD

        var fallbackSyntheticVpa: String? = null

        // 1. Scan segment by segment so labels on the next line never bleed into the payee name
        for (segment in segments) {
            val matcher = primaryPattern.matcher(segment)
            while (matcher.find()) {
                val raw = matcher.group(1)?.trim().orEmpty()
                val isSyntheticVpa = isSyntheticVpaCandidate(raw)
                val cleaned = cleanNote(raw)
                if (isUsableMerchant(cleaned)) {
                    if (isSyntheticVpa) {
                        if (fallbackSyntheticVpa == null) fallbackSyntheticVpa = cleaned
                    } else {
                        return cleaned
                    }
                }
            }
        }

        // 2. Fallback to title stripping
        val titleClean = title
            .replace(AMOUNT_PATTERN.toRegex(), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (titleClean.isNotBlank() && titleClean.length in 2..45) {
            val stripped = if (isIncome) {
                titleClean
                    .replace(Regex("""^(?:received|credited|refunded)\s+(?:from\s+|by\s+)?""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s+(?:sent you|credited to your|has sent).*$""", RegexOption.IGNORE_CASE), "")
                    .trim()
            } else {
                titleClean
                    .replace(Regex("""^(?:paid|sent|payment|debited|spent)\s+(?:to\s+|at\s+|for\s+|towards\s+)?""", RegexOption.IGNORE_CASE), "")
                    .replace(Regex("""\s+(?:successful(?:ly)?|sucesfully|succesfully|completed|via upi).*$""", RegexOption.IGNORE_CASE), "")
                    .trim()
            }
            val cleanedTitle = cleanNote(stripped)
            if (isUsableMerchant(cleanedTitle) && !isSyntheticVpaCandidate(stripped)) {
                return cleanedTitle
            }
        }

        // 3. Last-resort check with secondary keyword if nothing else matched cleanly
        for (segment in segments) {
            val matcher = secondaryPattern.matcher(segment)
            if (matcher.find()) {
                val raw = matcher.group(1)?.trim().orEmpty()
                val cleaned = cleanNote(raw)
                if (isUsableMerchant(cleaned) && !isSyntheticVpaCandidate(raw)) {
                    return cleaned
                }
            }
        }

        return fallbackSyntheticVpa ?: ""
    }

    private fun isSyntheticVpaCandidate(raw: String): Boolean {
        if (!raw.contains("@")) return false
        val prefix = raw.substringBefore("@").trim()
        return SYNTHETIC_VPA_PREFIX.matches(prefix)
    }

    private fun isUsableMerchant(cleaned: String): Boolean {
        if (cleaned.length < 2) return false
        val lower = cleaned.lowercase(Locale.ROOT)
        if (lower in GENERIC_NON_MERCHANTS) return false
        if (lower.startsWith("a/c ") || lower.startsWith("ac ") || lower.startsWith("xx") ||
            lower.startsWith("your ") || lower.startsWith("card ")
        ) {
            return false
        }
        if (cleaned.all { it.isDigit() || it == 'x' || it == 'X' || it == '*' }) return false
        return true
    }

    private fun cleanNote(raw: String): String {
        var cleaned = raw.trim()
            .replace(Regex("""^[.,;:|#\-–—]+"""), "")
            .replace(Regex("""[.,;:|#\-–—]+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

        // Handle VPA like swiggy@icici or rahul.sharma@okhdfcbank
        if (cleaned.contains("@")) {
            val beforeSpace = cleaned.substringBefore(" ")
            val vpaSource = if (beforeSpace.contains("@")) beforeSpace else cleaned
            val prefix = vpaSource.substringBefore("@").trim()
            val strippedDigits = prefix.replace(Regex("""[0-9._-]+$"""), "").trim()
            if (strippedDigits.length >= 2 && !strippedDigits.all { it.isDigit() }) {
                cleaned = strippedDigits.replace(".", " ").replace("_", " ")
            } else if (prefix.isNotBlank()) {
                cleaned = prefix
            }
        }

        // Strip leading "vpa" or "upi" prefix if extracted
        cleaned = cleaned
            .replace(Regex("""^(?:vpa\s+|upi\s+)""", RegexOption.IGNORE_CASE), "")
            .trim()

        // Iteratively scrub trailing status/banking boilerplate words (e.g. "debited sucesfully", "Amount Debited")
        var previous: String
        do {
            previous = cleaned
            cleaned = cleaned.replace(TRAILING_NOISE_REGEX, "").trim()
            cleaned = cleaned.replace(Regex("""[.,;:|#\-–—]+$"""), "").trim()
        } while (cleaned != previous && cleaned.isNotEmpty())

        if (cleaned.isEmpty()) return ""

        val isAllCapsPhrase = cleaned.none { it.isLowerCase() }
        return cleaned.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { word ->
                when {
                    isAllCapsPhrase -> word.lowercase(Locale.ROOT)
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                    word.none { it.isUpperCase() } -> word
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
                    else -> word
                }
            }
    }
}
