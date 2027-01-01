---
title: Really Good Scale — palette
status: draft
created: 2027-01-01
updated: 2027-01-01
tags: [nseet, design, palette, really-good-scale]
---

# Really Good Scale — palette

**Published values:** none. Neither the App Store listing, Google Play listing nor the developer site publishes colour values.

**Sampled values:** all hex values below were sampled with Python/Pillow from the official App Store screenshots (`iphone-01-trend.png`, `iphone-02-notes.png`, `iphone-03-goal.png`, 1206×2622) and checked against the Google Play screenshots, which use the same canvas `#081717`. Screenshots are compressed store images, so treat values as ±2 per channel. Where a surface is a gradient, the range is given.

## Sampled palette

| Role | Sampled hex | Where sampled | Notes |
|---|---|---|---|
| Canvas background | `#081717` | flat areas between elements | very dark blue-green |
| Grid lines | `#0F2222` | vertical lines across the chart area | faint, ~160 px spacing at 1206 px width |
| Card header band | `#324E4F` → `#274445` | top band of the Weigh-in card, top to bottom | lighter slate-teal |
| Card well (top) | `#0F2122` → `#102526` | just under the header band | recessed dark area |
| Card well (bottom) | `#0A1E1F` → `#091B1C` | lower part of the well | slightly darker toward the bottom |
| Card rim, top edge | `#86E0D7` | top edge of the Weigh-in card | brightest rim, like a lit glass edge |
| Card rim, sides | `#69D2C8` | left edge of the Weigh-in card | |
| Card rim, bottom edge | `#61C4BA` | bottom edge of the Weigh-in card | deeper mint; the bottom edge looks thicker |
| Inner wall line | `#1A3939` | just inside the left rim | reads as glass thickness |
| Note popup body | `#324F4F` → `#183333` | note popup, top to bottom | same family as the header band |
| Mint button/banner face | `#6CD9CF` | "See your weight trend." banner | |
| Mint button edge/lip | `#087573` (transition `#218E8A`) | rim around the mint banner | darker same-hue lip |
| Gold banner face | `#FFD06A` | "Leave notes on your timeline." banner | |
| Gold banner edge/lip | `#A87822` (outer `#8A6620`) | rim around the gold banner | |
| Lime banner face | `#A6D779` | "Keep your goal in view." banner | |
| Lime banner edge/lip | `#447329` (transition `#5D8C3D`) | bottom lip of the lime banner | |
| Gold "+" key highlight | `#FFDD95` | top of the round plus button | glossy dome |
| Chart gold | `#FFD06A` | measurement line and dots | same as gold banner |
| Chart blue (trend) | `#8DBAF2` | smoothed trend line | periwinkle-blue |
| Numerals / primary text | `#F5F5F7` | big numerals in the wells | |
| Slider track | `#253E3D` → `#2A4543` | timeline slider | dark teal |

## Contrast (computed from sampled values, WCAG 2.x formula)

| Pair | Ratio |
|---|---|
| Numerals `#F5F5F7` on well `#0A1E1F` | 15.8:1 |
| Text `#F5F5F7` on canvas `#081717` | 16.8:1 |
| Mint `#6CD9CF` on canvas `#081717` | 10.9:1 |
| Gold `#FFD06A` on canvas `#081717` | 12.7:1 |
| Blue `#8DBAF2` on canvas `#081717` | 9.1:1 |
| Dark text `#081717` on mint `#6CD9CF` | 10.9:1 |
| Dark text `#081717` on gold `#FFD06A` | 12.7:1 |
| Dark text `#081717` on lime `#A6D779` | 11.0:1 |

All of these are above WCAG AAA for normal text (7:1). The palette is strong on contrast, which suits older eyes.

## Compared with Nseet today (`Theme.kt`, dark glass default)

| Role | Nseet now | Really Good Scale (sampled) | Comment |
|---|---|---|---|
| Canvas | `#081512` / `#0C1F1B` | `#081717` | almost the same; Nseet is slightly greener |
| Mint accent | `#6FD9C4` | `#6CD9CF` | almost identical |
| Gold | `#F2C14E` | `#FFD06A` | Nseet gold is duller and more orange |
| Periwinkle | `#8C9EF5` | trend blue `#8DBAF2` | Nseet periwinkle is more violet; the reference blue is lighter and calmer |
| Glass card fill | `#14342E` → `#0E2823` at 88% alpha | header `#324E4F`, well `#0B2021`–`#091B1C` | Nseet cards are one flat translucent pane; the reference has a lighter band plus a dark well |
| Card border | mint at 70% alpha, 2 dp | solid bright rim, brighter on top | reference rim is stronger and lit |
| Wells | `#030C0A` at 74% alpha | `#0A1E1F` | similar idea |
| Background texture | radial mint/gold/periwinkle glows | faint grid | different |

Light mode of Really Good Scale exists (App Store: "Choose light or dark mode") but no official light-mode screenshot was found, so light-mode colours are **unconfirmed**.
