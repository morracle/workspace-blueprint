#!/usr/bin/env node
// Workspace scaffold: creates a new artifact with the right folder, filename,
// frontmatter, and starter body. Zero dependencies.
//
// Examples:
//   node tools/new.mjs blog "Why folders beat agents"
//   node tools/new.mjs newsletter "Launch week" --date 2026-03-10
//   node tools/new.mjs social linkedin "Folders are the agent"
//   node tools/new.mjs brief folder-demo
//   node tools/new.mjs spec folder-demo
//   node tools/new.mjs output folder-demo

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");

const slugify = (s) =>
  s.toLowerCase().normalize("NFKD").replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, "-").replace(/-+/g, "-").replace(/^-|-$/g, "");

const todayISO = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};

const validDate = (s) => {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(s)) return false;
  const d = new Date(s + "T00:00:00Z");
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
};

const prettyTitle = (s) => {
  if (/\s/.test(s.trim())) return s.trim();
  return s.split(/[-_]+/).filter(Boolean).map((w) => w[0].toUpperCase() + w.slice(1)).join(" ");
};

function usage() {
  console.log(`Workspace scaffold — new artifact with the right name, frontmatter and template.

Usage:
  node tools/new.mjs <type> <args...> [--date YYYY-MM-DD] [--title "Pretty title"]

Types:
  blog <title-or-slug>                 writing-room/drafts/<slug>--draft.md
  newsletter <title-or-slug>           community/newsletters/YYYY-MM-<slug>.md
  social <platform> <title-or-slug>    community/social/YYYY-MM-DD-<platform>-<slug>.md
  event <title-or-slug>                community/events/YYYY-MM-DD-<slug>.md
  doc <title-or-slug>                  community/docs/<slug>.md
  brief <title-or-slug>                production/briefs/<slug>.brief.md
  spec <title-or-slug>                 production/specs/<slug>.spec.md
  output <title-or-slug>               production/outputs/<slug>.out.md

Options:
  --date YYYY-MM-DD   date used in frontmatter and dated filenames (default: today)
  --title "..."       override the display title (filename still comes from the positional arg)
  -h, --help          show this help`);
}

function parseArgs(argv) {
  const positional = [];
  const flags = {};
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "-h" || a === "--help") flags.help = true;
    else if (a === "--date" || a === "--title") {
      const v = argv[++i];
      if (v === undefined) throw new Error(`${a} needs a value`);
      flags[a.slice(2)] = v;
    } else if (a.startsWith("--")) throw new Error(`unknown option ${a}`);
    else positional.push(a);
  }
  return { positional, flags };
}

// --- Templates ---------------------------------------------------------------
const blogBody = (t) => `# ${t}

> Draft. Delete this note once you start.

## Promise
One sentence: what the reader walks away with.

## Understand the topic
- Reader's real question:
- Facts / examples / sources:

## Angle
-

## Outline
1.

## Draft

## Self-review
- [ ] First two sentences make the promise.
- [ ] Every claim has an example, number or source.
- [ ] Humanizer pass done.
`;

const newsletterBody = (t) => `# ${t}

> Status: draft. Delete this note when scheduling.

**Send date:** TBD
**Subject line:**
**Preview text:**

Hi {first name},

{Opening — one idea, one story or one link.}

## What I shipped
-

## Worth your time
-

See you next week,
{your name}
`;

const socialBody = (t, platform) => `# ${t}

> Status: draft. Delete this note when scheduled.

**Platform:** ${platform}
**Format:** (single post / thread / carousel)

Hook (first line):

Body:
-

CTA:
`;

const eventBody = (t) => `# ${t}

> Status: draft.

**When:** TBD
**Where / link:** TBD
**Who it's for:**
**Promise (one line):**

## Why

## Agenda
1.

## Promo plan
- Announce:
- Reminder:
- Recap:
`;

const docBody = (t) => `# ${t}

> Status: draft.

## Purpose

## Steps / Rules
1.

## FAQ
`;

const briefBody = (t) => `# Brief — ${t}

> Gate: set \`status: approved\` only when the user signs off.

## Problem

## Audience

## Goal

## Scope
-

## Out of scope
-

## Success criteria
- [ ]

## Constraints
-
`;

const specBody = (t, slug) => `# Spec — ${t}

> Gate: build only after this is \`status: approved\`.

**Brief:** \`production/briefs/${slug}.brief.md\`

## Summary

## Requirements
1.

## Design constraints

## Build plan

## Acceptance criteria
- [ ]
`;

