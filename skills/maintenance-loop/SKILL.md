---
name: maintenance-loop
description: Autonomous find-and-fix quality loop for any code project. Use after finishing a feature, before handover, or when asked to "run the maintenance/bug loop", "find and fix bugs", "do a QA/hardening pass", or "clean up issues". Establishes a green baseline, runs build/tests, runtime smoke tests and a recurring-bug-class audit, fixes without waiting for the user, adds regression tests, and re-verifies until a full pass is clean.
---

# Maintenance / bug-finding loop

## Principle

Work **autonomously**. The user should not have to prompt for each bug: find it,
fix the root cause, verify, and keep looping. Decide minor issues yourself and
report them. Stop and ask only for:

- destructive or irreversible actions (deleting user data, wiping devices, force-push),
- external side effects (publishing, sending messages, payments, public posts),
- product/UX decisions that change intended behavior,
- missing credentials, hardware, or a device/emulator that cannot be started,
- a fix whose correct behavior is genuinely ambiguous.

Everything else — crashes, wrong output, broken wiring, warnings, dead code,
missing error handling, resource/encoding bugs — is in scope to fix directly.

## The loop

Repeat until a **full pass finds nothing new**, then do one final green run.

### 0. Scope and safety
- Identify the project root, stack, package manager, and its build/test/run commands.
- Read the project's `README` / `CONTEXT.md` / `STATE.md` and, in an interactive session, the active handover. Repeating runs start with only their own instructions and state file, then read the project files needed for the checks.
- Never delete user data; use temp directories; do not commit/push unless the
  project's documented workflow expects it.

### 1. Establish a green baseline
Run the project's deterministic gate before changing anything. If it is red,
fix those failures first.

- Nseet Android: `powershell -ExecutionPolicy Bypass -File projects/senior-citizen-reminder/tools/verify.ps1`
  (runs `testDebugUnitTest` + `assembleDebug`; add `-Lint` for `lintDebug`).
- Workspace health: `node tools/doctor.mjs` from the workspace root.
- Nseet web/PWA prototype: `cd projects/senior-citizen-reminder/prototype && npm test`
  (plus its headless e2e script when present).
- Generic stacks: `npm test && npm run build`, `pytest -q`, `cargo test`,
  `go test ./...`, `dotnet test`, `gradle test build`, `xcodebuild test`, etc.

### 2. Static audit
- Compiler/lint warnings and deprecations; unused imports/variables; dead code.
- `TODO`/`FIXME`/`HACK` and commented-out blocks.
- Empty or swallowed `catch {}` on critical paths; missing error logging.
- Resource leaks (streams/cursors/handlers/receivers), missing `@Suppress`
  justifications, threading violations (main-thread IO/network).
- Dependency/manifest/resource consistency; generated files out of date.

### 3. Runtime smoke test (act like a user)
- Start the app the way a user does; exercise the primary flows and every
  control added or touched.
- Android emulator/device: follow the `emulator-download` skill helpers
  (`wait-boot`, `nseet-deploy`, `nseet-shot`, `nseet-dump`, `nseet-probe`).
  Check `adb logcat` for `FATAL EXCEPTION`, `AndroidRuntime`, and app tags
  (`Nseet`, `NseetFB`, `Voice`, `Camera`, `ShareLog`).
- Web: run the e2e/browser checks; watch the console and network; test RTL and
  narrow widths.
- A feature that builds but crashes on open is the highest-priority bug.

### 4. Bug-class sweep (patterns that already bit this workspace)
- **Android resources**: every `<layer-list>`/`<selector>` `<item>` has an
  `android:drawable` or a child drawable; every `@string`/`@drawable`/`@color`
  exists; regenerate `strings.xml` from `prototype/src/i18n.js`
  (`node tools/gen-android-strings.mjs`) instead of hand-editing generated files.
- **Android View/listener recursion**: a custom `performClick()` that calls
  `super.performClick()` already runs the listener — the listener must not call
  `performClick()` again. Avoid double feedback when a custom control and its
  parent both fire it. Derive visual state from one source of truth.
