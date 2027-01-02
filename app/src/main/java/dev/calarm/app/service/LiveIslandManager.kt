package dev.calarm.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.MainActivity
import dev.calarm.app.R
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.ui.ringing.AlarmRingingActivity
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

enum class DeviceIslandFamily {
    VIVO_ORIGIN_ISLAND,
    XIAOMI_HYPER_ISLAND,
    SAMSUNG_NOW_BAR,
    OPLUS_LIVE_ALERTS,
    HONOR_MAGIC_CAPSULE,
    MEIZU_LIVE_CAPSULE,
    ANDROID_LIVE_UPDATES
}

data class DeviceIslandInfo(
    val family: DeviceIslandFamily,
    val featureName: String,
    val osName: String,
    val setupHint: String,
    val supportsHyperOsFocusExtras: Boolean = false
)

object DeviceIslandDetector {

    fun detect(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): DeviceIslandInfo {
        val m = manufacturer.trim().lowercase()
        val b = brand.trim().lowercase()

        return when {
            m.contains("vivo") || b.contains("vivo") || m.contains("iqoo") || b.contains("iqoo") ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.VIVO_ORIGIN_ISLAND,
                    featureName = "Origin Island",
                    osName = "OriginOS / FuntouchOS",
                    setupHint = "Uses Android 16 Live Updates (Promoted Ongoing) mapped into Origin Island on OriginOS 6+."
                )

            m.contains("xiaomi") || b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.XIAOMI_HYPER_ISLAND,
                    featureName = "Hyper Island",
                    osName = "Xiaomi HyperOS",
                    setupHint = "Uses Android 16 Live Updates + HyperOS Focus Notification payload (miui.focus.param).",
                    supportsHyperOsFocusExtras = true
                )

            m.contains("samsung") || b.contains("samsung") ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.SAMSUNG_NOW_BAR,
                    featureName = "Now Bar",
                    osName = "Samsung One UI",
                    setupHint = "Uses Android 16 Live Updates promoted to Samsung Now Bar & lock-screen live notifications."
                )

            m.contains("oppo") || b.contains("oppo") ||
                m.contains("oneplus") || b.contains("oneplus") ||
                m.contains("realme") || b.contains("realme") ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.OPLUS_LIVE_ALERTS,
                    featureName = "Live Alerts / Fluid Cloud",
                    osName = "ColorOS / OxygenOS / Realme UI",
                    setupHint = "Uses Android 16 Live Updates for the camera-cutout Live Alerts / Fluid Cloud capsule."
                )

            m.contains("honor") || b.contains("honor") ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.HONOR_MAGIC_CAPSULE,
                    featureName = "Magic Capsule",
                    osName = "Honor MagicOS",
                    setupHint = "Uses Android 16 Live Updates mapped to Magic Capsule & ongoing chronometer notifications."
                )

            m.contains("meizu") || b.contains("meizu") ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.MEIZU_LIVE_CAPSULE,
                    featureName = "Live Capsule",
                    osName = "Flyme OS",
                    setupHint = "Uses Android 16 Live Updates promoted ongoing capsule."
                )

            else ->
                DeviceIslandInfo(
                    family = DeviceIslandFamily.ANDROID_LIVE_UPDATES,
                    featureName = "Live Updates Capsule",
                    osName = "Android 16+ Live Updates",
                    setupHint = "Uses standard Android 16 Promoted Ongoing Notifications (Pixel, Nothing OS, Motorola, AOSP)."
                )
        }
    }
}

object LiveIslandFormatter {

    const val VERY_HIGH_ACCENT_ARGB = 0xFFFF5C72L
    const val HIGH_ACCENT_ARGB = 0xFFFFB347L
    const val MEDIUM_ACCENT_ARGB = 0xFF7AA2FFL

    fun priorityAccentArgb(tier: PriorityTier, fallbackAccentArgb: Long): Long = when (tier) {
        PriorityTier.VERY_HIGH -> VERY_HIGH_ACCENT_ARGB
        PriorityTier.HIGH -> HIGH_ACCENT_ARGB
        PriorityTier.MEDIUM -> MEDIUM_ACCENT_ARGB
        PriorityTier.LOW -> fallbackAccentArgb
    }

