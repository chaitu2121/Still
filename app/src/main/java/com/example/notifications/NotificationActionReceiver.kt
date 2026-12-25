package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null) return
        val coordinator = NotificationCoordinator.getInstance(context)

        when (intent.action) {
            NotificationConstants.ACTION_PAUSE_SESSION -> {
                Log.d("NotificationAction", "Received ACTION_PAUSE_SESSION")
                coordinator.handleActionPauseSession()
            }
            NotificationConstants.ACTION_RESUME_SESSION -> {
                Log.d("NotificationAction", "Received ACTION_RESUME_SESSION")
                coordinator.handleActionResumeSession()
            }
            NotificationConstants.ACTION_RESET_SESSION -> {
                Log.d("NotificationAction", "Received ACTION_RESET_SESSION")
                coordinator.handleActionResetSession()
            }
            NotificationConstants.ACTION_START_BREAK -> {
                Log.d("NotificationAction", "Received ACTION_START_BREAK")
                coordinator.handleActionStartBreak()
            }
            NotificationConstants.ACTION_START_FOCUS -> {
                Log.d("NotificationAction", "Received ACTION_START_FOCUS")
                coordinator.handleActionStartFocus()
            }
            NotificationConstants.ACTION_DISMISS -> {
                val notificationId = intent.getIntExtra(
                    NotificationConstants.EXTRA_NOTIFICATION_ID,
                    -1
                )
                Log.d("NotificationAction", "Received ACTION_DISMISS for id=$notificationId")
                if (notificationId == NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION) {
                    coordinator.handleActionResetSession()
                } else if (notificationId != -1) {
                    coordinator.dismissNotification(notificationId)
                }
            }
        }
    }
}
