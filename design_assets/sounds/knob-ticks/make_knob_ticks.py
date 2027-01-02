#!/usr/bin/env python3
"""
Synthesize original "soft wooden knock" knob ticks for Nseet.

Nothing here is sampled from Really Good Scale or any other app. Every sound is
generated from noise and decaying sine modes (modal synthesis), so the files are
original and free to ship with the app.

Usage:  python3 make_knob_ticks.py [output_dir]
Needs:  Python 3 + numpy (standard library wave module writes the WAVs).

Model of one knock:
  1. Excitation: a very short filtered noise burst (the "contact" of the knock).
  2. Body: a few exponentially decaying sine modes (the resonance of the object).
  3. Envelope: raised-cosine attack (no click at t=0), exponential decay,
     raised-cosine fade at the end (no click at the tail).
  4. Normalise to a target peak, add 2 ms of leading silence.
"""
import os
import sys
import wave
import numpy as np

SR = 48000  # Android SoundPool handles 48 kHz natively on most devices.


def env_ar(n, attack_ms, tau_ms, fade_ms=4.0):
    t = np.arange(n) / SR
    e = np.exp(-t / (tau_ms / 1000.0))
    a = int(SR * attack_ms / 1000.0)
    if a > 0:
        e[:a] *= 0.5 - 0.5 * np.cos(np.linspace(0, np.pi, a))
    f = int(SR * fade_ms / 1000.0)
    if f > 0:
        e[-f:] *= 0.5 + 0.5 * np.cos(np.linspace(0, np.pi, f))
    return e


def band_noise(n, lo, hi, rng):
    """White noise band-limited between lo and hi Hz (FFT brick wall with soft edges)."""
    x = rng.standard_normal(n)
    X = np.fft.rfft(x)
    f = np.fft.rfftfreq(n, 1 / SR)
    g = np.ones_like(f)
    g *= 1 / (1 + (lo / np.maximum(f, 1)) ** 4)
    g *= 1 / (1 + (f / hi) ** 4)
    y = np.fft.irfft(X * g, n)
    return y / (np.max(np.abs(y)) + 1e-12)


def knock(dur_ms, modes, noise, rng, attack_ms=0.6):
    """modes: list of (freq_hz, amplitude, tau_ms). noise: (amp, lo, hi, tau_ms)."""
    n = int(SR * dur_ms / 1000.0)
    t = np.arange(n) / SR
    y = np.zeros(n)
    for f, amp, tau in modes:
        y += amp * np.sin(2 * np.pi * f * t) * np.exp(-t / (tau / 1000.0))
    if noise:
        amp, lo, hi, tau = noise
        burst = band_noise(n, lo, hi, rng) * np.exp(-t / (tau / 1000.0))
        y += amp * burst
    y *= env_ar(n, attack_ms, 10_000)  # attack + tail fade only; decay is per mode
    return y


def place(total_ms, parts):
    """parts: list of (start_ms, signal, gain)."""
    out = np.zeros(int(SR * total_ms / 1000.0))
    for start_ms, sig, gain in parts:
        s = int(SR * start_ms / 1000.0)
        e = min(len(out), s + len(sig))
        out[s:e] += gain * sig[: e - s]
    return out


def finish(y, peak_dbfs, lead_ms=2.0):
    lead = np.zeros(int(SR * lead_ms / 1000.0))
    y = np.concatenate([lead, y])
    y = y / (np.max(np.abs(y)) + 1e-12) * 10 ** (peak_dbfs / 20)
    return y


def write_wav(path, y):
    pcm = np.clip(np.round(y * 32767), -32768, 32767).astype("<i2")
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())




