package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Colour slots for concurrent reminders and the knob-during-countdown rule (2027-01-02). */
class ReminderColorsTest {

    private var seq = 0
    private fun reminder(slot: Int = ReminderColors.NO_SLOT, status: String = "active", createdAt: Long = (++seq).toLong()) =
        Reminder(
            id = "r$seq-" + createdAt,
            task = "Reminder $seq",
            minutes = 15,
            createdAt = createdAt,
            dueAt = createdAt + 15 * 60_000L,
            status = status,
            colorSlot = slot,
        )

    @Test fun firstReminder_getsMintSlotZero() {
        assertEquals(0, ReminderColors.nextSlot(emptyList()))
    }

    @Test fun secondConcurrentReminder_getsDifferentColour() {
        val first = reminder(slot = 0)
        val secondSlot = ReminderColors.nextSlot(listOf(first))
        assertEquals(1, secondSlot)
        assertNotEquals(
            ReminderColors.colorForSlot(first.colorSlot, light = false),
            ReminderColors.colorForSlot(secondSlot, light = false),
        )
    }

    @Test fun severalConcurrentReminders_allDistinct() {
        val list = ArrayList<Reminder>()
        val colors = HashSet<Int>()
        repeat(ReminderColors.size) {
            val slot = ReminderColors.nextSlot(list)
            list.add(reminder(slot = slot))
            colors.add(ReminderColors.colorForSlot(slot, light = false))
        }
        assertEquals(ReminderColors.size, colors.size)
        assertEquals(ReminderColors.size, ReminderColors.DARK.toSet().size)
        assertEquals(ReminderColors.size, ReminderColors.LIGHT.toSet().size)
    }

    @Test fun colourStaysWithReminder_whenAnotherFinishes() {
        val a = reminder(slot = 0)
        val b = reminder(slot = 1)
        val c = reminder(slot = 2)
        // a finishes: b and c keep their slots and colours.
        val after = listOf(markDone(a), b, c)
        assertEquals(1, after[1].colorSlot)
        assertEquals(2, after[2].colorSlot)
        // The freed slot 0 goes to the next new reminder; b and c are untouched.
        assertEquals(0, ReminderColors.nextSlot(after))
    }

    @Test fun finishedReminders_doNotHoldSlots() {
        val done = reminder(slot = 0, status = "done")
        assertEquals(0, ReminderColors.nextSlot(listOf(done)))
    }

    @Test fun slotsWrapAround_afterPaletteIsFull() {
        val full = (0 until ReminderColors.size).map { reminder(slot = it) }
        val next = ReminderColors.nextSlot(full)
        assertEquals(ReminderColors.size, next)
        assertEquals(0, ReminderColors.colorIndex(next))
        assertEquals(1, ReminderColors.colorIndex(ReminderColors.size + 1))
        assertEquals(
            ReminderColors.colorForSlot(0, light = false),
            ReminderColors.colorForSlot(next, light = false),
        )
        assertEquals(0, ReminderColors.colorIndex(-1))
    }

    @Test fun lowestFreeSlot_isReusedInTheMiddle() {
        val list = listOf(reminder(slot = 0), reminder(slot = 2))
        assertEquals(1, ReminderColors.nextSlot(list))
    }

    @Test fun oldSavedReminders_getSlotsOldestFirst() {
        val newer = reminder(createdAt = 200)
        val older = reminder(createdAt = 100)
        val done = reminder(status = "done", createdAt = 50)
        val out = ReminderColors.assignMissingSlots(listOf(newer, older, done))
        assertEquals(1, out[0].colorSlot)
        assertEquals(0, out[1].colorSlot)
        assertEquals(ReminderColors.NO_SLOT, out[2].colorSlot)
    }

    @Test fun assignMissingSlots_keepsExistingSlots() {
        val a = reminder(slot = 3)
        val b = reminder()
        val out = ReminderColors.assignMissingSlots(listOf(a, b))
        assertEquals(3, out[0].colorSlot)
        assertEquals(0, out[1].colorSlot)
        assertTrue(ReminderColors.assignMissingSlots(listOf(a)) === listOf(a) || ReminderColors.assignMissingSlots(listOf(a))[0] == a)
    }

    @Test fun displayNumber_isSlotPlusOne() {
        assertEquals(1, ReminderColors.displayNumber(0))
        assertEquals(2, ReminderColors.displayNumber(1))
    }

    @Test fun palette_startsWithMintAndGold() {
        assertEquals(0xFF6CD9CF.toInt(), ReminderColors.DARK[0])
        assertEquals(0xFFFFD06A.toInt(), ReminderColors.DARK[1])
    }

    @Test fun lightPalette_usesBrightWarmColours() {
        assertEquals(0xFFB07A00.toInt(), ReminderColors.colorForSlot(1, true)) // gold
        assertEquals(0xFFD32F45.toInt(), ReminderColors.colorForSlot(3, true)) // coral
        assertEquals(0xFFD9590B.toInt(), ReminderColors.colorForSlot(7, true)) // orange
    }

    @Test fun everyPaletteColour_hasContrastOnItsBackground() {
        for (slot in 0 until ReminderColors.size) {
            val light = ReminderColors.colorForSlot(slot, true)
            val dark = ReminderColors.colorForSlot(slot, false)
            assertTrue("light slot $slot", ReminderColors.contrast(light, 0xFFE6F2EE.toInt()) >= 3.0)
            assertTrue("dark slot $slot", ReminderColors.contrast(dark, 0xFF081717.toInt()) >= 3.0)
            assertTrue("chip slot $slot", ReminderColors.contrast(ReminderColors.lightChipInk(light), light) >= 3.0)
        }
    }

    @Test fun warmLightColours_areBrightAndDistinct() {
        val warm = listOf(1, 3, 7).map { ReminderColors.LIGHT[it] }
        for (c in warm) {
            val max = maxOf((c shr 16) and 255, (c shr 8) and 255, c and 255)
            assertTrue("warm colour should not be dark", max >= 170)
        }
        for (i in warm.indices) for (j in i + 1 until warm.size) {
            var d = 0
            for (shift in listOf(16, 8, 0)) d += kotlin.math.abs(((warm[i] shr shift) and 255) - ((warm[j] shr shift) and 255))
            assertTrue("warm colours $i and $j differ", d >= 60)
        }
    }

    // ------------------------------------------------------------ knob protection

    @Test fun knobTurn_neverChangesRunningReminders() {
        assertFalse(KnobPolicy.knobTurnChangesRunningReminders())
    }

    @Test fun knobRing_neverShowsRunningCountdown() {
        assertFalse(KnobPolicy.knobShowsRunningCountdown())
    }

    @Test fun draftNote_onlyWhileACountdownRuns() {
        val now = 1_000_000L
        val running = reminder(slot = 0).copy(dueAt = now + 60_000L)
        assertTrue(KnobPolicy.showDraftNote(listOf(running), now))
        assertFalse(KnobPolicy.showDraftNote(emptyList(), now))
        assertFalse(KnobPolicy.showDraftNote(listOf(running.copy(fired = true)), now))
        assertFalse(KnobPolicy.showDraftNote(listOf(running.copy(status = "done")), now))
    }
}
