// A fake MiP that speaks the same notification format as the real robot:
// outgoing commands are raw bytes, incoming notifications are ASCII hex.
// Used by the "Simulate" button and by the Node tests.

import { CMD } from "./mip-protocol.js";

const asciiHex = (bytes) =>
  Array.from(bytes, (b) => b.toString(16).padStart(2, "0")).join("").toUpperCase();

export class MipSimulator {
  constructor({ onNotification = () => {}, onDisconnect = () => {} } = {}) {
    this.onNotification = onNotification;
    this.onDisconnect = onDisconnect;
    this.connected = false;
    this.name = "MiP Simulator";

    this.version = [0x0f, 0x08, 0x0c, 0x03]; // 2015-08-12, build 3
    this.hardware = [0x02, 0x03];            // voice chip v2, hardware v3
    this.volume = 5;
    this.posture = 2;                        // upright
    this.batteryRaw = 0x68;                  // ~5.38 V
    this.odometerCm = 1234.5;
    this.chestLed = [0x00, 0xe5, 0xff];
    this.headLed = [1, 1, 0, 0];
    this.radarMode = 0;
    this.gameMode = 1;
    this.clapEnabled = false;
    this.clapDelayMs = 500;
    this.irRemote = false;
    this.moving = 0;
  }

  async connect() {
    this.connected = true;
    return this.name;
  }

  async disconnect() {
    if (!this.connected) return;
    this.connected = false;
    this.onDisconnect("Simulator disconnected.");
  }

  async send(bytes) {
    if (!this.connected) throw new Error("Simulator is not connected.");
    const cmd = Array.from(bytes);
    const code = cmd[0];
    this.#handle(code, cmd);
  }

  #emit(bytes) {
    if (this.connected) this.onNotification(new TextEncoder().encode(asciiHex(bytes)));
  }

  #odometerBytes() {
    const raw = Math.max(0, Math.round(this.odometerCm * 48.5)) >>> 0;
    return [(raw >>> 24) & 0xff, (raw >>> 16) & 0xff, (raw >>> 8) & 0xff, raw & 0xff];
  }

  #handle(code, cmd) {
    switch (code) {
      case CMD.GET_STATUS:
        this.#emit([CMD.GET_STATUS, this.batteryRaw, this.posture]);
        break;
      case CMD.GET_SOFTWARE_VERSION:
        this.#emit([CMD.GET_SOFTWARE_VERSION, ...this.version]);
        break;
      case CMD.GET_HARDWARE_VERSION:
        this.#emit([CMD.GET_HARDWARE_VERSION, ...this.hardware]);
        break;
      case CMD.GET_VOLUME:
        this.#emit([CMD.GET_VOLUME, this.volume]);
        break;
      case CMD.SET_VOLUME:
        this.volume = cmd[1];
        break;
      case CMD.GET_ODOMETER:
        this.#emit([CMD.GET_ODOMETER, ...this.#odometerBytes()]);
        break;
      case CMD.RESET_ODOMETER:
        this.odometerCm = 0;
        this.#emit([CMD.GET_ODOMETER, ...this.#odometerBytes()]);
        break;
      case CMD.GET_CHEST_LED:
        this.#emit([CMD.GET_CHEST_LED, ...this.chestLed, 0, 0]);
        break;
      case CMD.SET_CHEST_LED:
        this.chestLed = [cmd[1], cmd[2], cmd[3]];
        break;
      case CMD.FLASH_CHEST_LED:
        this.chestLed = [cmd[1], cmd[2], cmd[3]];
        break;
      case CMD.GET_HEAD_LED:
        this.#emit([CMD.GET_HEAD_LED, ...this.headLed]);
        break;
      case CMD.SET_HEAD_LED:
        this.headLed = [cmd[1], cmd[2], cmd[3], cmd[4]];
        break;
      case CMD.GET_GESTURE_RADAR_MODE:
        this.#emit([CMD.GET_GESTURE_RADAR_MODE, this.radarMode]);
        break;
      case CMD.SET_GESTURE_RADAR_MODE:
        this.radarMode = cmd[1];
        break;
      case CMD.SET_GAME_MODE:
        this.gameMode = cmd[1];
        if (this.gameMode === 1) this.posture = 2;
        break;
      case CMD.GET_GAME_MODE:
        this.#emit([CMD.GET_GAME_MODE, this.gameMode]);
        break;
      case CMD.GET_UP:
        this.posture = 2;
        this.#emit([CMD.GET_STATUS, this.batteryRaw, this.posture]);
        break;
      case CMD.SET_POSITION:
        this.posture = cmd[1] === 1 ? 1 : 0;
        this.#emit([CMD.GET_STATUS, this.batteryRaw, this.posture]);
        break;
      case CMD.SET_CLAP_ENABLED:
        this.clapEnabled = cmd[1] === 1;
        break;
      case CMD.SET_CLAP_DELAY:
        this.clapDelayMs = (cmd[1] << 8) | cmd[2];
        break;
      case CMD.GET_CLAP_STATUS:
        this.#emit([CMD.GET_CLAP_STATUS, this.clapEnabled ? 1 : 0, (this.clapDelayMs >> 8) & 0xff, this.clapDelayMs & 0xff]);
        break;
      case CMD.SET_IR_REMOTE:
        this.irRemote = cmd[1] === 1;
        break;
      case CMD.GET_IR_REMOTE:
        this.#emit([CMD.GET_IR_REMOTE, this.irRemote ? 1 : 0]);
        break;
      case CMD.CONTINUOUS_DRIVE: {
        const drive = cmd[1];
        const turn = cmd[2];
        if (drive === 0 && turn === 0) break;
        const moving = drive !== 0 || turn !== 0;
        const speed = Math.max(
          drive >= 1 && drive <= 0x20 ? drive : drive >= 0x21 && drive <= 0x40 ? drive - 0x20 : 0,
          turn >= 0x41 && turn <= 0x60 ? turn - 0x40 : turn >= 0x61 && turn <= 0x80 ? turn - 0x60 : 0
        );
        if (moving) {
          // One 50 ms drive tick covers roughly speed/32 * 1.2 cm.
          this.odometerCm += (speed / 32) * 1.2;
        }
        break;
      }
      case CMD.DRIVE_DISTANCE: {
        const dir = cmd[1];
        const distance = cmd[2];
        const back = this.posture === 0 || this.posture === 1;
        this.odometerCm += dir === (back ? 0 : 1) ? Math.max(0, distance - 5) : distance + 5;
        break;
      }
      case CMD.STOP:
        break;
      case CMD.SLEEP:
        this.posture = 0;
        this.#emit([CMD.GET_STATUS, this.batteryRaw, this.posture]);
        break;
      default:
        // Unhandled commands are valid: the real robot would either answer with
        // the command echo or ignore them, and some (drive ticks) are fire-and-forget.
        break;
    }
  }
}
