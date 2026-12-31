# Scramble Launcher overhaul status

Updated: 2027-01-01

This file tracks the full release-grade overhaul. “Verified” means the check completed against the current source or connected device; it does not imply that unrelated checks passed.

## What happened

- A clean reinstall reset Scramble's app data. The device returned to first-run onboarding, so the earlier local preferences could not be recovered. The current test setup is right-handed, with Phone pinned and the default Nudge preset.
- The main activity was registered as an Android Home handler but did not have a `MAIN`/`LAUNCHER` intent filter. Android could set Scramble as Home while MIUI's regular app drawer omitted it. The main app manifest now adds the standard launcher filter. After installing the debug build in place, Android's launcher resolver returned `com.scramble.launcher/.MainActivity` for `MAIN`/`LAUNCHER`; the Home resolver also returned it. The temporary notifier used by instrumentation is not the product app.
- The Quiet Mode instrumentation fixture initially crashed because its separate process lacked Kotlin runtime classes. It was rewritten in Java. The test also now enables the approved notification listener and grants `POST_NOTIFICATIONS` only to its test package during the test, then restores both permissions.
- The digest test clears the launcher task while opening the gate. When the gate closes, Android can resume the app that was underneath the test (Gemini was visible during an earlier run). Test cleanup now explicitly returns to Scramble Home.
- The first pager automation sent repeated screen swipes without proving the active task at each step. It surfaced Gemini and produced an unreliable frame sample. Do not use that sample as a release result.

## Done and verified

- `:app:testDebugUnitTest` passed.
- `:app:assembleDebug` passed.
- `:app:assembleRelease` passed and produced the unsigned release APK.
- `:app:assembleDebugAndroidTest` passed.
- The Quiet Mode on-device end-to-end test passed: a test notification was posted, held metadata was recorded without notification text fields, the original notification was canceled, the digest was delivered, and its pending intent opened the expected friction gate.
- Notification Access and notification posting were returned to their prior off/denied test state. The temporary `com.scramble.launcher.test` package was uninstalled. The installed device package list showed only `com.scramble.launcher`.
- Scramble is installed as the Home app through Android's normal role chooser. The current home screenshot shows the Phone anchor, a four-column app grid, and a four-icon dock. Grid and dock icons look proportionate in that screenshot; shape and page consistency still need a multi-page check.
- Existing verified behavior recorded from the earlier pass: swipe-up drawer/search, Ask and Maze gate flow, immediate clock format toggle, late-night greeting, session mode settings, and gear/empty-cell long-press Settings access.
- The launcher visibility fix, updated status file, debug build, unit tests, and unsigned release build were pushed to `origin/main` as commit `22709f3`.

## Still required

1. **Regular launcher visibility:** Android resolver checks now return `MainActivity` for both `MAIN`/`LAUNCHER` and `MAIN`/`HOME`. Still confirm visually that Scramble appears in MIUI's normal launcher and that its standard app-info/uninstall flow is available there. Keep the regular Home role flow intact.
2. **Pager performance:** make a controlled capture only while Scramble is confirmed foreground. Log the foreground activity before and after each short batch; stop immediately if it changes. Capture enough swipes for a meaningful sample and investigate UI/GPU outliers. The old 20-swipe numbers are invalid.
3. **Cross-page placement:** verify moving an app, a folder, and an allocated widget between pages, including persistence after relaunch. Do this with deliberate, individually observed gestures; no blind swipe loops.
4. **Visual consistency:** compare grid and dock icon size and shape across multiple pages at the phone's actual density. Check page count/dots and placement persistence.
5. **Settings shortcut:** inspect the notification shade interaction and decide whether swipe-down Settings adds value over the already verified gear and empty-cell long-press entry points.
6. **Final release gate:** rerun the unit suite, debug build, and unsigned release build after any further source changes. Push each successful major change/build to GitHub and update this file with exact outcomes.

## Current state and limits

- Connected device: Xiaomi `2404ARN45A` (`tides`), USB debugging active.
- Installed product package: `com.scramble.launcher`; temporary instrumentation package removed after the E2E run.
- Current onboarding data is the test setup described above, not the preferences from before reinstall.
- Notification Access is off and `POST_NOTIFICATION` app-op is `ignore` after the Quiet Mode run.
- The release build and Quiet Mode path pass. The remaining device interaction and performance items above are not complete, so this overhaul is not release-verified.
