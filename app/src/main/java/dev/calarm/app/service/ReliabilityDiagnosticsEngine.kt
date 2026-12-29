package dev.calarm.app.service

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.domain.diagnostics.DeviceCapabilitySnapshot
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.DiagnosticCheckId
import dev.calarm.app.domain.diagnostics.ReliabilityDiagnosticsPolicy
import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReliabilityDiagnosticsEngine @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val notificationManager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    private val powerManager: PowerManager
        get() = context.getSystemService(PowerManager::class.java)

    private val audioManager: AudioManager
        get() = context.getSystemService(AudioManager::class.java)

    fun captureCapabilities(): DeviceCapabilitySnapshot {
        val sdkInt = Build.VERSION.SDK_INT
        val postNotifGranted = sdkInt < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        val areNotifsEnabled = runCatching {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }.getOrDefault(false)

        val channelIds = listOf(
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_LOW,
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_MEDIUM,
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_HIGH,
            ReliabilityDiagnosticsPolicy.CHANNEL_TIER_VERY_HIGH,
            ReliabilityDiagnosticsPolicy.CHANNEL_PRE_REMINDERS,
            ReliabilityDiagnosticsPolicy.CHANNEL_LIVE_CAPSULE
        )
        val channelImportances = buildMap {
            for (channelId in channelIds) {
                val ch = runCatching { notificationManager.getNotificationChannel(channelId) }.getOrNull()
                if (ch != null) {
                    put(channelId, ch.importance)
                }
            }
        }

        val exactAlarms = sdkInt < Build.VERSION_CODES.S ||
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)

        val fullScreenIntent = sdkInt < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
            runCatching { notificationManager.canUseFullScreenIntent() }.getOrDefault(false)

        val batteryUnrestricted = runCatching {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(false)

        val dndAccess = runCatching {
            notificationManager.isNotificationPolicyAccessGranted
        }.getOrDefault(false)

        val veryHighBypassDnd = runCatching {
            notificationManager
                .getNotificationChannel(ReliabilityDiagnosticsPolicy.CHANNEL_TIER_VERY_HIGH)
                ?.canBypassDnd()
        }.getOrNull() ?: false

        val alarmVol = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_ALARM) }.getOrDefault(0)
        val alarmMax = runCatching { audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM) }
            .getOrDefault(7)
            .coerceAtLeast(1)

        val vibrator = getSystemVibrator()
        val hasVibrator = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
        val hasAmplitude = runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)

        val promotedLiveUpdates = if (sdkInt >= 36) {
            runCatching { notificationManager.canPostPromotedNotifications() }.getOrDefault(false)
        } else {
            true
        }

        val islandInfo = DeviceIslandDetector.detect()
        return DeviceCapabilitySnapshot(
            sdkInt = sdkInt,
            postNotificationsPermissionGranted = postNotifGranted,
            areNotificationsEnabled = areNotifsEnabled,
            channelImportances = channelImportances,
            canScheduleExactAlarms = exactAlarms,
            canUseFullScreenIntent = fullScreenIntent,
            isIgnoringBatteryOptimizations = batteryUnrestricted,
            isNotificationPolicyAccessGranted = dndAccess,
            veryHighChannelCanBypassDnd = veryHighBypassDnd,
            alarmStreamVolume = alarmVol,
            alarmStreamMaxVolume = alarmMax,
            hasVibrator = hasVibrator,
            hasAmplitudeControl = hasAmplitude,
            canPostPromotedNotifications = promotedLiveUpdates,
            manufacturer = Build.MANUFACTURER.orEmpty(),
            oemBatteryHint = buildOemBatteryHint(islandInfo)
        )
    }

    fun evaluate(): SystemHealthSnapshot =
        ReliabilityDiagnosticsPolicy.evaluate(
            snapshot = captureCapabilities(),
            evaluatedAtEpochMs = System.currentTimeMillis()
        )

    fun buildRemediationIntent(check: DiagnosticCheck): Intent =
        buildRemediationIntent(check.id, check.targetChannelId)

    fun buildRemediationIntent(
        checkId: DiagnosticCheckId,
        targetChannelId: String? = null
    ): Intent {
        val pkg = context.packageName
        val pkgUri = Uri.parse("package:$pkg")
        val intent = when (checkId) {
            DiagnosticCheckId.POST_NOTIFICATIONS -> {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                }
            }

            DiagnosticCheckId.TIER_CHANNEL_HEALTH -> {
                if (!targetChannelId.isNullOrBlank()) {
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                        putExtra(Settings.EXTRA_CHANNEL_ID, targetChannelId)
                    }
                } else {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                    }
                }
            }

            DiagnosticCheckId.EXACT_ALARMS -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                        data = pkgUri
                    }
                } else {
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = pkgUri
                    }
                }
            }

            DiagnosticCheckId.FULL_SCREEN_INTENT -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                        data = pkgUri
                    }
                } else {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                    }
                }
            }

            DiagnosticCheckId.BATTERY_OPTIMIZATION -> {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }

            DiagnosticCheckId.DND_POLICY_ACCESS -> {
                if (!targetChannelId.isNullOrBlank()) {
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                        putExtra(Settings.EXTRA_CHANNEL_ID, targetChannelId)
                    }
                } else {
                    Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
                }
            }

            DiagnosticCheckId.ALARM_AUDIO_VOLUME,
            DiagnosticCheckId.VIBRATOR_HARDWARE -> {
                Intent(Settings.ACTION_SOUND_SETTINGS)
            }

            DiagnosticCheckId.PROMOTED_LIVE_UPDATES -> {
                if (Build.VERSION.SDK_INT >= 36) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                    }
                } else {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                    }
                }
            }
        }
        return intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun launchRemediation(launcherContext: Context, check: DiagnosticCheck): Boolean {
        val primary = buildRemediationIntent(check)
        val launched = runCatching {
            launcherContext.startActivity(primary)
            true
        }.getOrDefault(false)
        if (launched) return true

        val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            launcherContext.startActivity(fallback)
            true
        }.getOrDefault(false)
    }

    private fun buildOemBatteryHint(info: DeviceIslandInfo): String? = when (info.family) {
        DeviceIslandFamily.XIAOMI_HYPER_ISLAND ->
            "On HyperOS/MIUI, also enable Autostart and set Battery Saver to No Restrictions."
        DeviceIslandFamily.VIVO_ORIGIN_ISLAND ->
            "On OriginOS/FuntouchOS, allow High Background Power Consumption for Calarm."
        DeviceIslandFamily.SAMSUNG_NOW_BAR ->
            "On One UI, set Calarm Battery to Unrestricted and exclude it from Sleeping Apps."
        DeviceIslandFamily.OPLUS_LIVE_ALERTS ->
            "On ColorOS/OxygenOS/Realme UI, enable Auto-launch and Allow Background Activity."
        DeviceIslandFamily.HONOR_MAGIC_CAPSULE ->
            "On MagicOS, switch App Launch for Calarm to Manage Manually."
        DeviceIslandFamily.MEIZU_LIVE_CAPSULE ->
            "On Flyme OS, allow background running for Calarm."
        DeviceIslandFamily.ANDROID_LIVE_UPDATES -> null
    }

    private fun getSystemVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}