    fun compactChipText(
        minutesRemaining: Long,
        formatted24hTime: String,
        isSnoozed: Boolean = false,
        isRinging: Boolean = false
    ): String = when {
        isRinging -> "Ring"
        isSnoozed -> if (minutesRemaining <= 60) "Zzz ${minutesRemaining.coerceAtLeast(1)}m" else "Snooze"
        minutesRemaining < 1 -> "<1m"
        minutesRemaining < 60 -> "${minutesRemaining}m"
        minutesRemaining < 600 -> "${minutesRemaining / 60}h${minutesRemaining % 60}m".take(7)
        else -> formatted24hTime.take(7)
    }

    fun priorityChipText(
        tier: PriorityTier,
        minutesRemaining: Long,
        formatted24hTime: String,
        isSnoozed: Boolean = false,
        isRinging: Boolean = false
    ): String {
        if (tier != PriorityTier.VERY_HIGH) {
            return compactChipText(minutesRemaining, formatted24hTime, isSnoozed, isRinging)
        }
        return when {
            isRinging -> "! Ring"
            isSnoozed -> if (minutesRemaining <= 60) "! ${minutesRemaining.coerceAtLeast(1)}m" else "! Zzz"
            minutesRemaining < 1 -> "! <1m"
            minutesRemaining < 60 -> "! ${minutesRemaining}m"
            minutesRemaining < 600 -> "!${minutesRemaining / 60}h${minutesRemaining % 60}m".take(7)
            else -> "! ${formatted24hTime.take(5)}".take(7)
        }
    }

    fun safetyNetPendingChipText(minutesRemaining: Long): String = when {
        minutesRemaining < 1 -> "! <1m"
        minutesRemaining < 60 -> "! ${minutesRemaining}m"
        else -> "! 1h+"
    }

    const val STALE_PRE_TRIGGER_GRACE_MS = 5_000L

    fun isStalePreTrigger(
        targetTriggerEpochMs: Long,
        nowEpochMs: Long,
        graceMs: Long = STALE_PRE_TRIGGER_GRACE_MS
    ): Boolean = targetTriggerEpochMs <= nowEpochMs + graceMs

    fun selectUpcomingCandidateForLiveIsland(
        upcoming: List<ResolvedAlarmInstance>,
        nowEpochMs: Long
    ): ResolvedAlarmInstance? {
        val activePriorityCountdown = upcoming.firstOrNull { inst ->
            val pre = inst.effectivePolicy.preReminders
            val remainingMs = inst.effectiveEpochMs - nowEpochMs
            pre.enableLiveCountdown &&
                remainingMs > 0L &&
                remainingMs <= pre.liveCountdownLeadMinutes.coerceAtLeast(1).toLong() * 60_000L
        }
        return activePriorityCountdown ?: upcoming.firstOrNull()
    }

    fun shouldShowUpcoming(
        window: LiveIslandWindow,
        enabled: Boolean,
        isSnoozed: Boolean,
        remainingMs: Long,
        preReminderLeadMinutes: List<Int>,
        priorityLiveCountdownEnabled: Boolean,
        priorityLiveCountdownLeadMinutes: Int
    ): Boolean {
        val safeRemainingMs = remainingMs.coerceAtLeast(0L)
        val inPriorityLiveWindow = priorityLiveCountdownEnabled &&
            safeRemainingMs <= priorityLiveCountdownLeadMinutes.coerceAtLeast(1).toLong() * 60_000L
        if (inPriorityLiveWindow) return true
        if (!enabled || window == LiveIslandWindow.OFF) return false

        return when (window) {
            LiveIslandWindow.OFF -> false
            LiveIslandWindow.WITHIN_5_MINUTES -> isSnoozed || safeRemainingMs <= 5L * 60_000L
            LiveIslandWindow.ALWAYS_NEXT -> true
            LiveIslandWindow.WITHIN_2_HOURS -> isSnoozed || safeRemainingMs <= 120L * 60_000L
            LiveIslandWindow.PRE_RING_AND_SNOOZE -> {
                val preMin = (preReminderLeadMinutes.maxOrNull() ?: 15).coerceAtLeast(15).toLong()
                isSnoozed || safeRemainingMs <= preMin * 60_000L
            }
        }
    }

    fun computeProgressPercent(minutesRemaining: Long, windowMinutes: Long): Int {
        if (windowMinutes <= 0L) return 50
        val clamped = minutesRemaining.coerceIn(0L, windowMinutes)
        val elapsed = windowMinutes - clamped
        return ((elapsed.toDouble() / windowMinutes.toDouble()) * 100.0).toInt().coerceIn(4, 100)
    }

