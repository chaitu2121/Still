package com.example.ritual

/**
 * Authoritative states for the Pre-Focus Breath Ritual state machine.
 * Defined explicitly per Master Specification (Page 4-5).
 */
enum class RitualStatePhase {
    DISABLED,          // Feature turned off in settings
    IDLE,              // Awaiting user action
    ARMED,             // User tapped Start; waiting for touch on STILL dot
    INHALE,            // Inhaling (4000 ms)
    HOLD,              // Holding breath (4000 ms)
    EXHALE,            // Exhaling (6000 ms)
    CYCLE_COMPLETE,    // Intermediate cycle completion
    RITUAL_COMPLETE,   // 3 cycles complete, final feedback event
    STARTING_SESSION,  // Handing off to Pomodoro session engine
    CANCELLED          // Cancelled or skipped cleanly
}

/**
 * Immutable authoritative snapshot of the pre-focus ritual state.
 */
data class RitualState(
    val phase: RitualStatePhase = RitualStatePhase.IDLE,
    val currentCycle: Int = 0,               // 0, 1, 2
    val totalCycles: Int = 3,
    val phaseProgress: Float = 0f,           // 0.0f .. 1.0f within current phase
    val cycleProgress: Float = 0f,           // 0.0f .. 1.0f within current cycle
    val totalProgress: Float = 0f,           // 0.0f .. 1.0f across all 3 cycles
    val isTouchingDot: Boolean = false,      // Whether thumb is actively on STILL dot
    val ritualStartTimestamp: Long = 0L,     // Monotonic start timestamp
    val phaseStartTimestamp: Long = 0L,      // Monotonic phase start timestamp
    val phaseDurationMs: Long = 4000L,
    val isHapticActive: Boolean = false,
    val lastSemanticEvent: String = "INITIALIZED"
) {
    val isRitualActive: Boolean
        get() = phase == RitualStatePhase.INHALE ||
                phase == RitualStatePhase.HOLD ||
                phase == RitualStatePhase.EXHALE

    val isArmedOrActive: Boolean
        get() = phase == RitualStatePhase.ARMED || isRitualActive
}

interface MonotonicClock {
    fun elapsedRealtime(): Long
}

class SystemMonotonicClock : MonotonicClock {
    override fun elapsedRealtime(): Long = android.os.SystemClock.elapsedRealtime()
}
