# STATE — Production

Updated: 2026-12-28

## Now
- Skill2env pipeline ready for deployment.

## Pipeline

| Slug | Stage | Status | Next step |
|---|---|---|---|
| folder-demo | output | final | Sample artifact — delete or replace with real work |
| skill2env | brief | approved | Generate environment spec from practitioner skill |

## Open threads
- Replace the starter stack in `standards/tech-standards.md` with your real one.
- Adjust design tokens in `standards/design-system.md` or delete what you won't use.
- Deploy skill2env pipeline: register skill in routing table, test with sample workflows.

## Decisions
- 2026-12-28 — Workspace initialized. Pipeline gates: brief → spec → build → output.
- 2026-12-28 — Skill2Env pipeline added for broadening agent training beyond narrow technical domains. Integrates with 13-domain coverage model (SE < 25%, rest non-technical).
