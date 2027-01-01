# Design System

> Starter tokens. Replace with your own.

## Colors

| Token | Value | Use |
|---|---|---|
| `--bg` | `#0f1115` | page background |
| `--surface` | `#181b22` | cards, panels |
| `--text` | `#e8eaed` | body text |
| `--muted` | `#9aa0a6` | secondary text |
| `--accent` | `#5b8def` | primary actions, highlights |
| `--danger` | `#e5534b` | errors |

## Type

- Headings: system sans (Inter if bundled), bold, tight tracking.
- Body: 16–18px, line-height 1.5–1.6.
- Scale: 12 / 14 / 16 / 20 / 28 / 40.

## Spacing and shape

- 4px base scale: 4, 8, 12, 16, 24, 32, 48.
- Radius: 8px for cards and inputs; 999px for pills.
- One accent color per screen. Generous whitespace over borders.

## Motion

- 150–250ms ease-out for state changes.
- Respect `prefers-reduced-motion`: hold the final state instead of animating.
