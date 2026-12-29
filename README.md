# Scramble Launcher

Scramble is an Android home launcher built to make habitual app opening more deliberate. It keeps the normal launcher essentials—home pages, an app drawer, folders, widgets, and a dock—while adding session-based app placement, per-app friction settings, and an optional notification digest flow.

> **Status:** Active development. M1 (launcher and friction flow) and M2 (Quiet notification digests) are the current focus. M3 customization is not represented as complete. Debug and release builds are supported: release runs R8 minification and resource shrinking, and signing reads an optional gitignored `keystore.properties` (see `keystore.properties.example`). Without it, `assembleRelease` produces an unsigned artifact.

## Features

- **Home and app management:** multi-page grid, dock, searchable alphabetical drawer, work-profile apps, folders, and Android widgets.
- **Friction controls:** anchor, move, ask, and maze app dials; session modes control when app positions are reshuffled.
- **Quiet mode:** optional per-app notification holding and scheduled digests. Notification access is granted by the user in Android Settings. Scramble stores package names and notification counts/timestamps for digests, not notification text.
- **Progress:** plain-language activity totals and pause badges in launcher settings.
- **System boundaries:** Android controls Recents, wallpaper selection, system settings, profile access, and special permissions. Scramble does not change the device's rotation setting.

Newly detected launchable apps are placed into the first available home cell. Scramble does not import another launcher's grid positions. Existing Scramble placements and folder settings are kept in app storage across normal app updates.

## Requirements

- JDK 17
- Android SDK Platform 36 and Android SDK Build Tools
- Android Studio (recommended) or the included Gradle wrapper
- Android 12 / API 31 or newer to run the app

The project uses the Gradle wrapper. Do not set `org.gradle.java.home` to a machine-specific path in the repository; configure `JAVA_HOME` or your IDE's Gradle JDK locally.

## Build from source

Open this repository's root directory in Android Studio and allow Gradle to sync, or run the wrapper from a terminal.

Windows PowerShell:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

macOS or Linux:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`. For a release artifact, run `.\gradlew.bat :app:assembleRelease` (add the release keystore per `keystore.properties.example` to sign it). Generated APKs and local SDK configuration are intentionally excluded from Git; clone the source and build your own package. To use Scramble as the home app, select it in Android's default Home app settings. Quiet mode requires enabling notification access in Android Settings and opting in to apps from Scramble settings.

## Tests

Run JVM unit tests:

```bash
./gradlew :app:testDebugUnitTest
```

Run device or emulator tests on Android 12 / API 31 or newer:

```bash
./gradlew :app:connectedDebugAndroidTest
```

Some platform flows require manual setup on the test device, including setting Scramble as the Home app and granting notification-listener access. OEM behavior can differ from emulator behavior.

GitHub Actions runs unit tests and assembles the debug APK for pushes and pull requests.

## Project layout

```text
app/src/main/java/com/scramble/launcher/
  data/        Room database, preferences, app and icon repositories
  domain/      App models, geometry, session and gate logic
  service/     Notification listener and digest worker
  ui/          Home, drawer, folders, gate, onboarding, settings, widgets and theme
app/src/main/res/             Android resources and adaptive launcher icon
app/src/test/                 JVM unit tests
app/src/androidTest/           Device and emulator tests
gradle/                       Gradle wrapper configuration
.github/workflows/             Continuous integration
```

## Reference projects and licensing

Launcher projects informed interaction review. This repository does not include copied source from those projects. Their licenses differ, and some local reference trees contain decompiled proprietary APK code. This project currently has no root `LICENSE` file; no open-source reuse license is granted by this repository yet.

## Known limits

- Wallpaper and Recents behavior are provided by Android or installed system apps.
- Widget binding, work profiles, notification access, and background delivery depend on Android and OEM behavior.
- The app has a debug build path; a production signing key and release process have not been set up.
