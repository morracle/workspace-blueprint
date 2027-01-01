# Agent Entry Point

This workspace works with any file-reading AI agent — Codex, Gemini CLI, Cursor,
Claude Code, or anything else. `CLAUDE.md` is the single source of truth for how
the workspace is organized, regardless of which agent you are.

1. Read `CLAUDE.md` first: the map, naming and routing table. At the start of an interactive session, read `_shared/operating-rules.md`, your own job card in `_shared/bots/`, and `_shared/bots/permissions.md`.
2. In an interactive session, if `handover/ACTIVE.md` exists with `status: active`, read it next and follow
   its "Read these first" list before opening anything else.
3. Load only the files the routing table names for the task. Every bot follows
   `_shared/bots/token-efficiency.md`; repeating jobs and routines start fresh with only their instructions and state file, as it describes, and skip the global handover.

When you finish an interactive work session or hand off to another model/tool, use the
`handover` skill (`skills/handover/SKILL.md`).
