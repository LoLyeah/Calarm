package dev.calarm.app.ui.settings

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.PriorityTier

enum class SettingsCategory(
    val title: String,
    val shortLabel: String,
    val description: String,
    val icon: ImageVector
) {
    SOUND_AND_TIMING(
        title = "Sound & Timing",
        shortLabel = "Sound",
        description = "Alarm tones, volume, fade-in, clock format & quick delay",
        icon = Icons.Rounded.MusicNote
    ),
    ALERTS_AND_HAPTICS(
        title = "Alerts & Haptics",
        shortLabel = "Alerts",
        description = "Priority tiers, snooze, vibration studio & anti-ignore gates",
        icon = Icons.Rounded.Tune
    ),
    APPEARANCE_AND_STATUS(
        title = "Appearance & Status",
        shortLabel = "Appearance",
        description = "Theme backdrop, Liquid Glass blur & live countdown capsule",
        icon = Icons.Rounded.Palette
    ),
    PERMISSIONS_AND_APP(
        title = "Permissions & App",
        shortLabel = "System",
        description = "Reliability checks, updates & app information",
        icon = Icons.Rounded.VerifiedUser
    )
}

internal enum class SettingsExpandSection {
    AUDIO_ADVANCED,
    VIBRATION_STUDIO,
    ANTI_IGNORE_ADVANCED,
    LIVE_CAPSULE,
    PASSING_CHECKS
}

internal data class SettingsSearchEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SettingsCategory,
    val targetTier: PriorityTier? = null,
    val expandSection: SettingsExpandSection? = null,
    val keywords: List<String> = emptyList(),
    val requiresSelfUpdate: Boolean = false
)

