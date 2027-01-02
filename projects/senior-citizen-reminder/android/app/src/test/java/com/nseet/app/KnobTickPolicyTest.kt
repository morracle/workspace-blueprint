
package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Knob tick gating (feedback mode, vibrateOnTap, Knob sound, ringer) and rate limiting. */
class KnobTickPolicyTest {

    @Test fun chimeModes_normalRinger_playSound() {
        for (mode in listOf("chime_vibrate", "chime_only", "both_video")) {
            val c = FeedbackPolicy.forKnobTick(mode, vibrateOnTap = true, knobSound = "woody", ringerNormal = true)
            assertTrue(mode, c.sound)
        }
    }

    @Test fun spokenMode_noSound_butHapticFollowsSwitch() {
        val on = FeedbackPolicy.forKnobTick("spoken", vibrateOnTap = true, knobSound = "woody", ringerNormal = true)
        assertFalse(on.sound)
        assertTrue(on.haptic)
        val off = FeedbackPolicy.forKnobTick("spoken", vibrateOnTap = false, knobSound = "woody", ringerNormal = true)
        assertFalse(off.haptic)
    }

    @Test fun silentOrVibrateRinger_noSound() {
        val c = FeedbackPolicy.forKnobTick("chime_vibrate", vibrateOnTap = true, knobSound = "woody", ringerNormal = false)
        assertFalse(c.sound)
        assertTrue(c.haptic)
    }

    @Test fun knobSoundOff_noSound_hapticUnaffected() {
        val c = FeedbackPolicy.forKnobTick("chime_vibrate", vibrateOnTap = true, knobSound = "off", ringerNormal = true)
        assertFalse(c.sound)
        assertTrue(c.haptic)
    }

    @Test fun vibrateOnTapOff_noHaptic() {
        val c = FeedbackPolicy.forKnobTick("chime_vibrate", vibrateOnTap = false, knobSound = "soft", ringerNormal = true)
        assertTrue(c.sound)
        assertFalse(c.haptic)
    }

    @Test fun chimeOnly_hapticStillFollowsSwitch() {
        // Same rule as selectionFeedback(): the haptic tick follows vibrateOnTap.
        val c = FeedbackPolicy.forKnobTick("chime_only", vibrateOnTap = true, knobSound = "glassy", ringerNormal = true)
        assertTrue(c.sound)
        assertTrue(c.haptic)
    }

    @Test fun unknownMode_noSound() {
        assertFalse(FeedbackPolicy.forKnobTick("weird", true, "woody", true).sound)
    }

    @Test fun pitchRisesOneSemitonePerStepAndCycles() {
        val semi = Math.pow(2.0, 1.0 / 12.0).toFloat()
        assertEquals(1.0f, FeedbackPolicy.knobTickRate(5), 0.0001f)
        assertEquals(semi, FeedbackPolicy.knobTickRate(10), 0.0001f)
        assertEquals(semi * semi, FeedbackPolicy.knobTickRate(15), 0.0001f)
        assertEquals(semi * semi * semi, FeedbackPolicy.knobTickRate(20), 0.0001f)
        // Capped range: the run restarts every 4 steps.
        assertEquals(1.0f, FeedbackPolicy.knobTickRate(25), 0.0001f)
        assertEquals(semi, FeedbackPolicy.knobTickRate(30), 0.0001f)
        for (m in 5..120 step 5) {
            val r = FeedbackPolicy.knobTickRate(m)
            assertTrue(r >= 1.0f && r < 1.20f)
        }
        assertEquals(1.0f, FeedbackPolicy.knobTickRate(-10), 0.0001f)
        assertTrue(FeedbackPolicy.knobTickRate(999) < 1.20f)
    }
    @Test fun rateLimiter_dropsTicksCloserThan40ms() {
        val l = TickRateLimiter(40L)
        assertTrue(l.allow(1000L, atEnd = false))
        assertFalse(l.allow(1010L, atEnd = false))
        assertFalse(l.allow(1039L, atEnd = false))
        assertTrue(l.allow(1040L, atEnd = false))
        assertTrue(l.allow(2000L, atEnd = false))
    }

    @Test fun rateLimiter_endAlwaysPlays() {
        val l = TickRateLimiter(40L)
        assertTrue(l.allow(1000L, atEnd = false))
        assertTrue(l.allow(1005L, atEnd = true))
        // After the end thunk, the next tick is limited from the thunk time.
        assertFalse(l.allow(1020L, atEnd = false))
    }

    @Test fun rateLimiter_fastSpin_limitsToAbout25PerSecond() {
        val l = TickRateLimiter(40L)
        var played = 0
        // 100 detents, 10 ms apart (1 second).
        for (i in 0 until 100) if (l.allow(i * 10L, atEnd = false)) played++
        assertEquals(25, played)
    }

    @Test fun settings_knobSound_defaultsToWoody_andValidates() {
        assertEquals("woody", Settings().knobSound)
        assertEquals("glassy", Settings().update("knobSound", "glassy").knobSound)
        assertEquals("woody", Settings().update("knobSound", "loud").knobSound)
        val json = Settings(knobSound = "glassy").toJson()
        assertEquals("glassy", Settings.fromJson(json).knobSound)
    }

    @Test fun settings_savedSoftKnobSound_migratesToWoody() {
        // 2027-01-02: Soft left the knob choices and became the app-wide tap sound.
        val json = org.json.JSONObject().put("knobSound", "soft")
        assertEquals("woody", Settings.fromJson(json).knobSound)
        assertEquals("woody", Settings.fromJson(org.json.JSONObject().put("knobSound", "loud")).knobSound)
        assertEquals("off", Settings.fromJson(org.json.JSONObject().put("knobSound", "off")).knobSound)
        assertEquals("glassy", Settings.fromJson(org.json.JSONObject().put("knobSound", "glassy")).knobSound)
        assertEquals("woody", Settings().update("knobSound", "soft").knobSound)
        assertEquals(listOf("woody", "glassy", "off"), Settings.ENUMS["knobSound"])
    }

    @Test fun tapClick_followsKnobSoundGating() {
        for (mode in listOf("chime_vibrate", "chime_only", "both_video")) {
            assertTrue(mode, FeedbackPolicy.forTapClick(mode, ringerNormal = true))
            assertFalse(mode, FeedbackPolicy.forTapClick(mode, ringerNormal = false))
        }
        assertFalse(FeedbackPolicy.forTapClick("spoken", ringerNormal = true))
        assertFalse(FeedbackPolicy.forTapClick("weird", ringerNormal = true))
    }

    @Test fun tapClick_rateLimiter_dropsFastTaps() {
        val l = TickRateLimiter(60L)
        assertTrue(l.allow(1000L, atEnd = false))
        assertFalse(l.allow(1030L, atEnd = false))
        assertTrue(l.allow(1060L, atEnd = false))
    }
}
