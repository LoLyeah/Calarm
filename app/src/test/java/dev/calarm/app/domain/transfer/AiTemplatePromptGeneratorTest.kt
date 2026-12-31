package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VibrationPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class AiTemplatePromptGeneratorTest {

    @Test
    fun `json prompt covers v2 schema enums, icons, placeholder, and parses example cleanly`() {
        val prompt = AiTemplatePromptGenerator.buildPrompt(TemplateTransferFormat.JSON)

        assertTrue(prompt.contains("JSON"))
        assertTrue(prompt.contains("v${TemplateExportBundle.CURRENT_SCHEMA_VERSION}"))
        assertTrue(prompt.contains("MY SCHEDULE / ROUTINE:"))
        assertTrue(prompt.contains("[Describe your routine"))
        ScheduleType.entries.forEach { assertTrue(prompt.contains(it.name)) }
        EntryType.entries.forEach { assertTrue(prompt.contains(it.name)) }
        PriorityTier.entries.forEach { assertTrue(prompt.contains(it.name)) }
        AlertMode.entries.forEach { assertTrue(prompt.contains(it.name)) }
        VibrationPattern.entries.forEach { assertTrue(prompt.contains(it.name)) }
        DismissChallenge.entries.forEach { assertTrue(prompt.contains(it.name)) }
        VeryHighDismissalMode.entries.forEach { assertTrue(prompt.contains(it.name)) }
        AiTemplatePromptGenerator.supportedIcons.forEach { assertTrue(prompt.contains(it)) }

        val example = AiTemplatePromptGenerator.sampleExample(TemplateTransferFormat.JSON)
        val parsed = TemplateTransferCodec.parse(example)
        assertEquals(TemplateTransferFormat.JSON, parsed.format)
        assertEquals(TemplateExportBundle.CURRENT_SCHEMA_VERSION, parsed.schemaVersion)
        assertTrue("Expected zero warnings, got: ${parsed.warnings}", parsed.warnings.isEmpty())
        assertEquals(1, parsed.templates.size)

        val tpl = parsed.templates.first()
        assertEquals("Weekday Flow", tpl.name)
        assertEquals(2, tpl.items.size)
        assertEquals(
            setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
            ),
            tpl.daysOfWeek
        )
        assertEquals(PriorityTier.HIGH, tpl.items[0].priorityTier)
        assertFalse(tpl.items[0].useGlobalTierDefaults)
        assertEquals(DismissChallenge.MATH, tpl.items[0].dismissChallenge)
        assertEquals(listOf(15), tpl.items[0].overrides?.preReminders?.leadMinutes)
        assertEquals(PriorityTier.MEDIUM, tpl.items[1].priorityTier)
        assertEquals(AlertMode.VIBRATE_ONLY, tpl.items[1].alertMode)
        assertEquals(VibrationPattern.DOT_DASH, tpl.items[1].vibrationPattern)
    }

    @Test
    fun `xml prompt includes v2 rules, custom routine note, and parses example cleanly`() {
        val customNote = "Mon-Fri wake 06:30 math dismiss, 09:00 vibrate-only standup"
        val prompt = AiTemplatePromptGenerator.buildPrompt(
            format = TemplateTransferFormat.XML,
            userRoutineNote = customNote
        )

        assertTrue(prompt.contains("XML"))
        assertTrue(prompt.contains("<calarmExport"))
        assertTrue(prompt.contains("<veryHigh"))
        assertTrue(prompt.endsWith(customNote))

        val example = AiTemplatePromptGenerator.sampleExample(TemplateTransferFormat.XML)
        val parsed = TemplateTransferCodec.parse(example)
        assertEquals(TemplateTransferFormat.XML, parsed.format)
        assertEquals(TemplateExportBundle.CURRENT_SCHEMA_VERSION, parsed.schemaVersion)
        assertTrue("Expected zero warnings, got: ${parsed.warnings}", parsed.warnings.isEmpty())
        assertEquals(1, parsed.templates.size)
        val tpl = parsed.templates.first()
        assertEquals("Weekday Flow", tpl.name)
        assertEquals(2, tpl.items.size)
        assertEquals(PriorityTier.HIGH, tpl.items[0].priorityTier)
        assertEquals(PriorityTier.MEDIUM, tpl.items[1].priorityTier)
    }
}
