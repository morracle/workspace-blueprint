---
title: "Nseet — native Android scaffold"
status: archived
created: 2026-12-30
updated: 2026-12-30
tool: "OpenCode"
---

# Handover — Nseet — native Android scaffold

> Written by OpenCode on 2026-12-30. Next agent: read this before anything else, then open only the files under "Read these first".

## Where things stand
- Project: `projects/senior-citizen-reminder/` — **Nseet (نسيت)**, bilingual AR (primary, RTL) + EN senior-friendly reminder app for household hazards (stove, microwave, tap).
- **Prototype PWA done** in `prototype/` (zero-dependency ES modules): 18/18 `node --test`, 15/15 headless-Edge e2e, Good Scale glass UI (dark/light/high-contrast), Western digits only, 137 bilingual strings.
- **Native Android app scaffolded and compiling** in `android/`: Kotlin, `com.nseet.app`, minSdk 26 / compile+target 35, AGP 8.7.3, Kotlin 2.0.21, Gradle 8.9 (wrapper included), **no AndroidX**, programmatic Views only.
  - `gradle -p android assembleDebug` → **BUILD SUCCESSFUL**, valid `android/app/build/outputs/apk/debug/app-debug.apk`.
  - `gradle -p android testDebugUnitTest` → **18/18 pass** (`VoiceParserTest.kt`: parser EN/AR, durations, settings, reminders, JSON).
  - **Launched on Desktop Subsystem for Android (DSA)**: app-debug.apk installed and launched; interactable but DSA trims process after ~10 s out of sight (expected DSA power-management). See handover for details.
- **Emulator:** `emulator` package installed; system image `system-images;android-35;google_apis;x86_64` (1.74 GB) is **still downloading** at ~0.6 MB/s (started 21:07 local, ETA ~50 min). The `sdkmanager` java process shows the zip at 0 bytes in `Sdk/.temp/PackageOperation01` until it finishes — check `Sdk/system-images/android-35/google_apis/x86_64/source.properties` for completion.
- **Visual summary** written: `docs/visual-summary.html` + `docs/screenshots/` (9 prototype captures, copied from `%LOCALAPPDATA%\Temp\opencode\shots`).
- Handover docs: `projects/STATE.md` updated; project `README.md` banner + `android/README.md` written.

## What changed this session
- Native sources in `android/app/src/main/java/com/nseet/app/`: `Model.kt` (duration maths, `Settings`, `Reminder`, `Store`), `VoiceParser.kt`, `Theme.kt` (`Palette`, `GlowDrawable`, `Ui`), `Widgets.kt` (`KnobView`, `SwitchView`, `FlowLayout`), `BaseActivity.kt` (locale via `attachBaseContext`, scaling, TTS, video dialog, dialogs/helpers), `MainActivity.kt` (composer, SpeechRecognizer voice, system camera capture ≤10 s, lists, 1 s tick → alarm), `SettingsActivity.kt` (all prototype settings), `AlarmActivity.kt` (full-screen alarm, 4 feedback modes, Done/Snooze), `ReminderScheduler.kt` (+ `ReminderReceiver`, `BootReceiver`).
- Resources: `AndroidManifest.xml` (permissions + `<queries>`), `res/values/themes.xml`, drawables (`ic_launcher`, `ic_notification`, `ic_mic`, `ic_camera`, `ic_alarm`, `ic_clock`), generated `res/values/strings.xml` (AR) + `res/values-en/strings.xml`.
- Tests: `android/app/src/test/java/com/nseet/app/VoiceParserTest.kt`; `app/build.gradle.kts` adds `testImplementation("org.json:json:20231013")` because the android.jar stub throws in JVM tests.
- Gradle wrapper generated (`android/gradlew`, `gradlew.bat`, `gradle/wrapper/`).
- Generator: `tools/gen-android-strings.mjs` (reads `prototype/src/i18n.js`, writes both `strings.xml`, 137 keys each; keys `a.b` → `R.string.a_b`, `{value}` → `%1$s`). Re-run after any i18n change — never hand-edit the XMLs.
- Docs: `android/README.md` (new), `docs/visual-summary.html` (new), `README.md` banner, `projects/STATE.md`, `android/app/build.gradle.kts`.
- Parser improvements over prototype: compound tens ("forty five minutes" = 45, "خمسة وعشرين دقيقة" = 25) and Arabic dual hour ("ساعتين"/"ساعتان" = 120).

