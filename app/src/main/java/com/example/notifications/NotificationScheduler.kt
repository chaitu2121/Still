package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

class NotificationScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    /**
     * Schedules a background alarm to trigger session completion if the app process is killed or suspended.
     */
    fun scheduleSessionAlarm(targetEndTimeMillis: Long, mode: String) {
        if (alarmManager == null || targetEndTimeMillis <= System.currentTimeMillis()) return

        val intent = Intent(context, SessionCompletionReceiver::class.java).apply {
            action = NotificationConstants.ACTION_SESSION_COMPLETE_ALARM
            putExtra(NotificationConstants.EXTRA_SESSION_MODE, mode)
            putExtra(NotificationConstants.EXTRA_SESSION_COMPLETION_TIMESTAMP, targetEndTimeMillis)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationConstants.REQUEST_CODE_SESSION_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            targetEndTimeMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            targetEndTimeMillis,
                            pendingIntent
                        )
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        targetEndTimeMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExact(
                    AlarmManager.RTC_WAKEUP,
                    targetEndTimeMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            // Fallback to non-exact alarm if exact alarm permission is restricted
            try {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    targetEndTimeMillis,
                    pendingIntent
                )
            } catch (_: Exception) {}
        }
    }

    /**
     * Cancels any pending session completion alarm.
     */
    fun cancelSessionAlarm() {
        if (alarmManager == null) return
        val intent = Intent(context, SessionCompletionReceiver::class.java).apply {
            action = NotificationConstants.ACTION_SESSION_COMPLETE_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationConstants.REQUEST_CODE_SESSION_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    /**
     * Schedules a mindful daily focus reminder at the specified hour and minute.
     */
    fun scheduleDailyReminder(hour: Int, minute: Int) {
        if (alarmManager == null) return

        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }

        val triggerAtMillis = calendar.timeInMillis

        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = NotificationConstants.ACTION_DAILY_REMINDER_ALARM
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationConstants.REQUEST_CODE_REMINDER_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: Exception) {}
    }

    /**
     * Cancels scheduled daily focus reminder.
     */
    fun cancelDailyReminder() {
        if (alarmManager == null) return
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = NotificationConstants.ACTION_DAILY_REMINDER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            NotificationConstants.REQUEST_CODE_REMINDER_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
