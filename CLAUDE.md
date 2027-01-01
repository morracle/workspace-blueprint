# Workspace Blueprint — Agent Map

Read this file first. It is the **only** file loaded automatically. Everything else is pulled in on demand through the routing table below. Keep it short.

## The three layers

1. **Layer 1 — Map (this file).** Always on. Layout, naming, routing.
2. **Layer 2 — Room context.** Each workspace has a `CONTEXT.md` (purpose, process, what to load / skip) and a `STATE.md`. Each project under `projects/` and each production stage has its own `CONTEXT.md` contract. Read the `CONTEXT.md` for where you are working before you start.
3. **Layer 3 — The work.** The actual files in folders. Load only what the task needs.

**Operating rules:** [_shared/operating-rules.md](_shared/operating-rules.md). Read them at the start of an interactive session, along with your own job card in [_shared/bots/](_shared/bots/README.md) and [_shared/bots/permissions.md](_shared/bots/permissions.md). In short: route before you read, load the smallest set of files, ask before deleting or moving work, keep secrets out, and run `node tools/doctor.mjs` after structural changes.

**Token efficiency:** Every bot reads [_shared/bots/token-efficiency.md](_shared/bots/token-efficiency.md). Repeating jobs and routines start fresh with only their instructions and state file, as described there, and skip the global handover.

**Where state lives:** loop runs: `_shared/bots/state/<job>.md`; a project's `STATE.md` is its durable memory; production stage outputs and frontmatter show pipeline status; `handover/ACTIVE.md` is the session bridge. `projects/STATE.md` is an index.

## Folder map

```
CLAUDE.md                 <- Layer 1 map (this file)
AGENTS.md                 <- entry point for non-Claude agents (points here)
README.md                 <- human overview
workspace.json            <- manifest used by tools/doctor.mjs
_shared/                  <- operating-rules.md (rules moved out of this map), bots/ (job cards)
handover/                 <- ACTIVE.md + archive/ (session handover between AIs)
inbox/                    <- unfiled captures (drop zone, no naming rule)
design_assets/            <- Nseet UI/UX references (drop zone, no naming rule)
writing-room/             <- turn topics into on-voice pieces
  CONTEXT.md  STATE.md
  context/voice.md  context/style.md
  drafts/  published/
production/               <- brief -> spec -> build -> output
  CONTEXT.md  STATE.md
  briefs/  specs/  builds/  outputs/   (each has a CONTEXT.md stage contract)
  standards/tech-standards.md  design-system.md  components.md
community/                <- distribution hub
  CONTEXT.md  STATE.md
  newsletters/  social/  events/  docs/
projects/                 <- hands-on builds and experiments, one folder per project
  CONTEXT.md  STATE.md    <- STATE.md is an index; each project has its own
  robotics/               <- WowWee MiP research + Windows BLE controller
    CONTEXT.md (entry)  STATE.md  skills/  README.md  RESEARCH.md  controller/
  senior-citizen-reminder/ <- Nseet reminder app (web prototype + native Android)
    CONTEXT.md (entry)  STATE.md  skills/  README.md  android/  prototype/  tools/
skills/                   <- shared skills, loaded on demand (see skills/README.md)
archive/                  <- retired files, original paths kept; workspace-backup.zip
tools/                    <- doctor.mjs (validate), new.mjs (scaffold), publish.mjs (publish handoff), handover.mjs (session handover)
```

## Naming conventions

| Folder | Pattern | Example |
|---|---|---|
| `writing-room/drafts/` | `<slug>--draft.md`, revisions `<slug>--v2.md` | `api-design--draft.md` |
| `writing-room/published/` | `<slug>.md` | `api-design.md` |
| `production/briefs/` | `<slug>.brief.md` | `folder-demo.brief.md` |
| `production/specs/` | `<slug>.spec.md` | `folder-demo.spec.md` |
| `production/outputs/` | `<slug>.out.md` | `folder-demo.out.md` |
| `community/newsletters/` | `YYYY-MM-<slug>.md` | `2026-03-launch-week.md` |
| `community/social/` | `YYYY-MM-DD-<platform>-<slug>.md` | `2026-03-12-linkedin-folders.md` |
| `community/events/` | `YYYY-MM-DD-<slug>.md` | `2026-04-08-live-q-and-a.md` |
| `community/docs/` | `<slug>.md` | `community-guidelines.md` |
| `handover/archive/` | `YYYY-MM-DD-<slug>.md` | `2026-12-28-session-handover.md` |

No naming rule (free-form): `inbox/`, `design_assets/`, `archive/`, `skills/`, `tools/`, and all
`CONTEXT.md`, `STATE.md`, and docs inside `context/` or `standards/`.
Fixed names: `handover/ACTIVE.md` (current handover) and `handover/README.md`.
`slug` means lowercase kebab-case: `[a-z0-9]+(-[a-z0-9]+)*`.

## Routing table

