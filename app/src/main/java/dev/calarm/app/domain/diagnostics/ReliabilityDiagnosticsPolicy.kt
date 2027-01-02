package dev.calarm.app.domain.diagnostics

import dev.calarm.app.domain.model.HapticEngineTier
import dev.calarm.app.domain.model.PriorityTier
import kotlin.math.roundToInt

enum class DiagnosticCheckId {
    POST_NOTIFICATIONS,
    TIER_CHANNEL_HEALTH,
    EXACT_ALARMS,
    FULL_SCREEN_INTENT,
    BATTERY_OPTIMIZATION,
    DND_POLICY_ACCESS,
    ALARM_AUDIO_VOLUME,
    VIBRATOR_HARDWARE,
    PROMOTED_LIVE_UPDATES
}

enum class DiagnosticCheckStatus {
    OK,
    WARNING,
    BLOCKING,
    NOT_APPLICABLE
}

data class DeviceCapabilitySnapshot(
    val sdkInt: Int,
    val postNotificationsPermissionGranted: Boolean,
    val areNotificationsEnabled: Boolean,
    val channelImportances: Map<String, Int> = emptyMap(),
    val canScheduleExactAlarms: Boolean,
    val canUseFullScreenIntent: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val isNotificationPolicyAccessGranted: Boolean,
    val veryHighChannelCanBypassDnd: Boolean,
    val alarmStreamVolume: Int,
    val alarmStreamMaxVolume: Int,
    val hasVibrator: Boolean,
    val hasAmplitudeControl: Boolean,
    val canPostPromotedNotifications: Boolean,
    val manufacturer: String = "",
    val oemBatteryHint: String? = null,
    val hapticEngineTier: HapticEngineTier = when {
        !hasVibrator -> HapticEngineTier.NONE
        hasAmplitudeControl -> HapticEngineTier.AMPLITUDE
        else -> HapticEngineTier.BASIC_ERM
    },
    val resonantFrequencyHz: Float? = null
)

data class DiagnosticCheck(
    val id: DiagnosticCheckId,
    val title: String,
    val summary: String,
    val detail: String,
    val status: DiagnosticCheckStatus,
    val affectedTiers: Set<PriorityTier>,
    val actionLabel: String? = null,
    val targetChannelId: String? = null
)

data class TierReadinessReport(
    val tier: PriorityTier,
    val isReady: Boolean,
    val hasWarnings: Boolean,
    val blockingChecks: List<DiagnosticCheck>,
    val warningChecks: List<DiagnosticCheck>,
    val passedCount: Int,
    val totalApplicableCount: Int
)

data class SystemHealthSnapshot(
    val checks: List<DiagnosticCheck> = emptyList(),
    val tierReports: Map<PriorityTier, TierReadinessReport> = emptyMap(),
    val overallPassedCount: Int = 0,
    val overallApplicableCount: Int = 0,
    val blockingCount: Int = 0,
    val warningCount: Int = 0,
    val evaluatedAtEpochMs: Long = 0L
) {
    val isFullyReady: Boolean get() = blockingCount == 0 && warningCount == 0

    fun reportFor(tier: PriorityTier): TierReadinessReport =
        tierReports[tier] ?: TierReadinessReport(
            tier = tier,
            isReady = true,
            hasWarnings = false,
            blockingChecks = emptyList(),
            warningChecks = emptyList(),
            passedCount = 0,
            totalApplicableCount = 0
        )

    fun issuesFor(tier: PriorityTier): List<DiagnosticCheck> {
        val report = reportFor(tier)
        return report.blockingChecks + report.warningChecks
    }

    fun missingRequiredFor(tier: PriorityTier): List<DiagnosticCheck> =
        reportFor(tier).blockingChecks

    fun checkById(id: DiagnosticCheckId): DiagnosticCheck? =
        checks.firstOrNull { it.id == id }
}

