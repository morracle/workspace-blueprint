#!/usr/bin/env node
// Publish handoff: moves a reviewed draft to writing-room/published/,
// archives the draft, and scaffolds the matching social note.
//
// Usage:
//   node tools/publish.mjs <slug> [--platform linkedin] [--date YYYY-MM-DD]
//                           [--from <draft-file>] [--title "..."]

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

const rel = (p) => path.relative(root, p).split(path.sep).join("/");

function usage() {
  console.log(`Publish handoff — publish a reviewed draft and start its social note.

Usage:
  node tools/publish.mjs <slug> [options]

What it does:
  1. Reads the draft from writing-room/drafts/. By default it uses the highest
     revision (<slug>--vN.md) if one exists, otherwise <slug>--draft.md.
  2. Writes writing-room/published/<slug>.md with status "published" and updated date.
  3. Moves the draft to archive/<YYYY-MM>/writing-room/drafts/ with status "archived".
  4. Scaffolds community/social/<date>-<platform>-<slug>.md (status "draft").

Options:
  --platform <name>   social platform for the distribution note (default: linkedin)
  --date YYYY-MM-DD   publish date used in frontmatter and filenames (default: today)
  --from <path>       use a specific draft file instead of auto-selecting
  --title "..."       override the title from the draft frontmatter
  -h, --help          show this help`);
}

function parseArgs(argv) {
  const positional = [];
  const flags = {};
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "-h" || a === "--help") flags.help = true;
    else if (["--platform", "--date", "--from", "--title"].includes(a)) {
      const v = argv[++i];
      if (v === undefined) throw new Error(`${a} needs a value`);
      flags[a.slice(2)] = v;
    } else if (a.startsWith("--")) throw new Error(`unknown option ${a}`);
    else positional.push(a);
  }
  return { positional, flags };
}

// --- Frontmatter helpers -----------------------------------------------------
function splitFrontmatter(text) {
  const lines = text.split(/\r?\n/);
  if (lines[0]?.trim() !== "---") return null;
  const end = lines.findIndex((l, i) => i > 0 && l.trim() === "---");
  if (end === -1) return null;
  return { lines: lines.slice(1, end), body: lines.slice(end + 1).join("\n") };
}

function getField(lines, key) {
  for (const line of lines) {
    const idx = line.indexOf(":");
    if (idx === -1 || line.slice(0, idx).trim() !== key) continue;
    let value = line.slice(idx + 1).trim();
    if (value.length >= 2 && (value[0] === '"' || value[0] === "'") && value.endsWith(value[0])) {
      value = value.slice(1, -1);
    }
    return value;
  }
  return "";
}

function setField(lines, key, value) {
  const re = new RegExp(`^${key}\\s*:`);
  const idx = lines.findIndex((l) => re.test(l));
  const next = `${key}: ${value}`;
  if (idx === -1) return [...lines, next];
  const copy = [...lines];
  copy[idx] = next;
  return copy;
}

function joinFile(fmLines, body) {
  const clean = body.replace(/^\r?\n+/, "").replace(/\s+$/, "");
  return ["---", ...fmLines, "---", "", clean, ""].join("\n");
}

function pickDraft(slug) {
  const dir = path.join(root, "writing-room", "drafts");
  if (!fs.existsSync(dir)) return null;
  const escaped = slug.replace(/[.*+?^${}()|[\]\\]/g, "\\$&");
  const revRe = new RegExp(`^${escaped}--v(\\d+)\\.md$`);
  let best = null;
  let bestN = 0;
  for (const name of fs.readdirSync(dir)) {
    const m = name.match(revRe);
    if (!m) continue;
    const n = Number(m[1]);
    if (n > bestN) { bestN = n; best = path.join(dir, name); }
  }
  if (best) return best;
  const plain = path.join(dir, `${slug}--draft.md`);
  return fs.existsSync(plain) ? plain : null;
}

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

if (parsed.positional.length > 1) {
  console.error("Error: too many arguments. Pass a single slug.");
  process.exit(1);
}

const rawSlug = parsed.positional[0];
const slug = slugify(rawSlug);
if (!slug || slug !== rawSlug) {
  console.error(`Error: "${rawSlug}" is not a lowercase kebab-case slug (for example "my-post").`);
  process.exit(1);
}

const date = parsed.flags.date || todayISO();
if (!validDate(date)) {
  console.error(`Error: --date "${date}" is not a valid YYYY-MM-DD date.`);
  process.exit(1);
}

