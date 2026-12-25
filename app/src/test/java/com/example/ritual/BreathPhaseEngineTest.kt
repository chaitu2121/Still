package com.example.ritual

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for BreathPhaseEngine verifying all boundary conditions,
 * timing transitions, precision, and completion guarantees per Master Specification.
 */
class BreathPhaseEngineTest {

    private lateinit var engine: BreathPhaseEngine
    private val config = BreathPatternConfig(
        inhaleDurationMs = 4000L,
        holdDurationMs = 4000L,
        exhaleDurationMs = 6000L,
        targetCycles = 3
    )

    @Before
    fun setUp() {
        engine = BreathPhaseEngine(config)
    }

    @Test
    fun `boundary test at start 0ms`() {
        val result = engine.evaluate(0L)
        assertEquals(BreathPhase.INHALE, result.phase)
        assertEquals(0, result.cycleIndex)
        assertEquals(0L, result.phaseElapsedMs)
        assertEquals(0f, result.phaseProgress, 0.001f)
        assertFalse(result.isRitualComplete)
    }

    @Test
    fun `boundary test around inhale-to-hold transition (3999ms, 4000ms, 4001ms)`() {
        // 3999 ms -> Still in INHALE, near end
        val at3999 = engine.evaluate(3999L)
        assertEquals(BreathPhase.INHALE, at3999.phase)
        assertEquals(0, at3999.cycleIndex)
        assertEquals(3999L, at3999.phaseElapsedMs)
        assertEquals(3999f / 4000f, at3999.phaseProgress, 0.001f)
        assertFalse(at3999.isRitualComplete)

        // 4000 ms -> Exact transition into HOLD
        val at4000 = engine.evaluate(4000L)
        assertEquals(BreathPhase.HOLD, at4000.phase)
        assertEquals(0, at4000.cycleIndex)
        assertEquals(0L, at4000.phaseElapsedMs)
        assertEquals(0f, at4000.phaseProgress, 0.001f)
        assertFalse(at4000.isRitualComplete)

        // 4001 ms -> Inside HOLD
        val at4001 = engine.evaluate(4001L)
        assertEquals(BreathPhase.HOLD, at4001.phase)
        assertEquals(0, at4001.cycleIndex)
        assertEquals(1L, at4001.phaseElapsedMs)
        assertEquals(1f / 4000f, at4001.phaseProgress, 0.001f)
        assertFalse(at4001.isRitualComplete)
    }

    @Test
    fun `boundary test around hold-to-exhale transition (7999ms, 8000ms, 8001ms)`() {
        // 7999 ms -> Still in HOLD
        val at7999 = engine.evaluate(7999L)
        assertEquals(BreathPhase.HOLD, at7999.phase)
        assertEquals(0, at7999.cycleIndex)
        assertEquals(3999L, at7999.phaseElapsedMs)
        assertEquals(3999f / 4000f, at7999.phaseProgress, 0.001f)
        assertFalse(at7999.isRitualComplete)

        // 8000 ms -> Exact transition into EXHALE
        val at8000 = engine.evaluate(8000L)
        assertEquals(BreathPhase.EXHALE, at8000.phase)
        assertEquals(0, at8000.cycleIndex)
        assertEquals(0L, at8000.phaseElapsedMs)
        assertEquals(0f, at8000.phaseProgress, 0.001f)
        assertFalse(at8000.isRitualComplete)

        // 8001 ms -> Inside EXHALE
        val at8001 = engine.evaluate(8001L)
        assertEquals(BreathPhase.EXHALE, at8001.phase)
        assertEquals(0, at8001.cycleIndex)
        assertEquals(1L, at8001.phaseElapsedMs)
        assertEquals(1f / 6000f, at8001.phaseProgress, 0.001f)
        assertFalse(at8001.isRitualComplete)
    }

    @Test
    fun `boundary test around cycle 0 to cycle 1 transition (13999ms, 14000ms, 14001ms)`() {
        // 13999 ms -> Cycle 0, final millisecond of EXHALE
        val at13999 = engine.evaluate(13999L)
        assertEquals(BreathPhase.EXHALE, at13999.phase)
        assertEquals(0, at13999.cycleIndex)
        assertEquals(5999L, at13999.phaseElapsedMs)
        assertFalse(at13999.isRitualComplete)

        // 14000 ms -> Cycle 1, start of INHALE
        val at14000 = engine.evaluate(14000L)
        assertEquals(BreathPhase.INHALE, at14000.phase)
        assertEquals(1, at14000.cycleIndex)
        assertEquals(0L, at14000.phaseElapsedMs)
        assertEquals(0f, at14000.phaseProgress, 0.001f)
        assertFalse(at14000.isRitualComplete)

        // 14001 ms -> Cycle 1, 1ms into INHALE
        val at14001 = engine.evaluate(14001L)
        assertEquals(BreathPhase.INHALE, at14001.phase)
        assertEquals(1, at14001.cycleIndex)
        assertEquals(1L, at14001.phaseElapsedMs)
        assertFalse(at14001.isRitualComplete)
    }

    @Test
    fun `cycle 2 transitions and completion at 42000ms`() {
        // Start of cycle 2 (28000 ms)
        val cycle2Start = engine.evaluate(28000L)
        assertEquals(BreathPhase.INHALE, cycle2Start.phase)
        assertEquals(2, cycle2Start.cycleIndex)
        assertFalse(cycle2Start.isRitualComplete)

        // Cycle 2 Hold starts at 32000 ms
        val cycle2Hold = engine.evaluate(32000L)
        assertEquals(BreathPhase.HOLD, cycle2Hold.phase)
        assertEquals(2, cycle2Hold.cycleIndex)
        assertFalse(cycle2Hold.isRitualComplete)

        // Cycle 2 Exhale starts at 36000 ms
        val cycle2Exhale = engine.evaluate(36000L)
        assertEquals(BreathPhase.EXHALE, cycle2Exhale.phase)
        assertEquals(2, cycle2Exhale.cycleIndex)
        assertFalse(cycle2Exhale.isRitualComplete)

        // 41999 ms -> Just before completion
        val at41999 = engine.evaluate(41999L)
        assertEquals(BreathPhase.EXHALE, at41999.phase)
        assertEquals(2, at41999.cycleIndex)
        assertEquals(5999L, at41999.phaseElapsedMs)
        assertFalse(at41999.isRitualComplete)

        // 42000 ms -> Exact completion
        val at42000 = engine.evaluate(42000L)
        assertTrue(at42000.isRitualComplete)
        assertEquals(1.0f, at42000.totalProgress, 0.001f)
        assertEquals(2, at42000.cycleIndex)

        // Beyond 42000 ms -> Clamped completion state
        val at50000 = engine.evaluate(50000L)
        assertTrue(at50000.isRitualComplete)
        assertEquals(1.0f, at50000.totalProgress, 0.001f)
    }

    @Test
    fun `non-linear timestamp jumps and skipped frames still evaluate accurately`() {
        // Simulating skipped rendering frames (e.g. phone lag jump from 2000ms to 9500ms)
        val jumpResult = engine.evaluate(9500L)
        // 9500ms is in cycle 0: 4000(inhale) + 4000(hold) = 8000ms, so 1500ms into EXHALE
        assertEquals(BreathPhase.EXHALE, jumpResult.phase)
        assertEquals(0, jumpResult.cycleIndex)
        assertEquals(1500L, jumpResult.phaseElapsedMs)
        assertEquals(1500f / 6000f, jumpResult.phaseProgress, 0.001f)
    }
}
