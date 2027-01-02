package dev.calarm.app.data.repository

import dev.calarm.app.data.local.AlarmTemplateEntity
import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.InstanceOverrideEntity
import dev.calarm.app.data.local.PriorityProfileEntity
import dev.calarm.app.data.local.SafetyNetEntity
import dev.calarm.app.data.local.ScheduledTriggerEntity
import dev.calarm.app.data.local.TemplateItemEntity
import dev.calarm.app.data.local.TemplateSpecificDateEntity
import dev.calarm.app.data.local.TemplateWithDetails
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.service.AlarmTriggerPayload
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeCalarmDao : CalarmDao {
    val templatesMap = linkedMapOf<String, AlarmTemplateEntity>()
    val itemsMap = linkedMapOf<String, TemplateItemEntity>()
    val specificDatesList = mutableListOf<TemplateSpecificDateEntity>()
    val profilesMap = linkedMapOf<String, PriorityProfileEntity>()
    val overridesMap = linkedMapOf<String, InstanceOverrideEntity>()
    val safetyNetsMap = linkedMapOf<String, SafetyNetEntity>()
    val scheduledTriggersMap = linkedMapOf<String, ScheduledTriggerEntity>()

    private val templatesFlow = MutableStateFlow<List<TemplateWithDetails>>(emptyList())
    private val profilesFlow = MutableStateFlow<List<PriorityProfileEntity>>(emptyList())
    private val overridesFlow = MutableStateFlow<List<InstanceOverrideEntity>>(emptyList())
    private val safetyNetsFlow = MutableStateFlow<List<SafetyNetEntity>>(emptyList())

    private fun emitTemplates() {
        templatesFlow.value = templatesMap.values
            .sortedWith(compareByDescending<AlarmTemplateEntity> { it.priority }.thenBy { it.createdAtEpochMs })
            .map { tpl ->
                TemplateWithDetails(
                    template = tpl,
                    items = itemsMap.values.filter { it.templateId == tpl.id },
                    specificDates = specificDatesList.filter { it.templateId == tpl.id }
                )
            }
    }

    private fun emitProfiles() {
        profilesFlow.value = profilesMap.values
            .sortedWith(compareBy<PriorityProfileEntity> { it.sortOrder }.thenBy { it.createdAtEpochMs })
    }

    private fun emitOverrides() {
        overridesFlow.value = overridesMap.values.toList()
    }

    private fun emitSafetyNets() {
        safetyNetsFlow.value = safetyNetsMap.values.sortedByDescending { it.lastTriggeredEpochMs }
    }

    override fun observeAllTemplates(): Flow<List<TemplateWithDetails>> = templatesFlow

    override suspend fun getAllTemplates(): List<TemplateWithDetails> {
        emitTemplates()
        return templatesFlow.value
    }

    override fun observeTemplateById(id: String): Flow<TemplateWithDetails?> =
        templatesFlow.map { list -> list.firstOrNull { it.template.id == id } }

    override suspend fun getTemplateById(id: String): TemplateWithDetails? =
        getAllTemplates().firstOrNull { it.template.id == id }

    override suspend fun getTemplateCount(): Int = templatesMap.size

    override suspend fun upsertTemplate(entity: AlarmTemplateEntity) {
        templatesMap[entity.id] = entity
        emitTemplates()
    }

    override suspend fun deleteTemplate(id: String) {
        templatesMap.remove(id)
        val removedItemIds = itemsMap.values.filter { it.templateId == id }.map { it.id }.toSet()
        removedItemIds.forEach { itemId ->
            itemsMap.remove(itemId)
            overridesMap.entries.removeAll { it.value.templateItemId == itemId }
            safetyNetsMap.entries.removeAll { it.value.templateItemId == itemId }
        }
        specificDatesList.removeAll { it.templateId == id }
        emitTemplates()
        emitOverrides()
        emitSafetyNets()
    }

    override suspend fun setTemplateEnabled(id: String, enabled: Boolean, updatedAt: Long) {
        val current = templatesMap[id] ?: return
        templatesMap[id] = current.copy(isEnabled = enabled, updatedAtEpochMs = updatedAt)
        emitTemplates()
    }

    override suspend fun updateTemplatePriority(id: String, priority: Int, updatedAt: Long) {
        val current = templatesMap[id] ?: return
        templatesMap[id] = current.copy(priority = priority, updatedAtEpochMs = updatedAt)
        emitTemplates()
    }

    override suspend fun getItemById(itemId: String): TemplateItemEntity? = itemsMap[itemId]

    override suspend fun getAllItems(): List<TemplateItemEntity> = itemsMap.values.toList()

    override suspend fun upsertItem(item: TemplateItemEntity) {
        itemsMap[item.id] = item
        emitTemplates()
    }

    override suspend fun upsertItems(items: List<TemplateItemEntity>) {
        items.forEach { itemsMap[it.id] = it }
        emitTemplates()
    }

    override suspend fun deleteItem(itemId: String) {
        itemsMap.remove(itemId)
        overridesMap.entries.removeAll { it.value.templateItemId == itemId }
        safetyNetsMap.entries.removeAll { it.value.templateItemId == itemId }
        emitTemplates()
        emitOverrides()
        emitSafetyNets()
    }

    override suspend fun deleteItemsForTemplate(templateId: String) {
        val ids = itemsMap.values.filter { it.templateId == templateId }.map { it.id }
        ids.forEach { deleteItem(it) }
    }

    override suspend fun deleteRemovedItemsForTemplate(templateId: String, keepIds: List<String>) {
        val keepSet = keepIds.toSet()
        val toDelete = itemsMap.values.filter { it.templateId == templateId && it.id !in keepSet }.map { it.id }
        toDelete.forEach { deleteItem(it) }
    }

    override suspend fun setItemEnabled(itemId: String, enabled: Boolean) {
        val current = itemsMap[itemId] ?: return
        itemsMap[itemId] = current.copy(isEnabled = enabled)
        emitTemplates()
    }

    override suspend fun deleteSpecificDatesForTemplate(templateId: String) {
        specificDatesList.removeAll { it.templateId == templateId }
        emitTemplates()
    }

    override suspend fun insertSpecificDates(dates: List<TemplateSpecificDateEntity>) {
        dates.forEach { d ->
            specificDatesList.removeAll { it.templateId == d.templateId && it.localDateIso == d.localDateIso }
            specificDatesList.add(d)
        }
        emitTemplates()
    }

    override suspend fun removeSpecificDate(templateId: String, dateIso: String) {
        specificDatesList.removeAll { it.templateId == templateId && it.localDateIso == dateIso }
        emitTemplates()
    }

    override fun observeAllPriorityProfiles(): Flow<List<PriorityProfileEntity>> = profilesFlow

    override suspend fun getAllPriorityProfiles(): List<PriorityProfileEntity> {
        emitProfiles()
        return profilesFlow.value
    }

    override suspend fun getPriorityProfileById(id: String): PriorityProfileEntity? = profilesMap[id]

    override suspend fun upsertPriorityProfile(entity: PriorityProfileEntity) {
        profilesMap[entity.id] = entity
        emitProfiles()
    }

    override suspend fun upsertPriorityProfiles(entities: List<PriorityProfileEntity>) {
        entities.forEach { profilesMap[it.id] = it }
        emitProfiles()
    }

    override suspend fun deletePriorityProfile(id: String) {
        profilesMap.remove(id)
        emitProfiles()
    }

    override suspend fun updatePriorityProfileSortOrder(id: String, sortOrder: Int, updatedAt: Long) {
        val current = profilesMap[id] ?: return
        profilesMap[id] = current.copy(sortOrder = sortOrder, updatedAtEpochMs = updatedAt)
        emitProfiles()
    }

    override fun observeAllOverrides(): Flow<List<InstanceOverrideEntity>> = overridesFlow

    override suspend fun getAllOverrides(): List<InstanceOverrideEntity> = overridesMap.values.toList()

    override suspend fun upsertOverride(override: InstanceOverrideEntity) {
        overridesMap[override.id] = override
        emitOverrides()
    }

    override suspend fun upsertOverrides(overrides: List<InstanceOverrideEntity>) {
        overrides.forEach { overridesMap[it.id] = it }
        emitOverrides()
    }

    override suspend fun deleteOverride(itemId: String, dateIso: String) {
        overridesMap.entries.removeAll { it.value.templateItemId == itemId && it.value.targetDateIso == dateIso }
        emitOverrides()
    }

    override suspend fun deleteOverridesForItemsFromDate(itemIds: List<String>, fromDateIso: String) {
        val idSet = itemIds.toSet()
        overridesMap.entries.removeAll { it.value.templateItemId in idSet && it.value.targetDateIso >= fromDateIso }
        emitOverrides()
    }

    override suspend fun purgeOldOverrides(cutoffIso: String) {
        overridesMap.entries.removeAll { it.value.targetDateIso < cutoffIso }
        emitOverrides()
    }

    override fun observeAllSafetyNets(): Flow<List<SafetyNetEntity>> = safetyNetsFlow

    override suspend fun getAllSafetyNets(): List<SafetyNetEntity> =
        safetyNetsMap.values.sortedByDescending { it.lastTriggeredEpochMs }

    override suspend fun getSafetyNetsForItems(itemIds: List<String>): List<SafetyNetEntity> {
        val idSet = itemIds.toSet()
        return safetyNetsMap.values.filter { it.templateItemId in idSet }
    }

    override suspend fun getSafetyNetByKey(instanceKey: String): SafetyNetEntity? =
        safetyNetsMap[instanceKey]

    override suspend fun upsertSafetyNet(entity: SafetyNetEntity) {
        safetyNetsMap[entity.instanceKey] = entity
        emitSafetyNets()
    }

    override suspend fun deleteSafetyNet(instanceKey: String) {
        safetyNetsMap.remove(instanceKey)
        emitSafetyNets()
    }

    override suspend fun deleteSafetyNetsForItems(itemIds: List<String>) {
        val idSet = itemIds.toSet()
        safetyNetsMap.entries.removeAll { it.value.templateItemId in idSet }
        emitSafetyNets()
    }

    override suspend fun purgeOldSafetyNets(cutoffIso: String) {
        safetyNetsMap.entries.removeAll { it.value.scheduledDateIso < cutoffIso }
        emitSafetyNets()
    }

    override suspend fun getAllScheduledTriggers(): List<ScheduledTriggerEntity> =
        scheduledTriggersMap.values.sortedBy { it.triggerEpochMs }

    override suspend fun upsertScheduledTriggers(triggers: List<ScheduledTriggerEntity>) {
        triggers.forEach { scheduledTriggersMap[it.triggerId] = it }
    }

    override suspend fun deleteScheduledTriggersByIds(triggerIds: List<String>) {
        triggerIds.forEach { scheduledTriggersMap.remove(it) }
    }

    override suspend fun deleteAllScheduledTriggers() {
        scheduledTriggersMap.clear()
    }
}

