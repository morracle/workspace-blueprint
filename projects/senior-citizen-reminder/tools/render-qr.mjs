#!/usr/bin/env node
// Renders a QR payload to a large, high-margin PNG locally (no online services).
import QRCode from "qrcode";

const [payload, outPath] = process.argv.slice(2);
if (!payload || !outPath) {
  console.error("Usage: node render-qr.mjs <payload> <output.png>");
  process.exit(1);
}

await QRCode.toFile(outPath, payload, {
  type: "png",
  width: 680,
  margin: 6,
  errorCorrectionLevel: "M",
  color: { dark: "#000000", light: "#FFFFFF" },
});
console.log("Wrote QR PNG -> " + outPath);
