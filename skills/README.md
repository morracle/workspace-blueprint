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

## Imported engineering and productivity skills

From [mattpocock/skills](https://github.com/mattpocock/skills/tree/558baad362af1352fb24c7998d758ba15ed8d581) by Matt Pocock, under the MIT License. Each folder keeps its attribution, helper files and a copy of the license.

When using these skills here:

- Load only the skill the task needs, plus any skill it links to. CLAUDE.md and [_shared/operating-rules.md](../_shared/operating-rules.md) take precedence.
- Resolve project-level paths against the current project, read from its CONTEXT.md. In production, follow the stage contract.
- Specs go to production/specs/<slug>.spec.md (use node tools/new.mjs spec <slug>) or projects/<project>/specs/; research goes to the project's RESEARCH.md; articles go to writing-room/drafts/.
- Tickets, decision maps and learning material live inside the current project, never as subfolders of a file-only production stage. Keep the destination's frontmatter and approval rules.
- Existing handover, inbox-triage and maintenance-loop skills keep their jobs. Run maintenance-loop before handing over software work.

| Skill | Use when |
|---|---|
| [code-review](code-review/SKILL.md) | Review a branch or changes against standards and the spec |
| [codebase-design](codebase-design/SKILL.md) | Design deep modules and their interfaces |
| [diagnosing-bugs](diagnosing-bugs/SKILL.md) | Diagnose a hard bug, intermittent failure or performance regression |
| [domain-modeling](domain-modeling/SKILL.md) | Sharpen domain terminology, glossaries and architecture decisions |
| [git-guardrails](git-guardrails/SKILL.md) | Set up hooks that block destructive git commands |
| [grill-with-docs](grill-with-docs/SKILL.md) | Stress-test a project plan and record glossary terms and decisions |
| [grilling](grilling/SKILL.md) | Stress-test a plan, decision or idea through an interview |
| [implement](implement/SKILL.md) | Implement a spec or ticket with tests, a commit and a review |
| [implement-spec](implement-spec/SKILL.md) | Implement a whole ticketed spec on an integration branch |
| [improve-codebase-architecture](improve-codebase-architecture/SKILL.md) | Find and review opportunities to deepen a codebase's modules |
| [loop-me](loop-me/SKILL.md) | Design a workflow for a recurring activity (beta upstream) |
| [perfect-docs](perfect-docs/SKILL.md) | Write or audit documentation for a library or API (beta upstream) |
| [pr](pr/SKILL.md) | Write a pull request body with evidence and merge risk |
| [prototype](prototype/SKILL.md) | Build a throwaway prototype to answer a logic or UI question |
| [research](research/SKILL.md) | Research a topic from primary sources and save cited findings |
| [retro](retro/SKILL.md) | Hold a retrospective to improve the agent's environment |
| [software-factory](software-factory/SKILL.md) | Design a system of agents that processes software tasks (beta upstream) |
| [tdd](tdd/SKILL.md) | Build a feature or fix a bug test-first |
| [teach](teach/SKILL.md) | Teach a topic over multiple sessions |
| [to-questionnaire](to-questionnaire/SKILL.md) | Write a questionnaire for someone who holds missing knowledge |
| [to-spec](to-spec/SKILL.md) | Turn a discussion into a specification |
| [to-tickets](to-tickets/SKILL.md) | Split a spec into vertical, dependency-ordered tickets |
| [triage](triage/SKILL.md) | Triage incoming bugs, feature requests and external pull requests |
| [wait-what](wait-what/SKILL.md) | Re-explain the last message more clearly |
| [wayfinder](wayfinder/SKILL.md) | Plan a large, uncertain effort through decision tickets |
| [wizard](wizard/SKILL.md) | Create an interactive wizard for steps only a human can perform |
| [writing-beats](writing-beats/SKILL.md) | Build an article from raw material as branching beats (beta upstream) |
| [writing-for-agents](writing-for-agents/SKILL.md) | Write or edit skills, agent maps or context documents |
| [writing-fragments](writing-fragments/SKILL.md) | Collect raw writing fragments before structuring (beta upstream) |
| [writing-shape](writing-shape/SKILL.md) | Shape raw material into an article paragraph by paragraph (beta upstream) |

## Design skills

From [luongnv89/sleek-ui](https://github.com/luongnv89/sleek-ui/tree/b03c050b2e9abf946219a6da92856a5e8069a509) by Luong Nguyen, under the Apache License 2.0. Each folder keeps its attribution and a copy of the license. Research notes: [design_assets/research/sleek-ui/](../design_assets/research/sleek-ui/README.md).

| Skill | Use when |
|---|---|
| [apply-design-system](apply-design-system/SKILL.md) | Re-skin an app or site from a design-system file or URL, mapped onto the project's own theme (written by us, inspired by sleek-ui) |
| [design-extractor](design-extractor/SKILL.md) | Turn a screenshot or website into a reusable design-system JSON and apply prompt (adapted from sleek-ui) |

## Resources discovered through @csaba_kissi

Original summaries and pointer indexes written for this workspace, from [@csaba_kissi's X post](https://x.com/csaba_kissi/status/2138931345061715979). Each one links to its design notes.

| Skill | Use when |
|---|---|
| [useanimations](useanimations/SKILL.md) | Choose and add animated icons or icon-button micro-interactions on web, Android or Compose ([useAnimations](https://useanimations.com), MIT) |
| [diagram-design](diagram-design/SKILL.md) | Create or redraw a self-contained HTML/SVG diagram using the [upstream diagram-design skill](https://github.com/cathrynlavery/diagram-design) (MIT) |
| [mattpocock-skills](mattpocock-skills/SKILL.md) | See which [mattpocock/skills](https://github.com/mattpocock/skills) (MIT) skills are not yet imported and whether to import them; pointer index only |
| [modern-web-guidance](modern-web-guidance/SKILL.md) | Find and apply Chrome's web platform guides, or translate an accessible web pattern into Android UI ([GoogleChrome/modern-web-guidance](https://github.com/GoogleChrome/modern-web-guidance), Apache-2.0 code and CC BY 4.0 docs) |
| [minimal-gallery](minimal-gallery/SKILL.md) | Turn a few curated references from [Minimal Gallery](https://minimal.gallery) into an original visual brief (our own notes; the site is personal use only) |

## Combo commands

| Skill | Use when |
|---|---|
| [combo-commands](combo-commands/SKILL.md) | Morad or another bot uses a short trigger such as `ingest`, or asks to list or explain the combo commands (defined by Morad on 2027-01-02) |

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
