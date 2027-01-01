---
title: Senior Citizen Reminder App
status: draft
created: 2026-12-30
updated: 2026-12-30
tags:
  - senior-citizens
  - reminder
  - safety
  - IoT
  - accessibility
  - bilingual
  - voice-input
---

# Senior Citizen Reminder App

> **Nseet (نسيت) — working prototype + native Android app**.
> **Visual summary:** [`docs/visual-summary.html`](docs/visual-summary.html) (open in a browser; screenshots in `docs/screenshots/`).
> **Web prototype:** [`prototype/`](prototype/README.md) — zero-dependency installable PWA: Arabic/English,
> RTL, voice task + duration, 10-second video recall, stove-top knob / steppers / number entry, full
> Settings screen, due alarms with chime/vibration/speech/video. Good Scale-inspired frosted-glass UI
> (dark + light + high contrast), Western digits only in both languages. Run: `cd prototype && npm start`
> → http://localhost:8787. Unit tests: `cd prototype && npm test` (18 pass).
> **Native Android:** [`android/`](android/README.md) — Kotlin, package `com.nseet.app`, minSdk 26 /
> compileSdk 35, AGP 8.7.3, Gradle 8.9 wrapper included, no AndroidX. Debug APK builds
> (`gradle -p android assembleDebug`), 18 JVM unit tests pass. Toolchain (JDK 21 + Gradle 8.9 +
> Android SDK 35, user-scope) — see [`tools/README.md`](tools/README.md); dot-source
> `tools/android-env.ps1` in a fresh shell before building.
> The text below is the original planning record; `RESEARCH.md` holds the research notes and
> `prototype/README.md` / `android/README.md` the current implementation status.

## Project Goal

Create a simple, easy-to-use **Android application** for senior citizens that reminds them of tasks they might have forgotten, particularly focusing on household safety hazards like:
- Stove left on
- Microwave still running
- Water tap running
- Lights left on
- Doors left open

## Core Features

- **Task Reminders**: Customizable reminders for various household tasks
- **Safety Alerts**: Priority alerts for potential safety hazards (stove, microwave, water)
- **Simple UI**: Large buttons, high contrast, minimal text, intuitive navigation
- **Remote Notifications**: Ability for family members/caregivers to receive notifications
- **Manual Override**: Easy way to acknowledge or dismiss reminders
- **History Log**: View past reminders and actions taken
- **Bilingual Support**: Arabic and English interface
- **User-Configurable Settings**: All design options available in Settings for user preference
  - Users can enable/disable any feature (voice, video, duration knob, etc.)
  - Preferences saved and applied across all reminders
  - Defaults can be set by developer, but user can override any time
- **Primary Action Buttons**: Two main buttons on home screen (configurable)
  - **Microphone icon** — for voice input (speak task + estimated time)
    - *Can be enabled/disabled in Settings*
  - **Camera icon** — for video recall (record 5-10s of task area)
    - *Can be enabled/disabled in Settings*
  - **Duration Knob** — rotary dial to adjust task duration (5 min to 2 hrs)
    - *Can be enabled/disabled in Settings*
    - *Can be set to: rotary dial only / stepper buttons only / both*
- **Voice Input**: When enabled, user speaks task description and estimated time
  - *On-device SpeechRecognizer preferred; cloud fallback optional*
  - *User can choose: microphone only / keyboard only / both*
- **Video Recall**: When enabled, user can record 5-10s of the task area (stove, microwave, water tap)
  - *On-device only; never uploaded to cloud without explicit consent*
  - *User can choose: record manually only / auto-record when reminder triggers / disabled*
  - *Video saved locally; can be deleted from history*
- **Fallback**: If user doesn't select either input method, reminder created with text only (manual entry)
  - *Default 30-minute duration applied*
