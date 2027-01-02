package dev.calarm.app.domain.scheduler

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.CalendarDayDot
import dev.calarm.app.domain.model.InstanceOverride
import dev.calarm.app.domain.model.OverrideType
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

object ScheduleResolver {

    fun templatesActiveOn(
        date: LocalDate,
        templates: List<AlarmTemplate>
    ): List<AlarmTemplate> {
        val enabled = templates.filter { it.isEnabled }
        val matched = enabled.mapNotNull { template ->
            val tier = matchTier(template, date) ?: return@mapNotNull null
            template to tier
        }
        if (matched.isEmpty()) return emptyList()

        val overlays = matched.filter { it.first.isOverlay }.map { it.first }
        val primaries = matched.filter { !it.first.isOverlay }

        val winningPrimaries = if (primaries.isEmpty()) {
            emptyList()
        } else {
            val highestTier = primaries.maxOf { it.second }
            val topTierTemplates = primaries.filter { it.second == highestTier }
            val highestPriority = topTierTemplates.maxOf { it.first.priority }
            topTierTemplates
                .filter { it.first.priority == highestPriority }
                .map { it.first }
        }

        return (winningPrimaries + overlays).distinctBy { it.id }
    }

    fun resolveForDate(
        date: LocalDate,
        templates: List<AlarmTemplate>,
        overrides: List<InstanceOverride>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        prioritySettings: PrioritySettings = PrioritySettings(),
        includeDisabled: Boolean = false,
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): List<ResolvedAlarmInstance> {
        val activeTemplates = templatesActiveOn(date, templates)
        val overrideByItem = overrides
            .filter { it.targetDate == date }
            .associateBy { it.templateItemId }

        return activeTemplates
            .flatMap { template ->
                template.items
                    .filter { includeDisabled || it.isEnabled }
                    .map { item ->
                        val originalZdt = LocalDateTime.of(date, item.localTime).atZone(zoneId)
                        val originalLdt = originalZdt.toLocalDateTime()
                        val override = overrideByItem[item.id]

                        val effectiveZdt = when {
                            override?.adjustedTriggerEpochMs != null -> Instant
                                .ofEpochMilli(override.adjustedTriggerEpochMs)
                                .atZone(zoneId)

                            override != null && override.delayMinutes != 0 -> {
                                originalZdt.plusMinutes(override.delayMinutes.toLong())
                            }

                            else -> originalZdt
                        }

                        val effectiveLdt = effectiveZdt.toLocalDateTime()
                        val effectiveEpochMs = effectiveZdt.toInstant().toEpochMilli()
                        val effectivePolicy = EffectiveAlertPolicyResolver.resolve(
                            item = item,
                            settings = prioritySettings,
                            priorityProfilesById = priorityProfilesById
                        )

                        ResolvedAlarmInstance(
                            template = template,
                            item = item,
                            scheduledDate = date,
                            originalTime = originalLdt,
                            effectiveTime = effectiveLdt,
                            effectiveEpochMs = effectiveEpochMs,
                            isSkipped = override?.overrideType == OverrideType.SKIPPED,
                            isDelayed = override?.overrideType == OverrideType.DELAYED,
                            delayMinutes = override?.delayMinutes ?: 0,
                            isSnoozed = override?.overrideType == OverrideType.SNOOZED,
                            snoozeCountUsed = override?.snoozeCountUsed ?: 0,
                            isCompleted = override?.overrideType == OverrideType.COMPLETED,
                            effectivePolicy = effectivePolicy
                        )
                    }
            }
            .sortedBy { it.effectiveEpochMs }
    }

