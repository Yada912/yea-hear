# SyncEngine

> God node · 45 connections · `engine/src/main/kotlin/io/github/yada912/yeahear/engine/sync/SyncEngine.kt`

**Community:** [SyncEngine](SyncEngine.md)

## Connections by Relation

### calls
- [YeaHearSystem](YeaHearSystem.md) `EXTRACTED`
- ClockSyncFilter `EXTRACTED`
- SyncState `EXTRACTED`

### contains
- SyncEngine.kt `EXTRACTED`

### documents
- [Modules](Modules.md) `EXTRACTED`
- Threads & Coroutines `EXTRACTED`
- D6 LAN multi-device sync via NSD, UDP NTP probes, and NDJSON TCP `EXTRACTED`

### imports
- [YeaHearSystem.kt](YeaHearSystem.kt.md) `EXTRACTED`

### method
- .stopAll() `EXTRACTED`
- .handleClientMessage() `EXTRACTED`
- .connectToHost() `EXTRACTED`
- .runClientStatusLoop() `EXTRACTED`
- .sendLine() `EXTRACTED`
- .startHost() `EXTRACTED`
- .broadcast() `EXTRACTED`
- .sendToTarget() `EXTRACTED`
- .handleAcceptedPeer() `EXTRACTED`
- .findLocalIpv4() `EXTRACTED`
- .startClientDiscovery() `EXTRACTED`
- .broadcastPlayAtEpoch() `EXTRACTED`
- .runUdpClockServer() `EXTRACTED`
- .runUdpClockProbes() `EXTRACTED`
- .hostNowEpochMs() `EXTRACTED`
- .broadcastSeek() `EXTRACTED`
- .sendPeerEq() `EXTRACTED`
- .runTcpHostServer() `EXTRACTED`
- .upsertPeer() `EXTRACTED`
- .registerNsd() `EXTRACTED`
- *…and 7 more `method` connection(s) not listed (lowest-degree first to go)*

### references
- [0.0.5 (2026-12-29)](0.0.5_2026-12-29.md) `INFERRED`
- [SyncCommandListener](SyncCommandListener.md) `EXTRACTED`
- [Where things are](Where_things_are.md) `INFERRED`
- NsdManager `EXTRACTED`
- Socket `EXTRACTED`
- StateFlow `EXTRACTED`
- ServerSocket `EXTRACTED`
- DatagramSocket `EXTRACTED`
- Job `EXTRACTED`
- Volatile `EXTRACTED`

---

*Part of the graphify knowledge wiki. See [index](index.md) to navigate.*