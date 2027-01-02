---
title: "Nseet — Glass intensity and knob ticks"
status: implemented
created: 2027-01-01
updated: 2027-01-01
tags: [nseet, android, design, glass, sound]
---

# Spec — Glass intensity and knob ticks

> Implemented on branch `design/glass-intensity` (not merged into `main`) on 2027-01-01, using the defaults below until Morad decides. Status `implemented` means built and verified on that branch; it stays unmerged until Morad reviews it.
>
> Earlier: Phase 1 proposal (research, spec, assets). **No app code has been changed.** Status stays `draft` until Morad approves it.
> Placed in the project folder because this is Nseet project work (project routing writes to `projects/senior-citizen-reminder/`), and the `production/specs/` stage needs an approved brief, which does not exist for this request.

Background: [Really Good Scale study](../../../design_assets/really-good-scale/README.md) · [palette](../../../design_assets/really-good-scale/palette.md) · [modern glass research](../../../design_assets/research/2027-01-modern-glass-ui.md) · [knob tick sounds](../../../design_assets/sounds/knob-ticks/README.md)

## Summary

Push the Really Good Scale look further in Nseet: stronger colour, and glass that reads as thick polished glass through **rim light, inner edges, recessed wells, specular highlights and bottom lips**. Add original soft wooden-knock ticks to the stove knob while the timer is set. Keep the existing constraints: native Kotlin, zero AndroidX, programmatic Views, minSdk 26 / target 35, Arabic/English with RTL, Western numerals, and the existing Dark glass / Light / High contrast modes.

Recommended direction: alternatives **A + B + C** from the research note (thick glass block cards, chunky tactile keys, static specular layer). Real blur (API 31+) and AGSL refraction (API 33+) are optional later extras.

## Current code this spec builds on

- `Theme.kt`: `Palette`, `paletteFor(settings)` (high contrast, light, dark glass), `GlowDrawable` background, `Ui.gradient/solid/pressable`.
- `BaseActivity.kt`: `card()`, `dialogCard()`, `styleButton()` (glass buttons use `Ui.gradient` + 2 dp `glassBorderSoft`), `tapFeedback()`, `selectionFeedback()`.
- `Widgets.kt`: `KnobView` draws the 270° track, 25 detent ticks, mint arc, radial dial (`dial1..3`), 3 dp `glassBorder` rim, gold marker, numeral. On each detent change it calls `performHapticFeedback(CLOCK_TICK)` (touch, and `nudge()` for keys/accessibility). It does **not** check `vibrateOnTap` or `feedbackMode`, and plays no sound.
- `FeedbackPolicy.kt`: `forTap(mode, vibrateOnTap)` — chime in `chime_vibrate`, `chime_only`, `both_video`; vibration only if the mode allows it and `vibrateOnTap` is on; `spoken` is silent.
- `MainActivity.kt`: creates the knob, `onMinutesChanged = { m -> knobMinutes = m; updateDurationUi() }`; steppers change minutes through `setKnobMinutes`.

## Requirements

1. Dark glass mode looks closer to the reference: deeper canvas, stronger mint rims, lit top edges, recessed wells behind big numerals, visible bottom lips on primary buttons.
2. Glass effects must render on API 26–30 exactly as on newer phones (gradient-based). API 31+/33+ extras must degrade to the same look without blur/shaders.
3. Light mode gets the same structure with light-mode colours; High contrast stays flat black with white borders and no new highlights.
4. The knob plays a tick on every detent while the user sets the time, with haptic tick, respecting feedback settings and the ringer mode.
5. Text contrast stays at or above 7:1 (WCAG AAA) for body text and numerals in every mode.
6. Reduce motion: no animated sheen or moving highlights.

## 1. Palette tokens (`Theme.kt`)

### Dark glass (default) — proposed changes

