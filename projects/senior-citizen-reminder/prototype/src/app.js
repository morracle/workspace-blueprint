// Nseet (نسيت) — main app controller for the browser prototype.

import { t, dirFor } from './i18n.js';
import {
  clampMinutes, formatDuration, formatDurationIn, knobLabel, angleForMinutes,
  nextMinutes, MIN_MINUTES, MAX_MINUTES,
} from './knob.js';
import { extractTaskAndDuration } from './voice.js';
import {
  createReminder, activeReminders, historyReminders, nextDueReminder,
  markDone, snoozeReminder, formatClock, isValidTask,
} from './reminders.js';
import {
  STORAGE_KEYS, normalizeSettings, updateSetting, effectiveMinutes,
  DEFAULT_DURATION_OPTIONS, TEXT_SIZE_PX,
} from './settings.js';
import { putVideo, getVideo, deleteVideo, clearVideos } from './videoStore.js';
import { $, setHidden, el, readJson, writeJson } from './dom.js';
import { vibrate, speak, stopSpeaking, unlockAudio, playFeedback } from './audio.js';
import { createVoiceInput } from './voiceInput.js';
import { CameraRecorder } from './camera.js';
import { bindKnob } from './knobControl.js';

// ---------------------------------------------------------------- elements

const html = document.documentElement;
const screenHome = $('screen-home');
const screenSettings = $('screen-settings');
const taskInput = $('task-input');
const hint = $('composer-hint');
const btnMic = $('btn-mic');
const micLabel = $('mic-label');
const btnCamera = $('btn-camera');
const videoChip = $('video-chip');
const videoChipText = $('video-chip-text');
const btnRemoveVideo = $('btn-remove-video');

const durationSection = $('duration-section');
const durationControls = $('duration-controls');
const knobWrap = $('knob-wrap');
const knob = $('knob');
const knobMarker = knob.querySelector('.knob-marker');
const knobValue = $('knob-value');
const knobUnit = $('knob-unit');
const steppers = $('steppers');
const btnLess = $('btn-less');
const btnMore = $('btn-more');
const durationFull = $('duration-full');
const numberWrap = $('number-wrap');
const durationInput = $('duration-input');
const durationNumberFull = $('duration-number-full');
const durationOff = $('duration-off');

const btnSave = $('btn-save');
const activeList = $('active-list');
const historyList = $('history-list');
const activeEmpty = $('active-empty');
const historyEmpty = $('history-empty');

const settingsBody = $('settings-body');
const welcome = $('welcome');

const alarm = $('alarm');
const alarmDue = $('alarm-due');
const alarmTask = $('alarm-task');
const alarmVideo = $('alarm-video');
const alarmDone = $('alarm-done');
const alarmSnooze = $('alarm-snooze');

const cameraModal = $('camera-modal');
const cameraPreview = $('camera-preview');
const cameraCount = $('camera-count');
const cameraPitch = $('camera-pitch');
const cameraStatus = $('camera-status');
const cameraRecord = $('camera-record');
const cameraUse = $('camera-use');
const cameraRetake = $('camera-retake');
const cameraCancel = $('camera-cancel');

const videoModal = $('video-modal');
const videoPlayer = $('video-player');
const videoStatus = $('video-status');
const videoClose = $('video-close');
const toast = $('toast');

// ---------------------------------------------------------------- state

let settings = normalizeSettings(readJson(localStorage, STORAGE_KEYS.settings, null));
let reminders = loadReminders();
let knobMinutes = clampMinutes(settings.defaultDuration);
let pendingVideo = null; // { blob, seconds }
let inputSource = 'manual'; // manual | voice
let listening = false;
let currentScreen = 'home';
let activeAlarmId = null;
let recorder = null;
let videoUrl = null;
let toastTimer = null;

function loadReminders() {
  const raw = readJson(localStorage, STORAGE_KEYS.reminders, []);
  if (!Array.isArray(raw)) return [];
  return raw.filter((r) => r && typeof r.id === 'string' && typeof r.task === 'string' && Number.isFinite(r.dueAt));
}

function saveSettings() {
  writeJson(localStorage, STORAGE_KEYS.settings, settings);
}

function saveReminders() {
  writeJson(localStorage, STORAGE_KEYS.reminders, reminders);
}

// ---------------------------------------------------------------- helpers

