---
title: "Robotics — WowWee MiP"
status: draft
created: 2026-12-28
updated: 2026-12-29
tags: [robotics, mip, bluetooth, windows, firmware]
---

# Robotics — WowWee MiP

A project around the **WowWee MiP** ("Mobile Inverted Pendulum") self-balancing toy
robot: what we can do with its firmware, and a Windows app to drive and talk to it.

- **Research notes (firmware + protocol + sources):** [`RESEARCH.md`](RESEARCH.md)
- **Controller app:** [`controller/`](controller/) — open `controller/index.html`
  through the bundled local server (below)
- **Bluetooth log file:** [`mip-controller.log`](mip-controller.log) — append-only
  text log of every controller session, written by the local server

## Status at a glance

| Area | State |
|---|---|
| Talk to MiP from Windows | ✅ Controller built: Web Bluetooth app in Edge/Chrome, no install |
| Tested without a robot | ✅ Protocol, simulator and server tests pass (`node --test`), plus a headless-Edge end-to-end check of the Simulate flow |
| Tested on a real MiP | ✅ User confirmed it works with the physical MiP (2026-12-29); optional spot checks are in `RESEARCH.md` §6 |
| Stock firmware update | ⚠️ Possible in principle (official BLE bootloader service), but no firmware image and no working official app path confirmed |
| Custom firmware | ❌ No open-source MiP firmware found; main MCU is a Nuvoton NM05716LDN (M051 family, ARM Cortex-M0) with an undocumented SWD footprint |
| Hardware mods | ✅ UART port (115200 8N1) is the safe documented route; SWD pads exist but are a last resort |

## Quick start (Windows)

Requires Node.js (already installed on this PC) and Microsoft Edge or Google Chrome.

```powershell
cd projects/robotics/controller
node server.mjs --open        # serves http://127.0.0.1:8787 and opens Edge
```

Or double-click `controller/start-mip-controller.cmd`.

1. Turn MiP on (fresh batteries; it should stand and light up).
2. Click **Connect MiP**, pick the robot in the Bluetooth chooser (it shows as
   `WowWee-MiP-xxxxx`), click **Connect**.
   If MiP does not appear, click **Show all devices** and pick it from the full list.
3. Use the joystick (mouse/touch) or **W/A/S/D** / arrow keys. Release to stop.
   The big red **STOP** button (or **Esc**) works at any time.
4. No robot nearby? Click **Simulate** to try every control against a fake MiP.

The page uses Web Bluetooth, which the browser only exposes on `localhost` or HTTPS,
so keep using the `http://127.0.0.1:8787` address (do not double-click `index.html`).

### If the robot does not connect

- **Not listed / empty chooser:** make sure MiP is on and not still connected to a
  phone or tablet (one BLE link at a time). Try **Show all devices**.
- **Still failing:** pair it once in Windows *Settings → Bluetooth & devices → Add
  device → Bluetooth* (name `WowWee-MiP-xxxxx`, PIN `0000`), then reload the page and
  connect again.
- **Drops mid-drive:** batteries are usually the cause; MiP sags and the link dies.
  Check the battery gauge in the top bar, the Bluetooth log (bottom right), or
  `mip-controller.log` for the error line.
- **Connected but nothing moves:** press **STOP**, then try the joystick again; the
  first command after connecting switches MiP to app mode (`76 01`).

## What the controller does

- **Drive:** joystick + keyboard, speed limit, 50 ms held-drive cadence, stop on release.
- **Actions:** get up, fall over, game modes, radar/gesture mode, clap detection, sleep.
- **Lights:** chest RGB colour + flash, four head LEDs.
- **Sound:** volume 0–7, all 106 voice/mood/action sounds.
- **Precision:** drive distance (cm) with turn angle, turn left/right by angle, odometer.
- **Battery gauge:** a battery icon with percent and voltage in the top bar (green ≥ 50%,
  amber 20–49%, blinking red under 20%). It refreshes whenever a status reply arrives:
  on connect, then on the 30-second status poll (the protocol allows at most one status
  request per 30 s). The Battery tile in the telemetry strip shows the same reading.
- **Diagnostics:** posture, firmware date, hardware version, raw TX/RX log in the
  browser and in `mip-controller.log`.

## Bluetooth log file

Every line shown in the on-screen Bluetooth log is also appended to:

```
projects/robotics/mip-controller.log
```

- The server creates it on first start and prints its full path in the server window.
- Each line is timestamped in UTC, e.g. `2026-12-28T22:05:11.204Z TX   78 1A 00 — Drive: forward 26/32`.
- The log is append-only: each server start adds a header, and the **Clear view**
  button in the page only clears the on-screen log (a marker line is written to the
  file).
- Watch it live from the `projects/robotics` folder while the controller runs:

  ```powershell
  Get-Content .\mip-controller.log -Wait -Tail 30
  ```

- To start a fresh file, stop the server window and delete `mip-controller.log`; the next
  start recreates it.
- The page appends lines through `POST /api/log` on the local server using a per-run
  token from `GET /api/session`; other web pages cannot write to the file.

## Controller commands

```powershell
cd projects/robotics/controller
node --test                       # protocol + simulator + server tests (zero dependencies)
node server.mjs --port 8787       # local server, no browser launch
node server.mjs --open            # serve and open in Edge/Chrome
node server.mjs --help            # options
```

### Files

| File | Purpose |
|---|---|
| `index.html`, `styles.css`, `app.js` | The controller UI (battery gauge, controls, log view), Web Bluetooth transport, simulator mode |
| `mip-protocol.js` | Pure protocol module: command encoders, notification parser, battery level, sound list, descriptions (browser + Node) |
| `mip-simulator.js` | Fake MiP that answers like the real robot, used by **Simulate** and the tests |
| `server.mjs` | Zero-dependency static server on `127.0.0.1` (needed for Web Bluetooth's secure context) plus the local log-file endpoint |
| `start-mip-controller.cmd` | Double-click launcher (runs `node server.mjs --open`) |
| `tests/mip-protocol.test.mjs` | Protocol, simulator and battery-level tests |
| `tests/server.test.mjs` | Server tests: session token, log-file validation, static-file guards |

Code style: ES modules, no build step, no npm dependencies. Keep protocol logic in
`mip-protocol.js` so it stays testable without a browser or robot.

## Safety notes

- MiP is a small balancing robot: run it on the floor, away from stairs and cables.
- Use fresh batteries. Low battery makes it fall, drop connections, or misbehave.
- **Nothing here flashes firmware.** Do not attempt a firmware write without a
  verified stock image and a recovery plan; a bad image can brick the main MCU.
- Opening the shell means prying out glued wheel-hub plugs; the UART and SWD pads are
  inside. Do that at your own risk and with the battery removed.

## Next steps

1. Use it with the real robot; if anything behaves differently from the simulator
   (turn direction/angle, low-battery readings), check `mip-controller.log` and adjust
   the flagged spots in `RESEARCH.md` §2.
2. Optional: install the page as an Edge app (Apps → Install this site as an app) or
   build a native Python/`bleak` desktop version.
3. If firmware modding is still interesting: look for a stock image first, then the
   UART-ESP32 route (keeps stock firmware, adds Wi-Fi/autonomy), then SWD readout as a
   last resort. See `RESEARCH.md` for details and sources.
