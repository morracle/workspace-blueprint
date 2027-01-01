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
- If the job reacts to changes, first compare the current content hash, commit or cursor with state. If nothing changed, end quietly without notifying or waking another agent. Time-based jobs such as backups still run as scheduled.
- Save the new hash or cursor only after the run succeeds, so a failed run is retried.
- Prefer event triggers for event-driven work, and use the least frequent useful schedule otherwise. [GitHub webhooks](https://docs.github.com/en/webhooks/about-webhooks)
- Do not rely on auto-compaction for loops. Ending the run and starting the next one fresh keeps context small.

## Every session

- Keep entry files lean: `CLAUDE.md` under 100 lines (and brief lines); `handover/ACTIVE.md` around 4 KB or less, with older completed material moved to `handover/archive/` per `handover/README.md`; project `STATE.md` files used as indexes that point to details.
- Load only the files the task needs. Point to files in prompts and handoffs instead of pasting their contents.
- `node tools/doctor.mjs` fails on oversized loop state and warns when `handover/ACTIVE.md` or a project `STATE.md` exceeds 6 KB.

## Reading and working
- Save long output to a file; return only the exit status, relevant errors and the file path. Preserve the exit code. [Claude Code costs](https://code.claude.com/docs/en/costs)
- Search before reading; read only the needed section, line range or diff. [Context engineering](https://www.anthropic.com/engineering/effective-context-engineering-for-ai-agents)
- Load only the skills and tools the task needs. [Advanced tool use](https://www.anthropic.com/engineering/advanced-tool-use)
- Check existing workspace files before redoing research. Never give the same job to both bots; each job has one owner.
- Put fixed instructions first and changing state or the current request last, so caches can be reused. [Prompt caching lessons](https://claude.dev/blog/lessons-from-building-claude-code-prompt-caching-is-everything/)
- Delegate only verbose or parallel work; pass file paths and ask for a short result with links. [Multi-agent research](https://www.anthropic.com/engineering/multi-agent-research-system)
- After two failures for the same reason, change approach or stop and report it.
- Review only the screenshots or video frames needed; crop or downsample when detail is unnecessary. [Vision](https://platform.claude.com/docs/en/build-with-claude/vision)
- Use scripts for mechanical checks: tests, `node tools/doctor.mjs`, hashing, counting and filtering. [Building effective agents](https://www.anthropic.com/engineering/building-effective-agents)
- Start unrelated work in a fresh session. Hand off the previous work through [`handoffs.md`](handoffs.md) or `handover/ACTIVE.md`. [Claude Code costs](https://code.claude.com/docs/en/costs)

## Why

Routines that check more often accumulate context; checking less often lets the prompt cache expire and rewrites the whole history. Auto-compaction saves little and can loop.

Source: Steve Sewell (Builder.io), X video, 2026-12-31. More detail: the shared skill **fresh-thread-loop**.
