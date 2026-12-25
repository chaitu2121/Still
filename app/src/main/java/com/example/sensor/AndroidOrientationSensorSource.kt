package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidOrientationSensorSource(context: Context) : OrientationSensorSource {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val gravitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val accelerometer: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)

    private val primarySensor: Sensor? = gravitySensor ?: accelerometer
    private val isUsingGravitySensor: Boolean = gravitySensor != null

    override fun isAvailable(): Boolean = primarySensor != null

    override fun sensorTypeName(): String = when {
        isUsingGravitySensor -> "Hardware Gravity (${gravitySensor?.name ?: "TYPE_GRAVITY"})"
        accelerometer != null -> "Accelerometer EMA (${accelerometer.name})"
        else -> "None"
    }

    override fun observeReadings(): Flow<RawSensorReading> = callbackFlow {
        if (sensorManager == null || primarySensor == null) {
            Log.w("FlipToStill", "[FlipToStill] Sensors unavailable on this device")
            close()
            return@callbackFlow
        }

        Log.d("FlipToStill", "[FlipToStill] OrientationSensor START. Using: ${sensorTypeName()}")

        // Low-pass filter state for accelerometer fallback
        var filteredX = 0f
        var filteredY = 0f
        var filteredZ = 9.8f
        val filterAlpha = 0.18f // Low-pass filter smoothing coefficient for raw accelerometer

        var isNear = false
        val maxProxRange = proximitySensor?.maximumRange ?: 5f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_GRAVITY -> {
                        // Gravity sensor is already isolated and filtered by Android sensor HAL
                        val reading = RawSensorReading(
                            x = event.values[0],
                            y = event.values[1],
                            z = event.values[2],
                            isNear = isNear,
                            sensorType = "GRAVITY",
                            timestampNanos = event.timestamp
                        )
                        trySend(reading)
                    }

                    Sensor.TYPE_ACCELEROMETER -> {
                        if (!isUsingGravitySensor) {
                            // Apply Exponential Moving Average (EMA) low-pass filter to strip user movement jitter
                            val rawX = event.values[0]
                            val rawY = event.values[1]
                            val rawZ = event.values[2]

                            filteredX = filterAlpha * rawX + (1f - filterAlpha) * filteredX
                            filteredY = filterAlpha * rawY + (1f - filterAlpha) * filteredY
                            filteredZ = filterAlpha * rawZ + (1f - filterAlpha) * filteredZ

                            val reading = RawSensorReading(
                                x = filteredX,
                                y = filteredY,
                                z = filteredZ,
                                isNear = isNear,
                                sensorType = "ACCELEROMETER_EMA",
                                timestampNanos = event.timestamp
                            )
                            trySend(reading)
                        }
                    }

                    Sensor.TYPE_PROXIMITY -> {
                        val distance = event.values[0]
                        isNear = distance < maxProxRange.coerceAtMost(4.0f)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        // Register primary orientation sensor with UI delay (negligible power consumption)
        sensorManager.registerListener(listener, primarySensor, SensorManager.SENSOR_DELAY_UI)
        if (proximitySensor != null) {
            sensorManager.registerListener(listener, proximitySensor, SensorManager.SENSOR_DELAY_UI)
        }

        awaitClose {
            Log.d("FlipToStill", "[FlipToStill] OrientationSensor STOP (unregistered)")
            sensorManager.unregisterListener(listener)
        }
    }
}