// Numerals are always Western digits, in both languages.
function num(value) {
  return String(value);
}

function setHint(text, kind = '') {
  hint.className = `hint${kind ? ` ${kind}` : ''}`;
  hint.textContent = text;
}

function showToast(text) {
  toast.textContent = text;
  setHidden(toast, false);
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => setHidden(toast, true), 3000);
}

function readAloud(text) {
  if (settings.readAloud && text) speak(text, settings.lang);
}

// ---------------------------------------------------------------- look & language

function applyLook() {
  html.lang = settings.lang;
  html.dir = dirFor(settings.lang);
  html.dataset.mode = settings.mode === 'light' ? 'light' : 'dark';
  html.dataset.contrast = settings.highContrast ? 'high' : 'normal';
  html.dataset.font = settings.clearFont ? 'clear' : 'default';
  html.dataset.spacing = settings.moreSpacing ? 'more' : 'normal';
  html.dataset.buttons = settings.biggerButtons ? 'big' : 'normal';
  html.dataset.motion = settings.reduceMotion ? 'reduce' : 'normal';
  html.style.setProperty('--font-size', `${TEXT_SIZE_PX[settings.textSize] || 18}px`);
  document.title = settings.lang === 'ar' ? 'نسيت · Nseet' : 'Nseet · نسيت';

  for (const node of document.querySelectorAll('[data-i18n]')) {
    node.textContent = t(settings.lang, node.dataset.i18n);
  }
  for (const node of document.querySelectorAll('[data-i18n-placeholder]')) {
    node.placeholder = t(settings.lang, node.dataset.i18nPlaceholder);
  }
}

// ---------------------------------------------------------------- duration & knob

function setKnobMinutes(minutes, { keepInput = false } = {}) {
  knobMinutes = clampMinutes(minutes);
  renderDuration();
  if (!keepInput && document.activeElement !== durationInput) {
    durationInput.value = String(knobMinutes);
  }
  if (document.activeElement === durationInput && !keepInput) {
    durationInput.value = String(knobMinutes);
  }
}

function renderDuration() {
  const lang = settings.lang;
  const control = settings.durationControl;
  const enabled = settings.knobEnabled;
  const shown = effectiveMinutes(settings, knobMinutes);

  setHidden(durationControls, !enabled);
  setHidden(durationOff, enabled);

  if (!enabled) {
    durationOff.textContent = t(lang, 'composer.knobOff', {
      value: formatDuration(settings.defaultDuration, lang),
    });
    return;
  }

  const showKnob = control === 'rotary' || control === 'both';
  const showSteppers = control === 'steppers' || control === 'both';
  const showNumber = control === 'number';

  setHidden(knobWrap, showNumber);
  setHidden(knob, !showKnob);
  setHidden(steppers, !showSteppers);
  setHidden(numberWrap, !showNumber);

  const label = knobLabel(shown, lang);
  const full = formatDuration(shown, lang);
  knobValue.textContent = label.main;
  knobUnit.textContent = label.unit;
  durationFull.textContent = full;

  knobMarker.style.transform = `rotate(${angleForMinutes(shown)}deg)`;
  const sweep = ((shown - MIN_MINUTES) / (MAX_MINUTES - MIN_MINUTES)) * 270;
  knob.style.setProperty('--sweep', `${sweep}deg`);
  knob.setAttribute('aria-valuenow', String(shown));
  knob.setAttribute('aria-valuemin', String(MIN_MINUTES));
  knob.setAttribute('aria-valuemax', String(MAX_MINUTES));
  knob.setAttribute('aria-valuetext', full);
  knob.setAttribute('aria-label', t(lang, 'composer.knobAria', { value: full }));

  btnLess.disabled = shown <= MIN_MINUTES;
  btnMore.disabled = shown >= MAX_MINUTES;

  if (showNumber) {
    if (document.activeElement !== durationInput) durationInput.value = String(shown);
    durationInput.setAttribute('aria-valuetext', full);
    durationNumberFull.textContent = full;
  }
}

bindKnob(knob, {
  getMinutes: () => effectiveMinutes(settings, knobMinutes),
  setMinutes: (minutes) => setKnobMinutes(minutes),
  canDrag: () => settings.knobEnabled && (settings.durationControl === 'rotary' || settings.durationControl === 'both'),
});