| Token | Now | Proposed | Why |
|---|---|---|---|
| `bg` | `0xFF081512` | `0xFF081717` | match sampled reference canvas |
| `bg2` | `0xFF0C1F1B` | `0xFF0B1E1E` | match canvas family |
| `glowMint` / `glowGold` / `glowPeri` | `0x1A6FD9C4` / `0x10F2C14E` / `0x148C9EF5` | keep, or lower to `0x146FD9C4` / `0x0CF2C14E` / `0x108DBAF2` if the grid is added | reference has no glows; keep subtle so rims stand out |
| `glassTop` | `0xE014342E` | `0xF02C4949` | reference header band ~`#324E4F`, more solid |
| `glassBottom` | `0xE00E2823` | `0xF01A3839` | deeper slate bottom of the band |
| `glassBorder` | `0xB36FD9C4` | `0xFF6FD9C4` | solid mint rim like the reference |
| `glassBorderSoft` | `0x526FD9C4` | `0x996FD9C4` | stronger secondary rims |
| `well` | `0xBD030C0A` | `0xFF0A1E1F` | reference well, opaque so numerals keep contrast |
| `wellBorder` | `0x14FFFFFF` | `0xFF173334` | inner wall line (reference ~`#1A3939`) |
| `accent` (mint) | `0xFF6FD9C4` | `0xFF6CD9CF` | sampled reference mint (almost identical) |
| `gold` | `0xFFF2C14E` | `0xFFFFD06A` | sampled reference gold, brighter |
| `goldInk` | `0xFF1F1503` | `0xFF081717` | dark canvas text on gold (12.7:1) |
| `peri` | `0xFF8C9EF5` | `0xFF8DBAF2` | sampled reference trend blue, calmer |
| `dial1` / `dial2` / `dial3` | `0xFF1E4F45` / `0xFF0B2420` / `0xFF05110F` | `0xFF2C4949` / `0xFF0F2425` / `0xFF091B1C` | dial reads as a glass block with a dark well centre |
| `tick` | `0x57FFFFFF` | `0x8C6FD9C4` | mint detent ticks, more visible |
| `ink` | `0xFFF7FBFA` | keep | 15–17:1 on wells |

### New tokens (add to `Palette`)

| New token | Dark | Light | High contrast | Use |
|---|---|---|---|---|
| `rimLight` | `0xFF86E0D7` | `0xFF3FA898` | `0xFFFFFFFF` | bright top edge of rims |
| `rimDeep` | `0xFF4FB3A8` | `0xFF0B6557` | `0xFFFFFFFF` | bottom edge of rims |
| `innerWall` | `0xFF1A3939` | `0x333FA898` | `0x00000000` | darker line just inside the rim |
| `specular` | `0x2EFFFFFF` | `0x99FFFFFF` | `0x00000000` | static highlight streak / top sheen |
| `lipMint` | `0xFF087573` | `0xFF085E53` | `0xFFFFFFFF` | bottom lip under mint buttons |
| `lipGold` | `0xFFA87822` | `0xFF9A6A0C` | `0xFFFFFFFF` | bottom lip under gold buttons |
| `lipPeri` | `0xFF4C64B8` | `0xFF3B4AA8` | `0xFFFFFFFF` | bottom lip under periwinkle buttons |
| `gridLine` | `0xFF0F2222` | `0x140E7C6B` | `0x00000000` | optional faint canvas grid |
| `goldGloss` | `0xFFFFDD95` | `0xFFFFE3A8` | `0xFFFFD400` | top of glossy gold keys |

Light and high-contrast values above are proposals, not sampled (no official light-mode reference was found). Check them on the emulator.

Contrast checks to run after the change: `ink` on `well`, `inkSoft` on `glassBottom`, `goldInk` on `gold`, `accentInk` on `accent`, `periInk` on the periwinkle tile.

## 2. Glass and reflection recipe per component

All drawing uses `Paint` shaders, strokes and layered drawables, so it works from API 26. Implement as small `Drawable` classes in `Theme.kt` (for backgrounds) and extra draw passes in `KnobView`.

### Canvas (`GlowDrawable`)
- Base vertical gradient `bg2` → `bg`.
- Optional faint grid: 1 px lines in `gridLine`, spacing ~56 dp. Skip in high contrast.
- Keep the three soft glows at the reduced alpha above.

