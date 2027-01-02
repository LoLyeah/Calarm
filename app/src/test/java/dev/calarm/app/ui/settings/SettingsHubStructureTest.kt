package dev.calarm.app.ui.settings

import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import dev.calarm.app.domain.model.AlarmSoundTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsHubStructureTest {

    @Test
    fun settingsGroupsCoverEveryCategoryExactlyOnce() {
        val grouped = SETTINGS_GROUPS.flatMap { it.categories }
        assertEquals(
            "Every SettingsCategory must appear in SETTINGS_GROUPS with no duplicates",
            SettingsCategory.entries.size,
            grouped.size
        )
        assertEquals(
            SettingsCategory.entries.toSet(),
            grouped.toSet()
        )
        assertTrue(SETTINGS_GROUPS.all { it.label.isNotBlank() && it.categories.isNotEmpty() })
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
