# Architecture

`yea-hear` keeps audio processing, network sync, and UI rendering strictly separated so the phone
does minimal work when the screen is off or the EQ is flat.

```
YouTube InnerTube (audio/* only) ──┐
Offline Stereo Test WAV ───────────┴─> ExoPlayer (Media3 MediaSessionService)
                                            │
                                            ▼
                                 StereoEqAudioProcessor (Float PCM)
                                 ├─ isActive() == false when flat & EQ tab closed (0 CPU bypass)
                                 ├─ StereoEqChain (10-band L/R biquads + attenuation balance + limiter)
                                 └─ LightweightSpectrum (only when EqualizerScreen is mounted)
                                            │
                                            ▼
                                    Android AudioTrack
                                            │
AudioDeviceCallback + UsbManager ──> AudioOutputMonitor ──> OutputProfileManager
                                                                 │
                                        auto-recalls L/R EQ ─────┘

LAN Host/Client:
NsdManager (_yeahear._tcp.) ──> TCP NDJSON Control (play/pause/seek/volume/EQ/balance)
                            └── UDP Clock Probes (NTP 4-timestamp) ──> ClockSyncFilter ──> DriftController
                                                                                               │
                                                                           PlaybackParameters ─┘
```

`YeaHearSystem` is the single facade exposed to `:app`. All UI screens observe its `StateFlow`s
and call its methods — no Android audio or socket code lives in Compose screens.

## Modules

| Module | Responsibility | Key Types |
| --- | --- | --- |
| `:core` | Pure Kotlin logic, zero Android imports, JVM unit tests | `PlayerConfig`, `StereoEqChain`, `OutputKeyResolver`, `OutputProfileManager`, `QueueEngine`, `InnerTubeModels`, `YtMusicAuth`, `YtMusicBrowse`, `LrcParser`, `SyncCodec`, `ClockSyncFilter`, `DriftController` |
| `:engine` | Android audio, Media3 service, USB/BT detection, HTTP, LAN sync | `YeaHearSystem`, `StereoEqAudioProcessor`, `TestToneGenerator`, `AudioOutputMonitor`, `InnerTubeClient`, `YtMusicClient`, `LyricsClient`, `ArtworkLoader`, `SyncEngine`, `YeaHearPlaybackService`, `AtomicJsonStore` |
| `:app` | Pure-black OLED Compose UI + login & lockscreen activities | `Hud`, `HomeFeedScreen`, `NowPlayingScreen`, `EqualizerScreen`, `SearchQueueScreen`, `SyncScreen`, `SettingsScreen`, `YtMusicLoginActivity`, `LockscreenPlayerActivity` |

## Threads & Coroutines

| Thread / Dispatcher | Work |
| --- | --- |
| Main / `Main.immediate` | Compose UI rendering, `YeaHearSystem` state emission, `MediaController` / ExoPlayer calls |
| Adaptive progress loop | 250 ms while `MainActivity` or `LockscreenPlayerActivity` is visible, 5 s while minimized/screen-off, 1.5 s while paused |
| ExoPlayer audio thread | `StereoEqAudioProcessor.queueInput()` (zero heap allocations in steady state) |
| `Dispatchers.IO` | `InnerTubeClient` HTTP POSTs, `TestToneGenerator` WAV write, `SyncEngine` TCP/UDP loops |
| `Dispatchers.Default` | `diagnosticsJson()` codec scan when opening Settings |

## Invariants That Must Hold

1. **Pure `:core`:** Never add `android.*` or `androidx.*` imports to `:core`.
2. **Zero-CPU flat bypass:** When `StereoEqChain.isBypass(profile)` is `true` and no spectrum listener
   is attached, `StereoEqAudioProcessor.isActive()` must return `false`.
3. **Zero audio-thread allocations:** Pre-allocated `scratch` buffer and fixed arrays inside
   `ChannelBiquad` / `StereoLimiter`.
4. **Attenuation-only balance:** Left/right balance never boosts a channel above unity.
5. **Single-source theming:** Compose screens read colors, typography, radii, and strokes solely
   from `LocalHud.current` (`ui_config.json`).
6. **Atomic config persistence:** `AtomicJsonStore` never overwrites a valid JSON file with invalid input.
