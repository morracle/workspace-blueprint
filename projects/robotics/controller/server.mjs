#!/usr/bin/env node
// Tiny static server for the MiP controller. Web Bluetooth only works in a
// secure context, so the page must be opened on http://localhost — not as a
// file:// URL. Zero dependencies, Node 18+.
//
// Usage: node server.mjs [--port 8787] [--open] [--help]

import http from "node:http";
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";
import { spawn } from "node:child_process";

const root = path.dirname(fileURLToPath(import.meta.url));
const host = "127.0.0.1";

// The Bluetooth log lives next to the controller folder so it is easy to find:
// projects/robotics/mip-controller.log. MIP_LOG_FILE is a test override.
const logFile = path.resolve(process.env.MIP_LOG_FILE || path.join(root, "..", "mip-controller.log"));
const logToken = crypto.randomBytes(24).toString("hex");
const MAX_LOG_BODY_BYTES = 64 * 1024;
const MAX_LOG_LINES_PER_POST = 200;
const MAX_LOG_LINE_CHARS = 1200;
let logError = null;

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".js": "text/javascript; charset=utf-8",
  ".mjs": "text/javascript; charset=utf-8",
  ".css": "text/css; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".svg": "image/svg+xml",
  ".png": "image/png",
  ".ico": "image/x-icon",
  ".txt": "text/plain; charset=utf-8",
  ".md": "text/markdown; charset=utf-8",
};

function usage() {
  console.log(`MiP controller server

Usage:
  node server.mjs [--port 8787] [--open]

Options:
  --port <n>   port on 127.0.0.1 (default 8787; if busy, the next free port is used)
  --open       open the page in Edge or Chrome after starting
  -h, --help   show this help

The Bluetooth log is appended to mip-controller.log in the project folder
(projects/robotics/mip-controller.log), next to this controller folder.

Keep this window open while using the controller. Press Ctrl+C to stop.`);
}

function parseArgs(argv) {
  const flags = { open: false, port: 8787, portFixed: false };
  for (let i = 0; i < argv.length; i++) {
    const arg = argv[i];
    if (arg === "-h" || arg === "--help") flags.help = true;
    else if (arg === "--open") flags.open = true;
    else if (arg === "--port") {
      const value = Number(argv[++i]);
      if (!Number.isInteger(value) || value < 1 || value > 65535) {
        throw new Error("--port needs an integer from 1 to 65535");
      }
      flags.port = value;
      flags.portFixed = true;
    } else {
      throw new Error(`unknown option: ${arg}`);
    }
  }
  return flags;
}

function browserCandidates() {
  if (process.platform === "win32") {
    const pf = process.env.ProgramFiles || "C:\\Program Files";
    const pf86 = process.env["ProgramFiles(x86)"] || "C:\\Program Files (x86)";
    const local = process.env.LOCALAPPDATA || "";
    return [
      path.join(pf86, "Microsoft", "Edge", "Application", "msedge.exe"),
      path.join(pf, "Microsoft", "Edge", "Application", "msedge.exe"),
      path.join(pf, "Google", "Chrome", "Application", "chrome.exe"),
      path.join(pf86, "Google", "Chrome", "Application", "chrome.exe"),
      local && path.join(local, "Google", "Chrome", "Application", "chrome.exe"),
    ].filter(Boolean);
  }
  if (process.platform === "darwin") return ["/Applications/Google Chrome.app", "/Applications/Microsoft Edge.app"];
  return ["/usr/bin/google-chrome", "/usr/bin/chromium", "/usr/bin/chromium-browser", "/usr/bin/microsoft-edge"];
}

