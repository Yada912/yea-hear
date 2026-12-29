# Graph Report - yea-hear  (2026-12-29)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 783 nodes · 1908 edges · 34 communities (19 shown, 15 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 92 edges (avg confidence: 0.92)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `66fd8074`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- YeaHearSystem
- PlayerConfig
- InnerTubeModels
- QueueEngine
- EqualizerScreen.kt
- README.md
- YeaHearSystem.kt
- 0.0.5 (2026-12-29)
- SettingsScreen.kt
- Components.kt
- NowPlayingScreen.kt
- OutputKind
- SyncEngine
- SearchQueueScreen.kt
- SyncScreen.kt
- StereoEqChain.kt
- MainActivity.kt
- StereoEqProfile
- DiscoveryListener
- graph.py
- Modules
- StereoEqChain
- AtomicJsonStore
- StereoEqChainTest
- PlayerTab
- StereoEqChainTest.kt

## God Nodes (most connected - your core abstractions)
1. `YeaHearSystem` - 101 edges
2. `SyncEngine` - 45 edges
3. `StereoEqProfile` - 37 edges
4. `QueueEngine` - 30 edges
5. `PlayerConfig` - 29 edges
6. `StereoEqChain` - 26 edges
7. `0.0.5 (2026-12-29)` - 26 edges
8. `Track` - 25 edges
9. `Modules` - 25 edges
10. `StereoEqAudioProcessor` - 24 edges

## Surprising Connections (you probably didn't know these)
- `Know the project` --references--> `YeaHearSystem`  [INFERRED]
  AGENTS.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt
- `What it does` --references--> `StereoEqAudioProcessor`  [INFERRED]
  README.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/audio/StereoEqAudioProcessor.kt
- `Not proven (requires real Android hardware)` --references--> `ForwardingPlayer`  [INFERRED]
  docs/STATUS.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt
- `0.0.5 (2026-12-29)` --references--> `YeaHearSystem`  [INFERRED]
  CHANGELOG.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt
- `Architecture` --references--> `YeaHearSystem`  [INFERRED]
  docs/ARCHITECTURE.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt

## Import Cycles
- None detected.

## Communities (34 total, 15 thin omitted)

### Community 1 - "YeaHearSystem"
Cohesion: 0.08
Nodes (3): YeaHearApp, SearchResultItem, YeaHearSystem

### Community 2 - "PlayerConfig"
Cohesion: 0.09
Nodes (12): Hud, YeaHearTheme(), BehaviorConfig, ConfigValidation, GeometryConfig, LayoutConfig, LockscreenConfig, PlayerConfig (+4 more)

### Community 3 - "InnerTubeModels"
Cohesion: 0.07
Nodes (13): Candidate, InnerTubeClientProfile, ANDROID_MUSIC, ANDROID_VR, IOS, WEB, InnerTubeModels, ResolvedAudioStream (+5 more)

### Community 4 - "QueueEngine"
Cohesion: 0.12
Nodes (13): EndOfQueue, NavigationOutcome, PlayTrack, QueueEngine, QueueSnapshot, QueueState, RepeatMode, ALL (+5 more)

### Community 5 - "EqualizerScreen.kt"
Cohesion: 0.11
Nodes (3): outputIconName(), DualCurveEqCanvas(), EqualizerScreen()

### Community 6 - "README.md"
Cohesion: 0.06
Nodes (27): Changing the code, Contributing, Licence of your work, The most useful help: a real Android phone, Core Tokens (`ui_config.json` defaults), Design System & Modular OLED UI, Example Minimal Studio `ui_config.json`, Modular Layout Controls (+19 more)

### Community 7 - "YeaHearSystem.kt"
Cohesion: 0.06
Nodes (5): AudioOutputMonitor, OutputRouteState, DiscoveredHost, SyncState, PlaybackUiState

### Community 8 - "0.0.5 (2026-12-29)"
Cohesion: 0.05
Nodes (29): LockscreenPlayerActivity, 0.0.5 (2026-12-29), 0.1 (2026-12-29), Changelog, D10 PolyForm Noncommercial 1.0.0 licence, D14 No hardcoded UI colors or external icon packs, D15 Public preview test key for GitHub downloads, D16 `MediaSession` `ForwardingPlayer` for hardware and lockscreen queue navigation (+21 more)

### Community 9 - "SettingsScreen.kt"
Cohesion: 0.17
Nodes (7): AudioAuditCard(), ConfigJsonEditor(), SettingChoice(), SettingRange(), SettingsScreen(), SettingsSection(), SettingToggle()

### Community 10 - "Components.kt"
Cohesion: 0.16
Nodes (6): HudIcon(), IconRailButton(), panel(), Pill(), TelemetryBadge(), ExpandedOledLockscreen()

