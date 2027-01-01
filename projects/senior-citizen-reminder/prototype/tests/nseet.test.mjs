import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

import { STRINGS, LANGUAGES, t, missingKeys, dirFor, speechLangFor } from '../src/i18n.js';
import {
  clampMinutes, toWesternDigits, angleForMinutes, minutesForAngle,
  pointerAngle, angleDelta, formatDuration, formatDurationIn, knobLabel, nextMinutes,
  MIN_MINUTES, MAX_MINUTES, STEP_MINUTES,
} from '../src/knob.js';
import { extractTaskAndDuration, parseDurationFromSpeech } from '../src/voice.js';
import {
  createReminder, activeReminders, historyReminders, nextDueReminder,
  markDone, snoozeReminder, formatClock,
} from '../src/reminders.js';
import {
  DEFAULT_SETTINGS, normalizeSettings, updateSetting, effectiveMinutes,
  DEFAULT_DURATION_OPTIONS,
} from '../src/settings.js';

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, '..');
const ARABIC_DIGITS = /[\u0660-\u0669]/;

test('i18n: every key exists in both Arabic and English', () => {
  const missing = missingKeys();
  assert.deepEqual(missing.missingInAr, []);
  assert.deepEqual(missing.missingInEn, []);
  assert.ok(LANGUAGES.includes('ar') && LANGUAGES.includes('en'));
});

test('i18n: placeholders are replaced and directions are correct', () => {
  assert.equal(t('en', 'list.remaining', { value: '10 min' }), '10 min left');
  assert.match(t('ar', 'composer.savedToast', { task: 'شاي' }), /شاي/);
  assert.equal(t('en', 'unknown.key'), 'unknown.key');
  assert.equal(dirFor('ar'), 'rtl');
  assert.equal(dirFor('en'), 'ltr');
  assert.equal(speechLangFor('ar'), 'ar-SA');
  assert.equal(speechLangFor('en'), 'en-US');
});

