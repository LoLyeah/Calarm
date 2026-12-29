package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class TemplateTransferCodecTest {

    private fun sampleTemplates(): List<AlarmTemplate> = listOf(
        AlarmTemplate(
            id = "t1",
            name = "Exam & Study <Day>",
            description = "Focus blocks with vibrate-only nudges & breaks",
            iconName = "study",
            accentColorArgb = 0xFF9F7BFF,
            isEnabled = true,
            scheduleType = ScheduleType.SPECIFIC_DATES,
            specificDates = setOf(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 4)),
            isOverlay = false,
            priority = 2,
            items = listOf(
                TemplateItem(
                    id = "i1",
                    templateId = "t1",
                    title = "Wake Up",
                    note = "Review flashcards",
                    entryType = EntryType.ALARM,
                    hour = 6,
                    minute = 15,
                    alertMode = AlertMode.SOUND_AND_VIBRATE,
                    vibrationPattern = VibrationPattern.ESCALATING,
                    crescendoEnabled = true,
                    snoozeDurationMin = 10,
                    maxSnoozeCount = 2,
                    dismissChallenge = DismissChallenge.MATH,
                    preNotifyMinutes = 15
                ),
                TemplateItem(
                    id = "i2",
                    templateId = "t1",
                    title = "Silent Library Check",
                    entryType = EntryType.REMINDER,
                    hour = 13,
                    minute = 45,
                    alertMode = AlertMode.VIBRATE_ONLY,
                    vibrationPattern = VibrationPattern.HEARTBEAT,
                    snoozeDurationMin = 5,
                    preNotifyMinutes = 10
                )
            )
        ),
        AlarmTemplate(
            id = "t2",
            name = "Workweek",
            scheduleType = ScheduleType.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
            isOverlay = true,
            items = listOf(
                TemplateItem(
                    id = "i3",
                    templateId = "t2",
                    title = "Standup",
                    entryType = EntryType.REMINDER,
                    hour = 9,
                    minute = 30,
                    alertMode = AlertMode.VIBRATE_ONLY
                )
            )
        )
    )

    @Test
    fun `json round trip preserves templates, schedules, and vibrate only modes`() {
        val original = sampleTemplates()
        val exported = TemplateTransferCodec.export(original, TemplateTransferFormat.JSON)
        val parsed = TemplateTransferCodec.parse(exported)

        assertEquals(TemplateTransferFormat.JSON, parsed.format)
        assertEquals(2, parsed.templates.size)

        val first = parsed.templates[0]
        assertEquals("Exam & Study <Day>", first.name)
        assertEquals(ScheduleType.SPECIFIC_DATES, first.scheduleType)
        assertEquals(setOf(LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 4)), first.specificDates)
        assertEquals(0xFF9F7BFF, first.accentColorArgb)
        assertEquals(2, first.items.size)
        assertEquals(DismissChallenge.MATH, first.items[0].dismissChallenge)
        assertEquals(AlertMode.VIBRATE_ONLY, first.items[1].alertMode)
        assertEquals(VibrationPattern.HEARTBEAT, first.items[1].vibrationPattern)

        val second = parsed.templates[1]
        assertTrue(second.isOverlay)
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), second.daysOfWeek)
    }

    @Test
    fun `xml round trip preserves escaped characters and all fields`() {
        val original = sampleTemplates()
        val exported = TemplateTransferCodec.export(original, TemplateTransferFormat.XML)
        assertTrue(exported.contains("&amp;"))
        assertTrue(exported.contains("&lt;Day&gt;"))

        val parsed = TemplateTransferCodec.parse(exported)
        assertEquals(TemplateTransferFormat.XML, parsed.format)
        assertEquals(2, parsed.templates.size)

        val first = parsed.templates[0]
        assertEquals("Exam & Study <Day>", first.name)
        assertEquals("Focus blocks with vibrate-only nudges & breaks", first.description)
        assertEquals(ScheduleType.SPECIFIC_DATES, first.scheduleType)
        assertEquals(6, first.items[0].hour)
        assertEquals(15, first.items[0].minute)
        assertEquals(AlertMode.VIBRATE_ONLY, first.items[1].alertMode)

        val second = parsed.templates[1]
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY), second.daysOfWeek)
        assertTrue(second.isOverlay)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `empty import fails cleanly`() {
        TemplateTransferCodec.parse("   ")
    }
}
