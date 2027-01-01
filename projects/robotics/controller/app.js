// MiP Controller — browser UI + Web Bluetooth transport.
// Protocol encoding/decoding lives in mip-protocol.js; the fake robot used by
// "Simulate" and the tests lives in mip-simulator.js.

import {
  CMD,
  GAME_MODES,
  HEAD_LED_MODES,
  RADAR_MODES,
  SERVICES,
  SOUNDS,
  SOUND_GROUPS,
  appModeCommand,
  batteryLevel,
  clampInt,
  describeCommand,
  describeNotification,
  disconnectAppCommand,
  driveDistanceCommand,
  driveVectorCommand,
  fallOverCommand,
  flashChestLedCommand,
  getChestLedCommand,
  getClapStatusCommand,
  getGameModeCommand,
  getHardwareCommand,
  getHeadLedCommand,
  getOdometerCommand,
  getRadarModeCommand,
  getStatusCommand,
  getUpCommand,
  getVersionCommand,
  getVolumeCommand,
  hex,
  parseNotification,
  playSoundCommand,
  resetOdometerCommand,
  setChestLedCommand,
  setClapEnabledCommand,
  setGameModeCommand,
  setHeadLedCommand,
  setRadarModeCommand,
  setVolumeCommand,
  sleepCommand,
  stopCommand,
  stopSoundCommand,
  toUint8Array,
  turnCommand,
} from "./mip-protocol.js";
import { MipSimulator } from "./mip-simulator.js";

const DRIVE_INTERVAL_MS = 50;   // 0x78 must be re-sent while a direction is held
const STATUS_POLL_MS = 30_000;  // protocol doc: at most one 0x79 status request per 30 s
const DEADZONE = 0.15;
const MAX_LOG_LINES = 400;
const MAX_PENDING_QUIET_WRITES = 3;
const FILE_LOG_FLUSH_MS = 180;
const FILE_LOG_MAX_BATCH = 100;

const KEY_VECTORS = Object.freeze({
  KeyW: [0, 1], ArrowUp: [0, 1],
  KeyS: [0, -1], ArrowDown: [0, -1],
  KeyA: [-1, 0], ArrowLeft: [-1, 0],
  KeyD: [1, 0], ArrowRight: [1, 0],
});

const SWATCHES = ["#00e5ff", "#38bdf8", "#30d158", "#ffd60a", "#ff9f0a", "#ff2d55", "#bf5af2", "#ffffff"];
const RADAR_VALUES = { off: 0, gesture: 2, radar: 4 };

// --- DOM helpers -------------------------------------------------------------

const $ = (id) => document.getElementById(id);

const headSelects = () => Array.from(document.querySelectorAll("#head-leds select"));

function setText(id, text) {
  const el = $(id);
  if (el) el.textContent = text;
}

const rgbToHex = (r, g, b) =>
  "#" + [r, g, b].map((v) => Math.max(0, Math.min(255, Number(v) || 0)).toString(16).padStart(2, "0")).join("");

function hexToRgb(value) {
  const match = /^#?([0-9a-f]{6})$/i.exec(String(value).trim());
  const n = match ? parseInt(match[1], 16) : 0;
  return { r: (n >> 16) & 0xff, g: (n >> 8) & 0xff, b: n & 0xff };
}

// --- State -------------------------------------------------------------------

let transport = null; // MipBleTransport | MipSimulator | null
let mode = null;      // "ble" | "sim" | null
let connecting = false;
let closing = false;
let pollTimer = null;
let writeChain = Promise.resolve();
let pendingQuietWrites = 0;
let toastTimer = null;

// File logging: the local server hands out a per-run token and appends lines
// to projects/robotics/mip-controller.log. If that is unavailable, the UI log
// still works and nothing breaks.
let fileLog = null; // { token, logFile } | null
let fileLogQueue = [];
let fileLogTimer = null;
let fileLogSending = false;

let driveTimer = null;
let lastDriveId = null; // hex of the last drive command the robot was sent
const keys = new Set();
let stick = { x: 0, y: 0 };
let stickPointer = null;

// --- Web Bluetooth transport -------------------------------------------------

const BLE_OPTIONAL_SERVICES = [SERVICES.write, SERVICES.notify];
// MiP advertises service FFF0 with a name like "WowWee-MiP-xxxxx". The command
// services (FFE5/FFE0) are not advertised, so they are requested as optional.
const BLE_FILTERS = [{ services: [0xfff0] }, { namePrefix: "MiP" }, { namePrefix: "MIP" }];

const TOO_FAR_HINT = /GATT|network|disconnected|not found|operation/i;

