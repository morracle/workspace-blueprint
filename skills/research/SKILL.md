---
name: research
description: "Investigate a question against high-trust primary sources and capture the findings as a Markdown file in the repo. Use when the user wants a topic researched, docs or API facts gathered, or reading legwork delegated to a background agent."
---


Spin up a **background agent** to do the research, so you keep working while it reads. Start it with a fresh context window. If you are already the background agent, or no sub-agents are available, do the research directly.

Its job:

1. Investigate the question against **primary sources** (official docs, source code, specs, first-party APIs), not a secondary write-up of them. Follow every claim back to the source that owns it.
2. Write the findings to a single Markdown file, citing each claim's source.
3. Save it where the repo already keeps such notes; match the existing convention, and if there is none, put it somewhere sensible and say where.

If the existing research location is a single shared document, add the findings there without removing earlier findings, or create a separate linked file if that is the project's convention.

---

Source: [skills/engineering/research](https://github.com/mattpocock/skills/tree/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/research) by Matt Pocock, MIT License (see [LICENSE](LICENSE)). Adapted for use across AI assistants and projects.
