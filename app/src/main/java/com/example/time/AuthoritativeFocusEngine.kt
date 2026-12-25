package com.example.time

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Authoritative states for a STILL focus/break session.
 */
enum class SessionState {
    READY,
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED
}

/**
 * Immutable snapshot of the authoritative focus session at an instant in time.
 * All timing is millisecond-precise and derived from an authoritative MonotonicClock.
 */
data class FocusSessionSnapshot(
    val sessionId: String = UUID.randomUUID().toString(),
    val mode: String = "FOCUS", // "FOCUS", "SHORT_BREAK", "LONG_BREAK"
    val state: SessionState = SessionState.READY,
    val configuredDurationMillis: Long = 25 * 60 * 1000L,
    val runningSegmentStartElapsedMillis: Long? = null,
    val runningSegmentStartWallClockMillis: Long? = null,
    val accumulatedActiveMillis: Long = 0L,
    val accumulatedPausedMillis: Long = 0L,
    val pausedSegmentStartElapsedMillis: Long? = null,
    val lastTransitionElapsedMillis: Long = 0L,
    val lastTransitionName: String = "INITIALIZED",
    val lastCompletionTimestamp: Long = 0L,
    // Transient real-time calculations evaluated at the instant of snapshot creation:
    val currentMonotonicElapsedMillis: Long = 0L,
    val calculatedElapsedMillis: Long = 0L,
    val calculatedRemainingMillis: Long = 25 * 60 * 1000L,
    val isCompleted: Boolean = false
) {
    val remainingSeconds: Int
        get() = ((calculatedRemainingMillis + 999L) / 1000L).toInt().coerceAtLeast(0)

    val totalDurationSeconds: Int
        get() = (configuredDurationMillis / 1000L).toInt()

    val elapsedSeconds: Int
        get() = (calculatedElapsedMillis / 1000L).toInt()

    val isRunning: Boolean
        get() = state == SessionState.RUNNING && !isCompleted

    val isRebootDetected: Boolean
        get() = lastTransitionName.contains("REBOOT")
}

interface FocusSessionPersistence {
    fun saveSession(session: FocusSessionSnapshot)
    fun loadSession(clock: MonotonicClock): FocusSessionSnapshot?
    fun clearSession()
}

/**
 * Single Authoritative Focus Session Engine for STILL.
 *
 * Implements:
 * - REAL SESSION STATE + AUTHORITATIVE TIME REFERENCES + MONOTONIC CLOCK
 * - Time passes because real time passes, independent of UI callbacks or render frames.
 * - Thread-safe, synchronized state transitions.
 * - Millisecond-accurate active & paused segment tracking.
 * - Safe persistence across Android Activity destruction, process death, and device reboot.
 */
