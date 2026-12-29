package dev.calarm.app.domain.policy

import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighEscalationConfig
import dev.calarm.app.domain.model.VibrationPattern
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt

data class EscalationSample(
    val stage: Int,
    val stageProgress: Float,
    val audioGain: Float,
    val targetStreamVolume: Int?,
    val secondsUntilNextStage: Int?
)

data class VibrationWaveformSpec(
    val timings: LongArray,
    val amplitudes: IntArray,
    val repeatIndex: Int,
    val usesAmplitudeControl: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is VibrationWaveformSpec) return false
        return timings.contentEquals(other.timings) &&
            amplitudes.contentEquals(other.amplitudes) &&
            repeatIndex == other.repeatIndex &&
            usesAmplitudeControl == other.usesAmplitudeControl
    }

    override fun hashCode(): Int {
        var result = timings.contentHashCode()
        result = 31 * result + amplitudes.contentHashCode()
        result = 31 * result + repeatIndex
        result = 31 * result + usesAmplitudeControl.hashCode()
        return result
    }
}

object AlertEscalationCurve {

    const val ACTIVE_CALL_MAX_GAIN = 0.20f
    const val HIGH_CRESCENDO_DURATION_SECONDS = 20
    const val HIGH_CRESCENDO_MIN_GAIN = 0.10f

    private val STAGE_2_URGENT_TIMINGS = longArrayOf(0L, 480L, 140L, 480L, 140L, 750L, 180L)
    private val STAGE_2_URGENT_AMPLITUDES = intArrayOf(0, 255, 0, 255, 0, 255, 0)

    fun perceptualGain(minGain: Float, maxGain: Float, fraction: Float): Float {
        val safeMin = minGain.coerceIn(0.01f, 1.0f)
        val safeMax = maxGain.coerceIn(safeMin, 1.0f)
        val t = fraction.coerceIn(0f, 1f)
        if (t <= 0f) return safeMin
        if (t >= 1f) return safeMax
        val ratio = (safeMax / safeMin).toDouble()
        return (safeMin * ratio.pow(t.toDouble())).toFloat().coerceIn(safeMin, safeMax)
    }

    fun evaluateHighCrescendo(
        elapsedSeconds: Int,
        crescendoEnabled: Boolean,
        durationSeconds: Int = HIGH_CRESCENDO_DURATION_SECONDS,
        minGain: Float = HIGH_CRESCENDO_MIN_GAIN,
        maxGain: Float = 1.0f,
        activePhoneCall: Boolean = false
    ): Float {
        val rawGain = if (!crescendoEnabled || durationSeconds <= 0) {
            maxGain.coerceIn(0.01f, 1.0f)
        } else {
            val fraction = (elapsedSeconds.coerceAtLeast(0).toFloat() / durationSeconds.toFloat()).coerceIn(0f, 1f)
            perceptualGain(minGain, maxGain, fraction)
        }
        return if (activePhoneCall) rawGain.coerceAtMost(ACTIVE_CALL_MAX_GAIN) else rawGain
    }

    fun computeTargetStreamVolume(
        currentStreamVolume: Int,
        maxStreamVolume: Int,
        minPercent: Int,
        rampFraction: Float,
        boostEnabled: Boolean,
        baselineStreamVolume: Int = currentStreamVolume
    ): Int? {
        if (!boostEnabled || maxStreamVolume <= 0) return null
        val pct = minPercent.coerceIn(1, 100)
        val floorVolume = ceil(maxStreamVolume * (pct / 100.0)).toInt().coerceIn(1, maxStreamVolume)
        val safeCurrent = currentStreamVolume.coerceAtLeast(0)
        if (safeCurrent >= floorVolume) return null

        val safeBaseline = baselineStreamVolume.coerceIn(0, floorVolume)
        val fraction = rampFraction.coerceIn(0f, 1f)
        if (fraction <= 0f) return null
        val delta = floorVolume - safeBaseline
        if (delta <= 0) return null
        val stepped = safeBaseline + ceil(delta * fraction.toDouble()).toInt()
        val bounded = stepped.coerceIn(safeBaseline, floorVolume)
        return bounded.takeIf { it > safeCurrent }
    }

