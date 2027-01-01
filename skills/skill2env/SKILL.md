---
name: skill2env
description: Decomposes practitioner skills into executable RL environments by breaking down multi-step procedures, identifying task axes (archetype, verifier pattern, complexity, persona, tone, requester expertise), and grounding in relevant public assets. Inspired by the Skill2Env pipeline for broadening agent training beyond narrow technical domains.
---

# Skill2Env: Practitioner-to-RL-Environment Pipeline

## Overview

This skill implements the core Skill2Env concept: given a practitioner-authored skill/task description, decompose it into a structured, executable RL environment specification. The pipeline:

1. **Workflow Decomposition** — Break the skill into distinct, verifiable steps
2. **Asset Grounding** — Identify relevant public datasets, documentation, or pinned repos
3. **Task Axis Diversification** — Sample combinations of archetype, primary verifier pattern, complexity, persona, tone, and requester expertise
4. **Environment Spec Generation** — Output a structured specification ready for environment instantiation

## When to Use

- You have a practitioner task description (literature review, marketing plan, security audit, financial model, etc.) and want to turn it into an RL environment
- You need to generate diverse task variations without arbitrary random attributes (axes are tailored to the workflow)
- You want to broaden agent training beyond software engineering domains

## Example

### Input Skill Description

```
Research workflow: Conduct a literature review on climate change mitigation strategies, evidence-traceability verification, researcher persona
```

### Generated Environment Spec

```yaml
skill: research_literature_review
domain: scientific_computing

workflow_steps:
  - id: 1
    name: topic_definition
    description: Define specific research question on climate change mitigation
    verifier: evidence_traceability
  - id: 2
    name: evidence_search
    description: Search for peer-reviewed papers and reports
    verifier: source_credibility
  - id: 3
    name: synthesis
    description: Synthesize findings into coherent recommendations
    verifier: traceability_map
  - id: 4
    name: validation
    description: Verify recommendations against current best practices
    verifier: expert_review

task_axes:
  archetype: researcher
  primary_verifier_pattern: evidence_traceability
  complexity: medium
  persona: researcher
  tone: academic
  requester_expertise: domain_specialist

asset_grounding:
  - type: dataset
    name: climate_change_papers
    purpose: evidence base for literature review
  - type: documentation
    name: research_methodology_guide
    purpose: guidelines for traceable research workflows
  - type: repo
    name: climate-literature-collection
    purpose: pinned repo of relevant papers and datasets

acceptance_criteria:
  - workflow steps are independently verifiable
  - task axes are plausibly aligned with the research domain
  - grounded assets are publicly accessible and relevant
```

## Structure

### Workflow Decomposition

The skill breaks down multi-step procedures into distinct, verifiable workflows. Each step includes:

- **id**: Unique step identifier
- **name**: Human-readable step name
- **description**: What the step accomplishes
- **verifier**: The primary verifier pattern for this step (evidence_traceability, source_credibility, traceability_map, expert_review, etc.)

### Task Axes

Task axes are specifically tailored to each workflow rather than arbitrary random attributes. The six axes are:

| Axis | Description | Example for Research Workflow |
|---|---|---|
| **archetype** | The practitioner role | researcher |
| **primary_verifier_pattern** | How the work is verified | evidence_traceability |
| **complexity** | Task difficulty level | medium |
| **persona** | Who is requesting/using the output | researcher |
| **tone** | Communication style | academic |
| **requester_expertise** | Requester's domain knowledge | domain_specialist |

### Asset Grounding

Identifies relevant public assets that ground the environment in reality:

- **dataset**: Named datasets, collections, or data sources
- **documentation**: Guides, methodology docs, or best-practice references
- **repo**: Pinned GitHub repos, collections, or code repositories

### Output Format

The skill generates a structured markdown environment specification that includes:

1. Skill name and domain
2. Workflow steps with verifiers
3. Task axis configuration
4. Asset grounding references
5. Acceptance criteria for environment validity

## How It Works

1. **Input** — Provide a skill description in the format: `[workflow description], [archetype/verifier/complexity/persona/tone/expertise]`
2. **Decomposition** — The skill identifies natural breakpoints in the procedure and assigns verifier patterns
3. **Axis Sampling** — Combinations of task axes are sampled specifically for the workflow type (e.g., research workflow → evidence-traceability verification + researcher persona)
4. **Asset Identification** — Relevant public assets are identified and listed for environment grounding
5. **Spec Output** — A complete environment specification markdown is generated

## Usage

This skill is designed to be called from the routing table or invoked directly. It produces a markdown file that can be saved to `production/specs/` or `writing-room/drafts/` for further processing.

**Example invocation pattern:** Use when you need to convert a practitioner task into an RL-ready environment specification with diverse, grounded task variations.