internal fun buildSettingsSearchCatalog(
    islandFeatureName: String = "Live Capsule",
    enableSelfUpdate: Boolean = BuildConfig.ENABLE_SELF_UPDATE
): List<SettingsSearchEntry> {
    val all = listOf(
        // Sound & Timing
        SettingsSearchEntry(
            id = "alarm_tones",
            title = "Default alarm tones",
            subtitle = "Pick system tones, Calarm Classic, or custom audio files",
            category = SettingsCategory.SOUND_AND_TIMING,
            keywords = listOf("sound", "ringtone", "tone", "music", "mp3", "wav", "audio", "file", "song", "melody")
        ),
        SettingsSearchEntry(
            id = "alarm_volume",
            title = "System alarm volume",
            subtitle = "Adjust Android's alarm audio stream or open OS sound settings",
            category = SettingsCategory.SOUND_AND_TIMING,
            keywords = listOf("volume", "loud", "quiet", "mute", "muted", "silent", "speaker", "audio", "sound")
        ),
        SettingsSearchEntry(
            id = "clock_format",
            title = "24-hour clock",
            subtitle = "Switch between 12-hour AM/PM and 24-hour time formatting",
            category = SettingsCategory.SOUND_AND_TIMING,
            keywords = listOf("clock", "time", "24h", "12h", "am", "pm", "military", "format")
        ),
        SettingsSearchEntry(
            id = "quick_delay",
            title = "Default quick delay",
            subtitle = "Choose the one-tap +5m / +10m / +15m / +30m postpone step",
            category = SettingsCategory.SOUND_AND_TIMING,
            keywords = listOf("delay", "postpone", "push", "shift", "quick", "minutes")
        ),
        SettingsSearchEntry(
            id = "crescendo",
            title = "Gradual volume fade-in",
            subtitle = "Smoothly ramp High alarm volume over 20 seconds",
            category = SettingsCategory.SOUND_AND_TIMING,
            expandSection = SettingsExpandSection.AUDIO_ADVANCED,
            keywords = listOf("crescendo", "fade", "gradual", "ramp", "gentle", "volume", "soft")
        ),

        // Alerts & Haptics
        SettingsSearchEntry(
            id = "priority_tiers",
            title = "Priority tiers (Low, Medium, High, Very High)",
            subtitle = "Customize default alert behavior for each urgency tier",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.HIGH,
            keywords = listOf("priority", "tier", "low", "medium", "high", "urgent", "defaults", "alert", "mode")
        ),
        SettingsSearchEntry(
            id = "alert_mode",
            title = "High alert mode",
            subtitle = "Choose Sound + Vibrate, Vibrate only, or Sound only",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.HIGH,
            keywords = listOf("alert mode", "vibrate only", "sound only", "silent", "high")
        ),
        SettingsSearchEntry(
            id = "pre_reminders",
            title = "Pre-reminders & live countdown",
            subtitle = "Configure advance nudges before scheduled alarms",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.HIGH,
            keywords = listOf("pre-reminder", "reminder", "nudge", "before", "early", "advance", "lead", "countdown")
        ),
        SettingsSearchEntry(
            id = "snooze_defaults",
            title = "Allow snooze, duration & limits",
            subtitle = "Enable or disable snooze and set default length and max count",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.HIGH,
            keywords = listOf("snooze", "disable snooze", "no snooze", "allow snooze", "repeat", "limit", "max", "sleep", "minutes")
        ),
        SettingsSearchEntry(
            id = "high_dismiss_style",
            title = "High dismiss style",
            subtitle = "Choose Tap, Slide, or Math to dismiss High alarms",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.HIGH,
            keywords = listOf("dismiss", "stop", "slide", "tap", "math", "challenge", "wake")
        ),
        SettingsSearchEntry(
            id = "vibration_studio",
            title = "Vibration & Haptics Studio",
            subtitle = "Pick vibration patterns, intensity, tempo, or record a custom rhythm",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            expandSection = SettingsExpandSection.VIBRATION_STUDIO,
            keywords = listOf("vibration", "vibrate", "haptic", "haptics", "motor", "lra", "pattern", "rhythm", "tap", "intensity", "tempo")
        ),
        SettingsSearchEntry(
            id = "very_high_dismissal_gate",
            title = "Very High dismissal gate",
            subtitle = "Require Press & Hold, Drag, Math, Pattern, or Wake Phrase",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.VERY_HIGH,
            keywords = listOf("very high", "gate", "dismiss", "hold", "drag", "math", "pattern", "type", "phrase", "challenge", "wake")
        ),
        SettingsSearchEntry(
            id = "anti_ignore_safety_net",
            title = "Anti-Ignore escalation & Safety Net",
            subtitle = "Stage 2 delay, re-trigger intervals, and max safety-net attempts",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.VERY_HIGH,
            expandSection = SettingsExpandSection.ANTI_IGNORE_ADVANCED,
            keywords = listOf("anti-ignore", "anti ignore", "safety net", "escalate", "escalation", "retrigger", "re-trigger", "unmissable", "heavy sleeper")
        ),
        SettingsSearchEntry(
            id = "dnd_volume_boost",
            title = "Bypass Do Not Disturb & volume boost",
            subtitle = "Override DND and temporarily raise low alarm volume on Very High alerts",
            category = SettingsCategory.ALERTS_AND_HAPTICS,
            targetTier = PriorityTier.VERY_HIGH,
            expandSection = SettingsExpandSection.ANTI_IGNORE_ADVANCED,
            keywords = listOf("dnd", "do not disturb", "bypass", "override", "boost", "loud", "silent mode")
        ),

        // Appearance & Status
        SettingsSearchEntry(
            id = "backdrop_theme",
            title = "Backdrop, theme & wallpaper",
            subtitle = "Material 3, AMOLED black, Paper white, gradients, or custom photo",
            category = SettingsCategory.APPEARANCE_AND_STATUS,
            keywords = listOf("theme", "dark", "light", "amoled", "black", "white", "gradient", "wallpaper", "photo", "background", "color", "contrast")
        ),
        SettingsSearchEntry(
            id = "glass_blur",
            title = "Glass & Blur quality",
            subtitle = "Switch between Liquid Glass, Soft Blur, or Solid Material",
            category = SettingsCategory.APPEARANCE_AND_STATUS,
            keywords = listOf("glass", "liquid", "blur", "frosted", "solid", "performance", "battery", "fps")
        ),
        SettingsSearchEntry(
            id = "live_capsule",
            title = islandFeatureName,
            subtitle = "Show upcoming alarm countdowns in status bar / live updates",
            category = SettingsCategory.APPEARANCE_AND_STATUS,
            expandSection = SettingsExpandSection.LIVE_CAPSULE,
            keywords = listOf("island", "capsule", "live", "now bar", "dynamic", "origin", "hyper", "magic", "status", "countdown", "promoted")
        ),

        // Permissions & App
        SettingsSearchEntry(
            id = "permissions_reliability",
            title = "Permissions & device reliability",
            subtitle = "Check exact alarms, notifications, battery optimization & lock screen",
            category = SettingsCategory.PERMISSIONS_AND_APP,
            keywords = listOf("permission", "permissions", "reliability", "health", "exact alarm", "battery", "notification", "lock screen", "full screen", "fix", "troubleshoot")
        ),
        SettingsSearchEntry(
            id = "app_updates",
            title = "App updates",
            subtitle = "Check GitHub Releases and configure automatic update checks",
            category = SettingsCategory.PERMISSIONS_AND_APP,
            keywords = listOf("update", "updates", "version", "release", "github", "download", "apk"),
            requiresSelfUpdate = true
        ),
        SettingsSearchEntry(
            id = "about_calarm",
            title = "About Calarm",
            subtitle = "Version info and GNU GPL v3.0 open-source license",
            category = SettingsCategory.PERMISSIONS_AND_APP,
            keywords = listOf("about", "version", "license", "gpl", "open source", "info")
        )
    )

    return if (enableSelfUpdate) all else all.filterNot { it.requiresSelfUpdate }
}