function openBrowser(url) {
  const browser = browserCandidates().find((p) => {
    try { return fs.statSync(p).isFile(); } catch { return false; }
  });
  let command;
  let args;
  if (browser) {
    command = browser;
    args = [url];
  } else if (process.platform === "win32") {
    command = "cmd";
    args = ["/c", "start", "", url];
  } else if (process.platform === "darwin") {
    command = "open";
    args = [url];
  } else {
    command = "xdg-open";
    args = [url];
  }
  try {
    const child = spawn(command, args, { detached: true, stdio: "ignore" });
    child.on("error", () => console.log(`Could not launch a browser automatically. Open ${url} manually.`));
    child.unref();
  } catch {
    console.log(`Could not launch a browser automatically. Open ${url} manually.`);
  }
}

function send(res, status, body, headers = {}) {
  res.writeHead(status, {
    "Content-Type": "text/plain; charset=utf-8",
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
    ...headers,
  });
  res.end(body);
}

function sendJson(res, status, value) {
  send(res, status, JSON.stringify(value), { "Content-Type": "application/json; charset=utf-8" });
}

function displayLogFile() {
  const workspaceRoot = path.resolve(root, "..", "..", "..");
  const rel = path.relative(workspaceRoot, logFile);
  if (rel && rel !== ".." && !rel.startsWith(".." + path.sep) && !path.isAbsolute(rel)) {
    return rel.split(path.sep).join("/");
  }
  return logFile;
}

function initLogFile() {
  const now = new Date().toISOString();
  try {
    fs.mkdirSync(path.dirname(logFile), { recursive: true });
    let fresh = true;
    try { fresh = fs.statSync(logFile).size === 0; } catch { fresh = true; }
    const header = fresh
      ? `===== MiP controller log - server started ${now} =====\n`
      : `\n===== MiP controller server started ${now} =====\n`;
    fs.appendFileSync(logFile, header, "utf8");
  } catch (err) {
    logError = err;
  }
}

function hasValidToken(req) {
  const supplied = req.headers["x-mip-log-token"];
  if (typeof supplied !== "string") return false;
  const a = Buffer.from(supplied);
  const b = Buffer.from(logToken);
  return a.length === b.length && crypto.timingSafeEqual(a, b);
}

// The page posts batches of already-formatted log lines. Requiring a per-run
// token in a custom header keeps other websites from writing to the log file,
// and every line is flattened to a single line before it is appended.
function handleLogPost(req, res) {
  if (logError) {
    sendJson(res, 503, { error: "Log file is not writable" });
    return;
  }
  if (!hasValidToken(req)) {
    send(res, 403, "Forbidden");
    return;
  }
  const type = String(req.headers["content-type"] || "").toLowerCase();
  if (!type.startsWith("application/json")) {
    send(res, 415, "Content-Type must be application/json");
    return;
  }

  let body = "";
  let tooLarge = false;
  req.setEncoding("utf8");
  req.on("data", (chunk) => {
    if (tooLarge) return;
    body += chunk;
    if (Buffer.byteLength(body, "utf8") > MAX_LOG_BODY_BYTES) {
      tooLarge = true;
      body = "";
    }
  });
  req.on("error", () => {
    if (!res.headersSent) send(res, 400, "Bad request");
  });
  req.on("end", () => {
    if (tooLarge) {
      send(res, 413, "Log batch too large");
      return;
    }
    let payload;
    try {
      payload = JSON.parse(body);
    } catch {
      send(res, 400, "Invalid JSON");
      return;
    }
    const lines = payload?.lines;
    if (
      !Array.isArray(lines) ||
      lines.length > MAX_LOG_LINES_PER_POST ||
      !lines.every((line) => typeof line === "string")
    ) {
      send(res, 400, `Expected { "lines": string[] } with at most ${MAX_LOG_LINES_PER_POST} lines`);
      return;
    }
    const clean = lines
      .map((line) => line
        .replace(/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]+/g, " ")
        .replace(/\r?\n|\r/g, " ")
        .slice(0, MAX_LOG_LINE_CHARS)
        .trimEnd())
      .filter((line) => line.length > 0);
    if (clean.length === 0) {
      send(res, 204, "");
      return;
    }
    fs.appendFile(logFile, clean.join("\n") + "\n", "utf8", (err) => {
      if (err) {
        logError = err;
        send(res, 500, "Could not write log file");
        return;
      }
      send(res, 204, "");
    });
  });
}

