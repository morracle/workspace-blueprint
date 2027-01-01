---
name: to-spec
description: "Use when the user wants the current conversation turned into a spec and saved to the project's spec location or issue tracker, by synthesizing what has already been discussed without a new interview."
---


This skill takes the current conversation context and codebase understanding and produces a spec. Do NOT interview the user; just synthesize what you already know.

Determine where specs and tickets are stored before starting. Use the tracker the user names, or the one configured in the workspace's entry map or the current project's context file (or in docs/agents/issue-tracker.md, if present). If none is configured, use local Markdown files in the current project, following its existing folder and file conventions. Fetch hosted issues through whatever connector, CLI or API is available. Follow the workspace's rules for external writes.

## Process

1. Explore the repo to understand the current state of the codebase, if you haven't already. Use the project's domain glossary vocabulary throughout the spec, and respect any ADRs in the area you're touching.

2. Sketch out the seams at which you're going to test the feature. Existing seams should be preferred to new ones. Use the highest seam possible. If new seams are needed, propose them at the highest point you can. The fewer seams across the codebase, the better - the ideal number is one.

Check with the user that these seams match their expectations.

3. Write the spec using the template below, then save it to the location the workspace defines for specs, or publish it to the project issue tracker if that is the configured destination. On an issue tracker, apply the `ready-for-agent` triage label - no need for additional triage. Keep any required filename, frontmatter and approval status of the destination: saving a spec does not approve it.

<spec-template>

## Problem Statement

The problem that the user is facing, from the user's perspective.

## Solution

The solution to the problem, from the user's perspective.

## User Stories

A LONG, numbered list of user stories. Each user story should be in the format of:

1. As an <actor>, I want a <feature>, so that <benefit>

<user-story-example>
1. As a mobile bank customer, I want to see balance on my accounts, so that I can make better informed decisions about my spending
</user-story-example>

This list of user stories should be extremely extensive and cover all aspects of the feature.

## Implementation Decisions

A list of implementation decisions that were made. This can include:

- The modules that will be built/modified
- The interfaces of those modules that will be modified
- Technical clarifications from the developer
- Architectural decisions
- Schema changes
- API contracts
- Specific interactions

Do NOT include specific file paths or code snippets. They may end up being outdated very quickly.

Exception: if a prototype produced a snippet that encodes a decision more precisely than prose can (state machine, reducer, schema, type shape), inline it within the relevant decision and note briefly that it came from a prototype. Trim to the decision-rich parts, not a working demo, just the important bits.

## Testing Decisions

A list of testing decisions that were made. Include:

- A description of what makes a good test (only test external behavior, not implementation details)
- Which modules will be tested
- Prior art for the tests (i.e. similar types of tests in the codebase)

## Out of Scope

A description of the things that are out of scope for this spec.

## Further Notes

Any further notes about the feature.

</spec-template>

---

Source: [skills/engineering/to-spec](https://github.com/mattpocock/skills/tree/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/to-spec) by Matt Pocock, MIT License (see [LICENSE](LICENSE)). Adapted for use across AI assistants and projects.
