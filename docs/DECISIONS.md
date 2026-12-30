# Decisions

Each entry states what was chosen, why, and what would change it.

## D1 Media3 ExoPlayer with Float PCM `BaseAudioProcessor`
`YeaHearPlaybackService` hosts `ExoPlayer` with a custom `DefaultAudioSink` carrying
`StereoEqAudioProcessor` outputting `C.ENCODING_PCM_FLOAT`. Media3 gives resilient background
operation, `MediaSession` notification/lockscreen integration, audio focus, becoming-noisy unplug
handling, and hardware media buttons out of the box (R1).

## D2 Pure-Kotlin 10-band L/R DSP instead of `AudioEffect.Equalizer` or C++/JNI
Android's built-in `AudioEffect.Equalizer` applies identical gains to both channels and cannot do
independent Left/Right EQ (R2). Writing `StereoEqChain` in pure Kotlin avoids NDK/CMake build weight
and ABI bloat while allowing direct JVM unit testing of filter response, balance, and limiter behavior.
Untouched bands (`|dB| < 0.05`) are skipped and flat profiles return `isActive() == false` for true
zero-CPU pass-through.

## D3 Direct InnerTube over `HttpURLConnection`, no NewPipeExtractor/OkHttp/Ktor
`InnerTubeClient` sends minimal JSON payloads directly to InnerTube endpoints using stdlib
`HttpURLConnection` and `kotlinx.serialization` (R4). This eliminates multi-megabyte parsing and
HTTP client dependencies while keeping request building and parsing testable in `:core`
(`InnerTubeModels`). Change this if YouTube requires JS deciphering or multi-platform extraction.

## D4 Audio-only Opus-first stream selection and proactive expiry refresh
`InnerTubeModels.parsePlayerAudioStream` strictly filters `adaptiveFormats` to `audio/*`, ranking
`OPUS` first (or `AAC` when chosen in Settings) so video payloads are never downloaded (R4).
`YeaHearSystem` reads the URL `expire` query parameter and refreshes silently 5 minutes before
expiry, plus retries once on `ERROR_CODE_IO_BAD_HTTP_STATUS`.

## D5 Deterministic output keys with `UsbManager` VID:PID and analog slots
`AudioOutputMonitor` combines `AudioDeviceCallback` with `UsbManager` vendor/product IDs because
`AudioDeviceInfo.getAddress()` returns unstable ALSA `card=N;device=M` strings for USB DACs and empty
strings for 3.5mm jacks (R3). `OutputKeyResolver` creates stable keys, and `DeviceAudioProfile.slots`
lets users maintain multiple named EQ profiles (for example, different IEMs) on the same 3.5mm jack.

## D6 LAN multi-device sync via NSD, UDP NTP probes, and NDJSON TCP
`SyncEngine` registers/discovers `_yeahear._tcp.` with `NsdManager`, exchanges 4-timestamp UDP clock
probes filtered by `ClockSyncFilter` (minimum-RTT rolling window + EWMA), and sends targeted or
broadcast NDJSON control commands over TCP (R5). `DriftController` keeps `PlaybackParameters` at
`1.0f` inside a `±4 ms` deadband so ExoPlayer's resampler uses zero extra CPU when already locked.
After 8 rapid lock-in probes (500 ms), probe cadence drops to 4 s steady-state to save battery.

## D7 Modular `ui_config.json` combining `de-cam` schema with RonDesignLab cues
`PlayerConfig` reuses the validated JSON schema discipline from `de-cam` (`hud_config.json`),
adding RonDesignLab-inspired anti-halation `#F2F2F5` primary text on pure OLED `#000000`, subtle
tonal surface elevation (`#111111` / `#1A1A1E`), functional accent restraint, and structured
telemetry cards for audio/sync state (R7, R8).

## D8 Dual lockscreen model: system Media3 card plus expanded OLED activity
Android provides the compact system notification/lockscreen card automatically via `MediaSession`.
`LockscreenPlayerActivity` adds an optional expanded pure-black OLED view with periodic
anti-burn-in pixel shift and one-tap EQ preset switching (R1, R6).

## D9 `AtomicFile` JSON persistence instead of Room/SQLite
Two tiny JSON documents (`ui_config.json` and `device_profiles.json`) do not justify Room, SQLite
migrations, or annotation processing. `AtomicJsonStore` guarantees invalid writes never corrupt the
last good file.

## D10 PolyForm Noncommercial 1.0.0 licence
Chosen to match the owner's sibling repositories (`de-cam`, `card-scanner`). Source-available for
personal/noncommercial use, study, and modification; commercial use requires separate written
permission.

