# Graph Report - scramble-launcher  (2026-11-27)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 3481 nodes · 9646 edges · 165 communities (46 shown, 119 thin omitted)
- Extraction: 100% EXTRACTED · 0% INFERRED · 0% AMBIGUOUS · INFERRED: 14 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- GateLogDao
- OnboardingViewModel
- NotificationMetadataDao
- SessionManager
- ScrambleDatabase
- ScrambleTheme.kt
- AppRepositoryImpl.kt
- AppEntity
- org.gradle.plugin.use.PluginDependency
- GateViewModel
- GeometryEngine
- PlacementDao
- WidgetHost.kt
- ActivityLifecycleCallbacks
- Deprecated
- LibrariesForLibs
- HomeScreen
- Deprecated
- VersionAccessors
- PluginAccessors
- LibrariesForLibs
- org.gradle.api.artifacts.MinimalExternalModuleDependency
- AndroidxTestEspressoLibraryAccessors
- KotlinxCoroutinesLibraryAccessors
- AndroidxLibraryAccessors
- org.gradle.api.internal.catalog.AbstractExternalDependencyFactory
- LibrariesForLibs
- LibrariesForLibs
- AndroidxComposeUiLibraryAccessors
- AndroidxLifecycleLibraryAccessors
- VersionAccessors
- VersionAccessors
- VersionAccessors
- VersionAccessors
- org.gradle.api.provider.Provider
- VersionAccessors
- DigestWorker.kt
- VersionAccessors
- VersionAccessors
- Deprecated
- VersionAccessors
- AndroidxComposeMaterialIconsLibraryAccessors
- AndroidxComposeUiToolingLibraryAccessors
- LibrariesForLibs
- PreferencesRepository
- Deprecated
- AndroidxTestLibraryAccessors
- CooldownDao
- LastReasonDao
- Deprecated
- LibrariesForLibs
- LibrariesForLibs
- PluginAccessors
- AndroidxLifecycleLibraryAccessors
- SessionSeedDao
- Deprecated
- Deprecated
- Deprecated
- SubDependencyFactory
- BundleFactory
- LibrariesForLibsInPluginsBlock
- LibrariesForLibsInPluginsBlock
- LibrariesForLibsInPluginsBlock
- LibrariesForLibsInPluginsBlock
- Deprecated
- SettingsScreen
- KotlinxLibraryAccessors
- VersionAccessors
- VersionAccessors
- AndroidxTestLibraryAccessors
- AndroidxTestLibraryAccessors
- VersionAccessors
- VersionAccessors
- DependencyNotationSupplier
- VersionAccessors
- VersionAccessors
- GateFlowTest.kt
- AndroidxTestEspressoLibraryAccessors
- AndroidxComposeLibraryAccessors
- HomeScreenTest.kt
- AndroidxRoomLibraryAccessors
- AndroidxComposeLibraryAccessors
- AndroidxLifecycleLibraryAccessors
- AndroidxRoomLibraryAccessors
- NotificationListenerTest.kt
- .shouldTrigger
- NotificationListener
- AndroidxComposeUiTestLibraryAccessors
- AndroidxComposeUiToolingLibraryAccessors
- BootReceiver.kt
- AndroidxComposeMaterialIconsLibraryAccessors
- AndroidxComposeUiTestLibraryAccessors
- AndroidxComposeUiToolingLibraryAccessors
- GateStatus
- AndroidxComposeMaterialIconsLibraryAccessors
- AndroidxComposeUiTestLibraryAccessors
- AndroidxComposeUiToolingLibraryAccessors
- KotlinxCoroutinesLibraryAccessors
- AndroidxTestLibraryAccessors
- AndroidxRoomLibraryAccessors
- AndroidxComposeLibraryAccessors
- AndroidxLifecycleLibraryAccessors
- AndroidxComposeMaterialLibraryAccessors
- AndroidxRoomLibraryAccessors
- AndroidxLifecycleRuntimeLibraryAccessors
- AndroidxLifecycleViewmodelLibraryAccessors
- AndroidxComposeUiLibraryAccessors
- AndroidxTestEspressoLibraryAccessors
- AndroidxWindowLibraryAccessors
- AndroidxWorkLibraryAccessors
- AndroidxComposeUiTestLibraryAccessors
- AndroidxComposeMaterialIconsLibraryAccessors
- AndroidxComposeUiTestLibraryAccessors
- AndroidxComposeMaterialLibraryAccessors
- AndroidxDatastoreLibraryAccessors
- AndroidxLifecycleRuntimeLibraryAccessors
- AndroidxLifecycleViewmodelLibraryAccessors
- AndroidxNavigationLibraryAccessors
- AndroidxTestEspressoLibraryAccessors
- AndroidxWindowLibraryAccessors
- AndroidxWorkLibraryAccessors
- KotlinxCoroutinesLibraryAccessors
- KotlinxSerializationLibraryAccessors
- AndroidxComposeMaterialLibraryAccessors
- AndroidxDatastoreLibraryAccessors
- AndroidxLifecycleRuntimeLibraryAccessors
- AndroidxComposeUiToolingLibraryAccessors
- AndroidxNavigationLibraryAccessors
- AndroidxTestEspressoLibraryAccessors
- AndroidxTestExtLibraryAccessors
- AndroidxWindowLibraryAccessors
- AndroidxWorkLibraryAccessors
- KotlinxSerializationLibraryAccessors
- AndroidxComposeUiTestLibraryAccessors
- KotlinxLibraryAccessors
- AndroidxComposeMaterialIconsLibraryAccessors
- AndroidxComposeMaterialIconsLibraryAccessors
- AndroidxComposeUiToolingLibraryAccessors
- AndroidxComposeMaterialLibraryAccessors
- AndroidxDatastoreLibraryAccessors
- AndroidxLifecycleRuntimeLibraryAccessors
- AndroidxLifecycleViewmodelLibraryAccessors
- AndroidxNavigationLibraryAccessors
- AndroidxTestEspressoLibraryAccessors
- AndroidxTestExtLibraryAccessors
- AndroidxWindowLibraryAccessors
- AndroidxWorkLibraryAccessors
- KotlinxCoroutinesLibraryAccessors
- KotlinxSerializationLibraryAccessors
- AndroidxActivityLibraryAccessors
- AndroidxTestExtLibraryAccessors
- AndroidxLifecycleLivedataLibraryAccessors

