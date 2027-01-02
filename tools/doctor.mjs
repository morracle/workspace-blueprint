#!/usr/bin/env node
// Workspace doctor: validates structure, naming, frontmatter, skill routing,
// STATE.md freshness, and ICM structure (project entries, stage contracts,
// skill index, folder map, map size, relative links).
// Usage: node tools/doctor.mjs

import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), "..");
const errors = [];
const warnings = [];
let passed = 0;

const fail = (m) => errors.push(m);
const warn = (m) => warnings.push(m);
const ok = () => { passed += 1; };
const rel = (p) => path.relative(root, p).split(path.sep).join("/");
const read = (p) => fs.readFileSync(p, "utf8");
const exists = (p) => fs.existsSync(p);
const isDir = (p) => { try { return fs.statSync(p).isDirectory(); } catch { return false; } };

const RESERVED = new Set(["README.md", "CONTEXT.md", "STATE.md", ".gitkeep", ".DS_Store"]);

function parseFrontmatter(text) {
  const lines = text.split(/\r?\n/);
  if (lines[0]?.trim() !== "---") return { error: "missing opening '---'", data: null };
  const end = lines.findIndex((l, i) => i > 0 && l.trim() === "---");
  if (end === -1) return { error: "missing closing '---'", data: null };
  const data = {};
  for (const raw of lines.slice(1, end)) {
    const line = raw.trim();
    if (!line || line.startsWith("#")) continue;
    const idx = line.indexOf(":");
    if (idx === -1) return { error: `bad frontmatter line "${line}"`, data: null };
    const key = line.slice(0, idx).trim();
    let value = line.slice(idx + 1).trim();
    if (value.startsWith('"') || value.startsWith("'")) {
      const q = value[0];
      if (!value.endsWith(q) || value.length < 2) return { error: `unclosed quote for "${key}"`, data: null };
      value = value.slice(1, -1);
    } else {
      const hash = value.indexOf(" #");
      if (hash !== -1) value = value.slice(0, hash).trim();
    }
    data[key] = value;
  }
  return { error: null, data };
}

function validDate(s) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(s || "")) return false;
  const d = new Date(s + "T00:00:00Z");
  return !Number.isNaN(d.getTime()) && d.toISOString().slice(0, 10) === s;
}

function localTodayISO() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
}

// --- Load manifest -----------------------------------------------------------
const manifestPath = path.join(root, "workspace.json");
let manifest = null;
if (!exists(manifestPath)) {
  fail("workspace.json is missing");
} else {
  try {
    manifest = JSON.parse(read(manifestPath));
    ok();
  } catch (e) {
    fail(`workspace.json is not valid JSON: ${e.message}`);
  }
}

