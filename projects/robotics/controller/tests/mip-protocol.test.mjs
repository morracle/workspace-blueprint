import test from "node:test";
import assert from "node:assert/strict";

import {
  CMD,
  SOUNDS,
  SOUND_GROUPS,
  appModeCommand,
  batteryFromRaw,
  batteryLevel,
  decodeNotification,
  describeCommand,
  describeNotification,
  driveDistanceCommand,
  driveTimeCommand,
  driveVectorCommand,
  fallOverCommand,
  flashChestLedCommand,
  getOdometerCommand,
  getStatusCommand,
  getUpCommand,
  getVersionCommand,
  getHardwareCommand,
  getVolumeCommand,
  hex,
  normalizeVector,
  parseNotification,
  playSoundCommand,
  resetOdometerCommand,
  setChestLedCommand,
  setClapDelayCommand,
  setClapEnabledCommand,
  setGameModeCommand,
  setHeadLedCommand,
  setRadarModeCommand,
  setVolumeCommand,
  stopCommand,
  stopSoundCommand,
  turnCommand,
} from "../mip-protocol.js";
import { MipSimulator } from "../mip-simulator.js";

const text = (s) => new TextEncoder().encode(s);
const arr = (u8) => Array.from(u8);

test("command encodings match the published protocol", () => {
  assert.deepEqual(arr(stopCommand()), [0x77]);
  assert.deepEqual(arr(appModeCommand()), [0x76, 0x01]);
  assert.deepEqual(arr(setGameModeCommand(4)), [0x76, 0x04]);
  assert.deepEqual(arr(setVolumeCommand(7)), [0x15, 0x07]);
  assert.deepEqual(arr(getVolumeCommand()), [0x16]);
  assert.deepEqual(arr(getStatusCommand()), [0x79]);
  assert.deepEqual(arr(getVersionCommand()), [0x14]);
  assert.deepEqual(arr(getHardwareCommand()), [0x19]);
  assert.deepEqual(arr(getOdometerCommand()), [0x85]);
  assert.deepEqual(arr(resetOdometerCommand()), [0x86]);
  assert.deepEqual(arr(setChestLedCommand(255, 128, 0)), [0x84, 0xff, 0x80, 0x00]);
  assert.deepEqual(arr(flashChestLedCommand(0, 229, 255, 10, 20)), [0x89, 0, 229, 255, 10, 20]);
  assert.deepEqual(arr(setHeadLedCommand([0, 1, 2, 3])), [0x8a, 0, 1, 2, 3]);
  assert.deepEqual(arr(playSoundCommand(14, 5)), [0x06, 14, 5]);
  assert.deepEqual(arr(stopSoundCommand()), [0x06, 105]);
  assert.deepEqual(arr(getUpCommand()), [0x23, 0x02]);
  assert.deepEqual(arr(getUpCommand("front")), [0x23, 0x00]);
  assert.deepEqual(arr(getUpCommand("back")), [0x23, 0x01]);
  assert.deepEqual(arr(fallOverCommand("face-down")), [0x08, 0x01]);
  assert.deepEqual(arr(setRadarModeCommand("off")), [0x0c, 0x00]);
  assert.deepEqual(arr(setRadarModeCommand("gesture")), [0x0c, 0x02]);
  assert.deepEqual(arr(setRadarModeCommand("radar")), [0x0c, 0x04]);
  assert.deepEqual(arr(setClapEnabledCommand(true)), [0x1e, 0x01]);
  assert.deepEqual(arr(setClapDelayCommand(500)), [0x20, 0x01, 0xf4]);
});

test("invalid arguments throw instead of sending corrupt bytes", () => {
  assert.throws(() => setVolumeCommand(8), RangeError);
  assert.throws(() => playSoundCommand(0), RangeError);
  assert.throws(() => playSoundCommand(107), RangeError);
  assert.throws(() => setGameModeCommand(9), RangeError);
  assert.throws(() => setRadarModeCommand(3), RangeError);
  assert.throws(() => setHeadLedCommand([0, 1, 2]), RangeError);
  assert.throws(() => setClapDelayCommand(70000), RangeError);
  assert.throws(() => turnCommand("left", 90, 25), RangeError);
});

