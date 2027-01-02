package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityProfileMutationResult
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SmartCopyNaming
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TierDefaultProfile
import java.util.UUID

object PriorityProfileLifecycleRules {

    fun validateName(
        rawName: String,
        existingProfiles: List<PriorityProfile>,
        excludingProfileId: String? = null
    ): String? {
        val trimmed = rawName.trim()
        if (trimmed.isBlank()) return "Priority group name cannot be blank"
        if (trimmed.length > 40) return "Priority group name must be 40 characters or fewer"
        val duplicate = existingProfiles.any { profile ->
            profile.id != excludingProfileId && profile.name.trim().equals(trimmed, ignoreCase = true)
        }
        if (duplicate) return "A priority group named \"$trimmed\" already exists"
        return null
    }

    fun buildCreatedProfile(
        name: String,
        baseTier: PriorityTier,
        accentColorArgb: Long?,
        config: TierDefaultProfile,
        existingProfiles: List<PriorityProfile>,
        nowEpochMs: Long,
        id: String = UUID.randomUUID().toString()
    ): PriorityProfileMutationResult {
        val error = validateName(name, existingProfiles)
        if (error != null) return PriorityProfileMutationResult.Invalid(error)

        val nextSortOrder = (existingProfiles.maxOfOrNull { it.sortOrder } ?: (PriorityTier.entries.size - 1)) + 1
        val safeAccent = PriorityProfile.ensureOpaqueColor(
            accentColorArgb ?: PriorityProfile.defaultAccentFor(baseTier)
        )
        val created = PriorityProfile(
            id = id,
            name = name.trim(),
            baseTier = baseTier,
            isBuiltIn = false,
            sortOrder = nextSortOrder,
            accentColorArgb = safeAccent,
            config = sanitizeTierConfig(config, baseTier),
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
        return PriorityProfileMutationResult.Success(created)
    }

    fun buildDuplicatedProfile(
        source: PriorityProfile,
        existingProfiles: List<PriorityProfile>,
        nowEpochMs: Long,
        id: String = UUID.randomUUID().toString()
    ): PriorityProfile {
        val copyName = SmartCopyNaming.nextAvailableCopyName(
            baseName = source.name,
            existingNames = existingProfiles.map { it.name }
        )
        val nextSortOrder = (existingProfiles.maxOfOrNull { it.sortOrder } ?: (PriorityTier.entries.size - 1)) + 1
        return source.copy(
            id = id,
            name = copyName,
            isBuiltIn = false,
            sortOrder = nextSortOrder,
            accentColorArgb = PriorityProfile.ensureOpaqueColor(source.accentColorArgb),
            config = sanitizeTierConfig(source.config, source.baseTier),
            createdAtEpochMs = nowEpochMs,
            updatedAtEpochMs = nowEpochMs
        )
    }

    fun buildRenamedProfile(
        target: PriorityProfile,
        newName: String,
        existingProfiles: List<PriorityProfile>,
        nowEpochMs: Long
    ): PriorityProfileMutationResult {
        if (target.isBuiltIn) {
            return PriorityProfileMutationResult.Invalid("Built-in priority tiers cannot be renamed")
        }
        val error = validateName(newName, existingProfiles, excludingProfileId = target.id)
        if (error != null) return PriorityProfileMutationResult.Invalid(error)
        return PriorityProfileMutationResult.Success(
            target.copy(
                name = newName.trim(),
                updatedAtEpochMs = nowEpochMs
            )
        )
    }

    fun isItemLinkedToProfile(item: TemplateItem, profile: PriorityProfile): Boolean {
        val itemProfileId = item.priorityProfileId?.takeIf { it.isNotBlank() }
        if (itemProfileId != null) {
            return itemProfileId == profile.id
        }
        return profile.isBuiltIn && item.priorityTier == profile.baseTier
    }

    fun countLinkedItemsByProfileId(
        items: List<TemplateItem>,
        profiles: List<PriorityProfile>
    ): Map<String, Int> {
        val validIds = profiles.mapTo(HashSet()) { it.id }
        val counts = linkedMapOf<String, Int>()
        for (profile in profiles) {
            counts[profile.id] = 0
        }
        for (item in items) {
            val resolvedId = item.priorityProfileId
                ?.takeIf { it in validIds }
                ?: PriorityProfile.builtInIdFor(item.priorityTier)
            counts[resolvedId] = (counts[resolvedId] ?: 0) + 1
        }
        return counts
    }

    fun sanitizeTierConfig(config: TierDefaultProfile, baseTier: PriorityTier): TierDefaultProfile {
        val allowLive = baseTier == PriorityTier.HIGH || baseTier == PriorityTier.VERY_HIGH
        return config.copy(
            tier = baseTier,
            preReminders = EffectiveAlertPolicyResolver.sanitizePreReminders(config.preReminders, allowLive),
            vibrationProfile = config.vibrationProfile.sanitized(),
            snoozeDurationMin = config.snoozeDurationMin.coerceIn(1, 60),
            maxSnoozeCount = config.maxSnoozeCount.coerceIn(0, 10),
            veryHighConfig = EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(config.veryHighConfig)
        )
    }
}
