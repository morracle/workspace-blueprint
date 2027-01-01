---
name: useanimations
description: Use when choosing or adding animated icons, defining micro-interactions for icon buttons, or moving an icon design to Android or Compose.
---

# useAnimations

Tags: icons, motion, react, lottie, android, compose, accessibility. Related notes: [design notes](../../design_assets/useanimations/README.md).

1. Define what the control does and whether it has one or two lasting states.
2. Find an icon by keyword in https://useanimations.com/icons.json, then read `https://useanimations.com/icons/<id>.md`.
3. Keep its default interaction unless the control needs another: `click-toggle` for two states, `click-replay` for action feedback, `loop` only for ongoing status.
4. On the web, run `npm install react-useanimations` and import only needed icons from `react-useanimations/lib/<name>`, or add one with `npx shadcn@latest add https://useanimations.com/r/<id>.json`.
5. On Android, download the Lottie JSON or static SVGs. Avoid icons with `requiresFullPlayer` for native players, which do not evaluate expressions. See the adaptation notes for Nseet and Compose.
6. Inherit the surrounding text color. On custom backgrounds, set the knockout color (`--ua-knockout` on the web).
7. Put clickable icons inside a real control with an accessible label, and expose toggle state. Drive controlled toggles from application state.
8. Check the result with reduced motion and on touch input; every state must still be understandable without animation.

The workflow above is a summary written for this workspace.

Source: https://useanimations.com and https://useanimations.com/documentation.md
License: MIT (useAnimations icons and react-useanimations); keep the license notice when redistributing the files.
