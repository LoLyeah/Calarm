package dev.calarm.app.ui.settings

import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.PriorityTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsHubStructureTest {

    @Test
    fun settingsHubUsesFourFocusedCategoriesCoveredBySearch() {
        assertEquals(4, SettingsCategory.entries.size)
        val catalog = buildSettingsSearchCatalog(enableSelfUpdate = true)
        val coveredCategories = catalog.map { it.category }.toSet()
        assertEquals(SettingsCategory.entries.toSet(), coveredCategories)
        assertTrue(catalog.all { it.title.isNotBlank() && it.subtitle.isNotBlank() })
        assertEquals(
            "Search entry IDs must be unique",
            catalog.size,
            catalog.map { it.id }.distinct().size
        )
    }

    @Test
    fun searchCatalogHidesSelfUpdateEntryInPlayFlavor() {
        val githubEntries = buildSettingsSearchCatalog(enableSelfUpdate = true)
        val playEntries = buildSettingsSearchCatalog(enableSelfUpdate = false)

        assertTrue(githubEntries.any { it.id == "app_updates" })
        assertFalse(playEntries.any { it.id == "app_updates" })
        assertTrue(searchSettingsEntries("github update", enableSelfUpdate = false).isEmpty())
        assertTrue(searchSettingsEntries("update", enableSelfUpdate = true).any { it.id == "app_updates" })
    }

    @Test
    fun searchMatchesSynonymsMultiWordQueriesAndDeepLinksCorrectly() {
        assertTrue(searchSettingsEntries("   ").isEmpty())
        assertTrue(searchSettingsEntries("zzzznotasetting").isEmpty())

        val ringtoneHits = searchSettingsEntries("ringtone")
        assertEquals("alarm_tones", ringtoneHits.first().id)
        assertEquals(SettingsCategory.SOUND_AND_TIMING, ringtoneHits.first().category)

        val dndHits = searchSettingsEntries("dnd")
        assertEquals("dnd_volume_boost", dndHits.first().id)
        assertEquals(SettingsCategory.ALERTS_AND_HAPTICS, dndHits.first().category)
        assertEquals(PriorityTier.VERY_HIGH, dndHits.first().targetTier)
        assertEquals(SettingsExpandSection.ANTI_IGNORE_ADVANCED, dndHits.first().expandSection)

        val hapticHits = searchSettingsEntries("haptic rhythm")
        assertEquals("vibration_studio", hapticHits.first().id)
        assertEquals(SettingsExpandSection.VIBRATION_STUDIO, hapticHits.first().expandSection)

        val amoledHits = searchSettingsEntries("amoled")
        assertEquals("backdrop_theme", amoledHits.first().id)
        assertEquals(SettingsCategory.APPEARANCE_AND_STATUS, amoledHits.first().category)

        val islandHits = searchSettingsEntries("now bar", islandFeatureName = "Samsung Now Bar")
        assertEquals("live_capsule", islandHits.first().id)
        assertEquals("Samsung Now Bar", islandHits.first().title)
        assertEquals(SettingsExpandSection.LIVE_CAPSULE, islandHits.first().expandSection)

        val fadeHits = searchSettingsEntries("crescendo")
        assertEquals("crescendo", fadeHits.first().id)
        assertEquals(SettingsCategory.SOUND_AND_TIMING, fadeHits.first().category)
        assertEquals(SettingsExpandSection.AUDIO_ADVANCED, fadeHits.first().expandSection)

        val disableSnoozeHits = searchSettingsEntries("disable snooze")
        assertEquals("snooze_defaults", disableSnoozeHits.first().id)
        assertEquals(SettingsCategory.ALERTS_AND_HAPTICS, disableSnoozeHits.first().category)
    }

    @Test
    fun attentionBannerOnlyAppearsWhenActionIsNeededAndRoutesAccurately() {
        val pending = SystemHealthSnapshot()
        assertNull(resolveAttentionBannerTarget(pending, isAlarmVolumeMuted = false))

        val allHealthy = SystemHealthSnapshot(
            overallPassedCount = 8,
            overallApplicableCount = 8,
            blockingCount = 0,
            warningCount = 0,
            evaluatedAtEpochMs = 1_700_000_000_000L
        )
        assertNull(resolveAttentionBannerTarget(allHealthy, isAlarmVolumeMuted = false))

        val mutedOnly = allHealthy.copy(overallPassedCount = 7, warningCount = 1)
        assertEquals(
            SettingsCategory.SOUND_AND_TIMING,
            resolveAttentionBannerTarget(mutedOnly, isAlarmVolumeMuted = true)
        )

        val blocking = allHealthy.copy(overallPassedCount = 6, blockingCount = 1, warningCount = 1)
        assertEquals(
            SettingsCategory.PERMISSIONS_AND_APP,
            resolveAttentionBannerTarget(blocking, isAlarmVolumeMuted = true)
        )

        val warningOther = allHealthy.copy(overallPassedCount = 7, warningCount = 1)
        assertEquals(
            SettingsCategory.PERMISSIONS_AND_APP,
            resolveAttentionBannerTarget(warningOther, isAlarmVolumeMuted = false)
        )
    }

    @Test
    fun segmentedRowShapeHandlesSingleAndMultiItemGroups() {
        val single = segmentedRowShape(index = 0, count = 1)
        assertEquals(single.topStart, single.bottomStart)
        assertEquals(single.topEnd, single.bottomEnd)

        val first = segmentedRowShape(index = 0, count = 3)
        val middle = segmentedRowShape(index = 1, count = 3)
        val last = segmentedRowShape(index = 2, count = 3)

        assertEquals(first.topStart, last.bottomStart)
        assertEquals(first.bottomStart, middle.topStart)
        assertEquals(middle.bottomStart, last.topStart)
        assertTrue(first.topStart != middle.topStart)
    }

    @Test
    fun healthTelemetryHandlesPendingAndEvaluatedSnapshotsWithoutZeroZeroFlash() {
        val pending = SystemHealthSnapshot()
        assertTrue(isHealthEvaluationPending(pending))
        assertEquals("Checking device permissions…", resolveHealthTelemetrySubtitle(pending))

        val blocking = SystemHealthSnapshot(
            overallPassedCount = 5,
            overallApplicableCount = 8,
            blockingCount = 2,
            warningCount = 1,
            evaluatedAtEpochMs = 1_700_000_000_000L
        )
        assertFalse(isHealthEvaluationPending(blocking))
        assertEquals("2 critical fix needed", resolveHealthTelemetrySubtitle(blocking))

        val warningOnly = SystemHealthSnapshot(
            overallPassedCount = 7,
            overallApplicableCount = 8,
            blockingCount = 0,
            warningCount = 1,
            evaluatedAtEpochMs = 1_700_000_000_000L
        )
        assertEquals("7/8 ready · 1 recommended", resolveHealthTelemetrySubtitle(warningOnly))

        val allPassing = SystemHealthSnapshot(
            overallPassedCount = 8,
            overallApplicableCount = 8,
            blockingCount = 0,
            warningCount = 0,
            evaluatedAtEpochMs = 1_700_000_000_000L
        )
        assertEquals("8/8 checks passing", resolveHealthTelemetrySubtitle(allPassing))
    }

    @Test
    fun soundTelemetryHandlesMutedDefaultsAndCustomTierCombinations() {
        assertEquals(
            "Alarm volume muted",
            resolveSoundTelemetrySubtitle(
                isAlarmVolumeMuted = true,
                highUri = "content://media/1",
                highTitle = "Morning Dew",
                veryHighUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                veryHighTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
            )
        )

        assertEquals(
            AlarmSoundTokens.SYSTEM_DEFAULT_TITLE,
            resolveSoundTelemetrySubtitle(
                isAlarmVolumeMuted = false,
                highUri = null,
                highTitle = null,
                veryHighUri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
                veryHighTitle = "Stale Title"
            )
        )

        assertEquals(
            AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE,
            resolveSoundTelemetrySubtitle(
                isAlarmVolumeMuted = false,
                highUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                highTitle = null,
                veryHighUri = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI,
                veryHighTitle = AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
            )
        )

        assertEquals(
            "Very High: Sirens",
            resolveSoundTelemetrySubtitle(
                isAlarmVolumeMuted = false,
                highUri = null,
                highTitle = null,
                veryHighUri = "content://media/external/audio/99",
                veryHighTitle = "Sirens"
            )
        )

        assertEquals(
            "High: Morning Dew",
            resolveSoundTelemetrySubtitle(
                isAlarmVolumeMuted = false,
                highUri = "content://media/external/audio/42",
                highTitle = "Morning Dew",
                veryHighUri = AlarmSoundTokens.SYSTEM_DEFAULT_URI,
                veryHighTitle = null
            )
        )

        assertEquals(
            "Morning Dew · Sirens",
            resolveSoundTelemetrySubtitle(
                isAlarmVolumeMuted = false,
                highUri = "content://media/external/audio/42",
                highTitle = "Morning Dew",
                veryHighUri = "content://media/external/audio/99",
                veryHighTitle = "Sirens"
            )
        )
    }

    @Test
    fun soundTelemetryUsesResolverAndFallbacksSafely() {
        val resolvedFromManager = resolveSoundTelemetrySubtitle(
            isAlarmVolumeMuted = false,
            highUri = null,
            highTitle = null,
            veryHighUri = "content://media/external/audio/77",
            veryHighTitle = null,
            resolveTitle = { uri, _ ->
                if (uri == "content://media/external/audio/77") "OS Resolved Siren"
                else AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
            }
        )
        assertEquals("Very High: OS Resolved Siren", resolvedFromManager)

        val blankResolverFallback = resolveSoundTelemetrySubtitle(
            isAlarmVolumeMuted = false,
            highUri = "content://media/external/audio/55",
            highTitle = null,
            veryHighUri = null,
            veryHighTitle = null,
            resolveTitle = { _, _ -> "   " }
        )
        assertEquals("High: Custom Sound", blankResolverFallback)
    }
}
