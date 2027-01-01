// Extract a task and an optional user-spoken duration from a transcript.
// Pure functions — no browser APIs — so they are easy to test in Node.

import { clampMinutes, toWesternDigits } from './knob.js';

const EN_NUMBER_WORDS = {
  one: 1, two: 2, three: 3, four: 4, five: 5, six: 6, seven: 7, eight: 8, nine: 9, ten: 10,
  eleven: 11, twelve: 12, thirteen: 13, fourteen: 14, fifteen: 15, sixteen: 16, seventeen: 17,
  eighteen: 18, nineteen: 19, twenty: 20, thirty: 30, forty: 40, fifty: 50, sixty: 60,
  seventy: 70, eighty: 80, ninety: 90, hundred: 100,
};

const AR_NUMBER_WORDS = {
  'واحد': 1, 'واحدة': 1, 'اثنين': 2, 'اثنتين': 2, 'ثلاث': 3, 'ثلاثة': 3, 'أربع': 4, 'أربعة': 4,
  'خمس': 5, 'خمسة': 5, 'ست': 6, 'ستة': 6, 'سبع': 7, 'سبعة': 7, 'ثماني': 8, 'ثمانية': 8,
  'تسع': 9, 'تسعة': 9, 'عشر': 10, 'عشرة': 10, 'عشرين': 20, 'عشرون': 20, 'ثلاثين': 30, 'ثلاثون': 30,
  'أربعين': 40, 'أربعون': 40, 'خمسين': 50, 'خمسون': 50, 'ستين': 60, 'ستون': 60,
};

function normalize(text) {
  return toWesternDigits(String(text || ''))
    .replace(/[\u064B-\u065F\u0670\u0640]/g, '') // Arabic diacritics + tatweel
    .replace(/[أإآ]/g, 'ا')
    .replace(/ى/g, 'ي')
    .replace(/ة/g, 'ه')
    .replace(/\s+/g, ' ')
    .trim()
    .toLowerCase();
}

function parseWordNumber(token) {
  if (!token) return null;
  if (/^[0-9]+(\.[0-9]+)?$/.test(token)) return Number(token);
  if (EN_NUMBER_WORDS[token] != null) return EN_NUMBER_WORDS[token];
  if (AR_NUMBER_WORDS[token] != null) return AR_NUMBER_WORDS[token];
  return null;
}

function numberToken(alternatives) {
  return `([0-9]+(?:\\.[0-9]+)?|${alternatives.join('|')})`;
}

const EN_WORDS = Object.keys(EN_NUMBER_WORDS).sort((a, b) => b.length - a.length);
const AR_WORDS = Object.keys(AR_NUMBER_WORDS).sort((a, b) => b.length - a.length);

const MINUTE_UNIT = '(?:minutes?|mins?|دقيقه|دقائق|دقايق|دقيقتين|دقيقتان)';
const HOUR_UNIT = '(?:hours?|hrs?|ساعه|ساعات|ساعتان|ساعتين)';

/**
 * Returns { minutes, span } or null. `span` is the [start, end] text that
 * expressed the duration, so the caller can strip it from the task.
 */
export function findDuration(text) {
  const src = normalize(text);
  if (!src) return null;

  const n = numberToken([...EN_WORDS, ...AR_WORDS]);
  const patterns = [];

  // English idioms first (longest phrases first)
  patterns.push({ re: /\b(?:an?\s+)?hour\s+and\s+a\s+half\b/, value: () => 90 });
  patterns.push({ re: /\bhalf\s+(?:an?\s+)?hour\b/, value: () => 30 });
  patterns.push({ re: /\bquarter\s+(?:of\s+an?\s+)?hour\b/, value: () => 15 });
  patterns.push({ re: /\b(?:an?|one)\s+hour\b/, value: () => 60 });

  // Arabic idioms (normalized spelling: ساعه، نص، ربع)
  patterns.push({ re: /(?:ساعه\s+ونص|ساعه\s+و\s+نص|ساعه\s+ونصف|ساعه\s+و\s+نصف)/, value: () => 90 });
  patterns.push({ re: /(?:نص\s+ساعه|نصف\s+ساعه)/, value: () => 30 });
  patterns.push({ re: /ربع\s+ساعه/, value: () => 15 });

  // "<n> hours [and <m> minutes]"
  patterns.push({
    re: new RegExp(`${n}\\s*${HOUR_UNIT}(?:\\s*(?:and|و|,)\\s*${n}\\s*${MINUTE_UNIT})?`),
    value: (m) => {
      const h = parseWordNumber(m[1]);
      const min = m[2] != null ? parseWordNumber(m[2]) : 0;
      if (h == null) return null;
      return h * 60 + (min ?? 0);
    },
  });

  // "<n> minutes"
  patterns.push({
    re: new RegExp(`${n}\\s*${MINUTE_UNIT}`),
    value: (m) => parseWordNumber(m[1]),
  });

  // Arabic "٣٠ دقيقة" with و between number words? e.g. "خمسة وعشرين دقيقة"
  patterns.push({
    re: /(?:خمسه\s+وعشرين|اثنين\s+وعشرين)\s+دقيقه/,
    value: (m) => (/(خمسه)/.test(m[0]) ? 25 : 22),
  });

  // Bare hour word in Arabic: "ساعه" = 60
  patterns.push({ re: /(?:^|\s)ساعه(?:\s|$)/, value: () => 60 });

  for (const { re, value } of patterns) {
    const match = src.match(re);
    if (match) {
      const minutes = value(match);
      if (Number.isFinite(minutes) && minutes > 0) {
        return { minutes: clampMinutes(minutes), span: [match.index, match.index + match[0].length] };
      }
    }
  }

  // Bare number anywhere ("... for 45", "٤٥")
  const bare = src.match(/[0-9]+(?:\.[0-9]+)?/);
  if (bare) {
    const minutes = Number(bare[0]);
    if (Number.isFinite(minutes) && minutes >= 5 && minutes <= 120) {
      return { minutes: clampMinutes(minutes), span: [bare.index, bare.index + bare[0].length] };
    }
  }
  return null;
}

/** Parse a duration from speech; returns minutes (5–120 step 5) or null. */
export function parseDurationFromSpeech(text) {
  const found = findDuration(text);
  return found ? found.minutes : null;
}

/**
 * Split a transcript into { task, minutes }.
 * "tea on the stove for 10 minutes" -> task "tea on the stove", minutes 10
 * "شاي على النار لمدة ١٠ دقائق" -> task "شاي على النار", minutes 10
 */
export function extractTaskAndDuration(text) {
  const original = String(text || '').trim();
  const found = findDuration(original);
  if (!found) return { task: original, minutes: null };

  // Remove the duration phrase (and a leading "for"/"لمدة") from the task.
  let before = original.slice(0, found.span[0]);
  let after = original.slice(found.span[1]);
  before = before.replace(/(?:^|\s)(?:for|after|لمدة|لمده|في|بعد|خلال|مدة|مده)\s*$/i, '').trim();
  after = after.replace(/^[\s,،.]+/, '').trim();
  let task = `${before} ${after}`.replace(/\s+/g, ' ').trim();
  task = task.replace(/[\s,،-]+$/, '').trim();
  if (!task) task = original;
  return { task, minutes: found.minutes };
}
