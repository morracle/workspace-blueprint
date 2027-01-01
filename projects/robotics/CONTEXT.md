# Robotics (WowWee MiP) — Project Entry

**What this is:** research on the WowWee MiP self-balancing robot's firmware and protocol, plus a zero-install Windows Web Bluetooth controller for it.

This file is the project's one point of contact: start here, then load only what the routing table names.

## Where things live

| Path | What it holds |
|---|---|
| [`CONTEXT.md`](CONTEXT.md) | this entry: map, routing, state and skills locations |
| [`README.md`](README.md) | what it is, status at a glance, how to run the controller, safety notes |
| [`STATE.md`](STATE.md) | durable memory: Now, status, open threads, decisions |
| [`RESEARCH.md`](RESEARCH.md) | firmware, protocol and hardware findings with sources |
| [`controller/`](controller/) | controller app (`index.html`, `server.mjs`, protocol, simulator) and `tests/` |
| [`mip-controller.log`](mip-controller.log) | append-only Bluetooth session log written by the local server |
| [`skills/`](skills/README.md) | skills used only by this project |

## Route by task

| Task | Load | Skip | Skills |
|---|---|---|---|
| Resume work / check status | `STATE.md` | `RESEARCH.md`, controller code | - |
| Run or demo the controller | `README.md` (Quick start) | `RESEARCH.md` | - |
| Change controller code or fix a bug | `README.md`, `STATE.md`, the files in `controller/` you touch, `controller/tests/` | other projects | maintenance-loop |
| Firmware, protocol or hardware questions | `RESEARCH.md` | controller code | - |
| Record progress or a decision | `STATE.md` (and refresh the row in [`../../STATE.md`](../STATE.md)) | - | - |

## State

- Durable memory: [`STATE.md`](STATE.md). Update it (and its `Updated:` line) at the end of a session.
- Index across projects: [`../STATE.md`](../STATE.md) (one row per project; keep it short).
- Session bridge: [`../../handover/ACTIVE.md`](../../handover/ACTIVE.md).

## Skills

- Project-only skills: [`skills/`](skills/README.md).
- Shared skills: [`../../skills/`](../../skills/README.md) (for example `maintenance-loop`). Load one only when a route names it.

Up: [`../CONTEXT.md`](../CONTEXT.md) · [`../../CLAUDE.md`](../../CLAUDE.md)
