package dev.calarm.app.domain.model

import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.UUID

enum class ScheduleType {
    DAILY,
    WEEKLY,
    SPECIFIC_DATES,
    MANUAL
}

@Serializable
enum class EntryType {
    ALARM,
    REMINDER
}

@Serializable
enum class AlertMode {
    SOUND_AND_VIBRATE,
    VIBRATE_ONLY,
    SOUND_ONLY
}

@Serializable
enum class VibrationPattern(
    val displayName: String,
    val description: String,
    val isSubtle: Boolean,
    val timings: LongArray,
    val amplitudes: IntArray
) {
    WHISPER_TAP(
        displayName = "Soft Tap",
        description = "Single crisp, discreet tap",
        isSubtle = true,
        timings = longArrayOf(0, 45, 780),
        amplitudes = intArrayOf(0, 95, 0)
    ),
    DOUBLE_TAP(
        displayName = "Double Tap",
        description = "Two light quick taps",
        isSubtle = true,
        timings = longArrayOf(0, 55, 95, 55, 760),
        amplitudes = intArrayOf(0, 125, 0, 145, 0)
    ),
    TRIPLE_TICK(
        displayName = "Triple Tick",
        description = "Three crisp watch-like ticks",
        isSubtle = true,
        timings = longArrayOf(0, 45, 75, 45, 75, 45, 740),
        amplitudes = intArrayOf(0, 110, 0, 135, 0, 165, 0)
    ),
    DOT_DASH(
        displayName = "Dot-Dash",
        description = "Short tap then warm pulse",
        isSubtle = true,
        timings = longArrayOf(0, 65, 115, 220, 700),
        amplitudes = intArrayOf(0, 140, 0, 195, 0)
    ),
    BREATHING(
        displayName = "Breathing",
        description = "Smooth rising & fading swell",
        isSubtle = true,
        timings = longArrayOf(0, 90, 40, 140, 40, 190, 40, 110, 680),
        amplitudes = intArrayOf(0, 70, 0, 125, 0, 175, 0, 95, 0)
    ),
    PULSE(
        displayName = "Gentle Pulse",
        description = "Soft two-beat pulse",
        isSubtle = true,
        timings = longArrayOf(0, 180, 140, 180, 500),
        amplitudes = intArrayOf(0, 150, 0, 180, 0)
    ),
    HEARTBEAT(
        displayName = "Heartbeat",
        description = "Distinct double thump",
        isSubtle = false,
        timings = longArrayOf(0, 120, 100, 220, 650),
        amplitudes = intArrayOf(0, 200, 0, 255, 0)
    ),
    STEADY(
        displayName = "Steady",
        description = "Classic rhythmic buzz",
        isSubtle = false,
        timings = longArrayOf(0, 600, 400),
        amplitudes = intArrayOf(0, 220, 0)
    ),
    ESCALATING(
        displayName = "Escalating",
        description = "Stepping intensity ramp",
        isSubtle = false,
        timings = longArrayOf(0, 200, 250, 300, 200, 450, 300),
        amplitudes = intArrayOf(0, 90, 0, 170, 0, 255, 0)
    ),
    SOS(
        displayName = "Urgent SOS",
        description = "Three short, three long",
        isSubtle = false,
        timings = longArrayOf(0, 150, 100, 150, 100, 150, 250, 350, 100, 350, 100, 350, 450),
        amplitudes = intArrayOf(0, 230, 0, 230, 0, 230, 0, 255, 0, 255, 0, 255, 0)
    )
}

@Serializable
enum class HapticPrecisionMode(
    val displayName: String,
    val shortLabel: String,
    val description: String
) {
    AUTO(
        displayName = "Auto (Best Motor)",
        shortLabel = "Auto",
        description = "Uses Android 16 HD envelopes or LRA primitives automatically"
    ),
    ENVELOPE(
        displayName = "HD Envelope",
        shortLabel = "Envelope",
        description = "Continuous intensity & sharpness curves on Android 16+ LRAs"
    ),
    PRIMITIVES(
        displayName = "Crisp LRA Taps",
        shortLabel = "Crisp LRA",
        description = "Zero-tail calibrated actuator primitives (Android 11+)"
    ),
    CLASSIC(
        displayName = "Classic Waveform",
        shortLabel = "Classic",
        description = "Standard stepwise amplitude/timing buzz waveform"
    )
}

