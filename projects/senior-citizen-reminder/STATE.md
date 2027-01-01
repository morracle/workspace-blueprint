# STATE — Senior Citizen Reminder (Nseet)

Updated: 2027-01-02

> Index for this project. Paths are relative to this folder unless they start with `../../`.

## Now
- **main:** Android app in `android/` and web/PWA prototype in `prototype/`. Settings → Animations offers five hold-to-record looks; jelly shimmer is the default. Recording also ripples the outer mint arc.
- **Phone:** `Downloads\Nseet-0.1.0-debug.apk` and the Wi-Fi portal (port 8790) still have the 2026-12-31 build.
- **Glass:** `design/glass-intensity` (38/38 tests passed) is on emulator `nseet35`, **not merged**. Do not merge, restage or restart the portal until Morad decides.

## Open decisions
- **Glass branch:** Merge it? Which tick: woody (current default), soft or glassy? Keep the Start two-knock? Keep soft glows or add a faint grid? Keep the Knob sound setting or use one fixed tick?
- Which of the five record animations to keep.
- Whether the 2026-12-31 build worked on his phone (voice notes, auto-numbering, countdown ring, alarm playback), and when to restage the APK and restart the portal.
- Which Settings defaults to keep after user testing.

## Open work
- Glass checks: API 26 emulator look, audio on a phone speaker, and ringer silent/vibrate and spoken-mode gating on a device. Optional later: diagonal specular sweep respecting Reduce motion.
- CameraX in-app recorder (≤10 s), release keystore and store listing, full-screen-intent/exact-alarm behaviour on Android 14–15.
- Try the PWA on a phone in Chrome; caregiver notifications.

## Constraints
- Kotlin programmatic Views, zero AndroidX, minSdk 26. Arabic/English RTL with matching strings; Western digits only.
- Generate strings from `prototype/src/i18n.js` with `tools/gen-android-strings.mjs`; never hand-edit generated `strings.xml`.
- All options remain user-configurable in Settings for v1. Feedback is gated by `feedbackMode`, and tap vibration also by `vibrateOnTap`.

## Pointers
- **Full history through 2027-01-01:** [archive/2027-01-02-nseet-state-history.md](archive/2027-01-02-nseet-state-history.md) — original Now, Open threads and Decisions, unchanged. Search it for older constraints, commands and paths.
- Entry and routing: [CONTEXT.md](CONTEXT.md). Verify: `powershell -ExecutionPolicy Bypass -File projects\senior-citizen-reminder\tools\verify.ps1`. Deploy to emulator: `tools/nseet-deploy.ps1`.
- PWA: `cd prototype && npm start` → http://localhost:8787. Phone: `../../tools/prepare-phone-apk.ps1`, then restart the portal.
- Glass details: `git show origin/design/glass-intensity:handover/ACTIVE.md`; comparisons in `../../design_assets/nseet-glass-v2/` on that branch.
- Weekly maintenance (Mondays 09:00, `aut_2c9daacb5001ZJcljc86q61ri2`): [maintenance-loop](../../skills/maintenance-loop/SKILL.md); reports in `../../handover/archive/YYYY-MM-DD-weekly-maintenance.md`.

## Decisions
<!-- Append new dated bullets at the end of this file, e.g. "- YYYY-MM-DD — ...". Weekly maintenance appends here too. Keep this section last. Archive older bullets into a new dated archive file if this file grows. -->
