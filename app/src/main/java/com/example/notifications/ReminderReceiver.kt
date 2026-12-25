package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || intent.action != NotificationConstants.ACTION_DAILY_REMINDER_ALARM) return

        Log.d("ReminderReceiver", "Daily focus reminder alarm triggered")
        val coordinator = NotificationCoordinator.getInstance(context)
        coordinator.postDailyReminderNotification()

        // Reschedule for next day
        coordinator.syncReminderSchedule()
    }
}