btnLess.addEventListener('click', () => setKnobMinutes(nextMinutes(effectiveMinutes(settings, knobMinutes), -1)));
btnMore.addEventListener('click', () => setKnobMinutes(nextMinutes(effectiveMinutes(settings, knobMinutes), 1)));

durationInput.addEventListener('input', () => {
  const value = Number(durationInput.value);
  if (!Number.isFinite(value) || durationInput.value === '') return;
  knobMinutes = clampMinutes(value);
  renderDurationKeepInput();
});
durationInput.addEventListener('change', () => {
  const value = durationInput.value === '' ? knobMinutes : Number(durationInput.value);
  knobMinutes = clampMinutes(value);
  durationInput.value = String(knobMinutes);
  renderDuration();
});

function renderDurationKeepInput() {
  const previous = durationInput.value;
  renderDuration();
  durationInput.value = previous;
  durationNumberFull.textContent = formatDuration(knobMinutes, settings.lang);
}

// ---------------------------------------------------------------- reminders list

function actionButton(action, label, className) {
  return el('button', {
    className,
    text: label,
    attrs: { type: 'button', 'data-action': action },
  });
}

function reminderCard(reminder, { history = false, now = Date.now() } = {}) {
  const lang = settings.lang;
  const li = el('li', { className: `reminder-card${history ? ' done' : ''}` });
  li.dataset.id = reminder.id;

  const top = el('div', { className: 'reminder-top' });
  top.append(el('span', { className: 'reminder-task', text: reminder.task }));

  const badge = el('span', { className: 'badge' });
  if (history) {
    badge.classList.add('done');
    badge.textContent = `${t(lang, 'list.completed')} · ${formatClock(reminder.completedAt || reminder.dueAt, lang)}`;
  } else {
    const remainingMs = Math.max(0, reminder.dueAt - now);
    if (remainingMs <= 0) {
      badge.classList.add('due');
      badge.textContent = t(lang, 'list.dueNow');
      li.classList.add('due');
    } else if (remainingMs < 60000) {
      badge.textContent = t(lang, 'list.lessThanMinute');
      li.classList.add('due');
    } else {
      const mins = Math.max(5, Math.round(Math.ceil(remainingMs / 60000) / 5) * 5);
      badge.textContent = t(lang, 'list.remaining', {
        value: formatDurationIn(mins, lang),
      });
    }
  }
  top.append(badge);
  li.append(top);

  const meta = el('div', { className: 'reminder-meta' });
  meta.append(el('span', { className: 'meta-pill', text: formatDuration(reminder.minutes, lang) }));
  if (history) {
    meta.append(el('span', { className: 'meta-pill', text: t(lang, 'list.completed') }));
  } else {
    meta.append(el('span', { className: 'meta-pill', text: formatClock(reminder.dueAt, lang) }));
  }
  meta.append(el('span', { className: 'meta-pill', text: reminder.hasVideo ? t(lang, 'list.hasVideo') : t(lang, 'list.noVideo') }));
  li.append(meta);

  const actions = el('div', { className: 'reminder-actions' });
  if (reminder.hasVideo) actions.append(actionButton('watch', t(lang, 'btn.watchVideo'), 'btn'));
  if (!history) actions.append(actionButton('done', t(lang, 'btn.done'), 'btn primary'));
  actions.append(actionButton('delete', t(lang, 'btn.delete'), 'btn danger-outline'));
  li.append(actions);
  return li;
}

function renderReminders() {
  const now = Date.now();
  const activeElement = document.activeElement;
  let focusInfo = null;
  if (activeElement && activeElement.dataset && activeElement.dataset.action) {
    const card = activeElement.closest('.reminder-card');
    if (card) focusInfo = { id: card.dataset.id, action: activeElement.dataset.action };
  }

  const active = activeReminders(reminders);
  const history = historyReminders(reminders);
  activeList.replaceChildren(...active.map((r) => reminderCard(r, { now })));
  historyList.replaceChildren(...history.map((r) => reminderCard(r, { history: true, now })));
  setHidden(activeEmpty, active.length > 0);
  setHidden(historyEmpty, history.length > 0);

  if (focusInfo) {
    const target = document.querySelector(
      `button[data-action="${focusInfo.action}"]`,
    );
    // Only restore when the same card still exists.
    const card = target && target.closest('.reminder-card');
    if (target && card && card.dataset.id === focusInfo.id) target.focus();
  }
}

