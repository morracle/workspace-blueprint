---
title: "mattpocock/skills design notes"
status: draft
created: 2027-01-02
updated: 2027-01-02
tags: [engineering, agents, prototyping, components, multi-agent]
skills: [mattpocock-skills]
---

# mattpocock/skills

- **Source:** https://github.com/mattpocock/skills — [README](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/README.md) and [skill router](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/ask-matt/SKILL.md), by Matt Pocock.
- **License:** MIT, Copyright (c) 2026 Matt Pocock. [LICENSE](https://github.com/mattpocock/skills/blob/558baad362af1352fb24c7998d758ba15ed8d581/LICENSE).
- Discovered through [@csaba_kissi's X post](https://x.com/csaba_kissi/status/2138931345061715979); reviewed 2027-01-02.

## What it is
A collection of small, composable engineering skills for coding agents. It is not a visual design resource: the pages read here do not teach visual hierarchy, color, or UI motion. The points below cover the design of software and of collaborative agent work.

## Principles and patterns
- **Visual hierarchy, motion, layout, color:** Not covered by the repository pages reviewed. Use the other four resources in this import for those.
- **Interaction:** Agree on the change before building it. Have the agent ask detailed questions first. When a question can only be settled by seeing a UI or running logic, build a throwaway prototype, hand its findings back, and continue.
- **Component structure:** Prefer deep modules: a lot of functionality behind a simple interface. Name things with a shared domain glossary, and record hard decisions as architecture decision records.
- **Feedback:** Work in small steps. Write a failing test, make it pass, then refactor. Close with a review against both the repository standards and the spec.
- **Skill structure:** Keep each skill small and independently adaptable. The main flow is: interview, optional prototype, spec, tickets, implementation, review, then a retrospective that improves the agent's environment.
- **Pull requests:** Keep the description small, with before-and-after evidence.

## Install and downloads
```bash
npx skills@latest add mattpocock/skills -a <agent>
```

Thirty of these skills are already in this workspace; see [skills/README.md](../../skills/README.md). Do not reinstall them.

The installer lets you choose individual skills. Plugins update themselves; the `npx skills` route copies editable files. The README says to pick one installation method per agent to avoid duplicates. Upstream recommends running `/setup-matt-pocock-skills` once per repository.

## Adaptation notes (synthesis)
- **Nseet (native Kotlin, no AndroidX):** Use a throwaway prototype to settle a glass UI or reminder interaction before changing the app. Keep native Android Views behind simple modules, and put UI terms such as reminder states in a glossary.
- **AGSL shaders:** Treat shader experiments as prototypes that answer one question. Keep only the findings and the approved effect, and review shader changes against both the spec and existing code standards.
- **Jetpack Compose:** Separate reusable screen components from one-off ones, and use test-driven slices for state changes. Write tickets as vertical slices with blocking dependencies.
- **Multi-agent systems:** Use the existing implementation and review skills so parallel agents work on independent tickets. Pass context between agents through handoff documents that point to specs instead of copying them.

See the [index skill](../../skills/mattpocock-skills/SKILL.md) for the imported skills and links to the upstream skills not yet imported.
