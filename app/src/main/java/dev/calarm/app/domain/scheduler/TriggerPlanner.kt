package dev.calarm.app.domain.scheduler

import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.TriggerKind
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

object TriggerActions {
    const val ACTION_ALARM_TRIGGER = "dev.calarm.app.action.ALARM_TRIGGER"
    const val ACTION_PRE_NOTIFY = "dev.calarm.app.action.PRE_NOTIFY"
    const val ACTION_LIVE_COUNTDOWN_START = "dev.calarm.app.action.LIVE_COUNTDOWN_START"
    const val ACTION_SAFETY_NET_RETRIGGER = "dev.calarm.app.action.SAFETY_NET_RETRIGGER"
    const val ACTION_HORIZON_REFILL = "dev.calarm.app.action.HORIZON_REFILL"
}

data class PlannedTrigger(
    val triggerId: String,
    val requestCode: Int,
    val instanceKey: String,
    val kind: TriggerKind,
    val slotIndex: Int,
    val triggerEpochMs: Long,
    val priorityTier: PriorityTier,
    val action: String,
    val useAlarmClock: Boolean,
    val preReminderLeadMinutes: Int = 0,
    val safetyNetAttempt: Int = 0,
    val instance: ResolvedAlarmInstance? = null,
    val safetyNetState: SafetyNetState? = null,
    val contentHash: Int = 0
)

data class ExistingTriggerRecord(
    val triggerId: String,
    val requestCode: Int,
    val instanceKey: String,
    val triggerKind: TriggerKind,
    val slotIndex: Int,
    val triggerEpochMs: Long,
    val priorityTier: PriorityTier,
    val action: String,
    val contentHash: Int? = null
)

data class TriggerSyncDiff(
    val toCancel: List<ExistingTriggerRecord>,
    val toSchedule: List<PlannedTrigger>,
    val unchanged: List<ExistingTriggerRecord>
)

object TriggerPlanner {

    const val HORIZON_HOURS = 72L
    const val MAX_TRIGGER_SLOTS = 150
    const val HORIZON_REFILL_REQUEST_CODE = 0x70000001
    const val HORIZON_REFILL_TRIGGER_ID = "__system__|HORIZON_REFILL|0"
    const val MIN_PRE_REMINDER_LEAD_GUARD_MS = 10_000L
    const val MIN_REFILL_DELAY_MS = 5 * 60_000L
    const val REFILL_INTERVAL_MS = 24 * 3_600_000L
    const val CAP_REFILL_LEAD_MS = 2 * 3_600_000L

    private const val FNV_OFFSET_BASIS = 0x811c9dc5.toInt()
    private const val FNV_PRIME = 0x01000193

    fun triggerIdFor(instanceKey: String, kind: TriggerKind, slotIndex: Int = 0): String =
        "$instanceKey|${kind.name}|$slotIndex"

    fun fnv1a32(input: String): Int {
        var hash = FNV_OFFSET_BASIS
        for (byte in input.toByteArray(Charsets.UTF_8)) {
            hash = hash xor (byte.toInt() and 0xFF)
            hash *= FNV_PRIME
        }
        return hash
    }

    fun allocateRequestCode(triggerId: String, usedCodes: MutableSet<Int>): Int {
        var code = fnv1a32(triggerId) and 0x6FFFFFFF
        if (code < 1000) code += 1000
        while (code in usedCodes) {
            code = (code + 1) and 0x6FFFFFFF
            if (code < 1000) code = 1000
        }
        usedCodes += code
        return code
    }

    private data class CandidateTrigger(
        val triggerId: String,
        val instanceKey: String,
        val kind: TriggerKind,
        val slotIndex: Int,
        val triggerEpochMs: Long,
        val priorityTier: PriorityTier,
        val action: String,
        val useAlarmClock: Boolean,
        val preReminderLeadMinutes: Int = 0,
        val safetyNetAttempt: Int = 0,
        val instance: ResolvedAlarmInstance? = null,
        val safetyNetState: SafetyNetState? = null
    )

