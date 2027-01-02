package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmSequencePolicyTest {
    @Test
    fun chimeAndVibrateWithVoiceNotePlaysSequentiallyAndRepeats() {
        val channels = FeedbackPolicy.forAlarm("chime_vibrate")
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = true,
            autoOpenVideo = false,
            readAloud = true,
        )
        assertEquals(
            listOf(AlarmSequencePolicy.Step.VIBRATE, AlarmSequencePolicy.Step.CHIME, AlarmSequencePolicy.Step.VOICE_NOTE),
            plan.steps,
        )
        assertEquals(30_000L, plan.repeatAfterMs)
    }

    @Test
    fun chimeOnlyWithNoFollowUpPlaysSingleChimeOncePerRepeat() {
        val channels = FeedbackPolicy.forAlarm("chime_only")
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = false,
            autoOpenVideo = false,
            readAloud = false,
        )
        assertEquals(
            listOf(AlarmSequencePolicy.Step.CHIME),
            plan.steps,
        )
        assertEquals(30_000L, plan.repeatAfterMs)
    }

    @Test
    fun spokenModePlaysSpeechWithoutChimeAndRepeats() {
        val channels = FeedbackPolicy.forAlarm("spoken")
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = false,
            autoOpenVideo = false,
            readAloud = false,
        )
        assertFalse(plan.steps.contains(AlarmSequencePolicy.Step.CHIME))
        assertTrue(plan.steps.contains(AlarmSequencePolicy.Step.SPEECH))
        assertEquals(30_000L, plan.repeatAfterMs)
    }

    @Test
    fun vibrationAlwaysPrecedesSpeechWhenBothActive() {
        val channels = FeedbackPolicy.Channels(chime = false, vibration = true, speech = true)
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = false,
            autoOpenVideo = false,
            readAloud = false,
        )
        assertEquals(
            listOf(AlarmSequencePolicy.Step.VIBRATE, AlarmSequencePolicy.Step.SPEECH),
            plan.steps,
        )
    }

    @Test
    fun bothVideoModePlaysChimeThenOpensVideoWithoutRepeat() {
        val channels = FeedbackPolicy.forAlarm("both_video")
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = true,
            autoOpenVideo = true,
            readAloud = true,
        )
        assertEquals(
            listOf(AlarmSequencePolicy.Step.VIBRATE, AlarmSequencePolicy.Step.CHIME, AlarmSequencePolicy.Step.VIDEO),
            plan.steps,
        )
        assertNull(plan.repeatAfterMs)
    }

    @Test
    fun readAloudAddsSpeechAfterChimeWhenNoVoiceNote() {
        val channels = FeedbackPolicy.forAlarm("chime_vibrate")
        val plan = AlarmSequencePolicy.planCycle(
            channels = channels,
            hasAudio = false,
            autoOpenVideo = false,
            readAloud = true,
        )
        assertEquals(
            listOf(AlarmSequencePolicy.Step.VIBRATE, AlarmSequencePolicy.Step.CHIME, AlarmSequencePolicy.Step.SPEECH),
            plan.steps,
        )
        assertTrue(plan.steps.indexOf(AlarmSequencePolicy.Step.CHIME) < plan.steps.indexOf(AlarmSequencePolicy.Step.SPEECH))
    }

    @Test
    fun audioFocusRequiredOnlyForAudioSteps() {
        assertTrue(AlarmSequencePolicy.needsAudioFocus(AlarmSequencePolicy.Step.CHIME))
        assertTrue(AlarmSequencePolicy.needsAudioFocus(AlarmSequencePolicy.Step.VOICE_NOTE))
        assertTrue(AlarmSequencePolicy.needsAudioFocus(AlarmSequencePolicy.Step.SPEECH))
        assertFalse(AlarmSequencePolicy.needsAudioFocus(AlarmSequencePolicy.Step.VIBRATE))
        assertFalse(AlarmSequencePolicy.needsAudioFocus(AlarmSequencePolicy.Step.VIDEO))
    }

    @Test
    fun vibrationPatternIsGentleAndShort() {
        val totalMs = AlarmSequencePolicy.GENTLE_VIBRATION_PATTERN.sum()
        assertTrue("vibration should finish well under 1s so it never overlaps speech", totalMs < 1000L)
        assertEquals(0.75f, AlarmSequencePolicy.CHIME_VOLUME, 0.001f)
    }
}
