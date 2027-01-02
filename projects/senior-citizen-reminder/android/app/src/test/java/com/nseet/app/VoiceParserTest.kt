package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceParserTest {

    // ---------------------------------------------------------------- durations

    @Test fun englishDigitsWithUnit() {
        assertEquals(10, parseDurationFromSpeech("tea on the stove for 10 minutes"))
        assertEquals(90, parseDurationFromSpeech("90 min"))
        assertEquals(5, parseDurationFromSpeech("1 minute")) // clamped up to the 5-minute minimum
        assertEquals(120, parseDurationFromSpeech("500 minutes")) // clamped to the 2-hour maximum
    }

    @Test fun englishWordNumbers() {
        assertEquals(20, parseDurationFromSpeech("twenty minutes"))
        assertEquals(45, parseDurationFromSpeech("forty five minutes"))
        assertEquals(30, parseDurationFromSpeech("half an hour"))
        assertEquals(15, parseDurationFromSpeech("a quarter of an hour"))
        assertEquals(60, parseDurationFromSpeech("an hour"))
        assertEquals(90, parseDurationFromSpeech("an hour and a half"))
        assertEquals(75, parseDurationFromSpeech("1 hour and 15 minutes"))
        assertEquals(100, parseDurationFromSpeech("1 hour and forty minutes"))
    }

    @Test fun arabicDigitsAndWords() {
        assertEquals(10, parseDurationFromSpeech("شاي على النار لمدة ١٠ دقائق"))
        assertEquals(10, parseDurationFromSpeech("شاي على النار لمدة 10 دقائق"))
        assertEquals(5, parseDurationFromSpeech("خمس دقائق"))
        assertEquals(5, parseDurationFromSpeech("خمسة دقائق"))
        assertEquals(15, parseDurationFromSpeech("ربع ساعة"))
        assertEquals(30, parseDurationFromSpeech("نص ساعة"))
        assertEquals(30, parseDurationFromSpeech("نصف ساعة"))
        assertEquals(60, parseDurationFromSpeech("ساعة"))
        assertEquals(90, parseDurationFromSpeech("ساعة ونص"))
        assertEquals(90, parseDurationFromSpeech("ساعة ونصف"))
        assertEquals(20, parseDurationFromSpeech("عشرين دقيقة"))
        assertEquals(40, parseDurationFromSpeech("أربعين دقيقة"))
        assertEquals(25, parseDurationFromSpeech("خمسة وعشرين دقيقة"))
        assertEquals(120, parseDurationFromSpeech("ساعتين"))
    }

    @Test fun snapsToFiveMinuteSteps() {
        assertEquals(10, parseDurationFromSpeech("12 minutes")) // 2.4 steps -> 2 steps
        assertEquals(20, parseDurationFromSpeech("18 minutes")) // 3.6 steps -> 4 steps
        assertEquals(35, parseDurationFromSpeech("33 دقيقة"))
    }

    @Test fun bareNumberOnlyWhenInRange() {
        assertEquals(45, parseDurationFromSpeech("set it for 45"))
        assertNull(parseDurationFromSpeech("turn on the oven for 3")) // too short to be minutes
        assertNull(parseDurationFromSpeech("no duration here"))
        assertNull(parseDurationFromSpeech(""))
    }

    // ---------------------------------------------------------------- task extraction

    @Test fun splitsTaskAndDuration() {
        val en = extractTaskAndDuration("tea on the stove for 10 minutes")
        assertEquals("tea on the stove", en.task)
        assertEquals(10, en.minutes)

        val ar = extractTaskAndDuration("شاي على النار لمدة ١٠ دقائق")
        assertEquals("شاي على النار", ar.task)
        assertEquals(10, ar.minutes)
    }

    @Test fun keepsWholeSentenceAsTaskWhenNoDuration() {
        val parsed = extractTaskAndDuration("المكواة ما زالت موصولة")
        assertEquals("المكواة ما زالت موصولة", parsed.task)
        assertNull(parsed.minutes)
    }

    @Test fun trailingDurationIsRemoved() {
        val parsed = extractTaskAndDuration("put the soup on for twenty minutes")
        assertEquals("put the soup on", parsed.task)
        assertEquals(20, parsed.minutes)
    }

    // ---------------------------------------------------------------- maths

    @Test fun clampsAndStepsMinutes() {
        assertEquals(5, clampMinutes(0))
        assertEquals(5, clampMinutes(-40))
        assertEquals(120, clampMinutes(999))
        assertEquals(30, clampMinutes(31))
        assertEquals(65, clampMinutes(63))
    }

    @Test fun angleRoundTrip() {
        for (m in MIN_MINUTES..MAX_MINUTES step STEP_MINUTES) {
            assertEquals(m, minutesForAngle(angleForMinutes(m)))
        }
    }

    @Test fun formatsDurationsWithWesternDigits() {
        assertEquals("30 دقيقة", formatDuration(30, "ar"))
        assertEquals("ساعتان", formatDuration(120, "ar"))
        assertEquals("1 ساعة و30 دقيقة", formatDuration(90, "ar"))
        assertEquals("5 دقائق", formatDuration(5, "ar"))
        assertEquals("30 min", formatDuration(30, "en"))
        assertEquals("1 hr 30 min", formatDuration(90, "en"))
        assertEquals("2 hr", formatDuration(120, "en"))
    }

    @Test fun westernDigitsOnly() {
        assertEquals("45", toWesternDigits("٤٥"))
        assertEquals("10", toWesternDigits("١٠"))
        assertTrue(toWesternDigits("abc 12").none { it in '٠'..'٩' })
    }

    @Test fun clockUsesWesternDigits() {
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.DECEMBER, 30, 14, 5, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        assertEquals("2:05 م", formatClock(cal.timeInMillis, "ar"))
        assertEquals("2:05 PM", formatClock(cal.timeInMillis, "en"))
    }

    // ---------------------------------------------------------------- settings + reminders

    @Test fun settingsSanitiseAndUpdate() {
        val defaults = Settings()
        assertEquals("ar", defaults.lang)
        assertEquals("dark", defaults.mode)
        assertEquals("rotary", defaults.durationControl)
        assertEquals("chime_vibrate", defaults.feedbackMode)
        assertEquals(RecordingAnimation.ARC, defaults.voiceAnimation)
        assertEquals(30, defaults.defaultDuration)

        val s = defaults.update("lang", "en").update("mode", "light").update("textSize", "xlarge")
            .update("highContrast", true).update("defaultDuration", 999).update("voiceEnabled", false)
        assertEquals("en", s.lang)
        assertEquals("light", s.mode)
        assertEquals(120, s.defaultDuration)
        assertEquals(false, s.boolValue("voiceEnabled"))

        // Invalid values are ignored.
        assertEquals(s, s.update("mode", "neon").update("lang", "fr").update("textSize", "huge"))
        assertEquals(s.update("lang", "fr"), s)

        // Round trip through JSON.
        assertEquals(s, Settings.fromJson(s.toJson()))
        assertEquals(defaults, Settings.fromJson(null))
        assertEquals(defaults, Settings.fromJson(org.json.JSONObject()))
    }

    @Test fun effectiveMinutesHonoursKnobSwitch() {
        val on = Settings(knobEnabled = true, defaultDuration = 45)
        assertEquals(30, on.effectiveMinutes(30))
        val off = Settings(knobEnabled = false, defaultDuration = 45)
        assertEquals(45, off.effectiveMinutes(90))
    }

    @Test fun reminderLifecycle() {
        val now = 1_800_000_000_000L
        val r = Reminder(
            id = "r1", task = "شاي على النار", minutes = 30, createdAt = now,
            dueAt = now + 30 * 60_000L,
        )
        assertNull(nextDueReminder(listOf(r), now))
        assertEquals(r, nextDueReminder(listOf(r), now + 30 * 60_000L))

        val snoozed = snoozeReminder(r, now + 30 * 60_000L)
        assertEquals(now + 35 * 60_000L, snoozed.dueAt)
        assertEquals(false, snoozed.fired)
        assertEquals(1, snoozed.snoozedCount)
        assertNull(nextDueReminder(listOf(snoozed), now + 30 * 60_000L))

        val done = markDone(r, now + 60_000L)
        assertEquals("done", done.status)
        assertTrue(historyReminders(listOf(done, snoozed)).map { it.id } == listOf("r1"))

        // A fired reminder is not due again until it is snoozed.
        assertNull(nextDueReminder(listOf(r.copy(fired = true)), now + 31 * 60_000L))
    }

    @Test fun remainingRoundsUpToFiveMinutes() {
        val now = 1_800_000_000_000L
        fun r(msLeft: Long) = Reminder(id = "x", task = "t", minutes = 30, createdAt = now, dueAt = now + msLeft)
        assertEquals(30, remainingFor(r(30 * 60_000L), now).roundedMinutes)
        assertEquals(true, remainingFor(r(0L), now).expired)
        assertEquals(true, remainingFor(r(30_000L), now).lessThanMinute)
        val soon = remainingFor(r(4 * 60_000L + 1), now)
        assertEquals(false, soon.expired)
        assertEquals(5, soon.roundedMinutes) // 5 min left rounds to 5, never below the 5-minute floor
        assertEquals(30, remainingFor(r(31 * 60_000L), now).roundedMinutes) // 31 min -> nearest 5 -> 30
        assertEquals(35, remainingFor(r(33 * 60_000L), now).roundedMinutes) // 33 min -> nearest 5 -> 35
    }

    @Test fun reminderJsonRoundTrip() {
        val r = Reminder(
            id = "r9", task = "ميكروويف", minutes = 15, createdAt = 5L, dueAt = 900_005L,
            recordedBy = "voice", hasVideo = true, videoSeconds = 8, snoozedCount = 2,
            durationSelectedBy = "user", durationControlType = "both",
        )
        assertEquals(r, Reminder.fromJson(r.toJson()))
        assertNull(Reminder.fromJson(org.json.JSONObject("{\"id\":\"\",\"task\":\"x\",\"dueAt\":1}")))
        assertNull(Reminder.fromJson(org.json.JSONObject("{\"id\":\"a\",\"task\":\"\",\"dueAt\":1}")))
    }
}
