package dev.calarm.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.AndroidEntryPoint
import dev.calarm.app.data.repository.CalarmRepository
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
            ACTION_ALARM_TRIGGER -> {
                if (payload != null) {
                    val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                        payload.writeToIntent(this)
                    }
                    ContextCompat.startForegroundService(context, serviceIntent)
                }
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        repository.rescheduleAll()
                    } finally {
                        pending.finish()
                    }
                }
            }

            ACTION_PRE_NOTIFY -> {
                if (payload != null) {
                    notificationHelper.ensureChannels()
                    notificationHelper.postUpcomingNotification(payload)
                    val pending = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            repository.rescheduleAll()
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            ACTION_DISMISS_LIVE_ISLAND -> {
                liveIslandManager.clearCapsule()
            }

            ACTION_DISMISS -> {
                AlarmRingingService.stop(context)
                if (payload != null) {
                    notificationHelper.cancelNotification(payload.requestCode)
                    notificationHelper.cancelNotification(payload.upcomingNotificationId)
                }
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        repository.rescheduleAll()
                    } finally {
                        pending.finish()
                    }
                }
            }

            ACTION_SNOOZE -> {
                AlarmRingingService.stop(context)
                if (payload != null) {
                    val mins = intent.getIntExtra(EXTRA_MINUTES, payload.snoozeMinutes)
                    notificationHelper.cancelNotification(payload.requestCode)
                    val pending = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            val date = runCatching { LocalDate.parse(payload.scheduledDateIso) }
                                .getOrDefault(LocalDate.now())
                            repository.snoozeItem(payload.itemId, date, mins)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }

            ACTION_DELAY -> {
                if (payload != null) {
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
            }

            ACTION_SKIP -> {
                if (payload != null) {
                    notificationHelper.cancelNotification(payload.upcomingNotificationId)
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
            }
        }
    }

    companion object {
        const val ACTION_ALARM_TRIGGER = "dev.calarm.app.action.ALARM_TRIGGER"
        const val ACTION_PRE_NOTIFY = "dev.calarm.app.action.PRE_NOTIFY"
        const val ACTION_DISMISS = "dev.calarm.app.action.DISMISS"
        const val ACTION_SNOOZE = "dev.calarm.app.action.SNOOZE"
        const val ACTION_DELAY = "dev.calarm.app.action.DELAY"
        const val ACTION_SKIP = "dev.calarm.app.action.SKIP"
        const val ACTION_DISMISS_LIVE_ISLAND = "dev.calarm.app.action.DISMISS_LIVE_ISLAND"
        const val EXTRA_MINUTES = "calarm_extra_minutes"
    }
}
