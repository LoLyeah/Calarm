package dev.calarm.app.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull

data class PrioritySettingsDecodeResult(
    val settings: PrioritySettings,
    val recoveredPartially: Boolean
)

object PrioritySettingsCodec {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    fun encode(settings: PrioritySettings): String =
        json.encodeToString(
            PrioritySettings.serializer(),
            settings.copy(schemaVersion = PrioritySettings.CURRENT_SCHEMA_VERSION)
        )

    fun decode(raw: String?): PrioritySettingsDecodeResult {
        if (raw.isNullOrBlank()) {
            return PrioritySettingsDecodeResult(
                settings = PrioritySettings(),
                recoveredPartially = false
            )
        }

        val fastPath = runCatching {
            json.decodeFromString(PrioritySettings.serializer(), raw)
        }.getOrNull()
        if (fastPath != null) {
            return PrioritySettingsDecodeResult(
                settings = fastPath,
                recoveredPartially = false
            )
        }

        val root = runCatching { json.parseToJsonElement(raw) }.getOrNull() as? JsonObject
            ?: return PrioritySettingsDecodeResult(
                settings = PrioritySettings(),
                recoveredPartially = true
            )

        val defaults = PrioritySettings()
        val low = decodeTierProfile(root["low"], defaults.low)
        val medium = decodeTierProfile(root["medium"], defaults.medium)
        val high = decodeTierProfile(root["high"], defaults.high)
        val veryHigh = decodeTierProfile(root["veryHigh"], defaults.veryHigh)
        val version = (root["schemaVersion"] as? JsonPrimitive)?.intOrNull
            ?: PrioritySettings.CURRENT_SCHEMA_VERSION

        return PrioritySettingsDecodeResult(
            settings = PrioritySettings(
                schemaVersion = version,
                low = low,
                medium = medium,
                high = high,
                veryHigh = veryHigh
            ),
            recoveredPartially = true
        )
    }

    fun decodeTierProfileLenient(raw: String?, fallback: TierDefaultProfile): TierDefaultProfile {
        if (raw.isNullOrBlank()) return fallback
        val direct = runCatching {
            json.decodeFromString(TierDefaultProfile.serializer(), raw)
        }.getOrNull()
        if (direct != null) return direct.copy(tier = fallback.tier)

        val element = runCatching { json.parseToJsonElement(raw) }.getOrNull()
        return decodeTierProfile(element, fallback)
    }

    fun encodeTierProfile(profile: TierDefaultProfile): String =
        json.encodeToString(TierDefaultProfile.serializer(), profile)

