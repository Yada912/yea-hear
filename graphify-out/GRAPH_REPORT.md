# Graph Report - yea-hear  (2026-12-29)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 781 nodes · 1905 edges · 44 communities (25 shown, 19 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 91 edges (avg confidence: 0.92)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- YeaHearSystem
- PlayerConfig
- InnerTubeModels
- QueueEngine
- EqualizerScreen.kt
- README.md
- YeaHearSystem.kt
- YeaHearPlaybackService.kt
- SettingsScreen.kt
- Components.kt
- NowPlayingScreen.kt
- StereoEqProfile
- SyncEngine
- SearchQueueScreen.kt
- Theme.kt
- OutputKind
- MainActivity.kt
- StereoEqAudioProcessor
- DiscoveryListener
- 0.0.5 (2026-12-29)
- SyncMessage
- graph.py
- Modules
- LightweightSpectrum
- StereoEqChain
- Where things are
- AtomicJsonStore
- StereoEqChainTest
- AudioOutputMonitor
- PlayerTab
- .connectToHost
- SyncCommandListener
- EqChannel
- StereoLimiter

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
- `0.0.5 (2026-12-29)` --references--> `YeaHearSystem`  [INFERRED]
  CHANGELOG.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt
- `Architecture` --references--> `YeaHearSystem`  [INFERRED]
  docs/ARCHITECTURE.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt
- `Where things are` --references--> `YeaHearSystem`  [INFERRED]
  README.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt

## Import Cycles
- None detected.

## Communities (44 total, 19 thin omitted)

### Community 1 - "YeaHearSystem"
Cohesion: 0.07
Nodes (3): YeaHearApp, SearchResultItem, YeaHearSystem

### Community 2 - "PlayerConfig"
Cohesion: 0.14
Nodes (10): BehaviorConfig, ConfigValidation, GeometryConfig, LayoutConfig, LockscreenConfig, PlayerConfig, PlayerConfigCodec, ThemeConfig (+2 more)

### Community 3 - "InnerTubeModels"
Cohesion: 0.06
Nodes (15): Candidate, InnerTubeClientProfile, ANDROID_MUSIC, ANDROID_VR, IOS, WEB, InnerTubeModels, ResolvedAudioStream (+7 more)

### Community 4 - "QueueEngine"
Cohesion: 0.12
Nodes (13): EndOfQueue, NavigationOutcome, PlayTrack, QueueEngine, QueueSnapshot, QueueState, RepeatMode, ALL (+5 more)

### Community 5 - "EqualizerScreen.kt"
Cohesion: 0.11
Nodes (3): outputIconName(), DualCurveEqCanvas(), EqualizerScreen()

### Community 6 - "README.md"
Cohesion: 0.06
Nodes (26): Commands, Good next tasks, Guide for AI agents, Know the project, Work in this loop, Changelog, Changing the code, Contributing (+18 more)

### Community 8 - "YeaHearPlaybackService.kt"
Cohesion: 0.06
Nodes (24): D10 PolyForm Noncommercial 1.0.0 licence, D14 No hardcoded UI colors or external icon packs, D15 Public preview test key for GitHub downloads, D16 `MediaSession` `ForwardingPlayer` for hardware and lockscreen queue navigation, D1 Media3 ExoPlayer with Float PCM `BaseAudioProcessor`, D2 Pure-Kotlin 10-band L/R DSP instead of `AudioEffect.Equalizer` or C++/JNI, D5 Deterministic output keys with `UsbManager` VID:PID and analog slots, D6 LAN multi-device sync via NSD, UDP NTP probes, and NDJSON TCP (+16 more)

### Community 9 - "SettingsScreen.kt"
Cohesion: 0.16
Nodes (8): Pill(), AudioAuditCard(), ConfigJsonEditor(), SettingChoice(), SettingRange(), SettingsScreen(), SettingsSection(), SettingToggle()

### Community 10 - "Components.kt"
Cohesion: 0.14
Nodes (5): HudIcon(), IconRailButton(), panel(), TelemetryBadge(), ExpandedOledLockscreen()

### Community 11 - "NowPlayingScreen.kt"
Cohesion: 0.16
Nodes (6): formatTimeMs(), ArtworkCard(), BalanceSliderCard(), NowPlayingScreen(), QuickControlRail(), WaveformScrubber()

### Community 12 - "StereoEqProfile"
Cohesion: 0.29
Nodes (6): StereoEqProfile, AudioOutputDescriptor, DeviceAudioProfile, OutputProfileManager, OutputProfileStoreData, OutputProfileTest

### Community 13 - "SyncEngine"
Cohesion: 0.12
Nodes (4): ConnectedPeer, DiscoveredHost, SyncEngine, SyncState

### Community 14 - "SearchQueueScreen.kt"
Cohesion: 0.10
Nodes (3): queryDisplayName(), SearchQueueScreen(), SyncScreen()

### Community 15 - "Theme.kt"
Cohesion: 0.11
Nodes (3): MainActivity, Hud, YeaHearTheme()

