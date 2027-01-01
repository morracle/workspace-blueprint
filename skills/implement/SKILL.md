---
name: implement
description: "Use when the user asks to implement a piece of work based on a spec or set of tickets, from test-first development through commit and review."
---


Implement the work described by the user in the spec or tickets.

If the user passes a ticket reference, fetch it (and its spec, if any) from the issue tracker and state its title before starting. If the reference is ambiguous, ask.

Before you change behaviour, read and follow [tdd](../tdd/SKILL.md).

Run the project's compiler, type checker or linter regularly, single test files regularly, and the full test suite once at the end.

Once done, commit your work to the current branch, following the workspace's rules on committing. In unattended runs that forbid commits, leave the verified changes uncommitted and review the working-tree diff instead.

Then read and follow [code-review](../code-review/SKILL.md) to review all commits made in this session (or the uncommitted diff). Commit any fixes on top when commits are allowed.

Follow any additional verification the workspace requires before handover.

---

Source: [skills/engineering/implement](https://github.com/mattpocock/skills/tree/558baad362af1352fb24c7998d758ba15ed8d581/skills/engineering/implement) by Matt Pocock, MIT License (see [LICENSE](LICENSE)). Adapted for use across AI assistants and projects.
