# Workspace Blueprint

A three-layer folder system for working with AI agents (Claude Code, or any agent
that can read files). It replaces one giant chat with a mapped workspace: a small
always-loaded map, per-workspace context files, and plain folders holding the work.

Rebuilt from Jake Van Clief's video
["Stop Building AI Agents. Use This Folder System Instead."](https://www.youtube.com/watch?v=MkN-ss2Nl10)
(23 min, Mar 10, 2026) and extended with a few things the original leaves to
discipline.

> **Provenance:** the video's template files are handed out through the author's
> paid community, so this is a reconstruction from the walkthrough — same ideas,
> our own wording and contents. Names and starter text are placeholders to replace.

## Quick start

```bash
cd workspace-blueprint

# 1. See the map the agent reads first
cat CLAUDE.md

# 2. Check the workspace is healthy (no install needed, Node 18+)
node tools/doctor.mjs

# 3. Create a new artifact with the right name, frontmatter and template
node tools/new.mjs blog "Why folders beat agents"
node tools/new.mjs social linkedin "Folders are the agent"
node tools/new.mjs brief folder-demo

# 4. (optional) publish a reviewed draft: published/ + archived draft + social note
node tools/publish.mjs why-folders-beat-agents

# 5. (optional) hand off to another AI at the end of a session
node tools/handover.mjs new --tool "Claude Code" --title "My project"

# 6. (optional) npm shortcuts
npm run doctor
npm run new -- blog "Why folders beat agents"
npm run publish -- why-folders-beat-agents
```

To use it: open this folder in Claude Code (or your agent of choice) and start
with a normal request. The agent reads `CLAUDE.md`, follows the routing table to
the right room, and loads only what that task needs.

Before real work, replace the starter content in:

- `writing-room/context/voice.md` and `context/style.md` — your voice and style
- `production/standards/tech-standards.md`, `design-system.md`, `components.md` — your stack and visuals
- the sample `folder-demo` and `api-design` artifacts — delete them once you've seen the format

## How it is organized

| Layer | What | Where | When it loads |
|---|---|---|---|
| 1 — Map | Folder map, naming conventions, routing table; links to the operating rules in `_shared/operating-rules.md` | `CLAUDE.md` | Interactive sessions |
| 2 — Room | Purpose, load rules, process, skills; live focus and decisions. Projects (`projects/<project>/CONTEXT.md`) and production stages (`production/<stage>/CONTEXT.md`) have their own contracts | `<workspace>/CONTEXT.md`, `STATE.md` | When working in that workspace / resuming |
| 3 — Work | The actual artifacts and assets | `writing-room/`, `production/`, `community/`, `projects/`, `inbox/`, `design_assets/`, `archive/` | Only the files the task needs |

Three workspaces, as in the video:

- **`writing-room/`** — the script lab: topic → angle → draft → humanizer → review.
- **`production/`** — the pipeline: brief → spec → build → output, with shared standards.
- **`community/`** — the distribution hub: newsletters, social, events, docs.

Added beyond the video:

- **`projects/`** — hands-on builds and experiments, one self-contained folder per project (`projects/robotics/`, a WowWee MiP controller and firmware research, and `projects/senior-citizen-reminder/`, the Nseet reminder app). Each project has one point of contact, `projects/<project>/CONTEXT.md`, plus its own `STATE.md` and `skills/`. See `projects/CONTEXT.md`.

Shared folders: `_shared/` (operating rules), `skills/` (local procedures loaded on demand, including `icm-folder-structure`), `handover/`
(session handover between AIs), `inbox/` (unfiled captures), `design_assets/`
(Nseet UI/UX references), `archive/` (retired work), `tools/` (validation,
scaffolding, publishing and handover). `AGENTS.md` is a tiny entry point for
non-Claude agents that points them at `CLAUDE.md`.

## Reconstructed from the video

- The three-layer model: map (`CLAUDE.md`) → rooms (per-workspace context) → work files.
- The three example workspaces: writing room, production, community.
- Production's four-stage pipeline (brief → spec → build → output) and its standards docs.
- The routing table: task → read these files, skip those, use these skills.
- Naming conventions stored in the map so files are found by name, no database needed.
- Skills wired in at the point of need, including `humanizer` and `doc-coauthoring`.
- The core stance: the folder is the app; plain markdown and English routing, no framework.

## What was added or improved

| Addition | Why it improves on the video |
|---|---|
| `workspace.json` + `tools/doctor.mjs` | Conventions become enforceable. Checks required files, filenames against per-folder patterns, frontmatter keys/statuses/dates, skill metadata, and that every skill in the routing table exists. |
| `tools/new.mjs` | Removes naming ambiguity: one command creates a correctly named, dated, frontmatter-tagged file with a task-appropriate template. |
| `tools/publish.mjs` | Publish handoff in one command: writes `writing-room/published/<slug>.md` (status `published`), archives the draft under `archive/<YYYY-MM>/...` (status `archived`), and scaffolds the matching social note in `community/social/`. Auto-picks the latest revision and refuses to overwrite an existing published piece. |
| `skills/inbox-triage` | A real triage procedure for `inbox/`: classify each capture, propose destinations as a table, scaffold approved items with `new.mjs`, and delete only on approval. |
| YAML frontmatter on every artifact | `title`, `status`, `created`, `updated` (+ optional `tags`, `skills`) let an agent filter by status or date before reading whole files. |
| `STATE.md` in every workspace | Working memory the video's static context files lack: current focus, open threads, calendar/pipeline table, dated decisions. Read on resume, updated on finish. Since 2027-01-01 each project under `projects/` has its own `STATE.md`, and `projects/STATE.md` is an index. `doctor` flags a missing/invalid `Updated:` line and warns when the date is older than `stateStaleAfterDays` (default 30) or in the future. |
| `inbox/` and `archive/` | Separates capture from filing and keeps active folders clean; archive keeps original relative paths for provenance. |
| Explicit operating rules in `CLAUDE.md` | Write boundaries: never edit `final`/`published` or `archive/` without being asked, ask before moving/deleting, secrets never live here. |
| Skills with real bodies in `skills/` | Local `humanizer` and `doc-coauthoring` are written out as usable procedures, not just named; the routing table and doctor keep references honest. |
| `production/outputs` verification table | Makes "done" checkable: each acceptance criterion gets a result and evidence. |
| `handover/` + `skills/handover/` + `tools/handover.mjs` | Cross-AI session continuity: one plain-markdown active handover plus an archive; the next interactive session reads it first, verifies against disk, and continues from "Next step" — whichever AI wrote it. |
| `AGENTS.md` | Entry point for non-Claude agents (Codex, Gemini CLI, Cursor, ...); points to `CLAUDE.md` and the handover instead of duplicating the map. |

## Handover between AIs

The `handover/` folder and the `handover` skill solve the "new chat, no memory"
problem, and they don't depend on any one vendor:

1. **End of session:** update the workspace `STATE.md`, then run
   `node tools/handover.mjs new --tool "Claude Code" --title "Project name"`.
   Any existing `handover/ACTIVE.md` is archived to
   `handover/archive/YYYY-MM-DD-<slug>.md` with status `archived`, and a fresh
   skeleton is written.
2. **Fill in `handover/ACTIVE.md`:** where things stand, what changed, what's in
   flight, the next step, "read these first" (max 8 paths), decisions, gotchas /
   dead ends, open questions. Keep it under ~120 lines.
3. **Next AI starts:** `AGENTS.md` (or `CLAUDE.md` for Claude) tells it to read
   `handover/ACTIVE.md` first, open only the listed files, verify one thing against
   disk, and continue from "Next step". Repeating jobs and routines instead load
   only their own instructions and state file (`_shared/bots/token-efficiency.md`).

`doctor` checks the active handover's frontmatter and required sections, plus the
archive naming and frontmatter.

## Adapting it to your work

The video's own advice: this is a fake example with fake content, so reshape it.

| If you are a… | writing-room becomes | production becomes | community becomes |
|---|---|---|---|
| Content creator | script lab | edit bay | distribution hub |
| Developer | design & docs | engineering | releases / devrel |
| Freelancer | proposals & intake | client delivery | client comms & case studies |

To rename or add a workspace: create the folder with `CONTEXT.md` and `STATE.md`,
add it to `workspace.json` (workspace entry + any naming rules), update the folder
map and routing table in `CLAUDE.md`, then run `node tools/doctor.mjs`.

## Commands

| Command | What it does |
|---|---|
| `node tools/doctor.mjs` | Validate structure, naming, frontmatter, skills, routing table. Exit code 1 on errors. |
| `node tools/new.mjs blog "Title"` | New draft: `writing-room/drafts/<slug>--draft.md` |
| `node tools/publish.mjs <slug> [--platform linkedin] [--date YYYY-MM-DD] [--from <draft>] [--title "..."]` | Publish handoff: latest revision (or `--draft.md`) → `writing-room/published/<slug>.md`, draft → `archive/<YYYY-MM>/writing-room/drafts/`, social note → `community/social/<date>-<platform>-<slug>.md` |
| `node tools/new.mjs newsletter "Title" [--date YYYY-MM-DD]` | `community/newsletters/YYYY-MM-<slug>.md` |
| `node tools/new.mjs social <platform> "Title" [--date ...]` | `community/social/YYYY-MM-DD-<platform>-<slug>.md` |
| `node tools/new.mjs event "Title"` | `community/events/YYYY-MM-DD-<slug>.md` |
| `node tools/new.mjs doc "Title"` | `community/docs/<slug>.md` |
| `node tools/new.mjs brief\|spec\|output <slug>` | `production/{briefs,specs,outputs}/<slug>.{brief,spec,out}.md` |
| `node tools/handover.mjs new --tool "<name>" [--title "..."] [--model "..."]` | Archive the old `handover/ACTIVE.md` and scaffold a fresh one |
| `node tools/new.mjs --help` / `node tools/publish.mjs --help` / `node tools/handover.mjs --help` | Full usage |

## Limitations and next steps

- The tools use only Node's built-in modules and have been run on Node 26 (Windows).
  The template has not been run inside a live Claude Code session from here — that
  is still the next real test.
- Voice, style, design tokens and tech standards are starters on purpose. The system
  only pays off once those describe *your* preferences; replace them before real
  work. (`doctor` will not fill these in for you.)
- Every skill in the routing table now ships with a body in `skills/`; nothing is
  assumed to come from the agent's own library. If your agent provides its own
  skills, declare them in `externalSkills` in `workspace.json` to route to them.
- `publish.mjs` archives the draft it publishes instead of deleting it, and refuses
  to overwrite an existing file. To revise a live piece later, edit the published
  file directly or restore the archived draft first.
- `doctor`'s freshness check only reads the `Updated:` date in `STATE.md`; it cannot
  tell whether the state described there is still accurate.