internal fun searchSettingsEntries(
    query: String,
    islandFeatureName: String = "Live Capsule",
    enableSelfUpdate: Boolean = BuildConfig.ENABLE_SELF_UPDATE
): List<SettingsSearchEntry> {
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) return emptyList()

    val tokens = trimmed.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val catalog = buildSettingsSearchCatalog(
        islandFeatureName = islandFeatureName,
        enableSelfUpdate = enableSelfUpdate
    )

    return catalog.mapNotNull { entry ->
        val titleLower = entry.title.lowercase()
        val subtitleLower = entry.subtitle.lowercase()
        val categoryLower = entry.category.title.lowercase()
        val keywordsLower = entry.keywords.map { it.lowercase() }

        val matchesAllTokens = tokens.all { token ->
            titleLower.contains(token) ||
                subtitleLower.contains(token) ||
                categoryLower.contains(token) ||
                keywordsLower.any { it.contains(token) }
        }
        if (!matchesAllTokens) return@mapNotNull null

        var score = 0
        if (titleLower.startsWith(trimmed)) score += 120
        else if (titleLower.contains(trimmed)) score += 85
        if (keywordsLower.any { it == trimmed }) score += 80
        else if (keywordsLower.any { it.startsWith(trimmed) }) score += 60
        if (subtitleLower.contains(trimmed)) score += 40
        if (categoryLower.contains(trimmed)) score += 25

        for (token in tokens) {
            when {
                titleLower.startsWith(token) -> score += 30
                titleLower.contains(token) -> score += 22
                keywordsLower.any { it == token } -> score += 24
                keywordsLower.any { it.startsWith(token) } -> score += 16
                keywordsLower.any { it.contains(token) } -> score += 10
                subtitleLower.contains(token) -> score += 8
                categoryLower.contains(token) -> score += 5
            }
        }
        entry to score
    }
        .sortedByDescending { it.second }
        .map { it.first }
}

internal fun resolveAttentionBannerTarget(
    health: SystemHealthSnapshot,
    isAlarmVolumeMuted: Boolean
): SettingsCategory? = when {
    isHealthEvaluationPending(health) -> null
    health.blockingCount > 0 -> SettingsCategory.PERMISSIONS_AND_APP
    isAlarmVolumeMuted && health.warningCount <= 1 -> SettingsCategory.SOUND_AND_TIMING
    health.warningCount > 0 || isAlarmVolumeMuted -> SettingsCategory.PERMISSIONS_AND_APP
    else -> null
}

internal fun isHealthEvaluationPending(health: SystemHealthSnapshot): Boolean =
    health.evaluatedAtEpochMs == 0L && health.overallApplicableCount == 0

internal fun resolveHealthTelemetrySubtitle(health: SystemHealthSnapshot): String = when {
    isHealthEvaluationPending(health) -> "Checking device permissions…"
    health.blockingCount > 0 -> "${health.blockingCount} critical fix needed"
    health.warningCount > 0 -> "${health.overallPassedCount}/${health.overallApplicableCount} ready · ${health.warningCount} recommended"
    else -> "${health.overallPassedCount}/${health.overallApplicableCount} checks passing"
}

internal fun fallbackAlarmSoundTitle(uri: String?, storedTitle: String?): String = when {
    uri.isNullOrBlank() || uri == AlarmSoundTokens.SYSTEM_DEFAULT_URI ->
        AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
    uri == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI ->
        AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
    !storedTitle.isNullOrBlank() -> storedTitle.trim()
    else -> "Custom Sound"
}

internal fun resolveSoundTelemetrySubtitle(
    isAlarmVolumeMuted: Boolean,
    highUri: String?,
    highTitle: String?,
    veryHighUri: String?,
    veryHighTitle: String?,
    resolveTitle: (uri: String?, storedTitle: String?) -> String = ::fallbackAlarmSoundTitle
): String {
    if (isAlarmVolumeMuted) return "Alarm volume muted"

    val highIsDefault = highUri.isNullOrBlank() || highUri == AlarmSoundTokens.SYSTEM_DEFAULT_URI
    val vhIsDefault = veryHighUri.isNullOrBlank() || veryHighUri == AlarmSoundTokens.SYSTEM_DEFAULT_URI

    val resolvedHigh = resolveTitle(highUri, highTitle).trim()
        .ifBlank { fallbackAlarmSoundTitle(highUri, highTitle) }
    val resolvedVh = resolveTitle(veryHighUri, veryHighTitle).trim()
        .ifBlank { fallbackAlarmSoundTitle(veryHighUri, veryHighTitle) }

    return when {
        resolvedHigh == resolvedVh -> resolvedHigh
        highIsDefault && !vhIsDefault -> "Very High: $resolvedVh"
        !highIsDefault && vhIsDefault -> "High: $resolvedHigh"
        else -> "$resolvedHigh · $resolvedVh"
    }
}

internal fun segmentedRowShape(index: Int, count: Int): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(8.dp)
}
