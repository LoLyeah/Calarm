package dev.calarm.app.data.repository

import dev.calarm.app.data.local.toEntity
import dev.calarm.app.data.prefs.UserPreferences
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.DeleteProfileMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityProfileMutationResult
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import dev.calarm.app.domain.policy.PriorityProfileLifecycleRules
import dev.calarm.app.domain.scheduler.ScheduleResolver
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class PriorityProfileLifecycleTest {

    private val utc = ZoneId.of("UTC")
    private val fixedDate = LocalDate.of(2027, 1, 2)
    private val fixedNow = LocalDateTime.of(2027, 1, 2, 6, 0)
    private val fixedEpochMs = fixedNow.atZone(utc).toInstant().toEpochMilli()

    private fun buildRepository(
        dao: FakeCalarmDao = FakeCalarmDao(),
        prefs: FakePrefsPort = FakePrefsPort(),
        scheduler: FakeSchedulerPort = FakeSchedulerPort(),
        effects: FakeEffectsPort = FakeEffectsPort()
    ): CalarmRepository = CalarmRepository(
        dao = dao,
        prefsPort = prefs,
        schedulerPort = scheduler,
        effectsPort = effects,
        clockEpochMs = { fixedEpochMs },
        todayProvider = { fixedDate },
        nowProvider = { fixedNow },
        zoneProvider = { utc }
    )

    @Test
    fun `built-in preset reset restores exact factory defaults and syncs prefs`() = runTest {
        val prefs = FakePrefsPort()
        val repo = buildRepository(prefs = prefs)
        repo.ensureBuiltInPriorityProfiles()

        val modifiedHigh = PrioritySettings().high.copy(
            snoozeDurationMin = 25,
            vibrationPattern = VibrationPattern.HEARTBEAT,
            highDismissChallenge = DismissChallenge.MATH
        )
        repo.updateTierDefault(modifiedHigh)
        assertEquals(25, prefs.getPrioritySettings().high.snoozeDurationMin)

        val reset = repo.resetBuiltInProfile(PriorityTier.HIGH)
        assertEquals(PrioritySettings().high, reset.config)
        assertEquals(PrioritySettings().high, prefs.getPrioritySettings().high)

        repo.updateTierDefault(PrioritySettings().low.copy(snoozeDurationMin = 30))
        repo.resetAllBuiltInProfiles()
        assertEquals(PrioritySettings().low, prefs.getPrioritySettings().low)
        assertEquals(PrioritySettings().high, prefs.getPrioritySettings().high)
    }

    @Test
    fun `custom group create rename duplicate and reorder enforce unique names and smart copy numbering`() = runTest {
        val repo = buildRepository()
        repo.ensureBuiltInPriorityProfiles()

        val created = repo.createPriorityProfile(
            name = "Focus",
            baseTier = PriorityTier.HIGH,
            accentColorArgb = 0x228B6EFFL,
            config = PrioritySettings().high.copy(snoozeDurationMin = 7)
        )
        assertTrue(created is PriorityProfileMutationResult.Success)
        val focus = (created as PriorityProfileMutationResult.Success).profile
        assertEquals(0xFF8B6EFFL, focus.accentColorArgb)

        val duplicateName = repo.createPriorityProfile("  focus  ", PriorityTier.HIGH)
        assertTrue(duplicateName is PriorityProfileMutationResult.Invalid)

        val copy1 = repo.duplicatePriorityProfile(focus.id) as PriorityProfileMutationResult.Success
        assertEquals("Focus (2)", copy1.profile.name)
        val copy2 = repo.duplicatePriorityProfile(focus.id) as PriorityProfileMutationResult.Success
        assertEquals("Focus (3)", copy2.profile.name)

        val invalidRename = repo.renamePriorityProfile(copy1.profile.id, "FOCUS")
        assertTrue(invalidRename is PriorityProfileMutationResult.Invalid)
        val builtInRename = repo.renamePriorityProfile(PriorityProfile.BUILT_IN_HIGH_ID, "Custom High")
        assertTrue(builtInRename is PriorityProfileMutationResult.Invalid)

        val renamed = repo.renamePriorityProfile(copy1.profile.id, "Exam Morning") as PriorityProfileMutationResult.Success
        assertEquals("Exam Morning", renamed.profile.name)

        val ordered = listOf(
            copy2.profile.id,
            focus.id,
            renamed.profile.id,
            PriorityProfile.BUILT_IN_VERY_HIGH_ID,
            PriorityProfile.BUILT_IN_HIGH_ID,
            PriorityProfile.BUILT_IN_MEDIUM_ID,
            PriorityProfile.BUILT_IN_LOW_ID
        )
        repo.reorderPriorityProfiles(ordered)
        val persisted = repo.getAllPriorityProfiles()
        assertEquals(ordered, persisted.map { it.id })
    }

    @Test
    fun `deleting group with ReassignTo updates linked items and DetachKeepOverrides preserves settings`() = runTest {
        val repo = buildRepository()
        repo.ensureBuiltInPriorityProfiles()

        assertFalse(repo.deletePriorityProfile(PriorityProfile.BUILT_IN_HIGH_ID, DeleteProfileMode.DetachKeepOverrides))

        val groupA = (repo.createPriorityProfile(
            name = "Exam Mode",
            baseTier = PriorityTier.HIGH,
            config = PrioritySettings().high.copy(
                snoozeDurationMin = 5,
                vibrationPattern = VibrationPattern.SOS,
                ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE,
                highDismissChallenge = DismissChallenge.MATH
            )
        ) as PriorityProfileMutationResult.Success).profile

        val groupB = (repo.createPriorityProfile(
            name = "Calm Mode",
            baseTier = PriorityTier.MEDIUM,
            config = PrioritySettings().medium.copy(snoozeDurationMin = 15)
        ) as PriorityProfileMutationResult.Success).profile

        val template = AlarmTemplate(
            id = "tpl_1",
            name = "Study",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "item_reassign",
                    templateId = "tpl_1",
                    title = "Math Exam",
                    hour = 8,
                    minute = 0,
                    priorityTier = PriorityTier.HIGH,
                    priorityProfileId = groupA.id,
                    useGlobalTierDefaults = true
                )
            )
        )
        repo.saveTemplate(template)

        assertTrue(repo.deletePriorityProfile(groupA.id, DeleteProfileMode.ReassignTo(groupB.id)))
        val afterReassign = repo.getAllTemplates().single().items.single()
        assertEquals(groupB.id, afterReassign.priorityProfileId)
        assertEquals(PriorityTier.MEDIUM, afterReassign.priorityTier)

        assertTrue(repo.deletePriorityProfile(groupB.id, DeleteProfileMode.DetachKeepOverrides))
        val afterDetach = repo.getAllTemplates().single().items.single()
        assertNull(afterDetach.priorityProfileId)
        assertFalse(afterDetach.useGlobalTierDefaults)
        val resolvedDetached = EffectiveAlertPolicyResolver.resolve(
            item = afterDetach,
            settings = PrioritySettings(),
            priorityProfilesById = repo.getAllPriorityProfiles().associateBy { it.id }
        )
        assertEquals(PriorityTier.MEDIUM, resolvedDetached.tier)
        assertEquals(15, resolvedDetached.snoozeDurationMin)
    }

    @Test
    fun `editing group with applyToExistingLinked false snapshots existing items while new items use updated config`() = runTest {
        val repo = buildRepository()
        repo.ensureBuiltInPriorityProfiles()

        val group = (repo.createPriorityProfile(
            name = "Deep Work",
            baseTier = PriorityTier.HIGH,
            config = PrioritySettings().high.copy(
                snoozeDurationMin = 5,
                vibrationPattern = VibrationPattern.HEARTBEAT
            )
        ) as PriorityProfileMutationResult.Success).profile

        val existingItem = TemplateItem(
            id = "item_old",
            templateId = "tpl_work",
            title = "Existing Block",
            hour = 9,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            priorityProfileId = group.id,
            useGlobalTierDefaults = true
        )
        repo.saveTemplate(
            AlarmTemplate(
                id = "tpl_work",
                name = "Work",
                scheduleType = ScheduleType.DAILY,
                items = listOf(existingItem)
            )
        )

        val updatedGroup = group.copy(
            config = group.config.copy(
                snoozeDurationMin = 20,
                vibrationPattern = VibrationPattern.STEADY
            )
        )
        val result = repo.updatePriorityProfile(updatedGroup, applyToExistingLinked = false)
        assertTrue(result is PriorityProfileMutationResult.Success)

        val profilesById = repo.getAllPriorityProfiles().associateBy { it.id }
        val storedOld = repo.getAllTemplates().single().items.single()
        assertFalse(storedOld.useGlobalTierDefaults)
        val oldPolicy = EffectiveAlertPolicyResolver.resolve(storedOld, PrioritySettings(), profilesById)
        assertEquals(5, oldPolicy.snoozeDurationMin)
        assertEquals(VibrationPattern.HEARTBEAT, oldPolicy.vibrationPattern)

        val newItem = TemplateItem(
            id = "item_new",
            templateId = "tpl_work",
            title = "New Block",
            hour = 11,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            priorityProfileId = group.id,
            useGlobalTierDefaults = true
        )
        val newPolicy = EffectiveAlertPolicyResolver.resolve(newItem, PrioritySettings(), profilesById)
        assertEquals(20, newPolicy.snoozeDurationMin)
        assertEquals(VibrationPattern.STEADY, newPolicy.vibrationPattern)
    }

    @Test
    fun `saveOverridesAsNewPriorityProfile creates profile and links item cleanly`() = runTest {
        val repo = buildRepository()
        repo.ensureBuiltInPriorityProfiles()

        val customItem = TemplateItem(
            id = "item_custom",
            templateId = "tpl_1",
            title = "Evening Meds",
            hour = 20,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            useGlobalTierDefaults = false,
            overrides = ItemPriorityOverrides(
                preReminders = PreReminderConfig(leadMinutes = listOf(45, 10), enableLiveCountdown = true),
                snoozeDurationMin = 15,
                highDismissChallenge = DismissChallenge.MATH
            )
        )
        repo.saveTemplate(
            AlarmTemplate(
                id = "tpl_1",
                name = "Daily",
                scheduleType = ScheduleType.DAILY,
                items = listOf(customItem)
            )
        )

        val saved = repo.saveOverridesAsNewPriorityProfile(
            name = "Meds Urgent",
            baseTier = PriorityTier.HIGH,
            accentColorArgb = 0xFF4CD4A9L,
            baseProfile = PrioritySettings().high,
            overrides = customItem.overrides!!,
            linkItemId = customItem.id
        )
        assertTrue(saved is PriorityProfileMutationResult.Success)
        val createdProfile = (saved as PriorityProfileMutationResult.Success).profile

        val storedItem = repo.getAllTemplates().single().items.single()
        assertTrue(storedItem.useGlobalTierDefaults)
        assertNull(storedItem.overrides)
        assertEquals(createdProfile.id, storedItem.priorityProfileId)

        val resolved = EffectiveAlertPolicyResolver.resolve(
            item = storedItem,
            settings = PrioritySettings(),
            priorityProfilesById = repo.getAllPriorityProfiles().associateBy { it.id }
        )
        assertEquals(listOf(45, 10), resolved.preReminders.leadMinutes)
        assertEquals(15, resolved.snoozeDurationMin)
        assertEquals(DismissChallenge.MATH, resolved.highDismissChallenge)
        assertEquals("Meds Urgent", resolved.priorityProfileName)
    }

    @Test
    fun `updateTemplatePriorityOrder controls tie-breaking precedence in ScheduleResolver`() = runTest {
        val repo = buildRepository()
        val tplA = AlarmTemplate(id = "a", name = "A", scheduleType = ScheduleType.DAILY, priority = 1)
        val tplB = AlarmTemplate(id = "b", name = "B", scheduleType = ScheduleType.DAILY, priority = 1)
        repo.saveTemplate(tplA)
        repo.saveTemplate(tplB)

        repo.updateTemplatePriorityOrder(listOf("b", "a"))
        val active = ScheduleResolver.templatesActiveOn(fixedDate, repo.getAllTemplates())
        assertEquals(listOf("b"), active.map { it.id })
    }

    @Test
    fun `rescheduleAll syncs v2 DataStore PrioritySettings into migrated built-in profiles before scheduling`() = runTest {
        val dao = FakeCalarmDao()
        val scheduler = FakeSchedulerPort()
        val customV2High = PrioritySettings().high.copy(
            snoozeDurationMin = 22,
            allowSnooze = false,
            vibrationPattern = VibrationPattern.SOS,
            ringtoneUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
            ringtoneTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
        )
        val prefs = FakePrefsPort(
            initial = UserPreferences(
                hasSyncedPriorityProfilesV3 = false,
                prioritySettings = PrioritySettings(high = customV2High)
            )
        )

        dao.upsertPriorityProfiles(
            PriorityProfile.builtInDefaults(PrioritySettings(), fixedEpochMs).map { it.toEntity() }
        )
        val legacyTemplate = AlarmTemplate(
            id = "tpl_v2",
            name = "Morning",
            scheduleType = ScheduleType.DAILY,
            items = listOf(
                TemplateItem(
                    id = "item_v2",
                    templateId = "tpl_v2",
                    title = "Wake",
                    hour = 7,
                    minute = 30,
                    priorityTier = PriorityTier.HIGH,
                    priorityProfileId = null,
                    useGlobalTierDefaults = true
                )
            )
        )
        dao.upsertTemplate(legacyTemplate.toEntity())
        dao.upsertItems(legacyTemplate.items.map { it.toEntity() })

        val repo = buildRepository(dao = dao, prefs = prefs, scheduler = scheduler)
        repo.rescheduleAll(forceReRegisterAll = true)

        assertTrue(prefs.state.value.hasSyncedPriorityProfilesV3)
        val syncedHigh = repo.getAllPriorityProfiles().first { it.id == PriorityProfile.BUILT_IN_HIGH_ID }
        assertEquals(22, syncedHigh.config.snoozeDurationMin)
        assertFalse(syncedHigh.config.allowSnooze)

        val scheduledToday = scheduler.lastUpcoming.first { it.item.id == "item_v2" && it.scheduledDate == fixedDate }
        assertEquals(22, scheduledToday.effectivePolicy.snoozeDurationMin)
        assertFalse(scheduledToday.effectivePolicy.allowSnooze)
        assertEquals(VibrationPattern.SOS, scheduledToday.effectivePolicy.vibrationPattern)
        assertEquals(AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI, scheduledToday.effectivePolicy.ringtoneUri)
    }

    @Test
    fun `editing custom group with applyToExistingLinked false detaches priorityProfileId protects from baseTier edits and updates linked counts`() = runTest {
        val repo = buildRepository()
        repo.ensureBuiltInPriorityProfiles()

        val group = (repo.createPriorityProfile(
            name = "Deep Focus",
            baseTier = PriorityTier.HIGH,
            accentColorArgb = 0xFF8B6EFFL,
            config = PrioritySettings().high.copy(
                snoozeDurationMin = 5,
                allowSnooze = true,
                vibrationPattern = VibrationPattern.HEARTBEAT
            )
        ) as PriorityProfileMutationResult.Success).profile

        val existingItem = TemplateItem(
            id = "item_frozen",
            templateId = "tpl_focus",
            title = "Morning Block",
            hour = 9,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            priorityProfileId = group.id,
            useGlobalTierDefaults = true
        )
        repo.saveTemplate(
            AlarmTemplate(
                id = "tpl_focus",
                name = "Focus",
                scheduleType = ScheduleType.DAILY,
                items = listOf(existingItem)
            )
        )

        val beforeCounts = PriorityProfileLifecycleRules.countLinkedItemsByProfileId(
            items = repo.getAllTemplates().flatMap { it.items },
            profiles = repo.getAllPriorityProfiles()
        )
        assertEquals(1, beforeCounts[group.id])

        val editedGroup = group.copy(
            baseTier = PriorityTier.VERY_HIGH,
            config = PrioritySettings().veryHigh.copy(
                snoozeDurationMin = 20,
                allowSnooze = false,
                vibrationPattern = VibrationPattern.STEADY
            )
        )
        val result = repo.updatePriorityProfile(editedGroup, applyToExistingLinked = false)
        assertTrue(result is PriorityProfileMutationResult.Success)

        val storedProfiles = repo.getAllPriorityProfiles()
        val profilesById = storedProfiles.associateBy { it.id }
        val storedOld = repo.getAllTemplates().single().items.single()
        assertNull(storedOld.priorityProfileId)
        assertFalse(storedOld.useGlobalTierDefaults)
        assertEquals(PriorityTier.HIGH, storedOld.priorityTier)

        val oldPolicy = EffectiveAlertPolicyResolver.resolve(storedOld, PrioritySettings(), profilesById)
        assertEquals(PriorityTier.HIGH, oldPolicy.tier)
        assertEquals(5, oldPolicy.snoozeDurationMin)
        assertTrue(oldPolicy.allowSnooze)
        assertEquals(VibrationPattern.HEARTBEAT, oldPolicy.vibrationPattern)

        val afterCounts = PriorityProfileLifecycleRules.countLinkedItemsByProfileId(
            items = repo.getAllTemplates().flatMap { it.items },
            profiles = storedProfiles
        )
        assertEquals(0, afterCounts[group.id])

        val newItem = TemplateItem(
            id = "item_fresh",
            templateId = "tpl_focus",
            title = "Evening Block",
            hour = 18,
            minute = 0,
            priorityTier = PriorityTier.VERY_HIGH,
            priorityProfileId = group.id,
            useGlobalTierDefaults = true
        )
        val newPolicy = EffectiveAlertPolicyResolver.resolve(newItem, PrioritySettings(), profilesById)
        assertEquals(PriorityTier.VERY_HIGH, newPolicy.tier)
        assertEquals(20, newPolicy.snoozeDurationMin)
        assertFalse(newPolicy.allowSnooze)
        assertEquals(VibrationPattern.STEADY, newPolicy.vibrationPattern)
    }
}
