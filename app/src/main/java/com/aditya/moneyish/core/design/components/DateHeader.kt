package com.aditya.moneyish.core.design.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aditya.moneyish.core.design.Dimens
import com.aditya.moneyish.core.design.MoneyishTheme

@Composable
fun DateHeader(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = MoneyishTheme.colors
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.1.sp,
        color = colors.textTertiary,
        modifier = modifier.padding(vertical = Dimens.space6, horizontal = Dimens.space4),
    )
}

