package com.aditya.moneyish.core

import android.content.Intent
import com.aditya.moneyish.core.export.AutoBackupScheduler
import com.aditya.moneyish.core.notifications.BillReminderScheduler
import com.aditya.moneyish.core.widget.WidgetMidnightScheduler
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiverActionGuardTest {

    @Test
    fun billReminderScheduler_acceptsOnlyScheduledAlarmAction() {
        assertTrue(BillReminderScheduler.isScheduledAlarmAction(BillReminderScheduler.ACTION_CHECK_BILL_REMINDERS))
        assertFalse(BillReminderScheduler.isScheduledAlarmAction(null))
        assertFalse(BillReminderScheduler.isScheduledAlarmAction(""))
        assertFalse(BillReminderScheduler.isScheduledAlarmAction(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(BillReminderScheduler.isScheduledAlarmAction("com.example.SPOOFED_ACTION"))
    }

    @Test
    fun autoBackupScheduler_acceptsOnlyScheduledAlarmAction() {
        assertTrue(AutoBackupScheduler.isScheduledAlarmAction(AutoBackupScheduler.ACTION_RUN_AUTO_BACKUP))
        assertFalse(AutoBackupScheduler.isScheduledAlarmAction(null))
        assertFalse(AutoBackupScheduler.isScheduledAlarmAction(""))
        assertFalse(AutoBackupScheduler.isScheduledAlarmAction(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(AutoBackupScheduler.isScheduledAlarmAction("com.example.SPOOFED_ACTION"))
    }

    @Test
    fun widgetMidnightScheduler_acceptsOnlyScheduledAlarmAction() {
        assertTrue(WidgetMidnightScheduler.isScheduledAlarmAction(WidgetMidnightScheduler.ACTION_MIDNIGHT_WIDGET_REFRESH))
        assertFalse(WidgetMidnightScheduler.isScheduledAlarmAction(null))
        assertFalse(WidgetMidnightScheduler.isScheduledAlarmAction(""))
        assertFalse(WidgetMidnightScheduler.isScheduledAlarmAction(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(WidgetMidnightScheduler.isScheduledAlarmAction("com.example.SPOOFED_ACTION"))
    }
}
