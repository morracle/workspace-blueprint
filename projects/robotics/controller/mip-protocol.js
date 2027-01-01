// MiP BLE protocol primitives — pure ES module, works in the browser and Node.
// Encodings follow WowWeeLabs/MiP-BLE-Protocol (MiP-Protocol.md) and the
// official WowWeeLabs/MiP-Node.js-SDK. Outgoing commands are raw bytes written
// to FFE9; notifications on FFE4 are ASCII-encoded hex strings ("794D02").

export const SERVICES = Object.freeze({
  write: "0000ffe5-0000-1000-8000-00805f9b34fb",
  writeCharacteristic: "0000ffe9-0000-1000-8000-00805f9b34fb",
  notify: "0000ffe0-0000-1000-8000-00805f9b34fb",
  notifyCharacteristic: "0000ffe4-0000-1000-8000-00805f9b34fb",
  advertised: "0000fff0-0000-1000-8000-00805f9b34fb",
});

export const CMD = Object.freeze({
  PLAY_SOUND: 0x06,
  SET_POSITION: 0x08,
  SET_GESTURE_RADAR_MODE: 0x0c,
  GET_GESTURE_RADAR_MODE: 0x0d,
  SET_IR_REMOTE: 0x10,
  GET_IR_REMOTE: 0x11,
  SET_USER_DATA: 0x12,
  GET_USER_DATA: 0x13,
  GET_SOFTWARE_VERSION: 0x14,
  SET_VOLUME: 0x15,
  GET_VOLUME: 0x16,
  GET_HARDWARE_VERSION: 0x19,
  SET_CLAP_ENABLED: 0x1e,
  GET_CLAP_STATUS: 0x1f,
  SET_CLAP_DELAY: 0x20,
  GET_UP: 0x23,
  DRIVE_DISTANCE: 0x70,
  DRIVE_FORWARD_TIME: 0x71,
  DRIVE_BACKWARD_TIME: 0x72,
  TURN_LEFT: 0x73,
  TURN_RIGHT: 0x74,
  SET_GAME_MODE: 0x76,
  STOP: 0x77,
  CONTINUOUS_DRIVE: 0x78,
  GET_STATUS: 0x79,
  GET_GAME_MODE: 0x82,
  GET_CHEST_LED: 0x83,
  SET_CHEST_LED: 0x84,
  GET_ODOMETER: 0x85,
  RESET_ODOMETER: 0x86,
  FLASH_CHEST_LED: 0x89,
  SET_HEAD_LED: 0x8a,
  GET_HEAD_LED: 0x8b,
  TRANSMIT_IR: 0x8c,
  SLEEP: 0xfa,
  FORCE_DISCONNECT: 0xfc,
  DISCONNECT_APP: 0xfe,
});

export const POSTURES = Object.freeze([
  "On back",
  "Face down",
  "Upright",
  "Picked up",
  "Hand stand",
  "Face down on tray",
  "On back with kickstand",
]);

export const HEAD_LED_MODES = Object.freeze([
  { value: 0, label: "Off" },
  { value: 1, label: "On" },
  { value: 2, label: "Blink slow" },
  { value: 3, label: "Blink fast" },
]);

export const GAME_MODES = Object.freeze([
  { value: 1, label: "App" },
  { value: 2, label: "Cage play back" },
  { value: 3, label: "Tracking" },
  { value: 4, label: "Dance play back" },
  { value: 5, label: "Default MiP" },
  { value: 6, label: "Stack play back" },
  { value: 7, label: "Trick programming" },
  { value: 8, label: "Roam mode" },
]);

export const RADAR_MODES = Object.freeze([
  { value: 0, label: "Off" },
  { value: 2, label: "Gesture" },
  { value: 4, label: "Radar" },
]);

// --- Small helpers -----------------------------------------------------------

const clamp = (value, min, max) => Math.min(max, Math.max(min, value));

function int(value, min, max, label) {
  const n = Number(value);
  if (!Number.isInteger(n) || n < min || n > max) {
    throw new RangeError(`${label} must be an integer from ${min} to ${max} (got ${value})`);
  }
  return n;
}

export function clampInt(value, min, max, fallback = min) {
  const n = Math.round(Number(value));
  return Number.isFinite(n) ? clamp(n, min, max) : fallback;
}

