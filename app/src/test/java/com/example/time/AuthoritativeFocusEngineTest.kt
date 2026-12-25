package com.example.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class FakeMonotonicClock(
    private var currentElapsed: Long = 0L,
    private var currentWallClock: Long = 1_700_000_000_000L
) : MonotonicClock {
    override fun elapsedRealtimeMillis(): Long = currentElapsed
    override fun wallClockMillis(): Long = currentWallClock

    fun advanceTimeBy(millis: Long) {
        currentElapsed += millis
        currentWallClock += millis
    }

    fun setElapsed(millis: Long) {
        currentElapsed = millis
    }

    fun setWallClock(millis: Long) {
        currentWallClock = millis
    }
}

class InMemorySessionPersistence : FocusSessionPersistence {
    private var storedSession: FocusSessionSnapshot? = null
    override fun saveSession(session: FocusSessionSnapshot) {
        storedSession = session
    }
    override fun loadSession(clock: MonotonicClock): FocusSessionSnapshot? = storedSession
    override fun clearSession() {
        storedSession = null
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthoritativeFocusEngineTest {

    private lateinit var fakeClock: FakeMonotonicClock
    private lateinit var engine: AuthoritativeFocusEngine

    @Before
    fun setup() {
        fakeClock = FakeMonotonicClock(currentElapsed = 10_000L, currentWallClock = 1_700_000_000_000L)
        engine = AuthoritativeFocusEngine(clock = fakeClock, persistence = null)
    }

    @Test
    fun testRealLifeScenario_fiveMinutesBackground_preservesExactRealTime() {
        // Spec Part R & S:
        // Start 25:00
        val snapshot0 = engine.reset(25 * 60 * 1000L)
        assertEquals(25 * 60, snapshot0.remainingSeconds)

        engine.startOrResume()

        // 1 minute (60,000 ms) passes while UI is NOT rendering (e.g. app backgrounded)
        fakeClock.advanceTimeBy(60_000L)
        val snapshot1 = engine.getSnapshot()
        assertEquals(24 * 60, snapshot1.remainingSeconds)
        assertEquals(1 * 60, snapshot1.elapsedSeconds)

        // 4 more minutes (240,000 ms) pass in real life (Total 5 minutes = 300,000 ms)
        fakeClock.advanceTimeBy(240_000L)
        val snapshot5 = engine.getSnapshot()

        // MUST be approximately 20 minutes remaining!
        // NOT 24 minutes, NOT 25 minutes!
        assertEquals(20 * 60, snapshot5.remainingSeconds)
        assertEquals(5 * 60, snapshot5.elapsedSeconds)
        assertEquals(SessionState.RUNNING, snapshot5.state)
        assertFalse(snapshot5.isCompleted)
    }

    @Test
    fun testPauseResumeModel_pausedTimeDoesNotReduceFocusTime() {
        // Spec Part F & G & AA:
        // duration = 25 min, start
        engine.reset(25 * 60 * 1000L)
        engine.startOrResume()

        // Advance 5 minutes (300,000 ms) -> remaining = 20:00
        fakeClock.advanceTimeBy(300_000L)
        assertEquals(20 * 60, engine.getSnapshot().remainingSeconds)

        // PAUSE
        engine.pause()
        assertEquals(SessionState.PAUSED, engine.getSnapshot().state)

        // User waits 10 real minutes (600,000 ms) while paused
        fakeClock.advanceTimeBy(600_000L)

        // Must still be 20:00 remaining!
        val snapshotPaused = engine.getSnapshot()
        assertEquals(20 * 60, snapshotPaused.remainingSeconds)
        assertEquals(5 * 60, snapshotPaused.elapsedSeconds)
        assertEquals(SessionState.PAUSED, snapshotPaused.state)

        // RESUME
        engine.startOrResume()
        assertEquals(SessionState.RUNNING, engine.getSnapshot().state)

        // Clock advances 1 minute (60,000 ms)
        fakeClock.advanceTimeBy(60_000L)

        // Remaining must now be 19:00!
        val snapshotResumed = engine.getSnapshot()
        assertEquals(19 * 60, snapshotResumed.remainingSeconds)
        assertEquals(6 * 60, snapshotResumed.elapsedSeconds)
    }

    @Test
    fun testBoundaryConditions_oneMsBefore_exact_oneMsAfter() {
        val durationMs = 60_000L // 1 minute
        engine.reset(durationMs)
        engine.startOrResume()

        // Advance to 1 ms before boundary (59,999 ms)
        fakeClock.advanceTimeBy(59_999L)
        val beforeSnapshot = engine.getSnapshot()
        assertEquals(1L, beforeSnapshot.calculatedRemainingMillis)
        assertFalse(beforeSnapshot.isCompleted)
        assertEquals(SessionState.RUNNING, beforeSnapshot.state)

        // Advance exactly 1 ms to reach 60,000 ms boundary
        fakeClock.advanceTimeBy(1L)
        val exactSnapshot = engine.getSnapshot()
        assertEquals(0L, exactSnapshot.calculatedRemainingMillis)
        assertTrue(exactSnapshot.isCompleted)
        assertEquals(SessionState.COMPLETED, exactSnapshot.state)

        // Advance 1 ms after boundary (60,001 ms)
        fakeClock.advanceTimeBy(1L)
        val afterSnapshot = engine.getSnapshot()
        assertEquals(0L, afterSnapshot.calculatedRemainingMillis) // Never negative!
        assertTrue(afterSnapshot.isCompleted)
        assertEquals(SessionState.COMPLETED, afterSnapshot.state)
    }

    @Test
    fun testActionIdempotency_duplicateStartAndPause_noDuplicateMutations() {
        engine.reset(25 * 60 * 1000L)

        // Duplicate start
        val start1 = engine.startOrResume()
        val start2 = engine.startOrResume()
        assertEquals(start1.sessionId, start2.sessionId)
        assertEquals(SessionState.RUNNING, start2.state)

        fakeClock.advanceTimeBy(10_000L)

        // Duplicate pause
        val pause1 = engine.pause()
        val pause2 = engine.pause()
        assertEquals(pause1.accumulatedActiveMillis, pause2.accumulatedActiveMillis)
        assertEquals(SessionState.PAUSED, pause2.state)
    }

    @Test
    fun testProcessDeathAndRestoration_restoresExactProgressWithoutLosingTime() {
        val persistence = InMemorySessionPersistence()
        val engine1 = AuthoritativeFocusEngine(clock = fakeClock, persistence = persistence)

        engine1.reset(25 * 60 * 1000L)
        engine1.startOrResume()

        // 3 minutes pass
        fakeClock.advanceTimeBy(3 * 60 * 1000L)

        // Process killed and reconstructed
        val engine2 = AuthoritativeFocusEngine(clock = fakeClock, persistence = persistence)
        val restoredSnapshot = engine2.getSnapshot()

        // 3 minutes elapsed, 22 minutes remaining!
        assertEquals(22 * 60, restoredSnapshot.remainingSeconds)
        assertEquals(3 * 60, restoredSnapshot.elapsedSeconds)
        assertEquals(SessionState.RUNNING, restoredSnapshot.state)

        // Another 2 minutes pass in new process
        fakeClock.advanceTimeBy(2 * 60 * 1000L)
        val snapshotAfter2Min = engine2.getSnapshot()
        assertEquals(20 * 60, snapshotAfter2Min.remainingSeconds)
        assertEquals(5 * 60, snapshotAfter2Min.elapsedSeconds)
    }

    @Test
    fun testRebootRecovery_recoversToPausedStateSafely() {
        val persistence = InMemorySessionPersistence()
        val engine1 = AuthoritativeFocusEngine(clock = fakeClock, persistence = persistence)

        engine1.reset(25 * 60 * 1000L)
        engine1.startOrResume()

        // 4 minutes pass, then device reboots
        fakeClock.advanceTimeBy(4 * 60 * 1000L)
        engine1.pause() // 4 min active accumulated

        // Simulate reboot: elapsedRealtime resets back to small number (e.g. 1,000 ms)
        fakeClock.setElapsed(1_000L)

        val engineAfterReboot = AuthoritativeFocusEngine(clock = fakeClock, persistence = persistence)
        val snapshotReboot = engineAfterReboot.getSnapshot()

        // Reboots safely to PAUSED, preserving 4 min active elapsed and 21 min remaining
        assertEquals(SessionState.PAUSED, snapshotReboot.state)
        assertEquals(21 * 60, snapshotReboot.remainingSeconds)
        assertEquals(4 * 60, snapshotReboot.elapsedSeconds)
    }
}
