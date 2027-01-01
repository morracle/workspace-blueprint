# Handover

One active handover, written for whoever picks up the work next — another AI, a
different model, or you in a fresh chat. It is plain markdown, so it works with
any tool.

## Files

| Path | Role |
|---|---|
| `ACTIVE.md` | Current handover. Created only when a session hands off. The next interactive session reads it first. |
| `archive/YYYY-MM-DD-<slug>.md` | Previous handovers, kept for history. Never loaded unless asked. |

## Lifecycle

1. **End of a session / switching AI / context nearly full.** Use the `handover`
   skill. Run `node tools/handover.mjs new --tool "<agent name>"` — it archives an
   existing `ACTIVE.md` into `archive/` (status → `archived`) and writes a fresh
   `handover/ACTIVE.md` skeleton.
2. **Fill it in.** Update the affected workspace's `STATE.md` first, then write
   the handover. Keep it under ~120 lines.
3. **Next interactive session starts.** It reads `CLAUDE.md` (or `AGENTS.md`, which points there),
   then `handover/ACTIVE.md`, opens only the files under "Read these first",
   verifies one thing against disk, and continues from "Next step".

## Skeleton

```markdown
---
title: "Project or session name"
status: active
created: 2026-12-28
updated: 2026-12-28
tool: "Claude Code"        # which AI wrote this handover
model: "optional model id"
---

# Handover — Project or session name

## Where things stand
## What changed this session
## In flight
## Next step
## Read these first
## Decisions and why
## Gotchas / dead ends
## Open questions for the user
```

## Rules

- Repeating jobs and routines do not read or write `ACTIVE.md`; they use their own
  instructions, state and logs per [`_shared/bots/token-efficiency.md`](../_shared/bots/token-efficiency.md).
- `ACTIVE.md` is a bridge for the next session; `STATE.md` in each workspace is
  the durable memory. Update both, but don't duplicate everything.
- Exact paths, commands and error messages beat vague summaries.
- Say what failed and what you already tried — dead ends are the most valuable part.
- No secrets, keys or tokens in a handover.
- Archive is append-only history; don't edit old handovers.