    private fun decodeTierProfile(
        element: JsonElement?,
        fallback: TierDefaultProfile
    ): TierDefaultProfile {
        if (element == null) return fallback
        val direct = runCatching {
            json.decodeFromJsonElement(TierDefaultProfile.serializer(), element)
        }.getOrNull()
        if (direct != null) return direct.copy(tier = fallback.tier)

        val obj = element as? JsonObject ?: return fallback

        val preReminders = decodePreReminders(obj["preReminders"], fallback.preReminders)
        val alertMode = parseEnum(obj["alertMode"], fallback.alertMode)
        val vibrationPattern = parseEnum(obj["vibrationPattern"], fallback.vibrationPattern)
        val vibrationProfile = decodeVibrationProfile(obj["vibrationProfile"], fallback.vibrationProfile)
        val ringtoneUri = (obj["ringtoneUri"] as? JsonPrimitive)?.takeIf { it.isString }?.content
            ?.takeIf { it.isNotBlank() }
        val ringtoneTitle = if (ringtoneUri != null) {
            (obj["ringtoneTitle"] as? JsonPrimitive)?.takeIf { it.isString }?.content
                ?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val crescendoEnabled = (obj["crescendoEnabled"] as? JsonPrimitive)?.booleanOrNull
            ?: fallback.crescendoEnabled
        val allowSnooze = (obj["allowSnooze"] as? JsonPrimitive)?.booleanOrNull
            ?: fallback.allowSnooze
        val snoozeDurationMin = ((obj["snoozeDurationMin"] as? JsonPrimitive)?.intOrNull
            ?: fallback.snoozeDurationMin).coerceIn(1, 60)
        val maxSnoozeCount = ((obj["maxSnoozeCount"] as? JsonPrimitive)?.intOrNull
            ?: fallback.maxSnoozeCount).coerceIn(0, 10)
        val highDismissChallenge = parseEnum(obj["highDismissChallenge"], fallback.highDismissChallenge)
        val veryHighConfig = decodeVeryHighConfig(obj["veryHighConfig"], fallback.veryHighConfig)

        return TierDefaultProfile(
            tier = fallback.tier,
            preReminders = preReminders,
            alertMode = alertMode,
            vibrationPattern = vibrationPattern,
            vibrationProfile = vibrationProfile,
            ringtoneUri = ringtoneUri,
            ringtoneTitle = ringtoneTitle,
            crescendoEnabled = crescendoEnabled,
            allowSnooze = allowSnooze,
            snoozeDurationMin = snoozeDurationMin,
            maxSnoozeCount = maxSnoozeCount,
            highDismissChallenge = highDismissChallenge,
            veryHighConfig = veryHighConfig
        )
    }

    private fun decodePreReminders(
        element: JsonElement?,
        fallback: PreReminderConfig
    ): PreReminderConfig {
        if (element == null) return fallback
        val direct = runCatching {
            json.decodeFromJsonElement(PreReminderConfig.serializer(), element)
        }.getOrNull()
        if (direct != null) return direct

        val obj = element as? JsonObject ?: return fallback
        val leads = (obj["leadMinutes"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
            ?: fallback.leadMinutes
        val enableLive = (obj["enableLiveCountdown"] as? JsonPrimitive)?.booleanOrNull
            ?: fallback.enableLiveCountdown
        val liveLead = (obj["liveCountdownLeadMinutes"] as? JsonPrimitive)?.intOrNull
            ?: fallback.liveCountdownLeadMinutes
        val subtleVibrate = (obj["subtleVibrate"] as? JsonPrimitive)?.booleanOrNull
            ?: fallback.subtleVibrate
        return PreReminderConfig(
            leadMinutes = leads,
            enableLiveCountdown = enableLive,
            liveCountdownLeadMinutes = liveLead,
            subtleVibrate = subtleVibrate
        )
    }

    private fun decodeVibrationProfile(
        element: JsonElement?,
        fallback: VariableVibrationProfile
    ): VariableVibrationProfile {
        if (element == null) return fallback
        val direct = runCatching {
            json.decodeFromJsonElement(VariableVibrationProfile.serializer(), element)
        }.getOrNull()
        if (direct != null) return direct.sanitized()

        val obj = element as? JsonObject ?: return fallback
        val intensity = (obj["intensityScale"] as? JsonPrimitive)?.floatOrNull ?: fallback.intensityScale
        val tempo = (obj["tempoScale"] as? JsonPrimitive)?.floatOrNull ?: fallback.tempoScale
        val sharpness = (obj["sharpness"] as? JsonPrimitive)?.floatOrNull ?: fallback.sharpness
        val precision = parseEnum(obj["precisionMode"], fallback.precisionMode)
        val timings = (obj["customTimingsMs"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.longOrNull }
            ?: fallback.customTimingsMs
        val amplitudes = (obj["customAmplitudes"] as? JsonArray)
            ?.mapNotNull { (it as? JsonPrimitive)?.intOrNull }
            ?: fallback.customAmplitudes
        return VariableVibrationProfile(
            intensityScale = intensity,
            tempoScale = tempo,
            customTimingsMs = timings,
            customAmplitudes = amplitudes,
            sharpness = sharpness,
            precisionMode = precision
        ).sanitized()
    }

    private fun decodeVeryHighConfig(
        element: JsonElement?,
        fallback: VeryHighEscalationConfig
    ): VeryHighEscalationConfig {
        if (element == null) return fallback
        val direct = runCatching {
            json.decodeFromJsonElement(VeryHighEscalationConfig.serializer(), element)
        }.getOrNull()
        if (direct != null) return direct

        val obj = element as? JsonObject ?: return fallback
        return VeryHighEscalationConfig(
            escalationDelaySeconds = (obj["escalationDelaySeconds"] as? JsonPrimitive)?.intOrNull
                ?: fallback.escalationDelaySeconds,
            rampDurationSeconds = (obj["rampDurationSeconds"] as? JsonPrimitive)?.intOrNull
                ?: fallback.rampDurationSeconds,
            initialVolumeFraction = (obj["initialVolumeFraction"] as? JsonPrimitive)?.floatOrNull
                ?: fallback.initialVolumeFraction,
            maxVolumeFraction = (obj["maxVolumeFraction"] as? JsonPrimitive)?.floatOrNull
                ?: fallback.maxVolumeFraction,
            boostSystemAlarmStream = (obj["boostSystemAlarmStream"] as? JsonPrimitive)?.booleanOrNull
                ?: fallback.boostSystemAlarmStream,
            minSystemAlarmVolumePercent = (obj["minSystemAlarmVolumePercent"] as? JsonPrimitive)?.intOrNull
                ?: fallback.minSystemAlarmVolumePercent,
            bypassDndWhenPermitted = (obj["bypassDndWhenPermitted"] as? JsonPrimitive)?.booleanOrNull
                ?: fallback.bypassDndWhenPermitted,
            escalateVibrationCadence = (obj["escalateVibrationCadence"] as? JsonPrimitive)?.booleanOrNull
                ?: fallback.escalateVibrationCadence,
            dismissalMode = parseEnum(obj["dismissalMode"], fallback.dismissalMode),
            holdDurationSeconds = (obj["holdDurationSeconds"] as? JsonPrimitive)?.intOrNull
                ?: fallback.holdDurationSeconds,
            confirmationPhrase = (obj["confirmationPhrase"] as? JsonPrimitive)
                ?.takeIf { it.isString }?.content ?: fallback.confirmationPhrase,
            mathProblemCount = (obj["mathProblemCount"] as? JsonPrimitive)?.intOrNull
                ?: fallback.mathProblemCount,
            patternNodeCount = (obj["patternNodeCount"] as? JsonPrimitive)?.intOrNull
                ?: fallback.patternNodeCount,
            safetyNetEnabled = (obj["safetyNetEnabled"] as? JsonPrimitive)?.booleanOrNull
                ?: fallback.safetyNetEnabled,
            safetyNetIntervalMinutes = (obj["safetyNetIntervalMinutes"] as? JsonPrimitive)?.intOrNull
                ?: fallback.safetyNetIntervalMinutes,
            safetyNetMaxRetriggers = (obj["safetyNetMaxRetriggers"] as? JsonPrimitive)?.intOrNull
                ?: fallback.safetyNetMaxRetriggers,
            ringCycleTimeoutMinutes = (obj["ringCycleTimeoutMinutes"] as? JsonPrimitive)?.intOrNull
                ?: fallback.ringCycleTimeoutMinutes
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(element: JsonElement?, fallback: T): T {
        val raw = (element as? JsonPrimitive)?.takeIf { it.isString }?.content?.trim() ?: return fallback
        return enumValues<T>().firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: fallback
    }
}