### Cards (`card()`, `dialogCard()`) — "thick glass block"
Layers from back to front:
1. **Bottom lip:** rounded rect in `rimDeep` at 35–45% alpha, offset down 2–3 dp (depth under the card).
2. **Face:** vertical gradient `glassTop` → `glassBottom`, corner radius 26 dp.
3. **Inner wall:** 1 dp stroke in `innerWall`, inset 3 dp from the edge.
4. **Rim:** 2 dp stroke with a vertical gradient `rimLight` (top) → `glassBorder` (middle) → `rimDeep` (bottom). This gives the lit top edge and deeper bottom edge.
5. **Specular:** a soft white streak or top sheen: `LinearGradient` from `specular` at the top-left to transparent at ~35% of the height, clipped to the rounded rect. Static.
- Cards that hold a big number (countdown, reminder time) get an inner **well**: rounded rect in `well` with 1 dp `wellBorder`, plus a 1 dp dark inner shadow line at the top of the well (`BlurMaskFilter` optional).

### Primary buttons (`styleButton`) — chunky tactile keys
- Back layer: rounded rect in the lip colour (`lipGold` for GOLD, `lipMint` for mint confirm, `lipPeri` for periwinkle), full height.
- Front layer: the face colour, inset by 0 on top and 4–5 dp at the bottom, so the lip shows below.
- Top sheen: `LinearGradient` `specular` → transparent over the top 40% of the face.
- Pressed state: translate the face down by 2–3 dp (lip shrinks), no animation if Reduce motion is on. Use `StateListDrawable` or a custom drawable with `isStateful()`.
- Glass buttons (Settings, steppers): same rim treatment as cards, no lip.

### Knob (`KnobView`)
- Dial: keep the radial gradient with the new `dial1..3`; add a dark well circle behind the numeral (radius ~0.62 × dial radius, colour `well`).
- Rim: replace the flat 3 dp `glassBorder` stroke with a sweep/vertical gradient rim `rimLight` → `rimDeep`, 3.5 dp, plus a 1 dp `innerWall` circle just inside.
- Specular: a crescent highlight on the upper-left of the dial: arc stroke, white at 14–18% alpha, from ~200° to ~260°, 4 dp wide, blurred with `BlurMaskFilter` (works on all APIs with a software layer) or left crisp.
- Mint arc: add a thin lighter highlight line along the top of the arc (`rimLight`, 2 dp) for a glassy tube look.
- Gold marker: vertical gradient `goldGloss` → `gold`.

### Optional extras (not in the first build)
- API 31+: blur a separate background layer behind dialogs with `RenderEffect.createBlurEffect`. Never set it on a view that holds text.
- API 33+: AGSL edge refraction. Only if Morad wants more realism after seeing A+B+C.

## 3. Knob tick integration

### Assets
Copy from `design_assets/sounds/knob-ticks/` into `android/app/src/main/res/raw/`: the OGG copies `tick_woody.ogg`, `tick_soft.ogg`, `tick_glassy.ogg`, `detent_end_thunk.ogg`, `set_confirm_two_knock.ogg` (lowercase names). Default tick: **woody**. Do not ship `audition_reel`.

### New helper: `KnobSound` (new file, owned by the Activity)
- `SoundPool.Builder().setMaxStreams(3).setAudioAttributes(AudioAttributes.Builder().setUsage(USAGE_ASSISTANCE_SONIFICATION).setContentType(CONTENT_TYPE_SONIFICATION).build())`.
- Load sounds in `onCreate`, release in `onDestroy`.
- Volume ~0.6–0.8 of SoundPool's 0..1 range; ticks are already normalised to −6/−8 dBFS.
- Tick pitch: one semitone (x2^(1/12)) per 5-minute step, restarting every 4 steps, like the rising run in the Really Good Scale intro. `FeedbackPolicy.knobTickRate(minutes)`. (Phase 1 proposed 0.96 to 1.04; replaced after the intro recording was analysed.)

