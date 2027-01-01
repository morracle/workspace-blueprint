---
name: handover
description: Use when ending a work session, switching to another AI or model, or resuming from a previous session's handover — writes or reads handover/ACTIVE.md so the next agent can continue without re-reading everything.
---

# Handover

A handover is a short, plain-markdown note that lets a different AI (or you in a
fresh context window) pick up exactly where work stopped. It is tool-agnostic:
any agent that can read files can use it. Pick the mode that fits.

## Mode A — Write a handover (end of session / switch AI / context nearly full)

**Step 1 — Archive and scaffold.** Run:

```bash
node tools/handover.mjs new --tool "<your name>" --title "<project or session name>"
```

This moves any existing `handover/ACTIVE.md` to `handover/archive/YYYY-MM-DD-<slug>.md`
(status becomes `archived`) and writes a fresh `handover/ACTIVE.md` skeleton. If
Node is unavailable, do the same by hand using the template in `handover/README.md`.

**Step 2 — Update durable memory first.** For each workspace you touched, update
its `STATE.md` (`Now`, `Open threads`, `Decisions`) and any artifact frontmatter.
`STATE.md` is the long-term memory; the handover is the session bridge.

**Step 3 — Fill `handover/ACTIVE.md`** in this order. Keep the whole file under
about 120 lines (~1,500 tokens). Cut history; keep only what the next agent needs
to act.

1. **Where things stand** — 2–4 sentences. What the project is and its state right now.
2. **What changed this session** — bullets, each with the file path touched.
3. **In flight** — unfinished work, half-edits, anything currently broken or failing. Say so plainly.
4. **Next step** — the single next action, written as an imperative. If there are several, number them in order.
5. **Read these first** — exact paths in reading order, max 8. Not everything relevant — only what is needed before acting.
6. **Decisions and why** — choices a newcomer might accidentally undo, one line each.
7. **Gotchas / dead ends** — things already tried that failed, traps, constraints. This saves the next agent the most time.
8. **Open questions for the user** — anything blocked on a human answer.

**Step 4 — Set the frontmatter.** `updated:` to today, `tool:` to your agent name
(add `model:` if known), `status: active`. Then run `node tools/doctor.mjs`.

### Rules

- Use exact paths, commands and error messages. No vague "fixed some stuff".
- If you don't know something, write "Unknown — check X" instead of guessing.
- No secrets, keys or tokens in the handover.
- Plain English markdown only: no tool-specific memory formats, since the next AI may be a different product.
- If the user asks to abandon the handover, delete `handover/ACTIVE.md`; the archive keeps history.

## Mode B — Resume from a handover (start of session / new AI takes over)

1. For interactive sessions, read the map (`CLAUDE.md` or `AGENTS.md`), then read `handover/ACTIVE.md` if it exists with `status: active`. It comes before any workspace context. Repeating jobs and routines instead load only their own instructions and state file ([`_shared/bots/token-efficiency.md`](../../_shared/bots/token-efficiency.md)).
2. Open only the files under "Read these first"; use the routing table for anything else. Do not scan the whole tree.
3. **Verify before trusting.** Files may have changed since the handover. Run the quick check it names (for example `node tools/doctor.mjs`, tests, or `git status`), or inspect the one or two files central to the next step. If the handover conflicts with what is on disk, trust the disk and say so.
4. Restate briefly to the user: where things stand and the next step you are about to take. Ask only if something is genuinely blocked or contradictory.
5. Continue from "Next step". Do not redo work listed under "What changed this session".
6. When this session ends or hands off again, go back to Mode A. Do not just edit `ACTIVE.md` in place — running the script archives it first.
7. If there is no `ACTIVE.md`, or its status is not `active`, proceed normally from the routing table.
