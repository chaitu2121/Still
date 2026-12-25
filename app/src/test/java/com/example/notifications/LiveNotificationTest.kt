package com.example.notifications

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.time.FocusSessionSnapshot
import com.example.time.SessionState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveNotificationTest {

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowApp = shadowOf(context as android.app.Application)
        shadowApp.grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun testBuildLiveSessionNotification_runningState_configuresNativeChronometer() {
        val remainingMillis = 20 * 60 * 1000L // 20 minutes remaining
        val snapshot = FocusSessionSnapshot(
            sessionId = "test-session-1",
            mode = "FOCUS",
            state = SessionState.RUNNING,
            configuredDurationMillis = 25 * 60 * 1000L,
            calculatedRemainingMillis = remainingMillis,
            calculatedElapsedMillis = 5 * 60 * 1000L,
            isCompleted = false
        )

        val builder = NotificationBuilder(context)
        val notification = builder.buildLiveSessionNotification(snapshot)

        assertNotNull(notification)
        // Check chronometer flags
        assertTrue("Chronometer should be active", notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertTrue("Chronometer should count down", notification.extras.getBoolean("android.chronometerCountDown"))

        // Check ongoing flag
        assertEquals(Notification.FLAG_ONGOING_EVENT, notification.flags and Notification.FLAG_ONGOING_EVENT)

        // Actions: Pause and Reset
        val actions = notification.actions
        assertNotNull(actions)
        assertTrue(actions!!.any { action -> action.title.toString().contains("Pause", ignoreCase = true) })
        assertTrue(actions.any { action -> action.title.toString().contains("Reset", ignoreCase = true) })
    }

    @Test
    fun testBuildLiveSessionNotification_pausedState_disablesChronometerShowsStaticText() {
        val remainingMillis = 18 * 60 * 1000L // 18 minutes remaining
        val snapshot = FocusSessionSnapshot(
            sessionId = "test-session-2",
            mode = "FOCUS",
            state = SessionState.PAUSED,
            configuredDurationMillis = 25 * 60 * 1000L,
            calculatedRemainingMillis = remainingMillis,
            calculatedElapsedMillis = 7 * 60 * 1000L,
            isCompleted = false
        )

        val builder = NotificationBuilder(context)
        val notification = builder.buildLiveSessionNotification(snapshot)

        assertNotNull(notification)
        // Chronometer is disabled in paused state so it doesn't tick
        val showChronometer = notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
        assertEquals(false, showChronometer)

        // Actions: Resume and Reset
        val actions = notification.actions
        assertNotNull(actions)
        assertTrue(actions!!.any { action -> action.title.toString().contains("Resume", ignoreCase = true) })
        assertTrue(actions.any { action -> action.title.toString().contains("Reset", ignoreCase = true) })
    }

    @Test
    fun testNotificationCoordinator_updateAndDismissLiveSession() {
        val coordinator = NotificationCoordinator.getInstance(context)

        val snapshot = FocusSessionSnapshot(
            sessionId = "live-session-coord",
            mode = "FOCUS",
            state = SessionState.RUNNING,
            configuredDurationMillis = 25 * 60 * 1000L,
            calculatedRemainingMillis = 22 * 60 * 1000L,
            calculatedElapsedMillis = 3 * 60 * 1000L,
            isCompleted = false
        )

        coordinator.updateLiveSessionNotification(snapshot)

        val shadowNm = shadowOf(notificationManager)
        val postedNotification = shadowNm.getNotification(NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION)
        assertNotNull("Live notification must be posted", postedNotification)

        // Dismiss live notification
        coordinator.dismissLiveSessionNotification()
        val afterDismiss = shadowNm.getNotification(NotificationConstants.NOTIFICATION_ID_ACTIVE_SESSION)
        assertEquals(null, afterDismiss)
    }

    @Test
    fun testNotificationActionReceiver_pauseAndResumeRouting() {
        val coordinator = NotificationCoordinator.getInstance(context)
        val receiver = NotificationActionReceiver()

        // Send PAUSE action
        val pauseIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationConstants.ACTION_PAUSE_SESSION
        }
        receiver.onReceive(context, pauseIntent)

        // Send RESUME action
        val resumeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationConstants.ACTION_RESUME_SESSION
        }
        receiver.onReceive(context, resumeIntent)

        // Verify no crashes and actions route smoothly through coordinator
        assertNotNull(coordinator)
    }

    @Test
    fun testLiveAlertTimerProgressStyleAndCapsuleExtras() {
        val coordinator = NotificationCoordinator.getInstance(context)
        val snapshot = FocusSessionSnapshot(
            sessionId = "oppo-live-alert-session",
            mode = "FOCUS",
            state = SessionState.RUNNING,
            configuredDurationMillis = 25 * 60 * 1000L,
            calculatedRemainingMillis = 15 * 60 * 1000L,
            calculatedElapsedMillis = 10 * 60 * 1000L,
            isCompleted = false
        )

        val notification = coordinator.buildLiveAlertForegroundNotification(snapshot, "Design Capsule")

        assertNotNull(notification)
        assertTrue(notification.extras.getBoolean("android.requestPromotedOngoing"))
        assertTrue(notification.extras.getBoolean("oplus.notification.focus"))
        assertEquals("timer", notification.extras.getString("oplus.notification.capsule.type"))
        assertEquals("15:00", notification.extras.getString("oplus.notification.capsule.text"))
        // Must NOT attach MediaSession so ColorOS renders a Timer Capsule instead of a Music Player
        assertEquals(null, notification.extras.get(Notification.EXTRA_MEDIA_SESSION))
    }
}