function handleReminderAction(action, id) {
  const reminder = reminders.find((r) => r.id === id);
  if (!reminder) return;
  const lang = settings.lang;
  if (action === 'watch') {
    openVideo(id);
    return;
  }
  if (action === 'done') {
    reminders = reminders.map((r) => (r.id === id ? markDone(r) : r));
    saveReminders();
    showToast(t(lang, 'toast.reminderDone', { task: reminder.task }));
    renderReminders();
    return;
  }
  if (action === 'delete') {
    reminders = reminders.filter((r) => r.id !== id);
    saveReminders();
    deleteVideo(id).catch(() => {});
    if (activeAlarmId === id) hideAlarm();
    showToast(t(lang, 'toast.reminderDeleted'));
    renderReminders();
  }
}

function onListClick(event) {
  const button = event.target.closest('button[data-action]');
  if (!button) return;
  const card = button.closest('.reminder-card');
  if (!card) return;
  handleReminderAction(button.dataset.action, card.dataset.id);
}
activeList.addEventListener('click', onListClick);
historyList.addEventListener('click', onListClick);

// ---------------------------------------------------------------- alarm

function showAlarm(reminder) {
  activeAlarmId = reminder.id;
  const lang = settings.lang;
  alarmDue.textContent = t(lang, 'alarm.due', {
    value: formatDurationIn(reminder.minutes, lang),
  });
  alarmTask.textContent = reminder.task;
  alarmTask.dir = 'auto';
  setHidden(alarmVideo, !reminder.hasVideo);
  setHidden(alarm, false);
  alarmDone.focus();

  const spoken = t(lang, 'alarm.spoken', { task: reminder.task });
  playFeedback(settings.feedbackMode, { spokenText: spoken, lang });
  if (settings.feedbackMode === 'both_video' && reminder.hasVideo) {
    openVideo(reminder.id);
  }
}

function hideAlarm() {
  setHidden(alarm, true);
  activeAlarmId = null;
  stopSpeaking();
}

alarmDone.addEventListener('click', () => {
  if (!activeAlarmId) { hideAlarm(); return; }
  const id = activeAlarmId;
  const reminder = reminders.find((r) => r.id === id);
  reminders = reminders.map((r) => (r.id === id ? markDone(r) : r));
  saveReminders();
  hideAlarm();
  if (reminder) showToast(t(settings.lang, 'toast.reminderDone', { task: reminder.task }));
  renderReminders();
});

alarmSnooze.addEventListener('click', () => {
  if (!activeAlarmId) { hideAlarm(); return; }
  const id = activeAlarmId;
  reminders = reminders.map((r) => (r.id === id ? snoozeReminder(r) : r));
  saveReminders();
  hideAlarm();
  showToast(t(settings.lang, 'toast.reminderSnoozed'));
  renderReminders();
});

alarmVideo.addEventListener('click', () => {
  if (activeAlarmId) openVideo(activeAlarmId);
});

// ---------------------------------------------------------------- video playback

async function openVideo(id) {
  const reminder = reminders.find((r) => r.id === id);
  if (!reminder || !reminder.hasVideo) return;
  const lang = settings.lang;
  videoPlayer.pause?.();
  videoPlayer.removeAttribute('src');
  videoPlayer.load?.();
  if (videoUrl) { URL.revokeObjectURL(videoUrl); videoUrl = null; }
  setHidden(videoPlayer, false);
  setHidden(videoStatus, true);
  setHidden(videoModal, false);

  let blob = null;
  try { blob = await getVideo(id); } catch { blob = null; }
  if (!blob) {
    setHidden(videoPlayer, true);
    setHidden(videoStatus, false);
    videoStatus.className = 'hint error';
    videoStatus.textContent = t(lang, 'video.missing');
    videoClose.focus();
    return;
  }
  videoUrl = URL.createObjectURL(blob);
  videoPlayer.src = videoUrl;
  videoPlayer.muted = false;
  videoPlayer.controls = true;
  videoPlayer.playsInline = true;
  try {
    await videoPlayer.play();
  } catch {
    videoPlayer.muted = true;
    videoPlayer.play().catch(() => {});
  }
  videoClose.focus();
}

