package com.example.time

import android.os.SystemClock

/**
 * Clock abstraction to isolate timekeeping from system wall-clock mutations.
 *
 * Adheres to STILL Master Timekeeping Specification:
 * - Real in-device elapsed timing uses SystemClock.elapsedRealtime()
 * - Monotonic elapsed time cannot be manipulated by timezone, clock changes, or leap seconds.
 * - Test implementations use deterministic virtual clocks.
 */
interface MonotonicClock {
    /**
     * Monotonic elapsed milliseconds since boot, including time spent in deep sleep.
     */
    fun elapsedRealtimeMillis(): Long

    /**
     * Wall-clock timestamp in milliseconds (System.currentTimeMillis()).
     * Used ONLY for persistence validation, reboot detection, and calculating target end time
     * for native Android notification chronometer display.
     */
    fun wallClockMillis(): Long
}

class SystemMonotonicClock : MonotonicClock {
    override fun elapsedRealtimeMillis(): Long = SystemClock.elapsedRealtime()
    override fun wallClockMillis(): Long = System.currentTimeMillis()
}
