package dev.calarm.app.ui

import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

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

    @Test
    fun formatCountdownUsesEpochDeltaAcrossSpringForwardAndFallBackDst() {
        val ny = ZoneId.of("America/New_York")
        val template = AlarmTemplate(id = "t", name = "DST", scheduleType = ScheduleType.DAILY)
        val item = TemplateItem(id = "i", templateId = "t", title = "Wake", hour = 3, minute = 30, priorityTier = PriorityTier.HIGH)

        val springNow = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, ny)
        val springTarget = ZonedDateTime.of(2026, 3, 8, 3, 30, 0, 0, ny)
        val springState = CalarmUiState(
            now = springNow.toLocalDateTime(),
            nowEpochMs = springNow.toInstant().toEpochMilli()
        )
        val springInstance = ResolvedAlarmInstance(
            template = template,
            item = item,
            scheduledDate = LocalDate.of(2026, 3, 8),
            originalTime = springTarget.toLocalDateTime(),
            effectiveTime = springTarget.toLocalDateTime(),
            effectiveEpochMs = springTarget.toInstant().toEpochMilli()
        )
        assertEquals("in 1h 0m", springState.formatCountdown(springInstance))

        val fallNow = ZonedDateTime.of(2026, 11, 1, 0, 30, 0, 0, ny)
        val fallTarget = ZonedDateTime.of(2026, 11, 1, 2, 30, 0, 0, ny)
        val fallState = CalarmUiState(
            now = fallNow.toLocalDateTime(),
            nowEpochMs = fallNow.toInstant().toEpochMilli()
        )
        val fallInstance = ResolvedAlarmInstance(
            template = template,
            item = item.copy(hour = 2, minute = 30),
            scheduledDate = LocalDate.of(2026, 11, 1),
            originalTime = fallTarget.toLocalDateTime(),
            effectiveTime = fallTarget.toLocalDateTime(),
            effectiveEpochMs = fallTarget.toInstant().toEpochMilli()
        )
        assertEquals("in 3h 0m", fallState.formatCountdown(fallInstance))
    }

    @Test
    fun fallBackAlreadyFiredAmbiguousHourAlarmIsNotShownAsUpcoming() {
        val template = AlarmTemplate(id = "t", name = "DST", scheduleType = ScheduleType.DAILY)
        val item = TemplateItem(id = "i", templateId = "t", title = "Early", hour = 1, minute = 30, priorityTier = PriorityTier.HIGH)

        val firedAtEdt = ZonedDateTime.of(2026, 11, 1, 1, 30, 0, 0, ZoneOffset.ofHours(-4))
        val laterAtEst = ZonedDateTime.of(2026, 11, 1, 1, 15, 0, 0, ZoneOffset.ofHours(-5))

        val stateAtEst = CalarmUiState(
            now = laterAtEst.toLocalDateTime(),
            nowEpochMs = laterAtEst.toInstant().toEpochMilli()
        )
        val firedInstance = ResolvedAlarmInstance(
            template = template,
            item = item,
            scheduledDate = LocalDate.of(2026, 11, 1),
            originalTime = firedAtEdt.toLocalDateTime(),
            effectiveTime = firedAtEdt.toLocalDateTime(),
            effectiveEpochMs = firedAtEdt.toInstant().toEpochMilli()
        )

        assertTrue(laterAtEst.toInstant().toEpochMilli() > firedAtEdt.toInstant().toEpochMilli())
        assertFalse(stateAtEst.isUpcoming(firedInstance))
    }
}
