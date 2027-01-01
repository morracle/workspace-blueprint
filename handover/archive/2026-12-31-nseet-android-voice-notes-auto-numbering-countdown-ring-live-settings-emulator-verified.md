---
title: "Nseet Android: voice notes, auto-numbering, countdown ring, live Settings (emulator-verified)"
status: archived
created: 2026-12-31
updated: 2026-12-31
tool: "Crux-alpha"
---

# Handover — Nseet native Android (zero-AndroidX Kotlin)

> Session wrapped 2026-12-31. Full detail of this round is in the archived
> `handover/archive/2026-12-31-nseet-native-android-voice-notes-auto-numbering-knob-countdown-live-settings.md`
> and the part-4 entry in `projects/STATE.md`.

## Where things stand
- All of the user's latest UX requests are **done, built green, and verified end-to-end on the `nseet35` emulator (Android 15)**: hold-to-record voice notes, auto-numbered untitled reminders, knob countdown ring, save without typing a task, immediate Settings updates with beep/vibe confirmation.
- Gate: `projects/senior-citizen-reminder/tools/verify.ps1` → BUILD SUCCESSFUL, **26/26 unit tests**; PWA `node --test` → 18/18; `node tools/doctor.mjs` → **44 checks, 0 issues**.
- Final APK: `projects/senior-citizen-reminder/android/app/build/outputs/apk/debug/app-debug.apk` = **1,058,489 B**, staged copy at `C:\Users\Morad\Downloads\Nseet-0.1.0-debug.apk` (SHA256 `A4CB3CF5BC2E77143E63D89095AC2806E03577F763050AAAEB83623C39B2048B`, v2-signed, `com.nseet.app` 0.1.0).
- Wi-Fi portal is still running in this session's background (`node tools/apk-portal.mjs 8790`, listener PID 8284) serving `http://192.168.1.100:8790/` (confirmed `Content-Length: 1058489`). It may die when the session closes; restart with the command in Gotchas.
- Emulator was shut down cleanly at wrap-up (`adb emu kill`; `adb devices` empty). AVD `nseet35` remains installed. Test reminders/audio were deleted from the emulator before shutdown.

## What changed this session
- `projects/senior-citizen-reminder/android/app/src/main/java/com/nseet/app/MainActivity.kt` — hold-to-record mic (`MediaRecorder` AAC/M4A → `filesDir/audios/<id>.m4a`), voice chip + delete, card voice-note preview, blank-task auto-number save, `updateCountdownRing()` tick hook, `fillBadge()` no-op guard, mic label uses new `btn.recordVoice(Stop)` keys.
- `.../SettingsActivity.kt` — `settingsCol` + `rebuildSettings()` in-place rebuild for `defaultDuration`/`feedbackMode`/`durationControl` (scroll preserved); `selectionFeedback()` on choices; delete-all clears audios.
- `.../AlarmActivity.kt` — loops stored voice note via `MediaPlayer` (`USAGE_ALARM`) instead of TTS when `hasAudio`; replay-once button; `stopVoiceNote()` in stop/destroy.
- `.../Widgets.kt` — `KnobView` outer countdown ring; countdown setters invalidate only on change.
- `.../Model.kt` — `Reminder.hasAudio/audioSeconds`; `Store.audioFile/pendingAudioFile/deleteAudio/clearAudios`; `nextTaskNumber()` (`nseet.taskSeq.v1`).
- `.../BaseActivity.kt` — `selectionFeedback()` (24 ms vibe if `vibrateOnTap`, beep if mode ≠ `spoken`).
- `projects/senior-citizen-reminder/prototype/src/i18n.js` — 8 new keys × AR/EN (`composer.holdToRecord/recordingVoice/voiceNoteAttached/voiceRecordError`, `task.autoNumber`, `btn.playVoice`, `btn.recordVoice`, `btn.recordVoiceStop`); regenerated → **153 strings/language** via `node tools/gen-android-strings.mjs` (never hand-edit `strings.xml`).
- Docs: `projects/STATE.md` part-4 entry; `projects/senior-citizen-reminder/tools/README.md` portal/voice notes section; prior ACTIVE archived by handover script.

## In flight
- Nothing half-edited; no known failing tests or build errors.
- **Physical-phone verification is still pending** (user was going to download from the portal / LocalSend). Emulator-only limitations: system Camera2 crashes on `ACTION_VIDEO_CAPTURE`; no speech recognition (mic no longer uses it).