test("distance drive encodes direction, cm and turn angle", () => {
  assert.deepEqual(arr(driveDistanceCommand({ distanceCm: 20 })), [0x70, 0, 20, 1, 0, 0]);
  assert.deepEqual(arr(driveDistanceCommand({ direction: "backward", distanceCm: 100, turnDegrees: -90 })),
    [0x70, 1, 100, 0, 0, 0x5a]);
  assert.deepEqual(arr(driveDistanceCommand({ distanceCm: 50, turnDegrees: 360 })), [0x70, 0, 50, 1, 1, 0x68]);
  assert.deepEqual(arr(driveDistanceCommand({ distanceCm: 50, turnDegrees: 500 })), [0x70, 0, 50, 1, 1, 0x68]);
  assert.throws(() => driveDistanceCommand({ distanceCm: 300 }), RangeError);
});

test("time drive and turn-by-angle encodings", () => {
  assert.deepEqual(arr(driveTimeCommand("forward", 10, 700)), [0x71, 10, 100]);
  assert.deepEqual(arr(driveTimeCommand("backward", 30, 1785)), [0x72, 30, 255]);
  assert.deepEqual(arr(turnCommand("left", 90, 12)), [0x73, 18, 12]);
  assert.deepEqual(arr(turnCommand("right", 45, 24)), [0x74, 9, 24]);
});

test("radial deadzone preserves direction and rescales the stick", () => {
  assert.deepEqual(normalizeVector(0, 0), { x: 0, y: 0 });
  assert.deepEqual(normalizeVector(0.1, 0.1), { x: 0, y: 0 });
  const half = normalizeVector(0.5, 0);
  assert.ok(Math.abs(half.x - (0.5 - 0.15) / 0.85) < 1e-9);
  const diag = normalizeVector(1, 1);
  assert.ok(Math.abs(diag.x - Math.SQRT1_2) < 1e-9 && Math.abs(diag.y - Math.SQRT1_2) < 1e-9);
  assert.deepEqual(normalizeVector(5, 0), { x: 1, y: 0 });
  assert.throws(() => normalizeVector(NaN, 0), RangeError);
  assert.throws(() => normalizeVector(0, 0, 1), RangeError);
});

test("drive vector encodes forward/back/turn ranges and stops in the deadzone", () => {
  assert.deepEqual(arr(driveVectorCommand(0.05, 0.05)), [0x77]);
  assert.deepEqual(arr(driveVectorCommand(0, 1)), [0x78, 0x20, 0x00]);
  assert.deepEqual(arr(driveVectorCommand(0, -1)), [0x78, 0x40, 0x00]);
  assert.deepEqual(arr(driveVectorCommand(1, 0)), [0x78, 0x00, 0x60]);
  assert.deepEqual(arr(driveVectorCommand(-1, 0)), [0x78, 0x00, 0x80]);
  assert.deepEqual(arr(driveVectorCommand(0, 1, 16)), [0x78, 0x10, 0x00]);
  // Half stick with 15% deadzone -> 0.4118 * 32 = 13.18 -> 13 (0x0d).
  assert.deepEqual(arr(driveVectorCommand(0.5, 0)), [0x78, 0x00, 0x4d]);
  // Diagonal at full deflection -> 22.6/32 -> 23 (0x17) on both axes.
  assert.deepEqual(arr(driveVectorCommand(1, 1)), [0x78, 0x17, 0x57]);
  // Out-of-range sticks clamp to the full byte range.
  assert.deepEqual(arr(driveVectorCommand(0, 9)), [0x78, 0x20, 0x00]);
});

test("notifications decode ASCII hex, and raw binary passes through", () => {
  assert.deepEqual(arr(decodeNotification(text("794D02"))), [0x79, 0x4d, 0x02]);
  assert.deepEqual(arr(decodeNotification(text("794d02"))), [0x79, 0x4d, 0x02]);
  assert.deepEqual(arr(decodeNotification([0x79, 0x4d, 0x02])), [0x79, 0x4d, 0x02]);
  assert.deepEqual(arr(decodeNotification(text("794"))), [0x37, 0x39, 0x34]);
  assert.deepEqual(arr(decodeNotification(text("794D0G"))), [0x37, 0x39, 0x34, 0x44, 0x30, 0x47]);
  const view = new DataView(text("1507").buffer);
  assert.deepEqual(arr(decodeNotification(view)), [0x15, 0x07]);
  assert.throws(() => decodeNotification("794D02"), TypeError);
});

