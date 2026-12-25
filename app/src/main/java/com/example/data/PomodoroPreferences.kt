package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PomodoroSettings(
    val focusDurationMinutes: Int = 25,
    val shortBreakDurationMinutes: Int = 5,
    val longBreakDurationMinutes: Int = 15,
    val longBreakInterval: Int = 4,
    val soundEnabled: Boolean = true,
    val autoStartBreaks: Boolean = false,
    val autoStartFocus: Boolean = false,
    val ambientSound: String = "OFF", // OFF, RAIN, STREAM, ALPHA_WAVES, WHITE_NOISE
    val ambientVolume: Float = 0.5f,
    val themePreset: String = "OATMEAL_STONE", // OATMEAL_STONE, MIDNIGHT_OBSIDIAN, KYOTO_SAGE, COSMIC_TWILIGHT, DUNE_TERRACOTTA
    val flipToStillEnabled: Boolean = false,
    val hasSeenFlipToStillOnboarding: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val hapticMilestonesEnabled: Boolean = true,
    val flipSoundSignalsEnabled: Boolean = true,
    val gracePeriodSeconds: Int = 10,
    val notificationsEnabled: Boolean = true,
    val focusNotificationEnabled: Boolean = true,
    val breakNotificationEnabled: Boolean = true,
    val reminderNotificationEnabled: Boolean = false,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val preFocusRitualEnabled: Boolean = true,
    val preFocusHapticsEnabled: Boolean = true,
    val preFocusSoundEnabled: Boolean = true,
    val hasSeenPreFocusOnboarding: Boolean = false
)

class PomodoroPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("still_pomodoro_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<PomodoroSettings> = _settings.asStateFlow()

    private fun loadSettings(): PomodoroSettings {
        return PomodoroSettings(
            focusDurationMinutes = prefs.getInt("focus_duration", 25),
            shortBreakDurationMinutes = prefs.getInt("short_break_duration", 5),
            longBreakDurationMinutes = prefs.getInt("long_break_duration", 15),
            longBreakInterval = prefs.getInt("long_break_interval", 4),
            soundEnabled = prefs.getBoolean("sound_enabled", true),
            autoStartBreaks = prefs.getBoolean("auto_start_breaks", false),
            autoStartFocus = prefs.getBoolean("auto_start_focus", false),
            ambientSound = prefs.getString("ambient_sound", "OFF") ?: "OFF",
            ambientVolume = prefs.getFloat("ambient_volume", 0.5f),
            themePreset = prefs.getString("theme_preset", "OATMEAL_STONE") ?: "OATMEAL_STONE",
            flipToStillEnabled = prefs.getBoolean("flip_to_still_enabled", false),
            hasSeenFlipToStillOnboarding = prefs.getBoolean("has_seen_flip_onboarding", false),
            hapticsEnabled = prefs.getBoolean("haptics_enabled", true),
            hapticMilestonesEnabled = prefs.getBoolean("haptic_milestones_enabled", true),
            flipSoundSignalsEnabled = prefs.getBoolean("flip_sound_signals_enabled", true),
            gracePeriodSeconds = prefs.getInt("grace_period_seconds", 10),
            notificationsEnabled = prefs.getBoolean("notifications_enabled", true),
            focusNotificationEnabled = prefs.getBoolean("focus_notification_enabled", true),
            breakNotificationEnabled = prefs.getBoolean("break_notification_enabled", true),
            reminderNotificationEnabled = prefs.getBoolean("reminder_notification_enabled", false),
            reminderHour = prefs.getInt("reminder_hour", 9),
            reminderMinute = prefs.getInt("reminder_minute", 0),
            preFocusRitualEnabled = prefs.getBoolean("pre_focus_ritual_enabled", true),
            preFocusHapticsEnabled = prefs.getBoolean("pre_focus_haptics_enabled", true),
            preFocusSoundEnabled = prefs.getBoolean("pre_focus_sound_enabled", true),
            hasSeenPreFocusOnboarding = prefs.getBoolean("has_seen_pre_focus_onboarding", false)
        )
    }

    fun updateSettings(newSettings: PomodoroSettings) {
        prefs.edit()
            .putInt("focus_duration", newSettings.focusDurationMinutes)
            .putInt("short_break_duration", newSettings.shortBreakDurationMinutes)
            .putInt("long_break_duration", newSettings.longBreakDurationMinutes)
            .putInt("long_break_interval", newSettings.longBreakInterval)
            .putBoolean("sound_enabled", newSettings.soundEnabled)
            .putBoolean("auto_start_breaks", newSettings.autoStartBreaks)
            .putBoolean("auto_start_focus", newSettings.autoStartFocus)
            .putString("ambient_sound", newSettings.ambientSound)
            .putFloat("ambient_volume", newSettings.ambientVolume)
            .putString("theme_preset", newSettings.themePreset)
            .putBoolean("flip_to_still_enabled", newSettings.flipToStillEnabled)
            .putBoolean("has_seen_flip_onboarding", newSettings.hasSeenFlipToStillOnboarding)
            .putBoolean("haptics_enabled", newSettings.hapticsEnabled)
            .putBoolean("haptic_milestones_enabled", newSettings.hapticMilestonesEnabled)
            .putBoolean("flip_sound_signals_enabled", newSettings.flipSoundSignalsEnabled)
            .putInt("grace_period_seconds", newSettings.gracePeriodSeconds)
            .putBoolean("notifications_enabled", newSettings.notificationsEnabled)
            .putBoolean("focus_notification_enabled", newSettings.focusNotificationEnabled)
            .putBoolean("break_notification_enabled", newSettings.breakNotificationEnabled)
            .putBoolean("reminder_notification_enabled", newSettings.reminderNotificationEnabled)
            .putInt("reminder_hour", newSettings.reminderHour)
            .putInt("reminder_minute", newSettings.reminderMinute)
            .putBoolean("pre_focus_ritual_enabled", newSettings.preFocusRitualEnabled)
            .putBoolean("pre_focus_haptics_enabled", newSettings.preFocusHapticsEnabled)
            .putBoolean("pre_focus_sound_enabled", newSettings.preFocusSoundEnabled)
            .putBoolean("has_seen_pre_focus_onboarding", newSettings.hasSeenPreFocusOnboarding)
            .apply()
        _settings.value = newSettings
    }

    fun getLastHandledSessionTimestamp(): Long {
        return prefs.getLong("last_handled_session_timestamp", 0L)
    }

    fun setLastHandledSessionTimestamp(timestamp: Long) {
        prefs.edit().putLong("last_handled_session_timestamp", timestamp).apply()
    }
}