def build():
    rng = np.random.default_rng(20270101)
    out = {}

    # Decay constants chosen so the amplitude falls 20 dB in the target time:
    # tau = t20 / ln(10).  5 ms -> 2.17 ms, 16 ms -> 6.95 ms, 18 ms -> 7.82 ms.

    # 1. Woody tick (default): dry, tight, warm wooden knock like a marimba /
    #    woodblock struck with a soft mallet. Fundamental ~660 Hz, slight
    #    inharmonic partial near 3x, soft mallet attack, ~5 ms 20 dB decay.
    out["tick_woody"] = finish(knock(
        32,
        modes=[(660, 1.00, 2.17), (1900, 0.32, 1.3), (2640, 0.12, 0.9)],
        noise=(0.18, 700, 3200, 0.9),
        rng=rng,
        attack_ms=1.0,
    ), -6.0)

    # 2. Soft tick: same woody body a little lower and rounder, softer attack.
    out["tick_soft"] = finish(knock(
        38,
        modes=[(560, 1.00, 3.0), (1560, 0.20, 1.6)],
        noise=(0.08, 400, 2000, 1.2),
        rng=rng,
        attack_ms=1.8,
    ), -8.0)

    # 3. Glassy tick: brighter, higher partials, still short.
    out["tick_glassy"] = finish(knock(
        34,
        modes=[(1320, 0.70, 2.6), (3560, 1.00, 3.0), (5900, 0.30, 1.6)],
        noise=(0.15, 2500, 8000, 0.8),
        rng=rng,
        attack_ms=0.5,
    ), -8.0)

    # 4. Detent-end / landing knock: lower (~586 Hz), slightly longer (~16 ms
    #    20 dB decay), the loudest hit.
    out["detent_end_thunk"] = finish(knock(
        60,
        modes=[(586, 1.00, 6.95), (1640, 0.30, 3.5), (2300, 0.10, 2.0)],
        noise=(0.20, 500, 2800, 1.4),
        rng=rng,
        attack_ms=1.0,
    ), -4.0)

    # 5. Set-confirm: soft low double knock, ~150 Hz then ~350 Hz, 45 ms apart,
    #    ~18 ms decay, quieter than the ticks.
    k1 = knock(70, [(150, 1.00, 7.82), (420, 0.25, 4.0)], (0.10, 120, 900, 1.5), rng, attack_ms=1.5)
    k2 = knock(70, [(350, 1.00, 7.82), (980, 0.22, 4.0)], (0.10, 250, 1600, 1.5), rng, attack_ms=1.5)
    out["set_confirm_two_knock"] = finish(place(130, [(0, k1, 1.0), (45, k2, 0.9)]), -9.0)
    return out


def main():
    outdir = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.abspath(__file__))
    os.makedirs(outdir, exist_ok=True)
    sounds = build()
    for name, y in sounds.items():
        path = os.path.join(outdir, name + ".wav")
        write_wav(path, y)
        print(f"{name}.wav  {len(y) / SR * 1000:6.1f} ms  peak {20 * np.log10(np.max(np.abs(y))):5.1f} dBFS")
    # Audition reel: rising run of four woody ticks (one semitone apart), landing
    # knock, then the other sounds, for listening comparison only.
    gap = lambda ms: np.zeros(int(SR * ms / 1000.0))
    reel = []
    w = sounds["tick_woody"]
    for semi in range(4):
        rate = 2 ** (semi / 12)
        idx = np.arange(0, len(w), rate)
        idx = idx[idx < len(w) - 1]
        i0 = np.floor(idx).astype(int)
        frac = idx - i0
        reel += [w[i0] * (1 - frac) + w[i0 + 1] * frac, gap(65 - len(w) / SR * 1000)]
    reel += [gap(190), sounds["detent_end_thunk"], gap(700), sounds["set_confirm_two_knock"], gap(700)]
    for name in ("tick_soft", "tick_glassy"):
        reel += [sounds[name], gap(350), sounds[name], gap(700)]
    write_wav(os.path.join(outdir, "audition_reel.wav"), np.concatenate(reel))
    print("audition_reel.wav  (rising run + landing, confirm, soft, glassy)")


if __name__ == "__main__":
    main()
