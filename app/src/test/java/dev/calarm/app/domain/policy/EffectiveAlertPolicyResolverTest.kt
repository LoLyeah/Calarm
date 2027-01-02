package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.service.AlarmTriggerPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EffectiveAlertPolicyResolverTest {

    @Test
    fun `global defaults resolve accurately across all four priority tiers`() {
        val settings = PrioritySettings()

        val low = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Low", hour = 9, minute = 0, priorityTier = PriorityTier.LOW),
            settings
        )
        assertEquals(PriorityTier.LOW, low.tier)
        assertFalse(low.usesForegroundService)
        assertFalse(low.playAlarmAudio)
        assertFalse(low.persistentVibration)
        assertFalse(low.fullScreenTakeover)
        assertFalse(low.safetyNetEnabled)
        assertTrue(low.allowDirectNotificationDismiss)
        assertTrue(low.preReminders.leadMinutes.isEmpty())
        assertFalse(low.preReminders.enableLiveCountdown)

        val medium = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Med", hour = 9, minute = 0, priorityTier = PriorityTier.MEDIUM),
            settings
        )
        assertEquals(PriorityTier.MEDIUM, medium.tier)
        assertTrue(medium.usesForegroundService)
        assertFalse(medium.playAlarmAudio)
        assertTrue(medium.persistentVibration)
        assertFalse(medium.fullScreenTakeover)
        assertFalse(medium.safetyNetEnabled)
        assertTrue(medium.allowDirectNotificationDismiss)
        assertEquals(listOf(10), medium.preReminders.leadMinutes)

        val high = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "High", hour = 7, minute = 0, priorityTier = PriorityTier.HIGH),
            settings
        )
        assertEquals(PriorityTier.HIGH, high.tier)
        assertTrue(high.usesForegroundService)
        assertTrue(high.playAlarmAudio)
        assertTrue(high.persistentVibration)
        assertTrue(high.fullScreenTakeover)
        assertFalse(high.safetyNetEnabled)
        assertFalse(high.allowDirectNotificationDismiss)
        assertEquals(DismissChallenge.SLIDE, high.highDismissChallenge)
        assertEquals(listOf(30, 5), high.preReminders.leadMinutes)

        val veryHigh = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Critical", hour = 8, minute = 0, priorityTier = PriorityTier.VERY_HIGH),
            settings
        )
        assertEquals(PriorityTier.VERY_HIGH, veryHigh.tier)
        assertTrue(veryHigh.usesForegroundService)
        assertTrue(veryHigh.playAlarmAudio)
        assertTrue(veryHigh.persistentVibration)
        assertTrue(veryHigh.fullScreenTakeover)
        assertTrue(veryHigh.bypassDndWhenPermitted)
        assertFalse(veryHigh.allowDirectNotificationDismiss)
        assertTrue(veryHigh.safetyNetEnabled)
        assertFalse(veryHigh.allowSnooze)
        assertFalse(veryHigh.canSnooze(0))
        assertTrue(low.allowSnooze)
        assertTrue(medium.allowSnooze)
        assertTrue(high.allowSnooze)
        assertNotNull(veryHigh.veryHighDismissalMode)
        assertEquals(VeryHighDismissalMode.PRESS_AND_HOLD, veryHigh.veryHighDismissalMode)
        assertEquals(listOf(60, 15, 5), veryHigh.preReminders.leadMinutes)
        assertTrue(veryHigh.preReminders.enableLiveCountdown)
    }

    @Test
    fun `partial per-item overrides inherit unspecified fields from tier defaults`() {
        val settings = PrioritySettings()
        val item = TemplateItem(
            templateId = "t",
            title = "Custom High",
            hour = 7,
            minute = 30,
            priorityTier = PriorityTier.HIGH,
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                highDismissChallenge = DismissChallenge.NONE,
                snoozeDurationMin = 15
            )
        )

        val policy = EffectiveAlertPolicyResolver.resolve(item, settings)
        assertEquals(DismissChallenge.NONE, policy.highDismissChallenge)
        assertTrue(policy.allowDirectNotificationDismiss)
        assertEquals(15, policy.snoozeDurationMin)
        assertEquals(listOf(30, 5), policy.preReminders.leadMinutes)
        assertEquals(VibrationPattern.ESCALATING, policy.vibrationPattern)
    }

    @Test
    fun `variable vibration profile resolves from tier defaults and per-item overrides including low tier`() {
        val settings = PrioritySettings()
        val lowDefault = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Water", hour = 10, minute = 0, priorityTier = PriorityTier.LOW),
            settings
        )
        assertEquals(VibrationPattern.DOUBLE_TAP, lowDefault.vibrationPattern)
        assertEquals(0.65f, lowDefault.vibrationProfile.intensityScale, 0.001f)

        val customProfile = VariableVibrationProfile.fromTapTimestamps(
            tapTimestampsMs = listOf(0L, 180L, 480L),
            intensityScale = 0.50f,
            tempoScale = 1.25f
        )
        val lowCustom = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(
                templateId = "t",
                title = "Subtle Tap",
                hour = 11,
                minute = 0,
                priorityTier = PriorityTier.LOW,
                useGlobalTierDefaults = false,
                overrides = ItemPriorityOverrides(
                    vibrationPattern = VibrationPattern.TRIPLE_TICK,
                    vibrationProfile = customProfile
                )
            ),
            settings
        )
        assertEquals(VibrationPattern.TRIPLE_TICK, lowCustom.vibrationPattern)
        assertTrue(lowCustom.vibrationProfile.hasCustomRhythm)
        assertEquals(0.50f, lowCustom.vibrationProfile.intensityScale, 0.001f)
        assertEquals(1.25f, lowCustom.vibrationProfile.tempoScale, 0.001f)
    }

    @Test
    fun `pre-reminders are deduplicated sorted descending and capped at five entries`() {
        val item = TemplateItem(
            templateId = "t",
            title = "Busy",
            hour = 10,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                preReminders = PreReminderConfig(
                    leadMinutes = listOf(-5, 0, 5, 60, 15, 60, 120, 30, 240, 2000),
                    enableLiveCountdown = true,
                    liveCountdownLeadMinutes = 500
                )
            )
        )

        val policy = EffectiveAlertPolicyResolver.resolve(item)
        assertEquals(listOf(240, 120, 60, 30, 15), policy.preReminders.leadMinutes)
        assertTrue(policy.preReminders.enableLiveCountdown)
        assertEquals(240, policy.preReminders.liveCountdownLeadMinutes)
    }

    @Test
    fun `low tier never enables alarm audio persistent vibrate live countdown or safety net`() {
        val item = TemplateItem(
            templateId = "t",
            title = "Gentle",
            hour = 15,
            minute = 0,
            priorityTier = PriorityTier.LOW,
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                alertMode = AlertMode.SOUND_AND_VIBRATE,
                crescendoEnabled = true,
                preReminders = PreReminderConfig(
                    leadMinutes = listOf(10),
                    enableLiveCountdown = true
                ),
                veryHighConfig = VeryHighEscalationConfig(safetyNetEnabled = true)
            )
        )

        val policy = EffectiveAlertPolicyResolver.resolve(item)
        assertFalse(policy.usesForegroundService)
        assertFalse(policy.playAlarmAudio)
        assertFalse(policy.persistentVibration)
        assertFalse(policy.fullScreenTakeover)
        assertFalse(policy.safetyNetEnabled)
        assertFalse(policy.preReminders.enableLiveCountdown)
        assertNull(policy.veryHighConfig)
        assertNull(policy.veryHighDismissalMode)
        assertEquals(listOf(10), policy.preReminders.leadMinutes)
    }

    @Test
    fun `very high enforces audio vibration non-bypassable dismissal and clamps escalation config`() {
        val item = TemplateItem(
            templateId = "t",
            title = "Insulin",
            hour = 8,
            minute = 0,
            priorityTier = PriorityTier.VERY_HIGH,
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                alertMode = AlertMode.VIBRATE_ONLY,
                highDismissChallenge = DismissChallenge.NONE,
                veryHighConfig = VeryHighEscalationConfig(
                    escalationDelaySeconds = 1,
                    rampDurationSeconds = 500,
                    initialVolumeFraction = 0.01f,
                    maxVolumeFraction = 0.20f,
                    minSystemAlarmVolumePercent = 150,
                    dismissalMode = VeryHighDismissalMode.MATH_CHALLENGE,
                    holdDurationSeconds = 0,
                    confirmationPhrase = "   ",
                    mathProblemCount = 9,
                    patternNodeCount = 1,
                    safetyNetIntervalMinutes = 1,
                    safetyNetMaxRetriggers = 99,
                    ringCycleTimeoutMinutes = 0
                )
            )
        )

        val policy = EffectiveAlertPolicyResolver.resolve(item)
        assertTrue(policy.playAlarmAudio)
        assertTrue(policy.persistentVibration)
        assertFalse(policy.allowDirectNotificationDismiss)
        assertEquals(AlertMode.SOUND_AND_VIBRATE, policy.alertMode)
        assertEquals(VeryHighDismissalMode.MATH_CHALLENGE, policy.veryHighDismissalMode)

        val vh = policy.veryHighConfig!!
        assertEquals(10, vh.escalationDelaySeconds)
        assertEquals(180, vh.rampDurationSeconds)
        assertEquals(0.10f, vh.initialVolumeFraction, 0.001f)
        assertEquals(0.50f, vh.maxVolumeFraction, 0.001f)
        assertEquals(100, vh.minSystemAlarmVolumePercent)
        assertEquals(2, vh.holdDurationSeconds)
        assertEquals("ON IT", vh.confirmationPhrase)
        assertEquals(3, vh.mathProblemCount)
        assertEquals(4, vh.patternNodeCount)
        assertEquals(2, vh.safetyNetIntervalMinutes)
        assertEquals(20, vh.safetyNetMaxRetriggers)
        assertEquals(1, vh.ringCycleTimeoutMinutes)
    }

    @Test
    fun `syncLegacyFields mirrors priority policy onto legacy TemplateItem properties`() {
        val raw = TemplateItem(
            templateId = "t",
            title = "Quiet Note",
            entryType = EntryType.ALARM,
            alertMode = AlertMode.SOUND_AND_VIBRATE,
            hour = 16,
            minute = 0,
            priorityTier = PriorityTier.LOW,
            useGlobalTierDefaults = true
        )
        val synced = raw.withSyncedLegacyFields()
        assertEquals(EntryType.REMINDER, synced.entryType)
        assertEquals(0, synced.preNotifyMinutes)
        assertEquals(DismissChallenge.NONE, synced.dismissChallenge)
    }

    @Test
    fun `alarm ringtone resolves from tier defaults with per-item override precedence`() {
        val defaults = PrioritySettings()
        val settings = defaults.copy(
            high = defaults.high.copy(
                ringtoneUri = "content://media/internal/audio/media/42",
                ringtoneTitle = "Argon"
            ),
            veryHigh = defaults.veryHigh.copy(
                ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
            )
        )

        val inheritedHigh = TemplateItem(
            templateId = "t",
            title = "Wake Up",
            hour = 7,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            useGlobalTierDefaults = true
        )
        val highPolicy = EffectiveAlertPolicyResolver.resolve(inheritedHigh, settings)
        assertEquals("content://media/internal/audio/media/42", highPolicy.ringtoneUri)
        assertEquals("Argon", highPolicy.ringtoneTitle)

        val syncedHigh = inheritedHigh.withSyncedLegacyFields(settings)
        assertNull(syncedHigh.ringtoneUri)

        val overriddenHigh = inheritedHigh.copy(
            useGlobalTierDefaults = false,
            ringtoneUri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
            ringtoneTitle = AlarmSoundTokens.SYSTEM_DEFAULT_TITLE,
            overrides = ItemPriorityOverrides(
                ringtoneUri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
                ringtoneTitle = AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
            )
        )
        val overriddenPolicy = EffectiveAlertPolicyResolver.resolve(overriddenHigh, settings)
        assertEquals(AlarmSoundTokens.SYSTEM_DEFAULT_URI, overriddenPolicy.ringtoneUri)
        assertEquals(AlarmSoundTokens.SYSTEM_DEFAULT_TITLE, overriddenPolicy.ringtoneTitle)

        val vibrateOnlyHigh = inheritedHigh.copy(
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                alertMode = AlertMode.VIBRATE_ONLY,
                ringtoneUri = "content://media/internal/audio/media/99",
                ringtoneTitle = "Barium"
            )
        )
        val vibOnlyPolicy = EffectiveAlertPolicyResolver.resolve(vibrateOnlyHigh, settings)
        assertFalse(vibOnlyPolicy.playAlarmAudio)
        assertNull(vibOnlyPolicy.ringtoneUri)

        val vhPreview = AlarmTriggerPayload.fromTierPreview(
            tier = PriorityTier.VERY_HIGH,
            accentColorArgb = 0xFF6B8AFF,
            prioritySettings = settings,
            formattedTime = "08:00"
        )
        assertEquals(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI, vhPreview.ringtoneUri)
    }

    @Test
    fun `allowSnooze is independent of very high safety net and supports tier and per-item overrides`() {
        val defaultSettings = PrioritySettings()

        val vhDefault = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Flight", hour = 5, minute = 0, priorityTier = PriorityTier.VERY_HIGH),
            defaultSettings
        )
        assertTrue(vhDefault.safetyNetEnabled)
        assertFalse(vhDefault.allowSnooze)
        assertFalse(vhDefault.canSnooze(0))

        val vhPerItemAllowed = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(
                templateId = "t",
                title = "Flexible Critical",
                hour = 6,
                minute = 0,
                priorityTier = PriorityTier.VERY_HIGH,
                useGlobalTierDefaults = false,
                overrides = ItemPriorityOverrides(allowSnooze = true)
            ),
            defaultSettings
        )
        assertTrue(vhPerItemAllowed.safetyNetEnabled)
        assertTrue(vhPerItemAllowed.allowSnooze)
        assertTrue(vhPerItemAllowed.canSnooze(0))

        val vhNoSafetyNetWithSnooze = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(
                templateId = "t",
                title = "VH Manual Snooze",
                hour = 6,
                minute = 30,
                priorityTier = PriorityTier.VERY_HIGH,
                useGlobalTierDefaults = false,
                overrides = ItemPriorityOverrides(
                    allowSnooze = true,
                    maxSnoozeCount = 2,
                    veryHighConfig = VeryHighEscalationConfig(safetyNetEnabled = false)
                )
            ),
            defaultSettings
        )
        assertFalse(vhNoSafetyNetWithSnooze.safetyNetEnabled)
        assertTrue(vhNoSafetyNetWithSnooze.canSnooze(0))
        assertTrue(vhNoSafetyNetWithSnooze.canSnooze(1))
        assertFalse(vhNoSafetyNetWithSnooze.canSnooze(2))

        val highDisabledSnooze = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(
                templateId = "t",
                title = "Strict Wake",
                hour = 7,
                minute = 0,
                priorityTier = PriorityTier.HIGH,
                useGlobalTierDefaults = false,
                overrides = ItemPriorityOverrides(allowSnooze = false, maxSnoozeCount = 0)
            ),
            defaultSettings
        )
        assertFalse(highDisabledSnooze.allowSnooze)
        assertFalse(highDisabledSnooze.canSnooze(0))

        val customTierSettings = defaultSettings.copy(
            high = defaultSettings.high.copy(allowSnooze = false),
            veryHigh = defaultSettings.veryHigh.copy(allowSnooze = true)
        )
        val inheritedHigh = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Strict High", hour = 7, minute = 15, priorityTier = PriorityTier.HIGH),
            customTierSettings
        )
        val inheritedVh = EffectiveAlertPolicyResolver.resolve(
            TemplateItem(templateId = "t", title = "Snoozable VH", hour = 7, minute = 30, priorityTier = PriorityTier.VERY_HIGH),
            customTierSettings
        )
        assertFalse(inheritedHigh.allowSnooze)
        assertFalse(inheritedHigh.canSnooze(0))
        assertTrue(inheritedVh.allowSnooze)
        assertTrue(inheritedVh.canSnooze(0))
    }

    @Test
    fun `useGlobalTierDefaults true ignores stale legacy item ringtoneUri and resolves custom PriorityProfile`() {
        val defaults = PrioritySettings()
        val settings = defaults.copy(
            high = defaults.high.copy(
                ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
            )
        )
        val staleItem = TemplateItem(
            templateId = "t",
            title = "Stale Legacy",
            hour = 7,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            useGlobalTierDefaults = true,
            ringtoneUri = "content://stale/legacy/sound",
            ringtoneTitle = "Stale Legacy Sound"
        )
        val policy = EffectiveAlertPolicyResolver.resolve(staleItem, settings)
        assertEquals(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI, policy.ringtoneUri)
        assertEquals(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE, policy.ringtoneTitle)

        val customProfile = dev.calarm.app.domain.model.PriorityProfile(
            id = "custom_exam",
            name = "Exam Morning",
            baseTier = PriorityTier.HIGH,
            isBuiltIn = false,
            sortOrder = 4,
            accentColorArgb = 0xFF8B6EFFL,
            config = defaults.high.copy(
                snoozeDurationMin = 5,
                highDismissChallenge = DismissChallenge.MATH
            )
        )
        val linkedItem = TemplateItem(
            templateId = "t",
            title = "Finals",
            hour = 6,
            minute = 30,
            priorityTier = PriorityTier.LOW,
            priorityProfileId = "custom_exam",
            useGlobalTierDefaults = true
        )
        val resolvedLinked = EffectiveAlertPolicyResolver.resolve(
            item = linkedItem,
            settings = settings,
            priorityProfilesById = mapOf(customProfile.id to customProfile)
        )
        assertEquals(PriorityTier.HIGH, resolvedLinked.tier)
        assertEquals(5, resolvedLinked.snoozeDurationMin)
        assertEquals(DismissChallenge.MATH, resolvedLinked.highDismissChallenge)
        assertEquals("Exam Morning", resolvedLinked.priorityProfileName)
        assertEquals(0xFF8B6EFFL, resolvedLinked.priorityProfileAccentArgb)
    }

    @Test
    fun `fromProfilePreview resolves custom priority group settings name and accent instead of built-in defaults`() {
        val defaults = PrioritySettings()
        val customProfile = dev.calarm.app.domain.model.PriorityProfile(
            id = "custom_quiet_high",
            name = "Quiet Standup",
            baseTier = PriorityTier.HIGH,
            isBuiltIn = false,
            sortOrder = 5,
            accentColorArgb = 0xFF34D399L,
            config = defaults.high.copy(
                alertMode = AlertMode.VIBRATE_ONLY,
                vibrationPattern = VibrationPattern.SOS,
                snoozeDurationMin = 7,
                allowSnooze = false,
                highDismissChallenge = DismissChallenge.MATH
            )
        )

        val payload = AlarmTriggerPayload.fromProfilePreview(
            profile = customProfile,
            prioritySettings = defaults,
            formattedTime = "09:15",
            fallbackAccentColorArgb = 0xFFFF0000L
        )

        assertEquals(PriorityTier.HIGH, payload.priorityTier)
        assertEquals("custom_quiet_high", payload.priorityProfileId)
        assertEquals("Quiet Standup", payload.priorityProfileName)
        assertEquals(0xFF34D399L, payload.accentColorArgb)
        assertEquals(0xFF34D399L, payload.priorityProfileAccentArgb)
        assertEquals("Quiet Standup Preview", payload.title)
        assertEquals(AlertMode.VIBRATE_ONLY, payload.alertMode)
        assertEquals(VibrationPattern.SOS, payload.vibrationPattern)
        assertEquals(7, payload.snoozeMinutes)
        assertFalse(payload.resolvedPolicy.allowSnooze)
        assertEquals(DismissChallenge.MATH, payload.dismissChallenge)
        assertNull(payload.ringtoneUri)
    }
}