## In flight
- **DSA reboot complete.** User reported "DSA is working again" after the Windows reboot that applied the `hypervisorlaunchtype Auto` fix. DSA 1.1.0 (`E:\DSA\dsa.exe`, Android 17 image, Google Play/LiteGapps installed) service `DsaHost` runs; `dsa status` shows Android running. The `hypervisorlaunchtype Auto` fix (applied via elevated `bcdedit /set {current} hypervisorlaunchtype auto`) takes effect after reboot — user confirmed DSA works. Emulator image download was stopped at 60% (`Sdk\.downloads\part0.bin`, 1,049,272,320 bytes; resume with `tools\download-emulator-image.ps1 -Parts 1` if ever needed). The `sdkmanager` attempt aborted earlier; do not retry sdkmanager for this 1.74 GB image. Emulator package is installed, no AVD created.

## Next step
1. DSA reboot complete — user confirmed DSA works after the `hypervisorlaunchtype Auto` fix. Run `& "E:\DSA\dsa.exe" status` to verify Android is running; if stopped: `& "E:\DSA\dsa.exe" start --wait`.
2. The native APK has been installed and launched on DSA: `& "E:\DSA\dsa.exe" install "android\app\build\outputs\apk\debug\app-debug.apk"`; `& "E:\DSA\dsa.exe" launch com.nseet.app`; inspect with `& "E:\DSA\dsa.exe" tasks`, `& "E:\DSA\dsa.exe" apps list`, `& "E:\DSA\dsa.exe" logcat -d` (or `logcat AndroidRuntime:E`); interact with `& "E:\DSA\dsa.exe" tap com.nseet.app <x> <y>`. DSA shows each app in a native desktop window via `dsa-wm.exe`. Screenshots can be captured with the `tools\dsa-screenshot.ps1` script.
3. Walk through key flows: welcome → save reminder → lists → alarm (set 5 min) → settings (light, English) → delete all; watch logcat for crashes. Fix runtime bugs and rebuild/retest as needed.
4. Capture screenshots (DSA shows each app in native window `dsa-wm.exe`; capture via PowerShell `dsa-screenshot.ps1` or `Graphics.CopyFromScreen`); save into `docs/screenshots/` (e.g. `10-android-*.png`), add to `docs/visual-summary.html` gallery and update feature-status notes.
5. If DSA proves unsuitable, fall back to the emulator (`tools\download-emulator-image.ps1 -Parts 1`, AVD `nseet`, see `android/README.md`) or a real phone via `adb install -r`.
6. Then CameraX in-app recorder + release signing; update `android/README.md`, `STATE.md`, handover.

## Read these first
- `CLAUDE.md` (workspace map/rules), then this file.
- `projects/STATE.md` (Now / Projects table / Open threads / Decisions).
- `projects/senior-citizen-reminder/android/README.md` (build, architecture, emulator commands, pending items).
- `projects/senior-citizen-reminder/docs/visual-summary.html` (whole-project visual overview).
- `projects/senior-citizen-reminder/android/app/src/main/java/com/nseet/app/MainActivity.kt` (home screen; other classes beside it).
- `projects/senior-citizen-reminder/prototype/src/app.js` + `i18n.js` (behaviour + string spec).
- `projects/senior-citizen-reminder/tools/android-env.ps1`, `tools/gen-android-strings.mjs`.

## Decisions and why
- Native app uses **plain `android.app.Activity` + programmatic Views, zero AndroidX/Compose/XML layouts** — minimal dependencies, fast reliable CLI builds (same zero-dependency philosophy as the prototype). `Btn`/`Ui`/`Palette` live in `Theme.kt`/`BaseActivity.kt`.
- Storage: `SharedPreferences("nseet")` JSON (`nseet.settings.v1`, `nseet.reminders.v1`, `nseet.welcome.v1`, `nseet.exactAsked.v1`); videos in `filesDir/videos/<id>.mp4`, pending clip in `cacheDir/pending-video.mp4`.
- Camera v1 = system `MediaStore.ACTION_VIDEO_CAPTURE` with `EXTRA_DURATION_LIMIT=10`, `EXTRA_VIDEO_QUALITY=0`; copy content Uri into pending file; duration via `MediaMetadataRetriever` clamped 1..10. CameraX in-app recorder is the planned parity upgrade.
- Alarms: `setExactAndAllowWhileIdle` when `canScheduleExact` else `setAndAllowWhileIdle`; `ReminderReceiver` marks fired + posts high-importance channel `nseet_alarm` with full-screen intent + tries direct `startActivity(AlarmActivity)`; `BootReceiver` reschedules on boot/package-replaced/time/timezone change. `MainActivity` 1 s tick also launches `AlarmActivity` for the next due reminder.
- `MainActivity.onResume` recreates itself when stored settings differ from `appliedSettings` (preserves composer state via `onSaveInstanceState`); `SettingsActivity` recreates on every change keeping scroll via `EXTRA_SCROLL`.
- Strings are generated from the prototype dictionary so both targets stay in sync.
- Visual summary is a standalone HTML page (`docs/visual-summary.html`) with local screenshots — no server needed.
- Toolchain stays user-scope under `%USERPROFILE%\tools` and `%LOCALAPPDATA%\Android\Sdk` (no admin).

