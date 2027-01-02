package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Round5FeaturesTest {
    private var clock = 1_000L
    private val finalized = ArrayList<UndoDeleteController.Entry>()
    private fun controller() = UndoDeleteController({ clock }, { finalized.add(it) })

    private fun reminder(id: String = "a", slot: Int = 1) = Reminder(
        id = id, task = "Take medicine", minutes = 15, createdAt = 100L, dueAt = 900_100L,
        hasVideo = true, videoSeconds = 8, hasAudio = true, audioSeconds = 4, colorSlot = slot,
    )

    @Test fun undo_restoresCompleteReminderAndKeepsMedia() {
        val c = controller()
        val a = reminder("first", 0)
        val b = reminder()
        val d = reminder("last", 2)
        val all = listOf(a, b, d)
        c.begin(all, b, deleteMedia = true)
        assertTrue(finalized.isEmpty())
        clock += 5_999L
        val entry = c.undo()
        assertNotNull(entry)
        val restored = UndoDeleteController.restore(listOf(a, d), entry!!)
        assertEquals(all, restored)
        assertEquals(1, restored[1].colorSlot)
        assertEquals(900_100L, restored[1].dueAt)
        assertTrue(restored[1].hasAudio && restored[1].hasVideo)
        clock += 10_000L
        c.expire()
        assertTrue(finalized.isEmpty())
        assertNull(c.pending)
    }

    @Test fun noUndo_deletesRequestedMediaOnlyAfterWindow() {
        val c = controller()
        val b = reminder()
        c.begin(listOf(b), b, deleteMedia = true)
        clock += 5_999L
        c.expire()
        assertTrue(finalized.isEmpty())
        clock += 1L
        c.expire()
        assertEquals(1, finalized.size)
        assertTrue(finalized[0].deleteVideo)
        assertTrue(finalized[0].deleteAudio)
        assertNull(c.undo())
        c.finish()
        assertEquals(1, finalized.size)
    }

    @Test fun noUndo_withoutMediaOption_keepsRecordings() {
        val c = controller()
        val b = reminder()
        c.begin(listOf(b), b, deleteMedia = false)
        clock += UndoDeleteController.WINDOW_MS
        assertNull(c.undo())
        assertEquals(1, finalized.size)
        assertFalse(finalized[0].deleteVideo)
        assertFalse(finalized[0].deleteAudio)
    }

    @Test fun secondDelete_finalizesPreviousDelete() {
        val c = controller()
        val a = reminder("a", 0)
        val b = reminder("b", 1)
        c.begin(listOf(a, b), a, true)
        c.begin(listOf(b), b, true)
        assertEquals(listOf("a"), finalized.map { it.reminder.id })
        assertEquals("b", c.undo()!!.reminder.id)
    }

    @Test fun undo_restoredReminderKeepsItsColourOnConflict() {
        val c = controller()
        val b = reminder()
        c.begin(listOf(b), b, false)
        val newer = reminder("new", 1)
        val out = UndoDeleteController.restore(listOf(newer), c.undo()!!)
        assertEquals(1, out.first { it.id == b.id }.colorSlot)
        assertTrue(out.first { it.id == "new" }.colorSlot != 1)
        assertEquals(2, UndoDeleteController.restore(out, UndoDeleteController.Entry(b, 0, false, false, 0L)).size)
    }

    @Test fun existingDurationSteps_areClampedAtBothEnds() {
        assertEquals(MIN_MINUTES, stepDuration(MIN_MINUTES, -1))
        assertEquals(MAX_MINUTES, stepDuration(MAX_MINUTES, 1))
        assertEquals(MIN_MINUTES + STEP_MINUTES, stepDuration(MIN_MINUTES, 1))
        assertEquals(MAX_MINUTES - STEP_MINUTES, stepDuration(MAX_MINUTES, -1))
        assertEquals(30 + STEP_MINUTES, stepDuration(30, 1))
        assertEquals(30 - STEP_MINUTES, stepDuration(30, -1))
    }

    @Test fun caregiverFailure_hasPlainBilingualStatus() {
        fun result(code: Int, error: String? = null) = CaregiverAlert.DeliveryResult(code in 200..299, code, error)
        val cases = listOf(
            result(0, "UnknownHostException") to "no internet",
            result(0, "offline") to "no internet",
            result(0, "SocketTimeoutException") to "the connection timed out",
            result(401) to "access was denied; check the bot token",
            result(404) to "the chat or destination is incorrect",
            result(429) to "too many requests; try again later",
            result(503) to "the service rejected the alert",
            result(0, "missing_config") to "delivery settings are incomplete",
        )
        for ((res, expected) in cases) {
            assertEquals("Last alert failed: " + expected, CaregiverDetails.status(false, CaregiverDetails.reason(res), "en"))
        }
        assertEquals("فشل آخر تنبيه: لا يوجد اتصال بالإنترنت", CaregiverDetails.status(false, "offline", "ar"))
        assertEquals("", CaregiverDetails.reason(result(200)))
        assertEquals("Last alert sent", CaregiverDetails.status(true, "", "en"))
        val combined = CaregiverDetails.combined(listOf("Telegram" to result(401), "ntfy" to result(200)))
        assertEquals("Telegram", combined!!.first)
        assertFalse(combined.second.ok)
    }

    @Test fun caregiverPreview_matchesDeliveredMessageAndHidesToken() {
        val r = reminder()
        val p = CaregiverDetails.preview(listOf(r), "en", true, "12345", true, "nseet-private-topic-123456")
        assertEquals(CaregiverAlert.message(r.task, CaregiverAlert.formatTime(r.dueAt), "en"), p.message)
        assertEquals(2, p.destinations.size)
        assertTrue(p.destinations[0].contains("12345"))
        assertTrue(p.destinations[1].contains("https://ntfy.sh/nseet-private-topic-123456"))
        assertFalse(p.example)
        assertTrue(CaregiverDetails.preview(emptyList(), "ar", false, "", true, "topic").example)
        assertTrue(CaregiverConsent.telegramKey("secret-token", "123") != CaregiverConsent.telegramKey("secret-token", "124"))
        assertFalse(CaregiverConsent.telegramKey("secret-token", "123").contains("secret-token"))
    }

    @Test fun labels_identifyRemindersWithoutColour() {
        val r = reminder()
        assertEquals("2 · Take medicine", ReminderLabels.text(r, "en"))
        assertEquals("Reminder 2", ReminderLabels.text(r.copy(task = "Reminder 2"), "en"))
        assertEquals("تذكير 2", ReminderLabels.text(r.copy(task = " "), "ar"))
    }
}
