---
name: emulator-download
description: Resumable, verified segmented downloader for Windows (Android system images and any large file). Fixed byte segments with manifest, parallel curl workers, prefix-hash verification against HTTP Range requests, assembly and optional ZIP extraction. Includes a one-time salvage path for the legacy part0.bin/part0.bin.next layout. Use whenever a big download (SDK system image, dataset, archive) keeps dropping or must resume without re-fetching.
---

# Resumable segmented downloads (Windows)

## What to use

All tools live in the workspace `tools/` folder. Prefer the generic engine; the
emulator wrapper just supplies the known image parameters.

| File | Purpose |
|------|---------|
| `tools/download-file.ps1` | **Generic engine.** Any URL, any size. Fixed segments, manifest, parallel curl workers, hash verification, assembly, optional ZIP extraction. |
| `tools/download-emulator-image.ps1` | Wrapper for the Android 35 google_apis x86_64 image (correct URL + size + extract target). |
| `tools/salvage-legacy-parts.ps1` | One-time recovery from the old `part0.bin` / `part0.bin.next` / `part1..5.bin` layout into `seg-00..05.bin`. |

## Quick start — any large file (future projects)

```powershell
# 1) Download + assemble (size auto-detected from Content-Range/Content-Length)
powershell -ExecutionPolicy Bypass -File tools\download-file.ps1 `
  -Url "https://example.com/big.zip" -Parts 6 `
  -WorkDir "C:\dl\big" -Output "C:\dl\big\big.zip"

# 2) Resume / verify only (safe to re-run; completed segments are skipped)
powershell -ExecutionPolicy Bypass -File tools\download-file.ps1 `
  -Url "https://example.com/big.zip" -WorkDir "C:\dl\big" -Output "C:\dl\big\big.zip" -VerifyOnly
```

Useful flags: `-Total <bytes>` (skip auto-detect), `-ChunkMB 8`, `-Force`
(overwrite a mismatched manifest), `-RemoveSegments` (delete `seg-*.bin` after a
verified assembly), `-ExtractZipTo <dir>` (extract a ZIP and lift a single
top-level folder's contents into the target — the Android image layout).

## Android 35 image — current known-good values

- URL (verified 2026-12-31 with `HEAD`: `Accept-Ranges: bytes`, exact length):
  `https://dl.google.com/android/repository/sys-img/google_apis/x86_64-35_r09.zip`
- Total: **1,738,815,903 bytes**
- Installed to: `%LOCALAPPDATA%\Android\Sdk\system-images\android-35\google_apis\x86_64`
- AVD created: `nseet35` (Pixel 6 profile, WHPX acceleration works)

> The often-guessed `sys-img/google_apis/x86_64_r03.zip` / `x86-64_r03.zip`
> names are **404**. The authoritative URL comes from the original project
> script (`projects/senior-citizen-reminder/tools/download-emulator-image.ps1`)
> or the SDK repository XML / `sdkmanager --list`.

Normal resume + assemble + extract:

```powershell
powershell -ExecutionPolicy Bypass -File tools\download-emulator-image.ps1 -VerifyOnly
powershell -ExecutionPolicy Bypass -File tools\download-emulator-image.ps1
```

## How the engine works

1. **Size discovery**: ranged GET `bytes=0-0`, parse `Content-Range: bytes 0-0/TOTAL`
   (falls back to `HEAD` `Content-Length`).
2. **Manifest** `download-manifest.json` records `{url,total,parts}`. A resume
   that would mix a different URL/size/segment count is refused unless `-Force`.
3. **Fixed segments**: the file is split into `-Parts` byte ranges. `seg-00.bin`,
   `seg-01.bin`, … are each a **prefix of their own segment** — never a naive
   concatenation of whatever files exist.
4. **Prefix verification**: before resuming, the first 1 MiB of every non-empty
   segment is SHA-256 compared against the server range it claims to belong to.
   A wrong/stray file aborts with a clear message.
5. **Parallel workers**: one hidden PowerShell worker per incomplete segment
   (`-Worker` mode). Each downloads its missing tail in 8 MiB chunks with
   `curl.exe --fail --retry-all-errors --speed-limit/--speed-time`, appends the
   chunk, and loops. Logs: `worker-NN.out.log` / `.err.log`.
6. **Authoritative completion = exact segment byte size** (not process exit
   codes — see gotcha below).
7. **Assemble** segments in order into `-Output`, verify final size, optionally
   extract the ZIP (.NET `ZipFile` validates CRCs while extracting).

## Salvaging the legacy part layout (this machine, Dec 2026)

The first downloader used 6 parallel fixed segments and wrote
`part0.bin`…`part5.bin` (each a ~15 MB prefix when interrupted). A later
single-stream resume attempt wrote `part0.bin.next` (~1.03 GB). Hash probes
against the server proved:

