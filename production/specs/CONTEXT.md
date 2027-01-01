# Specs — Stage contract

One job: turn an approved brief into a spec with requirements, design constraints, a build plan and acceptance criteria.

Pipeline: [brief](../briefs/CONTEXT.md) -> **spec** -> [build](../builds/CONTEXT.md) -> [output](../outputs/CONTEXT.md). Overview: [../CONTEXT.md](../CONTEXT.md).

## Inputs
- Working (this run): [`../briefs/<slug>.brief.md`](../briefs/).
- Reference (every run): [`../standards/tech-standards.md`](../standards/tech-standards.md), [`../standards/design-system.md`](../standards/design-system.md), [`../standards/components.md`](../standards/components.md).

Do NOT load: `writing-room/`, `community/`, unrelated specs or builds.

## Process
1. If `../briefs/<slug>.brief.md` is missing, stop and say so. If it is not `approved`, stop and ask the user to approve it.
2. Create the file with `node tools/new.mjs spec <slug>`.
3. Write: summary, requirements, design constraints (cite the standards), build plan, acceptance criteria.
4. Leave `status: draft` until the user approves it.

## Outputs
- `<slug>.spec.md` -> `production/specs/`

## Check
- Every brief success criterion maps to at least one acceptance criterion, and each acceptance criterion is testable.
- `node tools/doctor.mjs` passes (name `<slug>.spec.md`, frontmatter valid).
- The build starts only when the spec is `status: approved` by the user.
