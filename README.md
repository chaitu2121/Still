<div align="center">
  <img src="app/src/main/res/drawable/img_still_app_logo.png" alt="Still app logo" width="132" />

  <h1>Still</h1>

  <p><strong>Put your phone down. Get your focus back.</strong></p>

  <p>
    A mindful Android Pomodoro app built around a simple idea:<br />
    make your phone part of your focus ritual—not the thing that breaks it.
  </p>

  <p>
    <a href="https://github.com/chaitu2121/Still">Explore the project</a> ·
    <a href="https://github.com/chaitu2121/Still/issues">Report a bug</a> ·
    <a href="https://github.com/chaitu2121/Still/discussions">Join the discussion</a>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Platform: Android" />
    <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Language: Kotlin" />
    <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="UI: Jetpack Compose" />
    <img src="https://img.shields.io/badge/Min%20Android-7.0%20(API%2024)+-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Minimum Android API 24" />
  </p>
  <p>
    <img src="https://img.shields.io/github/stars/chaitu2121/Still?style=flat-square" alt="GitHub stars" />
    <img src="https://img.shields.io/github/forks/chaitu2121/Still?style=flat-square" alt="GitHub forks" />
    <img src="https://img.shields.io/github/last-commit/chaitu2121/Still?style=flat-square" alt="Last commit" />
    <img src="https://img.shields.io/github/issues/chaitu2121/Still?style=flat-square" alt="Open issues" />
  </p>
</div>

---

## Interactive website

Still also has a standalone animated product website in [`docs/`](docs/). It includes a responsive visual landing page, an interactive timer preview, a face-down phone interaction demo, animated breathing visuals, feature storytelling, and theme previews. The interactions on this website are illustrative demos; actual sensor behavior belongs to the Android app.

