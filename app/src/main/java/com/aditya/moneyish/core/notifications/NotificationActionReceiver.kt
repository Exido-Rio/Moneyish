package com.aditya.moneyish.core.notifications

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.aditya.moneyish.core.data.RecurringBillRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.money.Periods
import com.aditya.moneyish.core.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Handles 1-tap notification actions directly from the Android status bar / lockscreen:
 * - "Paid · ₹349": Marks recurring bill paid and files expense.
 * - "Undo": Deletes an auto-captured payment.
 */
class NotificationActionReceiver : BroadcastReceiver(), KoinComponent {

    private val recurringBillRepository: RecurringBillRepository by inject()
    private val transactionRepository: TransactionRepository by inject()
    private val settingsRepository: SettingsRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notificationId != -1) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notificationId)
        }

        when (intent.action) {
            ACTION_MARK_BILL_PAID -> {
                val billId = intent.getLongExtra(EXTRA_BILL_ID, -1L)
                if (billId != -1L) {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val bill = recurringBillRepository.byId(billId) ?: return@launch
                            val currency = settingsRepository.observeHomeCurrency().first()
                            val monthKey = Periods.currentMonthKey()
                            recurringBillRepository.markPaid(bill, monthKey, currency)
                            WidgetUpdater.updateAll(context)
                            Log.i("NotificationAction", "Marked bill '${bill.title}' as paid from notification")
                        } catch (e: Exception) {
                            Log.e("NotificationAction", "Failed to mark bill paid", e)
                        }
                    }
                }
            }

            ACTION_UNDO_CAPTURE -> {
                val transactionId = intent.getLongExtra(EXTRA_TRANSACTION_ID, -1L)
                if (transactionId != -1L) {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            transactionRepository.delete(transactionId)
                            NotificationCaptureLogger.markDeleted(transactionId)
                            WidgetUpdater.updateAll(context)
                            Log.i("NotificationAction", "Undid auto-captured transaction #$transactionId")
                        } catch (e: Exception) {
                            Log.e("NotificationAction", "Failed to undo transaction", e)
                        }
                    }
                }
            }

            ACTION_CONFIRM_CAPTURE -> {
                Log.i("NotificationAction", "User confirmed payment capture (Done).")
            }

            ACTION_DISMISS_NOTIFICATION -> {
                Log.i("NotificationAction", "User dismissed bill notification (OK).")
            }
        }
    }

    companion object {
        const val ACTION_MARK_BILL_PAID = "com.aditya.moneyish.ACTION_MARK_BILL_PAID"
        const val ACTION_UNDO_CAPTURE = "com.aditya.moneyish.ACTION_UNDO_CAPTURE"
        const val ACTION_CONFIRM_CAPTURE = "com.aditya.moneyish.ACTION_CONFIRM_CAPTURE"
        const val ACTION_DISMISS_NOTIFICATION = "com.aditya.moneyish.ACTION_DISMISS_NOTIFICATION"

        const val EXTRA_BILL_ID = "extra_bill_id"
        const val EXTRA_TRANSACTION_ID = "extra_transaction_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
