# Briefs — Stage contract

One job: turn an idea or request into a brief that states the problem, goal, scope and success criteria.

Pipeline: **brief** -> [spec](../specs/CONTEXT.md) -> [build](../builds/CONTEXT.md) -> [output](../outputs/CONTEXT.md). Overview: [../CONTEXT.md](../CONTEXT.md).

## Inputs
- Working (this run): the request from the user, or an item routed here from [`inbox/`](../../inbox/README.md).
- Reference (every run): [`../standards/tech-standards.md`](../standards/tech-standards.md), [`../STATE.md`](../STATE.md).
- Skill (if needed): [`skill2env`](../../skills/skill2env/SKILL.md) when the brief is about turning a practitioner skill into an environment.

Do NOT load: `writing-room/`, `community/`, other briefs, `builds/`.

## Process
1. If the request is missing or too vague to state a goal, stop and ask which idea this brief is for.
2. Create the file with `node tools/new.mjs brief <slug>`.
3. Fill in: problem, audience, goal, scope, out of scope, success criteria, constraints.
4. Leave `status: draft` until the user approves it.

## Outputs
- `<slug>.brief.md` -> `production/briefs/`

## Check
- Every section above is present and non-empty, and each success criterion is checkable.
- `node tools/doctor.mjs` passes (name `<slug>.brief.md`, frontmatter valid).
- The next stage starts only when the brief is `status: approved` by the user.