| Task | Workspace | Read first | Read only if needed | Skip | Skills | Write to |
|---|---|---|---|---|---|---|
| Write or revise a blog post / essay | writing-room | writing-room/CONTEXT.md, writing-room/STATE.md, writing-room/context/voice.md, writing-room/context/style.md | the existing draft for that slug | production/, community/, skills/ | humanizer, doc-coauthoring, writing-fragments, writing-shape, writing-beats, wait-what | writing-room/drafts/ |
| Publish a finished piece | writing-room -> community | writing-room/CONTEXT.md, the draft being published | community/CONTEXT.md | production/ | - | writing-room/published/, then community/social/ (run `node tools/publish.mjs <slug>`) |
| Plan or write a newsletter | community | community/CONTEXT.md, community/STATE.md | writing-room/context/voice.md | production/, writing-room/drafts/ | humanizer | community/newsletters/ |
| Draft a social post or event | community | community/CONTEXT.md, community/STATE.md | writing-room/context/voice.md | production/ | humanizer | community/social/ or community/events/ |
| Scope a demo, animation or tool (brief) | production | production/briefs/CONTEXT.md, production/STATE.md, production/standards/tech-standards.md | production/standards/design-system.md | writing-room/, community/ | skill2env | production/briefs/ |
| Turn a brief into a spec | production | production/specs/CONTEXT.md, the brief, production/standards/tech-standards.md, production/standards/design-system.md, production/standards/components.md | production/builds/ | writing-room/, community/ | to-spec | production/specs/ |
| Build from an approved spec | production | production/builds/CONTEXT.md, the spec, production/STATE.md | production/standards/, one skill at a time | writing-room/, community/ | implement, modern-web-guidance | production/builds/<slug>/ |
| Package and verify an output | production | production/outputs/CONTEXT.md, the spec, production/STATE.md | production/standards/ | writing-room/, community/ | - | production/outputs/ |
| Start, resume or add a hands-on project (robotics, Nseet, hardware, experiments) | projects | projects/CONTEXT.md, projects/STATE.md (index), projects/<project>/CONTEXT.md (project entry) | projects/<project>/STATE.md, README.md, `RESEARCH.md`, or only the code/docs the entry points to | writing-room/, community/, production/ | - | projects/<project>/ |
| Capture a stray idea or link | inbox | inbox/README.md | - | every workspace | - | inbox/ |
| Triage the inbox | inbox | inbox/README.md | the inbox items | every workspace | inbox-triage | inbox/ → destination folders |
| Collect or consult Nseet UI/UX design references | design_assets | design_assets/README.md | projects/senior-citizen-reminder/README.md | writing-room/, community/, production/ | apply-design-system, design-extractor, useanimations, minimal-gallery, modern-web-guidance | design_assets/ |
| Resume work from a previous AI session | handover | handover/ACTIVE.md (if present), then the files it lists under "Read these first" | the named workspace's STATE.md | every workspace not named in the handover | - | - |
| End a session, switch AI, or context nearly full | handover | handover/README.md, handover/ACTIVE.md (if present), the active workspace's STATE.md | - | unrelated workspaces | handover | handover/ACTIVE.md and handover/archive/ |
| Resume or create a segmented/resumable download (large files, Android system images) | projects | projects/CONTEXT.md, projects/<project>/CONTEXT.md | projects/<project>/STATE.md | every workspace not named | emulator-download | projects/<project>/ |
| Maintenance / bug-finding / QA-hardening loop on any code project; "find and fix bugs" autonomously; pre-handover quality pass | projects, production | projects/<project>/CONTEXT.md, projects/<project>/STATE.md, the project README + its verify/test command | the active handover ACTIVE.md | writing-room/, community/ unless that is the target | maintenance-loop | projects/<project>/ or production/builds/<slug>/ |
| Set up, restructure or audit a folder structure; decide where a file, note or skill goes | projects, production, writing-room, community | skills/icm-folder-structure/SKILL.md, the CONTEXT.md of the folder in question | _shared/operating-rules.md | unrelated workspaces | icm-folder-structure | the folder the skill names |
| Stress-test an idea or plan a large, uncertain effort | projects, production | the current project or stage CONTEXT.md | _shared/operating-rules.md | unrelated workspaces | wayfinder, grill-with-docs, grilling, domain-modeling, to-questionnaire | the current project or production stage |
| Split a spec into tickets or triage incoming bugs and feature requests | projects, production | the spec, the current project or stage CONTEXT.md | _shared/operating-rules.md | unrelated workspaces | to-tickets, triage | the current project or its issue tracker |
| Develop test-first or implement a whole ticketed spec | projects, production | the spec, the current project or stage CONTEXT.md | production/standards/tech-standards.md | unrelated workspaces | tdd, implement-spec | the current project or production/builds/<slug>/ |
| Design modules, improve architecture, draw diagrams or build a throwaway prototype | projects, production, design_assets | the current project or stage CONTEXT.md | production/standards/design-system.md | unrelated workspaces | codebase-design, improve-codebase-architecture, prototype, diagram-design | the current project or a prototype branch |
| Diagnose a hard bug | projects, production | the current project CONTEXT.md, the project README + its verify/test command | the active handover ACTIVE.md | unrelated workspaces | diagnosing-bugs | the current project or production/builds/<slug>/ |
| Review changes, write a pull request or set up git safety hooks | projects, production | the diff, the originating spec | production/standards/tech-standards.md | unrelated workspaces | code-review, pr, git-guardrails | the current project or production/builds/<slug>/ |
| Research a topic, teach it, or write library documentation | projects, production, writing-room | the current project or workspace CONTEXT.md | _shared/operating-rules.md | unrelated workspaces | research, teach, perfect-docs | the current project or workspace |
| Improve agent instructions, design automated workflows or run a combo command | projects, production, writing-room, community | skills/README.md, the current project or workspace CONTEXT.md | _shared/operating-rules.md | unrelated workspaces | retro, writing-for-agents, loop-me, software-factory, wizard, combo-commands, mattpocock-skills | the files named by the skill |