enum class HapticEngineTier(
    val displayName: String,
    val shortBadge: String
) {
    NONE("No Motor", "None"),
    BASIC_ERM("Standard Motor", "On/Off"),
    AMPLITUDE("Variable Amplitude", "Amplitude"),
    LRA_PRIMITIVES("Linear Motor (LRA)", "Linear LRA"),
    LRA_ENVELOPE("Linear Motor (HD Envelope)", "HD Linear")
}

enum class HapticPrimitiveKind {
    CLICK,
    TICK,
    LOW_TICK,
    THUD,
    QUICK_RISE,
    SLOW_RISE,
    QUICK_FALL,
    SPIN
}

data class HapticMotorCapabilities(
    val hasVibrator: Boolean = false,
    val hasAmplitudeControl: Boolean = false,
    val supportedPrimitives: Set<HapticPrimitiveKind> = emptySet(),
    val primitiveDurationsMs: Map<HapticPrimitiveKind, Int> = emptyMap(),
    val supportsEnvelopes: Boolean = false,
    val envelopeMaxControlPoints: Int = 0,
    val envelopeMinPointDurationMs: Long = 20L,
    val envelopeMaxPointDurationMs: Long = 1_000L,
    val envelopeMaxDurationMs: Long = 0L,
    val resonantFrequencyHz: Float? = null,
    val qFactor: Float? = null,
    val minFrequencyHz: Float? = null,
    val maxFrequencyHz: Float? = null,
    val maxOutputAccelerationGs: Float? = null
) {
    val supportsPrimitives: Boolean
        get() = supportedPrimitives.isNotEmpty()

    val supportsLinearPrecision: Boolean
        get() = supportsEnvelopes || supportsPrimitives

    val tier: HapticEngineTier
        get() = when {
            !hasVibrator -> HapticEngineTier.NONE
            supportsEnvelopes -> HapticEngineTier.LRA_ENVELOPE
            supportsPrimitives -> HapticEngineTier.LRA_PRIMITIVES
            hasAmplitudeControl -> HapticEngineTier.AMPLITUDE
            else -> HapticEngineTier.BASIC_ERM
        }

    val hardwareSummaryLabel: String
        get() {
            val freqLabel = resonantFrequencyHz
                ?.takeIf { it.isFinite() && it > 0f }
                ?.let { " · ${kotlin.math.round(it).toInt()} Hz" }
                .orEmpty()
            return "${tier.shortBadge}$freqLabel"
        }

    fun availablePrecisionModes(): List<HapticPrecisionMode> = when {
        supportsEnvelopes && supportsPrimitives -> listOf(
            HapticPrecisionMode.AUTO,
            HapticPrecisionMode.ENVELOPE,
            HapticPrecisionMode.PRIMITIVES,
            HapticPrecisionMode.CLASSIC
        )
        supportsEnvelopes -> listOf(
            HapticPrecisionMode.AUTO,
            HapticPrecisionMode.ENVELOPE,
            HapticPrecisionMode.CLASSIC
        )
        supportsPrimitives -> listOf(
            HapticPrecisionMode.AUTO,
            HapticPrecisionMode.PRIMITIVES,
            HapticPrecisionMode.CLASSIC
        )
        else -> listOf(HapticPrecisionMode.AUTO)
    }

    companion object {
        val UNKNOWN = HapticMotorCapabilities(
            hasVibrator = true,
            hasAmplitudeControl = true
        )
    }
}

