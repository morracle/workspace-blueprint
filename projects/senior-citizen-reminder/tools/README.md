---
title: "Nseet — Android Toolchain Setup"
status: working
created: 2026-12-30
updated: 2026-12-31
tags: [android, toolchain, build, setup]
---

# Android Toolchain (user-scope, no admin rights)

This machine had no Java, Gradle or Android SDK. `setup-android-toolchain.ps1` installs them under
the user profile (nothing machine-wide, no administrator prompt):

| Component | Version | Location |
|---|---|---|
| JDK (Eclipse Temurin) | 21.0.13.1 LTS | `%USERPROFILE%\tools\jdk-21` |
| Gradle | 8.9 | `%USERPROFILE%\tools\gradle-8.9` |
| Android SDK cmdline-tools | latest | `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest` |
| Platform | `platforms;android-35` | `%LOCALAPPDATA%\Android\Sdk\platforms\android-35` |
| Build-tools | `35.0.0` | `%LOCALAPPDATA%\Android\Sdk\build-tools\35.0.0` |
| Platform-tools (`adb`) | 37.0.3 | `%LOCALAPPDATA%\Android\Sdk\platform-tools` |

## Scripts

- `setup-android-toolchain.ps1` — idempotent installer. Re-running skips anything already
  downloaded/extracted. Accepts the SDK licences, installs the packages, and persists
  `JAVA_HOME`, `ANDROID_HOME`, `ANDROID_SDK_ROOT` and `PATH` entries at **User** scope.
- `android-env.ps1` - dot-source (`. .\tools\android-env.ps1`) to load the same variables into
  the *current* PowerShell session. Not needed in new terminals.
- `download-emulator-image.ps1` - resumable downloader + extractor for the Android 35
  `google_apis;x86_64` emulator system image (1.74 GB). Use it instead of `sdkmanager` for that
  image: `sdkmanager` shows no progress and loses the whole download on a connection reset. It
  writes to `Sdk\.downloads`, verifies the byte count, extracts into
  `Sdk\system-images\android-35\google_apis\x86_64`, and resumes if restarted. Default `-Parts 6`;
  use `-Parts 1` on a slow link (parallel ranges did not help here).
- `gen-android-strings.mjs` - regenerates `android/app/src/main/res/values/strings.xml` (Arabic)
  and `values-en/strings.xml` from `prototype/src/i18n.js`. Run after any dictionary change.
- `verify.ps1` - one-command quality gate used by the workspace `maintenance-loop` skill:
  runs `testDebugUnitTest` + `assembleDebug` in one Gradle invocation and reports the APK.
  Use `-SkipTests` or `-Lint` (`lintDebug`).

## Build speed (2027-01-02)

- The gate first regenerates `strings.xml` from `prototype/src/i18n.js`; the generator now leaves the files untouched when nothing changed, so Gradle does not redo resources.
- Gradle keeps its daemon warm between runs (`verify.ps1` no longer passes `--no-daemon`) and uses the build cache, parallel execution and the configuration cache (`android/gradle.properties`).
- Full gate (default, all unit tests): `powershell -ExecutionPolicy Bypass -File tools\verify.ps1`. Use it before every commit.
- Fast gate for inner-loop builds: add `-Fast`. It builds the debug APK only and skips the unit tests (and lint).
- The Wi-Fi portal reads the APK size and modified time on every request, so it no longer needs a restart after a rebuild.

## Phone test build & Wi-Fi portal

- `tools/prepare-phone-apk.ps1` (workspace root `tools/`) copies the latest tested debug APK to
  `C:\Users\Morad\Downloads\Nseet-0.1.0-debug.apk`, prints its SHA-256 and runs `aapt2` badging + `apksigner verify`.
- `node tools/apk-portal.mjs 8790` (workspace root) serves a phone-friendly download page at
  `http://<LAN-IP>:8790/` and the APK at `/Nseet.apk`. Since 2027-01-02 it reads the APK size and modified time on every request,
  so a rebuild shows up without a restart.
