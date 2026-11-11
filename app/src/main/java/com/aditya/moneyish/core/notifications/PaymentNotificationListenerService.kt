package com.aditya.moneyish.core.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.money.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Android NotificationListenerService that captures transactions from payment
 * notifications (Google Pay, PhonePe, Paytm, BHIM, Bank alerts).
 * Stays 100% offline and processes entirely on-device.
 */
class PaymentNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val transactionRepository: TransactionRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val categoryRepository: CategoryRepository by inject()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName ?: return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        serviceScope.launch {
            try {
                val autoCaptureEnabled = settingsRepository.observeAutoCaptureEnabled().first()
                if (!autoCaptureEnabled) return@launch

                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                    ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()

                val parsed = PaymentNotificationParser.parse(
                    packageName = packageName,
                    title = title,
                    text = text,
                    notificationTime = sbn.postTime,
                ) ?: return@launch

                val homeCurrency = settingsRepository.observeHomeCurrency().first()

                // Find matching category ID based on note history, or fallback
                val categoryId = if (parsed.type == TransactionType.INCOME) {
                    100L // Income
                } else {
                    val recentNotes = transactionRepository.observeRecentNotes().first()
                    val match = recentNotes.firstOrNull { it.note.equals(parsed.note, ignoreCase = true) }
                    match?.categoryId ?: 8L // 8 = Miscellaneous
                }

                val now = System.currentTimeMillis()
                transactionRepository.save(
                    TransactionEntity(
                        id = 0,
                        type = parsed.type.name,
                        amountMinor = parsed.amountMinor,
                        currencyCode = homeCurrency,
                        categoryId = categoryId,
                        note = parsed.note,
                        timestamp = sbn.postTime.takeIf { it > 0 } ?: now,
                        createdAt = now,
                        updatedAt = now,
                        source = "CAPTURE",
                        externalRef = parsed.externalRef,
                    ),
                )
                Log.d("MoneyishCapture", "Auto-captured payment: ${parsed.note} for ${parsed.amountMinor}")
            } catch (e: Exception) {
                Log.w("MoneyishCapture", "Error processing notification", e)
            }
        }
    }
}

