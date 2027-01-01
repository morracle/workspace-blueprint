# STATE — Robotics (WowWee MiP)

Updated: 2027-01-01

> Durable memory for this project. Moved here from `projects/STATE.md` on 2027-01-01 (ICM alignment); the text below is unchanged. `projects/STATE.md` is now a short index.

## Now
- `robotics/` — WowWee MiP research + Windows BLE controller. User confirmed the controller works well on the real MiP (2026-12-29). Added a header battery gauge and an append-only `mip-controller.log` in the project folder; 16/16 tests pass.

## Project

| Project | What | Status | Next step |
|---|---|---|---|
| `robotics` | WowWee MiP: firmware/control research + Windows BLE controller | active — real-robot tested; battery gauge + file log added | Use it with the real MiP and report anything that differs from the simulator |

## Open threads
- Watch the battery gauge on the real MiP (it refreshes on connect and every 30 s) and skim `mip-controller.log` after a session.
- Optional spot checks from `robotics/RESEARCH.md` §6: turn angle/direction, radar/gesture toasts, disconnect behaving like leaving app mode.
- Firmware: decide whether to pursue a stock image / UART-ESP32 mod later; nothing flashed.
- Optional: package the controller as an installed PWA or a native Python/bleak window app.

## Decisions
- 2026-12-28 — Controller built as a zero-install Web Bluetooth app served from localhost (Edge/Chrome on Windows) with a built-in simulator and Node tests.
- 2026-12-29 — Log file: the local server appends browser TX/RX/info/error lines to `projects/robotics/mip-controller.log` via a token-protected `POST /api/log`; the page's Clear button only clears the browser view.
- 2026-12-29 — Battery gauge added to the header (icon fill, percent, volts; green ≥ 50%, amber 20–49%, blinking red < 20%), fed by `0x79` status replies.
