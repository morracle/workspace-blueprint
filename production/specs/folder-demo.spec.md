---
title: "Folder Demo — Spec"
status: approved
created: 2026-12-28
updated: 2026-12-28
tags: [sample, demo]
---

# Spec — Folder Demo

> Sample artifact. Replace or delete.

## Summary
Produce a 20-second 1080p animation showing a request routed from a map file into one workspace.

## Requirements
1. Show `CLAUDE.md`, `writing-room/`, and `production/` as labelled nodes.
2. Animate one token travelling from the map to the chosen room, then to an output file.
3. Render on a plain background using tokens from `standards/design-system.md`.

## Design constraints
- Motion 150–250ms ease-out per move; with reduced motion, hold the final frame.
- No component outside `standards/components.md` except diagram nodes (add a row when done).

## Build plan
- Single HTML file with CSS/JS animation; render to MP4 with local tooling.
- Lives under `builds/folder-demo/`.

## Acceptance criteria
- [ ] 1920×1080, 20s max, plays without audio.
- [ ] All three folders labelled and readable at 1x.
- [ ] Renders from a fresh clone with one documented command.