function closeVideo() {
  videoPlayer.pause?.();
  if (videoUrl) { URL.revokeObjectURL(videoUrl); videoUrl = null; }
  videoPlayer.removeAttribute('src');
  videoPlayer.load?.();
  setHidden(videoModal, true);
  if (activeAlarmId) alarmDone.focus();
}

videoClose.addEventListener('click', closeVideo);

// ---------------------------------------------------------------- camera recorder

function formatSeconds(value) {
  return num(Math.max(1, Math.round(value)));
}

async function openCamera() {
  if (!settings.videoEnabled) return;
  unlockAudio();
  const lang = settings.lang;
  if (recorder) recorder.close(cameraPreview);
  recorder = new CameraRecorder();
  recorder.onRecordingFinished = (blob, seconds) => {
    cameraRecord.textContent = t(lang, 'camera.record');
    cameraRecord.disabled = false;
    cameraPitch.textContent = t(lang, 'composer.videoAttachedHint');
    setHidden(cameraRecord, true);
    setHidden(cameraCount, true);
    setHidden(cameraUse, false);
    setHidden(cameraRetake, false);
    cameraStatus.className = 'hint ok';
    cameraStatus.textContent = t(lang, 'camera.recorded', { seconds: formatSeconds(seconds) });
    recorder.attachBlob(cameraPreview, blob);
  };

  setHidden(cameraModal, false);
  setHidden(cameraUse, true);
  setHidden(cameraRetake, true);
  setHidden(cameraCount, true);
  setHidden(cameraRecord, false);
  cameraRecord.disabled = true;
  cameraRecord.textContent = t(lang, 'camera.record');
  cameraStatus.className = 'hint';
  cameraStatus.textContent = t(lang, 'composer.cameraStarting');
  cameraPitch.textContent = t(lang, 'composer.cameraHint');

  try {
    await recorder.open(cameraPreview, { maxSeconds: 10 });
    cameraRecord.disabled = false;
    cameraStatus.textContent = t(lang, 'camera.ready');
  } catch (error) {
    const kind = error && error.kind ? error.kind : 'error';
    const key = kind === 'unsupported' ? 'composer.cameraUnsupported'
      : kind === 'denied' ? 'composer.cameraDenied'
        : 'composer.cameraError';
    cameraStatus.className = 'hint error';
    cameraStatus.textContent = t(lang, key);
    cameraRecord.disabled = true;
  }
}

function closeCamera() {
  if (recorder) recorder.close(cameraPreview);
  recorder = null;
  setHidden(cameraModal, true);
}

cameraRecord.addEventListener('click', () => {
  if (!recorder) return;
  const lang = settings.lang;
  if (recorder.recording) {
    recorder.stopRecording();
    return;
  }
  setHidden(cameraUse, true);
  setHidden(cameraRetake, true);
  cameraStatus.className = 'hint';
  cameraStatus.textContent = '';
  const started = recorder.startRecording({
    onTick: (left) => {
      const seconds = Math.max(0, Math.ceil(left));
      cameraCount.textContent = num(seconds);
      setHidden(cameraCount, false);
      cameraStatus.textContent = t(lang, 'camera.recording', { seconds: num(seconds) });
    },
  });
  if (!started) {
    cameraStatus.className = 'hint error';
    cameraStatus.textContent = t(lang, 'composer.cameraError');
    return;
  }
  cameraRecord.textContent = t(lang, 'camera.stop');
  setHidden(cameraCount, false);
  cameraCount.textContent = num(10);
  cameraStatus.textContent = t(lang, 'camera.recording', { seconds: num(10) });
});

cameraUse.addEventListener('click', () => {
  if (!recorder || !recorder.lastBlob) return;
  pendingVideo = {
    blob: recorder.lastBlob,
    seconds: Math.max(1, Math.round(recorder.lastSeconds)),
  };
  closeCamera();
  renderVideoChip();
  setHint('');
});

cameraRetake.addEventListener('click', () => {
  if (!recorder) return;
  const lang = settings.lang;
  recorder.resumeLive(cameraPreview);
  setHidden(cameraUse, true);
  setHidden(cameraRetake, true);
  setHidden(cameraRecord, false);
  cameraRecord.disabled = false;
  cameraRecord.textContent = t(lang, 'camera.record');
  setHidden(cameraCount, true);
  cameraPitch.textContent = t(lang, 'composer.cameraHint');
  cameraStatus.className = 'hint';
  cameraStatus.textContent = t(lang, 'camera.ready');
});

