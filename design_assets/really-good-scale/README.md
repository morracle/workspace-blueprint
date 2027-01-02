---
title: Really Good Scale — reference study
status: draft
created: 2027-01-01
updated: 2027-01-01
tags: [nseet, design, reference, really-good-scale]
---

# Really Good Scale — reference study

Research for Nseet's "deep pine glass" look, done 2027-01-01. Morad wants the colour scheme and glass reflections pushed further, and the knob to tick like the app's intro "little knocks". This folder holds the findings, the palette and the official reference images. Nothing here is copied into the app; it is reference only.

- Palette with sampled values: [palette.md](palette.md)
- Modern UI/UX research and alternatives: [../research/2027-01-modern-glass-ui.md](../research/2027-01-modern-glass-ui.md)
- Original knob tick sounds: [../sounds/knob-ticks/README.md](../sounds/knob-ticks/README.md)
- Implementation spec: [../../projects/senior-citizen-reminder/specs/glass-intensity-and-knob-ticks.spec.md](../../projects/senior-citizen-reminder/specs/glass-intensity-and-knob-ticks.spec.md)

## What the app is

- **Really Good Scale: Weight Log** by Really Good Apps LLC (Harris Heller's studio). iPhone, free, no account, no subscription. Requires iOS 17 or later. Version 1.0 released 2026-11-09 (App Store shows "11/09/2026"). An Android version is on Google Play as `com.reallygoodapps.goodscale`.
- Version 1.0.2 added a **Silent mode** in Profile "to mute in-app sounds", so the app does play sounds by design.
- On X (2027-01-01) the developer wrote that he "liked the sounds of the apps. We worked hard on them in the studio", and that he added the silent-mode switch to Really Good Scale. Source: https://x.com/HarrisHeller/status/2138847102943773056
- In the launch video the developer says the apps follow "our own design language", made with paid designers, and that he rejected the usual "mostly white/grey, 10% accent colour" rule because he "wanted color". Source: https://x.com/HarrisHeller/status/2138148357784965431 (same video as YouTube https://www.youtube.com/watch?v=9utbh4PPG5Y, "I couldn't handle it anymore", channel Senpai).

## Visual findings (from the official screenshots)

Observed in `iphone-01-trend.png`, `iphone-02-notes.png`, `iphone-03-goal.png` and the Play screenshots:

1. **Canvas.** Very dark blue-green, almost black-pine (`#081717`), with a faint square grid of thin lines about `#0F2222`, spaced roughly 160 px on a 1206 px wide screenshot. There are no coloured background glows. Nseet's canvas is close in colour (`#081512`) but uses soft mint, periwinkle and gold radial glows instead of a grid.
2. **Stat cards are "glass blocks" with a recessed well.** Each card (Weigh-in, Trend, In view, Goal) has:
   - a lighter slate-teal **header band** at the top (about `#324E4F`), holding the small label;
   - a **dark recessed well** below it (about `#0B2021` at the top of the well, falling to about `#091B1C`), holding the big numeral;
   - a **bright mint rim** around the whole card, about 5–6 px on the 1206 px screenshot: brightest on the top edge (`#86E0D7`), mid on the sides (`#69D2C8`), slightly deeper on the bottom edge (`#61C4BA`);
   - a darker inner line just inside the side rim (about `#1A3939`), which reads as the thickness of the glass wall;
   - large rounded corners.
   The well makes the white numerals (`#F5F5F7`) very legible: sampled contrast is about 15.8:1.
3. **Big buttons and banners are chunky "keys".** The mint, gold and lime banners have a flat bright face and a **darker rim/lip of the same hue** about 20 px deep on the bottom and sides, so they look like thick physical tiles. Faces: mint `#6CD9CF`, gold `#FFD06A`, lime `#A6D779`. Lips: mint edge `#087573`, gold edge `#A87822`, lime edge `#447329`. Text on them is the dark canvas colour.
4. **Round gold "+" button** has a glossy vertical gradient (pale `#FFDD95` at the top) and a darker gold lower rim, like a domed key.
5. **Slider** is a dark teal track (about `#253E3D`–`#2A4543`) with a ring knob outlined in mint.
6. **Chart**: gold measurement line and dots `#FFD06A`, periwinkle-blue trend line `#8DBAF2`.
7. **Typography**: heavy, rounded-feeling sans for headlines and numerals; labels are small and light. The exact font is **not published** and was not identified.
8. **Note popup** uses the same block style: slate header, mint rim, brighter bottom edge.

### Glass and reflection character

The "glass" here is not frosted blur. It is **thick, polished, tinted glass / acrylic blocks**: bright rim light, a darker inner wall, a recessed dark well, and a solid coloured lip under buttons. Depth comes from edges and lips, not from transparency. That is why pushing "glass reflections" further in Nseet is mostly about **rim highlights, inner edges, specular streaks and bottom lips**, which plain Android Views can draw with gradients and strokes on every API level.

### Motion

The launch video shows the app opening: a black screen with a small dotted spinner, then the mint 3D "scale" mark and the "really good SCALE" wordmark, then the app. Other motion (timeline scrolling, sheets) could not be judged from stills. No motion timings are published.

## Intro sound ("those little knocks") — what could and could not be confirmed

> **Update 2027-01-01:** Morad sent a screen recording of the intro with sound on. The intro knocks are now **confirmed**: four quick rising dry woody ticks (~665-776 Hz, ~65 ms apart, ~5 ms decay), a landing knock, a soft low thump and a soft low double knock. Measurements: [intro-sound-analysis.md](intro-sound-analysis.md). The Phase 1 notes below are kept for history.

- **Confirmed:** the app has in-app sounds (Silent mode release note; developer's post about the studio-made sounds). The launch video shows the splash sequence described above.
- **Not confirmed:** the sound of the intro knocks. The only public video found that shows the Scale splash (the launch video on X/YouTube) has continuous voice-over and music under it. Onset and percussive-separation analysis of the splash window (about 8–10 s) could not separate app sounds from speech consonants. No isolated recording of the intro was found on the App Store, Google Play, X or YouTube.
- So the tick sounds made for Nseet are **original** soft wooden knocks designed from Morad's description ("little knocks"), not copies or measurements of the app's audio. If Morad can record the intro on his phone (screen recording with sound, phone not on silent), the rhythm and timbre can be checked and the variants tuned.

## Haptics

No public source describes the app's haptics. **Unconfirmed.**

## Reference images (official sources only)

| File | What it shows | Source |
|---|---|---|
| `iphone-01-trend.png` | Main timeline, three stat cards, mint banner | App Store screenshot, https://apps.apple.com/us/app/really-good-scale-weight-log/id6809982516 (image: https://is1-ssl.mzstatic.com/image/thumb/PurpleSource221/v4/db/ac/b1/dbacb13b-032f-38af-10f5-7324e8a8ae60/iphone-01-trend.png) |
| `iphone-02-notes.png` | Note popup, gold banner | App Store (image: https://is1-ssl.mzstatic.com/image/thumb/PurpleSource221/v4/a2/15/a5/a215a555-9d8c-4c5d-ee90-45f7b724cf87/iphone-02-notes.png) |
| `iphone-03-goal.png` | Lime banner, Goal card with gold "+" key | App Store (image: https://is1-ssl.mzstatic.com/image/thumb/PurpleSource221/v4/ca/f4/83/caf48393-0bda-db13-8f21-6792f49bb944/iphone-03-goal.png) |
| `iphone-04-duo-left.png`, `iphone-05-duo-center.png`, `iphone-06-duo-right.png` | Marketing panels for iPhone Duo | App Store (images under https://is1-ssl.mzstatic.com/image/thumb/PurpleSource211/v4/9f/04/9c/9f049cd2-3706-4e4a-c31b-bdedbbefa230/iphone-04-duo-left.png, .../PurpleSource221/v4/ba/76/fe/ba76feb2-11b6-233d-527e-9bd709e0ca23/iphone-05-duo-center.png, .../PurpleSource221/v4/02/e0/21/02e021e3-aa00-a493-a357-a2917f74ce1f/iphone-06-duo-right.png) |
| `app-icon.png` | App icon: mint 3D scale dial with white ticks | App Store (image: https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/53/f0/e9/53f0e990-202a-87aa-303a-6157e02ab1ce/AppIcon-0-0-1x_U007ephone-0-1-0-85-220.png) |
| `play-01-goal.png`, `play-02-note-sheet.png` | Android version: goal card; note sheet with mint fields | Google Play, https://play.google.com/store/apps/details?id=com.reallygoodapps.goodscale |
| `play-feature-graphic.png` | Logo on the grid canvas with chart lines | Google Play, same listing |

The images are © Really Good Apps LLC and are kept here only as design reference.

## Sources

- App Store: https://apps.apple.com/us/app/really-good-scale-weight-log/id6809982516
- Google Play: https://play.google.com/store/apps/details?id=com.reallygoodapps.goodscale
- Developer site: https://reallygoodapps.club/
- Launch video: https://x.com/HarrisHeller/status/2138148357784965431 and https://www.youtube.com/watch?v=9utbh4PPG5Y
- Developer on app sounds and Silent mode: https://x.com/HarrisHeller/status/2138847102943773056
