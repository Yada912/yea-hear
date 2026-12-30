# Changelog

## Unreleased (after 0.1)

- **YouTube Music account & scenes (`D18`, `R9`)**:
  - On-demand WebView sign-in (`YtMusicLoginActivity`) + cookie-paste fallback storing session
    locally in `ytm_account.json` (`SAPISIDHASH` auth, never logged or exported).
  - Pure-Kotlin `YtMusicAuth` and `YtMusicBrowse` parsers + `YtMusicClient` for **Home** (mood
    chips, Listen again, Song mixes), **Explore**, **Library** (Playlists, Liked, History, Albums,
    Artists), Album/Playlist/Artist detail pages, **Up Next** (automix chips + save queue to
    playlist), **Related**, **Like/Dislike**, **Add to Playlist**, and **Radio Mix**.
  - Persistent OLED **Mini-Player Bar** above a clean 5-tab bottom navigation (`Home`, `Play`,
    `Search`, `EQ`, `Sync`; `Config` via top bar gear icon).
- **Spotify-style synced lyrics (`D19`, `R10`)**:
  - Pure-Kotlin `LrcParser` (O(log N) binary-search active-line lookup, multi-tag/offset support,
    YouTube title cleanup) + dual-source `LyricsClient` (LRCLIB + YouTube Music `MPLYt*` fallback).
  - Interactive tap-to-seek **LYRICS** tab on **Play**, plus an optional minimal 3-line synced
    focus block on **OLED Lockscreen** toggled via `lockscreen.showLyrics` or the lockscreen pill.
- **Hardened background playback (`D20`)**:
  - Replaced raw `startForegroundService()` with official Media3 `MediaController` + `SessionToken`
    binding, registered `MediaButtonReceiver`, added `EXTRA_OPEN_PLAYER` notification deep-link,
    live background service badge + `backgroundPlayback` / `pauseOnUnplug` toggles in **Config**,
    and adaptive 250 ms → 5 s progress cadence when minimized or screen-off.

## 0.1 (2026-12-29)

- Bumped version to `0.1` (`versionCode = 2`).
- Fixed GitHub Actions `CI` and `Release` workflows for SHA-256 repositories (`actions/checkout@v7`,
  `actions/setup-java@v6`) and restored executable mode (`100755`) on `gradlew`.
- Published signed preview APK (`yea-hear.apk`) and checksum (`yea-hear.apk.sha256`) on GitHub Releases.

## 0.0.5 (2026-12-29)

Initial preview release of `yea-hear`:

- **Core (`:core`)**: Pure-Kotlin `PlayerConfig` / `ui_config.json` codec with full validation,
  10-band independent L/R `StereoEqChain` with zero-CPU flat bypass and lookahead `StereoLimiter`,
  `LightweightSpectrum` FFT, deterministic `OutputKeyResolver` & analog IEM slot manager,
  `QueueEngine` with `QueueSnapshot` persistence (loop, repeat-one, reversible shuffle), YouTube
  InnerTube audio-only models/parsers (`ANDROID_VR` / `IOS` / `ANDROID_MUSIC` +
  `parsePlayabilityError`), and LAN `SyncProtocol` (`ClockSyncFilter` + deadband `DriftController`).
- **Engine (`:engine`)**: `YeaHearSystem` facade, Float PCM `StereoEqAudioProcessor` (zero Media3
  deprecation warnings), bounded 6 MB `LruCache` `ArtworkLoader`, persistent `queue_state.json`,
  offline 16 s stereo test WAV generator, `AudioOutputMonitor` (3.5mm, USB-C DAC VID:PID, Bluetooth,
  Speaker), `HttpURLConnection` `InnerTubeClient`, NSD + UDP/TCP `SyncEngine`, and Media3
  `YeaHearPlaybackService` with `ForwardingPlayer` wiring queue-backed Next/Previous on notification,
  lockscreen, and Bluetooth/hardware buttons.
- **App (`:app`)**: Pure-black OLED Jetpack Compose UI implementing `NowPlayingScreen` (with real
  album artwork + geometric waveform fallback), `EqualizerScreen` (dual Cyan/Amber L/R curves + live
  FFT), `SearchQueueScreen` (IME search action, Play Next, Local Audio SAF picker, offline stereo
  test tone), `SyncScreen`, `SettingsScreen` (live `ui_config.json` editor + audio audit),
  `MainActivity` (API 31+/33+ runtime permissions), and `LockscreenPlayerActivity` (expanded OLED
  view with hairline progress bar, dynamic keep-screen-on, burn-in shift, and quick EQ presets).
- **Preview signing & CI**: Public preview keystore (`app/preview.keystore`, `D15`), GitHub Actions
  CI and Release workflows publishing `yea-hear.apk` + SHA-256 checksum.
- **Collaboration & Docs**: `LICENSE` (PolyForm Noncommercial 1.0.0), `NOTICE`, `README.md`,
  `AGENTS.md`, `CLAUDE.md`, `CONTRIBUTING.md`, `docs/*`, and `graphify-out/` knowledge graph via
  `scripts/graph.py`.
