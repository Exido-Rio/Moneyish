package com.aditya.moneyish.core.notifications

import com.aditya.moneyish.core.database.CategoryEntity
import com.aditya.moneyish.core.database.RecentNote
import com.aditya.moneyish.core.money.TransactionType
import java.util.Locale
import java.util.regex.Pattern

/**
 * Word-boundary & user-aware category inference for incoming UPI / banking
 * transaction notes.
 * Starter category IDs match MoneyishDatabase:
 * 1: Food
 * 2: Lifestyle
 * 3: Transport
 * 4: Health
 * 5: Shopping
 * 6: Housing
 * 7: Financial
 * 8: Miscellaneous
 * 100: Income
 */
object CategoryInferer {

    private val FOOD_PATTERN = wordPattern(
        "swiggy", "zomato", "starbucks", "mcdonald", "mcdonalds", "kfc", "pizza", "burger",
        "cafe", "coffee", "restaurant", "hotel", "bakery", "dining", "bar",
        "tea", "chai", "subway", "domino", "dominos", "dunkin", "haldiram", "haldirams",
        "biryani", "kitchen", "food", "beverage", "eatery", "bistro", "eatclub", "eatsure",
    )

    private val TRANSPORT_PATTERN = wordPattern(
        "uber", "ola", "rapido", "metro", "irctc", "rail", "railways", "petrol", "diesel", "fuel",
        "shell", "indian oil", "iocl", "bpcl", "hpcl", "hp petrol", "fastag", "toll", "parking",
        "auto", "cab", "taxi", "ride", "bus", "redbus", "train", "flight", "indigo",
        "air india", "vistara", "makemytrip", "goibibo", "yulu",
    )

    private val SHOPPING_PATTERN = wordPattern(
        "amazon", "flipkart", "myntra", "ajio", "zara", "h&m", "meesho",
        "blinkit", "instamart", "zepto", "bigbasket", "dmart", "supermart", "mart", "store",
        "decathlon", "grocer", "groceries", "supermarket", "retail", "mall", "nykaa",
        "reliancedigital", "croma", "ikea",
    )

    private val HEALTH_PATTERN = wordPattern(
        "apollo", "pharmacy", "1mg", "tata 1mg", "netmeds", "medplus", "pharmeasy", "hospital",
        "clinic", "dental", "lab", "diagnostics", "medicine", "medicines", "chemist",
        "pharma", "healthcare", "doctor", "medical",
    )

    private val HOUSING_PATTERN = wordPattern(
        "bescom", "electricity", "water", "gas", "piped gas", "rent", "maintenance",
        "wifi", "broadband", "act fibernet", "airtel", "jio", "jiofiber", "vi", "vodafone",
        "recharge", "bill", "utility", "utilities", "dth", "tata play", "nobroker",
    )

    private val FINANCIAL_PATTERN = wordPattern(
        "zerodha", "groww", "cred", "insurance", "lic", "mutual fund", "mutual", "sip",
        "emi", "loan", "card payment", "credit card", "bank charge", "fee", "tax",
        "kuvera", "indmoney", "angel one", "upstox", "coin",
    )

    private val LIFESTYLE_PATTERN = wordPattern(
        "netflix", "spotify", "prime", "amazon prime", "hotstar", "jiohotstar", "youtube",
        "cinema", "movie", "movies", "pvr", "inox", "bookmyshow", "game", "games",
        "steam", "playstation", "salon", "spa", "gym", "fitness", "cult", "cultfit",
    )

    fun infer(note: String, rawText: String): Long? =
        infer(note = note, rawText = rawText, categories = emptyList(), recentNotes = emptyList())

    fun infer(
        note: String,
        rawText: String,
        categories: List<CategoryEntity>,
        recentNotes: List<RecentNote>,
    ): Long? {
        val cleanNote = note.trim()
        val combined = "$cleanNote $rawText".trim()

        // 1. Historical merchant match (exact normalized first, then token overlap for slight variants)
        if (cleanNote.isNotBlank()) {
            val expenseHistory = recentNotes.filter { it.type == TransactionType.EXPENSE.name }
            val normalizedNote = normalizeTokens(cleanNote).joinToString(" ")
            val exact = expenseHistory.firstOrNull {
                normalizeTokens(it.note).joinToString(" ") == normalizedNote
            }
            if (exact != null) return exact.categoryId

            val noteTokens = normalizeTokens(cleanNote).filter { it.length >= 3 }.toSet()
            if (noteTokens.isNotEmpty()) {
                val tokenMatch = expenseHistory.firstOrNull { hist ->
                    val histTokens = normalizeTokens(hist.note).filter { it.length >= 3 }.toSet()
                    histTokens.isNotEmpty() && (noteTokens.containsAll(histTokens) || histTokens.containsAll(noteTokens))
                }
                if (tokenMatch != null) return tokenMatch.categoryId
            }
        }

        // 2. User-created custom categories matched by whole word/token against note + raw text
        val combinedTokens = normalizeTokens(combined).toSet()
        val userExpenseCategories = categories.filter {
            it.isUserCreated && it.type == TransactionType.EXPENSE.name
        }
        for (cat in userExpenseCategories) {
            val catTokens = normalizeTokens(cat.name).filter { it.length >= 2 }
            if (catTokens.isNotEmpty() && catTokens.all { it in combinedTokens }) {
                return cat.id
            }
        }

        // 3. Word-boundary curated keyword dictionary
        // Note: Transport is evaluated before Financial so "City Taxi" matches "taxi" rather than "tax".
        return when {
            FOOD_PATTERN.matcher(combined).find() -> 1L
            TRANSPORT_PATTERN.matcher(combined).find() -> 3L
            SHOPPING_PATTERN.matcher(combined).find() -> 5L
            HEALTH_PATTERN.matcher(combined).find() -> 4L
            HOUSING_PATTERN.matcher(combined).find() -> 6L
            FINANCIAL_PATTERN.matcher(combined).find() -> 7L
            LIFESTYLE_PATTERN.matcher(combined).find() -> 2L
            else -> null
        }
    }

    private fun wordPattern(vararg keywords: String): Pattern {
        val joined = keywords
            .sortedByDescending { it.length }
            .joinToString("|") { Pattern.quote(it) }
        return Pattern.compile("""(?<![A-Za-z0-9])(?:$joined)(?![A-Za-z0-9])""", Pattern.CASE_INSENSITIVE)
    }

    private fun normalizeTokens(text: String): List<String> =
        text.lowercase(Locale.ROOT)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.isNotBlank() }
}
