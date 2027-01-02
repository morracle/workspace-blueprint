package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Full-colour rings, rotating hue, tap-to-view on the knob, and active-set naming (2027-01-02). */
class RingAndSelectionTest {

    private var seq = 0
    private fun reminder(
        slot: Int = ReminderColors.NO_SLOT,
        status: String = "active",
        minutes: Int = 30,
        createdAt: Long = 1000L,
        dueAt: Long = createdAt + minutes * 60_000L,
        task: String = "Reminder $seq",
    ): Reminder {
        seq++
        return Reminder(
        id = "r$seq",
        task = task,
        minutes = minutes,
        createdAt = createdAt,
        dueAt = dueAt,
        status = status,
        colorSlot = slot,
        )
    }

    // ------------------------------------------------------------ ring colours

    @Test fun dial_showsNextSlotColour_mintThenGold() {
        assertEquals(ReminderColors.DARK[0], ReminderColors.colorForSlot(KnobSelection.dialSlot(null, emptyList()), false))
        val first = reminder(slot = 0)
        assertEquals(1, KnobSelection.dialSlot(null, listOf(first)))
        assertEquals(ReminderColors.DARK[1], ReminderColors.colorForSlot(KnobSelection.dialSlot(null, listOf(first)), false))
    }

    @Test fun card_showsItsOwnSlotColour() {
        val a = reminder(slot = 0)
        val b = reminder(slot = 1)
        assertEquals(0xFF6CD9CF.toInt(), ReminderColors.colorForSlot(a.colorSlot, false))
        assertEquals(0xFFFFD06A.toInt(), ReminderColors.colorForSlot(b.colorSlot, false))
        assertNotEquals(ReminderColors.colorForSlot(a.colorSlot, true), ReminderColors.colorForSlot(b.colorSlot, true))
    }

    // ------------------------------------------------------------ hue rotation

    @Test fun hue_turnsOnceEveryFiveSeconds() {
        assertEquals(5000L, RingMotion.TURN_MS)
        assertEquals(0f, RingMotion.hueAngle(0L, false, 1f), 0.01f)
        assertEquals(90f, RingMotion.hueAngle(1250L, false, 1f), 0.01f)
        assertEquals(180f, RingMotion.hueAngle(2500L, false, 1f), 0.01f)
        assertEquals(0f, RingMotion.hueAngle(5000L, false, 1f), 0.01f)
        assertEquals(90f, RingMotion.hueAngle(11_250L, false, 1f), 0.01f)
    }

    @Test fun reduceMotion_disablesRotation_andShowsStaticHue() {
        assertFalse(RingMotion.rotationEnabled(reduceMotion = true, animatorScale = 1f))
        assertEquals(RingMotion.STATIC_ANGLE, RingMotion.hueAngle(1250L, true, 1f), 0.01f)
        assertEquals(RingMotion.STATIC_ANGLE, RingMotion.hueAngle(3000L, true, 1f), 0.01f)
    }

    @Test fun systemAnimationsOff_disablesRotation() {
        assertFalse(RingMotion.rotationEnabled(reduceMotion = false, animatorScale = 0f))
        assertEquals(RingMotion.STATIC_ANGLE, RingMotion.hueAngle(1250L, false, 0f), 0.01f)
        assertTrue(RingMotion.rotationEnabled(reduceMotion = false, animatorScale = 1f))
    }

    // ------------------------------------------------------------ tap to view

    @Test fun selectedReminder_mapsToItsColourTotalAndRemaining() {
        val a = reminder(slot = 0, minutes = 30, createdAt = 0L, dueAt = 30 * 60_000L)
        val b = reminder(slot = 1, minutes = 20, createdAt = 0L, dueAt = 20 * 60_000L)
        val list = listOf(a, b)
        val sel = KnobSelection.tap(null, b.id)
        assertEquals(b.id, sel)
        assertEquals(1, KnobSelection.dialSlot(sel, list))
        val viewed = KnobSelection.selected(sel, list)!!
        assertEquals(20, viewed.minutes)
        assertEquals(0.5f, KnobSelection.remainingFraction(viewed, 10 * 60_000L), 0.001f)
        assertEquals(10 * 60_000L, viewed.dueAt - 10 * 60_000L)
    }

    @Test fun switchingBetweenReminders_works() {
        val a = reminder(slot = 0)
        val b = reminder(slot = 1)
        val list = listOf(a, b)
        var sel = KnobSelection.tap(null, a.id)
        assertEquals(0, KnobSelection.dialSlot(sel, list))
        sel = KnobSelection.tap(sel, b.id)
        assertEquals(b.id, sel)
        assertEquals(1, KnobSelection.dialSlot(sel, list))
        // Tapping the selected card again returns to new-reminder mode (next slot 2).
        sel = KnobSelection.tap(sel, b.id)
        assertNull(sel)
    }

    @Test fun selectedReminderFinishedOrCancelled_returnsToNewReminderMode() {
        val a = reminder(slot = 0)
        val b = reminder(slot = 1)
        val sel = KnobSelection.tap(null, a.id)
        val done = listOf(markDone(a), b)
        assertNull(KnobSelection.reconcile(sel, done))
        val cancelled = listOf(b)
        assertNull(KnobSelection.reconcile(sel, cancelled))
        // Still running: selection stays.
        assertEquals(a.id, KnobSelection.reconcile(sel, listOf(a, b)))
        // After it ends, the dial shows the next free slot colour again.
        assertEquals(0, KnobSelection.dialSlot(KnobSelection.reconcile(sel, done), done))
    }

    @Test fun turningKnobWhileViewing_returnsToNewMode_andNeverChangesRunningReminder() {
        val a = reminder(slot = 0)
        val sel = KnobSelection.tap(null, a.id)
        assertNull(KnobSelection.afterKnobTurn(sel))
        assertFalse(KnobSelection.knobTurnChangesViewedReminder())
        assertFalse(KnobPolicy.knobTurnChangesRunningReminders())
    }

    // ------------------------------------------------------------ default names

    @Test fun defaultName_startsAtOneWhenEmpty() {
        assertEquals(1, DefaultNames.numberForNew(emptyList()))
    }

    @Test fun defaultName_reusesLowestFreeNumber_andMatchesSlot() {
        val a = reminder(slot = 0)
        val b = reminder(slot = 1)
        val c = reminder(slot = 2)
        assertEquals(2, DefaultNames.numberForNew(listOf(a)))
        // b finished: slot 1 (number 2) is free again.
        assertEquals(2, DefaultNames.numberForNew(listOf(a, markDone(b), c)))
        for (list in listOf(emptyList(), listOf(a), listOf(a, c), listOf(a, b, c))) {
            assertEquals(ReminderColors.displayNumber(ReminderColors.nextSlot(list)), DefaultNames.numberForNew(list))
        }
    }

    @Test fun defaultName_afterReinstall_withOldHistoryAndHighCounter_isOne() {
        val history = (1..5).map { reminder(status = "done", task = "Reminder $it") }
        val storedCounter = 5
        assertEquals(1, DefaultNames.numberForNew(history, storedCounter))
        // History plus nothing active, even with a very high old counter.
        assertEquals(1, DefaultNames.numberForNew(history, 99))
    }
}
