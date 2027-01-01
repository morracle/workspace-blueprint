---
title: "Weekly bot review"
status: approved
created: 2027-01-01
updated: 2027-01-02
---

# Weekly review

Grok Bot prepares one review per week and saves it as `_shared/bots/reviews/YYYY-MM-DD.md`, starting with frontmatter and `status: draft`.

Start each review fresh and update [state/weekly-bot-review.md](state/weekly-bot-review.md) at the end, per [token-efficiency.md](token-efficiency.md).

Grades:
- **A:** Work is correct and rarely needs changes.
- **B:** Work is usable with minor changes.
- **C:** Frequent changes or repeated corrections.
- **D:** Serious error or rule violation. Consider pausing or retiring the bot.

```markdown
# Weekly review — YYYY-MM-DD

Week: YYYY-MM-DD to YYYY-MM-DD

| Bot | Grade | Approved without changes | Changed by Morad | Evidence |
|---|---|---|---|---|
| Grok Bot | | | | |
| Agent Skills Brain | | | | |

## Repeated corrections

(From mistake-log.md. List each repeated correction, the bots involved, and how often. Write "None" if there are none.)

## Proposed changes

(Exactly one per bot.)

- Grok Bot:
- Agent Skills Brain:

## Add or retire a bot

(Propose adding or retiring a bot, or write "No change", with the reason.)

## Morad's decision

Pending. Nothing changes without Morad's approval.
```

Count only reviewed work. If a bot did no work that week, mark its grade N/A and explain. Nothing changes without Morad's approval.