    fun plan(
        nowEpochMs: Long,
        zoneId: ZoneId,
        upcomingInstances: List<ResolvedAlarmInstance>,
        activeSafetyNets: List<SafetyNetState>,
        existingTriggers: List<ExistingTriggerRecord> = emptyList(),
        maxSlots: Int = MAX_TRIGGER_SLOTS,
        horizonHours: Long = HORIZON_HOURS,
        liveIslandWindow: LiveIslandWindow = LiveIslandWindow.OFF
    ): List<PlannedTrigger> {
        val safeMaxSlots = maxSlots.coerceAtLeast(2)
        val horizonEndMs = nowEpochMs + horizonHours.coerceAtLeast(1L) * 3_600_000L

        val safetyNetCandidates = activeSafetyNets
            .asSequence()
            .filter { it.isActiveIncident && it.nextRetriggerEpochMs != null }
            .map { state ->
                val triggerMs = state.nextRetriggerEpochMs!!.coerceAtLeast(nowEpochMs + 1_000L)
                CandidateTrigger(
                    triggerId = triggerIdFor(state.instanceKey, TriggerKind.SAFETY_NET_RETRIGGER, 0),
                    instanceKey = state.instanceKey,
                    kind = TriggerKind.SAFETY_NET_RETRIGGER,
                    slotIndex = 0,
                    triggerEpochMs = triggerMs,
                    priorityTier = PriorityTier.VERY_HIGH,
                    action = TriggerActions.ACTION_SAFETY_NET_RETRIGGER,
                    useAlarmClock = true,
                    safetyNetAttempt = state.attemptCount,
                    safetyNetState = state
                )
            }
            .sortedBy { it.triggerEpochMs }
            .toList()

        val instanceCandidates = mutableListOf<CandidateTrigger>()
        for (instance in upcomingInstances) {
            if (instance.isSkipped || instance.isCompleted) continue
            if (instance.effectiveEpochMs <= nowEpochMs || instance.effectiveEpochMs > horizonEndMs) continue

            val policy = instance.effectivePolicy
            val tier = policy.tier

            instanceCandidates += CandidateTrigger(
                triggerId = triggerIdFor(instance.instanceKey, TriggerKind.MAIN, 0),
                instanceKey = instance.instanceKey,
                kind = TriggerKind.MAIN,
                slotIndex = 0,
                triggerEpochMs = instance.effectiveEpochMs,
                priorityTier = tier,
                action = TriggerActions.ACTION_ALARM_TRIGGER,
                useAlarmClock = tier != PriorityTier.LOW,
                instance = instance
            )

            if (!instance.isSnoozed) {
                policy.preReminders.leadMinutes.forEachIndexed { idx, leadMin ->
                    val preTriggerMs = instance.effectiveEpochMs - leadMin * 60_000L
                    if (preTriggerMs > nowEpochMs + MIN_PRE_REMINDER_LEAD_GUARD_MS && preTriggerMs <= horizonEndMs) {
                        instanceCandidates += CandidateTrigger(
                            triggerId = triggerIdFor(instance.instanceKey, TriggerKind.PRE_REMINDER, idx),
                            instanceKey = instance.instanceKey,
                            kind = TriggerKind.PRE_REMINDER,
                            slotIndex = idx,
                            triggerEpochMs = preTriggerMs,
                            priorityTier = tier,
                            action = TriggerActions.ACTION_PRE_NOTIFY,
                            useAlarmClock = false,
                            preReminderLeadMinutes = leadMin,
                            instance = instance
                        )
                    }
                }

                val priorityLeadMin = if (policy.preReminders.enableLiveCountdown) {
                    policy.preReminders.liveCountdownLeadMinutes.coerceAtLeast(1)
                } else {
                    null
                }
                val windowLeadMin = when (liveIslandWindow) {
                    LiveIslandWindow.OFF, LiveIslandWindow.ALWAYS_NEXT -> null
                    LiveIslandWindow.WITHIN_5_MINUTES -> 5
                    LiveIslandWindow.PRE_RING_AND_SNOOZE ->
                        (policy.preReminders.leadMinutes.maxOrNull() ?: 15).coerceAtLeast(15)
                    LiveIslandWindow.WITHIN_2_HOURS -> 120
                }
                val effectiveLiveLeadMin = listOfNotNull(priorityLeadMin, windowLeadMin).maxOrNull()
                if (effectiveLiveLeadMin != null) {
                    val liveTriggerMs = instance.effectiveEpochMs - effectiveLiveLeadMin * 60_000L
                    if (liveTriggerMs > nowEpochMs + MIN_PRE_REMINDER_LEAD_GUARD_MS && liveTriggerMs <= horizonEndMs) {
                        instanceCandidates += CandidateTrigger(
                            triggerId = triggerIdFor(instance.instanceKey, TriggerKind.LIVE_COUNTDOWN_START, 0),
                            instanceKey = instance.instanceKey,
                            kind = TriggerKind.LIVE_COUNTDOWN_START,
                            slotIndex = 0,
                            triggerEpochMs = liveTriggerMs,
                            priorityTier = tier,
                            action = TriggerActions.ACTION_LIVE_COUNTDOWN_START,
                            useAlarmClock = false,
                            preReminderLeadMinutes = effectiveLiveLeadMin,
                            instance = instance
                        )
                    }
                }
            }
        }

        val sortedInstanceCandidates = instanceCandidates.sortedWith(
            compareBy<CandidateTrigger> { it.triggerEpochMs }
                .thenBy { kindTieOrder(it.kind) }
                .thenByDescending { it.priorityTier.rank }
                .thenBy { it.triggerId }
        )

        val workSlotBudget = safeMaxSlots - 1
        val keptSafetyNets = safetyNetCandidates.take(workSlotBudget)
        val remainingBudget = (workSlotBudget - keptSafetyNets.size).coerceAtLeast(0)
        val keptInstanceTriggers = sortedInstanceCandidates.take(remainingBudget)
        val wasTruncated = sortedInstanceCandidates.size > remainingBudget

        val existingCodesById = existingTriggers.associate { it.triggerId to it.requestCode }
        val usedCodes = mutableSetOf(HORIZON_REFILL_REQUEST_CODE)

        val combinedCandidates = (keptSafetyNets + keptInstanceTriggers)
            .distinctBy { it.triggerId }

        val reservedCodesById = mutableMapOf<String, Int>()
        for (candidate in combinedCandidates) {
            val preferred = existingCodesById[candidate.triggerId]
            if (preferred != null && preferred !in usedCodes && preferred >= 1000 && preferred < 0x70000000) {
                usedCodes += preferred
                reservedCodesById[candidate.triggerId] = preferred
            }
        }

        val planned = combinedCandidates.map { candidate ->
            val code = reservedCodesById[candidate.triggerId]
                ?: allocateRequestCode(candidate.triggerId, usedCodes)
            PlannedTrigger(
                triggerId = candidate.triggerId,
                requestCode = code,
                instanceKey = candidate.instanceKey,
                kind = candidate.kind,
                slotIndex = candidate.slotIndex,
                triggerEpochMs = candidate.triggerEpochMs,
                priorityTier = candidate.priorityTier,
                action = candidate.action,
                useAlarmClock = candidate.useAlarmClock,
                preReminderLeadMinutes = candidate.preReminderLeadMinutes,
                safetyNetAttempt = candidate.safetyNetAttempt,
                instance = candidate.instance,
                safetyNetState = candidate.safetyNetState,
                contentHash = computeContentHash(candidate)
            )
        }.toMutableList()

        val refillEpochMs = computeRefillEpochMs(
            nowEpochMs = nowEpochMs,
            zoneId = zoneId,
            lastPlannedTriggerMs = planned.maxOfOrNull { it.triggerEpochMs },
            wasTruncated = wasTruncated
        )
        planned += PlannedTrigger(
            triggerId = HORIZON_REFILL_TRIGGER_ID,
            requestCode = HORIZON_REFILL_REQUEST_CODE,
            instanceKey = "__system__",
            kind = TriggerKind.HORIZON_REFILL,
            slotIndex = 0,
            triggerEpochMs = refillEpochMs,
            priorityTier = PriorityTier.LOW,
            action = TriggerActions.ACTION_HORIZON_REFILL,
            useAlarmClock = false
        )

        return planned.sortedBy { it.triggerEpochMs }
    }

