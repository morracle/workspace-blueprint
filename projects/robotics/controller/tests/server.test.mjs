import test from "node:test";
import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import net from "node:net";
import fs from "node:fs";
import os from "node:os";
import path from "node:path";
import { fileURLToPath } from "node:url";

const serverPath = fileURLToPath(new URL("../server.mjs", import.meta.url));

function freePort() {
  return new Promise((resolve, reject) => {
    const probe = net.createServer();
    probe.once("error", reject);
    probe.listen(0, "127.0.0.1", () => {
      const { port } = probe.address();
      probe.close(() => resolve(port));
    });
  });
}

async function startServer(t) {
  const dir = fs.mkdtempSync(path.join(os.tmpdir(), "mip-server-test-"));
  const logPath = path.join(dir, "mip-controller.log");
  const port = await freePort();
  const child = spawn(process.execPath, [serverPath, "--port", String(port)], {
    env: { ...process.env, MIP_LOG_FILE: logPath },
    stdio: ["ignore", "pipe", "pipe"],
  });
  let stdout = "";
  let stderr = "";
  child.stdout.setEncoding("utf8");
  child.stderr.setEncoding("utf8");
  child.stderr.on("data", (chunk) => { stderr += chunk; });

  await new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error(`server did not start\n${stdout}\n${stderr}`)), 5000);
    child.stdout.on("data", (chunk) => {
      stdout += chunk;
      if (stdout.includes("MiP controller running at")) {
        clearTimeout(timer);
        resolve();
      }
    });
    child.once("exit", (code) => {
      clearTimeout(timer);
      reject(new Error(`server exited with ${code}\n${stderr}`));
    });
  });

  t.after(async () => {
    if (child.exitCode === null) {
      child.kill();
      await Promise.race([
        new Promise((resolve) => child.once("exit", resolve)),
        new Promise((resolve) => setTimeout(resolve, 1000)),
      ]);
    }
    fs.rmSync(dir, { recursive: true, force: true });
  });

  return { base: `http://127.0.0.1:${port}`, logPath };
}

test("server hands out a session token and starts the log file with a header", async (t) => {
  const { base, logPath } = await startServer(t);
  const res = await fetch(`${base}/api/session`);
  assert.equal(res.status, 200);
  assert.match(res.headers.get("content-type"), /^application\/json/);
  const session = await res.json();
  assert.match(session.token, /^[0-9a-f]{48}$/);
  assert.ok(session.logFile.endsWith("mip-controller.log"), `unexpected logFile: ${session.logFile}`);
  assert.match(
    fs.readFileSync(logPath, "utf8"),
    /^===== MiP controller log - server started \d{4}-\d{2}-\d{2}T\d{2}:\d{2}:\d{2}\.\d{3}Z =====\n$/
  );
});

test("log endpoint validates token, content type and payload, and keeps one line per entry", async (t) => {
  const { base, logPath } = await startServer(t);
  const { token } = await (await fetch(`${base}/api/session`)).json();
  const post = (body, headers = {}) => fetch(`${base}/api/log`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-MiP-Log-Token": token, ...headers },
    body: typeof body === "string" ? body : JSON.stringify(body),
  });

  const noToken = await fetch(`${base}/api/log`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ lines: ["no token"] }),
  });
  assert.equal(noToken.status, 403);
  assert.equal((await post({ lines: ["wrong token"] }, { "X-MiP-Log-Token": "0".repeat(48) })).status, 403);
  assert.equal((await post({ lines: ["plain"] }, { "Content-Type": "text/plain" })).status, 415);
  assert.equal((await post("{not json")).status, 400);
  assert.equal((await post({ lines: "not an array" })).status, 400);
  assert.equal((await post({ lines: [1, 2, 3] })).status, 400);
  assert.equal((await post({ lines: Array.from({ length: 201 }, (_, i) => `line ${i}`) })).status, 400);

  const ok = await post({
    lines: [
      "2026-12-29T00:00:00.000Z TX   77 — Stop (0x77)",
      "second line\nINJECTED",
      "third\r\nline\r\nwith breaks",
      "",
    ],
  });
  assert.equal(ok.status, 204);

  const text = fs.readFileSync(logPath, "utf8");
  assert.ok(text.includes("\n2026-12-29T00:00:00.000Z TX   77 — Stop (0x77)\n"));
  assert.ok(text.includes("\nsecond line INJECTED\n"));
  assert.ok(!text.includes("\nINJECTED\n"));
  assert.ok(text.includes("\nthird line with breaks\n"));
  assert.ok(!text.includes("no token"));
  assert.ok(!text.includes("wrong token"));
  assert.ok(!text.includes("plain"));
  assert.ok(!text.includes("line 0"));
});

test("oversized log batches are rejected and sources or sibling files stay hidden", async (t) => {
  const { base, logPath } = await startServer(t);
  const { token } = await (await fetch(`${base}/api/session`)).json();

  const tooBig = await fetch(`${base}/api/log`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-MiP-Log-Token": token },
    body: JSON.stringify({ lines: ["x".repeat(70 * 1024)] }),
  });
  assert.equal(tooBig.status, 413);
  assert.equal((await fetch(`${base}/api/session`)).status, 200);
  assert.ok(!fs.readFileSync(logPath, "utf8").includes("xxxxxxxxxx"));

  assert.equal((await fetch(`${base}/app.js`)).status, 200);
  assert.equal((await fetch(`${base}/tests/mip-protocol.test.mjs`)).status, 404);
  assert.equal((await fetch(`${base}/server.mjs`)).status, 404);
  assert.equal((await fetch(`${base}/..%2fmip-controller.log`)).status, 403);
});
