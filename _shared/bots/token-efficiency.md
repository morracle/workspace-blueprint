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

## Decisions from 2027-01-02

- Use a cheaper model for mechanical steps only, never for core app logic.
- Use batch mode for big, non-urgent bulk jobs.
- Defer Langfuse cost tracking until the swarm starter runs real bulk jobs.

## Provider notes

These rules are universal. Only prices and cache lifetimes differ between providers. Full details: [providers.md](providers.md).

- **Anthropic:** Cache writes cost 1.25x (5 min) or 2x (1 hour) the normal input price. The default cache lasts 5 minutes.
- **OpenAI:** GPT-5.6 and later also charge for cache writes. On GPT-6.2 and later, put reusable instructions in the first developer message; top-level `instructions` are billed uncached.
- **Google Gemini 4:** Starting **2027-01-12**, cache writes cost 1.25x instead of being free; requests can opt out with `cache_control: {mode: "off"}`. The minimum is 4,096 tokens, and changing `thinking_level` invalidates the whole cache. Batch requests reject `cache_control`.
- **xAI Grok:** Cache hits are not guaranteed. Use a stable `prompt_cache_key`. The batch discount is 20%, not 50%.
- **DeepSeek:** Caching is automatic and needs a matching stored prefix. Off-peak rates are half price.
- **NVIDIA NIM:** Self-hosted savings appear as GPU throughput. Check whether prefix caching is enabled.
- **Mistral:** Caches in 64-token blocks; prompts under 64 tokens never hit.
- **Meta Llama hosts:** Groq, Together and Fireworks differ; check the host. Groq's batch discount does not stack with caching.

## Disabled connectors

- OpenCode's **firecrawl** and **hex** are disabled by default in `C:\Users\Morad\.config\opencode\opencode.json`, but remain defined. **browse** stays enabled.
- OpenCode v2 uses `"disabled"` under `mcp.servers.<name>`: `"disabled": true` turns a connector off, and `"disabled": false` turns it on. Do not use `enabled`, which is the legacy v1 setting. Morad can also ask Grok Bot to change it.
- **Standing rule:** Any bot whose task truly needs firecrawl (for example, a large site crawl) or hex may set that connector's `"disabled"` to `false` itself, without asking Morad.
- Use it only for that task, then set `"disabled"` back to `true` when done, including if the task fails.
- Append one line to `_shared/bots/logs/connectors.log.md` with the date, bot, connector and reason. Mention the use in the summary to Morad.
- OpenCode [normally reloads configuration files automatically](https://opencode.ai/v2/docs/models/); model requests already in progress keep their previous settings. The docs don't specify MCP behavior separately. If the change doesn't appear, run `opencode reload` or start a new OpenCode session.
## Why

Routines that check more often accumulate context; checking less often lets the prompt cache expire and rewrites the whole history. Auto-compaction saves little and can loop.

Source: Steve Sewell (Builder.io), X video, 2026-12-31. More detail: the shared skill **fresh-thread-loop**.