object NotificationPermissionRouter {
    fun shouldLaunchRuntimePrompt(
        sdkInt: Int,
        permissionGranted: Boolean,
        shouldShowRationale: Boolean,
        hasRequestedBefore: Boolean
    ): Boolean {
        if (sdkInt < 33 || permissionGranted) return false
        return !hasRequestedBefore || shouldShowRationale
    }
}

object ReliabilityDiagnosticsPolicy {

    const val CHANNEL_TIER_LOW = "calarm_tier_low_v2"
    const val LEGACY_CHANNEL_TIER_LOW = "calarm_tier_low"
    const val CHANNEL_TIER_MEDIUM = "calarm_tier_medium"
    const val CHANNEL_TIER_HIGH = "calarm_tier_high"
    const val CHANNEL_TIER_VERY_HIGH = "calarm_tier_very_high"
    const val CHANNEL_PRE_REMINDERS = "calarm_pre_reminders"
    const val CHANNEL_LIVE_CAPSULE = "calarm_live_capsule"

    const val IMPORTANCE_NONE = 0
    const val IMPORTANCE_DEFAULT = 3
    const val IMPORTANCE_HIGH = 4

    fun channelIdForTier(tier: PriorityTier): String = when (tier) {
        PriorityTier.LOW -> CHANNEL_TIER_LOW
        PriorityTier.MEDIUM -> CHANNEL_TIER_MEDIUM
        PriorityTier.HIGH -> CHANNEL_TIER_HIGH
        PriorityTier.VERY_HIGH -> CHANNEL_TIER_VERY_HIGH
    }

    fun minimumImportanceForTier(tier: PriorityTier): Int = when (tier) {
        PriorityTier.LOW -> IMPORTANCE_DEFAULT
        PriorityTier.MEDIUM -> IMPORTANCE_HIGH
        PriorityTier.HIGH -> IMPORTANCE_HIGH
        PriorityTier.VERY_HIGH -> IMPORTANCE_HIGH
    }

    fun evaluate(
        snapshot: DeviceCapabilitySnapshot,
        evaluatedAtEpochMs: Long = 0L
    ): SystemHealthSnapshot {
        val notifCheck = evaluateNotifications(snapshot)
        val channelCheck = evaluateTierChannels(snapshot)
        val exactCheck = evaluateExactAlarms(snapshot)
        val fsiCheck = evaluateFullScreenIntent(snapshot)
        val batteryCheck = evaluateBatteryOptimization(snapshot)
        val dndCheck = evaluateDndAccess(snapshot)
        val audioCheck = evaluateAlarmAudioVolume(snapshot)
        val vibratorCheck = evaluateVibratorHardware(snapshot)
        val promotedCheck = evaluatePromotedLiveUpdates(snapshot)

        val allChecks = listOf(
            notifCheck,
            channelCheck,
            exactCheck,
            fsiCheck,
            batteryCheck,
            dndCheck,
            audioCheck,
            vibratorCheck,
            promotedCheck
        )

        val tierReports = PriorityTier.entries.associateWith { tier ->
            evaluateTierReport(tier, snapshot, allChecks)
        }

        val applicable = allChecks.filter { it.status != DiagnosticCheckStatus.NOT_APPLICABLE }
        return SystemHealthSnapshot(
            checks = allChecks,
            tierReports = tierReports,
            overallPassedCount = applicable.count { it.status == DiagnosticCheckStatus.OK },
            overallApplicableCount = applicable.size,
            blockingCount = applicable.count { it.status == DiagnosticCheckStatus.BLOCKING },
            warningCount = applicable.count { it.status == DiagnosticCheckStatus.WARNING },
            evaluatedAtEpochMs = evaluatedAtEpochMs
        )
    }

