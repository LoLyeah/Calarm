package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import java.time.LocalDate

sealed interface SafetyNetCommand {
    data class ScheduleRetrigger(
        val instanceKey: String,
        val triggerEpochMs: Long,
        val attemptCount: Int
    ) : SafetyNetCommand

    data class CancelRetrigger(val instanceKey: String) : SafetyNetCommand

    data class UpdateLiveIslandPending(
        val instanceKey: String,
        val nextRetriggerEpochMs: Long,
        val attemptCount: Int
    ) : SafetyNetCommand

    data class ClearLiveIsland(val instanceKey: String) : SafetyNetCommand

    data class PostExhaustedMissedAlert(
        val instanceKey: String,
        val attemptCount: Int
    ) : SafetyNetCommand

    data object StopRingingService : SafetyNetCommand
}

data class SafetyNetTransition(
    val nextState: SafetyNetState,
    val commands: List<SafetyNetCommand>
)

object SafetyNetStateMachine {

    const val ACTION_IM_ON_IT = "IM_ON_IT"
    const val ACTION_COMPLETED = "COMPLETED"

    fun shouldPreemptActiveAlert(
        activeTier: PriorityTier?,
        incomingTier: PriorityTier
    ): Boolean {
        if (activeTier == null) return true
        return incomingTier.rank > activeTier.rank
    }

    data class DirectBootRetriggerPlan(
        val nextAttempt: Int,
        val retriggerEpochMs: Long
    )

    fun planDirectBootTimeoutRetrigger(
        tier: PriorityTier,
        config: VeryHighEscalationConfig?,
        currentAttempt: Int,
        nowEpochMs: Long
    ): DirectBootRetriggerPlan? {
        if (tier != PriorityTier.VERY_HIGH || config == null) return null
        val sanitized = EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(config)
        if (!sanitized.safetyNetEnabled) return null
        if (sanitized.safetyNetMaxRetriggers > 0 && currentAttempt >= sanitized.safetyNetMaxRetriggers) {
            return null
        }
        return DirectBootRetriggerPlan(
            nextAttempt = currentAttempt + 1,
            retriggerEpochMs = nowEpochMs + sanitized.safetyNetIntervalMinutes * 60_000L
        )
    }

    fun onMainTrigger(
        existing: SafetyNetState?,
        instanceKey: String,
        templateItemId: String,
        scheduledDate: LocalDate,
        nowEpochMs: Long,
        payloadSnapshotJson: String,
        config: VeryHighEscalationConfig? = null
    ): SafetyNetTransition {
        if (existing != null && existing.instanceKey == instanceKey) {
            val isNewerSnooze = existing.phase == SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION &&
                (existing.lastTriggeredEpochMs >= nowEpochMs ||
                    (existing.nextRetriggerEpochMs != null && existing.nextRetriggerEpochMs > nowEpochMs))
            val isNewerConfirm = existing.phase == SafetyNetPhase.CONFIRMED_COMPLETED &&
                maxOf(existing.acknowledgedAtEpochMs ?: 0L, existing.lastTriggeredEpochMs) >= nowEpochMs
            if (isNewerSnooze || isNewerConfirm) {
                return SafetyNetTransition(nextState = existing, commands = emptyList())
            }
        }

        val sanitized = config?.let { EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(it) }
        val attemptCount = existing?.attemptCount ?: 0
        val watchdogEpochMs = if (sanitized != null && sanitized.safetyNetEnabled) {
            nowEpochMs + (sanitized.ringCycleTimeoutMinutes + sanitized.safetyNetIntervalMinutes) * 60_000L
        } else {
            null
        }

        val next = SafetyNetState(
            instanceKey = instanceKey,
            templateItemId = templateItemId,
            scheduledDate = scheduledDate,
            phase = SafetyNetPhase.RINGING,
            attemptCount = attemptCount,
            nextRetriggerEpochMs = watchdogEpochMs,
            lastTriggeredEpochMs = nowEpochMs,
            acknowledgedAtEpochMs = null,
            confirmationAction = null,
            payloadSnapshotJson = payloadSnapshotJson.ifBlank { existing?.payloadSnapshotJson.orEmpty() }
        )
        val commands = if (watchdogEpochMs != null) {
            listOf(SafetyNetCommand.ScheduleRetrigger(instanceKey, watchdogEpochMs, attemptCount))
        } else {
            listOf(SafetyNetCommand.CancelRetrigger(instanceKey))
        }
        return SafetyNetTransition(
            nextState = next,
            commands = commands
        )
    }

