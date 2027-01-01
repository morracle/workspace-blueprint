# Senior Citizen Reminder (Nseet) — Project Entry

**What this is:** Nseet (نسيت), a reminder app for senior citizens focused on household safety (stove, microwave, water tap), with a web/PWA prototype and a native Android app.

This file is the project's one point of contact: start here, then load only what the routing table names.

## Where things live

| Path | What it holds |
|---|---|
| [`CONTEXT.md`](CONTEXT.md) | this entry: map, routing, state and skills locations |
| [`README.md`](README.md) | what it is, status, how to run and build, next steps |
| [`STATE.md`](STATE.md) | durable memory: current status, open decisions, constraints, and links to archived history |
| [`RESEARCH.md`](RESEARCH.md) | research findings and sources |
| [`android/`](android/README.md) | native Android app (Kotlin, `com.nseet.app`); see `android/README.md` |
| [`prototype/`](prototype/README.md) | zero-dependency web/PWA prototype; source of the shared strings (`prototype/src/i18n.js`) |
| [`tools/`](tools/README.md) | toolchain, build/verify and screenshot scripts (`verify.ps1` is the gate) |
| [`docs/`](docs/) | visual summary and screenshots |
| [`recordings/`](recordings/), [`videos/`](videos/), [`logs/`](logs/) | captured media and logs |
| [`skills/`](skills/README.md) | skills used only by this project |
| [`../../design_assets/`](../../design_assets/README.md) | Nseet UI/UX references (liquid-glass look) |

## Route by task

| Task | Load | Skip | Skills |
|---|---|---|---|
| Resume work / check status | `STATE.md`; interactive sessions also [`../../handover/ACTIVE.md`](../../handover/ACTIVE.md) | code, `docs/` | - |
| Change the Android app | `STATE.md`, `android/README.md`, the Kotlin files you touch | `prototype/` unless strings change, `docs/` | maintenance-loop |
| Change strings (AR/EN) | `prototype/src/i18n.js`, then run `node tools/gen-android-strings.mjs` | hand-editing `strings.xml` | - |
| Build, test or verify | `tools/README.md`, `tools/verify.ps1` | - | maintenance-loop |
| Work on the web prototype | `prototype/README.md`, `prototype/src/` | `android/` | - |
| Put a build on the phone | `../../tools/prepare-phone-apk.ps1`, `../../tools/apk-portal.mjs` | - | - |
| Emulator or system-image download | `tools/README.md` | - | emulator-download |
| UI/UX look and design references | [`../../design_assets/README.md`](../../design_assets/README.md) | - | - |
| Record progress or a decision | `STATE.md` (and refresh the row in [`../../STATE.md`](../STATE.md)) | - | - |

## State

- Durable memory: [`STATE.md`](STATE.md). Update it (and its `Updated:` line) at the end of a session.
- Index across projects: [`../STATE.md`](../STATE.md) (one row per project; keep it short).
- Session bridge: [`../../handover/ACTIVE.md`](../../handover/ACTIVE.md).

## Skills

- Project-only skills: [`skills/`](skills/README.md).
- Shared skills: [`../../skills/`](../../skills/README.md) (`maintenance-loop`, `emulator-download`, `handover`). Load one only when a route names it.

Up: [`../CONTEXT.md`](../CONTEXT.md) · [`../../CLAUDE.md`](../../CLAUDE.md)
