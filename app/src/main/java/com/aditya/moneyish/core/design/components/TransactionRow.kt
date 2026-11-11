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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aditya.moneyish.core.design.MoneyishTheme
import com.aditya.moneyish.core.database.TransactionWithCategory
import com.aditya.moneyish.core.design.components.CategoryColors
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import java.time.format.DateTimeFormatter

private val RowDateFormat = DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE)

/** One transaction line: category icon disc, title + note/category, signed amount. */
@Composable
fun TransactionRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDate: Boolean = true,
) {
    val colors = MoneyishTheme.colors
    val txn = item.transaction
    val isIncome = txn.type == TransactionType.INCOME.name

    val tileBg = CategoryColors.tileColor(item.category.id, item.category.icon)
    val hasNote = !txn.note.isNullOrBlank()
    val primaryText = if (hasNote) txn.note!!.trim() else item.category.name
    val secondaryText = if (hasNote) {
        item.category.name
    } else {
        if (showDate) {
            java.time.Instant.ofEpochMilli(txn.timestamp)
                .atZone(java.time.ZoneId.systemDefault())
                .toLocalDate().format(RowDateFormat)
        } else {
            "Account"
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(tileBg, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            CategoryIcon(
                categoryId = item.category.id,
                iconKey = item.category.icon,
                tint = CategoryColors.TileIconDark,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = primaryText,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = secondaryText,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = (if (isIncome) "+" else "−") + Money.formatMinorCompact(txn.amountMinor, txn.currencyCode),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isIncome) colors.income else colors.textPrimary,
        )
    }
}