class MipBleTransport {
  constructor({ onNotification, onDisconnect }) {
    this.onNotification = onNotification;
    this.onDisconnect = onDisconnect;
    this.device = null;
    this.server = null;
    this.writeChar = null;
    this.notifyChar = null;
    this.connected = false;
    this.name = "MiP";
    this.onValueChanged = this.onValueChanged.bind(this);
    this.onGattDisconnected = this.onGattDisconnected.bind(this);
  }

  async connect({ acceptAll = false } = {}) {
    const options = acceptAll
      ? { acceptAllDevices: true, optionalServices: BLE_OPTIONAL_SERVICES }
      : { filters: BLE_FILTERS, optionalServices: BLE_OPTIONAL_SERVICES };

    const device = await navigator.bluetooth.requestDevice(options);
    this.device = device;
    this.name = device.name || "MiP";
    device.addEventListener("gattserverdisconnected", this.onGattDisconnected);

    try {
      this.server = await device.gatt.connect();
    } catch (err) {
      device.removeEventListener("gattserverdisconnected", this.onGattDisconnected);
      this.device = null;
      throw new Error(`Bluetooth connection to ${this.name} failed. Move MiP closer and make sure it is switched on. (${err.message || err})`);
    }

    try {
      const writeService = await this.server.getPrimaryService(SERVICES.write);
      this.writeChar = await writeService.getCharacteristic(SERVICES.writeCharacteristic);
      const notifyService = await this.server.getPrimaryService(SERVICES.notify);
      this.notifyChar = await notifyService.getCharacteristic(SERVICES.notifyCharacteristic);
    } catch (err) {
      this.teardownConnection();
      throw new Error(
        `${this.name} does not expose the MiP control services (0xFFE5 / 0xFFE0). ` +
        `Pick the WowWee-MiP-xxxx device, not a different nearby gadget. (${err.message || err})`
      );
    }

    try {
      this.notifyChar.addEventListener("characteristicvaluechanged", this.onValueChanged);
      await this.notifyChar.startNotifications();
    } catch (err) {
      this.teardownConnection();
      throw new Error(`Could not subscribe to ${this.name} notifications: ${err.message || err}`);
    }

    this.connected = true;
    return this.name;
  }

  onValueChanged(event) {
    const value = event.target.value;
    if (!value) return;
    this.onNotification(new Uint8Array(value.buffer.slice(value.byteOffset, value.byteOffset + value.byteLength)));
  }

  onGattDisconnected() {
    if (!this.connected) return;
    this.connected = false;
    this.onDisconnect(`${this.name} disconnected. If it keeps dropping, check the batteries.`);
  }

  async send(bytes) {
    if (!this.connected || !this.writeChar) throw new Error("Not connected to MiP.");
    const value = toUint8Array(bytes);
    if (this.writeChar.properties?.writeWithoutResponse && typeof this.writeChar.writeValueWithoutResponse === "function") {
      await this.writeChar.writeValueWithoutResponse(value);
    } else {
      await this.writeChar.writeValue(value);
    }
  }

  teardownConnection() {
    const { notifyChar, device } = this;
    this.notifyChar = null;
    this.writeChar = null;
    this.server = null;
    if (notifyChar) {
      notifyChar.removeEventListener("characteristicvaluechanged", this.onValueChanged);
      try { notifyChar.stopNotifications(); } catch { /* already gone */ }
    }
    if (device) {
      device.removeEventListener("gattserverdisconnected", this.onGattDisconnected);
      try { if (device.gatt?.connected) device.gatt.disconnect(); } catch { /* already gone */ }
    }
    this.device = null;
  }

  async disconnect() {
    this.connected = false;
    this.teardownConnection();
  }
}

// --- Log, toast, telemetry ---------------------------------------------------

function setLogFileNote(message) {
  const el = $("log-file-status");
  if (el) el.textContent = message;
}

function formatFileLogLine(kind, bytes, text) {
  const tag = kind.toUpperCase().padEnd(4, " ");
  const hexPart = bytes && bytes.length ? hex(bytes) : "";
  const textPart = text ? (hexPart ? `— ${text}` : text) : "";
  return `${new Date().toISOString()} ${tag}${hexPart ? " " + hexPart : ""}${textPart ? " " + textPart : ""}`.trimEnd();
}

