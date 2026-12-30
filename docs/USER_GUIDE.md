# User Guide

## Getting Started

1. Open `yea-hear`. On **Play**, tap **Stereo Test Tone** to play the built-in 16-second offline
   chord loop — useful for testing headphones, L/R balance, and EQ immediately without internet.
2. Or switch to **Search** to pick **Local Audio** files from your phone, enter a song query (or
   paste a YouTube / `youtu.be` URL), and press the keyboard search button or **Go**. `yea-hear`
   requests audio-only streams (`OPUS` by default, or `AAC` in **Config**) and keeps your queue saved
   across app restarts.

## Quick Controls & L/R Balance

- The vertical rail on the left side of **Play** toggles **Loop Queue**, **Shuffle**, and
  **Repeat One**. You can move it to the right or hide it in **Config**.
- Drag the **L/R Balance** slider below the transport controls to attenuate Right (shift Left) or
  attenuate Left (shift Right) with exact dB readouts. Tap the readout text to snap back to `0.0 dB C`.

## Independent 10-Band Equalizer & Per-Device Profiles

1. Open **EQ**. The top card displays the currently active audio output (Speaker, 3.5mm, USB-C DAC,
   or Bluetooth) and its saved profile.
2. Leave **L/R Linked** enabled to shape both channels together, or tap it to switch to
   **L/R Independent** mode with separate **Left** (cyan) and **Right** (amber) curves.
3. Plugging in a different Bluetooth device or USB-C DAC automatically recalls that device's profile.
4. For multiple 3.5mm IEMs/headphones sharing one analog jack, use **Profile Slots → New** to save
   named presets (e.g., `IEM Daily`, `Studio Cans`) under the same jack.

## Multi-Device Sync (Same Wi-Fi)

1. On the primary phone, open **Sync** and tap **Host**. Note the displayed IP address and port.
2. On each secondary phone, open **Sync** and tap **Join**. Tap the discovered host (or enter its IP
   manually and tap **Link**).
3. The host can press **Sync Play Now**, **Push My EQ All**, or adjust each peer's volume, L/R
   balance, and EQ preset independently.

## YouTube Music Account & Synced Lyrics

1. Open **Home** and tap **Sign In** (or open **Config → YouTube Music Account** for WebView sign-in
   or manual cookie paste). Your cookie stays strictly on your phone in `ytm_account.json`.
2. Browse **Home** (mood chips, Listen again, Song mixes), **Explore**, and **Library**
   (Playlists, Liked, History, Albums, Artists), or tap **Save** / **Like** / **Dislike** / **Mix**
   directly from **Play**.
3. On **Play**, switch between **CONTROLS**, **UP NEXT** (with automix filter chips and **Save**
   queue to playlist), **LYRICS** (Spotify-style synced lines — tap any line to seek), and
   **RELATED**.
4. On the expanded OLED lockscreen, tap the **Lyrics** pill (or toggle **Show lyrics on OLED
   lockscreen** in **Config**) to show or hide the minimal 3-line synced focus block.

## Customizing the UI (`ui_config.json`)

- Open **Config** to adjust accent colors, corner radius, outline width, icon stroke, density,
  waveform style, rail placement, and visible widgets.
- Scroll to **ui_config.json** to hand-edit, **Copy**, **Import**, **Export**, or **Reset** your
  layout configuration. Invalid JSON or out-of-range values never overwrite your working config.