test('i18n: every key used in the HTML and app.js exists', () => {
  const html = fs.readFileSync(path.join(root, 'index.html'), 'utf8');
  const app = fs.readFileSync(path.join(root, 'src', 'app.js'), 'utf8');
  const used = new Set();
  for (const m of html.matchAll(/data-i18n(?:-placeholder)?="([^"]+)"/g)) used.add(m[1]);
  for (const m of app.matchAll(/\bt\((?:lang|settings\.lang)?,?\s*'([a-zA-Z0-9_.]+)'/g)) used.add(m[1]);
  for (const m of app.matchAll(/t\((?:lang|settings\.lang), '([a-zA-Z0-9_.]+)'/g)) used.add(m[1]);
  const missing = [...used].filter((key) => !(key in STRINGS.en) || !(key in STRINGS.ar));
  assert.deepEqual(missing, []);
});

test('i18n: no Arabic-Indic digits in any string (Western numerals only)', () => {
  for (const lang of LANGUAGES) {
    for (const [key, value] of Object.entries(STRINGS[lang])) {
      assert.ok(!ARABIC_DIGITS.test(value), `${lang} ${key}: ${value}`);
    }
  }
});

test('settings choice labels exist for every enum option', () => {
  const enums = {
    language: ['ar', 'en'],
    mode: ['dark', 'light'],
    textSize: ['small', 'medium', 'large', 'xlarge'],
    durationControl: ['rotary', 'steppers', 'both', 'number'],
    feedbackMode: ['chime_vibrate', 'spoken', 'both_video', 'chime_only'],
  };
  for (const [key, values] of Object.entries(enums)) {
    for (const value of values) {
      const fullKey = `settings.${key}.${value}`;
      assert.ok(fullKey in STRINGS.en, `missing EN ${fullKey}`);
      assert.ok(fullKey in STRINGS.ar, `missing AR ${fullKey}`);
    }
  }
});

test('knob: clamping and stepping', () => {
  assert.equal(clampMinutes(2), 5);
  assert.equal(clampMinutes(999), 120);
  assert.equal(clampMinutes(32), 30);
  assert.equal(clampMinutes('abc'), 30);
  assert.equal(nextMinutes(30, 1), 35);
  assert.equal(nextMinutes(30, -1), 25);
  assert.equal(nextMinutes(120, 1), 120);
  assert.equal(nextMinutes(5, -1), 5);
  assert.equal((MAX_MINUTES - MIN_MINUTES) % STEP_MINUTES, 0);
});

test('knob: pointer angle round-trips for every 5-minute step', () => {
  for (let m = MIN_MINUTES; m <= MAX_MINUTES; m += STEP_MINUTES) {
    const angle = angleForMinutes(m);
    assert.equal(minutesForAngle(angle), m, `round trip failed for ${m}`);
  }
  assert.equal(angleForMinutes(5), 225);
  assert.equal(angleForMinutes(120), 135);
});

test('knob: pointerAngle and angleDelta handle the 0/360 wrap', () => {
  assert.ok(Math.abs(pointerAngle(0, -10) - 0) < 1e-9); // up
  assert.ok(Math.abs(pointerAngle(10, 0) - 90) < 1e-9); // right
  assert.ok(Math.abs(pointerAngle(0, 10) - 180) < 1e-9); // down
  assert.equal(angleDelta(350, 10), 20);
  assert.equal(angleDelta(10, 350), -20);
});

test('numerals: user-facing numbers are always Western digits', () => {
  // Speech may arrive with Arabic-Indic digits; parsing converts them.
  assert.equal(toWesternDigits('٣٠'), '30');
  assert.equal(toWesternDigits('١٢٠'), '120');
  const samples = [];
  for (let m = MIN_MINUTES; m <= MAX_MINUTES; m += STEP_MINUTES) {
    for (const lang of ['ar', 'en']) {
      samples.push(formatDurationIn(m, lang), knobLabel(m, lang).main, knobLabel(m, lang).unit, knobLabel(m, lang).full);
    }
  }
  const now = Date.UTC(2026, 11, 30, 14, 5);
  samples.push(formatClock(now, 'ar'), formatClock(now, 'en'));
  for (const value of samples) {
    assert.ok(!ARABIC_DIGITS.test(value), `Arabic-Indic digit found in: ${value}`);
  }
});

test('duration formatting: English and Arabic with Western digits', () => {
  assert.equal(formatDurationIn(30, 'en'), '30 min');
  assert.equal(formatDurationIn(60, 'en'), '1 hr');
  assert.equal(formatDurationIn(90, 'en'), '1 hr 30 min');
  assert.equal(formatDurationIn(30, 'ar'), '30 دقيقة');
  assert.equal(formatDurationIn(45, 'ar'), '45 دقيقة');
  assert.equal(formatDurationIn(120, 'ar'), 'ساعتان');
  assert.equal(formatDurationIn(60, 'ar'), '1 ساعة');
  assert.equal(formatDurationIn(90, 'ar'), '1 ساعة و30 دقيقة');
  assert.equal(knobLabel(45, 'ar').main, '45');
  assert.equal(knobLabel(45, 'ar').unit, 'دقيقة');
  assert.equal(knobLabel(45, 'en').main, '45');
  assert.equal(knobLabel(45, 'en').unit, 'min');
  assert.equal(formatDuration(30, 'ar'), '30 دقيقة');
});

test('voice: extracts task and duration in English', () => {
  assert.deepEqual(extractTaskAndDuration('tea on the stove for 10 minutes'), { task: 'tea on the stove', minutes: 10 });
  assert.deepEqual(extractTaskAndDuration('Tea on the stove for ten minutes'), { task: 'Tea on the stove', minutes: 10 });
  assert.deepEqual(extractTaskAndDuration('Chicken in the oven for half an hour'), { task: 'Chicken in the oven', minutes: 30 });
  assert.equal(parseDurationFromSpeech('Rice for an hour and a half'), 90);
  assert.equal(parseDurationFromSpeech('Soup for a quarter of an hour'), 15);
  assert.equal(parseDurationFromSpeech('Turn off the stove after 45'), 45);
  assert.deepEqual(extractTaskAndDuration('turn off the stove after 45'), { task: 'turn off the stove', minutes: 45 });
  assert.equal(parseDurationFromSpeech('boil the eggs for 1 hour and 30 minutes'), 90);
  assert.equal(parseDurationFromSpeech('check the oven'), null);
});

test('voice: extracts task and duration in Arabic', () => {
  const a = extractTaskAndDuration('شاي على النار لمدة ١٠ دقائق');
  assert.equal(a.minutes, 10);
  assert.equal(a.task, 'شاي على النار');
  assert.equal(parseDurationFromSpeech('الفرن لمدة نصف ساعة'), 30);
  assert.equal(parseDurationFromSpeech('أرز على النار لمدة ساعة ونص'), 90);
  assert.equal(parseDurationFromSpeech('دجاج في الفرن ٤٥ دقيقة'), 45);
  assert.equal(parseDurationFromSpeech('خمس دقائق'), 5);
  assert.equal(parseDurationFromSpeech('شاي على النار'), null);
  assert.equal(extractTaskAndDuration('شاي على النار').task, 'شاي على النار');
});

test('voice: durations are clamped to the 5–120 range', () => {
  assert.equal(parseDurationFromSpeech('check the stove for 3 minutes'), 5);
  assert.equal(parseDurationFromSpeech('roast for 3 hours'), 120);
});

test('reminders: create, due, done and snooze', () => {
  const now = 1_000_000;
  const r = createReminder({ task: '  Tea on the stove ', minutes: 10, now });
  assert.equal(r.task, 'Tea on the stove');
  assert.equal(r.minutes, 10);
  assert.equal(r.dueAt, now + 10 * 60000);
  assert.equal(r.status, 'active');
  assert.equal(r.fired, false);
  assert.equal(nextDueReminder([r], now), null);
  assert.equal(nextDueReminder([r], now + 10 * 60000), r);

  const snoozed = snoozeReminder(r, now + 10 * 60000);
  assert.equal(snoozed.dueAt, now + 15 * 60000);
  assert.equal(snoozed.fired, false);
  assert.equal(snoozed.snoozedCount, 1);
  assert.equal(nextDueReminder([snoozed], now + 10 * 60000), null);

  const done = markDone(snoozed, now + 16 * 60000);
  assert.equal(done.status, 'done');
  assert.equal(activeReminders([done]).length, 0);
  assert.equal(historyReminders([done]).length, 1);
  assert.equal(nextDueReminder([done], now + 99 * 60000), null);
});

test('reminders: invalid tasks are rejected and lists are sorted', () => {
  assert.throws(() => createReminder({ task: '   ', minutes: 10 }));
  const now = 5000;
  const late = createReminder({ task: 'B', minutes: 30, now });
  const soon = createReminder({ task: 'A', minutes: 5, now });
  assert.deepEqual(activeReminders([late, soon]).map((r) => r.task), ['A', 'B']);
  assert.ok(formatClock(now, 'en').length >= 4);
});

test('settings: defaults match the agreed v1 settings', () => {
  assert.equal(DEFAULT_SETTINGS.lang, 'ar');
  assert.equal(DEFAULT_SETTINGS.mode, 'dark');
  assert.equal(DEFAULT_SETTINGS.voiceEnabled, true);
  assert.equal(DEFAULT_SETTINGS.videoEnabled, true);
  assert.equal(DEFAULT_SETTINGS.knobEnabled, true);
  assert.equal(DEFAULT_SETTINGS.durationControl, 'rotary');
  assert.equal(DEFAULT_SETTINGS.defaultDuration, 30);
  assert.equal(DEFAULT_SETTINGS.feedbackMode, 'chime_vibrate');
  assert.equal(DEFAULT_SETTINGS.highContrast, false);
  assert.equal(DEFAULT_SETTINGS.reduceMotion, false);
  assert.equal(DEFAULT_SETTINGS.vibrateOnTap, true);
  assert.equal(DEFAULT_SETTINGS.readAloud, false);
  assert.equal('durationDisplay' in DEFAULT_SETTINGS, false);
  assert.deepEqual([...DEFAULT_DURATION_OPTIONS], [15, 30, 45, 60, 90, 120]);
});

test('settings: normalise and update reject bad values', () => {
  const cleaned = normalizeSettings({ lang: 'fr', mode: 'neon', textSize: 'huge', highContrast: 'yes', defaultDuration: 400, feedbackMode: 'spoken' });
  assert.equal(cleaned.lang, 'ar');
  assert.equal(cleaned.mode, 'dark');
  assert.equal(cleaned.textSize, 'medium');
  assert.equal(cleaned.highContrast, false);
  assert.equal(cleaned.defaultDuration, 120);
  assert.equal(cleaned.feedbackMode, 'spoken');

  // A settings object saved before the appearance mode existed still loads cleanly.
  const legacy = normalizeSettings({ durationDisplay: 'mixed', lang: 'en' });
  assert.equal(legacy.lang, 'en');
  assert.equal(legacy.mode, 'dark');

  const next = updateSetting(DEFAULT_SETTINGS, 'durationControl', 'number');
  assert.equal(next.durationControl, 'number');
  assert.equal(DEFAULT_SETTINGS.durationControl, 'rotary');
  assert.equal(updateSetting(DEFAULT_SETTINGS, 'durationControl', 'bogus').durationControl, 'rotary');
  assert.equal(updateSetting(DEFAULT_SETTINGS, 'knobEnabled', false).knobEnabled, false);
  assert.equal(updateSetting(DEFAULT_SETTINGS, 'defaultDuration', 47).defaultDuration, 45);
  assert.equal(updateSetting(DEFAULT_SETTINGS, 'mode', 'light').mode, 'light');
  assert.equal(updateSetting(DEFAULT_SETTINGS, 'mode', 'neon').mode, 'dark');
});

test('settings: effective minutes honour the knob switch', () => {
  assert.equal(effectiveMinutes(DEFAULT_SETTINGS, 45), 45);
  const off = { ...DEFAULT_SETTINGS, knobEnabled: false, defaultDuration: 30 };
  assert.equal(effectiveMinutes(off, 45), 30);
});