    fun resolveEffectiveOnDate(
        date: LocalDate,
        templates: List<AlarmTemplate>,
        overrides: List<InstanceOverride>,
        zoneId: ZoneId = ZoneId.systemDefault(),
        prioritySettings: PrioritySettings = PrioritySettings(),
        includeDisabled: Boolean = false,
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): List<ResolvedAlarmInstance> {
        val sameDay = resolveForDate(
            date = date,
            templates = templates,
            overrides = overrides,
            zoneId = zoneId,
            prioritySettings = prioritySettings,
            includeDisabled = includeDisabled,
            priorityProfilesById = priorityProfilesById
        )
        val previousDay = date.minusDays(1)
        val carryover = resolveForDate(
            date = previousDay,
            templates = templates,
            overrides = overrides,
            zoneId = zoneId,
            prioritySettings = prioritySettings,
            includeDisabled = includeDisabled,
            priorityProfilesById = priorityProfilesById
        ).filter { inst ->
            (inst.isDelayed || inst.isSnoozed) &&
                !inst.isSkipped &&
                !inst.isCompleted &&
                inst.effectiveTime.toLocalDate() == date
        }
        if (carryover.isEmpty()) return sameDay
        return (carryover + sameDay)
            .distinctBy { it.instanceKey }
            .sortedBy { it.effectiveEpochMs }
    }

    fun resolveUpcoming(
        now: LocalDateTime,
        templates: List<AlarmTemplate>,
        overrides: List<InstanceOverride>,
        daysAhead: Int = 14,
        zoneId: ZoneId = ZoneId.systemDefault(),
        prioritySettings: PrioritySettings = PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): List<ResolvedAlarmInstance> {
        val nowEpochMs = now.atZone(zoneId).toInstant().toEpochMilli()
        val startDate = now.toLocalDate().minusDays(1)
        val overridesByDate = overrides.groupBy { it.targetDate }
        val results = mutableListOf<ResolvedAlarmInstance>()

        for (offset in 0..daysAhead) {
            val date = startDate.plusDays(offset.toLong())
            val resolved = resolveForDate(
                date = date,
                templates = templates,
                overrides = overridesByDate[date].orEmpty(),
                zoneId = zoneId,
                prioritySettings = prioritySettings,
                includeDisabled = false,
                priorityProfilesById = priorityProfilesById
            )
            results += resolved.filter {
                it.item.isEnabled && !it.isSkipped && !it.isCompleted && it.effectiveEpochMs > nowEpochMs
            }
        }
        return results.sortedBy { it.effectiveEpochMs }
    }

    fun findNextUpcoming(
        now: LocalDateTime,
        templates: List<AlarmTemplate>,
        overrides: List<InstanceOverride>,
        daysAhead: Int = 30,
        zoneId: ZoneId = ZoneId.systemDefault(),
        prioritySettings: PrioritySettings = PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): ResolvedAlarmInstance? {
        val nowEpochMs = now.atZone(zoneId).toInstant().toEpochMilli()
        val startDate = now.toLocalDate().minusDays(1)
        val overridesByDate = overrides.groupBy { it.targetDate }
        val specialOverrides = overrides.filter { it.adjustedTriggerEpochMs != null || it.delayMinutes < 0 }
        var earliest: ResolvedAlarmInstance? = null

        for (offset in 0..daysAhead) {
            val date = startDate.plusDays(offset.toLong())
            val currentBest = earliest
            if (currentBest != null) {
                val dayStartEpochMs = date.atStartOfDay(zoneId).toInstant().toEpochMilli()
                if (dayStartEpochMs >= currentBest.effectiveEpochMs) {
                    val futureSpecialCanBeat = specialOverrides.any { ov ->
                        if (ov.targetDate < date) return@any false
                        val earliestPossibleMs = ov.adjustedTriggerEpochMs
                            ?: ov.targetDate.atStartOfDay(zoneId)
                                .plusMinutes(ov.delayMinutes.toLong())
                                .toInstant()
                                .toEpochMilli()
                        earliestPossibleMs < currentBest.effectiveEpochMs
                    }
                    if (!futureSpecialCanBeat) break
                }
            }

            val resolved = resolveForDate(
                date = date,
                templates = templates,
                overrides = overridesByDate[date].orEmpty(),
                zoneId = zoneId,
                prioritySettings = prioritySettings,
                includeDisabled = false,
                priorityProfilesById = priorityProfilesById
            )
            for (inst in resolved) {
                if (inst.item.isEnabled && !inst.isSkipped && !inst.isCompleted && inst.effectiveEpochMs > nowEpochMs) {
                    if (earliest == null || inst.effectiveEpochMs < earliest.effectiveEpochMs) {
                        earliest = inst
                    }
                }
            }
        }
        return earliest
    }

