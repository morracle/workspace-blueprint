---
title: Nseet glass v2 and knob ticks - before/after screenshots
status: review
created: 2027-01-01
updated: 2027-01-01
tags: [nseet, design, glass, screenshots]
---

# Nseet glass v2: before/after screenshots

Emulator `nseet35` (API 35, 1080x2400), 2027-01-01. **Before** = `main` build installed on the emulator (06:07 build, 2027-01-01). **After** = branch `design/glass-intensity` (not merged).

Naming: `{before|after}-{home|knobturn|settings|card}-{dark|light|hc}-{en|ar}.png`.

- `home`: home screen at the top, knob idle at 15 min.
- `knobturn`: the knob in the middle of a slow clockwise drag, taken from a screen recording (a plain `screencap` interrupted the drag and showed the knob at 5 min).
- `settings`: top of Settings. `after-settings-knobsound-dark-en.png` is Settings scrolled to the new **Knob sound** row.
- `card`: home scrolled down to the reminder cards.
- `compare-*.png`: side-by-side before/after.

The same files are also in `tools/shots/` (gitignored).

## Best pairs

| Screen | Comparison |
|---|---|
| Home, dark, English | [compare-home-dark-en.png](compare-home-dark-en.png) |
| Knob while turning, dark, English | [compare-knobturn-dark-en.png](compare-knobturn-dark-en.png) |
| Settings, dark, English | [compare-settings-dark-en.png](compare-settings-dark-en.png) |
| Reminder card, dark, English | [compare-card-dark-en.png](compare-card-dark-en.png) |
| Home, light, Arabic | [compare-home-light-ar.png](compare-home-light-ar.png) |
| Reminder card, high contrast, Arabic | [compare-card-hc-ar.png](compare-card-hc-ar.png) (before and after are scrolled to slightly different positions) |

## What changed visually

- Cards: lighter header band, lit mint rim, inner wall line, darker bottom lip.
- Buttons: chunky keys with a darker bottom lip (Record voice, Start reminder, Done).
- Knob: recessed dark well behind the numeral, gradient rim, static specular highlight at the upper left.
- High contrast: unchanged flat look with white borders.

## Glass v3 (2027-01-02): Settings dropdowns

Morad asked for every multi-choice setting to become a dropdown. **v3before** = glass v2 Settings with option chips; **v3after** = dropdowns.

- v3before-settings-dark-en.png, v3before-settings-dark-ar.png
- v3after-settings-dark-en.png, v3after-settings-dark-ar.png
- v3after-settings-dropdown-open-dark-en.png: the Language dropdown open.