export function toUint8Array(input) {
  if (input instanceof Uint8Array) return new Uint8Array(input);
  if (input instanceof DataView) {
    return new Uint8Array(input.buffer.slice(input.byteOffset, input.byteOffset + input.byteLength));
  }
  if (input instanceof ArrayBuffer) return new Uint8Array(input.slice(0));
  if (Array.isArray(input) || ArrayBuffer.isView(input)) return Uint8Array.from(input);
  throw new TypeError("Expected bytes (Uint8Array, DataView, ArrayBuffer or array)");
}

export function hex(bytes, separator = " ") {
  return Array.from(toUint8Array(bytes), (b) => b.toString(16).padStart(2, "0"))
    .join(separator)
    .toUpperCase();
}

// --- Command builders --------------------------------------------------------

// Byte 2 is the delay (in 30 ms steps) before the sound plays; 0 = immediately.
export function playSoundCommand(index, delayTicks = 0) {
  return Uint8Array.of(CMD.PLAY_SOUND, int(index, 1, 106, "sound index"), int(delayTicks, 0, 255, "delay ticks"));
}

export function stopSoundCommand() {
  // 105 = SHORT_MUTE_FOR_STOP in the official SDK sound list.
  return Uint8Array.of(CMD.PLAY_SOUND, 105);
}

export function setVolumeCommand(level) {
  return Uint8Array.of(CMD.SET_VOLUME, int(level, 0, 7, "volume"));
}

export const getVolumeCommand = () => Uint8Array.of(CMD.GET_VOLUME);
export const getStatusCommand = () => Uint8Array.of(CMD.GET_STATUS);
export const getVersionCommand = () => Uint8Array.of(CMD.GET_SOFTWARE_VERSION);
export const getHardwareCommand = () => Uint8Array.of(CMD.GET_HARDWARE_VERSION);
export const getOdometerCommand = () => Uint8Array.of(CMD.GET_ODOMETER);
export const resetOdometerCommand = () => Uint8Array.of(CMD.RESET_ODOMETER);
export const getChestLedCommand = () => Uint8Array.of(CMD.GET_CHEST_LED);
export const getHeadLedCommand = () => Uint8Array.of(CMD.GET_HEAD_LED);
export const getRadarModeCommand = () => Uint8Array.of(CMD.GET_GESTURE_RADAR_MODE);
export const getGameModeCommand = () => Uint8Array.of(CMD.GET_GAME_MODE);
export const stopCommand = () => Uint8Array.of(CMD.STOP);
export const appModeCommand = () => Uint8Array.of(CMD.SET_GAME_MODE, 0x01);
export const disconnectAppCommand = () => Uint8Array.of(CMD.DISCONNECT_APP);
export const sleepCommand = () => Uint8Array.of(CMD.SLEEP);

export function setGameModeCommand(mode) {
  return Uint8Array.of(CMD.SET_GAME_MODE, int(mode, 1, 8, "game mode"));
}

export function setChestLedCommand(red, green, blue) {
  return Uint8Array.of(
    CMD.SET_CHEST_LED,
    int(red, 0, 255, "red"),
    int(green, 0, 255, "green"),
    int(blue, 0, 255, "blue")
  );
}

export function flashChestLedCommand(red, green, blue, onTicks = 10, offTicks = 10) {
  // On/off time in 20 ms intervals.
  return Uint8Array.of(
    CMD.FLASH_CHEST_LED,
    int(red, 0, 255, "red"),
    int(green, 0, 255, "green"),
    int(blue, 0, 255, "blue"),
    int(onTicks, 0, 255, "on ticks"),
    int(offTicks, 0, 255, "off ticks")
  );
}

export function setHeadLedCommand(leds) {
  if (!Array.isArray(leds) || leds.length !== 4) {
    throw new RangeError("setHeadLedCommand expects an array of 4 LED modes");
  }
  return Uint8Array.of(CMD.SET_HEAD_LED, ...leds.map((v, i) => int(v, 0, 3, `head LED ${i + 1}`)));
}

export function fallOverCommand(position = "on-back") {
  const byte = position === "face-down" ? 0x01 : 0x00;
  return Uint8Array.of(CMD.SET_POSITION, byte);
}

export function getUpCommand(position = "auto") {
  const byte = position === "front" ? 0x00 : position === "back" ? 0x01 : 0x02;
  return Uint8Array.of(CMD.GET_UP, byte);
}

