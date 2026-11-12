package com.aditya.moneyish.core.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CaptureStatus {
    CAPTURED,
    POSSIBLE_DUPLICATE,
    DISABLED,
    NOT_MATCHED,
    ERROR,
}

data class CapturedNotificationEvent(
    val id: Long = System.currentTimeMillis(),
    val timestamp: Long = System.currentTimeMillis(),
    val packageName: String,
    val userHandle: String,
    val isPrivateSpace: Boolean,
    val title: String,
    val text: String,
    val status: CaptureStatus,
    val details: String,
    val transactionId: Long? = null,
    val isDeleted: Boolean = false,
)

/**
 * Thread-safe recent notification logger for in-app diagnostics.
 * Keeps the last 40 notification events in memory so users can inspect
 * notifications from personal profiles and Private Space directly inside the app.
 */
object NotificationCaptureLogger {

    private const val MAX_LOGS = 40
    private val _logs = MutableStateFlow<List<CapturedNotificationEvent>>(emptyList())
    val logs: StateFlow<List<CapturedNotificationEvent>> = _logs.asStateFlow()

    @Synchronized
    fun log(event: CapturedNotificationEvent) {
        val current = _logs.value.toMutableList()
        current.add(0, event)
        if (current.size > MAX_LOGS) {
            _logs.value = current.take(MAX_LOGS)
        } else {
            _logs.value = current
        }
    }

    @Synchronized
    fun markDeleted(transactionId: Long) {
        val current = _logs.value.map {
            if (it.transactionId == transactionId) {
                it.copy(isDeleted = true, details = "${it.details} • Deleted")
            } else {
                it
            }
        }
        _logs.value = current
    }

    @Synchronized
    fun clear() {
        _logs.value = emptyList()
    }
}

