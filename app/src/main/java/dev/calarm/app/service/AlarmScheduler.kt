package dev.calarm.app.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.MainActivity
import dev.calarm.app.data.local.CalarmDao
import dev.calarm.app.data.local.toDomain
import dev.calarm.app.data.local.toEntity
import dev.calarm.app.data.local.toExistingRecord
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EffectiveAlertPolicy
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TriggerKind
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import dev.calarm.app.domain.scheduler.PlannedTrigger
import dev.calarm.app.domain.scheduler.TriggerPlanner
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

private val payloadJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    isLenient = true
}

@Serializable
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
    val dismissChallenge: DismissChallenge,
    val priorityTier: PriorityTier = PriorityTier.HIGH,
    val priorityProfileId: String? = null,
    val priorityProfileName: String? = null,
    val priorityProfileAccentArgb: Long? = null,
    val effectivePolicy: EffectiveAlertPolicy? = null,
    val targetTriggerEpochMs: Long = 0L,
    val preReminderLeadMinutes: Int = 0,
    val safetyNetAttempt: Int = 0,
    val isSafetyNetRetrigger: Boolean = false
) {
    val instanceKey: String get() = "${itemId}_$scheduledDateIso"
    val upcomingNotificationId: Int get() = (requestCode xor 0x5A5A5) and 0x7FFFFFFF

    val resolvedPolicy: EffectiveAlertPolicy
        get() = effectivePolicy ?: EffectiveAlertPolicyResolver.resolve(
            item = TemplateItem(
                id = itemId,
                templateId = templateId,
                title = title,
                note = note,
                entryType = entryType,
                hour = 0,
                minute = 0,
                alertMode = alertMode,
                vibrationPattern = vibrationPattern,
                ringtoneUri = ringtoneUri,
                crescendoEnabled = crescendoEnabled,
                snoozeDurationMin = snoozeMinutes,
                maxSnoozeCount = maxSnoozeCount,
                dismissChallenge = dismissChallenge,
                priorityTier = priorityTier,
                useGlobalTierDefaults = false,
                overrides = ItemPriorityOverrides(
                    alertMode = alertMode,
                    vibrationPattern = vibrationPattern,
                    ringtoneUri = ringtoneUri,
                    crescendoEnabled = crescendoEnabled,
                    snoozeDurationMin = snoozeMinutes,
                    maxSnoozeCount = maxSnoozeCount,
                    highDismissChallenge = dismissChallenge
                )
            )
        )

    fun toJson(): String = payloadJson.encodeToString(serializer(), this)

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
        intent.putExtra(KEY_PRIORITY_TIER, priorityTier.name)
        priorityProfileId?.let { intent.putExtra(KEY_PRIORITY_PROFILE_ID, it) }
        priorityProfileName?.let { intent.putExtra(KEY_PRIORITY_PROFILE_NAME, it) }
        priorityProfileAccentArgb?.let { intent.putExtra(KEY_PRIORITY_PROFILE_ACCENT, it) }
        effectivePolicy?.let { policy ->
            intent.putExtra(
                KEY_POLICY_JSON,
                payloadJson.encodeToString(EffectiveAlertPolicy.serializer(), policy)
            )
        }
        intent.putExtra(KEY_TARGET_EPOCH_MS, targetTriggerEpochMs)
        intent.putExtra(KEY_PRE_LEAD_MIN, preReminderLeadMinutes)
        intent.putExtra(KEY_SAFETY_NET_ATTEMPT, safetyNetAttempt)
        intent.putExtra(KEY_IS_RETRIGGER, isSafetyNetRetrigger)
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
        private const val KEY_PRIORITY_TIER = "calarm_priority_tier"
        private const val KEY_PRIORITY_PROFILE_ID = "calarm_priority_profile_id"
        private const val KEY_PRIORITY_PROFILE_NAME = "calarm_priority_profile_name"
        private const val KEY_PRIORITY_PROFILE_ACCENT = "calarm_priority_profile_accent"
        private const val KEY_POLICY_JSON = "calarm_policy_json"
        private const val KEY_TARGET_EPOCH_MS = "calarm_target_epoch_ms"
        private const val KEY_PRE_LEAD_MIN = "calarm_pre_lead_min"
        private const val KEY_SAFETY_NET_ATTEMPT = "calarm_safety_net_attempt"
        private const val KEY_IS_RETRIGGER = "calarm_is_retrigger"

        private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun fromJson(raw: String): AlarmTriggerPayload? {
            if (raw.isBlank()) return null
            return runCatching { payloadJson.decodeFromString(serializer(), raw) }.getOrNull()
        }

        fun fromInstance(
            instance: ResolvedAlarmInstance,
            requestCode: Int = instance.requestCode,
            preReminderLeadMinutes: Int = 0,
            safetyNetAttempt: Int = 0,
            isSafetyNetRetrigger: Boolean = false
        ): AlarmTriggerPayload {
            val policy = instance.effectivePolicy
            return AlarmTriggerPayload(
                requestCode = requestCode,
                templateId = instance.template.id,
                templateName = instance.template.name,
                accentColorArgb = instance.template.accentColorArgb,
                itemId = instance.item.id,
                scheduledDateIso = instance.scheduledDate.toString(),
                title = instance.item.title,
                note = instance.item.note,
                formattedTime = instance.effectiveTime.format(timeFormatter),
                entryType = if (policy.tier == PriorityTier.LOW) EntryType.REMINDER else EntryType.ALARM,
                alertMode = policy.alertMode,
                vibrationPattern = policy.vibrationPattern,
                ringtoneUri = policy.ringtoneUri,
                crescendoEnabled = policy.crescendoEnabled,
                snoozeMinutes = policy.snoozeDurationMin,
                maxSnoozeCount = policy.maxSnoozeCount,
                snoozeCountUsed = instance.snoozeCountUsed,
                dismissChallenge = policy.highDismissChallenge,
                priorityTier = policy.tier,
                priorityProfileId = policy.priorityProfileId,
                priorityProfileName = policy.priorityProfileName,
                priorityProfileAccentArgb = policy.priorityProfileAccentArgb,
                effectivePolicy = policy,
                targetTriggerEpochMs = instance.effectiveEpochMs,
                preReminderLeadMinutes = preReminderLeadMinutes,
                safetyNetAttempt = safetyNetAttempt,
                isSafetyNetRetrigger = isSafetyNetRetrigger
            )
        }

        fun fromTierPreview(
            tier: PriorityTier,
            accentColorArgb: Long,
            prioritySettings: PrioritySettings,
            formattedTime: String
        ): AlarmTriggerPayload {
            val previewItem = TemplateItem(
                id = "preview_${tier.name.lowercase()}",
                templateId = "preview",
                title = "${tier.displayName} Priority Preview",
                note = when (tier) {
                    PriorityTier.LOW -> "Standard quiet reminder notification"
                    PriorityTier.MEDIUM -> "Persistent vibration until manually turned off"
                    PriorityTier.HIGH -> "Full-screen alarm with looping audio & vibration"
                    PriorityTier.VERY_HIGH -> "Escalating takeover with anti-ignore safety net"
                },
                hour = 7,
                minute = 0,
                priorityTier = tier,
                useGlobalTierDefaults = true
            )
            val policy = EffectiveAlertPolicyResolver.resolve(previewItem, prioritySettings)
            return AlarmTriggerPayload(
                requestCode = 999900 + tier.rank,
                templateId = "preview",
                templateName = "Calarm Preview",
                accentColorArgb = accentColorArgb,
                itemId = previewItem.id,
                scheduledDateIso = LocalDate.now().toString(),
                title = previewItem.title,
                note = previewItem.note,
                formattedTime = formattedTime,
                entryType = if (tier == PriorityTier.LOW) EntryType.REMINDER else EntryType.ALARM,
                alertMode = policy.alertMode,
                vibrationPattern = policy.vibrationPattern,
                ringtoneUri = policy.ringtoneUri,
                crescendoEnabled = policy.crescendoEnabled,
                snoozeMinutes = policy.snoozeDurationMin,
                maxSnoozeCount = policy.maxSnoozeCount,
                snoozeCountUsed = 0,
                dismissChallenge = policy.highDismissChallenge,
                priorityTier = tier,
                priorityProfileId = policy.priorityProfileId,
                priorityProfileName = policy.priorityProfileName,
                priorityProfileAccentArgb = policy.priorityProfileAccentArgb,
                effectivePolicy = policy,
                targetTriggerEpochMs = System.currentTimeMillis()
            )
        }

        fun fromProfilePreview(
            profile: PriorityProfile,
            prioritySettings: PrioritySettings,
            formattedTime: String,
            fallbackAccentColorArgb: Long = profile.accentColorArgb
        ): AlarmTriggerPayload {
            val tier = profile.baseTier
            val previewItem = TemplateItem(
                id = "preview_${profile.id}",
                templateId = "preview",
                title = if (profile.isBuiltIn) {
                    "${tier.displayName} Priority Preview"
                } else {
                    "${profile.name} Preview"
                },
                note = when (tier) {
                    PriorityTier.LOW -> "Standard quiet reminder notification"
                    PriorityTier.MEDIUM -> "Persistent vibration until manually turned off"
                    PriorityTier.HIGH -> "Full-screen alarm with looping audio & vibration"
                    PriorityTier.VERY_HIGH -> "Escalating takeover with anti-ignore safety net"
                },
                hour = 7,
                minute = 0,
                priorityTier = tier,
                priorityProfileId = profile.id,
                useGlobalTierDefaults = true
            )
            val policy = EffectiveAlertPolicyResolver.resolve(
                item = previewItem,
                settings = prioritySettings,
                priorityProfilesById = mapOf(profile.id to profile)
            )
            val accent = if (profile.isBuiltIn) {
                PriorityProfile.ensureOpaqueColor(fallbackAccentColorArgb)
            } else {
                PriorityProfile.ensureOpaqueColor(profile.accentColorArgb)
            }
            val requestCode = if (profile.isBuiltIn) {
                999900 + tier.rank
            } else {
                999910 + (profile.id.hashCode() and 0x0FFF)
            }
            return AlarmTriggerPayload(
                requestCode = requestCode,
                templateId = "preview",
                templateName = "Calarm Preview",
                accentColorArgb = accent,
                itemId = previewItem.id,
                scheduledDateIso = LocalDate.now().toString(),
                title = previewItem.title,
                note = previewItem.note,
                formattedTime = formattedTime,
                entryType = if (tier == PriorityTier.LOW) EntryType.REMINDER else EntryType.ALARM,
                alertMode = policy.alertMode,
                vibrationPattern = policy.vibrationPattern,
                ringtoneUri = policy.ringtoneUri,
                crescendoEnabled = policy.crescendoEnabled,
                snoozeMinutes = policy.snoozeDurationMin,
                maxSnoozeCount = policy.maxSnoozeCount,
                snoozeCountUsed = 0,
                dismissChallenge = policy.highDismissChallenge,
                priorityTier = tier,
                priorityProfileId = policy.priorityProfileId,
                priorityProfileName = policy.priorityProfileName,
                priorityProfileAccentArgb = policy.priorityProfileAccentArgb,
                effectivePolicy = policy,
                targetTriggerEpochMs = System.currentTimeMillis()
            )
        }

        fun fromIntent(intent: Intent): AlarmTriggerPayload? {
            val itemId = intent.getStringExtra(KEY_ITEM_ID) ?: return null
            val dateIso = intent.getStringExtra(KEY_DATE_ISO) ?: return null
            val entryType = intent.getStringExtra(KEY_ENTRY_TYPE)
                ?.let { runCatching { EntryType.valueOf(it) }.getOrNull() }
                ?: EntryType.ALARM
            val alertMode = intent.getStringExtra(KEY_ALERT_MODE)
                ?.let { runCatching { AlertMode.valueOf(it) }.getOrNull() }
                ?: AlertMode.SOUND_AND_VIBRATE
            val parsedPolicy = intent.getStringExtra(KEY_POLICY_JSON)
                ?.takeIf { it.isNotBlank() }
                ?.let { raw ->
                    runCatching { payloadJson.decodeFromString(EffectiveAlertPolicy.serializer(), raw) }.getOrNull()
                }
            val parsedTier = intent.getStringExtra(KEY_PRIORITY_TIER)
                ?.let { runCatching { PriorityTier.valueOf(it) }.getOrNull() }
                ?: parsedPolicy?.tier
                ?: EffectiveAlertPolicyResolver.inferTierFromLegacy(entryType, alertMode)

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
                entryType = entryType,
                alertMode = alertMode,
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
                    ?: DismissChallenge.SLIDE,
                priorityTier = parsedTier,
                priorityProfileId = intent.getStringExtra(KEY_PRIORITY_PROFILE_ID) ?: parsedPolicy?.priorityProfileId,
                priorityProfileName = intent.getStringExtra(KEY_PRIORITY_PROFILE_NAME) ?: parsedPolicy?.priorityProfileName,
                priorityProfileAccentArgb = if (intent.hasExtra(KEY_PRIORITY_PROFILE_ACCENT)) {
                    intent.getLongExtra(KEY_PRIORITY_PROFILE_ACCENT, 0xFF6B8AFFL)
                } else {
                    parsedPolicy?.priorityProfileAccentArgb
                },
                effectivePolicy = parsedPolicy,
                targetTriggerEpochMs = intent.getLongExtra(KEY_TARGET_EPOCH_MS, 0L),
                preReminderLeadMinutes = intent.getIntExtra(KEY_PRE_LEAD_MIN, 0),
                safetyNetAttempt = intent.getIntExtra(KEY_SAFETY_NET_ATTEMPT, 0),
                isSafetyNetRetrigger = intent.getBooleanExtra(KEY_IS_RETRIGGER, false)
            )
        }
    }
}