function flushFileLog({ keepalive = false } = {}) {
  if (fileLogTimer) {
    clearTimeout(fileLogTimer);
    fileLogTimer = null;
  }
  if (!fileLog || fileLogSending || fileLogQueue.length === 0) return;
  const batch = fileLogQueue.splice(0, FILE_LOG_MAX_BATCH);
  const session = fileLog;
  fileLogSending = true;
  fetch("/api/log", {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-MiP-Log-Token": session.token },
    body: JSON.stringify({ lines: batch }),
    cache: "no-store",
    keepalive,
  }).then((res) => {
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
  }).catch(() => {
    if (fileLog === session) {
      fileLog = null;
      fileLogQueue = [];
      setLogFileNote("File logging stopped — is the controller server window still open?");
    }
  }).finally(() => {
    fileLogSending = false;
    if (fileLog && fileLogQueue.length > 0) flushFileLog();
  });
}

function queueFileLog(line) {
  if (!fileLog) return;
  fileLogQueue.push(line);
  if (fileLogQueue.length >= FILE_LOG_MAX_BATCH) {
    flushFileLog();
  } else if (!fileLogTimer && !fileLogSending) {
    fileLogTimer = setTimeout(flushFileLog, FILE_LOG_FLUSH_MS);
  }
}

async function initLogFile() {
  try {
    const res = await fetch("/api/session", { cache: "no-store" });
    const data = await res.json().catch(() => null);
    if (!res.ok || !data?.token || !data?.logFile) throw new Error(data?.error || `HTTP ${res.status}`);
    fileLog = { token: data.token, logFile: data.logFile };
    const pathEl = $("log-file-path");
    if (pathEl) pathEl.textContent = data.logFile;
    setLogFileNote("Clear only clears this view; the file keeps the history.");
    queueFileLog(`${new Date().toISOString()} ---- Controller page opened in browser ----`);
  } catch {
    fileLog = null;
    setLogFileNote("File logging is unavailable — open this page through the bundled local server.");
  }
}

function clearLog(markFile = false) {
  const log = $("log");
  const empty = document.createElement("div");
  empty.className = "log-empty";
  empty.textContent = "Nothing yet. Connect to MiP or start the simulator, then try a control.";
  log.replaceChildren(empty);
  if (markFile) {
    queueFileLog(`${new Date().toISOString()} ---- Browser log view cleared (file history kept) ----`);
  }
}

function logLine(kind, bytes, text) {
  const log = $("log");
  if (!log) return;
  const empty = log.querySelector(".log-empty");
  if (empty) empty.remove();

  const line = document.createElement("div");
  line.className = `log-line log-${kind}`;

  const time = document.createElement("span");
  time.className = "log-time";
  time.textContent = new Date().toLocaleTimeString([], { hour12: false });

  const tag = document.createElement("span");
  tag.className = "log-tag";
  tag.textContent = kind.toUpperCase();

  const body = document.createElement("span");
  body.className = "log-body";
  if (bytes && bytes.length) {
    const hexEl = document.createElement("span");
    hexEl.className = "log-hex";
    hexEl.textContent = hex(bytes);
    body.append(hexEl);
  }
  if (text) {
    const textEl = document.createElement("span");
    textEl.className = "log-text";
    textEl.textContent = text;
    body.append(textEl);
  }

  line.append(time, tag, body);
  log.append(line);
  while (log.children.length > MAX_LOG_LINES) log.firstElementChild.remove();
  log.scrollTop = log.scrollHeight;
  queueFileLog(formatFileLogLine(kind, bytes, text));
}

function notify(text, kind = "info") {
  const el = $("toast");
  if (!el) return;
  el.textContent = text;
  el.dataset.kind = kind;
  el.classList.add("show");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.remove("show"), kind === "error" ? 4600 : 2400);
}

function resetBatteryWidget() {
  const widget = $("battery-widget");
  if (!widget) return;
  widget.hidden = true;
  widget.dataset.level = "unknown";
  widget.removeAttribute("title");
  widget.setAttribute("aria-label", "Battery level unknown");
  $("battery-fill").style.width = "0%";
  setText("battery-percent", "—");
  setText("battery-volts", "");
}

function updateBatteryWidget(percent, volts) {
  const widget = $("battery-widget");
  if (!widget) return;
  const pct = clampInt(Math.round(percent), 0, 100, 0);
  const level = batteryLevel(pct);
  widget.hidden = false;
  widget.dataset.level = level;
  $("battery-fill").style.width = `${pct}%`;
  $("battery-percent").textContent = `${pct}%`;
  $("battery-volts").textContent = `${volts.toFixed(2)} V`;
  const label = `Battery ${pct} percent, ${volts.toFixed(2)} volts${level === "low" ? " — low battery" : ""}`;
  widget.setAttribute("aria-label", label);
  widget.title = label;
}

