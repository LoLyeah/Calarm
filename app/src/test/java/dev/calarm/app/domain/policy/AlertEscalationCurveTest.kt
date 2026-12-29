package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.VeryHighEscalationConfig
import dev.calarm.app.domain.model.VibrationPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertEscalationCurveTest {

    @Test
    fun `perceptual gain curve is monotonic and hits exact endpoints`() {
        val start = AlertEscalationCurve.perceptualGain(0.10f, 1.0f, 0f)
        val q1 = AlertEscalationCurve.perceptualGain(0.10f, 1.0f, 0.25f)
        val mid = AlertEscalationCurve.perceptualGain(0.10f, 1.0f, 0.50f)
        val q3 = AlertEscalationCurve.perceptualGain(0.10f, 1.0f, 0.75f)
        val end = AlertEscalationCurve.perceptualGain(0.10f, 1.0f, 1f)

        assertEquals(0.10f, start, 0.0001f)
        assertEquals(1.0f, end, 0.0001f)
        assertTrue(start < q1 && q1 < mid && mid < q3 && q3 < end)
        assertTrue("Exponential midpoint should be below linear 0.55f", mid < 0.40f)
    }

    @Test
    fun `very high delay window keeps stage 0 base intensity without stream boost`() {
        val config = VeryHighEscalationConfig(
            escalationDelaySeconds = 30,
            rampDurationSeconds = 60,
            initialVolumeFraction = 0.30f,
            maxVolumeFraction = 1.0f,
            boostSystemAlarmStream = true,
            minSystemAlarmVolumePercent = 85
        )

        val t0 = AlertEscalationCurve.evaluateVeryHigh(0, config, currentStreamVolume = 2, maxStreamVolume = 10)
        val t29 = AlertEscalationCurve.evaluateVeryHigh(29, config, currentStreamVolume = 2, maxStreamVolume = 10)

        assertEquals(0, t0.stage)
        assertEquals(0.30f, t0.audioGain, 0.001f)
        assertNull(t0.targetStreamVolume)
        assertEquals(30, t0.secondsUntilNextStage)

        assertEquals(0, t29.stage)
        assertEquals(0.30f, t29.audioGain, 0.001f)
        assertNull(t29.targetStreamVolume)
        assertEquals(1, t29.secondsUntilNextStage)
    }

    @Test
    fun `very high ramps through stage 1 to stage 2 and boosts low system alarm volume upward only`() {
        val config = VeryHighEscalationConfig(
            escalationDelaySeconds = 30,
            rampDurationSeconds = 60,
            initialVolumeFraction = 0.30f,
            maxVolumeFraction = 1.0f,
            boostSystemAlarmStream = true,
            minSystemAlarmVolumePercent = 85
        )

        val midRamp = AlertEscalationCurve.evaluateVeryHigh(60, config, currentStreamVolume = 2, maxStreamVolume = 10)
        assertEquals(1, midRamp.stage)
        assertTrue(midRamp.audioGain > 0.30f && midRamp.audioGain < 1.0f)
        assertNotNull(midRamp.targetStreamVolume)
        assertTrue(midRamp.targetStreamVolume!! > 2)
        assertEquals(30, midRamp.secondsUntilNextStage)

        val maxStage = AlertEscalationCurve.evaluateVeryHigh(95, config, currentStreamVolume = 2, maxStreamVolume = 10)
        assertEquals(2, maxStage.stage)
        assertEquals(1.0f, maxStage.audioGain, 0.001f)
        assertEquals(9, maxStage.targetStreamVolume)
        assertNull(maxStage.secondsUntilNextStage)

        val alreadyLoud = AlertEscalationCurve.evaluateVeryHigh(95, config, currentStreamVolume = 10, maxStreamVolume = 10)
        assertNull("Stream boost must never lower a higher user volume", alreadyLoud.targetStreamVolume)
    }

    @Test
    fun `baseline-anchored stream volume ramp progresses smoothly across sequential ticks without compounding`() {
        val config = VeryHighEscalationConfig(
            escalationDelaySeconds = 30,
            rampDurationSeconds = 60,
            initialVolumeFraction = 0.30f,
            maxVolumeFraction = 1.0f,
            boostSystemAlarmStream = true,
            minSystemAlarmVolumePercent = 85
        )
        val baseline = 1
        val maxVol = 15
        var simulatedOsVolume = baseline
        var volumeAt10sIntoRamp = baseline
        var volumeAt30sIntoRamp = baseline

        for (elapsed in 0..95) {
            val sample = AlertEscalationCurve.evaluateVeryHigh(
                elapsedSeconds = elapsed,
                config = config,
                currentStreamVolume = simulatedOsVolume,
                maxStreamVolume = maxVol,
                baselineStreamVolume = baseline
            )
            sample.targetStreamVolume?.let { target ->
                assertTrue("Target volume must strictly increase current OS volume", target > simulatedOsVolume)
                simulatedOsVolume = target
            }
            if (elapsed == 40) volumeAt10sIntoRamp = simulatedOsVolume
            if (elapsed == 60) volumeAt30sIntoRamp = simulatedOsVolume
        }

        assertTrue("10s into 60s ramp should still be well below floor 13 (was $volumeAt10sIntoRamp)", volumeAt10sIntoRamp <= 5)
        assertTrue("Midpoint should be above 10s mark and below floor 13 (was $volumeAt30sIntoRamp)", volumeAt30sIntoRamp in (volumeAt10sIntoRamp + 1)..10)
        assertEquals("Should reach exact 85% floor (ceil(15 * 0.85) = 13) by Stage 2", 13, simulatedOsVolume)

        val userRaisedMidRamp = AlertEscalationCurve.evaluateVeryHigh(
            elapsedSeconds = 45,
            config = config,
            currentStreamVolume = 12,
            maxStreamVolume = maxVol,
            baselineStreamVolume = baseline
        )
        assertNull("Manual user volume raise must never be lowered", userRaisedMidRamp.targetStreamVolume)
    }

    @Test
    fun `retrigger skips delay window and active phone call caps gain and suppresses stream boost`() {
        val config = VeryHighEscalationConfig(escalationDelaySeconds = 30, rampDurationSeconds = 60)

        val retrigger = AlertEscalationCurve.evaluateVeryHigh(
            elapsedSeconds = 0,
            config = config,
            currentStreamVolume = 1,
            maxStreamVolume = 10,
            isRetrigger = true
        )
        assertEquals(1, retrigger.stage)
        assertNotNull(retrigger.targetStreamVolume)

        val inCall = AlertEscalationCurve.evaluateVeryHigh(
            elapsedSeconds = 100,
            config = config,
            currentStreamVolume = 1,
            maxStreamVolume = 10,
            activePhoneCall = true
        )
        assertEquals(AlertEscalationCurve.ACTIVE_CALL_MAX_GAIN, inCall.audioGain, 0.001f)
        assertNull(inCall.targetStreamVolume)
    }

    @Test
    fun `vibration waveform escalates across stages for both amplitude and non-amplitude motors`() {
        val ampStage0 = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = VibrationPattern.STEADY,
            stage = 0,
            escalateCadence = true,
            hasAmplitudeControl = true
        )
        val ampStage1 = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = VibrationPattern.STEADY,
            stage = 1,
            escalateCadence = true,
            hasAmplitudeControl = true
        )
        val ampStage2 = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = VibrationPattern.STEADY,
            stage = 2,
            escalateCadence = true,
            hasAmplitudeControl = true
        )

        assertTrue(ampStage0.amplitudes[1] < ampStage1.amplitudes[1])
        assertTrue(ampStage1.amplitudes[1] < ampStage2.amplitudes[1])
        assertEquals(255, ampStage2.amplitudes[1])
        assertTrue("Stage 1 should compress rest gap", ampStage1.timings[2] < ampStage0.timings[2])

        val ermStage0 = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = VibrationPattern.STEADY,
            stage = 0,
            escalateCadence = true,
            hasAmplitudeControl = false
        )
        val ermStage1 = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = VibrationPattern.STEADY,
            stage = 1,
            escalateCadence = true,
            hasAmplitudeControl = false
        )
        assertTrue("ERM Stage 1 should lengthen active pulse", ermStage1.timings[1] > ermStage0.timings[1])
        assertTrue("ERM Stage 1 should shorten pause", ermStage1.timings[2] < ermStage0.timings[2])
    }
}
