package dev.calarm.app.domain.transfer

import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class TemplateTransferFormat(
    val extension: String,
    val mimeType: String,
    val displayName: String
) {
    JSON("calarm.json", "application/json", "JSON (.calarm.json)"),
    XML("calarm.xml", "application/xml", "XML (.calarm.xml)")
}

enum class ImportConflictStrategy {
    IMPORT_AS_COPY,
    REPLACE_EXISTING
}

@Serializable
data class TemplateExportBundle(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: String = Instant.now().toString(),
    val app: String = "Calarm",
    val priorityDefaults: PrioritySettings? = null,
    val templates: List<ExportedTemplate>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

@Serializable
data class ExportedTemplate(
    val name: String,
    val description: String = "",
    val icon: String = "schedule",
    val accentColor: String = "#6B8AFF",
    val enabled: Boolean = true,
    val isOverlay: Boolean = false,
    val priority: Int = 0,
    val schedule: ExportedSchedule = ExportedSchedule(),
    val items: List<ExportedItem> = emptyList()
)

@Serializable
data class ExportedSchedule(
    val type: String = ScheduleType.WEEKLY.name,
    val daysOfWeek: List<String> = emptyList(),
    val intervalDays: Int = 1,
    val anchorDate: String? = null,
    val specificDates: List<String> = emptyList()
)

@Serializable
data class ExportedVeryHighConfig(
    val escalationDelaySec: Int = 30,
    val rampDurationSec: Int = 60,
    val initialVolumeFraction: Float = 0.30f,
    val maxVolumeFraction: Float = 1.0f,
    val boostAlarmStream: Boolean = true,
    val minStreamPct: Int = 85,
    val bypassDnd: Boolean = true,
    val escalateVibration: Boolean = true,
    val dismissalMode: String = VeryHighDismissalMode.PRESS_AND_HOLD.name,
    val holdSec: Int = 3,
    val confirmationPhrase: String = "ON IT",
    val mathProblemCount: Int = 1,
    val patternNodeCount: Int = 4,
    val safetyNetEnabled: Boolean = true,
    val safetyNetIntervalMin: Int = 4,
    val safetyNetMaxRetriggers: Int = 6,
    val ringCycleTimeoutMin: Int = 5
)

@Serializable
data class ExportedItem(
    val title: String,
    val note: String = "",
    val entryType: String = EntryType.ALARM.name,
    val time: String,
    val enabled: Boolean = true,
    val alertMode: String = AlertMode.SOUND_AND_VIBRATE.name,
    val vibrationPattern: String = VibrationPattern.ESCALATING.name,
    val vibrationIntensity: Float? = null,
    val vibrationTempo: Float? = null,
    val vibrationSharpness: Float? = null,
    val vibrationPrecisionMode: String? = null,
    val customVibrationTimings: List<Long>? = null,
    val customVibrationAmplitudes: List<Int>? = null,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null,
    val crescendo: Boolean = true,
    val allowSnooze: Boolean? = null,
    val snoozeMinutes: Int = 10,
    val maxSnoozes: Int = 3,
    val dismissChallenge: String = DismissChallenge.SLIDE.name,
    val preNotifyMinutes: Int = 15,
    val priorityTier: String? = null,
    val useGlobalTierDefaults: Boolean = true,
    val preReminderMinutes: List<Int>? = null,
    val liveCountdown: Boolean? = null,
    val liveCountdownLeadMinutes: Int? = null,
    val veryHighConfig: ExportedVeryHighConfig? = null
)

data class ImportPreview(
    val format: TemplateTransferFormat,
    val schemaVersion: Int,
    val templates: List<AlarmTemplate>,
    val warnings: List<String> = emptyList(),
    val priorityDefaults: PrioritySettings? = null
)

object TemplateTransferMapper {

    fun sanitizePortableRingtoneUri(uri: String?): String? {
        val trimmed = uri?.trim()?.takeIf { it.isNotBlank() } ?: return null
        return trimmed.takeIf { it.startsWith("calarm://", ignoreCase = true) }
    }

    fun sanitizePortablePrioritySettings(settings: PrioritySettings): PrioritySettings = settings.copy(
        low = sanitizePortableTierProfile(settings.low),
        medium = sanitizePortableTierProfile(settings.medium),
        high = sanitizePortableTierProfile(settings.high),
        veryHigh = sanitizePortableTierProfile(settings.veryHigh)
    )

    private fun sanitizePortableTierProfile(profile: TierDefaultProfile): TierDefaultProfile =
        profile.copy(
            ringtoneUri = sanitizePortableRingtoneUri(profile.ringtoneUri),
            ringtoneTitle = profile.ringtoneTitle?.trim()?.takeIf { it.isNotBlank() }
        )

    fun toExportBundle(
        templates: List<AlarmTemplate>,
        priorityDefaults: PrioritySettings? = null,
        resolvedPrioritySettings: PrioritySettings = priorityDefaults ?: PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): TemplateExportBundle =
        TemplateExportBundle(
            schemaVersion = TemplateExportBundle.CURRENT_SCHEMA_VERSION,
            exportedAt = Instant.now().toString(),
            priorityDefaults = priorityDefaults?.let(::sanitizePortablePrioritySettings),
            templates = templates.map { template ->
                toExportedTemplate(
                    template = template,
                    prioritySettings = resolvedPrioritySettings,
                    priorityProfilesById = priorityProfilesById
                )
            }
        )

    fun toExportedTemplate(
        template: AlarmTemplate,
        prioritySettings: PrioritySettings = PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): ExportedTemplate =
        ExportedTemplate(
            name = template.name,
            description = template.description,
            icon = template.iconName,
            accentColor = argbToHex(template.accentColorArgb),
            enabled = template.isEnabled,
            isOverlay = template.isOverlay,
            priority = template.priority,
            schedule = ExportedSchedule(
                type = template.scheduleType.name,
                daysOfWeek = template.daysOfWeek
                    .sortedBy { it.value }
                    .map { it.name.take(3) },
                intervalDays = template.intervalDays,
                anchorDate = template.anchorDate.toString(),
                specificDates = template.specificDates.sorted().map { it.toString() }
            ),
            items = template.items
                .sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute })
                .map { item ->
                    val policy = EffectiveAlertPolicyResolver.resolve(
                        item = item,
                        settings = prioritySettings,
                        priorityProfilesById = priorityProfilesById
                    )
                    val overrides = if (item.useGlobalTierDefaults) null else item.overrides
                    val overridePre = overrides?.preReminders
                    val overrideVibProfile = overrides?.vibrationProfile?.sanitized()
                    val rawItemRingtoneUri = if (item.useGlobalTierDefaults) {
                        null
                    } else {
                        overrides?.ringtoneUri ?: item.ringtoneUri
                    }
                    val portableItemRingtoneUri = sanitizePortableRingtoneUri(rawItemRingtoneUri)
                    val exportedRingtoneTitle = if (item.useGlobalTierDefaults) {
                        policy.ringtoneTitle
                    } else {
                        overrides?.ringtoneTitle ?: item.ringtoneTitle
                    }
                    val legacyEntryType = if (policy.tier == PriorityTier.LOW) EntryType.REMINDER else EntryType.ALARM
                    val legacyPreNotify = policy.preReminders.leadMinutes.firstOrNull() ?: 0
                    ExportedItem(
                        title = item.title,
                        note = item.note,
                        entryType = legacyEntryType.name,
                        time = "%02d:%02d".format(item.hour, item.minute),
                        enabled = item.isEnabled,
                        alertMode = policy.alertMode.name,
                        vibrationPattern = policy.vibrationPattern.name,
                        vibrationIntensity = overrideVibProfile?.intensityScale,
                        vibrationTempo = overrideVibProfile?.tempoScale,
                        vibrationSharpness = overrideVibProfile?.sharpness,
                        vibrationPrecisionMode = overrideVibProfile?.precisionMode?.name,
                        customVibrationTimings = overrideVibProfile?.customTimingsMs?.takeIf { it.isNotEmpty() },
                        customVibrationAmplitudes = overrideVibProfile?.customAmplitudes?.takeIf { it.isNotEmpty() },
                        ringtoneUri = portableItemRingtoneUri,
                        ringtoneTitle = exportedRingtoneTitle,
                        crescendo = policy.crescendoEnabled,
                        allowSnooze = overrides?.allowSnooze,
                        snoozeMinutes = policy.snoozeDurationMin,
                        maxSnoozes = policy.maxSnoozeCount,
                        dismissChallenge = policy.highDismissChallenge.name,
                        preNotifyMinutes = legacyPreNotify,
                        priorityTier = policy.tier.name,
                        useGlobalTierDefaults = item.useGlobalTierDefaults,
                        preReminderMinutes = overridePre?.leadMinutes,
                        liveCountdown = overridePre?.enableLiveCountdown,
                        liveCountdownLeadMinutes = overridePre?.liveCountdownLeadMinutes,
                        veryHighConfig = overrides?.veryHighConfig?.toExported()
                    )
                }
        )

    fun fromExportBundle(
        bundle: TemplateExportBundle,
        format: TemplateTransferFormat
    ): ImportPreview {
        val warnings = mutableListOf<String>()
        if (bundle.schemaVersion > TemplateExportBundle.CURRENT_SCHEMA_VERSION) {
            warnings += "File uses schema v${bundle.schemaVersion}; some newer fields may be ignored."
        }
        if (bundle.templates.isEmpty()) {
            throw IllegalArgumentException("No templates found in import file.")
        }

        var migratedLegacyV1 = false
        val sanitizedDefaults = bundle.priorityDefaults?.let(::sanitizePortablePrioritySettings)
        val defaultSettings = sanitizedDefaults ?: PrioritySettings()

        if (bundle.priorityDefaults != null) {
            listOf(
                bundle.priorityDefaults.low,
                bundle.priorityDefaults.medium,
                bundle.priorityDefaults.high,
                bundle.priorityDefaults.veryHigh
            ).forEach { tierProfile ->
                val hasCustomTitleOnly = !tierProfile.ringtoneTitle.isNullOrBlank() &&
                    sanitizePortableRingtoneUri(tierProfile.ringtoneUri) == null
                if (hasCustomTitleOnly) {
                    warnings += "Tier '${tierProfile.tier.displayName}' references device sound '${tierProfile.ringtoneTitle}'; re-select it in Settings if needed."
                }
            }
        }

        val domainTemplates = bundle.templates.mapIndexed { idx, exported ->
            val cleanName = exported.name.trim().ifBlank { "Imported Template ${idx + 1}" }
            val templateId = UUID.randomUUID().toString()
            val scheduleType = parseEnumOrDefault(exported.schedule.type, ScheduleType.WEEKLY) {
                warnings += "Unknown schedule type '${exported.schedule.type}' in '$cleanName', defaulted to WEEKLY."
            }
            val days = exported.schedule.daysOfWeek.mapNotNull(::parseDayOfWeek).toSet()
            val dates = exported.schedule.specificDates.mapNotNull { raw ->
                runCatching { LocalDate.parse(raw.trim()) }.getOrNull().also {
                    if (it == null) warnings += "Ignored invalid date '$raw' in '$cleanName'."
                }
            }.toSet()
            val anchor = exported.schedule.anchorDate?.let {
                runCatching { LocalDate.parse(it.trim()) }.getOrNull()
            } ?: LocalDate.now()

            val items = exported.items.mapIndexedNotNull { itemIdx, expItem ->
                val parsedTime = parseTime(expItem.time)
                if (parsedTime == null) {
                    warnings += "Skipped item '${expItem.title}' with invalid time '${expItem.time}'."
                    return@mapIndexedNotNull null
                }
                val (hour, minute) = parsedTime
                val entryType = parseEnumOrDefault(expItem.entryType, EntryType.ALARM)
                val alertMode = parseEnumOrDefault(expItem.alertMode, AlertMode.SOUND_AND_VIBRATE)
                val vibrationPattern = parseEnumOrDefault(expItem.vibrationPattern, VibrationPattern.ESCALATING)
                val dismissChallenge = parseEnumOrDefault(expItem.dismissChallenge, DismissChallenge.SLIDE)
                val snoozeMin = expItem.snoozeMinutes.coerceIn(1, 60)
                val maxSnooze = expItem.maxSnoozes.coerceIn(0, 10)
                val legacyPreNotify = expItem.preNotifyMinutes.coerceIn(0, 1440)
                val portableRingtoneUri = sanitizePortableRingtoneUri(expItem.ringtoneUri)
                val cleanRingtoneTitle = expItem.ringtoneTitle?.trim()?.takeIf { it.isNotBlank() }

                val isLegacyV1Item = bundle.schemaVersion <= 1 || expItem.priorityTier.isNullOrBlank()
                val resolvedTier: PriorityTier
                val resolvedUseGlobalDefaults: Boolean
                val resolvedOverrides: ItemPriorityOverrides?

                if (isLegacyV1Item) {
                    migratedLegacyV1 = true
                    resolvedTier = EffectiveAlertPolicyResolver.inferTierFromLegacy(entryType, alertMode)
                    val profile = defaultSettings.profileFor(resolvedTier)
                    val legacyLeadMinutes = if (legacyPreNotify > 0) {
                        listOf(legacyPreNotify)
                    } else {
                        emptyList()
                    }
                    val legacyPre = if (legacyLeadMinutes != profile.preReminders.leadMinutes) {
                        PreReminderConfig(
                            leadMinutes = legacyLeadMinutes,
                            enableLiveCountdown = false
                        )
                    } else {
                        null
                    }
                    val customAlert = if (resolvedTier == PriorityTier.HIGH && alertMode != profile.alertMode) {
                        alertMode
                    } else {
                        null
                    }
                    val customVib = if (vibrationPattern != profile.vibrationPattern) vibrationPattern else null
                    val customCresc = if (resolvedTier == PriorityTier.HIGH && expItem.crescendo != profile.crescendoEnabled) {
                        expItem.crescendo
                    } else {
                        null
                    }
                    val customSnooze = if (snoozeMin != profile.snoozeDurationMin) snoozeMin else null
                    val customMaxSnooze = if (maxSnooze != profile.maxSnoozeCount) maxSnooze else null
                    val customChallenge = if (resolvedTier == PriorityTier.HIGH && dismissChallenge != profile.highDismissChallenge) {
                        dismissChallenge
                    } else {
                        null
                    }

                    val hasOverrides = legacyPre != null ||
                        customAlert != null ||
                        customVib != null ||
                        customCresc != null ||
                        customSnooze != null ||
                        customMaxSnooze != null ||
                        customChallenge != null ||
                        portableRingtoneUri != null

                    resolvedUseGlobalDefaults = !hasOverrides
                    resolvedOverrides = if (hasOverrides) {
                        ItemPriorityOverrides(
                            preReminders = legacyPre,
                            alertMode = customAlert,
                            vibrationPattern = customVib,
                            ringtoneUri = portableRingtoneUri,
                            ringtoneTitle = if (portableRingtoneUri != null) cleanRingtoneTitle else null,
                            crescendoEnabled = customCresc,
                            snoozeDurationMin = customSnooze,
                            maxSnoozeCount = customMaxSnooze,
                            highDismissChallenge = customChallenge
                        )
                    } else {
                        null
                    }
                } else {
                    resolvedTier = parseEnumOrDefault(expItem.priorityTier, PriorityTier.HIGH) {
                        warnings += "Unknown priorityTier '${expItem.priorityTier}' in '${expItem.title}', defaulted to HIGH."
                    }
                    val profile = defaultSettings.profileFor(resolvedTier)
                    val hasCustomVibProfile = expItem.vibrationIntensity != null ||
                        expItem.vibrationTempo != null ||
                        expItem.vibrationSharpness != null ||
                        !expItem.vibrationPrecisionMode.isNullOrBlank() ||
                        !expItem.customVibrationTimings.isNullOrEmpty()
                    val hasExplicitV2CustomData = expItem.preReminderMinutes != null ||
                        expItem.liveCountdown != null ||
                        expItem.liveCountdownLeadMinutes != null ||
                        expItem.allowSnooze != null ||
                        expItem.veryHighConfig != null ||
                        hasCustomVibProfile ||
                        portableRingtoneUri != null
                    resolvedUseGlobalDefaults = expItem.useGlobalTierDefaults && !hasExplicitV2CustomData

                    if (!resolvedUseGlobalDefaults && cleanRingtoneTitle != null && portableRingtoneUri == null) {
                        warnings += "Item '${expItem.title}' references device sound '$cleanRingtoneTitle'; re-select it after import if needed."
                    }

                    resolvedOverrides = if (!resolvedUseGlobalDefaults) {
                        val preConfig = if (
                            expItem.preReminderMinutes != null ||
                            expItem.liveCountdown != null ||
                            expItem.liveCountdownLeadMinutes != null
                        ) {
                            EffectiveAlertPolicyResolver.sanitizePreReminders(
                                PreReminderConfig(
                                    leadMinutes = expItem.preReminderMinutes ?: profile.preReminders.leadMinutes,
                                    enableLiveCountdown = expItem.liveCountdown ?: profile.preReminders.enableLiveCountdown,
                                    liveCountdownLeadMinutes = expItem.liveCountdownLeadMinutes
                                        ?: profile.preReminders.liveCountdownLeadMinutes
                                ),
                                allowLiveCountdown = resolvedTier == PriorityTier.HIGH || resolvedTier == PriorityTier.VERY_HIGH
                            )
                        } else {
                            null
                        }

                        val vibProfile = if (hasCustomVibProfile) {
                            VariableVibrationProfile(
                                intensityScale = expItem.vibrationIntensity ?: profile.vibrationProfile.intensityScale,
                                tempoScale = expItem.vibrationTempo ?: profile.vibrationProfile.tempoScale,
                                customTimingsMs = expItem.customVibrationTimings ?: emptyList(),
                                customAmplitudes = expItem.customVibrationAmplitudes ?: emptyList(),
                                sharpness = expItem.vibrationSharpness ?: profile.vibrationProfile.sharpness,
                                precisionMode = expItem.vibrationPrecisionMode?.let {
                                    parseEnumOrDefault(it, profile.vibrationProfile.precisionMode)
                                } ?: profile.vibrationProfile.precisionMode
                            ).sanitized()
                        } else {
                            null
                        }

                        val vhConfig = expItem.veryHighConfig?.toDomain()
                        ItemPriorityOverrides(
                            preReminders = preConfig,
                            alertMode = if (resolvedTier == PriorityTier.HIGH) alertMode else null,
                            vibrationPattern = vibrationPattern,
                            vibrationProfile = vibProfile,
                            ringtoneUri = portableRingtoneUri,
                            ringtoneTitle = if (portableRingtoneUri != null) cleanRingtoneTitle else null,
                            crescendoEnabled = expItem.crescendo,
                            allowSnooze = expItem.allowSnooze,
                            snoozeDurationMin = snoozeMin,
                            maxSnoozeCount = maxSnooze,
                            highDismissChallenge = if (resolvedTier == PriorityTier.HIGH) dismissChallenge else null,
                            veryHighConfig = vhConfig
                        )
                    } else {
                        null
                    }
                }

                TemplateItem(
                    id = UUID.randomUUID().toString(),
                    templateId = templateId,
                    title = expItem.title.trim().ifBlank { "Alarm ${itemIdx + 1}" },
                    note = expItem.note.trim(),
                    entryType = entryType,
                    hour = hour,
                    minute = minute,
                    isEnabled = expItem.enabled,
                    alertMode = alertMode,
                    vibrationPattern = vibrationPattern,
                    ringtoneUri = if (resolvedUseGlobalDefaults) null else portableRingtoneUri,
                    ringtoneTitle = cleanRingtoneTitle,
                    crescendoEnabled = expItem.crescendo,
                    snoozeDurationMin = snoozeMin,
                    maxSnoozeCount = maxSnooze,
                    dismissChallenge = dismissChallenge,
                    preNotifyMinutes = legacyPreNotify.coerceAtMost(120),
                    priorityTier = resolvedTier,
                    useGlobalTierDefaults = resolvedUseGlobalDefaults,
                    overrides = resolvedOverrides
                )
            }

            AlarmTemplate(
                id = templateId,
                name = cleanName,
                description = exported.description.trim(),
                iconName = exported.icon.ifBlank { "schedule" },
                accentColorArgb = hexToArgb(exported.accentColor) ?: 0xFF6B8AFF,
                isEnabled = exported.enabled,
                scheduleType = scheduleType,
                daysOfWeek = days,
                intervalDays = exported.schedule.intervalDays.coerceAtLeast(1),
                anchorDate = anchor,
                specificDates = dates,
                isOverlay = exported.isOverlay,
                priority = exported.priority,
                items = items
            )
        }

        if (migratedLegacyV1) {
            warnings += "Imported legacy schema v1 template; mapped to 4-tier priorities."
        }

        return ImportPreview(
            format = format,
            schemaVersion = bundle.schemaVersion,
            templates = domainTemplates,
            warnings = warnings,
            priorityDefaults = sanitizedDefaults
        )
    }

    private fun VeryHighEscalationConfig.toExported(): ExportedVeryHighConfig = ExportedVeryHighConfig(
        escalationDelaySec = escalationDelaySeconds,
        rampDurationSec = rampDurationSeconds,
        initialVolumeFraction = initialVolumeFraction,
        maxVolumeFraction = maxVolumeFraction,
        boostAlarmStream = boostSystemAlarmStream,
        minStreamPct = minSystemAlarmVolumePercent,
        bypassDnd = bypassDndWhenPermitted,
        escalateVibration = escalateVibrationCadence,
        dismissalMode = dismissalMode.name,
        holdSec = holdDurationSeconds,
        confirmationPhrase = confirmationPhrase,
        mathProblemCount = mathProblemCount,
        patternNodeCount = patternNodeCount,
        safetyNetEnabled = safetyNetEnabled,
        safetyNetIntervalMin = safetyNetIntervalMinutes,
        safetyNetMaxRetriggers = safetyNetMaxRetriggers,
        ringCycleTimeoutMin = ringCycleTimeoutMinutes
    )

    private fun ExportedVeryHighConfig.toDomain(): VeryHighEscalationConfig =
        EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(
            VeryHighEscalationConfig(
                escalationDelaySeconds = escalationDelaySec,
                rampDurationSeconds = rampDurationSec,
                initialVolumeFraction = initialVolumeFraction,
                maxVolumeFraction = maxVolumeFraction,
                boostSystemAlarmStream = boostAlarmStream,
                minSystemAlarmVolumePercent = minStreamPct,
                bypassDndWhenPermitted = bypassDnd,
                escalateVibrationCadence = escalateVibration,
                dismissalMode = parseEnumOrDefault(dismissalMode, VeryHighDismissalMode.PRESS_AND_HOLD),
                holdDurationSeconds = holdSec,
                confirmationPhrase = confirmationPhrase,
                mathProblemCount = mathProblemCount,
                patternNodeCount = patternNodeCount,
                safetyNetEnabled = safetyNetEnabled,
                safetyNetIntervalMinutes = safetyNetIntervalMin,
                safetyNetMaxRetriggers = safetyNetMaxRetriggers,
                ringCycleTimeoutMinutes = ringCycleTimeoutMin
            )
        )

    fun argbToHex(argb: Long): String {
        val rgb = argb and 0x00FFFFFFL
        return "#%06X".format(rgb)
    }

    fun hexToArgb(hex: String): Long? {
        val clean = hex.trim().removePrefix("#")
        return when (clean.length) {
            6 -> clean.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> clean.toLongOrNull(16)?.let { 0xFF000000L or (it and 0x00FFFFFFL) }
            else -> null
        }
    }

    private fun parseTime(raw: String): Pair<Int, Int>? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h to m
    }

    private fun parseDayOfWeek(raw: String): DayOfWeek? = when (raw.trim().uppercase().take(3)) {
        "MON" -> DayOfWeek.MONDAY
        "TUE" -> DayOfWeek.TUESDAY
        "WED" -> DayOfWeek.WEDNESDAY
        "THU" -> DayOfWeek.THURSDAY
        "FRI" -> DayOfWeek.FRIDAY
        "SAT" -> DayOfWeek.SATURDAY
        "SUN" -> DayOfWeek.SUNDAY
        else -> null
    }

    private inline fun <reified T : Enum<T>> parseEnumOrDefault(
        raw: String,
        default: T,
        onFallback: () -> Unit = {}
    ): T = enumValues<T>().firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        ?: default.also { onFallback() }
}
