---
title: "Bot permissions"
status: approved
created: 2027-01-01
updated: 2027-01-02
---

# Permissions

Applies to every bot, together with its job card. The stricter rule wins. If an action is not listed and could cost money, expose data, or be hard to undo, ask Morad first. Approval for one action does not carry over to later ones.

| Tool | Do | Ask first | Never |
|---|---|---|---|
| Windows PC shell | Read files; create and edit workspace files for the task; run existing builds, tests and checks | Installing software; changing system settings; changing files outside the workspace; stopping other processes | Delete files or backups; read, print or copy secrets; set up a second live-sync tool on the same folder |
| Git / GitHub | Commit and push documentation and skills to `main`; commit and push app code to a separate branch | Merging anything into `main`; pushing app code to `main`; creating or changing repositories, visibility or access | Force-push; rewrite shared history; delete branches; commit secrets, APKs or `.obsidian/` files; make a repository public |
| Google Drive | Read relevant files; upload new dated backup zips to `workspace-blueprint-backups` | Sharing, moving or overwriting files; uploading anything other than backups | Delete files or backups; upload secrets; live-sync the workspace folder |
| Gmail | Read and search mail; write drafts | — | Send, forward or reply to emails; delete emails |
| Calendar | Read events | Creating, editing or cancelling events | Send invitations without Morad's approval |
| X | Read posts and accounts; write draft posts for Morad to publish himself | Changing account settings | Publish posts, replies, likes or direct messages; only Morad presses Post |
| Phone | Check connection status and whether the app is installed | Installing or opening apps; reading personal data such as messages, photos, contacts or recordings; changing settings | Delete data; send calls or messages; uninstall apps |
| Emulator | Start the existing emulator; install test builds; run tests; take screenshots and read logs | Downloading new system images; creating new emulator devices | Wipe the emulator or delete its data |
| Money and purchases | Check prices and report options | Always ask before any purchase, subscription, paid trial, booking or payment | Spend money without Morad's explicit approval of that specific purchase |

**Exception for OpenCode connectors:** Any bot may temporarily toggle only `mcp.servers.firecrawl.disabled` or `mcp.servers.hex.disabled` in `C:\Users\Morad\.config\opencode\opencode.json` without asking Morad, following [Disabled connectors](token-efficiency.md#disabled-connectors). It must turn the connector off again when done, log the use and mention it to Morad. All other changes to files outside the workspace still require approval.

Every bot must follow [token-efficiency.md](token-efficiency.md).
