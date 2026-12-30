# ClockSyncFilter

> 19 nodes · cohesion 0.16

## Key Concepts

- **ClockSyncFilter** (11 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **SyncProtocolTest.kt** (10 connections) — `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- **DriftAction** (9 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **DriftController** (7 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.evaluate()** (6 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **D6 LAN multi-device sync via NSD, UDP NTP probes, and NDJSON TCP** (6 connections) — `docs/DECISIONS.md`
- **SyncProtocolTest** (5 connections) — `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- **Test** (4 connections)
- **NsdManager** (4 connections)
- **.clockFilterRejectsHighRttWifiSpike()** (3 connections) — `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- **.driftControllerUsesDeadbandSpeedNudgeAndHardSeek()** (3 connections) — `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- **R5 Multi-device audio synchronization (NSD, NTP, `PlaybackParameters`)** (3 connections) — `docs/RESEARCH.md`
- **AdjustSpeed** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **ClockSample** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.addMeasurement()** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **HardSeek** (2 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.reset()** (1 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.toHostTimeMs()** (1 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **Hold** (1 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`

## Relationships

- [SyncMessage](SyncMessage.md) (5 shared connections)
- [YeaHearSystem.kt](YeaHearSystem.kt.md) (5 shared connections)
- [SyncCommandListener](SyncCommandListener.md) (5 shared connections)
- [SyncEngine](SyncEngine.md) (3 shared connections)
- [0.0.5 (2026-12-29)](0.0.5_2026-12-29.md) (2 shared connections)
- [Modules](Modules.md) (2 shared connections)
- [PlayerConfig](PlayerConfig.md) (2 shared connections)
- [Decisions](Decisions.md) (2 shared connections)
- [StereoEqProfile](StereoEqProfile.md) (1 shared connections)
- [YtMusicAuth](YtMusicAuth.md) (1 shared connections)

## Source Files

- `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- `docs/DECISIONS.md`
- `docs/RESEARCH.md`

## Audit Trail

- EXTRACTED: 52 (95%)
- INFERRED: 3 (5%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*