class AuthoritativeFocusEngine(
    private val clock: MonotonicClock,
    private val persistence: FocusSessionPersistence? = null,
    private val onStateChanged: ((FocusSessionSnapshot) -> Unit)? = null
) {
    private val lock = Any()

    @Volatile
    private var currentSession: FocusSessionSnapshot

    private val _snapshotFlow: MutableStateFlow<FocusSessionSnapshot>
    val snapshotFlow: StateFlow<FocusSessionSnapshot>

    init {
        val restored = persistence?.loadSession(clock)
        val initial = restored ?: FocusSessionSnapshot(
            sessionId = UUID.randomUUID().toString(),
            mode = "FOCUS",
            state = SessionState.READY,
            configuredDurationMillis = 25 * 60 * 1000L,
            lastTransitionElapsedMillis = clock.elapsedRealtimeMillis(),
            lastTransitionName = "INIT_DEFAULT",
            currentMonotonicElapsedMillis = clock.elapsedRealtimeMillis(),
            calculatedRemainingMillis = 25 * 60 * 1000L
        )

        currentSession = calculateCurrentSnapshotLocked(initial, clock.elapsedRealtimeMillis())
        _snapshotFlow = MutableStateFlow(currentSession)
        snapshotFlow = _snapshotFlow.asStateFlow()
    }

    /**
     * Obtains the current snapshot calculated against the exact current monotonic clock.
     */
    fun getSnapshot(): FocusSessionSnapshot {
        synchronized(lock) {
            val now = clock.elapsedRealtimeMillis()
            val updated = calculateCurrentSnapshotLocked(currentSession, now)
            if (updated.state == SessionState.RUNNING && updated.isCompleted) {
                // Natural completion detected via time progression!
                transitionToCompletedLocked(now)
            } else {
                currentSession = updated
            }
            return currentSession
        }
    }

    /**
     * Starts or resumes the focus session idempotently.
     */
    fun startOrResume(): FocusSessionSnapshot {
        synchronized(lock) {
            val now = clock.elapsedRealtimeMillis()
            val wallNow = clock.wallClockMillis()
            val current = calculateCurrentSnapshotLocked(currentSession, now)

            if (current.state == SessionState.RUNNING && !current.isCompleted) {
                // Idempotent no-op if already running
                return current
            }

            var accPaused = current.accumulatedPausedMillis
            if (current.state == SessionState.PAUSED && current.pausedSegmentStartElapsedMillis != null) {
                val pausedDelta = (now - current.pausedSegmentStartElapsedMillis).coerceAtLeast(0L)
                accPaused += pausedDelta
            }

            val newSession = current.copy(
                state = SessionState.RUNNING,
                runningSegmentStartElapsedMillis = now,
                runningSegmentStartWallClockMillis = wallNow,
                pausedSegmentStartElapsedMillis = null,
                accumulatedPausedMillis = accPaused,
                lastTransitionElapsedMillis = now,
                lastTransitionName = if (current.state == SessionState.PAUSED) "RESUME" else "START"
            )

            val evaluated = calculateCurrentSnapshotLocked(newSession, now)
            commitStateLocked(evaluated)
            Log.d("StillTimerEngine", "startOrResume: id=${evaluated.sessionId}, state=${evaluated.state}, remainingMs=${evaluated.calculatedRemainingMillis}")
            return evaluated
        }
    }

    /**
     * Pauses the focus session idempotently.
     * Paused time stops focus progress and DOES NOT reduce focus time.
     */
    fun pause(): FocusSessionSnapshot {
        synchronized(lock) {
            val now = clock.elapsedRealtimeMillis()
            val current = calculateCurrentSnapshotLocked(currentSession, now)

            if (current.state == SessionState.PAUSED) {
                // Idempotent no-op if already paused
                return current
            }
            if (current.state != SessionState.RUNNING) {
                return current
            }

            val activeDelta = if (current.runningSegmentStartElapsedMillis != null) {
                (now - current.runningSegmentStartElapsedMillis).coerceAtLeast(0L)
            } else {
                0L
            }
            val newAccActive = (current.accumulatedActiveMillis + activeDelta).coerceAtMost(current.configuredDurationMillis)

            val newSession = current.copy(
                state = SessionState.PAUSED,
                accumulatedActiveMillis = newAccActive,
                runningSegmentStartElapsedMillis = null,
                runningSegmentStartWallClockMillis = null,
                pausedSegmentStartElapsedMillis = now,
                lastTransitionElapsedMillis = now,
                lastTransitionName = "PAUSE"
            )

            val evaluated = calculateCurrentSnapshotLocked(newSession, now)
            commitStateLocked(evaluated)
            Log.d("StillTimerEngine", "pause: id=${evaluated.sessionId}, state=PAUSED, remainingMs=${evaluated.calculatedRemainingMillis}")
            return evaluated
        }
    }

    /**
     * Resets the session with a new duration or defaults.
     */
    fun reset(newDurationMillis: Long, mode: String = currentSession.mode): FocusSessionSnapshot {
        synchronized(lock) {
            val now = clock.elapsedRealtimeMillis()
            val newSession = FocusSessionSnapshot(
                sessionId = UUID.randomUUID().toString(),
                mode = mode,
                state = SessionState.READY,
                configuredDurationMillis = newDurationMillis.coerceAtLeast(1000L),
                runningSegmentStartElapsedMillis = null,
                runningSegmentStartWallClockMillis = null,
                accumulatedActiveMillis = 0L,
                accumulatedPausedMillis = 0L,
                pausedSegmentStartElapsedMillis = null,
                lastTransitionElapsedMillis = now,
                lastTransitionName = "RESET",
                currentMonotonicElapsedMillis = now,
                calculatedElapsedMillis = 0L,
                calculatedRemainingMillis = newDurationMillis.coerceAtLeast(1000L),
                isCompleted = false
            )
            commitStateLocked(newSession)
            Log.d("StillTimerEngine", "reset: id=${newSession.sessionId}, duration=${newDurationMillis}ms")
            return newSession
        }
    }

    /**
     * Sets the mode and duration.
     */
    fun setMode(mode: String, durationMillis: Long): FocusSessionSnapshot {
        synchronized(lock) {
            return reset(durationMillis, mode)
        }
    }

    /**
     * Adjusts the configured duration (e.g. +1 min / -1 min controls).
     */
    fun adjustDuration(deltaMillis: Long): FocusSessionSnapshot {
        synchronized(lock) {
            val now = clock.elapsedRealtimeMillis()
            val current = calculateCurrentSnapshotLocked(currentSession, now)
            val newDuration = (current.configuredDurationMillis + deltaMillis).coerceAtLeast(60_000L)
            val newSession = current.copy(
                configuredDurationMillis = newDuration,
                lastTransitionElapsedMillis = now,
                lastTransitionName = "ADJUST_DURATION"
            )
            val evaluated = calculateCurrentSnapshotLocked(newSession, now)
            commitStateLocked(evaluated)
            return evaluated
        }
    }

    /**
     * Explicitly marks a completed session as acknowledged/processed.
     */
    fun acknowledgeCompletion(): FocusSessionSnapshot {
        synchronized(lock) {
            val now = clock.elapsedRealtimeMillis()
            val current = calculateCurrentSnapshotLocked(currentSession, now)
            if (current.state != SessionState.COMPLETED) return current

            val newSession = current.copy(
                state = SessionState.READY,
                accumulatedActiveMillis = 0L,
                accumulatedPausedMillis = 0L,
                runningSegmentStartElapsedMillis = null,
                pausedSegmentStartElapsedMillis = null,
                lastTransitionElapsedMillis = now,
                lastTransitionName = "ACKNOWLEDGE_COMPLETION"
            )
            val evaluated = calculateCurrentSnapshotLocked(newSession, now)
            commitStateLocked(evaluated)
            return evaluated
        }
    }

    private fun transitionToCompletedLocked(now: Long): FocusSessionSnapshot {
        val current = currentSession
        val wallNow = clock.wallClockMillis()
        val completedSession = current.copy(
            state = SessionState.COMPLETED,
            accumulatedActiveMillis = current.configuredDurationMillis,
            runningSegmentStartElapsedMillis = null,
            runningSegmentStartWallClockMillis = null,
            pausedSegmentStartElapsedMillis = null,
            lastTransitionElapsedMillis = now,
            lastTransitionName = "COMPLETED",
            lastCompletionTimestamp = wallNow,
            currentMonotonicElapsedMillis = now,
            calculatedElapsedMillis = current.configuredDurationMillis,
            calculatedRemainingMillis = 0L,
            isCompleted = true
        )
        commitStateLocked(completedSession)
        Log.d("StillTimerEngine", "transitionToCompleted: id=${completedSession.sessionId}, completedAtWall=$wallNow")
        return completedSession
    }

    private fun commitStateLocked(session: FocusSessionSnapshot) {
        currentSession = session
        _snapshotFlow.value = session
        persistence?.saveSession(session)
        onStateChanged?.invoke(session)
    }

    private fun calculateCurrentSnapshotLocked(
        snapshot: FocusSessionSnapshot,
        nowElapsed: Long
    ): FocusSessionSnapshot {
        val totalActive: Long
        val isFinished: Boolean

        when (snapshot.state) {
            SessionState.RUNNING -> {
                val start = snapshot.runningSegmentStartElapsedMillis ?: nowElapsed
                val currentSegmentActive = (nowElapsed - start).coerceAtLeast(0L)
                val candidateTotal = snapshot.accumulatedActiveMillis + currentSegmentActive

                if (candidateTotal >= snapshot.configuredDurationMillis) {
                    totalActive = snapshot.configuredDurationMillis
                    isFinished = true
                } else {
                    totalActive = candidateTotal
                    isFinished = false
                }
            }
            SessionState.PAUSED -> {
                totalActive = snapshot.accumulatedActiveMillis.coerceAtMost(snapshot.configuredDurationMillis)
                isFinished = totalActive >= snapshot.configuredDurationMillis
            }
            SessionState.COMPLETED -> {
                totalActive = snapshot.configuredDurationMillis
                isFinished = true
            }
            SessionState.READY, SessionState.CANCELLED -> {
                totalActive = 0L
                isFinished = false
            }
        }

        val remaining = (snapshot.configuredDurationMillis - totalActive).coerceAtLeast(0L)

        return snapshot.copy(
            currentMonotonicElapsedMillis = nowElapsed,
            calculatedElapsedMillis = totalActive,
            calculatedRemainingMillis = remaining,
            isCompleted = isFinished
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: AuthoritativeFocusEngine? = null

        fun getInstance(context: Context): AuthoritativeFocusEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AuthoritativeFocusEngine(
                    clock = SystemMonotonicClock(),
                    persistence = SessionPersistence(context.applicationContext)
                ).also { INSTANCE = it }
            }
        }
    }
}

