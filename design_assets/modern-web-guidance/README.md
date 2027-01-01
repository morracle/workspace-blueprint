---
title: "Modern Web Guidance design notes"
status: draft
created: 2027-01-02
updated: 2027-01-02
tags: [design, web, css, accessibility, motion, layout, color, pwa]
skills: [modern-web-guidance]
---

# Modern Web Guidance

- **Source:** https://developer.chrome.com/docs/modern-web-guidance — [repository](https://github.com/GoogleChrome/modern-web-guidance), [upstream skill](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/SKILL.md).
- **License:** Software code is Apache 2.0. Documentation and guide content under `guides/` are CC BY 4.0, which requires attribution. Some documentation derives from MDN and web standards bodies. [License section](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/README.md).
- Discovered through [@csaba_kissi's X post](https://x.com/csaba_kissi/status/2138931345061715979); reviewed 2027-01-02.
- **Skill:** [skills/modern-web-guidance/SKILL.md](../../skills/modern-web-guidance/SKILL.md)

## What it is
Agent skills that retrieve targeted web platform guides, code patterns, gotchas, and browser compatibility advice. The X post mentions 284 guides; the Chrome page describes 200+. The cloned repository snapshot contains 217 Markdown guide files in `skills/modern-web-guidance/guides`, so counts differ by source. The CLI sends anonymous usage telemetry unless disabled with `--telemetry=false` or `{"telemetry": false}` in `.mwgrc`.

## Principles and patterns
- **Visual hierarchy:** Put content first and keep the surrounding frame small. Move secondary actions into popovers or drawers. Reserve blocking dialogs for consequential actions such as deleting data or paying, and reserve space for media so content does not jump. ([content-first-noise-reduction](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/user-experience/content-first-noise-reduction.md))
- **Layout:** Adapt a component to its own available width with container queries. Default to a stacked layout and switch to a row when there is more room. ([size-aware-styling](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/css/size-aware-styling.md))
- **Color:** Never show state by color alone; add text, an icon, or a shape. Keep contrast at 4.5:1 for normal text and 3:1 for large text, icons, and control boundaries. Over a gradient, check contrast at every color stop. Prefer existing design tokens to generating new tints. ([color](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/visual-design/color.md), [visual-effects](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/visual-design/visual-effects.md))
- **Motion:** Prefer animating `opacity` and `transform`. Give users a way to pause persistent auto-running motion; reduced-motion support alone is not enough. Keep the final state visible when animation is off, and tune reduced motion per animation rather than shortening everything globally. ([motion](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/ui-behaviors/motion.md))
- **Interaction:** Use native elements and APIs before custom JavaScript: `<dialog>`, the Popover API, and CSS Anchor Positioning. Support progressive enhancement with lightweight fallbacks for browsers that lack a feature.
- **Component structure:** A plain HTML element with CSS is better than a custom element when only appearance changes. Build a custom component when it needs encapsulated state or behavior the native element lacks, and wrap native controls instead of rebuilding their accessibility. ([web-components](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/html/web-components.md))
- **Shaders:** In the WebGL guide, check browser support, allocate textures once and reallocate only on size change, upload again only when content changes, and keep hit-testing and accessibility bounds aligned with the rendered effect. ([apply-webgl-shaders](https://github.com/GoogleChrome/modern-web-guidance/blob/f86bda736bdb4cf7391e097b74adb0c2c8b700d0/skills/modern-web-guidance/guides/visual-design/apply-webgl-shaders.md))

## Install and code patterns
```bash
npx modern-web-guidance@latest install
npx modern-web-guidance@latest search "animate a dialog modal backdrop"
npx modern-web-guidance@latest retrieve "animate-to-from-top-layer"
```

Container query example, condensed from the size-aware styling guide:
```css
.card-container { container-type: inline-size; }
.card { display: flex; flex-direction: column; gap: 1rem; }
@container (min-width: 400px) {
  .card { flex-direction: row; align-items: center; }
}
```

## Adaptation notes (synthesis)
- **Nseet (native Kotlin, no AndroidX):** Apply the web guides directly to the Nseet PWA. For the native app, treat them as principles only. Check text contrast over the lightest and darkest parts of the deep pine glass, keep the next reminder as the main content, and put secondary settings behind another screen or menu.
- **AGSL shaders:** Keep the actual native controls and their touch and TalkBack bounds aligned with any shader distortion. Reuse graphics resources, redraw only when needed, and provide a plain static fallback.
- **Jetpack Compose:** Store colors and spacing as shared theme tokens. Change card layouts according to the card's available width, pair status colors with labels or icons, and animate alpha and transforms where possible.
- **Multi-agent systems:** Give each agent only the guide it needs for its task instead of loading a whole catalog. Record shared browser and accessibility targets once in the project's context file.