export function setRadarModeCommand(mode) {
  const value = typeof mode === "string"
    ? { off: 0, gesture: 2, radar: 4 }[mode]
    : mode;
  if (![0, 2, 4].includes(value)) throw new RangeError("Radar mode must be off (0), gesture (2) or radar (4)");
  return Uint8Array.of(CMD.SET_GESTURE_RADAR_MODE, value);
}

export function setClapEnabledCommand(enabled) {
  return Uint8Array.of(CMD.SET_CLAP_ENABLED, enabled ? 0x01 : 0x00);
}

export function getClapStatusCommand() {
  return Uint8Array.of(CMD.GET_CLAP_STATUS);
}

export function setClapDelayCommand(milliseconds) {
  const ms = int(Math.round(Number(milliseconds)), 0, 65535, "clap delay");
  return Uint8Array.of(CMD.SET_CLAP_DELAY, (ms >> 8) & 0xff, ms & 0xff);
}

export function setIrRemoteCommand(enabled) {
  return Uint8Array.of(CMD.SET_IR_REMOTE, enabled ? 0x01 : 0x00);
}

export const getIrRemoteCommand = () => Uint8Array.of(CMD.GET_IR_REMOTE);

// --- Driving -----------------------------------------------------------------

// Radial deadzone: direction is preserved and the remaining travel is rescaled
// to 0..1. x = right(+)/left(-), y = forward(+)/backward(-).
export function normalizeVector(x, y, deadzone = 0.15) {
  if (![x, y, deadzone].every(Number.isFinite) || deadzone < 0 || deadzone >= 1) {
    throw new RangeError("normalizeVector needs finite x, y and a deadzone in [0, 1)");
  }
  x = clamp(x, -1, 1);
  y = clamp(y, -1, 1);
  const length = Math.hypot(x, y);
  if (length <= deadzone) return { x: 0, y: 0 };
  const amount = (Math.min(1, length) - deadzone) / (1 - deadzone);
  return { x: (x / length) * amount, y: (y / length) * amount };
}

// 0x78 Continuous Drive:
//   byte 1 (drive): forward 0x01..0x20, backward 0x21..0x40 (slow -> fast)
//   byte 2 (turn):  right   0x41..0x60, left     0x61..0x80 (slow -> fast)
// Returns a STOP (0x77) when the stick is inside the deadzone.
export function driveVectorCommand(x, y, maxIntensity = 32, { deadzone = 0.15 } = {}) {
  const v = normalizeVector(x, y, deadzone);
  const max = clampInt(maxIntensity, 1, 32, 32);
  const driveLevel = v.y === 0 ? 0 : clampInt(Math.abs(v.y) * max, 1, max, 0);
  const turnLevel = v.x === 0 ? 0 : clampInt(Math.abs(v.x) * max, 1, max, 0);
  const drive = driveLevel === 0 ? 0 : (v.y > 0 ? 0x00 : 0x20) + driveLevel;
  const turn = turnLevel === 0 ? 0 : (v.x > 0 ? 0x40 : 0x60) + turnLevel;
  if (drive === 0 && turn === 0) return stopCommand();
  return Uint8Array.of(CMD.CONTINUOUS_DRIVE, drive, turn);
}

// 0x70 Distance Drive: forward/backward, distance in cm, then a turn.
// Follows the official Node SDK: positive turnDegrees turns anti-clockwise
// (byte 1), negative turns clockwise (byte 0), magnitude capped at 360.
// Note: the MiP-Protocol.md table labels byte 3 the other way round
// ("Clockwise: 0x01 or Anti-clockwise: 0x00"); flip turnDir here if a real
// robot turns the wrong way.
export function driveDistanceCommand({ direction = "forward", distanceCm = 20, turnDegrees = 0 } = {}) {
  const dir = direction === "backward" ? 0x01 : 0x00;
  const dist = int(Math.round(Number(distanceCm)), 0, 255, "distanceCm");
  const degrees = Number(turnDegrees);
  if (!Number.isFinite(degrees)) throw new RangeError("turnDegrees must be a number");
  const angle = Math.min(360, Math.abs(Math.round(degrees)));
  const turnDir = degrees < 0 ? 0x00 : 0x01;
  return Uint8Array.of(
    CMD.DRIVE_DISTANCE,
    dir,
    dist,
    turnDir,
    (angle >> 8) & 0xff,
    angle & 0xff
  );
}

