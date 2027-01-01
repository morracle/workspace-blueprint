// Sound, vibration and speech helpers. All browser APIs are feature-detected.

let audioCtx = null;

function getAudio() {
  if (typeof window === 'undefined') return null;
  const Ctor = window.AudioContext || window.webkitAudioContext;
  if (!Ctor) return null;
  if (!audioCtx) audioCtx = new Ctor();
  if (audioCtx.state === 'suspended') audioCtx.resume().catch(() => {});
  return audioCtx;
}

/** Gentle two-tone chime. */
export function playChime(times = 1) {
  const ctx = getAudio();
  if (!ctx) return;
  const now = ctx.currentTime;
  for (let i = 0; i < times; i++) {
    const start = now + i * 0.45;
    [659.25, 880].forEach((freq, idx) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0.0001, start + idx * 0.18);
      gain.gain.exponentialRampToValueAtTime(0.22, start + idx * 0.18 + 0.03);
      gain.gain.exponentialRampToValueAtTime(0.0001, start + idx * 0.18 + 0.4);
      osc.connect(gain).connect(ctx.destination);
      osc.start(start + idx * 0.18);
      osc.stop(start + idx * 0.18 + 0.45);
    });
  }
}

export function vibrate(pattern = 60) {
  try {
    if (typeof navigator !== 'undefined' && typeof navigator.vibrate === 'function') {
      navigator.vibrate(pattern);
    }
  } catch {
    // Vibration is a nice-to-have; ignore failures.
  }
}

export function canSpeak() {
  return typeof window !== 'undefined' && 'speechSynthesis' in window && typeof SpeechSynthesisUtterance !== 'undefined';
}

export function speak(text, lang = 'en', { interrupt = true } = {}) {
  if (!canSpeak() || !text) return;
  try {
    const synth = window.speechSynthesis;
    if (interrupt) synth.cancel();
    const utterance = new SpeechSynthesisUtterance(text);
    utterance.lang = lang === 'ar' ? 'ar-SA' : 'en-US';
    utterance.rate = 0.92;
    synth.speak(utterance);
  } catch {
    // Speech is optional.
  }
}

export function stopSpeaking() {
  if (!canSpeak()) return;
  try { window.speechSynthesis.cancel(); } catch { /* ignore */ }
}

/** Resume the audio context after the first user gesture (mobile autoplay rules). */
export function unlockAudio() {
  const ctx = getAudio();
  if (ctx && ctx.state === 'suspended') ctx.resume().catch(() => {});
}

/** Play the selected reminder feedback. */
export function playFeedback(mode, { spokenText, lang }) {
  const chime = mode === 'chime_vibrate' || mode === 'both_video' || mode === 'chime_only';
  const buzz = mode === 'chime_vibrate' || mode === 'both_video';
  const voice = mode === 'spoken' || mode === 'both_video';
  if (chime) playChime(mode === 'chime_only' ? 1 : 2);
  if (buzz) vibrate([260, 140, 260, 140, 420]);
  if (voice && spokenText) speak(spokenText, lang);
}