    fun onSnooze(
        state: SafetyNetState,
        config: VeryHighEscalationConfig,
        requestedSnoozeMinutes: Int,
        nowEpochMs: Long
    ): SafetyNetTransition {
        val sanitized = EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(config)
        if (!sanitized.safetyNetEnabled) {
            return SafetyNetTransition(
                nextState = state.copy(
                    phase = SafetyNetPhase.IDLE,
                    nextRetriggerEpochMs = null
                ),
                commands = listOf(
                    SafetyNetCommand.CancelRetrigger(state.instanceKey),
                    SafetyNetCommand.ClearLiveIsland(state.instanceKey),
                    SafetyNetCommand.StopRingingService
                )
            )
        }

        if (sanitized.safetyNetMaxRetriggers > 0 && state.attemptCount >= sanitized.safetyNetMaxRetriggers) {
            return SafetyNetTransition(
                nextState = state.copy(
                    phase = SafetyNetPhase.EXHAUSTED,
                    nextRetriggerEpochMs = null
                ),
                commands = listOf(
                    SafetyNetCommand.CancelRetrigger(state.instanceKey),
                    SafetyNetCommand.ClearLiveIsland(state.instanceKey),
                    SafetyNetCommand.PostExhaustedMissedAlert(state.instanceKey, state.attemptCount),
                    SafetyNetCommand.StopRingingService
                )
            )
        }

        val delayMin = if (requestedSnoozeMinutes > 0) {
            requestedSnoozeMinutes.coerceIn(1, 60)
        } else {
            sanitized.safetyNetIntervalMinutes
        }
        val nextTriggerMs = nowEpochMs + delayMin * 60_000L
        val next = state.copy(
            phase = SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION,
            nextRetriggerEpochMs = nextTriggerMs,
            lastTriggeredEpochMs = maxOf(state.lastTriggeredEpochMs, nowEpochMs)
        )
        return SafetyNetTransition(
            nextState = next,
            commands = listOf(
                SafetyNetCommand.ScheduleRetrigger(state.instanceKey, nextTriggerMs, state.attemptCount),
                SafetyNetCommand.UpdateLiveIslandPending(state.instanceKey, nextTriggerMs, state.attemptCount),
                SafetyNetCommand.StopRingingService
            )
        )
    }

    fun onRingCycleTimeout(
        state: SafetyNetState,
        config: VeryHighEscalationConfig,
        nowEpochMs: Long
    ): SafetyNetTransition {
        val sanitized = EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(config)
        if (!sanitized.safetyNetEnabled) {
            return SafetyNetTransition(
                nextState = state.copy(
                    phase = SafetyNetPhase.EXHAUSTED,
                    nextRetriggerEpochMs = null
                ),
                commands = listOf(
                    SafetyNetCommand.CancelRetrigger(state.instanceKey),
                    SafetyNetCommand.ClearLiveIsland(state.instanceKey),
                    SafetyNetCommand.StopRingingService
                )
            )
        }

        if (sanitized.safetyNetMaxRetriggers > 0 && state.attemptCount >= sanitized.safetyNetMaxRetriggers) {
            return SafetyNetTransition(
                nextState = state.copy(
                    phase = SafetyNetPhase.EXHAUSTED,
                    nextRetriggerEpochMs = null
                ),
                commands = listOf(
                    SafetyNetCommand.CancelRetrigger(state.instanceKey),
                    SafetyNetCommand.ClearLiveIsland(state.instanceKey),
                    SafetyNetCommand.PostExhaustedMissedAlert(state.instanceKey, state.attemptCount),
                    SafetyNetCommand.StopRingingService
                )
            )
        }

        val nextTriggerMs = nowEpochMs + sanitized.safetyNetIntervalMinutes * 60_000L
        val next = state.copy(
            phase = SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED,
            nextRetriggerEpochMs = nextTriggerMs
        )
        return SafetyNetTransition(
            nextState = next,
            commands = listOf(
                SafetyNetCommand.ScheduleRetrigger(state.instanceKey, nextTriggerMs, state.attemptCount),
                SafetyNetCommand.UpdateLiveIslandPending(state.instanceKey, nextTriggerMs, state.attemptCount),
                SafetyNetCommand.StopRingingService
            )
        )
    }