// 0x71 / 0x72 Drive with time: speed 0..30, time in 7 ms intervals.
export function driveTimeCommand(direction, speed, milliseconds) {
  const code = direction === "backward" ? CMD.DRIVE_BACKWARD_TIME : CMD.DRIVE_FORWARD_TIME;
  const spd = int(Math.round(Number(speed)), 0, 30, "speed");
  const ticks = clampInt(Math.round(Number(milliseconds) / 7), 0, 255, 0);
  return Uint8Array.of(code, spd, ticks);
}

// 0x73 / 0x74 Turn by angle: angle in 5-degree steps, speed 0..24.
// Follows MiP-Protocol.md ("Angle = Byte1 Value * 5"). The Node SDK divides
// by 4 instead, so verify the turn size on a real robot.
export function turnCommand(direction, degrees, speed = 12) {
  const code = direction === "left" ? CMD.TURN_LEFT : CMD.TURN_RIGHT;
  const steps = clampInt(Math.round(Number(degrees) / 5), 0, 255, 0);
  const spd = int(Math.round(Number(speed)), 0, 24, "speed");
  return Uint8Array.of(code, steps, spd);
}

// --- Incoming notifications --------------------------------------------------

const isAsciiHex = (bytes) => {
  if (bytes.length < 2 || bytes.length % 2 !== 0) return false;
  for (const b of bytes) {
    const digit = (b >= 0x30 && b <= 0x39) || (b >= 0x41 && b <= 0x46) || (b >= 0x61 && b <= 0x66);
    if (!digit) return false;
  }
  return true;
};

// MiP sends notifications as ASCII hex ("794D02"). Some community tools report
// raw binary notifications, so decode ASCII hex when it unambiguously is hex
// and pass anything else through unchanged.
export function decodeNotification(input) {
  const bytes = toUint8Array(input);
  if (!isAsciiHex(bytes)) return bytes;
  const out = new Uint8Array(bytes.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = parseInt(String.fromCharCode(bytes[i * 2], bytes[i * 2 + 1]), 16);
  }
  return out;
}

export function batteryFromRaw(raw) {
  const ratio = clamp((raw - 0x4d) / (0x7c - 0x4d), 0, 1);
  return {
    batteryRaw: raw,
    batteryVolts: Math.round((4.0 + ratio * 2.4) * 100) / 100,
    batteryPercent: Math.round(ratio * 100),
  };
}

export function batteryLevel(percent) {
  if (percent < 20) return "low";
  if (percent < 50) return "mid";
  return "high";
}

export function postureLabel(value) {
  return POSTURES[value] ?? `Unknown (${value})`;
}

export function radarModeLabel(value) {
  return RADAR_MODES.find((m) => m.value === value)?.label ?? `Unknown (${value})`;
}