cameraCancel.addEventListener('click', closeCamera);
btnCamera.addEventListener('click', openCamera);

function renderVideoChip() {
  if (!pendingVideo) {
    setHidden(videoChip, true);
    return;
  }
  videoChipText.textContent = t(settings.lang, 'composer.videoAttached', {
    seconds: num(pendingVideo.seconds),
  });
  setHidden(videoChip, false);
}

btnRemoveVideo.addEventListener('click', () => {
  pendingVideo = null;
  renderVideoChip();
});

// ---------------------------------------------------------------- voice input

const voice = createVoiceInput({
  onInterim(text) {
    if (!listening) return;
    taskInput.value = text;
    setHint(t(settings.lang, 'composer.listening'));
  },
  onResult(text) {
    const lang = settings.lang;
    const parsed = extractTaskAndDuration(text);
    taskInput.value = parsed.task;
    inputSource = 'voice';
    if (parsed.minutes && settings.knobEnabled) {
      setKnobMinutes(parsed.minutes);
      setHint(t(lang, 'composer.durationFromSpeech', {
        value: formatDuration(parsed.minutes, lang),
      }), 'ok');
    } else {
      setHint('');
    }
  },
  onError(kind) {
    const lang = settings.lang;
    const key = kind === 'unsupported' ? 'composer.voiceUnsupported'
      : kind === 'denied' ? 'composer.voiceDenied'
        : 'composer.voiceError';
    setHint(t(lang, key), 'error');
    listening = false;
    updateMicUi();
  },
  onEnd() {
    listening = false;
    updateMicUi();
  },
});

function updateMicUi() {
  btnMic.setAttribute('aria-pressed', String(listening));
  micLabel.textContent = t(settings.lang, listening ? 'btn.micStop' : 'btn.mic');
}

btnMic.addEventListener('click', () => {
  if (!settings.voiceEnabled) return;
  unlockAudio();
  stopSpeaking();
  if (listening) {
    voice.stop();
    return;
  }
  listening = true;
  updateMicUi();
  setHint(t(settings.lang, 'composer.listening'));
  const started = voice.start(settings.lang);
  if (!started) {
    listening = false;
    updateMicUi();
  }
});

// ---------------------------------------------------------------- composer

taskInput.addEventListener('input', () => {
  inputSource = 'manual';
  if (hint.classList.contains('error')) setHint('');
});

async function saveReminder() {
  unlockAudio();
  const lang = settings.lang;
  const task = taskInput.value.trim();
  if (!isValidTask(task)) {
    setHint(t(lang, 'composer.taskRequired'), 'error');
    taskInput.focus();
    return;
  }
  const minutes = effectiveMinutes(settings, knobMinutes);
  const video = pendingVideo;
  const reminder = createReminder({
    task,
    minutes,
    language: lang,
    recordedBy: video ? 'camera' : inputSource,
    hasVideo: Boolean(video),
    videoSeconds: video ? video.seconds : 0,
    durationSelectedBy: settings.knobEnabled ? 'user' : 'default',
    durationControlType: settings.knobEnabled ? settings.durationControl : 'off',
  });

  let savedVideo = false;
  if (video) {
    try {
      await putVideo(reminder.id, video.blob);
      savedVideo = true;
    } catch {
      savedVideo = false;
    }
  }
  reminder.hasVideo = savedVideo;
  if (!savedVideo) reminder.videoSeconds = 0;

  reminders = [...reminders, reminder];
  saveReminders();

  taskInput.value = '';
  pendingVideo = null;
  inputSource = 'manual';
  renderVideoChip();
  setHint(t(lang, 'composer.savedToast', { task: reminder.task }), 'ok');
  showToast(t(lang, 'composer.savedToast', { task: reminder.task }));
  renderReminders();
}

btnSave.addEventListener('click', saveReminder);

taskInput.addEventListener('keydown', (event) => {
  if (event.key === 'Enter') {
    event.preventDefault();
    saveReminder();
  }
});

// ---------------------------------------------------------------- settings screen

