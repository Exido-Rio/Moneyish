package com.aditya.moneyish.core.design.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Category icons for the seeded stable IDs (see CategorySeed). User-created
 * categories fall back to a generic tag icon.
 */
object CategoryIcons {

    fun forId(categoryId: Long): ImageVector = when (categoryId) {
        1L -> Icons.Rounded.Restaurant       // Food & Dining
        2L -> Icons.Rounded.ShoppingCart     // Groceries
        3L -> Icons.Rounded.DirectionsBus    // Transport
        4L -> Icons.Rounded.LocalGasStation  // Fuel
        5L -> Icons.Rounded.ShoppingBag      // Shopping
        6L -> Icons.Rounded.Receipt          // Bills & Utilities
        7L -> Icons.Rounded.Home             // Rent
        8L -> Icons.Rounded.Autorenew        // Subscriptions
        9L -> Icons.Rounded.Favorite         // Health
        10L -> Icons.Rounded.Movie           // Entertainment
        11L -> Icons.Rounded.Flight          // Travel
        12L -> Icons.Rounded.School          // Education
        13L -> Icons.Rounded.SwapHoriz       // Transfers
        14L -> Icons.Rounded.Savings         // Savings & Investments
        15L -> Icons.Rounded.MoreHoriz       // Other
        100L -> Icons.Rounded.Work           // Salary
        101L -> Icons.Rounded.Paid           // Other income
        else -> Icons.Rounded.Category       // user-created
    }
}

@Composable
fun CategoryIcon(categoryId: Long, tint: Color, modifier: Modifier = Modifier) {
    Icon(
        imageVector = CategoryIcons.forId(categoryId),
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}
