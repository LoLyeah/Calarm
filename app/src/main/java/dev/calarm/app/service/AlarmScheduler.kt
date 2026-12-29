package dev.calarm.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.MainActivity
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.VibrationPattern
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

data class AlarmTriggerPayload(
    val requestCode: Int,
    val templateId: String,
    val templateName: String,
    val accentColorArgb: Long,
    val itemId: String,
    val scheduledDateIso: String,
    val title: String,
    val note: String,
    val formattedTime: String,
    val entryType: EntryType,
    val alertMode: AlertMode,
    val vibrationPattern: VibrationPattern,
    val ringtoneUri: String?,
    val crescendoEnabled: Boolean,
    val snoozeMinutes: Int,
    val maxSnoozeCount: Int,
    val snoozeCountUsed: Int,
    val dismissChallenge: DismissChallenge
) {
    val upcomingNotificationId: Int get() = (requestCode xor 0x5A5A5) and 0x7FFFFFFF

    fun writeToIntent(intent: Intent) {
        intent.putExtra(KEY_REQUEST_CODE, requestCode)
        intent.putExtra(KEY_TEMPLATE_ID, templateId)
        intent.putExtra(KEY_TEMPLATE_NAME, templateName)
        intent.putExtra(KEY_ACCENT_COLOR, accentColorArgb)
        intent.putExtra(KEY_ITEM_ID, itemId)
        intent.putExtra(KEY_DATE_ISO, scheduledDateIso)
        intent.putExtra(KEY_TITLE, title)
        intent.putExtra(KEY_NOTE, note)
        intent.putExtra(KEY_FORMATTED_TIME, formattedTime)
        intent.putExtra(KEY_ENTRY_TYPE, entryType.name)
        intent.putExtra(KEY_ALERT_MODE, alertMode.name)
        intent.putExtra(KEY_VIB_PATTERN, vibrationPattern.name)
        intent.putExtra(KEY_RINGTONE_URI, ringtoneUri)
        intent.putExtra(KEY_CRESCENDO, crescendoEnabled)
        intent.putExtra(KEY_SNOOZE_MIN, snoozeMinutes)
        intent.putExtra(KEY_MAX_SNOOZE, maxSnoozeCount)
        intent.putExtra(KEY_SNOOZE_USED, snoozeCountUsed)
        intent.putExtra(KEY_DISMISS_CHALLENGE, dismissChallenge.name)
    }

    companion object {
        private const val KEY_REQUEST_CODE = "calarm_req_code"
        private const val KEY_TEMPLATE_ID = "calarm_tpl_id"
        private const val KEY_TEMPLATE_NAME = "calarm_tpl_name"
        private const val KEY_ACCENT_COLOR = "calarm_accent"
        private const val KEY_ITEM_ID = "calarm_item_id"
        private const val KEY_DATE_ISO = "calarm_date_iso"
        private const val KEY_TITLE = "calarm_title"
        private const val KEY_NOTE = "calarm_note"
        private const val KEY_FORMATTED_TIME = "calarm_fmt_time"
        private const val KEY_ENTRY_TYPE = "calarm_entry_type"
        private const val KEY_ALERT_MODE = "calarm_alert_mode"
        private const val KEY_VIB_PATTERN = "calarm_vib_pattern"
        private const val KEY_RINGTONE_URI = "calarm_ringtone_uri"
        private const val KEY_CRESCENDO = "calarm_crescendo"
        private const val KEY_SNOOZE_MIN = "calarm_snooze_min"
        private const val KEY_MAX_SNOOZE = "calarm_max_snooze"
        private const val KEY_SNOOZE_USED = "calarm_snooze_used"
        private const val KEY_DISMISS_CHALLENGE = "calarm_challenge"

        private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun fromInstance(instance: ResolvedAlarmInstance): AlarmTriggerPayload = AlarmTriggerPayload(
            requestCode = instance.requestCode,
            templateId = instance.template.id,
            templateName = instance.template.name,
            accentColorArgb = instance.template.accentColorArgb,
            itemId = instance.item.id,
            scheduledDateIso = instance.scheduledDate.toString(),
            title = instance.item.title,
            note = instance.item.note,
            formattedTime = instance.effectiveTime.format(timeFormatter),
            entryType = instance.item.entryType,
            alertMode = instance.item.alertMode,
            vibrationPattern = instance.item.vibrationPattern,
            ringtoneUri = instance.item.ringtoneUri,
            crescendoEnabled = instance.item.crescendoEnabled,
            snoozeMinutes = instance.item.snoozeDurationMin,
            maxSnoozeCount = instance.item.maxSnoozeCount,
            snoozeCountUsed = instance.snoozeCountUsed,
            dismissChallenge = instance.item.dismissChallenge
        )

        fun fromIntent(intent: Intent): AlarmTriggerPayload? {
            val itemId = intent.getStringExtra(KEY_ITEM_ID) ?: return null
            val dateIso = intent.getStringExtra(KEY_DATE_ISO) ?: return null
            return AlarmTriggerPayload(
                requestCode = intent.getIntExtra(KEY_REQUEST_CODE, itemId.hashCode() and 0x7FFFFFFF),
                templateId = intent.getStringExtra(KEY_TEMPLATE_ID).orEmpty(),
                templateName = intent.getStringExtra(KEY_TEMPLATE_NAME).orEmpty(),
                accentColorArgb = intent.getLongExtra(KEY_ACCENT_COLOR, 0xFF6B8AFF),
                itemId = itemId,
                scheduledDateIso = dateIso,
                title = intent.getStringExtra(KEY_TITLE) ?: "Calarm",
                note = intent.getStringExtra(KEY_NOTE).orEmpty(),
                formattedTime = intent.getStringExtra(KEY_FORMATTED_TIME) ?: "",
                entryType = intent.getStringExtra(KEY_ENTRY_TYPE)
                    ?.let { runCatching { EntryType.valueOf(it) }.getOrNull() }
                    ?: EntryType.ALARM,
                alertMode = intent.getStringExtra(KEY_ALERT_MODE)
                    ?.let { runCatching { AlertMode.valueOf(it) }.getOrNull() }
                    ?: AlertMode.SOUND_AND_VIBRATE,
                vibrationPattern = intent.getStringExtra(KEY_VIB_PATTERN)
                    ?.let { runCatching { VibrationPattern.valueOf(it) }.getOrNull() }
                    ?: VibrationPattern.ESCALATING,
                ringtoneUri = intent.getStringExtra(KEY_RINGTONE_URI),
                crescendoEnabled = intent.getBooleanExtra(KEY_CRESCENDO, true),
                snoozeMinutes = intent.getIntExtra(KEY_SNOOZE_MIN, 10),
                maxSnoozeCount = intent.getIntExtra(KEY_MAX_SNOOZE, 3),
                snoozeCountUsed = intent.getIntExtra(KEY_SNOOZE_USED, 0),
                dismissChallenge = intent.getStringExtra(KEY_DISMISS_CHALLENGE)
                    ?.let { runCatching { DismissChallenge.valueOf(it) }.getOrNull() }
                    ?: DismissChallenge.SLIDE
            )
        }
    }
}

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    private val prefs by lazy {
        context.getSharedPreferences("calarm_scheduled_codes", Context.MODE_PRIVATE)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleUpcoming(upcoming: List<ResolvedAlarmInstance>) {
        cancelPreviouslyScheduled()

        val nowMs = System.currentTimeMillis()
        val window = upcoming.take(MAX_SCHEDULED_SLOTS)
        val newMainCodes = mutableSetOf<String>()
        val newPreCodes = mutableSetOf<String>()

        val exactAllowed = canScheduleExactAlarms()

        for (instance in window) {
            val payload = AlarmTriggerPayload.fromInstance(instance)
            val mainIntent = buildPendingIntent(AlarmReceiver.ACTION_ALARM_TRIGGER, payload, payload.requestCode)
            newMainCodes += payload.requestCode.toString()

            if (instance.item.entryType == EntryType.ALARM && exactAllowed) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val info = AlarmManager.AlarmClockInfo(instance.effectiveEpochMs, showIntent)
                alarmManager.setAlarmClock(info, mainIntent)
            } else if (exactAllowed) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    instance.effectiveEpochMs,
                    mainIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    instance.effectiveEpochMs,
                    mainIntent
                )
            }

            // Schedule pre-ring notification for quick Delay / Skip actions
            if (instance.item.preNotifyMinutes > 0 && !instance.isSnoozed) {
                val preTriggerMs = instance.effectiveEpochMs - instance.item.preNotifyMinutes * 60_000L
                if (preTriggerMs > nowMs + 15_000L) {
                    val preCode = (payload.requestCode xor 0x33333) and 0x7FFFFFFF
                    val preIntent = buildPendingIntent(AlarmReceiver.ACTION_PRE_NOTIFY, payload, preCode)
                    newPreCodes += preCode.toString()
                    if (exactAllowed) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            preTriggerMs,
                            preIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            preTriggerMs,
                            preIntent
                        )
                    }
                }
            }
        }

        prefs.edit()
            .putStringSet(KEY_MAIN_CODES, newMainCodes)
            .putStringSet(KEY_PRE_CODES, newPreCodes)
            .apply()
    }

    private fun cancelPreviouslyScheduled() {
        val oldMain = prefs.getStringSet(KEY_MAIN_CODES, emptySet()).orEmpty()
        for (raw in oldMain) {
            val code = raw.toIntOrNull() ?: continue
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmReceiver.ACTION_ALARM_TRIGGER
                },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }

        val oldPre = prefs.getStringSet(KEY_PRE_CODES, emptySet()).orEmpty()
        for (raw in oldPre) {
            val code = raw.toIntOrNull() ?: continue
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmReceiver.ACTION_PRE_NOTIFY
                },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun buildPendingIntent(
        action: String,
        payload: AlarmTriggerPayload,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            payload.writeToIntent(this)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val MAX_SCHEDULED_SLOTS = 12
        private const val KEY_MAIN_CODES = "main_codes"
        private const val KEY_PRE_CODES = "pre_codes"
    }
}
