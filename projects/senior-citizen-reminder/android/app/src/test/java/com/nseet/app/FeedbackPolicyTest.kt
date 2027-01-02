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

    // ------------------------------------------------ voice and media controls

    private fun assertSoftClick(vararg controls: FeedbackPolicy.Control) {
        for (c in controls) {
            org.junit.Assert.assertEquals(c.name, FeedbackPolicy.Sound.SOFT_CLICK, FeedbackPolicy.soundFor(c))
            for (mode in listOf(
                FeedbackPolicy.MODE_CHIME_VIBRATE,
                FeedbackPolicy.MODE_CHIME_ONLY,
                FeedbackPolicy.MODE_BOTH_VIDEO,
            )) {
                assertTrue(c.name + " in " + mode, FeedbackPolicy.softClickFor(c, mode, ringerNormal = true))
                assertFalse(c.name + " with silent ringer", FeedbackPolicy.softClickFor(c, mode, ringerNormal = false))
            }
            assertFalse(c.name + " in spoken mode", FeedbackPolicy.softClickFor(c, FeedbackPolicy.MODE_SPOKEN, ringerNormal = true))
        }
    }

    @Test fun voiceControls_mapToSoftClick() {
        assertSoftClick(
            FeedbackPolicy.Control.VOICE_RECORD_START,
            FeedbackPolicy.Control.VOICE_RECORD_STOP,
            FeedbackPolicy.Control.DICTATION_START,
            FeedbackPolicy.Control.DICTATION_STOP,
            FeedbackPolicy.Control.DICTATION_CUE,
            FeedbackPolicy.Control.VOICE_PLAYBACK,
        )
    }

    @Test fun videoAndMediaControls_mapToSoftClick() {
        val expected = mapOf(
            "pause" to FeedbackPolicy.Control.VIDEO_PLAY_PAUSE,
            "rew" to FeedbackPolicy.Control.VIDEO_REWIND,
            "ffwd" to FeedbackPolicy.Control.VIDEO_FORWARD,
            "prev" to FeedbackPolicy.Control.VIDEO_REWIND,
            "next" to FeedbackPolicy.Control.VIDEO_FORWARD,
        )
        for ((name, control) in expected) {
            val actual = FeedbackPolicy.videoControl(name, seekBar = false)
            org.junit.Assert.assertEquals(control, actual)
            assertSoftClick(actual)
        }
        val seek = FeedbackPolicy.videoControl("mediacontroller_progress", seekBar = true)
        org.junit.Assert.assertEquals(FeedbackPolicy.Control.VIDEO_SEEK, seek)
        assertSoftClick(
            seek,
            FeedbackPolicy.Control.VIDEO_RECORD,
            FeedbackPolicy.Control.VIDEO_RECORDED,
            FeedbackPolicy.Control.VIDEO_OPEN,
            FeedbackPolicy.Control.GENERIC_BUTTON,
        )
    }

    @Test fun alarmKnobAndStart_keepTheirOwnSounds() {
        org.junit.Assert.assertEquals(FeedbackPolicy.Sound.ALARM_CHIME, FeedbackPolicy.soundFor(FeedbackPolicy.Control.ALARM))
        org.junit.Assert.assertEquals(FeedbackPolicy.Sound.KNOB_TICK, FeedbackPolicy.soundFor(FeedbackPolicy.Control.KNOB))
        org.junit.Assert.assertEquals(FeedbackPolicy.Sound.TWO_KNOCK, FeedbackPolicy.soundFor(FeedbackPolicy.Control.START_REMINDER))
        for (c in listOf(FeedbackPolicy.Control.ALARM, FeedbackPolicy.Control.KNOB, FeedbackPolicy.Control.START_REMINDER)) {
            assertFalse(FeedbackPolicy.softClickFor(c, FeedbackPolicy.MODE_CHIME_VIBRATE, ringerNormal = true))
        }
    }
}