function resetTelemetry() {
  for (const id of ["stat-battery", "stat-posture", "stat-firmware", "stat-hardware", "stat-odometer", "stat-device"]) {
    setText(id, "—");
  }
  delete $("stat-battery").dataset.level;
  resetBatteryWidget();
  markRadar(null);
}

function applyParsed(parsed) {
  switch (parsed.type) {
    case "status": {
      setText("stat-battery", `${parsed.batteryVolts.toFixed(2)} V · ${parsed.batteryPercent}%`);
      $("stat-battery").dataset.level = batteryLevel(parsed.batteryPercent);
      updateBatteryWidget(parsed.batteryPercent, parsed.batteryVolts);
      setText("stat-posture", parsed.postureLabel);
      break;
    }
    case "version":
      setText("stat-firmware", parsed.label);
      break;
    case "hardware":
      setText("stat-hardware", `v${parsed.hardwareVersion} · voice v${parsed.voiceChipVersion}`);
      break;
    case "odometer":
      setText("stat-odometer", `${parsed.meters.toFixed(2)} m`);
      break;
    case "volume": {
      const level = clampInt(parsed.level, 0, 7, 0);
      $("volume").value = String(level);
      $("volume-value").textContent = `${level}/7`;
      break;
    }
    case "chestLed":
      $("chest-color").value = rgbToHex(parsed.red, parsed.green, parsed.blue);
      markSwatch();
      break;
    case "headLed":
      headSelects().forEach((select, i) => {
        if (parsed.leds[i] !== undefined) select.value = String(parsed.leds[i]);
      });
      break;
    case "gameMode": {
      const select = $("game-mode");
      if (Array.from(select.options).some((o) => o.value === String(parsed.mode))) select.value = String(parsed.mode);
      break;
    }
    case "radarMode":
      markRadar(parsed.mode);
      break;
    case "radar":
      notify(describeNotification(parsed));
      break;
    case "gesture":
      notify(describeNotification(parsed));
      break;
    case "shake":
      notify("MiP was shaken!");
      break;
    case "clap":
      notify(`Claps detected: ${parsed.count}`);
      break;
    default:
      // Everything is already in the log; no toast needed for the rest.
      break;
  }
}

function handleNotification(bytes) {
  const parsed = parseNotification(bytes);
  if (!parsed) return;
  logLine("rx", parsed.bytes, describeNotification(parsed));
  applyParsed(parsed);
}

// --- Sending -----------------------------------------------------------------

function sendCommand(bytes, { quiet = false } = {}) {
  const t = transport;
  if (!t) {
    notify("Connect MiP first, or click Simulate to try it offline.");
    return Promise.resolve(false);
  }
  const cmd = toUint8Array(bytes);

  // Held-drive ticks are disposable: if the radio is slow, drop a tick rather
  // than building a backlog of stale movement commands.
  if (quiet && pendingQuietWrites >= MAX_PENDING_QUIET_WRITES) return writeChain;

  const desc = describeCommand(cmd);
  if (!quiet) logLine("tx", cmd, desc);

  if (quiet) pendingQuietWrites += 1;
  writeChain = writeChain.then(async () => {
    try {
      if (transport !== t) return; // stale queue from an earlier connection
      try {
        await t.send(cmd);
      } catch (err) {
        const message = err?.message || String(err);
        logLine("err", null, `Send failed: ${message}`);
        if (!quiet || TOO_FAR_HINT.test(message)) notify(`Send failed: ${message}`, "error");
      }
    } finally {
      if (quiet) pendingQuietWrites = Math.max(0, pendingQuietWrites - 1);
    }
  });
  return writeChain;
}

// --- Connection lifecycle ----------------------------------------------------

function setStatus(kind, text) {
  const pill = $("status-pill");
  pill.classList.remove("pill-off", "pill-connecting", "pill-on");
  pill.classList.add(`pill-${kind}`);
  $("status-text").textContent = text;
}

function setConnectedUi(connected, name = "") {
  document.querySelector(".app").classList.toggle("is-connected", connected);
  $("btn-connect").hidden = connected;
  $("btn-show-all").hidden = connected;
  $("btn-simulate").hidden = connected;
  $("btn-disconnect").hidden = !connected;

  document.querySelectorAll("main.grid button, main.grid select, main.grid input").forEach((el) => {
    if (el.id === "btn-clear-log") return;
    el.disabled = !connected;
  });
  const joystick = $("joystick");
  joystick.classList.toggle("is-disabled", !connected);
  joystick.setAttribute("aria-disabled", String(!connected));

  resetTelemetry();
  if (connected) setText("stat-device", name);
}

