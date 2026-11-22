package com.aditya.moneyish

import android.app.Application
import com.aditya.moneyish.core.export.AutoBackupManager
import com.aditya.moneyish.core.export.AutoBackupScheduler
import com.aditya.moneyish.core.notifications.BillReminderScheduler
import com.aditya.moneyish.di.appModule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class MoneyishApp : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@MoneyishApp)
            modules(appModule)
        }
        BillReminderScheduler.scheduleDailyAlarm(this)
        AutoBackupScheduler.scheduleDailyAlarm(this)
        com.aditya.moneyish.core.widget.WidgetMidnightScheduler.scheduleMidnightAlarm(this)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                get<AutoBackupManager>().checkAndRunIfNeeded()
            } catch (_: Exception) {}
        }
    }
}
