package com.example.sensor

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.sqrt

/**
 * Normalized spatial zones
 */
enum class OrientationZone {
    FACE_DOWN,
    FACE_UP,
    UNCERTAIN
}

/**
 * Semantic orientation events emitted only after full temporal qualification.
 */
sealed class SemanticOrientationEvent {
    data object FaceDownConfirmed : SemanticOrientationEvent()
    data object FaceUpConfirmed : SemanticOrientationEvent()
    data object OrientationUncertain : SemanticOrientationEvent()
}

/**
 * Real-time diagnostic snapshot for verification and developer inspection.
 */
data class OrientationDiagnostics(
    val isAvailable: Boolean = false,
    val isRunning: Boolean = false,
    val sensorType: String = "None",
    val rawX: Float = 0f,
    val rawY: Float = 0f,
    val rawZ: Float = 9.8f,
    val planarTilt: Float = 0f,
    val isNear: Boolean = false,
    val instantZone: OrientationZone = OrientationZone.UNCERTAIN,
    val confirmedZone: OrientationZone = OrientationZone.UNCERTAIN,
    val qualificationProgress: Float = 0f,
    val lastEvent: String = "None"
)

/**
 * High-precision Orientation Engine.
 *
 * Implements spatial hysteresis + temporal qualification window.
 * Eliminates rapid chatter, table vibrations, slight tilting, and hand jitter.
 */