internal class FakePrefsPort(initial: UserPreferences = UserPreferences()) : RepositoryPrefsPort {
    val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state
    override val prioritySettings: Flow<PrioritySettings> = state.map { it.prioritySettings }

    override suspend fun getPrioritySettings(): PrioritySettings = state.value.prioritySettings

    override suspend fun setPrioritySettings(settings: PrioritySettings) {
        state.value = state.value.copy(prioritySettings = settings)
    }

    override suspend fun updateTierDefault(profile: TierDefaultProfile) {
        state.value = state.value.copy(prioritySettings = state.value.prioritySettings.withProfile(profile))
    }

    override suspend fun markDefaultsSeeded() {
        state.value = state.value.copy(hasSeededDefaults = true)
    }

    override suspend fun markPriorityProfilesV3Synced() {
        state.value = state.value.copy(hasSyncedPriorityProfilesV3 = true)
    }

    override suspend fun clearMissingCustomWallpaper() {
        state.value = state.value.copy(customWallpaperPath = null)
    }
}

internal class FakeSchedulerPort(
    private val onSync: suspend (List<ResolvedAlarmInstance>, List<SafetyNetState>) -> Unit = { _, _ -> }
) : RepositorySchedulerPort {
    var syncCount = 0
    var lastUpcoming: List<ResolvedAlarmInstance> = emptyList()
    var lastSafetyNets: List<SafetyNetState> = emptyList()

    override suspend fun syncSchedule(
        upcoming: List<ResolvedAlarmInstance>,
        activeSafetyNets: List<SafetyNetState>,
        nowEpochMs: Long,
        forceReRegisterAll: Boolean,
        liveIslandWindow: LiveIslandWindow
    ) {
        onSync(upcoming, activeSafetyNets)
        syncCount++
        lastUpcoming = upcoming
        lastSafetyNets = activeSafetyNets
    }
}

