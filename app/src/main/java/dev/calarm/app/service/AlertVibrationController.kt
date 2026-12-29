package dev.calarm.app.service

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
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.AlertEscalationCurve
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
    private var activeStage: Int = 0
    private var escalateCadence: Boolean = false
    private var repeatLoop: Boolean = true
    private var activeScope: CoroutineScope? = null
    private var watchdogJob: Job? = null
    private var duckAutoResumeJob: Job? = null
    private var screenOffReceiver: BroadcastReceiver? = null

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
        scope: CoroutineScope
    ) {
        stop()
        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        activePattern = pattern
        activeStage = stage.coerceIn(0, 2)
        this.escalateCadence = escalateCadence
        repeatLoop = repeat
        activeScope = scope
        isVibrating = true
        isDuckedForGesture = false

        applyCurrentWaveform()

        if (repeat) {
            registerScreenOffWatchdog(scope)
            watchdogJob = scope.launch {
                while (isActive && isVibrating) {
                    delay(WATCHDOG_INTERVAL_MS)
                    if (isVibrating && !isDuckedForGesture) {
                        applyCurrentWaveform()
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
            applyCurrentWaveform()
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
            runCatching { getSystemVibrator()?.cancel() }
            onStateChanged(true)
            val resumeScope = scope ?: activeScope
            if (resumeScope != null) {
                duckAutoResumeJob = resumeScope.launch {
                    delay(GESTURE_DUCK_AUTO_RESUME_MS)
                    if (isVibrating && isDuckedForGesture) {
                        isDuckedForGesture = false
                        applyCurrentWaveform()
                        onStateChanged(false)
                    }
                }
            }
        } else {
            val wasDucked = isDuckedForGesture
            isDuckedForGesture = false
            if (wasDucked) {
                applyCurrentWaveform()
            }
            onStateChanged(false)
        }
    }

    fun stop() {
        isVibrating = false
        isDuckedForGesture = false
        watchdogJob?.cancel()
        watchdogJob = null
        duckAutoResumeJob?.cancel()
        duckAutoResumeJob = null
        activeScope = null
        unregisterScreenOffWatchdog()
        runCatching { getSystemVibrator()?.cancel() }
    }

    private fun applyCurrentWaveform() {
        val vibrator = getSystemVibrator() ?: return
        if (!vibrator.hasVibrator()) return

        val hasAmplitude = vibrator.hasAmplitudeControl()
        val spec = AlertEscalationCurve.buildVibrationWaveform(
            basePattern = activePattern,
            stage = activeStage,
            escalateCadence = escalateCadence,
            hasAmplitudeControl = hasAmplitude,
            repeat = repeatLoop
        )

        val effect = if (spec.usesAmplitudeControl) {
            VibrationEffect.createWaveform(spec.timings, spec.amplitudes, spec.repeatIndex)
        } else {
            VibrationEffect.createWaveform(spec.timings, spec.repeatIndex)
        }

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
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
                scope.launch {
                    delay(SCREEN_OFF_REASSERT_DELAY_MS)
                    if (isVibrating && !isDuckedForGesture) {
                        applyCurrentWaveform()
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

    private fun getSystemVibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    companion object {
        const val GESTURE_DUCK_AUTO_RESUME_MS = 4_000L
        private const val WATCHDOG_INTERVAL_MS = 10_000L
        private const val SCREEN_OFF_REASSERT_DELAY_MS = 350L
    }
}
