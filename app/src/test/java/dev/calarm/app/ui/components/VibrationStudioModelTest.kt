package dev.calarm.app.ui.components

import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.AlertEscalationCurve
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VibrationStudioModelTest {

    @Test
    fun `first tap starts recording without committing until second tap`() {
        val first = VibrationStudioModel.recordTap(
            existingTapsMs = emptyList(),
            nowMs = 1_000L,
            intensityScale = 0.80f,
            tempoScale = 1.10f
        )
        assertEquals(listOf(1_000L), first.tapTimestampsMs)
        assertNull(first.committedProfile)

        val second = VibrationStudioModel.recordTap(
            existingTapsMs = first.tapTimestampsMs,
            nowMs = 1_260L,
            intensityScale = 0.80f,
            tempoScale = 1.10f
        )
        assertEquals(listOf(1_000L, 1_260L), second.tapTimestampsMs)
        val committed = second.committedProfile
        assertNotNull(committed)
        assertTrue(committed!!.hasCustomRhythm)
        assertEquals(2, VibrationStudioModel.countActivePulses(committed))
        assertEquals(0.80f, committed.intensityScale, 0.001f)
        assertEquals(1.10f, committed.tempoScale, 0.001f)
    }

    @Test
    fun `recording caps at eight taps and resets session after long pause`() {
        var taps = emptyList<Long>()
        var lastCommitted: VariableVibrationProfile? = null
        for (i in 0 until 10) {
            val result = VibrationStudioModel.recordTap(
                existingTapsMs = taps,
                nowMs = 1_000L + i * 200L,
                intensityScale = 0.90f,
                tempoScale = 1.0f
            )
            taps = result.tapTimestampsMs
            lastCommitted = result.committedProfile
        }

        assertEquals(VibrationStudioModel.MAX_TAPS, taps.size)
        assertNotNull(lastCommitted)
        assertEquals(8, VibrationStudioModel.countActivePulses(lastCommitted!!))

        val afterPause = VibrationStudioModel.recordTap(
            existingTapsMs = taps,
            nowMs = taps.last() + VibrationStudioModel.SESSION_RESET_GAP_MS + 100L,
            intensityScale = 0.90f,
            tempoScale = 1.0f
        )
        assertEquals(1, afterPause.tapTimestampsMs.size)
        assertNull(afterPause.committedProfile)
    }

    @Test
    fun `undo removes last tap and clears custom rhythm below two taps`() {
        val threeTaps = listOf(1_000L, 1_220L, 1_600L)
        val afterFirstUndo = VibrationStudioModel.undoLastTap(
            existingTapsMs = threeTaps,
            intensityScale = 0.75f,
            tempoScale = 1.20f
        )
        assertEquals(listOf(1_000L, 1_220L), afterFirstUndo.tapTimestampsMs)
        assertNotNull(afterFirstUndo.committedProfile)
        assertTrue(afterFirstUndo.committedProfile!!.hasCustomRhythm)
        assertEquals(2, VibrationStudioModel.countActivePulses(afterFirstUndo.committedProfile!!))

        val afterSecondUndo = VibrationStudioModel.undoLastTap(
            existingTapsMs = afterFirstUndo.tapTimestampsMs,
            intensityScale = 0.75f,
            tempoScale = 1.20f
        )
        assertEquals(listOf(1_000L), afterSecondUndo.tapTimestampsMs)
        assertNotNull(afterSecondUndo.committedProfile)
        assertFalse(afterSecondUndo.committedProfile!!.hasCustomRhythm)
        assertEquals(0.75f, afterSecondUndo.committedProfile!!.intensityScale, 0.001f)
        assertEquals(1.20f, afterSecondUndo.committedProfile!!.tempoScale, 0.001f)

        val emptyUndo = VibrationStudioModel.undoLastTap(
            existingTapsMs = emptyList(),
            intensityScale = 0.75f,
            tempoScale = 1.20f
        )
        assertTrue(emptyUndo.tapTimestampsMs.isEmpty())
        assertNull(emptyUndo.committedProfile)
    }

    @Test
    fun `clear taps resets custom timings while preserving sanitized intensity and tempo`() {
        val cleared = VibrationStudioModel.clearTaps(
            intensityScale = 0.10f,
            tempoScale = 2.0f
        )
        assertTrue(cleared.tapTimestampsMs.isEmpty())
        val profile = cleared.committedProfile
        assertNotNull(profile)
        assertFalse(profile!!.hasCustomRhythm)
        assertEquals(0.25f, profile.intensityScale, 0.001f)
        assertEquals(1.60f, profile.tempoScale, 0.001f)
    }

    @Test
    fun `beat gaps and waveform visible duration match playhead sweep math`() {
        val gaps = VibrationStudioModel.beatGapsMs(listOf(1_000L, 1_180L, 1_520L))
        assertEquals(listOf(180L, 340L), gaps)
        assertTrue(VibrationStudioModel.beatGapsMs(listOf(1_000L)).isEmpty())

        val spec = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = VibrationPattern.DOT_DASH,
            stage = 0,
            escalateCadence = false,
            hasAmplitudeControl = true,
            repeat = false,
            profile = VariableVibrationProfile.DEFAULT
        )
        val visibleMs = VibrationStudioModel.visibleWaveformDurationMs(spec.timings)
        val totalMs = VibrationStudioModel.totalPlaybackDurationMs(spec.timings)

        assertEquals(400L, visibleMs)
        assertEquals(1_100L, totalMs)
        assertEquals(0L, VibrationStudioModel.visibleWaveformDurationMs(longArrayOf(0L)))
        assertEquals(0L, VibrationStudioModel.totalPlaybackDurationMs(longArrayOf()))
    }

    @Test
    fun `canvas preview profile reflects live single tap and multi tap overrides`() {
        val singleTapPreview = VibrationStudioModel.previewProfileForCanvas(
            baseProfile = VariableVibrationProfile.DEFAULT,
            liveIntensity = 0.70f,
            liveTempo = 1.0f,
            recordedTapsMs = listOf(5_000L)
        )
        assertTrue(singleTapPreview.hasCustomRhythm)
        assertEquals(1, VibrationStudioModel.countActivePulses(singleTapPreview))
        assertEquals(0.70f, singleTapPreview.intensityScale, 0.001f)

        val multiTapPreview = VibrationStudioModel.previewProfileForCanvas(
            baseProfile = VariableVibrationProfile.DEFAULT,
            liveIntensity = 0.60f,
            liveTempo = 1.25f,
            recordedTapsMs = listOf(5_000L, 5_220L, 5_520L)
        )
        assertTrue(multiTapPreview.hasCustomRhythm)
        assertEquals(3, VibrationStudioModel.countActivePulses(multiTapPreview))
        assertEquals(0.60f, multiTapPreview.intensityScale, 0.001f)
        assertEquals(1.25f, multiTapPreview.tempoScale, 0.001f)
    }

    @Test
    fun `reconcile auto commit queue preserves rapid taps during async datastore round trips`() {
        val tap2 = listOf(0L, 65L, 180L, 65L, 550L)
        val tap3 = listOf(0L, 65L, 180L, 65L, 210L, 65L, 550L)
        val queue = listOf(tap2, tap3)

        val (afterTap2Emit, resetAfterTap2) = VibrationStudioModel.reconcileAutoCommitQueue(
            pendingCommits = queue,
            emittedTimings = tap2
        )
        assertFalse(resetAfterTap2)
        assertEquals(listOf(tap3), afterTap2Emit)

        val (afterTap3Emit, resetAfterTap3) = VibrationStudioModel.reconcileAutoCommitQueue(
            pendingCommits = afterTap2Emit,
            emittedTimings = tap3
        )
        assertFalse(resetAfterTap3)
        assertTrue(afterTap3Emit.isEmpty())

        val (afterExternalReset, resetOnExternal) = VibrationStudioModel.reconcileAutoCommitQueue(
            pendingCommits = afterTap3Emit,
            emittedTimings = emptyList()
        )
        assertTrue(resetOnExternal)
        assertTrue(afterExternalReset.isEmpty())
    }
}
