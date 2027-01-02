package com.nseet.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Locks the feedback channel table and the 2026-12-31 decision that generic
 * button taps are gated by BOTH feedbackMode and the vibrateOnTap switch.
 */
class FeedbackPolicyTest {

    // ------------------------------------------------------------- alarm table

    @Test fun alarmChannels_matchModeSemantics() {
        val cv = FeedbackPolicy.forAlarm(FeedbackPolicy.MODE_CHIME_VIBRATE)
        assertTrue(cv.chime); assertTrue(cv.vibration); assertFalse(cv.speech)

        val co = FeedbackPolicy.forAlarm(FeedbackPolicy.MODE_CHIME_ONLY)
        assertTrue(co.chime); assertFalse(co.vibration); assertFalse(co.speech)

        val sp = FeedbackPolicy.forAlarm(FeedbackPolicy.MODE_SPOKEN)
        assertFalse(sp.chime); assertFalse(sp.vibration); assertTrue(sp.speech)

        val bv = FeedbackPolicy.forAlarm(FeedbackPolicy.MODE_BOTH_VIDEO)
        assertTrue(bv.chime); assertTrue(bv.vibration); assertTrue(bv.speech)
    }

    @Test fun unknownMode_isSilentForAlarm() {
        val c = FeedbackPolicy.forAlarm("something_new")
        assertFalse(c.chime); assertFalse(c.vibration); assertFalse(c.speech)
    }

    // ---------------------------------------------------------------- tap gating

    @Test fun tap_chimeVibrate_withVibrateOnTap_vibrates() {
        // 2027-01-02: taps no longer play the old beep; the soft click is the tap sound.
        val t = FeedbackPolicy.forTap(FeedbackPolicy.MODE_CHIME_VIBRATE, vibrateOnTap = true)
        assertTrue(t.vibration)
    }

    @Test fun tapSound_isSoftClick_gatedLikeKnob() {
        assertTrue(FeedbackPolicy.forTapClick(FeedbackPolicy.MODE_CHIME_VIBRATE, ringerNormal = true))
        assertFalse(FeedbackPolicy.forTapClick(FeedbackPolicy.MODE_SPOKEN, ringerNormal = true))
        assertFalse(FeedbackPolicy.forTapClick(FeedbackPolicy.MODE_CHIME_VIBRATE, ringerNormal = false))
    }

    @Test fun tap_chimeVibrate_withoutVibrateOnTap_beepsOnly() {
        val t = FeedbackPolicy.forTap(FeedbackPolicy.MODE_CHIME_VIBRATE, vibrateOnTap = false)
        assertTrue(t.chime)
        assertFalse(t.vibration)
    }

    @Test fun tap_chimeOnly_neverVibrates_evenIfSwitchOn() {
        val t = FeedbackPolicy.forTap(FeedbackPolicy.MODE_CHIME_ONLY, vibrateOnTap = true)
        assertTrue(t.chime)
        assertFalse(t.vibration)
    }

    @Test fun tap_spoken_isSilent_evenIfVibrateSwitchOn() {
        // The chosen experiment: in "spoken" mode taps make no sound/vibration;
        // speech is reserved for reminders and voice/video confirmations.
        val t = FeedbackPolicy.forTap(FeedbackPolicy.MODE_SPOKEN, vibrateOnTap = true)
        assertFalse(t.chime)
        assertFalse(t.vibration)
    }

    @Test fun tap_bothVideo_beepsAndVibratesWhenSwitchOn() {
        val on = FeedbackPolicy.forTap(FeedbackPolicy.MODE_BOTH_VIDEO, vibrateOnTap = true)
        assertTrue(on.chime); assertTrue(on.vibration)

        val off = FeedbackPolicy.forTap(FeedbackPolicy.MODE_BOTH_VIDEO, vibrateOnTap = false)
        assertTrue(off.chime); assertFalse(off.vibration)
    }

    @Test fun tap_unknownMode_isSilent() {
        val t = FeedbackPolicy.forTap("weird", vibrateOnTap = true)
        assertFalse(t.chime); assertFalse(t.vibration)
    }
}
