package dev.calarm.app.ui.ringing

import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.theme.CalarmHaptics
import dev.calarm.app.ui.theme.CalarmMotion
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.random.Random

@Composable
fun HoldToConfirmGate(
    holdDurationSeconds: Int,
    actionLabel: String,
    accentColor: Color,
    onAccentColor: Color,
    onGestureEngagedChanged: (Boolean) -> Unit,
    onGatePassed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val semanticColors = LocalCalarmColors.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val currentOnGatePassed by rememberUpdatedState(onGatePassed)
    val currentOnGestureEngaged by rememberUpdatedState(onGestureEngagedChanged)
    val fastSpatialFloat = calarmFastSpatialSpec<Float>()
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)

    val durationSec = holdDurationSeconds.coerceIn(2, 10)
    val durationMs = durationSec * 1000L
    val progressAnim = remember { Animatable(0f) }

    var isHolding by remember { mutableStateOf(false) }
    var remainingTenths by remember(durationSec) { mutableIntStateOf(durationSec * 10) }
    var showEarlyHint by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var showAccessibleConfirm by remember { mutableStateOf(false) }
    var activeHoldJob by remember { mutableStateOf<Job?>(null) }

    val pressScaleState = animateFloatAsState(
        targetValue = if (isHolding && !reducedMotion) 0.985f else 1f,
        animationSpec = fastSpatialFloat,
        label = "holdGatePressScale"
    )

    DisposableEffect(Unit) {
        onDispose {
            activeHoldJob?.cancel()
            currentOnGestureEngaged(false)
        }
    }

    val statusText = when {
        completed -> "Confirmed"
        isHolding -> {
            val secText = "%.1fs".format((remainingTenths / 10f).coerceAtLeast(0.1f))
            if (remainingTenths <= 8) "Almost there… $secText" else "Keep holding… $secText"
        }
        showEarlyHint -> "Hold continuously for ${durationSec}s"
        else -> "Hold ${durationSec}s · $actionLabel"
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .graphicsLayer {
                    val s = pressScaleState.value
                    scaleX = s
                    scaleY = s
                }
                .semantics {
                    contentDescription = "Hold for $durationSec seconds to confirm $actionLabel"
                    customActions = listOf(
                        CustomAccessibilityAction("Confirm $actionLabel") {
                            showAccessibleConfirm = true
                            true
                        }
                    )
                }
                .pointerInput(durationMs, reducedMotion) {
                    val slopPadPx = 28.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (completed) return@awaitEachGesture
                        down.consume()

                        activeHoldJob?.cancel()
                        isHolding = true
                        showEarlyHint = false
                        remainingTenths = durationSec * 10
                        currentOnGestureEngaged(true)

                        val totalTickSteps = max(2, (durationMs / 500L).toInt())
                        val holdJob = scope.launch {
                            progressAnim.snapTo(0f)
                            val startUptimeMs = SystemClock.uptimeMillis()
                            var lastDuckRefreshMs = startUptimeMs
                            var nextStepIndex = 0
                            while (isActive) {
                                withFrameNanos { }
                                val nowMs = SystemClock.uptimeMillis()
                                val elapsed = (nowMs - startUptimeMs).coerceAtLeast(0L)
                                val frac = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                                progressAnim.snapTo(frac)
                                val leftMs = (durationMs - elapsed).coerceAtLeast(0L)
                                remainingTenths = ((leftMs + 99L) / 100L).toInt()
                                if (nowMs - lastDuckRefreshMs >= 2_500L && elapsed < durationMs) {
                                    currentOnGestureEngaged(true)
                                    lastDuckRefreshMs = nowMs
                                }
                                val stepThreshold = (nextStepIndex + 1) * 500L
                                if (elapsed >= stepThreshold && nextStepIndex < totalTickSteps) {
                                    CalarmHaptics.tickRamp(context, nextStepIndex, totalTickSteps)
                                    nextStepIndex++
                                }
                                if (elapsed >= durationMs) {
                                    progressAnim.snapTo(1f)
                                    completed = true
                                    isHolding = false
                                    currentOnGestureEngaged(false)
                                    CalarmHaptics.confirm(context)
                                    currentOnGatePassed()
                                    break
                                }
                            }
                        }
                        activeHoldJob = holdJob

                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val pos = change.position
                            val insideBounds = pos.x >= -slopPadPx &&
                                pos.x <= size.width + slopPadPx &&
                                pos.y >= -slopPadPx &&
                                pos.y <= size.height + slopPadPx
                            if (!insideBounds) break
                            change.consume()
                        }

                        if (!completed) {
                            holdJob.cancel()
                            activeHoldJob = null
                            isHolding = false
                            remainingTenths = durationSec * 10
                            currentOnGestureEngaged(false)
                            showEarlyHint = true
                            CalarmHaptics.reject(context)
                            scope.launch {
                                if (reducedMotion) {
                                    progressAnim.snapTo(0f)
                                } else {
                                    progressAnim.animateTo(0f, fastSpatialFloat)
                                }
                            }
                        }
                    }
                },
            shape = RoundedCornerShape(36.dp),
            tintAlpha = 0.72f,
            accentRimColor = if (showEarlyHint) semanticColors.statusWarning else accentColor
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val frac = progressAnim.value.coerceIn(0f, 1f)
                        if (frac > 0.001f) {
                            val fillWidth = size.width * frac
                            val fillLeft = if (isRtl) size.width - fillWidth else 0f
                            val corner = CornerRadius(size.height / 2f, size.height / 2f)
                            drawRoundRect(
                                color = accentColor.copy(alpha = 0.94f),
                                topLeft = Offset(fillLeft, 0f),
                                size = Size(fillWidth, size.height),
                                cornerRadius = corner
                            )
                            val glowStroke = (4.dp.toPx() * (1f - frac * 0.45f)).coerceAtLeast(2.dp.toPx())
                            drawRoundRect(
                                color = accentColor.copy(alpha = (0.24f + 0.62f * frac).coerceAtMost(0.92f)),
                                topLeft = Offset(glowStroke / 2f, glowStroke / 2f),
                                size = Size(size.width - glowStroke, size.height - glowStroke),
                                cornerRadius = corner,
                                style = Stroke(width = glowStroke)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val frac = progressAnim.value.coerceIn(0f, 1f)
                            if (frac < 0.999f) {
                                val left = if (isRtl) 0f else size.width * frac
                                val right = if (isRtl) size.width * (1f - frac) else size.width
                                clipRect(left = left, top = 0f, right = right, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    HoldGateLabelRow(
                        statusText = statusText,
                        iconTint = adaptedAccent,
                        textColor = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val frac = progressAnim.value.coerceIn(0f, 1f)
                            if (frac > 0.001f) {
                                val left = if (isRtl) size.width * (1f - frac) else 0f
                                val right = if (isRtl) size.width else size.width * frac
                                clipRect(left = left, top = 0f, right = right, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    HoldGateLabelRow(
                        statusText = statusText,
                        iconTint = onAccentColor,
                        textColor = onAccentColor
                    )
                }
            }
        }
    }

    if (showAccessibleConfirm) {
        AlertDialog(
            onDismissRequest = { showAccessibleConfirm = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Confirm $actionLabel?") },
            text = { Text("Accessible confirmation stops the alert and clears anti-ignore re-triggers.") },
            confirmButton = {
                Button(
                    onClick = {
                        showAccessibleConfirm = false
                        completed = true
                        CalarmHaptics.confirm(context)
                        onGatePassed()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentColor
                    )
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibleConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HoldGateLabelRow(
    statusText: String,
    iconTint: Color,
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(horizontal = 20.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.TouchApp,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = textColor
        )
    }
}

@Composable
fun DragToUnlockGate(
    label: String,
    releaseLabel: String,
    accentColor: Color,
    onAccentColor: Color,
    onGestureEngagedChanged: (Boolean) -> Unit,
    onGatePassed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val dragSign = if (isRtl) -1f else 1f
    val scope = rememberCoroutineScope()

    val currentOnGatePassed by rememberUpdatedState(onGatePassed)
    val currentOnGestureEngaged by rememberUpdatedState(onGestureEngagedChanged)
    val fastSpatialFloat = calarmFastSpatialSpec<Float>()

    val thumbSizeDp = 60.dp
    val padDp = 6.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val padPx = with(density) { padDp.toPx() }
    val forgivenessPx = with(density) { 24.dp.toPx() }

    val trackWidthState = remember { mutableFloatStateOf(1f) }
    val offsetPxState = remember { mutableFloatStateOf(0f) }
    var lastMilestone by remember { mutableIntStateOf(0) }
    var thresholdArmed by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var reboundJob by remember { mutableStateOf<Job?>(null) }

    val thumbScaleState = animateFloatAsState(
        targetValue = if (thresholdArmed && !reducedMotion) 1.08f else 1f,
        animationSpec = fastSpatialFloat,
        label = "dragThumbScale"
    )

    val chevronPhaseState = if (reducedMotion) {
        null
    } else {
        val transition = rememberInfiniteTransition(label = "dragTrackChevrons")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "chevronSweep"
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            reboundJob?.cancel()
            currentOnGestureEngaged(false)
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .onSizeChanged { trackWidthState.floatValue = it.width.toFloat().coerceAtLeast(1f) }
            .semantics {
                contentDescription = label
                customActions = listOf(
                    CustomAccessibilityAction(label) {
                        if (!completed) {
                            completed = true
                            CalarmHaptics.confirm(context)
                            onGatePassed()
                        }
                        true
                    }
                )
            },
        shape = RoundedCornerShape(36.dp),
        tintAlpha = 0.72f,
        accentRimColor = accentColor
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val maxDrag = (size.width - thumbSizePx - padPx * 2f).coerceAtLeast(1f)
                    val curOffset = offsetPxState.floatValue.coerceIn(0f, maxDrag)
                    val dragFraction = (curOffset / maxDrag).coerceIn(0f, 1f)
                    val progressWidth = (curOffset + thumbSizePx + padPx).coerceIn(0f, size.width)
                    if (dragFraction > 0.02f) {
                        drawRoundRect(
                            color = accentColor.copy(alpha = 0.14f + dragFraction * 0.24f),
                            topLeft = if (isRtl) Offset(size.width - progressWidth, 0f) else Offset.Zero,
                            size = Size(progressWidth, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
                .pointerInput(isRtl, reducedMotion) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (completed) return@awaitEachGesture

                        val maxDrag = (size.width.toFloat() - thumbSizePx - padPx * 2f).coerceAtLeast(1f)
                        val liveOffset = offsetPxState.floatValue.coerceIn(0f, maxDrag)
                        val thumbLeft = if (isRtl) {
                            size.width.toFloat() - padPx - thumbSizePx - liveOffset
                        } else {
                            padPx + liveOffset
                        }
                        val hitMin = (thumbLeft - forgivenessPx).coerceAtLeast(0f)
                        val hitMax = (thumbLeft + thumbSizePx + forgivenessPx).coerceAtMost(size.width.toFloat())
                        if (down.position.x !in hitMin..hitMax) return@awaitEachGesture

                        reboundJob?.cancel()
                        reboundJob = null
                        down.consume()
                        currentOnGestureEngaged(true)

                        var currentOffset = offsetPxState.floatValue.coerceIn(0f, maxDrag)
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val deltaX = change.positionChange().x * dragSign
                            if (deltaX != 0f) {
                                change.consume()
                                currentOffset = (currentOffset + deltaX).coerceIn(0f, maxDrag)
                                offsetPxState.floatValue = currentOffset
                                val frac = (currentOffset / maxDrag).coerceIn(0f, 1f)
                                val milestone = when {
                                    frac >= 0.85f -> 4
                                    frac >= 0.75f -> 3
                                    frac >= 0.50f -> 2
                                    frac >= 0.25f -> 1
                                    else -> 0
                                }
                                if (milestone > lastMilestone) {
                                    if (milestone == 4) {
                                        CalarmHaptics.dragDetent(context)
                                    } else {
                                        CalarmHaptics.dragTick(context, frac)
                                    }
                                }
                                lastMilestone = milestone
                                thresholdArmed = frac >= 0.85f
                            }
                        }

                        currentOnGestureEngaged(false)
                        if (currentOffset >= maxDrag * 0.85f) {
                            completed = true
                            thresholdArmed = true
                            offsetPxState.floatValue = maxDrag
                            CalarmHaptics.confirm(context)
                            currentOnGatePassed()
                        } else {
                            CalarmHaptics.reject(context)
                            lastMilestone = 0
                            thresholdArmed = false
                            val releaseOffset = currentOffset
                            if (reducedMotion) {
                                offsetPxState.floatValue = 0f
                            } else {
                                reboundJob = scope.launch {
                                    val springAnim = Animatable(releaseOffset)
                                    springAnim.animateTo(
                                        targetValue = 0f,
                                        animationSpec = CalarmMotion.DetentSpringBack
                                    ) {
                                        offsetPxState.floatValue = value
                                    }
                                }
                            }
                        }
                    }
                }
                .padding(padDp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .graphicsLayer {
                        val maxDrag = (trackWidthState.floatValue - thumbSizePx - padPx * 2f).coerceAtLeast(1f)
                        val dragFraction = (offsetPxState.floatValue / maxDrag).coerceIn(0f, 1f)
                        alpha = (1f - dragFraction * 1.4f).coerceIn(0f, 1f)
                    },
                horizontalArrangement = Arrangement.spacedBy((-8).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (idx in 0..2) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = dragSign
                                alpha = if (chevronPhaseState == null) {
                                    0.26f
                                } else {
                                    val peakPos = idx * 0.28f + 0.18f
                                    val dist = abs(chevronPhaseState.value - peakPos)
                                    (0.55f - dist * 1.35f).coerceIn(0.14f, 0.55f)
                                }
                            }
                    )
                }
            }

            Text(
                text = if (thresholdArmed) releaseLabel else label,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 48.dp),
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationX = offsetPxState.floatValue * dragSign
                        val s = thumbScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = onAccentColor,
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer { scaleX = dragSign }
                )
            }
        }
    }
}

@Composable
fun QuickMathKeypadGate(
    problemCount: Int,
    accentColor: Color,
    onAccentColor: Color,
    onGestureEngagedChanged: (Boolean) -> Unit,
    onGatePassed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()

    val currentOnGatePassed by rememberUpdatedState(onGatePassed)
    val currentOnGestureEngaged by rememberUpdatedState(onGestureEngagedChanged)
    val fastSpatialFloat = calarmFastSpatialSpec<Float>()

    val totalProblems = problemCount.coerceIn(1, 3)
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var operandA by rememberSaveable { mutableIntStateOf(Random.nextInt(12, 39)) }
    var operandB by rememberSaveable { mutableIntStateOf(Random.nextInt(7, 29)) }
    var inputDigits by rememberSaveable { mutableStateOf("") }
    var wrongAttempt by remember { mutableStateOf(false) }
    var inputLocked by remember { mutableStateOf(false) }
    var lastTapEpochMs by remember { mutableLongStateOf(0L) }
    val shakeAnim = remember { Animatable(0f) }

    val answer = operandA + operandB
    val answerStr = answer.toString()

    val activeBorderAlphaState: State<Float>? = if (reducedMotion) {
        null
    } else {
        val pulseTransition = rememberInfiniteTransition(label = "mathSlotPulse")
        pulseTransition.animateFloat(
            initialValue = 0.42f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "mathSlotBorderAlpha"
        )
    }

    DisposableEffect(Unit) {
        onDispose { currentOnGestureEngaged(false) }
    }

    LaunchedEffect(lastTapEpochMs) {
        if (lastTapEpochMs > 0L) {
            delay(2_500L)
            currentOnGestureEngaged(false)
        }
    }

    fun handleDigit(digit: String) {
        if (inputLocked || inputDigits.length >= 4) return
        CalarmHaptics.keyTick(context, view)
        currentOnGestureEngaged(true)
        lastTapEpochMs = System.currentTimeMillis()
        wrongAttempt = false

        val next = inputDigits + digit
        inputDigits = next
        if (next.length >= answerStr.length) {
            if (next.toIntOrNull() == answer) {
                inputLocked = true
                scope.launch {
                    delay(120L)
                    if (currentIndex + 1 < totalProblems) {
                        CalarmHaptics.patternNodeTick(context, currentIndex)
                        currentIndex++
                        operandA = Random.nextInt(12, 44)
                        operandB = Random.nextInt(8, 34)
                        inputDigits = ""
                    } else {
                        currentOnGestureEngaged(false)
                        CalarmHaptics.confirm(context)
                        currentOnGatePassed()
                    }
                    inputLocked = false
                }
            } else {
                inputLocked = true
                wrongAttempt = true
                CalarmHaptics.reject(context)
                scope.launch {
                    if (!reducedMotion) {
                        shakeAnim.snapTo(0f)
                        shakeAnim.animateTo(0f, CalarmMotion.ErrorShakeSpec)
                    } else {
                        delay(260L)
                    }
                    inputDigits = ""
                    inputLocked = false
                }
            }
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeAnim.value * density },
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.78f,
        accentRimColor = if (wrongAttempt) semanticColors.statusDanger else accentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (totalProblems > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (dotIdx in 0 until totalProblems) {
                            val dotScaleState = animateFloatAsState(
                                targetValue = if (dotIdx == currentIndex) 1f else 0.42f,
                                animationSpec = fastSpatialFloat,
                                label = "mathProgressDot$dotIdx"
                            )
                            val dotColor = when {
                                dotIdx < currentIndex -> semanticColors.statusSuccess
                                dotIdx == currentIndex -> accentColor
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                            }
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .height(8.dp)
                                    .graphicsLayer { scaleX = dotScaleState.value }
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                    Text(
                        text = "${currentIndex + 1} of $totalProblems",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$operandA + $operandB =",
                    style = MaterialTheme.typography.headlineMediumEmphasized.copy(fontSize = 28.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (idx in answerStr.indices) {
                        val ch = inputDigits.getOrNull(idx)?.toString() ?: ""
                        val isActiveSlot = idx == inputDigits.length && !wrongAttempt
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (wrongAttempt) semanticColors.statusDangerContainer
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                )
                                .drawBehind {
                                    val strokeWidthPx = if (isActiveSlot || wrongAttempt) 2.dp.toPx() else 1.25.dp.toPx()
                                    val strokeColor = when {
                                        wrongAttempt -> semanticColors.statusDanger
                                        isActiveSlot -> accentColor.copy(alpha = activeBorderAlphaState?.value ?: 1f)
                                        else -> semanticColors.hairlineBorder
                                    }
                                    val cornerPx = 14.dp.toPx()
                                    val inset = strokeWidthPx / 2f
                                    drawRoundRect(
                                        color = strokeColor,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - strokeWidthPx, size.height - strokeWidthPx),
                                        cornerRadius = CornerRadius(cornerPx, cornerPx),
                                        style = Stroke(width = strokeWidthPx)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch,
                                style = MaterialTheme.typography.headlineMediumEmphasized,
                                color = if (wrongAttempt) {
                                    semanticColors.onStatusDangerContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            if (wrongAttempt) {
                Text(
                    text = "Incorrect — try again",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = semanticColors.statusDanger
                )
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "DEL")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { rowKeys ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowKeys.forEach { key ->
                            MathKeypadKey(
                                key = key,
                                reducedMotion = reducedMotion,
                                pressScaleSpec = fastSpatialFloat,
                                onClick = {
                                    if (inputLocked) return@MathKeypadKey
                                    when (key) {
                                        "CLR" -> {
                                            CalarmHaptics.keyTick(context, view)
                                            inputDigits = ""
                                            wrongAttempt = false
                                        }
                                        "DEL" -> {
                                            CalarmHaptics.keyTick(context, view)
                                            if (inputDigits.isNotEmpty()) {
                                                inputDigits = inputDigits.dropLast(1)
                                            }
                                            wrongAttempt = false
                                        }
                                        else -> handleDigit(key)
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MathKeypadKey(
    key: String,
    reducedMotion: Boolean,
    pressScaleSpec: FiniteAnimationSpec<Float>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.94f else 1f,
        animationSpec = pressScaleSpec,
        label = "keypadKeyScale_$key"
    )
    val isSpecial = key == "CLR" || key == "DEL"

    Box(
        modifier = modifier
            .height(52.dp)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    isPressed -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f)
                    isSpecial -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                }
            )
            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(16.dp))
            .semantics {
                role = Role.Button
                if (key == "CLR") {
                    contentDescription = "Clear"
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (key == "DEL") {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        } else {
            Text(
                text = key,
                style = if (isSpecial) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.titleLargeEmphasized
                },
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun PatternTraceGate(
    nodeCount: Int,
    accentColor: Color,
    onAccentColor: Color,
    onGestureEngagedChanged: (Boolean) -> Unit,
    onGatePassed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()

    val currentOnGatePassed by rememberUpdatedState(onGatePassed)
    val currentOnGestureEngaged by rememberUpdatedState(onGestureEngagedChanged)
    val fastSpatialFloat = calarmFastSpatialSpec<Float>()

    val count = nodeCount.coerceIn(4, 6)
    val targetSequenceCsv = rememberSaveable(count) {
        generatePatternSequence(count).joinToString(",")
    }
    val targetSequence = remember(targetSequenceCsv) {
        targetSequenceCsv.split(",").mapNotNull { it.toIntOrNull() }
    }

    var tracedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var activePointerOffset by remember { mutableStateOf<Offset?>(null) }
    var wrongOrder by remember { mutableStateOf(false) }
    var gridSizePx by remember { mutableFloatStateOf(1f) }
    val shakeAnim = remember { Animatable(0f) }

    val nodeScaleStates: List<State<Float>> = List(9) { idx ->
        animateFloatAsState(
            targetValue = if (idx in tracedNodes && !reducedMotion) 1.14f else 1f,
            animationSpec = fastSpatialFloat,
            label = "patternNodePop$idx"
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            activePointerOffset = null
            currentOnGestureEngaged(false)
        }
    }

    fun handleNodeSelection(nodeIdx: Int) {
        if (nodeIdx in tracedNodes) return
        val expectedNode = targetSequence.getOrNull(tracedNodes.size) ?: return
        if (nodeIdx == expectedNode) {
            wrongOrder = false
            val updated = tracedNodes + nodeIdx
            tracedNodes = updated
            if (updated.size == targetSequence.size) {
                activePointerOffset = null
                currentOnGestureEngaged(false)
                CalarmHaptics.confirm(context)
                currentOnGatePassed()
            } else {
                CalarmHaptics.patternNodeTick(context, updated.size - 1)
            }
        } else {
            wrongOrder = true
            tracedNodes = emptyList()
            CalarmHaptics.reject(context)
            scope.launch {
                if (!reducedMotion) {
                    shakeAnim.snapTo(0f)
                    shakeAnim.animateTo(0f, CalarmMotion.ErrorShakeSpec)
                }
            }
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeAnim.value * density }
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Step through pattern confirmation") {
                        val nextExpected = targetSequence.getOrNull(tracedNodes.size)
                        if (nextExpected != null) {
                            handleNodeSelection(nextExpected)
                        }
                        true
                    }
                )
            },
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.78f,
        accentRimColor = if (wrongOrder) semanticColors.statusDanger else accentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (wrongOrder) {
                    "Follow numbers 1 to ${targetSequence.size} in order"
                } else {
                    "Trace or tap 1 → ${targetSequence.size} (${tracedNodes.size}/${targetSequence.size})"
                },
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = if (wrongOrder) semanticColors.statusDanger else MaterialTheme.colorScheme.onSurface
            )

            Box(
                modifier = Modifier
                    .size(204.dp)
                    .onSizeChanged { gridSizePx = it.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(targetSequence) {
                        awaitEachGesture {
                            var lastVisitedNode: Int? = null
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            currentOnGestureEngaged(true)
                            activePointerOffset = down.position

                            val initialHit = hitTestPatternNode(down.position, gridSizePx)
                            lastVisitedNode = initialHit
                            if (initialHit != null) {
                                handleNodeSelection(initialHit)
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    break
                                }
                                change.consume()
                                activePointerOffset = change.position
                                val hit = hitTestPatternNode(change.position, gridSizePx)
                                if (hit != lastVisitedNode) {
                                    lastVisitedNode = hit
                                    if (hit != null) {
                                        handleNodeSelection(hit)
                                    }
                                }
                            }
                            activePointerOffset = null
                            currentOnGestureEngaged(false)
                        }
                    }
            ) {
                val inactiveNodeColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                val ghostStrokeColor = accentColor.copy(alpha = 0.28f)
                val activeStrokeColor = accentColor

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = size.width / 3f
                    fun centerOf(idx: Int): Offset {
                        val row = idx / 3
                        val col = idx % 3
                        return Offset(col * cell + cell / 2f, row * cell + cell / 2f)
                    }

                    for (i in 0 until targetSequence.lastIndex) {
                        drawLine(
                            color = ghostStrokeColor,
                            start = centerOf(targetSequence[i]),
                            end = centerOf(targetSequence[i + 1]),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    for (i in 0 until tracedNodes.lastIndex) {
                        drawLine(
                            color = activeStrokeColor,
                            start = centerOf(tracedNodes[i]),
                            end = centerOf(tracedNodes[i + 1]),
                            strokeWidth = 8.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    val livePointer = activePointerOffset
                    val lastTraced = tracedNodes.lastOrNull()
                    if (livePointer != null && lastTraced != null) {
                        val clampedPointer = Offset(
                            x = livePointer.x.coerceIn(0f, size.width),
                            y = livePointer.y.coerceIn(0f, size.height)
                        )
                        drawLine(
                            color = activeStrokeColor.copy(alpha = 0.72f),
                            start = centerOf(lastTraced),
                            end = clampedPointer,
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                        drawCircle(
                            color = activeStrokeColor.copy(alpha = 0.34f),
                            radius = 12.dp.toPx(),
                            center = clampedPointer
                        )
                    }

                    for (idx in 0..8) {
                        val center = centerOf(idx)
                        val isTarget = idx in targetSequence
                        val isTraced = idx in tracedNodes
                        val scale = nodeScaleStates[idx].value
                        val baseRadius = if (isTarget) 22.dp.toPx() else 9.dp.toPx()
                        val radius = baseRadius * scale
                        drawCircle(
                            color = when {
                                isTraced -> activeStrokeColor
                                isTarget -> accentColor.copy(alpha = 0.20f)
                                else -> inactiveNodeColor
                            },
                            radius = radius,
                            center = center
                        )
                        if (isTarget) {
                            drawCircle(
                                color = if (isTraced) activeStrokeColor else accentColor,
                                radius = radius,
                                center = center,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    for (row in 0..2) {
                        Row(modifier = Modifier.weight(1f)) {
                            for (col in 0..2) {
                                val idx = row * 3 + col
                                val orderPos = targetSequence.indexOf(idx)
                                val isTraced = idx in tracedNodes
                                val scaleState = nodeScaleStates[idx]
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (orderPos >= 0) {
                                        Text(
                                            text = (orderPos + 1).toString(),
                                            style = MaterialTheme.typography.titleMediumEmphasized,
                                            color = if (isTraced) onAccentColor else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.graphicsLayer {
                                                val s = scaleState.value
                                                scaleX = s
                                                scaleY = s
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypingConfirmGate(
    targetPhrase: String,
    accentColor: Color,
    onAccentColor: Color,
    onGestureEngagedChanged: (Boolean) -> Unit,
    onGatePassed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val fastSpatialFloat = calarmFastSpatialSpec<Float>()
    val normalizedTarget = rememberSaveable(targetPhrase) {
        targetPhrase.trim().uppercase().ifBlank { "ON IT" }
    }

    var typedText by rememberSaveable(normalizedTarget) { mutableStateOf("") }
    var pasteBlockedHint by remember { mutableStateOf(false) }
    var mismatchHint by remember { mutableStateOf(false) }
    val shakeAnim = remember { Animatable(0f) }

    fun triggerRejectShake() {
        CalarmHaptics.reject(context)
        if (!reducedMotion) {
            scope.launch {
                shakeAnim.snapTo(0f)
                shakeAnim.animateTo(0f, CalarmMotion.ErrorShakeSpec)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { onGestureEngagedChanged(false) }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationX = shakeAnim.value * density },
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.78f,
        accentRimColor = if (pasteBlockedHint || mismatchHint) semanticColors.statusDanger else accentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Type to confirm",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                normalizedTarget.forEachIndexed { idx, expectedChar ->
                    if (expectedChar == ' ') {
                        Spacer(Modifier.width(10.dp))
                    } else {
                        val actualChar = typedText.getOrNull(idx)
                        val isMatched = actualChar != null && actualChar.equals(expectedChar, ignoreCase = true)
                        val isMismatched = actualChar != null && !isMatched
                        val isCurrent = idx == typedText.length

                        val tileScaleState = animateFloatAsState(
                            targetValue = if (isMatched && !reducedMotion) 1.07f else 1f,
                            animationSpec = fastSpatialFloat,
                            label = "typeSlotScale$idx"
                        )
                        val tileBg = when {
                            isMatched -> semanticColors.statusSuccessContainer
                            isMismatched -> semanticColors.statusDangerContainer
                            isCurrent -> accentColor.copy(alpha = 0.14f)
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                        }
                        val tileBorder = when {
                            isMatched -> semanticColors.statusSuccess
                            isMismatched -> semanticColors.statusDanger
                            isCurrent -> accentColor
                            else -> semanticColors.hairlineBorder
                        }
                        val tileInk = when {
                            isMatched -> semanticColors.onStatusSuccessContainer
                            isMismatched -> semanticColors.onStatusDangerContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 44.dp)
                                .graphicsLayer {
                                    val s = tileScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(tileBg)
                                .border(
                                    width = if (isMatched || isMismatched || isCurrent) 1.5.dp else 1.dp,
                                    color = tileBorder,
                                    shape = RoundedCornerShape(12.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (actualChar ?: expectedChar).toString(),
                                style = MaterialTheme.typography.titleLargeEmphasized,
                                color = tileInk
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = typedText,
                onValueChange = { incoming ->
                    val cleaned = incoming.uppercase().take(normalizedTarget.length + 2)
                    if (cleaned.length > typedText.length + 1) {
                        pasteBlockedHint = true
                        mismatchHint = false
                        triggerRejectShake()
                        return@OutlinedTextField
                    }
                    pasteBlockedHint = false
                    mismatchHint = false
                    onGestureEngagedChanged(true)
                    typedText = cleaned
                    if (cleaned.trim() == normalizedTarget) {
                        onGestureEngagedChanged(false)
                        CalarmHaptics.confirm(context)
                        onGatePassed()
                    }
                },
                singleLine = true,
                isError = pasteBlockedHint || mismatchHint,
                placeholder = { Text("Type \"$normalizedTarget\"") },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    autoCorrectEnabled = false,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (typedText.trim().equals(normalizedTarget, ignoreCase = true)) {
                            onGestureEngagedChanged(false)
                            CalarmHaptics.confirm(context)
                            onGatePassed()
                        } else {
                            mismatchHint = true
                            triggerRejectShake()
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (pasteBlockedHint) {
                Text(
                    text = "Type each character manually — paste is disabled.",
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = semanticColors.statusDanger
                )
            } else if (mismatchHint) {
                Text(
                    text = "Phrase does not match \"$normalizedTarget\".",
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = semanticColors.statusDanger
                )
            }
        }
    }
}

private fun generatePatternSequence(count: Int): List<Int> {
    val visited = mutableListOf(Random.nextInt(0, 9))
    while (visited.size < count) {
        val current = visited.last()
        val row = current / 3
        val col = current % 3
        val neighbors = buildList {
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = row + dr
                    val nc = col + dc
                    if (nr in 0..2 && nc in 0..2) {
                        val candidate = nr * 3 + nc
                        if (candidate !in visited) add(candidate)
                    }
                }
            }
        }
        val next = if (neighbors.isNotEmpty()) {
            neighbors.random()
        } else {
            (0..8).first { it !in visited }
        }
        visited += next
    }
    return visited
}

private fun hitTestPatternNode(position: Offset, gridSizePx: Float): Int? {
    val cell = gridSizePx / 3f
    val hitRadius = cell * 0.42f
    for (idx in 0..8) {
        val row = idx / 3
        val col = idx % 3
        val cx = col * cell + cell / 2f
        val cy = row * cell + cell / 2f
        if (hypot(position.x - cx, position.y - cy) <= hitRadius) {
            return idx
        }
    }
    return null
}
