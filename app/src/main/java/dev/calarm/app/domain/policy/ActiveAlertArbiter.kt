package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.PriorityTier

data class AlertArbiterEntry<T>(
    val instanceKey: String,
    val tier: PriorityTier,
    val startedAtEpochMs: Long,
    val payload: T,
    val displacedFromActive: Boolean = false
)

data class AlertArbiterSnapshot<T>(
    val active: AlertArbiterEntry<T>?,
    val queued: List<AlertArbiterEntry<T>>
)

sealed interface AlertArbiterDecision<T> {
    data class StartActive<T>(
        val active: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class Preempt<T>(
        val newActive: AlertArbiterEntry<T>,
        val displaced: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class Enqueued<T>(
        val active: AlertArbiterEntry<T>,
        val enqueued: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class DeduplicatedActive<T>(
        val active: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class DeduplicatedQueued<T>(
        val active: AlertArbiterEntry<T>?,
        val updated: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class PromoteNext<T>(
        val finished: AlertArbiterEntry<T>,
        val nextActive: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class RemovedFromQueue<T>(
        val active: AlertArbiterEntry<T>?,
        val removed: AlertArbiterEntry<T>,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>

    data class Idle<T>(
        val finished: AlertArbiterEntry<T>?
    ) : AlertArbiterDecision<T>

    data class NoChange<T>(
        val active: AlertArbiterEntry<T>?,
        val queued: List<AlertArbiterEntry<T>>
    ) : AlertArbiterDecision<T>
}

class ActiveAlertArbiter<T> {
    private var activeEntry: AlertArbiterEntry<T>? = null
    private val queuedEntries = mutableListOf<AlertArbiterEntry<T>>()

    fun snapshot(): AlertArbiterSnapshot<T> = AlertArbiterSnapshot(
        active = activeEntry,
        queued = queuedEntries.toList()
    )

    fun onIncoming(
        instanceKey: String,
        tier: PriorityTier,
        startedAtEpochMs: Long,
        payload: T
    ): AlertArbiterDecision<T> {
        val current = activeEntry
        if (current != null && current.instanceKey == instanceKey) {
            val refreshed = current.copy(
                tier = tier,
                payload = payload
            )
            activeEntry = refreshed
            return AlertArbiterDecision.DeduplicatedActive(
                active = refreshed,
                queued = queuedEntries.toList()
            )
        }

        val existingQueuedIndex = queuedEntries.indexOfFirst { it.instanceKey == instanceKey }
        if (existingQueuedIndex >= 0) {
            val previous = queuedEntries[existingQueuedIndex]
            val merged = previous.copy(
                tier = tier,
                startedAtEpochMs = minOf(previous.startedAtEpochMs, startedAtEpochMs),
                payload = payload
            )
            queuedEntries[existingQueuedIndex] = merged
            sortQueue()
            return AlertArbiterDecision.DeduplicatedQueued(
                active = activeEntry,
                updated = merged,
                queued = queuedEntries.toList()
            )
        }

        val incoming = AlertArbiterEntry(
            instanceKey = instanceKey,
            tier = tier,
            startedAtEpochMs = startedAtEpochMs,
            payload = payload
        )

        if (current == null) {
            activeEntry = incoming
            return AlertArbiterDecision.StartActive(
                active = incoming,
                queued = queuedEntries.toList()
            )
        }

        if (tier.rank > current.tier.rank) {
            val displaced = current.copy(displacedFromActive = true)
            queuedEntries.add(displaced)
            sortQueue()
            activeEntry = incoming
            return AlertArbiterDecision.Preempt(
                newActive = incoming,
                displaced = displaced,
                queued = queuedEntries.toList()
            )
        }

        queuedEntries.add(incoming)
        sortQueue()
        return AlertArbiterDecision.Enqueued(
            active = current,
            enqueued = incoming,
            queued = queuedEntries.toList()
        )
    }

    fun onCompleteActive(expectedInstanceKey: String? = null): AlertArbiterDecision<T> {
        val current = activeEntry
        if (current == null) {
            if (expectedInstanceKey != null) {
                val removed = removeQueuedInternal(expectedInstanceKey)
                if (removed != null) {
                    return AlertArbiterDecision.RemovedFromQueue(
                        active = null,
                        removed = removed,
                        queued = queuedEntries.toList()
                    )
                }
                return AlertArbiterDecision.NoChange(active = null, queued = queuedEntries.toList())
            }
            return AlertArbiterDecision.Idle(finished = null)
        }

        if (expectedInstanceKey != null && current.instanceKey != expectedInstanceKey) {
            val removed = removeQueuedInternal(expectedInstanceKey)
            if (removed != null) {
                return AlertArbiterDecision.RemovedFromQueue(
                    active = current,
                    removed = removed,
                    queued = queuedEntries.toList()
                )
            }
            return AlertArbiterDecision.NoChange(active = current, queued = queuedEntries.toList())
        }

        if (queuedEntries.isNotEmpty()) {
            val next = queuedEntries.removeAt(0).copy(displacedFromActive = false)
            activeEntry = next
            return AlertArbiterDecision.PromoteNext(
                finished = current,
                nextActive = next,
                queued = queuedEntries.toList()
            )
        }

        activeEntry = null
        return AlertArbiterDecision.Idle(finished = current)
    }

    fun clear(): AlertArbiterSnapshot<T> {
        val previous = snapshot()
        activeEntry = null
        queuedEntries.clear()
        return previous
    }

    private fun removeQueuedInternal(instanceKey: String): AlertArbiterEntry<T>? {
        val idx = queuedEntries.indexOfFirst { it.instanceKey == instanceKey }
        if (idx < 0) return null
        return queuedEntries.removeAt(idx)
    }

    private fun sortQueue() {
        queuedEntries.sortWith(QUEUE_COMPARATOR)
    }

    companion object {
        private val QUEUE_COMPARATOR = compareByDescending<AlertArbiterEntry<*>> { it.tier.rank }
            .thenByDescending { it.displacedFromActive }
            .thenBy { it.startedAtEpochMs }
            .thenBy { it.instanceKey }
    }
}
