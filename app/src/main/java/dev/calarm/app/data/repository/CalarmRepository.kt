package dev.calarm.app.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.TemplateSpecificDateEntity
import dev.calarm.app.data.local.toDomain
import dev.calarm.app.data.local.toEntity
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.data.prefs.UserPreferencesRepository
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.DeleteProfileMode
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityProfileMutationResult
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.SmartCopyNaming
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import dev.calarm.app.domain.policy.PriorityProfileLifecycleRules
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.domain.policy.SafetyNetTransition
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.domain.transfer.ImportConflictStrategy
import dev.calarm.app.service.AlarmRingingService
import dev.calarm.app.service.AlarmScheduler
import dev.calarm.app.service.AlarmSoundManager
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.service.LiveIslandFormatter
import dev.calarm.app.service.LiveIslandManager
import dev.calarm.app.service.NotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

internal interface RepositoryPrefsPort {
    val preferences: Flow<UserPreferences>
    val prioritySettings: Flow<PrioritySettings>
    suspend fun getPrioritySettings(): PrioritySettings
    suspend fun setPrioritySettings(settings: PrioritySettings)
    suspend fun updateTierDefault(profile: TierDefaultProfile)
    suspend fun markDefaultsSeeded()
    suspend fun markPriorityProfilesV3Synced()
    suspend fun clearMissingCustomWallpaper()
}

internal interface RepositorySchedulerPort {
    suspend fun syncSchedule(
        upcoming: List<ResolvedAlarmInstance>,
        activeSafetyNets: List<SafetyNetState>,
        nowEpochMs: Long,
        forceReRegisterAll: Boolean,
        liveIslandWindow: LiveIslandWindow
    )
}

internal interface RepositoryEffectsPort {
    fun isRingingServiceRunning(): Boolean
    fun stopRingingIfMatching(instanceKey: String?): Boolean
    fun matchingRingingInstanceKeysForItems(itemIds: Set<String>): List<String>
    fun cancelNotification(id: Int)
    fun cancelSafetyNetPendingNotification(instanceKey: String)
    fun cancelSecondaryQueuedAlertNotification(instanceKey: String)
    fun postSafetyNetPendingNotification(payload: AlarmTriggerPayload, nextRetriggerEpochMs: Long, attemptCount: Int)
    fun postMissedCriticalNotification(payload: AlarmTriggerPayload, attemptCount: Int)
    fun showSafetyNetPendingCapsule(payload: AlarmTriggerPayload, nextRetriggerEpochMs: Long, attemptCount: Int)
    fun syncUpcomingLiveIsland(
        nextUpcoming: ResolvedAlarmInstance?,
        enabled: Boolean,
        window: LiveIslandWindow,
        defaultDelayMinutes: Int,
        nowEpochMs: Long
    )
    fun clearLiveIslandCapsule()
    suspend fun garbageCollectCustomSounds(referencedUris: Set<String>): Int
}