    fun buildHyperOsFocusJson(
        title: String,
        subtitle: String,
        shortChip: String
    ): String {
        val escTitle = jsonEsc(title.take(40))
        val escSub = jsonEsc(subtitle.take(64))
        val escChip = jsonEsc(shortChip.take(7))
        return """{"param_v2":{"protocol":1,"business":"alarm","enableFloat":true,"updatable":true,"cancel":false,"ticker":"$escTitle • $escChip","param_island":{"islandProperty":1,"bigIslandArea":{"imageTextInfoLeft":{"type":1,"title":"$escTitle","content":"$escSub"}},"smallIslandArea":{"picInfo":{"key":"pic.app.icon"}}}}}"""
    }

    private fun jsonEsc(value: String): String = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append(' ')
                '\r' -> append(' ')
                else -> append(ch)
            }
        }
    }
}

@Singleton
class LiveIslandManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val manager: NotificationManager
        get() = context.getSystemService(NotificationManager::class.java)

    val deviceInfo: DeviceIslandInfo by lazy { DeviceIslandDetector.detect() }

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_LIVE_CAPSULE,
            context.getString(R.string.channel_live_capsule_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_live_capsule_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        runCatching { manager.createNotificationChannel(channel) }
    }

    fun isAndroid16OrHigher(): Boolean = Build.VERSION.SDK_INT >= 36

    fun canPostPromotedNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= 36) {
            runCatching { manager.canPostPromotedNotifications() }.getOrDefault(false)
        } else {
            true
        }
    }

    fun createPromotionSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= 36) {
            Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        }
    }

    fun syncUpcoming(
        nextUpcoming: ResolvedAlarmInstance?,
        enabled: Boolean,
        window: LiveIslandWindow,
        defaultDelayMinutes: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        if (nextUpcoming == null) {
            clearCapsule()
            return
        }

        val policy = nextUpcoming.effectivePolicy
        val remainingMs = (nextUpcoming.effectiveEpochMs - nowEpochMs).coerceAtLeast(0L)
        val minutesUntil = remainingMs / 60_000L
        val inPriorityLiveWindow = policy.preReminders.enableLiveCountdown &&
            remainingMs <= policy.preReminders.liveCountdownLeadMinutes.coerceAtLeast(1).toLong() * 60_000L

        val shouldShow = LiveIslandFormatter.shouldShowUpcoming(
            window = window,
            enabled = enabled,
            isSnoozed = nextUpcoming.isSnoozed,
            remainingMs = remainingMs,
            preReminderLeadMinutes = policy.preReminders.leadMinutes,
            priorityLiveCountdownEnabled = policy.preReminders.enableLiveCountdown,
            priorityLiveCountdownLeadMinutes = policy.preReminders.liveCountdownLeadMinutes
        )

        if (!shouldShow) {
            clearCapsule()
            return
        }

        ensureChannel()
        val payload = AlarmTriggerPayload.fromInstance(nextUpcoming)
        val windowMax = if (inPriorityLiveWindow) {
            policy.preReminders.liveCountdownLeadMinutes.toLong().coerceAtLeast(5L)
        } else {
            window.maxMinutesAhead ?: 120L
        }
        val progress = LiveIslandFormatter.computeProgressPercent(minutesUntil, windowMax)
        val time24 = nextUpcoming.effectiveTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        val shortChip = LiveIslandFormatter.priorityChipText(
            tier = policy.tier,
            minutesRemaining = minutesUntil,
            formatted24hTime = time24,
            isSnoozed = nextUpcoming.isSnoozed,
            isRinging = false
        )

        val subtitle = buildString {
            append(policy.tier.displayName)
            append(" • ")
            append(nextUpcoming.template.name)
            append(" • ")
            append(time24)
            if (nextUpcoming.isSnoozed) append(" • Snoozed")
            if (policy.alertMode == AlertMode.VIBRATE_ONLY && policy.tier != PriorityTier.LOW) append(" • Vibrate")
        }

        val delayAction = buildBroadcastAction(
            action = AlarmReceiver.ACTION_DELAY,
            payload = payload,
            extraMinutes = defaultDelayMinutes,
            salt = 71
        )
        val skipAction = buildBroadcastAction(
            action = AlarmReceiver.ACTION_SKIP,
            payload = payload,
            extraMinutes = null,
            salt = 72
        )

        val accentColor = LiveIslandFormatter.priorityAccentArgb(
            tier = policy.tier,
            fallbackAccentArgb = nextUpcoming.template.accentColorArgb
        )

        val notification = buildPromotedLiveNotification(
            title = nextUpcoming.item.title,
            subtitle = subtitle,
            shortChip = shortChip,
            triggerEpochMs = nextUpcoming.effectiveEpochMs,
            useCountdownChronometer = minutesUntil <= 180L,
            progressPercent = progress,
            accentColorArgb = accentColor,
            actions = listOf(
                "Delay +${defaultDelayMinutes}m" to delayAction,
                "Skip" to skipAction
            )
        )

        manager.notify(LIVE_CAPSULE_NOTIFICATION_ID, notification)
    }

    fun showPriorityCountdown(
        payload: AlarmTriggerPayload,
        triggerEpochMs: Long,
        leadWindowMinutes: Int = 60,
        defaultDelayMinutes: Int = 10,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        ensureChannel()
        val minutesUntil = ((triggerEpochMs - nowEpochMs) / 60_000L).coerceAtLeast(0L)
        val shortChip = LiveIslandFormatter.priorityChipText(
            tier = payload.priorityTier,
            minutesRemaining = minutesUntil,
            formatted24hTime = payload.formattedTime
        )
        val subtitle = buildString {
            append(payload.priorityTier.displayName)
            append(" Countdown • ")
            append(payload.templateName.ifBlank { "Calarm" })
            append(" • ")
            append(payload.formattedTime)
        }

        val delayAction = buildBroadcastAction(
            action = AlarmReceiver.ACTION_DELAY,
            payload = payload,
            extraMinutes = defaultDelayMinutes,
            salt = 83
        )
        val skipAction = buildBroadcastAction(
            action = AlarmReceiver.ACTION_SKIP,
            payload = payload,
            extraMinutes = null,
            salt = 84
        )
        val accentColor = LiveIslandFormatter.priorityAccentArgb(
            tier = payload.priorityTier,
            fallbackAccentArgb = payload.accentColorArgb
        )

        val notification = buildPromotedLiveNotification(
            title = payload.title,
            subtitle = subtitle,
            shortChip = shortChip,
            triggerEpochMs = triggerEpochMs,
            useCountdownChronometer = minutesUntil <= 180L,
            progressPercent = LiveIslandFormatter.computeProgressPercent(
                minutesRemaining = minutesUntil,
                windowMinutes = leadWindowMinutes.toLong().coerceAtLeast(5L)
            ),
            accentColorArgb = accentColor,
            actions = listOf(
                "Delay +${defaultDelayMinutes}m" to delayAction,
                "Skip" to skipAction
            )
        )

        manager.notify(LIVE_CAPSULE_NOTIFICATION_ID, notification)
    }

    fun showSafetyNetPendingCapsule(
        payload: AlarmTriggerPayload,
        nextRetriggerEpochMs: Long,
        attemptCount: Int,
        nowEpochMs: Long = System.currentTimeMillis()
    ) {
        ensureChannel()
        val minutesUntil = ((nextRetriggerEpochMs - nowEpochMs) / 60_000L).coerceAtLeast(0L)
        val shortChip = LiveIslandFormatter.safetyNetPendingChipText(minutesUntil)
        val subtitle = "Confirm required • Re-triggers in ${minutesUntil.coerceAtLeast(1L)}m (Attempt #${attemptCount + 1})"

        val openVerifyIntent = PendingIntent.getActivity(
            context,
            (payload.requestCode + 8800) and 0x7FFFFFFF,
            Intent(context, AlarmRingingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                payload.writeToIntent(this)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val intervalMin = payload.resolvedPolicy.veryHighConfig?.safetyNetIntervalMinutes ?: 4
        val notification = buildPromotedLiveNotification(
            title = "Confirm: ${payload.title}",
            subtitle = subtitle,
            shortChip = shortChip,
            triggerEpochMs = nextRetriggerEpochMs,
            useCountdownChronometer = true,
            progressPercent = LiveIslandFormatter.computeProgressPercent(
                minutesRemaining = minutesUntil,
                windowMinutes = intervalMin.toLong().coerceAtLeast(2L)
            ),
            accentColorArgb = LiveIslandFormatter.VERY_HIGH_ACCENT_ARGB,
            actions = listOf("Open & Confirm" to openVerifyIntent),
            contentIntentOverride = openVerifyIntent
        )

        manager.notify(LIVE_CAPSULE_NOTIFICATION_ID, notification)
    }

    fun showPreRingCapsule(
        payload: AlarmTriggerPayload,
        triggerEpochMs: Long,
        defaultDelayMinutes: Int = 10
    ) {
        showPriorityCountdown(
            payload = payload,
            triggerEpochMs = triggerEpochMs,
            leadWindowMinutes = 30,
            defaultDelayMinutes = defaultDelayMinutes
        )
    }

    fun showTestCapsule(accentColorArgb: Long) {
        ensureChannel()
        val triggerEpochMs = System.currentTimeMillis() + 10 * 60_000L
        val dismissIntent = PendingIntent.getBroadcast(
            context,
            94001,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_DISMISS_LIVE_ISLAND
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = buildPromotedLiveNotification(
            title = "Calarm ${deviceInfo.featureName}",
            subtitle = "Live countdown preview • Tap Dismiss when done",
            shortChip = "10m",
            triggerEpochMs = triggerEpochMs,
            useCountdownChronometer = true,
            progressPercent = 42,
            accentColorArgb = accentColorArgb,
            actions = listOf("Dismiss Preview" to dismissIntent)
        )

        manager.notify(LIVE_CAPSULE_NOTIFICATION_ID, notification)
    }

    fun clearCapsule() {
        manager.cancel(LIVE_CAPSULE_NOTIFICATION_ID)
    }

    private fun buildPromotedLiveNotification(
        title: String,
        subtitle: String,
        shortChip: String,
        triggerEpochMs: Long,
        useCountdownChronometer: Boolean,
        progressPercent: Int,
        accentColorArgb: Long,
        actions: List<Pair<String, PendingIntent>>,
        contentIntentOverride: PendingIntent? = null
    ): Notification {
        val safeChip = shortChip.take(7)
        val openAppPending = contentIntentOverride ?: PendingIntent.getActivity(
            context,
            LIVE_CAPSULE_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = if (Build.VERSION.SDK_INT >= 36) {
            val segment = Notification.ProgressStyle.Segment(100)
                .setColor(accentColorArgb.toInt())
            val progressStyle = Notification.ProgressStyle()
                .addProgressSegment(segment)
                .setProgress(progressPercent.coerceIn(0, 100))
                .setStyledByProgress(true)

            val builder = Notification.Builder(context, CHANNEL_LIVE_CAPSULE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setCategory(Notification.CATEGORY_PROGRESS)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false)
                .setRequestPromotedOngoing(true)
                .setShortCriticalText(safeChip)
                .setStyle(progressStyle)
                .setContentIntent(openAppPending)

            if (useCountdownChronometer && triggerEpochMs > System.currentTimeMillis()) {
                builder
                    .setWhen(triggerEpochMs)
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
            }

            actions.forEach { (label, pending) ->
                builder.addAction(
                    Notification.Action.Builder(null, label, pending).build()
                )
            }

            builder.build()
        } else {
            val builder = NotificationCompat.Builder(context, CHANNEL_LIVE_CAPSULE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setAutoCancel(false)
                .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
                .setContentIntent(openAppPending)

            if (useCountdownChronometer && triggerEpochMs > System.currentTimeMillis()) {
                builder
                    .setWhen(triggerEpochMs)
                    .setShowWhen(true)
                    .setUsesChronometer(true)
                    .setChronometerCountDown(true)
            }

            actions.forEach { (label, pending) ->
                builder.addAction(0, label, pending)
            }

            builder.build().apply {
                extras.putBoolean("android.requestPromotedOngoing", true)
                extras.putString("android.shortCriticalText", safeChip)
            }
        }

        if (deviceInfo.supportsHyperOsFocusExtras) {
            notification.extras.putString(
                "miui.focus.param",
                LiveIslandFormatter.buildHyperOsFocusJson(title, subtitle, safeChip)
            )
        }

        return notification
    }

    private fun buildBroadcastAction(
        action: String,
        payload: AlarmTriggerPayload,
        extraMinutes: Int?,
        salt: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            payload.writeToIntent(this)
            if (extraMinutes != null) {
                putExtra(AlarmReceiver.EXTRA_MINUTES, extraMinutes)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            (payload.requestCode * 31 + salt) and 0x7FFFFFFF,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_LIVE_CAPSULE = "calarm_live_capsule"
        const val LIVE_CAPSULE_NOTIFICATION_ID = 41002
    }
}