class OrientationEngine(
    private val sensorSource: OrientationSensorSource,
    private val scope: CoroutineScope
) {

    // Thresholds (easily tunable centrally)
    companion object {
        const val ENTER_FACE_DOWN_Z = -7.2f
        const val EXIT_FACE_DOWN_Z = -5.5f
        const val MAX_FACE_DOWN_PLANAR = 5.8f

        const val ENTER_FACE_UP_Z = 6.8f
        const val EXIT_FACE_UP_Z = 5.0f
        const val MAX_FACE_UP_PLANAR = 6.2f

        const val QUALIFICATION_FACE_DOWN_MS = 450L
        const val QUALIFICATION_FACE_UP_MS = 300L
    }

    private val _events = MutableSharedFlow<SemanticOrientationEvent>(extraBufferCapacity = 16)
    val events: Flow<SemanticOrientationEvent> = _events.asSharedFlow()

    private val _diagnostics = MutableStateFlow(
        OrientationDiagnostics(
            isAvailable = sensorSource.isAvailable(),
            sensorType = sensorSource.sensorTypeName()
        )
    )
    val diagnostics = _diagnostics.asStateFlow()

    private var collectionJob: Job? = null
    private var qualificationJob: Job? = null

    private var currentConfirmedZone: OrientationZone = OrientationZone.UNCERTAIN
    private var currentCandidateZone: OrientationZone = OrientationZone.UNCERTAIN

    fun isAvailable(): Boolean = sensorSource.isAvailable()

    fun start() {
        if (collectionJob != null && collectionJob?.isActive == true) return
        if (!sensorSource.isAvailable()) {
            _diagnostics.value = _diagnostics.value.copy(
                isAvailable = false,
                isRunning = false
            )
            return
        }

        _diagnostics.value = _diagnostics.value.copy(
            isAvailable = true,
            isRunning = true,
            sensorType = sensorSource.sensorTypeName()
        )

        collectionJob = scope.launch {
            sensorSource.observeReadings().collect { reading ->
                processReading(reading)
            }
        }
    }

    fun stop() {
        qualificationJob?.cancel()
        qualificationJob = null
        collectionJob?.cancel()
        collectionJob = null

        currentConfirmedZone = OrientationZone.UNCERTAIN
        currentCandidateZone = OrientationZone.UNCERTAIN

        _diagnostics.value = _diagnostics.value.copy(
            isRunning = false,
            instantZone = OrientationZone.UNCERTAIN,
            qualificationProgress = 0f
        )
    }

    private fun processReading(reading: RawSensorReading) {
        val x = reading.x
        val y = reading.y
        val z = reading.z
        val planar = sqrt(x * x + y * y)

        // Classify instantaneous spatial zone using hysteresis boundaries
        val instantZone = classifyZone(z, planar, currentConfirmedZone)

        _diagnostics.value = _diagnostics.value.copy(
            rawX = x,
            rawY = y,
            rawZ = z,
            planarTilt = planar,
            isNear = reading.isNear,
            instantZone = instantZone
        )

        if (instantZone == currentConfirmedZone) {
            // Already confirmed in this state -> cancel pending qualification if any
            qualificationJob?.cancel()
            qualificationJob = null
            _diagnostics.value = _diagnostics.value.copy(qualificationProgress = 1f)
            return
        }

        if (instantZone == OrientationZone.UNCERTAIN) {
            // Phone is transitioning, tilted, or held vertically
            qualificationJob?.cancel()
            qualificationJob = null
            currentCandidateZone = OrientationZone.UNCERTAIN
            _diagnostics.value = _diagnostics.value.copy(qualificationProgress = 0f)
            return
        }

        // We have a candidate target zone (FACE_DOWN or FACE_UP) that differs from confirmed
        if (instantZone != currentCandidateZone) {
            currentCandidateZone = instantZone
            qualificationJob?.cancel()

            val requiredDuration = if (instantZone == OrientationZone.FACE_DOWN) {
                QUALIFICATION_FACE_DOWN_MS
            } else {
                QUALIFICATION_FACE_UP_MS
            }

            qualificationJob = scope.launch {
                val stepMs = 50L
                var elapsed = 0L

                while (elapsed < requiredDuration) {
                    delay(stepMs)
                    elapsed += stepMs
                    val progress = (elapsed.toFloat() / requiredDuration).coerceIn(0f, 1f)
                    _diagnostics.value = _diagnostics.value.copy(qualificationProgress = progress)
                }

                // Qualification period passed without interruption!
                currentConfirmedZone = instantZone
                _diagnostics.value = _diagnostics.value.copy(
                    confirmedZone = instantZone,
                    qualificationProgress = 1f
                )

                when (instantZone) {
                    OrientationZone.FACE_DOWN -> {
                        Log.d("FlipToStill", "[FlipToStill] FACE_DOWN_CONFIRMED (z=${z}, planar=${planar})")
                        _diagnostics.value = _diagnostics.value.copy(lastEvent = "FACE_DOWN_CONFIRMED")
                        _events.emit(SemanticOrientationEvent.FaceDownConfirmed)
                    }
                    OrientationZone.FACE_UP -> {
                        Log.d("FlipToStill", "[FlipToStill] FACE_UP_CONFIRMED (z=${z}, planar=${planar})")
                        _diagnostics.value = _diagnostics.value.copy(lastEvent = "FACE_UP_CONFIRMED")
                        _events.emit(SemanticOrientationEvent.FaceUpConfirmed)
                    }
                    else -> {}
                }
            }
        }
    }

    private fun classifyZone(z: Float, planar: Float, current: OrientationZone): OrientationZone {
        return when (current) {
            OrientationZone.FACE_DOWN -> {
                // Exit hysteresis for FACE_DOWN
                if (z > EXIT_FACE_DOWN_Z || planar > (MAX_FACE_DOWN_PLANAR + 1.2f)) {
                    if (z >= ENTER_FACE_UP_Z && planar <= MAX_FACE_UP_PLANAR) OrientationZone.FACE_UP
                    else OrientationZone.UNCERTAIN
                } else {
                    OrientationZone.FACE_DOWN
                }
            }

            OrientationZone.FACE_UP -> {
                // Exit hysteresis for FACE_UP
                if (z < EXIT_FACE_UP_Z || planar > (MAX_FACE_UP_PLANAR + 1.2f)) {
                    if (z <= ENTER_FACE_DOWN_Z && planar <= MAX_FACE_DOWN_PLANAR) OrientationZone.FACE_DOWN
                    else OrientationZone.UNCERTAIN
                } else {
                    OrientationZone.FACE_UP
                }
            }

            OrientationZone.UNCERTAIN -> {
                // Enter thresholds
                if (z <= ENTER_FACE_DOWN_Z && planar <= MAX_FACE_DOWN_PLANAR) {
                    OrientationZone.FACE_DOWN
                } else if (z >= ENTER_FACE_UP_Z && planar <= MAX_FACE_UP_PLANAR) {
                    OrientationZone.FACE_UP
                } else {
                    OrientationZone.UNCERTAIN
                }
            }
        }
    }
}
