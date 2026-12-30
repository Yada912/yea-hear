# Graph Report - yea-hear  (2026-12-29)

## Corpus Check
- cluster-only mode — file stats not available

## Summary
- 992 nodes · 2605 edges · 50 communities (30 shown, 20 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 140 edges (avg confidence: 0.92)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `6f34ee2e`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- YtMusicAuth
- YeaHearSystem
- PlayerConfig
- InnerTubeModels
- QueueEngine
- EqualizerScreen.kt
- README.md
- YeaHearSystem.kt
- Decisions
- SettingsScreen.kt
- Components.kt
- NowPlayingScreen.kt
- StereoEqProfile
- SyncEngine
- SearchQueueScreen.kt
- YtMusicBrowse
- 0.0.5 (2026-12-29)
- LyricsDocument
- LockscreenPlayerActivity.kt
- StereoEqAudioProcessor
- DiscoveryListener
- ClockSyncFilter
- SyncMessage
- graph.py
- AtomicJsonStore
- SyncCommandListener
- AudioOutputMonitor
- ArtworkLoader
- YeaHearPlaybackService.kt
- YeaHearPlaybackService
- PlayerTab
- HomeFeedScreen.kt
- LyricsClient
- .onCreate
- YtMusicLoginActivity
- Modules
- MainActivity
- PlayerPanel
- ForwardingPlayer
- FeedSection

## God Nodes (most connected - your core abstractions)
1. `YeaHearSystem` - 138 edges
2. `SyncEngine` - 45 edges
3. `StereoEqProfile` - 37 edges
4. `YtMusicBrowse` - 34 edges
5. `Modules` - 33 edges
6. `QueueEngine` - 30 edges
7. `PlayerConfig` - 29 edges
8. `Track` - 28 edges
9. `StereoEqChain` - 26 edges
10. `0.0.5 (2026-12-29)` - 26 edges

## Surprising Connections (you probably didn't know these)
- `Know the project` --references--> `YeaHearSystem`  [INFERRED]
  AGENTS.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt
- `Unreleased (after 0.1)` --references--> `YtMusicAuth`  [INFERRED]
  CHANGELOG.md → core/src/main/kotlin/io/github/yada912/yeahear/core/youtube/YtMusicAuth.kt
- `Modules` --references--> `YtMusicAuth`  [INFERRED]
  docs/ARCHITECTURE.md → core/src/main/kotlin/io/github/yada912/yeahear/core/youtube/YtMusicAuth.kt
- `0.0.5 (2026-12-29)` --references--> `YeaHearSystem`  [INFERRED]
  CHANGELOG.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt
- `Architecture` --references--> `YeaHearSystem`  [INFERRED]
  docs/ARCHITECTURE.md → engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt

## Import Cycles
- None detected.

## Communities (50 total, 20 thin omitted)

### Community 0 - "YtMusicAuth"
Cohesion: 0.14
Nodes (7): AccountProfile, YtMusicAuth, YtMusicAuthTest, Not built yet, Not proven (requires real Android hardware), Proven on JVM / local build host, Status

### Community 1 - "YeaHearSystem"
Cohesion: 0.06
Nodes (5): YeaHearApp, SearchResultItem, YtUserPlaylist, D20 `MediaController` session binding, `MediaButtonReceiver`, and adaptive progress cadence, YeaHearSystem

### Community 2 - "PlayerConfig"
Cohesion: 0.13
Nodes (10): BehaviorConfig, ConfigValidation, GeometryConfig, LayoutConfig, LockscreenConfig, PlayerConfig, PlayerConfigCodec, ThemeConfig (+2 more)

### Community 3 - "InnerTubeModels"
Cohesion: 0.09
Nodes (13): Candidate, InnerTubeClientProfile, ANDROID_MUSIC, ANDROID_VR, IOS, WEB, InnerTubeModels, ResolvedAudioStream (+5 more)

### Community 4 - "QueueEngine"
Cohesion: 0.12
Nodes (13): EndOfQueue, NavigationOutcome, PlayTrack, QueueEngine, QueueSnapshot, QueueState, RepeatMode, ALL (+5 more)

### Community 5 - "EqualizerScreen.kt"
Cohesion: 0.08
Nodes (4): outputIconName(), DualCurveEqCanvas(), EqualizerScreen(), SyncScreen()

### Community 6 - "README.md"
Cohesion: 0.07
Nodes (22): Commands, Good next tasks, Guide for AI agents, Know the project, Work in this loop, Changing the code, Contributing, Licence of your work (+14 more)

### Community 8 - "Decisions"
Cohesion: 0.18
Nodes (15): D10 PolyForm Noncommercial 1.0.0 licence, D14 No hardcoded UI colors or external icon packs, D15 Public preview test key for GitHub downloads, D19 Dual-source synced lyrics (LRCLIB + YouTube Music fallback) with optional lockscreen display, D2 Pure-Kotlin 10-band L/R DSP instead of `AudioEffect.Equalizer` or C++/JNI, D5 Deterministic output keys with `UsbManager` VID:PID and analog slots, D7 Modular `ui_config.json` combining `de-cam` schema with RonDesignLab cues, D9 `AtomicFile` JSON persistence instead of Room/SQLite (+7 more)

### Community 9 - "SettingsScreen.kt"
Cohesion: 0.14
Nodes (7): AudioAuditCard(), ConfigJsonEditor(), SettingChoice(), SettingRange(), SettingsScreen(), SettingsSection(), SettingToggle()

### Community 10 - "Components.kt"
Cohesion: 0.16
Nodes (6): HudIcon(), IconRailButton(), panel(), Pill(), TelemetryBadge(), ExpandedOledLockscreen()

### Community 11 - "NowPlayingScreen.kt"
Cohesion: 0.21
Nodes (8): formatTimeMs(), ArtworkCard(), BalanceSliderCard(), NowPlayingScreen(), QuickControlRail(), SpotifyLyricsPanel(), TransportRow(), WaveformScrubber()

### Community 12 - "StereoEqProfile"
Cohesion: 0.05
Nodes (25): ChannelBiquad, EqChannel, BOTH, LEFT, RIGHT, StereoEqChain, StereoEqProfile, StereoLimiter (+17 more)

### Community 13 - "SyncEngine"
Cohesion: 0.12
Nodes (4): ConnectedPeer, DiscoveredHost, SyncEngine, SyncState

### Community 15 - "YtMusicBrowse"
Cohesion: 0.08
Nodes (22): YtMusicAccount, LikeStatus, DISLIKE, INDIFFERENT, LIKE, YtBrowsePage, YtChip, YtItemKind (+14 more)

### Community 16 - "0.0.5 (2026-12-29)"
Cohesion: 0.28
Nodes (5): 0.0.5 (2026-12-29), 0.1 (2026-12-29), Changelog, LightweightSpectrum, D12 On-demand FFT spectrum tied to screen lifecycle

### Community 17 - "LyricsDocument"
Cohesion: 0.22
Nodes (4): LrcParser, LyricLine, LyricsDocument, LyricsEngineTest

### Community 19 - "StereoEqAudioProcessor"
Cohesion: 0.12
Nodes (9): StereoEqAudioProcessor, Build, Collaborate (Humans & AI Agents), Install, Licence, Privacy, What it does, Where things are (+1 more)

### Community 20 - "DiscoveryListener"
Cohesion: 0.17
Nodes (3): RegistrationListener, DiscoveryListener, ResolveListener

### Community 21 - "ClockSyncFilter"
Cohesion: 0.16
Nodes (10): AdjustSpeed, ClockSample, ClockSyncFilter, DriftAction, DriftController, HardSeek, Hold, SyncProtocolTest (+2 more)

### Community 22 - "SyncMessage"
Cohesion: 0.24
Nodes (15): ClockPing, ClockPong, Hello, PauseCommand, PeerStatus, PlayAtEpoch, SeekCommand, SetBalanceCommand (+7 more)

### Community 24 - "AtomicJsonStore"
Cohesion: 0.11
Nodes (7): Hard Rules, Architecture, Invariants That Must Hold, Threads & Coroutines, D13 Built-in offline stereo test WAV, TestToneGenerator, AtomicJsonStore

### Community 36 - "YeaHearPlaybackService.kt"
Cohesion: 0.21
Nodes (3): D16 `MediaSession` `ForwardingPlayer` for hardware and lockscreen queue navigation, PlaybackEngineHolder, DefaultRenderersFactory

### Community 37 - "YeaHearPlaybackService"
Cohesion: 0.22
Nodes (5): D1 Media3 ExoPlayer with Float PCM `BaseAudioProcessor`, D8 Dual lockscreen model: system Media3 card plus expanded OLED activity, R1 Media3 ExoPlayer `BaseAudioProcessor` and `MediaSessionService`, R6 Android foreground media service & Doze constraints, YeaHearPlaybackService

### Community 39 - "PlayerTab"
Cohesion: 0.22
Nodes (8): PlayerTab, EQ, HOME, NOW_PLAYING, SEARCH, SETTINGS, SYNC, PlayerViewModel

### Community 41 - "HomeFeedScreen.kt"
Cohesion: 0.40
Nodes (6): DetailPageContent(), EmptyFeedPrompt(), HomeFeedScreen(), RemoteThumb(), ShelfSection(), TrackListRow()

### Community 44 - "YtMusicLoginActivity"
Cohesion: 0.16
Nodes (3): YtMusicLoginActivity, WebViewClient, Unreleased (after 0.1)

### Community 45 - "Modules"
Cohesion: 0.20
Nodes (3): LockscreenPlayerActivity, Hud, Modules

### Community 49 - "PlayerPanel"
Cohesion: 0.40
Nodes (5): PlayerPanel, CONTROLS, LYRICS, RELATED, UP_NEXT

### Community 52 - "ForwardingPlayer"
Cohesion: 0.13
Nodes (5): Install & Verification, Signing note, What's in 0.1, yea-hear 0.1, ForwardingPlayer

### Community 53 - "FeedSection"
Cohesion: 0.50
Nodes (4): FeedSection, EXPLORE, HOME, LIBRARY

## Knowledge Gaps
- **69 isolated node(s):** `Hold`, `EndOfQueue`, `RestartCurrent`, `Not built yet`, `BOTH` (+64 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 215 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **20 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `YeaHearSystem` connect `YeaHearSystem` to `YtMusicAuth`, `PlayerConfig`, `InnerTubeModels`, `QueueEngine`, `EqualizerScreen.kt`, `README.md`, `YeaHearSystem.kt`, `SettingsScreen.kt`, `Components.kt`, `NowPlayingScreen.kt`, `StereoEqProfile`, `SyncEngine`, `SearchQueueScreen.kt`, `YtMusicBrowse`, `0.0.5 (2026-12-29)`, `LyricsDocument`, `LockscreenPlayerActivity.kt`, `StereoEqAudioProcessor`, `SyncMessage`, `AtomicJsonStore`, `AudioOutputMonitor`, `ArtworkLoader`, `PlayerTab`, `HomeFeedScreen.kt`, `LyricsClient`, `Modules`?**
  _High betweenness centrality (0.299) - this node is a cross-community bridge._
- **Why does `Modules` connect `Modules` to `YtMusicAuth`, `YeaHearSystem`, `PlayerConfig`, `InnerTubeModels`, `QueueEngine`, `EqualizerScreen.kt`, `SettingsScreen.kt`, `NowPlayingScreen.kt`, `StereoEqProfile`, `SyncEngine`, `SearchQueueScreen.kt`, `YtMusicBrowse`, `LyricsDocument`, `StereoEqAudioProcessor`, `ClockSyncFilter`, `AtomicJsonStore`, `SyncCommandListener`, `AudioOutputMonitor`, `ArtworkLoader`, `YeaHearPlaybackService`, `HomeFeedScreen.kt`, `LyricsClient`, `YtMusicLoginActivity`?**
  _High betweenness centrality (0.093) - this node is a cross-community bridge._
- **Why does `SyncEngine` connect `SyncEngine` to `YeaHearSystem`, `YeaHearSystem.kt`, `Modules`, `0.0.5 (2026-12-29)`, `StereoEqAudioProcessor`, `ClockSyncFilter`, `AtomicJsonStore`, `SyncCommandListener`?**
  _High betweenness centrality (0.084) - this node is a cross-community bridge._
- **Are the 4 inferred relationships involving `YeaHearSystem` (e.g. with `Know the project` and `0.0.5 (2026-12-29)`) actually correct?**
  _`YeaHearSystem` has 4 INFERRED edges - model-reasoned connections that need verification._
- **Are the 2 inferred relationships involving `SyncEngine` (e.g. with `0.0.5 (2026-12-29)` and `Where things are`) actually correct?**
  _`SyncEngine` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Are the 2 inferred relationships involving `YtMusicBrowse` (e.g. with `Unreleased (after 0.1)` and `Modules`) actually correct?**
  _`YtMusicBrowse` has 2 INFERRED edges - model-reasoned connections that need verification._
- **Are the 8 inferred relationships involving `Modules` (e.g. with `HomeFeedScreen()` and `YtMusicLoginActivity`) actually correct?**
  _`Modules` has 8 INFERRED edges - model-reasoned connections that need verification._