// Reminder model + pure helpers.

import { clampMinutes, formatDuration, toWesternDigits } from './knob.js';

export const SNOOZE_MINUTES = 5;

let counter = 0;

export function makeId(now = Date.now()) {
  counter = (counter + 1) % 100000;
  const random = Math.floor(Math.random() * 1e6).toString(36);
  return `r${now.toString(36)}-${counter.toString(36)}-${random}`;
}

export function isValidTask(task) {
  return typeof task === 'string' && task.trim().length > 0;
}

export function createReminder({
  task,
  minutes,
  language = 'en',
  recordedBy = 'manual',
  hasVideo = false,
  videoSeconds = 0,
  durationSelectedBy = 'default',
  durationControlType = 'rotary',
  now = Date.now(),
  id,
}) {
  if (!isValidTask(task)) throw new Error('A task is required');
  const total = clampMinutes(minutes);
  return {
    id: id || makeId(now),
    task: task.trim(),
    minutes: total,
    createdAt: now,
    dueAt: now + total * 60000,
    status: 'active',
    language,
    recordedBy,
    hasVideo: Boolean(hasVideo),
    videoSeconds: hasVideo ? Number(videoSeconds) || 0 : 0,
    durationSelectedBy,
    durationControlType,
    fired: false,
  };
}

export function isDue(reminder, now = Date.now()) {
  return reminder.status === 'active' && reminder.dueAt <= now;
}

export function activeReminders(reminders) {
  return reminders
    .filter((r) => r.status === 'active')
    .sort((a, b) => a.dueAt - b.dueAt);
}

export function historyReminders(reminders) {
  return reminders
    .filter((r) => r.status === 'done')
    .sort((a, b) => (b.completedAt || 0) - (a.completedAt || 0));
}

export function nextDueReminder(reminders, now = Date.now()) {
  return activeReminders(reminders).find((r) => !r.fired && r.dueAt <= now) || null;
}

export function markDone(reminder, now = Date.now()) {
  return { ...reminder, status: 'done', completedAt: now, fired: true };
}

export function snoozeReminder(reminder, now = Date.now(), minutes = SNOOZE_MINUTES) {
  return { ...reminder, dueAt: now + minutes * 60000, fired: false, snoozedCount: (reminder.snoozedCount || 0) + 1 };
}

export function timeRemaining(reminder, now = Date.now()) {
  return Math.max(0, reminder.dueAt - now);
}

/** Short remaining-time text in the current language (Western numerals). */
export function formatRemaining(reminder, now, lang) {
  const ms = timeRemaining(reminder, now);
  const mins = Math.ceil(ms / 60000);
  const value = formatDuration(Math.max(5, Math.round(mins / 5) * 5), lang);
  return { expired: ms <= 0, minutes: mins, value };
}

/** Format a time like 14:05 in the requested language, always with Western digits. */
export function formatClock(timestamp, lang) {
  try {
    // "-u-nu-latn" forces 0-9 instead of Arabic-Indic digits.
    const locale = lang === 'ar' ? 'ar-SA-u-nu-latn' : 'en-US-u-nu-latn';
    return toWesternDigits(new Intl.DateTimeFormat(locale, {
      hour: '2-digit', minute: '2-digit',
    }).format(new Date(timestamp)));
  } catch {
    return new Date(timestamp).toISOString().slice(11, 16);
  }
}
