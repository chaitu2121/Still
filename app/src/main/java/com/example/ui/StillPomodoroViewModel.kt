package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ZenAudioEngine
import com.example.data.AppDatabase
import com.example.data.PomodoroPreferences
import com.example.data.PomodoroRepository
import com.example.data.PomodoroSettings
import com.example.data.SessionEntity
import com.example.data.TaskEntity
import com.example.haptics.StillHapticEngine
import com.example.notifications.NotificationCoordinator
import com.example.notifications.SessionActionEvent
import com.example.ritual.BreathHapticEngine
import com.example.ritual.PreFocusRitualController
import com.example.ritual.RitualState
import com.example.sensor.AndroidOrientationSensorSource
import com.example.sensor.CoordinatorDiagnostics
import com.example.sensor.FlipToStillCoordinator
import com.example.sensor.FlipToStillState
import com.example.sensor.OrientationDiagnostics
import com.example.sensor.OrientationEngine
import com.example.sensor.OrientationZone
import com.example.sensor.PhysicalFlipState
import com.example.time.AuthoritativeFocusEngine
import com.example.time.FocusSessionSnapshot
import com.example.time.SessionState
import com.example.ui.components.TimerMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class TimerUiState(
    val currentMode: TimerMode = TimerMode.FOCUS,
    val secondsRemaining: Int = 25 * 60,
    val totalDurationSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val completedCycles: Int = 0,
    val activeTask: TaskEntity? = null,
    val selectedTab: Int = 0, // 0 = Timer, 1 = Tasks, 2 = Stats
    val physicalFlipState: PhysicalFlipState = PhysicalFlipState.UNCERTAIN,
    val coordinatorState: FlipToStillState = FlipToStillState.IDLE,
    val isGracePeriodActive: Boolean = false,
    val graceSecondsRemaining: Int = 10,
    val currentSessionPickUps: Int = 0,
    val currentSessionResistedInterruptions: Int = 0,
    val wasFlipUsedInCurrentSession: Boolean = false,
    val orientationDiagnostics: OrientationDiagnostics = OrientationDiagnostics(),
    val coordinatorDiagnostics: CoordinatorDiagnostics = CoordinatorDiagnostics(),
    val ritualState: RitualState = RitualState(),
    val authoritativeSnapshot: FocusSessionSnapshot = FocusSessionSnapshot()
)

class StillPomodoroViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val preferences = PomodoroPreferences(application)
    private val repository = PomodoroRepository(database.taskDao(), database.sessionDao(), preferences)

    val audioEngine = ZenAudioEngine(viewModelScope)
    val hapticEngine = StillHapticEngine(application)
    val notificationCoordinator = NotificationCoordinator.getInstance(application)
    val focusEngine = AuthoritativeFocusEngine.getInstance(application)

    val ritualHapticEngine = BreathHapticEngine(application)
    val ritualController = PreFocusRitualController(
        scope = viewModelScope,
        hapticEngine = ritualHapticEngine,
        onStartFocusSession = {
            startTimerInternal(isFlipTriggered = false)
        },
        onPlayCompletionChime = {
            if (settings.value.soundEnabled && settings.value.preFocusSoundEnabled) {
                audioEngine.playSingingBowlChime(true)
            }
        }
    )

    private val sensorSource = AndroidOrientationSensorSource(application)
    private val orientationEngine = OrientationEngine(sensorSource, viewModelScope)

    val tasks: StateFlow<List<TaskEntity>> = repository.allTasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<SessionEntity>> = repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<PomodoroSettings> = repository.settings

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    // Milestone trigger states for current session
    private var milestone25Triggered = false
    private var milestone50Triggered = false
    private var milestone75Triggered = false

    private val coordinator = FlipToStillCoordinator(
        orientationEngine = orientationEngine,
        hapticEngine = hapticEngine,
        audioEngine = audioEngine,
        scope = viewModelScope,
        onStartTimer = {
            startTimerInternal(isFlipTriggered = true)
        },
        onPauseTimer = {
            pauseTimerInternal(isFlipTriggered = true)
        },
        onIncrementResistedInterruption = {
            val count = _uiState.value.currentSessionResistedInterruptions + 1
            _uiState.value = _uiState.value.copy(currentSessionResistedInterruptions = count)
        },
        onIncrementPickup = {
            val count = _uiState.value.currentSessionPickUps + 1
            _uiState.value = _uiState.value.copy(currentSessionPickUps = count)
        }
    )

    init {
        // Initialize or restore authoritative timer from single source of truth
        val savedSnapshot = focusEngine.getSnapshot()
        if (savedSnapshot.state == SessionState.RUNNING || savedSnapshot.state == SessionState.PAUSED) {
            val modeEnum = try {
                TimerMode.valueOf(savedSnapshot.mode)
            } catch (e: Exception) {
                TimerMode.FOCUS
            }
            _uiState.value = _uiState.value.copy(
                currentMode = modeEnum,
                secondsRemaining = savedSnapshot.remainingSeconds,
                totalDurationSeconds = savedSnapshot.totalDurationSeconds,
                isRunning = savedSnapshot.isRunning,
                authoritativeSnapshot = savedSnapshot
            )
            if (savedSnapshot.isRunning) {
                startTickerLoop()
                notificationCoordinator.updateLiveSessionNotification(savedSnapshot)
            }
        } else {
            val initialFocusSecs = settings.value.focusDurationMinutes * 60
            val snapshot = focusEngine.reset(initialFocusSecs * 1000L, TimerMode.FOCUS.name)
            _uiState.value = _uiState.value.copy(
                secondsRemaining = initialFocusSecs,
                totalDurationSeconds = initialFocusSecs,
                authoritativeSnapshot = snapshot
            )
        }

        // Observe ritual state and propagate to uiState
        viewModelScope.launch {
            ritualController.state.collect { rState ->
                _uiState.value = _uiState.value.copy(ritualState = rState)
            }
        }

        // Observe settings changes
        viewModelScope.launch {
            settings.collect { currentSettings ->
                coordinator.updateSettings(currentSettings)
                ritualController.isHapticsEnabled = currentSettings.hapticsEnabled && currentSettings.preFocusHapticsEnabled
                ritualController.isSoundEnabled = currentSettings.soundEnabled && currentSettings.preFocusSoundEnabled
            }
        }

        // Observe notification coordinator actions (e.g., from Android notifications or Live Alert capsule)
        viewModelScope.launch {
            notificationCoordinator.sessionActionEvents.collect { event ->
                when (event) {
                    is SessionActionEvent.PauseSessionRequested -> {
                        pauseTimerInternal(isFlipTriggered = false)
                    }
                    is SessionActionEvent.ResumeSessionRequested -> {
                        startTimerInternal(isFlipTriggered = false)
                    }
                    is SessionActionEvent.ResetSessionRequested -> {
                        resetTimer()
                    }
                    is SessionActionEvent.StartBreakRequested -> {
                        val nextMode = if ((_uiState.value.completedCycles + 1) % settings.value.longBreakInterval == 0) {
                            TimerMode.LONG_BREAK
                        } else {
                            TimerMode.SHORT_BREAK
                        }
                        setMode(nextMode)
                        startTimer()
                    }
                    is SessionActionEvent.StartFocusRequested -> {
                        setMode(TimerMode.FOCUS)
                        startTimer()
                    }
                    is SessionActionEvent.SessionCompletedInBackground -> {
                        if (event.mode == "FOCUS") {
                            val nextMode = if ((_uiState.value.completedCycles + 1) % settings.value.longBreakInterval == 0) {
                                TimerMode.LONG_BREAK
                            } else {
                                TimerMode.SHORT_BREAK
                            }
                            setMode(nextMode)
                        } else {
                            setMode(TimerMode.FOCUS)
                        }
                    }
                }
            }
        }

        // Observe orientation diagnostics
        viewModelScope.launch {
            orientationEngine.diagnostics.collect { diag ->
                _uiState.value = _uiState.value.copy(
                    physicalFlipState = diag.confirmedZone,
                    orientationDiagnostics = diag
                )
            }
        }

        // Observe coordinator state & diagnostics
        viewModelScope.launch {
            coordinator.coordinatorState.collect { state ->
                val isGrace = (state == FlipToStillState.GRACE_WINDOW)
                _uiState.value = _uiState.value.copy(
                    coordinatorState = state,
                    isGracePeriodActive = isGrace
                )
            }
        }

        viewModelScope.launch {
            coordinator.diagnostics.collect { coordDiag ->
                _uiState.value = _uiState.value.copy(
                    coordinatorDiagnostics = coordDiag,
                    graceSecondsRemaining = coordDiag.graceSecondsRemaining
                )
            }
        }

        notifyCoordinatorTimerContext()
    }

    private fun notifyCoordinatorTimerContext() {
        coordinator.onTimerContextChanged(
            inFocusMode = _uiState.value.currentMode == TimerMode.FOCUS,
            running = _uiState.value.isRunning
        )
    }

    fun takeIntentionalBreak() {
        coordinator.takeIntentionalBreak()
    }

    fun resumeFromGraceManually() {
        coordinator.resumeFromGraceManually()
    }

    fun setSelectedTab(tabIndex: Int) {
        _uiState.value = _uiState.value.copy(selectedTab = tabIndex)
    }

    fun togglePlayPause() {
        if (_uiState.value.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun onAppResumed() {
        reconcileWithEngine()
        val snapshot = focusEngine.getSnapshot()
        if (snapshot.isRunning && timerJob?.isActive != true) {
            startTickerLoop()
        }
    }

    private var lastLiveAlertMinute: Int = -1

    private fun reconcileWithEngine() {
        val snapshot = focusEngine.getSnapshot()
        _uiState.value = _uiState.value.copy(
            secondsRemaining = snapshot.remainingSeconds,
            totalDurationSeconds = snapshot.totalDurationSeconds,
            isRunning = snapshot.isRunning,
            authoritativeSnapshot = snapshot
        )

        if (snapshot.isCompleted) {
            timerJob?.cancel()
            timerJob = null
            lastLiveAlertMinute = -1
            onSessionCompleted()
        } else if (snapshot.isRunning) {
            checkMilestoneSignals(snapshot.remainingSeconds, snapshot.totalDurationSeconds)
            val currentMinute = snapshot.remainingSeconds / 60
            if (currentMinute != lastLiveAlertMinute) {
                lastLiveAlertMinute = currentMinute
                notificationCoordinator.updateLiveSessionNotification(
                    snapshot = snapshot,
                    taskTitle = _uiState.value.activeTask?.title
                )
            }
        }
    }

    private fun startTickerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isRunning) {
                delay(250) // Frequent enough for responsive UI without drift or battery drain
                reconcileWithEngine()
            }
        }
    }

    fun startTimer() {
        if (_uiState.value.currentMode == TimerMode.FOCUS &&
            settings.value.preFocusRitualEnabled &&
            !_uiState.value.isRunning &&
            !_uiState.value.ritualState.isArmedOrActive &&
            _uiState.value.secondsRemaining == _uiState.value.totalDurationSeconds
        ) {
            ritualController.isHapticsEnabled = settings.value.hapticsEnabled && settings.value.preFocusHapticsEnabled
            ritualController.isSoundEnabled = settings.value.soundEnabled && settings.value.preFocusSoundEnabled
            ritualController.arm()
            return
        }
        startTimerInternal(isFlipTriggered = false)
    }

    private fun startTimerInternal(isFlipTriggered: Boolean) {
        if (_uiState.value.isRunning) return
        if (_uiState.value.ritualState.isArmedOrActive) {
            ritualController.cancel()
        }
        val snapshot = focusEngine.startOrResume()
        _uiState.value = _uiState.value.copy(
            isRunning = true,
            secondsRemaining = snapshot.remainingSeconds,
            totalDurationSeconds = snapshot.totalDurationSeconds,
            wasFlipUsedInCurrentSession = _uiState.value.wasFlipUsedInCurrentSession || isFlipTriggered,
            authoritativeSnapshot = snapshot
        )
        notifyCoordinatorTimerContext()
        notificationCoordinator.onSessionStarted(
            mode = _uiState.value.currentMode.name,
            durationSeconds = snapshot.remainingSeconds
        )
        lastLiveAlertMinute = snapshot.remainingSeconds / 60
        notificationCoordinator.updateLiveSessionNotification(
            snapshot = snapshot,
            taskTitle = _uiState.value.activeTask?.title
        )

        if (!isFlipTriggered) {
            audioEngine.playSoftClick(settings.value.soundEnabled)
            hapticEngine.performSoftClick(settings.value.hapticsEnabled)
        }

        audioEngine.setAmbientSound(
            settings.value.ambientSound,
            settings.value.ambientVolume,
            isRunning = true
        )

        startTickerLoop()
    }

    private fun checkMilestoneSignals(remaining: Int, total: Int) {
        if (_uiState.value.currentMode != TimerMode.FOCUS || total <= 0) return
        val elapsed = total - remaining
        val percent = (elapsed * 100) / total

        if (percent >= 25 && !milestone25Triggered) {
            milestone25Triggered = true
            if (settings.value.hapticMilestonesEnabled) {
                hapticEngine.performMilestone(25, settings.value.hapticsEnabled)
            }
            if (settings.value.flipSoundSignalsEnabled && settings.value.soundEnabled) {
                audioEngine.playMilestoneCue(25)
            }
        } else if (percent >= 50 && !milestone50Triggered) {
            milestone50Triggered = true
            if (settings.value.hapticMilestonesEnabled) {
                hapticEngine.performMilestone(50, settings.value.hapticsEnabled)
            }
            if (settings.value.flipSoundSignalsEnabled && settings.value.soundEnabled) {
                audioEngine.playMilestoneCue(50)
            }
        } else if (percent >= 75 && !milestone75Triggered) {
            milestone75Triggered = true
            if (settings.value.hapticMilestonesEnabled) {
                hapticEngine.performMilestone(75, settings.value.hapticsEnabled)
            }
            if (settings.value.flipSoundSignalsEnabled && settings.value.soundEnabled) {
                audioEngine.playMilestoneCue(75)
            }
        }
    }

    private fun resetMilestones() {
        milestone25Triggered = false
        milestone50Triggered = false
        milestone75Triggered = false
    }

    fun pauseTimer() {
        pauseTimerInternal(isFlipTriggered = false)
    }

    private fun pauseTimerInternal(isFlipTriggered: Boolean) {
        if (_uiState.value.ritualState.isArmedOrActive) {
            ritualController.cancel()
        }
        if (!_uiState.value.isRunning) return
        val snapshot = focusEngine.pause()
        _uiState.value = _uiState.value.copy(
            isRunning = false,
            secondsRemaining = snapshot.remainingSeconds,
            totalDurationSeconds = snapshot.totalDurationSeconds,
            authoritativeSnapshot = snapshot
        )
        timerJob?.cancel()
        timerJob = null
        notifyCoordinatorTimerContext()
        notificationCoordinator.onSessionPausedOrReset()
        notificationCoordinator.updateLiveSessionNotification(
            snapshot = snapshot,
            taskTitle = _uiState.value.activeTask?.title
        )

        if (!isFlipTriggered) {
            audioEngine.playSoftClick(settings.value.soundEnabled)
            hapticEngine.performSoftClick(settings.value.hapticsEnabled)
        }

        audioEngine.setAmbientSound(
            settings.value.ambientSound,
            settings.value.ambientVolume,
            isRunning = false
        )
    }

    fun resetTimer() {
        ritualController.reset()
        if (_uiState.value.isRunning) {
            pauseTimer()
        }
        resetMilestones()
        notificationCoordinator.onSessionPausedOrReset()
        notificationCoordinator.dismissAllSessionNotifications()
        val duration = getDurationForMode(_uiState.value.currentMode) * 60
        val snapshot = focusEngine.reset(duration * 1000L, _uiState.value.currentMode.name)
        _uiState.value = _uiState.value.copy(
            secondsRemaining = snapshot.remainingSeconds,
            totalDurationSeconds = snapshot.totalDurationSeconds,
            isRunning = false,
            currentSessionPickUps = 0,
            currentSessionResistedInterruptions = 0,
            wasFlipUsedInCurrentSession = false,
            authoritativeSnapshot = snapshot
        )
        notifyCoordinatorTimerContext()
    }

    fun onRitualDotTouchDown() {
        ritualController.onTouchDown()
    }

    fun onRitualDotTouchUp() {
        ritualController.onTouchUp()
    }

    fun skipPreFocusRitual() {
        ritualController.skip()
    }

    fun cancelPreFocusRitual() {
        ritualController.cancel()
    }

    fun completePreFocusOnboarding() {
        preferences.updateSettings(settings.value.copy(hasSeenPreFocusOnboarding = true))
    }

    fun adjustSeconds(deltaSeconds: Int) {
        val snapshot = focusEngine.adjustDuration(deltaSeconds * 1000L)
        _uiState.value = _uiState.value.copy(
            secondsRemaining = snapshot.remainingSeconds,
            totalDurationSeconds = snapshot.totalDurationSeconds,
            authoritativeSnapshot = snapshot
        )
        if (snapshot.isRunning || snapshot.state == SessionState.PAUSED) {
            notificationCoordinator.updateLiveSessionNotification(
                snapshot = snapshot,
                taskTitle = _uiState.value.activeTask?.title
            )
        }
    }

    fun setMode(mode: TimerMode) {
        if (_uiState.value.isRunning) {
            pauseTimer()
        }
        resetMilestones()
        notificationCoordinator.dismissAllSessionNotifications()
        val duration = getDurationForMode(mode) * 60
        val snapshot = focusEngine.reset(duration * 1000L, mode.name)
        _uiState.value = _uiState.value.copy(
            currentMode = mode,
            secondsRemaining = snapshot.remainingSeconds,
            totalDurationSeconds = snapshot.totalDurationSeconds,
            isRunning = false,
            currentSessionPickUps = 0,
            currentSessionResistedInterruptions = 0,
            wasFlipUsedInCurrentSession = false,
            authoritativeSnapshot = snapshot
        )
        notifyCoordinatorTimerContext()
    }

    fun skipMode() {
        if (_uiState.value.isRunning) {
            pauseTimer()
        }
        val nextMode = when (_uiState.value.currentMode) {
            TimerMode.FOCUS -> {
                val nextCycle = _uiState.value.completedCycles + 1
                if (nextCycle % settings.value.longBreakInterval == 0) TimerMode.LONG_BREAK else TimerMode.SHORT_BREAK
            }
            TimerMode.SHORT_BREAK, TimerMode.LONG_BREAK -> TimerMode.FOCUS
        }
        setMode(nextMode)
    }

    private fun onSessionCompleted() {
        coordinator.onSessionCompleted()
        audioEngine.setAmbientSound(
            settings.value.ambientSound,
            settings.value.ambientVolume,
            isRunning = false
        )

        val current = _uiState.value
        val isFocus = (current.currentMode == TimerMode.FOCUS)

        // Notify notification coordinator (will notify user if backgrounded/screen locked, and cancel background alarms)
        notificationCoordinator.onSessionCompletedForeground(
            isFocusMode = isFocus,
            taskTitle = current.activeTask?.title
        )
        notificationCoordinator.dismissLiveSessionNotification()
        focusEngine.acknowledgeCompletion()

        if (isFocus) {
            val focusMinutes = current.totalDurationSeconds / 60
            val activeTask = current.activeTask

            // Record session in database with mindful metrics
            viewModelScope.launch {
                repository.recordSession(
                    SessionEntity(
                        sessionType = "FOCUS",
                        durationMinutes = focusMinutes,
                        taskId = activeTask?.id,
                        taskTitle = activeTask?.title,
                        pickUpCount = current.currentSessionPickUps,
                        resistedInterruptionCount = current.currentSessionResistedInterruptions,
                        wasFlipToStillUsed = current.wasFlipUsedInCurrentSession || settings.value.flipToStillEnabled
                    )
                )
                // Increment task completed pomodoro
                if (activeTask != null) {
                    repository.incrementTaskPomodoro(activeTask.id)
                }
            }

            val newCycles = current.completedCycles + 1
            val nextMode = if (newCycles % settings.value.longBreakInterval == 0) {
                TimerMode.LONG_BREAK
            } else {
                TimerMode.SHORT_BREAK
            }

            val nextDuration = getDurationForMode(nextMode) * 60
            val nextSnapshot = focusEngine.reset(nextDuration * 1000L, nextMode.name)
            resetMilestones()
            _uiState.value = current.copy(
                currentMode = nextMode,
                completedCycles = newCycles,
                secondsRemaining = nextSnapshot.remainingSeconds,
                totalDurationSeconds = nextSnapshot.totalDurationSeconds,
                isRunning = false,
                currentSessionPickUps = 0,
                currentSessionResistedInterruptions = 0,
                wasFlipUsedInCurrentSession = false,
                authoritativeSnapshot = nextSnapshot
            )
            notifyCoordinatorTimerContext()

            if (settings.value.autoStartBreaks) {
                startTimer()
            }
        } else {
            // Break completed -> Transition to focus
            val nextDuration = settings.value.focusDurationMinutes * 60
            val nextSnapshot = focusEngine.reset(nextDuration * 1000L, TimerMode.FOCUS.name)
            resetMilestones()
            _uiState.value = current.copy(
                currentMode = TimerMode.FOCUS,
                secondsRemaining = nextSnapshot.remainingSeconds,
                totalDurationSeconds = nextSnapshot.totalDurationSeconds,
                isRunning = false,
                currentSessionPickUps = 0,
                currentSessionResistedInterruptions = 0,
                wasFlipUsedInCurrentSession = false,
                authoritativeSnapshot = nextSnapshot
            )
            notifyCoordinatorTimerContext()

            if (settings.value.autoStartFocus) {
                startTimer()
            }
        }
    }

    private fun getDurationForMode(mode: TimerMode): Int {
        return when (mode) {
            TimerMode.FOCUS -> settings.value.focusDurationMinutes
            TimerMode.SHORT_BREAK -> settings.value.shortBreakDurationMinutes
            TimerMode.LONG_BREAK -> settings.value.longBreakDurationMinutes
        }
    }

    // Task Management
    fun selectActiveTask(task: TaskEntity) {
        _uiState.value = _uiState.value.copy(activeTask = task)
    }

    fun clearActiveTask() {
        _uiState.value = _uiState.value.copy(activeTask = null)
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val updated = task.copy(isCompleted = !task.isCompleted)
            repository.updateTask(updated)
            if (_uiState.value.activeTask?.id == task.id) {
                _uiState.value = _uiState.value.copy(activeTask = updated)
            }
        }
    }

    fun addNewTask(title: String, estimatedPomodoros: Int, notes: String) {
        viewModelScope.launch {
            val newTask = TaskEntity(
                title = title,
                estimatedPomodoros = estimatedPomodoros,
                notes = notes
            )
            val id = repository.insertTask(newTask)
            if (_uiState.value.activeTask == null) {
                _uiState.value = _uiState.value.copy(activeTask = newTask.copy(id = id))
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            repository.deleteTask(task)
            if (_uiState.value.activeTask?.id == task.id) {
                clearActiveTask()
            }
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
            if (_uiState.value.activeTask?.isCompleted == true) {
                clearActiveTask()
            }
        }
    }

    // Settings
    fun updateSettings(newSettings: PomodoroSettings) {
        repository.updateSettings(newSettings)
        notificationCoordinator.syncReminderSchedule()
        if (!_uiState.value.isRunning) {
            val duration = getDurationForMode(_uiState.value.currentMode) * 60
            val snapshot = focusEngine.reset(duration * 1000L, _uiState.value.currentMode.name)
            _uiState.value = _uiState.value.copy(
                secondsRemaining = snapshot.remainingSeconds,
                totalDurationSeconds = snapshot.totalDurationSeconds,
                authoritativeSnapshot = snapshot
            )
        }
        notifyCoordinatorTimerContext()
    }

    fun enableFlipToStillWithOnboarding() {
        val current = settings.value
        updateSettings(
            current.copy(
                flipToStillEnabled = true,
                hasSeenFlipToStillOnboarding = true
            )
        )
    }

    fun toggleSound() {
        val current = settings.value
        updateSettings(current.copy(soundEnabled = !current.soundEnabled))
    }

    fun setAmbientSound(type: String, volume: Float) {
        val current = settings.value
        val updated = current.copy(ambientSound = type, ambientVolume = volume)
        updateSettings(updated)
        audioEngine.setAmbientSound(type, volume, isRunning = _uiState.value.isRunning)
    }

    fun setTheme(preset: com.example.ui.theme.ZenThemePreset) {
        val current = settings.value
        updateSettings(current.copy(themePreset = preset.id))
    }

    override fun onCleared() {
        super.onCleared()
        coordinator.release()
        audioEngine.stopAmbient()
        timerJob?.cancel()
        hapticEngine.cancel()
    }
}