### KnobView changes
- Add `var onDetent: ((minutes: Int, direction: Int, atEnd: Boolean) -> Unit)? = null`. Call it wherever the value changes by user action: `updateFromTouch`, `nudge`. Do not call it when code sets `minutes` (countdown updates, restore).
- Haptics moved out of `KnobView`: the old `performHapticFeedback(CLOCK_TICK)` calls are removed and `KnobSound` plays a gated haptic (12 ms, 30 ms at an end) instead.
- `atEnd` = new value is `MIN_MINUTES` or `MAX_MINUTES`.

### MainActivity wiring
- In `onMinutesChanged` or the new `onDetent`: decide channels with a pure function (unit-testable), for example `FeedbackPolicy.forKnobTick(mode, vibrateOnTap, knobTicksEnabled, ringerNormal)`.
- Sound plays if the mode's chime channel is on (`chime_vibrate`, `chime_only`, `both_video`), `spoken` is silent, and `AudioManager.ringerMode == RINGER_MODE_NORMAL`.
- Haptic plays if `vibrateOnTap` is on (same rule as `selectionFeedback()`, which keeps the haptic in `spoken` mode).
- Rate limit: if less than 40 ms since the last tick, skip the sound (still update the value). Always play the end thunk when reaching an end, even inside the limit.
- Steppers (− / +): also call the tick so buttons and knob feel the same.
- On Start reminder: play `set_confirm_two_knock` if sound is allowed (instead of, or in addition to, the current start feedback — decide with Morad).
- Optional setting: "Knob sound" choice woody / soft / glassy / off. Only if Morad wants it; otherwise woody fixed.

## Implementation notes (branch `design/glass-intensity`, 2027-01-01)

- Glass: `GlassBlockDrawable` (header band, lit rim gradient, inner wall line, bottom lip, static top specular sheen), `KeyDrawable` (chunky key with darker lip, face moves down 3 dp when pressed) and `WellDrawable` (recessed well) in `Theme.kt`, all gradient-based. Used by cards, dialogs, glass buttons, primary/gold buttons, inputs, meta pills, steppers, the mic and camera buttons. `KnobView` gets a recessed well behind the numeral, a gradient rim, an inner wall circle and a static specular crescent. High contrast sets `glassFx = false` and draws flat fills with plain borders, as before.
- Palette: sampled reference tokens applied in dark mode. After the first screenshots the dark header band was darkened (`#284445` / `#203E3F`) and dark `inkSoft` lightened (`#D4DFDC`), because the subtitle on the new header band measured 5.7:1. It now measures 8.2:1.
- Soft background glows kept; no grid.
- Sounds: revision 2 of `design_assets/sounds/knob-ticks/`, matched to Morad's recording of the Really Good Scale intro ([analysis](../../../design_assets/really-good-scale/intro-sound-analysis.md)). Default woody tick ~660 Hz, ~5 ms decay; landing knock ~586 Hz at the ends; soft low double knock (~150 then ~350 Hz, 45 ms apart) on Start reminder.
- Knob sound setting added: Settings -> Reminder feedback -> Knob sound (Woody / Soft / Glassy / Off), strings from `prototype/src/i18n.js` through `node tools/gen-android-strings.mjs`.
- Gating: `FeedbackPolicy.forKnobTick(mode, vibrateOnTap, knobSound, ringerNormal)`; rate limit `TickRateLimiter(40 ms)`, end knock always plays. 12 unit tests in `KnobTickPolicyTest`.
- Not done: optional blur/AGSL extras, API 26 emulator check, the optional one-time specular sweep from the intro.
- Screenshots: `design_assets/nseet-glass-v2/`.

## 4. Accessibility guardrails

- Contrast ≥ 7:1 for text and numerals in all modes; check highlight layers do not sit behind text.
- High contrast: no grid, no specular, no lips; unchanged from today.
- Reduce motion: no moving sheen; pressed state changes instantly.
- Ticks never replace visual feedback; the numeral always updates.
- Tick sounds stay short and moderate; glassy is optional because high frequencies fade first with age.
- TalkBack: keep `TYPE_VIEW_SELECTED` events; ticks may play for accessibility scroll too.
- RTL: drawing is symmetric; verify Arabic screenshots.

## 5. Test plan

