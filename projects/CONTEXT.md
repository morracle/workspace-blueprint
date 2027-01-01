# Projects — Context

**Job:** hands-on project work — hardware, software, experiments, learning builds —
one folder per project. Unlike `production/` (which runs brief → spec → build → output
for client-style deliverables), projects here are exploratory and can be worked on
directly without a brief or spec.

## Load rules

| Task | Read | Skills |
|---|---|---|
| Start or resume a project | this file, `projects/STATE.md` (index), `projects/<project>/CONTEXT.md` (project entry) | — |
| Work on a specific project | `projects/<project>/CONTEXT.md`, then only the files its routing table names | — |
| Add a new project | this file, `projects/STATE.md` | — |
| Set up or restructure a project folder | this file, the project `CONTEXT.md` | icm-folder-structure |

**Skip:** `writing-room/`, `community/`, `production/` unless the project asks for
a piece of writing or a packaged output. Nseet UI/UX references live in
`design_assets/`; load that folder only when collecting or applying a visual
reference.

## How a project is organized

```
projects/
  CONTEXT.md  STATE.md
  <project>/              lowercase kebab-case name, e.g. robotics/
    CONTEXT.md            the project's one point of contact: identity, map, routing,
                          where its state and skills live
    STATE.md              the project's durable memory (Now, status, open threads, decisions)
    skills/               skills used only by this project (shared ones stay in root skills/)
    README.md             what it is, status, how to run/use it, next steps
    RESEARCH.md           findings and sources (when the project needed research)
    controller/ ...       code and assets live next to the README
```

Keep each project self-contained: its `CONTEXT.md` and README should be enough for a new agent or a
future you to pick it up without reading the whole workspace.

## Process

1. Create `projects/<name>/CONTEXT.md` (entry), `README.md` with the goal, status and next step, `STATE.md`, and `skills/README.md`.
2. Add a row to the table in `projects/STATE.md`.
3. Do the work; record sources for factual claims in `RESEARCH.md` or the README.
4. Update `projects/<name>/STATE.md` (and `Updated:`) when you finish a session, and keep that project's row in the `projects/STATE.md` index current.
5. If the project is risky (flashing firmware, mains power, batteries), write the
   safety notes in its README before anyone runs it.

## Naming

- Project folder: `projects/<kebab-case>/`
- Entry doc: `projects/<name>/CONTEXT.md` (one point of contact per project)
- Everything inside a project folder is free-form.

## Frontmatter

Project markdown artifacts use the workspace standard:

```yaml
---
title: "..."
status: draft        # draft | review | approved | final | archived
created: YYYY-MM-DD
updated: YYYY-MM-DD
tags: []
---
```

## Where state lives

- Each project's durable memory is `projects/<project>/STATE.md`.
- `projects/STATE.md` is a short index: a Now line and one row per project, linking to each project's entry and state.
- `handover/ACTIVE.md` is the bridge to the next session, not long-term memory.
