package dev.calarm.app.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

object CalarmMotion {
    val PrioritySlideSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.78f,
        stiffness = 560f
    )
    val ToggleBounceSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.72f,
        stiffness = 620f
    )
    val CardExpandSpring: SpringSpec<IntSize> = spring(
        dampingRatio = 0.86f,
        stiffness = 440f
    )
    val PressScaleSpring: SpringSpec<Float> = spring(
        dampingRatio = 0.80f,
        stiffness = 700f
    )
    val DetentSpringBack: SpringSpec<Float> = spring(
        dampingRatio = 0.68f,
        stiffness = 480f
    )
    val ErrorShakeSpec: AnimationSpec<Float> = keyframes {
        durationMillis = 280
        0f at 0
        -10f at 45
        10f at 105
        -7f at 165
        5f at 220
        0f at 280
    }

    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.70f, 0.10f, 1.00f)
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.30f, 0.00f, 0.80f, 0.15f)
    val StandardEasing: Easing = CubicBezierEasing(0.20f, 0.00f, 0.00f, 1.00f)

    const val INSTANT_MS = 0
    const val MICRO_COLOR_MS = 160
    const val TAB_FADE_MS = 180
    const val SHEET_ENTER_MS = 280
    const val SHEET_EXIT_MS = 200
    const val CHECKMARK_DRAW_MS = 320
    const val COMPLETION_HOLD_MS = 420
    const val REDUCED_COMPLETION_HOLD_MS = 350
}

@Composable
fun <T> calarmFastSpatialSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec()

@Composable
fun <T> calarmDefaultSpatialSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else MaterialTheme.motionScheme.defaultSpatialSpec()

@Composable
fun <T> calarmSlowSpatialSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) snap() else MaterialTheme.motionScheme.slowSpatialSpec()

@Composable
fun <T> calarmFastEffectsSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) tween(60) else MaterialTheme.motionScheme.fastEffectsSpec()

@Composable
fun <T> calarmDefaultEffectsSpec(): FiniteAnimationSpec<T> =
    if (LocalReducedMotion.current) tween(80) else MaterialTheme.motionScheme.defaultEffectsSpec()

val LocalReducedMotion = compositionLocalOf { false }

fun Context.isReducedMotionEnabled(): Boolean =
    runCatching {
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)

@Composable
fun rememberReducedMotionState(): Boolean {
    val context = LocalContext.current
    var reduced by remember(context) { mutableStateOf(context.isReducedMotionEnabled()) }

    DisposableEffect(context) {
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                reduced = context.isReducedMotionEnabled()
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(uri, false, observer)
        }
        reduced = context.isReducedMotionEnabled()
        onDispose {
            runCatching {
                context.contentResolver.unregisterContentObserver(observer)
            }
        }
    }

    return reduced
}

object CalarmHaptics {

