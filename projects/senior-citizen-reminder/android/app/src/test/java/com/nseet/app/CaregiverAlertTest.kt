package com.nseet.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Caregiver alert timing (2027-01-02). */
class CaregiverAlertTest {
    private val due = 1_000_000L
    private fun r(status: String = "active", fired: Boolean = true) = Reminder(
        id = "x", task = "Reminder 1", minutes = 10, createdAt = due - 600_000L, dueAt = due, status = status, fired = fired,
    )

    @Test fun offByDefault_neverAlerts() {
        assertFalse(Settings().caregiverEnabled)
        assertFalse(CaregiverAlert.shouldAlert(false, r(), due + 60 * 60_000L, 10, false))
    }

    @Test fun alertsOnlyAfterDelay() {
        assertFalse(CaregiverAlert.shouldAlert(true, r(), due + 9 * 60_000L, 10, false))
        assertTrue(CaregiverAlert.shouldAlert(true, r(), due + 10 * 60_000L, 10, false))
        assertFalse(CaregiverAlert.shouldAlert(true, r(), due + 14 * 60_000L, 15, false))
        assertTrue(CaregiverAlert.shouldAlert(true, r(), due + 5 * 60_000L, 5, false))
    }

    @Test fun acknowledgedOrNotFired_neverAlerts() {
        assertFalse(CaregiverAlert.shouldAlert(true, r(status = "done"), due + 60 * 60_000L, 10, false))
        assertFalse(CaregiverAlert.shouldAlert(true, r(fired = false), due + 60 * 60_000L, 10, false))
    }

    @Test fun alreadyHandled_neverAlertsAgain() {
        assertFalse(CaregiverAlert.shouldAlert(true, r(), due + 60 * 60_000L, 10, true))
    }

    @Test fun delaySetting_acceptsOnly5_10_15_andDefaultsTo10() {
        assertEquals(10, Settings().caregiverDelayMin)
        assertEquals(5, Settings().update("caregiverDelayMin", "5").caregiverDelayMin)
        assertEquals(15, Settings().update("caregiverDelayMin", 15).caregiverDelayMin)
        assertEquals(10, Settings().update("caregiverDelayMin", "7").caregiverDelayMin)
    }

    @Test fun message_followsLanguage_andNamesReminder() {
        assertTrue(CaregiverAlert.message("Reminder 2", "en").contains("Reminder 2"))
        assertTrue(CaregiverAlert.message("تذكير 2", "ar").contains("تذكير 2"))
    }
}
