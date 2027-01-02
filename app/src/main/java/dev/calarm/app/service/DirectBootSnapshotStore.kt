package dev.calarm.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.MainActivity
import dev.calarm.app.domain.model.TriggerKind
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.domain.scheduler.TriggerActions
import dev.calarm.app.domain.scheduler.TriggerPlanner
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class DirectBootTriggerRecord(
    val triggerId: String,
    val requestCode: Int,
    val triggerEpochMs: Long,
    val action: String,
    val useAlarmClock: Boolean,
    val payload: AlarmTriggerPayload? = null
)

@Serializable
data class DirectBootSnapshot(
    val savedAtEpochMs: Long = 0L,
    val triggers: List<DirectBootTriggerRecord> = emptyList()
)

@Singleton
class DirectBootSnapshotStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    private fun deviceProtectedPrefs() = context
        .createDeviceProtectedStorageContext()
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveSnapshot(
        triggers: List<DirectBootTriggerRecord>,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        val horizonEnd = nowEpochMs + SNAPSHOT_HORIZON_MS
        val filtered = triggers
            .filter { it.triggerEpochMs > nowEpochMs + 1_000L && it.triggerEpochMs <= horizonEnd }
            .sortedBy { it.triggerEpochMs }
            .take(MAX_SNAPSHOT_TRIGGERS)

        val snapshot = DirectBootSnapshot(
            savedAtEpochMs = nowEpochMs,
            triggers = filtered
        )
        runCatching {
            val encoded = json.encodeToString(DirectBootSnapshot.serializer(), snapshot)
            deviceProtectedPrefs().edit().putString(KEY_SNAPSHOT_JSON, encoded).commit()
        }
    }

    fun loadSnapshot(): DirectBootSnapshot? {
        val raw = runCatching {
            deviceProtectedPrefs().getString(KEY_SNAPSHOT_JSON, null)
        }.getOrNull() ?: return null
        if (raw.isBlank()) return null
        return runCatching {
            json.decodeFromString(DirectBootSnapshot.serializer(), raw)
        }.getOrNull()
    }

    fun rescheduleFromSnapshot(
        targetContext: Context = context,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Int {
        val snapshot = loadSnapshot() ?: return 0
        val alarmManager = targetContext.getSystemService(AlarmManager::class.java) ?: return 0
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

        var armedCount = 0
        for (record in snapshot.triggers) {
            if (record.triggerEpochMs <= nowEpochMs) continue
            val intent = Intent(targetContext, AlarmReceiver::class.java).apply {
                action = record.action
                record.payload?.writeToIntent(this)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                targetContext,
                record.requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            runCatching {
                if (record.useAlarmClock && exactAllowed) {
                    val showIntent = PendingIntent.getActivity(
                        targetContext,
                        0,
                        Intent(targetContext, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val info = AlarmManager.AlarmClockInfo(record.triggerEpochMs, showIntent)
                    alarmManager.setAlarmClock(info, pendingIntent)
                } else if (exactAllowed) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        record.triggerEpochMs,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        record.triggerEpochMs,
                        pendingIntent
                    )
                }
                armedCount++
            }
        }
        return armedCount
    }

    fun scheduleDirectBootSafetyNetRetrigger(
        targetContext: Context = context,
        payload: AlarmTriggerPayload,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean {
        val policy = payload.resolvedPolicy
        val plan = SafetyNetStateMachine.planDirectBootTimeoutRetrigger(
            tier = policy.tier,
            config = policy.veryHighConfig,
            currentAttempt = payload.safetyNetAttempt,
            nowEpochMs = nowEpochMs
        ) ?: return false

        val triggerId = TriggerPlanner.triggerIdFor(payload.instanceKey, TriggerKind.SAFETY_NET_RETRIGGER, 0)
        val requestCode = TriggerPlanner.allocateRequestCode(triggerId, mutableSetOf(TriggerPlanner.HORIZON_REFILL_REQUEST_CODE))
        val retriggerPayload = payload.copy(
            requestCode = requestCode,
            targetTriggerEpochMs = plan.retriggerEpochMs,
            safetyNetAttempt = payload.safetyNetAttempt,
            isSafetyNetRetrigger = true
        )
        val record = DirectBootTriggerRecord(
            triggerId = triggerId,
            requestCode = requestCode,
            triggerEpochMs = plan.retriggerEpochMs,
            action = TriggerActions.ACTION_SAFETY_NET_RETRIGGER,
            useAlarmClock = true,
            payload = retriggerPayload
        )
        val existingTriggers = loadSnapshot()?.triggers.orEmpty()
            .filterNot { it.triggerId == triggerId }
        saveSnapshot(existingTriggers + record, nowEpochMs)

        val alarmManager = targetContext.getSystemService(AlarmManager::class.java) ?: return false
        val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        val intent = Intent(targetContext, AlarmReceiver::class.java).apply {
            action = TriggerActions.ACTION_SAFETY_NET_RETRIGGER
            retriggerPayload.writeToIntent(this)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            targetContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return runCatching {
            if (exactAllowed) {
                val showIntent = PendingIntent.getActivity(
                    targetContext,
                    0,
                    Intent(targetContext, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(plan.retriggerEpochMs, showIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    plan.retriggerEpochMs,
                    pendingIntent
                )
            }
            true
        }.getOrDefault(false)
    }

    companion object {
        private const val PREFS_NAME = "calarm_de_boot_snapshot"
        private const val KEY_SNAPSHOT_JSON = "snapshot_v2_json"
        private const val SNAPSHOT_HORIZON_MS = 24 * 3_600_000L
        private const val MAX_SNAPSHOT_TRIGGERS = 64
    }
}
