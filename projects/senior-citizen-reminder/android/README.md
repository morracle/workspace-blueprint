# Nseet — native Android app

Kotlin port of the `prototype/` web app. Same behaviour, same bilingual strings, same Good Scale look, built with plain Android Views (no Compose, **no AndroidX** — only JUnit for unit tests), so the build needs nothing beyond the Android SDK.

| | |
|---|---|
| Package | `com.nseet.app` |
| Min / target / compile SDK | 26 / 35 / 35 |
| Build | AGP 8.7.3 · Kotlin 2.0.21 · Gradle 8.9 (wrapper included) · Java 17 toolchain |
| UI | Programmatic Views, `android.app.Activity`, no XML layouts |
| Languages | Arabic (default, RTL) + English (LTR), in-app switch via `attachBaseContext` |

## Build, test, install

The toolchain lives in user-scope folders (JDK 21, Gradle 8.9, Android SDK 35). In a fresh PowerShell window, load the environment first:

```powershell
. .\tools\android-env.ps1              # sets JAVA_HOME, ANDROID_HOME, PATH for this shell
gradle -p android assembleDebug --no-daemon --console=plain
gradle -p android testDebugUnitTest --no-daemon --console=plain
```

Or use the wrapper (needs only `JAVA_HOME` + `ANDROID_HOME` set):

```powershell
cd android
.\gradlew.bat assembleDebug
```

- APK: `android\app\build\outputs\apk\debug\app-debug.apk`
- Unit-test report: `android\app\build\reports\tests\testDebugUnitTest\index.html`
- Install on a connected device / booted emulator: `adb install -r android\app\build\outputs\apk\debug\app-debug.apk`, then `adb shell am start -n com.nseet.app/.MainActivity`

On Windows the Gradle build sometimes fails with `Unable to delete directory ...\build\kotlin\...` or `...\test-results\...` when a previous run is still releasing files. Wait a second, delete `android\app\build` (or just the named folder), and rerun — it is not a code problem.

### Strings

`res/values/strings.xml` (Arabic, default) and `res/values-en/strings.xml` are **generated** from the prototype dictionary by:

```powershell
node tools\gen-android-strings.mjs
```

Do not hand-edit them; change `prototype/src/i18n.js` and rerun. Keys use `.` → `_` (e.g. `composer.knobAria` → `R.string.composer_knobAria`); `{value}` becomes `%1$s`.

## How the app is put together

All Kotlin is in `app/src/main/java/com/nseet/app/`:

| File | Role |
|---|---|
| `Model.kt` | Pure logic + storage. Duration maths (`clampMinutes`, `angleForMinutes`, `minutesForAngle`, `pointerAngle`), `formatDuration`, `formatClock`, `knobLabel`, `toWesternDigits`; `Settings` (all 16 options, JSON round-trip, `update`, `effectiveMinutes`); `Reminder` (JSON, `activeReminders`, `historyReminders`, `nextDueReminder`, `markDone`, `snoozeReminder`, `remainingFor`); `Store` (SharedPreferences `nseet`, videos in `filesDir/videos/<id>.mp4`, pending clip in `cacheDir/pending-video.mp4`). |
| `VoiceParser.kt` | Pure Kotlin port of `prototype/src/voice.js` (`findDuration`, `parseDurationFromSpeech`, `extractTaskAndDuration`). Adds compound tens ("forty five minutes", "خمسة وعشرين دقيقة") and dual hour ("ساعتين" = 120) on top of the prototype's rules; clamps to 5–120 in 5-minute steps; accepts Arabic-Indic digits as input. |
| `Theme.kt` | `Palette` for dark / light / high-contrast, `paletteFor(settings)`, `GlowDrawable` (pine canvas glow), `Ui` helpers (gradients, `solid`, `oval`, `pressable` ripple, `typeface`, `Btn` styles, spacing/text-size maths in `Ui`/`BaseActivity`). |
| `Widgets.kt` | `KnobView` (Canvas stove knob: 270° sweep, detent ticks, mint arc, gold pointer, big white number, arrow keys + accessibility scroll actions, slider semantics), `SwitchView` (large pill switch with thumb + haptic), `FlowLayout` (RTL-aware wrapping row). |
| `BaseActivity.kt` | Base for all screens. Applies locale in `attachBaseContext`, loads `Settings` + `Palette`, scales text and spacing (`baseSp`, `tapDp`), toast/speak/stopSpeaking helpers, `openVideo(reminder)` dialog (VideoView + MediaController), `cardDialog`/`dialogCard`, `card()`, `tv()`, `button()`, `hugeButton()`, `styleInput()`, `icon()`, `lp()`, `gap()`, `divider()`. |
| `MainActivity.kt` | Home. Top bar, composer card (task field, mic tile, camera tile, attached-video chip, duration block, gold Save), active / history lists with 1-second countdown tick that launches `AlarmActivity` when a reminder is due. Handles voice (`SpeechRecognizer` on the main thread, `EXTRA_PREFER_OFFLINE`, partial results, runtime `RECORD_AUDIO`), camera (`MediaStore.ACTION_VIDEO_CAPTURE` with `EXTRA_DURATION_LIMIT=10`, copies clip to pending file, duration from `MediaMetadataRetriever`), first-run welcome dialog, `POST_NOTIFICATIONS` request, `onSaveInstanceState` of composer state. `onResume` calls `recreate()` when Settings differ from what this instance was built with. |
| `SettingsActivity.kt` | Every prototype setting group: language, appearance dark/light, text size, high contrast, clear font, more spacing, bigger buttons, reduce motion, vibrate on tap, read aloud, voice on/off, video on/off, duration control on/off, control style (rotary / steppers / both / number), default duration, feedback mode, privacy note + delete-all with confirm dialog. Saves immediately; visual or language changes recreate the activity and restore scroll. |
| `AlarmActivity.kt` | Full-screen alarm (`setShowWhenLocked` + `setTurnScreenOn`): gold bell, title, time, huge task, Watch video / Done / Snooze (+5 min). Feedback per `feedbackMode`: `chime_vibrate` (ToneGenerator beeps + VibrationEffect waveform), `spoken` (TTS), `both_video` (all + auto-open video), `chime_only`. Done marks done, cancels the alarm, toasts; Snooze adds 5 minutes and reschedules. |
| `ReminderScheduler.kt` | `schedule`/`cancel` via `AlarmManager` (`setExactAndAllowWhileIdle` when `canScheduleExact`, else `setAndAllowWhileIdle`), `canScheduleExact`, `requestExactAlarmAccess` (opens `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` on API 31+), `ReminderReceiver` (marks fired, posts the `nseet_alarm` channel high-importance notification with `setFullScreenIntent`, also tries `startActivity(AlarmActivity)`), `BootReceiver` (reschedules on BOOT_COMPLETED, MY_PACKAGE_REPLACED, TIME_SET, TIMEZONE_CHANGED). |