test("parseNotification handles status, version, hardware, volume and odometer", () => {
  const status = parseNotification(text("796802"));
  assert.equal(status.type, "status");
  assert.equal(status.batteryRaw, 0x68);
  assert.equal(status.batteryVolts, 5.38);
  assert.equal(status.batteryPercent, 57);
  assert.equal(status.posture, 2);
  assert.equal(status.postureLabel, "Upright");

  const version = parseNotification(text("140F080C03"));
  assert.equal(version.type, "version");
  assert.equal(version.label, "2015-08-12 (build 3)");

  // The example from the official protocol README: 14 0E 02 1B 07.
  assert.equal(parseNotification(text("140E021B07")).label, "2014-02-27 (build 7)");

  const hardware = parseNotification(text("190203"));
  assert.deepEqual([hardware.type, hardware.voiceChipVersion, hardware.hardwareVersion], ["hardware", 2, 3]);

  assert.equal(parseNotification(text("1607")).level, 7);

  const odo = parseNotification(text("85000012F2"));
  assert.equal(odo.type, "odometer");
  assert.equal(odo.raw, 4850);
  assert.ok(Math.abs(odo.cm - 100) < 1e-9);
  assert.ok(Math.abs(odo.meters - 1) < 1e-9);

  // The same packet delivered as raw binary bytes.
  const rawStatus = parseNotification([0x79, 0x68, 0x02]);
  assert.equal(rawStatus.type, "status");
  assert.equal(rawStatus.posture, 2);
});

test("parseNotification handles LEDs, radar, clap, weight and unknown packets", () => {
  const chest = parseNotification(text("83FF800000"));
  assert.deepEqual([chest.type, chest.red, chest.green, chest.blue], ["chestLed", 255, 128, 0]);

  const head = parseNotification(text("8B00010203"));
  assert.deepEqual(head.leds, [0, 1, 2, 3]);

  const radarMode = parseNotification(text("0D04"));
  assert.equal(radarMode.type, "radarMode");
  assert.equal(radarMode.label, "Radar");

  const radar = parseNotification(text("0C02"));
  assert.equal(radar.type, "radar");
  assert.equal(radar.level, 2);

  const gesture = parseNotification(text("0A0C"));
  assert.equal(gesture.type, "gesture");
  assert.equal(gesture.label, "Sweep left");
  assert.equal(describeNotification(gesture), "Gesture: Sweep left");

  const clap = parseNotification(text("1F0101F4"));
  assert.deepEqual([clap.type, clap.enabled, clap.delayMs], ["clapStatus", true, 500]);

  assert.equal(parseNotification(text("81D3")).degrees, -45);
  assert.equal(parseNotification(text("812D")).degrees, 45);
  assert.equal(parseNotification(text("8203")).mode, 3);
  assert.equal(parseNotification(text("0F070A")).type, "detection");
  assert.equal(parseNotification(text("1A")).type, "shake");

  const unknown = parseNotification(text("FF01"));
  assert.equal(unknown.type, "unknown");
  assert.equal(unknown.code, 0xff);
  assert.equal(parseNotification(new Uint8Array([])), null);
});

test("battery calculation clamps at the documented 4.0-6.4 V range", () => {
  assert.deepEqual(
    [batteryFromRaw(0x4d).batteryVolts, batteryFromRaw(0x4d).batteryPercent],
    [4.0, 0]
  );
  assert.deepEqual(
    [batteryFromRaw(0x7c).batteryVolts, batteryFromRaw(0x7c).batteryPercent],
    [6.4, 100]
  );
  assert.equal(batteryFromRaw(0x00).batteryVolts, 4.0);
  assert.equal(batteryFromRaw(0xff).batteryPercent, 100);

  assert.equal(batteryLevel(0), "low");
  assert.equal(batteryLevel(19), "low");
  assert.equal(batteryLevel(20), "mid");
  assert.equal(batteryLevel(49), "mid");
  assert.equal(batteryLevel(50), "high");
  assert.equal(batteryLevel(100), "high");
});

