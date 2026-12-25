package com.example.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

enum class SemanticHapticType {
    FLIP_CONFIRMED,
    RETURN_CONFIRMED,
    MILESTONE_25,
    MILESTONE_50,
    MILESTONE_75,
    SESSION_COMPLETE,
    GRACE_WARNING,
    SOFT_CLICK
}

/**
 * Dedicated Hardware Tactile Haptic System for STILL.
 *
 * Core Philosophy:
 * The user clearly perceives confirmation, but the phone NEVER feels buzzing or aggressive.
 * Micro-patterns, amplitude control, and primitive composition where supported.
 */
class StillHapticEngine(private val context: Context) {

    private val vibrator: Vibrator? = run {
        var v: Vibrator? = null
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                v = vm?.defaultVibrator
            }
        } catch (e: Exception) {
            Log.e("HAPTIC_DEBUG", "[StillHaptic] Error retrieving VibratorManager: ${e.message}", e)
        }
        if (v == null || !v.hasVibrator()) {
            try {
                @Suppress("DEPRECATION")
                v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } catch (e: Exception) {
                Log.e("HAPTIC_DEBUG", "[StillHaptic] Error retrieving VIBRATOR_SERVICE: ${e.message}", e)
            }
        }
        v
    }

    val hasVibrator: Boolean = vibrator?.hasVibrator() == true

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
            Log.w("HAPTIC_DEBUG", "[StillHaptic] areAllPrimitivesSupported check failed: ${e.message}")
            false
        }
    } else false

    private var lastHapticTimestamp: Long = 0L
    private val minCooldownMs = 300L

    var lastDispatchedHaptic: SemanticHapticType? = null
        private set

    private fun dispatchEffect(effect: VibrationEffect, fallbackDurationMs: Long, tag: String): Boolean {
        Log.d("HAPTIC_DEBUG", "[$tag] StillHaptic dispatching. vibrator available = $hasVibrator, ampControl = $hasAmplitudeControl")
        val vib = vibrator
        if (vib == null || !hasVibrator) {
            Log.e("HAPTIC_DEBUG", "[$tag] StillHaptic FAILED: Vibrator hardware not available")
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
            Log.d("HAPTIC_DEBUG", "[$tag] StillHaptic vibration API call executed")
            return true
        } catch (e: Exception) {
            Log.e("HAPTIC_DEBUG", "[$tag] Direct StillHaptic vibration failed (${e.message}), attempting fallback", e)
            try {
                @Suppress("DEPRECATION")
                vib.vibrate(fallbackDurationMs)
                Log.d("HAPTIC_DEBUG", "[$tag] Fallback StillHaptic legacy vibrate($fallbackDurationMs ms) executed")
                return true
            } catch (e2: Exception) {
                Log.e("HAPTIC_DEBUG", "[$tag] Fatal StillHaptic vibration failure: ${e2.message}", e2)
                return false
            }
        }
    }

    /**
     * Subtle, premium tactile confirmation when phone enters face-down stillness.
     * Duration is 70ms to ensure real physical perception on ERM and LRA hardware.
     */
    fun performFlipConfirmed(enabled: Boolean = true) {
        if (!shouldPerform(enabled)) return
        lastDispatchedHaptic = SemanticHapticType.FLIP_CONFIRMED
        Log.d("HAPTIC_DEBUG", "[FlipToStill] performFlipConfirmed entered, enabled=$enabled")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            val effect = if (hasAmplitudeControl) {
                VibrationEffect.createOneShot(70L, 160)
            } else {
                VibrationEffect.createOneShot(70L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            dispatchEffect(effect, 70L, "FLIP_CONFIRMED")
            return
        }

        @Suppress("DEPRECATION")
        try {
            vibrator?.vibrate(70L)
            Log.d("HAPTIC_DEBUG", "[FlipToStill] legacy 70ms flip vibration executed")
        } catch (e: Exception) {
            Log.e("HAPTIC_DEBUG", "[FlipToStill] Error in legacy flip vibrate: ${e.message}", e)
        }
    }

    /**
     * Tactile confirmation when phone is lifted/returned to face-up
     */
    fun performReturnConfirmed(enabled: Boolean = true) {
        if (!shouldPerform(enabled)) return
        lastDispatchedHaptic = SemanticHapticType.RETURN_CONFIRMED
        Log.d("HAPTIC_DEBUG", "[FlipToStill] performReturnConfirmed entered, enabled=$enabled")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            val effect = if (hasAmplitudeControl) {
                VibrationEffect.createOneShot(55L, 140)
            } else {
                VibrationEffect.createOneShot(55L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            dispatchEffect(effect, 55L, "RETURN_CONFIRMED")
            return
        }

        @Suppress("DEPRECATION")
        try {
            vibrator?.vibrate(55L)
        } catch (e: Exception) {
            Log.e("HAPTIC_DEBUG", "[FlipToStill] Error in legacy return vibrate: ${e.message}", e)
        }
    }

    /**
     * Subtle milestone tactile pulses (25%, 50%, 75%)
     */
    fun performMilestone(percentage: Int, enabled: Boolean = true) {
        if (!shouldPerform(enabled)) return
        Log.d("HAPTIC_DEBUG", "[FlipToStill] performMilestone $percentage entered, enabled=$enabled")
        when (percentage) {
            25 -> {
                lastDispatchedHaptic = SemanticHapticType.MILESTONE_25
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
                    val effect = if (hasAmplitudeControl) {
                        VibrationEffect.createOneShot(60L, 120)
                    } else {
                        VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    dispatchEffect(effect, 60L, "MILESTONE_25")
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(60L)
                }
            }
            50 -> {
                lastDispatchedHaptic = SemanticHapticType.MILESTONE_50
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
                    val timings = longArrayOf(0, 50, 100, 50)
                    val effect = if (hasAmplitudeControl) {
                        val amplitudes = intArrayOf(0, 130, 0, 130)
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                    dispatchEffect(effect, 100L, "MILESTONE_50")
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 50, 100, 50), -1)
                }
            }
            75 -> {
                lastDispatchedHaptic = SemanticHapticType.MILESTONE_75
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
                    val timings = longArrayOf(0, 50, 90, 50, 90, 60)
                    val effect = if (hasAmplitudeControl) {
                        val amplitudes = intArrayOf(0, 130, 0, 150, 0, 180)
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                    dispatchEffect(effect, 150L, "MILESTONE_75")
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(longArrayOf(0, 50, 90, 50, 90, 60), -1)
                }
            }
        }
    }

    /**
     * Session Complete: Harmonious rising gentle completion pattern
     */
    fun performSessionComplete(enabled: Boolean = true) {
        if (!shouldPerform(enabled, bypassCooldown = true)) return
        lastDispatchedHaptic = SemanticHapticType.SESSION_COMPLETE
        Log.d("HAPTIC_DEBUG", "[FlipToStill] performSessionComplete entered, enabled=$enabled")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            val timings = longArrayOf(0, 75, 120, 75, 120, 150)
            val effect = if (hasAmplitudeControl) {
                val amplitudes = intArrayOf(0, 140, 0, 180, 0, 255)
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            dispatchEffect(effect, 250L, "SESSION_COMPLETE")
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 75, 120, 75, 120, 150), -1)
        }
    }

    /**
     * Soft pulse for grace period warning
     */
    fun performGraceWarning(enabled: Boolean = true) {
        if (!shouldPerform(enabled)) return
        lastDispatchedHaptic = SemanticHapticType.GRACE_WARNING
        Log.d("HAPTIC_DEBUG", "[FlipToStill] performGraceWarning entered, enabled=$enabled")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator != null) {
            val timings = longArrayOf(0, 100, 120, 100)
            val effect = if (hasAmplitudeControl) {
                val amplitudes = intArrayOf(0, 160, 0, 160)
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            dispatchEffect(effect, 200L, "GRACE_WARNING")
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 100, 120, 100), -1)
        }
    }

    /**
     * Micro tactile click for UI buttons
     */
    fun performSoftClick(enabled: Boolean = true) {
        if (!enabled || !hasVibrator || vibrator == null) return
        lastDispatchedHaptic = SemanticHapticType.SOFT_CLICK

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = if (hasAmplitudeControl) {
                VibrationEffect.createOneShot(35L, 80)
            } else {
                VibrationEffect.createOneShot(35L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
            dispatchEffect(effect, 35L, "SOFT_CLICK")
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(35L)
        }
    }

    private fun shouldPerform(enabled: Boolean, bypassCooldown: Boolean = false): Boolean {
        if (!enabled || !hasVibrator || vibrator == null) {
            Log.d("HAPTIC_DEBUG", "[StillHaptic] shouldPerform rejected: enabled=$enabled, hasVibrator=$hasVibrator")
            return false
        }
        val now = System.currentTimeMillis()
        if (!bypassCooldown && (now - lastHapticTimestamp) < minCooldownMs) {
            Log.d("HAPTIC_DEBUG", "[StillHaptic] shouldPerform rejected: within cooldown")
            return false
        }
        lastHapticTimestamp = now
        return true
    }

    fun cancel() {
        try {
            vibrator?.cancel()
            Log.d("HAPTIC_DEBUG", "[StillHaptic] vibrator cancelled")
        } catch (e: Exception) {
            Log.w("HAPTIC_DEBUG", "[StillHaptic] Error cancelling: ${e.message}")
        }
    }
}
