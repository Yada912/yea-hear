# Research

Checked in December 2026. Items marked *inferred* are design synthesis rather than measured facts.

## R1 Media3 ExoPlayer `BaseAudioProcessor` and `MediaSessionService`
[Media3 documentation](https://developer.android.com/media/media3/session/background-playback)
recommends `MediaSessionService` for background audio, notification shade controls, compact
lockscreen cards, and Bluetooth/hardware media buttons. Injecting a custom `BaseAudioProcessor` into
`DefaultAudioSink.DefaultAudioProcessorChain` requesting `C.ENCODING_PCM_FLOAT` avoids repeated
integer-float conversions during multi-band filtering and lets `isActive()` bypass flat profiles.
Affects D1, D8.

## R2 Android `AudioEffect.Equalizer` lacks independent L/R channels
Android's platform `android.media.audiofx.Equalizer` exposes only shared band levels across all
channels and varies in band count/quality across OEM DSP implementations. Independent Left/Right
equalization requires in-app PCM DSP processing. Affects D2.

## R3 `AudioDeviceCallback`, `AudioDeviceInfo.getAddress()`, and USB DACs
Per [Android AudioManager documentation](https://developer.android.com/reference/android/media/AudioManager),
`AudioDeviceCallback` reports connect/disconnect events for wired, USB, and Bluetooth outputs.
However, `AudioDeviceInfo.getAddress()` often returns empty strings for analog 3.5mm jacks and
unstable ALSA paths (`card=1;device=0`) for USB DACs. Pairing with `UsbManager` `vendorId`/`productId`
yields durable hardware keys for USB DACs, while named slots solve multiple analog IEMs on one jack.
Affects D5.

## R4 YouTube InnerTube vs NewPipeExtractor
Direct JSON calls against InnerTube endpoints (`ANDROID_VR` / `IOS` client profiles for player,
`WEB` for search) avoid NewPipeExtractor's heavier scraping/transitive dependencies and map cleanly
to `kotlinx.serialization`. Returned adaptive stream URLs carry an `expire` epoch timestamp and
require proactive refresh during long queues or paused sessions. Affects D3, D4.

## R5 Multi-device audio synchronization (NSD, NTP, `PlaybackParameters`)
Using `NsdManager` DNS-SD for LAN discovery, monotonic clocks (`SystemClock.elapsedRealtime()`)
with 4-timestamp NTP probes and minimum-RTT window filtering rejects Wi-Fi jitter spikes. Scheduling
playback at a shared future host epoch aligns starts, and ExoPlayer `PlaybackParameters` adjusts
drift gently within a deadband without audible jumps. Affects D6.

## R6 Android foreground media service & Doze constraints
Android requires `FOREGROUND_SERVICE_MEDIA_PLAYBACK` with `foregroundServiceType="mediaPlayback"`
for reliable screen-off audio playback. `ExoPlayer.setWakeMode(C.WAKE_MODE_NETWORK)` keeps CPU and
Wi-Fi awake during active streaming, and users on aggressive OEM battery managers can opt into
`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` from Settings. Affects D1, D8.

## R7 RonDesignLab dark-mode & audio UI principles
Review of [RonDesignLab's portfolio](https://rondesignlab.com/) (including audio/collaboration
concepts **Tunez**, **Muse**, and **SoundMotion**) highlights five transferable principles:
1. Softened off-white primary text instead of stark `#FFFFFF` to curb halation/eye strain on dark canvases.
2. Tonal surface elevation (subtle stepped dark greys) instead of heavy shadows to separate cards cleanly.
3. Restrained, purposeful accent color reserving bright tones for active state, sync locks, and primary transport.
4. Decluttered audio workspaces turning dense parameters (EQ, sync, waveforms) into clear modular cards.
5. Collaborative session cards exposing per-participant controls and live sync status at a glance.
Affects D7.

## R8 Sibling repository conventions (`de-cam` & `card-scanner`)
*Inferred* from `d:\Projects\de-cam` and `d:\Projects\card-scanner`: pure-Kotlin `:core` + Android
`:engine` + Compose `:app` split, JSON-validated `Hud` theme configuration with live editor and
import/export, single-stroke geometric icons, copyable phone audit JSON, PolyForm Noncommercial 1.0.0
with `NOTICE`, honest `STATUS.md` tracking emulator vs. phone proof, and `graphify-out/` graph.
Affects D7, D9, D10, D14.

## R9 YouTube Music InnerTube `WEB_REMIX` endpoints & `SAPISIDHASH` auth
YouTube Music's web client uses `WEB_REMIX` (`X-YouTube-Client-Name: 67`) against
`https://music.youtube.com/youtubei/v1/` (`browse` with `FEmusic_home`, `FEmusic_explore`,
`FEmusic_liked_playlists`, `FEmusic_liked_videos`, `FEmusic_history`; `next` for Up Next, automix
chips, `MPLYt*` lyrics, and `MPTRt*` related tabs; `account/account_menu`, `like/*`,
`playlist/create`, `browse/edit_playlist`). Authenticated requests require `Cookie` plus
`Authorization: SAPISIDHASH <epoch>_<sha1(epoch + " " + sapisid + " " + origin)>`. Affects D18.

## R10 LRCLIB open synced lyrics API
[LRCLIB](https://lrclib.net/docs) serves anonymous, key-free synced LRC (`syncedLyrics`) and plain
lyrics (`plainLyrics`) via `GET /api/get` (duration-matched) and `GET /api/search`, requiring only a
descriptive `User-Agent` header. Combining LRCLIB with YouTube Music's `MPLYt*` browse fallback
yields broad synced coverage with zero paid API dependency. Affects D19.