- App UX notes: mic is hold-to-record (`MediaRecorder` → `filesDir/audios/<id>.m4a`,
  `Reminder.hasAudio/audioSeconds`; no transcription); untitled reminders get `task.autoNumber`
  from `Store.nextTaskNumber()`; `KnobView` draws a countdown ring driven by
  `MainActivity.updateCountdownRing()`; Settings `defaultDuration`/`feedbackMode`/`durationControl`
  chips rebuild in place (`SettingsActivity.rebuildSettings()`) and confirm via `selectionFeedback()`.

## Diagnostic log & user-shareable error report

The app keeps a small rotating on-device log (`AppLog.kt` →
`filesDir/logs/nseet-log.txt`, ~256 KB + one backup), installs an uncaught-exception
handler, and records key feedback/voice/camera events. In **Settings → Privacy and data →
Share error & data log**, `AppLog.buildReport()` assembles a UTF-8 `.txt` (app/device
info, settings JSON, reminders JSON, event/error log) and the system share sheet opens via
the zero-AndroidX `LogShareProvider` (authority `${applicationId}.logshare`,
`filesDir/shared/`). Users can send it to any app on their phone. Do not hand-edit
`strings.xml`; add the matching keys to `prototype/src/i18n.js` and run
`gen-android-strings.mjs`.

## Use in a new terminal

```powershell
java -version                      # openjdk 21.0.13.1
gradle --version                   # Gradle 8.9
adb version
sdkmanager --list_installed
```

If a terminal was opened before setup finished, run `. .\tools\android-env.ps1` once.

## Verified

- `java -version` → OpenJDK 21.0.13.1 LTS; `gradle --version` → Gradle 8.9; `adb version` → 1.0.41;
  `sdkmanager --list_installed` → `platforms;android-35`, `build-tools;35.0.0`, `platform-tools 37.0.3`.
