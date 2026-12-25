package com.example.sensor

import android.util.Log
import com.example.audio.ZenAudioEngine
import com.example.data.PomodoroSettings
import com.example.haptics.StillHapticEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class FlipToStillState {
    DISABLED,
    IDLE,
    WAITING_FOR_FACE_DOWN,
    STILL_ACTIVE,
    GRACE_WINDOW,
    RETURN_DETECTED,
    PAUSED_INTENTIONALLY,
    COMPLETED,
    SENSOR_UNAVAILABLE
}

data class CoordinatorDiagnostics(
    val state: FlipToStillState = FlipToStillState.IDLE,
    val lastSemanticEvent: String = "None",
    val lastTimerCommand: String = "None",
    val lastHapticEvent: String = "None",
    val lastSoundEvent: String = "None",
    val resistedInterruptions: Int = 0,
    val pickups: Int = 0,
    val graceSecondsRemaining: Int = 0
)

/**
 * Single Coordinator orchestrating:
 * Hardware Orientation Engine <--> Authoritative Timer Engine <--> Haptic / Audio Engine.
 */
class FlipToStillCoordinator(
    private val orientationEngine: OrientationEngine,
    private val hapticEngine: StillHapticEngine,
    private val audioEngine: ZenAudioEngine,
    private val scope: CoroutineScope,
    private val onStartTimer: () -> Unit,
    private val onPauseTimer: () -> Unit,
    private val onIncrementResistedInterruption: () -> Unit,
    private val onIncrementPickup: () -> Unit
) {

    private val _coordinatorState = MutableStateFlow(FlipToStillState.IDLE)
    val coordinatorState: StateFlow<FlipToStillState> = _coordinatorState.asStateFlow()

    private val _diagnostics = MutableStateFlow(CoordinatorDiagnostics())
    val diagnostics: StateFlow<CoordinatorDiagnostics> = _diagnostics.asStateFlow()

    private var orientationJob: Job? = null
    private var graceJob: Job? = null
    private var currentSettings = PomodoroSettings()
    private var isFocusMode = true
    private var isTimerRunning = false

    fun updateSettings(settings: PomodoroSettings) {
        currentSettings = settings
        evaluateMonitoring()
    }

    fun onTimerContextChanged(inFocusMode: Boolean, running: Boolean) {
        isFocusMode = inFocusMode
        isTimerRunning = running
        evaluateMonitoring()
    }

    private fun evaluateMonitoring() {
        if (!currentSettings.flipToStillEnabled) {
            transitionTo(FlipToStillState.DISABLED)
            stopOrientationMonitoring()
            return
        }

        if (!orientationEngine.isAvailable()) {
            transitionTo(FlipToStillState.SENSOR_UNAVAILABLE)
            stopOrientationMonitoring()
            return
        }

        if (!isFocusMode) {
            transitionTo(FlipToStillState.IDLE)
            stopOrientationMonitoring()
            return
        }

        // Feature is enabled and we are in Focus mode -> ensure orientation engine is active
        startOrientationMonitoring()
        if (isTimerRunning) {
            if (_coordinatorState.value != FlipToStillState.GRACE_WINDOW) {
                transitionTo(FlipToStillState.STILL_ACTIVE)
            }
        } else {
            if (_coordinatorState.value != FlipToStillState.PAUSED_INTENTIONALLY &&
                _coordinatorState.value != FlipToStillState.GRACE_WINDOW
            ) {
                transitionTo(FlipToStillState.WAITING_FOR_FACE_DOWN)
            }
        }
    }

    private fun startOrientationMonitoring() {
        if (orientationJob != null && orientationJob?.isActive == true) return
        orientationEngine.start()

        orientationJob = scope.launch {
            orientationEngine.events.collect { event ->
                handleSemanticEvent(event)
            }
        }
    }

    private fun stopOrientationMonitoring() {
        cancelGracePeriod()
        orientationJob?.cancel()
        orientationJob = null
        orientationEngine.stop()
    }

    private fun handleSemanticEvent(event: SemanticOrientationEvent) {
        if (!currentSettings.flipToStillEnabled || !isFocusMode) return

        when (event) {
            is SemanticOrientationEvent.FaceDownConfirmed -> {
                Log.d("FlipToStill", "[FlipToStill] Event = FACE_DOWN_CONFIRMED in state=${_coordinatorState.value}")
                _diagnostics.value = _diagnostics.value.copy(lastSemanticEvent = "FACE_DOWN_CONFIRMED")

                when (_coordinatorState.value) {
                    FlipToStillState.GRACE_WINDOW -> {
                        // User returned to stillness during grace period!
                        cancelGracePeriod()
                        onIncrementResistedInterruption()
                        transitionTo(FlipToStillState.STILL_ACTIVE)
                        dispatchHapticAndSound(isStart = true)
                        if (!isTimerRunning) {
                            dispatchTimerCommand("RESUME", onStartTimer)
                        }
                    }

                    FlipToStillState.WAITING_FOR_FACE_DOWN,
                    FlipToStillState.IDLE,
                    FlipToStillState.RETURN_DETECTED,
                    FlipToStillState.PAUSED_INTENTIONALLY -> {
                        // Start/Resume focus
                        cancelGracePeriod()
                        transitionTo(FlipToStillState.STILL_ACTIVE)
                        dispatchHapticAndSound(isStart = true)
                        if (!isTimerRunning) {
                            dispatchTimerCommand("START/RESUME", onStartTimer)
                        }
                    }

                    FlipToStillState.STILL_ACTIVE -> {
                        // Idempotent: already in still active state
                        if (!isTimerRunning) {
                            dispatchTimerCommand("RESUME", onStartTimer)
                        }
                    }

                    else -> {}
                }
            }

            is SemanticOrientationEvent.FaceUpConfirmed -> {
                Log.d("FlipToStill", "[FlipToStill] Event = FACE_UP_CONFIRMED in state=${_coordinatorState.value}")
                _diagnostics.value = _diagnostics.value.copy(lastSemanticEvent = "FACE_UP_CONFIRMED")

                if (_coordinatorState.value == FlipToStillState.STILL_ACTIVE || isTimerRunning) {
                    // Start Grace Window
                    startGracePeriod()
                }
            }

            is SemanticOrientationEvent.OrientationUncertain -> {
                _diagnostics.value = _diagnostics.value.copy(lastSemanticEvent = "ORIENTATION_UNCERTAIN")
            }
        }
    }

    private fun startGracePeriod() {
        graceJob?.cancel()
        val graceSeconds = currentSettings.gracePeriodSeconds.coerceIn(5, 30)
        transitionTo(FlipToStillState.GRACE_WINDOW)

        // Haptic feedback for lift
        hapticEngine.performReturnConfirmed(currentSettings.hapticsEnabled)
        _diagnostics.value = _diagnostics.value.copy(
            lastHapticEvent = "RETURN_CONFIRMED",
            graceSecondsRemaining = graceSeconds
        )

        graceJob = scope.launch {
            var remaining = graceSeconds
            while (remaining > 0 && _coordinatorState.value == FlipToStillState.GRACE_WINDOW) {
                delay(1000)
                remaining--
                if (_coordinatorState.value != FlipToStillState.GRACE_WINDOW) break
                _diagnostics.value = _diagnostics.value.copy(graceSecondsRemaining = remaining)
            }

            if (_coordinatorState.value == FlipToStillState.GRACE_WINDOW) {
                // Grace window expired without returning to face-down
                Log.d("FlipToStill", "[FlipToStill] Grace window expired -> Pausing timer")
                onIncrementPickup()
                transitionTo(FlipToStillState.RETURN_DETECTED)
                dispatchTimerCommand("PAUSE", onPauseTimer)
            }
        }
    }

    fun takeIntentionalBreak() {
        cancelGracePeriod()
        transitionTo(FlipToStillState.PAUSED_INTENTIONALLY)
        hapticEngine.performSoftClick(currentSettings.hapticsEnabled)
        audioEngine.playIntentionalPauseCue(currentSettings.flipSoundSignalsEnabled && currentSettings.soundEnabled)
        _diagnostics.value = _diagnostics.value.copy(
            lastHapticEvent = "SOFT_CLICK",
            lastSoundEvent = "INTENTIONAL_PAUSE"
        )
        dispatchTimerCommand("PAUSE_INTENTIONAL", onPauseTimer)
    }

    fun resumeFromGraceManually() {
        cancelGracePeriod()
        transitionTo(FlipToStillState.STILL_ACTIVE)
        dispatchHapticAndSound(isStart = true)
        if (!isTimerRunning) {
            dispatchTimerCommand("RESUME_MANUAL", onStartTimer)
        }
    }

    fun onSessionCompleted() {
        cancelGracePeriod()
        transitionTo(FlipToStillState.COMPLETED)
        hapticEngine.performSessionComplete(currentSettings.hapticsEnabled)
        audioEngine.playSessionCompleteChime(currentSettings.soundEnabled)
        _diagnostics.value = _diagnostics.value.copy(
            lastHapticEvent = "SESSION_COMPLETE",
            lastSoundEvent = "SESSION_COMPLETE"
        )
    }

    private fun cancelGracePeriod() {
        graceJob?.cancel()
        graceJob = null
        _diagnostics.value = _diagnostics.value.copy(graceSecondsRemaining = 0)
    }

    private fun dispatchTimerCommand(command: String, action: () -> Unit) {
        Log.d("FlipToStill", "[FlipToStill] Timer command = $command")
        _diagnostics.value = _diagnostics.value.copy(lastTimerCommand = command)
        action()
    }

    private fun dispatchHapticAndSound(isStart: Boolean) {
        if (isStart) {
            hapticEngine.performFlipConfirmed(currentSettings.hapticsEnabled)
            audioEngine.playFocusStartCue(currentSettings.flipSoundSignalsEnabled && currentSettings.soundEnabled)
            _diagnostics.value = _diagnostics.value.copy(
                lastHapticEvent = "FLIP_CONFIRMED",
                lastSoundEvent = "FOCUS_START_CUE"
            )
        }
    }

    private fun transitionTo(newState: FlipToStillState) {
        if (_coordinatorState.value == newState) return
        Log.d("FlipToStill", "[FlipToStill] State transition: ${_coordinatorState.value} -> $newState")
        _coordinatorState.value = newState
        _diagnostics.value = _diagnostics.value.copy(state = newState)
    }

    fun release() {
        stopOrientationMonitoring()
    }
}
