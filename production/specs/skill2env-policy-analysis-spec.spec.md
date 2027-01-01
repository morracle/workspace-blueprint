---
title: Skill2Env Policy Analysis Spec
status: draft
created: 2026-12-28
updated: 2026-12-28
tags: [skill2env, research, policy_analysis]
---
## Spec — Skill2Env Policy Analysis

**Brief:** `production/briefs/skill2env-demo.brief.md`

## Summary

Policy analysis workflow on climate change mitigation, with a different task axis combination than the research literature review spec. Demonstrates how the same workflow type can generate distinct environment configurations.

## Requirements

1. **Workflow Decomposition** — Four verifiable policy analysis steps:
   - Topic definition with policy relevance verification
   - Stakeholder analysis with source credibility check
   - Recommendation synthesis with traceability mapping
   - Implementation feasibility validation with expert review

2. **Task Axis Configuration** — Axes tailored to policy analysis (different from pure research):
   - **archetype**: policy_analyst
   - **primary_verifier_pattern**: policy_relevance
   - **complexity**: high
   - **persona**: government_affairs
   - **tone**: regulatory
   - **requester_expertise**: legislative_specialist

3. **Asset Grounding** — Public assets for policy environment:
   - `climate_policy_database`: Dataset of existing climate policies and regulations
   - `stakeholder_mapping_guide`: Guidelines for identifying and analyzing stakeholders
   - `policy-lit-collection`: Pinned repo of policy documents and case studies

4. **Acceptance Criteria** — Environment validity:
   - [ ] All four workflow steps have assigned verifier patterns
   - [ ] Task axes are plausibly aligned with the policy analysis domain
   - [ ] Grounded assets are publicly accessible and policy-relevant
   - [ ] Verification patterns support policy-specific independent validation

## How This Differs from the Research Spec

| Aspect | Research Spec | Policy Analysis Spec |
|---|---|---|
| **archetype** | researcher | policy_analyst |
| **primary_verifier_pattern** | evidence_traceability | policy_relevance |
| **complexity** | medium | high |
| **persona** | researcher | government_affairs |
| **tone** | academic | regulatory |
| **requester_expertise** | domain_specialist | legislative_specialist |

This demonstrates the Skill2Env principle: same workflow type (policy/research), different axis combinations produce distinct, plausible environments.