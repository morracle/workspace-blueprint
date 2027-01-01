# Inbox

Unfiled captures: links, half-ideas, voice notes, pasted snippets. Nothing here
is validated or named to convention.

**On capture:** drop the raw thing in with a date prefix if you can:
`2026-12-28-some-idea.md`.

**On triage (weekly, when it reaches ~10 items, or when asked):** load the
`inbox-triage` skill (`skills/inbox-triage/SKILL.md`) and follow it. In short:
1. Open each item and ask: which workspace does this belong to?
2. Show the user the plan (source → destination) and get a yes before moving anything.
3. File it with the right name, frontmatter and enough context that future-you
   understands it; scaffold new artifacts with `node tools/new.mjs`.
4. Delete only if the user agrees it is not worth keeping. Nothing here is precious by default.

The agent does not route *from* `inbox/` unless asked; it only writes here when
the user says "capture this".
