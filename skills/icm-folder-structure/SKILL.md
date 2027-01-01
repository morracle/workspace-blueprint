---
name: icm-folder-structure
description: Set up, restructure or audit a project or workspace so AI agents load the right context from folders and markdown instead of one giant prompt. Use when creating a new project structure for agents, deciding where a file, note or skill belongs, onboarding an agent into a project, handing work between agents or sessions, or checking whether a workspace follows Interpretable Context Methodology (ICM, "folders over agents") by Jake Van Clief.
---

# ICM folder structure

ICM (Interpretable Context Methodology) makes the folder structure the agent architecture. One agent, reading the right files at the right moment, does the work that would otherwise need a framework. Numbered folders give the order, the hierarchy decides what gets loaded, and plain files on disk hold the state. This skill follows Jake Van Clief's own material: the paper (arXiv:2603.16021), his ICM repo and his `icm-architect` skill.

## Core rules

1. **One folder, one job.** Each folder does one step or holds one kind of thing, and says so in a file inside it. The structure is the documentation.
2. **Small entry file.** The root entry file says where you are, where things live and where to go for task X. Keep it under about 60 lines. It routes and holds no content.
3. **One canonical entry file.** Use `AGENTS.md` as the map. Any tool that looks for another name (`CLAUDE.md`, `GEMINI.md`) gets a one-line pointer such as `@AGENTS.md`, never a second copy. If a workspace already treats `CLAUDE.md` as canonical, keep that and make `AGENTS.md` the pointer. Either way there is one map.
4. **Numbering encodes order** where sequence matters: `01_`, `02_`, ...
5. **Every working folder has a contract** in its `CONTEXT.md`: inputs, process, outputs, check.
6. **Factory vs product.** Stable reference material (voice, rules, standards, templates, skills) lives apart from per-run artifacts (drafts, outputs). References constrain the work; artifacts are what gets worked on.
7. **Every step ends at a check** by a person, a script or a small model. Nothing moves on until the check passes.
8. **Load only what the step needs.** Aim for under about 8,000 tokens per step. Prevent bloat rather than compress it.
9. **One home per fact.** Link, don't copy. Routing files point to content and never hold it.
10. **Status lives on disk.** Read it from which outputs exist and from a status line in the file itself.
11. **New work is a copy of a template,** not a blank page.
12. **Don't over-structure.** The ladder is chat, then a saved prompt or skill, then folders. Build a workspace only for work that repeats.

## Layout

```
project/
  AGENTS.md              # entry map: identity, folder map, routing table, the one rule
  CLAUDE.md              # one-line pointer to AGENTS.md (or the reverse, see rule 3)
  CONTEXT.md             # the pipeline or record shape on one screen; task routing
  stages/                # only for repeating, sequential work
    01_<stage>/
      CONTEXT.md         # stage contract
      references/        # stage-only reference material (factory)
      output/            # this stage's artifacts (product); next stage reads here
    02_<stage>/ ...
  _shared/               # factory: voice, rules, standards, design system
  skills/                # bundled skills: <skill-name>/SKILL.md (+ rules/, scripts/)
  _templates/            # blank starters for new runs, records or projects
  _tools/                # small scripts the stages call, plus link/structure checks
  _archive/              # retired material; never deleted silently
  setup/questionnaire.md # optional: one-time setup that configures the factory
```

Not every project needs stages. Pick the form that fits the repeating unit:

| Form | Use when | Shape |
|---|---|---|
| Pipeline | The same steps run again and each run produces a deliverable | numbered `stages/`, each with a contract and `output/` |
| Record library | Records accumulate and get looked up (clients, sessions, projects) | `records/<slug>/`, each copied from `_templates/`, with a status line |
| Knowledge bundle | The product is navigable knowledge | linked notes with typed frontmatter, layered for loading |
| Context map | The subject is an organization | node cards linked by consumes/produces |
| System map | The subject is a codebase or tree that agents will edit | object and process cards plus an impact index |

Several projects under one root form an "umbrella". Each keeps its own entry file and contracts. Shared factory material sits once at the root, and projects link to it.

## The root files

### Entry map (`AGENTS.md`)

```markdown
# <Project name>

<One sentence: what this project is and what leaves it.>

## Where things live
| Folder | What it holds |
|---|---|
| `stages/` | the pipeline, in execution order |
| `_shared/` | factory: rules and reference that never change per run |
| `skills/` | reusable procedures, loaded only when a route names them |
| `_templates/` | blank starters; new work is a copy |
| `_archive/` | retired material |

## Route by task
| Task | Go to | Load | Do NOT load | Skills |
|---|---|---|---|---|
| <task> | `stages/01_<name>/CONTEXT.md` | <minimal files> | <what to skip> | <skill or -> |

## Naming
- folders/files: lowercase-with-hyphens; stages: NN_<name>
- outputs: <topic-slug>-<artifact-type>.md

## The one rule
Nothing moves to the next stage until the last one's check passes.
```

