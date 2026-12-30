# First Test on a Real Phone

About ten minutes. Check each item and report results alongside the JSON from
**Config → This Phone (Audio Audit) → Copy full audio audit**.

1. **Offline audio & DSP:** Tap **Stereo Test Tone** on **Play**, set **Repeat One** on the rail.
   Confirm smooth looping with no clicks.
2. **L/R Balance:** Drag balance fully Left, then Right, then tap the readout to center. Confirm
   exact audio shift and no clipping.
3. **Independent L/R EQ:** Open **EQ**, unlink L/R, boost Left `1 kHz` by `+6 dB` and cut Right
   `1 kHz` by `-6 dB`. Confirm audible shift and live FFT bars rendering only while EQ tab is open.
4. **Per-device recall:** Save a distinct EQ profile on Phone Speaker, then plug in 3.5mm headphones
   or a USB-C DAC, set a different preset, unplug, and replug. Confirm each output recalls its own EQ.
5. **YouTube search & streaming:** Open **Search**, search a track (and paste a `youtu.be/` URL).
   Confirm codec/bitrate telemetry badge shows `OPUS` or `AAC` and no video overhead.
6. **Minimized, swiped & screen-off playback:** Press Home, swipe `yea-hear` away from Recents,
   and lock the phone for 5+ minutes while playing. Confirm uninterrupted audio, notification
   tap reopens **Play**, **Config** shows `BACKGROUND SERVICE · ACTIVE`, and headset/Bluetooth
   play/pause/next/unplug behave properly.
7. **Expanded OLED lockscreen:** Tap the lock icon on **Play**, lock/unlock the phone, and test one-tap
   Quick EQ Preset switching.
8. **Multi-device LAN sync:** Put two phones on the same Wi-Fi, set one to **Host** and the other to
   **Join**, press **Sync Play Now**, and verify drift stays low and remote volume/balance/EQ work.
9. **Local audio & queue persistence:** In **Search**, pick 2+ local audio files via **Local Audio**,
   test **Next**/**Previous** from the notification shade or Bluetooth headset buttons, force-close
   the app, reopen it, and confirm the queue and track position restored.
10. **Modular JSON:** In **Config**, change `layout.railPosition` to `"right"` and
    `layout.waveformStyle` to `"line"` inside `ui_config.json` and tap **Apply**.
11. **YouTube Music account & scenes:** Sign in via **Home → Sign In**, confirm Home shelves
    (mood chips, Listen again), **Explore**, and **Library** load with your account name. Play a
    song, test **Like**, **Mix**, **Save** to playlist, **UP NEXT** automix chips, and **RELATED**.
12. **Synced lyrics & lockscreen toggle:** Open **Play → LYRICS**, verify lines highlight and
    auto-scroll, tap a line to seek. Open the expanded OLED lockscreen, confirm the 3-line lyrics
    focus block appears, then toggle **Lyrics** off and confirm it hides immediately.
