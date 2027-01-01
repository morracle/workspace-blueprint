// Camera + short video recording via getUserMedia + MediaRecorder.
// The clip never leaves the device: it is kept as an in-memory Blob until saved.

const MIME_CANDIDATES = [
  'video/webm;codecs=vp9',
  'video/webm;codecs=vp8',
  'video/webm',
  'video/mp4',
];

export function cameraSupported() {
  return typeof navigator !== 'undefined'
    && Boolean(navigator.mediaDevices?.getUserMedia)
    && typeof window !== 'undefined'
    && typeof window.MediaRecorder !== 'undefined';
}

function pickMimeType() {
  if (typeof MediaRecorder === 'undefined') return '';
  for (const type of MIME_CANDIDATES) {
    try {
      if (MediaRecorder.isTypeSupported(type)) return type;
    } catch { /* keep trying */ }
  }
  return '';
}

export class CameraRecorder {
  constructor() {
    this.stream = null;
    this.recorder = null;
    this.chunks = [];
    this.previewUrl = null;
    this.recording = false;
    this.startedAt = 0;
    this.maxSeconds = 10;
    this.timer = null;
    this.onTick = null;
    this.onAutoStop = null;
    this.lastBlob = null;
    this.lastSeconds = 0;
  }

  /** Open the back camera and show the live preview. Throws on denial/unavailable. */
  async open(videoEl, { maxSeconds = 10 } = {}) {
    if (!cameraSupported()) {
      const err = new Error('unsupported');
      err.kind = 'unsupported';
      throw err;
    }
    this.maxSeconds = maxSeconds;
    try {
      this.stream = await navigator.mediaDevices.getUserMedia({
        video: {
          facingMode: { ideal: 'environment' },
          width: { ideal: 1280 },
          height: { ideal: 720 },
        },
        audio: false,
      });
    } catch (error) {
      const kind = error && (error.name === 'NotAllowedError' || error.name === 'SecurityError')
        ? 'denied'
        : 'error';
      const err = new Error(kind);
      err.kind = kind;
      throw err;
    }
    videoEl.srcObject = this.stream;
    videoEl.muted = true;
    videoEl.controls = false;
    videoEl.playsInline = true;
    try { await videoEl.play(); } catch { /* autoplay can be retried by the tap */ }
  }

  startRecording({ onTick, onAutoStop } = {}) {
    if (!this.stream || this.recording) return false;
    const mimeType = pickMimeType();
    this.chunks = [];
    try {
      this.recorder = mimeType
        ? new MediaRecorder(this.stream, { mimeType })
        : new MediaRecorder(this.stream);
    } catch {
      try { this.recorder = new MediaRecorder(this.stream); } catch { return false; }
    }

    this.recorder.ondataavailable = (event) => {
      if (event.data && event.data.size > 0) this.chunks.push(event.data);
    };
    this.recorder.onstop = () => {
      const type = this.recorder?.mimeType || mimeType || 'video/webm';
      const blob = new Blob(this.chunks, { type });
      const seconds = Math.max(0.6, Math.min(this.maxSeconds, (performance.now() - this.startedAt) / 1000));
      this.chunks = [];
      this.recording = false;
      this.lastBlob = blob;
      this.lastSeconds = Math.round(seconds * 10) / 10;
      clearInterval(this.timer);
      this.timer = null;
      if (this.onRecordingFinished) this.onRecordingFinished(blob, this.lastSeconds);
    };

    this.startedAt = performance.now();
    this.recording = true;
    this.onTick = onTick || null;
    this.onAutoStop = onAutoStop || null;
    try {
      this.recorder.start(250);
    } catch {
      this.recording = false;
      return false;
    }

    this.timer = setInterval(() => {
      const elapsed = (performance.now() - this.startedAt) / 1000;
      const left = Math.max(0, this.maxSeconds - elapsed);
      this.onTick?.(Math.ceil(left), elapsed);
      if (left <= 0) {
        const auto = this.onAutoStop;
        this.stopRecording();
        auto?.();
      }
    }, 200);
    return true;
  }

  stopRecording() {
    if (!this.recorder || !this.recording) return;
    try { this.recorder.stop(); } catch { /* ignore */ }
  }

  /** Show the recorded blob in a <video> for review. */
  attachBlob(videoEl, blob) {
    this.releasePreview(videoEl);
    this.previewUrl = URL.createObjectURL(blob);
    videoEl.srcObject = null;
    videoEl.src = this.previewUrl;
    videoEl.muted = true;
    videoEl.loop = true;
    videoEl.controls = false;
    videoEl.playsInline = true;
    videoEl.play?.().catch(() => {});
  }

  releasePreview(videoEl) {
    if (this.previewUrl) {
      try { URL.revokeObjectURL(this.previewUrl); } catch { /* ignore */ }
      this.previewUrl = null;
    }
    if (videoEl) {
      try { videoEl.pause(); } catch { /* ignore */ }
      videoEl.removeAttribute('src');
      videoEl.load?.();
    }
  }

  /** Go back to the live preview after a retake. */
  resumeLive(videoEl) {
    this.releasePreview(videoEl);
    if (this.stream) {
      videoEl.srcObject = this.stream;
      videoEl.loop = false;
      videoEl.play?.().catch(() => {});
    }
  }

  close(videoEl) {
    clearInterval(this.timer);
    this.timer = null;
    this.recording = false;
    this.onRecordingFinished = null;
    if (this.recorder) {
      try { if (this.recorder.state !== 'inactive') this.recorder.stop(); } catch { /* ignore */ }
      this.recorder = null;
    }
    this.chunks = [];
    this.releasePreview(videoEl);
    if (videoEl) videoEl.srcObject = null;
    if (this.stream) {
      for (const track of this.stream.getTracks()) {
        try { track.stop(); } catch { /* ignore */ }
      }
      this.stream = null;
    }
  }
}