### Project context (`CONTEXT.md`)

```markdown
# <Project name> - <pipeline or records>

Flow: <plan, make, check, ship - in this project's words>.

| Stage / area | Job |
|---|---|
| `01_<name>` | <five words> |

Factory (stable, every run): `_shared/<files>`, `skills/<names>`
Product (new each run): each stage's `output/`
Status: a stage is complete when its `output/` holds an artifact and its check passed.
```

### Stage contract (`stages/NN_<name>/CONTEXT.md`)

```markdown
# NN_<stage> - <job in five words>

One job: <the single thing this stage does>.

## Inputs
- Working (this run): `../NN-1_<prev>/output/<file>`
- Reference (every run): `../../_shared/<rules>.md`
- Skill (if needed): `../../skills/<name>/SKILL.md`

Do NOT load: <other stages' references, earlier runs, the whole _shared/ folder>.

## Process
1. If an input is missing or empty, stop and say which.
2. <Transform, following the references. A step that is code names its command.>
3. Save to output/.

## Outputs
- `<artifact>.md` -> `output/`

## Check
<One concrete act: a person reads it aloud / a script verifies X / a small model answers Y.>
Edit the output in place; the next stage reads whatever is here.
```

Keep `CONTEXT.md` files under about 80 lines and reference files under about 200. If a contract grows, move the detail into a reference file and point to it.

## Routing rules

- Route before you read. Use the entry map's table, and don't scan the whole tree.
- Follow the layers down and stop when you have enough: entry map (where am I), then project CONTEXT.md (where do I go), then stage contract (what do I do), then only the references and inputs the contract lists.
- Contracts name exact relative paths, split into working (this run) and reference (every run), and may name a section of a file.
- References point forward only. If A needs B, A links to B and B does not link back to A.
- Naming conventions belong in the map so files can be found by name.

## Where skills go

- **One skills home per project or workspace:** `skills/<skill-name>/SKILL.md`, with optional `rules/` and `scripts/`. A skill used by several projects lives once in the shared root `skills/`, and project maps link to it.
- Skills load only when a route or a stage contract names them, never all at once.
- **Depositing a skill or lesson:** when a procedure is worked out, or the same fix is made twice, write it into the skill or the source file that caused it (contract, voice, rules). Editing an output fixes one run; editing the source fixes every future run. Then add the skill to the routing rows or Inputs lists where it applies.
- One job per skill. Keep project-specific rules beside skills, not inside them.

## State and handoffs

- A stage hands off through its `output/` folder. The next stage reads that folder, including any human edits made there.
- Pipeline status comes from scanning `stages/*/output/` and any check results.
- If you keep a running state or handover note (current focus, decisions, next step), treat it as a working artifact with one home. Link to it from the entry map, and don't let it duplicate `CONTEXT.md` or the stage outputs.
- Session end: update the state note and leave exact paths, commands and the next step for the next agent.

## Session start: how an agent reads the structure

1. Read the root entry file (`AGENTS.md`, or the pointer file that leads to it).
2. In an interactive session, if the map names an active handover or state note, read it and open only the files it lists. Repeating jobs and routines start with only their own instructions and state file.
3. Match the task to a routing row. Go to the named project or stage and read its `CONTEXT.md`.
4. Load only the inputs, references and skills the contract lists. Skip what it says to skip.
5. Do the work, write outputs where the contract says, run the check, and stop there for review.
6. If no row fits, ask. If the task will recur, propose a new row.

## Audit checklist

- [ ] Exactly one canonical entry map; other entry-file names are one-line pointers.
- [ ] The entry map is short, routes, and holds no content.
- [ ] Every working folder has a `CONTEXT.md` contract with inputs, process, outputs and check.
- [ ] Stage folders are numbered where order matters, and each hands off through `output/`.
- [ ] Factory material (`_shared/`, references, skills) is separate from per-run outputs.
- [ ] Skills sit in one `skills/` home and are referenced where needed, not loaded globally.
- [ ] No fact lives in two places; routing files carry no content.
- [ ] Every link and input path resolves.
- [ ] Status can be read from disk.
- [ ] New runs, records or projects start from a template.
- [ ] One contract plus its inputs stays under about 8,000 tokens.
- [ ] Walk test: a fresh agent with no memory can tell where it is and where to go for a task within the entry file plus at most two more reads.
- [ ] Restructuring: inventory first, find what refers to each file, propose the moves, get approval, then copy, verify and remove. Archive rather than delete.
