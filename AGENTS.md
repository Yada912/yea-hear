# Guide for AI agents

yea-hear is a lightweight, ad-free Android music player (version 0.0.5) with independent Left/Right
per-device EQ, LAN multi-device synchronized playback, and a modular pure-black OLED UI. Its core
constraint is **minimum CPU, battery, and APK overhead** — never trade runtime lightness for
convenience without a documented decision. This file is all you need to start. `CLAUDE.md` points here.

## Know the project

| Question | Where |
| --- | --- |
| What works, what is unproven, what is missing | `docs/STATUS.md` |
| How modules, threads, and audio pipelines fit | `docs/ARCHITECTURE.md` |
| Why each technical choice was made | `docs/DECISIONS.md` (`D1`, `D2`, ...) |
| Verified Android & design facts with sources | `docs/RESEARCH.md` (`R1`, `R2`, ...) |
| Visual tokens, RonDesignLab cues, `ui_config.json` | `docs/DESIGN_SYSTEM.md` |
| End-user feature reference | `docs/USER_GUIDE.md` |
| Which code touches which concept/note | `graphify-out/GRAPH_REPORT.md`, `graphify-out/wiki/index.md`, or `py -3 -m graphify query "<question>"` |

- `core`: **pure Kotlin, zero Android imports.** All DSP math, config validation, device keys, queue logic, InnerTube parsing, and sync filters belong here so they test in seconds on the JVM.
- `engine`: Android + Media3 layer. `YeaHearSystem` is the **only facade** the UI needs.
- `app`: Jetpack Compose OLED UI. Colours, corner radii, outline widths, and icon strokes come from `LocalHud.current` (`ui_config.json`), never from hardcoded literals.

## Work in this loop

1. **Query & read:** Check `docs/STATUS.md`, relevant `docs/DECISIONS.md` entries, and run `py -3 -m graphify query "<topic>"` before modifying unfamiliar code. Do not undo a decision silently — write a new decision if one is superseded.
2. **Verify Android APIs:** Android audio routing, Media3, and foreground service rules vary by API level. Check official documentation rather than relying on memory.
3. **Test first in `:core`:** Put new logic in `:core` with failing JUnit tests before wiring it into `:engine` or `:app`.
4. **Minimal diff:** Keep changes focused. Do not add Room, OkHttp, Ktor, Retrofit, NDK/CMake, NewPipeExtractor, or icon packs without an explicit decision explaining the size/CPU trade-off.
5. **Verify:** Run the checks below before finishing.
6. **Document honestly:** Update `docs/STATUS.md` always, `CHANGELOG.md` for user-visible changes, `docs/DECISIONS.md` for architectural trade-offs, and `docs/USER_GUIDE.md` when controls change.
7. **Report honestly:** State what ran, where it ran (JVM / emulator / real phone), what passed, and what remains unproven. **Never claim something works on a phone unless it actually ran on one.**

## Commands

```powershell
# On Windows outside Android Studio:
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = 'D:\W\SDK\Android'
$env:JAVA_TOOL_OPTIONS = '-Djdk.net.unixdomain.tmpdir=D:\W\Cache\tmp'

./gradlew.bat --console=plain :core:test
./gradlew.bat --console=plain :app:assembleDebug
./gradlew.bat --console=plain :app:assemblePreview
./gradlew.bat --console=plain :app:assembleRelease
py -3 scripts/graph.py
py -3 -m graphify query "StereoEqChain"
```

`scripts/graph.py` requires `pip install graphifyy`. It runs `graphify update .`, deterministically links `D*`/`R*` notes and backticked code symbols in documentation, then regenerates `graph.json`, `GRAPH_REPORT.md`, `graph.html`, and `wiki/`.

## Hard Rules

- **Zero-CPU flat bypass:** `StereoEqAudioProcessor.isActive()` must stay `false` when EQ is flat and no live spectrum listener is attached. Never allocate objects inside `StereoEqChain.process()` or `queueInput()`.
- **Attenuation-only balance:** Shifting L/R balance must attenuate the opposite channel, never boost above unity.
- **No video overhead:** YouTube resolution must filter `adaptiveFormats` strictly to `audio/*`.
- **Single-source theming:** Never hardcode hex colors or corner radii in `:app` composables — read `LocalHud.current`.
- **Atomic persistence:** Write JSON files via `AtomicJsonStore`; invalid edits must never overwrite a valid config.
- **No heavy background loops:** Spectrum FFT runs only while `EqualizerScreen` is mounted (`DisposableEffect`). Sync UDP clock probes drop to 4 s steady-state after initial 8-probe convergence.
- **Privacy:** No analytics, telemetry, or hidden network requests.
- **Licence:** PolyForm Noncommercial 1.0.0. Do not change it, remove notices, or add GPL code. List new third-party dependencies in `NOTICE`.
- **Leave to the owner:** Merging, publishing releases, licence changes, and anything irreversible.

## Good next tasks

1. Run `docs/PHONE_TEST.md` on a real Android phone (especially USB-C DACs, 3.5mm headsets, Bluetooth A2DP, local audio files, and screen-off playback for 30+ minutes) and log real hardware quirks.
2. Add InnerTube signature/PO-token fallback handling only if real-world YouTube responses require it.
3. Add a landscape/tablet layout and optional quick-settings tile.
4. Add Android instrumentation tests (`connectedDebugAndroidTest`) once an emulator/device matrix is set up.
