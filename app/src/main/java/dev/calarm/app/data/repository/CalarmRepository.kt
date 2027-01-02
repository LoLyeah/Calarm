package dev.calarm.app.data.repository

import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.TemplateSpecificDateEntity
import dev.calarm.app.data.local.toDomain
import dev.calarm.app.data.local.toEntity
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.domain.policy.SafetyNetTransition
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.domain.transfer.ImportConflictStrategy
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmScheduler
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.LiveIslandFormatter
import dev.calarm.app.service.LiveIslandManager
import dev.calarm.app.service.NotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CalarmRepository @Inject constructor(
    private val dao: CalarmDao,
    private val prefsRepo: UserPreferencesRepository,
    private val alarmScheduler: AlarmScheduler,
    private val liveIslandManager: LiveIslandManager,
    private val notificationHelper: NotificationHelper
) {

    val templates: Flow<List<AlarmTemplate>> =
        dao.observeAllTemplates().map { list -> list.map { it.toDomain() } }

    val overrides: Flow<List<InstanceOverride>> =
        dao.observeAllOverrides().map { list -> list.map { it.toDomain() } }

    val safetyNets: Flow<List<SafetyNetState>> =
        dao.observeAllSafetyNets().map { list -> list.map { it.toDomain() } }

    val prioritySettings: Flow<PrioritySettings> = prefsRepo.prioritySettings

    fun observeTemplate(id: String): Flow<AlarmTemplate?> =
        dao.observeTemplateById(id).map { it?.toDomain() }

    suspend fun getAllTemplates(): List<AlarmTemplate> =
        dao.getAllTemplates().map { it.toDomain() }

    suspend fun getAllOverrides(): List<InstanceOverride> =
        dao.getAllOverrides().map { it.toDomain() }

    suspend fun getAllSafetyNets(): List<SafetyNetState> =
        dao.getAllSafetyNets().map { it.toDomain() }

    suspend fun ensureStarterTemplates(reschedule: Boolean = true) {
        val prefs = prefsRepo.preferences.first()
        if (prefs.hasSeededDefaults) return
        if (dao.getTemplateCount() == 0) {
            createStarterTemplates(prefs.prioritySettings).forEach {
                saveTemplateInternal(it, prefs.prioritySettings)
            }
        }
        prefsRepo.markDefaultsSeeded()
        if (reschedule) {
            rescheduleAll()
        }
    }

    suspend fun updatePrioritySettings(settings: PrioritySettings) {
        prefsRepo.setPrioritySettings(settings)
        rescheduleAll()
    }

    suspend fun updateTierDefault(profile: TierDefaultProfile) {
        prefsRepo.updateTierDefault(profile)
        rescheduleAll()
    }

    suspend fun saveTemplate(template: AlarmTemplate) {
        val settings = prefsRepo.getPrioritySettings()
        saveTemplateInternal(template.copy(updatedAtEpochMs = System.currentTimeMillis()), settings)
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
        val settings = prefsRepo.getPrioritySettings()
        dao.upsertItem(item.withSyncedLegacyFields(settings).toEntity())
        rescheduleAll()
    }

    suspend fun deleteItem(itemId: String) {
        dao.deleteItem(itemId)
        rescheduleAll()
    }

    suspend fun createQuickSchedule(
        title: String,
        hour: Int,
        minute: Int,
        priorityTier: PriorityTier,
        targetDate: LocalDate = LocalDate.now(),
        targetTemplateId: String? = null,
        note: String = "",
        useGlobalTierDefaults: Boolean = true,
        overrides: ItemPriorityOverrides? = null,
        alertMode: AlertMode? = null,
        vibrationPattern: VibrationPattern? = null,
        snoozeDurationMin: Int? = null,
        ringtoneUri: String? = null,
        ringtoneTitle: String? = null
    ): TemplateItem {
        val settings = prefsRepo.getPrioritySettings()
        val resolvedRingtoneUri = (ringtoneUri ?: overrides?.ringtoneUri)?.takeIf { it.isNotBlank() }
        val resolvedRingtoneTitle = if (resolvedRingtoneUri != null) {
            (ringtoneTitle ?: overrides?.ringtoneTitle)?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val effectiveOverrides = if (
            overrides != null ||
            alertMode != null ||
            vibrationPattern != null ||
            snoozeDurationMin != null ||
            resolvedRingtoneUri != null
        ) {
            (overrides ?: ItemPriorityOverrides()).copy(
                alertMode = alertMode ?: overrides?.alertMode,
                vibrationPattern = vibrationPattern ?: overrides?.vibrationPattern,
                ringtoneUri = resolvedRingtoneUri,
                ringtoneTitle = resolvedRingtoneTitle,
                snoozeDurationMin = snoozeDurationMin ?: overrides?.snoozeDurationMin
            )
        } else {
            null
        }
        val finalUseGlobal = useGlobalTierDefaults && effectiveOverrides == null

        if (!targetTemplateId.isNullOrBlank()) {
            val existingTemplate = dao.getTemplateById(targetTemplateId)?.toDomain()
            if (existingTemplate != null) {
                val newItem = TemplateItem(
                    id = UUID.randomUUID().toString(),
                    templateId = existingTemplate.id,
                    title = title.trim().ifBlank { "Quick ${priorityTier.displayName} Alert" },
                    note = note.trim(),
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    ringtoneUri = resolvedRingtoneUri,
                    ringtoneTitle = resolvedRingtoneTitle,
                    priorityTier = priorityTier,
                    useGlobalTierDefaults = finalUseGlobal,
                    overrides = effectiveOverrides
                ).withSyncedLegacyFields(settings)
                dao.upsertItem(newItem.toEntity())
                rescheduleAll()
                return newItem
            }
        }

        val quickTemplateId = "quick_schedule_$targetDate"
        val existingQuick = dao.getTemplateById(quickTemplateId)?.toDomain()
        val newItem = TemplateItem(
            id = UUID.randomUUID().toString(),
            templateId = quickTemplateId,
            title = title.trim().ifBlank { "Quick ${priorityTier.displayName} Alert" },
            note = note.trim(),
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            ringtoneUri = resolvedRingtoneUri,
            ringtoneTitle = resolvedRingtoneTitle,
            priorityTier = priorityTier,
            useGlobalTierDefaults = finalUseGlobal,
            overrides = effectiveOverrides
        ).withSyncedLegacyFields(settings)

        val quickTemplate = if (existingQuick != null) {
            existingQuick.copy(
                isEnabled = true,
                specificDates = existingQuick.specificDates + targetDate,
                items = (existingQuick.items + newItem).sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute }),
                updatedAtEpochMs = System.currentTimeMillis()
            )
        } else {
            val dateLabel = targetDate.format(DateTimeFormatter.ofPattern("MMM d"))
            AlarmTemplate(
                id = quickTemplateId,
                name = "Quick Schedule • $dateLabel",
                description = "One-time alerts for $dateLabel",
                iconName = "schedule",
                accentColorArgb = LiveIslandFormatter.priorityAccentArgb(priorityTier, 0xFF6B8AFF),
                isEnabled = true,
                scheduleType = ScheduleType.SPECIFIC_DATES,
                daysOfWeek = emptySet(),
                specificDates = setOf(targetDate),
                isOverlay = true,
                priority = 0,
                items = listOf(newItem)
            )
        }

        saveTemplateInternal(quickTemplate, settings)
        rescheduleAll()
        return newItem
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
        if (!hasPersistedTemplateItem(itemId)) return
        val instanceKey = "${itemId}_$date"
        val override = InstanceOverride(
            id = instanceKey,
            templateItemId = itemId,
            targetDate = date,
            overrideType = OverrideType.SKIPPED,
            adjustedTriggerEpochMs = null,
            delayMinutes = 0
        )
        dao.upsertOverride(override.toEntity())
        dao.deleteSafetyNet(instanceKey)
        notificationHelper.cancelSafetyNetPendingNotification(instanceKey)
        rescheduleAll()
    }

    suspend fun markInstanceCompleted(itemId: String, date: LocalDate) {
        if (!hasPersistedTemplateItem(itemId)) return
        val instanceKey = "${itemId}_$date"
        val override = InstanceOverride(
            id = instanceKey,
            templateItemId = itemId,
            targetDate = date,
            overrideType = OverrideType.COMPLETED,
            adjustedTriggerEpochMs = null,
            delayMinutes = 0
        )
        dao.upsertOverride(override.toEntity())

        val existingSafetyNet = dao.getSafetyNetByKey(instanceKey)?.toDomain()
        if (existingSafetyNet != null) {
            val transition = SafetyNetStateMachine.onGatePassedConfirmed(
                state = existingSafetyNet,
                confirmationAction = SafetyNetStateMachine.ACTION_COMPLETED,
                nowEpochMs = System.currentTimeMillis()
            )
            dao.upsertSafetyNet(transition.nextState.toEntity())
            notificationHelper.cancelSafetyNetPendingNotification(instanceKey)
            liveIslandManager.clearCapsule()
        }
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
        val settings = prefsRepo.getPrioritySettings()
        val dayInstances = ScheduleResolver.resolveForDate(
            date = instance.scheduledDate,
            templates = allTemplates,
            overrides = allOverrides,
            prioritySettings = settings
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
        val settings = prefsRepo.getPrioritySettings()
        val dayInstances = ScheduleResolver.resolveForDate(
            date = date,
            templates = allTemplates,
            overrides = allOverrides,
            prioritySettings = settings
        )
        val target = dayInstances.firstOrNull { it.item.id == itemId } ?: return
        delayInstance(target, addMinutes, cascadeTemplate = false)
    }

    suspend fun snoozeItem(itemId: String, date: LocalDate, snoozeMinutes: Int) {
        if (!hasPersistedTemplateItem(itemId)) return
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

    suspend fun recordSafetyNetMainTrigger(
        payload: AlarmTriggerPayload,
        nowEpochMs: Long = System.currentTimeMillis()
    ): SafetyNetState? {
        if (!hasPersistedTemplateItem(payload.itemId)) return null
        val existing = dao.getSafetyNetByKey(payload.instanceKey)?.toDomain()
        val scheduledDate = runCatching { LocalDate.parse(payload.scheduledDateIso) }
            .getOrDefault(LocalDate.now())
        val transition = SafetyNetStateMachine.onMainTrigger(
            existing = existing,
            instanceKey = payload.instanceKey,
            templateItemId = payload.itemId,
            scheduledDate = scheduledDate,
            nowEpochMs = nowEpochMs,
            payloadSnapshotJson = payload.toJson(),
            config = payload.resolvedPolicy.veryHighConfig
        )
        dao.upsertSafetyNet(transition.nextState.toEntity())
        return transition.nextState
    }

    suspend fun handleSafetyNetSnooze(
        payload: AlarmTriggerPayload,
        requestedSnoozeMinutes: Int
    ): SafetyNetTransition? {
        val vhConfig = payload.resolvedPolicy.veryHighConfig ?: return null
        val current = ensureSafetyNetState(payload) ?: return null
        val transition = SafetyNetStateMachine.onSnooze(
            state = current,
            config = vhConfig,
            requestedSnoozeMinutes = requestedSnoozeMinutes,
            nowEpochMs = System.currentTimeMillis()
        )
        dao.upsertSafetyNet(transition.nextState.toEntity())
        applySafetyNetVisualSideEffects(payload, transition)
        rescheduleAll()
        return transition
    }

    suspend fun handleSafetyNetRingCycleTimeout(payload: AlarmTriggerPayload): SafetyNetTransition? {
        val vhConfig = payload.resolvedPolicy.veryHighConfig ?: return null
        val current = ensureSafetyNetState(payload) ?: return null
        val transition = SafetyNetStateMachine.onRingCycleTimeout(
            state = current,
            config = vhConfig,
            nowEpochMs = System.currentTimeMillis()
        )
        dao.upsertSafetyNet(transition.nextState.toEntity())
        applySafetyNetVisualSideEffects(payload, transition)
        rescheduleAll()
        return transition
    }

    suspend fun handleSafetyNetRetriggerFired(payload: AlarmTriggerPayload): SafetyNetTransition? {
        val vhConfig = payload.resolvedPolicy.veryHighConfig ?: return null
        val current = ensureSafetyNetState(payload) ?: return null
        val transition = SafetyNetStateMachine.onRetriggerFired(
            state = current,
            config = vhConfig,
            nowEpochMs = System.currentTimeMillis()
        )
        dao.upsertSafetyNet(transition.nextState.toEntity())
        if (transition.nextState.phase == SafetyNetPhase.RETRIGGERING) {
            notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
            liveIslandManager.clearCapsule()
        }
        return transition
    }

    suspend fun confirmSafetyNetInstance(
        instanceKey: String,
        confirmationAction: String = SafetyNetStateMachine.ACTION_IM_ON_IT,
        markCompleted: Boolean = false
    ) {
        val existing = dao.getSafetyNetByKey(instanceKey)?.toDomain()
        if (existing != null) {
            val transition = SafetyNetStateMachine.onGatePassedConfirmed(
                state = existing,
                confirmationAction = confirmationAction,
                nowEpochMs = System.currentTimeMillis()
            )
            dao.upsertSafetyNet(transition.nextState.toEntity())
            if (markCompleted) {
                val override = InstanceOverride(
                    id = instanceKey,
                    templateItemId = existing.templateItemId,
                    targetDate = existing.scheduledDate,
                    overrideType = OverrideType.COMPLETED
                )
                dao.upsertOverride(override.toEntity())
            }
        }
        notificationHelper.cancelSafetyNetPendingNotification(instanceKey)
        liveIslandManager.clearCapsule()
        rescheduleAll()
    }

    suspend fun importTemplates(
        imported: List<AlarmTemplate>,
        strategy: ImportConflictStrategy
    ): Int {
        val settings = prefsRepo.getPrioritySettings()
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
            saveTemplateInternal(toSave, settings)
            count++
        }
        rescheduleAll()
        return count
    }

    suspend fun rescheduleAll(forceReRegisterAll: Boolean = false) {
        val cutoff = LocalDate.now().minusDays(2).toString()
        dao.purgeOldOverrides(cutoff)
        dao.purgeOldSafetyNets(cutoff)

        val nowEpochMs = System.currentTimeMillis()
        val prefs = prefsRepo.preferences.first()
        val templates = getAllTemplates()
        val overrides = getAllOverrides()
        val rawSafetyNets = getAllSafetyNets()
        val safetyNets = recoverStaleRingingSafetyNets(rawSafetyNets, prefs, nowEpochMs)

        val upcoming = ScheduleResolver.resolveUpcoming(
            now = LocalDateTime.now(),
            templates = templates,
            overrides = overrides,
            daysAhead = 14,
            prioritySettings = prefs.prioritySettings
        )

        alarmScheduler.syncSchedule(
            upcoming = upcoming,
            activeSafetyNets = safetyNets,
            nowEpochMs = nowEpochMs,
            forceReRegisterAll = forceReRegisterAll,
            liveIslandWindow = if (prefs.liveIslandEnabled) {
                prefs.liveIslandWindow
            } else {
                LiveIslandWindow.OFF
            }
        )

        syncLiveIslandIfIdle(
            prefs = prefs,
            upcoming = upcoming,
            safetyNets = safetyNets
        )
    }

    suspend fun refreshLiveIsland() {
        if (AlarmRingingService.isRunning()) return
        val prefs = prefsRepo.preferences.first()
        val templates = getAllTemplates()
        val overrides = getAllOverrides()
        val safetyNets = getAllSafetyNets()
        val upcoming = ScheduleResolver.resolveUpcoming(
            now = LocalDateTime.now(),
            templates = templates,
            overrides = overrides,
            daysAhead = 14,
            prioritySettings = prefs.prioritySettings
        )
        syncLiveIslandIfIdle(
            prefs = prefs,
            upcoming = upcoming,
            safetyNets = safetyNets
        )
    }

    private fun syncLiveIslandIfIdle(
        prefs: UserPreferences,
        upcoming: List<ResolvedAlarmInstance>,
        safetyNets: List<SafetyNetState>
    ) {
        if (AlarmRingingService.isRunning()) return

        val pendingSafetyNet = safetyNets
            .filter { it.isPendingRetrigger && it.nextRetriggerEpochMs != null }
            .minByOrNull { it.nextRetriggerEpochMs!! }

        if (pendingSafetyNet != null) {
            val decodedPayload = AlarmTriggerPayload.fromJson(pendingSafetyNet.payloadSnapshotJson)
            if (decodedPayload != null) {
                liveIslandManager.showSafetyNetPendingCapsule(
                    payload = decodedPayload,
                    nextRetriggerEpochMs = pendingSafetyNet.nextRetriggerEpochMs!!,
                    attemptCount = pendingSafetyNet.attemptCount
                )
                return
            }
        }

        liveIslandManager.syncUpcoming(
            nextUpcoming = upcoming.firstOrNull(),
            enabled = prefs.liveIslandEnabled,
            window = prefs.liveIslandWindow,
            defaultDelayMinutes = prefs.defaultQuickDelayMinutes
        )
    }

    private suspend fun recoverStaleRingingSafetyNets(
        safetyNets: List<SafetyNetState>,
        prefs: UserPreferences,
        nowEpochMs: Long
    ): List<SafetyNetState> {
        if (AlarmRingingService.isRunning()) return safetyNets
        return safetyNets.map { state ->
            val isStaleRinging = (state.phase == SafetyNetPhase.RINGING || state.phase == SafetyNetPhase.RETRIGGERING) &&
                (nowEpochMs - state.lastTriggeredEpochMs >= STALE_RINGING_GRACE_MS)
            if (!isStaleRinging) {
                state
            } else {
                val payload = AlarmTriggerPayload.fromJson(state.payloadSnapshotJson)
                val vhConfig = payload?.resolvedPolicy?.veryHighConfig
                    ?: prefs.prioritySettings.veryHigh.veryHighConfig
                val transition = SafetyNetStateMachine.onRingCycleTimeout(
                    state = state,
                    config = vhConfig,
                    nowEpochMs = nowEpochMs
                )
                dao.upsertSafetyNet(transition.nextState.toEntity())
                if (payload != null) {
                    applySafetyNetVisualSideEffects(payload, transition)
                }
                transition.nextState
            }
        }
    }

    private suspend fun hasPersistedTemplateItem(itemId: String): Boolean =
        getAllTemplates().any { tpl -> tpl.items.any { it.id == itemId } }

    private suspend fun ensureSafetyNetState(payload: AlarmTriggerPayload): SafetyNetState? {
        val existing = dao.getSafetyNetByKey(payload.instanceKey)?.toDomain()
        if (existing != null) return existing
        if (!hasPersistedTemplateItem(payload.itemId)) return null
        val scheduledDate = runCatching { LocalDate.parse(payload.scheduledDateIso) }
            .getOrDefault(LocalDate.now())
        return SafetyNetState(
            instanceKey = payload.instanceKey,
            templateItemId = payload.itemId,
            scheduledDate = scheduledDate,
            phase = SafetyNetPhase.RINGING,
            attemptCount = payload.safetyNetAttempt,
            lastTriggeredEpochMs = System.currentTimeMillis(),
            payloadSnapshotJson = payload.toJson()
        )
    }

    private fun applySafetyNetVisualSideEffects(
        payload: AlarmTriggerPayload,
        transition: SafetyNetTransition
    ) {
        val state = transition.nextState
        when (state.phase) {
            SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION,
            SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED -> {
                val nextMs = state.nextRetriggerEpochMs ?: return
                notificationHelper.postSafetyNetPendingNotification(payload, nextMs, state.attemptCount)
                liveIslandManager.showSafetyNetPendingCapsule(payload, nextMs, state.attemptCount)
            }

            SafetyNetPhase.EXHAUSTED -> {
                notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
                liveIslandManager.clearCapsule()
                notificationHelper.postMissedCriticalNotification(payload, state.attemptCount)
            }

            else -> Unit
        }
    }

    private suspend fun saveTemplateInternal(
        template: AlarmTemplate,
        prioritySettings: PrioritySettings
    ) {
        val normalizedItems = template.items.map { item ->
            item.copy(templateId = template.id).withSyncedLegacyFields(prioritySettings)
        }
        val dates = template.specificDates.map {
            TemplateSpecificDateEntity(templateId = template.id, localDateIso = it.toString())
        }
        dao.saveFullTemplate(
            template = template.toEntity(),
            items = normalizedItems.map { it.toEntity() },
            dates = dates
        )
    }

    companion object {
        private const val STALE_RINGING_GRACE_MS = 15_000L

        internal fun createStarterTemplates(
            settings: PrioritySettings = PrioritySettings()
        ): List<AlarmTemplate> {
            val workdayId = UUID.randomUUID().toString()
            val weekendId = UUID.randomUUID().toString()
            val wellnessId = UUID.randomUUID().toString()

            return listOf(
                AlarmTemplate(
                    id = workdayId,
                    name = "Weekday Flow",
                    description = "Full 4-tier routine: wake-up, critical medication, commute vibration, and quiet wind-down",
                    iconName = "work",
                    accentColorArgb = 0xFF6B8AFF,
                    isEnabled = false,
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
                            hour = 6,
                            minute = 45,
                            priorityTier = PriorityTier.HIGH,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings),
                        TemplateItem(
                            templateId = workdayId,
                            title = "Morning Medication",
                            note = "Take with breakfast • Confirm when done",
                            hour = 8,
                            minute = 0,
                            priorityTier = PriorityTier.VERY_HIGH,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings),
                        TemplateItem(
                            templateId = workdayId,
                            title = "Head Out / Standup",
                            note = "Grab keys, badge, and earbuds",
                            hour = 8,
                            minute = 30,
                            priorityTier = PriorityTier.MEDIUM,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings),
                        TemplateItem(
                            templateId = workdayId,
                            title = "Evening Wind-Down",
                            note = "Wrap up tasks & prep tomorrow's template",
                            hour = 21,
                            minute = 30,
                            priorityTier = PriorityTier.LOW,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings)
                    )
                ),
                AlarmTemplate(
                    id = weekendId,
                    name = "Weekend Recharge",
                    description = "Slow mornings with vibrate-only gentle nudges",
                    iconName = "weekend",
                    accentColorArgb = 0xFFFF8A65,
                    isEnabled = false,
                    scheduleType = ScheduleType.WEEKLY,
                    daysOfWeek = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY),
                    isOverlay = false,
                    priority = 1,
                    items = listOf(
                        TemplateItem(
                            templateId = weekendId,
                            title = "Slow Wake-Up",
                            note = "Coffee & sunlight",
                            hour = 8,
                            minute = 30,
                            priorityTier = PriorityTier.MEDIUM,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings),
                        TemplateItem(
                            templateId = weekendId,
                            title = "Outdoor Walk / Gym",
                            note = "45 minutes movement",
                            hour = 11,
                            minute = 0,
                            priorityTier = PriorityTier.LOW,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings)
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
                            hour = 9,
                            minute = 0,
                            priorityTier = PriorityTier.MEDIUM,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings),
                        TemplateItem(
                            templateId = wellnessId,
                            title = "Afternoon Stretch & Water",
                            note = "2-minute posture reset",
                            hour = 15,
                            minute = 0,
                            priorityTier = PriorityTier.LOW,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings)
                    )
                )
            )
        }
    }
}
