---
title: Skill2Env Research Literature Review Spec
status: draft
created: 2026-12-28
updated: 2026-12-28
tags: [skill2env, research, scientific_computing]
---
## Spec — Skill2Env Research Literature Review

> Gate: build only after this is `status: approved`.

**Brief:** `production/briefs/skill2env-demo.brief.md`

## Summary

This spec generated from a research literature review workflow on climate change mitigation strategies. The Skill2Env pipeline decomposed the practitioner skill into verifiable workflow steps, configured task axes tailored to the research domain, and identified public assets for environment grounding.

## Requirements

1. **Workflow Decomposition** — Four independently verifiable steps covering the literature review lifecycle:
   - Topic definition with evidence traceability
   - Evidence search with source credibility verification
   - Synthesis into coherent recommendations
   - Validation against current best practices

2. **Task Axis Configuration** — Axes specifically tailored to research workflow:
   - **archetype**: researcher
   - **primary_verifier_pattern**: evidence_traceability
   - **complexity**: medium
   - **persona**: researcher
   - **tone**: academic
   - **requester_expertise**: domain_specialist

3. **Asset Grounding** — Public assets supporting the research environment:
   - `climate_change_papers`: Dataset of peer-reviewed papers on climate change mitigation
   - `research_methodology_guide`: Guidelines for traceable research workflows
   - `climate-literature-collection`: Pinned repo of relevant papers and datasets

4. **Acceptance Criteria** — Environment validity verification:
   - [ ] All four workflow steps have assigned verifier patterns
   - [ ] Task axes are plausibly aligned with the scientific computing domain
   - [ ] Grounded assets are publicly accessible and relevant to the topic
   - [ ] Verification patterns support independent step-by-step validation

## Build Plan

1. Parse the practitioner skill description
2. Identify natural decomposition points in the procedure
3. Assign verifier patterns per step (evidence_traceability, source_credibility, traceability_map, expert_review)
4. Sample task axis combinations specific to the research domain
5. Identify and catalog publicly accessible assets
6. Generate structured markdown specification

## Acceptance Criteria

- [ ] Workflow steps are independently verifiable
- [ ] Task axes are plausibly aligned with the research domain
- [ ] Grounded assets are publicly accessible and relevant
- [ ] Specification follows the Skill2Env output format