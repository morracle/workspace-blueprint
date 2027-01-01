---
title: "ICM alignment of workspace-blueprint"
status: archived
created: 2027-01-01
updated: 2027-01-01
tool: "Grok Bot"
---

# Handover — ICM alignment of workspace-blueprint

> Written by Grok Bot on 2027-01-01 after applying the five ICM alignment changes Morad approved. Previous handover: `handover/archive/2027-01-01-nseet-android-animation-picker-and-design-assets-wrap-2027-01-01.md`. Backup taken before any change: `C:\Users\Morad\Documents\Default Project\backups\workspace-blueprint-pre-icm-2027-01-01.zip` (2,596,825 B, excludes build/build_old/.gradle/node_modules/shots).

## Where things stand
- The workspace now follows Jake Van Clief's ICM more closely: each project has one point of contact, each production stage has a contract, state has one home per kind, and `CLAUDE.md` is a short routing map.
- `node tools/doctor.mjs`: 90 checks passed, 0 warnings, 0 errors (was 46 checks before the new ICM checks).
- Nseet is unchanged by this session. The 06:07 build (`projects/senior-citizen-reminder/android/app/build/outputs/apk/debug/app-debug.apk`, 1,382,343 B) is still not restaged: `C:\Users\Morad\Downloads\Nseet-0.1.0-debug.apk` is still the 2026-12-31 build (1,058,489 B). Port 8790 is still listening (PID 8284) and serves the old staged APK.

## What changed this session
- Git initialised and pushed to GitHub `morracle/workspace-blueprint` (`.gitignore` rewritten); daily Drive zip backup set up; workspace registered as an Obsidian vault.
- Created `projects/robotics/CONTEXT.md` and `projects/senior-citizen-reminder/CONTEXT.md` (project entry: identity, folder map, routing table, state and skills locations).
- Created `projects/robotics/STATE.md` and `projects/senior-citizen-reminder/STATE.md` with the per-project Now notes, table rows, open threads and decisions moved unchanged from `projects/STATE.md`.
- Created `projects/robotics/skills/README.md` and `projects/senior-citizen-reminder/skills/README.md`.
- Rewrote `projects/STATE.md` as a short index (17,531 B -> 2,957 B) with the state split, Now lines, a table linking each project's entry and state, and the workspace-level decisions.
- Edited `projects/CONTEXT.md` to route to the project entries and describe the new project layout and state split.
- Created stage contracts `production/briefs/CONTEXT.md`, `production/specs/CONTEXT.md`, `production/builds/CONTEXT.md`, `production/outputs/CONTEXT.md`; edited `production/CONTEXT.md` to link them.
- Created `_shared/operating-rules.md` with the operating rules moved out of `CLAUDE.md`, plus ICM structure rules.
- Edited `CLAUDE.md` (107 -> 88 lines): rules replaced by a link, folder map now includes `senior-citizen-reminder/`, `design_assets/`, `_shared/` and `archive/workspace-backup.zip`, production rows point at stage contracts, project rows point at project entries, new row for `icm-folder-structure`.
- Edited `AGENTS.md` (points to the rules file) and `README.md` (map/room layers, both projects, `_shared/`, per-project STATE.md).
- Edited `skills/README.md`: lists all 8 skills (the 7 existing plus `icm-folder-structure`).
- Created `skills/icm-folder-structure/SKILL.md`.
- Edited `skills/maintenance-loop/SKILL.md`: unattended runs now append to `projects/<project>/STATE.md` instead of `projects/STATE.md`.
- Edited `tools/doctor.mjs`: added ICM structure checks.
- Moved `workspace-backup.zip` from the root to `archive/workspace-backup.zip`.
- `handover/ACTIVE.md`: this note (previous one archived by `tools/handover.mjs`).

