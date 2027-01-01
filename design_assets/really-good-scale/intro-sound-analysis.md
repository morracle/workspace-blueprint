---
title: Really Good Scale intro sound analysis
status: reference
created: 2027-01-01
updated: 2027-01-01
tags: [nseet, really-good-scale, sound, design]
---

# Really Good Scale intro: sound and visual analysis

Source: Morad's screen recording of the Really Good Scale intro, recorded with sound on (5.5 s). Files were provided on the agent box as `intro.wav` (48 kHz, 16-bit, mono, 5.48 s) and `intro.mp4` (864x1920, with AAC stereo audio). **The recording is a reference only. No audio from it was copied or sampled.** The Nseet knob sounds are original modal synthesis ([knob tick sounds](../sounds/knob-ticks/README.md)).

This replaces the Phase 1 note that the intro knocks could not be confirmed. The intro sound is now confirmed from Morad's recording.

## Measured events

Two passes: the parent's onset measurement, and a finer peak pass, plus my own check on the box (1 ms peak envelope, FFT of each hit). Times are seconds from the start of the recording.

| Time (s) | Event | Pitch | 20 dB decay | Level | Notes |
|---|---|---|---|---|---|
| 0.555 / 0.566 | rising tick 1 | ~662-667 Hz | ~5 ms | -22.6 dB RMS peak | dry, tight knock |
| 0.625 / 0.631 | rising tick 2 | ~700-703 Hz | ~5-6 ms | -21.4 dB | about +6% (one semitone) above tick 1 |
| 0.690 / 0.699 | rising tick 3 | ~736-741 Hz | ~5-6 ms | -20.8 dB | one more semitone |
| 0.755 / 0.765 | rising tick 4 | ~773-779 Hz | ~5-6 ms | -21.4 dB | one more semitone |
| 0.945 / 0.957 | landing knock | ~579-588 Hz (finer pass: ~650 Hz) | ~16 ms | loudest hit | lower and slightly longer than the ticks |
| 1.745 | soft low thump | ~129-131 Hz | ~107 ms | ~12 dB quieter | under the logo / drone |
| 3.850 | double knock, first hit | ~144-150 Hz | ~18 ms | soft | |
| 3.895 | double knock, second hit | ~349-370 Hz | ~18 ms | soft | 45 ms after the first |

- Tick spacing is about 65 ms.
- Spectral centroid of the ticks: the parent's pass gives 1.5-1.8 kHz; my FFT check on short windows gives about 1.0-1.1 kHz. Either way the ticks are mid-range, not bright.
- The video reviewer heard the rising run as 6 evenly spaced knocks, one per dial element popping in. The measurements show 4 ticks. Treat 4 to 6 as uncertain and trust the measured numbers.
- After the landing knock there is a low warm synth drone plus a glassy singing-bowl shimmer under the logo (roughly 1.8-3.8 s, a sustained ~130 Hz tone). The main UI appears with a soft low "pop" (the double knock at 3.85 s).

## Timbre

Warm, hollow and woody, like a marimba or woodblock struck with a soft mallet, or thick bamboo. Not glassy and not plastic. So the default Nseet tick gets a warm woody body: a slight inharmonic partial around 2.4-4x the fundamental and a soft mallet attack, while staying very short.

## Visuals

- 6 dial marks pop in, one per knock: one bright white pill, four grey pills and a white triangle pointer.
- A dark teal 3D scale body scales up, with a chunky teal "SCALE" wordmark that has a bright white outline.
- A diagonal white specular sweep crosses the wordmark from left to right in about 0.4 s.
- A low warm synth drone plus a glassy singing-bowl shimmer plays under the logo.
- The main UI appears with a soft low "pop".

### Specular sweep as a reference

The diagonal specular sweep is a good reference for an optional one-time highlight sweep, for example across the knob or the header card on app start. It was **not implemented** in glass v2: the brief asked for static specular highlights only, and a moving sheen would need a Reduce motion path and per-frame redraws. If Morad wants it later: draw a soft white diagonal gradient band clipped to the card or dial, move it once over ~0.4 s, skip it entirely when Reduce motion is on, and never run it in a loop.

## How this shaped the Nseet sounds

| Nseet sound | Target from the intro | Measured in the new file |
|---|---|---|
| `tick_woody` (default) | dry woody knock ~660 Hz, ~5 ms decay | 660 Hz, 20 dB in ~5 ms, 34 ms file, -6 dBFS |
| tick pitch while turning | rises ~1 semitone per step | +1 semitone per 5-minute step, restarting every 4 steps (rates 1.000, 1.059, 1.122, 1.189) |
| `detent_end_thunk` (ends 5 / 120 min) | landing knock ~586 Hz, ~16 ms | 586 Hz, 20 dB in ~15 ms, loudest (-4 dBFS) |
| `set_confirm_two_knock` (Start reminder) | soft low double knock ~150 Hz then ~350 Hz, 45 ms apart | 150 Hz then 350 Hz, 45 ms apart, ~15-17 ms decay, -9 dBFS |
