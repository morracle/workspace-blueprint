// Thin wrapper around the Web Speech API (SpeechRecognition).
// Works in Chrome / Edge / Android Chrome; falls back gracefully elsewhere.

export function voiceSupported() {
  return typeof window !== 'undefined'
    && Boolean(window.SpeechRecognition || window.webkitSpeechRecognition);
}

/**
 * Create a reusable recognizer.
 * handlers: { onInterim(text), onResult(text), onEnd(), onError(kind) }
 * kind: 'unsupported' | 'denied' | 'nospeech' | 'network' | 'error'
 */
export function createVoiceInput(handlers) {
  const Ctor = typeof window !== 'undefined'
    ? (window.SpeechRecognition || window.webkitSpeechRecognition)
    : null;
  let recognition = null;
  let active = false;
  let finalText = '';
  let interimText = '';
  let sawError = false;

  function build(lang) {
    const rec = new Ctor();
    rec.lang = lang === 'ar' ? 'ar-SA' : 'en-US';
    rec.continuous = false;
    rec.interimResults = true;
    rec.maxAlternatives = 1;

    rec.onresult = (event) => {
      interimText = '';
      for (let i = event.resultIndex; i < event.results.length; i++) {
        const result = event.results[i];
        const text = result[0] ? result[0].transcript : '';
        if (result.isFinal) finalText += text;
        else interimText += text;
      }
      const combined = `${finalText}${interimText}`.trim();
      if (combined) handlers.onInterim?.(combined);
    };

    rec.onerror = (event) => {
      sawError = true;
      const code = event.error || 'error';
      if (code === 'not-allowed' || code === 'service-not-allowed') handlers.onError?.('denied');
      else if (code === 'no-speech') handlers.onError?.('nospeech');
      else if (code === 'network') handlers.onError?.('network');
      else if (code === 'aborted') { /* user stopped */ }
      else handlers.onError?.('error');
    };

    rec.onend = () => {
      if (!active) return;
      active = false;
      const text = `${finalText}${interimText}`.trim();
      if (text) handlers.onResult?.(text);
      else if (!sawError) handlers.onError?.('nospeech');
      handlers.onEnd?.();
    };
    return rec;
  }

  return {
    get active() { return active; },

    start(lang) {
      if (!Ctor) {
        handlers.onError?.('unsupported');
        return false;
      }
      if (active) return true;
      finalText = '';
      interimText = '';
      sawError = false;
      active = true;
      try {
        recognition = build(lang);
        recognition.start();
        return true;
      } catch {
        active = false;
        handlers.onError?.('error');
        return false;
      }
    },

    stop() {
      if (!active || !recognition) return;
      try { recognition.stop(); } catch { /* ignore */ }
    },

    abort() {
      if (!recognition) return;
      active = false;
      try { recognition.abort(); } catch { /* ignore */ }
      recognition = null;
    },
  };
}
