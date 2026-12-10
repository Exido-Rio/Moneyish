package com.aditya.moneyish.core.design.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Redeem
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WineBar
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Icon resolution for categories. Seeded categories map by stable id;
 * user-created ones carry an icon key chosen at creation. Unknown → tag.
 */
object CategoryIcons {

    data class IconChoice(
        val key: String,
        val label: String,
        val vector: ImageVector,
        val keywords: List<String>,
    )

    val ALL_CHOICES: List<IconChoice> = listOf(
        IconChoice(
            key = "tag",
            label = "Tag",
            vector = Icons.Rounded.LocalOffer,
            keywords = listOf("tag", "label", "custom", "category", "misc", "other", "general"),
        ),
        IconChoice(
            key = "home",
            label = "Home",
            vector = Icons.Rounded.Home,
            keywords = listOf("home", "house", "rent", "apartment", "flat", "mortgage", "housing", "furniture", "maintenance", "room", "stay"),
        ),
        IconChoice(
            key = "food",
            label = "Food",
            vector = Icons.Rounded.Restaurant,
            keywords = listOf("food", "restaurant", "dining", "lunch", "dinner", "breakfast", "meal", "pizza", "burger", "biryani", "eat", "kitchen", "grocery", "groceries", "swiggy", "zomato", "snack"),
        ),
        IconChoice(
            key = "cafe",
            label = "Coffee",
            vector = Icons.Rounded.LocalCafe,
            keywords = listOf("coffee", "cafe", "tea", "chai", "latte", "espresso", "cappuccino", "starbucks", "bakery", "matcha", "boba", "drink", "beverage"),
        ),
        IconChoice(
            key = "car",
            label = "Transport",
            vector = Icons.Rounded.DirectionsCar,
            keywords = listOf("car", "transport", "cab", "taxi", "uber", "ola", "rapido", "auto", "fuel", "petrol", "diesel", "gas", "metro", "bus", "train", "commute", "parking", "toll", "bike", "ride"),
        ),
        IconChoice(
            key = "bag",
            label = "Shopping",
            vector = Icons.Rounded.ShoppingBag,
            keywords = listOf("bag", "shopping", "shop", "store", "mall", "clothes", "fashion", "shoes", "amazon", "flipkart", "myntra", "groceries", "market", "retail", "purchase", "buy"),
        ),
        IconChoice(
            key = "bolt",
            label = "Utilities",
            vector = Icons.Rounded.Bolt,
            keywords = listOf("bolt", "electric", "electricity", "power", "bill", "bills", "energy", "utility", "utilities", "wifi", "internet", "broadband", "gas", "water", "charge", "subscription"),
        ),
        IconChoice(
            key = "music",
            label = "Music",
            vector = Icons.Rounded.MusicNote,
            keywords = listOf("music", "song", "spotify", "apple", "concert", "audio", "podcast", "guitar", "entertainment", "movie", "netflix", "party", "streaming", "media"),
        ),
        IconChoice(
            key = "money",
            label = "Money",
            vector = Icons.Rounded.Paid,
            keywords = listOf("money", "cash", "salary", "income", "bonus", "pay", "payment", "freelance", "dividend", "profit", "bank", "savings", "invest", "investment", "sip", "mutual", "stock", "tax", "loan", "emi", "refund", "wallet", "finance"),
        ),
        IconChoice(
            key = "love",
            label = "Wellness",
            vector = Icons.Rounded.FavoriteBorder,
            keywords = listOf("love", "family", "partner", "date", "charity", "donate", "donation", "pet", "dog", "cat", "care", "wellness", "selfcare"),
        ),
        IconChoice(
            key = "shield",
            label = "Insurance",
            vector = Icons.Rounded.Security,
            keywords = listOf("shield", "insurance", "security", "protect", "safety", "warranty", "policy", "health insurance", "life", "guard"),
        ),
        IconChoice(
            key = "phone",
            label = "Tech",
            vector = Icons.Rounded.Smartphone,
            keywords = listOf("phone", "mobile", "recharge", "airtel", "jio", "tech", "gadget", "electronics", "laptop", "app", "software", "icloud", "data"),
        ),
        IconChoice(
            key = "flight",
            label = "Travel",
            vector = Icons.Rounded.Flight,
            keywords = listOf("flight", "travel", "trip", "vacation", "holiday", "hotel", "airport", "ticket", "tour", "air", "booking", "visa", "passport"),
        ),
        IconChoice(
            key = "face",
            label = "Lifestyle",
            vector = Icons.Rounded.SentimentSatisfied,
            keywords = listOf("face", "lifestyle", "fun", "mood", "hobby", "friends", "hangout", "social", "kid", "kids", "leisure"),
        ),
        IconChoice(
            key = "dots",
            label = "Other",
            vector = Icons.Rounded.MoreHoriz,
            keywords = listOf("dots", "other", "misc", "miscellaneous", "more", "extra"),
        ),
        IconChoice(
            key = "heart",
            label = "Health",
            vector = Icons.Rounded.MonitorHeart,
            keywords = listOf("heart", "health", "medical", "doctor", "hospital", "clinic", "pharmacy", "medicine", "med", "dental", "therapy", "lab"),
        ),
        IconChoice(
            key = "fitness",
            label = "Fitness",
            vector = Icons.Rounded.FitnessCenter,
            keywords = listOf("fitness", "gym", "workout", "sport", "sports", "run", "running", "yoga", "protein", "trainer", "exercise"),
        ),
        IconChoice(
            key = "bubbles",
            label = "Personal",
            vector = Icons.Rounded.BubbleChart,
            keywords = listOf("bubbles", "skin", "skincare", "beauty", "cosmetics", "spa", "bath", "grooming", "hygiene", "soap"),
        ),
        IconChoice(
            key = "gift",
            label = "Gifts",
            vector = Icons.Rounded.Redeem,
            keywords = listOf("gift", "gifts", "present", "birthday", "wedding", "anniversary", "reward", "celebration", "festival"),
        ),
        IconChoice(
            key = "school",
            label = "Education",
            vector = Icons.Rounded.School,
            keywords = listOf("school", "education", "study", "course", "book", "books", "tuition", "college", "university", "class", "exam", "learning"),
        ),
        IconChoice(
            key = "eco",
            label = "Nature",
            vector = Icons.Rounded.Eco,
            keywords = listOf("eco", "plant", "plants", "garden", "organic", "green", "vegan", "farm", "nature", "recycle"),
        ),
        IconChoice(
            key = "tools",
            label = "Repairs",
            vector = Icons.Rounded.Build,
            keywords = listOf("tools", "repair", "repairs", "fix", "service", "hardware", "plumber", "carpenter", "mechanic", "diy"),
        ),
        IconChoice(
            key = "drink",
            label = "Drinks",
            vector = Icons.Rounded.WineBar,
            keywords = listOf("drink", "drinks", "wine", "bar", "pub", "beer", "cocktail", "nightlife", "club", "juice"),
        ),
        IconChoice(
            key = "cut",
            label = "Salon",
            vector = Icons.Rounded.ContentCut,
            keywords = listOf("cut", "hair", "haircut", "salon", "barber", "grooming", "parlor", "parlour", "craft", "tailor"),
        ),
    )