/**
 * Persistence layer for AuthoritativeFocusEngine.
 * Handles process death and safe recovery after device reboots.
 */
class SessionPersistence(context: Context) : FocusSessionPersistence {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("still_authoritative_session_store", Context.MODE_PRIVATE)

    override fun saveSession(session: FocusSessionSnapshot) {
        prefs.edit()
            .putString(KEY_SESSION_ID, session.sessionId)
            .putString(KEY_MODE, session.mode)
            .putString(KEY_STATE, session.state.name)
            .putLong(KEY_CONFIGURED_DURATION, session.configuredDurationMillis)
            .putLong(KEY_SEGMENT_START_ELAPSED, session.runningSegmentStartElapsedMillis ?: -1L)
            .putLong(KEY_SEGMENT_START_WALL, session.runningSegmentStartWallClockMillis ?: -1L)
            .putLong(KEY_ACC_ACTIVE, session.accumulatedActiveMillis)
            .putLong(KEY_ACC_PAUSED, session.accumulatedPausedMillis)
            .putLong(KEY_PAUSED_START_ELAPSED, session.pausedSegmentStartElapsedMillis ?: -1L)
            .putLong(KEY_LAST_TRANSITION_ELAPSED, session.lastTransitionElapsedMillis)
            .putString(KEY_LAST_TRANSITION_NAME, session.lastTransitionName)
            .putLong(KEY_LAST_COMPLETION_TIMESTAMP, session.lastCompletionTimestamp)
            .apply()
    }

