package com.aditya.moneyish.core.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.util.TypedValue
import android.widget.RemoteViews
import com.aditya.moneyish.MainActivity
import com.aditya.moneyish.R
import com.aditya.moneyish.core.data.BudgetRepository
import com.aditya.moneyish.core.data.GoalRepository
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.design.components.NAV_PAGE_CONTROL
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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

object WidgetUpdater : KoinComponent {

    private val transactionRepository: TransactionRepository by inject()
    private val budgetRepository: BudgetRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val recurringBillRepository: RecurringBillRepository by inject()
    private val goalRepository: GoalRepository by inject()
    private val updateMutex = Mutex()

    fun updateAll(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val ids = collectWidgetIds(context, appWidgetManager)
        if (ids.hasAny()) {
            CoroutineScope(Dispatchers.IO).launch {
                updateCollectedWidgets(context, appWidgetManager, ids)
            }
        }
    }

    suspend fun updateAllAndWait(context: Context) {
        val appWidgetManager = AppWidgetManager.getInstance(context) ?: return
        val ids = collectWidgetIds(context, appWidgetManager)
        if (ids.hasAny()) {
            updateCollectedWidgets(context, appWidgetManager, ids)
        }
    }

    private data class CollectedWidgetIds(
        val safeSpendIds: IntArray,
        val monthOverviewIds: IntArray,
        val quitStreakIds: IntArray,
        val goalHeroIds: IntArray,
        val goalCompactIds: IntArray,
        val billCapIds: IntArray,
        val focusListIds: IntArray,
    ) {
        fun hasAny(): Boolean =
            safeSpendIds.isNotEmpty() || monthOverviewIds.isNotEmpty() ||
                quitStreakIds.isNotEmpty() || goalHeroIds.isNotEmpty() ||
                goalCompactIds.isNotEmpty() || billCapIds.isNotEmpty() ||
                focusListIds.isNotEmpty()
    }

    private fun collectWidgetIds(
        context: Context,
        appWidgetManager: AppWidgetManager,
    ): CollectedWidgetIds = CollectedWidgetIds(
        safeSpendIds = appWidgetManager.getAppWidgetIds(ComponentName(context, SafeSpendWidgetProvider::class.java)),
        monthOverviewIds = appWidgetManager.getAppWidgetIds(ComponentName(context, MonthOverviewWidgetProvider::class.java)),
        quitStreakIds = appWidgetManager.getAppWidgetIds(ComponentName(context, QuitStreakWidgetProvider::class.java)),
        goalHeroIds = appWidgetManager.getAppWidgetIds(ComponentName(context, GoalHeroWidgetProvider::class.java)),
        goalCompactIds = appWidgetManager.getAppWidgetIds(ComponentName(context, GoalCompactWidgetProvider::class.java)),
        billCapIds = appWidgetManager.getAppWidgetIds(ComponentName(context, BillCapWidgetProvider::class.java)),
        focusListIds = appWidgetManager.getAppWidgetIds(ComponentName(context, FocusListWidgetProvider::class.java)),
    )

