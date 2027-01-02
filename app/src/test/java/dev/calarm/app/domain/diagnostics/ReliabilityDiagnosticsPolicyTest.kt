package dev.calarm.app.domain.diagnostics

import dev.calarm.app.domain.model.HapticEngineTier
import dev.calarm.app.domain.model.PriorityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReliabilityDiagnosticsPolicyTest {

    private fun healthySnapshot(sdkInt: Int = 36): DeviceCapabilitySnapshot = DeviceCapabilitySnapshot(
        sdkInt = sdkInt,
        postNotificationsPermissionGranted = true,
        areNotificationsEnabled = true,
        channelImportances = mapOf(
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_LOW to ReliabilityDiagnosticsPolicy.IMPORTANCE_DEFAULT,
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_MEDIUM to ReliabilityDiagnosticsPolicy.IMPORTANCE_HIGH,
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_HIGH to ReliabilityDiagnosticsPolicy.IMPORTANCE_HIGH,
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_VERY_HIGH to ReliabilityDiagnosticsPolicy.IMPORTANCE_HIGH,
            ReliabilityDiagnosticsPolicy.CHANNEL_PRE_REMINDERS to ReliabilityDiagnosticsPolicy.IMPORTANCE_DEFAULT,
            ReliabilityDiagnosticsPolicy.CHANNEL_LIVE_CAPSULE to ReliabilityDiagnosticsPolicy.IMPORTANCE_DEFAULT
        ),
        canScheduleExactAlarms = true,
        canUseFullScreenIntent = true,
        isIgnoringBatteryOptimizations = true,
        isNotificationPolicyAccessGranted = true,
        veryHighChannelCanBypassDnd = true,
        alarmStreamVolume = 6,
        alarmStreamMaxVolume = 7,
        hasVibrator = true,
        hasAmplitudeControl = true,
        canPostPromotedNotifications = true
    )

    @Test
    fun `fully healthy device passes every check and marks all four tiers ready`() {
        val health = ReliabilityDiagnosticsPolicy.evaluate(healthySnapshot())
        assertTrue(health.isFullyReady)
        assertEquals(0, health.blockingCount)
        assertEquals(0, health.warningCount)
        for (tier in PriorityTier.entries) {
            val report = health.reportFor(tier)
            assertTrue("${tier.displayName} should be ready", report.isReady)
            assertFalse("${tier.displayName} should have no warnings", report.hasWarnings)
        }
    }

    @Test
    fun `missing full screen intent and battery restriction block very high while keeping low ready`() {
        val degraded = healthySnapshot(sdkInt = 35).copy(
            canUseFullScreenIntent = false,
            isIgnoringBatteryOptimizations = false,
            isNotificationPolicyAccessGranted = false,
            veryHighChannelCanBypassDnd = false
        )

        val health = ReliabilityDiagnosticsPolicy.evaluate(degraded)

        val lowReport = health.reportFor(PriorityTier.LOW)
        assertTrue("LOW should stay ready when FSI/battery/DND are missing", lowReport.isReady)
        assertFalse(lowReport.hasWarnings)

        val mediumReport = health.reportFor(PriorityTier.MEDIUM)
        assertTrue("MEDIUM only recommends battery exemption", mediumReport.isReady)
        assertTrue(mediumReport.hasWarnings)

        val highReport = health.reportFor(PriorityTier.HIGH)
        assertTrue("HIGH treats FSI/battery/DND as warnings", highReport.isReady)
        assertTrue(highReport.warningChecks.any { it.id == DiagnosticCheckId.FULL_SCREEN_INTENT })

        val vhReport = health.reportFor(PriorityTier.VERY_HIGH)
        assertFalse("VERY_HIGH must be blocked without FSI and battery exemption", vhReport.isReady)
        assertTrue(vhReport.blockingChecks.any { it.id == DiagnosticCheckId.FULL_SCREEN_INTENT })
        assertTrue(vhReport.blockingChecks.any { it.id == DiagnosticCheckId.BATTERY_OPTIMIZATION })
        assertTrue(vhReport.warningChecks.any { it.id == DiagnosticCheckId.DND_POLICY_ACCESS })
    }

    @Test
    fun `muted specific tier channel blocks only that tier and preserves other tiers`() {
        val base = healthySnapshot()
        val mutedHighOnly = base.copy(
            channelImportances = base.channelImportances + mapOf(
                ReliabilityDiagnosticsPolicy.CHANNEL_TIER_HIGH to ReliabilityDiagnosticsPolicy.IMPORTANCE_NONE
            )
        )

        val health = ReliabilityDiagnosticsPolicy.evaluate(mutedHighOnly)
        assertTrue(health.reportFor(PriorityTier.LOW).isReady)
        assertTrue(health.reportFor(PriorityTier.MEDIUM).isReady)
        assertFalse(health.reportFor(PriorityTier.HIGH).isReady)
        assertTrue(health.reportFor(PriorityTier.VERY_HIGH).isReady)

        val highChannelIssue = health.reportFor(PriorityTier.HIGH).blockingChecks
            .first { it.id == DiagnosticCheckId.TIER_CHANNEL_HEALTH }
        assertEquals(ReliabilityDiagnosticsPolicy.CHANNEL_TIER_HIGH, highChannelIssue.targetChannelId)
    }

    @Test
    fun `revoked exact alarms block medium high very high and warn on low`() {
        val health = ReliabilityDiagnosticsPolicy.evaluate(
            healthySnapshot(sdkInt = 34).copy(canScheduleExactAlarms = false)
        )
        assertTrue(health.reportFor(PriorityTier.LOW).isReady)
        assertTrue(health.reportFor(PriorityTier.LOW).hasWarnings)
        assertFalse(health.reportFor(PriorityTier.MEDIUM).isReady)
        assertFalse(health.reportFor(PriorityTier.HIGH).isReady)
        assertFalse(health.reportFor(PriorityTier.VERY_HIGH).isReady)
    }

    @Test
    fun `zero alarm volume warns high and very high while api 35 marks promoted live updates not applicable`() {
        val health = ReliabilityDiagnosticsPolicy.evaluate(
            healthySnapshot(sdkInt = 35).copy(
                alarmStreamVolume = 0,
                canPostPromotedNotifications = false
            )
        )
        assertEquals(
            DiagnosticCheckStatus.NOT_APPLICABLE,
            health.checkById(DiagnosticCheckId.PROMOTED_LIVE_UPDATES)?.status
        )
        assertTrue(health.reportFor(PriorityTier.HIGH).warningChecks.any { it.id == DiagnosticCheckId.ALARM_AUDIO_VOLUME })
        assertTrue(health.reportFor(PriorityTier.VERY_HIGH).warningChecks.any { it.id == DiagnosticCheckId.ALARM_AUDIO_VOLUME })
        assertFalse(health.reportFor(PriorityTier.MEDIUM).warningChecks.any { it.id == DiagnosticCheckId.ALARM_AUDIO_VOLUME })
    }

    @Test
    fun `missing vibrator hardware blocks medium and very high`() {
        val health = ReliabilityDiagnosticsPolicy.evaluate(
            healthySnapshot().copy(hasVibrator = false, hasAmplitudeControl = false)
        )
        assertFalse(health.reportFor(PriorityTier.MEDIUM).isReady)
        assertFalse(health.reportFor(PriorityTier.VERY_HIGH).isReady)
        assertTrue(health.reportFor(PriorityTier.LOW).isReady)
    }

    @Test
    fun `low priority channel uses v2 identifier distinct from legacy vibrating channel`() {
        assertEquals("calarm_tier_low_v2", ReliabilityDiagnosticsPolicy.CHANNEL_TIER_LOW)
        assertEquals("calarm_tier_low", ReliabilityDiagnosticsPolicy.LEGACY_CHANNEL_TIER_LOW)
        assertEquals(
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_LOW,
            ReliabilityDiagnosticsPolicy.channelIdForTier(PriorityTier.LOW)
        )
    }

    @Test
    fun `vibrator hardware diagnostic reports HD linear motor tier and resonant frequency`() {
        val hdLinear = DeviceCapabilitySnapshot(
            sdkInt = 36,
            postNotificationsPermissionGranted = true,
            areNotificationsEnabled = true,
            canScheduleExactAlarms = true,
            canUseFullScreenIntent = true,
            isIgnoringBatteryOptimizations = true,
            isNotificationPolicyAccessGranted = true,
            veryHighChannelCanBypassDnd = true,
            alarmStreamVolume = 6,
            alarmStreamMaxVolume = 7,
            hasVibrator = true,
            hasAmplitudeControl = true,
            canPostPromotedNotifications = true,
            hapticEngineTier = HapticEngineTier.LRA_ENVELOPE,
            resonantFrequencyHz = 170.4f
        )
        val health = ReliabilityDiagnosticsPolicy.evaluate(hdLinear)
        val vibCheck = health.checkById(DiagnosticCheckId.VIBRATOR_HARDWARE)!!
        assertEquals(DiagnosticCheckStatus.OK, vibCheck.status)
        assertEquals("HD Linear motor ready (170 Hz)", vibCheck.summary)
    }

    @Test
    fun `permanently denied notifications routes to OS settings instead of runtime prompt and missing vibrator has null actionLabel`() {
        assertTrue(
            NotificationPermissionRouter.shouldLaunchRuntimePrompt(
                sdkInt = 35,
                permissionGranted = false,
                shouldShowRationale = false,
                hasRequestedBefore = false
            )
        )
        assertTrue(
            NotificationPermissionRouter.shouldLaunchRuntimePrompt(
                sdkInt = 35,
                permissionGranted = false,
                shouldShowRationale = true,
                hasRequestedBefore = true
            )
        )
        assertFalse(
            NotificationPermissionRouter.shouldLaunchRuntimePrompt(
                sdkInt = 35,
                permissionGranted = false,
                shouldShowRationale = false,
                hasRequestedBefore = true
            )
        )
        assertFalse(
            NotificationPermissionRouter.shouldLaunchRuntimePrompt(
                sdkInt = 32,
                permissionGranted = false,
                shouldShowRationale = false,
                hasRequestedBefore = false
            )
        )

        val noVibratorHealth = ReliabilityDiagnosticsPolicy.evaluate(
            healthySnapshot().copy(hasVibrator = false, hasAmplitudeControl = false)
        )
        val vibCheck = noVibratorHealth.checkById(DiagnosticCheckId.VIBRATOR_HARDWARE)!!
        assertEquals(DiagnosticCheckStatus.BLOCKING, vibCheck.status)
        assertEquals(null, vibCheck.actionLabel)
    }
}