@Singleton
class AlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: CalarmDao,
    private val directBootSnapshotStore: DirectBootSnapshotStore
) {
    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    private val syncMutex = Mutex()
    private val syncedContentHashes = mutableMapOf<String, Int>()
    private var lastSyncedExactAllowed: Boolean? = null

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun scheduleUpcoming(
        upcoming: List<ResolvedAlarmInstance>,
        forceReRegisterAll: Boolean = false
    ) {
        val safetyNets = dao.getAllSafetyNets().map { it.toDomain() }
        syncSchedule(
            upcoming = upcoming,
            activeSafetyNets = safetyNets,
            forceReRegisterAll = forceReRegisterAll
        )
    }

    suspend fun syncSchedule(
        upcoming: List<ResolvedAlarmInstance>,
        activeSafetyNets: List<SafetyNetState>,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        forceReRegisterAll: Boolean = false,
        liveIslandWindow: LiveIslandWindow = LiveIslandWindow.OFF
    ) {
        syncMutex.withLock {
        val exactAllowed = canScheduleExactAlarms()
        val effectiveForce = forceReRegisterAll ||
            (lastSyncedExactAllowed != null && lastSyncedExactAllowed != exactAllowed)

        val existingRecords = dao.getAllScheduledTriggers().map { entity ->
            entity.toExistingRecord().copy(contentHash = syncedContentHashes[entity.triggerId])
        }
        val planned = TriggerPlanner.plan(
            nowEpochMs = nowEpochMs,
            zoneId = zoneId,
            upcomingInstances = upcoming,
            activeSafetyNets = activeSafetyNets,
            existingTriggers = existingRecords,
            liveIslandWindow = liveIslandWindow
        )
        val diff = TriggerPlanner.diff(
            existing = existingRecords,
            planned = planned,
            forceReRegisterAll = effectiveForce
        )

        for (stale in diff.toCancel) {
            cancelPendingTrigger(stale.action, stale.requestCode)
            syncedContentHashes.remove(stale.triggerId)
        }

        val payloadByTriggerId = mutableMapOf<String, AlarmTriggerPayload?>()
        val plannedById = planned.associateBy { it.triggerId }

        for (trigger in planned) {
            payloadByTriggerId[trigger.triggerId] = buildPayloadForTrigger(trigger)
        }

        for (trigger in diff.toSchedule) {
            val payload = payloadByTriggerId[trigger.triggerId]
            scheduleSingleTrigger(trigger, payload, exactAllowed)
            syncedContentHashes[trigger.triggerId] = trigger.contentHash
        }

        for (record in diff.unchanged) {
            val trigger = plannedById[record.triggerId] ?: continue
            val payload = payloadByTriggerId[trigger.triggerId]
            val existingPi = PendingIntent.getBroadcast(
                context,
                trigger.requestCode,
                Intent(context, AlarmReceiver::class.java).apply {
                    action = trigger.action
                },
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existingPi == null) {
                scheduleSingleTrigger(trigger, payload, exactAllowed)
            } else {
                val refreshIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = trigger.action
                    payload?.writeToIntent(this)
                }
                PendingIntent.getBroadcast(
                    context,
                    trigger.requestCode,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            syncedContentHashes[trigger.triggerId] = trigger.contentHash
        }

        val toScheduleIds = diff.toSchedule.mapTo(mutableSetOf()) { it.triggerId }
        val toDeleteIds = diff.toCancel.map { it.triggerId }.filterNot { it in toScheduleIds }
        dao.syncScheduledTriggers(
            toDeleteIds = toDeleteIds,
            toUpsert = diff.toSchedule.map { it.toEntity() }
        )
        lastSyncedExactAllowed = exactAllowed

        val directBootRecords = planned.map { trigger ->
            DirectBootTriggerRecord(
                triggerId = trigger.triggerId,
                requestCode = trigger.requestCode,
                triggerEpochMs = trigger.triggerEpochMs,
                action = trigger.action,
                useAlarmClock = trigger.useAlarmClock,
                payload = payloadByTriggerId[trigger.triggerId]
            )
        }
        directBootSnapshotStore.saveSnapshot(directBootRecords, nowEpochMs)
        }
    }

    private fun buildPayloadForTrigger(trigger: PlannedTrigger): AlarmTriggerPayload? = when (trigger.kind) {
        TriggerKind.HORIZON_REFILL -> null

        TriggerKind.SAFETY_NET_RETRIGGER -> {
            val safetyNet = trigger.safetyNetState
            val decoded = safetyNet?.payloadSnapshotJson?.let { AlarmTriggerPayload.fromJson(it) }
            decoded?.copy(
                requestCode = trigger.requestCode,
                targetTriggerEpochMs = trigger.triggerEpochMs,
                safetyNetAttempt = trigger.safetyNetAttempt,
                isSafetyNetRetrigger = true
            )
        }

        TriggerKind.MAIN,
        TriggerKind.PRE_REMINDER,
        TriggerKind.LIVE_COUNTDOWN_START -> {
            trigger.instance?.let { inst ->
                AlarmTriggerPayload.fromInstance(
                    instance = inst,
                    requestCode = trigger.requestCode,
                    preReminderLeadMinutes = trigger.preReminderLeadMinutes
                )
            }
        }
    }

    private fun scheduleSingleTrigger(
        trigger: PlannedTrigger,
        payload: AlarmTriggerPayload?,
        exactAllowed: Boolean
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = trigger.action
            payload?.writeToIntent(this)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            trigger.requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            when {
                trigger.kind == TriggerKind.HORIZON_REFILL -> {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        trigger.triggerEpochMs,
                        pendingIntent
                    )
                }

                trigger.useAlarmClock && exactAllowed -> {
                    val showIntent = PendingIntent.getActivity(
                        context,
                        0,
                        Intent(context, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val info = AlarmManager.AlarmClockInfo(trigger.triggerEpochMs, showIntent)
                    alarmManager.setAlarmClock(info, pendingIntent)
                }

                exactAllowed -> {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        trigger.triggerEpochMs,
                        pendingIntent
                    )
                }

                else -> {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        trigger.triggerEpochMs,
                        pendingIntent
                    )
                }
            }
        }
    }

    private fun cancelPendingTrigger(action: String, requestCode: Int) {
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, AlarmReceiver::class.java).apply {
                this.action = action
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            runCatching { alarmManager.cancel(pi) }
            pi.cancel()
        }
    }
}
