---
name: mattpocock-skills
description: Use when looking for an engineering workflow skill from mattpocock/skills or deciding which of its skills to import.
---

# mattpocock/skills index

Tags: index, engineering, planning, testing, review, multi-agent. Related notes: [design notes](../../design_assets/mattpocock-skills/README.md).
Pointers only; no upstream skill is copied here. All 39 skills below, at commit `558baad`, are under the [MIT License](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/LICENSE).

1. If the needed skill is already in this workspace under `skills/` or in the shared library, load that existing copy.
2. Otherwise, open the upstream link below and read the skill before recommending or importing it.
3. Import only approved additions, pinned to a commit, with the license, and without duplicating an existing skill.

## Already available (30)
See the imported engineering and productivity skills in the [skills index](../README.md) and use those local copies. The pinned upstream skills are in [skills/](https://github.com/mattpocock/skills/tree/558baad362af1352fb24c7998d758ba15ed8d581/skills) under `engineering/`, `in-progress/`, `productivity/` and `misc/`; for example, [git-guardrails-claude-code](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/misc/git-guardrails-claude-code/SKILL.md) is available locally as [git-guardrails](../git-guardrails/SKILL.md).

## Not yet in the shared library (9)
| Skill | What it does |
|---|---|
| [ask-matt](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/ask-matt/SKILL.md) | Router that recommends a skill or flow |
| [setup-matt-pocock-skills](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/setup-matt-pocock-skills/SKILL.md) | Configure tracker, labels, and docs location |
| [claude-handoff](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/in-progress/claude-handoff/SKILL.md) (in progress) | Hand off to a fresh background agent |
| [ea](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/in-progress/ea/SKILL.md) (in progress) | Executive assistant with memory |
| [setup-ts-deep-modules](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/in-progress/setup-ts-deep-modules/SKILL.md) (in progress) | Enforce deep TypeScript modules with dependency-cruiser |
| [migrate-to-shoehorn](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/misc/migrate-to-shoehorn/SKILL.md) | Migrate test type assertions to shoehorn |
| [scaffold-exercises](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/misc/scaffold-exercises/SKILL.md) | Create exercise directories |
| [grill-me](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/productivity/grill-me/SKILL.md) | Interview to sharpen a plan or design |
| [handoff](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/productivity/handoff/SKILL.md) | Compact a conversation into a handoff for another agent |

## Recommendation (synthesis)
- **[ask-matt](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/ask-matt/SKILL.md):** The only new import recommended now. It routes an agent to the right skill and describes the full flow from idea to retrospective, which helps several agents follow the same sequence. It is marked user-invoked upstream. Check that the skills it mentions match the local copies.
- **Do not re-import** the skills already available. Use `prototype` for Nseet glass UI and AGSL experiments, `tdd` and `code-review` for Android and Compose changes, and `to-tickets`, `implement-spec`, and `software-factory` for multi-agent work.
- **Skip the rest:** `handoff` and `claude-handoff` overlap the workspace's existing `handover` skill; upstream `handoff` also writes to the system temp directory. `grill-me` overlaps `grilling`. `setup-matt-pocock-skills` would add a separate tracker and document layout beside the workspace's own rules; consider it only if a project needs that configuration. The remaining miscellaneous and TypeScript-specific skills, and the other in-progress skills, have no clear current use.

Source: https://github.com/mattpocock/skills by Matt Pocock
License: MIT