## In flight
- Nseet: the user has not yet reviewed the five record animations; none chosen or removed.
- Nseet: physical-phone test of the 2026-12-31 voice-note build is still unconfirmed.
- Nseet: the 06:07 APK is not restaged and the portal still serves the old APK. Build/test gate status for the 06:07 build: Unknown - run `verify.ps1` before restaging.
- The scheduled weekly maintenance automation prompt may still say to append to `projects/STATE.md`; only the skill text was updated.

## Next step
1. Ask the user which of the five record animations to keep after trying them on the emulator (or phone). Remove or hide the rejected ones.
2. Ask whether the 2026-12-31 build worked on the real phone (voice note record/playback, alarm playback).
3. Run the gate: `powershell -ExecutionPolicy Bypass -File projects\senior-citizen-reminder\tools\verify.ps1` and `node tools/doctor.mjs`.
4. Restage the 06:07 APK for the phone with `tools/prepare-phone-apk.ps1`, then restart the portal (it snapshots APK size at startup).
5. Continue collecting liquid-glass references into `design_assets/` as the user shares them.

## Read these first
1. `CLAUDE.md` (map and routing table)
2. `_shared/operating-rules.md`
3. `projects/STATE.md` (index and state split)
4. `projects/senior-citizen-reminder/CONTEXT.md` and `projects/senior-citizen-reminder/STATE.md`
5. `handover/archive/2027-01-01-nseet-android-animation-picker-and-design-assets-wrap-2027-01-01.md` (Nseet details and gotchas)
6. `skills/icm-folder-structure/SKILL.md`

## Decisions and why
- Project entry file is `CONTEXT.md`, matching the workspace's existing CONTEXT.md convention; project `README.md` stays the descriptive doc.
- Operating rules moved to `_shared/operating-rules.md` (workspace-wide factory material) rather than `production/standards/`, which is production-specific.
- `workspace-backup.zip` moved to `archive/` instead of only being mapped.
- Decision log split by owner: project decisions live in each project's `STATE.md`; workspace-level decisions stay in `projects/STATE.md`. Every original line still exists (verified).
- Production stage folders were not renamed to `01_`...`; order is carried by names and gates.
- `CLAUDE.md` stays the canonical map and `AGENTS.md` the pointer, as before.
- Backup split (approved 2027-01-01): GitHub `morracle/workspace-blueprint` (private) is the live repo and history; Google Drive folder `workspace-blueprint-backups` gets a daily dated zip at ~22:00 (Grok Bot routine); Obsidian only opens this folder as a vault. Never live-sync this folder with more than one tool. See `_shared/operating-rules.md` "Backup and sync".
- Carried from before: default record animation stays jelly; zero AndroidX; mic is hold-to-record voice note only; the app is Nseet (user sometimes says "NCT").

## Gotchas / dead ends
- Inline PowerShell mangles `$`, quotes and Arabic; write files with Node (UTF-8, no BOM).
- `projects/STATE.md` is CRLF; the project STATE.md files are LF.
- Workspace is under git (branch `main`, remote `origin` = https://github.com/morracle/workspace-blueprint.git). Commit and push after each session. Builds, APKs, `tools/shots/`, zips and `.env*` are gitignored. Pre-ICM rollback zip: `..\backups\workspace-blueprint-pre-icm-2027-01-01.zip`.
- Never hand-edit `strings.xml`; edit `i18n.js` and run `node tools/gen-android-strings.mjs`.
- After every APK rebuild: `tools/prepare-phone-apk.ps1`, then restart the portal. Stop: `Get-NetTCPConnection -LocalPort 8790 -State Listen | % { Stop-Process -Id $_.OwningProcess -Force }`; start from `workspace-blueprint`: `node tools/apk-portal.mjs 8790`.
- `{placeholder}` strings become `%1$s` - pass `.toString()`, never an Int.

## Open questions for the user
- Which of the five record animations should stay?
- Did the 2026-12-31 build work on the real phone (voice note record/playback, alarm playback)?
- Should the new build be restaged to `Downloads` and the portal restarted now or after picking animations?
