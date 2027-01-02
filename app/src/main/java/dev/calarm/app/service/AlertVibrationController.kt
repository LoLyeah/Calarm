package dev.calarm.app.service

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.domain.model.HapticMotorCapabilities
import dev.calarm.app.domain.model.HapticPrimitiveKind
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.AlertEscalationCurve
import dev.calarm.app.domain.policy.LinearHapticPlanner
import dev.calarm.app.domain.policy.PlannedHapticEffect
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AlertVibrationController @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var activePattern: VibrationPattern = VibrationPattern.ESCALATING
    private var activeProfile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT
    private var activeStage: Int = 0
    private var escalateCadence: Boolean = false
    private var repeatLoop: Boolean = true
    private var activeScope: CoroutineScope? = null
    private var watchdogJob: Job? = null
    private var repeatEffectJob: Job? = null
    private var duckAutoResumeJob: Job? = null
    private var screenOffReassertJob: Job? = null
    private var screenOffReceiver: BroadcastReceiver? = null
    private var usesNativeRepeat: Boolean = true

    val capabilities: HapticMotorCapabilities by lazy {
        inspectMotorCapabilities(getSystemVibrator())
    }

    @Volatile
    var isVibrating: Boolean = false
        private set

    @Volatile
    var isDuckedForGesture: Boolean = false
        private set

    fun start(
        pattern: VibrationPattern,
        stage: Int,
        escalateCadence: Boolean,
        repeat: Boolean,
        scope: CoroutineScope,
        profile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT
    ) {
        stop()
        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        activePattern = pattern
        activeProfile = profile.sanitized()
        activeStage = stage.coerceIn(0, 2)
        this.escalateCadence = escalateCadence
        repeatLoop = repeat
        activeScope = scope
        isVibrating = true
        isDuckedForGesture = false

        applyCurrentVibration()

        if (repeat) {
            registerScreenOffWatchdog(scope)
            watchdogJob = scope.launch {
                while (isActive && isVibrating) {
                    delay(WATCHDOG_INTERVAL_MS)
                    if (isVibrating && !isDuckedForGesture && usesNativeRepeat) {
                        applyCurrentVibration()
                    }
                }
            }
        }
    }

    fun updateEscalationStage(stage: Int) {
        val clamped = stage.coerceIn(0, 2)
        if (!isVibrating || clamped == activeStage) return
        activeStage = clamped
        if (!isDuckedForGesture) {
            applyCurrentVibration()
        }
    }

    fun setGestureDucking(
        paused: Boolean,
        scope: CoroutineScope? = activeScope,
        onStateChanged: (Boolean) -> Unit = {}
    ) {
        duckAutoResumeJob?.cancel()
        duckAutoResumeJob = null

        if (!isVibrating) {
            isDuckedForGesture = false
            onStateChanged(false)
            return
        }

        if (paused) {
            isDuckedForGesture = true
            repeatEffectJob?.cancel()
            repeatEffectJob = null
            runCatching { getSystemVibrator()?.cancel() }
            onStateChanged(true)
            val resumeScope = scope ?: activeScope
            if (resumeScope != null) {
                duckAutoResumeJob = resumeScope.launch {
                    delay(GESTURE_DUCK_AUTO_RESUME_MS)
                    if (isVibrating && isDuckedForGesture) {
                        isDuckedForGesture = false
                        applyCurrentVibration()
                        onStateChanged(false)
                    }
                }
            }
        } else {
            val wasDucked = isDuckedForGesture
            isDuckedForGesture = false
            if (wasDucked) {
                applyCurrentVibration()
            }
            onStateChanged(false)
        }
    }

    fun stop() {
        isVibrating = false
        isDuckedForGesture = false
        watchdogJob?.cancel()
        watchdogJob = null
        repeatEffectJob?.cancel()
        repeatEffectJob = null
        duckAutoResumeJob?.cancel()
        duckAutoResumeJob = null
        screenOffReassertJob?.cancel()
        screenOffReassertJob = null
        activeScope = null
        usesNativeRepeat = true
        unregisterScreenOffWatchdog()
        runCatching { getSystemVibrator()?.cancel() }
    }

    fun cancelOneShotPreview() {
        if (isVibrating) return
        runCatching { getSystemVibrator()?.cancel() }
    }

    fun playOneShot(
        pattern: VibrationPattern,
        profile: VariableVibrationProfile = VariableVibrationProfile.DEFAULT,
        isAlarmUsage: Boolean = false
    ) {
        if (isVibrating) return
        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val plan = LinearHapticPlanner.plan(
            basePattern = pattern,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = profile,
            capabilities = capabilities
        )
        val effect = buildAndroidEffectWithFallback(
            plan = plan,
            basePattern = pattern,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = profile
        )
        vibrateEffect(vibrator, effect, isAlarmUsage)
    }

    fun playRecorderTap(profile: VariableVibrationProfile) {
        if (isVibrating) return
        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return
        val plan = LinearHapticPlanner.planRecorderTap(
            profile = profile,
            capabilities = capabilities
        )
        val effect = buildAndroidEffectOrNull(plan) ?: run {
            val amp = (210 * profile.sanitized().intensityScale).toInt().coerceIn(40, 255)
            if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createOneShot(45L, amp)
            } else {
                VibrationEffect.createOneShot(45L, VibrationEffect.DEFAULT_AMPLITUDE)
            }
        }
        vibrateEffect(vibrator, effect, isAlarmUsage = false)
    }

    fun playRecorderTap(intensityScale: Float = 0.85f) {
        playRecorderTap(VariableVibrationProfile(intensityScale = intensityScale))
    }

    private fun applyCurrentVibration() {
        repeatEffectJob?.cancel()
        repeatEffectJob = null

        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        val plan = LinearHapticPlanner.plan(
            basePattern = activePattern,
            stage = activeStage,
            escalateCadence = escalateCadence,
            repeat = repeatLoop,
            profile = activeProfile,
            capabilities = capabilities
        )

        val needsSoftwareLoop = repeatLoop && when (plan) {
            is PlannedHapticEffect.WaveformPlan -> false
            is PlannedHapticEffect.PrimitiveCompositionPlan -> true
            is PlannedHapticEffect.BasicEnvelopePlan ->
                plan.trailingRestMs > 0L || Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA
        }

        if (needsSoftwareLoop) {
            val singleCycleEffect = buildAndroidEffectOrNull(plan)
            val scope = activeScope
            if (singleCycleEffect != null && scope != null) {
                usesNativeRepeat = false
                val cycleMs = plan.cycleDurationMs.coerceIn(100L, 12_000L)
                repeatEffectJob = scope.launch {
                    while (isActive && isVibrating && !isDuckedForGesture) {
                        vibrateEffect(vibrator, singleCycleEffect, isAlarmUsage = true)
                        delay(cycleMs)
                    }
                }
                return
            }
        }

        usesNativeRepeat = true
        val effect = buildAndroidEffectWithFallback(
            plan = plan,
            basePattern = activePattern,
            stage = activeStage,
            escalateCadence = escalateCadence,
            repeat = repeatLoop,
            profile = activeProfile
        )
        vibrateEffect(vibrator, effect, isAlarmUsage = true)
    }

    private fun buildAndroidEffectWithFallback(
        plan: PlannedHapticEffect,
        basePattern: VibrationPattern,
        stage: Int,
        escalateCadence: Boolean,
        repeat: Boolean,
        profile: VariableVibrationProfile
    ): VibrationEffect {
        buildAndroidEffectOrNull(plan)?.let { return it }

        val fallbackSpec = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = basePattern,
            stage = stage,
            escalateCadence = escalateCadence,
            hasAmplitudeControl = capabilities.hasAmplitudeControl,
            repeat = repeat,
            profile = profile
        )
        return buildWaveformEffect(fallbackSpec)
    }

    private fun buildAndroidEffectOrNull(plan: PlannedHapticEffect): VibrationEffect? = runCatching {
        when (plan) {
            is PlannedHapticEffect.WaveformPlan -> buildWaveformEffect(plan.spec)
            is PlannedHapticEffect.BasicEnvelopePlan -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                    buildBasicEnvelopeEffect(plan)
                } else {
                    null
                }
            }
            is PlannedHapticEffect.PrimitiveCompositionPlan -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    buildPrimitiveCompositionEffect(plan)
                } else {
                    null
                }
            }
        }
    }.getOrNull()

    private fun buildWaveformEffect(spec: dev.calarm.app.domain.policy.VibrationWaveformSpec): VibrationEffect =
        if (spec.usesAmplitudeControl) {
            VibrationEffect.createWaveform(spec.timings, spec.amplitudes, spec.repeatIndex)
        } else {
            VibrationEffect.createWaveform(spec.timings, spec.repeatIndex)
        }

    @RequiresApi(Build.VERSION_CODES.BAKLAVA)
    private fun buildBasicEnvelopeEffect(plan: PlannedHapticEffect.BasicEnvelopePlan): VibrationEffect {
        val builder = VibrationEffect.BasicEnvelopeBuilder()
            .setInitialSharpness(plan.initialSharpness.coerceIn(0f, 1f))
        for (pt in plan.controlPoints) {
            builder.addControlPoint(
                pt.intensity.coerceIn(0f, 1f),
                pt.sharpness.coerceIn(0f, 1f),
                pt.durationMs.coerceAtLeast(1L)
            )
        }
        val base = builder.build()
        return if (plan.repeat && plan.trailingRestMs == 0L) {
            VibrationEffect.createRepeatingEffect(base)
        } else {
            base
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun buildPrimitiveCompositionEffect(plan: PlannedHapticEffect.PrimitiveCompositionPlan): VibrationEffect? {
        val composition = VibrationEffect.startComposition()
        var added = 0
        for (step in plan.steps) {
            val androidId = toAndroidPrimitiveId(step.primitive) ?: continue
            composition.addPrimitive(
                androidId,
                step.scale.coerceIn(0.05f, 1.0f),
                step.delayMs.coerceAtLeast(0)
            )
            added++
        }
        if (added == 0) return null
        return composition.compose()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun toAndroidPrimitiveId(kind: HapticPrimitiveKind): Int? = when (kind) {
        HapticPrimitiveKind.CLICK -> VibrationEffect.Composition.PRIMITIVE_CLICK
        HapticPrimitiveKind.TICK -> VibrationEffect.Composition.PRIMITIVE_TICK
        HapticPrimitiveKind.QUICK_RISE -> VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
        HapticPrimitiveKind.SLOW_RISE -> VibrationEffect.Composition.PRIMITIVE_SLOW_RISE
        HapticPrimitiveKind.QUICK_FALL -> VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
        HapticPrimitiveKind.LOW_TICK ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) VibrationEffect.Composition.PRIMITIVE_LOW_TICK else null
        HapticPrimitiveKind.THUD ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) VibrationEffect.Composition.PRIMITIVE_THUD else null
        HapticPrimitiveKind.SPIN ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) VibrationEffect.Composition.PRIMITIVE_SPIN else null
    }

    private fun vibrateEffect(vibrator: Vibrator, effect: VibrationEffect, isAlarmUsage: Boolean) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(
                        if (isAlarmUsage) VibrationAttributes.USAGE_ALARM
                        else VibrationAttributes.USAGE_NOTIFICATION
                    )
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val attrs = AudioAttributes.Builder()
                    .setUsage(
                        if (isAlarmUsage) AudioAttributes.USAGE_ALARM
                        else AudioAttributes.USAGE_NOTIFICATION
                    )
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, attrs)
            }
        }
    }

    private fun registerScreenOffWatchdog(scope: CoroutineScope) {
        unregisterScreenOffWatchdog()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                if (intent?.action != Intent.ACTION_SCREEN_OFF) return
                screenOffReassertJob?.cancel()
                screenOffReassertJob = scope.launch {
                    delay(SCREEN_OFF_REASSERT_DELAY_MS)
                    if (isVibrating && !isDuckedForGesture) {
                        applyCurrentVibration()
                    }
                }
            }
        }
        screenOffReceiver = receiver
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
    }

    private fun unregisterScreenOffWatchdog() {
        val receiver = screenOffReceiver ?: return
        screenOffReceiver = null
        runCatching { context.unregisterReceiver(receiver) }
    }

    private fun getSystemVibrator(): Vibrator? = getSystemVibrator(context)

    companion object {
        const val GESTURE_DUCK_AUTO_RESUME_MS = 4_000L
        private const val WATCHDOG_INTERVAL_MS = 10_000L
        private const val SCREEN_OFF_REASSERT_DELAY_MS = 350L

        fun getSystemVibrator(context: Context): Vibrator? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }

        fun inspectMotorCapabilities(context: Context): HapticMotorCapabilities =
            inspectMotorCapabilities(getSystemVibrator(context))

        @SuppressLint("NewApi")
        fun inspectMotorCapabilities(vibrator: Vibrator?): HapticMotorCapabilities {
            if (vibrator == null) return HapticMotorCapabilities(hasVibrator = false)
            val hasVibrator = runCatching { vibrator.hasVibrator() }.getOrDefault(false)
            if (!hasVibrator) return HapticMotorCapabilities(hasVibrator = false)

            val hasAmplitude = runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)

            val supportedPrimitives = linkedSetOf<HapticPrimitiveKind>()
            val primitiveDurations = linkedMapOf<HapticPrimitiveKind, Int>()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val api30Pairs = listOf(
                    HapticPrimitiveKind.CLICK to VibrationEffect.Composition.PRIMITIVE_CLICK,
                    HapticPrimitiveKind.TICK to VibrationEffect.Composition.PRIMITIVE_TICK,
                    HapticPrimitiveKind.QUICK_RISE to VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    HapticPrimitiveKind.SLOW_RISE to VibrationEffect.Composition.PRIMITIVE_SLOW_RISE,
                    HapticPrimitiveKind.QUICK_FALL to VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
                )
                val allPairs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    api30Pairs + listOf(
                        HapticPrimitiveKind.LOW_TICK to VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                        HapticPrimitiveKind.THUD to VibrationEffect.Composition.PRIMITIVE_THUD,
                        HapticPrimitiveKind.SPIN to VibrationEffect.Composition.PRIMITIVE_SPIN
                    )
                } else {
                    api30Pairs
                }

                val ids = allPairs.map { it.second }.toIntArray()
                val supportFlags = runCatching { vibrator.arePrimitivesSupported(*ids) }.getOrNull()
                if (supportFlags != null && supportFlags.size == allPairs.size) {
                    for (i in allPairs.indices) {
                        if (supportFlags[i]) {
                            supportedPrimitives += allPairs[i].first
                        }
                    }
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportedPrimitives.isNotEmpty()) {
                    val supportedPairs = allPairs.filter { it.first in supportedPrimitives }
                    val durIds = supportedPairs.map { it.second }.toIntArray()
                    val durations = runCatching { vibrator.getPrimitiveDurations(*durIds) }.getOrNull()
                    if (durations != null && durations.size == supportedPairs.size) {
                        for (i in supportedPairs.indices) {
                            if (durations[i] > 0) {
                                primitiveDurations[supportedPairs[i].first] = durations[i]
                            }
                        }
                    }
                }
            }

            var resonantFreq: Float? = null
            var qFactor: Float? = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                resonantFreq = runCatching { vibrator.resonantFrequency }.getOrNull()
                    ?.takeIf { it.isFinite() && it > 0f }
                qFactor = runCatching { vibrator.qFactor }.getOrNull()
                    ?.takeIf { it.isFinite() && it > 0f }
            }

            var supportsEnvelopes = false
            var maxControlPoints = 0
            var minPointDurMs = 20L
            var maxPointDurMs = 1_000L
            var maxEnvelopeDurMs = 0L
            var minFreqHz: Float? = null
            var maxFreqHz: Float? = null
            var maxAccelGs: Float? = null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
                supportsEnvelopes = runCatching { vibrator.areEnvelopeEffectsSupported() }.getOrDefault(false)
                if (supportsEnvelopes) {
                    runCatching { vibrator.envelopeEffectInfo }.getOrNull()?.let { info ->
                        maxControlPoints = info.maxSize
                        if (info.minControlPointDurationMillis > 0L) {
                            minPointDurMs = info.minControlPointDurationMillis
                        }
                        if (info.maxControlPointDurationMillis > 0L) {
                            maxPointDurMs = info.maxControlPointDurationMillis
                        }
                        if (info.maxDurationMillis > 0L) {
                            maxEnvelopeDurMs = info.maxDurationMillis
                        }
                    }
                    runCatching { vibrator.frequencyProfile }.getOrNull()?.let { freq ->
                        minFreqHz = freq.minFrequencyHz.takeIf { it.isFinite() && it > 0f }
                        maxFreqHz = freq.maxFrequencyHz.takeIf { it.isFinite() && it > 0f }
                        maxAccelGs = freq.maxOutputAccelerationGs.takeIf { it.isFinite() && it > 0f }
                    }
                }
            }

            return HapticMotorCapabilities(
                hasVibrator = true,
                hasAmplitudeControl = hasAmplitude,
                supportedPrimitives = supportedPrimitives,
                primitiveDurationsMs = primitiveDurations,
                supportsEnvelopes = supportsEnvelopes,
                envelopeMaxControlPoints = maxControlPoints,
                envelopeMinPointDurationMs = minPointDurMs,
                envelopeMaxPointDurationMs = maxPointDurMs,
                envelopeMaxDurationMs = maxEnvelopeDurMs,
                resonantFrequencyHz = resonantFreq,
                qFactor = qFactor,
                minFrequencyHz = minFreqHz,
                maxFrequencyHz = maxFreqHz,
                maxOutputAccelerationGs = maxAccelGs
            )
        }
    }
}
