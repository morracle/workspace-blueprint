# Nseet — voice recording animations

Six proposed animations for the Nseet timer knob while the user holds the voice record button. Open `index.html` in a browser; it is fully standalone and works offline. The demo simulates voice input and does not request microphone access. None of these designs has been added to the app yet.

**Recommended: A, Breathing glow ring.** A confirms that the microphone is hearing the speaker, keeps the timer completely still, and settles to a calm glow when the speaker pauses.

## Palette and knob
- Background `#081717`, mint `#6CD9CF`, gold `#FFD06A`.
- Reminder slot colours: sky `#8FC1FF`, coral `#FF9B85`, lavender `#D7B3FF`. Keep these associated with reminder slots; the recording design can follow the current slot colour if desired.
- Dark glass centre, thick glass rim, fixed outer 270° arc with its gap at the bottom.
- Main text uses `#F4FFFC`. Check text contrast against the finished composited glass to preserve Nseet's 7:1 requirement.

## Principles
Voice Memos combines a moving waveform with an elapsed-time display and distinct recording controls. Siri uses a glow to show that it is active, while the orange microphone dot is a small, stable privacy cue.

The Dynamic Island keeps ongoing activity to a compact or minimal presentation. Apple Watch Breathe uses one slow expanding and contracting shape. Apple's motion guidance asks for purposeful, brief feedback and alternatives for people who prefer less motion.

Material 3 reaches a similar practical result: use easing so transitions land softly. Its newer motion system uses springs; for Nseet, the restrained Standard scheme fits better than expressive bounce. Nseet can adapt these behaviours with ordinary Android drawing.

- Use one focal element. The centre text and the knob itself stay fixed.
- Tie movement to real input. Voice-reactive options respond to smoothed microphone level and settle during silence.
- Ease every change. Levels rise faster than they fall, and there is no jitter, wobble or water shimmer.
- Make the start and end unmistakable. Show Recording while holding, and stop immediately when released.
- Never rely on motion alone. Keep a written state and a readable timer, and honour Reduce motion.

## Options
### A. Breathing glow ring (recommended)
A soft mint glow brightens and widens gently as you speak.

- **Look and feel:** The knob stays still while one mint glow around the inner rim swells in response to your voice. It rises smoothly and fades more slowly, leaving a steady faint ring during pauses.
- **Older users:** Confirms that the microphone hears you without moving the timer or competing with it.
- **CPU and battery:** Low. Relative estimate, not a device measurement.
- **Reduce motion:** The glow stays steady and the text still shows that recording is active.

### B. Live level arc
An inner gold arc grows and shrinks with your voice.

- **Look and feel:** A gold arc opens symmetrically from the top of the inner ring as you speak louder, then contracts during pauses. The outer 270° timer ring remains unchanged.
- **Older users:** The amount of fill is easy to read at a glance, and gold is paired with the word Recording so colour is never the only cue.
- **CPU and battery:** Low. Relative estimate, not a device measurement.
- **Reduce motion:** The arc updates once per second in fixed steps, with no continuous movement.

### C. Inner waveform
Nine rounded mint bars follow your voice inside the knob.

- **Look and feel:** A compact row of nine bars sits above the timer. The centre bars are tallest, and the whole row gently reflects the latest voice level, inspired by Voice Memos.
- **Older users:** A familiar recording pattern makes it clear that sound is being captured; only a small area moves.
- **CPU and battery:** Low. Relative estimate, not a device measurement.
- **Reduce motion:** The bars hold a fixed height between updates and refresh once per second.

### D. Speaking ripples
Widely spaced circles expand outward only while you speak.

- **Look and feel:** While you speak, a perfectly round mint circle gently expands and fades. At most three are visible, and new circles stop appearing when you pause.
- **Older users:** Silence brings stillness, so the movement clearly means that speech is being detected.
- **CPU and battery:** Low to moderate. Relative estimate, not a device measurement.
- **Reduce motion:** No circles expand; a steady inner ring shows the recording state.

### E. Elapsed-time arc
A gold arc fills the outer ring steadily as recording time passes.

- **Look and feel:** The outer 270° ring fills at a constant, predictable pace, ending at the recording limit. The previews use a 60-second demonstration window.
- **Older users:** Shows progress without reacting to every syllable, which suits people who want to know how long they have been speaking.
- **CPU and battery:** Very low. Relative estimate, not a device measurement.
- **Reduce motion:** The arc advances in small steps once per second, alongside the timer.

### F. Minimal recording timer
A still knob shows one slowly pulsing coral dot and a large timer.

- **Look and feel:** Everything remains still except a single coral dot that pulses slowly beside the word Recording. A larger timer sits in the centre.
- **Older users:** The largest, clearest text and the least visual distraction make this the easiest option to read.
- **CPU and battery:** Lowest. Relative estimate, not a device measurement.
- **Reduce motion:** The coral dot stays solid; only the timer changes.

