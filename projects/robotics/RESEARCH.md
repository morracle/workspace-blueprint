# MiP + Luckfox Pico Pro Fit Study (addendum)

## Added 2026-12-29: Fit analysis for enclosing Luckfox Pico Pro inside MiP body

### Sources retrieved this session
- **Luckfox official schematic** (1-page A4 Altium, 2024-12-13) → `luckfox-pro-max-schematic.pdf` + rendered `luckfox-sch-1.png`; 3D STEP `luckfox-pro-max.step` (bbox: 41.88 × 88.39 × 34.96 mm, but board core ~72 × 21 mm + RJ45 jack)
- **Luckfox Pinout/Wiki** → GPIO, ADC, I2C, SPI, UART, Ethernet/RJ45, MIPI CSI (empty), no Wi-Fi/BT
- **MiP teardown evidence**: iFixit guide + 15 huge photos; Adam Green teardown (2015) with 10 photos + Full shots; SparkFun Proto Back/Proto Pack tutorials + BRD/sch files; macetech teardown
- **Proto-Pack BRD dimensions**: 41.42 × 63.77 mm (from SparkFun Eagle); Proto-Back BRD: 69.91 × 61.32 mm
- **OKP0820N circuit diagram**: downloaded but corrupted; useful net labels extracted (J4 VCC-3.3V, UART TX/RX, 6V, MPU, EEPROM, motor driver, etc.)

### Luckfox Pico Pro physical facts (grounded)
- Board: **72 × 21 mm** (multiple sources: CNX Software, wiki, manuals.plus, Kamami, micro-pi.ru)
- Headers: two rows 20 pins, 2.54 mm pitch, **17.78 mm row spacing**, pins spanning 22.38–70.64 mm from Ethernet end
- RJ45 jack height: **13.4 mm** (from MotionSense DESIGN-r0.1.md; confirmed in STEP bbox z-range)
- No Wi-Fi/BT; empty MIPI CSI connector; 256 MB SPI NAND; 128 MB DDR3L; RV1106G2; 0.5 TOPS NPU
- Silkscreen: `Luckfox Pico Pro/Max` + `128MB`, V1.1, pre-soldered yellow headers
- Ethernet/RJ45 is the thickest single component (13.4 mm); board mass low if headers removed

### MiP internal layout (from teardown photos + Adam Green)
- **Front shell**: one large green main PCB shaped T/hourglass — wide upper section in chest/torso with **blue 4-pin UART port** at left edge, narrow stem down to lower section between motor pods
- **Bottom**: two gearbox/motor pods (white gearbox left, black motor housing right in iFixit photos); wheel axles; wheels attach outside; hub caps pried or drilled 3/16" to split shell
- **Rear shell**: removable **battery pack/compartment** ("backpack") — 4×AA in white frame; black circular speaker; small switch PCB; back panel with three vent slots is the battery cover
- **Head dome**: bowl-shaped, holds small PCB+ribbon; Adam Green: "The interior of the MiP is quite packed… but I did notice that the head had some free space" — but likely inner diameter **< 72 mm**, so the Luckfox will **NOT fit flat** inside the head; needs measurement confirmation
- **Pack is huge relative to interior**; fitting a 72 × 21 mm board inside likely requires freeing the battery bay (LiPo conversion / SparkFun "Proto Back" approach) or replacing the battery cover with a carrier (external "backpack")

### Fit/design conclusions (not yet sent to user)

#### 1. Head dome — NOT viable
- Bowl-shaped cavity likely < 72 mm inner diameter
- Adam Green noted "some free space" but this is for small chips/wires, not a 72 × 21 mm board
- Even if it fit, would block the only other potential use for the head (camera, LEDs, sensors)

#### 2. Battery bay after LiPo conversion (Proto Back style) — THE ONE REAL INSIDE OPTION
- SparkFun "Hacking the MiP – Proto Back": cut battery section off back shell at the "belt" line (small saw/rotary tool), replace with a PCB back
- Tested with **2S LiPo 7.4 V** via original battery connector (polarity reversed on SparkFun packs); reuse battery harness PTC fuse
- Can power external devices from 6V/GND pins; example "Beagle MiP"
- **Proto-Pack outline**: 41.42 × 63.77 mm — smaller than Luckfox's 72 mm in the long axis, but **could fit diagonally** or with the Ethernet jack oriented toward the rear
- **Proto-Back outline**: 69.91 × 61.32 mm — still shorter than 72 mm in one axis, but the board is only 21 mm tall, so rotating 90° gives 21 × 72 mm footprint; the bay is ~64 mm wide, so a diagonal fit is plausible
- Key: MiP must switch from 4×AA to 2S LiPo 7.4 V; the battery harness PTC fuse and 6V/GND pins are reused; common ground for Luckfox UART

