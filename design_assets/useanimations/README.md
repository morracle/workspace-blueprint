---
title: "useAnimations design notes"
status: draft
created: 2027-01-02
updated: 2027-01-02
tags: [design, motion, icons, accessibility, android]
skills: [useanimations]
---

# useAnimations

- **Source:** https://useanimations.com — [documentation](https://useanimations.com/documentation.md), [agent index](https://useanimations.com/llms.txt), [menu example](https://useanimations.com/icons/menu.md), [repository](https://github.com/useAnimations/react-useanimations).
- **License:** MIT for the icons and `react-useanimations`, including commercial use and modification. Attribution is optional; keep the license notice when redistributing the files themselves. [Terms](https://useanimations.com/licencing-and-terms.md).
- Discovered through [@csaba_kissi's X post](https://x.com/csaba_kissi/status/2138931345061715979); reviewed 2027-01-02.
- **Skill:** [skills/useanimations/SKILL.md](../../skills/useanimations/SKILL.md)

## What it is
300 line icons on 24 or 32 px artboards, each with one built-in micro-interaction. Available as a dependency-free React component, shadcn registry items, Lottie JSON, static SVGs, and ZIP bundles.

## Principles and patterns
- **Visual hierarchy:** Micro animations are short and single-purpose. They show a state change without adding text. Resting icons still read as static SVGs, with one SVG per state.
- **Motion:** Match the trigger to the meaning:
  - `loop`: continuous loaders and ambient status.
  - `click-toggle`: two states, such as menu/close or play/pause.
  - `click-replay`: feedback on each action, such as download or refresh.
  - `hover`: forward on enter, reverse on leave. `hover-loop` finishes its current cycle on leave. `hover-replay` restarts on each enter.
- **Layout:** The gallery groups icons into categories (navigation, action, media, and others) so people can browse by purpose. Icons default to 24 px and scale to any size.
- **Color:** Strokes follow `currentColor`, so text color, hover states, and dark mode carry over. Override with `strokeColor` or `fillColor`. Some icons draw gaps in the page background color; on custom backgrounds set `--ua-knockout`.
- **Interaction:** Keep the bundled default interaction unless another fits better. Under reduced motion, loops show their first frame, hover and replay do not play, and toggles switch immediately. Taps do not trigger hover animations. Autoplaying loops pause when off screen.
- **Component structure:** Animation data is separate from the player, and each icon is its own module. Application state can drive a toggle through the controlled `active` prop. The icon is decorative by default and goes inside a real labeled button.

## Code and downloads
```bash
npm install react-useanimations
npx shadcn@latest add https://useanimations.com/r/menu.json
```

```jsx
import UseAnimations from 'react-useanimations';
import heart from 'react-useanimations/lib/heart';

<UseAnimations
  animation={heart}
  size={32}
  render={(eventProps, animationProps) => (
    <button type="button" aria-label="Add to favorites" {...eventProps}>
      <span {...animationProps} />
    </button>
  )}
/>;
```

- Catalog for agents: https://useanimations.com/icons.json and https://useanimations.com/llms-full.txt.
- Files: `https://useanimations.com/icons/<id>.json` (Lottie), `https://useanimations.com/icons/<id>/<state>.svg`, `https://useanimations.com/icons/<id>.zip`.
- Outside React, wire up the interaction yourself and clean up on removal. Icons marked `requiresFullPlayer` use expressions that native Lottie players do not evaluate.
- No downloadable agent skill file was found; the site provides catalogs and Markdown docs instead.

## Adaptation notes (synthesis)
- **Nseet (native Kotlin, no AndroidX):** Prefer press and state-change triggers over hover, since the app is touch-first. Check any Lottie library's dependencies before adding it, or redraw a few icons as native drawables. Tint icons with the existing deep pine text colors, and check knockout gaps on translucent glass, where the background varies.
- **AGSL shaders:** Keep button icons crisp on a layer above decorative glass or shader effects. Reuse the same state to drive a shader pulse rather than adding an unrelated loop.
- **Jetpack Compose:** The docs show lottie-android Compose usage with JSON in `res/raw`. Hoist toggle state and bind it to the animation. Give icon-only buttons a `contentDescription`.
- **Multi-agent systems:** Have every agent look up icons in the same catalog and record the chosen icon id, so different agents do not invent different icon styles.