    fun onRetriggerFired(
        state: SafetyNetState,
        config: VeryHighEscalationConfig,
        nowEpochMs: Long
    ): SafetyNetTransition {
        if (state.phase == SafetyNetPhase.CONFIRMED_COMPLETED || state.phase == SafetyNetPhase.EXHAUSTED) {
            return SafetyNetTransition(
                nextState = state.copy(nextRetriggerEpochMs = null),
                commands = listOf(SafetyNetCommand.CancelRetrigger(state.instanceKey))
            )
        }

        val sanitized = EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(config)
        val nextAttempt = state.attemptCount + 1
        if (sanitized.safetyNetMaxRetriggers > 0 && nextAttempt > sanitized.safetyNetMaxRetriggers) {
            return SafetyNetTransition(
                nextState = state.copy(
                    phase = SafetyNetPhase.EXHAUSTED,
                    nextRetriggerEpochMs = null
                ),
                commands = listOf(
                    SafetyNetCommand.CancelRetrigger(state.instanceKey),
                    SafetyNetCommand.ClearLiveIsland(state.instanceKey),
                    SafetyNetCommand.PostExhaustedMissedAlert(state.instanceKey, state.attemptCount)
                )
            )
        }

        val watchdogEpochMs = if (sanitized.safetyNetEnabled) {
            nowEpochMs + (sanitized.ringCycleTimeoutMinutes + sanitized.safetyNetIntervalMinutes) * 60_000L
        } else {
            null
        }
        val next = state.copy(
            phase = SafetyNetPhase.RETRIGGERING,
            attemptCount = nextAttempt,
            nextRetriggerEpochMs = watchdogEpochMs,
            lastTriggeredEpochMs = nowEpochMs
        )
        val commands = buildList {
            add(SafetyNetCommand.ClearLiveIsland(state.instanceKey))
            if (watchdogEpochMs != null) {
                add(SafetyNetCommand.ScheduleRetrigger(state.instanceKey, watchdogEpochMs, nextAttempt))
            }
        }
        return SafetyNetTransition(
            nextState = next,
            commands = commands
        )
    }

    fun onGateAttemptFailed(state: SafetyNetState): SafetyNetTransition =
        SafetyNetTransition(nextState = state, commands = emptyList())

    fun onGatePassedConfirmed(
        state: SafetyNetState,
        confirmationAction: String = ACTION_IM_ON_IT,
        nowEpochMs: Long
    ): SafetyNetTransition {
        val normalizedAction = confirmationAction.trim().uppercase().ifBlank { ACTION_IM_ON_IT }
        val next = state.copy(
            phase = SafetyNetPhase.CONFIRMED_COMPLETED,
            nextRetriggerEpochMs = null,
            acknowledgedAtEpochMs = nowEpochMs,
            confirmationAction = normalizedAction
        )
        return SafetyNetTransition(
            nextState = next,
            commands = listOf(
                SafetyNetCommand.CancelRetrigger(state.instanceKey),
                SafetyNetCommand.ClearLiveIsland(state.instanceKey),
                SafetyNetCommand.StopRingingService
            )
        )
    }

    fun onCancel(state: SafetyNetState): SafetyNetTransition =
        SafetyNetTransition(
            nextState = state.copy(
                phase = SafetyNetPhase.IDLE,
                nextRetriggerEpochMs = null
            ),
            commands = listOf(
                SafetyNetCommand.CancelRetrigger(state.instanceKey),
                SafetyNetCommand.ClearLiveIsland(state.instanceKey)
            )
        )
}