const outputBody = (t, slug) => `# Output — ${t}

**Build:** \`production/builds/${slug}/\`
**Spec:** \`production/specs/${slug}.spec.md\`

## What shipped

## Verification
| Acceptance criterion | Result | Evidence |
|---|---|---|
|  |  |  |

## How to use

## Follow-ups
`;

const TYPES = {
  blog: {
    args: ["title"],
    build: ({ slug, title }) => ({
      path: `writing-room/drafts/${slug}--draft.md`, title, status: "draft",
      extra: { tags: "[]" }, body: blogBody(title),
    }),
  },
  newsletter: {
    args: ["title"],
    build: ({ slug, title, date }) => ({
      path: `community/newsletters/${date.slice(0, 7)}-${slug}.md`, title, status: "draft",
      extra: { tags: "[]" }, body: newsletterBody(title),
    }),
  },
  social: {
    args: ["platform", "title"],
    build: ({ slug, title, date, positional }) => {
      const platform = slugify(positional[0]);
      return {
        path: `community/social/${date}-${platform}-${slug}.md`, title, status: "draft",
        extra: { platform, tags: `[${platform}]` }, body: socialBody(title, platform),
      };
    },
  },
  event: {
    args: ["title"],
    build: ({ slug, title, date }) => ({
      path: `community/events/${date}-${slug}.md`, title, status: "draft",
      extra: { tags: "[]" }, body: eventBody(title),
    }),
  },
  doc: {
    args: ["title"],
    build: ({ slug, title }) => ({
      path: `community/docs/${slug}.md`, title, status: "draft",
      extra: { tags: "[]" }, body: docBody(title),
    }),
  },
  brief: {
    args: ["title"],
    build: ({ slug, title }) => ({
      path: `production/briefs/${slug}.brief.md`, title, status: "draft",
      extra: { tags: "[]" }, body: briefBody(title),
    }),
  },
  spec: {
    args: ["title"],
    build: ({ slug, title }) => ({
      path: `production/specs/${slug}.spec.md`, title, status: "draft",
      extra: { tags: "[]" }, body: specBody(title, slug),
    }),
  },
  output: {
    args: ["title"],
    build: ({ slug, title }) => ({
      path: `production/outputs/${slug}.out.md`, title, status: "final",
      extra: { tags: "[]" }, body: outputBody(title, slug),
    }),
  },
};

// --- Main --------------------------------------------------------------------
let parsed;
try {
  parsed = parseArgs(process.argv.slice(2));
} catch (e) {
  console.error(`Error: ${e.message}\n`);
  usage();
  process.exit(1);
}

if (parsed.flags.help || parsed.positional.length === 0) {
  usage();
  process.exit(parsed.flags.help ? 0 : 1);
}

const [type, ...rest] = parsed.positional;
const def = TYPES[type];
if (!def) {
  console.error(`Error: unknown type "${type}". Valid types: ${Object.keys(TYPES).join(", ")}\n`);
  usage();
  process.exit(1);
}
if (rest.length < def.args.length) {
  console.error(`Error: "${type}" needs: ${def.args.map((a) => `<${a}>`).join(" ")}\n`);
  usage();
  process.exit(1);
}
if (rest.length > def.args.length) {
  console.error(`Error: too many arguments for "${type}". Quote multi-word titles.`);
  process.exit(1);
}

const date = parsed.flags.date || todayISO();
if (!validDate(date)) {
  console.error(`Error: --date "${date}" is not a valid YYYY-MM-DD date.`);
  process.exit(1);
}

const positional = rest;
const rawTitle = parsed.flags.title || rest[rest.length - 1];
const slug = slugify(rest[rest.length - 1]);
if (!slug) {
  console.error(`Error: could not build a slug from "${rest[rest.length - 1]}". Use letters or numbers.`);
  process.exit(1);
}
const title = parsed.flags.title || prettyTitle(rawTitle);

const item = def.build({ slug, title, date, positional });
const target = path.join(root, item.path);
if (fs.existsSync(target)) {
  console.error(`Error: ${item.path} already exists — refusing to overwrite.`);
  process.exit(1);
}

const extra = Object.entries(item.extra || {}).map(([k, v]) => `${k}: ${v}`);
const content = [
  "---",
  `title: ${JSON.stringify(item.title)}`,
  `status: ${item.status}`,
  `created: ${date}`,
  `updated: ${date}`,
  ...extra,
  "---",
  "",
  item.body,
].join("\n");

fs.mkdirSync(path.dirname(target), { recursive: true });
fs.writeFileSync(target, content, "utf8");
console.log(`Created ${item.path}`);
console.log("Next: fill it in, then run: node tools/doctor.mjs");
