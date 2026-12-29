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
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_ALARMS = "calarm_alarms"
        const val CHANNEL_REMINDERS = "calarm_reminders"
        const val CHANNEL_UPCOMING = "calarm_upcoming"
        const val RINGING_NOTIFICATION_ID = 41001
    }

    private val manager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    fun ensureChannels() {
        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            context.getString(R.string.channel_alarm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alarm_desc)
            setSound(null, null) // Audio & vibration handled directly by AlarmRingingService
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.channel_reminder_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_reminder_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val upcomingChannel = NotificationChannel(
            CHANNEL_UPCOMING,
            context.getString(R.string.channel_upcoming_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_upcoming_desc)
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannels(listOf(alarmChannel, reminderChannel, upcomingChannel))
    }

    fun buildRingingNotification(payload: AlarmTriggerPayload): Notification {
        val fullScreenIntent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            payload.writeToIntent(this)
        }
        val fullScreenPending = PendingIntent.getActivity(
            context,
            payload.requestCode,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissPending = actionBroadcast(
            action = AlarmReceiver.ACTION_DISMISS,
            payload = payload,
            salt = 11
        )
        val snoozePending = actionBroadcast(
            action = AlarmReceiver.ACTION_SNOOZE,
            payload = payload,
            extraMinutes = payload.snoozeMinutes,
            salt = 12
        )

        val subtitle = buildString {
            append(payload.templateName)
            if (payload.alertMode == AlertMode.VIBRATE_ONLY) {
                append(" • Vibrate Only")
            }
            if (payload.note.isNotBlank()) {
                append(" • ")
                append(payload.note)
            }
        }

        val builder = NotificationCompat.Builder(
            context,
            if (payload.entryType == EntryType.ALARM) CHANNEL_ALARMS else CHANNEL_REMINDERS
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(payload.title)
            .setContentText(subtitle)
            .setCategory(
                if (payload.entryType == EntryType.ALARM) NotificationCompat.CATEGORY_ALARM
                else NotificationCompat.CATEGORY_REMINDER
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(payload.entryType == EntryType.ALARM)
            .setAutoCancel(payload.entryType == EntryType.REMINDER)
            .setContentIntent(fullScreenPending)
            .addAction(0, "Dismiss", dismissPending)
            .addAction(0, "Snooze +${payload.snoozeMinutes}m", snoozePending)

        if (payload.entryType == EntryType.ALARM) {
            builder.setFullScreenIntent(fullScreenPending, true)
        }

        val built = builder.build()
        // Request Android 16 Live Updates promotion (Origin Island / Now Bar / Hyper Island / Live Alerts)
        if (payload.entryType == EntryType.ALARM) {
            built.extras.putBoolean("android.requestPromotedOngoing", true)
            built.extras.putString("android.shortCriticalText", "Ring")
            if (DeviceIslandDetector.detect().supportsHyperOsFocusExtras) {
                built.extras.putString(
                    "miui.focus.param",
                    LiveIslandFormatter.buildHyperOsFocusJson(payload.title, subtitle, "Ring")
                )
            }
        }
        return built
    }

    fun postReminderNotification(payload: AlarmTriggerPayload) {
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
        val done = actionBroadcast(AlarmReceiver.ACTION_DISMISS, payload, salt = 23)

        val text = buildString {
            append(payload.templateName)
            if (payload.note.isNotBlank()) {
                append(" — ")
                append(payload.note)
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(payload.title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Delay +10m", delay10)
            .addAction(0, "Delay +30m", delay30)
            .addAction(0, "Done", done)
            .build()

        manager.notify(payload.requestCode, notification)
    }

    fun postUpcomingNotification(payload: AlarmTriggerPayload) {
        val openAppIntent = PendingIntent.getActivity(
            context,
            payload.requestCode + 5000,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val delay10 = actionBroadcast(AlarmReceiver.ACTION_DELAY, payload, extraMinutes = 10, salt = 31)
        val delay30 = actionBroadcast(AlarmReceiver.ACTION_DELAY, payload, extraMinutes = 30, salt = 32)
        val skip = actionBroadcast(AlarmReceiver.ACTION_SKIP, payload, salt = 33)

        val label = if (payload.entryType == EntryType.ALARM) "Upcoming Alarm" else "Upcoming Reminder"
        val notification = NotificationCompat.Builder(context, CHANNEL_UPCOMING)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$label: ${payload.title}")
            .setContentText("${payload.templateName} • at ${payload.formattedTime}")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Delay +10m", delay10)
            .addAction(0, "Delay +30m", delay30)
            .addAction(0, "Skip Today", skip)
            .build()

        manager.notify(payload.upcomingNotificationId, notification)
    }

    fun cancelNotification(id: Int) {
        manager.cancel(id)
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
