---
title: "Bot handoffs"
status: approved
created: 2027-01-01
updated: 2027-01-01
---

# Handoffs

Every handoff between bots or sessions names one owner: the bot responsible for the next step. Use this format:

```markdown
- Owner:
- Goal:
- Inputs (paths):
- Done when:
- Output location:
- Open questions:
```

- Write "None" if there are no open questions. Link to existing files instead of copying them.
- The receiver checks its job card and the handoff before starting. If anything required is missing, it asks the sender.
- Ending a session or switching AI: follow [`skills/handover/SKILL.md`](../../skills/handover/SKILL.md). For session handovers, include the fields above in `handover/ACTIVE.md`.
- Production work also follows the stage contracts in [`production/CONTEXT.md`](../../production/CONTEXT.md): `production/briefs/CONTEXT.md`, `production/specs/CONTEXT.md`, `production/builds/CONTEXT.md`, `production/outputs/CONTEXT.md`. Work moves to the next stage only when that stage's check passes.
- A handoff does not grant permissions. The receiver follows its own card and [permissions.md](permissions.md).
