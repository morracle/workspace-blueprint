#!/usr/bin/env node
// Handover helper: archives the previous ACTIVE.md and scaffolds a fresh one.
// Usage: node tools/handover.mjs new --tool "<agent name>" [--title "..."] [--model "..."] [--date YYYY-MM-DD]

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const handoverDir = path.join(root, "handover");
const activePath = path.join(handoverDir, "ACTIVE.md");
const archiveDir = path.join(handoverDir, "archive");

const slugify = (s) =>
  s.toLowerCase().normalize("NFKD").replace(/[\u0300-\u036f]/g, "")
    .replace(/[^a-z0-9]+/g, "-").replace(/-+/g, "-").replace(/^-|-$/g, "");

const todayISO = () => {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};

const validDate = (s) => {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(s || "")) return false;
  const d = new Date(s + "T00:00:00Z");
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
};

function usage() {
  console.log(`Handover helper — archive the old handover and start a fresh one.

Usage:
  node tools/handover.mjs new --tool "<agent name>" [--title "<project or session>"] [--model "<model>"] [--date YYYY-MM-DD]

What it does:
  1. If handover/ACTIVE.md exists, moves it to handover/archive/YYYY-MM-DD-<slug>.md
     and sets its frontmatter status to "archived".
  2. Writes a new handover/ACTIVE.md skeleton for you to fill in.

Options:
  --tool "<name>"     who is writing this handover (required), e.g. "Claude Code"
  --title "<text>"    project or session name (default: "Session handover")
  --model "<id>"      optional model identifier, e.g. "Opus 4.1"
  --date YYYY-MM-DD   date for the new handover (default: today)
  -h, --help          show this help`);
}

function parseArgs(argv) {
  const positional = [];
  const flags = {};
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "-h" || a === "--help") flags.help = true;
    else if (["--tool", "--title", "--model", "--date"].includes(a)) {
      const v = argv[++i];
      if (v === undefined) throw new Error(`${a} needs a value`);
      flags[a.slice(2)] = v;
    } else if (a.startsWith("--")) throw new Error(`unknown option ${a}`);
    else positional.push(a);
  }
  return { positional, flags };
}

function frontmatterValue(text, key) {
  const m = text.match(/^---\r?\n([\s\S]*?)\r?\n---/);
  if (!m) return "";
  for (const line of m[1].split(/\r?\n/)) {
    const idx = line.indexOf(":");
    if (idx === -1) continue;
    if (line.slice(0, idx).trim() !== key) continue;
    let v = line.slice(idx + 1).trim();
    if (v.startsWith('"') || v.startsWith("'")) v = v.slice(1, -1);
    return v;
  }
  return "";
}

let parsed;
try {
  parsed = parseArgs(process.argv.slice(2));
} catch (e) {
  console.error(`Error: ${e.message}\n`);
  usage();
  process.exit(1);
}

const [command, ...extra] = parsed.positional;
if (parsed.flags.help) { usage(); process.exit(0); }
if (!command || command !== "new" || extra.length) {
  console.error(command ? `Error: unknown command "${command}"\n` : "Error: missing command\n");
  usage();
  process.exit(1);
}

const tool = (parsed.flags.tool || "").trim();
if (!tool) {
  console.error('Error: --tool "<agent name>" is required (for example --tool "Claude Code").\n');
  usage();
  process.exit(1);
}
const title = (parsed.flags.title || "Session handover").trim();
const date = parsed.flags.date || todayISO();
if (!validDate(date)) {
  console.error(`Error: --date "${date}" is not a valid YYYY-MM-DD date.`);
  process.exit(1);
}

fs.mkdirSync(archiveDir, { recursive: true });

// 1. Archive the existing handover, if any.
if (fs.existsSync(activePath)) {
  const old = fs.readFileSync(activePath, "utf8");
  const oldTitle = frontmatterValue(old, "title") || "handover";
  const oldUpdated = frontmatterValue(old, "updated");
  const archiveDate = validDate(oldUpdated) ? oldUpdated : date;
  const base = `${archiveDate}-${slugify(oldTitle) || "handover"}`;
  let archivePath = path.join(archiveDir, `${base}.md`);
  let n = 2;
  while (fs.existsSync(archivePath)) {
    archivePath = path.join(archiveDir, `${base}-${n}.md`);
    n += 1;
  }
  const archived = /^status:\s*active\s*$/m.test(old)
    ? old.replace(/^status:\s*active\s*$/m, "status: archived")
    : old.replace(/^---\r?\n/, "---\nstatus: archived\n");
  fs.writeFileSync(archivePath, archived, "utf8");
  console.log(`Archived previous handover -> handover/archive/${path.basename(archivePath)}`);
}

// 2. Write the fresh skeleton.
const lines = [
  "---",
  `title: ${JSON.stringify(title)}`,
  "status: active",
  `created: ${date}`,
  `updated: ${date}`,
  `tool: ${JSON.stringify(tool)}`,
];
if (parsed.flags.model) lines.push(`model: ${JSON.stringify(parsed.flags.model.trim())}`);
lines.push(
  "---",
  "",
  `# Handover — ${title}`,
  "",
  `> Written by ${tool} on ${date}. Next agent: read this before anything else, then open only the files under "Read these first".`,
  "",
  "## Where things stand",
  "- ",
  "",
  "## What changed this session",
  "- ",
  "",
  "## In flight",
  "- ",
  "",
  "## Next step",
  "1. ",
  "",
  "## Read these first",
  "- ",
  "",
  "## Decisions and why",
  "- ",
  "",
  "## Gotchas / dead ends",
  "- ",
  "",
  "## Open questions for the user",
  "- ",
  "",
);
fs.writeFileSync(activePath, lines.join("\n"), "utf8");
console.log("Created handover/ACTIVE.md");
console.log("Next: fill in the sections, update the workspace STATE.md, then run: node tools/doctor.mjs");