### Unit tests (`gradle -p android testDebugUnitTest`)
- `FeedbackPolicy.forKnobTick` matrix: each feedback mode × `vibrateOnTap` × ringer normal/silent/vibrate × knob sound on/off.
- Rate limiter: sequence of detent times → expected plays (≤ 1 per 40 ms, end thunk always).
- Pitch mapping: one semitone up per step, restarting every 4 steps, always within 1.0 to 1.19.
- Palette: contrast ratios of the pairs listed in section 1 computed in a JVM test (≥ 7:1).
- Existing 18 unit tests still pass; `verify.ps1` green.

### Emulator screenshots (`tools/shots/`, compare with `pine-anim-home-final.png`, `pine4-idle-15.png`, `pine-anim-settings-final.png`)
- Home dark, English and Arabic, idle at 5 and 15 min.
- Countdown running.
- Settings dark, top and scrolled.
- Light mode home and settings.
- High contrast home and settings (must look as before).
- Pressed state of Start reminder.
- If possible, API 26 emulator image as well as API 35, to confirm the fallback look.

### Sound and haptic checks
- Turn the knob slowly: one tick and one haptic per 5-minute step.
- Fast spin: ticks stay distinct, no buzz.
- At 5 and 120 min: thunk.
- `spoken` mode: no tick sound; haptic still follows `vibrateOnTap`.
- `vibrateOnTap` off: no haptic.
- Phone on silent: no tick sound.
- Listen on the phone speaker, not only the emulator.

## Acceptance criteria

- [x] Dark mode cards show a lit mint rim, inner wall line and recessed well; primary buttons show a bottom lip.
- [ ] Look is the same on API 26 and API 35.
- [x] High contrast unchanged.
- [x] Contrast pairs ≥ 7:1 (measured on emulator screenshots: dark subtitle 8.2:1, light 7.6:1, high contrast 17.7:1).
- [x] Knob ticks on each detent with haptic, rate-limited, pitched by value, thunk at ends, following feedback settings and ringer mode.
- [x] Sounds are the original files from `design_assets/sounds/knob-ticks/`.
- [x] Unit tests and `verify.ps1` pass (38/38). [ ] Screenshots reviewed by Morad.

## Open questions for Morad

Defaults used on the branch until Morad decides: woody tick, Start reminder plays the two-knock confirm, soft glows kept (no grid), Knob sound setting added.

1. Which tick does he prefer: woody, soft or glassy? (`audition_reel.wav` plays all of them.)
2. Should Start reminder play the two-knock confirm?
3. Add the faint background grid, or keep Nseet's soft glows?
4. Add a "Knob sound" setting, or keep one fixed tick?

## Decisions by Morad (2027-01-02)

- **Glass look: approved.** The background stays as shown in the review pictures (soft glows kept, no grid).
- **Knob sound: Woody and Glassy** (plus Off). Woody stays the default. **Soft is removed from the knob choices**; a saved "Soft" value loads as Woody.
- **Soft is the app-wide tap sound.** The soft click replaces the Android system click on every button press, menu/navigation item, toggle, list item, dropdown and key. The system click is switched off on every view of each activity and dialog window. One central hook (TapSound.kt, a window callback) plays it, so no sound code is copied onto buttons. It uses the knob gating (feedback mode chime channel, ringer normal) and a 60 ms rate limit. The knob and its steppers keep their own ticks and do not play the soft click; Start reminder keeps the two-knock instead of the soft click. There is no separate tap-sound setting, so the existing feedback settings apply.
- **Settings dropdowns (added by Morad on 2027-01-02):** every multi-choice setting is a dropdown instead of a row of option buttons, to save space. The closed field shows the current value and opens a glass list dialog with large rows (64 dp+, 76 dp with Bigger buttons); the current option is marked with a mint ring and a check. On/off settings stay switches. The soft click plays when a dropdown opens and when an item is picked. Screenshots: design_assets/nseet-glass-v2/v3before-settings-dark-{en,ar}.png, v3after-settings-dark-{en,ar}.png, v3after-settings-dropdown-open-dark-en.png.
- Still open: keep the Start two-knock (kept as built), keep the Knob sound setting (kept), merge into main (not merged).