    /** Icon keys offered in the "New category" creator. */
    val CHOICES: List<Pair<String, ImageVector>> = ALL_CHOICES.map { it.key to it.vector }

    private val BY_KEY: Map<String, ImageVector> = ALL_CHOICES.associate { it.key to it.vector }
    private val CHOICE_BY_KEY: Map<String, IconChoice> = ALL_CHOICES.associateBy { it.key }

    fun forKey(key: String?): ImageVector? {
        if (key == null) return null
        val cleanKey = if (key.contains(":")) key.substringBefore(":") else key
        if (cleanKey == "dots" || cleanKey == "more" || cleanKey == "more_horiz") return Icons.Rounded.MoreHoriz
        if (cleanKey == "tag") return Icons.Rounded.LocalOffer
        return BY_KEY[cleanKey]
    }

    fun forId(categoryId: Long): ImageVector = when (categoryId) {
        1L -> Icons.Rounded.Restaurant       // Food
        2L -> Icons.Rounded.ShoppingBag      // Lifestyle
        3L -> Icons.Rounded.DirectionsCar    // Transport
        4L -> Icons.Rounded.MonitorHeart     // Health
        5L -> Icons.Rounded.ShoppingBag      // Shopping
        6L -> Icons.Rounded.Home             // Housing
        7L -> Icons.Rounded.Savings          // Financial (Piggy bank)
        8L -> Icons.Rounded.MoreHoriz        // Miscellaneous (neutral dots symbol)
        100L -> Icons.Rounded.Paid           // Income
        else -> Icons.Rounded.Category       // user-created fallback
    }