export function parseNotification(input) {
  const bytes = decodeNotification(input);
  if (bytes.length === 0) return null;
  const code = bytes[0];
  const data = Array.from(bytes.slice(1));
  const base = { code, bytes, data };

  switch (code) {
    case CMD.GET_STATUS:
      return {
        ...base,
        type: "status",
        ...batteryFromRaw(data[0]),
        posture: data[1],
        postureLabel: postureLabel(data[1]),
      };
    case CMD.GET_SOFTWARE_VERSION: {
      const year = 2000 + data[0];
      const month = data[1];
      const day = data[2];
      const build = data[3];
      const pad = (n) => String(n).padStart(2, "0");
      return {
        ...base,
        type: "version",
        year, month, day, build,
        label: `${year}-${pad(month)}-${pad(day)} (build ${build})`,
      };
    }
    case CMD.GET_HARDWARE_VERSION:
      return { ...base, type: "hardware", voiceChipVersion: data[0], hardwareVersion: data[1] };
    case CMD.GET_VOLUME:
      return { ...base, type: "volume", level: data[0] };
    case CMD.GET_ODOMETER: {
      const raw = ((data[0] << 24) | (data[1] << 16) | (data[2] << 8) | data[3]) >>> 0;
      const cm = raw / 48.5;
      return { ...base, type: "odometer", raw, cm, meters: cm / 100 };
    }
    case CMD.GET_CHEST_LED:
      return { ...base, type: "chestLed", red: data[0], green: data[1], blue: data[2], onTicks: data[3], offTicks: data[4] };
    case CMD.GET_HEAD_LED:
      return { ...base, type: "headLed", leds: data.slice(0, 4) };
    case CMD.GET_GESTURE_RADAR_MODE:
      return { ...base, type: "radarMode", mode: data[0], label: radarModeLabel(data[0]) };
    case CMD.SET_GESTURE_RADAR_MODE:
      // Incoming 0x0C is the radar range response: 1 none, 2 object 10-30cm, 3 object <10cm.
      return { ...base, type: "radar", level: data[0] };
    case 0x0a: {
      // Incoming 0x0A is a recognised hand gesture (outgoing 0x0A would be "set gesture mode").
      const labels = {
        0x0a: "Left", 0x0b: "Right", 0x0c: "Sweep left", 0x0d: "Sweep right",
        0x0e: "Centre hold", 0x0f: "Forward", 0x10: "Back",
      };
      return { ...base, type: "gesture", gesture: data[0], label: labels[data[0]] ?? `Code 0x${(data[0] ?? 0).toString(16)}` };
    }
    case 0x0f:
      return { ...base, type: "detection", id: data[0], txPower: data[1] };
    case CMD.GET_IR_REMOTE:
      return { ...base, type: "irRemote", enabled: data[0] === 1 };
    case CMD.GET_CLAP_STATUS:
      return { ...base, type: "clapStatus", enabled: data[0] === 1, delayMs: (data[1] << 8) | data[2] };
    case CMD.GET_GAME_MODE:
      return { ...base, type: "gameMode", mode: data[0] };
    case 0x81: {
      const raw = data[0];
      return { ...base, type: "weight", degrees: raw > 0x7f ? raw - 256 : raw };
    }
    case 0x04:
      return { ...base, type: "mipDetected", id: data[0] };
    case 0x1a:
      return { ...base, type: "shake" };
    case 0x1d:
      return { ...base, type: "clap", count: data[0] };
    case 0x03:
      return { ...base, type: "irReceived", payload: data };
    default:
      return { ...base, type: "unknown" };
  }
}

// --- Labels, sounds and descriptions ----------------------------------------

const SOUND_IDS = [
  "", "ONEKHZ_500MS_8K16BIT",
  "ACTION_BURPING", "ACTION_DRINKING", "ACTION_EATING", "ACTION_FARTING_SHORT", "ACTION_OUT_OF_BREATH",
  "BOXING_PUNCHCONNECT_1", "BOXING_PUNCHCONNECT_2", "BOXING_PUNCHCONNECT_3", "FREESTYLE_TRACKING_1",
  "MIP_1", "MIP_2", "MIP_3", "MIP_APP", "MIP_AWWW", "MIP_BIG_SHOT", "MIP_BLEH", "MIP_BOOM", "MIP_BYE",
  "MIP_CONVERSE_1", "MIP_CONVERSE_2", "MIP_DROP", "MIP_DUNNO", "MIP_FALL_OVER_1", "MIP_FALL_OVER_2",
  "MIP_FIGHT", "MIP_GAME", "MIP_GLOAT", "MIP_GO", "MIP_GOGOGO", "MIP_GRUNT_1", "MIP_GRUNT_2",
  "MIP_GRUNT_3", "MIP_HAHA_GOT_IT", "MIP_HI_CONFIDENT", "MIP_HI_NOT_SURE", "MIP_HI_SCARED", "MIP_HUH",
  "MIP_HUMMING_1", "MIP_HUMMING_2", "MIP_HURT", "MIP_HUUURGH", "MIP_IN_LOVE", "MIP_IT", "MIP_JOKE",
  "MIP_K", "MIP_LOOP_1", "MIP_LOOP_2", "MIP_LOW_BATTERY", "MIP_MIPPEE", "MIP_MORE", "MIP_MUAH_HA",
  "MIP_MUSIC", "MIP_OBSTACLE", "MIP_OHOH", "MIP_OH_YEAH", "MIP_OOPSIE", "MIP_OUCH_1", "MIP_OUCH_2",
  "MIP_PLAY", "MIP_PUSH", "MIP_RUN", "MIP_SHAKE", "MIP_SIGH", "MIP_SINGING", "MIP_SNEEZE", "MIP_SNORE",
  "MIP_STACK", "MIP_SWIPE_1", "MIP_SWIPE_2", "MIP_TRICKS", "MIP_TRIIICK", "MIP_TRUMPET", "MIP_WAAAAA",
  "MIP_WAKEY", "MIP_WHEEE", "MIP_WHISTLING", "MIP_WHOAH", "MIP_WOO", "MIP_YEAH", "MIP_YEEESSS", "MIP_YO",
  "MIP_YUMMY", "MOOD_ACTIVATED", "MOOD_ANGRY", "MOOD_ANXIOUS", "MOOD_BORING", "MOOD_CRANKY",
  "MOOD_ENERGETIC", "MOOD_EXCITED", "MOOD_GIDDY", "MOOD_GRUMPY", "MOOD_HAPPY", "MOOD_IDEA",
  "MOOD_IMPATIENT", "MOOD_NICE", "MOOD_SAD", "MOOD_SHORT", "MOOD_SLEEPY", "MOOD_TIRED", "SOUND_BOOST",
  "SOUND_CAGE", "SOUND_GUNS", "SOUND_ZINGS", "SHORT_MUTE_FOR_STOP", "FREESTYLE_TRACKING_2",
];

