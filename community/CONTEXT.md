# Community — Context

**Job:** the distribution hub. Everything that goes out to the audience is prepared
and tracked here: newsletters, social posts, events and community docs.

## Load rules

- **Always when working here:** `STATE.md` (on resume).
- **Read if drafting:** `writing-room/context/voice.md` for tone (shared voice).
- **Only if relevant:** the one newsletter, post, event or doc being edited.
- **Skip:** `production/`, and all of `writing-room/drafts/` except the published
  piece being promoted.

## Process

- **Newsletter:** pick theme → outline → draft → humanizer pass → schedule → send → mark `published`.
- **Social:** take the hook from the published piece → rewrite natively for the platform → schedule → mark `published`. `node tools/publish.mjs <slug>` scaffolds this note when a piece is published.
- **Event:** date + promise → format/venue → page copy → promo posts → recap notes afterwards.
- **Doc:** evergreen reference material (rules, FAQs, how-tos) → review → publish.

## Folders and naming

| Folder | Naming | Example |
|---|---|---|
| `newsletters/` | `YYYY-MM-<slug>.md` | `2026-03-launch-week.md` |
| `social/` | `YYYY-MM-DD-<platform>-<slug>.md` | `2026-03-12-linkedin-folders.md` |
| `events/` | `YYYY-MM-DD-<slug>.md` | `2026-04-08-live-q-and-a.md` |
| `docs/` | `<slug>.md` | `community-guidelines.md` |

## Frontmatter

```yaml
---
title: "..."
status: draft        # draft | scheduled | published (docs also allow review)
created: YYYY-MM-DD
updated: YYYY-MM-DD
tags: []
---
```

Newsletters and social posts may add `channel:` / `platform:`.

## Skills

- `humanizer` (local) — use on outward-facing copy before scheduling.

## Done means

- The live link (or "sent YYYY-MM-DD") is recorded in the file.
- `status` is updated and `STATE.md` calendar reflects it.
