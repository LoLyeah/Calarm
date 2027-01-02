package dev.calarm.app.ui

import dev.calarm.app.data.prefs.UserPreferences
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class CalarmUiStateFormattingTest {

    @Test
    fun formats24HourAnd12HourTimes() {
        val state24 = CalarmUiState(preferences = UserPreferences(use24HourClock = true))
        val state12 = CalarmUiState(preferences = UserPreferences(use24HourClock = false))

        assertEquals("06:45", state24.formatTime(LocalDateTime.of(2026, 6, 1, 6, 45)))
        assertEquals("23:05", state24.formatHourMinute(23, 5))
        assertEquals("00:00", state24.formatHourMinute(-5, -10))
        assertEquals("23:59", state24.formatHourMinute(99, 99))

        assertEquals("23:15", state24.formatAlertTime("23:15"))
        assertEquals("not-a-time", state24.formatAlertTime("not-a-time"))

        val formatted12 = state12.formatHourMinute(13, 5)
        assertEquals(true, formatted12.startsWith("1:05"))
    }
}
