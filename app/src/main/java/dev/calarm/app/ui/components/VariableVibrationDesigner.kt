package dev.calarm.app.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.HapticMotorCapabilities
import dev.calarm.app.domain.model.HapticPrecisionMode
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.AlertEscalationCurve
import dev.calarm.app.domain.policy.LinearHapticPlanner
import dev.calarm.app.domain.policy.PlannedHapticEffect
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import kotlin.math.abs
import kotlin.math.roundToInt

val LocalHapticMotorCapabilities = staticCompositionLocalOf { HapticMotorCapabilities.UNKNOWN }

data class TapRecordingResult(
    val tapTimestampsMs: List<Long>,
    val committedProfile: VariableVibrationProfile?
)

object VibrationStudioModel {
    const val MAX_TAPS = 8
    const val MIN_TAPS_TO_COMMIT = 2
    const val SESSION_RESET_GAP_MS = 2_200L
    const val DEFAULT_PULSE_MS = 65L

    fun recordTap(
        existingTapsMs: List<Long>,
        nowMs: Long,
        intensityScale: Float,
        tempoScale: Float,
        sharpness: Float = VariableVibrationProfile.DEFAULT_SHARPNESS,
        precisionMode: HapticPrecisionMode = HapticPrecisionMode.AUTO
    ): TapRecordingResult {
        val lastTap = existingTapsMs.lastOrNull()
        val nextTaps = when {
            lastTap != null && (nowMs - lastTap) > SESSION_RESET_GAP_MS -> listOf(nowMs)
            lastTap != null && nowMs < lastTap -> listOf(nowMs)
            existingTapsMs.size >= MAX_TAPS -> existingTapsMs
            else -> existingTapsMs + nowMs
        }
        val committed = if (nextTaps.size >= MIN_TAPS_TO_COMMIT) {
            VariableVibrationProfile.fromTapTimestamps(
                tapTimestampsMs = nextTaps,
                pulseDurationMs = DEFAULT_PULSE_MS,
                intensityScale = intensityScale,
                tempoScale = tempoScale,
                sharpness = sharpness,
                precisionMode = precisionMode
            )
        } else {
            null
        }
        return TapRecordingResult(
            tapTimestampsMs = nextTaps,
            committedProfile = committed
        )
    }

    fun undoLastTap(
        existingTapsMs: List<Long>,
        intensityScale: Float,
        tempoScale: Float,
        sharpness: Float = VariableVibrationProfile.DEFAULT_SHARPNESS,
        precisionMode: HapticPrecisionMode = HapticPrecisionMode.AUTO
    ): TapRecordingResult {
        if (existingTapsMs.isEmpty()) {
            return TapRecordingResult(
                tapTimestampsMs = emptyList(),
                committedProfile = null
            )
        }
        val remaining = existingTapsMs.dropLast(1)
        val committed = if (remaining.size >= MIN_TAPS_TO_COMMIT) {
            VariableVibrationProfile.fromTapTimestamps(
                tapTimestampsMs = remaining,
                pulseDurationMs = DEFAULT_PULSE_MS,
                intensityScale = intensityScale,
                tempoScale = tempoScale,
                sharpness = sharpness,
                precisionMode = precisionMode
            )
        } else {
            VariableVibrationProfile(
                intensityScale = intensityScale,
                tempoScale = tempoScale,
                sharpness = sharpness,
                precisionMode = precisionMode
            ).sanitized()
        }
        return TapRecordingResult(
            tapTimestampsMs = remaining,
            committedProfile = committed
        )
    }

    fun clearTaps(
        intensityScale: Float,
        tempoScale: Float,
        sharpness: Float = VariableVibrationProfile.DEFAULT_SHARPNESS,
        precisionMode: HapticPrecisionMode = HapticPrecisionMode.AUTO
    ): TapRecordingResult = TapRecordingResult(
        tapTimestampsMs = emptyList(),
        committedProfile = VariableVibrationProfile(
            intensityScale = intensityScale,
            tempoScale = tempoScale,
            sharpness = sharpness,
            precisionMode = precisionMode
        ).sanitized()
    )

    fun beatGapsMs(tapTimestampsMs: List<Long>): List<Long> {
        if (tapTimestampsMs.size < 2) return emptyList()
        val sorted = tapTimestampsMs.sorted().take(MAX_TAPS)
        return List(sorted.lastIndex) { idx ->
            (sorted[idx + 1] - sorted[idx]).coerceIn(55L, SESSION_RESET_GAP_MS)
        }
    }

    fun visibleWaveformDurationMs(timings: LongArray): Long {
        if (timings.size < 2) return 0L
        val lastIdx = timings.lastIndex
        val visibleCount = if (lastIdx % 2 == 0 && lastIdx >= 2) lastIdx else timings.size
        var total = 0L
        for (i in 1 until visibleCount) {
            total += timings[i].coerceAtLeast(1L)
        }
        return total
    }

    fun totalPlaybackDurationMs(timings: LongArray): Long {
        if (timings.size < 2) return 0L
        var total = 0L
        for (i in 1 until timings.size) {
            total += timings[i].coerceAtLeast(0L)
        }
        return total
    }

