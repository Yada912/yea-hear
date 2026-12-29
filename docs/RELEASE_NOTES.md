# yea-hear v0.0.5 (Preview)

First installable preview build of **yea-hear** — a lightweight, ad-free Android music player with
independent Left/Right per-device EQ, LAN multi-device synchronized playback, and a modular
pure-black OLED interface.

> **Early preview.** Unit tests pass on JVM and the preview APK builds cleanly with R8 minification,
> but it has **not been proven on a real phone yet**. Please run the short checklist in
> [docs/PHONE_TEST.md](https://github.com/Yada912/yea-hear/blob/main/docs/PHONE_TEST.md) and share
> what you find along with **Config → This Phone (Audio Audit) → Copy full audio audit**.

## Highlights

- **Ad-free YouTube audio-only streaming** via direct InnerTube (`ANDROID_VR` → `IOS` → `ANDROID_MUSIC`
  fallback) with playability error reporting and proactive URL expiry refresh.
- **Local audio files + offline stereo test chord** via Android SAF document picker (`audio/*`) and
  a built-in 16 s stereo reference WAV.
- **Independent 10-band L/R EQ** (`StereoEqAudioProcessor`, Float PCM) with Link/Unlink toggle, dual
  Cyan/Amber curves, attenuation-only L/R balance slider, preamp, lookahead peak limiter, and true
  zero-CPU pass-through when flat.
- **Per-device auto-recall** for USB-C DACs (VID:PID), 3.5mm headsets/headphones/line-out (with
  named analog IEM slots), Bluetooth A2DP/LE Audio, and built-in speaker.
- **Persistent queue & hardware media controls** (`queue_state.json` via `AtomicJsonStore`, plus
  `ForwardingPlayer` wiring Next/Previous on notification, lockscreen, and Bluetooth buttons).
- **Bounded 6 MB `LruCache` album artwork loader** (`HttpURLConnection`, no Glide/Coil bloat).
- **LAN multi-device sync** (`NsdManager` + adaptive UDP clock probes + TCP NDJSON control).
- **Modular pure-black OLED UI & expanded lockscreen** driven by `ui_config.json`, with dynamic
  keep-screen-on and anti-burn-in pixel shift.

## Signing note

`yea-hear.apk` (`io.github.yada912.yeahear.preview`) is signed with the public test key in
`app/preview.keystore` (see D15 in `docs/DECISIONS.md`) so preview builds can update each other in
place. Only download APKs from this repository's official Releases page.