@Singleton
class CalarmRepository internal constructor(
    private val dao: CalarmDao,
    private val prefsPort: RepositoryPrefsPort,
    private val schedulerPort: RepositorySchedulerPort,
    private val effectsPort: RepositoryEffectsPort,
    private val clockEpochMs: () -> Long = System::currentTimeMillis,
    private val todayProvider: () -> LocalDate = LocalDate::now,
    private val nowProvider: () -> LocalDateTime = LocalDateTime::now,
    private val zoneProvider: () -> ZoneId = ZoneId::systemDefault
) {

    @Inject
    constructor(
        @ApplicationContext appContext: Context,
        dao: CalarmDao,
        prefsRepo: UserPreferencesRepository,
        alarmScheduler: AlarmScheduler,
        liveIslandManager: LiveIslandManager,
        notificationHelper: NotificationHelper,
        alarmSoundManager: AlarmSoundManager
    ) : this(
        dao = dao,
        prefsPort = object : RepositoryPrefsPort {
            override val preferences: Flow<UserPreferences> = prefsRepo.preferences
            override val prioritySettings: Flow<PrioritySettings> = prefsRepo.prioritySettings
            override suspend fun getPrioritySettings(): PrioritySettings = prefsRepo.getPrioritySettings()
            override suspend fun setPrioritySettings(settings: PrioritySettings) = prefsRepo.setPrioritySettings(settings)
            override suspend fun updateTierDefault(profile: TierDefaultProfile) = prefsRepo.updateTierDefault(profile)
            override suspend fun markDefaultsSeeded() = prefsRepo.markDefaultsSeeded()
            override suspend fun markPriorityProfilesV3Synced() = prefsRepo.markPriorityProfilesV3Synced()
            override suspend fun clearMissingCustomWallpaper() {
                prefsRepo.setCustomWallpaper(null, useLightText = true)
                prefsRepo.setBackgroundStyle(BackgroundStyle.MATERIAL_DYNAMIC)
            }
        },
        schedulerPort = object : RepositorySchedulerPort {
            override suspend fun syncSchedule(
                upcoming: List<ResolvedAlarmInstance>,
                activeSafetyNets: List<SafetyNetState>,
                nowEpochMs: Long,
                forceReRegisterAll: Boolean,
                liveIslandWindow: LiveIslandWindow
            ) {
                alarmScheduler.syncSchedule(
                    upcoming = upcoming,
                    activeSafetyNets = activeSafetyNets,
                    nowEpochMs = nowEpochMs,
                    forceReRegisterAll = forceReRegisterAll,
                    liveIslandWindow = liveIslandWindow
                )
            }
        },
        effectsPort = object : RepositoryEffectsPort {
            override fun isRingingServiceRunning(): Boolean = AlarmRingingService.isRunning()
            override fun stopRingingIfMatching(instanceKey: String?): Boolean =
                AlarmRingingService.stopIfMatching(appContext, instanceKey)
            override fun matchingRingingInstanceKeysForItems(itemIds: Set<String>): List<String> =
                AlarmRingingService.matchingInstanceKeysForItems(itemIds)
            override fun cancelNotification(id: Int) = notificationHelper.cancelNotification(id)
            override fun cancelSafetyNetPendingNotification(instanceKey: String) =
                notificationHelper.cancelSafetyNetPendingNotification(instanceKey)
            override fun cancelSecondaryQueuedAlertNotification(instanceKey: String) =
                notificationHelper.cancelSecondaryQueuedAlertNotification(instanceKey)
            override fun postSafetyNetPendingNotification(
                payload: AlarmTriggerPayload,
                nextRetriggerEpochMs: Long,
                attemptCount: Int
            ) = notificationHelper.postSafetyNetPendingNotification(payload, nextRetriggerEpochMs, attemptCount)
            override fun postMissedCriticalNotification(payload: AlarmTriggerPayload, attemptCount: Int) =
                notificationHelper.postMissedCriticalNotification(payload, attemptCount)
            override fun showSafetyNetPendingCapsule(
                payload: AlarmTriggerPayload,
                nextRetriggerEpochMs: Long,
                attemptCount: Int
            ) = liveIslandManager.showSafetyNetPendingCapsule(payload, nextRetriggerEpochMs, attemptCount)
            override fun syncUpcomingLiveIsland(
                nextUpcoming: ResolvedAlarmInstance?,
                enabled: Boolean,
                window: LiveIslandWindow,
                defaultDelayMinutes: Int,
                nowEpochMs: Long
            ) = liveIslandManager.syncUpcoming(
                nextUpcoming = nextUpcoming,
                enabled = enabled,
                window = window,
                defaultDelayMinutes = defaultDelayMinutes,
                nowEpochMs = nowEpochMs
            )
            override fun clearLiveIslandCapsule() = liveIslandManager.clearCapsule()
            override suspend fun garbageCollectCustomSounds(referencedUris: Set<String>): Int =
                alarmSoundManager.garbageCollectUnusedCustomSounds(referencedUris)
        }
    )

    private val rescheduleMutex = Mutex()
    private val builtInProfileSyncMutex = Mutex()
    private val rescheduleDirty = AtomicBoolean(false)
    private val pendingForceReRegister = AtomicBoolean(false)

    val templates: Flow<List<AlarmTemplate>> =
        dao.observeAllTemplates().map { list -> list.map { it.toDomain() } }

    val overrides: Flow<List<InstanceOverride>> =
        dao.observeAllOverrides().map { list -> list.mapNotNull { it.toDomain() } }

    val safetyNets: Flow<List<SafetyNetState>> =
        dao.observeAllSafetyNets().map { list -> list.map { it.toDomain() } }

    val priorityProfiles: Flow<List<PriorityProfile>> =
        dao.observeAllPriorityProfiles().map { list ->
            if (list.isEmpty()) {
                PriorityProfile.builtInDefaults()
            } else {
                list.map { it.toDomain() }
            }
        }

    val prioritySettings: Flow<PrioritySettings> = prefsPort.prioritySettings

    fun observeTemplate(id: String): Flow<AlarmTemplate?> =
        dao.observeTemplateById(id).map { it?.toDomain() }

    suspend fun getAllTemplates(): List<AlarmTemplate> =
        dao.getAllTemplates().map { it.toDomain() }

    suspend fun getAllOverrides(): List<InstanceOverride> =
        dao.getAllOverrides().mapNotNull { it.toDomain() }

    suspend fun getAllSafetyNets(): List<SafetyNetState> =
        dao.getAllSafetyNets().map { it.toDomain() }

    suspend fun getAllPriorityProfiles(): List<PriorityProfile> {
        val stored = dao.getAllPriorityProfiles().map { it.toDomain() }
        if (stored.isNotEmpty()) return stored
        val settings = prefsPort.getPrioritySettings()
        val seeded = PriorityProfile.builtInDefaults(settings, clockEpochMs())
        dao.upsertPriorityProfiles(seeded.map { it.toEntity() })
        return seeded
    }

    suspend fun ensureBuiltInPriorityProfiles() {
        builtInProfileSyncMutex.withLock {
            val prefs = prefsPort.preferences.first()
            val existing = dao.getAllPriorityProfiles().map { it.toDomain() }
            val existingById = existing.associateBy { it.id }
            val nowMs = clockEpochMs()

            val missingBuiltIns = PriorityProfile.builtInDefaults(prefs.prioritySettings, nowMs)
                .filter { it.id !in existingById }
            if (missingBuiltIns.isNotEmpty()) {
                dao.upsertPriorityProfiles(missingBuiltIns.map { it.toEntity() })
            }

            if (!prefs.hasSyncedPriorityProfilesV3) {
                val refreshedById = dao.getAllPriorityProfiles()
                    .map { it.toDomain() }
                    .associateBy { it.id }
                val syncedBuiltIns = PriorityTier.entries.map { tier ->
                    val id = PriorityProfile.builtInIdFor(tier)
                    val currentRow = refreshedById[id]
                    val dsProfile = prefs.prioritySettings.profileFor(tier)
                    if (currentRow != null) {
                        currentRow.copy(
                            config = PriorityProfileLifecycleRules.sanitizeTierConfig(dsProfile, tier),
                            updatedAtEpochMs = nowMs
                        )
                    } else {
                        PriorityProfile(
                            id = id,
                            name = tier.displayName,
                            baseTier = tier,
                            isBuiltIn = true,
                            sortOrder = tier.rank,
                            accentColorArgb = PriorityProfile.defaultAccentFor(tier),
                            config = PriorityProfileLifecycleRules.sanitizeTierConfig(dsProfile, tier),
                            createdAtEpochMs = nowMs,
                            updatedAtEpochMs = nowMs
                        )
                    }
                }
                dao.upsertPriorityProfiles(syncedBuiltIns.map { it.toEntity() })
                prefsPort.markPriorityProfilesV3Synced()
            }
        }
    }

    suspend fun reconcileRestoredArtifacts(
        fileExists: (String) -> Boolean = { path -> File(path).exists() }
    ) {
        val prefs = prefsPort.preferences.first()
        val wallpaperPath = prefs.customWallpaperPath
        if (!wallpaperPath.isNullOrBlank() && !fileExists(wallpaperPath)) {
            prefsPort.clearMissingCustomWallpaper()
        }
        garbageCollectUnusedCustomAudio()
    }

    suspend fun garbageCollectUnusedCustomAudio(): Int {
        val allItems = dao.getAllItems().map { it.toDomain() }
        val allProfiles = dao.getAllPriorityProfiles().map { it.toDomain() }
        val settings = prefsPort.getPrioritySettings()

        val referenced = buildSet {
            for (item in allItems) {
                item.ringtoneUri?.takeIf { it.isNotBlank() }?.let { add(it) }
                item.overrides?.ringtoneUri?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            for (profile in allProfiles) {
                profile.config.ringtoneUri?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            listOf(settings.low, settings.medium, settings.high, settings.veryHigh).forEach { tierProfile ->
                tierProfile.ringtoneUri?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
        return runCatching { effectsPort.garbageCollectCustomSounds(referenced) }.getOrDefault(0)
    }

    suspend fun ensureStarterTemplates(reschedule: Boolean = true) {
        ensureBuiltInPriorityProfiles()
        val prefs = prefsPort.preferences.first()
        if (prefs.hasSeededDefaults) return
        if (dao.getTemplateCount() == 0) {
            val profilesById = getAllPriorityProfiles().associateBy { it.id }
            createStarterTemplates(prefs.prioritySettings).forEach {
                saveTemplateInternal(it, prefs.prioritySettings, profilesById)
            }
        }
        prefsPort.markDefaultsSeeded()
        if (reschedule) {
            rescheduleAll()
        }
    }

    suspend fun updatePrioritySettings(settings: PrioritySettings) {
        prefsPort.setPrioritySettings(settings)
        val existingById = getAllPriorityProfiles().associateBy { it.id }
        val nowMs = clockEpochMs()
        val updatedBuiltIns = PriorityTier.entries.map { tier ->
            val id = PriorityProfile.builtInIdFor(tier)
            val existing = existingById[id]
            val cleanConfig = PriorityProfileLifecycleRules.sanitizeTierConfig(settings.profileFor(tier), tier)
            existing?.copy(config = cleanConfig, updatedAtEpochMs = nowMs)
                ?: PriorityProfile(
                    id = id,
                    name = tier.displayName,
                    baseTier = tier,
                    isBuiltIn = true,
                    sortOrder = tier.rank,
                    accentColorArgb = PriorityProfile.defaultAccentFor(tier),
                    config = cleanConfig,
                    createdAtEpochMs = nowMs,
                    updatedAtEpochMs = nowMs
                )
        }
        dao.upsertPriorityProfiles(updatedBuiltIns.map { it.toEntity() })
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
    }

    suspend fun updateTierDefault(
        profile: TierDefaultProfile,
        applyToExistingLinked: Boolean = true
    ) {
        val builtInId = PriorityProfile.builtInIdFor(profile.tier)
        val existing = getAllPriorityProfiles().firstOrNull { it.id == builtInId }
            ?: PriorityProfile.builtInDefaults(prefsPort.getPrioritySettings(), clockEpochMs())
                .first { it.id == builtInId }
        val updatedProfile = existing.copy(
            config = PriorityProfileLifecycleRules.sanitizeTierConfig(profile, profile.tier),
            updatedAtEpochMs = clockEpochMs()
        )
        updatePriorityProfile(updatedProfile, applyToExistingLinked = applyToExistingLinked)
    }

    suspend fun createPriorityProfile(
        name: String,
        baseTier: PriorityTier,
        accentColorArgb: Long? = null,
        config: TierDefaultProfile? = null
    ): PriorityProfileMutationResult {
        val existingProfiles = getAllPriorityProfiles()
        val baseConfig = config ?: prefsPort.getPrioritySettings().profileFor(baseTier)
        val result = PriorityProfileLifecycleRules.buildCreatedProfile(
            name = name,
            baseTier = baseTier,
            accentColorArgb = accentColorArgb,
            config = baseConfig,
            existingProfiles = existingProfiles,
            nowEpochMs = clockEpochMs()
        )
        if (result is PriorityProfileMutationResult.Success) {
            dao.upsertPriorityProfile(result.profile.toEntity())
        }
        return result
    }

    suspend fun duplicatePriorityProfile(profileId: String): PriorityProfileMutationResult {
        val existingProfiles = getAllPriorityProfiles()
        val source = existingProfiles.firstOrNull { it.id == profileId }
            ?: return PriorityProfileMutationResult.Invalid("Priority group not found")
        val copy = PriorityProfileLifecycleRules.buildDuplicatedProfile(
            source = source,
            existingProfiles = existingProfiles,
            nowEpochMs = clockEpochMs()
        )
        dao.upsertPriorityProfile(copy.toEntity())
        return PriorityProfileMutationResult.Success(copy)
    }

    suspend fun renamePriorityProfile(
        profileId: String,
        newName: String
    ): PriorityProfileMutationResult {
        val existingProfiles = getAllPriorityProfiles()
        val target = existingProfiles.firstOrNull { it.id == profileId }
            ?: return PriorityProfileMutationResult.Invalid("Priority group not found")
        val result = PriorityProfileLifecycleRules.buildRenamedProfile(
            target = target,
            newName = newName,
            existingProfiles = existingProfiles,
            nowEpochMs = clockEpochMs()
        )
        if (result is PriorityProfileMutationResult.Success) {
            dao.upsertPriorityProfile(result.profile.toEntity())
            rescheduleAll()
        }
        return result
    }

    suspend fun reorderPriorityProfiles(orderedIds: List<String>) {
        if (orderedIds.isEmpty()) return
        val allIds = getAllPriorityProfiles().map { it.id }
        val validOrdered = orderedIds.filter { it in allIds }.distinct()
        val remaining = allIds.filterNot { it in validOrdered }
        dao.updatePriorityProfileOrder(validOrdered + remaining, updatedAt = clockEpochMs())
    }

    suspend fun updatePriorityProfile(
        profile: PriorityProfile,
        applyToExistingLinked: Boolean = true
    ): PriorityProfileMutationResult {
        val existingProfiles = getAllPriorityProfiles()
        val previous = existingProfiles.firstOrNull { it.id == profile.id }
            ?: return PriorityProfileMutationResult.Invalid("Priority group not found")

        val sanitizedName = if (previous.isBuiltIn) {
            previous.name
        } else {
            val error = PriorityProfileLifecycleRules.validateName(
                rawName = profile.name,
                existingProfiles = existingProfiles,
                excludingProfileId = profile.id
            )
            if (error != null) return PriorityProfileMutationResult.Invalid(error)
            profile.name.trim()
        }

        val nowMs = clockEpochMs()
        val cleanProfile = profile.copy(
            id = previous.id,
            name = sanitizedName,
            baseTier = if (previous.isBuiltIn) previous.baseTier else profile.baseTier,
            isBuiltIn = previous.isBuiltIn,
            accentColorArgb = PriorityProfile.ensureOpaqueColor(profile.accentColorArgb),
            config = PriorityProfileLifecycleRules.sanitizeTierConfig(
                profile.config,
                if (previous.isBuiltIn) previous.baseTier else profile.baseTier
            ),
            createdAtEpochMs = previous.createdAtEpochMs,
            updatedAtEpochMs = nowMs
        )

        val settings = prefsPort.getPrioritySettings()
        val updatedProfilesById = existingProfiles.associateBy { it.id } + (cleanProfile.id to cleanProfile)

        if (!applyToExistingLinked) {
            val linkedItems = dao.getAllItems()
                .map { it.toDomain() }
                .filter { PriorityProfileLifecycleRules.isItemLinkedToProfile(it, previous) }
            if (linkedItems.isNotEmpty()) {
                val profilesWithoutEdited = existingProfiles
                    .filterNot { it.id == cleanProfile.id }
                    .associateBy { it.id }
                val snapshotted = linkedItems.map { item ->
                    val snapshotOverrides = EffectiveAlertPolicyResolver.materializeOverrides(
                        sourceProfile = previous.config,
                        existingOverrides = item.overrides,
                        useExistingOverrides = !item.useGlobalTierDefaults,
                        itemLegacyRingtoneUri = item.ringtoneUri,
                        itemLegacyRingtoneTitle = item.ringtoneTitle
                    )
                    item.copy(
                        priorityProfileId = null,
                        priorityTier = previous.baseTier,
                        useGlobalTierDefaults = false,
                        overrides = snapshotOverrides,
                        ringtoneUri = snapshotOverrides.ringtoneUri,
                        ringtoneTitle = snapshotOverrides.ringtoneTitle
                    ).withSyncedLegacyFields(settings, profilesWithoutEdited)
                }
                dao.upsertItems(snapshotted.map { it.toEntity() })
            }
        } else if (previous.baseTier != cleanProfile.baseTier) {
            val linkedItems = dao.getAllItems()
                .map { it.toDomain() }
                .filter { PriorityProfileLifecycleRules.isItemLinkedToProfile(it, previous) }
            if (linkedItems.isNotEmpty()) {
                val updatedItems = linkedItems.map { item ->
                    item.copy(priorityTier = cleanProfile.baseTier)
                        .withSyncedLegacyFields(settings, updatedProfilesById)
                }
                dao.upsertItems(updatedItems.map { it.toEntity() })
            }
        }

        dao.upsertPriorityProfile(cleanProfile.toEntity())
        if (cleanProfile.isBuiltIn) {
            prefsPort.updateTierDefault(cleanProfile.config)
        }
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
        return PriorityProfileMutationResult.Success(cleanProfile)
    }

    suspend fun deletePriorityProfile(
        profileId: String,
        mode: DeleteProfileMode
    ): Boolean {
        val existingProfiles = getAllPriorityProfiles()
        val target = existingProfiles.firstOrNull { it.id == profileId } ?: return false
        if (target.isBuiltIn) return false

        val linkedItems = dao.getAllItems()
            .map { it.toDomain() }
            .filter { it.priorityProfileId == profileId }
        val settings = prefsPort.getPrioritySettings()

        when (mode) {
            is DeleteProfileMode.ReassignTo -> {
                if (mode.targetProfileId == profileId) return false
                val replacement = existingProfiles.firstOrNull { it.id == mode.targetProfileId }
                    ?: return false
                val profilesById = existingProfiles.filterNot { it.id == profileId }.associateBy { it.id }
                if (linkedItems.isNotEmpty()) {
                    val reassigned = linkedItems.map { item ->
                        item.copy(
                            priorityProfileId = replacement.id,
                            priorityTier = replacement.baseTier
                        ).withSyncedLegacyFields(settings, profilesById)
                    }
                    dao.upsertItems(reassigned.map { it.toEntity() })
                }
            }

            DeleteProfileMode.DetachKeepOverrides -> {
                val profilesById = existingProfiles.filterNot { it.id == profileId }.associateBy { it.id }
                if (linkedItems.isNotEmpty()) {
                    val detached = linkedItems.map { item ->
                        val materialized = EffectiveAlertPolicyResolver.materializeOverrides(
                            sourceProfile = target.config,
                            existingOverrides = item.overrides,
                            useExistingOverrides = !item.useGlobalTierDefaults,
                            itemLegacyRingtoneUri = item.ringtoneUri,
                            itemLegacyRingtoneTitle = item.ringtoneTitle
                        )
                        item.copy(
                            priorityProfileId = null,
                            priorityTier = target.baseTier,
                            useGlobalTierDefaults = false,
                            overrides = materialized,
                            ringtoneUri = materialized.ringtoneUri,
                            ringtoneTitle = materialized.ringtoneTitle
                        ).withSyncedLegacyFields(settings, profilesById)
                    }
                    dao.upsertItems(detached.map { it.toEntity() })
                }
            }
        }

        dao.deletePriorityProfile(profileId)
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
        return true
    }

    suspend fun resetBuiltInProfile(tier: PriorityTier): PriorityProfile {
        val factoryProfile = PrioritySettings().profileFor(tier)
        val builtInId = PriorityProfile.builtInIdFor(tier)
        val existing = getAllPriorityProfiles().firstOrNull { it.id == builtInId }
        val nowMs = clockEpochMs()
        val reset = PriorityProfile(
            id = builtInId,
            name = tier.displayName,
            baseTier = tier,
            isBuiltIn = true,
            sortOrder = existing?.sortOrder ?: tier.rank,
            accentColorArgb = PriorityProfile.defaultAccentFor(tier),
            config = factoryProfile,
            createdAtEpochMs = existing?.createdAtEpochMs ?: nowMs,
            updatedAtEpochMs = nowMs
        )
        dao.upsertPriorityProfile(reset.toEntity())
        prefsPort.updateTierDefault(factoryProfile)
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
        return reset
    }

    suspend fun resetAllBuiltInProfiles(): List<PriorityProfile> {
        val factorySettings = PrioritySettings()
        val existingById = getAllPriorityProfiles().associateBy { it.id }
        val nowMs = clockEpochMs()
        val resetProfiles = PriorityTier.entries.map { tier ->
            val builtInId = PriorityProfile.builtInIdFor(tier)
            val existing = existingById[builtInId]
            PriorityProfile(
                id = builtInId,
                name = tier.displayName,
                baseTier = tier,
                isBuiltIn = true,
                sortOrder = existing?.sortOrder ?: tier.rank,
                accentColorArgb = PriorityProfile.defaultAccentFor(tier),
                config = factorySettings.profileFor(tier),
                createdAtEpochMs = existing?.createdAtEpochMs ?: nowMs,
                updatedAtEpochMs = nowMs
            )
        }
        dao.upsertPriorityProfiles(resetProfiles.map { it.toEntity() })
        prefsPort.setPrioritySettings(factorySettings)
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
        return resetProfiles
    }

    suspend fun saveOverridesAsNewPriorityProfile(
        name: String,
        baseTier: PriorityTier,
        accentColorArgb: Long?,
        baseProfile: TierDefaultProfile,
        overrides: ItemPriorityOverrides,
        linkItemId: String? = null
    ): PriorityProfileMutationResult {
        val mergedConfig = EffectiveAlertPolicyResolver.mergeOverridesIntoProfile(
            baseTier = baseTier,
            baseProfile = baseProfile,
            overrides = overrides
        )
        val result = createPriorityProfile(
            name = name,
            baseTier = baseTier,
            accentColorArgb = accentColorArgb,
            config = mergedConfig
        )
        if (result !is PriorityProfileMutationResult.Success) return result

        if (!linkItemId.isNullOrBlank()) {
            val existingItem = dao.getItemById(linkItemId)?.toDomain()
            if (existingItem != null) {
                val settings = prefsPort.getPrioritySettings()
                val profilesById = getAllPriorityProfiles().associateBy { it.id }
                val linked = existingItem.copy(
                    priorityTier = result.profile.baseTier,
                    priorityProfileId = result.profile.id,
                    useGlobalTierDefaults = true,
                    overrides = null,
                    ringtoneUri = null,
                    ringtoneTitle = null
                ).withSyncedLegacyFields(settings, profilesById)
                dao.upsertItem(linked.toEntity())
                rescheduleAll()
            }
        }
        return result
    }

    suspend fun updateTemplatePriorityOrder(orderedTemplateIds: List<String>) {
        if (orderedTemplateIds.isEmpty()) return
        val allIds = getAllTemplates().map { it.id }
        val validOrdered = orderedTemplateIds.filter { it in allIds }.distinct()
        val remaining = allIds.filterNot { it in validOrdered }
        dao.updateTemplatePriorities(validOrdered + remaining, updatedAt = clockEpochMs())
        rescheduleAll()
    }

    suspend fun saveTemplate(template: AlarmTemplate) {
        val settings = prefsPort.getPrioritySettings()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val previous = dao.getTemplateById(template.id)?.toDomain()
        if (previous != null) {
            val incomingById = template.items.associateBy { it.id }
            val timeChangedIds = previous.items.mapNotNull { oldItem ->
                val updated = incomingById[oldItem.id] ?: return@mapNotNull null
                if (oldItem.hour != updated.hour || oldItem.minute != updated.minute) oldItem.id else null
            }
            val removedOrDisabledIds = previous.items.mapNotNull { oldItem ->
                val updated = incomingById[oldItem.id]
                if (updated == null || (oldItem.isEnabled && !updated.isEnabled) || !template.isEnabled) {
                    oldItem.id
                } else {
                    null
                }
            }
            if (timeChangedIds.isNotEmpty()) {
                dao.deleteOverridesForItemsFromDate(timeChangedIds, todayProvider().toString())
            }
            val toDisarm = (timeChangedIds + removedOrDisabledIds).distinct()
            if (toDisarm.isNotEmpty()) {
                disarmItemsActiveState(toDisarm)
            }
        }
        saveTemplateInternal(
            template = template.copy(updatedAtEpochMs = clockEpochMs()),
            prioritySettings = settings,
            priorityProfilesById = profilesById
        )
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
    }

    suspend fun deleteTemplate(id: String) {
        val itemIds = dao.getTemplateById(id)?.items?.map { it.id }.orEmpty()
        if (itemIds.isNotEmpty()) {
            disarmItemsActiveState(itemIds)
        }
        dao.deleteTemplate(id)
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
    }

    suspend fun setTemplateEnabled(id: String, enabled: Boolean) {
        if (!enabled) {
            val itemIds = dao.getTemplateById(id)?.items?.map { it.id }.orEmpty()
            if (itemIds.isNotEmpty()) {
                disarmItemsActiveState(itemIds)
            }
        }
        dao.setTemplateEnabled(id, enabled, updatedAt = clockEpochMs())
        rescheduleAll()
    }

    suspend fun setItemEnabled(itemId: String, enabled: Boolean) {
        if (!enabled) {
            disarmItemsActiveState(listOf(itemId))
        }
        dao.setItemEnabled(itemId, enabled)
        rescheduleAll()
    }

    suspend fun saveItem(item: TemplateItem) {
        val settings = prefsPort.getPrioritySettings()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val previous = dao.getItemById(item.id)?.toDomain()
        if (previous != null) {
            val timeChanged = previous.hour != item.hour || previous.minute != item.minute
            if (timeChanged) {
                dao.deleteOverridesForItemsFromDate(listOf(item.id), todayProvider().toString())
                disarmItemsActiveState(listOf(item.id))
            } else if (previous.isEnabled && !item.isEnabled) {
                disarmItemsActiveState(listOf(item.id))
            }
        }
        dao.upsertItem(item.withSyncedLegacyFields(settings, profilesById).toEntity())
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
    }

    suspend fun deleteItem(itemId: String) {
        disarmItemsActiveState(listOf(itemId))
        dao.deleteItem(itemId)
        rescheduleAll()
        garbageCollectUnusedCustomAudio()
    }

    suspend fun createQuickSchedule(
        title: String,
        hour: Int,
        minute: Int,
        priorityTier: PriorityTier,
        targetDate: LocalDate = todayProvider(),
        targetTemplateId: String? = null,
        note: String = "",
        useGlobalTierDefaults: Boolean = true,
        overrides: ItemPriorityOverrides? = null,
        alertMode: AlertMode? = null,
        vibrationPattern: VibrationPattern? = null,
        snoozeDurationMin: Int? = null,
        ringtoneUri: String? = null,
        ringtoneTitle: String? = null,
        priorityProfileId: String? = null
    ): TemplateItem {
        val settings = prefsPort.getPrioritySettings()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val linkedProfile = priorityProfileId?.let { profilesById[it] }
        val effectiveTier = linkedProfile?.baseTier ?: priorityTier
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
                    title = title.trim().ifBlank { "Quick ${effectiveTier.displayName} Alert" },
                    note = note.trim(),
                    hour = hour.coerceIn(0, 23),
                    minute = minute.coerceIn(0, 59),
                    ringtoneUri = if (finalUseGlobal) null else resolvedRingtoneUri,
                    ringtoneTitle = if (finalUseGlobal) null else resolvedRingtoneTitle,
                    priorityTier = effectiveTier,
                    priorityProfileId = linkedProfile?.id,
                    useGlobalTierDefaults = finalUseGlobal,
                    overrides = effectiveOverrides
                ).withSyncedLegacyFields(settings, profilesById)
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
            title = title.trim().ifBlank { "Quick ${effectiveTier.displayName} Alert" },
            note = note.trim(),
            hour = hour.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            ringtoneUri = if (finalUseGlobal) null else resolvedRingtoneUri,
            ringtoneTitle = if (finalUseGlobal) null else resolvedRingtoneTitle,
            priorityTier = effectiveTier,
            priorityProfileId = linkedProfile?.id,
            useGlobalTierDefaults = finalUseGlobal,
            overrides = effectiveOverrides
        ).withSyncedLegacyFields(settings, profilesById)

        val quickTemplate = if (existingQuick != null) {
            existingQuick.copy(
                isEnabled = true,
                specificDates = existingQuick.specificDates + targetDate,
                items = (existingQuick.items + newItem).sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute }),
                updatedAtEpochMs = clockEpochMs()
            )
        } else {
            val dateLabel = targetDate.format(DateTimeFormatter.ofPattern("MMM d"))
            AlarmTemplate(
                id = quickTemplateId,
                name = "Quick Schedule • $dateLabel",
                description = "One-time alerts for $dateLabel",
                iconName = "schedule",
                accentColorArgb = linkedProfile?.accentColorArgb
                    ?: LiveIslandFormatter.priorityAccentArgb(effectiveTier, 0xFF6B8AFF),
                isEnabled = true,
                scheduleType = ScheduleType.SPECIFIC_DATES,
                daysOfWeek = emptySet(),
                specificDates = setOf(targetDate),
                isOverlay = true,
                priority = 0,
                items = listOf(newItem)
            )
        }

        saveTemplateInternal(quickTemplate, settings, profilesById)
        rescheduleAll()
        return newItem
    }

    suspend fun assignTemplateToDate(templateId: String, date: LocalDate, assign: Boolean) {
        if (assign) {
            dao.insertSpecificDates(
                listOf(TemplateSpecificDateEntity(templateId = templateId, localDateIso = date.toString()))
            )
            dao.setTemplateEnabled(templateId, true, updatedAt = clockEpochMs())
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
        effectsPort.stopRingingIfMatching(instanceKey)
        dao.deleteSafetyNet(instanceKey)
        effectsPort.cancelSafetyNetPendingNotification(instanceKey)
        effectsPort.cancelSecondaryQueuedAlertNotification(instanceKey)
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
                nowEpochMs = clockEpochMs()
            )
            dao.upsertSafetyNet(transition.nextState.toEntity())
            effectsPort.cancelSafetyNetPendingNotification(instanceKey)
            effectsPort.clearLiveIslandCapsule()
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
        val settings = prefsPort.getPrioritySettings()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val dayInstances = ScheduleResolver.resolveForDate(
            date = instance.scheduledDate,
            templates = allTemplates,
            overrides = allOverrides,
            zoneId = zoneProvider(),
            prioritySettings = settings,
            priorityProfilesById = profilesById
        )
        val newOverrides = ScheduleResolver.buildDelayOverrides(
            targetInstance = instance,
            allInstancesOnDate = dayInstances,
            existingOverrides = allOverrides,
            addMinutes = addMinutes,
            cascadeTemplate = cascadeTemplate,
            zoneId = zoneProvider()
        )
        dao.upsertOverrides(newOverrides.map { it.toEntity() })
        rescheduleAll()
    }

    suspend fun delayItemById(itemId: String, date: LocalDate, addMinutes: Int) {
        val allTemplates = getAllTemplates()
        val allOverrides = getAllOverrides()
        val settings = prefsPort.getPrioritySettings()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val dayInstances = ScheduleResolver.resolveForDate(
            date = date,
            templates = allTemplates,
            overrides = allOverrides,
            zoneId = zoneProvider(),
            prioritySettings = settings,
            priorityProfilesById = profilesById
        )
        val target = dayInstances.firstOrNull { it.item.id == itemId } ?: return
        delayInstance(target, addMinutes, cascadeTemplate = false)
    }

    suspend fun snoozeItem(itemId: String, date: LocalDate, snoozeMinutes: Int) {
        if (!hasPersistedTemplateItem(itemId)) return
        val existing = getAllOverrides().firstOrNull {
            it.templateItemId == itemId && it.targetDate == date
        }
        val triggerMs = nowProvider()
            .plusMinutes(snoozeMinutes.toLong())
            .atZone(zoneProvider())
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
        nowEpochMs: Long = clockEpochMs()
    ): SafetyNetState? {
        if (!hasPersistedTemplateItem(payload.itemId)) return null
        val existing = dao.getSafetyNetByKey(payload.instanceKey)?.toDomain()
        val scheduledDate = runCatching { LocalDate.parse(payload.scheduledDateIso) }
            .getOrDefault(todayProvider())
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
            nowEpochMs = clockEpochMs()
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
            nowEpochMs = clockEpochMs()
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
            nowEpochMs = clockEpochMs()
        )
        dao.upsertSafetyNet(transition.nextState.toEntity())
        if (transition.nextState.phase == SafetyNetPhase.RETRIGGERING) {
            effectsPort.cancelSafetyNetPendingNotification(payload.instanceKey)
            effectsPort.clearLiveIslandCapsule()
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
                nowEpochMs = clockEpochMs()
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
        effectsPort.cancelSafetyNetPendingNotification(instanceKey)
        effectsPort.clearLiveIslandCapsule()
        rescheduleAll()
    }

    suspend fun importTemplates(
        imported: List<AlarmTemplate>,
        strategy: ImportConflictStrategy
    ): Int {
        val settings = prefsPort.getPrioritySettings()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val existingTemplates = getAllTemplates()
        val existingByName = existingTemplates.associateBy { it.name.lowercase() }.toMutableMap()
        val knownNames = existingTemplates.map { it.name }.toMutableList()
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
                    val smartName = SmartCopyNaming.nextAvailableCopyName(incoming.name, knownNames)
                    knownNames += smartName
                    incoming.copy(
                        id = newId,
                        name = smartName,
                        items = incoming.items.map { it.copy(id = UUID.randomUUID().toString(), templateId = newId) }
                    )
                }
                else -> {
                    knownNames += incoming.name
                    incoming
                }
            }
            saveTemplateInternal(toSave, settings, profilesById)
            existingByName[toSave.name.lowercase()] = toSave
            count++
        }
        rescheduleAll()
        return count
    }

    suspend fun rescheduleAll(forceReRegisterAll: Boolean = false) {
        if (forceReRegisterAll) {
            pendingForceReRegister.set(true)
        }
        rescheduleDirty.set(true)
        rescheduleMutex.withLock {
            while (rescheduleDirty.getAndSet(false)) {
                val force = pendingForceReRegister.getAndSet(false)
                executeRescheduleLocked(force)
            }
        }
    }

    private suspend fun executeRescheduleLocked(forceReRegisterAll: Boolean) {
        ensureBuiltInPriorityProfiles()

        val cutoff = todayProvider().minusDays(2).toString()
        dao.purgeOldOverrides(cutoff)
        dao.purgeOldSafetyNets(cutoff)

        val nowEpochMs = clockEpochMs()
        val prefs = prefsPort.preferences.first()
        val templates = getAllTemplates()
        val overrides = getAllOverrides()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val rawSafetyNets = getAllSafetyNets()
        val safetyNets = recoverStaleRingingSafetyNets(rawSafetyNets, prefs, nowEpochMs)

        val upcoming = ScheduleResolver.resolveUpcoming(
            now = nowProvider(),
            templates = templates,
            overrides = overrides,
            daysAhead = 14,
            zoneId = zoneProvider(),
            prioritySettings = prefs.prioritySettings,
            priorityProfilesById = profilesById
        )

        schedulerPort.syncSchedule(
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
            safetyNets = safetyNets,
            nowEpochMs = nowEpochMs
        )
    }

    suspend fun refreshLiveIsland() {
        if (effectsPort.isRingingServiceRunning()) return
        val nowEpochMs = clockEpochMs()
        val prefs = prefsPort.preferences.first()
        val templates = getAllTemplates()
        val overrides = getAllOverrides()
        val profilesById = getAllPriorityProfiles().associateBy { it.id }
        val safetyNets = getAllSafetyNets()
        val upcoming = ScheduleResolver.resolveUpcoming(
            now = nowProvider(),
            templates = templates,
            overrides = overrides,
            daysAhead = 14,
            zoneId = zoneProvider(),
            prioritySettings = prefs.prioritySettings,
            priorityProfilesById = profilesById
        )
        syncLiveIslandIfIdle(
            prefs = prefs,
            upcoming = upcoming,
            safetyNets = safetyNets,
            nowEpochMs = nowEpochMs
        )
    }

    private suspend fun disarmItemsActiveState(itemIds: List<String>) {
        val uniqueIds = itemIds.filter { it.isNotBlank() }.distinct()
        if (uniqueIds.isEmpty()) return
        val itemIdSet = uniqueIds.toSet()

        val matchingSafetyNets = dao.getSafetyNetsForItems(uniqueIds).map { it.toDomain() }
        for (sn in matchingSafetyNets) {
            effectsPort.stopRingingIfMatching(sn.instanceKey)
            effectsPort.cancelSafetyNetPendingNotification(sn.instanceKey)
            effectsPort.cancelSecondaryQueuedAlertNotification(sn.instanceKey)
            AlarmTriggerPayload.fromJson(sn.payloadSnapshotJson)?.let { payload ->
                effectsPort.cancelNotification(payload.requestCode)
                effectsPort.cancelNotification(payload.upcomingNotificationId)
            }
        }
        if (matchingSafetyNets.isNotEmpty()) {
            dao.deleteSafetyNetsForItems(uniqueIds)
            effectsPort.clearLiveIslandCapsule()
        }

        val activeOrQueuedKeys = effectsPort.matchingRingingInstanceKeysForItems(itemIdSet)
        for (key in activeOrQueuedKeys) {
            effectsPort.stopRingingIfMatching(key)
            effectsPort.cancelSafetyNetPendingNotification(key)
            effectsPort.cancelSecondaryQueuedAlertNotification(key)
        }
    }

    private fun syncLiveIslandIfIdle(
        prefs: UserPreferences,
        upcoming: List<ResolvedAlarmInstance>,
        safetyNets: List<SafetyNetState>,
        nowEpochMs: Long
    ) {
        if (effectsPort.isRingingServiceRunning()) return

        val pendingSafetyNet = safetyNets
            .filter { it.isPendingRetrigger && it.nextRetriggerEpochMs != null }
            .minByOrNull { it.nextRetriggerEpochMs!! }

        if (pendingSafetyNet != null) {
            val decodedPayload = AlarmTriggerPayload.fromJson(pendingSafetyNet.payloadSnapshotJson)
            if (decodedPayload != null) {
                effectsPort.showSafetyNetPendingCapsule(
                    payload = decodedPayload,
                    nextRetriggerEpochMs = pendingSafetyNet.nextRetriggerEpochMs!!,
                    attemptCount = pendingSafetyNet.attemptCount
                )
                return
            }
        }

        val selectedUpcoming = LiveIslandFormatter.selectUpcomingCandidateForLiveIsland(
            upcoming = upcoming,
            nowEpochMs = nowEpochMs
        )
        effectsPort.syncUpcomingLiveIsland(
            nextUpcoming = selectedUpcoming,
            enabled = prefs.liveIslandEnabled,
            window = prefs.liveIslandWindow,
            defaultDelayMinutes = prefs.defaultQuickDelayMinutes,
            nowEpochMs = nowEpochMs
        )
    }

    private suspend fun recoverStaleRingingSafetyNets(
        safetyNets: List<SafetyNetState>,
        prefs: UserPreferences,
        nowEpochMs: Long
    ): List<SafetyNetState> {
        if (effectsPort.isRingingServiceRunning()) return safetyNets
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
        dao.getItemById(itemId) != null

    private suspend fun ensureSafetyNetState(payload: AlarmTriggerPayload): SafetyNetState? {
        val existing = dao.getSafetyNetByKey(payload.instanceKey)?.toDomain()
        if (existing != null) return existing
        if (!hasPersistedTemplateItem(payload.itemId)) return null
        val scheduledDate = runCatching { LocalDate.parse(payload.scheduledDateIso) }
            .getOrDefault(todayProvider())
        return SafetyNetState(
            instanceKey = payload.instanceKey,
            templateItemId = payload.itemId,
            scheduledDate = scheduledDate,
            phase = SafetyNetPhase.RINGING,
            attemptCount = payload.safetyNetAttempt,
            lastTriggeredEpochMs = clockEpochMs(),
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
                effectsPort.postSafetyNetPendingNotification(payload, nextMs, state.attemptCount)
                effectsPort.showSafetyNetPendingCapsule(payload, nextMs, state.attemptCount)
            }

            SafetyNetPhase.EXHAUSTED -> {
                effectsPort.cancelSafetyNetPendingNotification(payload.instanceKey)
                effectsPort.clearLiveIslandCapsule()
                effectsPort.postMissedCriticalNotification(payload, state.attemptCount)
            }

            else -> Unit
        }
    }

    private suspend fun saveTemplateInternal(
        template: AlarmTemplate,
        prioritySettings: PrioritySettings,
        priorityProfilesById: Map<String, PriorityProfile>
    ) {
        val normalizedItems = template.items.map { item ->
            item.copy(templateId = template.id)
                .withSyncedLegacyFields(prioritySettings, priorityProfilesById)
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
                            hour = 14,
                            minute = 30,
                            priorityTier = PriorityTier.LOW,
                            useGlobalTierDefaults = true
                        ).withSyncedLegacyFields(settings),
                        TemplateItem(
                            templateId = wellnessId,
                            title = "Evening Hydration",
                            note = "Last glass of water",
                            hour = 19,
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