    /** Returns the best matching icon key for a category name, or null if no clear match exists. */
    fun autoPickKey(name: String): String? {
        val tokens = name.trim().lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 }
        if (tokens.isEmpty()) return null

        var bestKey: String? = null
        var bestScore = 0
        for (choice in ALL_CHOICES) {
            if (choice.key == "tag" || choice.key == "dots") continue
            val score = scoreChoice(choice, tokens, name.trim().lowercase())
            if (score > bestScore) {
                bestScore = score
                bestKey = choice.key
            }
        }
        return if (bestScore > 0) bestKey else null
    }

    /** Returns up to [limit] suggested icons for the typed category name. */
    fun suggestIcons(name: String, limit: Int = 3): List<IconChoice> {
        val trimmed = name.trim().lowercase()
        if (trimmed.isEmpty()) return emptyList()
        val tokens = trimmed.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }

        val ranked = ALL_CHOICES
            .filter { it.key != "tag" }
            .map { choice -> choice to scoreChoice(choice, tokens, trimmed) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
            .toMutableList()

        if (ranked.isEmpty()) return emptyList()

        // Pad with contextual companion icons so the suggested row looks rich (up to 3)
        val companionKeys = when (ranked.first().key) {
            "cafe" -> listOf("food", "bag", "drink")
            "food" -> listOf("cafe", "bag", "drink")
            "drink" -> listOf("cafe", "food", "music")
            "car" -> listOf("flight", "bolt", "tools")
            "flight" -> listOf("car", "bag", "money")
            "money" -> listOf("bag", "shield", "home")
            "home" -> listOf("bolt", "tools", "bag")
            "heart", "fitness" -> listOf("love", "food", "shield")
            else -> listOf("food", "bag", "dots")
        }
        for (companion in companionKeys) {
            if (ranked.size >= limit) break
            val item = CHOICE_BY_KEY[companion]
            if (item != null && ranked.none { it.key == item.key }) {
                ranked.add(item)
            }
        }
        return ranked.take(limit)
    }

    /** Filters all icon choices by label, key, or keywords. */
    fun searchIcons(query: String): List<IconChoice> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return ALL_CHOICES
        return ALL_CHOICES.filter { choice ->
            choice.label.lowercase().contains(q) ||
                choice.key.lowercase().contains(q) ||
                choice.keywords.any { it.contains(q) }
        }
    }

    private fun scoreChoice(choice: IconChoice, tokens: List<String>, fullLower: String): Int {
        var score = 0
        for (kw in choice.keywords) {
            if (fullLower == kw) score += 100
            for (token in tokens) {
                when {
                    token == kw -> score += 80
                    kw.startsWith(token) && token.length >= 3 -> score += 45
                    token.startsWith(kw) && kw.length >= 3 -> score += 40
                    kw.contains(token) && token.length >= 3 -> score += 20
                }
            }
        }
        if (choice.label.lowercase() == fullLower) score += 90
        return score
    }
}

data class CategoryColorOption(
    val token: String,
    val label: String,
    val color: Color,
)

