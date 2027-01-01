// Duration maths and formatting for the stove-top knob and lists.
// Every numeral shown to the user is a Western digit (0-9), in both languages.

export const MIN_MINUTES = 5;
export const MAX_MINUTES = 120;
export const STEP_MINUTES = 5;
export const SWEEP_DEGREES = 270;
export const START_ANGLE = 225; // degrees clockwise from 12 o'clock (bottom-left)

export function clampMinutes(value) {
  const n = Number(value);
  if (!Number.isFinite(n)) return 30;
  const stepped = Math.round(n / STEP_MINUTES) * STEP_MINUTES;
  return Math.min(MAX_MINUTES, Math.max(MIN_MINUTES, stepped));
}

/** Turn Arabic-Indic digits (٠-٩) into Western digits — used only when parsing speech. */
export function toWesternDigits(value) {
  return String(value).replace(/[\u0660-\u0669]/g, (d) => String(d.charCodeAt(0) - 0x0660));
}

/** Pointer angle in degrees clockwise from 12 o'clock. */
export function angleForMinutes(minutes) {
  const m = clampMinutes(minutes);
  const sweep = ((m - MIN_MINUTES) / (MAX_MINUTES - MIN_MINUTES)) * SWEEP_DEGREES;
  return (START_ANGLE + sweep) % 360;
}

/** Inverse of angleForMinutes; snaps to the nearest 5 minutes. */
export function minutesForAngle(angleDegrees) {
  let delta = ((angleDegrees - START_ANGLE) % 360 + 360) % 360;
  if (delta > SWEEP_DEGREES) {
    // In the dead zone at the bottom: snap to the nearer end.
    delta = delta - SWEEP_DEGREES < 360 - delta ? SWEEP_DEGREES : 0;
  }
  const raw = MIN_MINUTES + (delta / SWEEP_DEGREES) * (MAX_MINUTES - MIN_MINUTES);
  return clampMinutes(raw);
}

/** Clockwise angle from 12 o'clock for a screen point relative to the knob centre. */
export function pointerAngle(dx, dy) {
  return (Math.atan2(dx, -dy) * 180) / Math.PI;
}

/** Convert a drag angle to a rotation delta, handling the 0/360 wrap. */
export function angleDelta(previousAngle, nextAngle) {
  let delta = nextAngle - previousAngle;
  if (delta > 180) delta -= 360;
  if (delta < -180) delta += 360;
  return delta;
}

function arabicUnit(value, unit) {
  if (unit === 'hour') {
    if (value === 1) return 'ساعة';
    if (value === 2) return 'ساعتان';
    if (value >= 3 && value <= 10) return 'ساعات';
    return 'ساعة';
  }
  if (value === 1) return 'دقيقة';
  if (value === 2) return 'دقيقتان';
  if (value >= 3 && value <= 10) return 'دقائق';
  return 'دقيقة';
}

function parts(minutes) {
  const total = clampMinutes(minutes);
  return { h: Math.floor(total / 60), m: total % 60 };
}

/** Format a duration in one language. Numerals are always Western (0-9). */
export function formatDurationIn(minutes, lang) {
  const { h, m } = parts(minutes);
  if (lang === 'ar') {
    const pieces = [];
    if (h > 0) pieces.push(h === 2 && m === 0 ? 'ساعتان' : `${h} ${arabicUnit(h, 'hour')}`);
    if (m > 0) pieces.push(`${m} ${arabicUnit(m, 'min')}`);
    return pieces.join(' و');
  }
  const pieces = [];
  if (h > 0) pieces.push(`${h} hr`);
  if (m > 0) pieces.push(`${m} min`);
  return pieces.join(' ');
}

/** Format a duration in the active language. Kept as a named alias for readability. */
export function formatDuration(minutes, lang = 'en') {
  return formatDurationIn(clampMinutes(minutes), lang);
}

/** Centre-of-knob label: { main: "30", unit: "دقيقة" | "min", full: "30 دقيقة" }. */
export function knobLabel(minutes, lang) {
  const total = clampMinutes(minutes);
  return {
    main: String(total),
    unit: lang === 'ar' ? 'دقيقة' : 'min',
    full: formatDurationIn(total, lang),
  };
}

export function nextMinutes(minutes, direction) {
  return clampMinutes(clampMinutes(minutes) + Math.sign(direction) * STEP_MINUTES);
}