## God Nodes (most connected - your core abstractions)
1. `VersionAccessors` - 57 edges
2. `VersionAccessors` - 46 edges
3. `LibrariesForLibs` - 45 edges
4. `AndroidxLibraryAccessors` - 45 edges
5. `LibrariesForLibsInPluginsBlock` - 45 edges
6. `LibrariesForLibs` - 44 edges
7. `LibrariesForLibs` - 44 edges
8. `LibrariesForLibsInPluginsBlock` - 44 edges
9. `LibrariesForLibsInPluginsBlock` - 44 edges
10. `LibrariesForLibsInPluginsBlock` - 44 edges

## Surprising Connections (you probably didn't know these)
- `AnchorRow()` --calls--> `AppIcon()`  [INFERRED]
  app/src/main/java/com/scramble/launcher/ui/home/AnchorRow.kt → app/src/main/java/com/scramble/launcher/ui/home/AppIcon.kt
- `PageContent()` --calls--> `AppGrid()`  [INFERRED]
  app/src/main/java/com/scramble/launcher/ui/home/HomeScreen.kt → app/src/main/java/com/scramble/launcher/ui/home/AppGrid.kt
- `AppGrid()` --calls--> `AppIcon()`  [INFERRED]
  app/src/main/java/com/scramble/launcher/ui/home/AppGrid.kt → app/src/main/java/com/scramble/launcher/ui/home/AppIcon.kt
- `LibrariesForLibs` --references--> `AndroidxLibraryAccessors`  [EXTRACTED]
  .gradle/8.7/dependencies-accessors/af17ed55102a3d0d20ba384bfe816466e7949600/sources/org/gradle/accessors/dm/LibrariesForLibs.java → .gradle/8.7/dependencies-accessors/15ad0ba60d2ba7262991c2b1f71d8cef938b8d78/sources/org/gradle/accessors/dm/LibrariesForLibs.java
