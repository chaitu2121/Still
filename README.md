# Still

**A mindful Pomodoro focus app for Android.**

Still combines structured focus sessions with thoughtful interactions: a configurable Pomodoro timer, optional face-down phone detection, a guided breathing ritual, ambient sound, task tracking, and focus analytics. It is designed to make starting a focus session feel deliberate rather than just starting another countdown.

> Still is an actively developed project. Features and device-specific behavior may evolve.

## What it does

### Focus timer
- Focus, short-break, and long-break modes.
- Configurable session and break durations.
- Configurable long-break interval.
- Optional automatic start for breaks and focus sessions.
- Timer state is managed by a dedicated focus engine and persisted so a session can be restored after app or process interruption.

### Flip to Still
- Optional orientation-aware focus interaction using the device orientation sensors.
- When enabled, placing the phone face-down can start or resume a focus session.
- Picking the phone up starts a configurable grace window (5–30 seconds); returning it face-down within that window records a resisted interruption.
- If the grace window expires, the focus timer pauses.
- Sensor availability and diagnostics are handled explicitly. Behavior depends on compatible device hardware and sensor readings.

### Pre-focus breathing ritual
- An optional guided ritual before a focus session.
- Three breathing cycles: inhale for 4 seconds, hold for 4 seconds, exhale for 6 seconds.
- The full sequence has a target duration of 42 seconds.
- Visual phase progress, optional haptic cues, and an optional completion sound.
- The ritual can be skipped.

### Ambient sound and feedback
- Ambient sound options: rain, forest stream, alpha waves, and white noise, plus an off option.
- Adjustable ambient volume.
- Optional sound cues, chimes, and haptic feedback.
- Haptic milestones can provide feedback during focus sessions.

### Tasks and focus statistics
- Create and manage tasks with notes, estimated Pomodoros, completion progress, and color tags.
- Local persistence for tasks and completed sessions using Room.
- Daily and seven-day focus summaries, completed focus-session counts, and all-time focus totals.
- Additional stillness metrics for supported Flip to Still sessions.

### Themes and Android notifications
- Five visual theme presets: Oatmeal Stone, Midnight Obsidian, Kyoto Sage, Cosmic Twilight, and Dune Terracotta.
- Notification actions for session controls.
- Timer live-alert / foreground notification integration where supported by the Android version and device.
- Optional reminders and notification preferences.

## Technology

- **Language:** Kotlin
- **UI:** Jetpack Compose and Material 3
- **Architecture:** ViewModel, Kotlin Coroutines, and StateFlow
- **Local storage:** Room database and SharedPreferences
- **Android integration:** Orientation sensors, haptics, notifications, foreground service, and boot/time-change receivers
- **Build:** Gradle Kotlin DSL

## Project structure

The Android application is in the `app/` module.

- `app/src/main/java/com/example/ui/` — Compose screens, UI components, and ViewModels
- `app/src/main/java/com/example/data/` — Room database, entities, repository, and preferences
- `app/src/main/java/com/example/sensor/` — orientation sensing and Flip to Still coordination
- `app/src/main/java/com/example/ritual/` — pre-focus breathing ritual
- `app/src/main/java/com/example/audio/` — ambient audio and sound cues
- `app/src/main/java/com/example/notifications/` — notifications and live-alert service
- `app/src/main/java/com/example/time/` — authoritative focus-session timing

## Requirements

- Android Studio with a compatible Android SDK and Kotlin/Gradle toolchain.
- Android 7.0 (API 24) or newer, as set by the app's current `minSdk`.
- A device with a compatible orientation sensor to use Flip to Still.

The project currently compiles against Android SDK 36 and targets SDK 36. Android Studio may prompt you to install the required SDK components.

## Build and run

1. Clone the repository:

   ```bash
   git clone https://github.com/chaitu2121/Still.git
   cd Still
   ```

2. Open the project in Android Studio and allow Gradle to sync.

3. Configure any required local services or credentials before building. The repository includes `.env.example` as a configuration template. Do not commit real API keys, service configuration secrets, signing keys, or passwords.

4. Select the `app` run configuration and run it on an Android device or emulator.

You can also build a debug APK from the project root:

```bash
./gradlew assembleDebug
```

On Windows:

```bat
gradlew.bat assembleDebug
```

The generated APK is normally written to `app/build/outputs/apk/debug/`.

## Configuration and privacy notes

- Tasks, timer preferences, and session records are stored locally using the app's Room database and preferences layer.
- Android notification permission may be required on supported Android versions.
- Flip to Still requires suitable device orientation sensors and must be enabled in the app settings.
- If you add or configure external services, keep credentials out of source control and use local configuration files or environment variables.

## Current project status

This repository contains the Android application source code. Build, release, Play Store publication, and device-specific live-alert compatibility should be independently verified for the version you use. No claim of a published Play Store release is made here.

## Contributing

Issues, bug reports, and focused pull requests are welcome. Please include:
- Android version and device model for device-specific issues.
- Steps to reproduce a bug.
- Relevant logs or screenshots, with personal information and secrets removed.

## License

No license file is currently included in this repository. Unless a license is added, the default copyright rules apply and reuse, modification, and redistribution are not automatically granted.
