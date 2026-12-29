package dev.calarm.app.data.repository

import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.TemplateSpecificDateEntity
import dev.calarm.app.data.local.toDomain
import dev.calarm.app.data.local.toEntity
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.domain.transfer.ImportConflictStrategy
import dev.calarm.app.service.AlarmScheduler
import dev.calarm.app.service.LiveIslandManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalarmRepository @Inject constructor(
    private val dao: CalarmDao,
    private val prefsRepo: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val liveIslandManager: LiveIslandManager
) {

    val templates: Flow<List<AlarmTemplate>> =
        dao.observeAllTemplates().map { list -> list.map { it.toDomain() } }

    val overrides: Flow<List<InstanceOverride>> =
        dao.observeAllOverrides().map { list -> list.map { it.toDomain() } }

    fun observeTemplate(id: String): Flow<AlarmTemplate?> =
        dao.observeTemplateById(id).map { it?.toDomain() }

    suspend fun getAllTemplates(): List<AlarmTemplate> =
        dao.getAllTemplates().map { it.toDomain() }

    suspend fun getAllOverrides(): List<InstanceOverride> =
        dao.getAllOverrides().map { it.toDomain() }

    suspend fun ensureStarterTemplates() {
        val prefs = prefsRepo.preferences.first()
        if (prefs.hasSeededDefaults) return
        if (dao.getTemplateCount() == 0) {
            starterTemplates().forEach { saveTemplateInternal(it) }
        }
        prefsRepo.markDefaultsSeeded()
        rescheduleAll()
    }

    suspend fun saveTemplate(template: AlarmTemplate) {
        saveTemplateInternal(template.copy(updatedAtEpochMs = System.currentTimeMillis()))
        rescheduleAll()
    }

    suspend fun deleteTemplate(id: String) {
        dao.deleteTemplate(id)
        rescheduleAll()
    }

    suspend fun setTemplateEnabled(id: String, enabled: Boolean) {
        dao.setTemplateEnabled(id, enabled)
        rescheduleAll()
    }

    suspend fun setItemEnabled(itemId: String, enabled: Boolean) {
        dao.setItemEnabled(itemId, enabled)
        rescheduleAll()
    }

    suspend fun saveItem(item: TemplateItem) {
        dao.upsertItem(item.toEntity())
        rescheduleAll()
    }

    suspend fun deleteItem(itemId: String) {
        dao.deleteItem(itemId)
        rescheduleAll()
    }

    suspend fun assignTemplateToDate(templateId: String, date: LocalDate, assign: Boolean) {
        if (assign) {
            dao.insertSpecificDates(
                listOf(TemplateSpecificDateEntity(templateId = templateId, localDateIso = date.toString()))
            )
            dao.setTemplateEnabled(templateId, true)
        } else {
            dao.removeSpecificDate(templateId, date.toString())
        }
        rescheduleAll()
    }

    suspend fun skipOccurrence(itemId: String, date: LocalDate) {
        val override = InstanceOverride(
            id = "${itemId}_$date",
            templateItemId = itemId,
            targetDate = date,
            overrideType = OverrideType.SKIPPED,
            adjustedTriggerEpochMs = null,
            delayMinutes = 0
        )
        dao.upsertOverride(override.toEntity())
        rescheduleAll()
    }

    suspend fun clearOverride(itemId: String, date: LocalDate) {
        dao.deleteOverride(itemId, date.toString())
        rescheduleAll()
    }

    suspend fun delayInstance(
        instance: ResolvedAlarmInstance,
        addMinutes: Int,
        cascadeTemplate: Boolean
    ) {
        val allTemplates = getAllTemplates()
        val allOverrides = getAllOverrides()
        val dayInstances = ScheduleResolver.resolveForDate(
            date = instance.scheduledDate,
            templates = allTemplates,
            overrides = allOverrides
        )
        val newOverrides = ScheduleResolver.buildDelayOverrides(
            targetInstance = instance,
            allInstancesOnDate = dayInstances,
            existingOverrides = allOverrides,
            addMinutes = addMinutes,
            cascadeTemplate = cascadeTemplate
        )
        dao.upsertOverrides(newOverrides.map { it.toEntity() })
        rescheduleAll()
    }

    suspend fun delayItemById(itemId: String, date: LocalDate, addMinutes: Int) {
        val allTemplates = getAllTemplates()
        val allOverrides = getAllOverrides()
        val dayInstances = ScheduleResolver.resolveForDate(date, allTemplates, allOverrides)
        val target = dayInstances.firstOrNull { it.item.id == itemId } ?: return
        delayInstance(target, addMinutes, cascadeTemplate = false)
    }

    suspend fun snoozeItem(itemId: String, date: LocalDate, snoozeMinutes: Int) {
        val existing = getAllOverrides().firstOrNull {
            it.templateItemId == itemId && it.targetDate == date
        }
        val triggerMs = LocalDateTime.now()
            .plusMinutes(snoozeMinutes.toLong())
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val override = InstanceOverride(
            id = existing?.id ?: "${itemId}_$date",
            templateItemId = itemId,
            targetDate = date,
            overrideType = OverrideType.SNOOZED,
            adjustedTriggerEpochMs = triggerMs,
            delayMinutes = (existing?.delayMinutes ?: 0) + snoozeMinutes,
            snoozeCountUsed = (existing?.snoozeCountUsed ?: 0) + 1
        )
        dao.upsertOverride(override.toEntity())
        rescheduleAll()
    }

    suspend fun importTemplates(
        imported: List<AlarmTemplate>,
        strategy: ImportConflictStrategy
    ): Int {
        val existingByName = getAllTemplates().associateBy { it.name.lowercase() }
        var count = 0
        for (incoming in imported) {
            val match = existingByName[incoming.name.lowercase()]
            val toSave = when {
                match != null && strategy == ImportConflictStrategy.REPLACE_EXISTING -> {
                    incoming.copy(
                        id = match.id,
                        items = incoming.items.map { it.copy(templateId = match.id) }
                    )
                }
                match != null && strategy == ImportConflictStrategy.IMPORT_AS_COPY -> {
                    val newId = UUID.randomUUID().toString()
                    incoming.copy(
                        id = newId,
                        name = "${incoming.name} (Copy)",
                        items = incoming.items.map { it.copy(id = UUID.randomUUID().toString(), templateId = newId) }
                    )
                }
                else -> incoming
            }
            saveTemplateInternal(toSave)
            count++
        }
        rescheduleAll()
        return count
    }

    suspend fun rescheduleAll() {
        val cutoff = LocalDate.now().minusDays(2).toString()
        dao.purgeOldOverrides(cutoff)
        val templates = getAllTemplates()
        val overrides = getAllOverrides()
        val upcoming = ScheduleResolver.resolveUpcoming(
            now = LocalDateTime.now(),
            templates = templates,
            overrides = overrides,
            daysAhead = 14
        )
        alarmScheduler.scheduleUpcoming(upcoming)
        val prefs = prefsRepo.preferences.first()
        liveIslandManager.syncUpcoming(
            nextUpcoming = upcoming.firstOrNull(),
            enabled = prefs.liveIslandEnabled,
            window = prefs.liveIslandWindow,
            defaultDelayMinutes = prefs.defaultQuickDelayMinutes
        )
    }

    private suspend fun saveTemplateInternal(template: AlarmTemplate) {
        val normalizedItems = template.items.map { it.copy(templateId = template.id) }
        val dates = template.specificDates.map {
            TemplateSpecificDateEntity(templateId = template.id, localDateIso = it.toString())
        }
        dao.saveFullTemplate(
            template = template.toEntity(),
            items = normalizedItems.map { it.toEntity() },
            dates = dates
        )
    }

    private fun starterTemplates(): List<AlarmTemplate> {
        val workdayId = UUID.randomUUID().toString()
        val weekendId = UUID.randomUUID().toString()
        val wellnessId = UUID.randomUUID().toString()

        return listOf(
            AlarmTemplate(
                id = workdayId,
                name = "Weekday Flow",
                description = "Focused morning wake-up, commute check, and deep work milestones",
                iconName = "work",
                accentColorArgb = 0xFF6B8AFF,
                isEnabled = true,
                scheduleType = ScheduleType.WEEKLY,
                daysOfWeek = setOf(
                    DayOfWeek.MONDAY,
                    DayOfWeek.TUESDAY,
                    DayOfWeek.WEDNESDAY,
                    DayOfWeek.THURSDAY,
                    DayOfWeek.FRIDAY
                ),
                isOverlay = false,
                priority = 1,
                items = listOf(
                    TemplateItem(
                        templateId = workdayId,
                        title = "Morning Wake-Up",
                        note = "Open blinds and drink a glass of water",
                        entryType = EntryType.ALARM,
                        hour = 6,
                        minute = 45,
                        alertMode = AlertMode.SOUND_AND_VIBRATE,
                        vibrationPattern = VibrationPattern.ESCALATING,
                        crescendoEnabled = true,
                        snoozeDurationMin = 10,
                        dismissChallenge = DismissChallenge.SLIDE,
                        preNotifyMinutes = 15
                    ),
                    TemplateItem(
                        templateId = workdayId,
                        title = "Head Out / Standup",
                        note = "Grab keys, badge, and earbuds",
                        entryType = EntryType.REMINDER,
                        hour = 8,
                        minute = 30,
                        alertMode = AlertMode.VIBRATE_ONLY,
                        vibrationPattern = VibrationPattern.PULSE,
                        snoozeDurationMin = 5,
                        preNotifyMinutes = 10
                    ),
                    TemplateItem(
                        templateId = workdayId,
                        title = "Evening Wind-Down",
                        note = "Wrap up tasks & prep tomorrow's template",
                        entryType = EntryType.REMINDER,
                        hour = 21,
                        minute = 30,
                        alertMode = AlertMode.VIBRATE_ONLY,
                        vibrationPattern = VibrationPattern.HEARTBEAT,
                        snoozeDurationMin = 15,
                        preNotifyMinutes = 0
                    )
                )
            ),
            AlarmTemplate(
                id = weekendId,
                name = "Weekend Recharge",
                description = "Slow mornings with vibrate-only gentle nudges",
                iconName = "weekend",
                accentColorArgb = 0xFFFF8A65,
                isEnabled = true,
                scheduleType = ScheduleType.WEEKLY,
                daysOfWeek = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                isOverlay = false,
                priority = 1,
                items = listOf(
                    TemplateItem(
                        templateId = weekendId,
                        title = "Slow Wake-Up",
                        note = "Coffee & sunlight",
                        entryType = EntryType.ALARM,
                        hour = 8,
                        minute = 30,
                        alertMode = AlertMode.VIBRATE_ONLY,
                        vibrationPattern = VibrationPattern.PULSE,
                        crescendoEnabled = true,
                        snoozeDurationMin = 15,
                        dismissChallenge = DismissChallenge.SLIDE,
                        preNotifyMinutes = 15
                    ),
                    TemplateItem(
                        templateId = weekendId,
                        title = "Outdoor Walk / Gym",
                        note = "45 minutes movement",
                        entryType = EntryType.REMINDER,
                        hour = 11,
                        minute = 0,
                        alertMode = AlertMode.VIBRATE_ONLY,
                        vibrationPattern = VibrationPattern.STEADY,
                        snoozeDurationMin = 15,
                        preNotifyMinutes = 15
                    )
                )
            ),
            AlarmTemplate(
                id = wellnessId,
                name = "Hydrate & Vitamins",
                description = "Daily overlay that stacks cleanly on top of any day template",
                iconName = "medication",
                accentColorArgb = 0xFF4CD4A9,
                isEnabled = false,
                scheduleType = ScheduleType.DAILY,
                intervalDays = 1,
                isOverlay = true,
                priority = 0,
                items = listOf(
                    TemplateItem(
                        templateId = wellnessId,
                        title = "Morning Vitamins",
                        note = "Take with breakfast",
                        entryType = EntryType.REMINDER,
                        hour = 9,
                        minute = 0,
                        alertMode = AlertMode.VIBRATE_ONLY,
                        vibrationPattern = VibrationPattern.PULSE,
                        snoozeDurationMin = 15,
                        preNotifyMinutes = 0
                    ),
                    TemplateItem(
                        templateId = wellnessId,
                        title = "Afternoon Stretch & Water",
                        note = "2-minute posture reset",
                        entryType = EntryType.REMINDER,
                        hour = 15,
                        minute = 0,
                        alertMode = AlertMode.VIBRATE_ONLY,
                        vibrationPattern = VibrationPattern.PULSE,
                        snoozeDurationMin = 10,
                        preNotifyMinutes = 0
                    )
                )
            )
        )
    }
}