## D11 Attenuation-only L/R balance
`StereoEqChain.targetChannelGains` shifts perceived image Left by attenuating Right (and vice versa)
instead of boosting one channel. This prevents unexpected clipping when users adjust balance quickly
from the Now Playing screen.

## D12 On-demand FFT spectrum tied to screen lifecycle
`LightweightSpectrum` (1024-sample radix-2 FFT, 24 bars) runs only while `EqualizerScreen` is
composed (`DisposableEffect`). Leaving the EQ screen or locking the phone immediately detaches the
listener so background playback pays zero FFT overhead.

## D13 Built-in offline stereo test WAV
`TestToneGenerator` synthesizes a 16-second stereo chord WAV in app cache with distinct L/R shimmer
frequencies so playback, looping, independent L/R EQ, and balance can be verified offline on any
phone without relying on YouTube availability.

## D14 No hardcoded UI colors or external icon packs
Every visual token flows through `LocalHud` in `Theme.kt`, and `Components.kt` embeds a compact
24x24 single-stroke SVG-path icon registry whose stroke weight scales dynamically from
`ui_config.json` (`geometry.iconStrokeDp`).

## D15 Public preview test key for GitHub downloads
Same model as `de-cam`: preview APKs use `applicationIdSuffix = ".preview"` and the committed
`app/preview.keystore` so consecutive GitHub preview releases update in place without uninstalling.
Only trust downloads from this repository's official Releases page. Private keys belong strictly to
production release builds.

## D16 `MediaSession` `ForwardingPlayer` for hardware and lockscreen queue navigation
`ExoPlayer` holds only the active single `MediaItem` so stream URLs refresh cleanly without stale
pre-resolved entries. Wrapping `ExoPlayer` inside a Media3 `ForwardingPlayer` in
`YeaHearPlaybackService` exposes `COMMAND_SEEK_TO_NEXT`/`PREVIOUS` to the system notification shade,
compact lockscreen card, and Bluetooth headset buttons while delegating straight into `QueueEngine`.

## D17 Bounded `LruCache` artwork loader and persistent queue via `AtomicJsonStore`
`ArtworkLoader` downloads and downsamples album covers with stdlib `HttpURLConnection` and
`BitmapFactory` into a 6 MB `LruCache`, avoiding Glide/Coil APK overhead. `QueueSnapshot` persists
through `AtomicJsonStore` to `queue_state.json` on queue edits, track changes, and pause.

## D18 On-demand WebView sign-in with `SAPISIDHASH` for YouTube Music (`WEB_REMIX`)
`YtMusicLoginActivity` opens a disposable Android `WebView` only during login to capture the user's
YouTube Music cookie (`__Secure-3PAPISID` / `SAPISID`) and `VISITOR_DATA`, then closes immediately
so zero WebView runs in the background. `YtMusicClient` sends authenticated `WEB_REMIX` JSON calls
using SHA-1 `SAPISIDHASH` headers over stdlib `HttpURLConnection` (R9). Cookies stay locally in
`ytm_account.json` (`allowBackup="false"`) and are never logged or exported in `diagnosticsJson()`.

## D19 Dual-source synced lyrics (LRCLIB + YouTube Music fallback) with optional lockscreen display
`LyricsClient` queries open LRC records from LRCLIB (`/api/get` then `/api/search`) first and falls
back to YouTube Music `browse(MPLYt...)` (`timedLyricsData` or plain text), preferring synced
results closest in duration (R10). `LrcParser.activeLineIndex` runs O(log N) binary search over
cached lines, powering both Spotify-style tap-to-seek lyrics in `NowPlayingScreen` and an optional
3-line focus block in `LockscreenPlayerActivity` controlled by `lockscreen.showLyrics`.

## D20 `MediaController` session binding, `MediaButtonReceiver`, and adaptive progress cadence
`YeaHearSystem.ensureServiceStarted()` binds `YeaHearPlaybackService` via Media3 `MediaController`
+ `SessionToken` instead of raw `startForegroundService()`, letting Media3 promote to a real
`mediaPlayback` foreground service automatically when playback starts without risking
`ForegroundServiceDidNotStartInTimeException`. `MediaButtonReceiver` handles headset/Bluetooth
buttons while minimized or locked, `onTaskRemoved()` honors `behavior.backgroundPlayback`, and
`onUiForegroundChanged()` relaxes the progress/expiry loop from 250 ms (UI visible) to 5 s
(minimized/screen-off) to minimize background CPU wakeups.
