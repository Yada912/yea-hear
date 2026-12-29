# Design System & Modular OLED UI

`yea-hear` synthesizes two design lineages:
1. **Owner's prior projects (`de-cam`, `card-scanner`):** Pure-black `#000000` OLED canvas, crisp
   1 dp hairline outlines, monospaced tabular telemetry badges, inline single-stroke icons, and a
   validated JSON config engine (`ui_config.json`).
2. **RonDesignLab craft cues (`Tunez`, `Muse`, `SoundMotion`):** Anti-halation softened white text
   (`#F2F2F5`), tonal surface elevation (`#111111` cards → `#1A1A1E` active/elevated cards),
   functional accent restraint, clean waveform hierarchy, and modular per-peer sync cards.

## Core Tokens (`ui_config.json` defaults)

| Token | Default | Purpose |
| --- | --- | --- |
| `theme.background` | `#000000` | Pure-black OLED canvas (minimal pixel power draw) |
| `theme.surface` | `#111111` | Base card / panel / bottom navigation bar |
| `theme.surfaceElevated` | `#1A1A1E` | Active pills, current queue item, connected sync peer cards |
| `theme.outline` | `#333333` | 1 dp structural hairline borders |
| `theme.outlineFocus` | `#888888` | Zero-dB center detents, active swatch ring, focus marks |
| `theme.textPrimary` | `#F2F2F5` | Anti-halation primary text |
| `theme.textSecondary` | `#8E8E93` | Captions, metadata, inactive controls |
| `theme.accent` | `#00E676` | Primary play button, active curve/waveform, sync lock indicator |
| `theme.leftChannel` | `#64D2FF` | Left-channel EQ curve & balance tint when unlinked/shifted Left |
| `theme.rightChannel` | `#FF9F0A` | Right-channel EQ curve & balance tint when unlinked/shifted Right |
| `theme.warning` | `#FFB300` | Config warnings & elevated sync drift (`> 10 ms`) |
| `theme.error` | `#FF453A` | Hard errors |

## Modular Layout Controls

- `layout.density`: `"minimal"` (20 dp spacing), `"balanced"` (14 dp), `"studio"` (10 dp).
- `layout.railPosition`: `"left"`, `"right"`, or `"hidden"`.
- `layout.railControls`: Ordered subset of `["loop", "shuffle", "repeat_one"]`.
- `layout.visibleWidgets`: Subset of `["telemetry_badges", "album_art", "waveform", "transport", "balance_slider", "output_pill", "sync_strip"]`.
- `layout.waveformStyle`: `"bars"`, `"line"`, or `"minimal"`.
- `typography.labels`: `"icon+text"`, `"icon-only"`, or `"text-only"`.
- `geometry.iconStrokeDp`: Global SVG stroke width (`1.0`..`3.0`) driving every inline `HudIcon`.

## Screen Anatomy

1. **Now Playing:** Output/EQ pill + Sync badge + Lockscreen OLED button → Vertical quick-control
   rail + geometric artwork card → Monospaced codec/bitrate/EQ/drift badges → Title/artist →
   Interactive waveform scrubber → Transport controls → Center-detented L/R Balance slider with exact
   dB readout (tap readout to center).
2. **Equalizer:** Detected outputs + named analog IEM slots → Link/Unlink L/R toggle + channel
   picker → Dual-curve 10-band Canvas EQ with on-demand FFT background → Exact per-band dB strip →
   Presets → Preamp + lookahead limiter → Balance slider.
3. **Search & Queue:** YouTube query/URL input + offline stereo reference tone trigger → Audio-only
   results → Reorderable active queue.
4. **Multi-Device Sync:** Solo/Host/Join selector → IP/port/RTT/drift telemetry → Discovered NSD
   hosts or manual IP link → Per-peer control cards (volume, balance, EQ preset push).
5. **Expanded OLED Lockscreen:** Pure `#000000` canvas, periodic anti-burn-in offset (`±6 px`),
   monospaced clock, compact transport, and one-tap Quick EQ preset strip.
6. **Settings:** Visual sliders, accent swatches, layout toggles, codec preference, unrestricted
   battery shortcut, live validated `ui_config.json` editor, and copyable audio audit JSON.

## Example Minimal Studio `ui_config.json`

```json
{
  "version": "1.0",
  "theme": {
    "background": "#000000",
    "surface": "#111111",
    "surfaceElevated": "#1A1A1E",
    "accent": "#64D2FF"
  },
  "layout": {
    "density": "studio",
    "railPosition": "left",
    "waveformStyle": "line",
    "visibleWidgets": ["telemetry_badges", "album_art", "waveform", "transport", "balance_slider", "output_pill"]
  }
}
```
