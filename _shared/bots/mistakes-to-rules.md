---
title: "Turning mistakes into rules"
status: approved
created: 2027-01-01
updated: 2027-01-01
---

# Mistakes to rules

1. **Log:** When Morad corrects a bot, the bot adds a row to [mistake-log.md](mistake-log.md): date, what went wrong, and the fix. If it repeats an earlier correction, mark the new entry as a repeat.
2. **Propose:** Propose one rule, written as "Always …" or "Never …", and say where it would go.
3. **Wait:** Do not change any card or rule until Morad approves.
4. **Apply:** Once Morad approves, add the rule to the bot's job card, or to [`_shared/operating-rules.md`](../operating-rules.md) if it applies to more than one bot. Update the log row's status.

Morad saying **"make that a rule"** triggers this loop.

Log statuses: `proposed`, `applied`, `rejected`. No secrets or private personal data in the log.