if (manifest) {
  const staleAfterDays = Number.isInteger(manifest.stateStaleAfterDays) && manifest.stateStaleAfterDays > 0
    ? manifest.stateStaleAfterDays
    : 30;
  const today = localTodayISO();

  // --- Root files ------------------------------------------------------------
  for (const f of manifest.rootFiles || []) {
    if (!exists(path.join(root, f))) fail(`required root file missing: ${f}`);
    else ok();
  }

  // --- Workspaces: CONTEXT.md and STATE.md -----------------------------------
  for (const [name, ws] of Object.entries(manifest.workspaces || {})) {
    for (const [kind, p] of [["context", ws.context], ["state", ws.state]]) {
      const full = path.join(root, p);
      if (!exists(full)) fail(`workspace "${name}" is missing its ${kind} file: ${p}`);
      else if (read(full).trim().length < 40) fail(`${p} is nearly empty`);
      else ok();
    }

    // STATE.md freshness: needs an "Updated: YYYY-MM-DD" line, and warns when stale.
    const statePath = path.join(root, ws.state);
    if (exists(statePath)) {
      const match = read(statePath).match(/^Updated:\s*(.+?)\s*$/m);
      if (!match) {
        fail(`${ws.state} is missing an "Updated: YYYY-MM-DD" line`);
      } else if (!validDate(match[1])) {
        fail(`${ws.state}: Updated "${match[1]}" is not a valid YYYY-MM-DD date`);
      } else {
        const age = Math.round(
          (Date.parse(today + "T00:00:00Z") - Date.parse(match[1] + "T00:00:00Z")) / 86400000
        );
        if (age < 0) {
          warn(`${ws.state}: Updated ${match[1]} is in the future (today is ${today})`);
        } else if (age > staleAfterDays) {
          warn(`${ws.state} looks stale: Updated ${match[1]} is ${age} days old (limit ${staleAfterDays}). Refresh it or confirm nothing changed.`);
        } else {
          ok();
        }
      }
    }
  }

  // --- Handover ----------------------------------------------------------------
  const handover = manifest.handover;
  if (handover) {
    if (handover.readme && !exists(path.join(root, handover.readme))) fail(`handover README missing: ${handover.readme}`);
    else ok();
    if (handover.archiveDir && !isDir(path.join(root, handover.archiveDir))) fail(`handover archive folder missing: ${handover.archiveDir}`);
    else ok();
    const active = path.join(root, handover.active || "handover/ACTIVE.md");
    if (exists(active)) {
      const text = read(active);
      const { error, data } = parseFrontmatter(text);
      if (error) {
        fail(`${rel(active)}: ${error}`);
      } else {
        const problems = [];
        for (const key of ["title", "status", "created", "updated", "tool"]) {
          if (!data[key]) problems.push(`missing "${key}"`);
        }
        if (data.status && data.status !== "active") problems.push(`status must be "active" (found "${data.status}")`);
        if (data.created && !validDate(data.created)) problems.push(`created "${data.created}" is not a valid YYYY-MM-DD date`);
        if (data.updated && !validDate(data.updated)) problems.push(`updated "${data.updated}" is not a valid YYYY-MM-DD date`);
        if (validDate(data.created) && validDate(data.updated) && data.updated < data.created) {
          problems.push(`updated (${data.updated}) is earlier than created (${data.created})`);
        }
        const bodyLines = new Set(text.split(/\r?\n/).map((l) => l.trim()));
        for (const heading of ["## Where things stand", "## Next step", "## Read these first"]) {
          if (!bodyLines.has(heading)) problems.push(`missing section "${heading}"`);
        }
        if (problems.length) fail(`${rel(active)}: ${problems.join("; ")}`);
        else ok();
      }
    }
  }

  // --- Naming + frontmatter rules --------------------------------------------
  for (const rule of manifest.rules || []) {
    const dir = path.join(root, rule.dir);
    if (!isDir(dir)) {
      fail(`rule "${rule.name}" points at missing folder: ${rule.dir}`);
      continue;
    }
    let re;
    try {
      re = new RegExp(rule.pattern);
    } catch (e) {
      fail(`rule "${rule.name}" has an invalid pattern: ${e.message}`);
      continue;
    }
    for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
      if (entry.name.startsWith(".") || RESERVED.has(entry.name)) continue;
      const full = path.join(dir, entry.name);
      if (entry.isDirectory()) {
        warn(`${rel(full)}/ is a folder inside a file-only workspace ("${rule.name}")`);
        continue;
      }
      if (!re.test(entry.name)) {
        fail(`${rel(full)} breaks the naming rule for "${rule.name}" (expected like ${rule.example})`);
        continue;
      }
      if (!rule.artifact) { ok(); continue; }

      const { error, data } = parseFrontmatter(read(full));
      if (error) {
        fail(`${rel(full)}: ${error}`);
        continue;
      }
      const problems = [];
      for (const key of rule.requiredKeys || ["title", "status", "created", "updated"]) {
        if (!data[key]) problems.push(`missing "${key}"`);
      }
      if (data.status && rule.statuses && !rule.statuses.includes(data.status)) {
        problems.push(`status "${data.status}" is not allowed here (${rule.statuses.join(" | ")})`);
      }
      if (data.created && !validDate(data.created)) problems.push(`created "${data.created}" is not a valid YYYY-MM-DD date`);
      if (data.updated && !validDate(data.updated)) problems.push(`updated "${data.updated}" is not a valid YYYY-MM-DD date`);
      if (validDate(data.created) && validDate(data.updated) && data.updated < data.created) {
        problems.push(`updated (${data.updated}) is earlier than created (${data.created})`);
      }
      if (problems.length) fail(`${rel(full)}: ${problems.join("; ")}`);
      else ok();
    }
  }

  // --- Skills -----------------------------------------------------------------
  const skillsDir = path.join(root, "skills");
  const localSkills = new Set();
  if (!isDir(skillsDir)) {
    fail("skills/ folder is missing");
  } else {
    for (const entry of fs.readdirSync(skillsDir, { withFileTypes: true })) {
      if (!entry.isDirectory()) continue;
      const skillFile = path.join(skillsDir, entry.name, "SKILL.md");
      if (!exists(skillFile)) {
        fail(`skills/${entry.name}/ is missing SKILL.md`);
        continue;
      }
      localSkills.add(entry.name);
      const { error, data } = parseFrontmatter(read(skillFile));
      if (error) {
        fail(`skills/${entry.name}/SKILL.md: ${error}`);
        continue;
      }
      if (!data.name) fail(`skills/${entry.name}/SKILL.md: missing "name" in frontmatter`);
      else if (data.name !== entry.name) warn(`skills/${entry.name}/SKILL.md: name "${data.name}" does not match its folder`);
      if (!data.description) fail(`skills/${entry.name}/SKILL.md: missing "description" in frontmatter`);
      else ok();
    }
  }

  const externalSkills = new Set(manifest.externalSkills || []);
  for (const s of localSkills) {
    if (externalSkills.has(s)) warn(`skill "${s}" is both local and listed in externalSkills`);
  }

  // --- Routing table in CLAUDE.md ---------------------------------------------
  const claudePath = path.join(root, "CLAUDE.md");
  if (exists(claudePath)) {
    const referencedSkills = new Set();
    const mentionedWorkspaces = new Set();
    let rows = 0;
    for (const line of read(claudePath).split(/\r?\n/)) {
      if (!line.trim().startsWith("|")) continue;
      const cells = line.split("|").slice(1, -1).map((c) => c.trim());
      if (cells.length < 7) continue;
      if (cells.every((c) => /^:?-{3,}:?$/.test(c))) continue;
      if (cells[0].toLowerCase() === "task") continue;
      rows += 1;
      const task = cells[0];
      const wsCell = cells[1];
      const skillCell = cells[5];
      let matched = wsCell.includes("inbox") || wsCell.includes("handover") || wsCell.includes("design_assets");
      for (const wsName of Object.keys(manifest.workspaces || {})) {
        if (wsCell.includes(wsName)) { mentionedWorkspaces.add(wsName); matched = true; }
      }
      if (!matched) warn(`routing row "${task}" names no known workspace ("${wsCell}")`);
      for (let token of skillCell.split(",")) {
        token = token.replace(/`/g, "").trim().toLowerCase();
        if (!token || ["-", "\u2014", "none"].includes(token)) continue;
        referencedSkills.add(token);
        if (!localSkills.has(token) && !externalSkills.has(token)) {
          fail(`routing row "${task}" uses unknown skill "${token}" (not in skills/ or externalSkills)`);
        }
      }
    }
    if (rows === 0) fail("CLAUDE.md has no readable routing table rows");
    else ok();
    for (const s of localSkills) {
      if (!referencedSkills.has(s)) warn(`local skill "${s}" is never referenced in the CLAUDE.md routing table`);
    }
    for (const wsName of Object.keys(manifest.workspaces || {})) {
      if (!mentionedWorkspaces.has(wsName)) warn(`workspace "${wsName}" is never referenced in the CLAUDE.md routing table`);
    }
  }

  // --- Secrets check ----------------------------------------------------------
  if (exists(path.join(root, ".env"))) {
    warn(".env found inside the workspace — secrets should live outside it");
  }
}


  // --- ICM structure checks ----------------------------------------------------
  // Added 2027-01-01: project entry points, stage contracts, skill index,
  // folder map, map size, and relative links.
  {
    const skillsDir = path.join(root, "skills");
    const localSkills = new Set(
      isDir(skillsDir)
        ? fs.readdirSync(skillsDir, { withFileTypes: true }).filter((e) => e.isDirectory() && exists(path.join(skillsDir, e.name, "SKILL.md"))).map((e) => e.name)
        : []
    );
    const projectsDir = path.join(root, "projects");
    if (isDir(projectsDir)) {
      for (const entry of fs.readdirSync(projectsDir, { withFileTypes: true })) {
        if (!entry.isDirectory() || entry.name.startsWith(".")) continue;
        const base = path.join(projectsDir, entry.name);
        for (const need of ["CONTEXT.md", "STATE.md"]) {
          if (!exists(path.join(base, need))) fail(`projects/${entry.name}/ is missing ${need}`);
          else ok();
        }
        if (!isDir(path.join(base, "skills"))) fail(`projects/${entry.name}/ is missing its skills/ folder`);
        else ok();
        const st = path.join(base, "STATE.md");
        if (exists(st) && !/^Updated:\s*\d{4}-\d{2}-\d{2}\s*$/m.test(read(st))) {
          fail(`projects/${entry.name}/STATE.md is missing an "Updated: YYYY-MM-DD" line`);
        } else if (exists(st)) ok();
        if (exists(st)) {
          const bytes = fs.statSync(st).size;
          if (bytes > 6 * 1024) warn(`projects/${entry.name}/STATE.md is ${bytes} bytes (over 6 KB); keep it as a short index and move detailed history to projects/${entry.name}/archive/YYYY-MM-DD-<slug>.md`);
          else ok();
        }
      }
    }

    for (const stage of ["briefs", "specs", "builds", "outputs"]) {
      const p = path.join(root, "production", stage, "CONTEXT.md");
      if (!exists(p)) {
        fail(`production/${stage}/ is missing its stage contract CONTEXT.md`);
        continue;
      }
      const headings = new Set(read(p).split(/\r?\n/).map((l) => l.trim()));
      const missing = ["## Inputs", "## Outputs", "## Check"].filter((h) => !headings.has(h));
      if (missing.length) fail(`production/${stage}/CONTEXT.md is missing section(s): ${missing.join(", ")}`);
      else ok();
    }

    const skillsReadme = path.join(root, "skills", "README.md");
    if (isDir(skillsDir) && exists(skillsReadme)) {
      const listed = read(skillsReadme);
      for (const s of localSkills) {
        const re = new RegExp("(^|[\\s|`/(])" + s.replace(/[.*+?^${}()|[\]\\]/g, "\\$&") + "($|[\\s|`/)])", "m");
        if (!re.test(listed)) fail(`skill "${s}" is not listed in skills/README.md`);
        else ok();
      }
    } else if (!exists(skillsReadme)) {
      fail("skills/README.md is missing");
    }

    const claudeFile = path.join(root, "CLAUDE.md");
    if (exists(claudeFile)) {
      const text = read(claudeFile);
      const lines = text.split(/\r?\n/);
      const mapStart = lines.findIndex((l) => l.trim() === "## Folder map");
      if (mapStart === -1) {
        fail("CLAUDE.md has no \"## Folder map\" section");
      } else {
        let mapEnd = lines.findIndex((l, i) => i > mapStart && l.startsWith("## "));
        if (mapEnd === -1) mapEnd = lines.length;
        const map = lines.slice(mapStart, mapEnd).join("\n");
        for (const entry of fs.readdirSync(root, { withFileTypes: true })) {
          if (!entry.isDirectory() || entry.name.startsWith(".") || entry.name === "node_modules") continue;
          if (!map.includes(entry.name + "/")) fail(`top-level folder "${entry.name}/" is not in the CLAUDE.md folder map`);
          else ok();
        }
      }
      const MAP_LINE_LIMIT = 100;
      const count = lines.length - (lines[lines.length - 1] === "" ? 1 : 0);
      if (count > MAP_LINE_LIMIT) fail(`CLAUDE.md has ${count} lines (limit ${MAP_LINE_LIMIT}); move content into a linked reference file`);
      else ok();
    }

    // Relative markdown links in CLAUDE.md and every CONTEXT.md must resolve.
    const linkFiles = [];
    if (exists(claudeFile)) linkFiles.push(claudeFile);
    const walk = (dir) => {
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        if (entry.name === "node_modules" || entry.name === ".git" || entry.name === "build" || entry.name === "build_old" || entry.name === ".gradle") continue;
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) walk(full);
        else if (entry.name === "CONTEXT.md") linkFiles.push(full);
      }
    };
    walk(root);
    for (const file of linkFiles) {
      const text = read(file).replace(/```[\s\S]*?```/g, "");
      const re = /\[[^\]]*\]\(([^)\s]+)(?:\s+"[^"]*")?\)/g;
      let m;
      let bad = 0;
      let total = 0;
      while ((m = re.exec(text))) {
        let target = m[1].replace(/^<|>$/g, "");
        if (/^[a-z][a-z0-9+.-]*:/i.test(target) || target.startsWith("#") || target.startsWith("/")) continue;
        target = target.split("#")[0];
        if (!target) continue;
        try { target = decodeURIComponent(target); } catch {}
        total += 1;
        if (!exists(path.resolve(path.dirname(file), target))) {
          fail(`${rel(file)}: link "${m[1]}" does not resolve`);
          bad += 1;
        }
      }
      if (!bad) ok();
    }
  }

  // --- Bot job cards -----------------------------------------------------------
  {
    const required = [
      "README.md", "grok-bot.md", "agent-skills-brain.md", "permissions.md",
      "mistakes-to-rules.md", "mistake-log.md", "handoffs.md", "weekly-review.md",
    ];
    const botsDir = path.join(root, "_shared", "bots");
    for (const name of required) {
      const p = path.join(botsDir, name);
      if (!exists(p) || read(p).trim().length === 0) fail(`_shared/bots/${name} is missing or empty`);
      else ok();
    }
    const supporting = new Set([...required.filter((n) => n !== "grok-bot.md" && n !== "agent-skills-brain.md"), "token-efficiency.md", "providers.md"]);
    const cardFields = ["Job", "Inputs/triggers", "Output", "Never", "Ask me first"];
    if (isDir(botsDir)) {
      for (const entry of fs.readdirSync(botsDir, { withFileTypes: true })) {
        if (!entry.isFile() || !entry.name.endsWith(".md") || supporting.has(entry.name)) continue;
        const text = read(path.join(botsDir, entry.name));
        const missing = cardFields.filter((f) => !text.split(/\r?\n/).some((l) => l.startsWith(`- **${f}:**`)));
        if (missing.length) fail(`_shared/bots/${entry.name} is missing job card field(s): ${missing.join(", ")}`);
        else ok();
      }
    }
    if (!isDir(path.join(botsDir, "reviews"))) fail("_shared/bots/reviews/ folder is missing");
    else ok();

    const tokenRules = path.join(botsDir, "token-efficiency.md");
    if (!exists(tokenRules) || read(tokenRules).trim().length === 0) fail("_shared/bots/token-efficiency.md is missing or empty");
    else ok();

    // --- Token efficiency: loop state and handover size -----------------------
    const loopStateDir = path.join(botsDir, "state");
    const checkLoopState = (dir) => {
      for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
        const full = path.join(dir, entry.name);
        if (entry.isDirectory()) {
          checkLoopState(full);
        } else if (entry.isFile()) {
          const count = Array.from(read(full)).length;
          if (count >= 1000) fail(`${rel(full)} has ${count} characters; loop state must be under 1,000`);
          else ok();
        }
      }
    };
    if (isDir(loopStateDir)) checkLoopState(loopStateDir);
    else fail("_shared/bots/state/ folder is missing");

    if (!isDir(path.join(botsDir, "logs"))) fail("_shared/bots/logs/ folder is missing");
    else ok();

    const handoverActive = path.join(root, (manifest && manifest.handover && manifest.handover.active) || "handover/ACTIVE.md");
    if (exists(handoverActive)) {
      const bytes = fs.statSync(handoverActive).size;
      if (bytes > 6 * 1024) warn(`${rel(handoverActive)} is ${bytes} bytes (over 6 KB); archive older completed material per handover/README.md`);
      else ok();
    }

  }

// --- Report ------------------------------------------------------------------
console.log(`Workspace doctor — ${root}`);
console.log("");
for (const e of errors) console.log(`ERROR  ${e}`);
for (const w of warnings) console.log(`WARN   ${w}`);
if (!errors.length && !warnings.length) console.log("No issues found.");
console.log("");
console.log(`${passed} checks passed, ${warnings.length} warning(s), ${errors.length} error(s)`);
process.exit(errors.length ? 1 : 0);
