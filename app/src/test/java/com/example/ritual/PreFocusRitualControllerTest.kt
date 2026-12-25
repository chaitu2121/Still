package com.example.ritual

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class FakeMonotonicClock(var currentMs: Long = 1000L) : MonotonicClock {
    override fun elapsedRealtime(): Long = currentMs

    fun advance(ms: Long) {
        currentMs += ms
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PreFocusRitualControllerTest {

    private lateinit var context: Context
    private lateinit var hapticEngine: BreathHapticEngine
    private lateinit var clock: FakeMonotonicClock

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        hapticEngine = BreathHapticEngine(context)
        clock = FakeMonotonicClock(1000L)
    }

    @Test
    fun `arm transitions state to ARMED without starting session`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        var sessionStarted = false
        var chimePlayed = false

        val controller = PreFocusRitualController(
            scope = testScope,
            hapticEngine = hapticEngine,
            clock = clock,
            onStartFocusSession = { sessionStarted = true },
            onPlayCompletionChime = { chimePlayed = true }
        )

        assertEquals(RitualStatePhase.IDLE, controller.state.value.phase)
        controller.arm()
        assertEquals(RitualStatePhase.ARMED, controller.state.value.phase)
        assertFalse(sessionStarted)
    }

    @Test
    fun `skip immediately starts focus session without penalty`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        var sessionStarted = false

        val controller = PreFocusRitualController(
            scope = testScope,
            hapticEngine = hapticEngine,
            clock = clock,
            onStartFocusSession = { sessionStarted = true },
            onPlayCompletionChime = {}
        )

        controller.arm()
        controller.skip()

        assertTrue(sessionStarted)
        assertEquals(RitualStatePhase.IDLE, controller.state.value.phase)
    }

    @Test
    fun `touch down triggers breathing cycles and completion starts session`() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val testScope = TestScope(testDispatcher)

        var sessionStarted = false
        var chimePlayed = false

        val fastConfig = BreathPatternConfig(
            inhaleDurationMs = 100L,
            holdDurationMs = 100L,
            exhaleDurationMs = 100L,
            targetCycles = 3
        )
        val engine = BreathPhaseEngine(fastConfig)

        val controller = PreFocusRitualController(
            scope = testScope,
            hapticEngine = hapticEngine,
            clock = clock,
            engine = engine,
            onStartFocusSession = { sessionStarted = true },
            onPlayCompletionChime = { chimePlayed = true }
        )

        controller.arm()
        controller.onTouchDown()

        assertEquals(RitualStatePhase.INHALE, controller.state.value.phase)
        assertEquals(0, controller.state.value.currentCycle)

        // Advance past 1st cycle (300ms) + 2nd cycle (300ms) + 3rd cycle (300ms) = 900ms + settling delay (350ms)
        clock.advance(950L)
        testScope.advanceTimeBy(1500L)

        assertTrue("Session must be started after all cycles complete", sessionStarted)
        assertTrue("Completion chime should have played", chimePlayed)
    }
}
