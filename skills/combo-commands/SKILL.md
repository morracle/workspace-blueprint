---
name: combo-commands
description: "Use when Morad or another bot uses a short verb trigger such as \"ingest\", \"distill\", \"scaffold\" or \"port\", says \"combo command\" or \"command combo\" (list all commands), or asks what a combo command means. This is the combo library: each command encodes a fixed string of tasks so it runs without a long explanation."
---

# Combo Commands

The combo library. Defined by Morad on 2027-01-02.
Tags: combo-commands, triggers, workflows, orchestration

## What a combo command is
A short verb trigger (Morad described it as two-word; the examples are single verbs such as ingest, distill, scaffold and port) that encodes a fixed string of tasks for bots and agents, so nobody has to explain the workflow each time.
- Usage: `<command> <target>`, for example `ingest https://example.com`.
- Each command has a number, a short verb-phrase name, a one-line meaning, an example usage, ordered steps, what done looks like, and where the output goes.
- The bot running a command still follows its own job card and the shared [permissions](../../_shared/bots/permissions.md) and job cards in `_shared/bots/`. A combo command never overrides an approval rule.
- Adding a new command: give it the next number, use the same fields, and get Morad's approval (it's a change to a shared skill).

## Index
| # | Command | Meaning | Example usage | Status |
|---|---|---|---|---|
| 1 | ingest | Collect information from any website or repo, parse the valuable content, extract design aspects and skills, save them into the workspace folder structure (design_assets/ and skills/), and index them for reuse by current and future projects and bots. | `ingest https://example.com` | defined |
| 2 | combo command (also "command combo") | List every combo command in the library, each with a one-line description, so the user can pick one without explaining again. This is a meta-command for discovering commands. | `combo command` | defined |
| – | distill | Named as an example; not yet defined | – | placeholder |
| – | scaffold | Named as an example; not yet defined | – | placeholder |
| – | port | Named as an example; not yet defined | – | placeholder |

---
## 1. ingest
Morad's definition, verbatim: "collect information from any website or repo, parse valuable content, extract design aspects and skills, save into the workspace folder structure (design_assets/ and skills/), and index for reuse by current and future projects and bots."
Usage: `ingest <url or repo>`, optionally naming the projects to adapt it for.

Steps (the breakdown is synthesis from that definition):
1. **Check first.** Search the shared skill library, section 11 of the shared `agent-skills-brain` skill, and the workspace `design_assets/` and `skills/` folders for an existing entry, and update it rather than duplicate it.
2. **Collect.** Fetch the site pages or clone the repo. Record the source URL, author, date and license.
3. **Parse.** Keep only content that can be reused. Drop marketing copy and filler.
4. **Extract design aspects:** visual hierarchy, motion, layout, color, typography, interaction and component structure.
5. **Extract skills:** reusable workflows, code patterns, install commands, and any SKILL.md files. Don't copy a third-party skill in full unless its license allows it and Morad approves the import. Otherwise point to it.
6. **Adapt.** Add short notes, marked as synthesis, on how it applies to current projects (for example the Nseet Android glassy UI, AGSL shaders, Jetpack Compose, multi-agent systems).
7. **Save into the workspace structure:**
   - `design_assets/<source-slug>/README.md` for design principles and patterns, with YAML frontmatter containing `title`, `status`, `created` and `updated`.
   - `skills/<source-slug>/SKILL.md` for skills or pointer indexes, with YAML frontmatter containing name and a description that starts "Use when…".
   - Use lowercase kebab-case names, following the workspace naming rules in [CLAUDE.md](../../CLAUDE.md#naming-conventions) and section 10 of the shared `agent-skills-brain` skill.
8. **Index.** Add a row to the relevant index (design_assets README, skills index, or library entry) so any bot can find it. Include a one-line summary and the source.
9. **Report.** Give a concise summary of what was learned and where each file was saved, and flag anything that couldn't be accessed.

Done when every file has a source and license, nothing is duplicated, the index is updated, and the summary has been delivered.

Permissions:
- Reading and drafting are always fine.
- Agent Skills Brain drafts the files and hands workspace placement to Grok Bot in the [handoffs.md](../../_shared/bots/handoffs.md) format (goal, inputs, done-when, output location, open questions). Bots whose job card allows workspace writes save directly.
- Publishing, or a paid or licensed download, needs Morad's approval.

First use: 2027-01-02, on five design resources from @csaba_kissi (x.com/csaba_kissi/status/2138931345061715979).

---
## 2. combo command
Aliases: "command combo"
Meaning: a meta-command for discovering commands. When the user says it, list ALL combo commands collected so far, each with a one-line description, so they can pick the right one without explaining it again.
Usage: `combo command` or `command combo`, with nothing after it.

Steps:
1. Load this skill and read the Index table, which is the single source of truth. Don't answer from memory.
2. Reply with every defined command, in number order, one per line, formatted as `<#>. <name>: <one-line meaning>. Example: <usage>`. Include this command too.
3. Add any placeholder commands, such as distill, scaffold and port, on a short final line that says they aren't defined yet.
4. Don't run any command. Stop and wait for the user to pick one.

Done when: the user has the full, current list in one message, and nothing has been run.

Example reply:
> 1. ingest: collect from a site or repo, extract design aspects and skills, save them to design_assets/ and skills/, and index them for reuse. Example: `ingest https://example.com`
> 2. combo command: list all combo commands. Example: `combo command`
> Not defined yet: distill, scaffold, port.

## Retrieval prompts
- "What does ingest mean?" → 1. ingest
- "What are combo commands?" → What a combo command is
- "List the combo commands", "combo command", or "command combo" → 2. combo command, then the Index
- "Add a new combo command" → What a combo command is, last bullet
