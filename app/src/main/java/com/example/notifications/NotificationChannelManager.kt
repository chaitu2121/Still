package com.example.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import com.example.R

class NotificationChannelManager(private val context: Context) {

    private val notificationManager: NotificationManager? =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    /**
     * Initializes and registers all STILL notification channels with the Android operating system.
     * Safe to call repeatedly (idempotent).
     */
    fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || notificationManager == null) return

        val channels = listOf(
            NotificationChannel(
                NotificationConstants.CHANNEL_ID_FOCUS_SESSIONS,
                context.getString(R.string.notification_channel_focus_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_focus_desc)
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 35, 120, 45)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                NotificationConstants.CHANNEL_ID_BREAKS,
                context.getString(R.string.notification_channel_breaks_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_breaks_desc)
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 35, 120, 45)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            },
            NotificationChannel(
                NotificationConstants.CHANNEL_ID_REMINDERS,
                context.getString(R.string.notification_channel_reminders_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_reminders_desc)
                enableLights(false)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 25, 100, 25)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
        )

        notificationManager.createNotificationChannels(channels)
    }

    /**
     * Checks if a specific notification channel is enabled.
     */
    fun isChannelEnabled(channelId: String): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && notificationManager != null) {
            val channel = notificationManager.getNotificationChannel(channelId) ?: return true
            return channel.importance != NotificationManager.IMPORTANCE_NONE
        }
        return true
    }

    /**
     * Returns true if all required channels are configured and enabled.
     */
    fun areAllChannelsEnabled(): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return false
        }
        return isChannelEnabled(NotificationConstants.CHANNEL_ID_FOCUS_SESSIONS) &&
                isChannelEnabled(NotificationConstants.CHANNEL_ID_BREAKS)
    }
}
