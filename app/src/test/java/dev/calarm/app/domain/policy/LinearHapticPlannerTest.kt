package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.HapticEngineTier
import dev.calarm.app.domain.model.HapticMotorCapabilities
import dev.calarm.app.domain.model.HapticPrecisionMode
import dev.calarm.app.domain.model.HapticPrimitiveKind
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinearHapticPlannerTest {

    private val envelopeLra = HapticMotorCapabilities(
        hasVibrator = true,
        hasAmplitudeControl = true,
        supportedPrimitives = HapticPrimitiveKind.entries.toSet(),
        primitiveDurationsMs = mapOf(
            HapticPrimitiveKind.CLICK to 15,
            HapticPrimitiveKind.TICK to 10,
            HapticPrimitiveKind.LOW_TICK to 16,
            HapticPrimitiveKind.THUD to 30,
            HapticPrimitiveKind.QUICK_RISE to 100,
            HapticPrimitiveKind.SLOW_RISE to 280,
            HapticPrimitiveKind.QUICK_FALL to 50,
            HapticPrimitiveKind.SPIN to 130
        ),
        supportsEnvelopes = true,
        envelopeMaxControlPoints = 32,
        envelopeMinPointDurationMs = 20L,
        envelopeMaxPointDurationMs = 1_000L,
        envelopeMaxDurationMs = 10_000L,
        resonantFrequencyHz = 170f,
        qFactor = 2.5f,
        minFrequencyHz = 120f,
        maxFrequencyHz = 230f,
        maxOutputAccelerationGs = 2.1f
    )

    private val constrainedEnvelopeLra = envelopeLra.copy(
        envelopeMaxControlPoints = 16,
        envelopeMinPointDurationMs = 20L,
        envelopeMaxPointDurationMs = 500L,
        envelopeMaxDurationMs = 3_500L
    )

    private val primitiveLra = HapticMotorCapabilities(
        hasVibrator = true,
        hasAmplitudeControl = true,
        supportedPrimitives = setOf(
            HapticPrimitiveKind.CLICK,
            HapticPrimitiveKind.TICK,
            HapticPrimitiveKind.LOW_TICK,
            HapticPrimitiveKind.THUD,
            HapticPrimitiveKind.QUICK_RISE,
            HapticPrimitiveKind.SLOW_RISE,
            HapticPrimitiveKind.QUICK_FALL
        ),
        supportsEnvelopes = false,
        resonantFrequencyHz = 155f
    )

    private val amplitudeOnly = HapticMotorCapabilities(
        hasVibrator = true,
        hasAmplitudeControl = true
    )

    private val basicErm = HapticMotorCapabilities(
        hasVibrator = true,
        hasAmplitudeControl = false
    )

    @Test
    fun `all built-in patterns and custom tap rhythms produce valid Android 16 PWLE envelopes`() {
        val customTap = VariableVibrationProfile.fromTapTimestamps(
            tapTimestampsMs = listOf(1_000L, 1_190L, 1_480L, 1_710L),
            intensityScale = 0.85f,
            tempoScale = 1.10f,
            sharpness = 0.72f
        )

        val profiles = listOf(
            VariableVibrationProfile(intensityScale = 0.75f, tempoScale = 1.0f, sharpness = 0.20f),
            VariableVibrationProfile(intensityScale = 0.90f, tempoScale = 1.2f, sharpness = 0.85f),
            customTap
        )

        for (pattern in VibrationPattern.entries) {
            for (profile in profiles) {
                for (repeat in listOf(false, true)) {
                    val plan = LinearHapticPlanner.plan(
                        basePattern = pattern,
                        stage = 0,
                        escalateCadence = false,
                        repeat = repeat,
                        profile = profile,
                        capabilities = envelopeLra
                    )
                    assertTrue(
                        "Expected BasicEnvelopePlan for $pattern repeat=$repeat on envelope LRA, got $plan",
                        plan is PlannedHapticEffect.BasicEnvelopePlan
                    )
                    assertValidEnvelope(plan as PlannedHapticEffect.BasicEnvelopePlan, envelopeLra)
                }
            }
        }
    }

    @Test
    fun `constrained envelope hardware strictly enforces max control points and duration limits`() {
        for (pattern in VibrationPattern.entries) {
            val plan = LinearHapticPlanner.plan(
                basePattern = pattern,
                stage = 0,
                escalateCadence = false,
                repeat = true,
                profile = VariableVibrationProfile(sharpness = 0.65f),
                capabilities = constrainedEnvelopeLra
            )
            if (plan is PlannedHapticEffect.BasicEnvelopePlan) {
                assertValidEnvelope(plan, constrainedEnvelopeLra)
            }
        }
    }

    @Test
    fun `repeating envelope bakes trailing rest when it fits for native createRepeatingEffect`() {
        val plan = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.BREATHING,
            stage = 0,
            escalateCadence = false,
            repeat = true,
            profile = VariableVibrationProfile(sharpness = 0.35f),
            capabilities = envelopeLra
        ) as PlannedHapticEffect.BasicEnvelopePlan

        assertValidEnvelope(plan, envelopeLra)
        assertEquals("Trailing rest should be baked into envelope control points", 0L, plan.trailingRestMs)
        assertTrue(plan.repeat)
        assertTrue(plan.controlPoints.size >= 6)
    }

    @Test
    fun `sharpness shapes envelope sharpness contour and selects LRA primitive texture`() {
        val deepEnvelope = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.DOUBLE_TAP,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(sharpness = 0.15f),
            capabilities = envelopeLra
        ) as PlannedHapticEffect.BasicEnvelopePlan

        val crispEnvelope = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.DOUBLE_TAP,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(sharpness = 0.90f),
            capabilities = envelopeLra
        ) as PlannedHapticEffect.BasicEnvelopePlan

        assertTrue(
            "Crisp profile should produce higher sharpness control points than deep profile",
            crispEnvelope.controlPoints.first().sharpness > deepEnvelope.controlPoints.first().sharpness
        )

        val deepPrim = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.WHISPER_TAP,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(sharpness = 0.15f),
            capabilities = primitiveLra
        ) as PlannedHapticEffect.PrimitiveCompositionPlan
        assertEquals(HapticPrimitiveKind.THUD, deepPrim.steps.single().primitive)

        val balancedPrim = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.WHISPER_TAP,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(sharpness = 0.50f),
            capabilities = primitiveLra
        ) as PlannedHapticEffect.PrimitiveCompositionPlan
        assertEquals(HapticPrimitiveKind.CLICK, balancedPrim.steps.single().primitive)

        val crispPrim = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.WHISPER_TAP,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(sharpness = 0.90f),
            capabilities = primitiveLra
        ) as PlannedHapticEffect.PrimitiveCompositionPlan
        assertEquals(HapticPrimitiveKind.TICK, crispPrim.steps.single().primitive)
    }

    @Test
    fun `auto mode on primitive LRA uses primitives for crisp patterns and waveform for sustained heavy alarms`() {
        val subtleTap = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.TRIPLE_TICK,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile.DEFAULT,
            capabilities = primitiveLra
        )
        assertTrue(subtleTap is PlannedHapticEffect.PrimitiveCompositionPlan)
        assertEquals(3, (subtleTap as PlannedHapticEffect.PrimitiveCompositionPlan).steps.size)

        val breathing = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.BREATHING,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile.DEFAULT,
            capabilities = primitiveLra
        ) as PlannedHapticEffect.PrimitiveCompositionPlan
        assertEquals(HapticPrimitiveKind.SLOW_RISE, breathing.steps.first().primitive)
        assertEquals(HapticPrimitiveKind.QUICK_FALL, breathing.steps.last().primitive)

        val steady = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.STEADY,
            stage = 0,
            escalateCadence = false,
            repeat = true,
            profile = VariableVibrationProfile.DEFAULT,
            capabilities = primitiveLra
        )
        assertTrue("Steady buzz should stay on amplitude waveform on primitive-only LRA in AUTO mode", steady is PlannedHapticEffect.WaveformPlan)

        val stage2Emergency = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.TRIPLE_TICK,
            stage = 2,
            escalateCadence = true,
            repeat = true,
            profile = VariableVibrationProfile.DEFAULT,
            capabilities = primitiveLra
        )
        assertTrue("Stage 2 emergency should stay on max-authority waveform on primitive-only LRA", stage2Emergency is PlannedHapticEffect.WaveformPlan)
    }

    @Test
    fun `explicit precision mode overrides and graceful hardware degradation work cleanly`() {
        val forcedClassic = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.BREATHING,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(precisionMode = HapticPrecisionMode.CLASSIC),
            capabilities = envelopeLra
        )
        assertTrue(forcedClassic is PlannedHapticEffect.WaveformPlan)
        assertEquals(HapticEngineTier.AMPLITUDE, forcedClassic.engineTier)

        val forcedPrimitivesOnEnvelopePhone = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.DOT_DASH,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(precisionMode = HapticPrecisionMode.PRIMITIVES),
            capabilities = envelopeLra
        )
        assertTrue(forcedPrimitivesOnEnvelopePhone is PlannedHapticEffect.PrimitiveCompositionPlan)

        val envelopeRequestedOnAmplitudeOnly = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.BREATHING,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = VariableVibrationProfile(precisionMode = HapticPrecisionMode.ENVELOPE),
            capabilities = amplitudeOnly
        )
        assertTrue(envelopeRequestedOnAmplitudeOnly is PlannedHapticEffect.WaveformPlan)
        assertEquals(HapticEngineTier.AMPLITUDE, envelopeRequestedOnAmplitudeOnly.engineTier)

        val ermFallback = LinearHapticPlanner.plan(
            basePattern = VibrationPattern.HEARTBEAT,
            stage = 0,
            escalateCadence = false,
            repeat = true,
            profile = VariableVibrationProfile(precisionMode = HapticPrecisionMode.AUTO),
            capabilities = basicErm
        )
        assertTrue(ermFallback is PlannedHapticEffect.WaveformPlan)
        assertEquals(HapticEngineTier.BASIC_ERM, ermFallback.engineTier)
    }

    @Test
    fun `recorder tap plans crisp LRA envelope or primitive feedback`() {
        val envTap = LinearHapticPlanner.planRecorderTap(
            profile = VariableVibrationProfile(intensityScale = 0.80f, sharpness = 0.75f),
            capabilities = envelopeLra
        )
        assertTrue(envTap is PlannedHapticEffect.BasicEnvelopePlan)
        assertValidEnvelope(envTap as PlannedHapticEffect.BasicEnvelopePlan, envelopeLra)

        val primTap = LinearHapticPlanner.planRecorderTap(
            profile = VariableVibrationProfile(intensityScale = 0.80f, sharpness = 0.85f),
            capabilities = primitiveLra
        )
        assertTrue(primTap is PlannedHapticEffect.PrimitiveCompositionPlan)
        assertEquals(HapticPrimitiveKind.TICK, (primTap as PlannedHapticEffect.PrimitiveCompositionPlan).steps.single().primitive)

        val classicTap = LinearHapticPlanner.planRecorderTap(
            profile = VariableVibrationProfile(intensityScale = 0.80f, precisionMode = HapticPrecisionMode.CLASSIC),
            capabilities = envelopeLra
        )
        assertTrue(classicTap is PlannedHapticEffect.WaveformPlan)
    }

    private fun assertValidEnvelope(
        plan: PlannedHapticEffect.BasicEnvelopePlan,
        caps: HapticMotorCapabilities
    ) {
        assertTrue("Envelope must have control points", plan.controlPoints.isNotEmpty())
        assertTrue(
            "Control point count ${plan.controlPoints.size} exceeded max ${caps.envelopeMaxControlPoints}",
            plan.controlPoints.size <= caps.envelopeMaxControlPoints
        )
        assertEquals(
            "Android 16 BasicEnvelopeBuilder requires final intensity == 0f",
            0f,
            plan.controlPoints.last().intensity,
            0.0001f
        )
        assertTrue(plan.initialSharpness in 0f..1f)
        for (pt in plan.controlPoints) {
            assertTrue("Intensity out of range: ${pt.intensity}", pt.intensity in 0f..1f)
            assertTrue("Sharpness out of range: ${pt.sharpness}", pt.sharpness in 0f..1f)
            assertTrue(
                "Point duration ${pt.durationMs} out of bounds [${caps.envelopeMinPointDurationMs}, ${caps.envelopeMaxPointDurationMs}]",
                pt.durationMs in caps.envelopeMinPointDurationMs..caps.envelopeMaxPointDurationMs
            )
        }
        val totalBaked = plan.controlPoints.sumOf { it.durationMs }
        assertTrue(
            "Baked envelope duration $totalBaked exceeded max ${caps.envelopeMaxDurationMs}",
            totalBaked <= caps.envelopeMaxDurationMs
        )
    }
}
