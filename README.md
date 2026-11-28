# Scramble Launcher

Scramble is an Android home screen designed to interrupt automatic app opening. It keeps familiar launcher basics—an app grid, dock, drawer, folders, and widgets—while arranging chosen apps into **HOT**, **WARM**, and **COLD** attention zones. The intent is a small nudge that adds awareness without blocking the user from their apps.

M1 (the home screen) and M2 (notification holding and release) are the core. M3 customization is still in progress; this repository is an active development project, not a finished release.

## What’s here

- **M1 · Home:** configurable anchors, shuffled app placement, multi-page swiping, draggable app shortcuts, folders, widgets, and a persistent dock.
- **App drawer:** open it with the dock button or by swiping up. The drawer lists launchable apps available to the current Android user/profile.
- **M2 · Attention tools:** optional notification holding and digest/release flows. Notification access is granted by the user in Android Settings.
- **Settings:** launcher preferences and shortcuts to the phone’s own system settings. Scramble does not silently change protected system settings.
- **Adaptive icon:** the offset tiles represent app locations shifting; Android’s monochrome icon uses the same mark for themed-icon surfaces.

Features and behavior can vary by Android version and device manufacturer. In particular, Android and OEM policies control notification access, widgets, profiles, and navigation behavior.

## Build

Requirements: Android Studio or Android SDK, JDK 17, and the Android SDK platform/build tools configured locally.

On Windows, build the debug app:

```powershell
.\gradlew.bat :app:assembleDebug
```

Run local unit tests:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is created at `app/build/outputs/apk/debug/app-debug.apk`.

## Project map

```text
app/src/main/java/com/scramble/launcher/
  data/        Room database, preferences, app and icon repositories
  domain/      App models, attention zones, session and gate logic
  service/     Notification listener and digest worker
  ui/          Home, drawer, folders, gate, onboarding, settings, widgets, theme
app/src/main/res/             Android resources and adaptive launcher icon
app/src/test/                 Local unit tests
app/src/androidTest/           Device-driven smoke tests
graphify-out/                 Generated code relationship graph and reports
```

## Design direction

The home screen borrows interaction conventions such as the persistent dock and separate all-apps drawer from Android launchers. Scramble’s attention zones and friction model are its own design. Reference projects inform behavior; their source code is not copied into this repository.

The interface uses the phone’s system theme where available. System UI, lock screen, and system-app theming remain controlled by Android or the device manufacturer; Scramble controls its own launcher surfaces and icon treatment.