    fun diff(
        existing: List<ExistingTriggerRecord>,
        planned: List<PlannedTrigger>,
        forceReRegisterAll: Boolean = false
    ): TriggerSyncDiff {
        val existingById = existing.associateBy { it.triggerId }
        val plannedById = planned.associateBy { it.triggerId }

        if (forceReRegisterAll) {
            val toCancel = existing.filter { old ->
                val desired = plannedById[old.triggerId]
                desired == null || old.requestCode != desired.requestCode || old.action != desired.action
            }
            return TriggerSyncDiff(
                toCancel = toCancel,
                toSchedule = planned,
                unchanged = emptyList()
            )
        }

        val toCancel = mutableListOf<ExistingTriggerRecord>()
        val toSchedule = mutableListOf<PlannedTrigger>()
        val unchanged = mutableListOf<ExistingTriggerRecord>()

        for (old in existing) {
            val desired = plannedById[old.triggerId]
            if (desired == null) {
                toCancel += old
            } else if (
                old.requestCode == desired.requestCode &&
                old.triggerEpochMs == desired.triggerEpochMs &&
                old.action == desired.action &&
                old.priorityTier == desired.priorityTier &&
                (old.contentHash == null || old.contentHash == desired.contentHash)
            ) {
                unchanged += old
            } else {
                toCancel += old
                toSchedule += desired
            }
        }

        for (desired in planned) {
            if (desired.triggerId !in existingById) {
                toSchedule += desired
            }
        }

        return TriggerSyncDiff(
            toCancel = toCancel,
            toSchedule = toSchedule,
            unchanged = unchanged
        )
    }

