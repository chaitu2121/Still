package com.example.ritual

/**
 * Breathing pattern configuration for the Pre-Focus Breath Ritual.
 * Default pattern per master specification:
 * - INHALE: 4 seconds (4000 ms)
 * - HOLD:   4 seconds (4000 ms)
 * - EXHALE: 6 seconds (6000 ms)
 * - 3 cycles total = 42 seconds
 */
data class BreathPatternConfig(
    val inhaleDurationMs: Long = 4000L,
    val holdDurationMs: Long = 4000L,
    val exhaleDurationMs: Long = 6000L,
    val targetCycles: Int = 3
) {
    val cycleDurationMs: Long = inhaleDurationMs + holdDurationMs + exhaleDurationMs
    val totalRitualDurationMs: Long = cycleDurationMs * targetCycles

    init {
        require(inhaleDurationMs > 0) { "inhaleDurationMs must be positive" }
        require(holdDurationMs >= 0) { "holdDurationMs cannot be negative" }
        require(exhaleDurationMs > 0) { "exhaleDurationMs must be positive" }
        require(targetCycles > 0) { "targetCycles must be positive" }
    }
}

enum class BreathPhase {
    INHALE,
    HOLD,
    EXHALE
}

/**
 * Immutable deterministic evaluation result of a breath timeline snapshot.
 */
data class BreathPhaseEvaluation(
    val phase: BreathPhase,
    val cycleIndex: Int,
    val phaseElapsedMs: Long,
    val phaseDurationMs: Long,
    val phaseProgress: Float,
    val cycleElapsedMs: Long,
    val cycleDurationMs: Long,
    val cycleProgress: Float,
    val totalElapsedMs: Long,
    val totalDurationMs: Long,
    val totalProgress: Float,
    val isRitualComplete: Boolean
)
