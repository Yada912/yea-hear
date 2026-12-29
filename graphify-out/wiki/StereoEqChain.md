# StereoEqChain

> 20 nodes · cohesion 0.14

## Key Concepts

- **StereoEqChain** (26 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.process()** (9 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.isBypass()** (7 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **StereoLimiter** (7 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **ChannelBiquad** (6 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.configure()** (5 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **Invariants That Must Hold** (5 connections) — `docs/ARCHITECTURE.md`
- **.targetChannelGains()** (4 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **FloatArray** (3 connections)
- **.reset()** (3 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.process()** (3 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.diagnosticsJson()** (3 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt`
- **.configurePeak()** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.step()** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.preset()** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.normalized()** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.baseWrap()** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **D11 Attenuation-only L/R balance** (2 connections) — `docs/DECISIONS.md`
- **.reset()** (1 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- **.reset()** (1 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`

## Relationships

- [StereoEqProfile](StereoEqProfile.md) (8 shared connections)
- [0.0.5 (2026-12-29)](0.0.5_2026-12-29.md) (5 shared connections)
- [StereoEqChain.kt](StereoEqChain.kt.md) (4 shared connections)
- [StereoEqChainTest](StereoEqChainTest.md) (4 shared connections)
- [EqualizerScreen.kt](EqualizerScreen.kt.md) (3 shared connections)
- [Modules](Modules.md) (3 shared connections)
- [NowPlayingScreen.kt](NowPlayingScreen.kt.md) (2 shared connections)
- [SyncScreen.kt](SyncScreen.kt.md) (2 shared connections)
- [AtomicJsonStore](AtomicJsonStore.md) (2 shared connections)
- [LockscreenPlayerActivity.kt](LockscreenPlayerActivity.kt.md) (1 shared connections)
- [StereoEqChainTest.kt](StereoEqChainTest.kt.md) (1 shared connections)
- [YeaHearSystem.kt](YeaHearSystem.kt.md) (1 shared connections)

## Source Files

- `core/src/main/kotlin/io/github/yada912/yeahear/core/audio/StereoEqChain.kt`
- `docs/ARCHITECTURE.md`
- `docs/DECISIONS.md`
- `engine/src/main/kotlin/io/github/yada912/yeahear/engine/YeaHearSystem.kt`

## Audit Trail

- EXTRACTED: 60 (91%)
- INFERRED: 6 (9%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*