    fun buildMonthDotMap(
        month: YearMonth,
        templates: List<AlarmTemplate>,
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): Map<LocalDate, List<CalendarDayDot>> {
        val totalDays = month.lengthOfMonth()
        return buildMap(totalDays) {
            for (day in 1..totalDays) {
                val date = month.atDay(day)
                val activeOnDay = templatesActiveOn(date, templates)
                if (activeOnDay.isEmpty()) continue

                val enabledItems = activeOnDay
                    .asSequence()
                    .flatMap { it.items.asSequence() }
                    .filter { it.isEnabled }
                    .toList()

                if (enabledItems.isNotEmpty()) {
                    val dots = enabledItems
                        .asSequence()
                        .map { item ->
                            val linkedProfile = item.priorityProfileId?.let { priorityProfilesById[it] }
                            val effectiveTier = linkedProfile?.baseTier ?: item.priorityTier
                            val customAccent = linkedProfile?.takeIf { !it.isBuiltIn }?.accentColorArgb
                            Triple(effectiveTier.rank, linkedProfile?.id ?: effectiveTier.name, CalendarDayDot(
                                tier = effectiveTier,
                                profileAccentColorArgb = customAccent,
                                fallbackColorArgb = PriorityProfile.defaultAccentFor(effectiveTier)
                            ))
                        }
                        .distinctBy { it.second }
                        .sortedByDescending { it.first }
                        .take(3)
                        .map { it.third }
                        .toList()
                    put(date, dots)
                } else {
                    put(
                        date,
                        activeOnDay.take(3).map { tpl ->
                            CalendarDayDot(
                                tier = null,
                                profileAccentColorArgb = null,
                                fallbackColorArgb = tpl.accentColorArgb
                            )
                        }
                    )
                }
            }
        }
    }

    fun buildDelayOverrides(
        targetInstance: ResolvedAlarmInstance,
        allInstancesOnDate: List<ResolvedAlarmInstance>,
        existingOverrides: List<InstanceOverride>,
        addMinutes: Int,
        cascadeTemplate: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<InstanceOverride> {
        val targets = if (cascadeTemplate) {
            allInstancesOnDate.filter {
                it.template.id == targetInstance.template.id &&
                    it.item.isEnabled &&
                    !it.isSkipped &&
                    !it.isCompleted &&
                    it.effectiveEpochMs >= targetInstance.effectiveEpochMs
            }
        } else {
            listOf(targetInstance)
        }

        val existingByItem = existingOverrides
            .filter { it.targetDate == targetInstance.scheduledDate }
            .associateBy { it.templateItemId }

        return targets.map { inst ->
            val prev = existingByItem[inst.item.id]
            val newEpochMs = Instant.ofEpochMilli(inst.effectiveEpochMs)
                .plusSeconds(addMinutes.toLong() * 60L)
                .toEpochMilli()
            InstanceOverride(
                id = prev?.id ?: "${inst.item.id}_${inst.scheduledDate}",
                templateItemId = inst.item.id,
                targetDate = inst.scheduledDate,
                overrideType = OverrideType.DELAYED,
                adjustedTriggerEpochMs = newEpochMs,
                delayMinutes = inst.delayMinutes + addMinutes,
                snoozeCountUsed = prev?.snoozeCountUsed ?: 0
            )
        }
    }

    private fun matchTier(template: AlarmTemplate, date: LocalDate): Int? {
        if (date in template.specificDates) return 3

        return when (template.scheduleType) {
            ScheduleType.SPECIFIC_DATES -> null
            ScheduleType.MANUAL -> null
            ScheduleType.WEEKLY -> {
                if (date.dayOfWeek in template.daysOfWeek) 2 else null
            }
            ScheduleType.DAILY -> {
                val interval = template.intervalDays.coerceAtLeast(1)
                if (interval == 1) {
                    1
                } else {
                    val daysBetween = ChronoUnit.DAYS.between(template.anchorDate, date)
                    if (daysBetween >= 0 && daysBetween % interval == 0L) 1 else null
                }
            }
        }
    }
}