- **Duration Control**: Old-style stove top knob interface for setting task duration
  - *Enabled/disabled in Settings*
  - *When enabled: virtual rotary dial visible on screen*
  - *User turns "knob" to adjust time (5 min to 2 hours in 5-min increments)*
  - *Visual indicator shows selected duration (e.g., "30 min", "1 hr 15 min")*
  - *Works with both microphone and manual entry methods*
  - *Large touch area for knob rotation (minimum 72dp wide)*
  - *Arabic/English numbers displayed alongside knob position*
  - *Knob resets to default (30 min) when new reminder created*
  - *User can drag dial or use stepper buttons (+/-) for precise control*
  - *Settings options: rotary dial only / +/- stepper buttons only / both / direct entry*
- **Accessibility Settings** (all user-configurable):
  - Text size: Small / Medium / Large / Extra Large (3-level scaling)
  - High contrast: On / Off (switches to AAA-leaning solid palette)
  - Clear font: System font / Atkinson Hyperlegible / User choice
  - More spacing: Less / Normal / More (roomier touch targets)
  - Bigger buttons: Standard / Large (48dp / 72dp touch targets)
  - Reduce motion: On / Off (freezes animations)
  - Vibrate on tap: On / Off (haptic confirmation)
  - Read pages aloud: On / Off (TTS narrates each screen)

## Settings Structure (Planned)

```
Settings Screen
├─ Language
│   ├─ Arabic
│   └─ English
├─ Accessibility
│   ├─ Text Size: Small / Medium / Large / Extra Large
│   ├─ High Contrast: On / Off
│   ├─ Clear Font: System / Atkinson Hyperlegible
│   ├─ More Spacing: Less / Normal / More
│   ├─ Bigger Buttons: Standard / Large
│   ├─ Reduce Motion: On / Off
│   ├─ Vibrate on Tap: On / Off
│   └─ Read Pages Aloud: On / Off
├─ Input Methods
│   ├─ Voice Input: On / Off
│   ├─ Video Recall: On / Off
│   ├─ Duration Knob: On / Off
│   ├─ Duration Control Type: Rotary Dial / Steppers / Both / Number Entry
│   └─ Default Duration: 15 min / 30 min / 45 min / 60 min / Custom
└─ About / Privacy
    ├─ Data stored on device only
    ├─ Camera/video recordings stay on device
    ├─ Voice audio processed on-device (if enabled)
    └─ Clear all data / Delete history buttons
```

## Video Recall Feature

When a reminder is triggered (or when user manually initiates), the app can record a short video clip using the Android phone's camera to help the user remember:

- **What they were doing** when the reminder popped up
- **Where they left off** with the task (stove, microwave, water tap, etc.)
- **Visual context** that text/audio alone cannot provide

### How It Works:

1. **Manual initiation**: User taps "Record video" button on reminder screen
2. **Automatic capture** (optional): App records 5-10 seconds before/after reminder trigger
3. **Video saved locally** to the reminder's history entry
4. **Playback**: User can tap to watch the video clip
5. **Delete option**: User can remove video from history if desired

### Technical Implementation:

- Android **CameraX** or **Camera2 API** for video recording
- **Permission prompt** the first time (camera access)
- **Short clips**: 5-10 seconds maximum (privacy, storage considerations)
- **On-device only**: Videos stored on phone, not automatically uploaded
- **User control**: Toggle on/off in settings; can disable entirely
- **No facial recording**: Camera pointed downward or away from user (over stove/microwave area)

### User Flow:

1. Reminder alerts user (e.g., "Stove left on for 30 minutes")
2. User taps "Watch video" or "Record context"
3. If first time: system requests camera permission
4. 5-10 second video plays of the area (stove, microwave, etc.)
5. User can tap "I understand" to dismiss reminder, or "Record new video"
6. Video is saved with the reminder in history
7. User can view any past reminder's video playback

### Privacy & Safety Considerations:

- **User must opt-in** — video recording is off by default
- **Clear on/off toggle** in settings
- **Visual indicator** when camera is active (green dot, like all Android apps)
- **No audio recording** unless user explicitly enables (separate permission)
- **Videos stored locally** only; no cloud upload without explicit consent
- **Easy delete**: Swipe or button to remove from history
- **Arabic/English options** for privacy explanations
- **Accessibility**: Button large enough, spoken confirmation of recording status

### Settings Options:

- [ ] **Video recall**: On/Off toggle
- [ ] **Record on reminder**: Automatically record 5s when reminder triggers
- [ ] **Record manually only**: User decides when to record
- [ ] **Camera direction**: "Over stove area", "Over microwave", "General room view"
- [ ] **Video quality**: Low (360p) to save space, or Higher (720p)
- [ ] **Auto-delete after**: 24 hours, 7 days, 30 days, or "Keep forever"
- [ ] **Delete all videos**: One-tap cleanup

### Technical Notes (Android):

```
CameraX approach (recommended):
- Use Preview, ImageAnalysis, and VideoCapture use cases
- Set video capture to 5-10 seconds maximum
- Use BACK camera (pointed at stove/microwave area)
- Save to app-specific directory in external storage
- Request CAMERA permission in AndroidManifest.xml

Permission flow:
1. First use: "Camera will help you remember your tasks. Allow?"
2. Settings -> Apps -> Senior Reminder -> Permissions -> Camera
3. User can revoke at any time
4. App gracefully handles missing permission (feature disabled)
```

### Existing Solutions Reference:

- **R U OK?** system includes video perception but for fall detection, not user activity recall
- **Simply Home** and **Sengira** focus on sensor data, not user-controlled video
- Privacy-first design principle: **On-device only**, user-controlled

### Updated Technology Stack:

- **Frontend**: React Native with TypeScript (Android primary)
- **Accessibility**: Large touch targets, screen reader support, high contrast mode, RTL support
- **Speech-to-Text**: Android's SpeechRecognizer API for voice inputs
- **Camera/Video**: Android CameraX API for video recording/playback
- **Backend**: Optional cloud sync for reminders and notifications (Firebase or self-hosted) — video stays on-device
- **Audio Feedback**: Gentle chimes, distinct haptic patterns for different actions
- **ARIA/Accessibility labels** in both Arabic and English

### Updated Project Structure:

```
senior-citizen-reminder/
  README.md                  # This file (project overview with video recall)
  RESEARCH.md               # User research findings, design rationale
  STATE.md                  # Living notes, open threads, recent decisions
  android/                  # Android-specific code and configuration
    app/
      src/
        main/
          java/com/reminder/
            # Java/Kotlin source files
            # CameraHelper.java — CameraX video capture wrapper
            # VideoPlaybackActivity.java — Local video playback
            # AndroidManifest.xml (includes CAMERA permission)
            # res/ (resources, layouts, strings.xml for bilingual support)
    build.gradle
  docs/                     # Design documents, user flow diagrams
  recordings/               # Voice input recordings (user research)
  videos/                   # Video recall clips (recorded by users, for research)
  logs/                     # App usage logs (anonymized)
  .gitignore
```

### Initial User Flow (Complete with Video):

1. User opens app → sees language selection (Arabic/English)
2. User selects language → interface displayed in chosen language
3. User taps "+" to create new reminder
4. User taps "Speak task" microphone button OR types manually
5. User says: "Cooking on stove for 45 minutes" (or types)
6. System transcribes and confirms: "Task: Cooking on stove | Time: 45 min"
7. User confirms → reminder created
8. **Optional**: Reminder triggers after estimated time, user sees "Watch video" button
9. User taps "Watch video" → camera permission requested (if first time)
10. 5-10 second video plays of the area
11. User can tap "Record new video" or "Delete video"
12. Reminder can be acknowledged/dismissed with visual context

### Next Steps:

1. **Conduct user research** with senior citizens (Arabic and English speakers) — include video recall feedback
2. **Design low-fidelity wireframes** focusing on simplicity, large buttons, bilingual support, video recall toggle
3. **Prototype core reminder functionality** with voice input + video recall
4. **Test with target users** and iterate on both language versions
5. **Consider integration** with existing smart home ecosystems (stove sensors, etc.)
6. **Implement CameraX** setup and permission handling in Android
7. **Design privacy settings** for video recall (opt-in, control, deletion)

### Safety Considerations (Updated):

- This app is not a replacement for proper safety measures
- Video recording is **opt-in only** — off by default
- User can **easily disable** in settings at any time
- **Clear visual indicator** when camera is active
- Videos **stored locally only**; no automatic cloud upload
- User can **delete videos** from history easily
- Provide ** Arabic/English explanations** of privacy features
- App respects if user wants no camera access (feature works without video)

## Arabic Language Support Details

- **RTL layout support** for all screens
- **Arabic font**: Noto Naskh Arabic or system Arabic font
- **Date/time formatting** in Arabic locale
- **Right-to-left swipe gestures** for navigation
- **Arabic digits** (٠١٢٣٤٥٦٧٨٩) alongside Western digits (0123456789)

## Voice Input Technical Requirements

- Android **SpeechRecognizer** API
- On-device processing preferred (privacy)
- Fallback to cloud if on-device not available
- Audio permissions handling
- User can review and edit transcribed text
- Optional: wake word "Reminder" to start voice input

## Video Recall Technical Requirements

- Android **CameraX** API (recommended) or **Camera2**
- **CAMERA permission** required (user opt-in)
- **On-device only** storage (videos not sent to cloud automatically)
- **5-10 second maximum** clips (privacy, storage)
- **User control**: toggle on/off in settings
- **Video playback** within app, no external player needed
- **Arabic/English UI** for all camera/permissions prompts

## Existing Solutions Reference

- **Simply Home** – Stove sensor + motion detector, caregiver alerts
- **Sengira** – Privacy-first sensors tracking stove, water, patterns
- **FireAvert** – Stove shutoff when smoke alarm sounds
- **Smarturns** – Reminds to check stove, auto-shutoff capability
- **R U OK?** – Multi-agent system with gas stove and water faucet detection

## Project Structure (following robotics pattern)

```
senior-citizen-reminder/
  README.md                  # This file (project overview)
  RESEARCH.md               # User research findings, design rationale
  STATE.md                  # Living notes, open threads, recent decisions
  android/                  # Android-specific code and configuration
    app/
      src/
        main/
          java/com/reminder/
            # Java/Kotlin source files
            # AndroidManifest.xml
            # res/ (resources, layouts, strings.xml for bilingual support)
    build.gradle
  ios/                      # iOS (later)-specific configuration
  docs/                     # Design documents, user flow diagrams
  recordings/               # Voice input recordings (user research)
  videos/                   # Video recall clips (user research)
  logs/                     # App usage logs (anonymized)
  .gitignore
```

## Target Users

- Senior citizens (65+)
- People with mild cognitive impairment
- caregivers and family members who want to check in

## Language Support

- **Primary**: Arabic
- **Secondary**: English
- **Full interface** translated into both languages
- **Language toggle** in settings
- **Right-to-left (RTL) layout** support for Arabic
- **Arabic numeral support** alongside Western numerals

## Voice Input Feature

While using the phone, users will be asked to:

1. **Describe the task** they're doing (e.g., "cooking on stove", "heating water in microwave")
2. **Estimate how long** the task should take (e.g., "30 minutes", "10 minutes")
   - This is a **user suggestion**, the software does not guess the time
   - Time estimate is stored with the reminder as a reference only
   - User can edit the estimate later

**Voice input method**:
- Tap "Speak task" button
- System listens and transcribes task description
- User speaks estimated time
- System confirms both inputs before creating reminder

## Technology Stack (planning)