const TOGGLES = [
  ['highContrast', 'settings.highContrast', 'settings.highContrastHint'],
  ['clearFont', 'settings.clearFont', 'settings.clearFontHint'],
  ['moreSpacing', 'settings.moreSpacing', 'settings.moreSpacingHint'],
  ['biggerButtons', 'settings.biggerButtons', 'settings.biggerButtonsHint'],
  ['reduceMotion', 'settings.reduceMotion', 'settings.reduceMotionHint'],
  ['vibrateOnTap', 'settings.vibrateOnTap', 'settings.vibrateOnTapHint'],
  ['readAloud', 'settings.readAloud', 'settings.readAloudHint'],
].map(([key, labelKey, hintKey]) => ({ type: 'toggle', key, labelKey, hintKey }));

const SETTINGS_GROUPS = [
  {
    id: 'general',
    titleKey: 'settings.group.general',
    rows: [
      { type: 'choice', key: 'lang', labelKey: 'settings.language', labelPrefix: 'language', options: ['ar', 'en'] },
      { type: 'choice', key: 'mode', labelKey: 'settings.mode', options: ['dark', 'light'] },
    ],
  },
  {
    id: 'accessibility',
    titleKey: 'settings.group.accessibility',
    rows: [
      { type: 'choice', key: 'textSize', labelKey: 'settings.textSize', options: ['small', 'medium', 'large', 'xlarge'] },
      ...TOGGLES,
    ],
  },
  {
    id: 'input',
    titleKey: 'settings.group.input',
    rows: [
      { type: 'toggle', key: 'voiceEnabled', labelKey: 'settings.voiceEnabled', hintKey: 'settings.voiceEnabledHint' },
      { type: 'toggle', key: 'videoEnabled', labelKey: 'settings.videoEnabled', hintKey: 'settings.videoEnabledHint' },
      { type: 'toggle', key: 'knobEnabled', labelKey: 'settings.knobEnabled', hintKey: 'settings.knobEnabledHint' },
      { type: 'choice', key: 'durationControl', labelKey: 'settings.durationControl', options: ['rotary', 'steppers', 'both', 'number'] },
      { type: 'choice', key: 'defaultDuration', labelKey: 'settings.defaultDuration', hintKey: 'settings.defaultDurationHint', options: DEFAULT_DURATION_OPTIONS, numeric: true },
    ],
  },
  {
    id: 'feedback',
    titleKey: 'settings.group.feedback',
    rows: [
      { type: 'choice', key: 'feedbackMode', labelKey: 'settings.feedbackMode', options: ['chime_vibrate', 'spoken', 'both_video', 'chime_only'] },
    ],
  },
  {
    id: 'privacy',
    titleKey: 'settings.group.privacy',
    rows: [{ type: 'privacy' }],
  },
];

function buildSettings() {
  const lang = settings.lang;
  const frag = document.createDocumentFragment();

  for (const group of SETTINGS_GROUPS) {
    const section = el('section', { className: 'settings-group' });
    section.append(el('h2', { className: 'section-label', text: t(lang, group.titleKey) }));

    for (const row of group.rows) {
      if (row.type === 'toggle') {
        const wrap = el('div', { className: 'setting-row' });
        const text = el('div', { className: 'setting-text' });
        text.append(el('span', { className: 'setting-title', text: t(lang, row.labelKey) }));
        text.append(el('span', { className: 'setting-hint', text: t(lang, row.hintKey) }));
        const sw = el('button', {
          className: 'switch',
          attrs: {
            type: 'button', role: 'switch',
            'aria-checked': String(Boolean(settings[row.key])),
            'aria-label': `${t(lang, row.labelKey)}: ${t(lang, settings[row.key] ? 'settings.on' : 'settings.off')}`,
            'data-setting': row.key,
          },
        });
        wrap.append(text, sw);
        section.append(wrap);
      } else if (row.type === 'choice') {
        const wrap = el('div', { className: 'setting-row column' });
        const text = el('div', { className: 'setting-text' });
        text.append(el('span', { className: 'setting-title', text: t(lang, row.labelKey) }));
        if (row.hintKey) text.append(el('span', { className: 'setting-hint', text: t(lang, row.hintKey) }));
        wrap.append(text);

        const choices = el('div', { className: 'choice-row', attrs: { role: 'group', 'aria-label': t(lang, row.labelKey) } });
        for (const option of row.options) {
          const value = row.numeric ? Number(option) : option;
          const selected = row.numeric ? Number(settings[row.key]) === value : settings[row.key] === value;
          const label = row.numeric
            ? formatDurationIn(value, lang)
            : t(lang, `settings.${row.labelPrefix || row.key}.${value}`);
          choices.append(el('button', {
            className: 'choice-btn',
            text: label,
            attrs: {
              type: 'button',
              'aria-pressed': String(selected),
              'data-setting': row.key,
              'data-value': String(value),
            },
          }));
        }
        wrap.append(choices);
        section.append(wrap);
      } else if (row.type === 'privacy') {
        const wrap = el('div', { className: 'setting-row column' });
        wrap.append(el('p', { className: 'setting-hint', text: t(lang, 'settings.privacyNote') }));
        const del = el('button', {
          className: 'btn danger-outline',
          text: t(lang, 'settings.deleteAll'),
          attrs: { type: 'button', 'data-action': 'delete-all' },
        });
        wrap.append(del);
        section.append(wrap);
      }
    }
    frag.append(section);
  }
  settingsBody.replaceChildren(frag);
}

