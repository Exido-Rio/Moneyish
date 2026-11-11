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
import androidx.compose.material.icons.rounded.MonitorHeart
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
    )

    private val BY_KEY: Map<String, ImageVector> = CHOICES.toMap()

    fun forKey(key: String?): ImageVector? = key?.let { BY_KEY[it] }

    fun forId(categoryId: Long): ImageVector = when (categoryId) {
        1L -> Icons.Rounded.Restaurant       // Food
        2L -> Icons.Rounded.ShoppingBag      // Lifestyle
        3L -> Icons.Rounded.DirectionsCar    // Transport
        4L -> Icons.Rounded.MonitorHeart     // Health
        5L -> Icons.Rounded.ShoppingBag      // Shopping
        6L -> Icons.Rounded.Home             // Housing
        7L -> Icons.Rounded.Savings          // Financial (Piggy bank)
        8L -> Icons.Rounded.WineBar          // Miscellaneous
        100L -> Icons.Rounded.Paid           // Income
        else -> Icons.Rounded.Category       // user-created fallback
    }
}

object CategoryColors {
    fun tileColor(categoryId: Long, iconKey: String? = null): Color = when (categoryId) {
        1L -> Color(0xFFFFB4A2)       // Food (Peach/Coral)
        2L -> Color(0xFFE9D5FF)       // Lifestyle (Soft Orchid)
        3L -> Color(0xFFDDD6FE)       // Transport (Soft Violet)
        4L -> Color(0xFFFEF08A)       // Health (Soft Amber)
        5L -> Color(0xFFD8B4FE)       // Shopping (Soft Purple)
        6L -> Color(0xFFCBD5E1)       // Housing (Slate Blue-Gray)
        7L -> Color(0xFFBAE6FD)       // Financial (Soft Sky Blue)
        8L -> Color(0xFFC4B5FD)       // Miscellaneous (Lavender)
        100L -> Color(0xFFDDD6FE)     // Income (Soft Lavender)
        else -> when (iconKey) {
            "teal" -> Color(0xFF5EEAD4)
            "blue" -> Color(0xFF93C5FD)
            "green" -> Color(0xFF86EFAC)
            "lime" -> Color(0xFFBEF264)
            "purple" -> Color(0xFFC4B5FD)
            else -> Color(0xFFC4B5FD)
        }
    }

    val TileIconDark = Color(0xFF1E1E24)
}

@Composable
fun CategoryIcon(categoryId: Long, tint: Color, modifier: Modifier = Modifier, iconKey: String? = null) {
    Icon(
        imageVector = CategoryIcons.forKey(iconKey) ?: CategoryIcons.forId(categoryId),
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}