    private fun computeContentHash(candidate: CandidateTrigger): Int {
        val signature = buildString {
            append(candidate.kind.name).append('|')
            append(candidate.action).append('|')
            append(candidate.priorityTier.name).append('|')
            append(candidate.useAlarmClock).append('|')
            append(candidate.preReminderLeadMinutes).append('|')
            append(candidate.safetyNetAttempt).append('|')
            candidate.instance?.let { inst ->
                append(inst.template.id).append('|')
                append(inst.template.name).append('|')
                append(inst.template.accentColorArgb).append('|')
                append(inst.item.title).append('|')
                append(inst.item.note).append('|')
                append(inst.item.ringtoneUri.orEmpty()).append('|')
                append(inst.snoozeCountUsed).append('|')
                append(inst.effectivePolicy.toString())
            }
            candidate.safetyNetState?.let { sn ->
                append(sn.payloadSnapshotJson)
            }
        }
        return fnv1a32(signature)
    }

    private fun computeRefillEpochMs(
        nowEpochMs: Long,
        zoneId: ZoneId,
        lastPlannedTriggerMs: Long?,
        wasTruncated: Boolean
    ): Long {
        val twentyFourHours = nowEpochMs + REFILL_INTERVAL_MS

        val nowZdt = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId)
        val todayRefill = nowZdt.toLocalDate().atTime(LocalTime.of(3, 30)).atZone(zoneId)
        val nextPostDstRefill = if (todayRefill.toInstant().toEpochMilli() > nowEpochMs + 3_600_000L) {
            todayRefill.toInstant().toEpochMilli()
        } else {
            nowZdt.toLocalDate().plusDays(1).atTime(LocalTime.of(3, 30)).atZone(zoneId)
                .toInstant().toEpochMilli()
        }

        var earliest = minOf(twentyFourHours, nextPostDstRefill)
        if (wasTruncated && lastPlannedTriggerMs != null) {
            val beforeCapEdge = (lastPlannedTriggerMs - CAP_REFILL_LEAD_MS)
                .coerceAtLeast(nowEpochMs + MIN_REFILL_DELAY_MS)
            earliest = minOf(earliest, beforeCapEdge)
        }
        return earliest.coerceAtLeast(nowEpochMs + MIN_REFILL_DELAY_MS)
    }

    private fun kindTieOrder(kind: TriggerKind): Int = when (kind) {
        TriggerKind.SAFETY_NET_RETRIGGER -> 0
        TriggerKind.MAIN -> 1
        TriggerKind.PRE_REMINDER -> 2
        TriggerKind.LIVE_COUNTDOWN_START -> 3
        TriggerKind.HORIZON_REFILL -> 4
    }
}
