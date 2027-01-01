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

    # 1. Woody tick (recommended default): hollow wooden knock, body ~420 Hz.
    out["tick_woody"] = finish(knock(
        45,
        modes=[(420, 1.00, 11), (1130, 0.45, 6), (2380, 0.18, 3)],
        noise=(0.35, 900, 4500, 1.6),
        rng=rng,
    ), -6.0)

    # 2. Soft tick: lower, rounder, almost no contact noise. For quiet rooms / sensitive ears.
    out["tick_soft"] = finish(knock(
        50,
        modes=[(310, 1.00, 14), (760, 0.28, 7)],
        noise=(0.12, 400, 2200, 2.0),
        rng=rng,
        attack_ms=1.5,
    ), -8.0)

    # 3. Glassy tick: brighter "tink" of glass, higher modes, very short.
    out["tick_glassy"] = finish(knock(
        40,
        modes=[(1850, 0.55, 9), (3120, 1.00, 12), (5270, 0.35, 5), (7460, 0.12, 3)],
        noise=(0.25, 2500, 9000, 1.0),
        rng=rng,
        attack_ms=0.4,
    ), -8.0)

    # 4. Detent-end thunk: heavier, lower knock when the knob reaches 5 or 120 min.
    out["detent_end_thunk"] = finish(knock(
        90,
        modes=[(165, 1.00, 26), (395, 0.50, 16), (880, 0.20, 8)],
        noise=(0.30, 300, 2500, 2.5),
        rng=rng,
        attack_ms=1.0,
    ), -5.0)

    # 5. Set-confirm two-knock: "knock... knock", second knock a little higher and softer.
    k1 = knock(55, [(400, 1.00, 13), (1080, 0.42, 7), (2300, 0.16, 3)], (0.32, 900, 4500, 1.6), rng)
    k2 = knock(60, [(445, 1.00, 14), (1200, 0.42, 7), (2500, 0.16, 3)], (0.30, 900, 4500, 1.6), rng)
    out["set_confirm_two_knock"] = finish(place(190, [(0, k1, 1.0), (105, k2, 0.85)]), -5.0)
    return out


def main():
    outdir = sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.abspath(__file__))
    os.makedirs(outdir, exist_ok=True)
    sounds = build()
    for name, y in sounds.items():
        path = os.path.join(outdir, name + ".wav")
        write_wav(path, y)
        print(f"{name}.wav  {len(y) / SR * 1000:6.1f} ms  peak {20 * np.log10(np.max(np.abs(y))):5.1f} dBFS")
    # Audition reel: each sound twice, 350 ms apart, in the order above.
    gap = np.zeros(int(SR * 0.35))
    reel = []
    for y in sounds.values():
        reel += [y, gap, y, np.zeros(int(SR * 0.7))]
    write_wav(os.path.join(outdir, "audition_reel.wav"), np.concatenate(reel))
    print("audition_reel.wav  (all sounds, each played twice)")


if __name__ == "__main__":
    main()
