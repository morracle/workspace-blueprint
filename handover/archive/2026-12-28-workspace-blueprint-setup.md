---
title: "Workspace Blueprint setup"
status: archived
created: 2026-12-28
updated: 2026-12-28
tool: "OpenCode"
model: "DeepSeek V4.1 Flash"
---

# Handover — Workspace Blueprint setup

> Written by OpenCode (DeepSeek V4.1 Flash) on 2026-12-28. Next agent: read this before anything else, then open only the files under "Read these first".

## Where things stand
A three-layer folder workspace for AI agents is built and validated at `C:\Users\Morad\Documents\Default Project\workspace-blueprint`. It contains three workspaces (`writing-room/`, `production/`, `community/`), local skills, validation/scaffolding tools, and a vendor-neutral handover system. `node tools/doctor.mjs` passes with 25 checks and 0 errors. It is a template: the starter content (voice, style, tech standards, design tokens) is still placeholder and the sample artifacts are fake. The parent folder also holds an unrelated Node script (`index.js`, Ollama API test) that must not be touched.

## What changed this session
- Reconstructed the blueprint from Jake Van Clief's video into `CLAUDE.md` (map + routing table), `workspace.json`, `package.json`, `README.md`, `.gitignore`.
- Created workspaces: `writing-room/` (CONTEXT, STATE, context/voice.md, context/style.md, drafts/api-design--draft.md, published/), `production/` (CONTEXT, STATE, standards/{tech-standards,design-system,components}.md, sample folder-demo brief/spec/output/build), `community/` (CONTEXT, STATE, sample newsletter + social post, events/, docs/).
- Added shared folders: `inbox/`, `archive/`, `skills/` (humanizer, doc-coauthoring, handover), `handover/` (README, archive/, ACTIVE.md), `tools/` (doctor.mjs, new.mjs, handover.mjs).
- Added `AGENTS.md` as entry point for non-Claude agents.
- Scaffolded `writing-room/drafts/your-first-real-post--draft.md` (empty starter) and noted it in `writing-room/STATE.md`.
- Wrote this handover with `node tools/handover.mjs new --tool "OpenCode" --model "DeepSeek V4.1 Flash" --title "Workspace Blueprint setup"`.

## In flight
- Nothing is broken. `node tools/doctor.mjs` → 25 checks passed, 0 warnings, 0 errors (verified after this handover was created; re-run to confirm).
- `writing-room/drafts/your-first-real-post--draft.md` exists but has no content filled in.
- All starter content is placeholder: `writing-room/context/voice.md`, `writing-room/context/style.md`, `production/standards/tech-standards.md`, `design-system.md`, `components.md`.
- Sample artifacts to remove or replace before real use: `writing-room/drafts/api-design--draft.md`, all `folder-demo` files in `production/{briefs,specs,outputs,builds}/`, `community/newsletters/2026-03-launch-week.md`, `community/social/2026-03-12-linkedin-folders.md`.
- No git repository initialized in `workspace-blueprint/` (or the parent folder).

## Next step
1. Ask the user what kind of work the workspace is for (the video's three example roles: content creator, developer, freelancer) and tailor the workspaces accordingly.
2. Personalize `writing-room/context/voice.md` and `writing-room/context/style.md` with the user's real voice and rules; replace `production/standards/*` with their real stack and design tokens.
3. Delete the sample artifacts listed under "In flight" and empty/sample rows in each workspace's `STATE.md`; then run `node tools/doctor.mjs`.
4. Optional: `git init` in `workspace-blueprint/` if the user wants version history.

## Read these first
- `CLAUDE.md`
- `README.md`
- `workspace.json`
- `writing-room/STATE.md`
- `production/STATE.md`
- `community/STATE.md`
- `tools/doctor.mjs`
- `skills/handover/SKILL.md`

## Decisions and why
- Conventions are machine-checked (`workspace.json` + `tools/doctor.mjs`) instead of prose-only, so broken naming/frontmatter/skill references are caught immediately.
- Every artifact carries YAML frontmatter (`title`, `status`, `created`, `updated`) to allow status/date filtering without reading whole files.
- Handover is vendor-neutral plain markdown in `handover/ACTIVE.md`, with archive under `handover/archive/YYYY-MM-DD-<slug>.md`; old handovers are archived by `tools/handover.mjs new`, never edited in place.
- `AGENTS.md` exists only as a pointer to `CLAUDE.md` to avoid two drifting copies of the map.
- `tools/new.mjs` is the only recommended way to create artifacts, so names and templates stay consistent.
- Handover files need sections "Where things stand", "Next step", "Read these first" (enforced by doctor).

## Gotchas / dead ends
- Do not edit the parent project's `index.js` or `.env`; they are unrelated and the workspace rule says secrets never live inside the workspace.
- `production/outputs/folder-demo.out.md` is a placeholder and explicitly says no real build exists yet — it is sample formatting, not a shipped item.
- Doctor treats workspace rows in the routing table as valid if they mention a known workspace or the special targets `inbox` / `handover`; adding a new workspace requires updating both `workspace.json` and `CLAUDE.md`.
- The repo has no package dependencies; tools need Node 18+ (tested on Node 26.7.0, Windows, PowerShell).
- Handover `created`/`updated`/`title`/`tool` frontmatter keys are validated; changing `status` away from `active` makes doctor fail on `ACTIVE.md`.
- Earlier smoke-test files were cleaned up; don't be surprised that `handover/archive/` only has `.gitkeep`.

## Open questions for the user
- Which role should the workspace be tailored for (content creator / developer / freelancer), or a mix?
- Should sample artifacts be deleted now or kept as format references?
- Do you want git initialized in `workspace-blueprint/`?