object CategoryColors {
    val Palette = listOf(
        Color(0xFF38BDF8), // 0. Cyan / Sky (Food)
        Color(0xFFA855F7), // 1. Purple (Lifestyle / Shopping)
        Color(0xFF34D399), // 2. Emerald Mint (Health / Income)
        Color(0xFFF97316), // 3. Vivid Orange (Transport)
        Color(0xFFF59E0B), // 4. Warm Amber (Education / Books)
        Color(0xFFEC4899), // 5. Pink (Entertainment)
        Color(0xFF6366F1), // 6. Indigo (Housing / Utilities)
        Color(0xFF14B8A6), // 7. Teal (Personal Care)
        Color(0xFFF43F5E), // 8. Rose / Coral (Dining Out)
        Color(0xFF84CC16), // 9. Lime Green (Fitness)
        Color(0xFF3B82F6), // 10. Royal Blue (Subscriptions)
        Color(0xFFC084FC), // 11. Soft Orchid / Lilac (Miscellaneous)
    )

    val CREATOR_OPTIONS: List<CategoryColorOption> = listOf(
        CategoryColorOption("indigo", "Indigo", Color(0xFF7B88E8)),
        CategoryColorOption("purple", "Purple", Color(0xFF9B85DC)),
        CategoryColorOption("pink", "Pink", Color(0xFFE57BA6)),
        CategoryColorOption("coral", "Coral", Color(0xFFFC8072)),
        CategoryColorOption("orange", "Orange", Color(0xFFF39C59)),
        CategoryColorOption("amber", "Amber", Color(0xFFF0B949)),
        CategoryColorOption("slate", "Slate", Color(0xFFA1ACB9)),
        CategoryColorOption("lime", "Lime", Color(0xFFBEE069)),
        CategoryColorOption("mint", "Mint", Color(0xFF2CE2A4)),
        CategoryColorOption("teal", "Teal", Color(0xFF34C5B4)),
        CategoryColorOption("sky", "Sky", Color(0xFF489ED0)),
        CategoryColorOption("blue", "Blue", Color(0xFF5E86F2)),
    )

    const val DEFAULT_CREATOR_INDEX = 7 // Lime

    fun tileColor(categoryId: Long, iconKey: String? = null, categoryName: String? = null): Color {
        when (categoryId) {
            1L -> return Palette[0]  // Food: Cyan / Sky
            2L -> return Palette[1]  // Lifestyle: Purple
            3L -> return Palette[3]  // Transport: Orange
            4L -> return Palette[2]  // Health: Mint
            5L -> return Palette[5]  // Shopping: Pink
            6L -> return Palette[6]  // Housing: Indigo
            7L -> return Palette[4]  // Financial: Amber
            8L -> return Palette[11] // Miscellaneous: Soft Orchid / Lilac
            100L -> return Palette[2] // Income: Mint
        }

        val colorToken = if (iconKey != null && iconKey.contains(":")) {
            iconKey.substringAfter(":").lowercase()
        } else {
            iconKey?.lowercase()
        }

        CREATOR_OPTIONS.firstOrNull { it.token == colorToken }?.let { return it.color }

        when (colorToken) {
            "cyan" -> return Palette[0]
            "violet" -> return Palette[1]
            "emerald", "green" -> return Palette[2]
            "yellow" -> return Palette[4]
            "rose", "red" -> return Palette[8]
            "royal", "blue_dark" -> return Palette[10]
            "grey", "gray" -> return Palette[11]
        }

        val seed = if (!categoryName.isNullOrBlank()) {
            categoryName.trim().lowercase().hashCode().and(0x7FFFFFFF)
        } else {
            categoryId.toInt().and(0x7FFFFFFF)
        }
        return Palette[seed % Palette.size]
    }

    val TileIconDark = Color(0xFF121216)
}

@Composable
fun CategoryIcon(categoryId: Long, tint: Color, modifier: Modifier = Modifier, iconKey: String? = null) {
    val icon = when {
        categoryId == 8L || iconKey == "dots" || iconKey == "more" || iconKey == "more_horiz" -> Icons.Rounded.MoreHoriz
        iconKey == "tag" -> Icons.Rounded.LocalOffer
        else -> CategoryIcons.forKey(iconKey) ?: CategoryIcons.forId(categoryId)
    }
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}
