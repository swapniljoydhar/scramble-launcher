# Scramble Launcher overhaul: remaining verification

This is the active remainder of the earlier overhaul checklist. Items already verified in the current build and device pass are omitted.

## Needs scrutiny

- **Pager performance:** A short warm sample of two horizontal page swipes reported 3 janky frames out of 148 (2.03%), with a 25 ms median and 38 ms p90. The sample is too small for a release conclusion; repeat a controlled capture and profile any slow frames.
- **Quiet Mode delivery:** The listener permission flow was enabled and restored to off. Real notification interception, digest delivery, and digest-to-gate routing remain unverified. Two on-device Room instrumentation tests now verify atomic metadata counting/timestamps and clearing delivered package rows; policy unit tests cover eligibility/exclusions.
- **Cross-page placement:** Folder and widget moves compile and have unit coverage, but cross-page folder and widget behavior has not been verified on the connected phone.
- **Visual proportions:** Recheck dock versus grid icon sizing, icon shape consistency, and page-to-page layout on-device at the current display scale.
- **Settings access:** Gear and empty-cell long-press access work. A home-screen swipe-down Settings shortcut is not implemented; decide whether it is still required after checking its interaction with the system notification shade.

## Verified in this pass

- Debug and unsigned release builds succeeded, and all 60 debug unit tests passed.
- Fresh install, onboarding, and the standard Android default-home chooser worked.
- The swipe-up drawer opened and search filtered apps; page navigation worked.
- All four Android instrumentation tests passed on the connected phone after replacing placeholder metadata tests and updating a stale smoke test that expected a dock drawer button and Android Settings instead of swipe-up and Scramble Settings.
- The anchor-empty state issue was reproduced, traced to saved anchors remaining in a non-HOT zone, and fixed by enforcing the placement invariant during home-state assembly. The latest debug build showed installed app `1.1.1.1` on the home grid with the empty-anchor card gone.
- Ask and Maze gates were exercised, and the tested app was restored to Move.
- The clock switched between 24-hour and 12-hour formats immediately; late-night greeting displayed `Good night`.
- Session reshuffle modes were changed and restored to the original `On screen on` setting.
- Quiet Mode's on/off control and its permission guidance were inspected. No real digest notification was delivered in this pass.
- No crash was observed during the exercised flows. This is not a substitute for broader soak testing.
