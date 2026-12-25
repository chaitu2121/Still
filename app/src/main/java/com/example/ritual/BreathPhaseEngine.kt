package com.example.ritual

/**
 * Pure, deterministic mathematical engine for evaluating breath phase state.
 *
 * Requirements (Page 14, Section 26):
 * The BreathPhaseEngine must be testable without Android UI.
 * Given: start timestamp, current timestamp, pattern configuration, target cycles,
 * it deterministically produces: phase, phaseProgress, cycleIndex, ritualComplete.
 *
 * It has ZERO dependencies on Android UI, Compose animation frame timing, or wall-clock.
 */
class BreathPhaseEngine(
    val config: BreathPatternConfig = BreathPatternConfig()
) {

    /**
     * Evaluates the breath state given an elapsed time in milliseconds.
     */
    fun evaluate(elapsedMs: Long): BreathPhaseEvaluation {
        val totalDuration = config.totalRitualDurationMs
        val clampedElapsed = elapsedMs.coerceAtLeast(0L)

        if (clampedElapsed >= totalDuration) {
            // Ritual is completely finished
            return BreathPhaseEvaluation(
                phase = BreathPhase.EXHALE,
                cycleIndex = config.targetCycles - 1,
                phaseElapsedMs = config.exhaleDurationMs,
                phaseDurationMs = config.exhaleDurationMs,
                phaseProgress = 1.0f,
                cycleElapsedMs = config.cycleDurationMs,
                cycleDurationMs = config.cycleDurationMs,
                cycleProgress = 1.0f,
                totalElapsedMs = totalDuration,
                totalDurationMs = totalDuration,
                totalProgress = 1.0f,
                isRitualComplete = true
            )
        }

        val cycleDuration = config.cycleDurationMs
        val cycleIndex = (clampedElapsed / cycleDuration).toInt().coerceIn(0, config.targetCycles - 1)
        val elapsedInCycle = clampedElapsed % cycleDuration

        val phase: BreathPhase
        val phaseElapsed: Long
        val phaseDuration: Long

        when {
            elapsedInCycle < config.inhaleDurationMs -> {
                phase = BreathPhase.INHALE
                phaseElapsed = elapsedInCycle
                phaseDuration = config.inhaleDurationMs
            }
            elapsedInCycle < (config.inhaleDurationMs + config.holdDurationMs) -> {
                phase = BreathPhase.HOLD
                phaseElapsed = elapsedInCycle - config.inhaleDurationMs
                phaseDuration = config.holdDurationMs
            }
            else -> {
                phase = BreathPhase.EXHALE
                phaseElapsed = elapsedInCycle - (config.inhaleDurationMs + config.holdDurationMs)
                phaseDuration = config.exhaleDurationMs
            }
        }

        val phaseProgress = if (phaseDuration > 0) {
            (phaseElapsed.toFloat() / phaseDuration.toFloat()).coerceIn(0f, 1f)
        } else 1f

        val cycleProgress = if (cycleDuration > 0) {
            (elapsedInCycle.toFloat() / cycleDuration.toFloat()).coerceIn(0f, 1f)
        } else 1f

        val totalProgress = if (totalDuration > 0) {
            (clampedElapsed.toFloat() / totalDuration.toFloat()).coerceIn(0f, 1f)
        } else 1f

        return BreathPhaseEvaluation(
            phase = phase,
            cycleIndex = cycleIndex,
            phaseElapsedMs = phaseElapsed,
            phaseDurationMs = phaseDuration,
            phaseProgress = phaseProgress,
            cycleElapsedMs = elapsedInCycle,
            cycleDurationMs = cycleDuration,
            cycleProgress = cycleProgress,
            totalElapsedMs = clampedElapsed,
            totalDurationMs = totalDuration,
            totalProgress = totalProgress,
            isRitualComplete = false
        )
    }

    /**
     * Convenience method calculating evaluation from start and current timestamps.
     */
    fun evaluate(startTimestamp: Long, currentTimestamp: Long): BreathPhaseEvaluation {
        val elapsed = (currentTimestamp - startTimestamp).coerceAtLeast(0L)
        return evaluate(elapsed)
    }
}
