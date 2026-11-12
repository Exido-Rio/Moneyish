package com.aditya.moneyish

import android.app.Application
import com.aditya.moneyish.core.notifications.BillReminderScheduler
import com.aditya.moneyish.di.appModule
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
    }
}
