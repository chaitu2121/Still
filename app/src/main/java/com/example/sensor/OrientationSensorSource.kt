package com.example.sensor

import kotlinx.coroutines.flow.Flow

/**
 * Sensor reading with timestamp and spatial acceleration / gravity vectors.
 */
data class RawSensorReading(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 9.8f,
    val isNear: Boolean = false,
    val sensorType: String = "UNKNOWN",
    val timestampNanos: Long = System.nanoTime()
)

/**
 * Hardware sensor abstraction layer.
 * Isolates Android sensor specifics (Gravity, Accelerometer, Proximity) from the business logic.
 */
interface OrientationSensorSource {
    /**
     * Whether the device has the minimum hardware sensors required.
     */
    fun isAvailable(): Boolean

    /**
     * Name of the primary sensor being utilized (e.g. "Hardware Gravity", "Calibrated Accelerometer")
     */
    fun sensorTypeName(): String

    /**
     * Cold stream of raw filtered sensor readings. Registers listeners on collection and unregisters on cancellation.
     */
    fun observeReadings(): Flow<RawSensorReading>
}
