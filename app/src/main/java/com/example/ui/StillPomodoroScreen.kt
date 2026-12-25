package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.sensor.PhysicalFlipState
import com.example.time.SessionState
import com.example.ui.components.ActiveTaskCard
import com.example.ui.components.AmbientSoundDialog
import com.example.ui.components.FlipToStillOnboardingDialog
import com.example.ui.components.GracePeriodOverlay
import com.example.ui.components.LiveAlertCapsule
import com.example.ui.components.ModeSelector
import com.example.ui.components.PreFocusOnboardingDialog
import com.example.ui.components.ProgressRing
import com.example.ui.components.SensorDiagnosticsDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.StatsSection
import com.example.ui.components.StillBrandWordmark
import com.example.ui.components.TaskListSection
import com.example.ui.components.ThemeSelectorDialog
import com.example.ui.components.TimerControls
import com.example.ui.components.TimerMode
import com.example.ui.components.ZenAmbientCanvas
import com.example.ui.theme.ZenThemePreset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StillPomodoroScreen(
    viewModel: StillPomodoroViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    val currentPreset = ZenThemePreset.fromId(settings.themePreset)
    val activeModeColor = uiState.currentMode.getColor(currentPreset)

    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAmbientDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showFlipOnboarding by remember { mutableStateOf(false) }
    var showPreFocusOnboarding by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }

    // Live Alert (Fluid Cloud) Capsule state
    val isSessionActiveOrPaused =
        uiState.authoritativeSnapshot.state == SessionState.RUNNING ||
            uiState.authoritativeSnapshot.state == SessionState.PAUSED ||
            uiState.isRunning
    var isMinimizedToCapsule by remember { mutableStateOf(false) }
    var isCapsuleExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(isSessionActiveOrPaused) {
        if (!isSessionActiveOrPaused) {
            isMinimizedToCapsule = false
            isCapsuleExpanded = false
        }
    }

    val showLiveAlertCapsule = isSessionActiveOrPaused && (uiState.selectedTab != 0 || isMinimizedToCapsule)

    val progress = if (uiState.totalDurationSeconds > 0) {
        1f - (uiState.secondsRemaining.toFloat() / uiState.totalDurationSeconds)
    } else 0f

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(activeModeColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SelfImprovement,
                                contentDescription = "Still",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            StillBrandWordmark(
                                color = MaterialTheme.colorScheme.onBackground,
                                height = 20.dp,
                                width = 58.dp
                            )
                            Text(
                                text = currentPreset.title,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    // Morph into Live Alert Capsule button when session is active on Timer tab
                    if (isSessionActiveOrPaused && uiState.selectedTab == 0) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isMinimizedToCapsule) activeModeColor else Color(0xFF0B0D12),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    isMinimizedToCapsule = !isMinimizedToCapsule
                                    if (!isMinimizedToCapsule) {
                                        isCapsuleExpanded = false
                                    }
                                }
                                .testTag("action_live_alert_capsule")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowUp,
                                    contentDescription = "Morph to Live Alert Capsule",
                                    tint = if (isMinimizedToCapsule) Color.White else activeModeColor,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = if (isMinimizedToCapsule) "Expand" else "Island",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Theme Switcher button
                    IconButton(
                        onClick = { showThemeDialog = true },
                        modifier = Modifier.testTag("action_theme_picker")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "Themes",
                            tint = activeModeColor
                        )
                    }

                    // Soundscapes button
                    IconButton(
                        onClick = { showAmbientDialog = true },
                        modifier = Modifier.testTag("action_ambient_sound")
                    ) {
                        Icon(
                            imageVector = Icons.Default.GraphicEq,
                            contentDescription = "Ambient soundscapes",
                            tint = if (settings.ambientSound != "OFF") activeModeColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Settings button
                    IconButton(
                        onClick = { showSettingsDialog = true },
                        modifier = Modifier.testTag("action_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.92f)
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                modifier = Modifier
                    .navigationBarsPadding()
                    .testTag("bottom_nav")
            ) {
                NavigationBarItem(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.setSelectedTab(0) },
                    icon = { Icon(Icons.Default.Timer, contentDescription = "Timer") },
                    label = { Text("Timer", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeModeColor,
                        indicatorColor = activeModeColor.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_timer")
                )

                NavigationBarItem(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.setSelectedTab(1) },
                    icon = { Icon(Icons.Default.Checklist, contentDescription = "Tasks") },
                    label = {
                        val activeCount = tasks.count { !it.isCompleted }
                        Text(
                            text = if (activeCount > 0) "Tasks ($activeCount)" else "Tasks",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeModeColor,
                        indicatorColor = activeModeColor.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_tasks")
                )

                NavigationBarItem(
                    selected = uiState.selectedTab == 2,
                    onClick = { viewModel.setSelectedTab(2) },
                    icon = { Icon(Icons.Default.BarChart, contentDescription = "Stats") },
                    label = { Text("Stats", fontSize = 11.sp, fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = activeModeColor,
                        indicatorColor = activeModeColor.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("nav_stats")
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Generative Zen Ambient Canvas background
            ZenAmbientCanvas(
                preset = currentPreset,
                isRunning = uiState.isRunning
            )

            AnimatedContent(
                targetState = uiState.selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    0 -> {
                        // Main Timer Screen
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Mode Pills (Focus / Short Break / Long Break)
                            ModeSelector(
                                currentMode = uiState.currentMode,
                                completedCycles = uiState.completedCycles,
                                longBreakInterval = settings.longBreakInterval,
                                preset = currentPreset,
                                onModeSelected = { viewModel.setMode(it) }
                            )

                            // Flip to Still Status Indicator (if enabled)
                            if (settings.flipToStillEnabled && uiState.currentMode == TimerMode.FOCUS) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { showFlipOnboarding = true }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhoneAndroid,
                                            contentDescription = null,
                                            tint = activeModeColor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (uiState.physicalFlipState == PhysicalFlipState.FACE_DOWN) "Phone Face-Down • In Stillness" else "Flip phone face-down to begin focus",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Circular Progress Ring (morphs upward into Live Alert Capsule when minimized)
                            AnimatedVisibility(
                                visible = !isMinimizedToCapsule,
                                enter = scaleIn(
                                    initialScale = 0.35f,
                                    transformOrigin = TransformOrigin(0.5f, 0f),
                                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f)
                                ) + slideInVertically(
                                    initialOffsetY = { -it / 2 },
                                    animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f)
                                ) + fadeIn(),
                                exit = scaleOut(
                                    targetScale = 0.25f,
                                    transformOrigin = TransformOrigin(0.5f, 0f),
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
                                ) + slideOutVertically(
                                    targetOffsetY = { -it / 2 },
                                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
                                ) + fadeOut()
                            ) {
                                ProgressRing(
                                    progress = progress,
                                    secondsRemaining = uiState.secondsRemaining,
                                    isRunning = uiState.isRunning,
                                    mode = uiState.currentMode,
                                    modeColor = activeModeColor,
                                    activeTaskTitle = uiState.activeTask?.title,
                                    onRingClick = { viewModel.togglePlayPause() },
                                    onAdjustTime = { viewModel.adjustSeconds(it) },
                                    ritualState = uiState.ritualState,
                                    onRitualDotTouchDown = { viewModel.onRitualDotTouchDown() },
                                    onRitualDotTouchUp = { viewModel.onRitualDotTouchUp() },
                                    onSkipRitual = { viewModel.skipPreFocusRitual() }
                                )
                            }

                            if (isMinimizedToCapsule) {
                                Spacer(modifier = Modifier.height(96.dp))
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable {
                                            isMinimizedToCapsule = false
                                            isCapsuleExpanded = false
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "Live Alert Active Above",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onBackground
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Tap the floating obsidian island or tap here to expand the full ritual ring.",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(64.dp))
                            }

                            Spacer(modifier = Modifier.height(20.dp))

                            // Controls (Reset, Play/Pause, Skip, Quick sounds)
                            TimerControls(
                                isRunning = uiState.isRunning,
                                mode = uiState.currentMode,
                                modeColor = activeModeColor,
                                soundEnabled = settings.soundEnabled,
                                ambientSound = settings.ambientSound,
                                onTogglePlayPause = { viewModel.togglePlayPause() },
                                onReset = { viewModel.resetTimer() },
                                onSkip = { viewModel.skipMode() },
                                onToggleSound = { viewModel.toggleSound() },
                                onOpenAmbientSheet = { showAmbientDialog = true }
                            )

                            Spacer(modifier = Modifier.height(20.dp))

                            // Active Task Focus Card
                            ActiveTaskCard(
                                activeTask = uiState.activeTask,
                                onToggleTaskCompletion = { viewModel.toggleTaskCompletion(it) },
                                onClearActiveTask = { viewModel.clearActiveTask() },
                                onOpenAddTask = { viewModel.setSelectedTab(1) }
                            )

                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }

                    1 -> {
                        val topCapsuleSpacing by animateDpAsState(
                            targetValue = if (showLiveAlertCapsule) 62.dp else 12.dp,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                            label = "tasksTopCapsuleSpacing"
                        )
                        // Tasks Screen
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = 18.dp,
                                    end = 18.dp,
                                    top = topCapsuleSpacing,
                                    bottom = 12.dp
                                )
                        ) {
                            // Current Active Task banner at top
                            if (uiState.activeTask != null) {
                                ActiveTaskCard(
                                    activeTask = uiState.activeTask,
                                    onToggleTaskCompletion = { viewModel.toggleTaskCompletion(it) },
                                    onClearActiveTask = { viewModel.clearActiveTask() },
                                    onOpenAddTask = {}
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            TaskListSection(
                                tasks = tasks,
                                activeTaskId = uiState.activeTask?.id,
                                onSelectActiveTask = {
                                    viewModel.selectActiveTask(it)
                                    viewModel.setSelectedTab(0)
                                },
                                onToggleTaskCompletion = { viewModel.toggleTaskCompletion(it) },
                                onDeleteTask = { viewModel.deleteTask(it) },
                                onClearCompletedTasks = { viewModel.clearCompletedTasks() },
                                onAddNewTask = { title, est, notes ->
                                    viewModel.addNewTask(title, est, notes)
                                }
                            )

                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }

                    2 -> {
                        val topCapsuleSpacing by animateDpAsState(
                            targetValue = if (showLiveAlertCapsule) 62.dp else 12.dp,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = 360f),
                            label = "statsTopCapsuleSpacing"
                        )
                        // Stats & Mindfulness Screen
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(
                                    start = 18.dp,
                                    end = 18.dp,
                                    top = topCapsuleSpacing,
                                    bottom = 12.dp
                                )
                        ) {
                            StatsSection(sessions = sessions)
                            Spacer(modifier = Modifier.height(24.dp))
                        }
                    }
                }
            }

            // OPPO ColorOS 15/16 Inspired Morphing Live Alert Dynamic Capsule (Top Center)
            LiveAlertCapsule(
                visible = showLiveAlertCapsule,
                isExpanded = isCapsuleExpanded,
                onToggleExpanded = { isCapsuleExpanded = !isCapsuleExpanded },
                mode = uiState.currentMode,
                modeColor = activeModeColor,
                secondsRemaining = uiState.secondsRemaining,
                totalDurationSeconds = uiState.totalDurationSeconds,
                isRunning = uiState.isRunning,
                activeTaskTitle = uiState.activeTask?.title,
                ambientSound = settings.ambientSound,
                onTogglePlayPause = { viewModel.togglePlayPause() },
                onReset = {
                    isMinimizedToCapsule = false
                    isCapsuleExpanded = false
                    viewModel.resetTimer()
                },
                onReturnToTimer = {
                    isMinimizedToCapsule = false
                    isCapsuleExpanded = false
                    viewModel.setSelectedTab(0)
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
            )

            // Grace Period Overlay (appears seamlessly when phone is picked up during active focus)
            GracePeriodOverlay(
                visible = uiState.isGracePeriodActive,
                secondsRemaining = uiState.graceSecondsRemaining,
                totalGraceSeconds = settings.gracePeriodSeconds,
                preset = currentPreset,
                onIntentionalBreak = { viewModel.takeIntentionalBreak() },
                onResumeManually = { viewModel.resumeFromGraceManually() }
            )
        }
    }

    // Theme Selector Dialog
    if (showThemeDialog) {
        ThemeSelectorDialog(
            currentThemeId = settings.themePreset,
            onDismiss = { showThemeDialog = false },
            onThemeSelected = { newPreset ->
                viewModel.setTheme(newPreset)
            }
        )
    }

    // Settings Dialog
    if (showSettingsDialog) {
        SettingsDialog(
            currentSettings = settings,
            onDismiss = { showSettingsDialog = false },
            onOpenThemeSelector = { showThemeDialog = true },
            onOpenFlipOnboarding = { showFlipOnboarding = true },
            onOpenPreFocusOnboarding = { showPreFocusOnboarding = true },
            onOpenDiagnostics = { showDiagnosticsDialog = true },
            onSaveSettings = { viewModel.updateSettings(it) }
        )
    }

    // Hardware Sensor Diagnostics Dialog
    if (showDiagnosticsDialog) {
        SensorDiagnosticsDialog(
            orientationDiag = uiState.orientationDiagnostics,
            coordinatorDiag = uiState.coordinatorDiagnostics,
            isTimerRunning = uiState.isRunning,
            onDismiss = { showDiagnosticsDialog = false },
            ritualHapticEngine = viewModel.ritualHapticEngine,
            stillHapticEngine = viewModel.hapticEngine,
            ritualState = uiState.ritualState,
            authoritativeSnapshot = uiState.authoritativeSnapshot,
            onTestChime = { viewModel.audioEngine.playSingingBowlChime(true) }
        )
    }

    // Pre-Focus Breath Ritual 3-step Guide Dialog
    if (showPreFocusOnboarding) {
        PreFocusOnboardingDialog(
            accentColor = activeModeColor,
            onDismiss = { showPreFocusOnboarding = false },
            onComplete = {
                viewModel.completePreFocusOnboarding()
                showPreFocusOnboarding = false
            }
        )
    }

    // Flip to Still 5-step Onboarding Dialog
    if (showFlipOnboarding) {
        FlipToStillOnboardingDialog(
            preset = currentPreset,
            onDismiss = { showFlipOnboarding = false },
            onEnableAndDismiss = {
                viewModel.enableFlipToStillWithOnboarding()
                showFlipOnboarding = false
            }
        )
    }

    // Ambient Sound Picker Dialog
    if (showAmbientDialog) {
        AmbientSoundDialog(
            currentSound = settings.ambientSound,
            currentVolume = settings.ambientVolume,
            onDismiss = { showAmbientDialog = false },
            onSoundSelected = { type, volume ->
                viewModel.setAmbientSound(type, volume)
            }
        )
    }
}
