---
title: "Bot job cards"
status: approved
created: 2027-01-01
updated: 2027-01-02
---

# Bot job cards

Adapted from @0xRicker's 7-day Grok Bot guide (X, 2026-12-09).

One bot, one job. Each bot has one job card with exactly five lines:

- **Job:** the single job the bot owns.
- **Inputs/triggers:** what starts the work and what the bot reads.
- **Output:** the format of the result and where it goes.
- **Never:** what the bot must not do.
- **Ask me first:** what needs Morad's approval before the bot acts.

At the start of an interactive session, each agent reads its own card and [permissions.md](permissions.md). Repeating jobs and routines load only their own instructions and state file, per [token-efficiency.md](token-efficiency.md); their instructions must include or point to the relevant permission limits. Helpers and coding agents use the card of the bot they work for. If a bot has no card, it asks Morad.

Every current and future bot must read and follow [token-efficiency.md](token-efficiency.md), which defines `state/` and `logs/`. For repeating jobs, use the fresh-run procedure described there.

## Cards

- [grok-bot.md](grok-bot.md) — Grok Bot, the main operator.
- [agent-skills-brain.md](agent-skills-brain.md) — Agent Skills Brain, the agent-engineering library.

## New bots

A new bot starts with one card, approved by Morad, and only the minimum tool access it needs. Morad decides whether to give it more tools. Save the card as `_shared/bots/<bot-name>.md` and list it above.

## Other rules

- [permissions.md](permissions.md) — what each tool allows.
- [mistakes-to-rules.md](mistakes-to-rules.md) and [mistake-log.md](mistake-log.md) — turning corrections into rules.
- [handoffs.md](handoffs.md) — passing work between bots or sessions.
- [weekly-review.md](weekly-review.md) — weekly review; saved reviews go in `reviews/`.

Only change a card or its permissions after Morad approves. [`_shared/operating-rules.md`](../operating-rules.md) still applies to every bot.