    fun selectionTick(context: Context, highUrgency: Boolean = false) {
        val vibrator = resolveVibrator(context) ?: return
        val effect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val primitive = if (highUrgency) {
                VibrationEffect.Composition.PRIMITIVE_CLICK
            } else {
                VibrationEffect.Composition.PRIMITIVE_TICK
            }
            if (supportsPrimitives(vibrator, primitive)) {
                VibrationEffect.startComposition()
                    .addPrimitive(primitive, if (highUrgency) 0.85f else 0.50f)
                    .compose()
            } else {
                createSafeOneShot(vibrator, if (highUrgency) 20L else 12L, if (highUrgency) 210 else 120)
            }
        } else {
            createSafeOneShot(vibrator, if (highUrgency) 20L else 12L, if (highUrgency) 210 else 120)
        }
        vibrateEffect(vibrator, effect)
    }

    fun tickRamp(context: Context, stepIndex: Int, totalSteps: Int = 5) {
        val vibrator = resolveVibrator(context) ?: return
        val safeTotal = totalSteps.coerceAtLeast(1)
        val fraction = (stepIndex.coerceIn(0, safeTotal - 1).toFloat() / (safeTotal - 1).coerceAtLeast(1).toFloat())
        val scale = (0.25f + fraction * 0.70f).coerceIn(0.25f, 0.95f)
        val amplitude = (65 + (fraction * 175f).roundToInt()).coerceIn(65, 240)
        val fallbackDuration = (12L + (fraction * 14f).roundToInt()).coerceIn(12L, 26L)

        val effect = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            supportsPrimitives(vibrator, VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                .compose()
        } else {
            createSafeOneShot(vibrator, fallbackDuration, amplitude)
        }
        vibrateEffect(vibrator, effect)
    }

    fun dragTick(context: Context, fraction: Float) {
        val vibrator = resolveVibrator(context) ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val scale = (0.30f + clamped * 0.45f).coerceIn(0.30f, 0.75f)
        val amplitude = (80 + (clamped * 100f).roundToInt()).coerceIn(80, 180)
        val fallbackDuration = (10L + (clamped * 10f).roundToInt()).coerceIn(10L, 20L)

        val effect = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            supportsPrimitives(vibrator, VibrationEffect.Composition.PRIMITIVE_TICK)
        ) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                .compose()
        } else {
            createSafeOneShot(vibrator, fallbackDuration, amplitude)
        }
        vibrateEffect(vibrator, effect)
    }

    fun dragDetent(context: Context) {
        val vibrator = resolveVibrator(context) ?: return
        val effect = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
            supportsPrimitives(vibrator, VibrationEffect.Composition.PRIMITIVE_CLICK)
        ) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f)
                .compose()
        } else {
            createSafeOneShot(vibrator, 28L, 255)
        }
        vibrateEffect(vibrator, effect)
    }

    fun patternNodeTick(context: Context, stepIndex: Int) {
        val vibrator = resolveVibrator(context) ?: return
        val clampedStep = stepIndex.coerceIn(0, 5)
        val scale = (0.50f + clampedStep * 0.09f).coerceIn(0.50f, 0.95f)
        val amplitude = (140 + clampedStep * 20).coerceIn(140, 240)
        val fallbackDuration = (14L + clampedStep * 2L).coerceIn(14L, 24L)

        val effect = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                supportsPrimitives(vibrator, VibrationEffect.Composition.PRIMITIVE_LOW_TICK) -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, scale)
                    .compose()
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                supportsPrimitives(vibrator, VibrationEffect.Composition.PRIMITIVE_TICK) -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, scale)
                    .compose()
            }

            else -> createSafeOneShot(vibrator, fallbackDuration, amplitude)
        }
        vibrateEffect(vibrator, effect)
    }

    fun keyTick(context: Context, view: View? = null) {
        if (view != null) {
            val handled = runCatching {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }.getOrDefault(false)
            if (handled) return
        }
        val vibrator = resolveVibrator(context) ?: return
        vibrateEffect(vibrator, createSafeOneShot(vibrator, 10L, 95))
    }

    fun reject(context: Context) {
        val vibrator = resolveVibrator(context) ?: return
        val effect = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            supportsPrimitives(vibrator, VibrationEffect.Composition.PRIMITIVE_THUD)
        ) {
            VibrationEffect.startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f, 70)
                .compose()
        } else {
            createSafeWaveform(
                vibrator = vibrator,
                timings = longArrayOf(0L, 35L, 55L, 35L),
                amplitudes = intArrayOf(0, 210, 0, 210)
            )
        }
        vibrateEffect(vibrator, effect)
    }

    fun confirm(context: Context) {
        val vibrator = resolveVibrator(context) ?: return
        val effect = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                supportsPrimitives(
                    vibrator,
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    VibrationEffect.Composition.PRIMITIVE_THUD
                ) -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.85f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 35)
                    .compose()
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
                supportsPrimitives(
                    vibrator,
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                ) -> {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.85f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 35)
                    .compose()
            }

            else -> createSafeWaveform(
                vibrator = vibrator,
                timings = longArrayOf(0L, 25L, 45L, 55L),
                amplitudes = intArrayOf(0, 180, 0, 255)
            )
        }
        vibrateEffect(vibrator, effect)
    }

    private fun createSafeOneShot(
        vibrator: Vibrator,
        durationMs: Long,
        amplitude: Int
    ): VibrationEffect {
        val hasAmplitude = runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)
        val safeAmplitude = if (hasAmplitude) {
            amplitude.coerceIn(1, 255)
        } else {
            VibrationEffect.DEFAULT_AMPLITUDE
        }
        return VibrationEffect.createOneShot(durationMs.coerceAtLeast(1L), safeAmplitude)
    }

    private fun createSafeWaveform(
        vibrator: Vibrator,
        timings: LongArray,
        amplitudes: IntArray
    ): VibrationEffect {
        val hasAmplitude = runCatching { vibrator.hasAmplitudeControl() }.getOrDefault(false)
        return if (hasAmplitude) {
            VibrationEffect.createWaveform(timings, amplitudes, -1)
        } else {
            VibrationEffect.createWaveform(timings, -1)
        }
    }

    private fun resolveVibrator(context: Context): Vibrator? {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        return vibrator?.takeIf { runCatching { it.hasVibrator() }.getOrDefault(false) }
    }

    private fun supportsPrimitives(vibrator: Vibrator, vararg primitives: Int): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return false
        return runCatching { vibrator.areAllPrimitivesSupported(*primitives) }.getOrDefault(false)
    }

    private fun vibrateEffect(vibrator: Vibrator, effect: VibrationEffect) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_TOUCH)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect)
            }
        }
    }
}