### Community 11 - "NowPlayingScreen.kt"
Cohesion: 0.15
Nodes (6): formatTimeMs(), ArtworkCard(), BalanceSliderCard(), NowPlayingScreen(), QuickControlRail(), WaveformScrubber()

### Community 12 - "OutputKind"
Cohesion: 0.14
Nodes (15): AudioOutputDescriptor, DeviceAudioProfile, OutputKeyResolver, OutputKind, BLUETOOTH_A2DP, BLUETOOTH_LE, SPEAKER, USB_DAC (+7 more)

### Community 13 - "SyncEngine"
Cohesion: 0.05
Nodes (27): AdjustSpeed, ClockPing, ClockPong, ClockSample, ClockSyncFilter, DriftAction, DriftController, HardSeek (+19 more)

### Community 20 - "DiscoveryListener"
Cohesion: 0.17
Nodes (3): RegistrationListener, DiscoveryListener, ResolveListener

### Community 24 - "Modules"
Cohesion: 0.18
Nodes (5): Architecture, Modules, Threads & Coroutines, D13 Built-in offline stereo test WAV, TestToneGenerator

### Community 26 - "StereoEqChain"
Cohesion: 0.14
Nodes (5): ChannelBiquad, StereoEqChain, StereoLimiter, Invariants That Must Hold, D11 Attenuation-only L/R balance

### Community 35 - "AtomicJsonStore"
Cohesion: 0.09
Nodes (13): Commands, Good next tasks, Guide for AI agents, Hard Rules, Know the project, Work in this loop, D17 Bounded `LruCache` artwork loader and persistent queue via `AtomicJsonStore`, Install & Verification (+5 more)

### Community 39 - "PlayerTab"
Cohesion: 0.24
Nodes (7): PlayerTab, EQ, NOW_PLAYING, SEARCH, SETTINGS, SYNC, PlayerViewModel

### Community 42 - "StereoEqChainTest.kt"
Cohesion: 0.18
Nodes (4): EqChannel, BOTH, LEFT, RIGHT

## Knowledge Gaps
- **51 isolated node(s):** `Hold`, `EndOfQueue`, `RestartCurrent`, `BLUETOOTH_A2DP`, `BLUETOOTH_LE` (+46 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 186 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **15 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `YeaHearSystem` connect `YeaHearSystem` to `LockscreenPlayerActivity.kt`, `PlayerConfig`, `InnerTubeModels`, `QueueEngine`, `EqualizerScreen.kt`, `YeaHearSystem.kt`, `0.0.5 (2026-12-29)`, `SettingsScreen.kt`, `Components.kt`, `NowPlayingScreen.kt`, `OutputKind`, `SyncEngine`, `SearchQueueScreen.kt`, `SyncScreen.kt`, `Modules`, `StereoEqChain`, `AtomicJsonStore`, `PlayerTab`, `StereoEqChainTest.kt`?**
  _High betweenness centrality (0.288) - this node is a cross-community bridge._
- **Why does `SyncEngine` connect `SyncEngine` to `0.0.5 (2026-12-29)`, `Modules`, `YeaHearSystem`, `YeaHearSystem.kt`?**
  _High betweenness centrality (0.104) - this node is a cross-community bridge._
- **Why does `0.0.5 (2026-12-29)` connect `0.0.5 (2026-12-29)` to `YeaHearSystem`, `PlayerConfig`, `InnerTubeModels`, `QueueEngine`, `EqualizerScreen.kt`, `AtomicJsonStore`, `YeaHearSystem.kt`, `SettingsScreen.kt`, `NowPlayingScreen.kt`, `OutputKind`, `SyncEngine`, `SearchQueueScreen.kt`, `SyncScreen.kt`, `StereoEqChain.kt`, `MainActivity.kt`, `StereoEqProfile`, `StereoEqChain`?**
  _High betweenness centrality (0.088) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `YeaHearSystem` (e.g. with `Know the project` and `0.0.5 (2026-12-29)`) actually correct?**
  _`YeaHearSystem` has 4 INFERRED edges - model-reasoned connections that need verification._
- **Are the 2 inferred relationships involving `SyncEngine` (e.g. with `0.0.5 (2026-12-29)` and `Where things are`) actually correct?**
  _`SyncEngine` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Are the 3 inferred relationships involving `QueueEngine` (e.g. with `0.0.5 (2026-12-29)` and `D16 `MediaSession` `ForwardingPlayer` for hardware and lockscreen queue navigation`) actually correct?**
  _`QueueEngine` has 3 INFERRED edges - model-reasoned connections that need verification._
- **Are the 2 inferred relationships involving `PlayerConfig` (e.g. with `0.0.5 (2026-12-29)` and `Where things are`) actually correct?**
  _`PlayerConfig` has 2 INFERRED edges - model-reasoned connections that need verification._