package dev.calarm.app.ui.ringing

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.theme.CalarmHaptics
import dev.calarm.app.ui.theme.CalarmMotion
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
    val reducedMotion = LocalReducedMotion.current
    val semanticColors = LocalCalarmColors.current
    val scope = rememberCoroutineScope()

    val currentOnGatePassed by rememberUpdatedState(onGatePassed)
    val currentOnGestureEngaged by rememberUpdatedState(onGestureEngagedChanged)

    val durationSec = holdDurationSeconds.coerceIn(2, 10)
    val durationMs = durationSec * 1000
    val progressAnim = remember { Animatable(0f) }
    val filledPastCenter by remember { derivedStateOf { progressAnim.value >= 0.48f } }

    var isHolding by remember { mutableStateOf(false) }
    var remainingTenths by remember(durationSec) { mutableIntStateOf(durationSec * 10) }
    var showEarlyHint by remember { mutableStateOf(false) }
    var completed by remember { mutableStateOf(false) }
    var showAccessibleConfirm by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { currentOnGestureEngaged(false) }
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
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (completed) return@awaitEachGesture

                        isHolding = true
                        showEarlyHint = false
                        remainingTenths = durationSec * 10
                        currentOnGestureEngaged(true)

                        val totalTickSteps = max(2, durationMs / 500)
                        val fillJob = scope.launch {
                            progressAnim.snapTo(0f)
                            progressAnim.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
                            )
                        }
                        val tickerJob = scope.launch {
                            val startMs = System.currentTimeMillis()
                            var lastDuckRefreshMs = startMs
                            var nextStepIndex = 0
                            while (true) {
                                val nowMs = System.currentTimeMillis()
                                val elapsed = (nowMs - startMs).toInt()
                                val leftMs = (durationMs - elapsed).coerceAtLeast(0)
                                remainingTenths = (leftMs + 99) / 100
                                if (nowMs - lastDuckRefreshMs >= 2_500L && elapsed < durationMs) {
                                    currentOnGestureEngaged(true)
                                    lastDuckRefreshMs = nowMs
                                }
                                val stepThreshold = (nextStepIndex + 1) * 500
                                if (elapsed >= stepThreshold && nextStepIndex < totalTickSteps) {
                                    CalarmHaptics.tickRamp(context, nextStepIndex, totalTickSteps)
                                    nextStepIndex++
                                }
                                if (elapsed >= durationMs) {
                                    completed = true
                                    isHolding = false
                                    currentOnGestureEngaged(false)
                                    CalarmHaptics.confirm(context)
                                    currentOnGatePassed()
                                    break
                                }
                                delay(50L)
                            }
                        }

                        var cancelledByScope = false
                        try {
                            waitForUpOrCancellation()
                        } catch (e: CancellationException) {
                            cancelledByScope = true
                            throw e
                        } finally {
                            if (!completed) {
                                fillJob.cancel()
                                tickerJob.cancel()
                                isHolding = false
                                remainingTenths = durationSec * 10
                                currentOnGestureEngaged(false)
                                if (!cancelledByScope) {
                                    showEarlyHint = true
                                    CalarmHaptics.reject(context)
                                    scope.launch {
                                        if (reducedMotion) {
                                            progressAnim.snapTo(0f)
                                        } else {
                                            progressAnim.animateTo(0f, CalarmMotion.DetentSpringBack)
                                        }
                                    }
                                } else {
                                    scope.launch { progressAnim.snapTo(0f) }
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
                        if (frac > 0f) {
                            drawRoundRect(
                                color = accentColor.copy(alpha = 0.88f),
                                topLeft = Offset.Zero,
                                size = Size(size.width * frac, size.height),
                                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (filledPastCenter) onAccentColor else accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (filledPastCenter) onAccentColor else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }

    if (showAccessibleConfirm) {
        AlertDialog(
            onDismissRequest = { showAccessibleConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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

    val thumbSizeDp = 60.dp
    val padDp = 6.dp
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val padPx = with(density) { padDp.toPx() }

    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val maxDragPx = (trackWidthPx - thumbSizePx - padPx * 2f).coerceAtLeast(1f)

    var rawOffsetPx by remember { mutableFloatStateOf(0f) }
    val animOffsetPx = remember { Animatable(0f) }
    var lastMilestone by remember { mutableIntStateOf(0) }
    var thresholdArmed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { currentOnGestureEngaged(false) }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .semantics {
                contentDescription = label
                customActions = listOf(
                    CustomAccessibilityAction(label) {
                        CalarmHaptics.confirm(context)
                        onGatePassed()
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
                    val progressWidth = (animOffsetPx.value + thumbSizePx + padPx).coerceIn(0f, size.width)
                    val fraction = (animOffsetPx.value / maxDragPx).coerceIn(0f, 1f)
                    if (fraction > 0.02f) {
                        drawRoundRect(
                            color = accentColor.copy(alpha = 0.14f + fraction * 0.22f),
                            topLeft = if (isRtl) Offset(size.width - progressWidth, 0f) else Offset.Zero,
                            size = Size(progressWidth, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
                .padding(padDp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = if (thresholdArmed) releaseLabel else label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 44.dp),
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = animOffsetPx.value * dragSign }
                    .size(thumbSizeDp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        onDragStarted = {
                            currentOnGestureEngaged(true)
                        },
                        state = rememberDraggableState { delta ->
                            rawOffsetPx = (rawOffsetPx + delta * dragSign).coerceIn(0f, maxDragPx)
                            scope.launch { animOffsetPx.snapTo(rawOffsetPx) }
                            val frac = (rawOffsetPx / maxDragPx).coerceIn(0f, 1f)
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
                        },
                        onDragStopped = {
                            currentOnGestureEngaged(false)
                            if (rawOffsetPx >= maxDragPx * 0.85f) {
                                CalarmHaptics.confirm(context)
                                currentOnGatePassed()
                            } else {
                                CalarmHaptics.reject(context)
                                rawOffsetPx = 0f
                                lastMilestone = 0
                                thresholdArmed = false
                                scope.launch {
                                    if (reducedMotion) {
                                        animOffsetPx.snapTo(0f)
                                    } else {
                                        animOffsetPx.animateTo(0f, CalarmMotion.DetentSpringBack)
                                    }
                                }
                            }
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = label,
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
                    try {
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
                    } finally {
                        inputLocked = false
                    }
                }
            } else {
                inputLocked = true
                wrongAttempt = true
                CalarmHaptics.reject(context)
                scope.launch {
                    try {
                        if (!reducedMotion) {
                            shakeAnim.snapTo(0f)
                            shakeAnim.animateTo(0f, CalarmMotion.ErrorShakeSpec)
                        } else {
                            delay(260L)
                        }
                        inputDigits = ""
                    } finally {
                        inputLocked = false
                    }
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
                Text(
                    text = "Problem ${currentIndex + 1} of $totalProblems",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "$operandA + $operandB =",
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (idx in answerStr.indices) {
                        val ch = inputDigits.getOrNull(idx)?.toString() ?: ""
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (wrongAttempt) semanticColors.statusDangerContainer
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = when {
                                        wrongAttempt -> semanticColors.statusDanger
                                        idx == inputDigits.length -> accentColor
                                        else -> semanticColors.hairlineBorder
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = ch,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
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
                    style = MaterialTheme.typography.labelMedium,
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
                            val isSpecial = key == "CLR" || key == "DEL"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (isSpecial) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    )
                                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(16.dp))
                                    .semantics {
                                        role = Role.Button
                                        if (key == "CLR") {
                                            contentDescription = "Clear"
                                        }
                                    }
                                    .clickable {
                                        if (inputLocked) return@clickable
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
                                            MaterialTheme.typography.labelLarge
                                        } else {
                                            MaterialTheme.typography.titleLarge
                                        },
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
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

    val count = nodeCount.coerceIn(4, 6)
    val targetSequenceCsv = rememberSaveable(count) {
        generatePatternSequence(count).joinToString(",")
    }
    val targetSequence = remember(targetSequenceCsv) {
        targetSequenceCsv.split(",").mapNotNull { it.toIntOrNull() }
    }

    var tracedNodes by remember { mutableStateOf<List<Int>>(emptyList()) }
    var wrongOrder by remember { mutableStateOf(false) }
    var gridSizePx by remember { mutableFloatStateOf(1f) }
    val shakeAnim = remember { Animatable(0f) }

    DisposableEffect(Unit) {
        onDispose { currentOnGestureEngaged(false) }
    }

    fun handleNodeSelection(nodeIdx: Int) {
        if (nodeIdx in tracedNodes) return
        val expectedNode = targetSequence.getOrNull(tracedNodes.size) ?: return
        if (nodeIdx == expectedNode) {
            wrongOrder = false
            val updated = tracedNodes + nodeIdx
            tracedNodes = updated
            if (updated.size == targetSequence.size) {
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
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
                            try {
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
                                    val hit = hitTestPatternNode(change.position, gridSizePx)
                                    if (hit != lastVisitedNode) {
                                        lastVisitedNode = hit
                                        if (hit != null) {
                                            handleNodeSelection(hit)
                                        }
                                    }
                                }
                            } finally {
                                currentOnGestureEngaged(false)
                            }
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

                    for (idx in 0..8) {
                        val center = centerOf(idx)
                        val isTarget = idx in targetSequence
                        val isTraced = idx in tracedNodes
                        val radius = if (isTarget) 22.dp.toPx() else 9.dp.toPx()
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
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (orderPos >= 0) {
                                        Text(
                                            text = (orderPos + 1).toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isTraced) onAccentColor else MaterialTheme.colorScheme.onSurface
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
    val normalizedTarget = rememberSaveable(targetPhrase) {
        targetPhrase.trim().uppercase().ifBlank { "ON IT" }
    }

    var typedText by rememberSaveable(normalizedTarget) { mutableStateOf("") }
    var pasteBlockedHint by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { onGestureEngagedChanged(false) }
    }

    val highlightedPhrase = remember(normalizedTarget, typedText, semanticColors) {
        buildAnnotatedString {
            normalizedTarget.forEachIndexed { idx, expectedChar ->
                val actualChar = typedText.getOrNull(idx)
                val color = when {
                    actualChar == null -> Color.Unspecified
                    actualChar.equals(expectedChar, ignoreCase = true) -> semanticColors.statusSuccess
                    else -> semanticColors.statusDanger
                }
                withStyle(
                    SpanStyle(
                        color = color,
                        fontWeight = FontWeight.ExtraBold
                    )
                ) {
                    append(expectedChar)
                }
            }
        }
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .imePadding(),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.78f,
        accentRimColor = accentColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Type to confirm",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = highlightedPhrase,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 24.sp,
                    letterSpacing = 3.sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            OutlinedTextField(
                value = typedText,
                onValueChange = { incoming ->
                    val cleaned = incoming.uppercase().take(normalizedTarget.length + 2)
                    if (cleaned.length > typedText.length + 1) {
                        pasteBlockedHint = true
                        CalarmHaptics.reject(context)
                        return@OutlinedTextField
                    }
                    pasteBlockedHint = false
                    onGestureEngagedChanged(true)
                    typedText = cleaned
                    if (cleaned.trim() == normalizedTarget) {
                        onGestureEngagedChanged(false)
                        CalarmHaptics.confirm(context)
                        onGatePassed()
                    }
                },
                singleLine = true,
                isError = pasteBlockedHint,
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
                            CalarmHaptics.reject(context)
                        }
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (pasteBlockedHint) {
                Text(
                    text = "Type each character manually — paste is disabled.",
                    style = MaterialTheme.typography.labelSmall,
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
