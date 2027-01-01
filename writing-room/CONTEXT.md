# Writing Room — Context

**Job:** turn a topic into a finished, on-voice piece. This is the script lab:
thinking, outlining and drafting happen here. Distribution happens in `community/`.

## Load rules

- **Always when working here:** `context/voice.md`, `context/style.md`.
- **On resume:** `STATE.md`.
- **Only if relevant:** the single draft being edited.
- **Skip:** `production/`, other drafts, `community/` (except the publish handoff).

## Process

1. **Understand the topic.** What is the reader's real question? Gather 3–5 concrete facts or examples.
2. **Find the angle.** One sharp promise in one sentence. If you can't write it, don't draft yet.
3. **Write.** Follow `context/voice.md` and `context/style.md`. Draft straight into `drafts/<slug>--draft.md`.
4. **Catch problems.** Run the `humanizer` skill, then the self-review checklist in `context/style.md`.
5. **Hand off.** Set `status: review`, update `updated`, and note it in `STATE.md`.
6. **Publish (when the piece is live).** Run `node tools/publish.mjs <slug>`. It moves
   the piece to `published/<slug>.md` (status `published`), archives the draft under
   `archive/<YYYY-MM>/writing-room/drafts/` (status `archived`), and creates the
   distribution note in `community/social/`.

## Folders

- `context/` — voice and style references. Edit these; they are the source of truth.
- `drafts/` — work in progress: `<slug>--draft.md`, revisions `<slug>--v2.md`, ...
- `published/` — finished, published pieces: `<slug>.md`.

## Frontmatter

```yaml
---
title: "..."
status: draft        # draft | review (published/ uses published)
created: YYYY-MM-DD
updated: YYYY-MM-DD
tags: []
---
```

## Skills

- `humanizer` (local) — final editing pass that removes stiff, generic phrasing.
- `doc-coauthoring` (local) — structured back-and-forth when the piece is still fuzzy.

## Done means

- The promise is stated and kept.
- Humanizer pass is done and the checklist in `context/style.md` is cleared.
- `status: review` is set, `updated` is current, and `STATE.md` reflects it.
