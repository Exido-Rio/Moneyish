package com.aditya.moneyish.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.aditya.moneyish.MainActivity
import com.aditya.moneyish.R
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object WidgetUpdater : KoinComponent {

    private val transactionRepository: TransactionRepository by inject()
    private val budgetRepository: BudgetRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val recurringBillRepository: RecurringBillRepository by inject()

    fun updateAll(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val safeSpendComponent = ComponentName(context, SafeSpendWidgetProvider::class.java)
        val monthOverviewComponent = ComponentName(context, MonthOverviewWidgetProvider::class.java)

        val safeSpendIds = appWidgetManager.getAppWidgetIds(safeSpendComponent)
        val monthOverviewIds = appWidgetManager.getAppWidgetIds(monthOverviewComponent)

        if (safeSpendIds.isNotEmpty() || monthOverviewIds.isNotEmpty()) {
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, appWidgetManager, safeSpendIds, monthOverviewIds)
            }
        }
    }

    suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        safeSpendIds: IntArray,
        monthOverviewIds: IntArray,
    ) {
        try {
            val today = LocalDate.now()
            val monthKey = Periods.currentMonthKey()
            val monthRange = Periods.monthRangeMillis(monthKey)
            val ym = YearMonth.of(today.year, today.month)
            val daysLeftInMonth = (ym.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)

            val homeCurrency = settingsRepository.observeHomeCurrency().first()
            val hideAmounts = settingsRepository.observeHideAmountsWidgets().first()
            val budget = budgetRepository.observeForMonth(monthKey).first()
            val spentMinor = transactionRepository.observeMonthTotal(TransactionType.EXPENSE, monthRange.first, monthRange.second).first()
            val incomeTotal = transactionRepository.observeAllTimeTotal(TransactionType.INCOME).first()
            val expenseTotal = transactionRepository.observeAllTimeTotal(TransactionType.EXPENSE).first()
            val opening = settingsRepository.observeOpeningBalanceMinor().first()
            val balanceMinor = incomeTotal - expenseTotal + opening

            val leftMinor = if (budget != null) {
                (budget.amountMinor - spentMinor).coerceAtLeast(0L)
            } else {
                balanceMinor.coerceAtLeast(0L)
            }

            val safeTodayMinor = leftMinor / daysLeftInMonth

            val bills = recurringBillRepository.all()
            val unpaid = bills.filter { it.lastPaidMonthKey != monthKey }
            val nextBill = unpaid.minByOrNull {
                val diff = it.dueDayOfMonth - today.dayOfMonth
                if (diff >= 0) diff else (diff + ym.lengthOfMonth())
            } ?: bills.firstOrNull()

            val nextBillDays = if (nextBill != null) {
                val diff = nextBill.dueDayOfMonth - today.dayOfMonth
                if (diff >= 0) diff else (diff + ym.lengthOfMonth())
            } else 0

            // PendingIntent to launch app
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // 1. Update Safe Spend Widgets
            if (safeSpendIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_safe_spend).apply {
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    setTextViewText(R.id.widget_safe_spend_tag, "LEFT TO SPEND")
                    if (hideAmounts) {
                        setTextViewText(R.id.widget_safe_spend_amount, "••••")
                        setTextViewText(R.id.widget_safe_spend_subtitle, "$daysLeftInMonth days remaining")
                    } else {
                        setTextViewText(R.id.widget_safe_spend_amount, Money.formatDecimal(leftMinor, homeCurrency))
                        setTextViewText(
                            R.id.widget_safe_spend_subtitle,
                            "${Money.formatDecimal(safeTodayMinor, homeCurrency)} safe today • $daysLeftInMonth days left",
                        )
                    }
                }
                for (id in safeSpendIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 2. Update Month Overview Widgets
            if (monthOverviewIds.isNotEmpty()) {
                val budgetStatus = if (budget != null && budget.amountMinor > 0) {
                    val pctLeft = (((budget.amountMinor - spentMinor).toDouble() / budget.amountMinor) * 100).toInt().coerceIn(0, 100)
                    "$pctLeft% left"
                } else {
                    "${daysLeftInMonth}d left"
                }

                val views = RemoteViews(context.packageName, R.layout.widget_month_overview).apply {
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    if (hideAmounts) {
                        setTextViewText(R.id.widget_month_left, "••••")
                        setTextViewText(R.id.widget_month_spent, "••••")
                        setTextViewText(R.id.widget_month_budget_status, "")
                    } else {
                        setTextViewText(R.id.widget_month_left, Money.formatMinorCompact(leftMinor, homeCurrency))
                        setTextViewText(R.id.widget_month_spent, Money.formatMinorCompact(spentMinor, homeCurrency))
                        setTextViewText(R.id.widget_month_budget_status, budgetStatus)
                    }

                    if (nextBill != null) {
                        setTextViewText(R.id.widget_bill_title, nextBill.title)
                        setTextViewText(
                            R.id.widget_bill_amount,
                            if (hideAmounts) "••••" else Money.formatMinorCompact(nextBill.amountMinor, homeCurrency),
                        )
                        val statusText = when (nextBillDays) {
                            0 -> "Due today!"
                            1 -> "Due tomorrow"
                            else -> "In $nextBillDays days"
                        }
                        setTextViewText(R.id.widget_bill_status, statusText)
                    } else {
                        setTextViewText(R.id.widget_bill_title, "No bills")
                        setTextViewText(R.id.widget_bill_amount, Money.formatMinorCompact(0L, homeCurrency))
                        setTextViewText(R.id.widget_bill_status, "All paid")
                    }
                }
                for (id in monthOverviewIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("WidgetUpdater", "Failed to update widgets", e)
        }
    }
}

