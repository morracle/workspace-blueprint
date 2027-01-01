# STATE — Projects (index)

Updated: 2027-01-01

> Index only. Since 2027-01-01 each project keeps its own durable memory in
> `projects/<project>/STATE.md`; the per-project Now notes, open threads and
> decisions that used to live here were moved there unchanged.

## Where state lives
- **Project memory:** `projects/<project>/STATE.md` — Now, status, open threads and decisions for that project. Record project progress there.
- **Pipeline status:** the production stage files and their frontmatter (`production/briefs/`, `specs/`, `builds/`, `outputs/`), summarized in `production/STATE.md`.
- **Session bridge:** `handover/ACTIVE.md` — what the next session needs; not long-term memory.
- **This file:** one row per project plus decisions about the `projects/` workspace itself.

## Now
- `robotics/` — controller confirmed working on the real MiP (2026-12-29). Details: [robotics/STATE.md](robotics/STATE.md).
- `senior-citizen-reminder/` — Nseet animation picker (2027-01-01) awaits the user's choice; phone APK not restaged. Details: [senior-citizen-reminder/STATE.md](senior-citizen-reminder/STATE.md).

## Projects

| Project | Entry | State | What | Status | Next step |
|---|---|---|---|---|---|
| `robotics` | [robotics/CONTEXT.md](robotics/CONTEXT.md) | [robotics/STATE.md](robotics/STATE.md) | WowWee MiP: firmware/control research + Windows BLE controller | active — real-robot tested; battery gauge + file log added | Use it with the real MiP and report anything that differs from the simulator |
| `senior-citizen-reminder` | [senior-citizen-reminder/CONTEXT.md](senior-citizen-reminder/CONTEXT.md) | [senior-citizen-reminder/STATE.md](senior-citizen-reminder/STATE.md) | Nseet: reminder app for senior citizens focusing on household safety (stove, microwave, water tap) | Settings → Animations offers five hold-to-record dial animations; phone APK still the previous staged build | User tries the five animations and later picks a couple to keep; if approved, restage `Downloads\Nseet-0.1.0-debug.apk` and restart the Wi-Fi portal |

## Open threads
- Per-project open threads: [robotics/STATE.md](robotics/STATE.md#open-threads), [senior-citizen-reminder/STATE.md](senior-citizen-reminder/STATE.md#open-threads).

## Decisions (projects workspace)
- 2026-12-28 — `projects/` added as a workspace for hands-on builds; first project is `robotics` (WowWee MiP).
- 2027-01-01 — Added workspace drop zone `design_assets/` for Nseet UI/UX references (screenshots, shader notes, component ideas, liquid-glass look). Mapped in `CLAUDE.md` with a routing row; contents stay free-form.
- 2027-01-01 — ICM alignment: each project got its own entry `CONTEXT.md`, `STATE.md` and `skills/`; per-project history moved from this file into the project STATE.md files. State split: project STATE.md = durable memory, stage outputs + frontmatter = pipeline status, `handover/ACTIVE.md` = session bridge.
