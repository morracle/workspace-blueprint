---
title: "Nseet — Working Prototype"
status: working
created: 2026-12-30
updated: 2026-12-30
tags: [senior-citizens, reminder, prototype, bilingual, voice, video]
---

# Nseet (نسيت) — Working Prototype

Zero-dependency web prototype of the senior-friendly reminder app. It runs in Chrome / Edge
(desktop and Android) and is installable to an Android home screen as a PWA. The native Android
port (Kotlin + CameraX + SpeechRecognizer) reuses this design and these behaviours.

## Run it

```powershell
cd projects/senior-citizen-reminder/prototype
npm start            # = node server.mjs --open  → http://localhost:8787
npm test             # 18 unit tests (node --test), no dependencies
```

- Use `http://localhost:8787` (not `file://`): microphone, camera and speech need a secure context.
- `node server.mjs --port 8788` if the port is taken.
- On a phone: open the same URL on desktop Chrome and use device parity, or serve the folder over
  HTTPS (e.g. a tunnel) — plain LAN `http://192.168.x.x` blocks mic/camera.

## What works

| Area | Behaviour |
|---|---|
| Welcome | First launch asks for language (العربية / English), then remembers it |
| Home | Task field, **Speak task** (mic) and **Record video** (camera) buttons, duration control, **Start reminder** |
| Voice | Web Speech API in `ar-SA` / `en-US`; interim text fills the task field; a spoken duration ("…for 10 minutes", "…لمدة ١٠ دقائق", "half an hour", "ساعة ونص") moves the knob and is stripped from the task |
| Video recall | Camera opens only on tap (that is the opt-in); up to 10 s clip, countdown, preview, Use / Retake / Cancel; stored on-device in IndexedDB — never uploaded |
| Duration | Stove-top rotary knob (drag or arrow keys), +/− steppers, number entry, or off (default duration). 5–120 min in 5-min steps. Modes: `rotary`, `steppers`, `both`, `number` |
| Reminders | Saved in `localStorage`; active list with live countdown badges, finished list, Watch video, Done, Delete |
| Alarm | Full-screen overlay with task, **Watch video** (when attached), **Done**, **Remind me in 5 min**; feedback: chime + vibration (default), spoken, chime + vibration + speech + video, or chime only |
| Settings | Every option from the plan: language, appearance (dark glass / light), 4 text sizes, high contrast, clear font, more spacing, bigger buttons, reduce motion, vibrate on tap, read aloud, voice on/off, video on/off, duration control on/off, control style, default duration, feedback mode, delete all data |
| Numerals | Western digits (0–9) only, in both languages — on the knob, cards, alarms and clocks; speech containing ٠-٩ is still understood and converted |
| Privacy | Nothing leaves the device; "Delete all reminders and videos" wipes storage and IndexedDB |

## Look (Good Scale-inspired)

The visual language follows *Really Good Scale*: a deep pine-green canvas with soft mint,
periwinkle and gold glows; frosted translucent glass panels (`backdrop-filter`) with mint edges;
dark inset "wells" behind big bold white numerals (the knob, readouts, task field); a gold primary
action (Start reminder) with a mint filled confirm (Done) and a periwinkle glass secondary (Record
video); green for finished items; pill-shaped buttons, badges, toggles and inputs. High contrast
turns the glass off (pure black, white borders, yellow accents); Light switches to a pale mint
canvas with white glass.

## Files

```
prototype/
├── index.html            markup for home, settings, alarm, camera, video, welcome
├── styles.css            Good Scale glass theme (dark + light + high contrast), 7:1 contrast, ≥64px targets, RTL via logical properties
├── manifest.webmanifest  PWA metadata (installable on Android)
├── icon.svg
├── server.mjs            zero-dependency local static server
├── src/
│   ├── app.js            state, rendering, events, alarm tick
│   ├── i18n.js           Arabic + English dictionary, t(), direction helpers
│   ├── knob.js           knob angles, clamping, duration formatting (Western digits only)
│   ├── knobControl.js    pointer drag + keyboard control for the knob
│   ├── voice.js          transcript → { task, minutes } in English and Arabic
│   ├── voiceInput.js     SpeechRecognition wrapper
│   ├── camera.js         getUserMedia + MediaRecorder recorder
│   ├── videoStore.js     IndexedDB blob store keyed by reminder id
│   ├── reminders.js      reminder model: create, due, done, snooze, sorting
│   ├── settings.js       defaults, validation, normalisation
│   ├── audio.js          WebAudio chime, vibration, speechSynthesis
│   └── dom.js            small DOM/storage helpers
└── tests/nseet.test.mjs  18 unit tests (logic, i18n parity, resource keys, Western-only numerals)
```

## Verified

- `npm test`: 18/18 pass (i18n parity and key coverage, no Arabic-Indic digits in strings or
  formatted output, knob round-trips, voice parsing in both languages, reminder lifecycle,
  settings validation including the new appearance setting and legacy saved settings).
- Headless-Edge end-to-end run: 15/15 checks (welcome → language, knob keyboard, empty-task guard,
  save, alarm on due, Done, snooze, all settings toggles, control modes, RTL switch, light/dark
  appearance, contrast/text size, persistence) with no console errors; screenshots reviewed for
  Arabic RTL dark + light, English LTR, settings, alarm, welcome, desktop width.
- Not machine-verified (needs a real device with mic/camera): live speech recognition, live
  camera recording, actual vibration/speech output, PWA install.

## Known limits (by design for the prototype)

- Web Speech API needs network on most browsers; typed input always works (Android native port
  will prefer on-device `SpeechRecognizer`).
- The alarm fires only while the page is open; a native build needs AlarmManager /
  foreground service for closed-app reliability.
- Purely local: no caregiver notifications yet (planned).
- State is per-browser-profile; clearing site data removes reminders and videos.

## Next steps

1. Try it on an Android phone in Chrome (mic, camera, speech, install to home screen).
2. Collect feedback against the settings defaults; lock the v1.1 default set.
3. Build the native Android app (Kotlin, CameraX VideoCapture, SpeechRecognizer, AlarmManager,
   `values/strings.xml` + `values-ar/strings.xml`) using this prototype as the spec. The
   toolchain is now installed — see `../tools/README.md`.