- `part0.bin` = file bytes `[0, len(part0.bin))` (seg0 prefix).
- `part0.bin.next` = **contiguous tail starting at `len(part0.bin)`**, covering
  the rest of seg0, all of seg1/seg2, and part of seg3. It **overlaps** the
  ranges that `part1.bin`/`part2.bin`/`part3.bin` are prefixes of.
- `part4.bin` / `part5.bin` are prefixes of seg4/seg5.

So concatenating `part0.bin + part0.bin.next + part1..5.bin` (the first rewrite
of the tool) produced a corrupt, oversized image. `salvage-legacy-parts.ps1`
re-probes `.next` at 0/25/50/75%/tail against live ranges, then rebuilds:

```
seg00 = part0.bin + .next[0 .. chunk-len(part0))
seg01 = .next[chunk-len(part0) .. +chunk)
seg02 = .next[...]
seg03 = .next[3*chunk-len(part0) .. end]   (partial; engine finishes it)
seg04 = part4.bin ; seg05 = part5.bin
```

Legacy files are left untouched. After salvage, run the wrapper normally.

## Gotchas (paid for in time)

- **`curl` without `--fail` saves the 404 HTML body** (1449 bytes here) as if it
  were data. Always use `--fail` and check the downloaded chunk size.
- **`System.Net.WebClient` + `Range`** threw on this box for the same request
  that `curl.exe -r` handled; prefer `curl.exe`.
- **PowerShell parses `"$var:text"` as a scope qualifier** (`$var:`). Use
  `"{0}:" -f $var` or `${var}:`.
- **The shell tool mangles `$`, `$_`, backslashes and quotes in inline
  `powershell -Command "..."`.** Put logic in a `.ps1` file under `tools/` and
  run `-File`. Never inline loops with `$_`.
- **`Start-Process -PassThru` ExitCode can be `$null` after a clean worker
  exit** in the parent; `$null -ne 0` is `$true` and produced a false "workers
  failed" throw after a 100% download. Completion is decided by exact segment
  sizes; worker logs carry real errors.
- **Wrong URL guesses 404.** Confirm with `curl.exe -sI <url>` and read
  `Content-Length` / `Accept-Ranges` before writing a downloader.
- **Gradle build dir lock** on this PC: `cmd /c 'rd /s /q "...\android\app\build"'`
  then rebuild. Build via a `.bat` file (inline quoted gradle paths get mangled).
- Emulator: WHPX works (`emulator -accel-check` → usable). Boot headless/windowed
  with `-gpu swiftshader_indirect`; use `adb wait-for-device` +
  `getprop sys.boot_completed` before installing.
- The emulator window can be closed externally, which ends the background
  `emulator.exe` task and removes the device; just reboot the AVD. App data
  survives reboots. Reset test-mutated app state with
  `adb shell pm clear com.nseet.app`.

## Smoke-testing the Nseet app on the emulator

Reusable helpers (all in workspace `tools/`, default serial `emulator-5554`):

- `create-avd.ps1` — create the `nseet35` AVD.
- `wait-boot.ps1` — block until `sys.boot_completed=1`.
- `nseet-deploy.ps1` — `adb install -r`, grant `RECORD_AUDIO` / `CAMERA` /
  `POST_NOTIFICATIONS`, launch via monkey.
- `nseet-shot.ps1 -Name x` — screenshot to `tools/shots/x.png`.
- `nseet-dump.ps1 -Name x` — uiautomator dump + UTF-8 report `x-report.txt`
  (use `ui-report.mjs`; PowerShell 5.1 mangles Arabic in inline scripts).
- `nseet-tap.ps1 -X .. -Y .. -Name x` / `nseet-probe.ps1 ...` — tap, then
  capture screenshot/UI and `NseetFB` logcat lines.
- `nseet-scroll.ps1 -Name x -Swipes n` — scroll the settings list and re-dump.

Lessons from the 2026-12-31 smoke test:

- A drawable that AAPT accepts can still crash at inflation: a `<layer-list>`
  `<item>` with no `android:drawable` and no child drawable throws
  `Resources$NotFoundException: ... <item> tag requires a 'drawable' attribute`.
  Use a vector child (`ic_wave_bars.xml`).
- A custom `View.performClick()` override that calls `super.performClick()`
  already runs the `OnClickListener`; a listener that calls `performClick()`
  again recurses into a click/log storm. Listeners should only play feedback;
  the view owns toggle + `onChange`.
- The system Camera app on this image can crash with
  `No valid video file descriptor` for `ACTION_VIDEO_CAPTURE` — that is
  `com.android.camera2`, not Nseet.
- Settings rows recreate the Activity for `lang/mode/textSize/highContrast/...`
  (scroll restored via `EXTRA_SCROLL`); `feedbackMode`/`defaultDuration` do not.
  Re-dump bounds after any recreate — stale coordinates land on the wrong row.
- Verify feedback-mode logic with the JVM unit tests
  (`FeedbackPolicyTest`, 8 cases) rather than coordinate tapping.
