# yea-hear

**Version 0.1.** A lightweight, ad-free Android music player with independent Left/Right
per-device equalization, synchronized multi-device LAN playback, and a modular JSON-driven pure-black
OLED interface.

> **Early version.** The core logic is unit-tested on the JVM and both Debug and Release APKs build
> cleanly, but it has **not been proven on a real phone yet**. [Status](docs/STATUS.md) lists what is
> tested, what is unproven, and what is not built.

## What it does

- **YouTube Music account & native scenes:** Optional on-demand WebView login (`SAPISIDHASH`)
  unlocks personalized **Home** (mood chips, Listen again, Song mixes), **Explore**, **Library**,
  **Up Next** (automix filter chips + save queue to playlist), **Related**, **Like/Dislike**,
  **Add to Playlist**, and **Radio Mix**, plus a persistent OLED mini-player bar.
- **Spotify-style synced lyrics:** Dual-source resolver (LRCLIB + YouTube Music `MPLYt*` fallback)
  with tap-to-seek scrolling lyrics on **Play** and an optional 3-line synced focus block on the
  expanded OLED lockscreen (`lockscreen.showLyrics`).
- **Ad-free YouTube audio playback:** Resolves audio-only adaptive streams directly through YouTube
  InnerTube (`OPUS` preferred, `AAC` fallback) with zero video payload overhead and proactive stream
  URL refresh before expiry.
- **Background & system controls:** Runs inside a Media3 `MediaSessionService` foreground service with
  notification shade controls, compact lockscreen media card, audio-focus handling, unplug pause, and
  Bluetooth/hardware button support.
- **Independent 10-band L/R Equalizer:** Pure-Kotlin Float PCM `StereoEqAudioProcessor` with Link/Unlink
  L/R toggle, dual Cyan/Amber frequency curves, attenuation-only L/R balance slider with exact dB
  readout, preamp gain, and lookahead peak limiter. **True zero-CPU pass-through** when flat.
- **Per-device unique EQ & wired/wireless outputs:** Automatically detects USB-C DACs (VID:PID),
  3.5mm headphones/headsets/line-out, Bluetooth A2DP/LE Audio, and built-in speakers, recalling each
  device's saved profile automatically. Supports named slots for multiple 3.5mm IEMs on the same jack.
- **Multi-device synchronized playback & remote control:** LAN discovery via NSD (`_yeahear._tcp.`),
  adaptive UDP NTP-style clock sync, and NDJSON TCP control allowing the host to synchronize playback
  and remotely adjust volume, balance, or EQ globally or per device.
- **Modular OLED UI:** Pure-black `#000000` canvas, anti-halation `#F2F2F5` text, thin hairline
  borders, tonal card elevation, monospaced telemetry badges, left/right/hidden quick-control rail,
  expanded OLED lockscreen player with quick EQ presets, and live `ui_config.json` customization.
- **Local files & offline test signal:** Pick local device audio files (`audio/*` via Android SAF)
  or play the built-in 16-second stereo WAV chord generator without internet access.
- **Lightweight artwork & persistent queue:** Bounded 6 MB `LruCache` artwork loader
  (`HttpURLConnection`, no Glide/Coil bloat) and atomic queue/position persistence across restarts.

## Install

**[Download yea-hear.apk](https://github.com/Yada912/yea-hear/releases/latest/download/yea-hear.apk)**
on your phone (Android 8.0 or newer). Android may ask you to allow installs from your browser, and
Play Protect may warn because it is not from the Play Store.

Preview downloads (`io.github.yada912.yeahear.preview`) are signed with a
[public test key](docs/DECISIONS.md) so new previews update over old ones — only trust APKs from
this repository's [Releases](https://github.com/Yada912/yea-hear/releases) page.

## Where things are

| Folder | What it holds |
| --- | --- |
| `core` | Pure Kotlin rules (zero Android imports): `PlayerConfig`, `StereoEqChain`, `OutputProfile`, `QueueEngine`, `InnerTubeModels`, `SyncProtocol` |
| `engine` | Android & Media3 layer: `YeaHearSystem`, `StereoEqAudioProcessor`, `AudioOutputMonitor`, `InnerTubeClient`, `SyncEngine`, `YeaHearPlaybackService` |
| `app` | Jetpack Compose OLED UI & `LockscreenPlayerActivity`. All colors/radii come from `LocalHud` (`ui_config.json`) |
| `docs` | [Architecture](docs/ARCHITECTURE.md), [Decisions](docs/DECISIONS.md), [Research](docs/RESEARCH.md), [Design System](docs/DESIGN_SYSTEM.md), [Status](docs/STATUS.md), [User Guide](docs/USER_GUIDE.md), [Phone Test](docs/PHONE_TEST.md) |
| `scripts` | `graph.py` — rebuilds the knowledge graph with doc/decision/research cross-links |
| `graphify-out` | Persistent knowledge graph (`graph.json`, `GRAPH_REPORT.md`, `graph.html`, `wiki/`) |

Changes are listed in the [changelog](CHANGELOG.md).

## Build

Requires JDK 17+ and Android SDK platform 37 (no NDK or CMake required). Set `ANDROID_HOME` (or
`sdk.dir=...` in `local.properties`). On Windows use `gradlew.bat`.

```powershell
./gradlew :core:test                  # pure-Kotlin logic tests, no phone needed
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:assembleRelease        # R8-minified, resource-shrunk release APK
py -3 scripts/graph.py                # rebuild knowledge graph (requires graphifyy)
```

On Windows outside Android Studio, if Gradle reports `Unable to establish loopback connection`, set:

```powershell
$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=D:\W\Cache\tmp'
```

## Privacy

Configuration (`ui_config.json`), device EQ profiles (`device_profiles.json`), and queue state stay
on the phone with `android:allowBackup="false"`. Network traffic occurs only for:

- YouTube InnerTube search and audio-only stream resolution when you search or play a YouTube track.
- Local Wi-Fi (LAN) discovery and sync packets when you explicitly enable Host or Join mode in Sync.

No analytics SDKs, crash reporters, ads, or third-party tracking libraries are included.

## Collaborate (Humans & AI Agents)

Start with [CONTRIBUTING.md](CONTRIBUTING.md). AI agents should read [AGENTS.md](AGENTS.md) first
(which also serves as the target of [CLAUDE.md](CLAUDE.md)), and query `graphify-out/` before
editing code.

## Licence

[PolyForm Noncommercial 1.0.0](LICENSE).

- **You may** use, study, change and share it for any noncommercial purpose. Pass on the licence and
  the "Required Notice" line in [NOTICE](NOTICE) with every copy.
- **You may not** use it commercially without separate written permission from the owner.

The source is open to everyone. Because of the commercial limit it is called "source available", not
"open source" as defined by the Open Source Initiative. The [licence text](LICENSE) governs.
