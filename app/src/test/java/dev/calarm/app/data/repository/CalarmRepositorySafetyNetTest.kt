package dev.calarm.app.data.repository

import dev.calarm.app.data.local.toEntity
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.service.AlarmTriggerPayload
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class CalarmRepositorySafetyNetTest {

    private val utc = ZoneId.of("UTC")
    private val today = LocalDate.of(2027, 1, 2)
    private val now = LocalDateTime.of(2027, 1, 2, 6, 30)
    private val nowMs = now.atZone(utc).toInstant().toEpochMilli()

    private fun buildRepo(
        dao: FakeCalarmDao,
        prefs: FakePrefsPort = FakePrefsPort(),
        scheduler: FakeSchedulerPort = FakeSchedulerPort(),
        effects: FakeEffectsPort = FakeEffectsPort()
    ): CalarmRepository = CalarmRepository(
        dao = dao,
        prefsPort = prefs,
        schedulerPort = scheduler,
        effectsPort = effects,
        clockEpochMs = { nowMs },
        todayProvider = { today },
        nowProvider = { now },
        zoneProvider = { utc }
    )

    @Test
    fun `disabling and deleting items or templates with armed safety net disarms notifications triggers and ringing`() = runTest {
        val dao = FakeCalarmDao()
        val scheduler = FakeSchedulerPort()
        val effects = FakeEffectsPort()
        val repo = buildRepo(dao, scheduler = scheduler, effects = effects)

        val item = TemplateItem(
            id = "vh_1",
            templateId = "tpl_1",
            title = "Insulin",
            hour = 7,
            minute = 0,
            priorityTier = PriorityTier.VERY_HIGH
        )
        val tpl = AlarmTemplate(
            id = "tpl_1",
            name = "Critical",
            scheduleType = ScheduleType.DAILY,
            items = listOf(item)
        )
        repo.saveTemplate(tpl)

        val key = "vh_1_$today"
        val payload = AlarmTriggerPayload.fromTierPreview(
            tier = PriorityTier.VERY_HIGH,
            accentColorArgb = 0xFFFF5C72L,
            prioritySettings = dev.calarm.app.domain.model.PrioritySettings(),
            formattedTime = "07:00"
        ).copy(itemId = "vh_1", templateId = "tpl_1", scheduledDateIso = today.toString(), requestCode = 12345)

        val safetyNet = SafetyNetState(
            instanceKey = key,
            templateItemId = "vh_1",
            scheduledDate = today,
            phase = SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED,
            attemptCount = 1,
            nextRetriggerEpochMs = nowMs + 240_000L,
            lastTriggeredEpochMs = nowMs,
            payloadSnapshotJson = payload.toJson()
        )
        dao.upsertSafetyNet(safetyNet.toEntity())
        effects.activeKeysByItemId["vh_1"] = mutableListOf(key)

        repo.setItemEnabled("vh_1", false)

        assertTrue(dao.getAllSafetyNets().isEmpty())
        assertTrue(scheduler.lastSafetyNets.isEmpty())
        assertTrue(key in effects.cancelledSafetyNetKeys)
        assertTrue(key in effects.stoppedInstanceKeys)
        assertTrue(payload.requestCode in effects.cancelledNotificationIds)
        assertTrue(payload.upcomingNotificationId in effects.cancelledNotificationIds)

        dao.upsertSafetyNet(safetyNet.toEntity())
        effects.cancelledSafetyNetKeys.clear()
        effects.stoppedInstanceKeys.clear()
        repo.deleteTemplate("tpl_1")

        assertTrue(dao.getAllSafetyNets().isEmpty())
        assertTrue(key in effects.cancelledSafetyNetKeys)
        assertTrue(key in effects.stoppedInstanceKeys)
    }

    @Test
    fun `editing item time clears today stale delay override so new time takes effect`() = runTest {
        val dao = FakeCalarmDao()
        val scheduler = FakeSchedulerPort()
        val repo = buildRepo(dao, scheduler = scheduler)

        val item = TemplateItem(
            id = "alarm_1",
            templateId = "tpl_1",
            title = "Wake Up",
            hour = 7,
            minute = 0,
            priorityTier = PriorityTier.HIGH
        )
        val tpl = AlarmTemplate(
            id = "tpl_1",
            name = "Morning",
            scheduleType = ScheduleType.DAILY,
            items = listOf(item)
        )
        repo.saveTemplate(tpl)

        val delayedEpoch = LocalDateTime.of(today, java.time.LocalTime.of(7, 15))
            .atZone(utc).toInstant().toEpochMilli()
        dao.upsertOverride(
            InstanceOverride(
                id = "alarm_1_$today",
                templateItemId = "alarm_1",
                targetDate = today,
                overrideType = OverrideType.DELAYED,
                adjustedTriggerEpochMs = delayedEpoch,
                delayMinutes = 15
            ).toEntity()
        )

        val updatedTpl = tpl.copy(items = listOf(item.copy(hour = 9, minute = 30)))
        repo.saveTemplate(updatedTpl)

        assertTrue(repo.getAllOverrides().isEmpty())
        val scheduledToday = scheduler.lastUpcoming.first { it.item.id == "alarm_1" && it.scheduledDate == today }
        assertEquals(9, scheduledToday.effectiveTime.hour)
        assertEquals(30, scheduledToday.effectiveTime.minute)
    }

    @Test
    fun `rapid toggleItemEnabled false then true under serialized reschedule always ends scheduled`() = runTest {
        val dao = FakeCalarmDao()
        val firstSyncStarted = CompletableDeferred<Unit>()
        val allowFirstSyncToFinish = CompletableDeferred<Unit>()
        var syncCalls = 0
        val scheduler = FakeSchedulerPort { _, _ ->
            syncCalls++
            if (syncCalls == 2) {
                firstSyncStarted.complete(Unit)
                allowFirstSyncToFinish.await()
            }
        }
        val repo = buildRepo(dao, scheduler = scheduler)

        val item = TemplateItem(
            id = "rapid_1",
            templateId = "tpl_rapid",
            title = "Standup",
            hour = 8,
            minute = 0,
            priorityTier = PriorityTier.HIGH
        )
        repo.saveTemplate(
            AlarmTemplate(
                id = "tpl_rapid",
                name = "Work",
                scheduleType = ScheduleType.DAILY,
                items = listOf(item)
            )
        )

        val disableJob = launch {
            repo.setItemEnabled("rapid_1", false)
        }
        firstSyncStarted.await()

        val enableJob = launch {
            repo.setItemEnabled("rapid_1", true)
        }
        allowFirstSyncToFinish.complete(Unit)

        disableJob.join()
        enableJob.join()

        assertTrue(scheduler.lastUpcoming.any { it.item.id == "rapid_1" && it.scheduledDate == today })
    }
}