function activate(t, kind, name) {
  transport = t;
  mode = kind;
  closing = false;
  lastDriveId = null;
  setConnectedUi(true, name);
  setStatus("on", kind === "sim" ? "Simulator" : `Connected · ${name}`);
  logLine("info", null, `Connected to ${name} (${kind === "sim" ? "simulator" : "Bluetooth LE"}).`);
  notify(`Connected to ${name}.`, "ok");

  // Put MiP in app mode first, then ask for its current state.
  sendCommand(appModeCommand());
  for (const cmd of [
    getStatusCommand(),
    getVersionCommand(),
    getHardwareCommand(),
    getVolumeCommand(),
    getOdometerCommand(),
    getChestLedCommand(),
    getHeadLedCommand(),
    getGameModeCommand(),
    getRadarModeCommand(),
    getClapStatusCommand(),
  ]) {
    sendCommand(cmd);
  }

  clearInterval(pollTimer);
  pollTimer = setInterval(() => {
    if (transport) sendCommand(getStatusCommand(), { quiet: true });
  }, STATUS_POLL_MS);
}

function teardown() {
  clearInterval(pollTimer);
  pollTimer = null;
  cancelDriveTimer();
  transport = null;
  mode = null;
  keys.clear();
  stick = { x: 0, y: 0 };
  stickPointer = null;
  lastDriveId = null;
  $("joystick").classList.remove("is-dragging");
  renderKnob();
  setConnectedUi(false);
  setStatus("off", "Not connected");
}

function bluetoothUnavailableMessage() {
  if (location.protocol === "file:") {
    return "This page is open as a file. Start it with `node server.mjs --open` and use the http://127.0.0.1:8787 address — Web Bluetooth only runs on localhost or HTTPS.";
  }
  return "This browser doesn't offer Web Bluetooth. Open the page in Microsoft Edge or Google Chrome on Windows, or click Simulate.";
}

async function connectBle(acceptAll) {
  if (transport || connecting) return;
  if (!navigator.bluetooth) {
    notify(bluetoothUnavailableMessage(), "error");
    return;
  }
  if (!window.isSecureContext) {
    notify("Bluetooth needs a secure page. Run `node server.mjs --open` and use the http://127.0.0.1:8787 address.", "error");
    return;
  }

  connecting = true;
  closing = false;
  setStatus("connecting", "Choosing MiP…");

  let t;
  t = new MipBleTransport({
    onNotification: (bytes) => { if (transport === t) handleNotification(bytes); },
    onDisconnect: (reason) => {
      if (transport !== t || closing) return;
      teardown();
      logLine("info", null, reason);
      notify(reason, "error");
    },
  });

  try {
    const name = await t.connect({ acceptAll });
    activate(t, "ble", name);
  } catch (err) {
    setStatus("off", "Not connected");
    if (err?.name === "NotFoundError") {
      logLine("info", null, "Bluetooth chooser closed without picking a device.");
    } else {
      const message = err?.message || String(err);
      logLine("err", null, message);
      notify(message, "error");
    }
  } finally {
    connecting = false;
  }
}

async function connectSimulator() {
  if (transport || connecting) return;
  let t;
  t = new MipSimulator({
    onNotification: (bytes) => { if (transport === t) handleNotification(bytes); },
    onDisconnect: (reason) => {
      if (transport !== t) return;
      teardown();
      logLine("info", null, reason);
      notify(reason);
    },
  });
  try {
    const name = await t.connect();
    activate(t, "sim", name);
  } catch (err) {
    notify(`Could not start the simulator: ${err?.message || err}`, "error");
  }
}

async function userDisconnect() {
  const t = transport;
  if (!t || closing) return;
  const wasMode = mode;
  closing = true;

  cancelDriveTimer();
  keys.clear();
  stick = { x: 0, y: 0 };
  stickPointer = null;
  lastDriveId = null;
  renderKnob();

  if (wasMode === "ble") {
    // Stop the robot and leave app mode before dropping the link.
    sendCommand(stopCommand());
    sendCommand(disconnectAppCommand());
    await writeChain;
  }
  teardown();
  try { await t.disconnect(); } catch { /* link already gone */ }
  closing = false;
  logLine("info", null, "Disconnected.");
  notify("Disconnected.");
}

// --- Driving -----------------------------------------------------------------

function speedToMax() {
  const pct = Number($("speed").value);
  return clampInt(Math.round((pct / 100) * 32), 1, 32, 26);
}

function updateSpeedLabel() {
  $("speed-value").textContent = `${$("speed").value}%`;
}

