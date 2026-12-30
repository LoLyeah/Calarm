package dev.calarm.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.MainActivity
import dev.calarm.app.R
import dev.calarm.app.domain.diagnostics.ReliabilityDiagnosticsPolicy
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_TIER_LOW = ReliabilityDiagnosticsPolicy.CHANNEL_TIER_LOW
        const val CHANNEL_TIER_MEDIUM = ReliabilityDiagnosticsPolicy.CHANNEL_TIER_MEDIUM
        const val CHANNEL_TIER_HIGH = ReliabilityDiagnosticsPolicy.CHANNEL_TIER_HIGH
        const val CHANNEL_TIER_VERY_HIGH = ReliabilityDiagnosticsPolicy.CHANNEL_TIER_VERY_HIGH
        const val CHANNEL_PRE_REMINDERS = ReliabilityDiagnosticsPolicy.CHANNEL_PRE_REMINDERS

        const val CHANNEL_ALARMS = CHANNEL_TIER_HIGH
        const val CHANNEL_REMINDERS = CHANNEL_TIER_LOW
        const val CHANNEL_UPCOMING = CHANNEL_PRE_REMINDERS

        const val RINGING_NOTIFICATION_ID = 41001
        const val SAFETY_NET_PENDING_OFFSET = 61000
        const val MISSED_CRITICAL_OFFSET = 71000
        const val SECONDARY_ALERT_OFFSET = 81000
    }

    private val manager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    fun channelIdFor(tier: PriorityTier): String = when (tier) {
        PriorityTier.LOW -> CHANNEL_TIER_LOW
        PriorityTier.MEDIUM -> CHANNEL_TIER_MEDIUM
        PriorityTier.HIGH -> CHANNEL_TIER_HIGH
        PriorityTier.VERY_HIGH -> CHANNEL_TIER_VERY_HIGH
    }

    fun ensureChannels() {
        val dndAccessGranted = runCatching { manager.isNotificationPolicyAccessGranted }.getOrDefault(false)

        val lowChannel = NotificationChannel(
            CHANNEL_TIER_LOW,
            context.getString(R.string.channel_tier_low_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_tier_low_desc)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val mediumChannel = NotificationChannel(
            CHANNEL_TIER_MEDIUM,
            context.getString(R.string.channel_tier_medium_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_tier_medium_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val highChannel = NotificationChannel(
            CHANNEL_TIER_HIGH,
            context.getString(R.string.channel_tier_high_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_tier_high_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val veryHighChannel = NotificationChannel(
            CHANNEL_TIER_VERY_HIGH,
            context.getString(R.string.channel_tier_very_high_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_tier_very_high_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            if (dndAccessGranted) {
                setBypassDnd(true)
            }
        }

        val preReminderChannel = NotificationChannel(
            CHANNEL_PRE_REMINDERS,
            context.getString(R.string.channel_pre_reminders_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_pre_reminders_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        runCatching {
            manager.createNotificationChannels(
                listOf(lowChannel, mediumChannel, highChannel, veryHighChannel, preReminderChannel)
            )
        }
    }

    fun buildTransientForegroundNotification(): Notification {
        ensureChannels()
        return NotificationCompat.Builder(context, CHANNEL_TIER_MEDIUM)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText("Preparing alert…")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .build()
    }

    fun buildRingingNotification(
        payload: AlarmTriggerPayload,
        activeState: ActiveAlertState? = null
    ): Notification {
        val policy = payload.resolvedPolicy
        val fullScreenPending = buildRingingActivityPendingIntent(payload)

        val snoozePending = actionBroadcast(
            action = AlarmReceiver.ACTION_SNOOZE,
            payload = payload,
            extraMinutes = policy.snoozeDurationMin,
            salt = 12
        )

        val subtitle = buildString {
            append(payload.templateName.ifBlank { "Calarm" })
            append(" • ")
            append(policy.tier.displayName)
            if (policy.tier == PriorityTier.MEDIUM) {
                append(" • Persistent Vibration")
            } else if (payload.isSafetyNetRetrigger) {
                append(" • Safety Net #${payload.safetyNetAttempt}")
            }
            if (activeState != null && activeState.escalationStage > 0) {
                append(" • Stage ${activeState.escalationStage + 1}")
            }
            if (payload.note.isNotBlank()) {
                append(" • ")
                append(payload.note)
            }
        }

        val builder = NotificationCompat.Builder(context, channelIdFor(policy.tier))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(payload.title)
            .setContentText(subtitle)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPending)

        val canSnooze = if (policy.tier == PriorityTier.VERY_HIGH) {
            policy.safetyNetEnabled
        } else {
            policy.maxSnoozeCount == 0 || payload.snoozeCountUsed < policy.maxSnoozeCount
        }

        when {
            policy.tier == PriorityTier.VERY_HIGH -> {
                builder
                    .addAction(0, "Open Verification", fullScreenPending)
                    .setFullScreenIntent(fullScreenPending, true)
                if (canSnooze) {
                    builder.addAction(0, "Snooze +${policy.snoozeDurationMin}m", snoozePending)
                }
            }

            policy.tier == PriorityTier.HIGH && !policy.allowDirectNotificationDismiss -> {
                builder
                    .addAction(0, "Open to Dismiss", fullScreenPending)
                    .setFullScreenIntent(fullScreenPending, true)
                if (canSnooze) {
                    builder.addAction(0, "Snooze +${policy.snoozeDurationMin}m", snoozePending)
                }
            }

            policy.tier == PriorityTier.HIGH -> {
                val dismissPending = actionBroadcast(
                    action = AlarmReceiver.ACTION_DISMISS,
                    payload = payload,
                    salt = 11
                )
                builder
                    .addAction(0, "Dismiss", dismissPending)
                    .setFullScreenIntent(fullScreenPending, true)
                if (canSnooze) {
                    builder.addAction(0, "Snooze +${policy.snoozeDurationMin}m", snoozePending)
                }
            }

            else -> {
                val turnOffPending = actionBroadcast(
                    action = AlarmReceiver.ACTION_DISMISS,
                    payload = payload,
                    salt = 11
                )
                builder.addAction(0, "Turn Off", turnOffPending)
                if (canSnooze) {
                    builder.addAction(0, "Snooze +${policy.snoozeDurationMin}m", snoozePending)
                }
            }
        }

        val built = builder.build()
        val shortChip = when {
            payload.isSafetyNetRetrigger -> "! Retry"
            policy.tier == PriorityTier.VERY_HIGH -> "! Ring"
            policy.tier == PriorityTier.MEDIUM -> "Vibe"
            else -> "Ring"
        }
        built.extras.putBoolean("android.requestPromotedOngoing", true)
        built.extras.putString("android.shortCriticalText", shortChip.take(7))
        if (DeviceIslandDetector.detect().supportsHyperOsFocusExtras) {
            built.extras.putString(
                "miui.focus.param",
                LiveIslandFormatter.buildHyperOsFocusJson(payload.title, subtitle, shortChip)
            )
        }
        return built
    }

    fun postFallbackRingingNotification(payload: AlarmTriggerPayload) {
        ensureChannels()
        val notification = buildRingingNotification(payload)
        manager.notify(payload.requestCode, notification)
    }

    fun postLowPriorityNotification(payload: AlarmTriggerPayload) {
        ensureChannels()
        val openAppIntent = PendingIntent.getActivity(
            context,
            payload.requestCode,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val delay10 = actionBroadcast(AlarmReceiver.ACTION_DELAY, payload, extraMinutes = 10, salt = 21)
        val delay30 = actionBroadcast(AlarmReceiver.ACTION_DELAY, payload, extraMinutes = 30, salt = 22)
        val done = actionBroadcast(AlarmReceiver.ACTION_COMPLETE, payload, salt = 23)

        val text = buildString {
            append(payload.templateName.ifBlank { "Calarm" })
            if (payload.note.isNotBlank()) {
                append(" — ")
                append(payload.note)
            }
        }

        val suppressSystemVibe = payload.resolvedPolicy.alertMode != AlertMode.SOUND_ONLY &&
            runCatching { manager.getNotificationChannel(CHANNEL_TIER_LOW)?.shouldVibrate() == true }
                .getOrDefault(false)

        val builder = NotificationCompat.Builder(context, CHANNEL_TIER_LOW)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(payload.title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Delay +10m", delay10)
            .addAction(0, "Delay +30m", delay30)
            .addAction(0, "Done", done)

        if (suppressSystemVibe) {
            builder.setSilent(true)
        }

        manager.notify(payload.requestCode, builder.build())
    }

    fun postReminderNotification(payload: AlarmTriggerPayload) {
        postLowPriorityNotification(payload)
    }

    fun postPreReminderNotification(
        payload: AlarmTriggerPayload,
        leadMinutes: Int = payload.preReminderLeadMinutes
    ) {
        ensureChannels()
        val openAppIntent = PendingIntent.getActivity(
            context,
            (payload.requestCode + 5000) and 0x7FFFFFFF,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val delay10 = actionBroadcast(AlarmReceiver.ACTION_DELAY, payload, extraMinutes = 10, salt = 31)
        val delay30 = actionBroadcast(AlarmReceiver.ACTION_DELAY, payload, extraMinutes = 30, salt = 32)
        val skip = actionBroadcast(AlarmReceiver.ACTION_SKIP, payload, salt = 33)

        val leadLabel = if (leadMinutes > 0) "In ${leadMinutes}m" else "Upcoming"
        val tierLabel = payload.priorityTier.displayName
        val notification = NotificationCompat.Builder(context, CHANNEL_PRE_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$leadLabel ($tierLabel): ${payload.title}")
            .setContentText("${payload.templateName.ifBlank { "Calarm" }} • at ${payload.formattedTime}")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Delay +10m", delay10)
            .addAction(0, "Delay +30m", delay30)
            .addAction(0, "Skip Today", skip)
            .build()

        manager.notify(payload.upcomingNotificationId, notification)
    }

    fun postUpcomingNotification(payload: AlarmTriggerPayload) {
        postPreReminderNotification(payload, payload.preReminderLeadMinutes)
    }

    fun postSafetyNetPendingNotification(
        payload: AlarmTriggerPayload,
        nextRetriggerEpochMs: Long,
        attemptCount: Int
    ) {
        ensureChannels()
        val openVerifyPending = buildRingingActivityPendingIntent(payload, salt = 41)
        val minsLeft = ((nextRetriggerEpochMs - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1L)
        val title = "Confirmation Required: ${payload.title}"
        val body = "Safety Net armed — re-triggers in ~${minsLeft}m (Attempt #${attemptCount + 1}). Open to confirm."

        val notification = NotificationCompat.Builder(context, CHANNEL_TIER_VERY_HIGH)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(openVerifyPending)
            .addAction(0, "Open Verification", openVerifyPending)
            .build()

        manager.notify(safetyNetPendingNotificationId(payload.instanceKey), notification)
    }

    fun postMissedCriticalNotification(payload: AlarmTriggerPayload, attemptCount: Int) {
        ensureChannels()
        val openAppIntent = PendingIntent.getActivity(
            context,
            (payload.requestCode + 7000) and 0x7FFFFFFF,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_TIER_VERY_HIGH)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Missed Critical Alert: ${payload.title}")
            .setContentText(
                "${payload.templateName.ifBlank { "Calarm" }} • Unconfirmed after $attemptCount re-trigger${if (attemptCount == 1) "" else "s"}"
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        manager.notify(missedCriticalNotificationId(payload.instanceKey), notification)
    }

    fun postSecondaryQueuedAlertNotification(payload: AlarmTriggerPayload) {
        ensureChannels()
        val openVerifyPending = buildRingingActivityPendingIntent(payload, salt = 51)
        val notification = NotificationCompat.Builder(context, channelIdFor(payload.priorityTier))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("${payload.priorityTier.displayName} Alert: ${payload.title}")
            .setContentText("${payload.templateName.ifBlank { "Calarm" }} • Triggered during a higher-priority alert")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openVerifyPending)
            .build()

        manager.notify(secondaryAlertNotificationId(payload.instanceKey), notification)
    }

    fun cancelSafetyNetPendingNotification(instanceKey: String) {
        manager.cancel(safetyNetPendingNotificationId(instanceKey))
    }

    fun notify(id: Int, notification: Notification) {
        runCatching { manager.notify(id, notification) }
    }

    fun cancelNotification(id: Int) {
        manager.cancel(id)
    }

    fun safetyNetPendingNotificationId(instanceKey: String): Int =
        ((instanceKey.hashCode() and 0x0FFFFFFF) + SAFETY_NET_PENDING_OFFSET) and 0x7FFFFFFF

    private fun missedCriticalNotificationId(instanceKey: String): Int =
        ((instanceKey.hashCode() and 0x0FFFFFFF) + MISSED_CRITICAL_OFFSET) and 0x7FFFFFFF

    private fun secondaryAlertNotificationId(instanceKey: String): Int =
        ((instanceKey.hashCode() and 0x0FFFFFFF) + SECONDARY_ALERT_OFFSET) and 0x7FFFFFFF

    private fun buildRingingActivityPendingIntent(
        payload: AlarmTriggerPayload,
        salt: Int = 0
    ): PendingIntent {
        val intent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            payload.writeToIntent(this)
        }
        return PendingIntent.getActivity(
            context,
            ((payload.requestCode * 31) + salt) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionBroadcast(
        action: String,
        payload: AlarmTriggerPayload,
        extraMinutes: Int? = null,
        salt: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            payload.writeToIntent(this)
            if (extraMinutes != null) {
                putExtra(AlarmReceiver.EXTRA_MINUTES, extraMinutes)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            (payload.requestCode * 31 + salt) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
