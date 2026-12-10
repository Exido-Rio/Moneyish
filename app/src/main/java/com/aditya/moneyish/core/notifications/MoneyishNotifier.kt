package com.aditya.moneyish.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.aditya.moneyish.MainActivity
import com.aditya.moneyish.R
import com.aditya.moneyish.core.database.RecurringBillEntity
import com.aditya.moneyish.core.database.SettingKeys
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType

object MoneyishNotifier {

    const val CHANNEL_BILL_REMINDERS = "bill_reminders_channel"
    const val CHANNEL_PAYMENT_CAPTURES = "payment_captures_channel"

    fun initChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val reminderChannel = NotificationChannel(
                CHANNEL_BILL_REMINDERS,
                "Bill Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Alerts for upcoming recurring bills, recharge, and rent"
                enableVibration(true)
            }

            val captureChannel = NotificationChannel(
                CHANNEL_PAYMENT_CAPTURES,
                "Payment Captures",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Status bar confirmation when a payment is automatically captured"
            }

            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(captureChannel)
        }
    }

    fun notifyBillReminder(
        context: Context,
        bill: RecurringBillEntity,
        daysLeft: Int,
        isOverdue: Boolean = false,
        overdueDays: Int = 0,
        currencyCode: String = SettingKeys.DEFAULT_HOME_CURRENCY,
    ) {
        initChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = 1000 + bill.id.toInt()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Action: Mark as Paid
        val paidIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_MARK_BILL_PAID
            putExtra(NotificationActionReceiver.EXTRA_BILL_ID, bill.id)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val paidPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 5000,
            paidIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val formattedAmount = Money.formatMinorCompact(bill.amountMinor, currencyCode)
        val title = when {
            isOverdue -> "⚠️ ${bill.title} is OVERDUE by $overdueDays ${if (overdueDays == 1) "day" else "days"}"
            daysLeft == 0 -> "🔔 ${bill.title} is due today!"
            daysLeft == 1 -> "🔔 ${bill.title} is due tomorrow"
            else -> "🔔 ${bill.title} is due in $daysLeft ${if (daysLeft == 1) "day" else "days"}"
        }

        // Action: OK / Dismiss
        val okIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_DISMISS_NOTIFICATION
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val okPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 6000,
            okIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_BILL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setColor(0xFF6AD998.toInt())
            .setContentTitle(title)
            .setContentText("$formattedAmount from ${bill.accountName} • Tap to view")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, "Paid · $formattedAmount", paidPendingIntent)
            .addAction(0, "OK", okPendingIntent)
            .build()

        try {
            nm.notify(notificationId, notification)
        } catch (e: Exception) {
            android.util.Log.e("MoneyishNotifier", "Failed to post bill reminder", e)
        }
    }

    fun notifyPaymentCaptured(
        context: Context,
        transactionId: Long,
        amountMinor: Long,
        currencyCode: String,
        type: TransactionType,
        note: String,
        categoryName: String,
        captureFlag: String? = null,
    ) {
        initChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = (2000 + (transactionId % 5000)).toInt()

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(NotificationActionReceiver.EXTRA_EDIT_TRANSACTION_ID, transactionId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val formattedAmount = Money.formatMinorCompact(amountMinor, currencyCode)
        val isDuplicateOrTransfer = captureFlag == "DUPLICATE" || captureFlag == "SELF_TRANSFER"
        val title = when {
            captureFlag == "DUPLICATE" -> "⚠️ Possible duplicate · $formattedAmount"
            captureFlag == "SELF_TRANSFER" -> "🔁 Possible self-transfer · $formattedAmount"
            type == TransactionType.INCOME -> "💰 Income received · $formattedAmount"
            else -> "⚡ Payment logged · $formattedAmount"
        }

        val text = when {
            captureFlag == "DUPLICATE" -> "$note · Tap to edit, Keep Both, or Delete"
            captureFlag == "SELF_TRANSFER" -> "$note · Tap to edit or Keep Both"
            else -> "$note filed under $categoryName · Tap to edit"
        }

        val primaryIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = if (isDuplicateOrTransfer) {
                NotificationActionReceiver.ACTION_CLEAR_CAPTURE_FLAG
            } else {
                NotificationActionReceiver.ACTION_CONFIRM_CAPTURE
            }
            putExtra(NotificationActionReceiver.EXTRA_TRANSACTION_ID, transactionId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val primaryPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 7000,
            primaryIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val undoIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_UNDO_CAPTURE
            putExtra(NotificationActionReceiver.EXTRA_TRANSACTION_ID, transactionId)
            putExtra(NotificationActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val undoPendingIntent = PendingIntent.getBroadcast(
            context,
            notificationId + 8000,
            undoIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_PAYMENT_CAPTURES)
            .setSmallIcon(R.drawable.ic_notification_logo)
            .setColor(0xFF6AD998.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, if (isDuplicateOrTransfer) "Keep Both" else "Done", primaryPendingIntent)
            .addAction(0, if (isDuplicateOrTransfer) "Delete" else "Undo", undoPendingIntent)

        try {
            nm.notify(notificationId, builder.build())
        } catch (e: Exception) {
            android.util.Log.e("MoneyishNotifier", "Failed to post payment capture notification", e)
        }
    }

    fun sendTestReminder(
        context: Context,
        currencyCode: String = SettingKeys.DEFAULT_HOME_CURRENCY,
        bill: RecurringBillEntity? = null,
    ) {
        val sampleBill = bill ?: RecurringBillEntity(
            id = 999L,
            title = "Sample Bill (Test)",
            amountMinor = 500_00L,
            dueDayOfMonth = 15,
            accountName = "Bank",
        )
        notifyBillReminder(
            context = context,
            bill = sampleBill,
            daysLeft = 2,
            currencyCode = currencyCode,
        )
    }

    fun sendTestCapture(
        context: Context,
        currencyCode: String = SettingKeys.DEFAULT_HOME_CURRENCY,
    ) {
        notifyPaymentCaptured(
            context = context,
            transactionId = 9999L,
            amountMinor = 140_00L,
            currencyCode = currencyCode,
            type = TransactionType.EXPENSE,
            note = "Swiggy",
            categoryName = "Food",
            captureFlag = null,
        )
    }
}