    fun evaluateVeryHigh(
        elapsedSeconds: Int,
        config: VeryHighEscalationConfig,
        currentStreamVolume: Int,
        maxStreamVolume: Int,
        isRetrigger: Boolean = false,
        activePhoneCall: Boolean = false,
        baselineStreamVolume: Int = currentStreamVolume
    ): EscalationSample {
        val sanitized = EffectiveAlertPolicyResolver.sanitizeVeryHighConfig(config)
        val elapsed = elapsedSeconds.coerceAtLeast(0)
        val delaySec = if (isRetrigger) 0 else sanitized.escalationDelaySeconds
        val rampSec = if (isRetrigger) {
            (sanitized.rampDurationSeconds / 2).coerceAtLeast(10)
        } else {
            sanitized.rampDurationSeconds
        }

        val stage: Int
        val stageProgress: Float
        val rawGain: Float
        val streamRampFraction: Float
        val secondsUntilNext: Int?

        when {
            elapsed < delaySec -> {
                stage = 0
                stageProgress = (elapsed.toFloat() / delaySec.toFloat()).coerceIn(0f, 1f)
                rawGain = sanitized.initialVolumeFraction
                streamRampFraction = 0f
                secondsUntilNext = delaySec - elapsed
            }

            elapsed < delaySec + rampSec -> {
                stage = 1
                val rampElapsed = elapsed - delaySec
                stageProgress = (rampElapsed.toFloat() / rampSec.toFloat()).coerceIn(0f, 1f)
                rawGain = perceptualGain(
                    minGain = sanitized.initialVolumeFraction,
                    maxGain = sanitized.maxVolumeFraction,
                    fraction = stageProgress
                )
                streamRampFraction = stageProgress.coerceAtLeast(0.15f)
                secondsUntilNext = (delaySec + rampSec) - elapsed
            }

            else -> {
                stage = 2
                stageProgress = 1f
                rawGain = sanitized.maxVolumeFraction
                streamRampFraction = 1f
                secondsUntilNext = null
            }
        }

        val cappedGain = if (activePhoneCall) rawGain.coerceAtMost(ACTIVE_CALL_MAX_GAIN) else rawGain
        val targetStream = if (activePhoneCall || stage == 0) {
            null
        } else {
            computeTargetStreamVolume(
                currentStreamVolume = currentStreamVolume,
                maxStreamVolume = maxStreamVolume,
                minPercent = sanitized.minSystemAlarmVolumePercent,
                rampFraction = streamRampFraction,
                boostEnabled = sanitized.boostSystemAlarmStream,
                baselineStreamVolume = baselineStreamVolume
            )
        }

        return EscalationSample(
            stage = stage,
            stageProgress = stageProgress,
            audioGain = cappedGain,
            targetStreamVolume = targetStream,
            secondsUntilNextStage = secondsUntilNext
        )
    }

    fun buildVibrationWaveform(
        basePattern: VibrationPattern,
        stage: Int,
        escalateCadence: Boolean,
        hasAmplitudeControl: Boolean,
        repeat: Boolean = true,
        profile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT
    ): VibrationWaveformSpec {
        val cleanProfile = profile.sanitized()
        val rawTimings = if (cleanProfile.hasCustomRhythm) {
            cleanProfile.customTimingsMs.toLongArray()
        } else {
            basePattern.timings.copyOf()
        }
        val rawAmps = if (cleanProfile.hasCustomRhythm) {
            cleanProfile.customAmplitudes.toIntArray()
        } else {
            basePattern.amplitudes.copyOf()
        }

        // Apply variable tempo & intensity scaling
        val tempo = cleanProfile.tempoScale
        val intensity = cleanProfile.intensityScale
        val shapedTimings = LongArray(rawTimings.size) { idx ->
            val t = rawTimings[idx]
            when {
                idx == 0 -> t
                idx % 2 == 1 -> {
                    val tempoAdjusted = (t / tempo).roundToInt().toLong()
                    // On motors without amplitude control, subtly shorten pulse width for lighter intensity
                    val widthAdjusted = if (hasAmplitudeControl) {
                        tempoAdjusted
                    } else {
                        (tempoAdjusted * (0.55f + 0.45f * intensity)).roundToInt().toLong()
                    }
                    widthAdjusted.coerceIn(25L, 1500L)
                }
                else -> (t / tempo).roundToInt().toLong().coerceIn(45L, 2000L)
            }
        }
        val shapedAmps = scaleAmplitudes(rawAmps, factor = intensity, minActive = 30)

        val repeatIndex = if (repeat) 0 else -1
        if (!escalateCadence) {
            return VibrationWaveformSpec(
                timings = shapedTimings,
                amplitudes = shapedAmps,
                repeatIndex = repeatIndex,
                usesAmplitudeControl = hasAmplitudeControl
            )
        }

        val clampedStage = stage.coerceIn(0, 2)
        return when (clampedStage) {
            0 -> {
                val scaledAmps = scaleAmplitudes(shapedAmps, factor = 0.65f, minActive = 65)
                VibrationWaveformSpec(
                    timings = shapedTimings,
                    amplitudes = scaledAmps,
                    repeatIndex = repeatIndex,
                    usesAmplitudeControl = hasAmplitudeControl
                )
            }

            1 -> {
                val timings = LongArray(shapedTimings.size) { idx ->
                    val raw = shapedTimings[idx]
                    when {
                        idx == 0 -> raw
                        idx % 2 == 1 -> {
                            if (hasAmplitudeControl) raw
                            else (raw * 1.25).roundToInt().toLong().coerceIn(120L, 900L)
                        }
                        else -> (raw * 0.65).roundToInt().toLong().coerceAtLeast(80L)
                    }
                }
                val scaledAmps = scaleAmplitudes(shapedAmps, factor = 0.85f, minActive = 185)
                VibrationWaveformSpec(
                    timings = timings,
                    amplitudes = scaledAmps,
                    repeatIndex = repeatIndex,
                    usesAmplitudeControl = hasAmplitudeControl
                )
            }

            else -> {
                VibrationWaveformSpec(
                    timings = STAGE_2_URGENT_TIMINGS.copyOf(),
                    amplitudes = STAGE_2_URGENT_AMPLITUDES.copyOf(),
                    repeatIndex = repeatIndex,
                    usesAmplitudeControl = hasAmplitudeControl
                )
            }
        }
    }

    private fun scaleAmplitudes(
        base: IntArray,
        factor: Float,
        minActive: Int
    ): IntArray = IntArray(base.size) { idx ->
        val raw = base[idx]
        if (raw <= 0) 0 else (raw * factor).roundToInt().coerceIn(minActive, 255)
    }
}
