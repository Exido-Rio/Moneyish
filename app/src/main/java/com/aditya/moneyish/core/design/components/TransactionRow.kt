package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TimeFormatter = DateTimeFormatter.ofPattern("h:mm a", Money.DISPLAY_LOCALE)
private val DateFormatter = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)

/**
 * Premium Apple-style transaction line item:
 * - Squircle glyph badge (42dp, 12dp rounded corners) with soft category tint
 * - Two-line title & category
 * - Right-aligned signed amount & timestamp
 */
@Composable
fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
) {
    val colors = MoneyishTheme.colors
    val txn = item.transaction
    val isIncome = txn.type == TransactionType.INCOME.name

    val tileBg = CategoryColors.tileColor(item.category.id, item.category.icon)
    val hasNote = !txn.note.isNullOrBlank()
    val incomeFallback = if (txn.source.isNotBlank() && txn.source != "MANUAL") {
        txn.source
    } else {
        item.category.name.ifBlank { "Income" }
    }
    val primaryText = toTitleCase(
        if (hasNote) txn.note!!.trim()
        else if (isIncome) incomeFallback
        else item.category.name
    )
    val secondaryText = if (hasNote) {
        if (isIncome) incomeFallback else item.category.name
    } else {
        if (isIncome) {
            if (txn.source.isNotBlank() && txn.source != "MANUAL") txn.source else "Income"
        } else {
            "Expense"
        }
    }

    val zonedDateTime = Instant.ofEpochMilli(txn.timestamp).atZone(ZoneId.systemDefault())
    val subtimeText = if (showDate) {
        zonedDateTime.toLocalDate().format(DateFormatter)
    } else {
        zonedDateTime.toLocalTime().format(TimeFormatter)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Squircle Glyph Container
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tileBg.copy(alpha = 0.20f)),
            contentAlignment = Alignment.Center,
        ) {
            CategoryIcon(
                categoryId = item.category.id,
                iconKey = item.category.icon,
                tint = tileBg,
                modifier = Modifier.size(22.dp),
            )
        }

        // Center: Title + Category Subtitle
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = primaryText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = secondaryText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Right: Amount + Time
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = (if (isIncome) "+" else "−") + Money.formatMinorCompact(txn.amountMinor, txn.currencyCode),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isIncome) colors.income else colors.textPrimary,
            )
            Text(
                text = subtimeText,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textTertiary,
                fontSize = 11.sp,
            )
        }
    }
}

private fun toTitleCase(raw: String): String {
    return raw.split(" ")
        .filter { it.isNotBlank() }
        .joinToString(" ") { word ->
            word.lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
}
