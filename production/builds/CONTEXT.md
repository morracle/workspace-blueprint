# Builds — Stage contract

One job: implement an approved spec in `builds/<slug>/`, checking against the spec as you go.

Pipeline: [brief](../briefs/CONTEXT.md) -> [spec](../specs/CONTEXT.md) -> **build** -> [output](../outputs/CONTEXT.md). Overview: [../CONTEXT.md](../CONTEXT.md).

## Inputs
- Working (this run): [`../specs/<slug>.spec.md`](../specs/).
- Reference (every run): only the standards the spec cites in [`../standards/`](../standards/); [`../STATE.md`](../STATE.md).
- Skill (if needed): [`maintenance-loop`](../../skills/maintenance-loop/SKILL.md) for a bug, QA or pre-handover pass on code.

Do NOT load: `writing-room/`, `community/`, builds unrelated to this slug.

## Process
1. If `../specs/<slug>.spec.md` is missing, stop and say so. If it is not `approved`, stop and ask the user to approve it.
2. Create or open `builds/<slug>/` and implement the build plan.
3. Check each acceptance criterion while building; note anything that deviates from the spec.
4. For code, run the spec's build/test command (and the maintenance loop before handover).

## Outputs
- `builds/<slug>/` — code, assets and a short `README.md` saying how to run it.

## Check
- `builds/<slug>/` exists and runs as its README describes; the build/test command passes.
- Every acceptance criterion in the spec is either met or listed as a known deviation.
- Hands off to [output](../outputs/CONTEXT.md) only when these pass.
