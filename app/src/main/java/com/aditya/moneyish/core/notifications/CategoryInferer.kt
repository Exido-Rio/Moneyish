package com.aditya.moneyish.core.notifications

/**
 * Heuristic category inference for incoming UPI / banking transaction notes.
 * Default category IDs match MoneyishDatabase:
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

    fun infer(note: String, rawText: String): Long? {
        val combined = "$note $rawText".lowercase()
        return when {
            // Food & Drinks (id = 1)
            containsAny(
                combined,
                "swiggy", "zomato", "starbucks", "mcdonald", "kfc", "pizza", "burger",
                "cafe", "coffee", "restaurant", "hotel", "bakery", "dining", "bar",
                "tea", "chai", "subway", "domino", "dunkin", "haldiram", "biryani",
                "kitchen", "food", "beverage", "eatery",
            ) -> 1L

            // Transport & Fuel (id = 3)
            containsAny(
                combined,
                "uber", "ola", "rapido", "metro", "irctc", "rail", "petrol", "fuel",
                "shell", "indian oil", "bpcl", "hpcl", "fastag", "toll", "parking",
                "auto", "cab", "ride", "bus", "train", "flight", "indigo",
            ) -> 3L

            // Shopping & Groceries (id = 5)
            containsAny(
                combined,
                "amazon", "flipkart", "myntra", "ajio", "zara", "h&m", "meesho",
                "blinkit", "instamart", "zepto", "supermart", "mart", "store",
                "decathlon", "grocer", "supermarket", "retail", "mall", "nykaa",
            ) -> 5L

            // Health & Medical (id = 4)
            containsAny(
                combined,
                "apollo", "pharmacy", "1mg", "netmeds", "medplus", "hospital",
                "clinic", "dental", "lab", "diagnostics", "medicin", "chemist",
                "pharma", "care", "doctor",
            ) -> 4L

            // Housing & Utilities (id = 6)
            containsAny(
                combined,
                "bescom", "electricity", "water", "gas", "rent", "maintenance",
                "wifi", "broad", "act fibernet", "airtel", "jio", "vi", "recharge",
                "bill", "utility", "dth", "tata play",
            ) -> 6L

            // Financial & Investments (id = 7)
            containsAny(
                combined,
                "zerodha", "groww", "cred", "insurance", "lic", "mutual", "sip",
                "emi", "loan", "card payment", "bank charge", "fee", "tax",
                "kuvera", "indmoney",
            ) -> 7L

            // Lifestyle & Entertainment (id = 2)
            containsAny(
                combined,
                "netflix", "spotify", "prime", "hotstar", "cinema", "movie",
                "pvr", "inox", "bookmyshow", "game", "steam", "playstation",
                "salon", "spa", "gym", "fitness",
            ) -> 2L

            else -> null
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}

