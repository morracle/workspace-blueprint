---
title: "Nseet Android animation picker and design_assets (wrap 2027-01-01)"
status: archived
created: 2027-01-01
updated: 2027-01-01
tool: "Grok Bot"
---

# Handover - Nseet Android animation picker and design_assets (wrap 2027-01-01)

> Written by Grok Bot on 2027-01-01 at the user's request to wrap up for the day. The code work this session was done earlier today (05:07-06:29) by another agent; this note reconstructs it from `projects/STATE.md` and file timestamps. Previous handover: `handover/archive/2026-12-31-nseet-android-voice-notes-auto-numbering-countdown-ring-live-settings-emulator-verified.md`.

## Where things stand
- Nseet (`projects/senior-citizen-reminder/android`, `com.nseet.app`) now has **Settings -> Animations**: the user can pick jelly shimmer, liquid fill, underwater light, breathing jelly, or calm rim glow for the hold-to-record control. Default stays jelly.
- UI was refined toward the deep pine liquid-glass look (pine2-pine7 and pine-anim screenshot rounds in `tools/shots/`, 04:49-06:10).
- Fresh debug APK built 06:07: `projects/senior-citizen-reminder/android/app/build/outputs/apk/debug/app-debug.apk` = 1,382,343 B. It is **not restaged** for the phone: `C:\Users\Morad\Downloads\Nseet-0.1.0-debug.apk` is still the 2026-12-31 build (1,058,489 B).
- Emulator `emulator-5554` (AVD `nseet35`) is still running with the new build for review. Wi-Fi APK portal is still listening on port 8790 (PID 8284) but serves the OLD staged APK.
- New workspace drop zone `design_assets/` for Nseet UI/UX references, mapped in `CLAUDE.md` with a routing row.

## What changed this session
- `projects/senior-citizen-reminder/android/app/src/main/java/com/nseet/app/` - `MainActivity.kt`, `SettingsActivity.kt`, `Model.kt`, `Widgets.kt`, `AlarmActivity.kt`, `BaseActivity.kt`, `Theme.kt` (animation picker, pine theme, record-control animations).
- `.../android/app/src/main/res/font/` - added Atkinson Hyperlegible (regular/bold) and Noto Sans Arabic (regular/bold).
- `.../res/values/strings.xml`, `.../res/values-en/strings.xml` - regenerated from `projects/senior-citizen-reminder/prototype/src/i18n.js`.
- `.../android/app/src/test/java/com/nseet/app/VoiceParserTest.kt`, `.../android/README.md`.
- `tools/shots/` - many `pine*` and `pine-anim-*` screenshots, UI dumps and reports; `tools/doctor.mjs` updated.
- `design_assets/README.md` (new), `CLAUDE.md`, `README.md`, `projects/CONTEXT.md`, `projects/STATE.md`.
- `handover/ACTIVE.md` - this note (previous one archived by `tools/handover.mjs`).

## In flight
- User has not yet reviewed the five animations; none chosen or removed.
- Physical-phone test of the 2026-12-31 voice-note build is still unconfirmed.
- Build/test gate status for the 06:07 build: Unknown - run `verify.ps1` (see Gotchas) before restaging.

## Next step
1. Ask the user which animations to keep after trying them on the emulator (or phone). Remove or hide the rejected ones.
2. Run the gate: `powershell -ExecutionPolicy Bypass -File projects\senior-citizen-reminder\tools\verify.ps1` and `node tools/doctor.mjs`.
3. Restage for the phone with `tools/prepare-phone-apk.ps1`, then restart the portal (it snapshots APK size at startup).
4. Start collecting liquid-glass references into `design_assets/` as the user shares them.

## Read these first
1. `CLAUDE.md` (map and routing table)
2. `projects/STATE.md` (Now + 2027-01-01 decisions)
3. `projects/senior-citizen-reminder/android/app/src/main/java/com/nseet/app/SettingsActivity.kt`
4. `projects/senior-citizen-reminder/android/app/src/main/java/com/nseet/app/Widgets.kt`
5. `projects/senior-citizen-reminder/prototype/src/i18n.js` (string source of truth)
6. `design_assets/README.md`
7. `handover/archive/2026-12-31-nseet-android-voice-notes-auto-numbering-countdown-ring-live-settings-emulator-verified.md` (gotchas still valid)

## Decisions and why
- Default record animation stays jelly; the other four are opt-in until the user picks favorites.
- Zero AndroidX / zero third-party deps, programmatic Views, minSdk 26 / target 35, AR/EN with RTL, Western numerals only - unchanged.
- Mic is hold-to-record voice note only (no transcription).
- `design_assets/` is free-form (no naming rule), per `CLAUDE.md`.
- The app is named Nseet in files; the user sometimes says "NCT" - same app.

## Gotchas / dead ends
- Never hand-edit `strings.xml`; edit `i18n.js` and run `node tools/gen-android-strings.mjs`.
- After every APK rebuild: `tools/prepare-phone-apk.ps1`, then restart the portal. Stop: `Get-NetTCPConnection -LocalPort 8790 -State Listen | % { Stop-Process -Id $_.OwningProcess -Force }`; start from `workspace-blueprint`: `node tools/apk-portal.mjs 8790`.
- Inline PowerShell mangles `$`, quotes and Arabic; keep logic in ASCII `.ps1` files and Arabic in Node.
- `{placeholder}` strings become `%1$s` - pass `.toString()`, never an Int.
- Do not reintroduce per-tick view mutations when values are unchanged (breaks `uiautomator dump`).
- No git repo: changes are direct file edits. Maintenance loop must never publish, delete user data, `pm clear`, or start large downloads without asking.
- Emulator is still running; shut down with `adb emu kill` if it is no longer needed.

## Open questions for the user
- Which of the five record animations should stay?
- Did the 2026-12-31 build work on the real phone (voice note record/playback, alarm playback)?
- Should the new build be restaged to `Downloads` and the portal restarted now or after picking animations?