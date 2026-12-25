package com.example.ritual

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Authoritative lifecycle controller for the Pre-Focus Breath Ritual.
 *
 * Implements Rule #2 (Single Source of Truth) from Master Specification:
 * - One authoritative pre-focus ritual state machine.
 * - Monotonically advances breath timeline across Inhale (4s), Hold (4s), Exhale (6s) x 3 cycles = 42s.
 * - Drives visual progress, haptic engine, audio chime, and triggers session handoff.
 * - Prevents double-starts, handles clean skip without guilt, and safely releases resources.
 */
class PreFocusRitualController(
    private val scope: CoroutineScope,
    private val hapticEngine: BreathHapticEngine,
    private val clock: MonotonicClock = SystemMonotonicClock(),
    val engine: BreathPhaseEngine = BreathPhaseEngine(),
    private val onStartFocusSession: () -> Unit,
    private val onPlayCompletionChime: () -> Unit
) {

    private val _state = MutableStateFlow(RitualState())
    val state: StateFlow<RitualState> = _state.asStateFlow()

    private var ritualLoopJob: Job? = null
    private var isStartingSessionLock = false

    var isHapticsEnabled: Boolean = true
    var isSoundEnabled: Boolean = true

    /**
     * Arms the ritual when user initiates a focus session with Pre-Focus Ritual enabled.
     */
    fun arm() {
        if (_state.value.isArmedOrActive || isStartingSessionLock) {
            Log.d("PreFocusRitual", "Ignoring arm(): already active or locked")
            return
        }
        hapticEngine.reset()
        _state.value = RitualState(
            phase = RitualStatePhase.ARMED,
            currentCycle = 0,
            totalCycles = engine.config.targetCycles,
            phaseProgress = 0f,
            cycleProgress = 0f,
            totalProgress = 0f,
            isTouchingDot = false,
            phaseDurationMs = engine.config.inhaleDurationMs,
            lastSemanticEvent = "ARMED"
        )
        Log.d("PreFocusRitual", "Ritual ARMED: waiting for user touch on central STILL dot")
    }

    /**
     * User places thumb/finger on the central STILL dot.
     * Starts the breathing cycle if ARMED.
     */
    fun onTouchDown() {
        val currentState = _state.value
        _state.value = currentState.copy(isTouchingDot = true)

        if (currentState.phase == RitualStatePhase.ARMED) {
            beginRitual()
        }
    }

    /**
     * User lifts thumb/finger from the STILL dot.
     * Per Page 9 Section 12: User can relax hand after initiating; ritual continues smoothly.
     */
    fun onTouchUp() {
        _state.value = _state.value.copy(isTouchingDot = false)
        Log.d("PreFocusRitual", "Touch released: continuing breath ritual smoothly")
    }

    /**
     * Begins the 3-cycle breathing loop.
     */
    private fun beginRitual() {
        ritualLoopJob?.cancel()
        val startTimestamp = clock.elapsedRealtime()
        Log.d("PreFocusRitual", "Ritual STARTED at monotonic $startTimestamp (42s target)")

        Log.d("HAPTIC_DEBUG", "ritual state = INHALE")
        Log.d("HAPTIC_DEBUG", "tactile setting = $isHapticsEnabled")
        Log.d("HAPTIC_DEBUG", "BreathHapticEngine instance available = ${hapticEngine.isAvailable}")

        // Trigger initial Inhale haptic
        hapticEngine.onPhaseChanged(0, BreathPhase.INHALE, isHapticsEnabled)

        _state.value = RitualState(
            phase = RitualStatePhase.INHALE,
            currentCycle = 0,
            totalCycles = engine.config.targetCycles,
            phaseProgress = 0f,
            cycleProgress = 0f,
            totalProgress = 0f,
            isTouchingDot = true,
            ritualStartTimestamp = startTimestamp,
            phaseStartTimestamp = startTimestamp,
            phaseDurationMs = engine.config.inhaleDurationMs,
            isHapticActive = isHapticsEnabled,
            lastSemanticEvent = "CYCLE_0_INHALE_START"
        )

        ritualLoopJob = scope.launch {
            var lastPhase = BreathPhase.INHALE
            var lastCycle = 0

            while (isActive) {
                delay(25L) // ~40 updates/sec for smooth progress
                val now = clock.elapsedRealtime()
                val elapsedMs = now - startTimestamp
                val eval = engine.evaluate(elapsedMs)

                if (eval.isRitualComplete) {
                    handleRitualComplete()
                    break
                }

                // Check for semantic phase transitions
                if (eval.phase != lastPhase || eval.cycleIndex != lastCycle) {
                    lastPhase = eval.phase
                    lastCycle = eval.cycleIndex
                    Log.d("HAPTIC_DEBUG", "ritual state = ${eval.phase.name} (cycle ${eval.cycleIndex})")
                    Log.d("HAPTIC_DEBUG", "tactile setting = $isHapticsEnabled")
                    Log.d("HAPTIC_DEBUG", "BreathHapticEngine instance available = ${hapticEngine.isAvailable}")
                    hapticEngine.onPhaseChanged(eval.cycleIndex, eval.phase, isHapticsEnabled)
                }

                val currentPhaseEnum = when (eval.phase) {
                    BreathPhase.INHALE -> RitualStatePhase.INHALE
                    BreathPhase.HOLD -> RitualStatePhase.HOLD
                    BreathPhase.EXHALE -> RitualStatePhase.EXHALE
                }

                _state.value = _state.value.copy(
                    phase = currentPhaseEnum,
                    currentCycle = eval.cycleIndex,
                    totalCycles = engine.config.targetCycles,
                    phaseProgress = eval.phaseProgress,
                    cycleProgress = eval.cycleProgress,
                    totalProgress = eval.totalProgress,
                    phaseDurationMs = eval.phaseDurationMs,
                    lastSemanticEvent = "CYCLE_${eval.cycleIndex}_${eval.phase.name}"
                )
            }
        }
    }

    /**
     * Handles completion when all 3 cycles (42s) finish.
     */
    private suspend fun handleRitualComplete() {
        Log.d("PreFocusRitual", "Ritual COMPLETE: triggering completion cues and session start")
        _state.value = _state.value.copy(
            phase = RitualStatePhase.RITUAL_COMPLETE,
            phaseProgress = 1.0f,
            cycleProgress = 1.0f,
            totalProgress = 1.0f,
            lastSemanticEvent = "RITUAL_COMPLETE"
        )

        // Haptic completion event
        Log.d("HAPTIC_DEBUG", "ritual state = RITUAL_COMPLETE")
        Log.d("HAPTIC_DEBUG", "tactile setting = $isHapticsEnabled")
        Log.d("HAPTIC_DEBUG", "triggerCompletionHaptic called")
        hapticEngine.triggerCompletionHaptic(isHapticsEnabled)

        // Optional completion chime
        if (isSoundEnabled) {
            onPlayCompletionChime()
        }

        // Brief settling delay before transitioning to active timer
        delay(350L)

        handOffToSession()
    }

    /**
     * Skip without guilt: user bypasses ritual immediately and begins focus.
     */
    fun skip() {
        if (!_state.value.isArmedOrActive) return
        Log.d("PreFocusRitual", "Ritual SKIPPED by user: starting session immediately")
        cleanup()
        _state.value = _state.value.copy(
            phase = RitualStatePhase.CANCELLED,
            lastSemanticEvent = "SKIPPED_BY_USER"
        )
        handOffToSession()
    }

    /**
     * Cancels the ritual without starting a session (e.g. app backgrounded or back pressed).
     */
    fun cancel() {
        if (!_state.value.isArmedOrActive) return
        Log.d("PreFocusRitual", "Ritual CANCELLED")
        cleanup()
        _state.value = RitualState(
            phase = RitualStatePhase.IDLE,
            lastSemanticEvent = "CANCELLED"
        )
    }

    /**
     * Hands off authoritative control to the Pomodoro timer engine.
     */
    private fun handOffToSession() {
        if (isStartingSessionLock) return
        isStartingSessionLock = true
        _state.value = _state.value.copy(phase = RitualStatePhase.STARTING_SESSION)
        try {
            onStartFocusSession()
        } finally {
            cleanup()
            _state.value = RitualState(phase = RitualStatePhase.IDLE)
            isStartingSessionLock = false
        }
    }

    private fun cleanup() {
        ritualLoopJob?.cancel()
        ritualLoopJob = null
        hapticEngine.cancel()
    }

    fun reset() {
        cleanup()
        hapticEngine.reset()
        isStartingSessionLock = false
        _state.value = RitualState(phase = RitualStatePhase.IDLE)
    }
}
