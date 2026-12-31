package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.HapticEngineTier
import dev.calarm.app.domain.model.HapticMotorCapabilities
import dev.calarm.app.domain.model.HapticPrecisionMode
import dev.calarm.app.domain.model.HapticPrimitiveKind
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class EnvelopeControlPoint(
    val intensity: Float,
    val sharpness: Float,
    val durationMs: Long
)

data class PrimitiveStep(
    val primitive: HapticPrimitiveKind,
    val scale: Float,
    val delayMs: Int
)

sealed interface PlannedHapticEffect {
    val engineTier: HapticEngineTier
    val cycleDurationMs: Long

    /**
     * Android 16+ (API 36+) PWLE basic envelope curve with continuous intensity and sharpness.
     * Invariants guaranteed by [LinearHapticPlanner]:
     * - [controlPoints] is non-empty and ends with `intensity == 0f`.
     * - Every control point respects device [HapticMotorCapabilities] min/max duration & size limits.
     * - When [repeat] is true and [trailingRestMs] == 0L, the inter-cycle pause is baked into
     *   [controlPoints], allowing native `VibrationEffect.createRepeatingEffect(...)`.
     */
    data class BasicEnvelopePlan(
        val initialSharpness: Float,
        val controlPoints: List<EnvelopeControlPoint>,
        val trailingRestMs: Long,
        val repeat: Boolean,
        override val cycleDurationMs: Long
    ) : PlannedHapticEffect {
        override val engineTier: HapticEngineTier = HapticEngineTier.LRA_ENVELOPE
    }

    /**
     * Android 11+ (API 30+) hardware-calibrated LRA primitive composition.
     */
    data class PrimitiveCompositionPlan(
        val steps: List<PrimitiveStep>,
        val trailingRestMs: Long,
        val repeat: Boolean,
        override val cycleDurationMs: Long
    ) : PlannedHapticEffect {
        override val engineTier: HapticEngineTier = HapticEngineTier.LRA_PRIMITIVES
    }

    /**
     * Classic API 26+ amplitude or on/off stepwise waveform.
     */
    data class WaveformPlan(
        val spec: VibrationWaveformSpec
    ) : PlannedHapticEffect {
        override val engineTier: HapticEngineTier =
            if (spec.usesAmplitudeControl) HapticEngineTier.AMPLITUDE else HapticEngineTier.BASIC_ERM
        override val cycleDurationMs: Long =
            spec.timings.drop(1).sum().coerceAtLeast(60L)
    }
}

/**
 * Pure-Kotlin tactile planner that maps Calarm's [VibrationPattern] + [VariableVibrationProfile]
 * to the highest-precision Android haptics representation supported by the device's motor:
 *
 * 1. Android 16+ (API 36+) PWLE Basic Envelope (`BasicEnvelopeBuilder`) — continuous intensity & sharpness
 * 2. Android 11+ (API 30+) Hardware LRA Primitives (`VibrationEffect.Composition`) — zero-tail crisp taps
 * 3. Android 8+ (API 26+) Variable Amplitude Waveform (`createWaveform` with amplitudes)
 * 4. Legacy ERM On/Off Cadence Waveform (`createWaveform` without amplitudes)
 */
object LinearHapticPlanner {

    private data class PulseSegment(
        val activeMs: Long,
        val amplitude: Int,
        val restAfterMs: Long
    )

    fun plan(
        basePattern: VibrationPattern,
        stage: Int,
        escalateCadence: Boolean,
        repeat: Boolean,
        profile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT,
        capabilities: HapticMotorCapabilities = HapticMotorCapabilities.UNKNOWN
    ): PlannedHapticEffect {
        val cleanProfile = profile.sanitized()
        val fallbackSpec = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = basePattern,
            stage = stage,
            escalateCadence = escalateCadence,
            hasAmplitudeControl = capabilities.hasAmplitudeControl,
            repeat = repeat,
            profile = cleanProfile
        )
        val waveformFallback = PlannedHapticEffect.WaveformPlan(fallbackSpec)

        if (!capabilities.hasVibrator) return waveformFallback

        val isStage2Emergency = escalateCadence && stage.coerceIn(0, 2) == 2

