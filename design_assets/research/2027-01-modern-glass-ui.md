---
title: Modern glass UI research for Nseet (January 2027)
status: draft
created: 2027-01-01
updated: 2027-01-01
tags: [nseet, design, research, glass, accessibility]
---

# Modern glass UI research for Nseet — January 2027

Goes deeper than the earlier liquid-glass references in this folder. Goal: push the Really Good Scale colour scheme and glass reflections further in Nseet, keep it readable for older eyes, and stay within plain Android Views (Kotlin, zero AndroidX, minSdk 26, target 35).

Related: [Really Good Scale study](../really-good-scale/README.md) · [palette](../really-good-scale/palette.md) · [knob ticks](../sounds/knob-ticks/README.md) · [spec](../../projects/senior-citizen-reminder/specs/glass-intensity-and-knob-ticks.spec.md)

## 1. Apple Liquid Glass (iOS 26) and its guidelines

From Apple's Human Interface Guidelines, *Materials*:

- Liquid Glass is "a dynamic material" for a **functional layer** of controls and navigation (tab bars, sidebars) that floats above content. Apple says: **"Don't use Liquid Glass in the content layer."** Content-layer surfaces should use the standard materials (ultra-thin, thin, regular, thick).
- **"Use Liquid Glass effects sparingly."** Overuse on custom controls distracts from content.
- Two variants: **regular**, which "blurs and adjusts the luminosity of background content to maintain legibility", and **clear**, highly translucent, only over visually rich backgrounds; over bright content add a dark dimming layer of about 35% opacity.
- Appearance changes with system settings: a preferred Liquid Glass look, **Reduce Transparency**, and **Increase Contrast**.
- Thicker (more opaque) materials give better contrast for text; thinner ones keep context.

**For Nseet:** the reference look is content-layer glass (cards, dial, wells), so Apple's own advice points to *standard, thicker* materials there, not see-through Liquid Glass. Take from Liquid Glass the **lit edges and specular highlights**, not the transparency. Always keep an opaque fallback for high contrast.

## 2. Material 3 Expressive

Google's May 2025 update (Material 3 Expressive) adds shape variety, emphasized typography, spring-based motion and more vibrant colour. Google reports 46 studies with 18,000+ participants; its takeaways include that expressive designs "are preferred by people of all ages" and that participants spotted key elements "up to four times faster" on expressive screens.

**For Nseet:** useful ideas are *emphasized* big numerals and primary buttons, clear hierarchy, and springy but short feedback. M3 Expressive is a Compose/Material library story; Nseet uses plain Views, so borrow the principles, not the components.

## 3. Skeuomorphic and tactile revival

Design commentary in 2026 describes a return of depth and tactile cues (raised keys, lips, highlights), often combined with glass. Really Good Scale itself is an example: flat bright faces with darker bottom lips, domed keys, recessed wells.

**For Nseet:** tactile depth helps seniors know what can be pressed. A visible bottom lip on Start reminder and Record buttons makes them look pressable without lowering text contrast.

## 4. Neumorphism pitfalls

Soft UI (neumorphism) uses low-contrast shadows on a same-colour background. Accessibility reviews (for example Axess Lab) warn that controls blend into the background and fail contrast, which is worst for low vision.

**For Nseet:** avoid soft same-colour shadows as the only cue. Keep a clear border or lip and strong text contrast.

## 5. Accessible glass for older eyes

- WCAG 2.x contrast: AA needs 4.5:1 for normal text and 3:1 for large text; **AAA needs 7:1** for normal text and 4.5:1 for large text. Nseet's prototype targeted 7:1, so keep that bar.
- Transparency makes contrast depend on what is behind. Put text on an opaque or near-opaque well, or raise the glass opacity, rather than relying on blur.
- Motion: keep decorative motion off when **Reduce motion** is on (Nseet already has this setting). Specular highlights should be static, not shimmering.
- Non-text cues: rims and lips should not be the only indicator of state; keep labels and colour plus shape.

## 6. Drawing glass and specular effects on plain Android Views

