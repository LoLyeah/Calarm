package dev.calarm.app.domain.model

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

enum class EntryType {
    ALARM,
    REMINDER
}

enum class AlertMode {
    SOUND_AND_VIBRATE,
    VIBRATE_ONLY,
    SOUND_ONLY
}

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

enum class DismissChallenge(val displayName: String) {
    NONE("Tap to dismiss"),
    SLIDE("Slide to dismiss"),
    MATH("Solve a quick math problem")
}

enum class OverrideType {
    DELAYED,
    SKIPPED,
    SNOOZED
}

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
    val preNotifyMinutes: Int = 15
) {
    val localTime: LocalTime get() = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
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
    val snoozeCountUsed: Int = 0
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
