package com.aditya.moneyish.core.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.aditya.moneyish.core.data.CategoryRepository
import com.aditya.moneyish.core.data.SettingsRepository
import com.aditya.moneyish.core.data.TransactionRepository
import com.aditya.moneyish.core.database.TransactionEntity
import com.aditya.moneyish.core.money.Money
import com.aditya.moneyish.core.money.TransactionType
import com.aditya.moneyish.core.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Android NotificationListenerService that captures transactions from payment
 * notifications (Google Pay, PhonePe, Paytm, Kotak 811, BHIM, Bank alerts).
 * Stays 100% offline and processes entirely on-device.
 */
class PaymentNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val transactionRepository: TransactionRepository by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val categoryRepository: CategoryRepository by inject()

    // 60-second in-memory window for duplicate & self-transfer detection
    private data class RecentCapture(
        val amountMinor: Long,
        val type: TransactionType,
        val timestamp: Long,
        val note: String,
    )

    private val recentCaptures = mutableListOf<RecentCapture>()
    private val lock = Any()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val packageName = sbn.packageName ?: "unknown"
        val userHandleStr = sbn.user?.toString() ?: "User{0}"
        val isPrivateSpace = !userHandleStr.contains("{0}") && !userHandleStr.contains("UserHandle(0)")

        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: ""

        Log.i("MoneyishCapture", "== Notification Received ==")
        Log.i("MoneyishCapture", "Package: $packageName | User: $userHandleStr (PrivateSpace=$isPrivateSpace)")
        Log.i("MoneyishCapture", "Title: '$title' | Text: '$text'")

        serviceScope.launch {
            try {
                val autoCaptureEnabled = settingsRepository.observeAutoCaptureEnabled().first()
                if (!autoCaptureEnabled) {
                    Log.d("MoneyishCapture", "Auto-capture is toggled OFF in Settings. Skipping.")
                    if (PaymentNotificationParser.isPaymentApp(packageName)) {
                        NotificationCaptureLogger.log(
                            CapturedNotificationEvent(
                                packageName = packageName,
                                userHandle = userHandleStr,
                                isPrivateSpace = isPrivateSpace,
                                title = title,
                                text = text,
                                status = CaptureStatus.DISABLED,
                                details = "Auto-capture is toggled off in Settings",
                            ),
                        )
                    }
                    return@launch
                }

                val allowedPackages = settingsRepository.observeCapturedPackages().first()
                if (!allowedPackages.contains(packageName)) {
                    Log.d("MoneyishCapture", "Package '$packageName' is not enabled in 'Read payments from'. Skipping.")
                    if (PaymentNotificationParser.isPaymentApp(packageName) ||
                        packageName.contains("messaging", ignoreCase = true)
                    ) {
                        NotificationCaptureLogger.log(
                            CapturedNotificationEvent(
                                packageName = packageName,
                                userHandle = userHandleStr,
                                isPrivateSpace = isPrivateSpace,
                                title = title,
                                text = text,
                                status = CaptureStatus.DISABLED,
                                details = "App not enabled in 'Read payments from' settings",
                            ),
                        )
                    }
                    return@launch
                }

                val parsed = PaymentNotificationParser.parse(
                    packageName = packageName,
                    title = title,
                    text = text,
                    notificationTime = sbn.postTime,
                )

                if (parsed == null) {
                    Log.d("MoneyishCapture", "Notification did not match payment pattern: '$title' / '$text'")
                    if (PaymentNotificationParser.isPaymentApp(packageName) ||
                        text.contains("debited", true) ||
                        text.contains("paid", true) ||
                        text.contains("spent", true) ||
                        text.contains("sent", true) ||
                        text.contains("received", true) ||
                        text.contains("credited", true)
                    ) {
                        NotificationCaptureLogger.log(
                            CapturedNotificationEvent(
                                packageName = packageName,
                                userHandle = userHandleStr,
                                isPrivateSpace = isPrivateSpace,
                                title = title,
                                text = text,
                                status = CaptureStatus.NOT_MATCHED,
                                details = "Could not parse amount or merchant",
                            ),
                        )
                    }
                    return@launch
                }

                val homeCurrency = settingsRepository.observeHomeCurrency().first()
                val now = System.currentTimeMillis()

                // Check 60-second window for duplicates and self-transfers
                var isPossibleDuplicate = false
                var isPossibleSelfTransfer = false
                synchronized(lock) {
                    val cutoff = now - 60_000
                    recentCaptures.removeAll { it.timestamp < cutoff }
                    val match = recentCaptures.firstOrNull { it.amountMinor == parsed.amountMinor }
                    if (match != null) {
                        if (match.type == parsed.type) {
                            isPossibleDuplicate = true
                        } else {
                            isPossibleSelfTransfer = true
                        }
                    }
                    recentCaptures.add(
                        RecentCapture(
                            amountMinor = parsed.amountMinor,
                            type = parsed.type,
                            timestamp = now,
                            note = parsed.note,
                        ),
                    )
                }

                // Tag note for user review if duplicate / transfer suspected
                val finalNote = when {
                    isPossibleDuplicate -> "[Possible duplicate] ${parsed.note}"
                    isPossibleSelfTransfer -> "[Possible transfer] ${parsed.note}"
                    else -> parsed.note
                }

                // Smart Category Inference: Past history -> Keyword inference -> Miscellaneous
                val categoryId = if (parsed.type == TransactionType.INCOME) {
                    100L // Income
                } else {
                    val recentNotes = transactionRepository.observeRecentNotes().first()
                    val match = recentNotes.firstOrNull { it.note.equals(parsed.note, ignoreCase = true) }
                    match?.categoryId
                        ?: CategoryInferer.infer(parsed.note, "$title $text")
                        ?: 8L // 8 = Miscellaneous
                }

                val newId = transactionRepository.save(
                    TransactionEntity(
                        id = 0,
                        type = parsed.type.name,
                        amountMinor = parsed.amountMinor,
                        currencyCode = homeCurrency,
                        categoryId = categoryId,
                        note = finalNote,
                        timestamp = sbn.postTime.takeIf { it > 0 } ?: now,
                        createdAt = now,
                        updatedAt = now,
                        source = "CAPTURE",
                        externalRef = parsed.externalRef,
                    ),
                )

                val formattedAmount = Money.formatDecimal(parsed.amountMinor, homeCurrency)
                val status = if (isPossibleDuplicate || isPossibleSelfTransfer) {
                    CaptureStatus.POSSIBLE_DUPLICATE
                } else {
                    CaptureStatus.CAPTURED
                }

                val details = when {
                    isPossibleDuplicate -> "Possible duplicate ($formattedAmount) logged for review"
                    isPossibleSelfTransfer -> "Possible self-transfer ($formattedAmount) logged for review"
                    else -> "${parsed.type.name}: $finalNote · $formattedAmount"
                }

                Log.i("MoneyishCapture", "SUCCESS: Auto-captured $finalNote (ID: $newId)")
                NotificationCaptureLogger.log(
                    CapturedNotificationEvent(
                        packageName = packageName,
                        userHandle = userHandleStr,
                        isPrivateSpace = isPrivateSpace,
                        title = title,
                        text = text,
                        status = status,
                        details = details,
                        transactionId = newId,
                    ),
                )
                WidgetUpdater.updateAll(applicationContext)

                val categoryName = if (parsed.type == TransactionType.INCOME) {
                    "Income"
                } else {
                    val allCategories = categoryRepository.observeAll().first()
                    allCategories.firstOrNull { it.id == categoryId }?.name ?: "Miscellaneous"
                }
                MoneyishNotifier.notifyPaymentCaptured(
                    context = applicationContext,
                    transactionId = newId,
                    amountMinor = parsed.amountMinor,
                    currencyCode = homeCurrency,
                    type = parsed.type,
                    note = finalNote,
                    categoryName = categoryName,
                    isDuplicate = isPossibleDuplicate || isPossibleSelfTransfer,
                )
            } catch (e: Exception) {
                Log.e("MoneyishCapture", "Error processing notification", e)
                NotificationCaptureLogger.log(
                    CapturedNotificationEvent(
                        packageName = packageName,
                        userHandle = userHandleStr,
                        isPrivateSpace = isPrivateSpace,
                        title = title,
                        text = text,
                        status = CaptureStatus.ERROR,
                        details = "Error: ${e.localizedMessage}",
                    ),
                )
            }
        }
    }
}
