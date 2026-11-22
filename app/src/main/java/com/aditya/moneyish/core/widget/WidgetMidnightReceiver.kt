package com.aditya.moneyish.core.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import java.util.Calendar

/**
 * Ensures streaks, day counts, and monthly progress on widgets refresh
 * on a daily alarm at midnight even if the app is never opened.
 */
class WidgetMidnightReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        try {
            WidgetUpdater.updateAll(context)
        } catch (e: Exception) {
            Log.e("WidgetMidnightReceiver", "Failed to update widgets at midnight", e)
        } finally {
            WidgetMidnightScheduler.scheduleMidnightAlarm(context)
        }
    }
}

object WidgetMidnightScheduler {

    fun scheduleMidnightAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WidgetMidnightReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            202,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 5) // 5 seconds past midnight
            set(Calendar.MILLISECOND, 0)
        }

        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent,
            )
            Log.d("WidgetMidnightScheduler", "Scheduled widget refresh for: ${calendar.time}")
        } catch (e: Exception) {
            Log.e("WidgetMidnightScheduler", "Failed to schedule midnight alarm", e)
        }
    }
}

