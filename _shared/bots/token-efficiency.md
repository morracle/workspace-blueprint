---
title: "Token-efficiency rules"
status: approved
created: 2027-01-02
updated: 2027-01-02
---

# Token efficiency

Applies to every current and future bot working in this workspace. Each bot's permissions and job card still apply.

## Repeating jobs

- Every run of a routine, monitor or loop starts on a fresh thread with only the job's static instructions and its state file. Include the job's relevant permission limits in those static instructions or point to them there.
- State lives in `_shared/bots/state/<job>.md` and stays **under 1,000 characters**. Overwrite it at the end of each run with only what the next run needs.
- Append history to `_shared/bots/logs/<job>.log.md`. Never rewrite earlier entries, and read or search these logs only when needed.
- Do not rely on auto-compaction for loops. Ending the run and starting the next one fresh keeps context small.

## Every session

- Keep entry files lean: `CLAUDE.md` under 100 lines (and brief lines); `handover/ACTIVE.md` around 4 KB or less, with older completed material moved to `handover/archive/` per `handover/README.md`; project `STATE.md` files used as indexes that point to details.
- Load only the files the task needs. Point to files in prompts and handoffs instead of pasting their contents.
- `node tools/doctor.mjs` fails on oversized loop state and warns when `handover/ACTIVE.md` exceeds 6 KB.

## Why

Routines that check more often accumulate context; checking less often lets the prompt cache expire and rewrites the whole history. Auto-compaction saves little and can loop.

Source: Steve Sewell (Builder.io), X video, 2026-12-31. More detail: the shared skill **fresh-thread-loop**.