- **Lifecycle**: unregister receivers/listeners, remove `Handler` callbacks,
  handle permission denials and `ActivityNotFoundException`, persist/restore
  transient UI state.
- **Data/JSON**: guard parsing of old/missing fields; keep Western digits 0–9
  in user-facing output; preserve AR/EN parity and RTL.
- **Files/IO**: explicit UTF-8, close streams, guard file-provider path traversal,
  cap log growth, never log secrets.
- **Windows tooling**: put PowerShell logic in `.ps1` files (inline `$`/`$_`/
  quotes get mangled). PowerShell 5.1 reads BOM-less UTF-8 `.ps1` as CP1252:
  Arabic literals and even an em-dash inside a **string literal** decode to
  smart quotes (`”`) that terminate the string and break parsing. Keep `.ps1`
  files ASCII-only (use `-` not `—`), or save them with a UTF-8 BOM; parse
  XML/JSON with Node when encoding matters.
- **Web/PWA**: console errors, broken links/assets, offline behavior,
  focus/aria, RTL layout.

### 5. Triage and fix
- Order: crash/data-loss/security → core flow broken → wrong result → visual → nit.
- For each bug: reproduce or pinpoint by code path, fix the root cause (not the
  symptom), and add a regression test when the logic is testable (pure Kotlin/JS
  functions, parsers, policies). Android framework/View code is verified by
  build + emulator smoke; extract pure logic to make it unit-testable.
- Keep fixes minimal and consistent with surrounding style. Do not bundle
  unrelated refactors or product changes.

### 6. Re-verify
- Run the targeted test, then the full gate, then re-run the affected runtime
  flow. A fix is not done until the gate is green and the bug cannot recur
  silently (test or explicit smoke note).

### 7. Record
- Append findings and fixes to the project's `STATE.md` and, in an interactive
  session, the active `handover/ACTIVE.md`: symptom, root cause, fix, verification,
  residual risks. Repeating runs put full details in their own report or log and
  append only a short dated bullet to the project's `STATE.md`.
- If a new reusable check/script was added, reference it from the project
  README and (when cross-project) from this skill or the relevant skill.

## Definition of done for a session
- Full verify gate green; no known crash on the smoke path; critical errors are
  logged rather than swallowed; new pure logic has tests; handover lists
  **fixed / remaining / blocked** with the next bug at the top.
- If issues keep coming and context is running low, write the handover with an
  ordered bug list and exact repro/commands so the next session resumes at once.

## Scheduled / unattended runs

The loop runs inside any normal agent session. A recurring unattended job is
configured for this workspace via the automation tool:

- **Name:** `Weekly maintenance loop - Nseet workspace`
- **Automation id:** `aut_2c9daacb5001ZJcljc86q61ri2`
- **Schedule:** cron `0 9 * * 1` — every Monday 09:00, timezone `Africa/Tripoli` (UTC+2); next due shown by `automation.list`.
- **Action:** a fresh `general` subagent each run with a self-contained prompt
  (absolute workspace path, gates, safety limits, reporting). Manage with
  `automation.list / pause / resume / update / delete`.

Unattended runs are constrained: they may make safe code fixes and run
builds/tests, but must **not** publish, push/commit, send messages, delete user
data, `pm clear`/wipe the emulator, or start large downloads. Each run appends
a dated bullet to the project's `projects/<project>/STATE.md` and writes a full report to
`handover/archive/YYYY-MM-DD-weekly-maintenance.md` (the archive naming/frontmatter
rules are enforced by `node tools/doctor.mjs`; the report must include the `tool`
frontmatter key). To change cadence, update the cron (e.g. `0 9 * * 0` Sundays,
`0 9 * * 1-5` weekdays); to stop it, pause or delete the automation.

## Anti-patterns
- Rewriting working code or changing intended product behavior under "bug fixing".
- Suppressing a warning/exception without understanding it.
- Claiming a fix without running the gate or the affected flow.
- Asking the user to decide every minor issue — decide, verify, and report.
