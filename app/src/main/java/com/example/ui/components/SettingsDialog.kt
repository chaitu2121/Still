package com.example.ui.components

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PomodoroSettings
import com.example.notifications.NotificationCoordinator
import kotlin.math.roundToInt

@Composable
fun SettingsDialog(
    currentSettings: PomodoroSettings,
    onDismiss: () -> Unit,
    onOpenThemeSelector: () -> Unit,
    onOpenFlipOnboarding: () -> Unit,
    onOpenPreFocusOnboarding: (() -> Unit)? = null,
    onOpenDiagnostics: (() -> Unit)? = null,
    onSaveSettings: (PomodoroSettings) -> Unit
) {
    var focusDuration by remember { mutableFloatStateOf(currentSettings.focusDurationMinutes.toFloat()) }
    var shortBreakDuration by remember { mutableFloatStateOf(currentSettings.shortBreakDurationMinutes.toFloat()) }
    var longBreakDuration by remember { mutableFloatStateOf(currentSettings.longBreakDurationMinutes.toFloat()) }
    var longBreakInterval by remember { mutableFloatStateOf(currentSettings.longBreakInterval.toFloat()) }
    var soundEnabled by remember { mutableStateOf(currentSettings.soundEnabled) }
    var autoStartBreaks by remember { mutableStateOf(currentSettings.autoStartBreaks) }
    var autoStartFocus by remember { mutableStateOf(currentSettings.autoStartFocus) }
    var flipToStillEnabled by remember { mutableStateOf(currentSettings.flipToStillEnabled) }
    var hapticsEnabled by remember { mutableStateOf(currentSettings.hapticsEnabled) }
    var hapticMilestonesEnabled by remember { mutableStateOf(currentSettings.hapticMilestonesEnabled) }
    var flipSoundSignalsEnabled by remember { mutableStateOf(currentSettings.flipSoundSignalsEnabled) }
    var gracePeriodSeconds by remember { mutableFloatStateOf(currentSettings.gracePeriodSeconds.toFloat()) }

    var preFocusRitualEnabled by remember { mutableStateOf(currentSettings.preFocusRitualEnabled) }
    var preFocusHapticsEnabled by remember { mutableStateOf(currentSettings.preFocusHapticsEnabled) }
    var preFocusSoundEnabled by remember { mutableStateOf(currentSettings.preFocusSoundEnabled) }

    var notificationsEnabled by remember { mutableStateOf(currentSettings.notificationsEnabled) }
    var focusNotificationEnabled by remember { mutableStateOf(currentSettings.focusNotificationEnabled) }
    var breakNotificationEnabled by remember { mutableStateOf(currentSettings.breakNotificationEnabled) }
    var reminderNotificationEnabled by remember { mutableStateOf(currentSettings.reminderNotificationEnabled) }
    var reminderHour by remember { mutableIntStateOf(currentSettings.reminderHour) }
    var reminderMinute by remember { mutableIntStateOf(currentSettings.reminderMinute) }

    val context = LocalContext.current
    val coordinator = remember { NotificationCoordinator.getInstance(context) }
    var hasPermission by remember { mutableStateOf(coordinator.permissionManager.hasNotificationPermission()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasPermission = isGranted
        if (isGranted) {
            notificationsEnabled = true
        }
    }

    val currentTheme = com.example.ui.theme.ZenThemePreset.fromId(currentSettings.themePreset)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Timer & Zen Settings",
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Theme Picker Row
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                    onClick = {
                        onDismiss()
                        onOpenThemeSelector()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("setting_theme_row")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "App Theme & Visuals",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = currentTheme.title,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Text(
                            text = "Change ›",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // FLIP TO STILL SECTION
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhoneAndroid,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Flip to Still",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Turn phone face-down to focus",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Switch(
                                checked = flipToStillEnabled,
                                onCheckedChange = { isEnabled ->
                                    if (isEnabled && !currentSettings.hasSeenFlipToStillOnboarding) {
                                        onDismiss()
                                        onOpenFlipOnboarding()
                                    } else {
                                        flipToStillEnabled = isEnabled
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("switch_flip_to_still")
                            )
                        }

                        // Guide Link
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            onClick = {
                                onDismiss()
                                onOpenFlipOnboarding()
                            },
                            modifier = Modifier.fillMaxWidth().testTag("btn_flip_guide")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Learn how Flip to Still works",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = "View ›",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        if (flipToStillEnabled) {
                            // Sub-settings for Flip to Still
                            ToggleSettingItem(
                                title = "Haptic Signals",
                                subtitle = "Milestone pulses at 25%, 50%, 75%",
                                checked = hapticMilestonesEnabled,
                                onCheckedChange = { hapticMilestonesEnabled = it }
                            )

                            ToggleSettingItem(
                                title = "Audio Milestone Bells",
                                subtitle = "Soft harmonic chimes during stillness",
                                checked = flipSoundSignalsEnabled,
                                onCheckedChange = { flipSoundSignalsEnabled = it }
                            )

                            DurationSettingItem(
                                label = "Lift Grace Period",
                                value = gracePeriodSeconds.roundToInt(),
                                unit = "sec",
                                valueRange = 5f..30f,
                                steps = 5,
                                currentValue = gracePeriodSeconds,
                                onValueChange = { gracePeriodSeconds = it }
                            )

                            if (onOpenDiagnostics != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    onClick = {
                                        onDismiss()
                                        onOpenDiagnostics()
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("btn_sensor_diagnostics")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Hardware Sensor Diagnostics",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "Inspect ›",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pre-Focus Breath Ritual Card
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("card_pre_focus_settings")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Air,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Pre-Focus Breath Ritual",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "3 mindful breath cycles before deep focus starts",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preFocusRitualEnabled,
                                onCheckedChange = { preFocusRitualEnabled = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("switch_pre_focus_ritual")
                            )
                        }

                        if (onOpenPreFocusOnboarding != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                onClick = {
                                    onDismiss()
                                    onOpenPreFocusOnboarding()
                                },
                                modifier = Modifier.fillMaxWidth().testTag("btn_pre_focus_guide")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Info,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "How the Pre-Focus Ritual works",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Text(
                                        text = "Guide ›",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        if (preFocusRitualEnabled) {
                            ToggleSettingItem(
                                title = "Tactile Breath Guidance",
                                subtitle = "Waveform haptic sensation during inhale, hold, exhale",
                                checked = preFocusHapticsEnabled,
                                onCheckedChange = { preFocusHapticsEnabled = it }
                            )

                            ToggleSettingItem(
                                title = "Singing Bowl Completion Chime",
                                subtitle = "Play harmonic singing bowl tone when ritual completes",
                                checked = preFocusSoundEnabled,
                                onCheckedChange = { preFocusSoundEnabled = it }
                            )
                        }
                    }
                }

                // Focus duration slider
                DurationSettingItem(
                    label = "Focus Duration",
                    value = focusDuration.roundToInt(),
                    unit = "min",
                    valueRange = 5f..90f,
                    steps = 16,
                    currentValue = focusDuration,
                    onValueChange = { focusDuration = it }
                )

                // Short break slider
                DurationSettingItem(
                    label = "Short Break",
                    value = shortBreakDuration.roundToInt(),
                    unit = "min",
                    valueRange = 1f..20f,
                    steps = 18,
                    currentValue = shortBreakDuration,
                    onValueChange = { shortBreakDuration = it }
                )

                // Long break slider
                DurationSettingItem(
                    label = "Long Break",
                    value = longBreakDuration.roundToInt(),
                    unit = "min",
                    valueRange = 5f..45f,
                    steps = 7,
                    currentValue = longBreakDuration,
                    onValueChange = { longBreakDuration = it }
                )

                // Long break interval slider
                DurationSettingItem(
                    label = "Long Break Interval",
                    value = longBreakInterval.roundToInt(),
                    unit = "sessions",
                    valueRange = 2f..8f,
                    steps = 5,
                    currentValue = longBreakInterval,
                    onValueChange = { longBreakInterval = it }
                )

                // NOTIFICATIONS SECTION
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("setting_notifications_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Android Notifications",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "System alerts for session transitions",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = notificationsEnabled,
                                onCheckedChange = { checked ->
                                    if (checked && !hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notificationsEnabled = checked
                                    }
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.primary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("switch_notifications_master")
                            )
                        }

                        if (!hasPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Permission required for OS notifications",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "Grant ›",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (notificationsEnabled) {
                            ToggleSettingItem(
                                title = "Focus Complete Alert",
                                subtitle = "Notify with action to start break",
                                checked = focusNotificationEnabled,
                                onCheckedChange = { focusNotificationEnabled = it }
                            )

                            ToggleSettingItem(
                                title = "Break Complete Alert",
                                subtitle = "Notify with action to resume focus",
                                checked = breakNotificationEnabled,
                                onCheckedChange = { breakNotificationEnabled = it }
                            )

                            ToggleSettingItem(
                                title = "Daily Focus Reminder",
                                subtitle = "Gentle daily prompt to cultivate focus",
                                checked = reminderNotificationEnabled,
                                onCheckedChange = { reminderNotificationEnabled = it }
                            )

                            if (reminderNotificationEnabled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Reminder Time",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    val formattedTime = String.format("%02d:%02d", reminderHour, reminderMinute)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        onClick = {
                                            // Cycle reminder hour for easy selection (9am -> 10am -> 2pm -> 8pm -> 9am)
                                            reminderHour = when (reminderHour) {
                                                9 -> 10
                                                10 -> 14
                                                14 -> 20
                                                else -> 9
                                            }
                                        }
                                    ) {
                                        Text(
                                            text = "$formattedTime (tap to cycle)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Deep link to Android System Notification Settings
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    try {
                                        context.startActivity(coordinator.permissionManager.createNotificationSettingsIntent())
                                    } catch (_: Exception) {}
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "System Notification Settings",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Configure in Android ›",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Toggle switches
                ToggleSettingItem(
                    title = "Singing Bowl Bell Chime",
                    subtitle = "Play mindful audio on completion",
                    checked = soundEnabled,
                    onCheckedChange = { soundEnabled = it }
                )

                ToggleSettingItem(
                    title = "Tactile Haptics",
                    subtitle = "Subtle vibration feedback for button taps",
                    checked = hapticsEnabled,
                    onCheckedChange = { hapticsEnabled = it }
                )

                ToggleSettingItem(
                    title = "Auto-Start Breaks",
                    subtitle = "Begin break immediately after focus",
                    checked = autoStartBreaks,
                    onCheckedChange = { autoStartBreaks = it }
                )

                ToggleSettingItem(
                    title = "Auto-Start Focus",
                    subtitle = "Begin next focus after break ends",
                    checked = autoStartFocus,
                    onCheckedChange = { autoStartFocus = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveSettings(
                        currentSettings.copy(
                            focusDurationMinutes = focusDuration.roundToInt(),
                            shortBreakDurationMinutes = shortBreakDuration.roundToInt(),
                            longBreakDurationMinutes = longBreakDuration.roundToInt(),
                            longBreakInterval = longBreakInterval.roundToInt(),
                            soundEnabled = soundEnabled,
                            autoStartBreaks = autoStartBreaks,
                            autoStartFocus = autoStartFocus,
                            flipToStillEnabled = flipToStillEnabled,
                            hapticsEnabled = hapticsEnabled,
                            hapticMilestonesEnabled = hapticMilestonesEnabled,
                            flipSoundSignalsEnabled = flipSoundSignalsEnabled,
                            gracePeriodSeconds = gracePeriodSeconds.roundToInt(),
                            notificationsEnabled = notificationsEnabled,
                            focusNotificationEnabled = focusNotificationEnabled,
                            breakNotificationEnabled = breakNotificationEnabled,
                            reminderNotificationEnabled = reminderNotificationEnabled,
                            reminderHour = reminderHour,
                            reminderMinute = reminderMinute,
                            preFocusRitualEnabled = preFocusRitualEnabled,
                            preFocusHapticsEnabled = preFocusHapticsEnabled,
                            preFocusSoundEnabled = preFocusSoundEnabled
                        )
                    )
                    onDismiss()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("btn_save_settings")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DurationSettingItem(
    label: String,
    value: Int,
    unit: String,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    currentValue: Float,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$value $unit",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = currentValue,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun ToggleSettingItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer
            )
        )
    }
}
