# Status

Updated after adding YouTube Music account integration, native scenes, and synced lyrics (unreleased after `0.1`). **New YT Music account & lyrics flows have not run on a physical phone yet.**

## Proven on JVM / local build host

- Pure-Kotlin `:core` unit tests (`./gradlew.bat --console=plain :core:test`): **33/33 passed**, 0 failed, 0 skipped across `InnerTubeModelsTest` (4), `LyricsEngineTest` (3), `OutputProfileTest` (2), `PlayerConfigTest` (4), `QueueEngineTest` (5), `StereoEqChainTest` (6), `SyncProtocolTest` (3), `YtMusicAuthTest` (3), and `YtMusicBrowseTest` (3).
- Android Debug build (`:app:assembleDebug`): **PASS** — `app/build/outputs/apk/debug/app-debug.apk` (**15.19 MB**).
- Android Preview build (`:app:assemblePreview`, R8-minified + resource-shrunk + `lintVitalPreview`, signed with `app/preview.keystore`): **PASS** — `app/build/outputs/apk/preview/app-preview.apk` (**2.31 MB** / 2,422,297 bytes). Zero Kotlin compiler warnings across `:core`, `:engine`, and `:app`.
- Knowledge graph (`py -3 scripts/graph.py`): **PASS** — 992 nodes, 2,605 edges, 50 communities, 60 wiki articles (`graphify-out/wiki/index.md`), 30 `D*`/`R*` notes indexed with 14 deterministic cross-links added; `py -3 -m graphify query "LrcParser"` verified.

## Not proven (requires real Android hardware)

| What | Why |
| --- | --- |
| YouTube Music WebView sign-in (`YtMusicLoginActivity`) & `SAPISIDHASH` cookie acceptance | Requires signing into a real Google/YT Music account on device |
| Home / Explore / Library / Detail / Up Next automix chips & Related tabs | Real `WEB_REMIX` payloads vary slightly across accounts/regions and need live verification |
| Like / Dislike / Add to Playlist / Save Queue as Playlist / Radio Mix | Requires authenticated YT Music write calls on a real account |
| LRCLIB & YT Music `MPLYt*` synced lyrics & OLED lockscreen 3-line toggle | Needs live playback testing with vocal and instrumental tracks |
| Live YouTube InnerTube stream playback & signature acceptance | YouTube occasionally updates client headers/tokens per region; needs real device playback test |
| USB-C DAC identification via `UsbManager` VID:PID | Requires physically plugging in one or more USB-C DACs |
| 3.5mm wired headset vs. Bluetooth A2DP auto-EQ recall | Requires switching real audio outputs while playing |
| Multi-device LAN NSD discovery & sub-10 ms sync drift | Requires two Android devices on the same Wi-Fi network |
| Notification / Bluetooth hardware Next & Previous buttons (`ForwardingPlayer`) | Needs real device lockscreen and headset test |
| Expanded OLED lockscreen over real keyguard | Behavior varies across OEM lockscreens (Android 8–16) |
| Long-running screen-off playback & battery draw | Needs 30+ minute soak test with screen off on target phone |
| Local SAF audio file playback & persistent queue restore | Needs real device force-close and reopen test |

## Not built yet

- Landscape/tablet split layout.
- Android Quick Settings tile for instant EQ preset switching.
- Android instrumentation tests (`connectedDebugAndroidTest`).