## Gotchas / dead ends
- **Fresh shells do not inherit `JAVA_HOME`/`ANDROID_HOME`.** Always `. .\tools\android-env.ps1` (from the project folder) before `gradle`/`adb`/`sdkmanager`/`emulator`.
- `androidx.annotation` / `textAllCaps` / `accessibilityHeading` pitfalls: `View.accessibilityHeading` is API 28+ (use `if (SDK_INT >= 28) setAccessibilityHeading(true)`); `TextView.textAllCaps` is from AppCompat — not available. Keep new UI code to framework APIs.
- Intermittent Windows build failure `Unable to delete directory ...\app\build\kotlin\compileDebugKotlin\cacheable` or `...\test-results\...`: a previous run still holds files — wait 1–2 s, delete that build folder, rerun. Not a code error.
- Unit tests run on the JVM: `org.json` in `android.jar` is a stub — the real `org.json:json` test dependency is required. Arabic string literals in test `.kt` display as `????` in console output but compile fine (UTF-8).
- Hardware acceleration: `VirtualizationFirmwareEnabled: True`, `HypervisorPresent: True`, `VirtualMachinePlatform` Enabled, `HypervisorPlatform` Disabled, `Microsoft-Hyper-V-Hypervisor` Disabled. DSA needs only VirtualMachinePlatform + `hypervisorlaunchtype Auto` (now set, reboot pending). Emulator acceleration is untested.
- DSA details: CLI `E:\DSA\dsa.exe` (`status [--no-start] | start [--wait] | stop | install <apk> | launch <pkg> | tap <pkg> <x> <y> | tasks | logcat | apps ...`); service `DsaHost` runs `E:\DSA\dsa-hostd.exe service "E:\DSA\dsa-hostd.json"`; logs in `E:\DSA\logs\` (`dsa-hostd.log`, `android-<sid>.log`); `dsa.exe virtualization plan hypervisor_launch_off` reports the BCD state; `dsa virtualization fix` exited 22 — use elevated `bcdedit /set {current} hypervisorlaunchtype auto`. `dsa start` failing with "the DSA service: the connection is closed" means hostd could not create the VM (check the hostd log for `HcsCreateComputeSystem`). DSA's Android is x86_64 Android 17 with Google Play (LiteGapps) — our APK has no native libs, so ABI is fine.
- PowerShell `Start-Process -Verb RunAs` cannot be combined with `-RedirectStandardOutput`; wrap elevated commands in a `.cmd` file that redirects output.
- `sdkmanager` is unreliable for the 1.74 GB system image on this link: it gives no progress, buffers into `.temp\PackageOperation01` (0 bytes visible), and on one connection reset it discarded everything. Use `tools/download-emulator-image.ps1` instead (resumable ranges, speed now ~160–190 KB/s; it was ~580 KB/s at 21:15). Parallel ranges did not beat the link limit — keep `-Parts 1`. curl refuses `-C -` together with `-r`; the script handles resume by requesting the remaining range into a `.next` file and appending (curl `-o` truncates).
- Don't run `gradle --stop`/two Gradle builds concurrently against `android/` — it corrupts incremental caches and causes the delete-directory failures above.
- Prototype test count is **18** (`node --test` in `prototype/`), e2e 15; do not confuse with native 18 JVM tests.

## Open questions for the user
- (Answered) After the reboot, DSA starts Android (`dsa status`) — user confirmed it works with `hypervisorlaunchtype Auto`.
- Is the system-camera shortcut acceptable for v1 video recall, or should CameraX in-app recording (prototype parity) come before any release polish?
- Which Settings defaults should ship after user testing (text size, bigger buttons, read aloud, feedback mode)?
