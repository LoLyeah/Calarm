package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EffectiveAlertPolicy
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VeryHighEscalationConfig

object EffectiveAlertPolicyResolver {

    const val MAX_PRE_REMINDERS = 5
    const val MIN_PRE_REMINDER_MINUTES = 1
    const val MAX_PRE_REMINDER_MINUTES = 1440

    fun resolve(
        item: TemplateItem,
        settings: PrioritySettings = PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): EffectiveAlertPolicy {
        val linkedProfile = item.priorityProfileId
            ?.takeIf { it.isNotBlank() }
            ?.let { priorityProfilesById[it] }
        val tier = linkedProfile?.baseTier ?: item.priorityTier
        val builtInFallback = priorityProfilesById[PriorityProfile.builtInIdFor(tier)]
        val effectiveGroup = linkedProfile ?: builtInFallback
        val profile = linkedProfile?.config?.copy(tier = tier)
            ?: builtInFallback?.config?.copy(tier = tier)
            ?: settings.profileFor(tier)
        val overrides: ItemPriorityOverrides? = if (item.useGlobalTierDefaults) null else item.overrides

        val rawPreReminders = overrides?.preReminders ?: profile.preReminders
        val vibrationPattern = overrides?.vibrationPattern ?: profile.vibrationPattern
        val vibrationProfile = (overrides?.vibrationProfile ?: profile.vibrationProfile).sanitized()
        val allowSnooze = overrides?.allowSnooze ?: profile.allowSnooze
        val snoozeMin = (overrides?.snoozeDurationMin ?: profile.snoozeDurationMin).coerceIn(1, 60)
        val maxSnooze = (overrides?.maxSnoozeCount ?: profile.maxSnoozeCount).coerceIn(0, 10)

        val resolvedRingtoneUri = if (item.useGlobalTierDefaults) {
            profile.ringtoneUri?.takeIf { it.isNotBlank() }
        } else {
            overrides?.ringtoneUri?.takeIf { it.isNotBlank() }
                ?: item.ringtoneUri?.takeIf { it.isNotBlank() }
                ?: profile.ringtoneUri?.takeIf { it.isNotBlank() }
        }
        val resolvedRingtoneTitle = if (item.useGlobalTierDefaults) {
            if (profile.ringtoneUri?.isNotBlank() == true) {
                profile.ringtoneTitle?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } else {
            when {
                overrides?.ringtoneUri?.isNotBlank() == true -> overrides.ringtoneTitle?.takeIf { it.isNotBlank() }
                item.ringtoneUri?.isNotBlank() == true -> item.ringtoneTitle?.takeIf { it.isNotBlank() }
                profile.ringtoneUri?.isNotBlank() == true -> profile.ringtoneTitle?.takeIf { it.isNotBlank() }
                else -> null
            }
        }

        val resolvedProfileId = effectiveGroup?.id ?: PriorityProfile.builtInIdFor(tier)
        val resolvedProfileName = effectiveGroup?.name ?: tier.displayName
        val resolvedProfileAccent = linkedProfile?.accentColorArgb ?: effectiveGroup?.accentColorArgb

        return when (tier) {
            PriorityTier.LOW -> {
                val preReminders = sanitizePreReminders(
                    config = rawPreReminders,
                    allowLiveCountdown = false
                )
                EffectiveAlertPolicy(
                    tier = PriorityTier.LOW,
                    usesForegroundService = false,
                    playAlarmAudio = false,
                    persistentVibration = false,
                    fullScreenTakeover = false,
                    bypassDndWhenPermitted = false,
                    allowDirectNotificationDismiss = true,
                    alertMode = AlertMode.VIBRATE_ONLY,
                    vibrationPattern = vibrationPattern,
                    vibrationProfile = vibrationProfile,
                    crescendoEnabled = false,
                    allowSnooze = allowSnooze,
                    snoozeDurationMin = snoozeMin,
                    maxSnoozeCount = maxSnooze,
                    highDismissChallenge = DismissChallenge.NONE,
                    veryHighDismissalMode = null,
                    preReminders = preReminders,
                    veryHighConfig = null,
                    safetyNetEnabled = false,
                    ringCycleTimeoutMinutes = 0,
                    priorityProfileId = resolvedProfileId,
                    priorityProfileName = resolvedProfileName,
                    priorityProfileAccentArgb = resolvedProfileAccent
                )
            }

            PriorityTier.MEDIUM -> {
                val preReminders = sanitizePreReminders(
                    config = rawPreReminders,
                    allowLiveCountdown = false
                )
                EffectiveAlertPolicy(
                    tier = PriorityTier.MEDIUM,
                    usesForegroundService = true,
                    playAlarmAudio = false,
                    persistentVibration = true,
                    fullScreenTakeover = false,
                    bypassDndWhenPermitted = false,
                    allowDirectNotificationDismiss = true,
                    alertMode = AlertMode.VIBRATE_ONLY,
                    vibrationPattern = vibrationPattern,
                    vibrationProfile = vibrationProfile,
                    crescendoEnabled = false,
                    allowSnooze = allowSnooze,
                    snoozeDurationMin = snoozeMin,
                    maxSnoozeCount = maxSnooze,
                    highDismissChallenge = DismissChallenge.NONE,
                    veryHighDismissalMode = null,
                    preReminders = preReminders,
                    veryHighConfig = null,
                    safetyNetEnabled = false,
                    ringCycleTimeoutMinutes = 15,
                    priorityProfileId = resolvedProfileId,
                    priorityProfileName = resolvedProfileName,
                    priorityProfileAccentArgb = resolvedProfileAccent
                )
            }

            PriorityTier.HIGH -> {
                val resolvedAlertMode = overrides?.alertMode ?: profile.alertMode
                val resolvedChallenge = overrides?.highDismissChallenge ?: profile.highDismissChallenge
                val crescendo = overrides?.crescendoEnabled ?: profile.crescendoEnabled
                val playsAudio = resolvedAlertMode != AlertMode.VIBRATE_ONLY
                val preReminders = sanitizePreReminders(
                    config = rawPreReminders,
                    allowLiveCountdown = true
                )
                EffectiveAlertPolicy(
                    tier = PriorityTier.HIGH,
                    usesForegroundService = true,
                    playAlarmAudio = playsAudio,
                    persistentVibration = resolvedAlertMode != AlertMode.SOUND_ONLY,
                    fullScreenTakeover = true,
                    bypassDndWhenPermitted = false,
                    allowDirectNotificationDismiss = resolvedChallenge == DismissChallenge.NONE,
                    alertMode = resolvedAlertMode,
                    vibrationPattern = vibrationPattern,
                    vibrationProfile = vibrationProfile,
                    ringtoneUri = if (playsAudio) resolvedRingtoneUri else null,
                    ringtoneTitle = if (playsAudio) resolvedRingtoneTitle else null,
                    crescendoEnabled = crescendo && playsAudio,
                    allowSnooze = allowSnooze,
                    snoozeDurationMin = snoozeMin,
                    maxSnoozeCount = maxSnooze,
                    highDismissChallenge = resolvedChallenge,
                    veryHighDismissalMode = null,
                    preReminders = preReminders,
                    veryHighConfig = null,
                    safetyNetEnabled = false,
                    ringCycleTimeoutMinutes = 15,
                    priorityProfileId = resolvedProfileId,
                    priorityProfileName = resolvedProfileName,
                    priorityProfileAccentArgb = resolvedProfileAccent
                )
            }

            PriorityTier.VERY_HIGH -> {
                val vhConfig = sanitizeVeryHighConfig(overrides?.veryHighConfig ?: profile.veryHighConfig)
                val preReminders = sanitizePreReminders(
                    config = rawPreReminders,
                    allowLiveCountdown = true
                )
                EffectiveAlertPolicy(
                    tier = PriorityTier.VERY_HIGH,
                    usesForegroundService = true,
                    playAlarmAudio = true,
                    persistentVibration = true,
                    fullScreenTakeover = true,
                    bypassDndWhenPermitted = vhConfig.bypassDndWhenPermitted,
                    allowDirectNotificationDismiss = false,
                    alertMode = AlertMode.SOUND_AND_VIBRATE,
                    vibrationPattern = vibrationPattern,
                    vibrationProfile = vibrationProfile,
                    ringtoneUri = resolvedRingtoneUri,
                    ringtoneTitle = resolvedRingtoneTitle,
                    crescendoEnabled = true,
                    allowSnooze = allowSnooze,
                    snoozeDurationMin = snoozeMin,
                    maxSnoozeCount = maxSnooze,
                    highDismissChallenge = DismissChallenge.SLIDE,
                    veryHighDismissalMode = vhConfig.dismissalMode,
                    preReminders = preReminders,
                    veryHighConfig = vhConfig,
                    safetyNetEnabled = vhConfig.safetyNetEnabled,
                    ringCycleTimeoutMinutes = vhConfig.ringCycleTimeoutMinutes,
                    priorityProfileId = resolvedProfileId,
                    priorityProfileName = resolvedProfileName,
                    priorityProfileAccentArgb = resolvedProfileAccent
                )
            }
        }
    }

    fun materializeOverrides(
        sourceProfile: TierDefaultProfile,
        existingOverrides: ItemPriorityOverrides?,
        useExistingOverrides: Boolean,
        itemLegacyRingtoneUri: String? = null,
        itemLegacyRingtoneTitle: String? = null
    ): ItemPriorityOverrides {
        val activeOverrides = if (useExistingOverrides) existingOverrides else null
        val tier = sourceProfile.tier
        val allowLive = tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH
        val preReminders = sanitizePreReminders(
            config = activeOverrides?.preReminders ?: sourceProfile.preReminders,
            allowLiveCountdown = allowLive
        )
        val alertMode = when (tier) {
            PriorityTier.LOW, PriorityTier.MEDIUM -> AlertMode.VIBRATE_ONLY
            PriorityTier.HIGH -> activeOverrides?.alertMode ?: sourceProfile.alertMode
            PriorityTier.VERY_HIGH -> AlertMode.SOUND_AND_VIBRATE
        }
        val playsAudio = tier == PriorityTier.VERY_HIGH ||
            (tier == PriorityTier.HIGH && alertMode != AlertMode.VIBRATE_ONLY)
        val rawRingtoneUri = if (useExistingOverrides) {
            activeOverrides?.ringtoneUri?.takeIf { it.isNotBlank() }
                ?: itemLegacyRingtoneUri?.takeIf { it.isNotBlank() }
                ?: sourceProfile.ringtoneUri?.takeIf { it.isNotBlank() }
        } else {
            sourceProfile.ringtoneUri?.takeIf { it.isNotBlank() }
        }
        val rawRingtoneTitle = if (useExistingOverrides) {
            when {
                activeOverrides?.ringtoneUri?.isNotBlank() == true ->
                    activeOverrides.ringtoneTitle?.takeIf { it.isNotBlank() }
                itemLegacyRingtoneUri?.isNotBlank() == true ->
                    itemLegacyRingtoneTitle?.takeIf { it.isNotBlank() }
                sourceProfile.ringtoneUri?.isNotBlank() == true ->
                    sourceProfile.ringtoneTitle?.takeIf { it.isNotBlank() }
                else -> null
            }
        } else {
            if (sourceProfile.ringtoneUri?.isNotBlank() == true) {
                sourceProfile.ringtoneTitle?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        }
        val snapshotRingtoneUri = if (playsAudio) {
            rawRingtoneUri ?: AlarmSoundTokens.SYSTEM_DEFAULT_URI
        } else {
            null
        }
        val snapshotRingtoneTitle = if (playsAudio) {
            rawRingtoneTitle ?: AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
        } else {
            null
        }
        return ItemPriorityOverrides(
            preReminders = preReminders,
            alertMode = alertMode,
            vibrationPattern = activeOverrides?.vibrationPattern ?: sourceProfile.vibrationPattern,
            vibrationProfile = (activeOverrides?.vibrationProfile ?: sourceProfile.vibrationProfile).sanitized(),
            ringtoneUri = snapshotRingtoneUri,
            ringtoneTitle = snapshotRingtoneTitle,
            crescendoEnabled = activeOverrides?.crescendoEnabled ?: sourceProfile.crescendoEnabled,
            allowSnooze = activeOverrides?.allowSnooze ?: sourceProfile.allowSnooze,
            snoozeDurationMin = (activeOverrides?.snoozeDurationMin ?: sourceProfile.snoozeDurationMin).coerceIn(1, 60),
            maxSnoozeCount = (activeOverrides?.maxSnoozeCount ?: sourceProfile.maxSnoozeCount).coerceIn(0, 10),
            highDismissChallenge = activeOverrides?.highDismissChallenge ?: sourceProfile.highDismissChallenge,
            veryHighConfig = if (tier == PriorityTier.VERY_HIGH) {
                sanitizeVeryHighConfig(activeOverrides?.veryHighConfig ?: sourceProfile.veryHighConfig)
            } else {
                null
            }
        )
    }

    fun mergeOverridesIntoProfile(
        baseTier: PriorityTier,
        baseProfile: TierDefaultProfile,
        overrides: ItemPriorityOverrides
    ): TierDefaultProfile {
        val allowLive = baseTier == PriorityTier.HIGH || baseTier == PriorityTier.VERY_HIGH
        val preReminders = sanitizePreReminders(
            config = overrides.preReminders ?: baseProfile.preReminders,
            allowLiveCountdown = allowLive
        )
        val alertMode = when (baseTier) {
            PriorityTier.LOW, PriorityTier.MEDIUM -> AlertMode.VIBRATE_ONLY
            PriorityTier.HIGH -> overrides.alertMode ?: baseProfile.alertMode
            PriorityTier.VERY_HIGH -> AlertMode.SOUND_AND_VIBRATE
        }
        val playsAudio = baseTier == PriorityTier.VERY_HIGH ||
            (baseTier == PriorityTier.HIGH && alertMode != AlertMode.VIBRATE_ONLY)
        val mergedRingtoneUri = if (playsAudio) {
            overrides.ringtoneUri?.takeIf { it.isNotBlank() }
                ?: baseProfile.ringtoneUri?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val mergedRingtoneTitle = if (playsAudio && mergedRingtoneUri != null) {
            when {
                overrides.ringtoneUri?.isNotBlank() == true -> overrides.ringtoneTitle?.takeIf { it.isNotBlank() }
                else -> baseProfile.ringtoneTitle?.takeIf { it.isNotBlank() }
            }
        } else {
            null
        }
        return TierDefaultProfile(
            tier = baseTier,
            preReminders = preReminders,
            alertMode = alertMode,
            vibrationPattern = overrides.vibrationPattern ?: baseProfile.vibrationPattern,
            vibrationProfile = (overrides.vibrationProfile ?: baseProfile.vibrationProfile).sanitized(),
            ringtoneUri = mergedRingtoneUri,
            ringtoneTitle = mergedRingtoneTitle,
            crescendoEnabled = when (baseTier) {
                PriorityTier.HIGH -> (overrides.crescendoEnabled ?: baseProfile.crescendoEnabled) && playsAudio
                PriorityTier.VERY_HIGH -> true
                else -> false
            },
            allowSnooze = overrides.allowSnooze ?: baseProfile.allowSnooze,
            snoozeDurationMin = (overrides.snoozeDurationMin ?: baseProfile.snoozeDurationMin).coerceIn(1, 60),
            maxSnoozeCount = (overrides.maxSnoozeCount ?: baseProfile.maxSnoozeCount).coerceIn(0, 10),
            highDismissChallenge = when (baseTier) {
                PriorityTier.HIGH -> overrides.highDismissChallenge ?: baseProfile.highDismissChallenge
                PriorityTier.VERY_HIGH -> DismissChallenge.SLIDE
                else -> DismissChallenge.NONE
            },
            veryHighConfig = sanitizeVeryHighConfig(overrides.veryHighConfig ?: baseProfile.veryHighConfig)
        )
    }

    fun sanitizePreReminders(
        config: PreReminderConfig,
        allowLiveCountdown: Boolean
    ): PreReminderConfig {
        val cleaned = config.leadMinutes
            .asSequence()
            .filter { it in MIN_PRE_REMINDER_MINUTES..MAX_PRE_REMINDER_MINUTES }
            .distinct()
            .sortedDescending()
            .take(MAX_PRE_REMINDERS)
            .toList()

        return config.copy(
            leadMinutes = cleaned,
            enableLiveCountdown = allowLiveCountdown && config.enableLiveCountdown,
            liveCountdownLeadMinutes = config.liveCountdownLeadMinutes.coerceIn(5, 240)
        )
    }

    fun sanitizeVeryHighConfig(config: VeryHighEscalationConfig): VeryHighEscalationConfig {
        val initVol = config.initialVolumeFraction.coerceIn(0.10f, 0.80f)
        val maxVol = config.maxVolumeFraction.coerceIn(maxOf(0.50f, initVol), 1.0f)
        return config.copy(
            escalationDelaySeconds = config.escalationDelaySeconds.coerceIn(10, 120),
            rampDurationSeconds = config.rampDurationSeconds.coerceIn(15, 180),
            initialVolumeFraction = initVol,
            maxVolumeFraction = maxVol,
            minSystemAlarmVolumePercent = config.minSystemAlarmVolumePercent.coerceIn(30, 100),
            holdDurationSeconds = config.holdDurationSeconds.coerceIn(2, 10),
            confirmationPhrase = config.confirmationPhrase.trim().uppercase().ifBlank { "ON IT" }.take(20),
            mathProblemCount = config.mathProblemCount.coerceIn(1, 3),
            patternNodeCount = config.patternNodeCount.coerceIn(4, 6),
            safetyNetIntervalMinutes = config.safetyNetIntervalMinutes.coerceIn(2, 15),
            safetyNetMaxRetriggers = config.safetyNetMaxRetriggers.coerceIn(0, 20),
            ringCycleTimeoutMinutes = config.ringCycleTimeoutMinutes.coerceIn(1, 15)
        )
    }

    fun inferTierFromLegacy(entryType: EntryType, alertMode: AlertMode): PriorityTier = when {
        entryType == EntryType.REMINDER -> PriorityTier.LOW
        alertMode == AlertMode.VIBRATE_ONLY -> PriorityTier.MEDIUM
        else -> PriorityTier.HIGH
    }

    fun syncLegacyFields(
        item: TemplateItem,
        settings: PrioritySettings = PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): TemplateItem {
        val policy = resolve(item, settings, priorityProfilesById)
        val legacyEntryType = if (policy.tier == PriorityTier.LOW) EntryType.REMINDER else EntryType.ALARM
        val legacyPreNotify = policy.preReminders.leadMinutes.firstOrNull() ?: 0
        return item.copy(
            priorityTier = policy.tier,
            entryType = legacyEntryType,
            alertMode = policy.alertMode,
            vibrationPattern = policy.vibrationPattern,
            crescendoEnabled = policy.crescendoEnabled,
            snoozeDurationMin = policy.snoozeDurationMin,
            maxSnoozeCount = policy.maxSnoozeCount,
            dismissChallenge = policy.highDismissChallenge,
            preNotifyMinutes = legacyPreNotify
        )
    }
}
