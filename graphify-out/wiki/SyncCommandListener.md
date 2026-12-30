# SyncCommandListener

> 20 nodes · cohesion 0.18

## Key Concepts

- **SyncCommandListener** (12 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.handleClientMessage()** (9 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.connectToHost()** (8 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.decode()** (7 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.runClientStatusLoop()** (7 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.sendLine()** (7 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **SyncCodec** (6 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.encode()** (6 connections) — `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- **.syncMessagesRoundTripAsNdjson()** (5 connections) — `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- **.runUdpClockProbes()** (4 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.runUdpClockServer()** (4 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onDriftAction()** (3 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onRemoteEq()** (3 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onRemotePlayAtEpoch()** (3 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.queryDeviceStatus()** (3 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onRemoteBalance()** (2 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onRemotePause()** (2 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onRemoteSeek()** (2 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.onRemoteVolume()** (2 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`
- **.queryPlaybackSnapshot()** (2 connections) — `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`

## Relationships

- [SyncEngine](SyncEngine.md) (12 shared connections)
- [ClockSyncFilter](ClockSyncFilter.md) (5 shared connections)
- [SyncMessage](SyncMessage.md) (5 shared connections)
- [YeaHearSystem.kt](YeaHearSystem.kt.md) (3 shared connections)
- [StereoEqProfile](StereoEqProfile.md) (2 shared connections)
- [Modules](Modules.md) (1 shared connections)
- [QueueEngine](QueueEngine.md) (1 shared connections)

## Source Files

- `core/src/main/kotlin/io/github/yada912/yeahear/core/sync/SyncProtocol.kt`
- `core/src/test/kotlin/io/github/yada912/yeahear/core/SyncProtocolTest.kt`
- `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`

## Audit Trail

- EXTRACTED: 63 (100%)
- INFERRED: 0 (0%)
- AMBIGUOUS: 0 (0%)

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*