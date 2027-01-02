package com.nseet.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordGuidanceTest {
    private val voice = RecordGuidance.Source.VOICE
    private val video = RecordGuidance.Source.VIDEO

    @Test fun stepsProgressFromRecordingToTimeToStart() {
        for (source in RecordGuidance.Source.values()) {
            val initial = RecordGuidance.State()
            assertEquals(initial, RecordGuidance.timeChosen(initial))
            val timed = RecordGuidance.recorded(RecordGuidance.STEPS, source)
            assertEquals(RecordGuidance.Phase.SET_TIME, timed.phase)
            assertEquals(source, timed.source)
            assertTrue(RecordGuidance.completed(timed, 1))
            assertTrue(RecordGuidance.current(timed, 2))
            assertFalse(RecordGuidance.current(timed, 3))
            val start = RecordGuidance.timeChosen(timed)
            assertEquals(RecordGuidance.Phase.START, start.phase)
            assertTrue(RecordGuidance.completed(start, 1))
            assertTrue(RecordGuidance.completed(start, 2))
            assertTrue(RecordGuidance.current(start, 3))
            assertFalse(RecordGuidance.active(RecordGuidance.end(), RecordGuidance.STEPS))
        }
    }

    @Test fun eachModeControlsBadgesAndAutomaticFocus() {
        for (source in RecordGuidance.Source.values()) {
            for (mode in RecordGuidance.OPTIONS) {
                val state = RecordGuidance.recorded(mode, source)
                val steps = mode == RecordGuidance.BOTH || mode == RecordGuidance.STEPS
                val quick = mode == RecordGuidance.BOTH || mode == RecordGuidance.QUICK
                assertEquals(mode != RecordGuidance.OFF, RecordGuidance.active(state, mode))
                assertEquals(steps, RecordGuidance.showsSteps(mode))
                assertEquals(quick, state.focusTimer)
                assertEquals(quick, RecordGuidance.highlightStart(state, mode))
                assertEquals(mode != RecordGuidance.OFF, RecordGuidance.highlightTimer(state, mode))
                assertFalse(RecordGuidance.focusHandled(state).focusTimer)
            }
        }
    }

    @Test fun recordingAndAdvancingNeverStartAutomatically() {
        for (mode in RecordGuidance.OPTIONS) {
            val state = RecordGuidance.recorded(mode, voice)
            assertFalse(RecordGuidance.AUTO_START)
            assertTrue(state.phase == RecordGuidance.Phase.IDLE || state.phase == RecordGuidance.Phase.SET_TIME)
            val advanced = RecordGuidance.timeChosen(state)
            assertEquals(mode != RecordGuidance.OFF, RecordGuidance.active(advanced, mode))
        }
    }

    @Test fun removingRecordingsAndChangingModeClearGuidance() {
        val state = RecordGuidance.recorded(RecordGuidance.BOTH, voice)
        assertEquals(RecordGuidance.State(), RecordGuidance.removed(state, voice, false, false))
        assertEquals(video, RecordGuidance.removed(state, voice, false, true).source)
        assertEquals(RecordGuidance.State(), RecordGuidance.changeMode(state, RecordGuidance.OFF))
        val changed = RecordGuidance.changeMode(state, RecordGuidance.STEPS)
        assertEquals(state.phase, changed.phase)
        assertFalse(changed.focusTimer)
    }

    @Test fun defaultIsCombinedAndEveryModePersists() {
        assertEquals(RecordGuidance.BOTH, Settings().recordGuidance)
        assertEquals(RecordGuidance.BOTH, Settings.fromJson(JSONObject()).recordGuidance)
        for (mode in RecordGuidance.OPTIONS) {
            val s = Settings().update("recordGuidance", mode)
            assertEquals(mode, Settings.fromJson(JSONObject(s.toJson().toString())).recordGuidance)
        }
        assertEquals(RecordGuidance.BOTH, Settings.fromJson(JSONObject().put("recordGuidance", "unknown")).recordGuidance)
    }

    @Test fun recordingButtonsKeepPhysicalPositionsAndReadableAccessibilityOrder() {
        assertEquals(listOf(video, voice), RecordGuidance.buttonsLeftToRight())
        assertEquals(listOf(video, voice), RecordGuidance.accessibilityOrder("en"))
        assertEquals(listOf(voice, video), RecordGuidance.accessibilityOrder("ar"))
    }
}
