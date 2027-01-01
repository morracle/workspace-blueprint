// Pointer + keyboard control for the stove-top knob.

import {
  angleDelta, minutesForAngle, nextMinutes, pointerAngle,
  MIN_MINUTES, MAX_MINUTES,
} from './knob.js';

/**
 * Wire up the knob element.
 * options: { getMinutes(), setMinutes(minutes), canDrag() }
 * Returns a cleanup function.
 */
export function bindKnob(el, { getMinutes, setMinutes, canDrag = () => true }) {
  let lastAngle = null;
  let dragging = false;

  function angleFromEvent(event) {
    const rect = el.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    return pointerAngle(event.clientX - cx, event.clientY - cy);
  }

  function onPointerDown(event) {
    if (!canDrag()) return;
    if (event.button != null && event.button !== 0) return;
    dragging = true;
    el.setPointerCapture?.(event.pointerId);
    lastAngle = angleFromEvent(event);
    setMinutes(minutesForAngle(lastAngle));
    event.preventDefault();
  }

  function onPointerMove(event) {
    if (!dragging) return;
    const angle = angleFromEvent(event);
    const delta = angleDelta(lastAngle, angle);
    // Accumulate drag rotation so small circular movements feel natural.
    const rect = el.getBoundingClientRect();
    const radius = Math.max(1, Math.min(rect.width, rect.height) / 2);
    const arcDegrees = (Math.hypot(event.movementX || 0, event.movementY || 0) / radius) * (180 / Math.PI);
    if (Math.abs(delta) < 3 && arcDegrees < 0.2) return;
    lastAngle = angle;
    const current = getMinutes();
    // Map rotation delta to minutes: 270° sweep spans 115 minutes (5..120).
    const perDegree = (MAX_MINUTES - MIN_MINUTES) / 270;
    const next = clampStep(current + delta * perDegree);
    if (next !== current) setMinutes(next);
    event.preventDefault();
  }

  function onPointerUp(event) {
    if (!dragging) return;
    dragging = false;
    lastAngle = null;
    el.releasePointerCapture?.(event.pointerId);
  }

  function onKeyDown(event) {
    if (!canDrag()) return;
    const current = getMinutes();
    let next = null;
    switch (event.key) {
      case 'ArrowRight':
      case 'ArrowUp':
        next = nextMinutes(current, 1);
        break;
      case 'ArrowLeft':
      case 'ArrowDown':
        next = nextMinutes(current, -1);
        break;
      case 'PageUp':
        next = nextMinutes(nextMinutes(nextMinutes(current, 1), 1), 1);
        break;
      case 'PageDown':
        next = nextMinutes(nextMinutes(nextMinutes(current, -1), -1), -1);
        break;
      case 'Home':
        next = MIN_MINUTES;
        break;
      case 'End':
        next = MAX_MINUTES;
        break;
      default:
        return;
    }
    event.preventDefault();
    if (next != null && next !== current) setMinutes(next);
  }

  el.addEventListener('pointerdown', onPointerDown);
  el.addEventListener('pointermove', onPointerMove);
  el.addEventListener('pointerup', onPointerUp);
  el.addEventListener('pointercancel', onPointerUp);
  el.addEventListener('keydown', onKeyDown);

  return () => {
    el.removeEventListener('pointerdown', onPointerDown);
    el.removeEventListener('pointermove', onPointerMove);
    el.removeEventListener('pointerup', onPointerUp);
    el.removeEventListener('pointercancel', onPointerUp);
    el.removeEventListener('keydown', onKeyDown);
  };
}

function clampStep(value) {
  const stepped = Math.round(value / 5) * 5;
  return Math.min(MAX_MINUTES, Math.max(MIN_MINUTES, stepped));
}