    override fun loadSession(clock: MonotonicClock): FocusSessionSnapshot? {
        val sessionId = prefs.getString(KEY_SESSION_ID, null) ?: return null
        val mode = prefs.getString(KEY_MODE, "FOCUS") ?: "FOCUS"
        val stateStr = prefs.getString(KEY_STATE, SessionState.READY.name) ?: SessionState.READY.name
        val configuredDuration = prefs.getLong(KEY_CONFIGURED_DURATION, 25 * 60 * 1000L)
        val segmentStartElapsedRaw = prefs.getLong(KEY_SEGMENT_START_ELAPSED, -1L)
        val segmentStartWallRaw = prefs.getLong(KEY_SEGMENT_START_WALL, -1L)
        val accActive = prefs.getLong(KEY_ACC_ACTIVE, 0L)
        val accPaused = prefs.getLong(KEY_ACC_PAUSED, 0L)
        val pausedStartRaw = prefs.getLong(KEY_PAUSED_START_ELAPSED, -1L)
        val lastTransitionElapsed = prefs.getLong(KEY_LAST_TRANSITION_ELAPSED, 0L)
        val lastTransitionName = prefs.getString(KEY_LAST_TRANSITION_NAME, "RESTORED") ?: "RESTORED"
        val lastCompletion = prefs.getLong(KEY_LAST_COMPLETION_TIMESTAMP, 0L)

        val savedState = try {
            SessionState.valueOf(stateStr)
        } catch (e: Exception) {
            SessionState.READY
        }

        val segmentStartElapsed = if (segmentStartElapsedRaw >= 0L) segmentStartElapsedRaw else null
        val segmentStartWall = if (segmentStartWallRaw >= 0L) segmentStartWallRaw else null
        val pausedStart = if (pausedStartRaw >= 0L) pausedStartRaw else null

        val nowElapsed = clock.elapsedRealtimeMillis()
        val nowWall = clock.wallClockMillis()

        // Device Reboot Detection (PART M):
        // Monotonic clock resets to 0 upon reboot.
        // If elapsed time is less than saved running start time, or saved wall time is in the future,
        // device reboot has occurred.
        val hasRebooted = (segmentStartElapsed != null && nowElapsed < segmentStartElapsed) ||
                (segmentStartWall != null && nowWall < segmentStartWall - 10_000L)

        if (hasRebooted && savedState == SessionState.RUNNING) {
            Log.w("SessionPersistence", "Device reboot detected during RUNNING session. Recovering safely to PAUSED state.")
            return FocusSessionSnapshot(
                sessionId = sessionId,
                mode = mode,
                state = SessionState.PAUSED,
                configuredDurationMillis = configuredDuration,
                runningSegmentStartElapsedMillis = null,
                runningSegmentStartWallClockMillis = null,
                accumulatedActiveMillis = accActive.coerceAtMost(configuredDuration),
                accumulatedPausedMillis = accPaused,
                pausedSegmentStartElapsedMillis = nowElapsed,
                lastTransitionElapsedMillis = nowElapsed,
                lastTransitionName = "REBOOT_RECOVERY_PAUSED",
                lastCompletionTimestamp = lastCompletion
            )
        }

        return FocusSessionSnapshot(
            sessionId = sessionId,
            mode = mode,
            state = savedState,
            configuredDurationMillis = configuredDuration,
            runningSegmentStartElapsedMillis = segmentStartElapsed,
            runningSegmentStartWallClockMillis = segmentStartWall,
            accumulatedActiveMillis = accActive,
            accumulatedPausedMillis = accPaused,
            pausedSegmentStartElapsedMillis = pausedStart,
            lastTransitionElapsedMillis = lastTransitionElapsed,
            lastTransitionName = lastTransitionName,
            lastCompletionTimestamp = lastCompletion
        )
    }

    override fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val KEY_SESSION_ID = "session_id"
        private const val KEY_MODE = "session_mode"
        private const val KEY_STATE = "session_state"
        private const val KEY_CONFIGURED_DURATION = "configured_duration"
        private const val KEY_SEGMENT_START_ELAPSED = "segment_start_elapsed"
        private const val KEY_SEGMENT_START_WALL = "segment_start_wall"
        private const val KEY_ACC_ACTIVE = "acc_active"
        private const val KEY_ACC_PAUSED = "acc_paused"
        private const val KEY_PAUSED_START_ELAPSED = "paused_start_elapsed"
        private const val KEY_LAST_TRANSITION_ELAPSED = "last_transition_elapsed"
        private const val KEY_LAST_TRANSITION_NAME = "last_transition_name"
        private const val KEY_LAST_COMPLETION_TIMESTAMP = "last_completion_timestamp"
    }
}
