package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.PriorityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertQueueArbiterTest {

    @Test
    fun `two simultaneous HIGH alarms ring first queue second and auto-promote on dismiss`() {
        val arbiter = ActiveAlertArbiter<String>()

        val d1 = arbiter.onIncoming("h1_2027-01-02", PriorityTier.HIGH, 1_000L, "Alarm 1")
        assertTrue(d1 is AlertArbiterDecision.StartActive)
        assertEquals("h1_2027-01-02", arbiter.snapshot().active?.instanceKey)
        assertTrue(arbiter.snapshot().queued.isEmpty())

        val d2 = arbiter.onIncoming("h2_2027-01-02", PriorityTier.HIGH, 1_000L, "Alarm 2")
        assertTrue(d2 is AlertArbiterDecision.Enqueued)
        assertEquals("h1_2027-01-02", arbiter.snapshot().active?.instanceKey)
        assertEquals(listOf("h2_2027-01-02"), arbiter.snapshot().queued.map { it.instanceKey })

        val d3 = arbiter.onCompleteActive("h1_2027-01-02")
        assertTrue(d3 is AlertArbiterDecision.PromoteNext)
        val promoted = d3 as AlertArbiterDecision.PromoteNext
        assertEquals("h2_2027-01-02", promoted.nextActive.instanceKey)
        assertEquals("Alarm 2", promoted.nextActive.payload)
        assertTrue(promoted.queued.isEmpty())

        val d4 = arbiter.onCompleteActive("h2_2027-01-02")
        assertTrue(d4 is AlertArbiterDecision.Idle)
        assertNull(arbiter.snapshot().active)
    }

    @Test
    fun `VERY_HIGH strictly preempts MEDIUM moves MEDIUM to queue head and promotes MEDIUM after confirm`() {
        val arbiter = ActiveAlertArbiter<String>()

        arbiter.onIncoming("med_1", PriorityTier.MEDIUM, 1_000L, "Standup")
        arbiter.onIncoming("med_2", PriorityTier.MEDIUM, 2_000L, "Vitamins")

        val preempt = arbiter.onIncoming("vh_1", PriorityTier.VERY_HIGH, 3_000L, "Insulin")
        assertTrue(preempt is AlertArbiterDecision.Preempt)
        val preemptDecision = preempt as AlertArbiterDecision.Preempt
        assertEquals("vh_1", preemptDecision.newActive.instanceKey)
        assertEquals("med_1", preemptDecision.displaced.instanceKey)
        assertEquals(listOf("med_1", "med_2"), preemptDecision.queued.map { it.instanceKey })

        val afterConfirm = arbiter.onCompleteActive("vh_1")
        assertTrue(afterConfirm is AlertArbiterDecision.PromoteNext)
        assertEquals("med_1", (afterConfirm as AlertArbiterDecision.PromoteNext).nextActive.instanceKey)
        assertEquals(listOf("med_2"), afterConfirm.queued.map { it.instanceKey })
    }

    @Test
    fun `MEDIUM arriving during VERY_HIGH queues in tier order and promotes on snooze or confirm`() {
        val arbiter = ActiveAlertArbiter<String>()

        arbiter.onIncoming("vh_1", PriorityTier.VERY_HIGH, 1_000L, "Critical")
        val enqMed = arbiter.onIncoming("med_1", PriorityTier.MEDIUM, 2_000L, "Vibe")
        val enqHigh = arbiter.onIncoming("high_1", PriorityTier.HIGH, 3_000L, "Wake")
        val enqVh2 = arbiter.onIncoming("vh_2", PriorityTier.VERY_HIGH, 4_000L, "Critical 2")

        assertTrue(enqMed is AlertArbiterDecision.Enqueued)
        assertTrue(enqHigh is AlertArbiterDecision.Enqueued)
        assertTrue(enqVh2 is AlertArbiterDecision.Enqueued)

        assertEquals("vh_1", arbiter.snapshot().active?.instanceKey)
        assertEquals(
            listOf("vh_2", "high_1", "med_1"),
            arbiter.snapshot().queued.map { it.instanceKey }
        )

        assertEquals("vh_2", (arbiter.onCompleteActive("vh_1") as AlertArbiterDecision.PromoteNext).nextActive.instanceKey)
        assertEquals("high_1", (arbiter.onCompleteActive("vh_2") as AlertArbiterDecision.PromoteNext).nextActive.instanceKey)
        assertEquals("med_1", (arbiter.onCompleteActive("high_1") as AlertArbiterDecision.PromoteNext).nextActive.instanceKey)
        assertTrue(arbiter.onCompleteActive("med_1") is AlertArbiterDecision.Idle)
    }

    @Test
    fun `duplicate instanceKey re-delivery deduplicates cleanly for both active and queued alerts`() {
        val arbiter = ActiveAlertArbiter<String>()

        arbiter.onIncoming("vh_1", PriorityTier.VERY_HIGH, 1_000L, "Initial")
        arbiter.onIncoming("high_1", PriorityTier.HIGH, 2_000L, "Queued 1")

        val dupActive = arbiter.onIncoming("vh_1", PriorityTier.VERY_HIGH, 5_000L, "Updated")
        assertTrue(dupActive is AlertArbiterDecision.DeduplicatedActive)
        assertEquals("Updated", arbiter.snapshot().active?.payload)
        assertEquals(1, arbiter.snapshot().queued.size)

        val dupQueued = arbiter.onIncoming("high_1", PriorityTier.HIGH, 6_000L, "Queued Updated")
        assertTrue(dupQueued is AlertArbiterDecision.DeduplicatedQueued)
        assertEquals(1, arbiter.snapshot().queued.size)
        assertEquals("Queued Updated", arbiter.snapshot().queued.single().payload)
        assertEquals(2_000L, arbiter.snapshot().queued.single().startedAtEpochMs)
    }

    @Test
    fun `completing a queued instance removes it without stopping active alert`() {
        val arbiter = ActiveAlertArbiter<String>()

        arbiter.onIncoming("vh_1", PriorityTier.VERY_HIGH, 1_000L, "Critical")
        arbiter.onIncoming("med_1", PriorityTier.MEDIUM, 2_000L, "Secondary")

        val removed = arbiter.onCompleteActive("med_1")
        assertTrue(removed is AlertArbiterDecision.RemovedFromQueue)
        assertEquals("vh_1", arbiter.snapshot().active?.instanceKey)
        assertTrue(arbiter.snapshot().queued.isEmpty())
    }
}
