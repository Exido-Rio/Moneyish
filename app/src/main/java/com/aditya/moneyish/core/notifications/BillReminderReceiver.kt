package com.aditya.moneyish.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.aditya.moneyish.BuildConfig
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.money.Periods
import java.time.LocalDate
import java.time.YearMonth
import java.util.Calendar
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Handles daily alarm to check upcoming and overdue recurring bills and notify the user
 * ahead of due dates, on the due date, and when overdue.
 */
class BillReminderReceiver : BroadcastReceiver(), KoinComponent {

    private val recurringBillRepository: RecurringBillRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            BillReminderScheduler.scheduleDailyAlarm(context)
            return
        }
        if (!BillReminderScheduler.isScheduledAlarmAction(intent.action)) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val remindersEnabled = settingsRepository.observeRemindersEnabled().first()
                if (!remindersEnabled) {
                    if (BuildConfig.DEBUG) {
                        Log.d("BillReminder", "Bill reminders are disabled in settings. Skipping.")
                    }
                    return@launch
                }

                val bills = recurringBillRepository.all()
                if (bills.isEmpty()) return@launch

                val daysAhead = settingsRepository.observeBillReminderDaysAhead().first().coerceIn(0, 7)
                val lateAlertEnabled = settingsRepository.observeBillReminderLateAlert().first()
                val currencyCode = settingsRepository.observeHomeCurrency().first()

                val today = LocalDate.now()
                val currentDay = today.dayOfMonth
                val currentMonthKey = Periods.currentMonthKey()
                val ym = YearMonth.of(today.year, today.month)
                val daysInMonth = ym.lengthOfMonth()

                bills.forEach { bill ->
                    // Skip if already paid this month
                    if (bill.lastPaidMonthKey == currentMonthKey) return@forEach

                    val isOverdue = currentDay > bill.dueDayOfMonth
                    val overdueDays = if (isOverdue) currentDay - bill.dueDayOfMonth else 0
                    val diff = bill.dueDayOfMonth - currentDay
                    val daysLeft = if (diff >= 0) diff else (diff + daysInMonth)

                    if (isOverdue) {
                        if (lateAlertEnabled && overdueDays in 1..3) {
                            MoneyishNotifier.notifyBillReminder(
                                context = context,
                                bill = bill,
                                daysLeft = daysLeft,
                                isOverdue = true,
                                overdueDays = overdueDays,
                                currencyCode = currencyCode,
                            )
                        }
                    } else if (daysLeft == 0 || (daysAhead > 0 && daysLeft == daysAhead)) {
                        MoneyishNotifier.notifyBillReminder(
                            context = context,
                            bill = bill,
                            daysLeft = daysLeft,
                            isOverdue = false,
                            currencyCode = currencyCode,
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("BillReminder", "Error checking bill reminders", e)
            } finally {
                // Re-schedule for next day
                BillReminderScheduler.scheduleDailyAlarm(context)
                pendingResult.finish()
            }
        }
    }
}

object BillReminderScheduler {

    const val ACTION_CHECK_BILL_REMINDERS = "com.aditya.moneyish.ACTION_CHECK_BILL_REMINDERS"

    internal fun isScheduledAlarmAction(action: String?): Boolean =
        action == ACTION_CHECK_BILL_REMINDERS

    fun scheduleDailyAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, BillReminderReceiver::class.java).apply {
            action = ACTION_CHECK_BILL_REMINDERS
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            // If already past 9 AM today, schedule for tomorrow
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent,
            )
            if (BuildConfig.DEBUG) {
                Log.d("BillReminder", "Scheduled daily reminder alarm for: ${calendar.time}")
            }
        } catch (e: Exception) {
            Log.e("BillReminder", "Failed to schedule alarm", e)
        }
    }
}
