---
title: Skill2Env Data Journalism Spec
status: draft
created: 2026-12-28
updated: 2026-12-28
tags: [skill2env, research, data_journalism]
---
## Spec — Skill2Env Data Journalism

**Brief:** `production/briefs/skill2env-demo.brief.md`

## Summary

Data journalism workflow on climate change impacts, illustrating how the Skill2Env pipeline adapts to different research sub-domains with appropriately different task axes.

## Requirements

1. **Workflow Decomposition** — Four verifiable data journalism steps:
   - Topic definition with news relevance verification
   - Data acquisition with source credibility check
   - Analysis and visualization planning with traceability mapping
   - Publication review with audience engagement validation

2. **Task Axis Configuration** — Axes tailored to data journalism:
   - **archetype**: data_journalist
   - **primary_verifier_pattern**: news_value
   - **complexity**: medium
   - **persona**: editor
   - **tone**: investigative
   - **requester_expertise**: newsroom_specialist

3. **Asset Grounding** — Public assets for data journalism environment:
   - `climate_impacts_data`: Dataset of climate change impact metrics and trends
   - `data_journalism_guide`: Guidelines for data-driven news stories
   - `news-lit-collection`: Pinned repo of data journalism examples and tools

4. **Acceptance Criteria** — Environment validity:
   - [ ] All four workflow steps have assigned verifier patterns
   - [ ] Task axes are plausibly aligned with the data journalism domain
   - [ ] Grounded assets are publicly accessible and news-relevant
   - [ ] Verification patterns support journalism-specific independent validation

## How This Differs from the Previous Specs

| Aspect | Research Spec | Policy Analysis | Data Journalism |
|---|---|---|---|
| **archetype** | researcher | policy_analyst | data_journalist |
| **primary_verifier_pattern** | evidence_traceability | policy_relevance | news_value |
| **complexity** | medium | high | medium |
| **persona** | researcher | government_affairs | editor |
| **tone** | academic | regulatory | investigative |
| **requester_expertise** | domain_specialist | legislative_specialist | newsroom_specialist |

This three-spec set demonstrates the Skill2Env core capability: the same base research topic (climate change) generates three distinct, plausible RL environments by varying the task axis combinations specifically for each workflow subtype.