// User settings: defaults, validation, persistence keys.

import { clampMinutes } from './knob.js';

export const STORAGE_KEYS = {
  settings: 'nseet.settings.v1',
  reminders: 'nseet.reminders.v1',
  welcomeSeen: 'nseet.welcome.v1',
};

export const DEFAULT_SETTINGS = Object.freeze({
  lang: 'ar', // Arabic is the primary language; first-run welcome lets the user pick English.
  mode: 'dark', // dark (Good Scale style glass) | light
  textSize: 'medium', // small | medium | large | xlarge
  highContrast: false,
  clearFont: false,
  moreSpacing: false,
  biggerButtons: false,
  reduceMotion: false,
  vibrateOnTap: true,
  readAloud: false,
  voiceEnabled: true,
  videoEnabled: true, // both main buttons visible by default; camera permission is asked on first use
  knobEnabled: true,
  durationControl: 'rotary', // rotary | steppers | both | number
  defaultDuration: 30, // minutes, 5..120 step 5
  feedbackMode: 'chime_vibrate', // chime_vibrate | spoken | both_video | chime_only
});

export const TEXT_SIZE_PX = { small: 16, medium: 18, large: 21, xlarge: 24 };

const ENUMS = {
  lang: ['ar', 'en'],
  mode: ['dark', 'light'],
  textSize: ['small', 'medium', 'large', 'xlarge'],
  durationControl: ['rotary', 'steppers', 'both', 'number'],
  feedbackMode: ['chime_vibrate', 'spoken', 'both_video', 'chime_only'],
};

const BOOLEANS = [
  'highContrast', 'clearFont', 'moreSpacing', 'biggerButtons', 'reduceMotion',
  'vibrateOnTap', 'readAloud', 'voiceEnabled', 'videoEnabled', 'knobEnabled',
];

export const DEFAULT_DURATION_OPTIONS = [15, 30, 45, 60, 90, 120];

/** Merge unknown input with defaults and sanitise every field. */
export function normalizeSettings(raw) {
  const source = raw && typeof raw === 'object' ? raw : {};
  const out = { ...DEFAULT_SETTINGS };
  for (const [key, allowed] of Object.entries(ENUMS)) {
    if (allowed.includes(source[key])) out[key] = source[key];
  }
  for (const key of BOOLEANS) {
    if (typeof source[key] === 'boolean') out[key] = source[key];
  }
  if (source.defaultDuration != null) {
    out.defaultDuration = clampMinutes(source.defaultDuration);
  }
  return out;
}

/** Returns a new settings object with one key changed (or unchanged if invalid). */
export function updateSetting(settings, key, value) {
  const next = normalizeSettings(settings);
  if (key in ENUMS) {
    if (ENUMS[key].includes(value)) next[key] = value;
  } else if (BOOLEANS.includes(key)) {
    next[key] = Boolean(value);
  } else if (key === 'defaultDuration') {
    next.defaultDuration = clampMinutes(value);
  }
  return next;
}

/** Effective minutes for a new reminder given the settings and current knob value. */
export function effectiveMinutes(settings, knobMinutes) {
  if (!settings.knobEnabled) return clampMinutes(settings.defaultDuration);
  return clampMinutes(knobMinutes);
}
