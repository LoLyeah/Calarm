package dev.calarm.app.domain.scheduler

import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ScheduleResolverTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun `specific date template overrides weekly and daily while overlay stacks`() {
        val monday = LocalDate.of(2026, 12, 28)

        val daily = AlarmTemplate(
            id = "daily",
            name = "Daily Fallback",
            scheduleType = ScheduleType.DAILY,
            items = listOf(TemplateItem(id = "d1", templateId = "daily", title = "Daily", hour = 7, minute = 0))
        )
        val weekly = AlarmTemplate(
            id = "weekly",
            name = "Workday",
            scheduleType = ScheduleType.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.MONDAY),
            items = listOf(TemplateItem(id = "w1", templateId = "weekly", title = "Work", hour = 6, minute = 30))
        )
        val holiday = AlarmTemplate(
            id = "holiday",
            name = "Holiday",
            scheduleType = ScheduleType.SPECIFIC_DATES,
            specificDates = setOf(monday),
            items = listOf(TemplateItem(id = "h1", templateId = "holiday", title = "Sleep In", hour = 9, minute = 30))
        )
        val medsOverlay = AlarmTemplate(
            id = "meds",
            name = "Medication",
            scheduleType = ScheduleType.DAILY,
            isOverlay = true,
            items = listOf(
                TemplateItem(
                    id = "m1",
                    templateId = "meds",
                    title = "Vitamins",
                    entryType = EntryType.REMINDER,
                    alertMode = AlertMode.VIBRATE_ONLY,
                    hour = 9,
                    minute = 0
                )
            )
        )

        val active = ScheduleResolver.templatesActiveOn(monday, listOf(daily, weekly, holiday, medsOverlay))
        assertEquals(setOf("holiday", "meds"), active.map { it.id }.toSet())

        val resolved = ScheduleResolver.resolveForDate(monday, listOf(daily, weekly, holiday, medsOverlay), emptyList(), zone)
        assertEquals(listOf("m1", "h1"), resolved.map { it.item.id })
    }

    @Test
    fun `weekly overrides daily when no specific date exists`() {
        val tuesday = LocalDate.of(2026, 12, 29)
        val daily = AlarmTemplate(id = "daily", name = "Daily", scheduleType = ScheduleType.DAILY)
        val weekly = AlarmTemplate(
            id = "weekly",
            name = "Workday",
            scheduleType = ScheduleType.WEEKLY,
            daysOfWeek = setOf(DayOfWeek.TUESDAY)
        )

        val active = ScheduleResolver.templatesActiveOn(tuesday, listOf(daily, weekly))
        assertEquals(listOf("weekly"), active.map { it.id })
    }

    @Test
    fun `cascade delay shifts target and all subsequent items in same template only`() {
        val date = LocalDate.of(2026, 12, 29)
        val tplA = AlarmTemplate(
            id = "tplA",
            name = "Morning Flow",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "a1", templateId = "tplA", title = "Wake", hour = 7, minute = 0),
                TemplateItem(id = "a2", templateId = "tplA", title = "Shower", hour = 7, minute = 30),
                TemplateItem(id = "a3", templateId = "tplA", title = "Commute", hour = 8, minute = 15)
            )
        )
        val overlay = AlarmTemplate(
            id = "ov",
            name = "Meds",
            scheduleType = ScheduleType.DAILY,
            isOverlay = true,
            items = listOf(
                TemplateItem(id = "o1", templateId = "ov", title = "Pill", hour = 8, minute = 0)
            )
        )

        val initial = ScheduleResolver.resolveForDate(date, listOf(tplA, overlay), emptyList(), zone)
        val wake = initial.first { it.item.id == "a1" }

        val overrides = ScheduleResolver.buildDelayOverrides(
            targetInstance = wake,
            allInstancesOnDate = initial,
            existingOverrides = emptyList(),
            addMinutes = 20,
            cascadeTemplate = true,
            zoneId = zone
        )

        assertEquals(setOf("a1", "a2", "a3"), overrides.map { it.templateItemId }.toSet())
        assertFalse(overrides.any { it.templateItemId == "o1" })

        val updated = ScheduleResolver.resolveForDate(date, listOf(tplA, overlay), overrides, zone)
        assertEquals(LocalDateTime.of(2026, 12, 29, 7, 20), updated.first { it.item.id == "a1" }.effectiveTime)
        assertEquals(LocalDateTime.of(2026, 12, 29, 7, 50), updated.first { it.item.id == "a2" }.effectiveTime)
        assertEquals(LocalDateTime.of(2026, 12, 29, 8, 35), updated.first { it.item.id == "a3" }.effectiveTime)
        assertEquals(LocalDateTime.of(2026, 12, 29, 8, 0), updated.first { it.item.id == "o1" }.effectiveTime)
    }

    @Test
    fun `skipped instance is excluded from upcoming`() {
        val date = LocalDate.of(2026, 12, 29)
        val tpl = AlarmTemplate(
            id = "tpl",
            name = "Daily",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "i1", templateId = "tpl", title = "Early", hour = 7, minute = 0),
                TemplateItem(id = "i2", templateId = "tpl", title = "Late", hour = 8, minute = 0)
            )
        )
        val skip = InstanceOverride(
            id = "i1_$date",
            templateItemId = "i1",
            targetDate = date,
            overrideType = OverrideType.SKIPPED
        )

        val next = ScheduleResolver.findNextUpcoming(
            now = LocalDateTime.of(2026, 12, 29, 6, 30),
            templates = listOf(tpl),
            overrides = listOf(skip),
            zoneId = zone
        )

        assertTrue(next != null)
        assertEquals("i2", next!!.item.id)
    }

    @Test
    fun `attaches effective alert policy and preserves priority tier through cascade delay`() {
        val date = LocalDate.of(2026, 12, 29)
        val customSettings = PrioritySettings()
        val tpl = AlarmTemplate(
            id = "tpl",
            name = "Priority Day",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "vh",
                    templateId = "tpl",
                    title = "Critical Meds",
                    hour = 7,
                    minute = 0,
                    priorityTier = PriorityTier.VERY_HIGH,
                    useGlobalTierDefaults = false,
                    overrides = ItemPriorityOverrides(
                        preReminders = PreReminderConfig(leadMinutes = listOf(45, 10), enableLiveCountdown = true)
                    )
                ),
                TemplateItem(
                    id = "med",
                    templateId = "tpl",
                    title = "Standup",
                    hour = 8,
                    minute = 0,
                    priorityTier = PriorityTier.MEDIUM,
                    useGlobalTierDefaults = true
                )
            )
        )

        val initial = ScheduleResolver.resolveForDate(date, listOf(tpl), emptyList(), zone, customSettings)
        val vh = initial.first { it.item.id == "vh" }
        assertEquals(PriorityTier.VERY_HIGH, vh.effectivePolicy.tier)
        assertEquals(listOf(45, 10), vh.effectivePolicy.preReminders.leadMinutes)
        assertTrue(vh.effectivePolicy.safetyNetEnabled)

        val overrides = ScheduleResolver.buildDelayOverrides(
            targetInstance = vh,
            allInstancesOnDate = initial,
            existingOverrides = emptyList(),
            addMinutes = 15,
            cascadeTemplate = true,
            zoneId = zone
        )
        val shifted = ScheduleResolver.resolveForDate(date, listOf(tpl), overrides, zone, customSettings)
        val shiftedVh = shifted.first { it.item.id == "vh" }
        val shiftedMed = shifted.first { it.item.id == "med" }

        assertEquals(PriorityTier.VERY_HIGH, shiftedVh.effectivePolicy.tier)
        assertEquals(listOf(45, 10), shiftedVh.effectivePolicy.preReminders.leadMinutes)
        assertEquals(LocalDateTime.of(2026, 12, 29, 7, 15), shiftedVh.effectiveTime)
        assertEquals(PriorityTier.MEDIUM, shiftedMed.effectivePolicy.tier)
        assertEquals(LocalDateTime.of(2026, 12, 29, 8, 15), shiftedMed.effectiveTime)
    }

    @Test
    fun `completed instance is excluded from upcoming while remaining visible on date`() {
        val date = LocalDate.of(2026, 12, 29)
        val tpl = AlarmTemplate(
            id = "tpl",
            name = "Daily",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "done1", templateId = "tpl", title = "Done", hour = 7, minute = 0),
                TemplateItem(id = "next2", templateId = "tpl", title = "Next", hour = 8, minute = 0)
            )
        )
        val completed = InstanceOverride(
            id = "done1_$date",
            templateItemId = "done1",
            targetDate = date,
            overrideType = OverrideType.COMPLETED
        )

        val day = ScheduleResolver.resolveForDate(date, listOf(tpl), listOf(completed), zone)
        assertTrue(day.first { it.item.id == "done1" }.isCompleted)

        val next = ScheduleResolver.findNextUpcoming(
            now = LocalDateTime.of(2026, 12, 29, 6, 30),
            templates = listOf(tpl),
            overrides = listOf(completed),
            zoneId = zone
        )
        assertEquals("next2", next?.item?.id)
    }

    @Test
    fun `disabled items remain visible when includeDisabled is true but are excluded from upcoming`() {
        val date = LocalDate.of(2026, 12, 31)
        val tpl = AlarmTemplate(
            id = "tpl",
            name = "Daily",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "i1", templateId = "tpl", title = "Disabled Wake", hour = 7, minute = 0, isEnabled = false),
                TemplateItem(id = "i2", templateId = "tpl", title = "Enabled Reminder", hour = 8, minute = 0, isEnabled = true)
            )
        )

        val visibleOnToday = ScheduleResolver.resolveForDate(
            date = date,
            templates = listOf(tpl),
            overrides = emptyList(),
            zoneId = zone,
            includeDisabled = true
        )
        assertEquals(listOf("i1", "i2"), visibleOnToday.map { it.item.id })
        assertFalse(visibleOnToday.first { it.item.id == "i1" }.item.isEnabled)

        val enabledOnly = ScheduleResolver.resolveForDate(
            date = date,
            templates = listOf(tpl),
            overrides = emptyList(),
            zoneId = zone,
            includeDisabled = false
        )
        assertEquals(listOf("i2"), enabledOnly.map { it.item.id })

        val next = ScheduleResolver.findNextUpcoming(
            now = LocalDateTime.of(2026, 12, 31, 6, 30),
            templates = listOf(tpl),
            overrides = emptyList(),
            zoneId = zone
        )
        assertEquals("i2", next?.item?.id)
    }

    @Test
    fun `starter templates are seeded inactive as examples`() {
        val starters = CalarmRepository.createStarterTemplates()
        assertTrue(starters.isNotEmpty())
        assertTrue(starters.all { !it.isEnabled })
        assertTrue(starters.all { it.items.isNotEmpty() })
        assertTrue(
            ScheduleResolver.resolveUpcoming(
                now = LocalDateTime.of(2026, 12, 31, 6, 0),
                templates = starters,
                overrides = emptyList(),
                zoneId = zone
            ).isEmpty()
        )
    }

    @Test
    fun `findNextUpcoming matches resolveUpcoming across midnight-crossing delays and pulled-forward overrides`() {
        val today = LocalDate.of(2026, 12, 29)
        val tomorrow = today.plusDays(1)
        val dayAfter = today.plusDays(2)

        val tpl = AlarmTemplate(
            id = "tpl",
            name = "Daily",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "early", templateId = "tpl", title = "Early", hour = 0, minute = 15),
                TemplateItem(id = "late", templateId = "tpl", title = "Late", hour = 23, minute = 30)
            )
        )

        val midnightDelay = InstanceOverride(
            id = "late_$today",
            templateItemId = "late",
            targetDate = today,
            overrideType = OverrideType.DELAYED,
            delayMinutes = 60,
            adjustedTriggerEpochMs = LocalDateTime.of(tomorrow, java.time.LocalTime.of(0, 30))
                .atZone(zone).toInstant().toEpochMilli()
        )
        val now = LocalDateTime.of(today, java.time.LocalTime.of(23, 0))
        val expectedMidnight = ScheduleResolver.resolveUpcoming(now, listOf(tpl), listOf(midnightDelay), 7, zone).firstOrNull()
        val actualMidnight = ScheduleResolver.findNextUpcoming(now, listOf(tpl), listOf(midnightDelay), 7, zone)
        assertEquals(expectedMidnight?.instanceKey, actualMidnight?.instanceKey)
        assertEquals("early_$tomorrow", actualMidnight?.instanceKey)

        val pulledForward = InstanceOverride(
            id = "early_$dayAfter",
            templateItemId = "early",
            targetDate = dayAfter,
            overrideType = OverrideType.DELAYED,
            delayMinutes = 0,
            adjustedTriggerEpochMs = LocalDateTime.of(today, java.time.LocalTime.of(23, 45))
                .atZone(zone).toInstant().toEpochMilli()
        )
        val expectedPulled = ScheduleResolver.resolveUpcoming(now, listOf(tpl), listOf(midnightDelay, pulledForward), 7, zone).firstOrNull()
        val actualPulled = ScheduleResolver.findNextUpcoming(now, listOf(tpl), listOf(midnightDelay, pulledForward), 7, zone)
        assertEquals(expectedPulled?.instanceKey, actualPulled?.instanceKey)
        assertEquals("early_$dayAfter", actualPulled?.instanceKey)
    }

    @Test
    fun `resolveEffectiveOnDate merges midnight-carryover delayed instance onto next day timeline`() {
        val jan1 = LocalDate.of(2027, 1, 1)
        val jan2 = LocalDate.of(2027, 1, 2)
        val tpl = AlarmTemplate(
            id = "tpl_night",
            name = "Night Routine",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "late_meds", templateId = "tpl_night", title = "Night Meds", hour = 23, minute = 55, priorityTier = PriorityTier.VERY_HIGH),
                TemplateItem(id = "morning", templateId = "tpl_night", title = "Morning", hour = 7, minute = 0, priorityTier = PriorityTier.HIGH)
            )
        )
        val delayedIntoJan2 = InstanceOverride(
            id = "late_meds_$jan1",
            templateItemId = "late_meds",
            targetDate = jan1,
            overrideType = OverrideType.DELAYED,
            delayMinutes = 30,
            adjustedTriggerEpochMs = LocalDateTime.of(jan2, java.time.LocalTime.of(0, 25))
                .atZone(zone).toInstant().toEpochMilli()
        )

        val jan2Effective = ScheduleResolver.resolveEffectiveOnDate(
            date = jan2,
            templates = listOf(tpl),
            overrides = listOf(delayedIntoJan2),
            zoneId = zone
        )

        assertTrue(jan2Effective.any { it.instanceKey == "late_meds_$jan1" && it.item.title == "Night Meds" })
        assertEquals("late_meds_$jan1", jan2Effective.first().instanceKey)
        assertEquals(LocalDateTime.of(jan2, java.time.LocalTime.of(0, 25)), jan2Effective.first().effectiveTime)
    }
}