@Serializable
data class VariableVibrationProfile(
    val intensityScale: Float = 1.0f,
    val tempoScale: Float = 1.0f,
    val customTimingsMs: List<Long> = emptyList(),
    val customAmplitudes: List<Int> = emptyList(),
    val sharpness: Float = DEFAULT_SHARPNESS,
    val precisionMode: HapticPrecisionMode = HapticPrecisionMode.AUTO
) {
    val hasCustomRhythm: Boolean
        get() = customTimingsMs.size >= 2 &&
            customTimingsMs.withIndex().any { (idx, ms) -> idx % 2 == 1 && ms > 0L }

    val isDefault: Boolean
        get() = !hasCustomRhythm &&
            kotlin.math.abs(intensityScale - 1.0f) < 0.01f &&
            kotlin.math.abs(tempoScale - 1.0f) < 0.01f &&
            kotlin.math.abs(sharpness - DEFAULT_SHARPNESS) < 0.01f &&
            precisionMode == HapticPrecisionMode.AUTO

    fun sanitized(): VariableVibrationProfile {
        val cleanIntensity = intensityScale.coerceIn(0.25f, 1.0f)
        val cleanTempo = tempoScale.coerceIn(0.60f, 1.60f)
        val cleanSharpness = sharpness.coerceIn(0.0f, 1.0f)
        val cleanTimings = if (customTimingsMs.size >= 2) {
            customTimingsMs.take(18).mapIndexed { idx, ms ->
                if (idx == 0) 0L
                else if (idx % 2 == 1) ms.coerceIn(25L, 1200L)
                else ms.coerceIn(45L, 1600L)
            }.let { list ->
                if (list.size % 2 == 0) list + 550L else list
            }
        } else {
            emptyList()
        }
        val cleanAmps = if (cleanTimings.isNotEmpty()) {
            List(cleanTimings.size) { idx ->
                if (idx % 2 == 0) 0
                else (customAmplitudes.getOrNull(idx) ?: 180).coerceIn(40, 255)
            }
        } else {
            emptyList()
        }
        return VariableVibrationProfile(
            intensityScale = cleanIntensity,
            tempoScale = cleanTempo,
            customTimingsMs = cleanTimings,
            customAmplitudes = cleanAmps,
            sharpness = cleanSharpness,
            precisionMode = precisionMode
        )
    }

    companion object {
        const val DEFAULT_SHARPNESS = 0.50f
        val DEFAULT = VariableVibrationProfile()

        fun fromTapTimestamps(
            tapTimestampsMs: List<Long>,
            pulseDurationMs: Long = 65L,
            intensityScale: Float = 1.0f,
            tempoScale: Float = 1.0f,
            sharpness: Float = DEFAULT_SHARPNESS,
            precisionMode: HapticPrecisionMode = HapticPrecisionMode.AUTO
        ): VariableVibrationProfile {
            if (tapTimestampsMs.isEmpty()) {
                return VariableVibrationProfile(
                    intensityScale = intensityScale,
                    tempoScale = tempoScale,
                    sharpness = sharpness,
                    precisionMode = precisionMode
                ).sanitized()
            }
            val sorted = tapTimestampsMs.sorted().take(8)
            val timings = mutableListOf(0L)
            val amps = mutableListOf(0)
            for (i in sorted.indices) {
                timings += pulseDurationMs.coerceIn(35L, 350L)
                val amp = (145 + (i * 15)).coerceAtMost(245)
                amps += amp
                if (i < sorted.lastIndex) {
                    val rawGap = (sorted[i + 1] - sorted[i] - pulseDurationMs).coerceIn(55L, 1200L)
                    timings += rawGap
                    amps += 0
                } else {
                    timings += 650L
                    amps += 0
                }
            }
            return VariableVibrationProfile(
                intensityScale = intensityScale,
                tempoScale = tempoScale,
                customTimingsMs = timings,
                customAmplitudes = amps,
                sharpness = sharpness,
                precisionMode = precisionMode
            ).sanitized()
        }
    }
}

@Serializable
enum class DismissChallenge(val displayName: String) {
    NONE("Tap to dismiss"),
    SLIDE("Slide to dismiss"),
    MATH("Solve a quick math problem")
}

@Serializable
enum class OverrideType {
    DELAYED,
    SKIPPED,
    SNOOZED,
    COMPLETED
}

@Serializable
enum class PriorityTier(val rank: Int, val displayName: String) {
    LOW(0, "Low"),
    MEDIUM(1, "Medium"),
    HIGH(2, "High"),
    VERY_HIGH(3, "Very High")
}

