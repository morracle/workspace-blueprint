package com.nseet.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingAnimationSettingsTest {
    private fun roundTrip(s: Settings): Settings = Settings.fromJson(JSONObject(s.toJson().toString()))

    @Test fun defaultIsElapsedTimeArc() {
        assertEquals(RecordingAnimation.ARC, Settings().voiceAnimation)
        assertEquals(RecordingAnimation.ARC, Settings.fromJson(null).voiceAnimation)
        assertEquals(RecordingAnimation.ARC, Settings.fromJson(JSONObject()).voiceAnimation)
    }

    @Test fun offersGlowWaveformAndElapsedArc() {
        assertEquals(
            listOf("breathing_glow", "inner_waveform", "elapsed_arc"),
            Settings.ENUMS["voiceAnimation"],
        )
    }

    @Test fun everyChoicePersistsThroughSavedSettings() {
        for (choice in RecordingAnimation.OPTIONS) {
            val changed = Settings().update("voiceAnimation", choice)
            assertEquals(choice, changed.voiceAnimation)
            val saved = changed.toJson()
            assertEquals(choice, saved.getString("voiceAnimation"))
            assertEquals(choice, roundTrip(changed).voiceAnimation)
        }
    }

    @Test fun legacyAndUnknownChoicesUseElapsedArc() {
        for (old in listOf("jelly", "liquid", "light", "breath", "glow", "unknown")) {
            val loaded = Settings.fromJson(JSONObject().put("voiceAnimation", old))
            assertEquals(RecordingAnimation.ARC, loaded.voiceAnimation)
        }
        val current = Settings().update("voiceAnimation", RecordingAnimation.WAVEFORM)
        assertEquals(current, current.update("voiceAnimation", "unknown"))
    }

    @Test fun onlyGlowAndWaveformUseLiveLevelWhenMotionIsAllowed() {
        assertTrue(RecordingAnimation.usesMicrophoneLevel(RecordingAnimation.GLOW, false))
        assertTrue(RecordingAnimation.usesMicrophoneLevel(RecordingAnimation.WAVEFORM, false))
        assertFalse(RecordingAnimation.usesMicrophoneLevel(RecordingAnimation.ARC, false))
        for (choice in RecordingAnimation.OPTIONS) {
            assertFalse(RecordingAnimation.usesMicrophoneLevel(choice, true))
        }
    }

    @Test fun microphoneLevelRisesFasterThanItSettles() {
        assertEquals(0f, RecordingAnimation.levelFromAmplitude(0), 0.0001f)
        assertEquals(1f, RecordingAnimation.levelFromAmplitude(32767), 0.0001f)
        assertTrue(RecordingAnimation.levelFromAmplitude(3000) > RecordingAnimation.levelFromAmplitude(300))
        val risen = RecordingAnimation.smooth(0f, 1f, 0.055f)
        val fallen = RecordingAnimation.smooth(1f, 0f, 0.055f)
        assertTrue(risen > 0f && risen < 1f)
        assertTrue(risen > 1f - fallen)
        var level = 1f
        repeat(60) { level = RecordingAnimation.smooth(level, 0f, 0.055f) }
        assertEquals(0f, level, 0.0001f)
    }

    @Test fun reducedWaveformHasNineStaticBars() {
        assertEquals(9, RecordingAnimation.BAR_WEIGHTS.size)
        for (i in 0 until RecordingAnimation.BAR_COUNT) {
            assertEquals(
                RecordingAnimation.barHeight(i, 0f, true),
                RecordingAnimation.barHeight(i, 1f, true),
                0.0001f,
            )
        }
    }
}
