// Tiny DOM helpers.

export function $(id) {
  return document.getElementById(id);
}

export function setHidden(el, hidden) {
  if (el) el.hidden = Boolean(hidden);
}

/** Create an element with class, text and attributes. */
export function el(tag, { className, text, attrs, html } = {}) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text != null) node.textContent = text;
  if (html != null) node.innerHTML = html;
  if (attrs) {
    for (const [name, value] of Object.entries(attrs)) {
      if (value == null || value === false) continue;
      node.setAttribute(name, value === true ? '' : String(value));
    }
  }
  return node;
}

/** Read a JSON value from localStorage without throwing. */
export function readJson(storage, key, fallback) {
  try {
    const raw = storage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw);
  } catch {
    return fallback;
  }
}

export function writeJson(storage, key, value) {
  try {
    storage.setItem(key, JSON.stringify(value));
  } catch {
    // Storage full or blocked: keep the app usable in memory.
  }
}