### Community 17 - "OutputKind"
Cohesion: 0.22
Nodes (9): OutputKind, BLUETOOTH_A2DP, BLUETOOTH_LE, SPEAKER, USB_DAC, WIFI_SYNC, WIRED_HEADPHONES, WIRED_HEADSET (+1 more)

### Community 20 - "DiscoveryListener"
Cohesion: 0.17
Nodes (3): RegistrationListener, DiscoveryListener, ResolveListener

### Community 21 - "0.0.5 (2026-12-29)"
Cohesion: 0.16
Nodes (9): 0.0.5 (2026-12-29), AdjustSpeed, ClockSample, ClockSyncFilter, DriftAction, DriftController, HardSeek, Hold (+1 more)

### Community 22 - "SyncMessage"
Cohesion: 0.24
Nodes (15): ClockPing, ClockPong, Hello, PauseCommand, PeerStatus, PlayAtEpoch, SeekCommand, SetBalanceCommand (+7 more)

### Community 24 - "Modules"
Cohesion: 0.18
Nodes (6): Architecture, Invariants That Must Hold, Modules, Threads & Coroutines, D13 Built-in offline stereo test WAV, TestToneGenerator

### Community 26 - "StereoEqChain"
Cohesion: 0.19
Nodes (3): ChannelBiquad, StereoEqChain, D11 Attenuation-only L/R balance

### Community 27 - "Where things are"
Cohesion: 0.15
Nodes (9): LockscreenPlayerActivity, Build, Collaborate (Humans & AI Agents), Install, Licence, Privacy, What it does, Where things are (+1 more)

### Community 35 - "AtomicJsonStore"
Cohesion: 0.20
Nodes (4): Highlights, Signing note, yea-hear v0.0.5 (Preview), AtomicJsonStore

### Community 38 - "AudioOutputMonitor"
Cohesion: 0.29
Nodes (3): OutputKeyResolver, AudioOutputMonitor, OutputRouteState

### Community 39 - "PlayerTab"
Cohesion: 0.24
Nodes (7): PlayerTab, EQ, NOW_PLAYING, SEARCH, SETTINGS, SYNC, PlayerViewModel

### Community 42 - "EqChannel"
Cohesion: 0.33
Nodes (4): EqChannel, BOTH, LEFT, RIGHT

## Knowledge Gaps
- **50 isolated node(s):** `Hold`, `EndOfQueue`, `RestartCurrent`, `EQ`, `NOW_PLAYING` (+45 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 185 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **19 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `YeaHearSystem` connect `YeaHearSystem` to `LockscreenPlayerActivity.kt`, `PlayerConfig`, `InnerTubeModels`, `QueueEngine`, `EqualizerScreen.kt`, `README.md`, `YeaHearSystem.kt`, `SettingsScreen.kt`, `Components.kt`, `NowPlayingScreen.kt`, `StereoEqProfile`, `SyncEngine`, `SearchQueueScreen.kt`, `0.0.5 (2026-12-29)`, `SyncMessage`, `Modules`, `Where things are`, `AtomicJsonStore`, `AudioOutputMonitor`, `PlayerTab`, `EqChannel`?**
  _High betweenness centrality (0.288) - this node is a cross-community bridge._
- **Why does `SyncEngine` connect `SyncEngine` to `YeaHearSystem`, `YeaHearSystem.kt`, `YeaHearPlaybackService.kt`, `SyncCommandListener`, `.connectToHost`, `0.0.5 (2026-12-29)`, `Modules`, `Where things are`?**
  _High betweenness centrality (0.103) - this node is a cross-community bridge._
- **Why does `0.0.5 (2026-12-29)` connect `0.0.5 (2026-12-29)` to `YeaHearSystem`, `PlayerConfig`, `InnerTubeModels`, `QueueEngine`, `EqualizerScreen.kt`, `AudioOutputMonitor`, `README.md`, `YeaHearPlaybackService.kt`, `SettingsScreen.kt`, `NowPlayingScreen.kt`, `StereoLimiter`, `SyncEngine`, `SearchQueueScreen.kt`, `Theme.kt`, `StereoEqAudioProcessor`, `LightweightSpectrum`, `StereoEqChain`, `Where things are`?**
  _High betweenness centrality (0.082) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `YeaHearSystem` (e.g. with `Know the project` and `0.0.5 (2026-12-29)`) actually correct?**
  _`YeaHearSystem` has 4 INFERRED edges - model-reasoned connections that need verification._
- **Are the 2 inferred relationships involving `SyncEngine` (e.g. with `0.0.5 (2026-12-29)` and `Where things are`) actually correct?**
  _`SyncEngine` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Are the 3 inferred relationships involving `QueueEngine` (e.g. with `0.0.5 (2026-12-29)` and `D16 `MediaSession` `ForwardingPlayer` for hardware and lockscreen queue navigation`) actually correct?**
  _`QueueEngine` has 3 INFERRED edges - model-reasoned connections that need verification._
- **Are the 2 inferred relationships involving `PlayerConfig` (e.g. with `0.0.5 (2026-12-29)` and `Where things are`) actually correct?**
  _`PlayerConfig` has 2 INFERRED edges - model-reasoned connections that need verification._