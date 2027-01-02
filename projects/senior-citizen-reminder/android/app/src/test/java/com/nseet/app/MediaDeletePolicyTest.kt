package com.nseet.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Optional recording deletion when a reminder is deleted (2027-01-02). */
class MediaDeletePolicyTest {
    private fun r(id: String, video: Boolean = false, audio: Boolean = false) = Reminder(
        id = id, task = "Reminder", minutes = 10, createdAt = 0L, dueAt = 600_000L, hasVideo = video, hasAudio = audio,
    )

    @Test fun optionOff_deletesNoMedia() {
        val a = r("a", video = true, audio = true)
        val plan = MediaDeletePolicy.plan(a, listOf(a), deleteMedia = false)
        assertFalse(plan.video)
        assertFalse(plan.audio)
    }

    @Test fun optionOn_deletesOnlyThatRemindersFiles() {
        val a = r("a", video = true, audio = false)
        val b = r("b", video = true, audio = true)
        val plan = MediaDeletePolicy.plan(a, listOf(a, b), deleteMedia = true)
        assertTrue(plan.video)
        assertFalse(plan.audio) // a has no voice note
        val planB = MediaDeletePolicy.plan(b, listOf(a, b), deleteMedia = true)
        assertTrue(planB.video)
        assertTrue(planB.audio)
    }

    @Test fun stillReferencedByAnotherReminder_keepsFile() {
        val a = r("shared", video = true, audio = true)
        val other = r("shared", video = true, audio = true)
        val plan = MediaDeletePolicy.plan(a, listOf(a, other), deleteMedia = true)
        assertFalse(plan.video)
        assertFalse(plan.audio)
    }
}
