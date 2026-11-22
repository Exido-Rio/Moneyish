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
import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.money.SafeToSpendCalculator
import com.aditya.moneyish.core.money.SpendBreakdownCalculator
import com.aditya.moneyish.core.money.TransactionType
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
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
    private val goalRepository: GoalRepository by inject()

    fun updateAll(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val safeSpendComponent = ComponentName(context, SafeSpendWidgetProvider::class.java)
        val monthOverviewComponent = ComponentName(context, MonthOverviewWidgetProvider::class.java)
        val focusCombinedComponent = ComponentName(context, FocusCombinedWidgetProvider::class.java)
        val quitStreakComponent = ComponentName(context, QuitStreakWidgetProvider::class.java)

        val safeSpendIds = appWidgetManager.getAppWidgetIds(safeSpendComponent)
        val monthOverviewIds = appWidgetManager.getAppWidgetIds(monthOverviewComponent)
        val focusCombinedIds = appWidgetManager.getAppWidgetIds(focusCombinedComponent)
        val quitStreakIds = appWidgetManager.getAppWidgetIds(quitStreakComponent)

        if (safeSpendIds.isNotEmpty() || monthOverviewIds.isNotEmpty() ||
            focusCombinedIds.isNotEmpty() || quitStreakIds.isNotEmpty()
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(
                    context = context,
                    appWidgetManager = appWidgetManager,
                    safeSpendIds = safeSpendIds,
                    monthOverviewIds = monthOverviewIds,
                    focusCombinedIds = focusCombinedIds,
                    quitStreakIds = quitStreakIds,
                )
            }
        }
    }

    suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        safeSpendIds: IntArray,
        monthOverviewIds: IntArray,
        focusCombinedIds: IntArray = intArrayOf(),
        quitStreakIds: IntArray = intArrayOf(),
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
            val monthTx = transactionRepository.observeBetweenWithCategory(monthRange.first, monthRange.second).first()
            val breakdown = SpendBreakdownCalculator.calculate(monthTx)
            val everydaySpendMinor = breakdown.everydaySpend

            val incomeTotal = transactionRepository.observeAllTimeTotal(TransactionType.INCOME).first()
            val expenseTotal = transactionRepository.observeAllTimeTotal(TransactionType.EXPENSE).first()
            val opening = settingsRepository.observeOpeningBalanceMinor().first()
            val balanceMinor = incomeTotal - expenseTotal + opening

            val bills = recurringBillRepository.all()
            val unpaid = bills.filter { it.lastPaidMonthKey != monthKey }
            val overdueBills = unpaid.filter { it.dueDayOfMonth < today.dayOfMonth }.sortedBy { it.dueDayOfMonth }
            val upcomingBills = unpaid.filter { it.dueDayOfMonth >= today.dayOfMonth }.sortedBy { it.dueDayOfMonth }
            val unpaidBillsDueThisMonth = unpaid.filter { it.dueDayOfMonth <= ym.lengthOfMonth() }.sumOf { it.amountMinor }

            val everydayBudgetLeft = if (budget != null) {
                budget.amountMinor - everydaySpendMinor
            } else {
                balanceMinor
            }

            val leftMinor = everydayBudgetLeft.coerceAtLeast(0L)
            val safeSpendResult = SafeToSpendCalculator.calculateSafeToSpendPerDay(
                everydayBudgetLeft = everydayBudgetLeft,
                unpaidBillsDueThisMonth = unpaidBillsDueThisMonth,
                daysLeftIncludingToday = daysLeftInMonth,
            )
            val safeTodayMinor = safeSpendResult.safeToSpendPerDayMinor

            val (nextBill, nextBillDays) = when {
                overdueBills.isNotEmpty() -> {
                    val bill = overdueBills.first()
                    bill to (bill.dueDayOfMonth - today.dayOfMonth)
                }
                upcomingBills.isNotEmpty() -> {
                    val bill = upcomingBills.first()
                    bill to (bill.dueDayOfMonth - today.dayOfMonth)
                }
                bills.isNotEmpty() -> {
                    val bill = bills.minByOrNull { it.dueDayOfMonth }!!
                    val daysUntilNextMonth = (ym.lengthOfMonth() - today.dayOfMonth) + bill.dueDayOfMonth
                    bill to daysUntilNextMonth
                }
                else -> null to 0
            }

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
                        setTextViewText(R.id.widget_safe_spend_subtitle, "$daysLeftInMonth ${if (daysLeftInMonth == 1) "day" else "days"} remaining")
                    } else {
                        setTextViewText(R.id.widget_safe_spend_amount, Money.formatMinorWhole(leftMinor, homeCurrency))
                        setTextViewText(
                            R.id.widget_safe_spend_subtitle,
                            "${Money.formatMinorWhole(safeTodayMinor, homeCurrency)} safe today • $daysLeftInMonth ${if (daysLeftInMonth == 1) "day" else "days"} left",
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
                    val pctLeft = (((budget.amountMinor - everydaySpendMinor).toDouble() / budget.amountMinor) * 100).roundToInt().coerceIn(0, 100)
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
                        setTextViewText(R.id.widget_month_left, Money.formatMinorWhole(leftMinor, homeCurrency))
                        setTextViewText(R.id.widget_month_spent, Money.formatMinorWhole(everydaySpendMinor, homeCurrency))
                        setTextViewText(R.id.widget_month_budget_status, budgetStatus)
                    }

                    if (nextBill != null) {
                        setTextViewText(R.id.widget_bill_title, nextBill.title)
                        setTextViewText(
                            R.id.widget_bill_amount,
                            if (hideAmounts) "••••" else Money.formatMinorWhole(nextBill.amountMinor, homeCurrency),
                        )
                        val statusText = when {
                            nextBillDays < 0 -> "Overdue by ${-nextBillDays} ${if (-nextBillDays == 1) "day" else "days"}"
                            nextBillDays == 0 -> "Due today!"
                            nextBillDays == 1 -> "Due tomorrow"
                            nextBillDays in 2..7 -> "In $nextBillDays days"
                            else -> {
                                val targetDate = today.plusDays(nextBillDays.toLong())
                                val dateStr = targetDate.format(DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE))
                                "In $nextBillDays days ($dateStr)"
                            }
                        }
                        setTextViewText(R.id.widget_bill_status, statusText)
                    } else {
                        setTextViewText(R.id.widget_bill_title, "No bills")
                        setTextViewText(R.id.widget_bill_amount, Money.formatMinorWhole(0L, homeCurrency))
                        setTextViewText(R.id.widget_bill_status, "All paid")
                    }
                }
                for (id in monthOverviewIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // Focus Intent (opens the Focus screen on tab 0)
            val focusIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("target_page", 0)
            }
            val focusPendingIntent = PendingIntent.getActivity(
                context,
                101,
                focusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // Fetch Focus Anchors: Goals, Caps, Quit Trackers
            val goals = goalRepository.observeGoals().first()
            val caps = goalRepository.observeCaps().first()
            val quitTrackers = goalRepository.observeQuitTrackers().first()

            val primaryGoal = goals.firstOrNull { it.isPinned } ?: goals.firstOrNull()
            val primaryCap = caps.firstOrNull { it.isPinned } ?: caps.firstOrNull()
            val primaryQuit = quitTrackers.firstOrNull { it.isPinned } ?: quitTrackers.firstOrNull()

            val liveCapSpent = if (primaryCap != null) {
                val categories = transactionRepository.observeCategoryTotals(monthRange.first, monthRange.second).first()
                categories.firstOrNull { it.categoryId == primaryCap.categoryId }?.totalMinor
                    ?: categories.firstOrNull { it.categoryName.equals(primaryCap.categoryName, ignoreCase = true) }?.totalMinor
                    ?: 0L
            } else 0L

            val totalActiveAnchors = listOfNotNull(primaryGoal, primaryCap, primaryQuit).size

            // 3. Update Focus Combined Widgets (4x2, 3-in-1 Daily Momentum)
            if (focusCombinedIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_focus_combined).apply {
                    setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                    setTextViewText(R.id.widget_focus_status, "$totalActiveAnchors ACTIVE")

                    if (primaryGoal != null) {
                        setTextViewText(R.id.widget_goal_title, primaryGoal.name)
                        setTextViewText(
                            R.id.widget_goal_amount,
                            if (hideAmounts) "••••" else "${Money.formatMinorWhole(primaryGoal.savedAmountMinor, homeCurrency)} of ${Money.formatMinorWhole(primaryGoal.targetAmountMinor, homeCurrency)}",
                        )
                        setTextViewText(R.id.widget_goal_sub, "${primaryGoal.progressPercent}% • On track")
                    } else {
                        setTextViewText(R.id.widget_goal_title, "+ Add Goal")
                        setTextViewText(R.id.widget_goal_amount, "Tap to set dream")
                        setTextViewText(R.id.widget_goal_sub, "Anchor savings")
                    }

                    if (primaryCap != null) {
                        val leftPaise = primaryCap.limitMinor - liveCapSpent
                        val isSafe = leftPaise >= 0
                        setTextViewText(R.id.widget_cap_title, primaryCap.categoryName)
                        setTextViewText(
                            R.id.widget_cap_amount,
                            if (hideAmounts) "••••" else if (isSafe) "${Money.formatMinorWhole(leftPaise, homeCurrency)} left" else "${Money.formatMinorWhole(-leftPaise, homeCurrency)} over",
                        )
                        setTextViewText(
                            R.id.widget_cap_sub,
                            if (isSafe) "Shield intact 🛡️" else "Limit broken ⚠️",
                        )
                    } else {
                        setTextViewText(R.id.widget_cap_title, "+ Add Shield")
                        setTextViewText(R.id.widget_cap_amount, "Tap to cap spend")
                        setTextViewText(R.id.widget_cap_sub, "Guard money")
                    }

                    if (primaryQuit != null) {
                        setTextViewText(R.id.widget_quit_days, "🔥 ${primaryQuit.daysClean}d")
                        setTextViewText(R.id.widget_quit_title, primaryQuit.title)
                        setTextViewText(
                            R.id.widget_quit_saved,
                            if (hideAmounts) "••••" else "${Money.formatMinorWhole(primaryQuit.savedAmountMinor, homeCurrency)} kept",
                        )
                    } else {
                        setTextViewText(R.id.widget_quit_days, "🔥 0d")
                        setTextViewText(R.id.widget_quit_title, "+ Add Quit")
                        setTextViewText(R.id.widget_quit_saved, "Start streak")
                    }
                }
                for (id in focusCombinedIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 4. Update Duolingo-style Quit Streak Flame Widgets (2x2)
            if (quitStreakIds.isNotEmpty()) {
                val views = RemoteViews(context.packageName, R.layout.widget_quit_streak).apply {
                    setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)

                    if (primaryQuit != null) {
                        setTextViewText(R.id.widget_quit_badge, "🔥 ACTIVE")
                        setTextViewText(R.id.widget_quit_days_count, "${primaryQuit.daysClean}")
                        setTextViewText(R.id.widget_quit_days_label, if (primaryQuit.daysClean == 1) "DAY CLEAN" else "DAYS CLEAN")
                        setTextViewText(R.id.widget_quit_habit_name, primaryQuit.title)
                        val savedText = if (hideAmounts) "•••• kept" else "${Money.formatMinorWhole(primaryQuit.savedAmountMinor, homeCurrency)} kept"
                        setTextViewText(R.id.widget_quit_motivation, "$savedText • Keep flame lit!")
                    } else {
                        setTextViewText(R.id.widget_quit_badge, "START")
                        setTextViewText(R.id.widget_quit_days_count, "0")
                        setTextViewText(R.id.widget_quit_days_label, "DAYS CLEAN")
                        setTextViewText(R.id.widget_quit_habit_name, "No habit yet")
                        setTextViewText(R.id.widget_quit_motivation, "Tap to ignite clean streak")
                    }
                }
                for (id in quitStreakIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("WidgetUpdater", "Failed to update widgets", e)
        }
    }
}

