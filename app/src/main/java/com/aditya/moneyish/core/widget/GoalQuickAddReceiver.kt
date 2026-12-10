package com.aditya.moneyish.core.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aditya.moneyish.core.data.GoalRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Handles instant quick-add additions from the Goal 4x2 widget (+₹100, +₹500, +₹1k).
 * Writes to the database asynchronously without launching the application,
 * then triggers an immediate refresh of all widgets.
 */
class GoalQuickAddReceiver : BroadcastReceiver(), KoinComponent {

    private val goalRepository: GoalRepository by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_QUICK_ADD) {
            val goalId = intent.getStringExtra(EXTRA_GOAL_ID) ?: return
            val amountMinor = intent.getLongExtra(EXTRA_AMOUNT_MINOR, 0L)
            if (amountMinor > 0L) {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        goalRepository.addMoneyToGoal(goalId, amountMinor)
                        WidgetUpdater.updateAllAndWait(context)
                    } catch (e: Exception) {
                        android.util.Log.e("GoalQuickAddReceiver", "Failed to quick add to goal", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.aditya.moneyish.ACTION_GOAL_QUICK_ADD"
        const val EXTRA_GOAL_ID = "extra_goal_id"
        const val EXTRA_AMOUNT_MINOR = "extra_amount_minor"
    }
}

