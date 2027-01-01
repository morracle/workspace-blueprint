---
title: Skill2Env Demo — Research Literature Review
status: approved
created: 2026-12-28
updated: 2026-12-28
tags: [skill2env, demo, research]
---
## Brief — Skill2Env Demonstration

**Problem:** Need to convert a practitioner research workflow into an executable RL environment with diverse, grounded task variations.

**Goal:** Demonstrate the Skill2Env pipeline by generating an environment specification from a research literature review skill description.

**Scope:**
- Input: Research literature review workflow on climate change mitigation
- Output: Structured environment spec with workflow steps, task axes, and asset grounding
- Domains covered: Scientific computing (non-engineering)

**Constraints:**
- Task axes must be tailored to the workflow (not arbitrary)
- Assets must be publicly accessible and relevant
- Workflow steps must be independently verifiable

**Success Criteria:**
- [ ] Environment spec generated with all required sections
- [ ] Four workflow steps with appropriate verifier patterns
- [ ] Task axes configured for research domain
- [ ] At least three asset grounding references identified

**Next Step:** Run the skill2env skill with the research workflow input to generate the environment specification.