    fun previewProfileForCanvas(
        baseProfile: VariableVibrationProfile,
        liveIntensity: Float,
        liveTempo: Float,
        recordedTapsMs: List<Long>,
        liveSharpness: Float = baseProfile.sharpness,
        livePrecisionMode: HapticPrecisionMode = baseProfile.precisionMode
    ): VariableVibrationProfile {
        val cleanBase = baseProfile.sanitized()
        return when {
            recordedTapsMs.size >= MIN_TAPS_TO_COMMIT -> VariableVibrationProfile.fromTapTimestamps(
                tapTimestampsMs = recordedTapsMs,
                pulseDurationMs = DEFAULT_PULSE_MS,
                intensityScale = liveIntensity,
                tempoScale = liveTempo,
                sharpness = liveSharpness,
                precisionMode = livePrecisionMode
            )

            recordedTapsMs.size == 1 -> VariableVibrationProfile(
                intensityScale = liveIntensity,
                tempoScale = liveTempo,
                customTimingsMs = listOf(0L, DEFAULT_PULSE_MS, 550L),
                customAmplitudes = listOf(0, 185, 0),
                sharpness = liveSharpness,
                precisionMode = livePrecisionMode
            ).sanitized()

            else -> cleanBase.copy(
                intensityScale = liveIntensity,
                tempoScale = liveTempo,
                sharpness = liveSharpness,
                precisionMode = livePrecisionMode
            ).sanitized()
        }
    }

    fun countActivePulses(profile: VariableVibrationProfile): Int {
        val clean = profile.sanitized()
        if (!clean.hasCustomRhythm) return 0
        return clean.customTimingsMs.indices.count { it % 2 == 1 && clean.customTimingsMs[it] > 0L }
    }

    fun reconcileAutoCommitQueue(
        pendingCommits: List<List<Long>>,
        emittedTimings: List<Long>
    ): Pair<List<List<Long>>, Boolean> {
        val matchedIdx = pendingCommits.indexOf(emittedTimings)
        return when {
            matchedIdx >= 0 -> pendingCommits.drop(matchedIdx + 1) to false
            pendingCommits.isEmpty() -> emptyList<List<Long>>() to true
            else -> pendingCommits to false
        }
    }
}

private enum class VibrationStudioTab(val label: String) {
    SUBTLE("Subtle"),
    FIRM("Firm"),
    TAP_STUDIO("Tap Studio")
}

