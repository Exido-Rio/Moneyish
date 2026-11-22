package com.aditya.moneyish.core.export

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.Calendar

class AutoBackupReceiver : BroadcastReceiver(), KoinComponent {

    private val autoBackupManager: AutoBackupManager by inject()

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            AutoBackupScheduler.scheduleDailyAlarm(context)
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                autoBackupManager.performAutoBackup()
            } catch (e: Exception) {
                Log.e("AutoBackupReceiver", "Failed to run periodic auto backup", e)
            } finally {
                // Re-schedule for next day
                AutoBackupScheduler.scheduleDailyAlarm(context)
            }
        }
    }
}

object AutoBackupScheduler {

    fun scheduleDailyAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AutoBackupReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            202,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Schedule at 2:00 AM every night
        val calendar = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis()
            set(Calendar.HOUR_OF_DAY, 2)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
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
            Log.d("AutoBackupScheduler", "Scheduled daily backup alarm for: ${calendar.time}")
        } catch (e: Exception) {
            Log.e("AutoBackupScheduler", "Failed to schedule backup alarm", e)
        }
    }
}