Manifest permissions: `RECORD_AUDIO`, `VIBRATE`, `POST_NOTIFICATIONS`, `SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`, `RECEIVE_BOOT_COMPLETED`, `USE_FULL_SCREEN_INTENT`, `WAKE_LOCK`. `<queries>` declares `RecognitionService` and `VIDEO_CAPTURE` intents (package visibility on API 30+).

Storage keys (same as the prototype): `nseet.settings.v1`, `nseet.reminders.v1`, `nseet.welcome.v1`, plus `nseet.exactAsked.v1`. Videos never leave the device; deleting a reminder deletes its file; Settings → Delete all data clears reminders, videos and preferences.

## Implemented vs pending

Implemented and unit-tested logic (18 JVM tests in `app/src/test/java/com/nseet/app/VoiceParserTest.kt`): voice parsing (EN/AR digits, words, idioms, compound tens, snapping, clamping), task extraction, knob angle round trip, `formatDuration`/`formatClock` in Western digits, settings sanitising/JSON, reminder lifecycle, remaining-time rounding, reminder JSON. Debug APK assembles cleanly.

Pending / follow-ups:

- **Run on a device or emulator.** The emulator package is installed; the `system-images;android-35;google_apis;x86_64` download was still in progress at handover time. Hardware acceleration is uncertain on this PC (`SecondLevelAddressTranslationExtensions: False`), so it may be software-only/slow. A physical Android phone via `adb install` is the fastest path to a real look.
- **CameraX in-app recorder.** v1 launches the system camera app (`ACTION_VIDEO_CAPTURE`) with a 10-second limit; the prototype's in-app ready → record → preview sheet (CameraX + MediaRecorder) is the next parity item.
- **Clear font.** Settings → Clear font now uses bundled Atkinson Hyperlegible for English and Noto Sans Arabic for Arabic.
- **Release build.** Debug APK only — no keystore, R8 config, adaptive icon, or store listing yet.
- **Alarm behaviour on Android 14/15.** Full-screen-intent permission (`USE_FULL_SCREEN_INTENT`) and exact-alarm access should be verified on a real device; on Android 14+ users can revoke full-screen intents in system settings.

## Emulator notes (for whoever continues)

The `system-images;android-35;google_apis;x86_64` download is 1.74 GB and the link to `dl.google.com` here is slow and drops long connections (the sdkmanager download aborted at ~466 MB and discarded everything). Use the resumable helper instead — it downloads in the background to `Sdk\.downloads`, verifies the byte count, and extracts into `Sdk\system-images\android-35\google_apis\x86_64` (including `source.properties`, which `avdmanager` needs):

```powershell
. .\tools\android-env.ps1
.\tools\download-emulator-image.ps1            # default -Parts 6; use -Parts 1 on a slow link
# done when it prints "DONE: image installed in ..." and the image folder has system.img/source.properties
```

```powershell
Get-ChildItem "$env:LOCALAPPDATA\Android\Sdk\system-images" -Recurse -Depth 2 -Directory
avdmanager create avd -n nseet -k "system-images;android-35;google_apis;x86_64" -d pixel_6
emulator -avd nseet -no-window -no-snapshot -gpu swiftshader_indirect -no-audio -no-boot-anim
adb wait-for-device
adb shell getprop sys.boot_completed     # wait for 1
adb install -r android\app\build\outputs\apk\debug\app-debug.apk
adb shell pm grant com.nseet.app android.permission.POST_NOTIFICATIONS
adb shell am start -n com.nseet.app/.MainActivity
adb exec-out screencap -p > shot.png
```

If `emulator` refuses to start with an acceleration error, try `-accel off` (very slow, may still work) or use a real device.