**Publish with GitHub Pages:** open [Repository Pages settings](https://github.com/chaitu2121/Still/settings/pages), choose **Deploy from a branch**, select branch `main` and folder `/docs`, then save. GitHub Pages will publish the site at [`https://chaitu2121.github.io/Still/`](https://chaitu2121.github.io/Still/) after deployment. See the [official publishing-source guide](https://docs.github.com/en/pages/getting-started-with-github-pages/configuring-a-publishing-source-for-your-github-pages-site).

---

## The idea behind Still

Most focus apps ask you to tap a button and start a countdown. Still adds a physical cue to that moment.

Enable **Flip to Still**, place your phone face-down, and the app can start or resume your focus session. When you pick it up, a short grace period gives you a chance to put it back before the timer pauses.

It is optional, sensor-aware, and designed to make the transition into focused work feel intentional.

Still brings that interaction together with a flexible Pomodoro timer, a short breathing ritual, ambient sound, task planning, and simple progress insights.

## See Still in action

A look at the real Android app. These screenshots are captured from Still and lightly cropped to remove the phone status bar.

<div align="center">
  <table>
    <tr>
      <td align="center" width="33%">
        <img src="screenshots/02-focus-timer.webp" alt="Still focus timer screen" width="220" />
        <br /><strong>Focus timer</strong>
        <br /><sub>Start a focused session with a calm, minimal timer.</sub>
      </td>
      <td align="center" width="33%">
        <img src="screenshots/04-task-manager.webp" alt="Still task manager screen" width="220" />
        <br /><strong>Task manager</strong>
        <br /><sub>Keep planned work close to your focus sessions.</sub>
      </td>
      <td align="center" width="33%">
        <img src="screenshots/03-focus-statistics.webp" alt="Still focus statistics screen" width="220" />
        <br /><strong>Focus statistics</strong>
        <br /><sub>Review daily, weekly, and all-time focus activity.</sub>
      </td>
    </tr>
    <tr>
      <td align="center" width="33%">
        <img src="screenshots/06-short-break.webp" alt="Still short break timer screen" width="220" />
        <br /><strong>Short break</strong>
        <br /><sub>Make room for a short reset between sessions.</sub>
      </td>
      <td align="center" width="33%">
        <img src="screenshots/07-long-break.webp" alt="Still long break timer screen" width="220" />
        <br /><strong>Long break</strong>
        <br /><sub>Take a longer pause after a focus cycle.</sub>
      </td>
      <td align="center" width="33%">
        <img src="screenshots/01-splash-screen.webp" alt="Still splash screen" width="220" />
        <br /><strong>Opening screen</strong>
        <br /><sub>A quiet first moment before getting started.</sub>
      </td>
    </tr>
  </table>
</div>

---

## What you can do with Still

<table>
  <tr>
    <td width="50%">
      <h3>⏱️ Focus with a rhythm</h3>
      Work in Focus sessions, then switch to Short Break or Long Break. Adjust durations, choose the long-break interval, and configure automatic session transitions.
    </td>
    <td width="50%">
      <h3>📱 Flip to Still</h3>
      Use your phone's orientation sensors as a focus control. Face-down can start or resume a session; picking it up opens a configurable 5–30 second grace window before pausing.
    </td>
  </tr>
  <tr>
    <td>
      <h3>🌬️ Start with a breath</h3>
      Begin with an optional 42-second guided ritual: inhale for 4 seconds, hold for 4, and exhale for 6—repeated for three cycles. Visual progress, optional haptics, and an optional completion chime are included.
    </td>
    <td>
      <h3>🌧️ Set an atmosphere</h3>
      Choose from rain, forest stream, alpha-wave-style audio, white noise, or silence. Adjust the ambient volume and enable or disable sound cues.
    </td>
  </tr>
  <tr>
    <td>
      <h3>📝 Keep tasks connected to time</h3>
      Create tasks with notes, color tags, estimated Pomodoros, and completed-Pomodoro progress. Link completed focus sessions to the work you're doing.
    </td>
    <td>
      <h3>📊 See your focus patterns</h3>
      Review today's focus minutes and completed sessions, a seven-day view, all-time focus totals, and supported Flip to Still interruption metrics.
    </td>
  </tr>
  <tr>
    <td>
      <h3>🎨 Make the space yours</h3>
      Choose from five themes: Oatmeal Stone, Midnight Obsidian, Kyoto Sage, Cosmic Twilight, and Dune Terracotta.
    </td>
    <td>
      <h3>🔔 Stay in control outside the app</h3>
      Use session notifications and their available actions. An active timer can also use a foreground live-alert presentation on compatible Android versions and devices.
    </td>
  </tr>
</table>

## How Flip to Still works

Flip to Still is disabled by default. Turn it on in the app settings and follow the onboarding instructions.

1. **Place your phone face-down.** When the orientation engine confirms the face-down position, Still can start or resume the Focus timer.
2. **Pick your phone up.** Still enters a grace window. The duration is configurable from 5 to 30 seconds.
3. **Choose to return or continue.** Put the phone face-down before the grace window ends to continue the session and record a resisted interruption.
4. **Let the timer pause.** If the grace window expires, the focus session pauses.

The feature relies on the device's available orientation hardware and sensor readings. Still uses the Android gravity sensor when available and can fall back to accelerometer readings. Sensor behavior can vary between devices; a supported sensor is required.

## The 42-second pre-focus ritual

Still includes an optional breathing sequence before a focus session:

| Phase | Duration |
|---|---:|
| Inhale | 4 seconds |
| Hold | 4 seconds |
| Exhale | 6 seconds |
| **One cycle** | **14 seconds** |
| **Three cycles** | **42 seconds** |

The ritual displays phase progress and can provide haptic feedback and a completion sound when enabled. You can skip it and move directly to the focus session.

## Built for Android

Still is a native Android application—not a web timer wrapped in a mobile shell.

| Layer | Technology |
|---|---|
| Language | Kotlin |
| Interface | Jetpack Compose, Material 3 |
| State and lifecycle | Android ViewModel, Kotlin Coroutines, StateFlow |
| Local persistence | Room Database, SharedPreferences |
| Focus timing | Dedicated authoritative session engine using monotonic time |
| Device interaction | Android orientation sensors, vibration and haptics |
| Background experience | Notifications, alarms, boot/time-change receivers, foreground service |
| Build configuration | Gradle Kotlin DSL, Android Gradle Plugin |

### Architecture at a glance

```mermaid
flowchart TD
    UI["Jetpack Compose UI"] --> VM["ViewModel + StateFlow"]
    VM --> TIMER["Authoritative Focus Engine"]
    VM --> DATA["Repository"]
    DATA --> ROOM["Room Database"]
    DATA --> PREFS["SharedPreferences"]
    SENSOR["Orientation Sensors"] --> FLIP["Flip to Still Coordinator"]
    FLIP --> TIMER
    VM --> RITUAL["Pre-Focus Ritual"]
    VM --> FEEDBACK["Audio + Haptic Engines"]
    TIMER --> NOTIFY["Notifications + Live Alert Service"]
```

The timer engine is separate from the UI countdown. It tracks session state and elapsed time using monotonic-clock references, helping the session remain consistent across UI updates and app lifecycle changes.

## Getting started

### Requirements

- Android Studio with a compatible Android toolchain.
- Android SDK Platform 36 for the current project configuration.
- Android 7.0 (API 24) or newer to install the app.
- A physical device with a compatible orientation sensor to use Flip to Still.

The current project configuration specifies Kotlin 2.2.10, Android Gradle Plugin 9.1.1, and Gradle 9.3.1.

### Open the project

1. Clone this repository:

   ```bash
   git clone https://github.com/chaitu2121/Still.git
   ```

2. Open the cloned `Still` folder in Android Studio.
3. Let Android Studio sync the Gradle project and install the SDK components it requests.
4. Connect an Android device or start an emulator.
5. Select the `app` run configuration and press **Run**.

**Command-line build note:** the repository currently includes Gradle wrapper configuration but does not include the wrapper launch scripts or wrapper JAR. Use Android Studio's Gradle integration, or configure a local Gradle 9.3.1 installation before running command-line Gradle tasks. The usual `./gradlew` command is not available in this checkout yet.

## Project layout

```text
Still/
├── app/
│   └── src/
│       ├── main/
│       │   ├── java/com/example/
│       │   │   ├── audio/          # Ambient audio and sound cues
│       │   │   ├── data/           # Room, entities, repository, preferences
│       │   │   ├── haptics/        # Tactile feedback engine
│       │   │   ├── notifications/  # Notifications and live-alert service
│       │   │   ├── ritual/         # Breathing ritual logic
│       │   │   ├── sensor/         # Orientation sensing and Flip to Still
│       │   │   ├── time/           # Authoritative focus-session engine
│       │   │   └── ui/             # Compose screens, components, and themes
│       │   └── res/                # Android resources and app artwork
│       ├── androidTest/            # Instrumented tests
│       └── test/                   # Unit and UI-related tests
├── gradle/                         # Gradle version catalog and wrapper config
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## Testing

The repository includes tests for core areas such as:

- Focus-session timing and state transitions.
- Breathing phase calculations and ritual lifecycle.
- Flip to Still sensor/coordinator architecture.
- Live notification behavior.

Test sources are under `app/src/test/` and `app/src/androidTest/`. Test files being present does not imply that every device-specific behavior has been validated on every Android device.

## Permissions and data

Still integrates with Android capabilities for vibration, notifications, scheduled reminders, boot/time-change handling, and its foreground timer service. Flip to Still reads available orientation sensor data while the feature is enabled.

Task records and completed focus sessions are stored with Room; app preferences are stored with SharedPreferences. Notification and sensor behavior depends on Android version, device hardware, and user permissions.

Before distributing the app, review the final permission set and publish a privacy policy that accurately describes the release build and any external services it uses.

## Project status

Still is an actively developed source-code project. The repository documents the implementation; it does not claim that a public Play Store release, production release build, or universal OEM Live Alert compatibility has been verified. Check the repository's [Releases](https://github.com/chaitu2121/Still/releases) page for any packaged builds.

## Contributing

Bug reports, thoughtful suggestions, and pull requests are welcome.

- [Open an issue](https://github.com/chaitu2121/Still/issues) with reproduction steps, Android version, and device model.
- Keep pull requests focused and explain the reason for the change.
- Never include API keys, signing credentials, personal data, or private logs in commits or issue attachments.

## License

No `LICENSE` file is currently present in this repository. Until a license is added, the source remains subject to default copyright rules; public visibility does not automatically grant permission to reuse, modify, or redistribute it.

---

<div align="center">
  <strong>Still — make space for what matters.</strong>
  <br />
  <sub>Built with Kotlin and Jetpack Compose by <a href="https://github.com/chaitu2121">Chaitanya</a>.</sub>
</div>
