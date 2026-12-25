package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class SessionCompletionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent == null || intent.action != NotificationConstants.ACTION_SESSION_COMPLETE_ALARM) return

        val mode = intent.getStringExtra(NotificationConstants.EXTRA_SESSION_MODE) ?: "FOCUS"
        val targetTimestamp = intent.getLongExtra(
            NotificationConstants.EXTRA_SESSION_COMPLETION_TIMESTAMP,
            System.currentTimeMillis()
        )

        Log.d("SessionCompletionRcvr", "Background session completed alarm received: mode=$mode, target=$targetTimestamp")
        val coordinator = NotificationCoordinator.getInstance(context)
        coordinator.onSessionCompletedBackground(mode, targetTimestamp)
    }
}
