# Skills

Skills are small, reusable procedures an agent loads **only when the routing table
calls for them**. Each skill is a folder with a `SKILL.md` that starts with
frontmatter:

```yaml
---
name: skill-name
description: When to use this skill (one or two sentences).
---
```

The short `name` + `description` is cheap to keep in view; the body is loaded only
when the skill is actually needed. Local skills shipped with the workspace:

| Skill | Use when |
|---|---|
| `humanizer` | Final editing pass on outward-facing writing |
| `doc-coauthoring` | A piece is fuzzy or high-stakes; structured back-and-forth first |
| `inbox-triage` | `inbox/` has piled up: classify captures, propose destinations, file with the right name and frontmatter |
| `handover` | Ending a session or switching AI: write/read `handover/ACTIVE.md` so the next agent can continue. Works with any AI. |
| `skill2env` | Decompose practitioner skills into executable RL environments with task axis diversification and asset grounding |
| `emulator-download` | Resume or create a segmented/resumable download of large files such as Android system images |
| `maintenance-loop` | Maintenance, bug-finding or QA-hardening pass on a code project, and the pre-handover quality pass |
| `icm-folder-structure` | Set up, restructure or audit a project or workspace folder structure (ICM); decide where a file, note or skill belongs |

Every skill named in the routing table ships with a body in this folder; none are
assumed to come from the agent's own library. If your agent provides a skill you
want to route to without bundling it here, add its name to `externalSkills` in
`workspace.json` and `doctor` will accept it in the routing table.

## Adding a skill

1. Create `skills/<name>/SKILL.md` with the frontmatter above.
2. Reference it by name in the routing table row(s) where it applies.
3. Add it to the table above.
4. Run `node tools/doctor.mjs`.

Skills used by only one project go in `projects/<project>/skills/` instead; shared skills stay here.

## Rules of thumb

- One job per skill. If the description needs "and", split it.
- Write the body as steps an agent can follow, not an essay.
- Keep each skill under ~100 lines; longer procedures should move details into a reference file.
