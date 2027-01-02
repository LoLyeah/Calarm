package dev.calarm.app.domain.scheduler

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TriggerKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class TriggerPlannerTest {

    private val utc = ZoneId.of("UTC")

    @Test
    fun `expands main multiple pre-reminders live countdown safety net and horizon refill`() {
        val now = LocalDateTime.of(2026, 12, 29, 6, 0)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val template = AlarmTemplate(
            id = "t1",
            name = "Workday",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "vh1",
                    templateId = "t1",
                    title = "Insulin",
                    hour = 8,
                    minute = 0,
                    priorityTier = PriorityTier.VERY_HIGH,
                    useGlobalTierDefaults = true
                ),
                TemplateItem(
                    id = "low1",
                    templateId = "t1",
                    title = "Hydrate",
                    hour = 9,
                    minute = 0,
                    priorityTier = PriorityTier.LOW,
                    useGlobalTierDefaults = true
                )
            )
        )
        val upcoming = ScheduleResolver.resolveUpcoming(now, listOf(template), emptyList(), daysAhead = 1, zoneId = utc)
        val safetyNet = SafetyNetState(
            instanceKey = "sn_item_2026-12-29",
            templateItemId = "sn_item",
            scheduledDate = LocalDate.of(2026, 12, 29),
            phase = SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED,
            attemptCount = 1,
            nextRetriggerEpochMs = nowMs + 4 * 60_000L,
            lastTriggeredEpochMs = nowMs - 60_000L
        )

        val planned = TriggerPlanner.plan(
            nowEpochMs = nowMs,
            zoneId = utc,
            upcomingInstances = upcoming.filter { it.scheduledDate == LocalDate.of(2026, 12, 29) },
            activeSafetyNets = listOf(safetyNet)
        )

        val vhTriggers = planned.filter { it.instanceKey == "vh1_2026-12-29" }
        assertEquals(1, vhTriggers.count { it.kind == TriggerKind.MAIN })
        assertEquals(3, vhTriggers.count { it.kind == TriggerKind.PRE_REMINDER })
        assertEquals(1, vhTriggers.count { it.kind == TriggerKind.LIVE_COUNTDOWN_START })
        assertTrue(vhTriggers.first { it.kind == TriggerKind.MAIN }.useAlarmClock)

        val lowMain = planned.first { it.instanceKey == "low1_2026-12-29" && it.kind == TriggerKind.MAIN }
        assertFalse("Low priority must not use setAlarmClock", lowMain.useAlarmClock)

        assertTrue(planned.any { it.kind == TriggerKind.SAFETY_NET_RETRIGGER && it.useAlarmClock })
        assertTrue(planned.any { it.kind == TriggerKind.HORIZON_REFILL && it.requestCode == TriggerPlanner.HORIZON_REFILL_REQUEST_CODE })
        assertEquals(planned.size, planned.map { it.requestCode }.distinct().size)
    }

    @Test
    fun `request code collision probing resolves duplicates deterministically`() {
        val used = mutableSetOf<Int>()
        val first = TriggerPlanner.allocateRequestCode("same_key", used)
        val second = TriggerPlanner.allocateRequestCode("same_key", used)
        val third = TriggerPlanner.allocateRequestCode("same_key", used)

        assertEquals(3, setOf(first, second, third).size)
        assertTrue(first >= 1000 && first < 0x70000000)
        assertTrue(second == first + 1)
        assertTrue(third == first + 2)
    }

    @Test
    fun `slot cap prioritizes safety nets first and keeps total within cap`() {
        val now = LocalDateTime.of(2026, 12, 29, 0, 0)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val items = (1..20).map { i ->
            TemplateItem(
                id = "i$i",
                templateId = "t",
                title = "Item $i",
                hour = (i % 23) + 1,
                minute = 0,
                priorityTier = PriorityTier.HIGH,
                useGlobalTierDefaults = true
            )
        }
        val tpl = AlarmTemplate(id = "t", name = "Dense", scheduleType = ScheduleType.DAILY, items = items)
        val upcoming = ScheduleResolver.resolveUpcoming(now, listOf(tpl), emptyList(), daysAhead = 3, zoneId = utc)
        val safetyNet = SafetyNetState(
            instanceKey = "critical_active",
            templateItemId = "i20",
            scheduledDate = LocalDate.of(2026, 12, 29),
            phase = SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION,
            attemptCount = 2,
            nextRetriggerEpochMs = nowMs + 5 * 60_000L
        )

        val planned = TriggerPlanner.plan(
            nowEpochMs = nowMs,
            zoneId = utc,
            upcomingInstances = upcoming,
            activeSafetyNets = listOf(safetyNet),
            maxSlots = 10
        )

        assertEquals(10, planned.size)
        assertTrue(planned.any { it.kind == TriggerKind.SAFETY_NET_RETRIGGER && it.instanceKey == "critical_active" })
        assertTrue(planned.any { it.kind == TriggerKind.HORIZON_REFILL })
    }

    @Test
    fun `skips pre-reminders for snoozed items and past lead times`() {
        val now = LocalDateTime.of(2026, 12, 29, 7, 50)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val tpl = AlarmTemplate(
            id = "t",
            name = "Morning",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "a", templateId = "t", title = "Soon", hour = 8, minute = 0, priorityTier = PriorityTier.HIGH),
                TemplateItem(id = "b", templateId = "t", title = "Snoozed", hour = 9, minute = 0, priorityTier = PriorityTier.HIGH)
            )
        )
        val resolved = ScheduleResolver.resolveForDate(
            date = LocalDate.of(2026, 12, 29),
            templates = listOf(tpl),
            overrides = emptyList(),
            zoneId = utc,
            prioritySettings = PrioritySettings()
        ).map { inst ->
            if (inst.item.id == "b") inst.copy(isSnoozed = true) else inst
        }

        val planned = TriggerPlanner.plan(nowMs, utc, resolved, emptyList())
        val aPres = planned.filter { it.instanceKey == "a_2026-12-29" && it.kind == TriggerKind.PRE_REMINDER }
        assertEquals(listOf(5), aPres.map { it.preReminderLeadMinutes })

        val bPres = planned.filter { it.instanceKey == "b_2026-12-29" && it.kind == TriggerKind.PRE_REMINDER }
        assertTrue("Snoozed item must not schedule pre-reminders", bPres.isEmpty())
    }

    @Test
    fun `differential sync cancels only stale triggers and keeps unchanged triggers intact`() {
        val now = LocalDateTime.of(2026, 12, 29, 6, 0)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val tpl = AlarmTemplate(
            id = "t",
            name = "Day",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "keep", templateId = "t", title = "Keep", hour = 7, minute = 0, priorityTier = PriorityTier.LOW),
                TemplateItem(id = "move", templateId = "t", title = "Move", hour = 8, minute = 0, priorityTier = PriorityTier.LOW)
            )
        )
        val firstRun = TriggerPlanner.plan(
            nowMs,
            utc,
            ScheduleResolver.resolveForDate(LocalDate.of(2026, 12, 29), listOf(tpl), emptyList(), utc),
            emptyList()
        )
        val existing = firstRun.map {
            ExistingTriggerRecord(
                triggerId = it.triggerId,
                requestCode = it.requestCode,
                instanceKey = it.instanceKey,
                triggerKind = it.kind,
                slotIndex = it.slotIndex,
                triggerEpochMs = it.triggerEpochMs,
                priorityTier = it.priorityTier,
                action = it.action
            )
        }

        val updatedTpl = tpl.copy(
            items = listOf(
                TemplateItem(id = "keep", templateId = "t", title = "Keep", hour = 7, minute = 0, priorityTier = PriorityTier.LOW),
                TemplateItem(id = "move", templateId = "t", title = "Move", hour = 8, minute = 30, priorityTier = PriorityTier.LOW)
            )
        )
        val secondRun = TriggerPlanner.plan(
            nowMs,
            utc,
            ScheduleResolver.resolveForDate(LocalDate.of(2026, 12, 29), listOf(updatedTpl), emptyList(), utc),
            emptyList(),
            existingTriggers = existing
        )

        val diff = TriggerPlanner.diff(existing, secondRun)
        assertTrue(diff.unchanged.any { it.instanceKey == "keep_2026-12-29" })
        assertTrue(diff.toCancel.any { it.instanceKey == "move_2026-12-29" })
        assertTrue(diff.toSchedule.any { it.instanceKey == "move_2026-12-29" })
        assertFalse(diff.toCancel.any { it.instanceKey == "keep_2026-12-29" })
    }

    @Test
    fun `horizon refill schedules across DST spring-forward boundary`() {
        val nyZone = ZoneId.of("America/New_York")
        val beforeDst = LocalDateTime.of(2026, 3, 7, 23, 0)
        val nowMs = beforeDst.atZone(nyZone).toInstant().toEpochMilli()
        val planned = TriggerPlanner.plan(nowMs, nyZone, emptyList(), emptyList())
        val refill = planned.first { it.kind == TriggerKind.HORIZON_REFILL }

        assertEquals(TriggerPlanner.HORIZON_REFILL_REQUEST_CODE, refill.requestCode)
        assertTrue(refill.triggerEpochMs > nowMs)
        val refillLocal = java.time.Instant.ofEpochMilli(refill.triggerEpochMs).atZone(nyZone).toLocalTime()
        assertEquals(3, refillLocal.hour)
        assertEquals(30, refillLocal.minute)
    }

    @Test
    fun `forceReRegisterAll and payload contentHash changes trigger rescheduling`() {
        val now = LocalDateTime.of(2026, 12, 29, 6, 0)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val tpl = AlarmTemplate(
            id = "t",
            name = "Day",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "a", templateId = "t", title = "Original Title", hour = 7, minute = 0, priorityTier = PriorityTier.HIGH)
            )
        )
        val firstRun = TriggerPlanner.plan(
            nowMs,
            utc,
            ScheduleResolver.resolveForDate(LocalDate.of(2026, 12, 29), listOf(tpl), emptyList(), utc),
            emptyList()
        )
        val existing = firstRun.map {
            ExistingTriggerRecord(
                triggerId = it.triggerId,
                requestCode = it.requestCode,
                instanceKey = it.instanceKey,
                triggerKind = it.kind,
                slotIndex = it.slotIndex,
                triggerEpochMs = it.triggerEpochMs,
                priorityTier = it.priorityTier,
                action = it.action,
                contentHash = it.contentHash
            )
        }

        val forcedDiff = TriggerPlanner.diff(existing, firstRun, forceReRegisterAll = true)
        assertTrue(forcedDiff.unchanged.isEmpty())
        assertEquals(firstRun.size, forcedDiff.toSchedule.size)

        val editedTpl = tpl.copy(
            items = listOf(
                TemplateItem(id = "a", templateId = "t", title = "Edited Title", hour = 7, minute = 0, priorityTier = PriorityTier.HIGH)
            )
        )
        val editedRun = TriggerPlanner.plan(
            nowMs,
            utc,
            ScheduleResolver.resolveForDate(LocalDate.of(2026, 12, 29), listOf(editedTpl), emptyList(), utc),
            emptyList(),
            existingTriggers = existing
        )
        val contentDiff = TriggerPlanner.diff(existing, editedRun, forceReRegisterAll = false)
        assertTrue(contentDiff.toSchedule.any { it.instanceKey == "a_2026-12-29" && it.kind == TriggerKind.MAIN })
        assertTrue(contentDiff.toCancel.any { it.instanceKey == "a_2026-12-29" && it.triggerKind == TriggerKind.MAIN })
    }

    @Test
    fun `plans watchdog safety net retrigger during active ringing and retriggering phases`() {
        val now = LocalDateTime.of(2026, 12, 29, 7, 0)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val ringingState = SafetyNetState(
            instanceKey = "vh_2026-12-29",
            templateItemId = "vh",
            scheduledDate = LocalDate.of(2026, 12, 29),
            phase = SafetyNetPhase.RINGING,
            attemptCount = 0,
            nextRetriggerEpochMs = nowMs + 9 * 60_000L,
            lastTriggeredEpochMs = nowMs
        )
        val planned = TriggerPlanner.plan(nowMs, utc, emptyList(), listOf(ringingState))
        assertTrue(planned.any { it.kind == TriggerKind.SAFETY_NET_RETRIGGER && it.instanceKey == "vh_2026-12-29" })
    }

    @Test
    fun `plans 5 minute live pill trigger when liveIslandWindow is WITHIN_5_MINUTES`() {
        val now = LocalDateTime.of(2026, 12, 29, 6, 0)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val tpl = AlarmTemplate(
            id = "t5",
            name = "Morning",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "high_alarm",
                    templateId = "t5",
                    title = "Wake Up",
                    hour = 7,
                    minute = 0,
                    priorityTier = PriorityTier.HIGH,
                    useGlobalTierDefaults = true
                ),
                TemplateItem(
                    id = "vh_alarm",
                    templateId = "t5",
                    title = "Critical Meds",
                    hour = 8,
                    minute = 0,
                    priorityTier = PriorityTier.VERY_HIGH,
                    useGlobalTierDefaults = true
                )
            )
        )
        val upcoming = ScheduleResolver.resolveForDate(LocalDate.of(2026, 12, 29), listOf(tpl), emptyList(), utc)
        val planned = TriggerPlanner.plan(
            nowEpochMs = nowMs,
            zoneId = utc,
            upcomingInstances = upcoming,
            activeSafetyNets = emptyList(),
            liveIslandWindow = LiveIslandWindow.WITHIN_5_MINUTES
        )

        val highLive = planned.first {
            it.instanceKey == "high_alarm_2026-12-29" && it.kind == TriggerKind.LIVE_COUNTDOWN_START
        }
        val expectedHighTriggerMs = LocalDateTime.of(2026, 12, 29, 6, 55).atZone(utc).toInstant().toEpochMilli()
        assertEquals(5, highLive.preReminderLeadMinutes)
        assertEquals(expectedHighTriggerMs, highLive.triggerEpochMs)

        val vhLive = planned.first {
            it.instanceKey == "vh_alarm_2026-12-29" && it.kind == TriggerKind.LIVE_COUNTDOWN_START
        }
        assertEquals(60, vhLive.preReminderLeadMinutes)
    }

    @Test
    fun `event scheduled 10m ahead with 60 15 5 pre-reminders schedules only 5m and stale broadcasts are rejected`() {
        val now = LocalDateTime.of(2027, 1, 2, 7, 50)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val tpl = AlarmTemplate(
            id = "t_soon",
            name = "Critical",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "vh_soon",
                    templateId = "t_soon",
                    title = "Flight Gate",
                    hour = 8,
                    minute = 0,
                    priorityTier = PriorityTier.VERY_HIGH,
                    useGlobalTierDefaults = true
                )
            )
        )
        val resolved = ScheduleResolver.resolveForDate(LocalDate.of(2027, 1, 2), listOf(tpl), emptyList(), utc)
        val planned = TriggerPlanner.plan(nowMs, utc, resolved, emptyList())
        val preReminders = planned.filter { it.kind == TriggerKind.PRE_REMINDER && it.instanceKey == "vh_soon_2027-01-02" }
        assertEquals(listOf(5), preReminders.map { it.preReminderLeadMinutes })

        assertTrue(dev.calarm.app.service.LiveIslandFormatter.isStalePreTrigger(nowMs - 1_000L, nowMs))
        assertTrue(dev.calarm.app.service.LiveIslandFormatter.isStalePreTrigger(nowMs + 4_000L, nowMs))
        assertFalse(dev.calarm.app.service.LiveIslandFormatter.isStalePreTrigger(nowMs + 60_000L, nowMs))
    }

    @Test
    fun `live island selection prefers active priority live countdown over earlier non-priority alarm`() {
        val now = LocalDateTime.of(2027, 1, 2, 7, 15)
        val nowMs = now.atZone(utc).toInstant().toEpochMilli()
        val tpl = AlarmTemplate(
            id = "t_mix",
            name = "Mixed",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(id = "low_earlier", templateId = "t_mix", title = "Drink Water", hour = 7, minute = 30, priorityTier = PriorityTier.LOW),
                TemplateItem(id = "vh_active", templateId = "t_mix", title = "Take Meds", hour = 8, minute = 0, priorityTier = PriorityTier.VERY_HIGH)
            )
        )
        val upcoming = ScheduleResolver.resolveUpcoming(now, listOf(tpl), emptyList(), daysAhead = 1, zoneId = utc)
        val selected = dev.calarm.app.service.LiveIslandFormatter.selectUpcomingCandidateForLiveIsland(upcoming, nowMs)
        assertEquals("vh_active", selected?.item?.id)
    }
}
