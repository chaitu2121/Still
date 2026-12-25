package com.example.ritual

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Dedicated Hardware Tactile Engine for the Pre-Focus Breath Ritual.
 *
 * Requirements (Page 6-7, Section 5, 6, 7, 8):
 * - Communicates the SHAPE of the breathing cycle:
 *     INHALE:  tactile sensation gradually increases
 *     HOLD:    stable / minimal plateau
 *     EXHALE:  tactile sensation gradually decreases
 * - Capability-aware detection:
 *     Vibrator availability, amplitude control, primitive composition (API 30+).
 * - Perceptual quality target:
 *     Subtle, smooth, precise, low-fatigue, controlled.
 *     Never harsh, buzzy, or repetitive.
 *     If advanced continuous amplitude is not supported, uses the least intrusive
 *     perceptually convincing fallback (soft tick at phase transition).
 * - Duplication protection:
 *     Guaranteed that one semantic phase transition produces exactly one haptic event.
 */
class BreathHapticEngine(private val context: Context) {

    private val vibrator: Vibrator? = run {
        var v: Vibrator? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                v = vm?.defaultVibrator
            }
        } catch (e: Exception) {
            Log.e("HAPTIC_DEBUG", "[BreathHaptic] Error retrieving VibratorManager: ${e.message}", e)
        }
        if (v == null || !v.hasVibrator()) {
            try {
                @Suppress("DEPRECATION")
                v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } catch (e: Exception) {
                Log.e("HAPTIC_DEBUG", "[BreathHaptic] Error retrieving VIBRATOR_SERVICE: ${e.message}", e)
            }
        }
        v
    }

    val isAvailable: Boolean = vibrator?.hasVibrator() == true

    val hasAmplitudeControl: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator?.hasAmplitudeControl() == true
    } else false

    val supportsPrimitives: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null) {
        try {
            vibrator.areAllPrimitivesSupported(
                VibrationEffect.Composition.PRIMITIVE_TICK,
                VibrationEffect.Composition.PRIMITIVE_CLICK
            )
        } catch (e: Exception) {
            Log.w("HAPTIC_DEBUG", "[BreathHaptic] areAllPrimitivesSupported check failed: ${e.message}")
            false
        }
    } else false

    private var lastDispatchedPhaseKey: String? = null
    var lastTriggeredSemantic: String = "NONE"
        private set
    var lastExecutionResult: String = "Not triggered"
        private set
    var lastError: String? = null
        private set

    /**
     * Dispatches a VibrationEffect using USAGE_ALARM to prevent FuntouchOS/Android OS
     * from muting the vibration if system touch haptics are toggled off.
     */
    private fun dispatchEffect(effect: VibrationEffect, fallbackDurationMs: Long, tag: String): Boolean {
        Log.d("HAPTIC_DEBUG", "[$tag] Attempting haptic dispatch. vibrator available = $isAvailable, amplitude control = $hasAmplitudeControl")
        val vib = vibrator
        if (vib == null || !isAvailable) {
            val err = "Vibrator hardware not available on device"
            lastError = err
            lastExecutionResult = "FAILED: $err"
            Log.e("HAPTIC_DEBUG", "[$tag] FAILED: $err")
            return false
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = android.os.VibrationAttributes.Builder()
                    .setUsage(android.os.VibrationAttributes.USAGE_ALARM)
                    .build()
                vib.vibrate(effect, attrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                val audioAttrs = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .build()
                vib.vibrate(effect, audioAttrs)
            } else {
                vib.vibrate(effect)
            }
            lastError = null
            lastExecutionResult = "SUCCESS: Dispatched $tag"
            Log.d("HAPTIC_DEBUG", "[$tag] vibration API call executed successfully")
            return true
        } catch (e: Exception) {
            Log.e("HAPTIC_DEBUG", "[$tag] Direct vibration failed (${e.message}), attempting fallback legacy vibrate", e)
            try {
                @Suppress("DEPRECATION")
                vib.vibrate(fallbackDurationMs)
                lastError = null
                lastExecutionResult = "SUCCESS (Fallback legacy): Dispatched $tag"
                Log.d("HAPTIC_DEBUG", "[$tag] Fallback legacy vibrate($fallbackDurationMs ms) executed successfully")
                return true
            } catch (e2: Exception) {
                val err = "Fallback failed: ${e2.message}"
                lastError = err
                lastExecutionResult = "FAILED: $err"
                Log.e("HAPTIC_DEBUG", "[$tag] Fatal vibration failure: $err", e2)
                return false
            }
        }
    }

    /**
     * DIAGNOSTIC STEP 1: Simple basic vibration (200ms solid pulse at DEFAULT_AMPLITUDE).
     * Bypasses all complex logic to prove physical motor operation.
     */
    fun triggerSimpleBasicVibration(): Boolean {
        Log.d("HAPTIC_DEBUG", "triggerSimpleBasicVibration entered")
        lastTriggeredSemantic = "SIMPLE_BASIC"
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createOneShot(200L, VibrationEffect.DEFAULT_AMPLITUDE)
        } else {
            null
        }
        return if (effect != null) {
            dispatchEffect(effect, 200L, "SIMPLE_BASIC_200MS")
        } else {
            @Suppress("DEPRECATION")
            try {
                vibrator?.vibrate(200L)
                lastExecutionResult = "SUCCESS: Legacy 200ms"
                Log.d("HAPTIC_DEBUG", "vibration API call executed: legacy 200ms")
                true
            } catch (e: Exception) {
                lastError = e.message
                lastExecutionResult = "FAILED: ${e.message}"
                Log.e("HAPTIC_DEBUG", "vibration API call FAILED: ${e.message}", e)
                false
            }
        }
    }

    /**
     * DIAGNOSTIC STEP 2: Short single pulse (50ms at DEFAULT_AMPLITUDE).
     */
    fun triggerShortPulse(): Boolean {
        Log.d("HAPTIC_DEBUG", "triggerShortPulse entered")
        lastTriggeredSemantic = "SHORT_PULSE"
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.createOneShot(50L, VibrationEffect.DEFAULT_AMPLITUDE)
        } else {
            null
        }
        return if (effect != null) {
            dispatchEffect(effect, 50L, "SHORT_PULSE_50MS")
        } else {
            @Suppress("DEPRECATION")
            try {
                vibrator?.vibrate(50L)
                lastExecutionResult = "SUCCESS: Legacy 50ms"
                Log.d("HAPTIC_DEBUG", "vibration API call executed: legacy 50ms")
                true
            } catch (e: Exception) {
                lastError = e.message
                lastExecutionResult = "FAILED: ${e.message}"
                Log.e("HAPTIC_DEBUG", "vibration API call FAILED: ${e.message}", e)
                false
            }
        }
    }

    /**
     * Dispatch haptic for a specific breath phase with strict deduplication.
     */
    fun onPhaseChanged(cycleIndex: Int, phase: BreathPhase, enabled: Boolean) {
        Log.d("HAPTIC_DEBUG", "[BreathHaptic] onPhaseChanged: cycle=$cycleIndex, phase=${phase.name}, tactile setting=$enabled")
        if (!enabled || !isAvailable || vibrator == null) {
            if (!enabled) Log.d("HAPTIC_DEBUG", "[BreathHaptic] Skipped: tactile setting is false")
            return
        }

        val phaseKey = "cycle_${cycleIndex}_${phase.name}"
        if (phaseKey == lastDispatchedPhaseKey) {
            Log.d("HAPTIC_DEBUG", "[BreathHaptic] Skipped duplicate dispatch for $phaseKey")
            return
        }
        lastDispatchedPhaseKey = phaseKey

        when (phase) {
            BreathPhase.INHALE -> triggerInhaleWaveform()
            BreathPhase.HOLD -> triggerHoldWaveform()
            BreathPhase.EXHALE -> triggerExhaleWaveform()
        }
    }

    /**
     * INHALE: Tactile crescendo across the 4000ms inhale window.
     * Uses ascending pulse durations (and amplitudes if supported) that reliably spin
     * standard ERM motors as well as high-end linear actuators.
     */
    fun triggerInhaleWaveform(): Boolean {
        Log.d("HAPTIC_DEBUG", "triggerInhaleWaveform entered")
        lastTriggeredSemantic = "INHALE"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (hasAmplitudeControl) {
                // Rising crescendo: 5 micro-pulses over ~2.5s within the 4s inhale window
                // Durations are at least 45ms to guarantee physical motor actuation on ERM hardware
                val timings = longArrayOf(1, 45, 480, 55, 480, 70, 480, 85, 480, 100)
                val amplitudes = intArrayOf(0, 80, 0, 120, 0, 160, 0, 210, 0, 255)
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                // Fallback for devices without amplitude control (e.g. Vivo T2 ERM motor):
                // Ascending durations naturally feel like a growing breath swell!
                val timings = longArrayOf(0, 40, 500, 60, 500, 80, 500, 110)
                VibrationEffect.createWaveform(timings, -1)
            }
            return dispatchEffect(effect, 150L, "INHALE_CRESCENDO")
        }

        @Suppress("DEPRECATION")
        return try {
            vibrator?.vibrate(longArrayOf(0, 40, 500, 60, 500, 80, 500, 110), -1)
            lastExecutionResult = "SUCCESS: Legacy Inhale waveform"
            Log.d("HAPTIC_DEBUG", "vibration API call executed: legacy inhale waveform")
            true
        } catch (e: Exception) {
            lastError = e.message
            Log.e("HAPTIC_DEBUG", "vibration API call FAILED: ${e.message}", e)
            false
        }
    }

    /**
     * HOLD: Stable grounding plateau.
     * Single distinct 50ms grounding pulse signaling the breath hold.
     */
    fun triggerHoldWaveform(): Boolean {
        Log.d("HAPTIC_DEBUG", "triggerHoldWaveform entered")
        lastTriggeredSemantic = "HOLD"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (hasAmplitudeControl) {
                VibrationEffect.createOneShot(55L, 110)
            } else {
                VibrationEffect.createOneShot(50L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            return dispatchEffect(effect, 50L, "HOLD_PLATEAU")
        }

        @Suppress("DEPRECATION")
        return try {
            vibrator?.vibrate(50L)
            lastExecutionResult = "SUCCESS: Legacy Hold pulse"
            Log.d("HAPTIC_DEBUG", "vibration API call executed: legacy hold pulse")
            true
        } catch (e: Exception) {
            lastError = e.message
            Log.e("HAPTIC_DEBUG", "vibration API call FAILED: ${e.message}", e)
            false
        }
    }

    /**
     * EXHALE: Tactile decrescendo across the 6000ms exhale window.
     * Descending pulse durations and amplitudes simulate calm exhalation.
     */
    fun triggerExhaleWaveform(): Boolean {
        Log.d("HAPTIC_DEBUG", "triggerExhaleWaveform entered")
        lastTriggeredSemantic = "EXHALE"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (hasAmplitudeControl) {
                // Decrescendo pulses tapering off over ~3.5s within the 6s exhale
                val timings = longArrayOf(1, 100, 700, 80, 700, 60, 700, 45)
                val amplitudes = intArrayOf(0, 240, 0, 170, 0, 110, 0, 65)
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                // Fallback for devices without amplitude control:
                // Descending pulse widths taper the physical perception down gently
                val timings = longArrayOf(0, 100, 700, 75, 700, 55, 700, 35)
                VibrationEffect.createWaveform(timings, -1)
            }
            return dispatchEffect(effect, 100L, "EXHALE_DECRESCENDO")
        }

        @Suppress("DEPRECATION")
        return try {
            vibrator?.vibrate(longArrayOf(0, 100, 700, 75, 700, 55, 700, 35), -1)
            lastExecutionResult = "SUCCESS: Legacy Exhale waveform"
            Log.d("HAPTIC_DEBUG", "vibration API call executed: legacy exhale waveform")
            true
        } catch (e: Exception) {
            lastError = e.message
            Log.e("HAPTIC_DEBUG", "vibration API call FAILED: ${e.message}", e)
            false
        }
    }

    /**
     * Subtle double-pulse when the 3rd exhale completes and focus begins.
     */
    fun triggerCompletionHaptic(enabled: Boolean = true): Boolean {
        Log.d("HAPTIC_DEBUG", "triggerCompletionHaptic entered, enabled = $enabled")
        if (!enabled || !isAvailable || vibrator == null) return false
        lastTriggeredSemantic = "COMPLETION"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val timings = longArrayOf(0, 70, 120, 140)
            val effect = if (hasAmplitudeControl) {
                val amplitudes = intArrayOf(0, 160, 0, 255)
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            return dispatchEffect(effect, 150L, "COMPLETION_GONG")
        }

        @Suppress("DEPRECATION")
        return try {
            vibrator?.vibrate(longArrayOf(0, 70, 120, 140), -1)
            lastExecutionResult = "SUCCESS: Legacy completion gong"
            Log.d("HAPTIC_DEBUG", "vibration API call executed: legacy completion gong")
            true
        } catch (e: Exception) {
            lastError = e.message
            Log.e("HAPTIC_DEBUG", "vibration API call FAILED: ${e.message}", e)
            false
        }
    }

    /**
     * Cancel any active haptic vibration immediately.
     */
    fun cancel() {
        try {
            vibrator?.cancel()
            Log.d("HAPTIC_DEBUG", "[BreathHaptic] vibrator cancelled")
        } catch (e: Exception) {
            Log.w("HAPTIC_DEBUG", "[BreathHaptic] Error cancelling vibrator: ${e.message}")
        }
        lastDispatchedPhaseKey = null
    }

    /**
     * Resets tracking state for a new ritual run.
     */
    fun reset() {
        cancel()
        lastDispatchedPhaseKey = null
        lastTriggeredSemantic = "RESET"
    }
}
