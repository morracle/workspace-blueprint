# Operating rules

> Moved out of `CLAUDE.md` on 2027-01-01 (ICM alignment) so the map stays a short routing file. The rules below are unchanged. `CLAUDE.md` links here; these rules apply to every agent and every workspace.

- Start of an interactive session: after `CLAUDE.md`, if `handover/ACTIVE.md` exists with `status: active`, read it and follow its "Read these first" list before anything else.
- Repeating jobs and routines: load only the job's own instructions and its state file, as described in [`_shared/bots/token-efficiency.md`](bots/token-efficiency.md). Do not load the global handover; read other files only if the job itself needs them.
- Route before you read. Use the routing table in `CLAUDE.md`; do not scan the whole tree.
- Load the smallest set of files that can do the task. Skip what the row says to skip.
- End of an interactive session / switching AI / context nearly full: use the `handover` skill to write `handover/ACTIVE.md`. Repeating jobs instead update their own state file and append to their own log.
- Code work is never "done" at the first green build: before handover on any software project, run the `maintenance-loop` skill once (verify gate → static audit → runtime smoke → bug-class sweep → fix → re-verify). During a session, when the user asks for a bug/maintenance/QA pass or says "find and fix", run that loop autonomously and only stop for destructive actions, external side effects, product decisions, or missing devices/credentials.
- Loop state and append-only loop logs follow [`_shared/bots/token-efficiency.md`](bots/token-efficiency.md) and need no frontmatter.
- Every other artifact starts with YAML frontmatter: `title`, `status`, `created`,
  `updated`. Optional: `tags`, `skills`.
- Valid statuses: `draft`, `review`, `approved`, `scheduled`, `final`,
  `published`, `archived`.
- New artifacts: use `node tools/new.mjs` so the folder, filename and template
  are right the first time.
- Publish a reviewed draft with `node tools/publish.mjs <slug>`: it writes
  `writing-room/published/`, archives the draft, and scaffolds the `community/social/`
  note. Confirm with the user before publishing.
- Never edit `archive/` or anything with `status: final` or `status: published`
  unless the user explicitly asks.
- Secrets (`.env`, keys, tokens) never live in this workspace. Do not read,
  print or copy them.
- Ask before deleting files or moving work between workspaces.
- If the routing table does not cover a task, ask. If the task will recur, add a row.
- After structural changes, run `node tools/doctor.mjs`.

## Structure rules (ICM)

- One canonical map: `CLAUDE.md`. `AGENTS.md` only points to it.
- Each project under `projects/` has one point of contact: `projects/<project>/CONTEXT.md`, plus its own `STATE.md` and `skills/`.
- Each production stage (`briefs/`, `specs/`, `builds/`, `outputs/`) has a `CONTEXT.md` contract: Inputs, Process, Outputs, Check. Nothing moves to the next stage until the check passes.
- State has one home per kind: a project's `STATE.md` is its durable memory; stage outputs and frontmatter show pipeline status; `handover/ACTIVE.md` is the session bridge. See `projects/STATE.md`.
- Skills live once in the root `skills/` unless they are used by only one project (then `projects/<project>/skills/`). Every skill folder is listed in `skills/README.md`.
- Structure method: `skills/icm-folder-structure/SKILL.md`.

## Backup and sync

GitHub holds the live repository for this workspace and its full change history. Google Drive stores a second, off-site copy as a daily dated zip of the workspace. Obsidian only opens this folder as a vault for reading and editing. Never let two tools live-sync the same folder, and keep secrets out of both the repository and its backups.
