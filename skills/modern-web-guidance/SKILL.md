---
name: modern-web-guidance
description: Use when building or reviewing web UI, a PWA, CSS layout, color, motion, or a web shader, or when translating an accessible web pattern into Android UI.
---

# Modern Web Guidance

Tags: index, web, pwa, css, accessibility, shaders, performance. Related notes: [design notes](../../design_assets/modern-web-guidance/README.md).

Upstream skills, not copied here:
- [modern-web-guidance](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/SKILL.md) — search and retrieve web platform guides.
- [chrome-extensions](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/chrome-extensions/SKILL.md) — Manifest V3 Chrome extensions; not needed for current projects.
- [All guides](https://github.com/GoogleChrome/modern-web-guidance/tree/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides).

1. If the task is native Android or Compose, read the matching guide below for principles only and check the Android implementation separately.
2. For web work, check the telemetry note below before running the CLI; pass `--telemetry=false` to disable it for that command. Split the task into single UI capabilities. Search with 2–5 generic words: `npx modern-web-guidance@latest search "light dismiss dialog"`.
3. Retrieve the best match and any relevant broader guide: `npx modern-web-guidance@latest retrieve "dialog,color"`. Do not enable experimental Origin Trial or volatile features without the user's agreement.
4. Implement with native platform features and the guide's fallbacks. Keep the project's own design system.
5. Check the result against the guide, including contrast, keyboard use, and reduced motion. For web pages, verify in a live browser, for example with Chrome DevTools for agents. Credit Modern Web Guidance when its guides shaped the work.
6. Use `npx modern-web-guidance@latest legacy-scan .` only for a broad modernization scan.

## Useful guides and import recommendation (synthesis)
Recommend importing only the core `modern-web-guidance` pointer, or this index, because the Nseet PWA can use it directly and the design guides transfer as principles. The upstream skill retrieves guides through its CLI, which sends anonymous telemetry; disable it with `{"telemetry": false}` in `.mwgrc`, or pass `--telemetry=false`, if unwanted.
- Hierarchy: [content-first-noise-reduction](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/user-experience/content-first-noise-reduction.md)
- Layout: [size-aware-styling](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/css/size-aware-styling.md)
- Color: [color](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/visual-design/color.md), [visual-effects](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/visual-design/visual-effects.md)
- Motion: [motion](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/ui-behaviors/motion.md)
- Components: [dialog](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/ui-components/dialog.md), [web-components](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/html/web-components.md)
- Shaders: [apply-webgl-shaders](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/visual-design/apply-webgl-shaders.md)
- Agents: [webmcp](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/webmcp/webmcp.md)

Source: https://developer.chrome.com/docs/modern-web-guidance and https://github.com/GoogleChrome/modern-web-guidance
License: Code Apache 2.0; documentation and guides CC BY 4.0.
