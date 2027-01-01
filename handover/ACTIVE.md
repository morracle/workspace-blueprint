---
title: "Workspace handover — pending Nseet reviews"
status: active
created: 2027-01-02
updated: 2027-01-02
tool: "Grok Bot"
---

# Handover — pending Nseet reviews

> Previous handover, archived in full: `handover/archive/2027-01-01-icm-alignment-of-workspace-blueprint.md` (ICM changes, decisions, backup and rollback locations).

## Where things stand
- The workspace follows ICM (`CLAUDE.md`). Token-efficiency rules for all bots: `_shared/bots/token-efficiency.md`.
- Nseet glass v2 and knob ticks are on `design/glass-intensity` (not merged; 38/38 tests passed). Details: `git show origin/design/glass-intensity:handover/ACTIVE.md`.
- The phone APK `C:\Users\Morad\Downloads\Nseet-0.1.0-debug.apk` has not been restaged since 2026-12-31; port 8790 serves that old APK.

## In flight
- Morad has not reviewed `design/glass-intensity`. Do not merge, restage or restart the portal until he decides.
- Glass branch still to check: API 26 emulator look, audio on a phone speaker, and ringer/vibrate and spoken-mode gating on a device.
- Nseet: five record animations not reviewed; physical-phone test of the 2026-12-31 voice-note build unconfirmed.
- The main 06:07 APK is also unrestaged; its build/test gate status is Unknown — run `verify.ps1` before restaging it.
- The weekly maintenance automation prompt may still say to append to `projects/STATE.md`; only the skill was updated.

## Next step
1. Ask Morad to review the glass branch and answer the questions below. After his decisions, adjust and rerun `powershell -ExecutionPolicy Bypass -File projects\senior-citizen-reminder\tools\verify.ps1` and `node tools/doctor.mjs`; merge only if he approves.
2. Remove or hide rejected animations once Morad picks which to keep.
3. Restage the approved APK with `tools/prepare-phone-apk.ps1`, then restart the portal, only when Morad asks.
4. Continue collecting liquid-glass references into `design_assets/` as the user shares them.

## Read these first
1. `CLAUDE.md`
2. `_shared/operating-rules.md`
3. For Nseet work: `projects/senior-citizen-reminder/CONTEXT.md` and `STATE.md`; for the glass review, `design/glass-intensity`'s handover (above).

## Decisions and why
- ICM decisions: see the archived handover, `_shared/operating-rules.md` and `projects/STATE.md`.
- Glass branch defaults pending review: woody tick; Start plays a two-knock confirm; soft glows (no grid); Knob sound setting kept.
- Nseet: default record animation stays jelly; zero AndroidX; mic is hold-to-record voice note only; the user sometimes calls it "NCT".

## Gotchas / dead ends
- Inline PowerShell mangles `$`, quotes and Arabic; write files with Node (UTF-8, no BOM). Never commit `.obsidian/`.
- Never hand-edit `strings.xml`; edit `i18n.js` and run `node tools/gen-android-strings.mjs`. `{placeholder}` strings become `%1$s` — pass `.toString()`, never an Int.
- After every approved APK rebuild: `tools/prepare-phone-apk.ps1`, then restart the portal (it snapshots APK size at startup). Stop: `Get-NetTCPConnection -LocalPort 8790 -State Listen | % { Stop-Process -Id $_.OwningProcess -Force }`; start from `workspace-blueprint`: `node tools/apk-portal.mjs 8790`.
- Earlier Nseet details: `handover/archive/2027-01-01-nseet-android-animation-picker-and-design-assets-wrap-2027-01-01.md`.

## Open questions for the user
- Glass branch: merge it into main? Which tick: woody, soft or glassy? Keep the Start two-knock? Add the faint grid or keep soft glows? Keep the Knob sound setting or use one fixed tick?
- Which of the five record animations should stay?
- Did the 2026-12-31 build work on the real phone (voice note record/playback, alarm playback)?
- Should the new build be restaged to `Downloads` and the portal restarted now or after review and picking animations?