const titleWord = (word) => word.charAt(0).toUpperCase() + word.slice(1);

export function soundLabel(sound) {
  if (sound.id === "ONEKHZ_500MS_8K16BIT") return "1 kHz tone (500 ms)";
  const prefix = sound.id.startsWith("MIP_") ? "mip_"
    : sound.id.startsWith("MOOD_") ? "mood_"
      : sound.id.startsWith("ACTION_") ? "action_"
        : null;
  const text = sound.id.toLowerCase().replace(prefix ?? "", "").split("_").map(titleWord).join(" ");
  if (prefix === "mip_") return `MiP — ${text}`;
  if (prefix === "mood_") return `Mood — ${text}`;
  if (prefix === "action_") return `Action — ${text}`;
  return text;
}

export function soundGroup(sound) {
  if (sound.id.startsWith("MIP_")) return "Voice";
  if (sound.id.startsWith("MOOD_")) return "Moods";
  if (sound.id === "ONEKHZ_500MS_8K16BIT") return "Beeps";
  return "Actions & games";
}

export const SOUNDS = Object.freeze(
  SOUND_IDS.slice(1).map((id, i) => {
    const sound = { index: i + 1, id };
    return Object.freeze({ ...sound, label: soundLabel(sound), group: soundGroup(sound) });
  })
);

export const SOUND_GROUPS = Object.freeze(["Voice", "Moods", "Actions & games", "Beeps"]);

export function soundName(index) {
  return SOUNDS[index - 1]?.label ?? `Sound ${index}`;
}

const COMMAND_NAMES = Object.freeze({
  0x06: "Play sound", 0x08: "Set position", 0x0c: "Set gesture/radar", 0x0d: "Get radar mode",
  0x10: "Set IR remote", 0x11: "Get IR remote", 0x12: "Set user data", 0x13: "Get user data",
  0x14: "Get firmware version", 0x15: "Set volume", 0x16: "Get volume", 0x19: "Get hardware version",
  0x1e: "Set clap detection", 0x1f: "Get clap status", 0x20: "Set clap delay", 0x23: "Get up",
  0x70: "Drive distance", 0x71: "Drive forward (time)", 0x72: "Drive backward (time)",
  0x73: "Turn left", 0x74: "Turn right", 0x76: "Set game mode", 0x77: "Stop", 0x78: "Drive",
  0x79: "Get status", 0x82: "Get game mode", 0x83: "Get chest LED", 0x84: "Set chest LED",
  0x85: "Get odometer", 0x86: "Reset odometer", 0x89: "Flash chest LED", 0x8a: "Set head LEDs",
  0x8b: "Get head LEDs", 0x8c: "Transmit IR", 0xfa: "Sleep", 0xfc: "Force disconnect", 0xfe: "Leave app mode",
});