internal class FakeEffectsPort : RepositoryEffectsPort {
    var ringingRunning = false
    val activeKeysByItemId = mutableMapOf<String, MutableList<String>>()
    val stoppedInstanceKeys = mutableListOf<String?>()
    val cancelledNotificationIds = mutableListOf<Int>()
    val cancelledSafetyNetKeys = mutableListOf<String>()
    val cancelledSecondaryKeys = mutableListOf<String>()
    var liveIslandClearedCount = 0
    var lastLiveIslandUpcoming: ResolvedAlarmInstance? = null
    var lastGcReferencedUris: Set<String> = emptySet()

    override fun isRingingServiceRunning(): Boolean = ringingRunning

    override fun stopRingingIfMatching(instanceKey: String?): Boolean {
        stoppedInstanceKeys += instanceKey
        if (instanceKey != null) {
            activeKeysByItemId.values.forEach { it.remove(instanceKey) }
        }
        return true
    }

    override fun matchingRingingInstanceKeysForItems(itemIds: Set<String>): List<String> =
        itemIds.flatMap { activeKeysByItemId[it].orEmpty() }

    override fun cancelNotification(id: Int) {
        cancelledNotificationIds += id
    }

    override fun cancelSafetyNetPendingNotification(instanceKey: String) {
        cancelledSafetyNetKeys += instanceKey
    }

    override fun cancelSecondaryQueuedAlertNotification(instanceKey: String) {
        cancelledSecondaryKeys += instanceKey
    }

    override fun postSafetyNetPendingNotification(
        payload: AlarmTriggerPayload,
        nextRetriggerEpochMs: Long,
        attemptCount: Int
    ) = Unit

    override fun postMissedCriticalNotification(payload: AlarmTriggerPayload, attemptCount: Int) = Unit

    override fun showSafetyNetPendingCapsule(
        payload: AlarmTriggerPayload,
        nextRetriggerEpochMs: Long,
        attemptCount: Int
    ) = Unit

    override fun syncUpcomingLiveIsland(
        nextUpcoming: ResolvedAlarmInstance?,
        enabled: Boolean,
        window: LiveIslandWindow,
        defaultDelayMinutes: Int,
        nowEpochMs: Long
    ) {
        lastLiveIslandUpcoming = nextUpcoming
    }

    override fun clearLiveIslandCapsule() {
        liveIslandClearedCount++
    }

    override suspend fun garbageCollectCustomSounds(referencedUris: Set<String>): Int {
        lastGcReferencedUris = referencedUris
        return 0
    }
}