@Composable
fun VariableVibrationDesigner(
    selectedPattern: VibrationPattern,
    profile: VariableVibrationProfile,
    accentColor: Color,
    onAccentColor: Color,
    onPatternSelected: (VibrationPattern) -> Unit,
    onProfileChanged: (VariableVibrationProfile) -> Unit,
    onPreviewPattern: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Vibration Pattern",
    motorCapabilities: HapticMotorCapabilities = LocalHapticMotorCapabilities.current,
    onStopPreview: () -> Unit = {}
) {
    val cleanProfile = remember(profile) { profile.sanitized() }
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    val currentOnStopPreview by rememberUpdatedState(onStopPreview)

    var sliderIntensity by remember(cleanProfile.intensityScale) {
        mutableFloatStateOf(cleanProfile.intensityScale)
    }
    var sliderTempo by remember(cleanProfile.tempoScale) {
        mutableFloatStateOf(cleanProfile.tempoScale)
    }
    var sliderSharpness by remember(cleanProfile.sharpness) {
        mutableFloatStateOf(cleanProfile.sharpness)
    }
    var selectedPrecisionMode by remember(cleanProfile.precisionMode) {
        mutableStateOf(cleanProfile.precisionMode)
    }
    var showFineTuning by remember { mutableStateOf(!cleanProfile.isDefault) }
    var recordedTaps by remember { mutableStateOf<List<Long>>(emptyList()) }
    val pendingAutoCommits = remember { mutableStateListOf<List<Long>>() }

    var studioTab by remember {
        mutableStateOf(
            when {
                cleanProfile.hasCustomRhythm -> VibrationStudioTab.TAP_STUDIO
                selectedPattern.isSubtle -> VibrationStudioTab.SUBTLE
                else -> VibrationStudioTab.FIRM
            }
        )
    }

    LaunchedEffect(cleanProfile.customTimingsMs) {
        val (remaining, shouldReset) = VibrationStudioModel.reconcileAutoCommitQueue(
            pendingCommits = pendingAutoCommits.toList(),
            emittedTimings = cleanProfile.customTimingsMs
        )
        pendingAutoCommits.clear()
        pendingAutoCommits.addAll(remaining)
        if (shouldReset) {
            recordedTaps = emptyList()
        }
    }

    LaunchedEffect(selectedPattern, cleanProfile.hasCustomRhythm) {
        if (cleanProfile.hasCustomRhythm) {
            studioTab = VibrationStudioTab.TAP_STUDIO
        } else if (studioTab != VibrationStudioTab.TAP_STUDIO) {
            studioTab = if (selectedPattern.isSubtle) {
                VibrationStudioTab.SUBTLE
            } else {
                VibrationStudioTab.FIRM
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            currentOnStopPreview()
        }
    }

    val liveCanvasProfile = remember(
        cleanProfile,
        sliderIntensity,
        sliderTempo,
        sliderSharpness,
        selectedPrecisionMode,
        recordedTaps
    ) {
        VibrationStudioModel.previewProfileForCanvas(
            baseProfile = cleanProfile,
            liveIntensity = sliderIntensity,
            liveTempo = sliderTempo,
            recordedTapsMs = recordedTaps,
            liveSharpness = sliderSharpness,
            livePrecisionMode = selectedPrecisionMode
        )
    }

    val previewSpec = remember(selectedPattern, liveCanvasProfile, motorCapabilities) {
        AlertEscalationCurve.buildVibrationWaveform(
            basePattern = selectedPattern,
            stage = 0,
            escalateCadence = false,
            hasAmplitudeControl = motorCapabilities.hasAmplitudeControl,
            repeat = false,
            profile = liveCanvasProfile
        )
    }

    val plannedPreview = remember(selectedPattern, liveCanvasProfile, motorCapabilities) {
        LinearHapticPlanner.plan(
            basePattern = selectedPattern,
            stage = 0,
            escalateCadence = false,
            repeat = false,
            profile = liveCanvasProfile,
            capabilities = motorCapabilities
        )
    }

    var playheadTrigger by remember { mutableIntStateOf(0) }
    val playheadProgress = remember { Animatable(0f) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    LaunchedEffect(playheadTrigger) {
        if (playheadTrigger == 0) return@LaunchedEffect
        val sweepMs = when (val plan = plannedPreview) {
            is PlannedHapticEffect.BasicEnvelopePlan ->
                plan.controlPoints.sumOf { it.durationMs }.coerceIn(180L, 4_000L)
            else -> VibrationStudioModel.visibleWaveformDurationMs(previewSpec.timings)
                .coerceIn(180L, 4_000L)
        }
        if (reducedMotion) {
            isPreviewPlaying = false
            playheadProgress.snapTo(0f)
        } else {
            isPreviewPlaying = true
            playheadProgress.snapTo(0f)
            playheadProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = sweepMs.toInt(), easing = LinearEasing)
            )
            isPreviewPlaying = false
            playheadProgress.snapTo(0f)
        }
    }

    fun triggerFeelPreview(pattern: VibrationPattern, targetProfile: VariableVibrationProfile) {
        onPreviewPattern(pattern, targetProfile)
        playheadTrigger++
    }

    val intensityPct = (sliderIntensity * 100f).roundToInt()
    val intensityLabel = when {
        intensityPct <= 40 -> "Whisper"
        intensityPct <= 68 -> "Soft"
        intensityPct <= 88 -> "Balanced"
        else -> "Full"
    }
    val tempoLabel = when {
        sliderTempo < 0.85f -> "Calm"
        sliderTempo > 1.18f -> "Brisk"
        else -> "Normal"
    }
    val sharpnessPct = (sliderSharpness * 100f).roundToInt()
    val sharpnessLabel = when {
        sharpnessPct <= 30 -> "Deep"
        sharpnessPct <= 68 -> "Balanced"
        else -> "Crisp"
    }
    val supportsLinearPrecision = motorCapabilities.supportsLinearPrecision
    val availablePrecisionModes = remember(motorCapabilities) {
        motorCapabilities.availablePrecisionModes()
    }
    val activeEngineBadge = remember(plannedPreview, motorCapabilities) {
        val base = plannedPreview.engineTier.shortBadge
        val freq = motorCapabilities.resonantFrequencyHz
            ?.takeIf { it.isFinite() && it > 0f && plannedPreview !is PlannedHapticEffect.WaveformPlan }
            ?.let { " · ${it.roundToInt()} Hz" }
            .orEmpty()
        "$base$freq"
    }
    val activeCustomTapCount = remember(liveCanvasProfile, recordedTaps) {
        if (recordedTaps.isNotEmpty()) {
            recordedTaps.size
        } else {
            VibrationStudioModel.countActivePulses(liveCanvasProfile)
        }
    }

    val fastSpatialFloat = calarmFastSpatialSpec<Float>()
    val tabFadeSpec = calarmFastEffectsSpec<Float>()
    val feelPulseScale by animateFloatAsState(
        targetValue = if (isPreviewPlaying && !reducedMotion) 1.04f else 1f,
        animationSpec = fastSpatialFloat,
        label = "feelButtonPulse"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (liveCanvasProfile.hasCustomRhythm) {
                        "Custom $activeCustomTapCount-tap · $intensityPct% · ${"%.1f".format(sliderTempo)}×"
                    } else {
                        "${selectedPattern.displayName} · $intensityLabel ($intensityPct%)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { triggerFeelPreview(selectedPattern, liveCanvasProfile) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accentColor,
                    contentColor = onAccentColor
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .graphicsLayer {
                        scaleX = feelPulseScale
                        scaleY = feelPulseScale
                    }
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = null,
                    tint = onAccentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Feel",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = onAccentColor
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                .border(
                    width = if (isPreviewPlaying) 1.5.dp else 1.dp,
                    color = if (isPreviewPlaying) accentColor.copy(alpha = 0.65f) else semanticColors.hairlineBorder,
                    shape = RoundedCornerShape(20.dp)
                )
                .clickable { triggerFeelPreview(selectedPattern, liveCanvasProfile) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VibrationWaveformBar(
                timings = previewSpec.timings,
                amplitudes = previewSpec.amplitudes,
                plannedEffect = plannedPreview,
                sharpness = sliderSharpness,
                accentColor = adaptedAccent,
                playheadColor = accentColor,
                idleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                playheadFractionProvider = {
                    if (isPreviewPlaying && !reducedMotion) playheadProgress.value else null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        recordedTaps.size == 1 -> "Tap again to auto-save custom rhythm"
                        liveCanvasProfile.hasCustomRhythm -> "Tap waveform to preview your custom signature"
                        else -> selectedPattern.description
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (plannedPreview !is PlannedHapticEffect.WaveformPlan) {
                                accentColor.copy(alpha = if (isLight) 0.14f else 0.22f)
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = activeEngineBadge,
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = if (plannedPreview !is PlannedHapticEffect.WaveformPlan) {
                            adaptedAccent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                }
                if (!liveCanvasProfile.isDefault || abs(sliderTempo - 1.0f) >= 0.02f) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${"%.1f".format(sliderTempo)}×",
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = adaptedAccent
                    )
                }
            }
        }

        ExpressiveConnectedButtonGroup(
            options = VibrationStudioTab.entries,
            selectedOption = studioTab,
            onSelect = { studioTab = it },
            accentColor = accentColor,
            onAccentColor = onAccentColor,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
        ) { tab, isSelected ->
            Text(
                text = if (tab == VibrationStudioTab.TAP_STUDIO && activeCustomTapCount >= 2) {
                    "Tap ($activeCustomTapCount)"
                } else {
                    tab.label
                },
                style = if (isSelected) {
                    MaterialTheme.typography.labelMediumEmphasized
                } else {
                    MaterialTheme.typography.labelMedium
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val subtlePatterns = remember { VibrationPattern.entries.filter { it.isSubtle } }
        val firmPatterns = remember { VibrationPattern.entries.filter { !it.isSubtle } }
        val tabSlideSpec = calarmFastSpatialSpec<IntOffset>()
        val tabSizeSpec = calarmDefaultSpatialSpec<IntSize>()

        AnimatedContent(
            targetState = studioTab,
            transitionSpec = {
                val transform = if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val forward = targetState.ordinal >= initialState.ordinal
                    (slideInHorizontally(tabSlideSpec) { width ->
                        val delta = (width / 16).coerceIn(14, 30)
                        if (forward) delta else -delta
                    } + fadeIn(tabFadeSpec)) togetherWith (slideOutHorizontally(tabSlideSpec) { width ->
                        val delta = (width / 16).coerceIn(14, 30)
                        if (forward) -delta else delta
                    } + fadeOut(tabFadeSpec))
                }
                transform.using(SizeTransform(clip = false) { _, _ -> tabSizeSpec })
            },
            label = "vibrationStudioTabContent"
        ) { activeTab ->
            when (activeTab) {
                VibrationStudioTab.SUBTLE -> {
                    PresetPatternChipGrid(
                        patterns = subtlePatterns,
                        selectedPattern = selectedPattern,
                        hasCustomRhythm = cleanProfile.hasCustomRhythm,
                        accentColor = accentColor,
                        adaptedAccent = adaptedAccent,
                        isLight = isLight,
                        onPickPattern = { pat ->
                            recordedTaps = emptyList()
                            pendingAutoCommits.clear()
                            val clearedCustom = if (cleanProfile.hasCustomRhythm) {
                                cleanProfile.copy(
                                    intensityScale = sliderIntensity,
                                    tempoScale = sliderTempo,
                                    sharpness = sliderSharpness,
                                    precisionMode = selectedPrecisionMode,
                                    customTimingsMs = emptyList(),
                                    customAmplitudes = emptyList()
                                ).sanitized()
                            } else {
                                cleanProfile.copy(
                                    intensityScale = sliderIntensity,
                                    tempoScale = sliderTempo,
                                    sharpness = sliderSharpness,
                                    precisionMode = selectedPrecisionMode
                                ).sanitized()
                            }
                            onPatternSelected(pat)
                            if (cleanProfile.hasCustomRhythm) {
                                onProfileChanged(clearedCustom)
                            }
                            triggerFeelPreview(pat, clearedCustom)
                        }
                    )
                }

                VibrationStudioTab.FIRM -> {
                    PresetPatternChipGrid(
                        patterns = firmPatterns,
                        selectedPattern = selectedPattern,
                        hasCustomRhythm = cleanProfile.hasCustomRhythm,
                        accentColor = accentColor,
                        adaptedAccent = adaptedAccent,
                        isLight = isLight,
                        onPickPattern = { pat ->
                            recordedTaps = emptyList()
                            pendingAutoCommits.clear()
                            val clearedCustom = if (cleanProfile.hasCustomRhythm) {
                                cleanProfile.copy(
                                    intensityScale = sliderIntensity,
                                    tempoScale = sliderTempo,
                                    sharpness = sliderSharpness,
                                    precisionMode = selectedPrecisionMode,
                                    customTimingsMs = emptyList(),
                                    customAmplitudes = emptyList()
                                ).sanitized()
                            } else {
                                cleanProfile.copy(
                                    intensityScale = sliderIntensity,
                                    tempoScale = sliderTempo,
                                    sharpness = sliderSharpness,
                                    precisionMode = selectedPrecisionMode
                                ).sanitized()
                            }
                            onPatternSelected(pat)
                            if (cleanProfile.hasCustomRhythm) {
                                onProfileChanged(clearedCustom)
                            }
                            triggerFeelPreview(pat, clearedCustom)
                        }
                    )
                }

                VibrationStudioTab.TAP_STUDIO -> {
                    TapRhythmStudioPane(
                        recordedTaps = recordedTaps,
                        savedCustomTapCount = VibrationStudioModel.countActivePulses(cleanProfile),
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        adaptedAccent = adaptedAccent,
                        reducedMotion = reducedMotion,
                        onTapPad = {
                            val now = SystemClock.elapsedRealtime()
                            val result = VibrationStudioModel.recordTap(
                                existingTapsMs = recordedTaps,
                                nowMs = now,
                                intensityScale = sliderIntensity,
                                tempoScale = sliderTempo,
                                sharpness = sliderSharpness,
                                precisionMode = selectedPrecisionMode
                            )
                            recordedTaps = result.tapTimestampsMs
                            onRecorderTap(
                                VariableVibrationProfile(
                                    intensityScale = sliderIntensity,
                                    tempoScale = sliderTempo,
                                    sharpness = sliderSharpness,
                                    precisionMode = selectedPrecisionMode
                                ).sanitized()
                            )
                            val committed = result.committedProfile
                            if (committed != null && committed.customTimingsMs != pendingAutoCommits.lastOrNull()) {
                                pendingAutoCommits.add(committed.customTimingsMs)
                                onProfileChanged(committed)
                            }
                        },
                        onUndo = {
                            val result = VibrationStudioModel.undoLastTap(
                                existingTapsMs = recordedTaps,
                                intensityScale = sliderIntensity,
                                tempoScale = sliderTempo,
                                sharpness = sliderSharpness,
                                precisionMode = selectedPrecisionMode
                            )
                            recordedTaps = result.tapTimestampsMs
                            val committed = result.committedProfile
                            if (committed != null && committed.customTimingsMs != pendingAutoCommits.lastOrNull()) {
                                pendingAutoCommits.add(committed.customTimingsMs)
                                onProfileChanged(committed)
                            }
                        },
                        onClear = {
                            val result = VibrationStudioModel.clearTaps(
                                intensityScale = sliderIntensity,
                                tempoScale = sliderTempo,
                                sharpness = sliderSharpness,
                                precisionMode = selectedPrecisionMode
                            )
                            recordedTaps = emptyList()
                            pendingAutoCommits.clear()
                            val cleared = result.committedProfile
                            if (cleared != null) {
                                onProfileChanged(cleared)
                                triggerFeelPreview(selectedPattern, cleared)
                            }
                        }
                    )
                }
            }
        }

        val haptics = LocalHapticFeedback.current
        val fineTuningChevron by animateFloatAsState(
            targetValue = if (showFineTuning) 180f else 0f,
            animationSpec = calarmFastSpatialSpec(),
            label = "vibrationFineTuningChevron"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (showFineTuning || !cleanProfile.isDefault) {
                        accentColor.copy(alpha = if (isLight) 0.12f else 0.18f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    }
                )
                .border(0.75.dp, semanticColors.hairlineBorder, RoundedCornerShape(16.dp))
                .clickable {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showFineTuning = !showFineTuning
                }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (showFineTuning) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (supportsLinearPrecision) "Haptic Tuning" else "Strength & Tempo",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (supportsLinearPrecision) {
                        "$intensityPct% · ${"%.1f".format(sliderTempo)}× · $sharpnessLabel"
                    } else {
                        "$intensityPct% · ${"%.1f".format(sliderTempo)}×"
                    },
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = adaptedAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = if (showFineTuning) "Collapse haptic tuning" else "Expand haptic tuning",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = fineTuningChevron }
            )
        }

        AnimatedVisibility(
            visible = showFineTuning,
            enter = if (reducedMotion) {
                EnterTransition.None
            } else {
                expandVertically(animationSpec = calarmDefaultSpatialSpec()) + fadeIn(calarmFastEffectsSpec())
            },
            exit = if (reducedMotion) {
                ExitTransition.None
            } else {
                shrinkVertically(animationSpec = calarmDefaultSpatialSpec()) + fadeOut(calarmFastEffectsSpec())
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Intensity",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$intensityLabel · $intensityPct%",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = adaptedAccent
                        )
                    }
                    Slider(
                        value = sliderIntensity,
                        onValueChange = { value ->
                            sliderIntensity = value.coerceIn(0.25f, 1.0f)
                        },
                        onValueChangeFinished = {
                            val committed = cleanProfile.copy(
                                intensityScale = sliderIntensity,
                                tempoScale = sliderTempo,
                                sharpness = sliderSharpness,
                                precisionMode = selectedPrecisionMode
                            ).sanitized()
                            onProfileChanged(committed)
                            triggerFeelPreview(selectedPattern, committed)
                        },
                        valueRange = 0.25f..1.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Whisper", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Soft", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Full", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tempo",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "$tempoLabel · ${"%.2f".format(sliderTempo)}×",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = adaptedAccent
                        )
                    }
                    Slider(
                        value = sliderTempo,
                        onValueChange = { value ->
                            sliderTempo = value.coerceIn(0.60f, 1.60f)
                        },
                        onValueChangeFinished = {
                            val committed = cleanProfile.copy(
                                intensityScale = sliderIntensity,
                                tempoScale = sliderTempo,
                                sharpness = sliderSharpness,
                                precisionMode = selectedPrecisionMode
                            ).sanitized()
                            onProfileChanged(committed)
                            triggerFeelPreview(selectedPattern, committed)
                        },
                        valueRange = 0.60f..1.60f,
                        colors = SliderDefaults.colors(
                            thumbColor = accentColor,
                            activeTrackColor = accentColor
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Calm 0.6×", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("1.0×", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Brisk 1.6×", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                if (supportsLinearPrecision) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Sharpness",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$sharpnessLabel · $sharpnessPct%",
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = adaptedAccent
                            )
                        }
                        Slider(
                            value = sliderSharpness,
                            onValueChange = { value ->
                                sliderSharpness = value.coerceIn(0.0f, 1.0f)
                            },
                            onValueChangeFinished = {
                                val committed = cleanProfile.copy(
                                    intensityScale = sliderIntensity,
                                    tempoScale = sliderTempo,
                                    sharpness = sliderSharpness,
                                    precisionMode = selectedPrecisionMode
                                ).sanitized()
                                onProfileChanged(committed)
                                triggerFeelPreview(selectedPattern, committed)
                            },
                            valueRange = 0.0f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = accentColor,
                                activeTrackColor = accentColor
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Deep", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Balanced", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Crisp", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    if (availablePrecisionModes.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Linear Motor Engine",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = motorCapabilities.hardwareSummaryLabel,
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = adaptedAccent
                                )
                            }
                            val effectiveSelectedMode = if (selectedPrecisionMode in availablePrecisionModes) {
                                selectedPrecisionMode
                            } else {
                                HapticPrecisionMode.AUTO
                            }
                            ExpressiveConnectedButtonGroup(
                                options = availablePrecisionModes,
                                selectedOption = effectiveSelectedMode,
                                onSelect = { mode ->
                                    selectedPrecisionMode = mode
                                    val committed = cleanProfile.copy(
                                        intensityScale = sliderIntensity,
                                        tempoScale = sliderTempo,
                                        sharpness = sliderSharpness,
                                        precisionMode = mode
                                    ).sanitized()
                                    onProfileChanged(committed)
                                    triggerFeelPreview(selectedPattern, committed)
                                },
                                accentColor = accentColor,
                                onAccentColor = onAccentColor,
                                minHeight = 48.dp,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) { mode, isSelected ->
                                Text(
                                    text = mode.shortLabel,
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelSmallEmphasized
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = effectiveSelectedMode.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetPatternChipGrid(
    patterns: List<VibrationPattern>,
    selectedPattern: VibrationPattern,
    hasCustomRhythm: Boolean,
    accentColor: Color,
    adaptedAccent: Color,
    isLight: Boolean,
    onPickPattern: (VibrationPattern) -> Unit
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        patterns.forEach { pat ->
            val isSelected = !hasCustomRhythm && selectedPattern == pat
            FilterChip(
                selected = isSelected,
                onClick = { onPickPattern(pat) },
                label = {
                    Text(
                        text = pat.displayName,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        }
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accentColor.copy(alpha = if (isLight) 0.16f else 0.26f),
                    selectedLabelColor = MaterialTheme.colorScheme.onSurface
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    selectedBorderColor = adaptedAccent.copy(alpha = 0.72f),
                    selectedBorderWidth = 1.25.dp
                ),
                modifier = Modifier.minimumInteractiveComponentSize()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)
@Composable
private fun TapRhythmStudioPane(
    recordedTaps: List<Long>,
    savedCustomTapCount: Int,
    accentColor: Color,
    onAccentColor: Color,
    adaptedAccent: Color,
    reducedMotion: Boolean,
    onTapPad: () -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val tapInteraction = remember { MutableInteractionSource() }
    val isPressed by tapInteraction.collectIsPressedAsState()
    val spatialFloatSpec = calarmFastSpatialSpec<Float>()
    val padScale by animateFloatAsState(
        targetValue = if (isPressed && !reducedMotion) 0.92f else 1f,
        animationSpec = spatialFloatSpec,
        label = "tapStudioPadScale"
    )

    var rippleTrigger by remember { mutableIntStateOf(0) }
    val rippleProgress = remember { Animatable(0f) }

    LaunchedEffect(rippleTrigger) {
        if (rippleTrigger == 0 || reducedMotion) return@LaunchedEffect
        rippleProgress.snapTo(0f)
        rippleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 380, easing = LinearEasing)
        )
    }

    val displayedCount = if (recordedTaps.isNotEmpty()) recordedTaps.size else savedCustomTapCount
    val beatGaps = remember(recordedTaps) { VibrationStudioModel.beatGapsMs(recordedTaps) }
    val padShape = MaterialShapes.Cookie9Sided.toShape()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(20.dp))
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = when {
                recordedTaps.size >= VibrationStudioModel.MAX_TAPS -> "8 taps saved automatically · pause 2.2s to record a new rhythm"
                recordedTaps.size >= VibrationStudioModel.MIN_TAPS_TO_COMMIT -> "${recordedTaps.size} taps auto-saved · tap more or Feel"
                recordedTaps.size == 1 -> "1 tap recorded — tap again to save"
                savedCustomTapCount >= 2 -> "$savedCustomTapCount-tap custom rhythm active · tap pad to record new"
                else -> "Tap 2–8 beats on the pad; rhythms auto-save on tap #2"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier.size(124.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!reducedMotion && rippleTrigger > 0) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = rippleProgress.value.coerceIn(0f, 1f)
                    if (p < 0.99f) {
                        val radius = size.minDimension * (0.34f + 0.16f * p)
                        drawCircle(
                            color = accentColor.copy(alpha = (1f - p) * 0.52f),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx() * (1f - p * 0.5f))
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = padScale
                        scaleY = padScale
                    }
                    .clip(padShape)
                    .background(
                        if (isPressed) accentColor else accentColor.copy(alpha = 0.22f)
                    )
                    .border(
                        width = 1.75.dp,
                        color = adaptedAccent.copy(alpha = if (isPressed) 0.95f else 0.65f),
                        shape = padShape
                    )
                    .clickable(
                        interactionSource = tapInteraction,
                        indication = null
                    ) {
                        rippleTrigger++
                        onTapPad()
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = "Tap rhythm pad",
                        tint = if (isPressed) onAccentColor else adaptedAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = if (displayedCount > 0) "$displayedCount/8" else "Tap",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = if (isPressed) onAccentColor else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (slot in 1..VibrationStudioModel.MAX_TAPS) {
                val filled = slot <= displayedCount
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (filled) accentColor else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 0.75.dp,
                            color = if (filled) accentColor else semanticColors.hairlineBorder,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = slot.toString(),
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = if (filled) onAccentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (beatGaps.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                beatGaps.forEach { gapMs ->
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${gapMs}ms",
                            style = MaterialTheme.typography.labelSmall,
                            color = adaptedAccent
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onUndo,
                enabled = recordedTaps.isNotEmpty(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Undo", fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onClear,
                enabled = recordedTaps.isNotEmpty() || savedCustomTapCount > 0,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text("Clear", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private class CachedPulseBar(
    val startX: Float,
    val width: Float,
    val height: Float,
    val midX: Float,
    val radius: Float,
    val ampFraction: Float
)

@Composable
private fun VibrationWaveformBar(
    timings: LongArray,
    amplitudes: IntArray,
    plannedEffect: PlannedHapticEffect,
    sharpness: Float,
    accentColor: Color,
    playheadColor: Color,
    idleColor: Color,
    playheadFractionProvider: () -> Float?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            if (size.width <= 0f || size.height <= 0f) {
                return@drawWithCache onDrawBehind { }
            }

            val centerY = size.height / 2f
            val baselineHeight = 2.dp.toPx()
            val baselineCorner = CornerRadius(baselineHeight / 2f, baselineHeight / 2f)
            val playheadOuterW = 14.dp.toPx()
            val playheadInnerW = 6.dp.toPx()
            val playheadBarW = 2.5.dp.toPx()
            val playheadPadY = 2.dp.toPx()
            val playheadBarH = (size.height - 4.dp.toPx()).coerceAtLeast(1f)
            val playheadCorner = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            val playheadDotR = 4.dp.toPx()
            val playheadHitMargin = 8.dp.toPx()
            val litPadX = 3.dp.toPx()
            val litExtraRadius = 2.dp.toPx()

            val envelopePlan = plannedEffect as? PlannedHapticEffect.BasicEnvelopePlan
            val isEnvelope = envelopePlan != null && envelopePlan.controlPoints.isNotEmpty()

            var cachedTopPath: Path? = null
            var cachedBottomPath: Path? = null
            var cachedFillPath: Path? = null
            var cachedFillBrush: Brush? = null
            var cachedEnvelopeStroke: Stroke? = null
            var cachedPulseBars: List<CachedPulseBar> = emptyList()

            if (isEnvelope && envelopePlan != null) {
                val pts = envelopePlan.controlPoints
                val totalMs = pts.sumOf { it.durationMs }.coerceAtLeast(1L)
                val maxHalfH = size.height * 0.44f
                val topPath = Path().apply { moveTo(0f, centerY) }
                val fillPath = Path().apply { moveTo(0f, centerY) }
                val bottomPath = Path().apply { moveTo(0f, centerY) }
                val bottomX = FloatArray(pts.size)
                val bottomY = FloatArray(pts.size)
                var elapsedMs = 0L

                for (idx in pts.indices) {
                    val pt = pts[idx]
                    elapsedMs += pt.durationMs
                    val x = (elapsedMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) * size.width
                    val h = pt.intensity.coerceIn(0f, 1f) * maxHalfH
                    topPath.lineTo(x, centerY - h)
                    fillPath.lineTo(x, centerY - h)
                    bottomX[idx] = x
                    bottomY[idx] = centerY + h
                    bottomPath.lineTo(x, centerY + h)
                }
                for (i in pts.lastIndex downTo 0) {
                    fillPath.lineTo(bottomX[i], bottomY[i])
                }
                fillPath.close()

                cachedTopPath = topPath
                cachedBottomPath = bottomPath
                cachedFillPath = fillPath
                cachedFillBrush = Brush.verticalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.42f),
                        accentColor.copy(alpha = 0.16f),
                        accentColor.copy(alpha = 0.42f)
                    )
                )
                val strokePx = (1.6f + sharpness.coerceIn(0f, 1f) * 1.1f).dp.toPx()
                cachedEnvelopeStroke = Stroke(
                    width = strokePx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            } else if (timings.size >= 2) {
                val lastIdx = timings.lastIndex
                val visibleCount = if (lastIdx % 2 == 0 && lastIdx >= 2) lastIdx else timings.size
                val totalMs = VibrationStudioModel.visibleWaveformDurationMs(timings)
                if (totalMs > 0L) {
                    val isPrimitiveMode = plannedEffect is PlannedHapticEffect.PrimitiveCompositionPlan
                    val minPulseW = (if (isPrimitiveMode) 4.dp else 5.dp).toPx()
                    val maxBarH = size.height * 0.90f
                    val minBarH = size.height * 0.24f
                    val maxRadius = 8.dp.toPx()
                    val cornerFactor = if (isPrimitiveMode) {
                        1.0f - sharpness.coerceIn(0f, 1f) * 0.65f
                    } else {
                        1.0f
                    }
                    val bars = ArrayList<CachedPulseBar>(visibleCount / 2 + 1)
                    var cursorX = 0f
                    for (i in 1 until visibleCount) {
                        val segMs = timings[i].coerceAtLeast(1L)
                        val segW = (segMs.toFloat() / totalMs.toFloat()) * size.width
                        if (i % 2 == 1) {
                            val amp = amplitudes.getOrElse(i) { 180 }.coerceIn(0, 255)
                            val ampFraction = (amp / 255f).coerceIn(0.15f, 1f)
                            val barH = minBarH + (maxBarH - minBarH) * ampFraction
                            val drawW = segW.coerceAtLeast(minPulseW).coerceAtMost(size.width - cursorX)
                            if (drawW > 0f) {
                                val radius = ((drawW / 2f) * cornerFactor)
                                    .coerceAtMost(barH / 2f)
                                    .coerceAtMost(maxRadius)
                                bars.add(
                                    CachedPulseBar(
                                        startX = cursorX,
                                        width = drawW,
                                        height = barH,
                                        midX = cursorX + drawW / 2f,
                                        radius = radius,
                                        ampFraction = ampFraction
                                    )
                                )
                            }
                        }
                        cursorX += segW
                    }
                    cachedPulseBars = bars
                }
            }

            onDrawBehind {
                drawRoundRect(
                    color = idleColor,
                    topLeft = Offset(0f, centerY - baselineHeight / 2f),
                    size = Size(size.width, baselineHeight),
                    cornerRadius = baselineCorner
                )

                val playheadX = playheadFractionProvider()?.let { it.coerceIn(0f, 1f) * size.width }

                if (cachedFillPath != null && cachedFillBrush != null && cachedTopPath != null && cachedBottomPath != null && cachedEnvelopeStroke != null) {
                    drawPath(path = cachedFillPath, brush = cachedFillBrush)
                    drawPath(path = cachedTopPath, color = accentColor.copy(alpha = 0.92f), style = cachedEnvelopeStroke)
                    drawPath(path = cachedBottomPath, color = accentColor.copy(alpha = 0.92f), style = cachedEnvelopeStroke)
                } else {
                    for (bar in cachedPulseBars) {
                        val isLitByPlayhead = playheadX != null &&
                            playheadX >= (bar.startX - playheadHitMargin) &&
                            playheadX <= (bar.startX + bar.width + playheadHitMargin)
                        val effectiveH = if (isLitByPlayhead) {
                            (bar.height * 1.08f).coerceAtMost(size.height)
                        } else {
                            bar.height
                        }
                        val radius = bar.radius.coerceAtMost(effectiveH / 2f)
                        if (isLitByPlayhead) {
                            val glowLeft = (bar.startX - litPadX).coerceAtLeast(0f)
                            val glowWidth = (bar.width + litPadX * 2f).coerceAtMost(size.width - glowLeft)
                            drawRoundRect(
                                color = playheadColor.copy(alpha = 0.28f),
                                topLeft = Offset(glowLeft, centerY - effectiveH / 2f),
                                size = Size(glowWidth, effectiveH),
                                cornerRadius = CornerRadius(radius + litExtraRadius, radius + litExtraRadius)
                            )
                        }
                        val barAlpha = when {
                            isLitByPlayhead -> 1f
                            playheadX != null && bar.midX > playheadX ->
                                (0.32f + 0.40f * bar.ampFraction).coerceIn(0.32f, 0.78f)
                            else -> 0.48f + 0.52f * bar.ampFraction
                        }
                        drawRoundRect(
                            color = accentColor.copy(alpha = barAlpha),
                            topLeft = Offset(bar.startX, centerY - effectiveH / 2f),
                            size = Size(bar.width, effectiveH),
                            cornerRadius = CornerRadius(radius, radius)
                        )
                    }
                }

                if (playheadX != null) {
                    val outerLeft = (playheadX - playheadOuterW / 2f).coerceAtLeast(0f)
                    val outerW = playheadOuterW.coerceAtMost(size.width - outerLeft)
                    drawRect(
                        color = playheadColor.copy(alpha = 0.14f),
                        topLeft = Offset(outerLeft, 0f),
                        size = Size(outerW, size.height)
                    )
                    val innerLeft = (playheadX - playheadInnerW / 2f).coerceAtLeast(0f)
                    val innerW = playheadInnerW.coerceAtMost(size.width - innerLeft)
                    drawRect(
                        color = playheadColor.copy(alpha = 0.24f),
                        topLeft = Offset(innerLeft, 0f),
                        size = Size(innerW, size.height)
                    )
                    drawRoundRect(
                        color = playheadColor,
                        topLeft = Offset(
                            (playheadX - playheadBarW / 2f).coerceIn(0f, (size.width - playheadBarW).coerceAtLeast(0f)),
                            playheadPadY
                        ),
                        size = Size(playheadBarW, playheadBarH),
                        cornerRadius = playheadCorner
                    )
                    drawCircle(
                        color = playheadColor,
                        radius = playheadDotR,
                        center = Offset(playheadX, centerY)
                    )
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VibrationSelectorRow(
    selectedPattern: VibrationPattern,
    profile: VariableVibrationProfile,
    accentColor: Color,
    onAccentColor: Color,
    onPatternSelected: (VibrationPattern) -> Unit,
    onProfileChanged: (VariableVibrationProfile) -> Unit,
    onPreviewPattern: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopPreview: () -> Unit = {},
    title: String = "Vibration pattern",
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val haptics = LocalHapticFeedback.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    val cleanProfile = remember(profile) { profile.sanitized() }
    val customTaps = remember(cleanProfile) { VibrationStudioModel.countActivePulses(cleanProfile) }
    val summaryText = remember(selectedPattern, cleanProfile, customTaps) {
        val pct = (cleanProfile.intensityScale * 100f).roundToInt()
        if (cleanProfile.hasCustomRhythm) {
            "Custom $customTaps-tap · $pct% · ${"%.1f".format(cleanProfile.tempoScale)}×"
        } else {
            "${selectedPattern.displayName} · $pct%"
        }
    }

    var showStudioSheet by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .border(0.75.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showStudioSheet = true
            }
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = if (isLight) 0.14f else 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Vibration,
                contentDescription = null,
                tint = adaptedAccent,
                modifier = Modifier.size(18.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPreviewPattern(selectedPattern, cleanProfile)
            },
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Preview $summaryText",
                tint = adaptedAccent,
                modifier = Modifier.size(20.dp)
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }

    if (showStudioSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                onStopPreview()
                showStudioSheet = false
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Vibration & Haptics Studio",
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    VariableVibrationDesigner(
                        selectedPattern = selectedPattern,
                        profile = cleanProfile,
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        onPatternSelected = onPatternSelected,
                        onProfileChanged = onProfileChanged,
                        onPreviewPattern = onPreviewPattern,
                        onRecorderTap = onRecorderTap,
                        onStopPreview = onStopPreview,
                        title = title
                    )
                    Spacer(Modifier.height(6.dp))
                }
                HorizontalDivider(color = semanticColors.hairlineBorder)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Button(
                        onClick = {
                            onStopPreview()
                            showStudioSheet = false
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = onAccentColor
                        )
                    ) {
                        Text("Done", style = MaterialTheme.typography.titleMediumEmphasized)
                    }
                }
            }
        }
    }
}
