package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaregiverAlertTest {
    private val base = Reminder(
        id = "r1",
        task = "Turn off stove",
        minutes = 15,
        createdAt = 0L,
        dueAt = 1_000_000L,
        status = "active",
        fired = true,
    )

    @Test
    fun alertsOnlyWhenEnabledFiredActiveAndPastDelay() {
        val delay = 10
        val atDelay = base.dueAt + delay * 60_000L
        assertTrue(CaregiverAlert.shouldAlert(true, base, atDelay, delay, alreadyHandled = false))
        assertFalse(CaregiverAlert.shouldAlert(true, base, atDelay - 1L, delay, alreadyHandled = false))
        assertFalse(CaregiverAlert.shouldAlert(false, base, atDelay, delay, alreadyHandled = false))
        assertFalse(CaregiverAlert.shouldAlert(true, base, atDelay, delay, alreadyHandled = true))
        assertFalse(CaregiverAlert.shouldAlert(true, base.copy(fired = false), atDelay, delay, alreadyHandled = false))
        assertFalse(CaregiverAlert.shouldAlert(true, base.copy(status = "done"), atDelay, delay, alreadyHandled = false))
    }

    @Test
    fun neverSendsWhenFeatureIsOff() {
        val plan = CaregiverAlert.decideSendPlan(
            enabled = false,
            telegramEnabled = true,
            telegramToken = "123:abc",
            telegramChatId = "99999",
            ntfyEnabled = true,
            ntfyTopic = "nseet-abcdefghijklmnopqrstuvwx",
        )
        assertFalse(plan.sendTelegram)
        assertFalse(plan.sendNtfy)
        assertFalse(plan.any)
    }

    @Test
    fun supportsTelegramOnlyNtfyOnlyOrBoth() {
        val topic = CaregiverAlert.generateNtfyTopic()
        assertTrue(topic.length >= CaregiverAlert.MIN_NTFY_TOPIC_LENGTH)
        assertNotEquals(topic, CaregiverAlert.generateNtfyTopic())

        val both = CaregiverAlert.decideSendPlan(true, true, "123:abc", "999", true, topic)
        assertTrue(both.sendTelegram)
        assertTrue(both.sendNtfy)

        val tgOnly = CaregiverAlert.decideSendPlan(true, true, "123:abc", "999", false, topic)
        assertTrue(tgOnly.sendTelegram)
        assertFalse(tgOnly.sendNtfy)

        val ntfyOnly = CaregiverAlert.decideSendPlan(true, true, "", "999", true, topic)
        assertFalse(ntfyOnly.sendTelegram)
        assertTrue(ntfyOnly.sendNtfy)

        val shortTopic = CaregiverAlert.decideSendPlan(true, false, "", "", true, "short")
        assertFalse(shortTopic.sendNtfy)
    }

    @Test
    fun messageIncludesTaskAndTimeInArabicAndEnglish() {
        val en = CaregiverAlert.message("Stove", "14:30", "en")
        assertTrue(en.contains("Stove"))
        assertTrue(en.contains("14:30"))
        val ar = CaregiverAlert.message("الموقد", "14:30", "ar")
        assertTrue(ar.contains("الموقد"))
        assertTrue(ar.contains("14:30"))
    }

    @Test
    fun buildsTelegramRequestAndParsesChatId() {
        val req = CaregiverAlert.buildTelegramRequest("12345:TESTTOKEN", "987654", "Hello")
        assertEquals("https://api.telegram.org/bot12345:TESTTOKEN/sendMessage", req.url)
        assertTrue(req.jsonBody.contains("987654"))
        assertTrue(req.jsonBody.contains("Hello"))

        val updates = """{"ok":true,"result":[{"update_id":1,"message":{"chat":{"id":111}}},{"update_id":2,"message":{"chat":{"id":222}}}]}"""
        assertEquals("222", CaregiverAlert.parseChatIdFromUpdates(updates))

        val errorJson = """{"ok":false,"error_code":401,"description":"Unauthorized"}"""
        assertNull(CaregiverAlert.parseChatIdFromUpdates(errorJson))

        val emptyJson = """{"ok":true,"result":[]}"""
        assertNull(CaregiverAlert.parseChatIdFromUpdates(emptyJson))
    }

    @Test
    fun buildsNtfyRequest() {
        val req = CaregiverAlert.buildNtfyRequest("nseet-1234567890abcdefghij", "Nseet Alert", "Missed")
        assertEquals("https://ntfy.sh/nseet-1234567890abcdefghij", req.url)
        assertEquals("Nseet Alert", req.headers["Title"])
        assertEquals("high", req.headers["Priority"])
        assertEquals("Missed", req.body)
    }
}
