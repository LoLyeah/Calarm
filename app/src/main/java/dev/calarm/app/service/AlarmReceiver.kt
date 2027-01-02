package dev.calarm.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.UserManager
import androidx.core.content.ContextCompat
import dagger.Lazy
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.repository.CalarmRepository
import dev.calarm.app.domain.model.AlertMode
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
    lateinit var repository: Lazy<CalarmRepository>

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var liveIslandManager: LiveIslandManager

    @Inject
    lateinit var vibrationController: AlertVibrationController

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val payload = AlarmTriggerPayload.fromIntent(intent)

        when (action) {
            ACTION_ALARM_TRIGGER -> handleMainTrigger(context, payload)
            ACTION_SAFETY_NET_RETRIGGER -> handleSafetyNetRetrigger(context, payload)
            ACTION_PRE_NOTIFY -> handlePreNotify(context, payload)
            ACTION_LIVE_COUNTDOWN_START -> handleLiveCountdownStart(context, payload)
            ACTION_HORIZON_REFILL -> runAsyncReschedule(context)
            ACTION_DISMISS_LIVE_ISLAND -> liveIslandManager.clearCapsule()
            ACTION_CONFIRM_VERY_HIGH -> handleConfirmVeryHigh(context, intent, payload)
            ACTION_COMPLETE -> handleComplete(context, payload)
            ACTION_DISMISS -> handleDismiss(context, payload)
            ACTION_SNOOZE -> handleSnooze(context, intent, payload)
            ACTION_DELAY -> handleDelay(context, intent, payload)
            ACTION_SKIP -> handleSkip(context, payload)
        }
    }

    private fun handleMainTrigger(context: Context, payload: AlarmTriggerPayload?) {
        val triggerReceivedEpochMs = System.currentTimeMillis()
        if (payload != null) {
            val policy = payload.resolvedPolicy
            if (!policy.usesForegroundService) {
                notificationHelper.ensureChannels()
                notificationHelper.postLowPriorityNotification(payload)
                if (policy.alertMode != AlertMode.SOUND_ONLY) {
                    vibrationController.playOneShot(
                        pattern = policy.vibrationPattern,
                        profile = policy.vibrationProfile,
                        isAlarmUsage = false
                    )
                }
            } else {
                dispatchRingingOrQueue(context, payload)
            }
        }

        if (!isUserUnlocked(context)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                if (payload != null &&
                    payload.templateId != PREVIEW_TEMPLATE_ID &&
                    payload.resolvedPolicy.tier == PriorityTier.VERY_HIGH &&
                    payload.resolvedPolicy.safetyNetEnabled
                ) {
                    repository.get().recordSafetyNetMainTrigger(payload, triggerReceivedEpochMs)
                }
                repository.get().rescheduleAll()
            }
            pending.finish()
        }
    }

    private fun handleSafetyNetRetrigger(context: Context, payload: AlarmTriggerPayload?) {
        if (payload == null) {
            runAsyncReschedule(context)
            return
        }

        if (!isUserUnlocked(context)) {
            val updatedPayload = payload.copy(
                safetyNetAttempt = payload.safetyNetAttempt + 1,
                isSafetyNetRetrigger = true
            )
            dispatchRingingOrQueue(context, updatedPayload)
            return
        }

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val transition = repository.get().handleSafetyNetRetriggerFired(payload)
                when (transition?.nextState?.phase) {
                    SafetyNetPhase.RETRIGGERING -> {
                        val updatedPayload = payload.copy(
                            safetyNetAttempt = transition.nextState.attemptCount,
                            isSafetyNetRetrigger = true
                        )
                        dispatchRingingOrQueue(context, updatedPayload)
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
                repository.get().rescheduleAll()
            }
            pending.finish()
        }
    }

    private fun handlePreNotify(context: Context, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        val nowMs = System.currentTimeMillis()
        if (LiveIslandFormatter.isStalePreTrigger(payload.targetTriggerEpochMs, nowMs)) {
            runAsyncReschedule(context)
            return
        }
        notificationHelper.ensureChannels()
        notificationHelper.postPreReminderNotification(payload, payload.preReminderLeadMinutes)

        val preConfig = payload.resolvedPolicy.preReminders
        if (preConfig.subtleVibrate) {
            val baseProfile = payload.resolvedPolicy.vibrationProfile
            val softerProfile = baseProfile.copy(
                intensityScale = (baseProfile.intensityScale * 0.70f).coerceAtLeast(0.25f)
            )
            vibrationController.playOneShot(
                pattern = payload.resolvedPolicy.vibrationPattern,
                profile = softerProfile,
                isAlarmUsage = false
            )
        }
        if (preConfig.enableLiveCountdown && !AlarmRingingService.isRunning()) {
            liveIslandManager.showPriorityCountdown(
                payload = payload,
                triggerEpochMs = payload.targetTriggerEpochMs,
                leadWindowMinutes = preConfig.liveCountdownLeadMinutes,
                nowEpochMs = nowMs
            )
        }
        runAsyncReschedule(context)
    }

    private fun handleLiveCountdownStart(context: Context, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        val nowMs = System.currentTimeMillis()
        if (LiveIslandFormatter.isStalePreTrigger(payload.targetTriggerEpochMs, nowMs)) {
            runAsyncReschedule(context)
            return
        }
        if (AlarmRingingService.isRunning()) return
        val preConfig = payload.resolvedPolicy.preReminders
        val leadMinutes = payload.preReminderLeadMinutes
            .takeIf { it > 0 }
            ?: preConfig.liveCountdownLeadMinutes
        liveIslandManager.showPriorityCountdown(
            payload = payload,
            triggerEpochMs = payload.targetTriggerEpochMs,
            leadWindowMinutes = leadMinutes,
            nowEpochMs = nowMs
        )
        runAsyncReschedule(context)
    }

    private fun handleConfirmVeryHigh(
        context: Context,
        intent: Intent,
        payload: AlarmTriggerPayload?
    ) {
        AlarmRingingService.stopIfMatching(context, payload?.instanceKey)
        if (payload == null) {
            runAsyncReschedule(context)
            return
        }

        val confirmationAction = intent.getStringExtra(EXTRA_CONFIRMATION_ACTION)
            ?.takeIf { it.isNotBlank() }
            ?: SafetyNetStateMachine.ACTION_IM_ON_IT
        notificationHelper.cancelNotification(payload.requestCode)
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        notificationHelper.cancelSecondaryQueuedAlertNotification(payload.instanceKey)
        liveIslandManager.clearCapsule()

        if (payload.templateId == PREVIEW_TEMPLATE_ID || !isUserUnlocked(context)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                repository.get().confirmSafetyNetInstance(
                    instanceKey = payload.instanceKey,
                    confirmationAction = confirmationAction,
                    markCompleted = confirmationAction == SafetyNetStateMachine.ACTION_COMPLETED
                )
            }
            pending.finish()
        }
    }

    private fun handleComplete(context: Context, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        AlarmRingingService.stopIfMatching(context, payload.instanceKey)
        notificationHelper.cancelNotification(payload.requestCode)
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        notificationHelper.cancelSecondaryQueuedAlertNotification(payload.instanceKey)

        if (payload.templateId == PREVIEW_TEMPLATE_ID || !isUserUnlocked(context)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                    .getOrDefault(LocalDate.now())
                repository.get().markInstanceCompleted(payload.itemId, date)
            }
            pending.finish()
        }
    }

    private fun handleDismiss(context: Context, payload: AlarmTriggerPayload?) {
        AlarmRingingService.stopIfMatching(context, payload?.instanceKey)
        if (payload != null) {
            notificationHelper.cancelNotification(payload.requestCode)
            notificationHelper.cancelNotification(payload.upcomingNotificationId)
            notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
            notificationHelper.cancelSecondaryQueuedAlertNotification(payload.instanceKey)
        }
        if (payload?.templateId == PREVIEW_TEMPLATE_ID || !isUserUnlocked(context)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                when {
                    payload != null && payload.priorityTier == PriorityTier.VERY_HIGH -> {
                        repository.get().confirmSafetyNetInstance(
                            instanceKey = payload.instanceKey,
                            confirmationAction = SafetyNetStateMachine.ACTION_IM_ON_IT,
                            markCompleted = false
                        )
                    }

                    payload != null && payload.priorityTier == PriorityTier.LOW -> {
                        val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                            .getOrDefault(LocalDate.now())
                        repository.get().markInstanceCompleted(payload.itemId, date)
                    }

                    else -> {
                        repository.get().rescheduleAll()
                    }
                }
            }
            pending.finish()
        }
    }

    private fun handleSnooze(context: Context, intent: Intent, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        if (payload.templateId == PREVIEW_TEMPLATE_ID) {
            AlarmRingingService.stopIfMatching(context, payload.instanceKey)
            notificationHelper.cancelNotification(payload.requestCode)
            return
        }

        val policy = payload.resolvedPolicy
        val canSnooze = policy.canSnooze(payload.snoozeCountUsed)
        if (!canSnooze) return

        AlarmRingingService.stopIfMatching(context, payload.instanceKey)
        val mins = intent.getIntExtra(EXTRA_MINUTES, payload.snoozeMinutes)
        notificationHelper.cancelNotification(payload.requestCode)
        notificationHelper.cancelSecondaryQueuedAlertNotification(payload.instanceKey)

        if (!isUserUnlocked(context)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                if (policy.tier == PriorityTier.VERY_HIGH && policy.safetyNetEnabled) {
                    repository.get().handleSafetyNetSnooze(payload, mins)
                } else {
                    val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                        .getOrDefault(LocalDate.now())
                    repository.get().snoozeItem(payload.itemId, date, mins)
                }
            }
            pending.finish()
        }
    }

    private fun handleDelay(context: Context, intent: Intent, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        notificationHelper.cancelNotification(payload.requestCode)
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        if (payload.templateId == PREVIEW_TEMPLATE_ID || !isUserUnlocked(context)) return

        val mins = intent.getIntExtra(EXTRA_MINUTES, 10)
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                    .getOrDefault(LocalDate.now())
                repository.get().delayItemById(payload.itemId, date, mins)
            }
            pending.finish()
        }
    }

    private fun handleSkip(context: Context, payload: AlarmTriggerPayload?) {
        if (payload == null) return
        notificationHelper.cancelNotification(payload.upcomingNotificationId)
        notificationHelper.cancelSafetyNetPendingNotification(payload.instanceKey)
        if (payload.templateId == PREVIEW_TEMPLATE_ID || !isUserUnlocked(context)) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                    .getOrDefault(LocalDate.now())
                repository.get().skipOccurrence(payload.itemId, date)
            }
            pending.finish()
        }
    }

    private fun dispatchRingingOrQueue(context: Context, payload: AlarmTriggerPayload) {
        startRingingServiceSafely(context, payload)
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

    private fun runAsyncReschedule(context: Context) {
        if (!isUserUnlocked(context)) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            runCatching {
                repository.get().rescheduleAll()
            }
            pending.finish()
        }
    }

    private fun isUserUnlocked(context: Context): Boolean =
        context.getSystemService(UserManager::class.java)?.isUserUnlocked != false

    companion object {
        const val PREVIEW_TEMPLATE_ID = "preview"
        const val ACTION_ALARM_TRIGGER = TriggerActions.ACTION_ALARM_TRIGGER
        const val ACTION_PRE_NOTIFY = TriggerActions.ACTION_PRE_NOTIFY
        const val ACTION_LIVE_COUNTDOWN_START = TriggerActions.ACTION_LIVE_COUNTDOWN_START
        const val ACTION_SAFETY_NET_RETRIGGER = TriggerActions.ACTION_SAFETY_NET_RETRIGGER
        const val ACTION_HORIZON_REFILL = TriggerActions.ACTION_HORIZON_REFILL
        const val ACTION_COMPLETE = "dev.calarm.app.action.COMPLETE"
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