- **Frontend**: React Native with TypeScript for cross-platform (Android primary, iOS later)
- **Accessibility**: Large touch targets, screen reader support, high contrast mode, RTL support
- **Speech-to-Text**: Android's SpeechRecognizer API for voice inputs
- **Backend**: Optional cloud sync for reminders and notifications (Firebase or self-hosted)
- **Audio Feedback**: Gentle chimes, distinct haptic patterns for different actions
- **ARIA/Accessibility labels** in both Arabic and English

## Localization Architecture

```
src/
  locales/
    en/
      translation.json   # English strings
    ar/
      translation.json   # Arabic strings (RTL layout)
  components/
    LanguageToggle.tsx   # Language switcher
    VoiceInputButton.tsx # Microphone input component
  screens/
    HomeScreen.tsx       # Main task list
    StoveReminder.tsx    # Stove-specific reminder
    MicrowaveReminder.tsx# Microwave-specific reminder
    WaterReminder.tsx    # Water tap reminder
    SettingsScreen.tsx   # Language & accessibility settings
```

## Safety Considerations

- This app is not a replacement for proper safety measures
- Ensure users can easily disable reminders if they cause confusion
- Provide clear opt-out options
- Consider privacy implications of any voice recording features
- **Voice data is processed on-device** (not sent to cloud) when possible
- Users can delete voice recordings from history

## Initial User Flow (Voice Input)

1. User opens app → sees language selection (Arabic/English)
2. User selects language → interface displayed in chosen language
3. User taps "+" to create new reminder
4. User taps "Speak task" microphone button
5. User says: "Cooking on stove for 45 minutes" (or types manually)
6. System transcribes and confirms: "Task: Cooking on stove | Time: 45 min"
7. User confirms → reminder created with audio reference
8. Reminder alerts user when time is up or if stove left on too long

## Next Steps

1. **Conduct user research** with senior citizens (Arabic and English speakers)
2. **Design low-fidelity wireframes** focusing on simplicity, large buttons, bilingual support
3. **Prototype core reminder functionality** with voice input
4. **Test with target users** and iterate on both language versions
5. **Consider integration** with existing smart home ecosystems (stove sensors, etc.)

## Arabic Language Support Details

- **RTL layout support** for all screens
- **Arabic font**: Noto Naskh Arabic or system Arabic font
- **Date/time formatting** in Arabic locale
- **Right-to-left swipe gestures** for navigation
- **Arabic digits** (٠١٢٣٤٥٦٧٨٩) alongside Western digits (0123456789)

## Voice Input Technical Requirements

- Android **SpeechRecognizer** API
- On-device processing preferred (privacy)
- Fallback to cloud if on-device not available
- Audio permissions handling
- User can review and edit transcribed text
- Optional: wake word "Reminder" to start voice input

## Existing Solutions Reference

- **Simply Home** – Stove sensor + motion detector, caregiver alerts
- **Sengira** – Privacy-first sensors tracking stove, water, patterns
- **FireAvert** – Stove shutoff when smoke alarm sounds
- **Smarturns** – Reminds to check stove, auto-shutoff capability
- **R U OK?** – Multi-agent system with gas stove and water faucet detection

## Project Structure (following robotics pattern)

```
senior-citizen-reminder/
  README.md                  # This file (project overview)
  RESEARCH.md               # User research findings, design rationale
  STATE.md                  # Living notes, open threads, recent decisions
  android/                  # Android-specific code and configuration
    app/
      src/
        main/
          java/com/reminder/
            # Java/Kotlin source files
            # AndroidManifest.xml
            # res/ (resources, layouts, strings.xml for bilingual support)
    build.gradle
  ios/                      # iOS (later)-specific configuration
  docs/                     # Design documents, user flow diagrams
  recordings/               # Voice input recordings (user research)
  logs/                     # App usage logs (anonymized)
  .gitignore
```

## Frontmatter (project artifact standard)

```yaml
---
title: "..."
status: draft        # draft | review | approved | final | archived
created: YYYY-MM-DD
updated: YYYY-MM-DD
tags: []
---
```

*(Frontmatter at top of every markdown artifact in this workspace)*