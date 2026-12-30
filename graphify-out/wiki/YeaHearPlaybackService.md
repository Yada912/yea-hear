# YeaHearPlaybackService

> 13 nodes · cohesion 0.22

## Key Concepts

- **YeaHearPlaybackService** (15 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt`
- **D1 Media3 ExoPlayer with Float PCM `BaseAudioProcessor`** (7 connections) — `docs/DECISIONS.md`
- **R1 Media3 ExoPlayer `BaseAudioProcessor` and `MediaSessionService`** (6 connections) — `docs/RESEARCH.md`
- **D8 Dual lockscreen model: system Media3 card plus expanded OLED activity** (5 connections) — `docs/DECISIONS.md`
- **MediaSession** (5 connections)
- **.release()** (4 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt`
- **.onDestroy()** (4 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt`
- **BaseAudioProcessor** (3 connections)
- **R6 Android foreground media service & Doze constraints** (3 connections) — `docs/RESEARCH.md`
- **.onTaskRemoved()** (3 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt`
- **MediaSessionService** (3 connections)
- **Intent** (2 connections)
- **.onGetSession()** (2 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt`

## Relationships

- [YeaHearPlaybackService.kt](YeaHearPlaybackService.kt.md) (8 shared connections)
- [StereoEqAudioProcessor](StereoEqAudioProcessor.md) (4 shared connections)
- [Decisions](Decisions.md) (4 shared connections)
- [Modules](Modules.md) (2 shared connections)
- [YeaHearSystem](YeaHearSystem.md) (2 shared connections)
- [AtomicJsonStore](AtomicJsonStore.md) (1 shared connections)
- [YeaHearSystem.kt](YeaHearSystem.kt.md) (1 shared connections)
- [.onCreate](onCreate.md) (1 shared connections)
- [0.0.5 (2026-12-29)](0.0.5_2026-12-29.md) (1 shared connections)

## Source Files

- `docs/DECISIONS.md`
- `docs/RESEARCH.md`
- `engine/src/main/kotlin/io/github/yada912/yeahear/engine/playback/YeaHearPlaybackService.kt`

## Audit Trail

- EXTRACTED: 37 (86%)
- INFERRED: 6 (14%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*