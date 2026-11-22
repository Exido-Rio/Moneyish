package com.aditya.moneyish.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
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
import com.aditya.moneyish.feature.insights.CategoryCap
import com.aditya.moneyish.feature.insights.QuitTracker
import com.aditya.moneyish.feature.insights.SavingsGoal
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
        val goalHeroComponent = ComponentName(context, GoalHeroWidgetProvider::class.java)
        val goalCompactComponent = ComponentName(context, GoalCompactWidgetProvider::class.java)
        val billCapComponent = ComponentName(context, BillCapWidgetProvider::class.java)
        val focusListComponent = ComponentName(context, FocusListWidgetProvider::class.java)

        val safeSpendIds = appWidgetManager.getAppWidgetIds(safeSpendComponent)
        val monthOverviewIds = appWidgetManager.getAppWidgetIds(monthOverviewComponent)
        val focusCombinedIds = appWidgetManager.getAppWidgetIds(focusCombinedComponent)
        val quitStreakIds = appWidgetManager.getAppWidgetIds(quitStreakComponent)
        val goalHeroIds = appWidgetManager.getAppWidgetIds(goalHeroComponent)
        val goalCompactIds = appWidgetManager.getAppWidgetIds(goalCompactComponent)
        val billCapIds = appWidgetManager.getAppWidgetIds(billCapComponent)
        val focusListIds = appWidgetManager.getAppWidgetIds(focusListComponent)

        if (safeSpendIds.isNotEmpty() || monthOverviewIds.isNotEmpty() ||
            focusCombinedIds.isNotEmpty() || quitStreakIds.isNotEmpty() ||
            goalHeroIds.isNotEmpty() || goalCompactIds.isNotEmpty() ||
            billCapIds.isNotEmpty() || focusListIds.isNotEmpty()
        ) {
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(
                    context = context,
                    appWidgetManager = appWidgetManager,
                    safeSpendIds = safeSpendIds,
                    monthOverviewIds = monthOverviewIds,
                    focusCombinedIds = focusCombinedIds,
                    quitStreakIds = quitStreakIds,
                    goalHeroIds = goalHeroIds,
                    goalCompactIds = goalCompactIds,
                    billCapIds = billCapIds,
                    focusListIds = focusListIds,
                )
            }
        }
    }

    suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        safeSpendIds: IntArray = intArrayOf(),
        monthOverviewIds: IntArray = intArrayOf(),
        focusCombinedIds: IntArray = intArrayOf(),
        quitStreakIds: IntArray = intArrayOf(),
        goalHeroIds: IntArray = intArrayOf(),
        goalCompactIds: IntArray = intArrayOf(),
        billCapIds: IntArray = intArrayOf(),
        focusListIds: IntArray = intArrayOf(),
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

            val fallbackGoal = SavingsGoal(
                id = "default_goal",
                name = "pixal 11a",
                targetAmountMinor = 55_000_00L,
                savedAmountMinor = 20_100_00L,
                isPinned = true,
            )
            val fallbackCap = CategoryCap(
                id = "default_cap",
                categoryId = -1L,
                categoryName = "Bill cap",
                limitMinor = 2_000_00L,
                spentMinor = 1_750_00L,
                isPinned = true,
            )
            val fallbackQuit = QuitTracker(
                id = "default_quit",
                title = "Cigarette",
                startDateMillis = System.currentTimeMillis() - (1L * 24L * 60L * 60L * 1000L),
                dailyCostMinor = 15_00L,
                isPinned = true,
            )

            val widgetPrefs = context.getSharedPreferences(GoalWidgetConfigureActivity.PREFS_NAME, Context.MODE_PRIVATE)

            // 3. Update Focus Combined Widgets (4x2, legacy)
            if (focusCombinedIds.isNotEmpty()) {
                val liveCapSpent = if (primaryCap != null) {
                    val categories = transactionRepository.observeCategoryTotals(monthRange.first, monthRange.second).first()
                    categories.firstOrNull { it.categoryId == primaryCap.categoryId }?.totalMinor
                        ?: categories.firstOrNull { it.categoryName.equals(primaryCap.categoryName, ignoreCase = true) }?.totalMinor
                        ?: 0L
                } else 0L

                val totalActiveAnchors = listOfNotNull(primaryGoal, primaryCap, primaryQuit).size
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

            // 4. Update Quit Streak Flame Widgets (2x2, legacy)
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

            // 5. NEW WIDGET 1: Goal 4x2 Hero (Ring + Quick-Add Buttons)
            if (goalHeroIds.isNotEmpty()) {
                for (id in goalHeroIds) {
                    val configuredGoalId = widgetPrefs.getString(GoalWidgetConfigureActivity.KEY_GOAL_PREFIX + id, null)
                    val targetGoal = (if (configuredGoalId != null) goals.firstOrNull { it.id == configuredGoalId } else null)
                        ?: primaryGoal
                        ?: fallbackGoal

                    val progress = if (targetGoal.targetAmountMinor > 0) {
                        targetGoal.savedAmountMinor.toFloat() / targetGoal.targetAmountMinor.toFloat()
                    } else 0f
                    val pct = targetGoal.progressPercent

                    val ringBitmap = WidgetGraphicsRenderer.renderGoalRingBitmap(
                        context = context,
                        outerRadiusDp = 47f,
                        totalBars = 44,
                        progress = progress,
                        isComplete = targetGoal.savedAmountMinor >= targetGoal.targetAmountMinor,
                        glowRadiusDp = 72f,
                        bitmapWidthDp = 128f,
                        bitmapHeightDp = 128f,
                    )

                    val savedFmt = Money.formatMinorWhole(targetGoal.savedAmountMinor, homeCurrency)
                    val targetFmt = Money.formatMinorWhole(targetGoal.targetAmountMinor, homeCurrency)

                    val views = RemoteViews(context.packageName, R.layout.widget_goal_hero).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setImageViewBitmap(R.id.widget_goal_ring, ringBitmap)

                        if (hideAmounts) {
                            setTextViewText(R.id.widget_goal_pct, "••%")
                            setTextViewText(R.id.widget_goal_name, targetGoal.name)
                            setTextViewText(R.id.widget_goal_amount, "••••")
                            setTextViewText(R.id.widget_goal_target, "of ••••")
                            setContentDescription(R.id.widget_goal_ring, "Savings goal hidden")
                        } else {
                            setTextViewText(R.id.widget_goal_pct, "$pct%")
                            setTextViewText(R.id.widget_goal_name, targetGoal.name)
                            setTextViewText(R.id.widget_goal_amount, savedFmt)
                            setTextViewText(R.id.widget_goal_target, "of $targetFmt")
                            setContentDescription(R.id.widget_goal_ring, "$pct percent saved of $targetFmt")
                        }

                        // Three Quick-add PendingIntents (+₹100, +₹500, +₹1k)
                        val pIntent100 = makeQuickAddPendingIntent(context, targetGoal.id, 100_00L, id * 10 + 1)
                        val pIntent500 = makeQuickAddPendingIntent(context, targetGoal.id, 500_00L, id * 10 + 2)
                        val pIntent1000 = makeQuickAddPendingIntent(context, targetGoal.id, 1000_00L, id * 10 + 3)

                        setOnClickPendingIntent(R.id.widget_btn_add_100, pIntent100)
                        setOnClickPendingIntent(R.id.widget_btn_add_500, pIntent500)
                        setOnClickPendingIntent(R.id.widget_btn_add_1000, pIntent1000)
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 6. NEW WIDGET 2: Goal 2x2 Compact
            if (goalCompactIds.isNotEmpty()) {
                for (id in goalCompactIds) {
                    val configuredGoalId = widgetPrefs.getString(GoalWidgetConfigureActivity.KEY_GOAL_PREFIX + id, null)
                    val targetGoal = (if (configuredGoalId != null) goals.firstOrNull { it.id == configuredGoalId } else null)
                        ?: primaryGoal
                        ?: fallbackGoal

                    val progress = if (targetGoal.targetAmountMinor > 0) {
                        targetGoal.savedAmountMinor.toFloat() / targetGoal.targetAmountMinor.toFloat()
                    } else 0f
                    val pct = targetGoal.progressPercent

                    val ringBitmap = WidgetGraphicsRenderer.renderGoalRingBitmap(
                        context = context,
                        outerRadiusDp = 38f,
                        totalBars = 40,
                        progress = progress,
                        isComplete = targetGoal.savedAmountMinor >= targetGoal.targetAmountMinor,
                        glowRadiusDp = 58f,
                        bitmapWidthDp = 100f,
                        bitmapHeightDp = 100f,
                    )

                    val savedFmt = Money.formatMinorWhole(targetGoal.savedAmountMinor, homeCurrency)
                    val targetFmt = Money.formatMinorWhole(targetGoal.targetAmountMinor, homeCurrency)

                    val views = RemoteViews(context.packageName, R.layout.widget_goal_compact).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setImageViewBitmap(R.id.widget_goal_ring, ringBitmap)

                        if (hideAmounts) {
                            setTextViewText(R.id.widget_goal_pct, "••%")
                            setTextViewText(R.id.widget_goal_name, targetGoal.name)
                            setTextViewText(R.id.widget_goal_amount_sub, "•••• of ••••")
                            setContentDescription(R.id.widget_goal_ring, "Savings goal hidden")
                        } else {
                            setTextViewText(R.id.widget_goal_pct, "$pct%")
                            setTextViewText(R.id.widget_goal_name, targetGoal.name)
                            setTextViewText(R.id.widget_goal_amount_sub, "$savedFmt of $targetFmt")
                            setContentDescription(R.id.widget_goal_ring, "$pct percent saved of $targetFmt")
                        }
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 7. NEW WIDGET 3: Bill Cap 2x2 (22-bar Meter)
            if (billCapIds.isNotEmpty()) {
                val categories = transactionRepository.observeCategoryTotals(monthRange.first, monthRange.second).first()

                for (id in billCapIds) {
                    val configuredCapId = widgetPrefs.getString(CapWidgetConfigureActivity.KEY_CAP_PREFIX + id, null)
                    val targetCap = (if (configuredCapId != null) caps.firstOrNull { it.id == configuredCapId } else null)
                        ?: primaryCap
                        ?: fallbackCap

                    val capSpent = if (targetCap.id == fallbackCap.id) {
                        1750_00L
                    } else {
                        categories.firstOrNull { it.categoryId == targetCap.categoryId }?.totalMinor
                            ?: categories.firstOrNull { it.categoryName.equals(targetCap.categoryName, ignoreCase = true) }?.totalMinor
                            ?: 0L
                    }

                    val leftMinor = targetCap.limitMinor - capSpent
                    val isSafe = leftMinor >= 0
                    val usedFraction = if (targetCap.limitMinor > 0) capSpent.toFloat() / targetCap.limitMinor.toFloat() else 0f
                    val isOver = !isSafe

                    val meterBitmap = WidgetGraphicsRenderer.renderCapMeterBitmap(
                        context = context,
                        usedFraction = usedFraction,
                        isOverCap = isOver,
                    )

                    val leftFormatted = Money.formatMinorWhole(if (isSafe) leftMinor else -leftMinor, homeCurrency)
                    val spentFormatted = Money.formatMinorWhole(capSpent, homeCurrency)
                    val limitFormatted = Money.formatMinorWhole(targetCap.limitMinor, homeCurrency)

                    val views = RemoteViews(context.packageName, R.layout.widget_bill_cap).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setImageViewBitmap(R.id.widget_cap_meter, meterBitmap)

                        if (hideAmounts) {
                            setTextViewText(R.id.widget_cap_left_amount, "••••")
                            setTextViewText(R.id.widget_cap_left_label, if (isSafe) "left" else "over")
                            setTextViewText(R.id.widget_cap_spent_of_limit, "•••• of ••••")
                            setContentDescription(R.id.widget_cap_meter, "Bill cap meter hidden")
                        } else {
                            setTextViewText(R.id.widget_cap_left_amount, leftFormatted)
                            setTextViewText(R.id.widget_cap_left_label, if (isSafe) "left" else "over")
                            setTextViewText(R.id.widget_cap_spent_of_limit, "$spentFormatted of $limitFormatted")
                            val pctUsed = (usedFraction * 100).roundToInt()
                            setContentDescription(R.id.widget_cap_meter, "$pctUsed percent spent of $limitFormatted")
                        }

                        if (isSafe) {
                            setTextViewText(R.id.widget_cap_shield_status, "Shield intact")
                            setTextColor(R.id.widget_cap_shield_status, Color.parseColor("#F5A524"))
                            setImageViewResource(R.id.widget_cap_shield_icon, R.drawable.ic_widget_shield_amber)
                        } else {
                            setTextViewText(R.id.widget_cap_shield_status, "Shield broken")
                            setTextColor(R.id.widget_cap_shield_status, Color.parseColor("#FF7A6B"))
                            setImageViewResource(R.id.widget_cap_shield_icon, R.drawable.ic_widget_shield_coral)
                        }
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 8. NEW WIDGET 4: Focus List 4x2 (Goal + Cap + Quit Streak)
            if (focusListIds.isNotEmpty()) {
                val listGoal = primaryGoal ?: fallbackGoal
                val listCap = primaryCap ?: fallbackCap
                val listQuit = primaryQuit ?: fallbackQuit

                val categories = transactionRepository.observeCategoryTotals(monthRange.first, monthRange.second).first()
                val listCapSpent = if (listCap.id == fallbackCap.id) {
                    1750_00L
                } else {
                    categories.firstOrNull { it.categoryId == listCap.categoryId }?.totalMinor
                        ?: categories.firstOrNull { it.categoryName.equals(listCap.categoryName, ignoreCase = true) }?.totalMinor
                        ?: 0L
                }

                val goalProgress = if (listGoal.targetAmountMinor > 0) {
                    listGoal.savedAmountMinor.toFloat() / listGoal.targetAmountMinor.toFloat()
                } else 0f
                val capProgress = if (listCap.limitMinor > 0) {
                    listCapSpent.toFloat() / listCap.limitMinor.toFloat()
                } else 0f
                val capPct = (capProgress * 100).roundToInt().coerceIn(0, 100)

                val goalBarBitmap = WidgetGraphicsRenderer.renderMiniProgressBar(
                    context = context,
                    fraction = goalProgress,
                    fillColor = Color.parseColor("#B79CFF"),
                )

                val capBarBitmap = WidgetGraphicsRenderer.renderMiniProgressBar(
                    context = context,
                    fraction = capProgress,
                    fillColor = Color.parseColor("#F5A524"),
                )

                val activeCount = listOfNotNull(primaryGoal, primaryCap, primaryQuit).size.let { if (it == 0) 3 else it }

                for (id in focusListIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_focus_list).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setTextViewText(R.id.widget_focus_active_count, "$activeCount active")

                        // Row 1: Goal
                        setTextViewText(R.id.widget_list_goal_name, listGoal.name)
                        setImageViewBitmap(R.id.widget_list_goal_bar, goalBarBitmap)
                        if (hideAmounts) {
                            setTextViewText(R.id.widget_list_goal_sub, "•••• of ••••")
                            setTextViewText(R.id.widget_list_goal_pct, "••%")
                        } else {
                            val savedFmt = Money.formatMinorWhole(listGoal.savedAmountMinor, homeCurrency)
                            val targetFmt = Money.formatMinorWhole(listGoal.targetAmountMinor, homeCurrency)
                            setTextViewText(R.id.widget_list_goal_sub, "$savedFmt of $targetFmt")
                            setTextViewText(R.id.widget_list_goal_pct, "${listGoal.progressPercent}%")
                        }

                        // Row 2: Cap
                        setTextViewText(R.id.widget_list_cap_name, listCap.categoryName)
                        setImageViewBitmap(R.id.widget_list_cap_bar, capBarBitmap)
                        val capLeftMinor = (listCap.limitMinor - listCapSpent).coerceAtLeast(0L)
                        if (hideAmounts) {
                            setTextViewText(R.id.widget_list_cap_sub, "•••• left of ••••")
                            setTextViewText(R.id.widget_list_cap_pct, "••%")
                        } else {
                            val leftFmt = Money.formatMinorWhole(capLeftMinor, homeCurrency)
                            val limitFmt = Money.formatMinorWhole(listCap.limitMinor, homeCurrency)
                            setTextViewText(R.id.widget_list_cap_sub, "$leftFmt left of $limitFmt")
                            setTextViewText(R.id.widget_list_cap_pct, "$capPct%")
                        }

                        // Row 3: Quit streak
                        setTextViewText(R.id.widget_list_quit_name, listQuit.title)
                        val daysClean = listQuit.daysClean
                        setTextViewText(R.id.widget_list_quit_days, "${daysClean}d")
                        setTextViewText(R.id.widget_list_quit_days_sub, if (daysClean == 1) "day clean" else "days clean")
                        if (hideAmounts) {
                            setTextViewText(R.id.widget_list_quit_sub, "•••• kept")
                        } else {
                            val keptFmt = Money.formatMinorWhole(listQuit.savedAmountMinor, homeCurrency)
                            setTextViewText(R.id.widget_list_quit_sub, "$keptFmt kept")
                        }
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("WidgetUpdater", "Failed to update widgets", e)
        }
    }

    private fun makeQuickAddPendingIntent(
        context: Context,
        goalId: String,
        amountMinor: Long,
        requestCode: Int,
    ): PendingIntent {
        val intent = Intent(context, GoalQuickAddReceiver::class.java).apply {
            action = GoalQuickAddReceiver.ACTION_QUICK_ADD
            putExtra(GoalQuickAddReceiver.EXTRA_GOAL_ID, goalId)
            putExtra(GoalQuickAddReceiver.EXTRA_AMOUNT_MINOR, amountMinor)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
