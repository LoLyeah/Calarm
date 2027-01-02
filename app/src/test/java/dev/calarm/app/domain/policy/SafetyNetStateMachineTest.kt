package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SafetyNetStateMachineTest {

    private val date = LocalDate.of(2026, 12, 29)
    private val config = VeryHighEscalationConfig(
        safetyNetEnabled = true,
        safetyNetIntervalMinutes = 4,
        safetyNetMaxRetriggers = 2
    )

    @Test
    fun `full lifecycle from ringing to snoozed to retrigger to confirmed completed`() {
        val t0 = 1_000_000L
        val triggered = SafetyNetStateMachine.onMainTrigger(
            existing = null,
            instanceKey = "item1_$date",
            templateItemId = "item1",
            scheduledDate = date,
            nowEpochMs = t0,
            payloadSnapshotJson = """{"title":"Meds"}"""
        )
        assertEquals(SafetyNetPhase.RINGING, triggered.nextState.phase)
        assertEquals(0, triggered.nextState.attemptCount)

        val snoozed = SafetyNetStateMachine.onSnooze(
            state = triggered.nextState,
            config = config,
            requestedSnoozeMinutes = 5,
            nowEpochMs = t0 + 10_000L
        )
        assertEquals(SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION, snoozed.nextState.phase)
        assertEquals(t0 + 10_000L + 5 * 60_000L, snoozed.nextState.nextRetriggerEpochMs)
        assertTrue(snoozed.commands.any { it is SafetyNetCommand.ScheduleRetrigger })
        assertTrue(snoozed.commands.any { it is SafetyNetCommand.UpdateLiveIslandPending })
        assertTrue(snoozed.commands.any { it is SafetyNetCommand.StopRingingService })

        val retriggered = SafetyNetStateMachine.onRetriggerFired(
            state = snoozed.nextState,
            config = config,
            nowEpochMs = snoozed.nextState.nextRetriggerEpochMs!!
        )
        assertEquals(SafetyNetPhase.RETRIGGERING, retriggered.nextState.phase)
        assertEquals(1, retriggered.nextState.attemptCount)
        val expectedWatchdogMs = snoozed.nextState.nextRetriggerEpochMs +
            (config.ringCycleTimeoutMinutes + config.safetyNetIntervalMinutes) * 60_000L
        assertEquals(expectedWatchdogMs, retriggered.nextState.nextRetriggerEpochMs)
        assertTrue(retriggered.commands.any { it is SafetyNetCommand.ScheduleRetrigger })

        val failedGate = SafetyNetStateMachine.onGateAttemptFailed(retriggered.nextState)
        assertEquals(SafetyNetPhase.RETRIGGERING, failedGate.nextState.phase)
        assertTrue(failedGate.commands.isEmpty())

        val confirmed = SafetyNetStateMachine.onGatePassedConfirmed(
            state = failedGate.nextState,
            confirmationAction = SafetyNetStateMachine.ACTION_COMPLETED,
            nowEpochMs = t0 + 350_000L
        )
        assertEquals(SafetyNetPhase.CONFIRMED_COMPLETED, confirmed.nextState.phase)
        assertEquals(SafetyNetStateMachine.ACTION_COMPLETED, confirmed.nextState.confirmationAction)
        assertNotNull(confirmed.nextState.acknowledgedAtEpochMs)
        assertNull(confirmed.nextState.nextRetriggerEpochMs)
        assertTrue(confirmed.commands.any { it is SafetyNetCommand.CancelRetrigger })
        assertTrue(confirmed.commands.any { it is SafetyNetCommand.StopRingingService })
    }

    @Test
    fun `unaddressed ring timeouts retrigger until max attempts then transition to exhausted`() {
        val t0 = 5_000_000L
        var state = SafetyNetStateMachine.onMainTrigger(
            existing = null,
            instanceKey = "crit_$date",
            templateItemId = "crit",
            scheduledDate = date,
            nowEpochMs = t0,
            payloadSnapshotJson = "{}"
        ).nextState

        val timeout1 = SafetyNetStateMachine.onRingCycleTimeout(state, config, t0 + 300_000L)
        assertEquals(SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED, timeout1.nextState.phase)
        assertEquals(t0 + 300_000L + 4 * 60_000L, timeout1.nextState.nextRetriggerEpochMs)

        state = SafetyNetStateMachine.onRetriggerFired(timeout1.nextState, config, t0 + 540_000L).nextState
        assertEquals(SafetyNetPhase.RETRIGGERING, state.phase)
        assertEquals(1, state.attemptCount)

        val timeout2 = SafetyNetStateMachine.onRingCycleTimeout(state, config, t0 + 840_000L)
        assertEquals(SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED, timeout2.nextState.phase)

        state = SafetyNetStateMachine.onRetriggerFired(timeout2.nextState, config, t0 + 1_080_000L).nextState
        assertEquals(2, state.attemptCount)

        val timeout3 = SafetyNetStateMachine.onRingCycleTimeout(state, config, t0 + 1_380_000L)
        assertEquals(SafetyNetPhase.EXHAUSTED, timeout3.nextState.phase)
        assertTrue(timeout3.commands.any { it is SafetyNetCommand.PostExhaustedMissedAlert })
    }

    @Test
    fun `unlimited retriggers when maxRetriggers is zero never exhaust`() {
        val unlimitedConfig = config.copy(safetyNetMaxRetriggers = 0)
        var state = SafetyNetStateMachine.onMainTrigger(
            existing = null,
            instanceKey = "inf_$date",
            templateItemId = "inf",
            scheduledDate = date,
            nowEpochMs = 1_000L,
            payloadSnapshotJson = "{}"
        ).nextState

        for (i in 1..10) {
            val armed = SafetyNetStateMachine.onRingCycleTimeout(state, unlimitedConfig, 1_000L + i * 600_000L)
            assertEquals(SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED, armed.nextState.phase)
            state = SafetyNetStateMachine.onRetriggerFired(armed.nextState, unlimitedConfig, 1_000L + i * 600_000L + 240_000L).nextState
            assertEquals(SafetyNetPhase.RETRIGGERING, state.phase)
            assertEquals(i, state.attemptCount)
        }
    }

    @Test
    fun `main trigger arms watchdog retrigger and async main trigger does not overwrite newer snooze or confirm`() {
        val t0 = 2_000_000L
        val key = "watchdog_$date"
        val main = SafetyNetStateMachine.onMainTrigger(
            existing = null,
            instanceKey = key,
            templateItemId = "watchdog",
            scheduledDate = date,
            nowEpochMs = t0,
            payloadSnapshotJson = """{"title":"Critical"}""",
            config = config
        )
        val expectedWatchdog = t0 + (config.ringCycleTimeoutMinutes + config.safetyNetIntervalMinutes) * 60_000L
        assertEquals(SafetyNetPhase.RINGING, main.nextState.phase)
        assertEquals(expectedWatchdog, main.nextState.nextRetriggerEpochMs)
        assertTrue(main.commands.any { it is SafetyNetCommand.ScheduleRetrigger })

        val snoozed = SafetyNetStateMachine.onSnooze(
            state = main.nextState,
            config = config,
            requestedSnoozeMinutes = 5,
            nowEpochMs = t0 + 1_000L
        ).nextState
        val staleAfterSnooze = SafetyNetStateMachine.onMainTrigger(
            existing = snoozed,
            instanceKey = key,
            templateItemId = "watchdog",
            scheduledDate = date,
            nowEpochMs = t0,
            payloadSnapshotJson = """{"title":"Critical"}""",
            config = config
        )
        assertEquals(SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION, staleAfterSnooze.nextState.phase)
        assertEquals(snoozed.nextRetriggerEpochMs, staleAfterSnooze.nextState.nextRetriggerEpochMs)
        assertTrue(staleAfterSnooze.commands.isEmpty())

        val confirmed = SafetyNetStateMachine.onGatePassedConfirmed(
            state = snoozed,
            confirmationAction = SafetyNetStateMachine.ACTION_IM_ON_IT,
            nowEpochMs = t0 + 2_000L
        ).nextState
        val staleAfterConfirm = SafetyNetStateMachine.onMainTrigger(
            existing = confirmed,
            instanceKey = key,
            templateItemId = "watchdog",
            scheduledDate = date,
            nowEpochMs = t0,
            payloadSnapshotJson = """{"title":"Critical"}""",
            config = config
        )
        assertEquals(SafetyNetPhase.CONFIRMED_COMPLETED, staleAfterConfirm.nextState.phase)
        assertTrue(staleAfterConfirm.commands.isEmpty())

        val laterTrigger = SafetyNetStateMachine.onMainTrigger(
            existing = confirmed,
            instanceKey = key,
            templateItemId = "watchdog",
            scheduledDate = date,
            nowEpochMs = t0 + 60_000L,
            payloadSnapshotJson = """{"title":"Critical"}""",
            config = config
        )
        assertEquals(SafetyNetPhase.RINGING, laterTrigger.nextState.phase)
    }

    @Test
    fun `priority arbitration strictly preempts higher tier only and queues equal or lower tier`() {
        assertTrue(SafetyNetStateMachine.shouldPreemptActiveAlert(null, PriorityTier.MEDIUM))
        assertFalse(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.VERY_HIGH, PriorityTier.HIGH))
        assertFalse(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.VERY_HIGH, PriorityTier.MEDIUM))
        assertFalse(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.HIGH, PriorityTier.MEDIUM))
        assertFalse(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.HIGH, PriorityTier.HIGH))
        assertFalse(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.VERY_HIGH, PriorityTier.VERY_HIGH))
        assertTrue(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.HIGH, PriorityTier.VERY_HIGH))
        assertTrue(SafetyNetStateMachine.shouldPreemptActiveAlert(PriorityTier.MEDIUM, PriorityTier.HIGH))
    }

    @Test
    fun `direct boot timeout fallback plans safety net retrigger without Room access`() {
        val t0 = 10_000_000L
        val plan = SafetyNetStateMachine.planDirectBootTimeoutRetrigger(
            tier = PriorityTier.VERY_HIGH,
            config = config,
            currentAttempt = 0,
            nowEpochMs = t0
        )
        assertNotNull(plan)
        assertEquals(1, plan!!.nextAttempt)
        assertEquals(t0 + 4 * 60_000L, plan.retriggerEpochMs)

        val exhausted = SafetyNetStateMachine.planDirectBootTimeoutRetrigger(
            tier = PriorityTier.VERY_HIGH,
            config = config,
            currentAttempt = 2,
            nowEpochMs = t0
        )
        assertNull(exhausted)

        val nonCritical = SafetyNetStateMachine.planDirectBootTimeoutRetrigger(
            tier = PriorityTier.HIGH,
            config = config,
            currentAttempt = 0,
            nowEpochMs = t0
        )
        assertNull(nonCritical)
    }
}
