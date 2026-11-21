package com.aditya.moneyish.core.design.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BubbleChart
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Eco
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

    /** Icon keys offered in the "New category" creator. */
    val CHOICES: List<Pair<String, ImageVector>> = listOf(
        "home" to Icons.Rounded.Home,
        "cafe" to Icons.Rounded.LocalCafe,
        "food" to Icons.Rounded.Restaurant,
        "car" to Icons.Rounded.DirectionsCar,
        "fitness" to Icons.Rounded.FitnessCenter,
        "bubbles" to Icons.Rounded.BubbleChart,
        "gift" to Icons.Rounded.Redeem,
        "flight" to Icons.Rounded.Flight,
        "heart" to Icons.Rounded.MonitorHeart,
        "phone" to Icons.Rounded.Smartphone,
        "bag" to Icons.Rounded.ShoppingBag,
        "music" to Icons.Rounded.MusicNote,
        "school" to Icons.Rounded.School,
        "money" to Icons.Rounded.Paid,
        "eco" to Icons.Rounded.Eco,
        "bolt" to Icons.Rounded.Bolt,
        "tools" to Icons.Rounded.Build,
        "face" to Icons.Rounded.SentimentSatisfied,
        "drink" to Icons.Rounded.WineBar,
        "shield" to Icons.Rounded.Security,
        "cut" to Icons.Rounded.ContentCut,
        "dots" to Icons.Rounded.MoreHoriz,
        "tag" to Icons.Rounded.LocalOffer,
    )

    private val BY_KEY: Map<String, ImageVector> = CHOICES.toMap()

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
}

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

        when (colorToken) {
            "cyan", "sky", "blue" -> return Palette[0]
            "purple", "violet" -> return Palette[1]
            "emerald", "mint", "green" -> return Palette[2]
            "orange" -> return Palette[3]
            "amber", "yellow" -> return Palette[4]
            "pink" -> return Palette[5]
            "indigo" -> return Palette[6]
            "teal" -> return Palette[7]
            "rose", "red", "coral" -> return Palette[8]
            "lime" -> return Palette[9]
            "royal", "blue_dark" -> return Palette[10]
            "slate", "grey", "gray" -> return Palette[11]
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
