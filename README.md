# Scramble Launcher

Scramble is an Android launcher built around intentional app use. Its home screen organizes apps into **HOT**, **WARM**, and **COLD** attention zones; M1 and M2 are the core product, with notification holding and deliberate release as the second pillar. M3 customization remains in progress.

## Current state

- M1 home, app drawer, anchors, folders, widgets, and persistent dock are under active development.
- M2 notification holding and digests are under active development.
- The app drawer opens by swiping up from the home screen or tapping the dock button. Up to five dock apps can be selected in Settings.
- Android system Settings remain owned by Android. Scramble requests the Home role through the system flow and does not silently change protected device settings.
- System bars and app surfaces use Android theme colors where available; device and OEM behavior can vary.

This is an active development build, not a finished launcher release.

## Build

On Windows, with Android SDK configured:

```powershell
.\gradlew.bat :app:assembleDebug
```

Run local unit tests with:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Design references

Scramble uses established launcher concepts such as a persistent hotseat/dock and a distinct all-apps surface, while implementing its own attention-zone model and UI. Reference behavior is studied for interaction principles; third-party source code is not copied into this project.
