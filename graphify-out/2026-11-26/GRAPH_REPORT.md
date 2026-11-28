# Graph Report - scramble-launcher  (2026-11-25)

## Corpus Check
- Corpus is ~11,516 words - fits in a single context window. You may not need a graph.

## Summary
- 580 nodes · 1427 edges · 26 communities (11 shown, 15 thin omitted)
- Extraction: 99% EXTRACTED · 1% INFERRED · 0% AMBIGUOUS · INFERRED: 15 edges (avg confidence: 0.85)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Compose UI Screens
- Gate Log DAO
- Preferences Repository (Proto DataStore)
- Notification Metadata DAO
- Geometry Engine
- Cooldown DAO
- Safe Mode & Widget Host
- App Repository & Dial Mapping
- App DAO
- App Repository Implementation
- Main Activity & Gate Activity
- Placement & Geometry Models
- Placement DAO
- Gate Bottom Sheet Components
- Scramble Application Lifecycle
- Home ViewModel
- Launcher Apps Callback
- Anchor Row & App Icon
- Settings Screen
- App Drawer
- Folder Screen

## God Nodes (most connected - your core abstractions)
1. `PreferencesRepository` - 37 edges
2. `AppInfo` - 35 edges
3. `GateViewModel` - 35 edges
4. `ScrambleDatabase` - 32 edges
5. `AppRepositoryImpl` - 30 edges
6. `AppDial` - 25 edges
7. `SessionManager` - 21 edges
8. `AppRepository` - 20 edges
9. `ScrambleApplication` - 19 edges
10. `Anchor` - 17 edges

## Surprising Connections (you probably didn't know these)
- `GateScreen()` --calls--> `GateBottomSheet()`  [INFERRED]
  app/src/main/java/com/scramble/launcher/ui/gate/GateActivity.kt → app/src/main/java/com/scramble/launcher/ui/gate/GateBottomSheet.kt
- `PageOneContent()` --calls--> `AnchorRow()`  [INFERRED]
  app/src/main/java/com/scramble/launcher/ui/home/HomeScreen.kt → app/src/main/java/com/scramble/launcher/ui/home/AnchorRow.kt
- `AppGrid()` --calls--> `AppIcon()`  [INFERRED]
  app/src/main/java/com/scramble/launcher/ui/home/AppGrid.kt → app/src/main/java/com/scramble/launcher/ui/home/AppIcon.kt
- `MainActivity` --references--> `GateViewModel`  [EXTRACTED]
  app/src/main/java/com/scramble/launcher/MainActivity.kt → app/src/main/java/com/scramble/launcher/ui/gate/GateViewModel.kt
- `MainActivity` --references--> `HomeViewModel`  [EXTRACTED]
  app/src/main/java/com/scramble/launcher/MainActivity.kt → app/src/main/java/com/scramble/launcher/ui/home/HomeViewModel.kt

## Import Cycles
- None detected.

## Communities (26 total, 15 thin omitted)

### Community 1 - "Gate Log DAO"
Cohesion: 0.06
Nodes (12): GateLogDao, OpenedCountResult, GateLogEntity, LastReasonDao, LastReasonEntity, GateViewModel, Outcome, ABORTED (+4 more)

### Community 2 - "Preferences Repository (Proto DataStore)"
Cohesion: 0.06
Nodes (16): PreferencesRepository, toDomain(), toProto(), Handedness, LEFT, RIGHT, Anchor, AnchorStep() (+8 more)

### Community 3 - "Notification Metadata DAO"
Cohesion: 0.07
Nodes (5): NotificationMetadataDao, NotificationMetadataEntity, BootReceiver, DigestWorker, NotificationListener

### Community 4 - "Geometry Engine"
Cohesion: 0.07
Nodes (7): GeometryEngine, GridCell, Rect, ScreenMetrics, ZoneRects, SessionManager, ScrambleApplication

### Community 5 - "Cooldown DAO"
Cohesion: 0.07
Nodes (6): CooldownDao, CooldownEntity, Converters, ScrambleDatabase, SessionSeedDao, SessionSeedEntity

### Community 6 - "Safe Mode & Widget Host"
Cohesion: 0.08
Nodes (4): SafeModeActivity, ScrambleWidgetHost, WidgetHostManager, WidgetHostView()

### Community 7 - "App Repository & Dial Mapping"
Cohesion: 0.16
Nodes (7): AppDial, ANCHOR, ASK, MAZE, MOVE, AppInfo, AppRepository

### Community 10 - "Main Activity & Gate Activity"
Cohesion: 0.16
Nodes (4): MainActivity, GateActivity, GateScreen(), OnboardingActivity

### Community 11 - "Placement & Geometry Models"
Cohesion: 0.18
Nodes (9): Placement, Zone, COLD, HOT, WARM, AppGrid(), HomeScreen(), PageContent() (+1 more)

### Community 13 - "Gate Bottom Sheet Components"
Cohesion: 0.19
Nodes (10): ActiveGateContent(), AlternativeChip(), GateBottomSheet(), GateBottomSheetContent(), GateChip(), LoopBreakerContent(), GateState, Active (+2 more)

### Community 18 - "Settings Screen"
Cohesion: 0.48
Nodes (5): DialPickerItem(), SectionHeader(), SettingsScreen(), StatRow(), StatsSection()

## Knowledge Gaps
- **13 isolated node(s):** `LEFT`, `RIGHT`, `ANCHOR`, `MOVE`, `ASK` (+8 more)
  These have ≤1 connection - possible missing edges. (Counts symbols only; 108 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **15 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ScrambleDatabase` connect `Cooldown DAO` to `Gate Log DAO`, `Notification Metadata DAO`, `Geometry Engine`, `App DAO`, `App Repository Implementation`, `Placement DAO`?**
  _High betweenness centrality (0.168) - this node is a cross-community bridge._
- **What connects `LEFT`, `RIGHT`, `ANCHOR` to the rest of the system?**
  _13 weakly-connected nodes found - possible missing edges._
- **Should `Compose UI Screens` be split into smaller, more focused modules?**
  _Cohesion score 0.0863405506549051 - nodes in this community are weakly interconnected._
- **Why does `PreferencesRepository` connect `Preferences Repository (Proto DataStore)` to `Gate Log DAO`, `Notification Metadata DAO`, `Geometry Engine`, `App Repository & Dial Mapping`, `App Repository Implementation`, `Home ViewModel`?**
  _High betweenness centrality (0.141) - this node is a cross-community bridge._
- **Should `Gate Log DAO` be split into smaller, more focused modules?**
  _Cohesion score 0.059562841530054644 - nodes in this community are weakly interconnected._
- **Why does `GateViewModel` connect `Gate Log DAO` to `Compose UI Screens`, `Preferences Repository (Proto DataStore)`, `Cooldown DAO`, `App Repository & Dial Mapping`, `Main Activity & Gate Activity`, `Placement & Geometry Models`, `Gate Bottom Sheet Components`?**
  _High betweenness centrality (0.116) - this node is a cross-community bridge._
- **Should `Preferences Repository (Proto DataStore)` be split into smaller, more focused modules?**
  _Cohesion score 0.05819209039548023 - nodes in this community are weakly interconnected._