function currentInput() {
  let x = 0;
  let y = 0;
  for (const code of keys) {
    const vec = KEY_VECTORS[code];
    if (vec) { x += vec[0]; y += vec[1]; }
  }
  if (x !== 0 || y !== 0) {
    const len = Math.hypot(x, y);
    return { x: x / len, y: y / len };
  }
  return stick;
}

function renderKnob() {
  const joystick = $("joystick");
  const knob = $("joystick-knob");
  const input = currentInput();
  const travel = Math.max(0, joystick.clientWidth / 2 - knob.offsetWidth / 2 - 6);
  knob.style.transform = `translate(${(input.x * travel).toFixed(1)}px, ${(-input.y * travel).toFixed(1)}px)`;
}

function cancelDriveTimer() {
  if (driveTimer) {
    clearInterval(driveTimer);
    driveTimer = null;
  }
}

function isStopCommand(cmd) {
  return cmd.length === 1 && cmd[0] === CMD.STOP;
}

// Called on every input change and, while moving, every 50 ms.
function driveTick() {
  if (!transport) return;
  renderKnob();

  const input = currentInput();
  const cmd = driveVectorCommand(input.x, input.y, speedToMax(), { deadzone: DEADZONE });

  if (isStopCommand(cmd)) {
    cancelDriveTimer();
    if (lastDriveId && lastDriveId !== "77") sendCommand(cmd);
    lastDriveId = "77";
    return;
  }

  const id = hex(cmd);
  const changed = id !== lastDriveId;
  sendCommand(cmd, { quiet: !changed });
  lastDriveId = id;
  if (!driveTimer) driveTimer = setInterval(driveTick, DRIVE_INTERVAL_MS);
}

function emergencyStop() {
  keys.clear();
  stick = { x: 0, y: 0 };
  stickPointer = null;
  cancelDriveTimer();
  $("joystick").classList.remove("is-dragging");
  renderKnob();
  lastDriveId = "77";
  if (transport) sendCommand(stopCommand());
}

function updateStickFromEvent(event) {
  const joystick = $("joystick");
  const knob = $("joystick-knob");
  const rect = joystick.getBoundingClientRect();
  const cx = rect.left + rect.width / 2;
  const cy = rect.top + rect.height / 2;
  const travel = Math.max(1, rect.width / 2 - knob.offsetWidth / 2 - 6);

  let x = (event.clientX - cx) / travel;
  let y = -(event.clientY - cy) / travel;
  const len = Math.hypot(x, y);
  if (len > 1) { x /= len; y /= len; }
  stick = { x, y };
  driveTick();
}

function releaseStick(event) {
  if (event.pointerId !== stickPointer) return;
  stickPointer = null;
  stick = { x: 0, y: 0 };
  $("joystick").classList.remove("is-dragging");
  driveTick();
}

// --- Lighting, sound, precision ---------------------------------------------

function markSwatch() {
  const current = String($("chest-color").value).toLowerCase();
  document.querySelectorAll("#swatches .swatch").forEach((swatch) => {
    swatch.classList.toggle("is-active", swatch.dataset.color === current);
  });
}

function markRadar(value) {
  document.querySelectorAll("[data-radar]").forEach((btn) => {
    btn.classList.toggle("is-active", value !== null && RADAR_VALUES[btn.dataset.radar] === value);
  });
}

function sendChestColor() {
  const { r, g, b } = hexToRgb($("chest-color").value);
  markSwatch();
  return sendCommand(setChestLedCommand(r, g, b));
}

// --- UI construction ---------------------------------------------------------

function populateControls() {
  const game = $("game-mode");
  game.replaceChildren(...GAME_MODES.map((m) => new Option(m.label, String(m.value))));
  game.value = "1";

  const sound = $("sound-select");
  sound.replaceChildren(...SOUND_GROUPS.map((group) => {
    const optgroup = document.createElement("optgroup");
    optgroup.label = group;
    for (const s of SOUNDS.filter((x) => x.group === group)) {
      optgroup.append(new Option(`${s.index}. ${s.label}`, String(s.index)));
    }
    return optgroup;
  }));
  sound.value = "35"; // MiP — Hi Confident

  const head = $("head-leds");
  const headDefaults = [1, 1, 0, 0];
  head.replaceChildren(...[0, 1, 2, 3].map((i) => {
    const label = document.createElement("label");
    const caption = document.createElement("span");
    caption.textContent = `LED ${i + 1}`;
    const select = document.createElement("select");
    select.dataset.index = String(i);
    select.setAttribute("aria-label", `Head LED ${i + 1} mode`);
    for (const m of HEAD_LED_MODES) select.append(new Option(m.label, String(m.value)));
    select.value = String(headDefaults[i]);
    label.append(caption, select);
    return label;
  }));

  const swatches = $("swatches");
  swatches.replaceChildren(...SWATCHES.map((color) => {
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "swatch";
    btn.style.background = color;
    btn.dataset.color = color;
    btn.title = color;
    btn.setAttribute("aria-label", `Set chest LED to ${color}`);
    btn.addEventListener("click", () => {
      $("chest-color").value = color;
      if (transport) sendChestColor();
      else markSwatch();
    });
    return btn;
  }));
  markSwatch();
}