| Technique | API | Use | Fallback below that API |
|---|---|---|---|
| `LinearGradient` / `RadialGradient` / `SweepGradient` in `Paint` or `GradientDrawable` | all | glass fill, top sheen, rim light, specular streak, bottom lip | none needed |
| Layered `Drawable`s / custom `Drawable.draw()` | all | stack lip + face + inner edge + highlight in one background | none needed |
| `BlurMaskFilter` (software layer) | all | soft outer glow around a rim or under a lip | none needed; costs software rendering, so keep it to small shapes |
| `View.setElevation` + outline shadow | 21+ | drop shadow under cards and keys | none needed |
| `RenderEffect.createBlurEffect` via `View.setRenderEffect` | 31+ | real backdrop-like blur of a background layer (blur the glow layer behind glass) | skip blur; use a more opaque fill (Nseet's current approach) |
| `RuntimeShader` (AGSL) via `RenderEffect.createRuntimeShaderEffect` or `Paint.setShader` | 33+ | refraction, edge lensing, animated sheen | gradient-based highlights (looks almost the same at card size) |

Notes:
- `setRenderEffect` blurs **the view it is set on**, including its children. To blur only what is behind a card, blur a separate background view, not the card that holds text.
- Real blur costs GPU time on low-end phones. For Nseet the reference look does not need blur at all (see study), so gradients are the recommended base on every API level.

## 7. Rotary knob detent UX

- A detent is a discrete step. Each step should give **one** short haptic tick and **one** short sound, aligned in time.
- Nseet's knob has 24 steps of 5 minutes (5..120), 270° of travel, so each step is 11.25°. That spacing is comfortable; no change needed.
- **Rate limiting:** during a fast spin many steps pass per second. Play at most one tick every ~40 ms and drop the rest, otherwise ticks smear into a buzz and SoundPool streams pile up.
- **Pitch variation:** a slight pitch rise with value (for example 0.96 → 1.04 across 5 → 120 min) tells the ear the direction without looking. Keep it subtle.
- **Ends:** a lower, heavier "thunk" at 5 and 120 min tells the user they reached the limit.
- **Acceleration:** optional; if a fast spin skips values, keep the 5-minute grid so the spoken/displayed value stays predictable. Not recommended for seniors unless testing shows a need.

## 8. Senior-friendly audio and haptic feedback

- Age-related hearing loss hits **high frequencies** first, so ticks with energy around 300–1200 Hz (woody/soft) are safer than very bright clicks above 4–5 kHz. Offer the glassy tick only as an option.
- Keep ticks short (< 60 ms) and moderate in level (peaks around −6 to −8 dBFS) so they are audible but not startling.
- Always pair sound with a haptic tick, and let each be turned off. Respect the phone's silent/vibrate ringer mode for UI sounds.
- Haptics: `View.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)` gives the platform's own light tick and respects the system touch-feedback setting. `VibrationEffect.createPredefined(EFFECT_TICK)` (API 29+) or a short `createOneShot` gives more control.

## 9. Alternatives and upgrades for Nseet

### A. "Thick glass block" cards (recommended)
Rebuild cards like the reference: lighter slate header band, dark recessed well for key numbers, bright mint rim that is lighter on top, darker inner wall line, subtle bottom lip.
- Pros: closest to what Morad likes; strong contrast; works on API 26+ with gradients only; no blur cost.
- Cons: needs a new card `Drawable`; wells take some vertical space.

### B. Chunky tactile keys for primary actions
Give Start reminder (gold), Record voice (mint) and Record video (periwinkle) a flat bright face, a darker same-hue bottom lip (4–6 dp), and a soft top sheen; on press, move the face down 2 dp onto the lip.
- Pros: clearly pressable; matches the reference banners; good feedback with Reduce motion (colour/position only).
- Cons: slightly taller buttons; pressed-state drawing needs care with RTL (no issue, symmetric).

### C. Specular reflection layer
Add a static diagonal or top-edge white highlight (8–18% alpha) and a thin bright top rim on cards, the dial and buttons.
- Pros: the "glass reflection" Morad asked for; cheap; static, so no motion issue.
- Cons: too strong a highlight can wash out text; must be checked for contrast.

### D. Real blur glass on API 31+ (optional, low priority)
Blur the background glow layer behind sheets/dialogs with `RenderEffect`.
- Pros: trendy Liquid Glass feel on newer phones.
- Cons: Apple advises against glass in the content layer; hurts legibility if overused; no effect on API 26–30; GPU cost. Use only for dialogs/sheets if at all.

### E. AGSL refractive edges on API 33+ (optional, later)
Shader-based lensing at glass edges.
- Pros: most realistic refraction.
- Cons: only API 33+; hardest to keep accessible; little benefit at phone size. Not recommended now.

**Recommendation:** A + B + C together as one "glass intensity" pass, with high-contrast mode unchanged (solid black, white borders). Leave D and E for later experiments.

## Sources

- Apple Human Interface Guidelines, Materials: https://developer.apple.com/design/human-interface-guidelines/materials
- Apple Human Interface Guidelines, Playing haptics: https://developer.apple.com/design/human-interface-guidelines/playing-haptics
- Material 3 Expressive announcement: https://m3.material.io/blog/building-with-m3-expressive
- Android `RenderEffect` reference (API 31): https://developer.android.com/reference/kotlin/android/graphics/RenderEffect
- Android `RuntimeShader` reference (API 33): https://developer.android.com/reference/android/graphics/RuntimeShader
- Android `SoundPool` reference: https://developer.android.com/reference/android/media/SoundPool
- Android `HapticFeedbackConstants` reference: https://developer.android.com/reference/android/view/HapticFeedbackConstants
- Axess Lab, Neumorphism and accessibility: https://axesslab.com/neumorphism/
- WCAG 2.1, Contrast (Enhanced) 1.4.6: https://www.w3.org/WAI/WCAG21/Understanding/contrast-enhanced.html
- Tactile UI and Liquid Glass commentary (2026): https://www.exodeui.com/learn/tactile-ui-depth-comeback/
