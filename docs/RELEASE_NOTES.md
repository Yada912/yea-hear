# yea-hear 0.1

Installable preview release of **yea-hear** — a lightweight, ad-free Android music player with
independent Left/Right per-device EQ, LAN multi-device synchronized playback, and a modular
pure-black OLED interface.

## What's in 0.1

- Version bump from `0.0.5` (`versionCode = 2`) with automated GitHub Release publishing of
  `yea-hear.apk` and `yea-hear.apk.sha256`.
- Fixed GitHub Actions workflows for SHA-256 Git repos (`actions/checkout@v7`,
  `actions/setup-java@v6`) and ensured `gradlew` is executable on Linux runners.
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

## Install & Verification

Download **`yea-hear.apk`** below on Android 8.0 or newer. You can verify the download against
**`yea-hear.apk.sha256`**. Android may prompt you to allow installs from your browser, and Play
Protect may warn because it is not distributed via Google Play.

## Signing note

`yea-hear.apk` (`io.github.yada912.yeahear.preview`) is signed with the public test key in
`app/preview.keystore` (see D15 in `docs/DECISIONS.md`) so preview builds update over each other in
place. Only download APKs from this repository's official Releases page.