- `LibrariesForLibs` --references--> `BundleAccessors`  [EXTRACTED]
  .gradle/8.7/dependencies-accessors/af17ed55102a3d0d20ba384bfe816466e7949600/sources/org/gradle/accessors/dm/LibrariesForLibs.java → .gradle/8.7/dependencies-accessors/15ad0ba60d2ba7262991c2b1f71d8cef938b8d78/sources/org/gradle/accessors/dm/LibrariesForLibs.java

## Import Cycles
- None detected.

## Communities (165 total, 119 thin omitted)

### Community 1 - "GateLogDao"
Cohesion: 0.18
Nodes (3): GateLogDao, OpenedCountResult, GateLogEntity

### Community 2 - "OnboardingViewModel"
Cohesion: 0.14
Nodes (11): OnboardingActivity, AnchorChip(), GestureOption(), HandednessOption(), OnboardingScreen(), PresetOption(), Step1Handedness(), Step2Anchors() (+3 more)

### Community 4 - "SessionManager"
Cohesion: 0.11
Nodes (3): SessionManager, BroadcastReceiver, BroadcastReceiver

### Community 7 - "AppRepositoryImpl.kt"
Cohesion: 0.07
Nodes (16): AppRepositoryImpl, Anchor, AppDial, ANCHOR, ASK, MAZE, MOVE, AppInfo (+8 more)

### Community 8 - "AppEntity"
Cohesion: 0.15
Nodes (3): AppDao, AppEntity, Callback

### Community 9 - "org.gradle.plugin.use.PluginDependency"
Cohesion: 0.02
Nodes (33): AndroidPluginAccessors, KotlinPluginAccessors, AndroidPluginAccessors, KotlinPluginAccessors, AndroidPluginAccessors, GooglePluginAccessors, KotlinPluginAccessors, AndroidPluginAccessors (+25 more)

### Community 10 - "GateViewModel"
Cohesion: 0.16
Nodes (5): GateActivity, GateBottomSheet(), GateViewModel, Chip, GateState

### Community 11 - "GeometryEngine"
Cohesion: 0.15
Nodes (8): GeometryEngine, GridCell, Insets, Rect, ScreenMetrics, ZoneRects, rememberScreenMetrics(), GeometryEngineTest

### Community 16 - "LibrariesForLibs"
Cohesion: 0.04
Nodes (15): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLibraryAccessors, AndroidxNavigationLibraryAccessors, AndroidxRoomLibraryAccessors, AndroidxTestLibraryAccessors (+7 more)

### Community 17 - "HomeScreen"
Cohesion: 0.07
Nodes (13): MainActivity, AppDrawer(), AppDrawerViewModel, FolderScreen(), LoopBreakerScreen(), AnchorRow(), CustomEdgeSwipeDetector(), HomeScreen() (+5 more)

### Community 18 - "Deprecated"
Cohesion: 0.04
Nodes (19): LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxDatastorePreferencesLibraryAccessors (+11 more)

### Community 21 - "PluginAccessors"
Cohesion: 0.04
Nodes (14): AndroidPluginAccessors, KotlinPluginAccessors, PluginAccessors, PluginAccessors, PluginAccessors, PluginAccessors, PluginAccessors, PluginAccessors (+6 more)

### Community 27 - "LibrariesForLibs"
Cohesion: 0.04
Nodes (17): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors (+9 more)

### Community 28 - "org.gradle.api.artifacts.MinimalExternalModuleDependency"
Cohesion: 0.05
Nodes (12): AndroidxDatastoreLibraryAccessors, AndroidxRoomLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxRoomLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxRoomLibraryAccessors (+4 more)

### Community 29 - "AndroidxTestEspressoLibraryAccessors"
Cohesion: 0.06
Nodes (8): AndroidxTestEspressoLibraryAccessors, AndroidxTestExtLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxTestLibraryAccessors

### Community 30 - "KotlinxCoroutinesLibraryAccessors"
Cohesion: 0.07
Nodes (12): KotlinxCoroutinesLibraryAccessors, KotlinxSerializationLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors (+4 more)

### Community 31 - "AndroidxLibraryAccessors"
Cohesion: 0.05
Nodes (13): AndroidxLibraryAccessors, LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors, AndroidxNavigationLibraryAccessors, AndroidxTestEspressoLibraryAccessors (+5 more)

