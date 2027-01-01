# Tech Standards

> Starter file — replace with the stack you actually want the agent to reach for.

## Default stack

- **Language:** TypeScript (Node 22+) unless the task fits better elsewhere.
- **Frontend:** plain HTML/CSS/JS, or React + Vite for interactive demos.
- **Styling:** one CSS file per demo; no utility framework unless the spec says so.
- **Data:** static JSON or markdown; no database for a demo.
- **Version control:** git; one folder per build.

## Rules

- Prefer boring, maintained, zero-config tools.
- No new dependency without a line in the spec naming its job.
- Everything must run locally from a fresh clone with one documented command.
- Pin versions in `package.json` / `requirements.txt`.
- No secrets in code. Read them from `.env` (gitignored) and document key names in `.env.example`.

## Baseline

- Semantic HTML, keyboard reachable, visible focus.
- Lighthouse performance ≥ 90 for static demos.
- Works in current Chrome, Firefox and Safari.