function wireEvents() {
  // Connection
  $("btn-connect").addEventListener("click", () => connectBle(false));
  $("btn-show-all").addEventListener("click", () => connectBle(true));
  $("btn-simulate").addEventListener("click", () => connectSimulator());
  $("btn-disconnect").addEventListener("click", () => userDisconnect());

  // Drive: joystick
  const joystick = $("joystick");
  joystick.addEventListener("pointerdown", (event) => {
    if (!transport) { notify("Connect MiP first, or click Simulate to try it offline."); return; }
    if (stickPointer !== null || event.button > 0) return;
    event.preventDefault();
    stickPointer = event.pointerId;
    joystick.classList.add("is-dragging");
    try { joystick.setPointerCapture(event.pointerId); } catch { /* not fatal */ }
    updateStickFromEvent(event);
  });
  joystick.addEventListener("pointermove", (event) => {
    if (event.pointerId !== stickPointer) return;
    event.preventDefault();
    updateStickFromEvent(event);
  });
  joystick.addEventListener("pointerup", releaseStick);
  joystick.addEventListener("pointercancel", releaseStick);
  joystick.addEventListener("lostpointercapture", (event) => {
    if (event.pointerId === stickPointer) releaseStick(event);
  });

  // Drive: speed + stop
  $("speed").addEventListener("input", () => {
    updateSpeedLabel();
    if (transport && driveTimer) driveTick();
  });
  $("btn-stop").addEventListener("click", () => {
    emergencyStop();
    if (transport) notify("Stopped.");
  });

  // Drive: keyboard
  window.addEventListener("keydown", (event) => {
    if (event.code === "Escape") {
      if (transport && (driveTimer || keys.size || stickPointer !== null)) {
        event.preventDefault();
        emergencyStop();
        notify("Stopped.");
      }
      return;
    }
    if (!(event.code in KEY_VECTORS)) return;
    if (event.ctrlKey || event.metaKey || event.altKey) return;
    if (!transport) return;

    const target = event.target;
    if (target instanceof Element) {
      if (target.isContentEditable || target.tagName === "TEXTAREA") return;
      if (target.tagName === "INPUT") {
        const type = (target.getAttribute("type") || "text").toLowerCase();
        if (!["range", "color", "checkbox", "radio", "button"].includes(type)) return;
        if (type === "range" || type === "color") {
          // Let arrow keys keep adjusting the slider/colour while it has focus.
          if (event.code.startsWith("Arrow")) return;
        }
      }
      if (target.tagName === "SELECT" && event.code.startsWith("Arrow")) return;
    }

    event.preventDefault();
    if (event.repeat || keys.has(event.code)) return;
    keys.add(event.code);
    driveTick();
  });

  window.addEventListener("keyup", (event) => {
    if (!keys.has(event.code)) return;
    keys.delete(event.code);
    if (transport) driveTick();
    else renderKnob();
  });

  window.addEventListener("blur", () => {
    const wasActive = keys.size > 0 || stickPointer !== null || driveTimer !== null;
    keys.clear();
    stick = { x: 0, y: 0 };
    stickPointer = null;
    joystick.classList.remove("is-dragging");
    if (wasActive && transport) driveTick();
    else renderKnob();
  });

  // Actions
  document.querySelectorAll("[data-action]").forEach((btn) => {
    btn.addEventListener("click", () => {
      switch (btn.dataset.action) {
        case "get-up-auto": sendCommand(getUpCommand("auto")); break;
        case "fall-back": sendCommand(fallOverCommand("on-back")); break;
        case "fall-face": sendCommand(fallOverCommand("face-down")); break;
      }
    });
  });

  $("btn-set-game-mode").addEventListener("click", () => {
    sendCommand(setGameModeCommand(Number($("game-mode").value)));
  });

  document.querySelectorAll("[data-radar]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const selected = btn.dataset.radar;
      markRadar(RADAR_VALUES[selected]);
      sendCommand(setRadarModeCommand(selected));
      notify(selected === "off" ? "Radar and gesture off." : selected === "gesture" ? "Gesture mode on." : "Radar mode on.");
    });
  });

  $("btn-clap-on").addEventListener("click", () => sendCommand(setClapEnabledCommand(true)));
  $("btn-clap-off").addEventListener("click", () => sendCommand(setClapEnabledCommand(false)));
  $("btn-sleep").addEventListener("click", () => {
    sendCommand(sleepCommand());
    notify("MiP is going to sleep and its Bluetooth will switch off.");
  });

  // Lights
  $("btn-chest-apply").addEventListener("click", () => sendChestColor());
  $("btn-chest-flash").addEventListener("click", () => {
    const { r, g, b } = hexToRgb($("chest-color").value);
    markSwatch();
    // 10 x 20 ms on, 10 x 20 ms off.
    sendCommand(flashChestLedCommand(r, g, b, 10, 10));
  });
  $("btn-chest-off").addEventListener("click", () => sendCommand(setChestLedCommand(0, 0, 0)));
  $("chest-color").addEventListener("input", markSwatch);
  $("btn-head-apply").addEventListener("click", () => {
    sendCommand(setHeadLedCommand(headSelects().map((select) => Number(select.value))));
  });

  // Sound
  $("volume").addEventListener("input", () => {
    $("volume-value").textContent = `${$("volume").value}/7`;
  });
  $("btn-volume-set").addEventListener("click", () => sendCommand(setVolumeCommand(Number($("volume").value))));
  $("btn-play-sound").addEventListener("click", () => sendCommand(playSoundCommand(Number($("sound-select").value))));
  $("btn-stop-sound").addEventListener("click", () => sendCommand(stopSoundCommand()));

  // Precision moves
  $("btn-drive-distance").addEventListener("click", () => {
    const rawDistance = Number($("drive-distance").value);
    const rawTurn = Number($("drive-turn").value);
    if (!Number.isFinite(rawDistance) || !Number.isFinite(rawTurn)) {
      notify("Enter a distance (cm) and a turn angle first.", "error");
      return;
    }
    const distanceCm = Math.round(Math.abs(rawDistance));
    if (distanceCm < 1 || distanceCm > 255) {
      notify("Distance must be 1–255 cm. Use the minus sign to drive backward.", "error");
      return;
    }
    const turnDegrees = Math.max(-360, Math.min(360, Math.round(rawTurn)));
    sendCommand(driveDistanceCommand({
      direction: rawDistance < 0 ? "backward" : "forward",
      distanceCm,
      turnDegrees,
    }));
  });

  const sendTurn = (direction) => {
    const raw = Number($("turn-angle").value);
    if (!Number.isFinite(raw) || raw <= 0) {
      notify("Enter a turn angle from 1 to 360 degrees.", "error");
      return;
    }
    sendCommand(turnCommand(direction, Math.min(360, Math.round(raw)), 12));
  };
  $("btn-turn-left").addEventListener("click", () => sendTurn("left"));
  $("btn-turn-right").addEventListener("click", () => sendTurn("right"));

  $("btn-odo-read").addEventListener("click", () => sendCommand(getOdometerCommand()));
  $("btn-odo-reset").addEventListener("click", () => sendCommand(resetOdometerCommand()));

  // Log + quick queries
  const QUERIES = {
    status: [getStatusCommand],
    version: [getVersionCommand],
    hardware: [getHardwareCommand],
    volume: [getVolumeCommand],
    odometer: [getOdometerCommand],
    leds: [getChestLedCommand, getHeadLedCommand],
  };
  document.querySelectorAll("[data-query]").forEach((btn) => {
    btn.addEventListener("click", () => {
      for (const make of QUERIES[btn.dataset.query] || []) sendCommand(make());
    });
  });
  $("btn-clear-log").addEventListener("click", () => clearLog(true));

  window.addEventListener("resize", renderKnob);
  window.addEventListener("pagehide", () => flushFileLog({ keepalive: true }));
}

function init() {
  populateControls();
  wireEvents();
  clearLog();
  updateSpeedLabel();
  markRadar(null);
  setConnectedUi(false);
  renderKnob();
  initLogFile();

  if (!navigator.bluetooth) {
    $("btn-connect").disabled = true;
    $("btn-show-all").disabled = true;
    $("btn-connect").title = "Web Bluetooth is not available here";
    $("btn-show-all").title = "Web Bluetooth is not available here";
    setStatus("off", "Bluetooth unavailable");
    notify(bluetoothUnavailableMessage(), "error");
  } else {
    setStatus("off", "Not connected");
  }
}

if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", init);
else init();