## Android implementation notes
1. Extend the existing knob view's `onDraw(Canvas)` and cache `Paint` objects, rectangles and gradients. Keep the knob and its text stationary during recording. Suspend existing wiggle and shimmer effects while this recording state is visible, and suspend the existing slow five-second hue highlight if it competes with the chosen indicator.
2. Use one `ValueAnimator` to drive the active recording view. For A–E, a repeating linear animator with `LinearInterpolator` can call `invalidate()` on updates; derive elapsed time from `SystemClock.elapsedRealtime() - startTime`, rather than the animator's repeating fraction. Use `PathInterpolator(0.2f, 0f, 0f, 1f)` for a short 160–200 ms start crossfade. Stop immediately on release without waiting for animation. F needs only a slowly pulsing dot.
3. Poll `MediaRecorder.getMaxAmplitude()` on a single consumer every 50–60 ms, only between successful start and stop. The method returns the maximum amplitude since the previous call, so do not have several views polling independently. Ignore the first sample if it is zero. Normalise on a decibel scale and smooth with asymmetric attack and release:

```kotlin
private var target = 0f
private var level = 0f

fun sampleMic(recorder: MediaRecorder) {
    val amplitude = recorder.maxAmplitude.coerceIn(0, 32767)
    val db = if (amplitude == 0) -90f
             else (20.0 * kotlin.math.log10(amplitude / 32767.0)).toFloat()
    // Tune the -50 dB noise floor and -10 dB ceiling on the actual phone.
    target = ((db + 50f) / 40f).coerceIn(0f, 1f)
}

fun smoothLevel(dtSeconds: Float) {
    val tau = if (target > level) 0.09f else 0.28f
    val alpha = 1f - kotlin.math.exp(-dtSeconds / tau)
    level += (target - level) * alpha
    if (level < 0.002f) level = 0f
}
```

4. Schedule sampling with the main-thread Handler every 55 ms. Evolve the visual level each frame using the actual frame delta, or smooth once per sample and interpolate between samples. Do not apply the same smoothing twice at different rates. E and F do not need microphone amplitude.
5. For A, use a cached `RadialGradient` around the inner rim and vary its alpha; avoid real-time blur filters and `BlurMaskFilter`. For B, draw a symmetric inner arc with `drawArc`. For C, draw nine `drawLine` bars with round caps. For D, emit at most one circular ripple every 1.05 seconds while speaking, keep at most three, and remove each after 2.6 seconds. For E, map elapsed time to the configured voice recording limit; the demo's 60-second window is illustrative.
6. Reduce motion applies when Nseet's own setting is on or Android animations are disabled. Check `ValueAnimator.areAnimatorsEnabled()` on API 26+, or `Settings.Global.ANIMATOR_DURATION_SCALE == 0` as a fallback. Recheck on resume and when the setting changes. Cancel repeating animators in reduced mode and redraw once per second: show steady indicators, stepped levels for B and C, and stepped progress for E.
7. On pointer release, `ACTION_CANCEL`, view detachment, loss of visibility, pause, or recording failure, stop sampling and cancel the animator. Reset or restore the normal timer display. Do not continue animation when the view is not visible.
8. Cap visual updates around 30 frames per second where practical. Pair the visual state with stable text such as "Recording", a readable timer, and an optional single light haptic at start and stop. Announce start and stop to TalkBack without announcing every amplitude change. Verify battery use on the target phone before shipping.

## Sources
- [Apple Human Interface Guidelines: Motion](https://developer.apple.com/design/human-interface-guidelines/motion) — Purpose, brief feedback and optional motion.
- [Make a recording in Voice Memos on iPhone](https://support.apple.com/kb/HT206775) — Live waveform, elapsed time and a clear stop control.
- [Introducing Apple Intelligence](https://www.apple.com/newsroom/2024/06/introducing-apple-intelligence-for-iphone-ipad-and-mac/) — Siri's glowing edge while active.
- [Apple Human Interface Guidelines: Live Activities](https://developer.apple.com/design/human-interface-guidelines/live-activities) — Compact and minimal states in the Dynamic Island.
- [Orange and green indicators in the iPhone status bar](https://support.apple.com/en-us/108331) — A small, consistent microphone privacy indicator.
- [Use Apple Watch to breathe mindfully](https://support.apple.com/guide/watch/breathe-apd371dfe3d7/7.0/watchos/7.0) — Slow, meaningful expansion and contraction.
- [Apple reduced motion criteria](https://developer.apple.com/help/app-store-connect/manage-app-accessibility/reduced-motion-evaluation-criteria/) — Reduce scaling, spinning and peripheral motion.
- [Material Design 3: Motion](https://m3.material.io/styles/motion/overview) — Android motion principles.
- [Material Design 3: Easing and duration](https://m3.material.io/styles/motion/easing-and-duration) — Transitions that land softly.
- [Material 3 Expressive motion](https://m3.material.io/blog/m3-expressive-motion-theming) — Standard physics-based motion without exaggerated bounce.
- [Android MediaRecorder reference](https://developer.android.com/reference/android/media/MediaRecorder#getMaxAmplitude())
- [Android ValueAnimator reference](https://developer.android.com/reference/android/animation/ValueAnimator)
