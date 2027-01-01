---
title: "Nseet — Research Notes"
status: draft
created: 2026-12-30
updated: 2026-12-30
tags: [senior-citizens, reminder, accessibility, bilingual, voice, video]
---

# Nseet (نسيت) — Research Notes

Working name: **Nseet** (Arabic: نسيت — "I forgot"). Folder stays `senior-citizen-reminder/`.

## 1. Bilingual Arabic / English Interface

- **Primary language: Arabic**; English as second language. First launch shows a two-button language choice (العربية / English).
- **RTL layout**: flip the whole page with `dir="rtl"` when Arabic is selected. Use logical CSS properties so nothing breaks.
- **Fonts**: large sizes (body ≥ 18px), system sans-serif stack, no italics/underline/all-caps. "Clear font" option prefers Atkinson Hyperlegible if installed, falling back to Verdana/Tahoma.
- **Numerals**: support Western (0-9) and Arabic-Indic (٠-٩), plus a mixed mode that shows both. User selects in Settings → Duration display.
- **Strings**: one dictionary per language in `prototype/src/i18n.js`; every key must exist in both. A Node test enforces this.

## 2. Voice Input (Speech-to-Text)

- Prototype: browser **Web Speech API** (`SpeechRecognition` / `webkitSpeechRecognition`) with `lang` switched between `ar-SA` and `en-US`. Works in Chrome / Edge / Android Chrome; requires network on most devices.
- Native Android target: `android.speech.SpeechRecognizer`, on-device preferred.
- User taps **Speak task** (mic button), says the task, optionally says the duration ("tea on the stove for 10 minutes" / "شاي على النار لمدة ١٠ دقائق").
- The transcript fills the task field; a duration mentioned in speech moves the knob. User can edit both.
- If speech is unavailable or permission denied: clear bilingual message, manual text entry always works.

## 3. Duration Is a User Suggestion — Not Guessed

- The app never guesses or auto-detects duration. The user sets it (knob, steppers, number entry, or by voice).
- Default 30 minutes; range 5–120 minutes in 5-minute steps.
- Stored per reminder as `minutes`, plus `durationControlType` used.

## 4. Two Main Action Buttons

Home / composer screen shows two large primary buttons:

| Button | EN label | AR label | Purpose |
|---|---|---|---|
| Mic | Speak task | تحدّث بالمهمة | Voice input — task + optional duration |
| Camera | Record video | سجّل فيديو | Video recall — 5–10 s clip of the task area |

- Size ≥ 72 dp, tap area ≥ 96 dp; icon + text; high contrast; fixed at the bottom of the composer.
- Each button can be hidden in Settings → Input methods (Voice input on/off, Video recall on/off).
- Default v1: both **visible** so the user always has the choice. Camera permission is requested only when Camera is tapped (that is the opt-in).
- Manual typing always available, so a reminder can be created without either button.

## 5. Stove-Top Knob Duration Control

- SVG rotary dial, 120–240 px, drag/touch rotation, 270° sweep, 24 detents (every 5 min from 5 to 120).
- Clockwise = longer, counter-clockwise = shorter. Arrow indicator + large value in the centre.
- Accessible: `role="slider"`, `aria-valuemin/max/now/valuetext`, arrow keys change ±5 min.
- **+ / − stepper buttons** always available alongside the dial (easier for arthritis/tremor).
- Settings → Duration control: `rotary` | `steppers` | `both` | `number`. Knob can be hidden entirely (`knobEnabled=false`, default duration applies).
- Number entry mode uses a large numeric input (min 5, max 120, step 5).

## 6. Video Recall (Camera)

- Prototype: `getUserMedia({ video: { facingMode: { ideal: "environment" } } })` + `MediaRecorder`, max 10 s, auto-stop.
- Clip is previewed before saving ("Use video" / "Retake" / "Cancel").
- Stored **on device only** in IndexedDB (blob) keyed by reminder id; metadata flag `hasVideo` in localStorage.
- Playing back the clip is available from the active reminder card and from the alarm overlay.
- If permission denied / no camera: friendly bilingual message; reminder can still be saved.
- Native Android target: CameraX `VideoCapture`, private app storage.

## 7. Reminder Trigger & Feedback

- Tick every second (and re-check on `visibilitychange`) — when `dueAt <= now`, show the alarm overlay with task name.
- Feedback is user-selectable in Settings → Reminder feedback:
  - `chime_vibrate` (default): gentle two-tone WebAudio chime + `navigator.vibrate`
  - `spoken`: `speechSynthesis` in the app language ("Cooking on stove. Time to check.")
  - `both_video`: chime + vibration + spoken + plays the attached clip automatically
  - `chime_only`: chime only
- Overlay actions: **Done**, **Remind me in 5 min** (snooze), **Watch video** (if attached).
- Completed reminders move to a History list and keep their video until deleted.

## 8. Settings — Everything User-Configurable (v1)

All options live in Settings and persist in `localStorage` (`nseet.settings.v1`):

- **Language**: Arabic / English
- **Accessibility**: text size (small/medium/large/xlarge), high contrast, clear font, more spacing, bigger buttons, reduce motion, vibrate on tap, read pages aloud (TTS)
- **Input methods**: voice on/off, video on/off, knob on/off, duration control type, default duration (15/30/45/60/custom), duration display (Arabic / Western / Mixed)
- **Reminder feedback**: chime_vibrate / spoken / both_video / chime_only
- **Privacy & data**: "Delete all reminders & videos" button; note that data never leaves the device

Defaults are overridable at any time; usage in testing will tell us which defaults to keep in v1.1.

## 9. Elderly-Friendly Visual System

- Warm cream background `#F5F2EE`, ink `#15212B`, petrol accent `#0B5563`, warm amber accent `#B45309`/`#F2B544`, good `#1B7A43`, caution `#8C5410`, danger `#B3261E`.
- Body text contrast ≥ 7:1 (WCAG AAA); status never colour-only (always icon + word).
- High-contrast mode drops translucency and uses a solid black/white/yellow palette.
- One clear job per screen; plain words ("Done", "Remind me in 5 min", no "Submit").
- Multisensory feedback: chime + vibration + visual state; nothing critical disappears on a timer.

## 10. Sources

- Mobile health apps for older adults — systematic review (PMC8510293)
- Design guidelines of mobile apps for older adults — systematic review (PMC10557006)
- Elderly-friendly design guide (Hong Kong Digital Policy Office, 18 baseline criteria: ≥18pt text, 4.5:1 contrast, 44×44 targets)
- Elderly-centric chromatics study (Taylor & Francis 2024): warm hues, high lightness, medium saturation preferred
- Vantage Care case study: 8 independent accessibility controls, all combinations tested
- Really Good Scale / Good Scale app (user reference for calm, warm, large-button design)
- AARP smart home aging-in-place article (stove/water sensor landscape)
- arXiv 2605.23085 — natural-language context-aware smart home reminders
- Simply Home, Sengira, FireAvert, Smarturns, iGuard, R U OK? — existing product landscape
