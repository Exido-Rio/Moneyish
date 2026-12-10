package com.aditya.moneyish.core.notifications

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.aditya.moneyish.BuildConfig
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

    // In-memory map of Android sbn.key -> saved transaction ID (within 5 min)
    // so live notification updates (e.g. "Paying..." -> "Paid") enrich in-place.
    private data class KeyedNotification(
        val transactionId: Long,
        val timestamp: Long,
    )

    private val recentNotificationKeys = mutableMapOf<String, KeyedNotification>()
    private val lock = Any()

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn == null) return

        val notification = sbn.notification ?: return
        // Skip Android group summaries and ongoing foreground/progress notifications
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val extras = notification.extras ?: return
        val packageName = sbn.packageName ?: "unknown"
        val userHandleStr = sbn.user?.toString() ?: "User{0}"
        val isPrivateSpace = !userHandleStr.contains("{0}") && !userHandleStr.contains("UserHandle(0)")

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val extraText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty()
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
            ?.mapNotNull { it?.toString()?.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        val displayBody = bigText.ifBlank { extraText }.ifBlank { lines.joinToString(" | ") }

        if (BuildConfig.DEBUG) {
            Log.i("MoneyishCapture", "== Notification Received ==")
            Log.i("MoneyishCapture", "Package: $packageName | User: $userHandleStr (PrivateSpace=$isPrivateSpace)")
            Log.i("MoneyishCapture", "Title: '$title' | Body: '$displayBody'")
        }

        serviceScope.launch {
            try {
                val autoCaptureEnabled = settingsRepository.observeAutoCaptureEnabled().first()
                if (!autoCaptureEnabled) {
                    if (BuildConfig.DEBUG) {
                        Log.d("MoneyishCapture", "Auto-capture is toggled OFF in Settings. Skipping.")
                    }
                    if (PaymentNotificationParser.isPaymentApp(packageName)) {
                        NotificationCaptureLogger.log(
                            CapturedNotificationEvent(
                                packageName = packageName,
                                userHandle = userHandleStr,
                                isPrivateSpace = isPrivateSpace,
                                title = title,
                                text = displayBody,
                                status = CaptureStatus.DISABLED,
                                details = "Auto-capture is toggled off in Settings",
                            ),
                        )
                    }
                    return@launch
                }

                val allowedPackages = settingsRepository.observeCapturedPackages().first()
                if (!allowedPackages.contains(packageName)) {
                    if (BuildConfig.DEBUG) {
                        Log.d("MoneyishCapture", "Package '$packageName' is not enabled in 'Read payments from'. Skipping.")
                    }
                    if (PaymentNotificationParser.isPaymentApp(packageName) ||
                        packageName.contains("messaging", ignoreCase = true)
                    ) {
                        NotificationCaptureLogger.log(
                            CapturedNotificationEvent(
                                packageName = packageName,
                                userHandle = userHandleStr,
                                isPrivateSpace = isPrivateSpace,
                                title = title,
                                text = displayBody,
                                status = CaptureStatus.DISABLED,
                                details = "App not enabled in 'Read payments from' settings",
                            ),
                        )
                    }
                    return@launch
                }

                val homeCurrency = settingsRepository.observeHomeCurrency().first()
                val outcome = PaymentNotificationParser.parseWithDiagnostics(
                    packageName = packageName,
                    title = title,
                    text = extraText,
                    bigText = bigText,
                    lines = lines,
                    notificationTime = sbn.postTime,
                    defaultCurrency = homeCurrency,
                )

                val parsed = when (outcome) {
                    is ParseOutcome.Success -> outcome.parsed
                    is ParseOutcome.Rejected -> {
                        if (BuildConfig.DEBUG) {
                            Log.d("MoneyishCapture", "Rejected (${outcome.reason}): '$title' / '$displayBody'")
                        }
                        if (PaymentNotificationParser.isPaymentApp(packageName) ||
                            displayBody.contains("debited", true) ||
                            displayBody.contains("paid", true) ||
                            displayBody.contains("spent", true) ||
                            displayBody.contains("sent", true) ||
                            displayBody.contains("received", true) ||
                            displayBody.contains("credited", true)
                        ) {
                            NotificationCaptureLogger.log(
                                CapturedNotificationEvent(
                                    packageName = packageName,
                                    userHandle = userHandleStr,
                                    isPrivateSpace = isPrivateSpace,
                                    title = title,
                                    text = displayBody,
                                    status = CaptureStatus.NOT_MATCHED,
                                    details = "Skipped: ${outcome.detail}",
                                ),
                            )
                        }
                        return@launch
                    }
                }

                val now = System.currentTimeMillis()
                val txTime = sbn.postTime.takeIf { it > 0 } ?: now
                val sbnKey = sbn.key

                // 1. Deterministic re-post / same-UTR update check (never drops a distinct payment)
                val existingKeyedId = synchronized(lock) {
                    val cutoff = now - 300_000L
                    recentNotificationKeys.entries.removeAll { it.value.timestamp < cutoff }
                    sbnKey?.let { recentNotificationKeys[it]?.transactionId }
                }
                val existingSameEvent = when {
                    existingKeyedId != null -> transactionRepository.byId(existingKeyedId)
                    parsed.utrRef != null -> transactionRepository.findByUtrRef(parsed.utrRef)
                    else -> transactionRepository.findByExternalRef(parsed.externalRef)
                }

                if (existingSameEvent != null && existingSameEvent.amountMinor == parsed.amountMinor) {
                    val currentNote = existingSameEvent.note?.trim().orEmpty()
                    val shouldUpdateNote = parsed.note != "Payment" && parsed.note != "Received" &&
                        (currentNote.isEmpty() || currentNote == "Payment" || currentNote == "Received")
                    val nextNote = if (shouldUpdateNote) parsed.note else currentNote.ifBlank { parsed.note }
                    val needsUtr = existingSameEvent.utrRef == null && parsed.utrRef != null
                    if (shouldUpdateNote || needsUtr) {
                        transactionRepository.updateCapturedDetails(
                            id = existingSameEvent.id,
                            note = nextNote,
                            utrRef = parsed.utrRef,
                            externalRef = parsed.externalRef,
                        )
                        WidgetUpdater.updateAll(applicationContext)
                    }
                    if (BuildConfig.DEBUG) {
                        Log.i("MoneyishCapture", "Updated existing capture #${existingSameEvent.id} in-place (same sbn.key / UTR)")
                    }
                    return@launch
                }

                // 2. Persistent DB check for cross-app duplicate / self-transfer without matching UTR
                val windowMatches = transactionRepository.findRecentCapturedMatches(
                    startMillis = txTime - 180_000L,
                    endMillis = txTime + 180_000L,
                    amountMinor = parsed.amountMinor,
                )
                val sameDirectionMatch = windowMatches.firstOrNull { it.type == parsed.type.name }
                val oppositeDirectionMatch = windowMatches.firstOrNull {
                    it.type != parsed.type.name && kotlin.math.abs(it.timestamp - txTime) <= 120_000L
                }

                // 3. Smart Category Inference: History -> Custom User Categories -> Word-Boundary Keywords -> Misc
                val allCategories = categoryRepository.observeAll().first()
                val categoryId = if (parsed.type == TransactionType.INCOME) {
                    100L // Income
                } else {
                    val recentNotes = transactionRepository.observeRecentNotes().first()
                    CategoryInferer.infer(
                        note = parsed.note,
                        rawText = "$title $displayBody",
                        categories = allCategories,
                        recentNotes = recentNotes,
                    ) ?: 8L // 8 = Miscellaneous
                }

                val captureFlag = when {
                    oppositeDirectionMatch != null -> "SELF_TRANSFER"
                    sameDirectionMatch != null -> "DUPLICATE"
                    parsed.type == TransactionType.EXPENSE && categoryId == 8L && parsed.note == "Payment" -> "NEEDS_CATEGORY"
                    else -> null
                }

                val newId = transactionRepository.save(
                    TransactionEntity(
                        id = 0,
                        type = parsed.type.name,
                        amountMinor = parsed.amountMinor,
                        currencyCode = parsed.currencyCode,
                        categoryId = categoryId,
                        note = parsed.note,
                        timestamp = txTime,
                        createdAt = now,
                        updatedAt = now,
                        source = "CAPTURE",
                        externalRef = parsed.externalRef,
                        captureFlag = captureFlag,
                        utrRef = parsed.utrRef,
                    ),
                )

                if (sbnKey != null) {
                    synchronized(lock) {
                        recentNotificationKeys[sbnKey] = KeyedNotification(newId, now)
                    }
                }

                val formattedAmount = Money.formatDecimal(parsed.amountMinor, parsed.currencyCode)
                val isFlagged = captureFlag == "DUPLICATE" || captureFlag == "SELF_TRANSFER"
                val status = if (isFlagged) CaptureStatus.POSSIBLE_DUPLICATE else CaptureStatus.CAPTURED

                val details = when (captureFlag) {
                    "DUPLICATE" -> "Possible duplicate ($formattedAmount · ${parsed.note}) tagged for review"
                    "SELF_TRANSFER" -> "Possible self-transfer ($formattedAmount · ${parsed.note}) tagged for review"
                    else -> "${parsed.type.name}: ${parsed.note} · $formattedAmount"
                }

                if (BuildConfig.DEBUG) {
                    Log.i("MoneyishCapture", "SUCCESS: Auto-captured ${parsed.note} (ID: $newId, flag=$captureFlag)")
                }
                NotificationCaptureLogger.log(
                    CapturedNotificationEvent(
                        packageName = packageName,
                        userHandle = userHandleStr,
                        isPrivateSpace = isPrivateSpace,
                        title = title,
                        text = displayBody,
                        status = status,
                        details = details,
                        transactionId = newId,
                    ),
                )
                WidgetUpdater.updateAll(applicationContext)

                val categoryName = if (parsed.type == TransactionType.INCOME) {
                    "Income"
                } else {
                    allCategories.firstOrNull { it.id == categoryId }?.name ?: "Miscellaneous"
                }
                MoneyishNotifier.notifyPaymentCaptured(
                    context = applicationContext,
                    transactionId = newId,
                    amountMinor = parsed.amountMinor,
                    currencyCode = parsed.currencyCode,
                    type = parsed.type,
                    note = parsed.note,
                    categoryName = categoryName,
                    captureFlag = captureFlag,
                )
            } catch (e: Exception) {
                Log.e("MoneyishCapture", "Error processing notification", e)
                NotificationCaptureLogger.log(
                    CapturedNotificationEvent(
                        packageName = packageName,
                        userHandle = userHandleStr,
                        isPrivateSpace = isPrivateSpace,
                        title = title,
                        text = displayBody,
                        status = CaptureStatus.ERROR,
                        details = "Error: ${e.localizedMessage}",
                    ),
                )
            }
        }
    }
}