const platform = slugify(parsed.flags.platform || "linkedin");
if (!platform) {
  console.error(`Error: --platform "${parsed.flags.platform}" does not produce a usable filename part.`);
  process.exit(1);
}

let sourcePath;
if (parsed.flags.from) {
  sourcePath = path.resolve(root, parsed.flags.from);
  if (!fs.existsSync(sourcePath) || !fs.statSync(sourcePath).isFile()) {
    console.error(`Error: --from "${parsed.flags.from}" does not exist or is not a file.`);
    process.exit(1);
  }
} else {
  sourcePath = pickDraft(slug);
  if (!sourcePath) {
    console.error(`Error: no draft for "${slug}" in writing-room/drafts/ (looked for ${slug}--vN.md and ${slug}--draft.md).`);
    console.error(`Create one with: node tools/new.mjs blog "${slug}"  (or pass --from <path>).`);
    process.exit(1);
  }
}

const fm = splitFrontmatter(fs.readFileSync(sourcePath, "utf8"));
if (!fm) {
  console.error(`Error: ${rel(sourcePath)} has no valid frontmatter (--- ... ---). Fix that before publishing.`);
  process.exit(1);
}

const title = (parsed.flags.title || getField(fm.lines, "title") || prettyTitle(slug)).trim();
const prevStatus = getField(fm.lines, "status");
const prevCreated = getField(fm.lines, "created");
const created = validDate(prevCreated) ? prevCreated : date;

const publishedPath = path.join(root, "writing-room", "published", `${slug}.md`);
if (fs.existsSync(publishedPath)) {
  console.error(`Error: writing-room/published/${slug}.md already exists — refusing to overwrite.`);
  process.exit(1);
}

let publishedFm = fm.lines;
publishedFm = setField(publishedFm, "title", JSON.stringify(title));
publishedFm = setField(publishedFm, "status", "published");
publishedFm = setField(publishedFm, "created", created);
publishedFm = setField(publishedFm, "updated", date);

let archivedFm = fm.lines;
archivedFm = setField(archivedFm, "status", "archived");
archivedFm = setField(archivedFm, "updated", date);

const archiveDir = path.join(root, "archive", date.slice(0, 7), "writing-room", "drafts");
const sourceBase = path.basename(sourcePath, ".md");
let archivePath = path.join(archiveDir, `${sourceBase}.md`);
let n = 2;
while (fs.existsSync(archivePath)) {
  archivePath = path.join(archiveDir, `${sourceBase}-${n}.md`);
  n += 1;
}

const socialPath = path.join(root, "community", "social", `${date}-${platform}-${slug}.md`);
const socialExists = fs.existsSync(socialPath);
const socialContent = `---
title: ${JSON.stringify(title)}
status: draft
created: ${date}
updated: ${date}
platform: ${platform}
tags: [${platform}]
---

# ${title}

> Distribution note for the published piece: \`writing-room/published/${slug}.md\`.

**Platform:** ${platform}
**Format:** (single post / thread / carousel)

Hook (first line):
-

Body:
-

CTA:
-
`;

// Write the published piece first, then archive the draft, then clear the draft.
fs.mkdirSync(path.dirname(publishedPath), { recursive: true });
fs.writeFileSync(publishedPath, joinFile(publishedFm, fm.body), "utf8");

fs.mkdirSync(archiveDir, { recursive: true });
fs.writeFileSync(archivePath, joinFile(archivedFm, fm.body), "utf8");
fs.unlinkSync(sourcePath);

let socialWritten = false;
if (!socialExists) {
  fs.mkdirSync(path.dirname(socialPath), { recursive: true });
  fs.writeFileSync(socialPath, socialContent, "utf8");
  socialWritten = true;
}

console.log(`Published   writing-room/published/${slug}.md`);
console.log(`Archived    ${rel(archivePath)}`);
if (socialWritten) console.log(`Social note community/social/${path.basename(socialPath)}`);
else console.log(`Unchanged   ${rel(socialPath)} (already exists)`);
if (prevStatus && !["review", "approved"].includes(prevStatus)) {
  console.log(`Note: the draft status was "${prevStatus}" (not "review" or "approved") — published anyway.`);
}
console.log("Next: fill in the social note, update the workspace STATE.md files, then run: node tools/doctor.mjs");
