package com.example.notifications

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R

class NotificationBuilder(private val context: Context) {

    private val colorFocusAccent = 0xFFC4704F.toInt() // Terracotta / warm focus tone
    private val colorBreakAccent = 0xFF8E9775.toInt() // Sage green / rest tone

    /**
     * Builds the Focus Session Completed notification with "Start Break" and "Dismiss" actions.
     */
    fun buildFocusCompleteNotification(taskTitle: String? = null): Notification {
        val contentIntent = createMainActivityPendingIntent(
            requestCode = NotificationConstants.REQUEST_CODE_MAIN_ACTIVITY
        )

        val startBreakPendingIntent = createActionPendingIntent(
            action = NotificationConstants.ACTION_START_BREAK,
            requestCode = NotificationConstants.REQUEST_CODE_START_BREAK,
            notificationId = NotificationConstants.NOTIFICATION_ID_FOCUS_COMPLETE
        )

        val dismissPendingIntent = createActionPendingIntent(
            action = NotificationConstants.ACTION_DISMISS,
            requestCode = NotificationConstants.REQUEST_CODE_DISMISS,
            notificationId = NotificationConstants.NOTIFICATION_ID_FOCUS_COMPLETE
        )

        val text = if (!taskTitle.isNullOrBlank()) {
            context.getString(R.string.notification_focus_text) + " • " + taskTitle
        } else {
            context.getString(R.string.notification_focus_text)
        }

        return NotificationCompat.Builder(context, NotificationConstants.CHANNEL_ID_FOCUS_SESSIONS)
            .setSmallIcon(R.drawable.ic_notification_still)
            .setContentTitle(context.getString(R.string.notification_focus_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setColor(colorFocusAccent)
            .setColorized(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                context.getString(R.string.notification_action_start_break),
                startBreakPendingIntent
            )
            .addAction(
                0,
                context.getString(R.string.notification_action_dismiss),
                dismissPendingIntent
            )
            .build()
    }

    /**
     * Builds the Break Completed notification with "Start Focus" and "Dismiss" actions.
     */
    fun buildBreakCompleteNotification(): Notification {
        val contentIntent = createMainActivityPendingIntent(
            requestCode = NotificationConstants.REQUEST_CODE_MAIN_ACTIVITY
        )

        val startFocusPendingIntent = createActionPendingIntent(
            action = NotificationConstants.ACTION_START_FOCUS,
            requestCode = NotificationConstants.REQUEST_CODE_START_FOCUS,
            notificationId = NotificationConstants.NOTIFICATION_ID_BREAK_COMPLETE
        )

        val dismissPendingIntent = createActionPendingIntent(
            action = NotificationConstants.ACTION_DISMISS,
            requestCode = NotificationConstants.REQUEST_CODE_DISMISS,
            notificationId = NotificationConstants.NOTIFICATION_ID_BREAK_COMPLETE
        )

        val text = context.getString(R.string.notification_break_text)

        return NotificationCompat.Builder(context, NotificationConstants.CHANNEL_ID_BREAKS)
            .setSmallIcon(R.drawable.ic_notification_still)
            .setContentTitle(context.getString(R.string.notification_break_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setColor(colorBreakAccent)
            .setColorized(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                context.getString(R.string.notification_action_start_focus),
                startFocusPendingIntent
            )
            .addAction(
                0,
                context.getString(R.string.notification_action_dismiss),
                dismissPendingIntent
            )
            .build()
    }

    /**
     * Builds the Optional Daily Focus Reminder notification.
     */
    fun buildDailyReminderNotification(): Notification {
        val contentIntent = createMainActivityPendingIntent(
            requestCode = NotificationConstants.REQUEST_CODE_MAIN_ACTIVITY
        )

        val startFocusPendingIntent = createActionPendingIntent(
            action = NotificationConstants.ACTION_START_FOCUS,
            requestCode = NotificationConstants.REQUEST_CODE_START_FOCUS,
            notificationId = NotificationConstants.NOTIFICATION_ID_REMINDER
        )

        val text = context.getString(R.string.notification_reminder_text)

        return NotificationCompat.Builder(context, NotificationConstants.CHANNEL_ID_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_still)
            .setContentTitle(context.getString(R.string.notification_reminder_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .setColor(colorFocusAccent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                context.getString(R.string.notification_action_start_focus),
                startFocusPendingIntent
            )
            .build()
    }

    /**
     * Builds the live active session notification as a true Android 16 / OPPO ColorOS
     * Timer & Progress Live Update capsule (using ProgressStyle + Chronometer + Promoted Ongoing,
     * with zero MediaSession music hooks).
     */
    fun buildLiveSessionNotification(
        snapshot: com.example.time.FocusSessionSnapshot,
        taskTitle: String? = null,
        progressStyle: NotificationCompat.ProgressStyle? = null,
        capsuleArtwork: android.graphics.Bitmap? = null
    ): Notification {
        val contentIntent = createMainActivityPendingIntent(
            requestCode = NotificationConstants.REQUEST_CODE_MAIN_ACTIVITY
        )

        val isFocus = (snapshot.mode == "FOCUS")
        val channelId = if (isFocus) {
            NotificationConstants.CHANNEL_ID_FOCUS_SESSIONS
        } else {
            NotificationConstants.CHANNEL_ID_BREAKS
        }
        val accentColor = if (isFocus) colorFocusAccent else colorBreakAccent

        val remainingMs = snapshot.calculatedRemainingMillis
        val minutes = remainingMs / 1000 / 60
        val seconds = (remainingMs / 1000) % 60
        val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)

        val modeHeader = when (snapshot.mode) {
            "FOCUS" -> "Focus Session"
            "LONG_BREAK" -> "Long Break"
            else -> "Short Break"
        }

        val titleText = if (!taskTitle.isNullOrBlank()) {
            "$modeHeader • $taskTitle"
        } else {
            modeHeader
        }

        val totalMs = snapshot.configuredDurationMillis.coerceAtLeast(1L)
        val elapsedPercent = ((snapshot.calculatedElapsedMillis * 100L) / totalMs).toInt().coerceIn(0, 100)

        val liveAlertExtras = android.os.Bundle().apply {
            // Android 16+ Promoted Ongoing Live Updates
            putBoolean("android.requestPromotedOngoing", true)
            // OPPO ColorOS / OxygenOS Fluid Cloud & Live Alert Timer Capsule Hooks
            putBoolean("oplus.notification.focus", true)
            putString("oplus.notification.capsule.type", "timer")
            putString("oplus.notification.capsule.text", formattedTime)
            putInt(
                "oplus.notification.capsule.status",
                if (snapshot.state == com.example.time.SessionState.RUNNING) 1 else 2
            )
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_still)
            .setContentTitle(titleText)
            .setSubText("STILL • $elapsedPercent%")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(accentColor)
            .setColorized(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addExtras(liveAlertExtras)

        if (progressStyle != null) {
            builder.setStyle(progressStyle)
        }

        if (capsuleArtwork != null) {
            builder.setLargeIcon(capsuleArtwork)
        }

        val resetPendingIntent = createActionPendingIntent(
            action = NotificationConstants.ACTION_RESET_SESSION,
            requestCode = NotificationConstants.REQUEST_CODE_RESET_SESSION,
            notificationId = NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION
        )

        if (snapshot.state == com.example.time.SessionState.RUNNING) {
            val targetEndWallClockMillis = System.currentTimeMillis() + remainingMs
            val text = if (isFocus) {
                context.getString(R.string.notification_live_focus_running, formattedTime)
            } else {
                context.getString(R.string.notification_live_break_running, formattedTime)
            }

            val pausePendingIntent = createActionPendingIntent(
                action = NotificationConstants.ACTION_PAUSE_SESSION,
                requestCode = NotificationConstants.REQUEST_CODE_PAUSE_SESSION,
                notificationId = NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION
            )

            // When RUNNING, Chronometer + setWhen(targetEndWallClockMillis) drives the
            // real-time ticking MM:SS countdown inside the status-bar Live Alert chip.
            builder.setContentText(text)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setWhen(targetEndWallClockMillis)
                .setShowWhen(true)
                .addAction(
                    0,
                    context.getString(R.string.notification_action_pause),
                    pausePendingIntent
                )
                .addAction(
                    0,
                    context.getString(R.string.notification_action_reset),
                    resetPendingIntent
                )
        } else {
            // PAUSED: Pin the paused MM:SS time in the status-bar Live Alert chip via setShortCriticalText
            val text = if (isFocus) {
                context.getString(R.string.notification_live_focus_paused, formattedTime)
            } else {
                context.getString(R.string.notification_live_break_paused, formattedTime)
            }

            val resumePendingIntent = createActionPendingIntent(
                action = NotificationConstants.ACTION_RESUME_SESSION,
                requestCode = NotificationConstants.REQUEST_CODE_RESUME_SESSION,
                notificationId = NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION
            )

            builder.setContentText(text)
                .setShortCriticalText(formattedTime)
                .setUsesChronometer(false)
                .setShowWhen(false)
                .addAction(
                    0,
                    context.getString(R.string.notification_action_resume),
                    resumePendingIntent
                )
                .addAction(
                    0,
                    context.getString(R.string.notification_action_reset),
                    resetPendingIntent
                )
        }

        return builder.build()
    }

    private fun createMainActivityPendingIntent(requestCode: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createActionPendingIntent(
        action: String,
        requestCode: Int,
        notificationId: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(NotificationConstants.EXTRA_NOTIFICATION_ID, notificationId)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