    private suspend fun updateCollectedWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        ids: CollectedWidgetIds,
    ) {
        updateWidgets(
            context = context,
            appWidgetManager = appWidgetManager,
            safeSpendIds = ids.safeSpendIds,
            monthOverviewIds = ids.monthOverviewIds,
            quitStreakIds = ids.quitStreakIds,
            goalHeroIds = ids.goalHeroIds,
            goalCompactIds = ids.goalCompactIds,
            billCapIds = ids.billCapIds,
            focusListIds = ids.focusListIds,
        )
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
    ) = updateMutex.withLock {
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

            // 1. Update Safe Spend Widgets (Left to spend 2x2)
            if (safeSpendIds.isNotEmpty()) {
                val budgetLimit = budget?.amountMinor ?: 0L
                val isOverBudget = (budgetLimit > 0L && everydaySpendMinor >= budgetLimit) || (everydayBudgetLeft <= 0L)
                val effectiveBudget = if (budgetLimit > 0L) budgetLimit else (everydaySpendMinor + leftMinor).coerceAtLeast(1L)

                val spentFraction = if (effectiveBudget > 0L) everydaySpendMinor.toFloat() / effectiveBudget.toFloat() else 0f
                val elapsedFraction = (today.dayOfMonth.toFloat() / ym.lengthOfMonth().toFloat()).coerceIn(0.01f, 1f)
                val isOverPace = spentFraction > elapsedFraction

                val gaugeBitmap = WidgetGraphicsRenderer.renderLeftToSpendGaugeBitmap(
                    context = context,
                    spentPaise = if (isOverBudget) effectiveBudget else everydaySpendMinor,
                    budgetPaise = effectiveBudget,
                )

                val currSym = Money.currencySymbol(homeCurrency)

                val amountOnly = if (isOverBudget) {
                    "0"
                } else {
                    Money.formatMinorWhole(leftMinor, homeCurrency).removePrefix(currSym).trim()
                }

                val safeTodayFormatted = Money.formatMinorWhole(if (isOverBudget) 0L else safeTodayMinor, homeCurrency)
                val line1Text = "$safeTodayFormatted safe today"
                val line2DaysText = "$daysLeftInMonth ${if (daysLeftInMonth == 1) "day left" else "days left"} · "
                val line2StatusText = when {
                    isOverBudget -> "Over budget"
                    isOverPace -> "Over pace"
                    else -> "On track"
                }
                val line2StatusColor = when {
                    isOverBudget || isOverPace -> Color.parseColor("#FF7A6B") // coral
                    else -> Color.parseColor("#2ED8A3") // mint
                }

                val views = RemoteViews(context.packageName, R.layout.widget_safe_spend).apply {
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    setTextViewText(R.id.widget_safe_spend_tag, "LEFT TO SPEND")
                    setImageViewBitmap(R.id.widget_safe_spend_gauge, gaugeBitmap)

                    if (hideAmounts) {
                        setTextViewText(R.id.widget_safe_spend_currency, "")
                        setTextViewText(R.id.widget_safe_spend_amount, "••••")
                        setTextViewTextSize(R.id.widget_safe_spend_amount, TypedValue.COMPLEX_UNIT_SP, 28f)
                        setTextViewText(R.id.widget_safe_spend_subtitle, "•••• safe today")
                        setContentDescription(R.id.widget_safe_spend_gauge, "Spending hidden")
                    } else {
                        val spentFormatted = Money.formatMinorWhole(everydaySpendMinor, homeCurrency)
                        val budgetFormatted = Money.formatMinorWhole(effectiveBudget, homeCurrency)
                        setTextViewText(R.id.widget_safe_spend_currency, currSym)
                        setTextViewText(R.id.widget_safe_spend_amount, amountOnly)
                        setTextViewTextSize(
                            R.id.widget_safe_spend_amount,
                            TypedValue.COMPLEX_UNIT_SP,
                            safeSpendAmountTextSizeSp(amountOnly),
                        )
                        setTextViewText(R.id.widget_safe_spend_subtitle, line1Text)
                        setContentDescription(R.id.widget_safe_spend_gauge, "Spent $spentFormatted of $budgetFormatted")
                    }

                    setTextViewText(R.id.widget_safe_spend_days_left, line2DaysText)
                    setTextViewText(R.id.widget_safe_spend_pace_status, line2StatusText)
                    setTextColor(R.id.widget_safe_spend_pace_status, line2StatusColor)
                }
                for (id in safeSpendIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 2. Update Month Overview Widgets (Remaining & Next bill 4x2)
            if (monthOverviewIds.isNotEmpty()) {
                val budgetLimit = budget?.amountMinor ?: 0L
                val effectiveBudget = if (budgetLimit > 0L) budgetLimit else (everydaySpendMinor + leftMinor).coerceAtLeast(1L)
                val isOverBudget = (budgetLimit > 0L && everydaySpendMinor >= budgetLimit) || (everydayBudgetLeft <= 0L)

                val barBitmap = WidgetGraphicsRenderer.renderSegmentedBarBitmap(
                    context = context,
                    spentPaise = if (isOverBudget) effectiveBudget else everydaySpendMinor,
                    budgetPaise = effectiveBudget,
                )

                val pctLeft = if (effectiveBudget > 0L && !isOverBudget) {
                    (((effectiveBudget - everydaySpendMinor).toFloat() / effectiveBudget.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                } else 0

                val pctLeftText = "$pctLeft% left"
                val pctLeftColor = if (isOverBudget) Color.parseColor("#FF7A6B") else Color.parseColor("#2ED8A3")

                val views = RemoteViews(context.packageName, R.layout.widget_month_overview).apply {
                    setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                    setImageViewBitmap(R.id.widget_month_bar, barBitmap)

                    if (hideAmounts) {
                        setTextViewText(R.id.widget_month_left, "••••")
                        setTextViewTextSize(R.id.widget_month_left, TypedValue.COMPLEX_UNIT_SP, 42f)
                        setTextViewText(R.id.widget_month_spent, "••••")
                        setTextViewText(R.id.widget_month_percent_left, "••% left")
                        setContentDescription(R.id.widget_month_bar, "Spending hidden")
                    } else {
                        val leftStr = if (isOverBudget) Money.formatMinorWhole(0L, homeCurrency) else Money.formatMinorWhole(leftMinor, homeCurrency)
                        val spentStr = Money.formatMinorWhole(everydaySpendMinor, homeCurrency)
                        val budgetStr = Money.formatMinorWhole(effectiveBudget, homeCurrency)
                        setTextViewText(R.id.widget_month_left, leftStr)
                        setTextViewTextSize(
                            R.id.widget_month_left,
                            TypedValue.COMPLEX_UNIT_SP,
                            monthLeftTextSizeSp(leftStr),
                        )
                        setTextViewText(R.id.widget_month_spent, spentStr)
                        setTextViewText(R.id.widget_month_percent_left, pctLeftText)
                        setTextColor(R.id.widget_month_percent_left, pctLeftColor)
                        setContentDescription(R.id.widget_month_bar, "Spent $spentStr of $budgetStr")
                    }

                    if (nextBill != null) {
                        val isOverdue = nextBillDays < 0
                        val billAmtText = if (hideAmounts) "••••" else Money.formatMinorWhole(nextBill.amountMinor, homeCurrency)
                        setTextViewText(R.id.widget_bill_title, nextBill.title)
                        setTextViewText(R.id.widget_bill_amount, billAmtText)
                        setTextViewTextSize(
                            R.id.widget_bill_amount,
                            TypedValue.COMPLEX_UNIT_SP,
                            nextBillAmountTextSizeSp(billAmtText),
                        )
                        val statusText = when {
                            nextBillDays < 0 -> {
                                val overdueDays = -nextBillDays
                                "Overdue by $overdueDays ${if (overdueDays == 1) "day" else "days"}"
                            }
                            nextBillDays == 0 -> "Due today"
                            nextBillDays == 1 -> "Due tomorrow"
                            else -> {
                                val targetDate = today.plusDays(nextBillDays.toLong())
                                val dateStr = targetDate.format(DateTimeFormatter.ofPattern("d MMM", Money.DISPLAY_LOCALE))
                                "In $nextBillDays days · $dateStr"
                            }
                        }
                        setTextViewText(R.id.widget_bill_status, statusText)

                        if (isOverdue) {
                            setInt(R.id.widget_bill_chip_container, "setBackgroundResource", R.drawable.widget_chip_coral)
                            setTextColor(R.id.widget_bill_status, Color.parseColor("#FF7A6B"))
                        } else {
                            setInt(R.id.widget_bill_chip_container, "setBackgroundResource", R.drawable.widget_chip_amber)
                            setTextColor(R.id.widget_bill_status, Color.parseColor("#F5A524"))
                        }
                    } else {
                        setTextViewText(R.id.widget_bill_title, "No bills")
                        setTextViewText(
                            R.id.widget_bill_amount,
                            if (hideAmounts) "••••" else "—",
                        )
                        setTextViewTextSize(R.id.widget_bill_amount, TypedValue.COMPLEX_UNIT_SP, 34f)
                        setTextViewText(R.id.widget_bill_status, "All paid")
                        setInt(R.id.widget_bill_chip_container, "setBackgroundResource", R.drawable.widget_chip_amber)
                        setTextColor(R.id.widget_bill_status, Color.parseColor("#8A8A93"))
                    }
                }
                for (id in monthOverviewIds) {
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // Focus Intent (opens the Focus screen)
            val focusIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("target_page", NAV_PAGE_CONTROL)
            }
            val focusPendingIntent = PendingIntent.getActivity(
                context,
                101,
                focusIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            // Fetch Focus Anchors: Goals, Caps, Quit Trackers, Habits
            val goals = goalRepository.observeGoals().first()
            val caps = goalRepository.observeCaps().first()
            val quitTrackers = goalRepository.observeQuitTrackers().first()
            val habits = goalRepository.observeHabits().first()
            val boardOrder = goalRepository.observeBoardOrder().first()

            val primaryGoal = selectPrimaryGoal(goals, boardOrder)
            val primaryCap = selectPrimaryCap(caps, boardOrder)
            val primaryQuit = selectPrimaryQuit(quitTrackers, boardOrder)

            val widgetPrefs = context.getSharedPreferences(GoalWidgetConfigureActivity.PREFS_NAME, Context.MODE_PRIVATE)

            // 4. Update Clean Streak Widgets (2x2)
            if (quitStreakIds.isNotEmpty()) {
                val targetQuit = primaryQuit
                val views = RemoteViews(context.packageName, R.layout.widget_quit_streak).apply {
                    setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                    if (targetQuit == null) {
                        setTextViewText(R.id.widget_quit_badge, "None")
                        setTextViewText(R.id.widget_quit_days_count, "0")
                        setTextViewTextSize(R.id.widget_quit_days_count, TypedValue.COMPLEX_UNIT_SP, 62f)
                        setTextViewText(R.id.widget_quit_days_label, "days clean")
                        setTextViewText(R.id.widget_quit_habit_name, "No streak")
                        setTextViewText(R.id.widget_quit_saved, "Tap to add")
                        setTextViewText(R.id.widget_quit_motivation, "Start a streak in Focus")
                    } else {
                        val daysClean = targetQuit.daysClean
                        val daysText = "$daysClean"
                        val daysLabel = if (daysClean == 1) "day clean" else "days clean"
                        setTextViewText(R.id.widget_quit_badge, if (targetQuit.isPinned) "Pinned" else "Active")
                        setTextViewText(R.id.widget_quit_days_count, daysText)
                        setTextViewTextSize(
                            R.id.widget_quit_days_count,
                            TypedValue.COMPLEX_UNIT_SP,
                            quitDaysTextSizeSp(daysText),
                        )
                        setTextViewText(R.id.widget_quit_days_label, daysLabel)
                        setTextViewText(R.id.widget_quit_habit_name, targetQuit.title)

                        val savedText = if (hideAmounts) {
                            "•••• kept"
                        } else {
                            "${Money.formatMinorWhole(targetQuit.savedAmountMinor, homeCurrency)} kept"
                        }
                        setTextViewText(R.id.widget_quit_saved, savedText)
                        setTextViewText(R.id.widget_quit_motivation, "Keep the flame lit")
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
                    val (targetGoal, isStaleGoal) = resolveConfiguredGoal(goals, boardOrder, configuredGoalId)
                    if (isStaleGoal) {
                        widgetPrefs.edit().remove(GoalWidgetConfigureActivity.KEY_GOAL_PREFIX + id).apply()
                    }

                    val progress = if (targetGoal != null && targetGoal.targetAmountMinor > 0) {
                        targetGoal.savedAmountMinor.toFloat() / targetGoal.targetAmountMinor.toFloat()
                    } else 0f
                    val pct = targetGoal?.progressPercent ?: 0
                    val isComplete = targetGoal != null && targetGoal.savedAmountMinor >= targetGoal.targetAmountMinor && targetGoal.targetAmountMinor > 0

                    val ringBitmap = WidgetGraphicsRenderer.renderGoalRingBitmap(
                        context = context,
                        outerRadiusDp = 52f,
                        totalBars = 44,
                        progress = progress,
                        isComplete = isComplete,
                        glowRadiusDp = 78f,
                        bitmapWidthDp = 136f,
                        bitmapHeightDp = 136f,
                    )

                    val sym = Money.currencySymbol(homeCurrency)
                    val label100 = "+${Money.formatMinorWhole(100_00L, homeCurrency)}"
                    val label500 = "+${Money.formatMinorWhole(500_00L, homeCurrency)}"
                    val label1000 = if (Money.defaultFractionDigits(homeCurrency) == 0) {
                        "+${Money.formatMinorWhole(1000_00L, homeCurrency)}"
                    } else {
                        "+${sym}1k"
                    }

                    val views = RemoteViews(context.packageName, R.layout.widget_goal_hero).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setImageViewBitmap(R.id.widget_goal_ring, ringBitmap)
                        setTextViewText(R.id.widget_btn_add_100, label100)
                        setTextViewText(R.id.widget_btn_add_500, label500)
                        setTextViewText(R.id.widget_btn_add_1000, label1000)

                        if (targetGoal == null) {
                            val zeroText = Money.formatMinorWhole(0L, homeCurrency)
                            setTextViewText(R.id.widget_goal_pct, "0%")
                            setTextViewText(R.id.widget_goal_name, "No goal")
                            setTextViewText(R.id.widget_goal_amount, zeroText)
                            setTextViewTextSize(R.id.widget_goal_amount, TypedValue.COMPLEX_UNIT_SP, 33f)
                            setTextViewText(R.id.widget_goal_target, "Tap to add")
                            setContentDescription(R.id.widget_goal_ring, "No savings goal")
                            setOnClickPendingIntent(R.id.widget_btn_add_100, focusPendingIntent)
                            setOnClickPendingIntent(R.id.widget_btn_add_500, focusPendingIntent)
                            setOnClickPendingIntent(R.id.widget_btn_add_1000, focusPendingIntent)
                        } else {
                            val savedFmt = Money.formatMinorWhole(targetGoal.savedAmountMinor, homeCurrency)
                            val targetFmt = Money.formatMinorWhole(targetGoal.targetAmountMinor, homeCurrency)
                            if (hideAmounts) {
                                setTextViewText(R.id.widget_goal_pct, "••%")
                                setTextViewText(R.id.widget_goal_name, targetGoal.name)
                                setTextViewText(R.id.widget_goal_amount, "••••")
                                setTextViewTextSize(R.id.widget_goal_amount, TypedValue.COMPLEX_UNIT_SP, 33f)
                                setTextViewText(R.id.widget_goal_target, "of ••••")
                                setContentDescription(R.id.widget_goal_ring, "Savings goal hidden")
                            } else {
                                val targetLabel = "of $targetFmt"
                                setTextViewText(R.id.widget_goal_pct, "$pct%")
                                setTextViewText(R.id.widget_goal_name, targetGoal.name)
                                setTextViewText(R.id.widget_goal_amount, savedFmt)
                                setTextViewTextSize(
                                    R.id.widget_goal_amount,
                                    TypedValue.COMPLEX_UNIT_SP,
                                    goalHeroAmountTextSizeSp(savedFmt, targetLabel),
                                )
                                setTextViewText(R.id.widget_goal_target, targetLabel)
                                setContentDescription(R.id.widget_goal_ring, "$pct percent saved of $targetFmt")
                            }

                            val pIntent100 = makeQuickAddPendingIntent(context, targetGoal.id, 100_00L, id * 10 + 1)
                            val pIntent500 = makeQuickAddPendingIntent(context, targetGoal.id, 500_00L, id * 10 + 2)
                            val pIntent1000 = makeQuickAddPendingIntent(context, targetGoal.id, 1000_00L, id * 10 + 3)

                            setOnClickPendingIntent(R.id.widget_btn_add_100, pIntent100)
                            setOnClickPendingIntent(R.id.widget_btn_add_500, pIntent500)
                            setOnClickPendingIntent(R.id.widget_btn_add_1000, pIntent1000)
                        }
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 6. NEW WIDGET 2: Goal 2x2 Compact
            if (goalCompactIds.isNotEmpty()) {
                for (id in goalCompactIds) {
                    val configuredGoalId = widgetPrefs.getString(GoalWidgetConfigureActivity.KEY_GOAL_PREFIX + id, null)
                    val (targetGoal, isStaleGoal) = resolveConfiguredGoal(goals, boardOrder, configuredGoalId)
                    if (isStaleGoal) {
                        widgetPrefs.edit().remove(GoalWidgetConfigureActivity.KEY_GOAL_PREFIX + id).apply()
                    }

                    val progress = if (targetGoal != null && targetGoal.targetAmountMinor > 0) {
                        targetGoal.savedAmountMinor.toFloat() / targetGoal.targetAmountMinor.toFloat()
                    } else 0f
                    val pct = targetGoal?.progressPercent ?: 0
                    val isComplete = targetGoal != null && targetGoal.savedAmountMinor >= targetGoal.targetAmountMinor && targetGoal.targetAmountMinor > 0

                    val ringBitmap = WidgetGraphicsRenderer.renderGoalRingBitmap(
                        context = context,
                        outerRadiusDp = 43f,
                        totalBars = 40,
                        progress = progress,
                        isComplete = isComplete,
                        glowRadiusDp = 65f,
                        bitmapWidthDp = 114f,
                        bitmapHeightDp = 114f,
                    )

                    val views = RemoteViews(context.packageName, R.layout.widget_goal_compact).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setImageViewBitmap(R.id.widget_goal_ring, ringBitmap)

                        if (targetGoal == null) {
                            setTextViewText(R.id.widget_goal_pct, "0%")
                            setTextViewText(R.id.widget_goal_name, "No goal")
                            setTextViewText(R.id.widget_goal_amount_sub, "Tap to add")
                            setContentDescription(R.id.widget_goal_ring, "No savings goal")
                        } else {
                            val savedFmt = Money.formatMinorWhole(targetGoal.savedAmountMinor, homeCurrency)
                            val targetFmt = Money.formatMinorWhole(targetGoal.targetAmountMinor, homeCurrency)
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
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }

            // 7. NEW WIDGET 3: Bill Cap 2x2 (22-bar Meter)
            if (billCapIds.isNotEmpty()) {
                val categories = transactionRepository.observeCategoryTotals(monthRange.first, monthRange.second).first()

                for (id in billCapIds) {
                    val configuredCapId = widgetPrefs.getString(CapWidgetConfigureActivity.KEY_CAP_PREFIX + id, null)
                    val (targetCap, isStaleCap) = resolveConfiguredCap(caps, boardOrder, configuredCapId)
                    if (isStaleCap) {
                        widgetPrefs.edit().remove(CapWidgetConfigureActivity.KEY_CAP_PREFIX + id).apply()
                    }

                    if (targetCap == null) {
                        val meterBitmap = WidgetGraphicsRenderer.renderCapMeterBitmap(
                            context = context,
                            usedFraction = 0f,
                            isOverCap = false,
                        )
                        val views = RemoteViews(context.packageName, R.layout.widget_bill_cap).apply {
                            setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                            setImageViewBitmap(R.id.widget_cap_meter, meterBitmap)
                            setTextViewText(R.id.widget_cap_left_amount, Money.formatMinorWhole(0L, homeCurrency))
                            setTextViewTextSize(R.id.widget_cap_left_amount, TypedValue.COMPLEX_UNIT_SP, 40f)
                            setTextViewText(R.id.widget_cap_left_label, "left")
                            setTextViewText(R.id.widget_cap_spent_of_limit, "No cap set")
                            setContentDescription(R.id.widget_cap_meter, "No spending cap set")
                            setTextViewText(R.id.widget_cap_shield_status, "Tap to add")
                            setTextColor(R.id.widget_cap_shield_status, Color.parseColor("#8A8A93"))
                            setImageViewResource(R.id.widget_cap_shield_icon, R.drawable.ic_widget_shield_amber)
                        }
                        appWidgetManager.updateAppWidget(id, views)
                    } else {
                        val capSpent = categories.firstOrNull { it.categoryId == targetCap.categoryId }?.totalMinor
                            ?: categories.firstOrNull { it.categoryName.equals(targetCap.categoryName, ignoreCase = true) }?.totalMinor
                            ?: 0L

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
                                setTextViewTextSize(R.id.widget_cap_left_amount, TypedValue.COMPLEX_UNIT_SP, 40f)
                                setTextViewText(R.id.widget_cap_left_label, if (isSafe) "left" else "over")
                                setTextViewText(R.id.widget_cap_spent_of_limit, "•••• of ••••")
                                setContentDescription(R.id.widget_cap_meter, "Bill cap meter hidden")
                            } else {
                                setTextViewText(R.id.widget_cap_left_amount, leftFormatted)
                                setTextViewTextSize(
                                    R.id.widget_cap_left_amount,
                                    TypedValue.COMPLEX_UNIT_SP,
                                    billCapLeftTextSizeSp(leftFormatted),
                                )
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
                                setTextColor(R.id.widget_cap_shield_status, Color.parseColor("#E5484D"))
                                setImageViewResource(R.id.widget_cap_shield_icon, R.drawable.ic_widget_shield_coral)
                            }
                        }
                        appWidgetManager.updateAppWidget(id, views)
                    }
                }
            }

            // 8. NEW WIDGET 4: Focus List 4x2 (Goal + Cap + Quit Streak)
            if (focusListIds.isNotEmpty()) {
                val listGoal = primaryGoal
                val listCap = primaryCap
                val listQuit = primaryQuit

                val categories = transactionRepository.observeCategoryTotals(monthRange.first, monthRange.second).first()
                val listCapSpent = if (listCap == null) {
                    0L
                } else {
                    categories.firstOrNull { it.categoryId == listCap.categoryId }?.totalMinor
                        ?: categories.firstOrNull { it.categoryName.equals(listCap.categoryName, ignoreCase = true) }?.totalMinor
                        ?: 0L
                }

                val goalProgress = if (listGoal != null && listGoal.targetAmountMinor > 0) {
                    listGoal.savedAmountMinor.toFloat() / listGoal.targetAmountMinor.toFloat()
                } else 0f
                val capProgress = if (listCap != null && listCap.limitMinor > 0) {
                    listCapSpent.toFloat() / listCap.limitMinor.toFloat()
                } else 0f
                val capPct = (capProgress * 100).roundToInt().coerceIn(0, 100)
                val isCapOver = listCap != null && listCapSpent > listCap.limitMinor

                val goalBarBitmap = WidgetGraphicsRenderer.renderMiniProgressBar(
                    context = context,
                    fraction = goalProgress,
                    fillColor = Color.parseColor("#B79CFF"),
                )

                val capBarBitmap = WidgetGraphicsRenderer.renderMiniProgressBar(
                    context = context,
                    fraction = capProgress.coerceIn(0f, 1f),
                    fillColor = if (isCapOver) Color.parseColor("#E5484D") else Color.parseColor("#F5A524"),
                )

                val activeCount = goals.count { it.isPinned } +
                    caps.count { it.isPinned } +
                    quitTrackers.count { it.isPinned } +
                    habits.count { it.isPinned }

                for (id in focusListIds) {
                    val views = RemoteViews(context.packageName, R.layout.widget_focus_list).apply {
                        setOnClickPendingIntent(R.id.widget_root, focusPendingIntent)
                        setTextViewText(R.id.widget_focus_active_count, "$activeCount active")

                        // Row 1: Goal
                        setImageViewBitmap(R.id.widget_list_goal_bar, goalBarBitmap)
                        if (listGoal == null) {
                            setTextViewText(R.id.widget_list_goal_name, "No goal")
                            setTextViewText(R.id.widget_list_goal_sub, "Tap to add")
                            setTextViewText(R.id.widget_list_goal_pct, "0%")
                        } else {
                            setTextViewText(R.id.widget_list_goal_name, listGoal.name)
                            if (hideAmounts) {
                                setTextViewText(R.id.widget_list_goal_sub, "•••• of ••••")
                                setTextViewText(R.id.widget_list_goal_pct, "••%")
                            } else {
                                val savedFmt = Money.formatMinorWhole(listGoal.savedAmountMinor, homeCurrency)
                                val targetFmt = Money.formatMinorWhole(listGoal.targetAmountMinor, homeCurrency)
                                setTextViewText(R.id.widget_list_goal_sub, "$savedFmt of $targetFmt")
                                setTextViewText(R.id.widget_list_goal_pct, "${listGoal.progressPercent}%")
                            }
                        }

                        // Row 2: Cap
                        setImageViewBitmap(R.id.widget_list_cap_bar, capBarBitmap)
                        if (listCap == null) {
                            setTextViewText(R.id.widget_list_cap_name, "No cap")
                            setTextViewText(R.id.widget_list_cap_sub, "Tap to add")
                            setTextViewText(R.id.widget_list_cap_pct, "0%")
                        } else {
                            setTextViewText(R.id.widget_list_cap_name, "${listCap.categoryName} cap")
                            val capDiffMinor = listCap.limitMinor - listCapSpent
                            if (hideAmounts) {
                                setTextViewText(R.id.widget_list_cap_sub, "•••• of ••••")
                                setTextViewText(R.id.widget_list_cap_pct, "••%")
                            } else {
                                val limitFmt = Money.formatMinorWhole(listCap.limitMinor, homeCurrency)
                                val sub = if (capDiffMinor >= 0) {
                                    "${Money.formatMinorWhole(capDiffMinor, homeCurrency)} left of $limitFmt"
                                } else {
                                    "${Money.formatMinorWhole(-capDiffMinor, homeCurrency)} over"
                                }
                                setTextViewText(R.id.widget_list_cap_sub, sub)
                                setTextViewText(R.id.widget_list_cap_pct, "$capPct%")
                            }
                        }

                        // Row 3: Quit streak
                        if (listQuit == null) {
                            setTextViewText(R.id.widget_list_quit_name, "No streak")
                            setTextViewText(R.id.widget_list_quit_days, "0d")
                            setTextViewText(R.id.widget_list_quit_days_sub, "days clean")
                            setTextViewText(R.id.widget_list_quit_sub, "Tap to add")
                        } else {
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
                    }
                    appWidgetManager.updateAppWidget(id, views)
                }
            }
        } catch (e: Exception) {
            android.util.Log.e("WidgetUpdater", "Failed to update widgets", e)
        }
    }

    internal fun selectPrimaryGoal(
        goals: List<SavingsGoal>,
        boardOrder: List<String> = emptyList(),
    ): SavingsGoal? {
        val goalsById = goals.associateBy { it.id }
        val orderedPinned = boardOrder.asSequence()
            .filter { it.startsWith("GOAL:") }
            .mapNotNull { goalsById[it.removePrefix("GOAL:")] }
            .firstOrNull { it.isPinned }
        return orderedPinned ?: goals.firstOrNull { it.isPinned } ?: goals.firstOrNull()
    }

    internal fun selectPrimaryCap(
        caps: List<CategoryCap>,
        boardOrder: List<String> = emptyList(),
    ): CategoryCap? {
        val capsById = caps.associateBy { it.id }
        val orderedPinned = boardOrder.asSequence()
            .filter { it.startsWith("CAP:") }
            .mapNotNull { capsById[it.removePrefix("CAP:")] }
            .firstOrNull { it.isPinned }
        return orderedPinned ?: caps.firstOrNull { it.isPinned } ?: caps.firstOrNull()
    }

    internal fun selectPrimaryQuit(
        quits: List<QuitTracker>,
        boardOrder: List<String> = emptyList(),
    ): QuitTracker? {
        val quitsById = quits.associateBy { it.id }
        val orderedPinned = boardOrder.asSequence()
            .filter { it.startsWith("QUIT:") }
            .mapNotNull { quitsById[it.removePrefix("QUIT:")] }
            .firstOrNull { it.isPinned }
        return orderedPinned ?: quits.firstOrNull { it.isPinned } ?: quits.firstOrNull()
    }

    internal fun resolveConfiguredGoal(
        goals: List<SavingsGoal>,
        boardOrder: List<String>,
        configuredGoalId: String?,
    ): Pair<SavingsGoal?, Boolean> {
        val isAuto = configuredGoalId.isNullOrBlank() ||
            configuredGoalId == GoalWidgetConfigureActivity.VALUE_AUTO_PINNED
        if (!isAuto) {
            val matched = goals.firstOrNull { it.id == configuredGoalId }
            if (matched != null) return matched to false
            return selectPrimaryGoal(goals, boardOrder) to true
        }
        return selectPrimaryGoal(goals, boardOrder) to false
    }

    internal fun resolveConfiguredCap(
        caps: List<CategoryCap>,
        boardOrder: List<String>,
        configuredCapId: String?,
    ): Pair<CategoryCap?, Boolean> {
        val isAuto = configuredCapId.isNullOrBlank() ||
            configuredCapId == CapWidgetConfigureActivity.VALUE_AUTO_PINNED
        if (!isAuto) {
            val matched = caps.firstOrNull { it.id == configuredCapId }
            if (matched != null) return matched to false
            return selectPrimaryCap(caps, boardOrder) to true
        }
        return selectPrimaryCap(caps, boardOrder) to false
    }

    internal fun goalHeroAmountTextSizeSp(savedText: String, targetText: String): Float {
        val totalLen = savedText.length + targetText.length
        return when {
            savedText.length <= 7 && totalLen <= 18 -> 33f
            savedText.length <= 8 && totalLen <= 20 -> 26f
            totalLen <= 23 -> 22f
            totalLen <= 26 -> 19f
            else -> 16.5f
        }
    }

    internal fun billCapLeftTextSizeSp(leftText: String): Float = when {
        leftText.length <= 5 -> 40f
        leftText.length == 6 -> 34f
        leftText.length == 7 -> 28f
        leftText.length <= 9 -> 22.5f
        else -> 18.5f
    }

    internal fun safeSpendAmountTextSizeSp(amountOnly: String): Float = when {
        amountOnly.length <= 5 -> 28f
        amountOnly.length <= 7 -> 23.5f
        amountOnly.length <= 9 -> 19.5f
        else -> 16.5f
    }

    internal fun monthLeftTextSizeSp(leftText: String): Float = when {
        leftText.length <= 6 -> 42f
        leftText.length == 7 -> 34f
        leftText.length <= 9 -> 26f
        else -> 21f
    }

    internal fun nextBillAmountTextSizeSp(billText: String): Float = when {
        billText.length <= 6 -> 34f
        billText.length == 7 -> 28f
        billText.length <= 9 -> 22f
        else -> 18f
    }

    internal fun quitDaysTextSizeSp(daysText: String): Float = when {
        daysText.length <= 2 -> 62f
        daysText.length == 3 -> 48f
        else -> 38f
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

internal inline fun AppWidgetProvider.launchWidgetUpdate(
    crossinline block: suspend () -> Unit,
) {
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } catch (e: Exception) {
            android.util.Log.e("WidgetUpdater", "Widget broadcast update failed", e)
        } finally {
            pendingResult.finish()
        }
    }
}
