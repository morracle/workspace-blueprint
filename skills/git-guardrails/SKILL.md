---
name: git-guardrails
description: "Use when the user wants to prevent destructive git operations or add git safety hooks that block commands such as reset --hard, git clean and force push before they execute."
---

# Setup Git Guardrails

Sets up a hook that runs before the agent executes a shell command, intercepting and blocking destructive git commands.

## What Gets Blocked

- Forced pushes: `git push --force`, `git push --force-with-lease`, `git push -f`, and `git push` with a `+refspec`
- `git reset --hard`
- `git clean -f` / `git clean -fd`
- `git branch -D`
- `git checkout .` / `git restore .`

Ordinary `git push` commands remain allowed, because some workspaces use them to sync changes. Block all pushes too if the user wants that. When a command is blocked, the agent sees a message telling it that it does not have authority to access that command.

## Steps

### 1. Ask scope

Ask the user whether to install for **this project only** or **all their projects**, and identify which agents in use support a hook before shell commands run.

### 2. Copy the hook script

The bundled script is at: [scripts/block-dangerous-git.sh](scripts/block-dangerous-git.sh)

Copy it to the chosen project's or user's hook location. It reads JSON from standard input, expecting the command in `.tool_input.command`. If the agent uses a different input format, adapt the copied script to extract the command. Make it executable with `chmod +x`.

### 3. Register the hook

Register the copied script as the agent's before-command hook, using that agent's configuration format. Merge it into existing settings and don't overwrite other settings. If an agent has no hook support, tell the user and add the same restrictions to that workspace's written rules instead; written rules are not enforcement.

### 4. Ask about customization

Ask if the user wants to add or remove any patterns from the blocked list. Edit the copied script accordingly.

### 5. Verify

Run a quick test of the hook script itself; this passes sample input to the script and does not execute a git command:

```bash
echo '{"tool_input":{"command":"git reset --hard"}}' | <path-to-script>
```

It should exit with code 2 and print a BLOCKED message to stderr. Also check that an ordinary command such as `git status` exits with code 0.

---

Source: [skills/misc/git-guardrails-claude-code](https://github.com/mattpocock/skills/tree/558baad362af1352fb24c7998d758ba15ed8d581/skills/misc/git-guardrails-claude-code) by Matt Pocock, MIT License (see [LICENSE](LICENSE)). Adapted for use across AI assistants and projects.
