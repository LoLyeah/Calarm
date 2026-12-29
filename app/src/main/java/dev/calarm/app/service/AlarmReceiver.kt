package dev.calarm.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.SafetyNetPhase
import dev.calarm.app.domain.policy.SafetyNetStateMachine
import dev.calarm.app.domain.scheduler.TriggerActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: CalarmRepository

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val payload = AlarmTriggerPayload.fromIntent(intent)

        when (action) {
            ACTION_ALARM_TRIGGER -> handleMainTrigger(context, payload)
            ACTION_SAFETY_NET_RETRIGGER -> handleSafetyNetRetrigger(context, payload)
            ACTION_PRE_NOTIFY -> handlePreNotify(payload)
            ACTION_LIVE_COUNTDOWN_START -> handleLiveCountdownStart(payload)
            ACTION_HORIZON_REFILL -> runAsyncReschedule()
            ACTION_DISMISS_LIVE_ISLAND -> liveIslandManager.clearCapsule()
            ACTION_CONFIRM_VERY_HIGH -> handleConfirmVeryHigh(context, intent, payload)
            ACTION_DISMISS -> handleDismiss(context, payload)
            ACTION_SNOOZE -> handleSnooze(context, intent, payload)
            ACTION_DELAY -> handleDelay(intent, payload)
            ACTION_SKIP -> handleSkip(payload)
        }
    }

    private fun handleMainTrigger(context: Context, payload: AlarmTriggerPayload?) {
        if (payload != null) {
            val policy = payload.resolvedPolicy
            if (!policy.usesForegroundService) {
                notificationHelper.ensureChannels()
                notificationHelper.postLowPriorityNotification(payload)
            } else {
                startRingingServiceSafely(context, payload)
            }
        }

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (payload != null &&
                    payload.resolvedPolicy.tier == PriorityTier.VERY_HIGH &&
                    payload.resolvedPolicy.safetyNetEnabled
                ) {
                    repository.recordSafetyNetMainTrigger(payload)
                }
                repository.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleSafetyNetRetrigger(context: Context, payload: AlarmTriggerPayload?) {
        if (payload == null) {
            runAsyncReschedule()
            return
        }

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val transition = repository.handleSafetyNetRetriggerFired(payload)
                when (transition?.nextState?.phase) {
                    SafetyNetPhase.RETRIGGERING -> {
                        val updatedPayload = payload.copy(
                            safetyNetAttempt = transition.nextState.attemptCount,
                            isSafetyNetRetrigger = true
                        )
                        startRingingServiceSafely(context, updatedPayload)
                    }

                    SafetyNetPhase.EXHAUSTED -> {
                        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
                        liveIslandManager.clearCapsule()
                        notificationHelper.postMissedCriticalNotification(
                            payload = payload,
                            attemptCount = transition.nextState.attemptCount
                        )
                    }

                    else -> Unit
                }
                repository.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    private fun handlePreNotify(payload: AlarmTriggerPayload?) {
        if (payload == null) return
        notificationHelper.ensureChannels()
        notificationHelper.postPreReminderNotification(payload, payload.preReminderLeadMinutes)

        val preConfig = payload.resolvedPolicy.preReminders
        if (preConfig.enableLiveCountdown && payload.targetTriggerEpochMs > System.currentTimeMillis()) {
            liveIslandManager.showPriorityCountdown(
                payload = payload,
                triggerEpochMs = payload.targetTriggerEpochMs,
                leadWindowMinutes = preConfig.liveCountdownLeadMinutes
            )
        }
        runAsyncReschedule()
    }

    private fun handleLiveCountdownStart(payload: AlarmTriggerPayload?) {
        if (payload == null) return
        val preConfig = payload.resolvedPolicy.preReminders
        val targetMs = if (payload.targetTriggerEpochMs > System.currentTimeMillis()) {
            payload.targetTriggerEpochMs
        } else {
            System.currentTimeMillis() + preConfig.liveCountdownLeadMinutes * 60_000L
        }
        liveIslandManager.showPriorityCountdown(
            payload = payload,
            triggerEpochMs = targetMs,
            leadWindowMinutes = preConfig.liveCountdownLeadMinutes
        )
        runAsyncReschedule()
    }

    private fun handleConfirmVeryHigh(
        context: Context,
        intent: Intent,
        payload: AlarmTriggerPayload?
    ) {
        AlarmRingingService.stop(context)
        if (payload == null) {
            runAsyncReschedule()
            return
        }

        val confirmationAction = intent.getStringExtra(EXTRA_CONFIRMATION_ACTION)
            ?.takeIf { it.isNotBlank() }
            ?: SafetyNetStateMachine.ACTION_IM_ON_IT
        notificationHelper.cancelNotification(payload.requestCode)
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        liveIslandManager.clearCapsule()

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repository.confirmSafetyNetInstance(
                    instanceKey = payload.instanceKey,
                    confirmationAction = confirmationAction,
                    markCompleted = confirmationAction == SafetyNetStateMachine.ACTION_COMPLETED
                )
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleDismiss(context: Context, payload: AlarmTriggerPayload?) {
        AlarmRingingService.stop(context)
        if (payload != null) {
            notificationHelper.cancelNotification(payload.requestCode)
            notificationHelper.cancelNotification(payload.upcomingNotificationId)
            notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        }
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                if (payload != null && payload.priorityTier == PriorityTier.VERY_HIGH) {
                    repository.confirmSafetyNetInstance(
                        instanceKey = payload.instanceKey,
                        confirmationAction = SafetyNetStateMachine.ACTION_IM_ON_IT,
                        markCompleted = false
                    )
                } else {
                    repository.rescheduleAll()
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleSnooze(context: Context, intent: Intent, payload: AlarmTriggerPayload?) {
        AlarmRingingService.stop(context)
        if (payload == null) return

        val mins = intent.getIntExtra(EXTRA_MINUTES, payload.snoozeMinutes)
        notificationHelper.cancelNotification(payload.requestCode)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val policy = payload.resolvedPolicy
                if (policy.tier == PriorityTier.VERY_HIGH && policy.safetyNetEnabled) {
                    repository.handleSafetyNetSnooze(payload, mins)
                } else {
                    val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                        .getOrDefault(LocalDate.now())
                    repository.snoozeItem(payload.itemId, date, mins)
                }
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleDelay(intent: Intent, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        val mins = intent.getIntExtra(EXTRA_MINUTES, 10)
        notificationHelper.cancelNotification(payload.requestCode)
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                    .getOrDefault(LocalDate.now())
                repository.delayItemById(payload.itemId, date, mins)
            } finally {
                pending.finish()
            }
        }
    }

    private fun handleSkip(payload: AlarmTriggerPayload?) {
        if (payload == null) return
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                    .getOrDefault(LocalDate.now())
                repository.skipOccurrence(payload.itemId, date)
            } finally {
                pending.finish()
            }
        }
    }

    private fun startRingingServiceSafely(context: Context, payload: AlarmTriggerPayload) {
        val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
            payload.writeToIntent(this)
        }
        val started = runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
            true
        }.getOrDefault(false)
        if (!started) {
            notificationHelper.postFallbackRingingNotification(payload)
        }
    }

    private fun runAsyncReschedule() {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                repository.rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = TriggerActions.ACTION_ALARM_TRIGGER
        const val ACTION_PRE_NOTIFY = TriggerActions.ACTION_PRE_NOTIFY
        const val ACTION_LIVE_COUNTDOWN_START = TriggerActions.ACTION_LIVE_COUNTDOWN_START
        const val ACTION_SAFETY_NET_RETRIGGER = TriggerActions.ACTION_SAFETY_NET_RETRIGGER
        const val ACTION_HORIZON_REFILL = TriggerActions.ACTION_HORIZON_REFILL
        const val ACTION_DISMISS = "dev.calarm.app.action.DISMISS"
        const val ACTION_CONFIRM_VERY_HIGH = "dev.calarm.app.action.CONFIRM_VERY_HIGH"
        const val ACTION_SNOOZE = "dev.calarm.app.action.SNOOZE"
        const val ACTION_DELAY = "dev.calarm.app.action.DELAY"
        const val ACTION_SKIP = "dev.calarm.app.action.SKIP"
        const val ACTION_DISMISS_LIVE_ISLAND = "dev.calarm.app.action.DISMISS_LIVE_ISLAND"
        const val EXTRA_MINUTES = "calarm_extra_minutes"
        const val EXTRA_CONFIRMATION_ACTION = "calarm_confirmation_action"
    }
}