@Serializable
enum class VeryHighDismissalMode(val displayName: String) {
    PRESS_AND_HOLD("Press & Hold"),
    DRAG_TO_UNLOCK("Drag to Unlock"),
    MATH_CHALLENGE("Math Check"),
    PATTERN_CHECK("Pattern Check"),
    TYPE_CONFIRMATION("Type Confirmation")
}

@Serializable
data class PreReminderConfig(
    val leadMinutes: List<Int> = emptyList(),
    val enableLiveCountdown: Boolean = false,
    val liveCountdownLeadMinutes: Int = 60,
    val subtleVibrate: Boolean = true
)

@Serializable
data class VeryHighEscalationConfig(
    val escalationDelaySeconds: Int = 30,
    val rampDurationSeconds: Int = 60,
    val initialVolumeFraction: Float = 0.30f,
    val maxVolumeFraction: Float = 1.0f,
    val boostSystemAlarmStream: Boolean = true,
    val minSystemAlarmVolumePercent: Int = 85,
    val bypassDndWhenPermitted: Boolean = true,
    val escalateVibrationCadence: Boolean = true,
    val dismissalMode: VeryHighDismissalMode = VeryHighDismissalMode.PRESS_AND_HOLD,
    val holdDurationSeconds: Int = 3,
    val confirmationPhrase: String = "ON IT",
    val mathProblemCount: Int = 1,
    val patternNodeCount: Int = 4,
    val safetyNetEnabled: Boolean = true,
    val safetyNetIntervalMinutes: Int = 4,
    val safetyNetMaxRetriggers: Int = 6,
    val ringCycleTimeoutMinutes: Int = 5
)

object AlarmSoundTokens {
    const val SYSTEM_DEFAULT_URI = "calarm://system/default"
    const val BUILTIN_CALARM_CLASSIC_URI = "calarm://builtin/classic"
    const val BUILTIN_CALARM_CLASSIC_TITLE = "Calarm Classic"
    const val SYSTEM_DEFAULT_TITLE = "System Default Alarm"
}

@Serializable
data class TierDefaultProfile(
    val tier: PriorityTier,
    val preReminders: PreReminderConfig,
    val alertMode: AlertMode = when (tier) {
        PriorityTier.LOW -> AlertMode.VIBRATE_ONLY
        PriorityTier.MEDIUM -> AlertMode.VIBRATE_ONLY
        PriorityTier.HIGH -> AlertMode.SOUND_AND_VIBRATE
        PriorityTier.VERY_HIGH -> AlertMode.SOUND_AND_VIBRATE
    },
    val vibrationPattern: VibrationPattern,
    val vibrationProfile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null,
    val crescendoEnabled: Boolean,
    val allowSnooze: Boolean = tier != PriorityTier.VERY_HIGH,
    val snoozeDurationMin: Int,
    val maxSnoozeCount: Int,
    val highDismissChallenge: DismissChallenge = DismissChallenge.SLIDE,
    val veryHighConfig: VeryHighEscalationConfig = VeryHighEscalationConfig()
)

