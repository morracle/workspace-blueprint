package com.nseet.app

/**
 * Colour identity for concurrent reminders (2027-01-02).
 *
 * Every active reminder owns a colour slot, stored on the reminder, so its colour
 * stays the same for as long as it runs even when other reminders finish. A new
 * reminder takes the lowest slot no active reminder is using, so the second
 * reminder always differs from the first. Slots past the end of the palette wrap
 * around (slot 8 uses colour 0 again).
 *
 * Pure Kotlin (no Android imports) so the JVM unit tests can cover it.
 */
object ReminderColors {
    const val NO_SLOT = -1

    /** Dark glass palette: mint, gold, then six more hues. All >= 8.9:1 on #081717. */
    val DARK: IntArray = intArrayOf(
        0xFF6CD9CF.toInt(), // mint
        0xFFFFD06A.toInt(), // gold
        0xFF8FC1FF.toInt(), // sky blue
        0xFFFF9B85.toInt(), // coral
        0xFFD7B3FF.toInt(), // lavender
        0xFFB8E986.toInt(), // lime
        0xFFFFA6DC.toInt(), // pink
        0xFFFFB870.toInt(), // orange
    )

    /** Light mode: darker shades of the same eight hues, all >= 7:1 on #E6F2EE. */
    val LIGHT: IntArray = intArrayOf(
        0xFF08574C.toInt(),
        0xFF6E4800.toInt(),
        0xFF174A96.toInt(),
        0xFF8A2A16.toInt(),
        0xFF5A339E.toInt(),
        0xFF2A540B.toInt(),
        0xFF8C1F64.toInt(),
        0xFF783B08.toInt(),
    )

    val size: Int get() = DARK.size

    /** Palette index for a slot (wraps; negative slots fall back to 0). */
    fun colorIndex(slot: Int): Int {
        if (slot < 0) return 0
        return slot % size
    }

    fun colorForSlot(slot: Int, light: Boolean): Int =
        (if (light) LIGHT else DARK)[colorIndex(slot)]

    /** Lowest slot not used by any active reminder. */
    fun nextSlot(list: List<Reminder>): Int {
        val used = activeReminders(list).map { it.colorSlot }.filter { it >= 0 }.toHashSet()
        var slot = 0
        while (slot in used) slot++
        return slot
    }

    /**
     * Gives every active reminder without a slot (saved by an older build) the
     * lowest free slot, oldest first. Returns the same list instance if nothing changed.
     */
    fun assignMissingSlots(list: List<Reminder>): List<Reminder> {
        val missing = activeReminders(list).filter { it.colorSlot < 0 }.sortedBy { it.createdAt }
        if (missing.isEmpty()) return list
        val out = list.toMutableList()
        for (m in missing) {
            val slot = nextSlot(out)
            val idx = out.indexOfFirst { it.id == m.id }
            if (idx >= 0) out[idx] = out[idx].copy(colorSlot = slot)
        }
        return out
    }

    /** Human number shown on the reminder's chip: slot 0 is "1". */
    fun displayNumber(slot: Int): Int = if (slot < 0) 1 else slot + 1
}

/**
 * Knob protection (2027-01-02): the knob, steppers and number field only ever set
 * the duration of the NEXT reminder. While countdowns run, the knob shows that
 * draft (never a running countdown), and a new reminder starts only on Start.
 */
object KnobPolicy {
    /** Turning the knob never changes, pauses or cancels a running reminder. */
    fun knobTurnChangesRunningReminders(): Boolean = false

    /**
     * The knob ring used to drain with the next running reminder, so turning the
     * knob swapped the big number to the new draft while the ring kept draining:
     * the countdown looked like it had stopped. The ring now always shows the draft.
     */
    fun knobShowsRunningCountdown(): Boolean = false

    /** Show the "setting a new reminder" note while at least one countdown runs. */
    fun showDraftNote(active: List<Reminder>, now: Long): Boolean =
        activeReminders(active).any { !it.fired && it.dueAt > now }
}