### Community 32 - "org.gradle.api.internal.catalog.AbstractExternalDependencyFactory"
Cohesion: 0.06
Nodes (13): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors, AndroidxNavigationLibraryAccessors, AndroidxTestEspressoLibraryAccessors, AndroidxTestExtLibraryAccessors (+5 more)

### Community 33 - "LibrariesForLibs"
Cohesion: 0.04
Nodes (16): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors (+8 more)

### Community 34 - "LibrariesForLibs"
Cohesion: 0.06
Nodes (12): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxDatastorePreferencesLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors, AndroidxNavigationLibraryAccessors, AndroidxTestEspressoLibraryAccessors (+4 more)

### Community 35 - "AndroidxComposeUiLibraryAccessors"
Cohesion: 0.07
Nodes (8): AndroidxComposeMaterialLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeLibraryAccessors

### Community 36 - "AndroidxLifecycleLibraryAccessors"
Cohesion: 0.06
Nodes (13): AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors, AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLibraryAccessors (+5 more)

### Community 41 - "org.gradle.api.provider.Provider"
Cohesion: 0.04
Nodes (3): VersionAccessors, VersionAccessors, VersionAccessors

### Community 46 - "Deprecated"
Cohesion: 0.04
Nodes (20): BundleAccessors, LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors (+12 more)

### Community 48 - "AndroidxComposeMaterialIconsLibraryAccessors"
Cohesion: 0.12
Nodes (7): AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeMaterialLibraryAccessors

### Community 49 - "AndroidxComposeUiToolingLibraryAccessors"
Cohesion: 0.05
Nodes (12): AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors (+4 more)

### Community 51 - "PreferencesRepository"
Cohesion: 0.05
Nodes (9): PreferencesRepository, Handedness, LEFT, RIGHT, DrawerGesture, CUSTOM_EDGE, SWIPE_UP, ScrambleApplication (+1 more)

### Community 52 - "Deprecated"
Cohesion: 0.04
Nodes (20): LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors (+12 more)

### Community 53 - "AndroidxTestLibraryAccessors"
Cohesion: 0.03
Nodes (14): AndroidxActivityLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxNavigationLibraryAccessors, AndroidxRoomLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxWindowLibraryAccessors, AndroidxWorkLibraryAccessors (+6 more)

### Community 56 - "Deprecated"
Cohesion: 0.05
Nodes (19): LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors (+11 more)

### Community 57 - "LibrariesForLibs"
Cohesion: 0.04
Nodes (16): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors (+8 more)

### Community 58 - "LibrariesForLibs"
Cohesion: 0.04
Nodes (16): LibrariesForLibs, AndroidxActivityLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors (+8 more)

### Community 59 - "PluginAccessors"
Cohesion: 0.07
Nodes (9): AndroidPluginAccessors, KotlinPluginAccessors, PluginAccessors, PluginAccessors, GooglePluginAccessors, PluginAccessors, PluginAccessors, PluginAccessors (+1 more)

### Community 60 - "AndroidxLifecycleLibraryAccessors"
Cohesion: 0.08
Nodes (9): AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors, AndroidxLifecycleRuntimeLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors, AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLibraryAccessors, AndroidxLifecycleLibraryAccessors (+1 more)

### Community 62 - "Deprecated"
Cohesion: 0.10
Nodes (5): AndroidxComposeLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxLibraryAccessors, AndroidxRoomLibraryAccessors, AndroidxTestLibraryAccessors

### Community 65 - "SubDependencyFactory"
Cohesion: 0.08
Nodes (10): AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeMaterialLibraryAccessors, AndroidxComposeLibraryAccessors (+2 more)

### Community 66 - "BundleFactory"
Cohesion: 0.17
Nodes (11): BundleAccessors, BundleAccessors, BundleAccessors, BundleAccessors, BundleAccessors, BundleAccessors, BundleAccessors, BundleAccessors (+3 more)

### Community 67 - "LibrariesForLibsInPluginsBlock"
Cohesion: 0.17
Nodes (3): LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxLifecycleLivedataLibraryAccessors

### Community 68 - "LibrariesForLibsInPluginsBlock"
Cohesion: 0.09
Nodes (6): LibrariesForLibsInPluginsBlock, AndroidxDatastoreLibraryAccessors, AndroidxNavigationLibraryAccessors, AndroidxTestExtLibraryAccessors, KotlinxCoroutinesLibraryAccessors, KotlinxSerializationLibraryAccessors

