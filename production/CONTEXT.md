# Production — Context

**Job:** turn an approved idea into a shipped artifact through a four-stage pipeline:
**brief → spec → build → output**. Every stage has one artifact in its own folder and its own `CONTEXT.md` contract (Inputs, Process, Outputs, Check):

| Stage | Contract |
|---|---|
| Brief | [briefs/CONTEXT.md](briefs/CONTEXT.md) |
| Spec | [specs/CONTEXT.md](specs/CONTEXT.md) |
| Build | [builds/CONTEXT.md](builds/CONTEXT.md) |
| Output | [outputs/CONTEXT.md](outputs/CONTEXT.md) |

Read the stage contract before working in that stage. A stage is done when its output exists and its check passed; that is where pipeline status lives.

## Load rules

| Stage | Read | Skills |
|---|---|---|
| Brief | `standards/tech-standards.md`, `STATE.md` | — |
| Spec | the brief, `standards/tech-standards.md`, `standards/design-system.md`, `standards/components.md` | — |
| Build | the spec, `STATE.md`, only the standards the spec cites | — |
| Output | the spec, the build folder, `STATE.md` | — |

**Skip:** `writing-room/`, `community/`, and any build unrelated to the task at hand.

## Gates

- **No brief, no spec. No spec, no build. No acceptance check, no output.**
- A brief or spec becomes `approved` only when the user says so (set it in frontmatter).
- Builds live in `builds/<slug>/` and may contain code, assets and scratch files.
- Outputs are delivery notes in `outputs/<slug>.out.md`: what shipped, where it lives,
  and how each acceptance criterion was verified.

## Process

1. **Brief** — problem, audience, goal, scope, out of scope, success criteria, constraints.
   → `briefs/<slug>.brief.md`
2. **Spec** — requirements, design constraints, build plan, acceptance criteria.
   → `specs/<slug>.spec.md`
3. **Build** — implement in `builds/<slug>/`, checking against the spec as you go.
4. **Output** — verify against the spec, write `outputs/<slug>.out.md`, set `status: final`.

## Naming

- Brief: `briefs/<slug>.brief.md`
- Spec: `specs/<slug>.spec.md`
- Build: `builds/<slug>/` (free-form inside)
- Output: `outputs/<slug>.out.md`

## Frontmatter

```yaml
---
title: "..."
status: draft        # briefs: draft | approved; specs: draft | approved | final; outputs: final
created: YYYY-MM-DD
updated: YYYY-MM-DD
tags: []
---
```

## Done means

- Output exists and every acceptance criterion has a result and evidence.
- `STATE.md` pipeline table and decisions are updated.
- Any new reusable component or standard discovered during the build is recorded in `standards/`.
