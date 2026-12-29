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
    val timings: LongArray,
    val amplitudes: IntArray
) {
    STEADY(
        displayName = "Steady",
        timings = longArrayOf(0, 600, 400),
        amplitudes = intArrayOf(0, 220, 0)
    ),
    PULSE(
        displayName = "Gentle Pulse",
        timings = longArrayOf(0, 180, 140, 180, 500),
        amplitudes = intArrayOf(0, 150, 0, 180, 0)
    ),
    HEARTBEAT(
        displayName = "Heartbeat",
        timings = longArrayOf(0, 120, 100, 220, 650),
        amplitudes = intArrayOf(0, 200, 0, 255, 0)
    ),
    ESCALATING(
        displayName = "Escalating",
        timings = longArrayOf(0, 200, 250, 300, 200, 450, 300),
        amplitudes = intArrayOf(0, 90, 0, 170, 0, 255, 0)
    ),
    SOS(
        displayName = "Urgent SOS",
        timings = longArrayOf(0, 150, 100, 150, 100, 150, 250, 350, 100, 350, 100, 350, 450),
        amplitudes = intArrayOf(0, 230, 0, 230, 0, 230, 0, 255, 0, 255, 0, 255, 0)
    )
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
    val crescendoEnabled: Boolean,
    val snoozeDurationMin: Int,
    val maxSnoozeCount: Int,
    val highDismissChallenge: DismissChallenge = DismissChallenge.SLIDE,
    val veryHighConfig: VeryHighEscalationConfig = VeryHighEscalationConfig()
)

@Serializable
data class PrioritySettings(
    val low: TierDefaultProfile = TierDefaultProfile(
        tier = PriorityTier.LOW,
        preReminders = PreReminderConfig(leadMinutes = emptyList(), enableLiveCountdown = false),
        alertMode = AlertMode.VIBRATE_ONLY,
        vibrationPattern = VibrationPattern.PULSE,
        crescendoEnabled = false,
        snoozeDurationMin = 10,
        maxSnoozeCount = 3,
        highDismissChallenge = DismissChallenge.NONE
    ),
    val medium: TierDefaultProfile = TierDefaultProfile(
        tier = PriorityTier.MEDIUM,
        preReminders = PreReminderConfig(leadMinutes = listOf(10), enableLiveCountdown = false),
        alertMode = AlertMode.VIBRATE_ONLY,
        vibrationPattern = VibrationPattern.STEADY,
        crescendoEnabled = false,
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
}

@Serializable
data class ItemPriorityOverrides(
    val preReminders: PreReminderConfig? = null,
    val alertMode: AlertMode? = null,
    val vibrationPattern: VibrationPattern? = null,
    val crescendoEnabled: Boolean? = null,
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
    val crescendoEnabled: Boolean,
    val snoozeDurationMin: Int,
    val maxSnoozeCount: Int,
    val highDismissChallenge: DismissChallenge,
    val veryHighDismissalMode: VeryHighDismissalMode?,
    val preReminders: PreReminderConfig,
    val veryHighConfig: VeryHighEscalationConfig?,
    val safetyNetEnabled: Boolean,
    val ringCycleTimeoutMinutes: Int
)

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
    val startedAtEpochMs: Long = System.currentTimeMillis()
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
    val useGlobalTierDefaults: Boolean = true,
    val overrides: ItemPriorityOverrides? = null
) {
    val localTime: LocalTime get() = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))

    fun withSyncedLegacyFields(prioritySettings: PrioritySettings = PrioritySettings()): TemplateItem =
        EffectiveAlertPolicyResolver.syncLegacyFields(this, prioritySettings)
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
