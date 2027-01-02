package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Test

class RecordingArcPolicyTest {
    private val mintDark = 0xFF6CD9CF.toInt()
    private val mintLight = 0xFF08574C.toInt()
    private val goldDark = 0xFFFFD06A.toInt()
    private val goldLight = 0xFF6E4800.toInt()

    private fun reminder(id: String, slot: Int, status: String = "active") = Reminder(
        id = id,
        task = id,
        minutes = 15,
        createdAt = 0L,
        dueAt = 15 * 60_000L,
        status = status,
        colorSlot = slot,
    )

    @Test fun reminder1_isMintInBothThemes() {
        assertEquals(0, RecordingArcPolicy.slot(null, emptyList()))
        assertEquals(mintDark, RecordingArcPolicy.color(null, emptyList(), light = false))
        assertEquals(mintLight, RecordingArcPolicy.color(null, emptyList(), light = true))
    }

    @Test fun reminder2_isGoldInBothThemes() {
        val list = listOf(reminder("a", 0))
        assertEquals(1, RecordingArcPolicy.slot(null, list))
        assertEquals(goldDark, RecordingArcPolicy.color(null, list, light = false))
        assertEquals(goldLight, RecordingArcPolicy.color(null, list, light = true))
    }

    @Test fun newReminder_usesLowestFreeSlot() {
        val list = listOf(reminder("a", 0, status = "done"), reminder("b", 1), reminder("c", 2))
        assertEquals(0, RecordingArcPolicy.slot(null, list))
    }

    @Test fun selectedReminder_usesItsOwnColour() {
        val list = listOf(reminder("a", 0), reminder("b", 1), reminder("c", 2))
        for (light in listOf(false, true)) {
            for (r in list) {
                assertEquals(ReminderColors.colorForSlot(r.colorSlot, light), RecordingArcPolicy.color(r.id, list, light))
            }
        }
        assertEquals(goldDark, RecordingArcPolicy.color("b", list, light = false))
    }

    @Test fun everySlotMatchesTheRingsPalette() {
        for (slot in 0..9) {
            val list = listOf(reminder("x", slot))
            assertEquals(ReminderColors.DARK[slot % 8], RecordingArcPolicy.color("x", list, false))
            assertEquals(ReminderColors.LIGHT[slot % 8], RecordingArcPolicy.color("x", list, true))
        }
    }

    @Test fun missingSelection_fallsBackToNewReminderColour() {
        val list = listOf(reminder("a", 0), reminder("b", 1, status = "done"))
        assertEquals(1, RecordingArcPolicy.slot("b", list))
        assertEquals(1, RecordingArcPolicy.slot("unknown", list))
    }

    @Test fun uncappedVoiceNote_loopsEveryMinute() {
        assertEquals(null, RecordingArcPolicy.MAX_VOICE_NOTE_MS)
        assertEquals(0f, RecordingArcPolicy.progress(0L, false), 0.0001f)
        assertEquals(0.25f, RecordingArcPolicy.progress(15_000L, false), 0.0001f)
        assertEquals(0.5f, RecordingArcPolicy.progress(30_000L, false), 0.0001f)
        assertEquals(0f, RecordingArcPolicy.progress(60_000L, false), 0.0001f)
        assertEquals(0.25f, RecordingArcPolicy.progress(75_000L, false), 0.0001f)
        assertEquals(0f, RecordingArcPolicy.progress(-5L, false), 0.0001f)
    }

    @Test fun cappedRecording_fillsProportionallyAndStopsAtFull() {
        assertEquals(0.5f, RecordingArcPolicy.progress(10_000L, false, maxMs = 20_000L), 0.0001f)
        assertEquals(1f, RecordingArcPolicy.progress(25_000L, false, maxMs = 20_000L), 0.0001f)
    }

    @Test fun reduceMotion_stepsOncePerSecond() {
        assertEquals(
            RecordingArcPolicy.progress(10_000L, true),
            RecordingArcPolicy.progress(10_999L, true),
            0.0001f,
        )
        assertEquals(11_000f / 60_000f, RecordingArcPolicy.progress(11_000L, true), 0.0001f)
        assertEquals(700L, RecordingArcPolicy.nextFrameDelay(10_300L, true))
        assertEquals(33L, RecordingArcPolicy.nextFrameDelay(10_300L, false))
    }
}
