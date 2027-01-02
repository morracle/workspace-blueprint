// apk-portal.mjs — dependency-free LAN download portal for the Nseet debug APK.
// Serves the latest built APK (and a simple phone-friendly page) over Wi-Fi.
// The APK's size and modified time are read on every request, so a rebuild is
// picked up without restarting the portal.
// Usage: node tools/apk-portal.mjs [port]
import http from "node:http";
import { createReadStream, statSync, existsSync } from "node:fs";
import { networkInterfaces } from "node:os";
import { fileURLToPath } from "node:url";
import path from "node:path";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const workspace = path.resolve(__dirname, "..");
const APK_CANDIDATES = [
  path.join(workspace, "projects/senior-citizen-reminder/android/app/build/outputs/apk/debug/app-debug.apk"),
  path.join(process.env.USERPROFILE || "", "Downloads/Nseet-0.1.0-debug.apk"),
];
// Pick the APK on each request: the first candidate that exists right now.
function currentApk() {
  return APK_CANDIDATES.find((p) => p && existsSync(p));
}
const PORT = Number(process.argv[2] || process.env.APK_PORT || 8790);

if (!currentApk()) {
  console.error("APK not found. Build it first: tools\\verify.ps1 or run-build.bat");
  process.exit(1);
}

function lanAddresses() {
  const out = [];
  const nets = networkInterfaces();
  for (const name of Object.keys(nets)) {
    for (const ni of nets[name] || []) {
      if (ni.family === "IPv4" && !ni.internal) out.push({ name, address: ni.address });
    }
  }
  return out;
}

const page = (size) => `<!doctype html><html lang="en"><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Nseet APK download</title>
<style>
body{font-family:system-ui,Segoe UI,Roboto,sans-serif;background:#0c1714;color:#e8f5ef;margin:0;min-height:100vh;display:grid;place-items:center;padding:24px}
.card{max-width:520px;width:100%;background:#12241f;border:1px solid #2c574b;border-radius:22px;padding:28px;box-shadow:0 20px 60px rgba(0,0,0,.45)}
h1{margin:0 0 6px;font-size:26px} .ar{color:#7fe0c8;font-weight:600}
p{color:#a9c6bb;line-height:1.5;margin:8px 0}
a.btn{display:block;text-align:center;text-decoration:none;background:linear-gradient(180deg,#8fe6cf,#5cc7ad);color:#08201a;font-weight:800;font-size:19px;padding:16px;border-radius:16px;margin:20px 0 10px}
.meta{font-size:13px;color:#7fa398;word-break:break-all}
ol{padding-inline-start:20px;color:#cfe4dc;line-height:1.6}
code{background:#0a1713;padding:2px 6px;border-radius:6px}
</style></head><body><div class="card">
<h1>Nseet <span class="ar">نسيت</span></h1>
<p>Android test build <b>0.1.0 (debug)</b> &middot; ${(size / 1048576).toFixed(2)} MB &middot; Android 8.0+</p>
<a class="btn" href="/Nseet.apk" download="Nseet-0.1.0-debug.apk">Download APK</a>
<p class="meta">If the download does not start, open <code>http://${"HOST"}:${PORT}/Nseet.apk</code> in Chrome.</p>
<ol>
<li>Tap <b>Download APK</b>, then open the file.</li>
<li>Allow <b>install unknown apps</b> for Chrome / your file manager.</li>
<li>Install &amp; open <b>نسيت</b>. Same Wi-Fi as the PC is required.</li>
</ol></div></body></html>`;

const server = http.createServer((req, res) => {
  try {
    const url = new URL(req.url, "http://localhost");
    if (url.pathname === "/" || url.pathname === "/index.html") {
      const host = req.headers.host?.split(":")[0] || "HOST";
      const apk = currentApk();
      if (!apk) {
        res.writeHead(404, { "Content-Type": "text/plain" });
        res.end("APK not found");
        return;
      }
      const { size } = statSync(apk);
      res.writeHead(200, { "Content-Type": "text/html; charset=utf-8", "Cache-Control": "no-store" });
      res.end(page(size).replaceAll("HOST", host));
      return;
    }
    if (url.pathname === "/Nseet.apk") {
      const apk = currentApk();
      if (!apk) {
        res.writeHead(404, { "Content-Type": "text/plain" });
        res.end("APK not found");
        return;
      }
      const st = statSync(apk);
      res.writeHead(200, {
        "Content-Type": "application/vnd.android.package-archive",
        "Content-Length": st.size,
        "Last-Modified": st.mtime.toUTCString(),
        "Content-Disposition": 'attachment; filename="Nseet-0.1.0-debug.apk"',
        "Cache-Control": "no-store",
      });
      createReadStream(apk).pipe(res);
      console.log(`[${new Date().toISOString()}] APK downloaded by ${req.socket.remoteAddress}`);
      return;
    }
    res.writeHead(404, { "Content-Type": "text/plain" });
    res.end("Not found");
  } catch (e) {
    res.writeHead(500); res.end("server error"); console.error(e);
  }
});

server.listen(PORT, "0.0.0.0", () => {
  console.log("Nseet APK portal running");
  console.log("  file:", currentApk());
  for (const { name, address } of lanAddresses()) {
    console.log(`  http://${address}:${PORT}/   (${name})`);
  }
  console.log(`  local: http://localhost:${PORT}/`);
});