## Next step
1. Wait for the user's phone-test feedback on build `A4CB3CF5…B2048B` (voice note recording/playback, auto-numbering, ring, Settings instant update). Fix anything reported, then re-run `verify.ps1`, re-stage with `tools/prepare-phone-apk.ps1`, and **restart the portal** (it snapshots APK size at startup).
2. If the user says all good, optional cleanup: delete dead `SpeechRecognizer` code in `MainActivity.kt` (`onMicClicked`/`beginListening`/`stopVoice`/`voiceListener`) and any now-unused Android-only voice-input strings (keep shared `btn.mic` keys — the PWA still uses them); consider a unit test for countdown fraction logic.
3. Weekly unattended maintenance automation already exists: id `aut_2c9daacb5001ZJcljc86q61ri2`, cron Mondays 09:00 Africa/Tripoli.

## Read these first
1. `projects/STATE.md` (part-4 entry has the full decision log)
2. `handover/archive/2026-12-31-nseet-native-android-voice-notes-auto-numbering-knob-countdown-live-settings.md` (full smoke-test evidence)
3. `projects/senior-citizen-reminder/android/app/src/main/java/com/nseet/app/MainActivity.kt`
4. `.../SettingsActivity.kt`, `.../AlarmActivity.kt`, `.../Widgets.kt`, `.../Model.kt` (same package dir)
5. `projects/senior-citizen-reminder/prototype/src/i18n.js` (string source of truth)
6. `projects/senior-citizen-reminder/tools/verify.ps1` and `tools/README.md`
7. `tools/apk-portal.mjs`, `tools/prepare-phone-apk.ps1`, `tools/nseet-deploy.ps1` (workspace-root `tools/`)

## Decisions and why
- Zero AndroidX / zero third-party deps stays; all UI programmatic Views; minSdk 26 / target 35; Western numerals only in output; bilingual AR/EN with RTL.
- Mic is **hold-to-record voice note only** — no transcription/translation, never fills the task box. Old PWA "Speak task" strings/flow untouched; Android uses separate `btn.recordVoice*` keys.
- Untitled saves are allowed and get persistent monotonic "Reminder N"/"تذكير N" so voice/video-only reminders stay distinguishable.
- Feedback gating follows `FeedbackPolicy` (single source of truth): `chime_vibrate` = beep + vibe (vibe only if `vibrateOnTap`), `chime_only` = beep, `spoken` = silent taps, `both_video` = beep + vibe.
- Settings `defaultDuration`/`feedbackMode`/`durationControl` rebuild the list in place (no Activity recreate) so chips update instantly; language/theme/text-size/etc. still recreate.
- Voice notes are app-private M4A files; deleting a reminder or all data removes the files.

## Gotchas / dead ends
- `task.autoNumber` (and any `{placeholder}`) generates `%1$s` — pass `.toString()`, never an `Int` (crashes with `IllegalFormatConversionException`).
- After **every APK rebuild**: re-run `tools/prepare-phone-apk.ps1` and restart the portal — it snapshots path/size at startup. Stop listener: `Get-NetTCPConnection -LocalPort 8790 -State Listen | % { Stop-Process -Id $_.OwningProcess -Force }`; start from `workspace-blueprint`: `node tools/apk-portal.mjs 8790` (background).
- Build gate from `workspace-blueprint`: `powershell -ExecutionPolicy Bypass -File projects\senior-citizen-reminder\tools\verify.ps1`. Gradle lock workaround: `cmd /c 'rd /s /q "...\android\app\build"'`.
- Shell mangles `$`, quotes, Arabic in inline `powershell -Command`; put logic in ASCII-only `.ps1` files (PS 5.1 reads BOM-less UTF-8 as CP1252). Arabic literals go through Node.
- `adb exec-out run-as ... cat` through PowerShell re-encodes UTF-16; use `cmd /c` redirection or parse via Node. Emulator is rooted-capable (`adb root`) which lets you launch non-exported `AlarmActivity` directly with `-e reminderId <id>` for testing.
- `uiautomator dump` "could not get idle state" during active countdown was caused by per-second badge restyle; fixed via no-op guards in `fillBadge()` and `KnobView` setters — don't reintroduce per-tick view mutations when values are unchanged.
- Emulator helpers default serial `emulator-5554`, screen 1080x2400; Arabic RTL Settings gear top-left (~211,132 in current layout), English LTR top-right. Re-dump bounds after scroll/recreate.
- No git repo in workspace; changes are direct file edits. Maintenance loop must never publish/push/commit, delete user data, `pm clear`, or start large downloads without asking.

## Open questions for the user
- None blocking. Awaiting real-phone results for the new build; specifically whether the mic hold gesture and alarm voice-note playback behave on physical hardware (emulator mic is silence-capable only).