@Serializable
data class PrioritySettings(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val low: TierDefaultProfile = TierDefaultProfile(
        tier = PriorityTier.LOW,
        preReminders = PreReminderConfig(leadMinutes = emptyList(), enableLiveCountdown = false),
        alertMode = AlertMode.VIBRATE_ONLY,
        vibrationPattern = VibrationPattern.DOUBLE_TAP,
        vibrationProfile = VariableVibrationProfile(intensityScale = 0.65f, tempoScale = 1.0f),
        crescendoEnabled = false,
        allowSnooze = true,
        snoozeDurationMin = 10,
        maxSnoozeCount = 3,
        highDismissChallenge = DismissChallenge.NONE
    ),
    val medium: TierDefaultProfile = TierDefaultProfile(
        tier = PriorityTier.MEDIUM,
        preReminders = PreReminderConfig(leadMinutes = listOf(10), enableLiveCountdown = false),
        alertMode = AlertMode.VIBRATE_ONLY,
        vibrationPattern = VibrationPattern.DOT_DASH,
        vibrationProfile = VariableVibrationProfile(intensityScale = 0.85f, tempoScale = 1.0f),
        crescendoEnabled = false,
        allowSnooze = true,
        snoozeDurationMin = 10,
        maxSnoozeCount = 3,
        highDismissChallenge = DismissChallenge.NONE
    ),
    val high: TierDefaultProfile = TierDefaultProfile(
        tier = PriorityTier.HIGH,
        preReminders = PreReminderConfig(leadMinutes = listOf(30, 5), enableLiveCountdown = false),
        alertMode = AlertMode.SOUND_AND_VIBRATE,
        vibrationPattern = VibrationPattern.ESCALATING,
        crescendoEnabled = true,
        allowSnooze = true,
        snoozeDurationMin = 10,
        maxSnoozeCount = 3,
        highDismissChallenge = DismissChallenge.SLIDE
    ),
    val veryHigh: TierDefaultProfile = TierDefaultProfile(
        tier = PriorityTier.VERY_HIGH,
        preReminders = PreReminderConfig(
            leadMinutes = listOf(60, 15, 5),
            enableLiveCountdown = true,
            liveCountdownLeadMinutes = 60
        ),
        alertMode = AlertMode.SOUND_AND_VIBRATE,
        vibrationPattern = VibrationPattern.SOS,
        crescendoEnabled = true,
        allowSnooze = false,
        snoozeDurationMin = 5,
        maxSnoozeCount = 0,
        highDismissChallenge = DismissChallenge.SLIDE,
        veryHighConfig = VeryHighEscalationConfig()
    )
) {
    fun profileFor(tier: PriorityTier): TierDefaultProfile = when (tier) {
        PriorityTier.LOW -> low
        PriorityTier.MEDIUM -> medium
        PriorityTier.HIGH -> high
        PriorityTier.VERY_HIGH -> veryHigh
    }

    fun withProfile(profile: TierDefaultProfile): PrioritySettings = when (profile.tier) {
        PriorityTier.LOW -> copy(low = profile)
        PriorityTier.MEDIUM -> copy(medium = profile)
        PriorityTier.HIGH -> copy(high = profile)
        PriorityTier.VERY_HIGH -> copy(veryHigh = profile)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

@Serializable
data class PriorityProfile(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val baseTier: PriorityTier,
    val isBuiltIn: Boolean = false,
    val sortOrder: Int = baseTier.rank,
    val accentColorArgb: Long = defaultAccentFor(baseTier),
    val config: TierDefaultProfile,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
) {
    companion object {
        const val BUILT_IN_LOW_ID = "built_in_low"
        const val BUILT_IN_MEDIUM_ID = "built_in_medium"
        const val BUILT_IN_HIGH_ID = "built_in_high"
        const val BUILT_IN_VERY_HIGH_ID = "built_in_very_high"

        fun builtInIdFor(tier: PriorityTier): String = when (tier) {
            PriorityTier.LOW -> BUILT_IN_LOW_ID
            PriorityTier.MEDIUM -> BUILT_IN_MEDIUM_ID
            PriorityTier.HIGH -> BUILT_IN_HIGH_ID
            PriorityTier.VERY_HIGH -> BUILT_IN_VERY_HIGH_ID
        }

        fun defaultAccentFor(tier: PriorityTier): Long = when (tier) {
            PriorityTier.LOW -> 0xFF6B8AFFL
            PriorityTier.MEDIUM -> 0xFF7AA2FFL
            PriorityTier.HIGH -> 0xFFFFB347L
            PriorityTier.VERY_HIGH -> 0xFFFF5C72L
        }

        fun ensureOpaqueColor(argb: Long): Long = 0xFF000000L or (argb and 0x00FFFFFFL)

        fun builtInDefaults(
            settings: PrioritySettings = PrioritySettings(),
            timestampEpochMs: Long = 0L
        ): List<PriorityProfile> = PriorityTier.entries.map { tier ->
            PriorityProfile(
                id = builtInIdFor(tier),
                name = tier.displayName,
                baseTier = tier,
                isBuiltIn = true,
                sortOrder = tier.rank,
                accentColorArgb = defaultAccentFor(tier),
                config = settings.profileFor(tier),
                createdAtEpochMs = timestampEpochMs,
                updatedAtEpochMs = timestampEpochMs
            )
        }
    }
}

sealed interface DeleteProfileMode {
    data class ReassignTo(val targetProfileId: String) : DeleteProfileMode
    data object DetachKeepOverrides : DeleteProfileMode
}

sealed interface PriorityProfileMutationResult {
    data class Success(val profile: PriorityProfile) : PriorityProfileMutationResult
    data class Invalid(val reason: String) : PriorityProfileMutationResult
}

@Serializable
data class QueuedAlertSummary(
    val instanceKey: String,
    val title: String,
    val templateName: String,
    val formattedTime: String,
    val tier: PriorityTier,
    val accentColorArgb: Long,
    val priorityProfileId: String? = null,
    val priorityProfileName: String? = null
)

data class CalendarDayDot(
    val tier: PriorityTier? = null,
    val profileAccentColorArgb: Long? = null,
    val fallbackColorArgb: Long
)

object SmartCopyNaming {
    private val trailingNumberRegex = Regex("""^(.*?)\s*\((\d+)\)$""")
    private val trailingCopyRegex = Regex("""^(.*?)(?:\s*\(Copy\))+$""", RegexOption.IGNORE_CASE)

    fun nextAvailableCopyName(baseName: String, existingNames: Collection<String>): String {
        val trimmed = baseName.trim().ifBlank { "Untitled" }
        val withoutCopy = trailingCopyRegex.matchEntire(trimmed)?.groupValues?.get(1)?.trim().orEmpty()
            .ifBlank { trimmed }
        val rootName = trailingNumberRegex.matchEntire(withoutCopy)?.groupValues?.get(1)?.trim().orEmpty()
            .ifBlank { withoutCopy }
        val existingLower = existingNames.mapTo(HashSet()) { it.trim().lowercase() }
        var index = 2
        while (true) {
            val candidate = "$rootName ($index)"
            if (candidate.lowercase() !in existingLower) {
                return candidate
            }
            index++
        }
    }
}

@Serializable
data class ItemPriorityOverrides(
    val preReminders: PreReminderConfig? = null,
    val alertMode: AlertMode? = null,
    val vibrationPattern: VibrationPattern? = null,
    val vibrationProfile: VariableVibrationProfile? = null,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null,
    val crescendoEnabled: Boolean? = null,
    val allowSnooze: Boolean? = null,
    val snoozeDurationMin: Int? = null,
    val maxSnoozeCount: Int? = null,
    val highDismissChallenge: DismissChallenge? = null,
    val veryHighConfig: VeryHighEscalationConfig? = null
)

@Serializable
data class EffectiveAlertPolicy(
    val tier: PriorityTier,
    val usesForegroundService: Boolean,
    val playAlarmAudio: Boolean,
    val persistentVibration: Boolean,
    val fullScreenTakeover: Boolean,
    val bypassDndWhenPermitted: Boolean,
    val allowDirectNotificationDismiss: Boolean,
    val alertMode: AlertMode,
    val vibrationPattern: VibrationPattern,
    val vibrationProfile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null,
    val crescendoEnabled: Boolean,
    val allowSnooze: Boolean = tier != PriorityTier.VERY_HIGH,
    val snoozeDurationMin: Int,
    val maxSnoozeCount: Int,
    val highDismissChallenge: DismissChallenge,
    val veryHighDismissalMode: VeryHighDismissalMode?,
    val preReminders: PreReminderConfig,
    val veryHighConfig: VeryHighEscalationConfig?,
    val safetyNetEnabled: Boolean,
    val ringCycleTimeoutMinutes: Int,
    val priorityProfileId: String? = null,
    val priorityProfileName: String? = null,
    val priorityProfileAccentArgb: Long? = null
) {
    fun canSnooze(snoozeCountUsed: Int): Boolean {
        if (!allowSnooze) return false
        return if (tier == PriorityTier.VERY_HIGH && safetyNetEnabled) {
            true
        } else {
            maxSnoozeCount == 0 || snoozeCountUsed < maxSnoozeCount
        }
    }
}

@Serializable
enum class SafetyNetPhase {
    IDLE,
    RINGING,
    SNOOZED_PENDING_CONFIRMATION,
    UNACKNOWLEDGED_RETRIGGER_ARMED,
    RETRIGGERING,
    CONFIRMED_COMPLETED,
    EXHAUSTED
}

data class SafetyNetState(
    val instanceKey: String,
    val templateItemId: String,
    val scheduledDate: LocalDate,
    val phase: SafetyNetPhase,
    val attemptCount: Int = 0,
    val nextRetriggerEpochMs: Long? = null,
    val lastTriggeredEpochMs: Long = 0L,
    val acknowledgedAtEpochMs: Long? = null,
    val confirmationAction: String? = null,
    val payloadSnapshotJson: String = ""
) {
    val isPendingRetrigger: Boolean
        get() = phase == SafetyNetPhase.SNOOZED_PENDING_CONFIRMATION ||
            phase == SafetyNetPhase.UNACKNOWLEDGED_RETRIGGER_ARMED

    val isActiveIncident: Boolean
        get() = phase == SafetyNetPhase.RINGING ||
            phase == SafetyNetPhase.RETRIGGERING ||
            isPendingRetrigger
}

@Serializable
enum class TriggerKind {
    MAIN,
    PRE_REMINDER,
    LIVE_COUNTDOWN_START,
    SAFETY_NET_RETRIGGER,
    HORIZON_REFILL
}

data class ActiveAlertState(
    val instanceKey: String,
    val requestCode: Int,
    val templateId: String,
    val templateName: String,
    val accentColorArgb: Long,
    val itemId: String,
    val scheduledDateIso: String,
    val title: String,
    val note: String,
    val formattedTime: String,
    val tier: PriorityTier,
    val policy: EffectiveAlertPolicy,
    val snoozeCountUsed: Int = 0,
    val elapsedSeconds: Int = 0,
    val escalationStage: Int = 0,
    val escalationProgress: Float = 0f,
    val secondsUntilNextStage: Int? = null,
    val safetyNetAttempt: Int = 0,
    val isRetrigger: Boolean = false,
    val isVibrationActive: Boolean = false,
    val isVibrationDuckedForGesture: Boolean = false,
    val isAudioActive: Boolean = false,
    val streamVolumeBoosted: Boolean = false,
    val startedAtEpochMs: Long = System.currentTimeMillis(),
    val priorityProfileId: String? = null,
    val priorityProfileName: String? = null,
    val priorityProfileAccentArgb: Long? = null,
    val queuedAlertCount: Int = 0,
    val queuedAlerts: List<QueuedAlertSummary> = emptyList()
)

enum class BlurQuality(val displayName: String, val subtitle: String) {
    LIQUID_GLASS("Liquid Glass", "Refractive frosted glass with full blur"),
    SOFT_BLUR("Soft Blur", "Lightweight frosted blur for balanced battery"),
    SOLID_MATERIAL("Solid Material", "Opaque Material 3 Expressive surfaces (no blur)")
}

enum class BackgroundStyle(val displayName: String, val subtitle: String) {
    MATERIAL_DYNAMIC("Material 3", "Clean Material You tonal surface"),
    PURE_BLACK("AMOLED Black", "True #000000 maximum contrast"),
    PURE_WHITE("Paper White", "Crisp high-contrast daylight glass"),
    GRADIENT("Studio Gradient", "Clean full-bleed architectural gradients"),
    TEMPLATE_TONAL("Template Tint", "Subtle tonal wash from active template"),
    CUSTOM_WALLPAPER("Custom Wallpaper", "Your own photo refracted behind glass")
}

enum class GradientPreset(
    val displayName: String,
    val startArgb: Long,
    val midArgb: Long,
    val endArgb: Long,
    val isLight: Boolean
) {
    SLATE_MIST("Slate Mist", 0xFF0E131D, 0xFF171F2E, 0xFF101520, isLight = false),
    NORDIC_DAWN("Nordic Dawn", 0xFFEDF2FA, 0xFFE1EAF7, 0xFFF4EFEA, isLight = true),
    WARM_DUSK("Warm Dusk", 0xFF1B1419, 0xFF2B1F28, 0xFF151721, isLight = false),
    DEEP_FOREST("Deep Forest", 0xFF0C1714, 0xFF152822, 0xFF0B1214, isLight = false),
    OCEANIC("Oceanic", 0xFF0A1624, 0xFF132C44, 0xFF0A131F, isLight = false)
}

enum class ThemePolarity(val displayName: String) {
    SYSTEM("System"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class LiveIslandWindow(val displayName: String, val maxMinutesAhead: Long?) {
    OFF("Off", 0L),
    WITHIN_5_MINUTES("5m before", 5L),
    PRE_RING_AND_SNOOZE("Pre-ring & Snooze", 30L),
    WITHIN_2_HOURS("2h before", 120L),
    ALWAYS_NEXT("Always next", null)
}

data class AlarmTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String = "",
    val iconName: String = "schedule",
    val accentColorArgb: Long = 0xFF6B8AFF,
    val isEnabled: Boolean = true,
    val scheduleType: ScheduleType = ScheduleType.WEEKLY,
    val daysOfWeek: Set<DayOfWeek> = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY
    ),
    val intervalDays: Int = 1,
    val anchorDate: LocalDate = LocalDate.now(),
    val specificDates: Set<LocalDate> = emptySet(),
    val isOverlay: Boolean = false,
    val priority: Int = 0,
    val items: List<TemplateItem> = emptyList(),
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

data class TemplateItem(
    val id: String = UUID.randomUUID().toString(),
    val templateId: String,
    val title: String,
    val note: String = "",
    val entryType: EntryType = EntryType.ALARM,
    val hour: Int,
    val minute: Int,
    val isEnabled: Boolean = true,
    val alertMode: AlertMode = AlertMode.SOUND_AND_VIBRATE,
    val vibrationPattern: VibrationPattern = VibrationPattern.ESCALATING,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String? = null,
    val crescendoEnabled: Boolean = true,
    val snoozeDurationMin: Int = 10,
    val maxSnoozeCount: Int = 3,
    val dismissChallenge: DismissChallenge = DismissChallenge.SLIDE,
    val preNotifyMinutes: Int = 15,
    val priorityTier: PriorityTier = PriorityTier.HIGH,
    val priorityProfileId: String? = null,
    val useGlobalTierDefaults: Boolean = true,
    val overrides: ItemPriorityOverrides? = null
) {
    val localTime: LocalTime get() = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun withSyncedLegacyFields(
        prioritySettings: PrioritySettings = PrioritySettings(),
        priorityProfilesById: Map<String, PriorityProfile> = emptyMap()
    ): TemplateItem =
        EffectiveAlertPolicyResolver.syncLegacyFields(this, prioritySettings, priorityProfilesById)
}

data class InstanceOverride(
    val id: String = UUID.randomUUID().toString(),
    val templateItemId: String,
    val targetDate: LocalDate,
    val overrideType: OverrideType,
    val adjustedTriggerEpochMs: Long? = null,
    val delayMinutes: Int = 0,
    val snoozeCountUsed: Int = 0
)

data class ResolvedAlarmInstance(
    val template: AlarmTemplate,
    val item: TemplateItem,
    val scheduledDate: LocalDate,
    val originalTime: LocalDateTime,
    val effectiveTime: LocalDateTime,
    val effectiveEpochMs: Long,
    val isSkipped: Boolean = false,
    val isDelayed: Boolean = false,
    val delayMinutes: Int = 0,
    val isSnoozed: Boolean = false,
    val snoozeCountUsed: Int = 0,
    val isCompleted: Boolean = false,
    val effectivePolicy: EffectiveAlertPolicy = EffectiveAlertPolicyResolver.resolve(item)
) {
    val instanceKey: String get() = "${item.id}_$scheduledDate"
    val requestCode: Int get() = instanceKey.hashCode() and 0x7FFFFFFF
}

object DayOfWeekMask {
    fun toBitmask(days: Set<DayOfWeek>): Int {
        var mask = 0
        for (day in days) {
            mask = mask or (1 shl (day.value - 1))
        }
        return mask
    }

    fun fromBitmask(mask: Int): Set<DayOfWeek> =
        DayOfWeek.entries.filter { (mask and (1 shl (it.value - 1))) != 0 }.toSet()
}
