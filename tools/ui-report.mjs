// Extracts every node from a uiautomator dump into a UTF-8 text report.
// Usage: node tools/ui-report.mjs <input.xml> <output.txt>
import { readFileSync, writeFileSync } from "node:fs";

const [, , inFile, outFile] = process.argv;
if (!inFile || !outFile) {
  console.error("usage: node ui-report.mjs <input.xml> <output.txt>");
  process.exit(2);
}
const xml = readFileSync(inFile, "utf8");
const re = /<node\b([^>]*)\/?>(?:<\/node>)?/g;
let m;
const lines = [];
let i = 0;
while ((m = re.exec(xml))) {
  const attrs = m[1];
  const get = (name) => {
    const mm = attrs.match(new RegExp(name + '="([^"]*)"'));
    return mm ? mm[1] : "";
  };
  const text = get("text");
  const desc = get("content-desc");
  const bounds = get("bounds");
  const clickable = get("clickable");
  const scrollable = get("scrollable");
  const cls = get("class").split(".").pop();
  if (!text && !desc && clickable !== "true" && scrollable !== "true") continue;
  lines.push(
    `#${i} ${cls} click=${clickable} scroll=${scrollable} ${bounds}` +
      (text ? ` TEXT=${text}` : "") +
      (desc ? ` DESC=${desc}` : "")
  );
  i++;
}
writeFileSync(outFile, lines.join("\n"), "utf8");
console.log(`wrote ${lines.length} nodes -> ${outFile}`);
