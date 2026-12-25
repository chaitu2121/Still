package com.example.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log

/**
 * Foreground Service (`specialUse` timer subtype) that promotes STILL's active
 * Focus/Break countdown into the native Android 16 / OPPO ColorOS Live Alert
 * Timer & Progress Capsule (without triggering the OS Music Player UI).
 */
class StillLiveAlertService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP_FOREGROUND) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val coordinator = NotificationCoordinator.getInstance(applicationContext)
        val engine = com.example.time.AuthoritativeFocusEngine.getInstance(applicationContext)
        val snapshot = engine.getSnapshot()

        if (snapshot.state != com.example.time.SessionState.RUNNING &&
            snapshot.state != com.example.time.SessionState.PAUSED
        ) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        try {
            val taskTitle = intent?.getStringExtra(EXTRA_TASK_TITLE)
            val notification = coordinator.buildLiveAlertForegroundNotification(snapshot, taskTitle)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(
                    NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION,
                    notification
                )
            }
        } catch (e: Exception) {
            Log.w("StillLiveAlertService", "Unable to promote foreground service: ${e.message}")
        }

        return START_STICKY
    }

    private fun stopForegroundCompat() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Exception) {}
    }

    companion object {
        const val ACTION_START_OR_UPDATE = "com.example.notifications.ACTION_LIVE_ALERT_START_OR_UPDATE"
        const val ACTION_STOP_FOREGROUND = "com.example.notifications.ACTION_LIVE_ALERT_STOP"
        const val EXTRA_TASK_TITLE = "extra_task_title"

        fun startOrUpdate(context: Context, taskTitle: String? = null) {
            try {
                val intent = Intent(context, StillLiveAlertService::class.java).apply {
                    action = ACTION_START_OR_UPDATE
                    putExtra(EXTRA_TASK_TITLE, taskTitle)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (e: Exception) {
                Log.w("StillLiveAlertService", "Could not start StillLiveAlertService: ${e.message}")
            }
        }

        fun stop(context: Context) {
            try {
                val intent = Intent(context, StillLiveAlertService::class.java).apply {
                    action = ACTION_STOP_FOREGROUND
                }
                context.stopService(intent)
            } catch (_: Exception) {}
        }
    }
}