        return when (cleanProfile.precisionMode) {
            HapticPrecisionMode.CLASSIC -> waveformFallback

            HapticPrecisionMode.ENVELOPE -> {
                tryBuildEnvelope(basePattern, fallbackSpec, cleanProfile, isStage2Emergency, repeat, capabilities)
                    ?: tryBuildPrimitives(basePattern, fallbackSpec, cleanProfile, isStage2Emergency, repeat, capabilities)
                    ?: waveformFallback
            }

            HapticPrecisionMode.PRIMITIVES -> {
                if (isStage2Emergency) {
                    tryBuildEnvelope(basePattern, fallbackSpec, cleanProfile, true, repeat, capabilities)
                        ?: waveformFallback
                } else {
                    tryBuildPrimitives(basePattern, fallbackSpec, cleanProfile, false, repeat, capabilities)
                        ?: tryBuildEnvelope(basePattern, fallbackSpec, cleanProfile, false, repeat, capabilities)
                        ?: waveformFallback
                }
            }

            HapticPrecisionMode.AUTO -> {
                if (capabilities.supportsEnvelopes) {
                    tryBuildEnvelope(basePattern, fallbackSpec, cleanProfile, isStage2Emergency, repeat, capabilities)
                        ?: if (!isStage2Emergency && shouldPreferPrimitivesInAuto(basePattern, cleanProfile)) {
                            tryBuildPrimitives(basePattern, fallbackSpec, cleanProfile, false, repeat, capabilities)
                        } else {
                            null
                        }
                        ?: waveformFallback
                } else if (capabilities.supportsPrimitives && !isStage2Emergency && shouldPreferPrimitivesInAuto(basePattern, cleanProfile)) {
                    tryBuildPrimitives(basePattern, fallbackSpec, cleanProfile, false, repeat, capabilities)
                        ?: waveformFallback
                } else {
                    waveformFallback
                }
            }
        }
    }

    /**
     * Plans a single crisp feedback tap for the Tap Rhythm Studio pad.
     */
    fun planRecorderTap(
        profile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT,
        capabilities: HapticMotorCapabilities = HapticMotorCapabilities.UNKNOWN
    ): PlannedHapticEffect {
        val clean = profile.sanitized()
        val amp = (210 * clean.intensityScale).roundToInt().coerceIn(40, 255)
        val fallback = PlannedHapticEffect.WaveformPlan(
            VibrationWaveformSpec(
                timings = longArrayOf(0L, 45L),
                amplitudes = intArrayOf(0, amp),
                repeatIndex = -1,
                usesAmplitudeControl = capabilities.hasAmplitudeControl
            )
        )
        if (!capabilities.hasVibrator) return fallback

        val preferPrimitives = when (clean.precisionMode) {
            HapticPrecisionMode.CLASSIC -> return fallback
            HapticPrecisionMode.PRIMITIVES -> true
            HapticPrecisionMode.ENVELOPE -> false
            HapticPrecisionMode.AUTO -> capabilities.supportsPrimitives && !capabilities.supportsEnvelopes
        }

        if (preferPrimitives && capabilities.supportsPrimitives) {
            val primitive = pickTapPrimitive(clean.sharpness, capabilities.supportedPrimitives)
            if (primitive != null) {
                val dur = capabilities.primitiveDurationsMs[primitive]?.toLong()?.coerceIn(12L, 80L) ?: 22L
                return PlannedHapticEffect.PrimitiveCompositionPlan(
                    steps = listOf(PrimitiveStep(primitive, clean.intensityScale.coerceIn(0.25f, 1.0f), 0)),
                    trailingRestMs = 0L,
                    repeat = false,
                    cycleDurationMs = dur
                )
            }
        }

        if (capabilities.supportsEnvelopes) {
            val minDur = capabilities.envelopeMinPointDurationMs.coerceIn(10L, 40L)
            val maxDur = capabilities.envelopeMaxPointDurationMs.takeIf { it >= minDur } ?: 1_000L
            val maxSize = capabilities.envelopeMaxControlPoints.takeIf { it >= 2 } ?: 16
            if (maxSize >= 2) {
                val attackMs = minDur.coerceAtMost(maxDur)
                val releaseMs = (minDur + ((1f - clean.sharpness) * 18f).roundToInt().toLong())
                    .coerceIn(minDur, maxDur)
                val peakSharpness = (clean.sharpness + 0.12f).coerceIn(0f, 1f)
                val endSharpness = (clean.sharpness - 0.10f).coerceIn(0f, 1f)
                return PlannedHapticEffect.BasicEnvelopePlan(
                    initialSharpness = peakSharpness,
                    controlPoints = listOf(
                        EnvelopeControlPoint(clean.intensityScale.coerceIn(0.25f, 1f), peakSharpness, attackMs),
                        EnvelopeControlPoint(0f, endSharpness, releaseMs)
                    ),
                    trailingRestMs = 0L,
                    repeat = false,
                    cycleDurationMs = attackMs + releaseMs
                )
            }
        }

        if (capabilities.supportsPrimitives) {
            val primitive = pickTapPrimitive(clean.sharpness, capabilities.supportedPrimitives)
            if (primitive != null) {
                val dur = capabilities.primitiveDurationsMs[primitive]?.toLong()?.coerceIn(12L, 80L) ?: 22L
                return PlannedHapticEffect.PrimitiveCompositionPlan(
                    steps = listOf(PrimitiveStep(primitive, clean.intensityScale.coerceIn(0.25f, 1.0f), 0)),
                    trailingRestMs = 0L,
                    repeat = false,
                    cycleDurationMs = dur
                )
            }
        }

        return fallback
    }

    private fun shouldPreferPrimitivesInAuto(
        pattern: VibrationPattern,
        profile: VariableVibrationProfile
    ): Boolean {
        if (profile.hasCustomRhythm) return true
        return when (pattern) {
            VibrationPattern.WHISPER_TAP,
            VibrationPattern.DOUBLE_TAP,
            VibrationPattern.TRIPLE_TICK,
            VibrationPattern.DOT_DASH,
            VibrationPattern.BREATHING,
            VibrationPattern.PULSE,
            VibrationPattern.HEARTBEAT -> true
            VibrationPattern.STEADY,
            VibrationPattern.ESCALATING,
            VibrationPattern.SOS -> false
        }
    }

    private fun tryBuildEnvelope(
        basePattern: VibrationPattern,
        spec: VibrationWaveformSpec,
        profile: VariableVibrationProfile,
        isStage2Emergency: Boolean,
        repeat: Boolean,
        capabilities: HapticMotorCapabilities
    ): PlannedHapticEffect.BasicEnvelopePlan? {
        if (!capabilities.supportsEnvelopes) return null
        val pulses = extractPulses(spec)
        if (pulses.isEmpty()) return null

        val minPointMs = capabilities.envelopeMinPointDurationMs.coerceIn(10L, 100L)
        val maxPointMs = capabilities.envelopeMaxPointDurationMs
            .takeIf { it >= minPointMs }
            ?.coerceAtMost(2_000L)
            ?: 1_000L
        val maxSize = capabilities.envelopeMaxControlPoints
            .takeIf { it >= 4 }
            ?.coerceAtMost(64)
            ?: 16
        val maxTotalMs = capabilities.envelopeMaxDurationMs
            .takeIf { it >= 500L }
            ?: 10_000L

        val baseSharpness = if (isStage2Emergency) {
            max(profile.sharpness, 0.72f).coerceIn(0f, 1f)
        } else {
            profile.sharpness.coerceIn(0f, 1f)
        }

        val (initialSharpness, activePoints, tailRestMs) = when {
            !isStage2Emergency && !profile.hasCustomRhythm && basePattern == VibrationPattern.BREATHING && maxSize >= 6 -> {
                buildBreathingEnvelope(pulses, baseSharpness, minPointMs, maxPointMs)
            }
            !isStage2Emergency && !profile.hasCustomRhythm && basePattern == VibrationPattern.HEARTBEAT && maxSize >= 7 -> {
                buildHeartbeatEnvelope(pulses, baseSharpness, minPointMs, maxPointMs)
            }
            else -> {
                buildPulseSeriesEnvelope(
                    basePattern = basePattern,
                    pulses = pulses,
                    baseSharpness = baseSharpness,
                    isCustom = profile.hasCustomRhythm,
                    isStage2Emergency = isStage2Emergency,
                    minPointMs = minPointMs,
                    maxPointMs = maxPointMs,
                    maxSize = maxSize,
                    reserveTailPoints = if (repeat) 1 else 0
                ) ?: return null
            }
        }

        if (activePoints.isEmpty() || activePoints.size > maxSize) return null
        val ensuredPoints = activePoints.toMutableList()
        if (ensuredPoints.last().intensity > 0f) {
            if (ensuredPoints.size >= maxSize) return null
            ensuredPoints += EnvelopeControlPoint(0f, baseSharpness, minPointMs)
        }

        val activeDurationMs = ensuredPoints.sumOf { it.durationMs }
        if (activeDurationMs <= 0L || activeDurationMs > maxTotalMs) return null

        var remainingTrailingRestMs = tailRestMs.coerceAtLeast(0L)
        if (repeat && remainingTrailingRestMs >= minPointMs) {
            val restChunks = splitDuration(remainingTrailingRestMs, minPointMs, maxPointMs)
            val restSum = restChunks.sum()
            if (ensuredPoints.size + restChunks.size <= maxSize && activeDurationMs + restSum <= maxTotalMs) {
                for (chunk in restChunks) {
                    ensuredPoints += EnvelopeControlPoint(0f, initialSharpness, chunk)
                }
                remainingTrailingRestMs = 0L
            }
        } else if (!repeat) {
            remainingTrailingRestMs = 0L
        }

        val sanitizedPoints = ensuredPoints.map { pt ->
            EnvelopeControlPoint(
                intensity = pt.intensity.coerceIn(0f, 1f),
                sharpness = pt.sharpness.coerceIn(0f, 1f),
                durationMs = pt.durationMs.coerceIn(minPointMs, maxPointMs)
            )
        }

        if (sanitizedPoints.isEmpty() || sanitizedPoints.size > maxSize) return null
        if (sanitizedPoints.last().intensity != 0f) return null
        val bakedDurationMs = sanitizedPoints.sumOf { it.durationMs }
        if (bakedDurationMs > maxTotalMs) return null

        return PlannedHapticEffect.BasicEnvelopePlan(
            initialSharpness = initialSharpness.coerceIn(0f, 1f),
            controlPoints = sanitizedPoints,
            trailingRestMs = remainingTrailingRestMs,
            repeat = repeat,
            cycleDurationMs = (bakedDurationMs + remainingTrailingRestMs).coerceAtLeast(minPointMs)
        )
    }

    private fun buildBreathingEnvelope(
        pulses: List<PulseSegment>,
        baseSharpness: Float,
        minPointMs: Long,
        maxPointMs: Long
    ): Triple<Float, List<EnvelopeControlPoint>, Long> {
        val peakIntensity = (pulses.maxOf { it.amplitude } / 255f).coerceIn(0.22f, 1.0f)
        val totalActive = pulses.dropLast(1).sumOf { it.activeMs + it.restAfterMs } + pulses.last().activeMs
        val tailRest = pulses.last().restAfterMs

        val rise1 = (totalActive * 0.22f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val rise2 = (totalActive * 0.26f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val crest = (totalActive * 0.16f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val fade1 = (totalActive * 0.18f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val fade2 = (totalActive * 0.18f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)

        val lowSharp = (baseSharpness - 0.18f).coerceIn(0f, 1f)
        val midSharp = baseSharpness.coerceIn(0f, 1f)
        val highSharp = (baseSharpness + 0.12f).coerceIn(0f, 1f)

        val points = listOf(
            EnvelopeControlPoint((peakIntensity * 0.36f).coerceIn(0.10f, 1f), lowSharp, rise1),
            EnvelopeControlPoint((peakIntensity * 0.82f).coerceIn(0.18f, 1f), midSharp, rise2),
            EnvelopeControlPoint(peakIntensity, highSharp, crest),
            EnvelopeControlPoint((peakIntensity * 0.42f).coerceIn(0.10f, 1f), midSharp, fade1),
            EnvelopeControlPoint(0f, lowSharp, fade2)
        )
        return Triple(lowSharp, points, tailRest)
    }

    private fun buildHeartbeatEnvelope(
        pulses: List<PulseSegment>,
        baseSharpness: Float,
        minPointMs: Long,
        maxPointMs: Long
    ): Triple<Float, List<EnvelopeControlPoint>, Long> {
        val lub = pulses.first()
        val dub = pulses.getOrElse(1) { lub }
        val lubPeak = (lub.amplitude / 255f).coerceIn(0.25f, 1f)
        val dubPeak = (dub.amplitude / 255f).coerceIn(0.30f, 1f)
        val lubSharp = (baseSharpness - 0.16f).coerceIn(0f, 1f)
        val dubSharp = (baseSharpness + 0.08f).coerceIn(0f, 1f)

        val lubAttack = (lub.activeMs * 0.35f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val lubDecay = (lub.activeMs - lubAttack).coerceIn(minPointMs, maxPointMs)
        val gap = lub.restAfterMs.coerceIn(minPointMs, maxPointMs)
        val dubAttack = (dub.activeMs * 0.30f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val dubHold = (dub.activeMs * 0.35f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
        val dubDecay = (dub.activeMs - dubAttack - dubHold).coerceIn(minPointMs, maxPointMs)

        val points = listOf(
            EnvelopeControlPoint(lubPeak, lubSharp, lubAttack),
            EnvelopeControlPoint(0f, lubSharp, lubDecay),
            EnvelopeControlPoint(0f, lubSharp, gap),
            EnvelopeControlPoint(dubPeak, dubSharp, dubAttack),
            EnvelopeControlPoint((dubPeak * 0.88f).coerceIn(0.2f, 1f), baseSharpness, dubHold),
            EnvelopeControlPoint(0f, lubSharp, dubDecay)
        )
        return Triple(lubSharp, points, dub.restAfterMs)
    }

    private fun buildPulseSeriesEnvelope(
        basePattern: VibrationPattern,
        pulses: List<PulseSegment>,
        baseSharpness: Float,
        isCustom: Boolean,
        isStage2Emergency: Boolean,
        minPointMs: Long,
        maxPointMs: Long,
        maxSize: Int,
        reserveTailPoints: Int
    ): Triple<Float, List<EnvelopeControlPoint>, Long>? {
        val budget = maxSize - reserveTailPoints
        if (budget < 2) return null

        // Try highest sculpting fidelity first; step down if chunk splitting exceeds hardware point budget
        for (sculptingLevel in listOf(3, 2, 1)) {
            val candidate = buildPulseSeriesAtLevel(
                sculptingLevel = sculptingLevel,
                basePattern = basePattern,
                pulses = pulses,
                baseSharpness = baseSharpness,
                isCustom = isCustom,
                isStage2Emergency = isStage2Emergency,
                minPointMs = minPointMs,
                maxPointMs = maxPointMs
            )
            if (candidate.second.size <= budget) {
                return candidate
            }
        }
        return null
    }

    private fun buildPulseSeriesAtLevel(
        sculptingLevel: Int,
        basePattern: VibrationPattern,
        pulses: List<PulseSegment>,
        baseSharpness: Float,
        isCustom: Boolean,
        isStage2Emergency: Boolean,
        minPointMs: Long,
        maxPointMs: Long
    ): Triple<Float, List<EnvelopeControlPoint>, Long> {
        val n = pulses.size
        val points = mutableListOf<EnvelopeControlPoint>()
        var firstSharpness = baseSharpness

        for (idx in pulses.indices) {
            val pulse = pulses[idx]
            val isLast = idx == pulses.lastIndex
            val peakIntensity = (pulse.amplitude / 255f).coerceIn(0.18f, 1.0f)

            val pulseSharpness = computePulseSharpness(
                basePattern = basePattern,
                baseSharpness = baseSharpness,
                pulse = pulse,
                pulseIndex = idx,
                totalPulses = n,
                isCustom = isCustom,
                isStage2Emergency = isStage2Emergency
            )
            if (idx == 0) {
                firstSharpness = pulseSharpness
            }
            val releaseSharpness = (pulseSharpness - 0.12f).coerceIn(0f, 1f)

            when (sculptingLevel) {
                3 -> {
                    val dur = pulse.activeMs.coerceAtLeast(minPointMs * 2)
                    val attack = min((dur * 0.25f).roundToInt().toLong(), 55L).coerceIn(minPointMs, maxPointMs)
                    val release = min((dur * 0.28f).roundToInt().toLong(), 65L).coerceIn(minPointMs, maxPointMs)
                    val sustain = dur - attack - release
                    if (sustain >= minPointMs) {
                        points += EnvelopeControlPoint(peakIntensity, pulseSharpness, attack)
                        for (chunk in splitDuration(sustain, minPointMs, maxPointMs)) {
                            points += EnvelopeControlPoint(peakIntensity, pulseSharpness, chunk)
                        }
                        points += EnvelopeControlPoint(0f, releaseSharpness, release)
                    } else {
                        val halfA = (dur / 2).coerceIn(minPointMs, maxPointMs)
                        val halfR = (dur - halfA).coerceIn(minPointMs, maxPointMs)
                        points += EnvelopeControlPoint(peakIntensity, pulseSharpness, halfA)
                        points += EnvelopeControlPoint(0f, releaseSharpness, halfR)
                    }
                    if (!isLast && pulse.restAfterMs >= minPointMs) {
                        for (chunk in splitDuration(pulse.restAfterMs, minPointMs, maxPointMs)) {
                            points += EnvelopeControlPoint(0f, releaseSharpness, chunk)
                        }
                    }
                }

                2 -> {
                    val dur = pulse.activeMs.coerceAtLeast(minPointMs * 2)
                    val attack = (dur * 0.45f).roundToInt().toLong().coerceIn(minPointMs, maxPointMs)
                    val release = (dur - attack).coerceIn(minPointMs, maxPointMs)
                    points += EnvelopeControlPoint(peakIntensity, pulseSharpness, attack)
                    points += EnvelopeControlPoint(0f, releaseSharpness, release)
                    if (!isLast && pulse.restAfterMs >= minPointMs) {
                        points += EnvelopeControlPoint(0f, releaseSharpness, pulse.restAfterMs.coerceIn(minPointMs, maxPointMs))
                    }
                }

                else -> {
                    val attack = pulse.activeMs.coerceIn(minPointMs, maxPointMs)
                    val releaseOrRest = if (!isLast) {
                        pulse.restAfterMs.coerceIn(minPointMs, maxPointMs)
                    } else {
                        minPointMs
                    }
                    points += EnvelopeControlPoint(peakIntensity, pulseSharpness, attack)
                    points += EnvelopeControlPoint(0f, releaseSharpness, releaseOrRest)
                }
            }
        }

        return Triple(firstSharpness, points, pulses.last().restAfterMs)
    }

    private fun computePulseSharpness(
        basePattern: VibrationPattern,
        baseSharpness: Float,
        pulse: PulseSegment,
        pulseIndex: Int,
        totalPulses: Int,
        isCustom: Boolean,
        isStage2Emergency: Boolean
    ): Float {
        if (isStage2Emergency) {
            return (baseSharpness + 0.12f).coerceIn(0.65f, 1.0f)
        }
        val delta = when {
            isCustom -> if (pulse.activeMs <= 80L) 0.10f else 0f
            basePattern == VibrationPattern.DOT_DASH -> if (pulseIndex == 0) 0.16f else -0.12f
            basePattern == VibrationPattern.ESCALATING && totalPulses > 1 -> {
                val frac = pulseIndex.toFloat() / (totalPulses - 1).toFloat()
                -0.14f + 0.30f * frac
            }
            basePattern == VibrationPattern.WHISPER_TAP ||
                basePattern == VibrationPattern.DOUBLE_TAP ||
                basePattern == VibrationPattern.TRIPLE_TICK -> 0.14f
            basePattern == VibrationPattern.PULSE -> -0.10f
            pulse.activeMs <= 75L -> 0.10f
            pulse.activeMs >= 260L -> -0.06f
            else -> 0f
        }
        return (baseSharpness + delta).coerceIn(0f, 1f)
    }

    private fun tryBuildPrimitives(
        basePattern: VibrationPattern,
        spec: VibrationWaveformSpec,
        profile: VariableVibrationProfile,
        isStage2Emergency: Boolean,
        repeat: Boolean,
        capabilities: HapticMotorCapabilities
    ): PlannedHapticEffect.PrimitiveCompositionPlan? {
        if (!capabilities.supportsPrimitives) return null
        val supported = capabilities.supportedPrimitives
        val pulses = extractPulses(spec)
        if (pulses.isEmpty()) return null

        val sharpness = if (isStage2Emergency) max(profile.sharpness, 0.75f) else profile.sharpness
        val steps = mutableListOf<PrimitiveStep>()

        val tailRestMs: Long
        if (!isStage2Emergency && !profile.hasCustomRhythm && basePattern == VibrationPattern.BREATHING) {
            val rise = pickFirstSupported(
                listOf(HapticPrimitiveKind.SLOW_RISE, HapticPrimitiveKind.QUICK_RISE, HapticPrimitiveKind.THUD, HapticPrimitiveKind.CLICK),
                supported
            ) ?: return null
            val fall = pickFirstSupported(
                listOf(HapticPrimitiveKind.QUICK_FALL, HapticPrimitiveKind.LOW_TICK, HapticPrimitiveKind.TICK),
                supported
            )
            val peakScale = (pulses.maxOf { it.amplitude } / 255f).coerceIn(0.25f, 1.0f)
            steps += PrimitiveStep(rise, peakScale, 0)
            if (fall != null) {
                steps += PrimitiveStep(fall, (peakScale * 0.72f).coerceIn(0.20f, 1.0f), 25)
            }
            tailRestMs = pulses.last().restAfterMs
        } else if (!isStage2Emergency && !profile.hasCustomRhythm && basePattern == VibrationPattern.HEARTBEAT) {
            val lubPrim = pickFirstSupported(
                listOf(HapticPrimitiveKind.THUD, HapticPrimitiveKind.LOW_TICK, HapticPrimitiveKind.CLICK, HapticPrimitiveKind.TICK),
                supported
            ) ?: return null
            val dubPrim = pickFirstSupported(
                if (sharpness >= 0.65f) {
                    listOf(HapticPrimitiveKind.CLICK, HapticPrimitiveKind.THUD, HapticPrimitiveKind.TICK)
                } else {
                    listOf(HapticPrimitiveKind.THUD, HapticPrimitiveKind.CLICK, HapticPrimitiveKind.TICK)
                },
                supported
            ) ?: return null
            val lub = pulses.first()
            val dub = pulses.getOrElse(1) { lub }
            steps += PrimitiveStep(lubPrim, (lub.amplitude / 255f).coerceIn(0.25f, 1f), 0)
            steps += PrimitiveStep(
                dubPrim,
                (dub.amplitude / 255f).coerceIn(0.30f, 1f),
                lub.restAfterMs.coerceIn(45L, 600L).toInt()
            )
            tailRestMs = dub.restAfterMs
        } else {
            for (idx in pulses.indices) {
                val pulse = pulses[idx]
                val scale = (pulse.amplitude / 255f).coerceIn(0.22f, 1.0f)
                val primitive = pickPrimitiveForPulse(
                    basePattern = basePattern,
                    pulse = pulse,
                    pulseIndex = idx,
                    sharpness = sharpness,
                    isCustom = profile.hasCustomRhythm,
                    supported = supported
                ) ?: return null

                val delayBeforeMs = if (idx == 0) {
                    0
                } else {
                    val prev = pulses[idx - 1]
                    val prevPrim = steps.last().primitive
                    val prevActualDur = capabilities.primitiveDurationsMs[prevPrim]?.toLong() ?: estimatePrimitiveDurationMs(prevPrim)
                    // Preserve musical beat spacing while compensating for short primitive durations
                    val desiredInterOnset = prev.activeMs + prev.restAfterMs
                    (desiredInterOnset - prevActualDur).coerceIn(30L, 1_800L).toInt()
                }
                steps += PrimitiveStep(primitive, scale, delayBeforeMs)
            }
            tailRestMs = pulses.last().restAfterMs
        }

        if (steps.isEmpty()) return null

        val activeSequenceMs = steps.sumOf { step ->
            val primDur = capabilities.primitiveDurationsMs[step.primitive]?.toLong()
                ?: estimatePrimitiveDurationMs(step.primitive)
            step.delayMs.toLong() + primDur
        }
        val effectiveTailRest = if (repeat) tailRestMs.coerceIn(80L, 2_000L) else 0L
        val cycleMs = (activeSequenceMs + effectiveTailRest).coerceAtLeast(80L)

        return PlannedHapticEffect.PrimitiveCompositionPlan(
            steps = steps,
            trailingRestMs = effectiveTailRest,
            repeat = repeat,
            cycleDurationMs = cycleMs
        )
    }

    private fun pickPrimitiveForPulse(
        basePattern: VibrationPattern,
        pulse: PulseSegment,
        pulseIndex: Int,
        sharpness: Float,
        isCustom: Boolean,
        supported: Set<HapticPrimitiveKind>
    ): HapticPrimitiveKind? {
        if (isCustom || pulse.activeMs <= 80L) {
            return pickTapPrimitive(sharpness, supported)
        }
        if (basePattern == VibrationPattern.DOT_DASH) {
            return if (pulseIndex == 0) {
                pickTapPrimitive((sharpness + 0.15f).coerceIn(0f, 1f), supported)
            } else {
                pickFirstSupported(
                    listOf(HapticPrimitiveKind.QUICK_RISE, HapticPrimitiveKind.THUD, HapticPrimitiveKind.SLOW_RISE, HapticPrimitiveKind.CLICK),
                    supported
                )
            }
        }
        if (pulse.activeMs >= 260L) {
            val prefs = when {
                sharpness >= 0.72f -> listOf(
                    HapticPrimitiveKind.SPIN,
                    HapticPrimitiveKind.SLOW_RISE,
                    HapticPrimitiveKind.QUICK_RISE,
                    HapticPrimitiveKind.CLICK
                )
                sharpness <= 0.30f -> listOf(
                    HapticPrimitiveKind.SLOW_RISE,
                    HapticPrimitiveKind.THUD,
                    HapticPrimitiveKind.QUICK_RISE,
                    HapticPrimitiveKind.CLICK
                )
                else -> listOf(
                    HapticPrimitiveKind.SLOW_RISE,
                    HapticPrimitiveKind.QUICK_RISE,
                    HapticPrimitiveKind.SPIN,
                    HapticPrimitiveKind.CLICK
                )
            }
            return pickFirstSupported(prefs, supported)
        }
        // Medium pulses (81..259ms)
        val prefs = when {
            sharpness >= 0.68f -> listOf(
                HapticPrimitiveKind.QUICK_RISE,
                HapticPrimitiveKind.CLICK,
                HapticPrimitiveKind.TICK,
                HapticPrimitiveKind.THUD
            )
            sharpness <= 0.32f -> listOf(
                HapticPrimitiveKind.THUD,
                HapticPrimitiveKind.SLOW_RISE,
                HapticPrimitiveKind.QUICK_RISE,
                HapticPrimitiveKind.CLICK
            )
            else -> listOf(
                HapticPrimitiveKind.QUICK_RISE,
                HapticPrimitiveKind.THUD,
                HapticPrimitiveKind.CLICK,
                HapticPrimitiveKind.TICK
            )
        }
        return pickFirstSupported(prefs, supported)
    }

    private fun pickTapPrimitive(
        sharpness: Float,
        supported: Set<HapticPrimitiveKind>
    ): HapticPrimitiveKind? {
        val preference = when {
            sharpness >= 0.70f -> listOf(
                HapticPrimitiveKind.TICK,
                HapticPrimitiveKind.CLICK,
                HapticPrimitiveKind.LOW_TICK,
                HapticPrimitiveKind.THUD
            )
            sharpness <= 0.30f -> listOf(
                HapticPrimitiveKind.THUD,
                HapticPrimitiveKind.LOW_TICK,
                HapticPrimitiveKind.CLICK,
                HapticPrimitiveKind.TICK
            )
            else -> listOf(
                HapticPrimitiveKind.CLICK,
                HapticPrimitiveKind.TICK,
                HapticPrimitiveKind.LOW_TICK,
                HapticPrimitiveKind.THUD
            )
        }
        return pickFirstSupported(preference, supported)
    }

    private fun pickFirstSupported(
        order: List<HapticPrimitiveKind>,
        supported: Set<HapticPrimitiveKind>
    ): HapticPrimitiveKind? = order.firstOrNull { it in supported } ?: supported.firstOrNull()

    private fun estimatePrimitiveDurationMs(kind: HapticPrimitiveKind): Long = when (kind) {
        HapticPrimitiveKind.TICK -> 12L
        HapticPrimitiveKind.LOW_TICK -> 18L
        HapticPrimitiveKind.CLICK -> 16L
        HapticPrimitiveKind.THUD -> 32L
        HapticPrimitiveKind.QUICK_FALL -> 55L
        HapticPrimitiveKind.QUICK_RISE -> 110L
        HapticPrimitiveKind.SPIN -> 140L
        HapticPrimitiveKind.SLOW_RISE -> 300L
    }

    private fun extractPulses(spec: VibrationWaveformSpec): List<PulseSegment> {
        val timings = spec.timings
        val amps = spec.amplitudes
        if (timings.size < 2) return emptyList()
        val result = mutableListOf<PulseSegment>()
        var idx = 1
        while (idx < timings.size) {
            val activeMs = timings[idx].coerceAtLeast(20L)
            val amp = amps.getOrElse(idx) { 180 }.coerceIn(30, 255)
            val restAfterMs = timings.getOrElse(idx + 1) { 0L }.coerceAtLeast(0L)
            result += PulseSegment(activeMs = activeMs, amplitude = amp, restAfterMs = restAfterMs)
            idx += 2
        }
        return result
    }

    private fun splitDuration(totalMs: Long, minPointMs: Long, maxPointMs: Long): List<Long> {
        if (totalMs <= maxPointMs) return listOf(totalMs.coerceAtLeast(minPointMs))
        val chunks = mutableListOf<Long>()
        var remaining = totalMs
        while (remaining > maxPointMs) {
            val take = if (remaining - maxPointMs < minPointMs) {
                (remaining / 2).coerceIn(minPointMs, maxPointMs)
            } else {
                maxPointMs
            }
            chunks += take
            remaining -= take
        }
        if (remaining > 0L) {
            chunks += remaining.coerceIn(minPointMs, maxPointMs)
        }
        return chunks
    }
}