- `gradle assembleDebug` on a minimal app (compileSdk 35, AGP 8.7.3, minSdk 26): **BUILD SUCCESSFUL**
  in 3m 20s on first run (AGP + dependencies downloaded, plus AGP's default Build-Tools 34.0.0);
  produced `app-debug.apk` (7 KB) with `package com.example.smoke`, `targetSdkVersion 35`, and a
  launchable `MainActivity` confirmed via `aapt2 dump badging`. Later builds are much faster.
- The emulator image is downloaded and the **`nseet35` AVD (Pixel 6, WHPX) boots**; the app
  installs and smoke-tests via the workspace `tools/nseet-*.ps1` helpers. To run on a real
  phone: enable USB debugging, connect it, then `adb devices` and `adb install <apk>`.
- The native app in `android/` builds (`tools/verify.ps1`) and its **26 JVM unit tests**
  (18 `VoiceParserTest` + 8 `FeedbackPolicyTest`) pass; see `android/README.md`.

## Caveats

- Android Studio is not installed (only the command-line toolchain). Gradle builds and `adb`
  installs work without it; a full IDE is optional.
- APK signing for release and Play Store upload are not set up.
- These are user-scope installs: another Windows user on the same PC would need to run the script
  themselves.

## Build modes (Morad's rule, 2027-01-02)

**B is the main option (Morad, 2027-01-02).** At the start of each build round, briefly say you're going with B (recommended) and that A is available, then go ahead with B without waiting. Only offer the A/B choice and wait when Morad asks for something different, such as checking a single change on his phone.

- **A. Separate test build per change:** each fix gets its own quick build, test run and APK on the download page. Use it when you want to try each change on the phone as it lands.
- **B. Continuous build-to-fix (main, recommended):** While working, only -Fast builds (no tests). The full test suite, smoke test and emulator checks run once, on the final build. Fix anything that fails, then re-run only what is needed until clean, and publish only one final clean build to the download page.



## Smoke test (emulator)

```
powershell -ExecutionPolicy Bypass -File tools\smoke.ps1
```

Installs the debug APK on emulator-5554, launches Nseet, and opens home, three running reminders, a selected reminder card, Settings, the alarm screen and playback (if a recording exists) through the debug-only shortcuts, so nothing has to be scrolled. It saves screenshots under `%TEMP%\nseet-smoke` and exits 1 if logcat shows a FATAL exception, an ANR in com.nseet.app, or the camera "No valid video file descriptor" error.

## Debug-only test shortcuts

These exist only in debug builds (`android/app/src/debug`). They are not in a release build. Wrapper:

```
powershell -ExecutionPolicy Bypass -File tools\dev-shortcuts.ps1 <command> [value]
```

| Command | What it does |
|---|---|
| `home` | Open the home screen |
| `settings` | Open Settings |
| `alarm` | Open the alarm screen |
| `playback` | Open playback for a recording, if one exists |
| `create 5,10,15` | Create reminders with those durations in minutes (debug allows 1 minute) |
| `clear` | Clear all reminders |
| `lang ar` or `lang en` | Set the app language |
| `select 2` | Show reminder 2 (1-based, by due time) on the knob |

Raw form: `adb -s emulator-5554 shell am broadcast -n com.nseet.app/.DebugReceiver -a com.nseet.app.DEBUG --es cmd create --es durations "5,10,15"`. On Android 14 and later, a shortcut that opens a screen is blocked if Nseet is not already in the foreground, so launch the app first.

## Install on the phone over Wi-Fi

```
powershell -ExecutionPolicy Bypass -File tools\phone-install.ps1
```

If `adb devices` lists a phone as an ip:port device, the script runs `adb -s <ip:port> install -r` with the latest debug APK. If no phone is connected, it prints one line and exits 0.

One-time setup on the phone: turn on Developer options, open Wireless debugging, tap "Pair device with pairing code", then:

```
powershell -ExecutionPolicy Bypass -File tools\phone-install.ps1 -Pair -PairAddress <ip:pairing-port> -Code <6 digits> -ConnectAddress <ip:port>
```

The pairing code and addresses are not stored.

### Pair with QR code (recommended)

On the phone: turn on **Developer options**, open **Wireless debugging**, tap **Pair device with QR code**, then scan the QR code that opens on the PC:

```
powershell -ExecutionPolicy Bypass -File tools\pair-phone.ps1
```

The phone and PC must be on the same Wi-Fi network. Once paired, `adb` normally reconnects to the phone on its own over mDNS later, so future builds only need `tools\phone-install.ps1`. The manual 6-digit code flow (`phone-install.ps1 -Pair ...`) remains available as a fallback.


## 2-minute phone check

1. Sounds: turn the knob and listen for the step sound; start a reminder and hear the confirmation.
2. Knob: set a time, then tap a running reminder card and check the knob shows that reminder in its colour. Tap "New reminder" to go back.
3. Short reminder: start the shortest reminder and wait for it to ring, with the screen off.
4. Video: record a short video from "Record video", start the reminder, then tap "Watch video" and check it plays, centred.

## Online caregiver alerts (Telegram & ntfy)

Off by default. Both options are free and send alerts directly from the phone over HTTPS without a cloud backend.

- **Telegram:**
  1. Open Telegram, message `@BotFather`, send `/newbot`, and copy the bot token.
  2. In Nseet **Settings → Caregiver**, turn on **Caregiver alert** and **Telegram alert**, and paste the token (stored in app-private prefs and never logged).
  3. Have the caregiver open the bot in Telegram and tap **Start**.
  4. In Nseet, tap **Find chat ID**, then tap **Send test alert** to confirm delivery.
- **ntfy (backup / no account):**
  1. Turn on **Caregiver alert** and **ntfy push alert** in Nseet **Settings → Caregiver**. Nseet generates a random private topic (30 characters).
  2. Install the free **ntfy** app on the caregiver's phone and subscribe to that topic (use **Copy** or **Share** in Nseet).
  3. Tap **Send test alert** in Nseet to confirm the push arrives.