function deleteAllData() {
  const lang = settings.lang;
  let confirmed = false;
  try {
    confirmed = window.confirm(t(lang, 'settings.deleteAllConfirm'));
  } catch {
    confirmed = false;
  }
  if (!confirmed) return;
  reminders = [];
  saveReminders();
  clearVideos().catch(() => {});
  hideAlarm();
  renderReminders();
  showToast(t(lang, 'settings.deletedToast'));
}

settingsBody.addEventListener('click', (event) => {
  const button = event.target.closest('button');
  if (!button) return;
  if (button.dataset.action === 'delete-all') {
    deleteAllData();
    return;
  }
  const key = button.dataset.setting;
  if (!key) return;

  let value;
  let focusSelector = `button[data-setting="${key}"]`;
  if (button.dataset.value != null) {
    value = button.dataset.value;
    focusSelector += `[data-value="${button.dataset.value}"]`;
  } else {
    value = !settings[key];
  }

  settings = updateSetting(settings, key, value);
  saveSettings();
  if (key === 'lang' && listening) {
    listening = false;
    voice.abort();
  }
  applyLook();
  renderAll();
  const target = settingsBody.querySelector(focusSelector);
  if (target) target.focus();
});

// ---------------------------------------------------------------- navigation

function showSettings() {
  currentScreen = 'settings';
  setHidden(screenHome, true);
  setHidden(screenSettings, false);
  window.scrollTo(0, 0);
  readAloud(t(settings.lang, 'settings.title'));
}

function showHome() {
  currentScreen = 'home';
  setHidden(screenSettings, true);
  setHidden(screenHome, false);
  window.scrollTo(0, 0);
  renderReminders();
}

$('btn-settings').addEventListener('click', showSettings);
$('btn-back').addEventListener('click', showHome);

// ---------------------------------------------------------------- welcome

function chooseLanguage(lang) {
  settings = updateSetting(settings, 'lang', lang);
  saveSettings();
  writeJson(localStorage, STORAGE_KEYS.welcomeSeen, true);
  setHidden(welcome, true);
  applyLook();
  renderAll();
  taskInput.focus();
}

$('btn-lang-ar').addEventListener('click', () => chooseLanguage('ar'));
$('btn-lang-en').addEventListener('click', () => chooseLanguage('en'));

// ---------------------------------------------------------------- global gestures

document.addEventListener('click', (event) => {
  if (!settings.vibrateOnTap) return;
  if (event.target.closest('button')) vibrate(15);
}, { passive: true });

document.addEventListener('pointerdown', unlockAudio, { passive: true, once: true });

// ---------------------------------------------------------------- render + tick

function renderAll() {
  updateMicUi();
  renderDuration();
  renderVideoChip();
  renderReminders();
  buildSettings();
}

function tick() {
  if (currentScreen === 'home' && document.activeElement !== taskInput) renderReminders();
  if (!activeAlarmId) {
    const due = nextDueReminder(reminders, Date.now());
    if (due) showAlarm(due);
  }
}

function init() {
  applyLook();
  renderAll();
  updateMicUi();

  const seenWelcome = readJson(localStorage, STORAGE_KEYS.welcomeSeen, false);
  if (!seenWelcome) {
    setHidden(welcome, false);
  } else if (settings.readAloud) {
    speak(t(settings.lang, 'home.title'), settings.lang);
  }

  setInterval(tick, 1000);
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) tick();
  });
}

init();