    private fun evaluateNotifications(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        val runtimeOk = snapshot.sdkInt < 33 || snapshot.postNotificationsPermissionGranted
        val ok = runtimeOk && snapshot.areNotificationsEnabled
        return DiagnosticCheck(
            id = DiagnosticCheckId.POST_NOTIFICATIONS,
            title = "Notifications",
            summary = if (ok) "Allowed" else "Disabled",
            detail = if (ok) {
                "Calarm can post alerts, pre-reminders, and active ringing controls."
            } else {
                "Notifications are blocked. Enable notifications so alerts can appear on time."
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.BLOCKING,
            affectedTiers = PriorityTier.entries.toSet(),
            actionLabel = if (ok) null else "Allow"
        )
    }

    private fun evaluateTierChannels(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        val degradedTiers = mutableListOf<PriorityTier>()
        var firstBadChannel: String? = null

        for (tier in PriorityTier.entries) {
            val channelId = channelIdForTier(tier)
            val importance = snapshot.channelImportances[channelId] ?: continue
            val minImp = minimumImportanceForTier(tier)
            if (importance == IMPORTANCE_NONE || importance < minImp) {
                degradedTiers += tier
                if (firstBadChannel == null) firstBadChannel = channelId
            }
        }

        val preImp = snapshot.channelImportances[CHANNEL_PRE_REMINDERS]
        val preMuted = preImp != null && preImp == IMPORTANCE_NONE

        return when {
            degradedTiers.isNotEmpty() -> DiagnosticCheck(
                id = DiagnosticCheckId.TIER_CHANNEL_HEALTH,
                title = "Priority Channels",
                summary = "${degradedTiers.size} muted or lowered",
                detail = "Channels lowered/muted for: ${degradedTiers.joinToString(", ") { it.displayName }}.",
                status = DiagnosticCheckStatus.BLOCKING,
                affectedTiers = degradedTiers.toSet(),
                actionLabel = "Fix Channel",
                targetChannelId = firstBadChannel
            )

            preMuted -> DiagnosticCheck(
                id = DiagnosticCheckId.TIER_CHANNEL_HEALTH,
                title = "Priority Channels",
                summary = "Pre-reminders muted",
                detail = "The Pre-Reminders channel is turned off in Android settings.",
                status = DiagnosticCheckStatus.WARNING,
                affectedTiers = setOf(PriorityTier.MEDIUM, PriorityTier.HIGH, PriorityTier.VERY_HIGH),
                actionLabel = "Fix Channel",
                targetChannelId = CHANNEL_PRE_REMINDERS
            )

            else -> DiagnosticCheck(
                id = DiagnosticCheckId.TIER_CHANNEL_HEALTH,
                title = "Priority Channels",
                summary = "All channels healthy",
                detail = "All 4 priority notification channels have proper urgency enabled.",
                status = DiagnosticCheckStatus.OK,
                affectedTiers = PriorityTier.entries.toSet()
            )
        }
    }

    private fun evaluateExactAlarms(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        val ok = snapshot.sdkInt < 31 || snapshot.canScheduleExactAlarms
        return DiagnosticCheck(
            id = DiagnosticCheckId.EXACT_ALARMS,
            title = "Exact Alarms",
            summary = if (ok) "Exact timing granted" else "Delayed by Doze",
            detail = if (ok) {
                "Medium, High, and Very High alerts fire on the exact second even during Doze."
            } else {
                "Without Exact Alarms, Android delays Medium/High/Very High triggers and blocks foreground escalation."
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.BLOCKING,
            affectedTiers = setOf(PriorityTier.MEDIUM, PriorityTier.HIGH, PriorityTier.VERY_HIGH),
            actionLabel = if (ok) null else "Grant"
        )
    }

    private fun evaluateFullScreenIntent(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        if (snapshot.sdkInt < 34) {
            return DiagnosticCheck(
                id = DiagnosticCheckId.FULL_SCREEN_INTENT,
                title = "Full-Screen Takeover",
                summary = "Enabled by OS",
                detail = "Full-screen alarm takeover is automatically allowed on this Android version.",
                status = DiagnosticCheckStatus.OK,
                affectedTiers = setOf(PriorityTier.HIGH, PriorityTier.VERY_HIGH)
            )
        }

        val ok = snapshot.canUseFullScreenIntent
        return DiagnosticCheck(
            id = DiagnosticCheckId.FULL_SCREEN_INTENT,
            title = "Full-Screen Takeover",
            summary = if (ok) "Allowed on lock screen" else "Blocked on lock screen",
            detail = if (ok) {
                "High and Very High alerts wake the screen with full-screen takeover controls."
            } else {
                "Turn on Full-Screen Intent in Android settings so Very High alerts take over the lock screen."
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.BLOCKING,
            affectedTiers = setOf(PriorityTier.HIGH, PriorityTier.VERY_HIGH),
            actionLabel = if (ok) null else "Enable"
        )
    }

    private fun evaluateBatteryOptimization(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        val ok = snapshot.isIgnoringBatteryOptimizations
        val oemNote = snapshot.oemBatteryHint?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
        return DiagnosticCheck(
            id = DiagnosticCheckId.BATTERY_OPTIMIZATION,
            title = "Unrestricted Background",
            summary = if (ok) "Unrestricted" else "Battery restricted",
            detail = if (ok) {
                "Background execution is unrestricted for anti-ignore re-triggers and persistent vibration."
            } else {
                "Android battery optimization may kill Very High safety-net re-triggers or long vibration loops.$oemNote"
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.BLOCKING,
            affectedTiers = setOf(PriorityTier.MEDIUM, PriorityTier.HIGH, PriorityTier.VERY_HIGH),
            actionLabel = if (ok) null else "Unrestrict"
        )
    }

    private fun evaluateDndAccess(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        val ok = snapshot.isNotificationPolicyAccessGranted && snapshot.veryHighChannelCanBypassDnd
        return DiagnosticCheck(
            id = DiagnosticCheckId.DND_POLICY_ACCESS,
            title = "Bypass Do Not Disturb",
            summary = when {
                ok -> "Override active"
                snapshot.isNotificationPolicyAccessGranted -> "Channel DND off"
                else -> "Silenced in DND"
            },
            detail = when {
                ok -> "Very High alerts can break through Do Not Disturb when enabled."
                snapshot.isNotificationPolicyAccessGranted ->
                    "Policy access is granted, but the Very High channel has Override Do Not Disturb turned off."
                else -> "Grant Do Not Disturb access so Very High alerts can override silent DND mode."
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.WARNING,
            affectedTiers = setOf(PriorityTier.HIGH, PriorityTier.VERY_HIGH),
            actionLabel = if (ok) null else "Configure",
            targetChannelId = if (snapshot.isNotificationPolicyAccessGranted && !snapshot.veryHighChannelCanBypassDnd) {
                CHANNEL_TIER_VERY_HIGH
            } else {
                null
            }
        )
    }

    private fun evaluateAlarmAudioVolume(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        val maxVol = snapshot.alarmStreamMaxVolume.coerceAtLeast(1)
        val pct = ((snapshot.alarmStreamVolume.toFloat() / maxVol.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val ok = snapshot.alarmStreamVolume > 0
        return DiagnosticCheck(
            id = DiagnosticCheckId.ALARM_AUDIO_VOLUME,
            title = "Alarm Audio Volume",
            summary = if (ok) "Alarm volume $pct%" else "Alarm volume muted",
            detail = if (ok) {
                "System alarm stream is audible at $pct%."
            } else {
                "System alarm volume is 0%. High alarms will be silent; Very High will attempt stream volume boost."
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.WARNING,
            affectedTiers = setOf(PriorityTier.HIGH, PriorityTier.VERY_HIGH),
            actionLabel = if (ok) null else "Sound Settings"
        )
    }

    private fun evaluateVibratorHardware(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        return if (!snapshot.hasVibrator) {
            DiagnosticCheck(
                id = DiagnosticCheckId.VIBRATOR_HARDWARE,
                title = "Vibration Motor",
                summary = "No vibrator detected",
                detail = "This device reports no vibration motor. Medium vibrate-only alerts will have no tactile alert.",
                status = DiagnosticCheckStatus.BLOCKING,
                affectedTiers = setOf(PriorityTier.MEDIUM, PriorityTier.HIGH, PriorityTier.VERY_HIGH)
            )
        } else {
            val freqText = snapshot.resonantFrequencyHz
                ?.takeIf { it.isFinite() && it > 0f }
                ?.let { " (${it.roundToInt()} Hz)" }
                .orEmpty()
            val (summary, detail) = when (snapshot.hapticEngineTier) {
                HapticEngineTier.LRA_ENVELOPE -> {
                    "HD Linear motor ready$freqText" to
                        "Linear actuator supports Android 16 continuous haptic envelopes (intensity + sharpness) and calibrated LRA primitives."
                }
                HapticEngineTier.LRA_PRIMITIVES -> {
                    "Linear motor ready$freqText" to
                        "Linear actuator supports calibrated hardware LRA primitives and variable amplitude escalation."
                }
                HapticEngineTier.AMPLITUDE -> {
                    "Amplitude motor ready$freqText" to
                        "Haptic motor supports variable amplitude escalation."
                }
                else -> {
                    "Cadence motor ready" to
                        "Basic vibration motor detected; Calarm will escalate using cadence and duty cycle."
                }
            }
            DiagnosticCheck(
                id = DiagnosticCheckId.VIBRATOR_HARDWARE,
                title = "Vibration Motor",
                summary = summary,
                detail = detail,
                status = DiagnosticCheckStatus.OK,
                affectedTiers = setOf(PriorityTier.MEDIUM, PriorityTier.HIGH, PriorityTier.VERY_HIGH)
            )
        }
    }

    private fun evaluatePromotedLiveUpdates(snapshot: DeviceCapabilitySnapshot): DiagnosticCheck {
        if (snapshot.sdkInt < 36) {
            return DiagnosticCheck(
                id = DiagnosticCheckId.PROMOTED_LIVE_UPDATES,
                title = "Live Updates Capsule",
                summary = "Standard chronometer",
                detail = "Android 16 Promoted Live Updates apply on API 36+; using ongoing countdown notifications.",
                status = DiagnosticCheckStatus.NOT_APPLICABLE,
                affectedTiers = setOf(PriorityTier.VERY_HIGH)
            )
        }

        val ok = snapshot.canPostPromotedNotifications
        return DiagnosticCheck(
            id = DiagnosticCheckId.PROMOTED_LIVE_UPDATES,
            title = "Live Updates Capsule",
            summary = if (ok) "Promoted capsule ready" else "Promotion disabled",
            detail = if (ok) {
                "Very High countdowns and Safety Net alerts can appear in the live status capsule."
            } else {
                "Allow Live Updates in Android settings so Very High countdowns stay visible in the status capsule."
            },
            status = if (ok) DiagnosticCheckStatus.OK else DiagnosticCheckStatus.WARNING,
            affectedTiers = setOf(PriorityTier.VERY_HIGH),
            actionLabel = if (ok) null else "Allow"
        )
    }

    private fun evaluateTierReport(
        tier: PriorityTier,
        snapshot: DeviceCapabilitySnapshot,
        allChecks: List<DiagnosticCheck>
    ): TierReadinessReport {
        val byId = allChecks.associateBy { it.id }
        val blocking = mutableListOf<DiagnosticCheck>()
        val warnings = mutableListOf<DiagnosticCheck>()
        var applicableCount = 0
        var passedCount = 0

        fun assess(id: DiagnosticCheckId, required: Boolean, checkOkOverride: Boolean? = null) {
            val base = byId[id] ?: return
            if (base.status == DiagnosticCheckStatus.NOT_APPLICABLE && checkOkOverride == null) return
            applicableCount++
            val isOk = checkOkOverride ?: (base.status == DiagnosticCheckStatus.OK)
            if (isOk) {
                passedCount++
            } else {
                val adjusted = if (id == DiagnosticCheckId.TIER_CHANNEL_HEALTH) {
                    base.copy(
                        status = if (required) DiagnosticCheckStatus.BLOCKING else DiagnosticCheckStatus.WARNING,
                        targetChannelId = channelIdForTier(tier)
                    )
                } else {
                    base.copy(status = if (required) DiagnosticCheckStatus.BLOCKING else DiagnosticCheckStatus.WARNING)
                }
                if (required) {
                    blocking += adjusted
                } else {
                    warnings += adjusted
                }
            }
        }

        val tierChannelId = channelIdForTier(tier)
        val tierChannelImportance = snapshot.channelImportances[tierChannelId]
        val tierChannelOk = tierChannelImportance == null ||
            (tierChannelImportance != IMPORTANCE_NONE && tierChannelImportance >= minimumImportanceForTier(tier))

        when (tier) {
            PriorityTier.LOW -> {
                assess(DiagnosticCheckId.POST_NOTIFICATIONS, required = true)
                assess(DiagnosticCheckId.TIER_CHANNEL_HEALTH, required = true, checkOkOverride = tierChannelOk)
                assess(DiagnosticCheckId.EXACT_ALARMS, required = false)
            }

            PriorityTier.MEDIUM -> {
                assess(DiagnosticCheckId.POST_NOTIFICATIONS, required = true)
                assess(DiagnosticCheckId.TIER_CHANNEL_HEALTH, required = true, checkOkOverride = tierChannelOk)
                assess(DiagnosticCheckId.EXACT_ALARMS, required = true)
                assess(DiagnosticCheckId.VIBRATOR_HARDWARE, required = true)
                assess(DiagnosticCheckId.BATTERY_OPTIMIZATION, required = false)
            }

            PriorityTier.HIGH -> {
                assess(DiagnosticCheckId.POST_NOTIFICATIONS, required = true)
                assess(DiagnosticCheckId.TIER_CHANNEL_HEALTH, required = true, checkOkOverride = tierChannelOk)
                assess(DiagnosticCheckId.EXACT_ALARMS, required = true)
                assess(DiagnosticCheckId.FULL_SCREEN_INTENT, required = false)
                assess(DiagnosticCheckId.BATTERY_OPTIMIZATION, required = false)
                assess(DiagnosticCheckId.ALARM_AUDIO_VOLUME, required = false)
                assess(DiagnosticCheckId.VIBRATOR_HARDWARE, required = false)
                assess(DiagnosticCheckId.DND_POLICY_ACCESS, required = false)
            }

            PriorityTier.VERY_HIGH -> {
                assess(DiagnosticCheckId.POST_NOTIFICATIONS, required = true)
                assess(DiagnosticCheckId.TIER_CHANNEL_HEALTH, required = true, checkOkOverride = tierChannelOk)
                assess(DiagnosticCheckId.EXACT_ALARMS, required = true)
                assess(DiagnosticCheckId.FULL_SCREEN_INTENT, required = snapshot.sdkInt >= 34)
                assess(DiagnosticCheckId.BATTERY_OPTIMIZATION, required = true)
                assess(DiagnosticCheckId.VIBRATOR_HARDWARE, required = true)
                assess(DiagnosticCheckId.DND_POLICY_ACCESS, required = false)
                assess(DiagnosticCheckId.ALARM_AUDIO_VOLUME, required = false)
                assess(DiagnosticCheckId.PROMOTED_LIVE_UPDATES, required = false)
            }
        }

        return TierReadinessReport(
            tier = tier,
            isReady = blocking.isEmpty(),
            hasWarnings = warnings.isNotEmpty(),
            blockingChecks = blocking,
            warningChecks = warnings,
            passedCount = passedCount,
            totalApplicableCount = applicableCount
        )
    }
}