test("command descriptions are readable", () => {
  assert.equal(hex([0x79, 0x68, 0x02]), "79 68 02");
  assert.equal(describeCommand([0x78, 0x0f, 0x55]), "Drive: forward 15/32, right 21/32");
  assert.equal(describeCommand([0x78, 0x30, 0x70]), "Drive: backward 16/32, left 16/32");
  assert.equal(describeCommand(setChestLedCommand(1, 2, 3)), "Chest LED: rgb(1, 2, 3)");
  assert.equal(describeCommand(stopSoundCommand()), "Stop sound");
  assert.equal(describeCommand(playSoundCommand(14)), "Play MiP — App (#14)");
  assert.equal(describeCommand(setGameModeCommand(5)), "Game mode: Default MiP");
  assert.equal(describeCommand(setRadarModeCommand("radar")), "Radar/gesture mode: Radar");
  assert.equal(
    describeCommand(driveDistanceCommand({ direction: "backward", distanceCm: 100, turnDegrees: -90 })),
    "Drive backward 100 cm, clockwise 90°"
  );
  assert.equal(describeCommand(turnCommand("left", 90, 12)), "Turn left 90° at speed 12/24");
  assert.equal(describeCommand(getUpCommand("back")), "Get up: from back");
  assert.equal(describeCommand([0x14]), "Get firmware version (0x14)");
  assert.equal(describeNotification(parseNotification(text("796802"))), "Status: 5.38 V (57%), Upright");
  assert.equal(describeNotification(parseNotification(text("140F080C03"))), "Firmware: 2015-08-12 (build 3)");
});

test("sound library has 106 numbered entries and sensible labels", () => {
  assert.equal(SOUNDS.length, 106);
  assert.deepEqual(SOUNDS.map((s) => s.index), Array.from({ length: 106 }, (_, i) => i + 1));
  assert.equal(SOUNDS[13].label, "MiP — App");
  assert.equal(SOUNDS[13].group, "Voice");
  assert.equal(SOUNDS[92].label, "Mood — Happy");
  assert.equal(SOUNDS[92].group, "Moods");
  assert.equal(SOUNDS[104].id, "SHORT_MUTE_FOR_STOP");
  assert.deepEqual(SOUND_GROUPS, ["Voice", "Moods", "Actions & games", "Beeps"]);
});

test("simulator answers queries in the robot's ASCII-hex notification format", async () => {
  const notifications = [];
  const sim = new MipSimulator({ onNotification: (bytes) => notifications.push(bytes) });
  assert.equal(await sim.connect(), "MiP Simulator");

  await sim.send(getStatusCommand());
  assert.equal(new TextDecoder().decode(notifications.at(-1)), "796802");
  assert.equal(parseNotification(notifications.at(-1)).postureLabel, "Upright");

  await sim.send(setVolumeCommand(3));
  await sim.send(getVolumeCommand());
  assert.equal(parseNotification(notifications.at(-1)).level, 3);

  await sim.send(getVersionCommand());
  assert.equal(parseNotification(notifications.at(-1)).label, "2015-08-12 (build 3)");

  await sim.send(getHardwareCommand());
  assert.equal(parseNotification(notifications.at(-1)).hardwareVersion, 3);

  await sim.send(getOdometerCommand());
  const before = parseNotification(notifications.at(-1)).cm;
  assert.ok(Math.abs(before - 1234.5) < 0.01);
  await sim.send(resetOdometerCommand());
  assert.equal(parseNotification(notifications.at(-1)).cm, 0);

  await sim.send(setChestLedCommand(255, 128, 0));
  await sim.send(Uint8Array.of(CMD.GET_CHEST_LED));
  const chest = parseNotification(notifications.at(-1));
  assert.deepEqual([chest.red, chest.green, chest.blue], [255, 128, 0]);

  await sim.send(setRadarModeCommand("radar"));
  await sim.send(Uint8Array.of(CMD.GET_GESTURE_RADAR_MODE));
  assert.equal(parseNotification(notifications.at(-1)).mode, 4);

  await sim.send(setClapEnabledCommand(true));
  await sim.send(setClapDelayCommand(750));
  await sim.send(Uint8Array.of(CMD.GET_CLAP_STATUS));
  const clap = parseNotification(notifications.at(-1));
  assert.deepEqual([clap.enabled, clap.delayMs], [true, 750]);

  await sim.disconnect();
  await assert.rejects(() => sim.send(stopCommand()), /not connected/);
});
