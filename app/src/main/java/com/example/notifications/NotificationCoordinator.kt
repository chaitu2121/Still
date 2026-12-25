package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.example.data.AppDatabase
import com.example.data.PomodoroPreferences
import com.example.data.SessionEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

sealed interface SessionActionEvent {
    data object StartBreakRequested : SessionActionEvent
    data object StartFocusRequested : SessionActionEvent
    data object PauseSessionRequested : SessionActionEvent
    data object ResumeSessionRequested : SessionActionEvent
    data object ResetSessionRequested : SessionActionEvent
    data class SessionCompletedInBackground(val mode: String) : SessionActionEvent
}

class NotificationCoordinator private constructor(private val context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val notificationManagerCompat = NotificationManagerCompat.from(context)
    val channelManager = NotificationChannelManager(context)
    val permissionManager = NotificationPermissionManager(context)
    val builder = NotificationBuilder(context)
    val scheduler = NotificationScheduler(context)
    private val preferences = PomodoroPreferences(context)
    private val database = AppDatabase.getDatabase(context)

    val liveAlertManager = StillLiveAlertManager(context)

    private val _sessionActionEvents = MutableSharedFlow<SessionActionEvent>(extraBufferCapacity = 8)
    val sessionActionEvents: SharedFlow<SessionActionEvent> = _sessionActionEvents.asSharedFlow()

    @Volatile
    var isAppInForeground: Boolean = false

    private var lastHandledSessionKey: String? = null
    private var lastHandledTimestamp: Long = 0L

    init {
        channelManager.createNotificationChannels()
    }

    /**
     * Initializes reminder schedule based on saved preferences.
     */
    fun syncReminderSchedule() {
        val settings = preferences.settings.value
        if (settings.notificationsEnabled && settings.reminderNotificationEnabled) {
            scheduler.scheduleDailyReminder(settings.reminderHour, settings.reminderMinute)
        } else {
            scheduler.cancelDailyReminder()
        }
    }

    /**
     * Called when a new focus or break session begins.
     */
    fun onSessionStarted(mode: String, durationSeconds: Int) {
        // Clear any old session completion notifications
        dismissAllSessionNotifications()

        // Schedule background completion alarm as a fallback if app is suspended/killed
        val targetEndTime = System.currentTimeMillis() + (durationSeconds * 1000L)
        scheduler.scheduleSessionAlarm(targetEndTime, mode)
        Log.d("NotificationCoord", "Session started: mode=$mode, targetEndTime=$targetEndTime")
    }

    /**
     * Called when timer is paused or manually reset.
     */
    fun onSessionPausedOrReset() {
        scheduler.cancelSessionAlarm()
        Log.d("NotificationCoord", "Session paused/reset: cancelled alarm")
    }

    /**
     * Called when a session completes from the in-app foreground timer.
     */
    fun onSessionCompletedForeground(
        isFocusMode: Boolean,
        taskTitle: String? = null
    ) {
        scheduler.cancelSessionAlarm()
        val now = System.currentTimeMillis()
        lastHandledTimestamp = now

        val settings = preferences.settings.value
        if (!settings.notificationsEnabled) return

        // If the user is actively viewing the foreground UI, we do not spam a heads-up banner,
        // but if the app is backgrounded or screen locked, post the notification.
        if (!isAppInForeground) {
            if (isFocusMode && settings.focusNotificationEnabled) {
                postFocusCompleteNotification(taskTitle)
            } else if (!isFocusMode && settings.breakNotificationEnabled) {
                postBreakCompleteNotification()
            }
        }
    }

    /**
     * Called when a session completes via AlarmManager in the background.
     */
    fun onSessionCompletedBackground(
        mode: String,
        targetTimestamp: Long
    ) {
        val now = System.currentTimeMillis()
        val sessionKey = "${mode}_$targetTimestamp"

        // Strict idempotency check to prevent duplicate handling
        if (lastHandledSessionKey == sessionKey || (now - lastHandledTimestamp) < 3000L) {
            Log.d("NotificationCoord", "Ignoring duplicate background completion for $sessionKey")
            return
        }

        lastHandledSessionKey = sessionKey
        lastHandledTimestamp = now
        preferences.setLastHandledSessionTimestamp(now)

        applicationScope.launch {
            val settings = preferences.settings.value
            val isFocus = (mode == "FOCUS")

            if (isFocus) {
                // Record completed session in Room DB
                val focusMins = settings.focusDurationMinutes
                database.sessionDao().insertSession(
                    SessionEntity(
                        sessionType = "FOCUS",
                        durationMinutes = focusMins,
                        completedAt = now,
                        wasFlipToStillUsed = settings.flipToStillEnabled
                    )
                )

                if (settings.notificationsEnabled && settings.focusNotificationEnabled) {
                    postFocusCompleteNotification(taskTitle = null)
                }
            } else {
                if (settings.notificationsEnabled && settings.breakNotificationEnabled) {
                    postBreakCompleteNotification()
                }
            }

            _sessionActionEvents.tryEmit(SessionActionEvent.SessionCompletedInBackground(mode))
        }
    }

    /**
     * Posts the Focus Complete notification.
     */
    fun postFocusCompleteNotification(taskTitle: String? = null) {
        if (!permissionManager.areNotificationsFullyActive()) return
        if (!channelManager.isChannelEnabled(NotificationConstants.CHANNEL_ID_FOCUS_SESSIONS)) return

        try {
            val notification = builder.buildFocusCompleteNotification(taskTitle)
            notificationManagerCompat.notify(
                NotificationConstants.NOTIFICATION_ID_FOCUS_COMPLETE,
                notification
            )
            Log.d("NotificationCoord", "Posted Focus Complete Notification")
        } catch (e: SecurityException) {
            Log.e("NotificationCoord", "Permission missing for notification", e)
        }
    }

    /**
     * Posts the Break Complete notification.
     */
    fun postBreakCompleteNotification() {
        if (!permissionManager.areNotificationsFullyActive()) return
        if (!channelManager.isChannelEnabled(NotificationConstants.CHANNEL_ID_BREAKS)) return

        try {
            val notification = builder.buildBreakCompleteNotification()
            notificationManagerCompat.notify(
                NotificationConstants.NOTIFICATION_ID_BREAK_COMPLETE,
                notification
            )
            Log.d("NotificationCoord", "Posted Break Complete Notification")
        } catch (e: SecurityException) {
            Log.e("NotificationCoord", "Permission missing for notification", e)
        }
    }

    /**
     * Posts the Daily Focus Reminder notification.
     */
    fun postDailyReminderNotification() {
        val settings = preferences.settings.value
        if (!settings.notificationsEnabled || !settings.reminderNotificationEnabled) return
        if (!permissionManager.areNotificationsFullyActive()) return
        if (!channelManager.isChannelEnabled(NotificationConstants.CHANNEL_ID_REMINDERS)) return

        try {
            val notification = builder.buildDailyReminderNotification()
            notificationManagerCompat.notify(
                NotificationConstants.NOTIFICATION_ID_REMINDER,
                notification
            )
            Log.d("NotificationCoord", "Posted Daily Focus Reminder Notification")
        } catch (e: SecurityException) {
            Log.e("NotificationCoord", "Permission missing for notification", e)
        }
    }

    /**
     * Dismisses a specific notification ID.
     */
    fun dismissNotification(notificationId: Int) {
        notificationManagerCompat.cancel(notificationId)
    }

    /**
     * Dismisses all session completion notifications.
     */
    fun dismissAllSessionNotifications() {
        dismissLiveSessionNotification()
        notificationManagerCompat.cancel(NotificationConstants.NOTIFICATION_ID_FOCUS_COMPLETE)
        notificationManagerCompat.cancel(NotificationConstants.NOTIFICATION_ID_BREAK_COMPLETE)
    }

    /**
     * Builds the foreground Timer Live Update notification with ProgressStyle and dynamic timer emblem.
     */
    fun buildLiveAlertForegroundNotification(
        snapshot: com.example.time.FocusSessionSnapshot,
        taskTitle: String? = null
    ): android.app.Notification {
        val progressStyle = liveAlertManager.buildTimerProgressStyle(snapshot)
        val artwork = liveAlertManager.renderCapsuleEmblemBitmap(snapshot)
        return builder.buildLiveSessionNotification(
            snapshot = snapshot,
            taskTitle = taskTitle,
            progressStyle = progressStyle,
            capsuleArtwork = artwork
        )
    }

    /**
     * Updates or posts the live active session notification and synchronizes the
     * OPPO ColorOS Live Alert / Android 16 Timer Live Update Foreground Service.
     */
    fun updateLiveSessionNotification(
        snapshot: com.example.time.FocusSessionSnapshot,
        taskTitle: String? = null
    ) {
        val settings = preferences.settings.value
        if (!settings.notificationsEnabled) {
            dismissLiveSessionNotification()
            return
        }
        if (!permissionManager.areNotificationsFullyActive()) {
            return
        }

        if (snapshot.state != com.example.time.SessionState.RUNNING &&
            snapshot.state != com.example.time.SessionState.PAUSED
        ) {
            dismissLiveSessionNotification()
            return
        }

        try {
            val notification = buildLiveAlertForegroundNotification(snapshot, taskTitle)
            notificationManagerCompat.notify(
                NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION,
                notification
            )
            StillLiveAlertService.startOrUpdate(context, taskTitle)
            Log.d("NotificationCoord", "Updated Timer Live Alert Notification: state=${snapshot.state}, remainingMs=${snapshot.calculatedRemainingMillis}")
        } catch (e: SecurityException) {
            Log.e("NotificationCoord", "Permission missing for live notification", e)
        }
    }

    /**
     * Dismisses the live session notification and stops the Timer Live Alert service immediately.
     */
    fun dismissLiveSessionNotification() {
        StillLiveAlertService.stop(context)
        notificationManagerCompat.cancel(NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION)
    }

    /**
     * Action handler for "Pause" button from notification or Live Alert capsule.
     */
    fun handleActionPauseSession() {
        Log.d("NotificationCoord", "Received ACTION_PAUSE_SESSION from notification")
        val engine = com.example.time.AuthoritativeFocusEngine.getInstance(context)
        val pausedSnapshot = engine.pause()
        updateLiveSessionNotification(pausedSnapshot)
        _sessionActionEvents.tryEmit(SessionActionEvent.PauseSessionRequested)
    }

    /**
     * Action handler for "Resume" button from notification or Live Alert capsule.
     */
    fun handleActionResumeSession() {
        Log.d("NotificationCoord", "Received ACTION_RESUME_SESSION from notification")
        val engine = com.example.time.AuthoritativeFocusEngine.getInstance(context)
        val resumedSnapshot = engine.startOrResume()
        updateLiveSessionNotification(resumedSnapshot)
        _sessionActionEvents.tryEmit(SessionActionEvent.ResumeSessionRequested)
    }

    /**
     * Action handler for "Reset" button from notification or Live Alert capsule.
     */
    fun handleActionResetSession() {
        Log.d("NotificationCoord", "Received ACTION_RESET_SESSION from notification")
        val engine = com.example.time.AuthoritativeFocusEngine.getInstance(context)
        val current = engine.getSnapshot()
        engine.reset(current.configuredDurationMillis, current.mode)
        onSessionPausedOrReset()
        dismissLiveSessionNotification()
        _sessionActionEvents.tryEmit(SessionActionEvent.ResetSessionRequested)
    }

    /**
     * Action handler for "Start Break" button from notification.
     */
    fun handleActionStartBreak() {
        dismissNotification(NotificationConstants.NOTIFICATION_ID_FOCUS_COMPLETE)
        _sessionActionEvents.tryEmit(SessionActionEvent.StartBreakRequested)
    }

    /**
     * Action handler for "Start Focus" button from notification.
     */
    fun handleActionStartFocus() {
        dismissNotification(NotificationConstants.NOTIFICATION_ID_BREAK_COMPLETE)
        dismissNotification(NotificationConstants.NOTIFICATION_ID_REMINDER)
        _sessionActionEvents.tryEmit(SessionActionEvent.StartFocusRequested)
    }

    companion object {
        @Volatile
        private var INSTANCE: NotificationCoordinator? = null

        fun getInstance(context: Context): NotificationCoordinator {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NotificationCoordinator(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
