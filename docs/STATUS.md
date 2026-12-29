# Status

Updated after build and verification of version 0.0.5 (Preview). **No physical Android phone has run this code yet.**

## Proven on JVM / local build host

- Pure-Kotlin `:core` unit tests (`./gradlew.bat --console=plain :core:test`): **24/24 passed**, 0 failed, 0 skipped across `InnerTubeModelsTest` (4), `OutputProfileTest` (2), `PlayerConfigTest` (4), `QueueEngineTest` (5), `StereoEqChainTest` (6), and `SyncProtocolTest` (3).
- Android Debug build (`:app:assembleDebug`): **PASS** — `app/build/outputs/apk/debug/app-debug.apk` (**14.93 MB**).
- Android Preview build (`:app:assemblePreview`, R8-minified + resource-shrunk + `lintVitalPreview`, signed with `app/preview.keystore`): **PASS** — `app/build/outputs/apk/preview/app-preview.apk` (**2.09 MB**). Zero Kotlin compiler warnings across `:core`, `:engine`, and `:app`.
- Knowledge graph (`py -3 scripts/graph.py`): **PASS** — 781 nodes, 1,905 edges, 44 communities, 54 wiki articles (`graphify-out/wiki/index.md`), 25 `D*`/`R*` notes indexed with 12 deterministic cross-links added; `py -3 -m graphify query "ArtworkLoader"` verified.

## Not proven (requires real Android hardware)

| What | Why |
| --- | --- |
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
