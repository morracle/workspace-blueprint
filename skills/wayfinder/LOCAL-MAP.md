# Local Markdown layout for wayfinder

Use this layout when no hosted tracker is configured. If the project already has a location for maps, use that location with the same file conventions.

- **Map**: `<project>/wayfinder/<effort>/map.md`, with the Destination, Notes, Decisions so far, Not yet specified and Out of scope sections from [SKILL.md](SKILL.md).
- **Child ticket**: `<project>/wayfinder/<effort>/issues/<NN>-<slug>.md`, one file per ticket, numbered from `01`. Start with an H1 containing the ticket title, followed by the question.
- **Type**: a `Type:` line near the top: `research`, `prototype`, `grilling`, or `task`.
- **Status**: a `Status:` line: `open`, `claimed`, or `resolved`. A ticket ruled out of scope is `resolved` and linked from the map's Out of scope section.
- **Blocking**: a `Blocked by: <NN>, <NN>` line, or `Blocked by: none`. Write blocking edges after creating the tickets.
- **Frontier**: scan the ticket files for those that are `open`, unclaimed, and whose blockers are all `resolved`; the first by number wins.
- **Claim**: re-read the ticket, set `Status: claimed`, add `Claimed by: <agent or user>`, and save before any work.
- **Resolve**: append the answer under an `## Answer` heading, set `Status: resolved`, and add a link with a one-line gist under the map's `## Decisions so far`.
- **Research**: save findings in `<project>/wayfinder/<effort>/research/<name>.md` and link them from the ticket.

Re-read the map before every edit so concurrent sessions do not overwrite each other. Follow any frontmatter rules the destination folder requires.
