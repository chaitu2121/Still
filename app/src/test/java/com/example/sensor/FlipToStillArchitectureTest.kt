package com.example.sensor

import com.example.audio.ZenAudioEngine
import com.example.data.PomodoroSettings
import com.example.haptics.StillHapticEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class FakeOrientationSensorSource(
    var available: Boolean = true,
    var typeName: String = "Test Fake Sensor"
) : OrientationSensorSource {
    val readingsFlow = MutableSharedFlow<RawSensorReading>(replay = 1, extraBufferCapacity = 64)

    override fun isAvailable(): Boolean = available
    override fun sensorTypeName(): String = typeName
    override fun observeReadings(): Flow<RawSensorReading> = readingsFlow

    fun emitReading(x: Float, y: Float, z: Float, isNear: Boolean = false) {
        readingsFlow.tryEmit(
            RawSensorReading(
                x = x,
                y = y,
                z = z,
                isNear = isNear,
                sensorType = typeName
            )
        )
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FlipToStillArchitectureTest {

    @Test
    fun orientationEngine_requiresQualificationBeforeConfirmation() = runTest {
        val fakeSource = FakeOrientationSensorSource()
        val engine = OrientationEngine(fakeSource, this)

        val emittedEvents = mutableListOf<SemanticOrientationEvent>()
        backgroundScope.launch {
            engine.events.collect { emittedEvents.add(it) }
        }

        engine.start()
        testScheduler.runCurrent()

        // 1. Send Face-Down reading (z = -9.8f)
        fakeSource.emitReading(0f, 0f, -9.8f)
        testScheduler.runCurrent()
        testScheduler.advanceTimeBy(100)

        // At 100ms, event should not be confirmed yet (needs 450ms)
        assertEquals(0, emittedEvents.size)

        // Advance to 500ms
        testScheduler.advanceTimeBy(400)
        testScheduler.runCurrent()
        assertEquals(1, emittedEvents.size)
        assertTrue(emittedEvents.first() is SemanticOrientationEvent.FaceDownConfirmed)

        engine.stop()
    }

    @Test
    fun orientationEngine_rejectsUncertainTiltedOrientations() = runTest {
        val fakeSource = FakeOrientationSensorSource()
        val engine = OrientationEngine(fakeSource, this)

        val emittedEvents = mutableListOf<SemanticOrientationEvent>()
        backgroundScope.launch {
            engine.events.collect { emittedEvents.add(it) }
        }

        engine.start()
        testScheduler.runCurrent()

        // Send sideways orientation: x=8.0f, y=0.0f, z=2.0f
        fakeSource.emitReading(8.0f, 0f, 2.0f)
        testScheduler.runCurrent()
        testScheduler.advanceTimeBy(600)
        testScheduler.runCurrent()

        // Should remain in UNCERTAIN and emit NO face confirmed events
        assertEquals(0, emittedEvents.size)

        engine.stop()
    }

    @Test
    fun coordinator_controlsAuthoritativeTimerCorrectly() = runTest {
        val fakeSource = FakeOrientationSensorSource()
        val engine = OrientationEngine(fakeSource, this)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val haptics = StillHapticEngine(context)
        val audio = ZenAudioEngine(this)

        var timerStartedCount = 0
        var timerPausedCount = 0
        var resistedCount = 0
        var pickupCount = 0

        val coordinator = FlipToStillCoordinator(
            orientationEngine = engine,
            hapticEngine = haptics,
            audioEngine = audio,
            scope = this,
            onStartTimer = { timerStartedCount++ },
            onPauseTimer = { timerPausedCount++ },
            onIncrementResistedInterruption = { resistedCount++ },
            onIncrementPickup = { pickupCount++ }
        )

        coordinator.updateSettings(
            PomodoroSettings(
                flipToStillEnabled = true,
                gracePeriodSeconds = 10
            )
        )
        coordinator.onTimerContextChanged(inFocusMode = true, running = false)
        testScheduler.runCurrent()

        // 1. Phone is face-down
        fakeSource.emitReading(0f, 0f, -9.8f)
        testScheduler.runCurrent()
        testScheduler.advanceTimeBy(500)
        testScheduler.runCurrent()

        assertEquals(1, timerStartedCount)
        assertEquals(FlipToStillState.STILL_ACTIVE, coordinator.coordinatorState.value)

        // 2. Phone is lifted face-up (enters grace window)
        coordinator.onTimerContextChanged(inFocusMode = true, running = true)
        fakeSource.emitReading(0f, 0f, 9.8f)
        testScheduler.runCurrent()
        testScheduler.advanceTimeBy(350)
        testScheduler.runCurrent()

        assertEquals(FlipToStillState.GRACE_WINDOW, coordinator.coordinatorState.value)

        // 3. User flips phone back face-down during grace window (resisted interruption!)
        fakeSource.emitReading(0f, 0f, -9.8f)
        testScheduler.runCurrent()
        testScheduler.advanceTimeBy(500)
        testScheduler.runCurrent()

        assertEquals(1, resistedCount)
        assertEquals(FlipToStillState.STILL_ACTIVE, coordinator.coordinatorState.value)
        assertEquals(0, timerPausedCount) // Timer was never paused

        coordinator.release()
    }
}
