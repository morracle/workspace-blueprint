---
title: "Diagram Design notes"
status: draft
created: 2027-01-02
updated: 2027-01-02
tags: [design, diagrams, layout, color, architecture, multi-agent]
skills: [diagram-design]
---

# Diagram Design

- **Source:** https://diagramdesign.dev — [repository](https://github.com/cathrynlavery/diagram-design), [upstream skill](https://github.com/cathrynlavery/diagram-design/blob/d11bed3ec1e1da14d7c35999b493090a4f28f69a/skills/diagram-design/SKILL.md), by Cathryn Lavery.
- **License:** MIT. Bundled icons and fonts have their own terms, including MIT (Tabler Icons and others), CC0 (Simple Icons), and SIL OFL 1.1 (Instrument Serif outlines); brand logos remain trademarks. See [third-party licenses](https://github.com/cathrynlavery/diagram-design/blob/d11bed3ec1e1da14d7c35999b493090a4f28f69a/THIRD_PARTY_LICENSES.md).
- Discovered through [@csaba_kissi's X post](https://x.com/csaba_kissi/status/2138931345061715979); reviewed 2027-01-02.
- **Skill:** [skills/diagram-design/SKILL.md](../../skills/diagram-design/SKILL.md)

## What it is
An agent skill that draws 54 kinds of editorial diagrams as a single self-contained HTML file with inline SVG. It can match a brand from a website or local design system and redraw existing draw.io, Mermaid, Excalidraw, and PlantUML diagrams.

## Principles and patterns
- **Visual hierarchy:** Use type weight and grouping to carry meaning. Delete elements before adding more: merge nodes that always travel together, and remove lines when the layout already shows the relationship. Use a table if a table communicates as well.
- **Layout:** Each diagram type has its own layout rules. Choose a semantic pattern first for behavior, then the visual type. Default budget: 9 nodes, 12 arrows, 2 accent elements, 2 callouts; split anything larger into overview and detail. Place geometry on a 4 px grid. Use orthogonal connectors, keep them from crossing unrelated boxes, and keep labels off the lines.
- **Color:** One accent points to one or two focal elements. Everything else uses neutral semantic roles: `paper`, `ink`, `muted`, `soft`, `rule`, with `link` for external calls. Restyle by changing the tokens, not individual shapes.
- **Typography:** Separate roles for headings, node names, and technical labels. Use monospace only for technical content.
- **Motion:** Static by default. Optional modes are `reveal`, `step`, and `loop`. Animation may explain the diagram but must not carry meaning missing from the static version. Reduced motion, printing, and no JavaScript all show the complete figure.
- **Interaction:** An optional interactive template for architecture and data-flow diagrams supports hover, keyboard focus, pinning, and filtering. The whole graph must remain readable without JavaScript.
- **Component structure:** Start from a template (light, dark, full editorial, motion, or interactive). Every diagram has an SVG `role="img"` with a title and description. When importing, preserve the content and relationships, discard old styling, and report what was merged or dropped.

## Install and code patterns
For approved installs only. The copy command runs from a checkout of the upstream `cathrynlavery/diagram-design` repository; this workspace's `skills/diagram-design/` is only a pointer and does not contain these files.

```bash
npx skills add cathrynlavery/diagram-design
cp skills/diagram-design/assets/template.html my-diagram.html
```

Run checks from the installed **upstream** skill directory (on Windows, use `python` 3.10+ if `python3` opens the Store):
```bash
python3 scripts/self_check.py <file>
python3 scripts/verify_geometry.py <file>
```

The diagram itself defaults to HTML; SVG, PNG, and PDF exports are available on request.

## Adaptation notes (synthesis)
- **Nseet (native Kotlin, no AndroidX):** Use the dark template with Nseet's deep pine colors, and allow only one accent per screen or diagram. Draw a layer stack for the app's views, reminders, and storage, or a state machine for a reminder.
- **AGSL shaders:** Use a process or layer diagram to explain background, blur, highlight, and foreground text. Apply the same static-first rule: the glass design must still make sense when shader animation is off.
- **Jetpack Compose:** Map the semantic color roles to theme tokens. A sequence diagram can show events going up and state coming down between screens.
- **Multi-agent systems:** Use org charts for ownership and escalation, swimlanes for handoffs, and sequence diagrams for messages between builders, reviewers, and the Lander.
