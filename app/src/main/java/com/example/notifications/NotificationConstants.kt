package com.example.notifications

object NotificationConstants {
    // Channel IDs
    const val CHANNEL_ID_FOCUS_SESSIONS = "still_channel_focus_sessions"
    const val CHANNEL_ID_BREAKS = "still_channel_breaks"
    const val CHANNEL_ID_REMINDERS = "still_channel_reminders"

    // Stable Notification IDs
    const val NOTIFICATION_ID_ACTIVE_SESSION = 1000
    const val NOTIFICATION_ID_FOCUS_COMPLETE = 1001
    const val NOTIFICATION_ID_BREAK_COMPLETE = 1002
    const val NOTIFICATION_ID_REMINDER = 2001

    // PendingIntent / Action Constants
    const val ACTION_PAUSE_SESSION = "com.example.notifications.ACTION_PAUSE_SESSION"
    const val ACTION_RESUME_SESSION = "com.example.notifications.ACTION_RESUME_SESSION"
    const val ACTION_RESET_SESSION = "com.example.notifications.ACTION_RESET_SESSION"
    const val ACTION_START_BREAK = "com.example.notifications.ACTION_START_BREAK"
    const val ACTION_START_FOCUS = "com.example.notifications.ACTION_START_FOCUS"
    const val ACTION_DISMISS = "com.example.notifications.ACTION_DISMISS"
    const val ACTION_SESSION_COMPLETE_ALARM = "com.example.notifications.ACTION_SESSION_COMPLETE_ALARM"
    const val ACTION_DAILY_REMINDER_ALARM = "com.example.notifications.ACTION_DAILY_REMINDER_ALARM"

    // Intent Extra Keys
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_SESSION_MODE = "extra_session_mode"
    const val EXTRA_SESSION_COMPLETION_TIMESTAMP = "extra_session_completion_timestamp"

    // Request Codes
    const val REQUEST_CODE_MAIN_ACTIVITY = 3001
    const val REQUEST_CODE_START_BREAK = 3002
    const val REQUEST_CODE_START_FOCUS = 3003
    const val REQUEST_CODE_DISMISS = 3004
    const val REQUEST_CODE_SESSION_ALARM = 3005
    const val REQUEST_CODE_REMINDER_ALARM = 3006
    const val REQUEST_CODE_PAUSE_SESSION = 3007
    const val REQUEST_CODE_RESUME_SESSION = 3008
    const val REQUEST_CODE_RESET_SESSION = 3009
}
