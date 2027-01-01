# Outputs — Stage contract

One job: verify a finished build against its spec and write the delivery note.

Pipeline: [brief](../briefs/CONTEXT.md) -> [spec](../specs/CONTEXT.md) -> [build](../builds/CONTEXT.md) -> **output**. Overview: [../CONTEXT.md](../CONTEXT.md).

## Inputs
- Working (this run): [`../specs/<slug>.spec.md`](../specs/) and [`../builds/<slug>/`](../builds/).
- Reference (every run): [`../STATE.md`](../STATE.md); [`../standards/`](../standards/) only if the spec cites it.

Do NOT load: `writing-room/`, `community/`, unrelated builds.

## Process
1. If the spec or `../builds/<slug>/` is missing, stop and say which.
2. Create the file with `node tools/new.mjs output <slug>`.
3. Record what shipped, where it lives, and how to use it.
4. For each acceptance criterion, record a result and evidence in the verification table.
5. Set `status: final`; update the pipeline table and decisions in `../STATE.md`.

## Outputs
- `<slug>.out.md` -> `production/outputs/`

## Check
- Every acceptance criterion in the spec has a row with a result and evidence; nothing is left blank.
- `node tools/doctor.mjs` passes (name `<slug>.out.md`, `status: final`).
- Any reusable component or standard found during the build is recorded in `../standards/`.
