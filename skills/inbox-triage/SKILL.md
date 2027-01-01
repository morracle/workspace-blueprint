---
name: inbox-triage
description: Use when inbox/ has piled up and the user asks to triage, file or clear it — classifies each capture, proposes destinations, and files approved items with the right name and frontmatter.
---

# Inbox Triage

Turn the inbox drop zone into filed work in the right workspace. Triage is a
conversation first, edits second: never move or delete a capture without showing
the plan and getting a yes.

## Steps

1. **Take stock.** List files in `inbox/` (skip `README.md` and dotfiles). If it is
   empty, say so and stop.
2. **Read each item** in full. For each one, pick a destination using the routing
   table in `CLAUDE.md`:
   - blog post / essay idea → `writing-room/drafts/`
   - newsletter, social post, event or doc → the matching `community/` folder
   - demo, animation or tool idea → `production/briefs/`
   - retired or superseded material → `archive/<YYYY-MM>/...` (keeps the original path)
   - not enough signal to file → leave it in `inbox/` and ask the user
3. **Propose a plan as a table**, one row per item: source file → action
   (file / keep / delete / ask) → destination path → the one-line reason.
   Wait for the user's approval; they may redirect items.
4. **File the approved items.**
   - New artifacts: scaffold with `node tools/new.mjs <type> ...` (blog, newsletter,
     social, event, doc, brief, spec, output) so the name, date and frontmatter are
     right, then move the captured content into the body under `## Capture`. Keep
     the user's raw words.
   - Existing artifact: merge the capture into the matching section instead of
     creating a duplicate.
   - Free-form docs with no scaffold type: copy to the destination with a kebab
     slug filename and valid frontmatter.
   - Archive moves keep the path: `archive/<YYYY-MM>/<original-relative-path>`,
     with `status: archived`.
5. **Clear inbox items only after their destination is written.** Ask before any
   deletion; if the user declined a file, leave it where it is.
6. **Record what moved.** If a workspace gained a live thread, add one line to its
   `STATE.md` under `Open threads` and bump `Updated:`.
7. **Validate.** Run `node tools/doctor.mjs` and fix any naming or frontmatter
   error it reports.

## Rules

- Confirm before moving or deleting; when in doubt, leave it in `inbox/` and ask.
- One capture can become two artifacts (a post idea plus a social hook, say); call
  that out in the plan.
- Never copy secrets, tokens or private keys into filed artifacts.
- This skill files work; it does not publish it. Publishing is
  `node tools/publish.mjs <slug>`.