function createServer() {
  return http.createServer((req, res) => {
    let pathname;
    try {
      pathname = decodeURIComponent(new URL(req.url, `http://${host}`).pathname);
    } catch {
      send(res, 400, "Bad request");
      return;
    }

    if (pathname === "/api/session") {
      if (req.method !== "GET") {
        send(res, 405, "Method not allowed", { Allow: "GET" });
        return;
      }
      if (logError) {
        sendJson(res, 503, { error: "Log file is not writable", logFile: displayLogFile() });
        return;
      }
      sendJson(res, 200, { token: logToken, logFile: displayLogFile() });
      return;
    }

    if (pathname === "/api/log") {
      if (req.method !== "POST") {
        send(res, 405, "Method not allowed", { Allow: "POST" });
        return;
      }
      handleLogPost(req, res);
      return;
    }

    if (req.method !== "GET" && req.method !== "HEAD") {
      send(res, 405, "Method not allowed", { Allow: "GET, HEAD" });
      return;
    }
    if (pathname === "/") pathname = "/index.html";

    // Never serve sibling files (e.g. tests or server source) or anything outside controller/.
    const filePath = path.resolve(root, "." + pathname);
    const inside = filePath === root || filePath.startsWith(root + path.sep);
    if (!inside) {
      send(res, 403, "Forbidden");
      return;
    }
    const relative = path.relative(root, filePath).split(path.sep);
    if (relative[0] === "tests" || relative[0] === "server.mjs" || path.basename(filePath) === "server.mjs") {
      send(res, 404, "Not found");
      return;
    }

    let target = filePath;
    try {
      const stat = fs.statSync(target);
      if (stat.isDirectory()) {
        target = path.join(target, "index.html");
        if (!fs.statSync(target).isFile()) throw new Error("not a file");
      }
    } catch {
      send(res, 404, "Not found");
      return;
    }

    const ext = path.extname(target).toLowerCase();
    const type = MIME[ext] || "application/octet-stream";
    const headers = {
      "Content-Type": type,
      "Cache-Control": "no-store",
      "X-Content-Type-Options": "nosniff",
    };
    try {
      const body = fs.readFileSync(target);
      res.writeHead(200, { ...headers, "Content-Length": body.length });
      res.end(req.method === "HEAD" ? undefined : body);
    } catch (err) {
      send(res, 500, `Could not read file: ${err.message}`);
    }
  });
}

let flags;
try {
  flags = parseArgs(process.argv.slice(2));
} catch (err) {
  console.error(`Error: ${err.message}\n`);
  usage();
  process.exit(1);
}
if (flags.help) {
  usage();
  process.exit(0);
}

const server = createServer();
let port = flags.port;
let attempts = 0;

server.on("error", (err) => {
  if (err.code === "EADDRINUSE" && !flags.portFixed && attempts < 20) {
    attempts += 1;
    port += 1;
    server.listen(port, host);
    return;
  }
  if (err.code === "EADDRINUSE") console.error(`Error: port ${port} on ${host} is already in use. Try --port <other>.`);
  else console.error(`Server error: ${err.message}`);
  process.exit(1);
});

server.on("listening", () => {
  initLogFile();
  const url = `http://${host}:${port}/`;
  console.log(`MiP controller running at ${url}`);
  if (logError) console.warn(`Warning: cannot write the Bluetooth log file (${logError.message}).`);
  else console.log(`Bluetooth log file: ${logFile}`);
  console.log("Keep this window open while using the controller. Press Ctrl+C to stop.");
  if (flags.open) openBrowser(url);
});

server.listen(port, host);

process.on("SIGINT", () => {
  console.log("\nStopping MiP controller server.");
  server.close(() => process.exit(0));
});