export function describeCommand(input) {
  const bytes = toUint8Array(input);
  const [code, a, b, c, d, e] = bytes;
  switch (code) {
    case CMD.CONTINUOUS_DRIVE: {
      const parts = [];
      if (a >= 0x01 && a <= 0x20) parts.push(`forward ${a}/32`);
      else if (a >= 0x21 && a <= 0x40) parts.push(`backward ${a - 0x20}/32`);
      if (b >= 0x41 && b <= 0x60) parts.push(`right ${b - 0x40}/32`);
      else if (b >= 0x61 && b <= 0x80) parts.push(`left ${b - 0x60}/32`);
      return `Drive: ${parts.length ? parts.join(", ") : "idle"}`;
    }
    case CMD.SET_CHEST_LED:
      return `Chest LED: rgb(${a}, ${b}, ${c})`;
    case CMD.FLASH_CHEST_LED:
      return `Flash chest LED: rgb(${a}, ${b}, ${c}) on ${d}×20ms, off ${e}×20ms`;
    case CMD.SET_HEAD_LED:
      return `Head LEDs: ${[a, b, c, d].map((v) => HEAD_LED_MODES[v]?.label ?? v).join(", ")}`;
    case CMD.PLAY_SOUND:
      return a === 105 ? "Stop sound" : `Play ${soundName(a)} (#${a})`;
    case CMD.SET_VOLUME:
      return `Volume: ${a}/7`;
    case CMD.SET_GAME_MODE:
      return `Game mode: ${GAME_MODES.find((m) => m.value === a)?.label ?? a}`;
    case CMD.SET_GESTURE_RADAR_MODE:
      return `Radar/gesture mode: ${radarModeLabel(a)}`;
    case CMD.DRIVE_DISTANCE: {
      const deg = (d << 8) | e;
      return `Drive ${a === 1 ? "backward" : "forward"} ${b} cm${deg ? `, ${c === 0 ? "clockwise" : "anti-clockwise"} ${deg}°` : ""}`;
    }
    case CMD.DRIVE_FORWARD_TIME:
      return `Drive forward ${a}/30 for ${b * 7} ms`;
    case CMD.DRIVE_BACKWARD_TIME:
      return `Drive backward ${a}/30 for ${b * 7} ms`;
    case CMD.TURN_LEFT:
      return `Turn left ${a * 5}° at speed ${b}/24`;
    case CMD.TURN_RIGHT:
      return `Turn right ${a * 5}° at speed ${b}/24`;
    case CMD.GET_UP:
      return `Get up: ${a === 0 ? "from front" : a === 1 ? "from back" : "either side"}`;
    case CMD.SET_POSITION:
      return `Fall over: ${a === 1 ? "face down" : "on back"}`;
    case CMD.SET_CLAP_ENABLED:
      return `Clap detection: ${a ? "on" : "off"}`;
    default:
      return COMMAND_NAMES[code] ? `${COMMAND_NAMES[code]} (0x${code.toString(16).padStart(2, "0")})` : `Raw 0x${code.toString(16).padStart(2, "0")}`;
  }
}

export function describeNotification(parsed) {
  if (!parsed) return "Empty notification";
  switch (parsed.type) {
    case "status":
      return `Status: ${parsed.batteryVolts} V (${parsed.batteryPercent}%), ${parsed.postureLabel}`;
    case "version":
      return `Firmware: ${parsed.label}`;
    case "hardware":
      return `Hardware: v${parsed.hardwareVersion}, voice chip v${parsed.voiceChipVersion}`;
    case "volume":
      return `Volume: ${parsed.level}/7`;
    case "odometer":
      return `Odometer: ${(parsed.cm / 100).toFixed(2)} m`;
    case "chestLed":
      return `Chest LED: rgb(${parsed.red}, ${parsed.green}, ${parsed.blue})`;
    case "headLed":
      return `Head LEDs: ${parsed.leds.join(", ")}`;
    case "radarMode":
      return `Radar mode: ${parsed.label}`;
    case "radar":
      return `Radar: ${parsed.level === 1 ? "clear" : parsed.level === 2 ? "object 10–30 cm" : parsed.level === 3 ? "object <10 cm" : `level ${parsed.level}`}`;
    case "gesture":
      return `Gesture: ${parsed.label}`;
    case "clapStatus":
      return `Clap detection: ${parsed.enabled ? "on" : "off"}, delay ${parsed.delayMs} ms`;
    case "gameMode":
      return `Game mode: ${GAME_MODES.find((m) => m.value === parsed.mode)?.label ?? parsed.mode}`;
    case "weight":
      return `Weight: ${parsed.degrees}°`;
    case "irRemote":
      return `IR remote: ${parsed.enabled ? "on" : "off"}`;
    case "shake":
      return "Shake detected";
    case "clap":
      return `Claps detected: ${parsed.count}`;
    default:
      return `Notification 0x${parsed.code.toString(16).padStart(2, "0")}`;
  }
}