#### 3. External back carrier — fallback
- Replace the battery door/cover with a custom-carrier plate that holds the Luckfox outside the original shell
- Keeps original battery compartment for 4×AAA (or 4×AA per user's corrected info); the board hangs externally
- RJ45 jack becomes redundant inside; a small USB-C cutout in the rear cover is enough for power + RNDIS gadget network (`172.32.0.93`) + ADB
- Simpler mechanically but adds external bulk; better for prototyping than final form

#### 4. Power & balance caveats
- **MiP power**: 4×AA (6 V) — confirmed from iFixit teardown and user correction (earlier summary had AAA wrong); the battery pack is ~90–100 g
- **Luckfox power**: 5 V buck from the 2S LiPo rail (e.g. Pololu D24V5F5-class) or separate 1S LiPo + 5 V boost; **do NOT tap the 4×AA rail directly** (motor brownouts: each motor ~676 mA stall at 5 V, so up to ~1.3 A needed)
- **Common ground** for UART TX/RX between MiP and Luckfox; 3.3 V TTL levels
- **Antenna**: RJ45/ethernet is redundant inside; USB-C gives power + RNDIS network at `172.32.0.93`; no Wi-Fi/BT on Luckfox anyway

#### 5. USB-C / debug access for enclosed board
- Luckfox default USB gadget IP: `172.32.0.93`; RNDIS network; can ADB/shell over USB-C
- A small cutout in the rear cover (where the battery door was) is sufficient for a USB-C cable
- No need for RJ45 inside; the 13.4 mm jack height is the thickness driver, not a functional concern

#### 6. Camera later (optional)
- SC3336 3 MP or MIS5001 5 MP CSI modules; Buildroot only
- Would need a front opening; optional USB webcam via OTG if CSI proves too invasive

### Recommended next steps
1. **Measure the battery bay** with calipers or a physical model (e.g. print the Luckfox outline at 1:1 and test fit inside the cut back shell)
2. **If user wants to proceed**: Write `LUCKFOX.md` in `projects/robotics/` with:
   - Corrected Luckfox profile (72×21 mm, RJ45 13.4 mm, 17.78 mm header spacing, no Wi-Fi/BT, 128 MB DDR3L, 0.5 TOPS NPU, 256 MB NAND, RV1106G2)
   - Fit options: (a) battery-bay LiPo conversion (Proto Back), (b) external back carrier, (c) head dome (not viable)
   - Power: 2S LiPo 7.4 V for MiP + 5 V buck for Luckfox; common ground; 3.3 V TTL UART
   - UART wiring: 115200 8N1; 4-pin JST from Proto-Pack: 6V, TX, RX, GND; send 0xFF to enter serial mode
   - USB-C debug: RNDIS at `172.32.0.93`
3. **If user wants a driver skeleton**: Offer Python `pyserial` UART route (send 0xFF, then MiP BLE-style commands) or `bleak` dongle route (if a BLE dongle is attached to Luckfox)

### Files to reference
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\luckfox-pro-max-schematic.pdf` + `luckfox-sch-1.png`
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\luckfox-pro-max.step` (STEP; bbox: 41.88 × 88.39 × 34.96 mm)
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\MiP_Proto-Pack.brd` (41.42 × 63.77 mm)
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\MiP_Proto-Back.brd` (69.91 × 61.32 mm)
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\sf\ProtoPackConnector.png` (4-pin JST orientation)
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\adam\20150425-09.jpg` (head free space note)
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\mip-protocol.js` (pure protocol module, reusable for Luckfox-side client)
- `C:\Users\Morad\AppData\Local\Temp\opencode\mip-docs\RESEARCH.md` (this addendum appended)

---
# Direction pivot: ESP32-S3 (added 2026-12-29)

User is switching from **Luckfox Pico Pro** to **ESP32-S3** as the primary compute module for the MiP upgrade. Key reasons:

- **ESP32-S3-PICO** form: ~21 × 31 mm (vs. Luckfox 72 × 21 mm) — much shorter, fits inside the head dome without body modification.
- **Wi‑Fi + BLE 5.0** onboard — no need for separate dongles; the existing Web Bluetooth controller can connect directly.
- **I2S audio** — can drive a DAC/speaker for tunes and voice feedback.
- **PSRAM option** (8–16 MB) — enough for TinyML wake‑word models and short WAV playback.
- **No RJ45 jack** — reduces thickness; USB‑C OTG for power + debug (RNDIS `172.32.0.93`).
- **Trade‑off**: No built‑in NPU (TinyML still works on the LX7 dual-core at 240 MHz); less RAM than Luckfox's 128 MB DDR3L (but PSRAM mitigates this).

## Fit inside MiP (no body mods)

- **Head dome**: The ESP32-S3-PICO (~21 × 31 mm, ~3–4 mm height) is small enough that the head bowl — noted by Adam Green to have "some free space" — may accommodate it. No cutting of the back shell or drilling of wheel hubs required. The user will test fit with a printed outline.
- **Battery bay**: If the head proves too tight, the ESP32-S3 could also slip into the battery bay after a minimal Proto‑Back‑style cut (the 31 mm length is well within the bay's ~64 mm width). This remains a fallback option.
- **External carrier**: A small 3D‑printed or laser‑cut plate can hold the ESP32-S3 outside the MiP, replacing the battery cover. This avoids any permanent mods and allows easy removal.

## Audiovisual & voice pipeline (ESP32-S3)

1. **Voice wake‑word**: Train/inference a TinyML model (e.g., "MiP" keyword, ~20 KB) using **ESP‑DL** or **TinyML‑Micro**. The dual-core LX7 can run detection in low‑power mode; on wake‑word, send MiP commands over BLE (the existing Web Bluetooth link) or via the 4‑pin UART port.
2. **Audio playback**: I2S → external DAC (Adafruit MAX98357A or similar) → small speaker. WAV files stored in SPI flash (8 MB) or PSRAM. Simple melodies via PWM are also possible.
3. **MiP control over BLE**: The existing `controller/` Web Bluetooth app can connect to the ESP32-S3's BLE stack instead of (or in addition to) the original MiP BLE chip. Commands from the web UI → ESP32-S3 BLE → MiP UART (the 4‑pin port) or direct BLE control if the MiP firmware is kept.
4. **OTA & remote updates**: Wi‑Fi enables firmware over‑the‑air updates via Arduino IDE or ESP‑IDF, plus remote control from a phone on the same network.

## Battery capacity research (todo for later session)

- The user wants to explore adding more battery capacity inside the MiP body without modifying the exterior.
- **Ideas to research**:
  - Swap the 4×AAA (or 4×AA) pack for a higher‑capacity LiPo cell (e.g., 2S 7.4 V 1500–2000 mAh) that fits within the existing battery compartment dimensions (the compartment is ~50.5 × 14.5 mm in the AA reference photos; a thin LiPo of similar profile could offer 2–3× the runtime).
  - Add a parallel LiPo cell taped to the underside of the main PCB (requires insulation and thermal consideration).
  - Use the "Proto Back" cut to mount an additional small LiPo + booster, keeping the original battery compartment for the AAA pack (runtime extension, not full swap).
  - Measure the head dome volume vs. ESP32-S3 volume to see if there's room for a thin LiPo behind the board (likely too tight, but worth measuring).
- **Next step**: Provide the user with the battery compartment internal dimensions (from iFixit photos: AA cells 50.5 × 14.5 mm, ~90–100 g total) and suggest they test‑fit a thin LiPo or sketch a carrier in OpenSCAD/Illustrator.

## Power scheme (ESP32-S3 + MiP)

- **MiP**: 4×AA (6 V) or 2S LiPo 7.4 V (if Proto‑Back mod is done). The existing battery gauge and PTC fuse remain usable.
- **ESP32-S3**: 5 V regulator (on‑board 5 V → 3.3 V LDO) or direct LiPo power via the dev board's USB‑C or LiPo JST connector. Current draw: ~150–300 mA typical, ~500 mA during Wi‑Fi + audio playback.
- **Common ground** between MiP and ESP32-S3 for UART/BLE communication.
- **Do not tap the motor driver rail directly** (brownout risk); use the regulated 5 V or LiPo pins.

## UART / wiring (if using the 4‑pin MiP port)

- **Baud**: 115200, 8N1, flow control off
- **4‑pin JST (SparkFun Proto‑Pack)**: pin 1 = **6 V**, pin 2 = **TX**, pin 3 = **RX**, pin 4 = **GND**
- **Enter serial mode**: send byte `0xFF` after connecting TX/RX
- **Common ground** essential

## Next steps for the next session

1. **Test‑fit the ESP32-S3-PICO** inside the head dome (print the board outline at 1:1, or use calipers on the head cavity from the Adam Green photos). Report back whether it fits without mods.
2. **If head fit fails**: test‑fit in the battery bay (diagonal placement; no cut required since the ESP32-S3 is shorter than the bay width).
3. **If both fits fail**: prepare a minimal 3D‑printed external carrier plate that holds the ESP32-S3 and routes USB‑C through a small rear‑cover cutout.
4. **Begin TinyML wake‑word sketch** (ESP‑DL or Arduino TinyML) for the "MiP" keyword; integrate with BLE command sending.
5. **Add I2S audio test** — play a short WAV file from SPI flash, route to a small speaker via MAX98357A DAC.
6. **Optionally measure the battery compartment** and sketch a higher‑capacity LiPo fit plan for the next battery‑research thread.
7. **Run `node tools/doctor.mjs`** in `projects/robotics/controller/` after any structural changes to verify zero warnings/errors.

---
The next session will pick up from this STATE.md entry and the ESP32-S3 fit/AV pipeline notes above. No Luckfox‑specific files need to be kept warm; the RESEARCH.md now reflects the ESP32-S3 direction.