### Community 70 - "LibrariesForLibsInPluginsBlock"
Cohesion: 0.15
Nodes (3): LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxLifecycleViewmodelLibraryAccessors

### Community 71 - "Deprecated"
Cohesion: 0.05
Nodes (18): BundleAccessors, LibrariesForLibsInPluginsBlock, AndroidxActivityLibraryAccessors, AndroidxComposeLibraryAccessors, AndroidxComposeMaterialIconsLibraryAccessors, AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxDatastoreLibraryAccessors (+10 more)

### Community 72 - "SettingsScreen"
Cohesion: 0.09
Nodes (17): SessionMode, SCREEN_ON, TIME_BASED, UNLOCK, AppIcon(), AnchorPickerDialog(), AnchorRow(), AppDialRow() (+9 more)

### Community 73 - "KotlinxLibraryAccessors"
Cohesion: 0.08
Nodes (8): KotlinxCoroutinesLibraryAccessors, KotlinxLibraryAccessors, KotlinxSerializationLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors, KotlinxLibraryAccessors

### Community 80 - "DependencyNotationSupplier"
Cohesion: 0.10
Nodes (6): AndroidxComposeUiTestLibraryAccessors, AndroidxComposeUiToolingLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors, AndroidxComposeUiLibraryAccessors

### Community 84 - "AndroidxTestEspressoLibraryAccessors"
Cohesion: 0.11
Nodes (4): AndroidxTestEspressoLibraryAccessors, AndroidxTestExtLibraryAccessors, AndroidxTestLibraryAccessors, AndroidxTestLibraryAccessors

### Community 100 - "GateStatus"
Cohesion: 0.29
Nodes (7): GateStatus, Aborted, Active, Bypassed, Cooldown, Idle, LoopDetected

## Knowledge Gaps
- **20 isolated node(s):** `Aborted`, `Active`, `Bypassed`, `Cooldown`, `Idle` (+15 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 142 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **119 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `AppInfo` connect `AppRepositoryImpl.kt` to `HomeScreen.kt`, `OnboardingViewModel`, `SettingsScreen`, `HomeScreen`, `PreferencesRepository`?**
  _High betweenness centrality (0.051) - this node is a cross-community bridge._
- **What connects `Aborted`, `Active`, `Bypassed` to the rest of the system?**
  _20 weakly-connected nodes found - possible missing edges._
- **Should `HomeScreen.kt` be split into smaller, more focused modules?**
  _Cohesion score 0.06931702344546381 - nodes in this community are weakly interconnected._
- **Why does `ScrambleDatabase` connect `ScrambleDatabase` to `GateLogDao`, `NotificationMetadataDao`, `SessionManager`, `AppRepositoryImpl.kt`, `AppEntity`, `DigestWorker.kt`, `PlacementDao`, `PreferencesRepository`, `NotificationListener`, `CooldownDao`, `LastReasonDao`, `SessionSeedDao`?**
  _High betweenness centrality (0.032) - this node is a cross-community bridge._
- **Should `OnboardingViewModel` be split into smaller, more focused modules?**
  _Cohesion score 0.13548387096774195 - nodes in this community are weakly interconnected._
- **Why does `LibrariesForLibs` connect `LibrariesForLibs` to `org.gradle.api.internal.catalog.AbstractExternalDependencyFactory`, `AndroidxComposeUiLibraryAccessors`, `AndroidxLifecycleLibraryAccessors`, `VersionAccessors`, `Deprecated`, `AndroidxComposeMaterialIconsLibraryAccessors`, `AndroidxComposeUiToolingLibraryAccessors`, `AndroidxTestLibraryAccessors`, `PluginAccessors`, `org.gradle.api.internal.catalog.DefaultVersionCatalog`, `AndroidxTestEspressoLibraryAccessors`, `KotlinxCoroutinesLibraryAccessors`, `AndroidxLibraryAccessors`?**
  _High betweenness centrality (0.031) - this node is a cross-community bridge._
- **Should `SessionManager` be split into smaller, more focused modules?**
  _Cohesion score 0.11494252873563218 - nodes in this community are weakly interconnected._