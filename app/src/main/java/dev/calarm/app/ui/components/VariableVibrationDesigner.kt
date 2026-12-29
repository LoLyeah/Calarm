package dev.calarm.app.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.AlertEscalationCurve
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt

/**
 * Interactive tactile vibration designer for subtle, distinct haptic signatures:
 * - Visual live waveform preview bar
 * - Categorized Subtle & Firm presets with tap-to-feel preview
 * - Continuous Intensity (25%-100%) and Tempo (0.6x-1.6x) sliders
 * - Inline Tap-to-Record custom rhythm composer
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VariableVibrationDesigner(
    selectedPattern: VibrationPattern,
    profile: VariableVibrationProfile,
    accentColor: Color,
    onAccentColor: Color,
    onPatternSelected: (VibrationPattern) -> Unit,
    onProfileChanged: (VariableVibrationProfile) -> Unit,
    onPreviewPattern: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (Float) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Vibration Pattern"
) {
    val cleanProfile = remember(profile) { profile.sanitized() }
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current

    var showFineTuning by remember { mutableStateOf(!cleanProfile.isDefault) }
    var showTapRecorder by remember { mutableStateOf(cleanProfile.hasCustomRhythm) }
    var recordedTaps by remember { mutableStateOf<List<Long>>(emptyList()) }

    val previewSpec = remember(selectedPattern, cleanProfile) {
        AlertEscalationCurve.buildVibrationWaveform(
            basePattern = selectedPattern,
            stage = 0,
            escalateCadence = false,
            hasAmplitudeControl = true,
            repeat = false,
            profile = cleanProfile
        )
    }

    val intensityPct = (cleanProfile.intensityScale * 100f).roundToInt()
    val intensityLabel = when {
        intensityPct <= 40 -> "Whisper"
        intensityPct <= 68 -> "Soft"
        intensityPct <= 88 -> "Balanced"
        else -> "Full"
    }
    val tempoLabel = when {
        cleanProfile.tempoScale < 0.85f -> "Calm"
        cleanProfile.tempoScale > 1.18f -> "Brisk"
        else -> "Normal"
    }
    val customTapCount = remember(cleanProfile) {
        if (!cleanProfile.hasCustomRhythm) 0
        else cleanProfile.customTimingsMs.indices.count { it % 2 == 1 && cleanProfile.customTimingsMs[it] > 0L }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header row with Feel button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (cleanProfile.hasCustomRhythm) {
                        "Custom $customTapCount-tap rhythm · $intensityPct% · ${"%.1f".format(cleanProfile.tempoScale)}×"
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
            FilledTonalButton(
                onClick = { onPreviewPattern(selectedPattern, cleanProfile) },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.heightIn(min = 42.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Feel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Visual waveform preview card (tap card to feel pattern)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
                .clickable { onPreviewPattern(selectedPattern, cleanProfile) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VibrationWaveformBar(
                timings = previewSpec.timings,
                amplitudes = previewSpec.amplitudes,
                accentColor = accentColor,
                idleColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cleanProfile.hasCustomRhythm) {
                        "Tap waveform to preview your custom signature"
                    } else {
                        selectedPattern.description
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!cleanProfile.isDefault) {
                    Text(
                        text = "${"%.1f".format(cleanProfile.tempoScale)}×",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                }
            }
        }

        // Subtle & Distinct presets
        val subtlePatterns = remember { VibrationPattern.entries.filter { it.isSubtle } }
        val firmPatterns = remember { VibrationPattern.entries.filter { !it.isSubtle } }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Subtle & Distinct",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                subtlePatterns.forEach { pat ->
                    val isSelected = !cleanProfile.hasCustomRhythm && selectedPattern == pat
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val clearedCustom = if (cleanProfile.hasCustomRhythm) {
                                cleanProfile.copy(
                                    customTimingsMs = emptyList(),
                                    customAmplitudes = emptyList()
                                )
                            } else {
                                cleanProfile
                            }
                            onPatternSelected(pat)
                            if (cleanProfile.hasCustomRhythm) {
                                onProfileChanged(clearedCustom)
                            }
                            onPreviewPattern(pat, clearedCustom)
                        },
                        label = { Text(pat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        // Firm & Alarm presets
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Firm & Alarm",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                firmPatterns.forEach { pat ->
                    val isSelected = !cleanProfile.hasCustomRhythm && selectedPattern == pat
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            val clearedCustom = if (cleanProfile.hasCustomRhythm) {
                                cleanProfile.copy(
                                    customTimingsMs = emptyList(),
                                    customAmplitudes = emptyList()
                                )
                            } else {
                                cleanProfile
                            }
                            onPatternSelected(pat)
                            if (cleanProfile.hasCustomRhythm) {
                                onProfileChanged(clearedCustom)
                            }
                            onPreviewPattern(pat, clearedCustom)
                        },
                        label = { Text(pat.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accentColor.copy(alpha = 0.22f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        }

        // Expandable Fine-Tune (Intensity & Tempo) + Custom Rhythm Tap Pad controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (showFineTuning || !cleanProfile.isDefault) accentColor.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    )
                    .clickable { showFineTuning = !showFineTuning }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (showFineTuning) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Strength & Tempo",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (showFineTuning) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (showTapRecorder || cleanProfile.hasCustomRhythm) accentColor.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                    )
                    .clickable { showTapRecorder = !showTapRecorder }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.TouchApp,
                        contentDescription = null,
                        tint = if (showTapRecorder || cleanProfile.hasCustomRhythm) accentColor
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (cleanProfile.hasCustomRhythm) "Custom ($customTapCount)" else "Tap Rhythm",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (showTapRecorder) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showFineTuning,
            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut()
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
                // Intensity Slider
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
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                    Slider(
                        value = cleanProfile.intensityScale,
                        onValueChange = { value ->
                            onProfileChanged(cleanProfile.copy(intensityScale = value).sanitized())
                        },
                        onValueChangeFinished = {
                            onPreviewPattern(selectedPattern, cleanProfile)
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

                // Tempo Slider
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
                            text = "$tempoLabel · ${"%.2f".format(cleanProfile.tempoScale)}×",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor
                        )
                    }
                    Slider(
                        value = cleanProfile.tempoScale,
                        onValueChange = { value ->
                            onProfileChanged(cleanProfile.copy(tempoScale = value).sanitized())
                        },
                        onValueChangeFinished = {
                            onPreviewPattern(selectedPattern, cleanProfile)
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
            }
        }

        // Inline Tap-to-Record custom rhythm composer
        AnimatedVisibility(
            visible = showTapRecorder,
            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut()
        ) {
            val tapInteraction = remember { MutableInteractionSource() }
            val isPressed by tapInteraction.collectIsPressedAsState()
            val padScale by animateFloatAsState(
                targetValue = if (isPressed && !reducedMotion) 0.97f else 1f,
                animationSpec = tween(90),
                label = "tapPadScale"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tap out a unique rhythm (2–8 taps) so you recognize this alert in your pocket without looking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .graphicsLayer(scaleX = padScale, scaleY = padScale)
                        .clip(RoundedCornerShape(18.dp))
                        .background(accentColor.copy(alpha = if (isPressed) 0.28f else 0.14f))
                        .border(
                            width = 1.5.dp,
                            color = accentColor.copy(alpha = if (isPressed) 0.85f else 0.45f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(
                            interactionSource = tapInteraction,
                            indication = null
                        ) {
                            val now = SystemClock.elapsedRealtime()
                            val lastTap = recordedTaps.lastOrNull()
                            val nextList = if (lastTap != null && (now - lastTap) > 2200L) {
                                listOf(now)
                            } else {
                                (recordedTaps + now).take(8)
                            }
                            recordedTaps = nextList
                            onRecorderTap(cleanProfile.intensityScale)
                        }
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = "Tap rhythm pad",
                            tint = accentColor,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = when {
                                recordedTaps.isEmpty() -> "Tap here in rhythm"
                                recordedTaps.size == 1 -> "1 tap recorded — tap again"
                                recordedTaps.size >= 8 -> "8 taps recorded (max)"
                                else -> "${recordedTaps.size} taps recorded"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            recordedTaps = emptyList()
                            if (cleanProfile.hasCustomRhythm) {
                                val reset = cleanProfile.copy(
                                    customTimingsMs = emptyList(),
                                    customAmplitudes = emptyList()
                                )
                                onProfileChanged(reset)
                                onPreviewPattern(selectedPattern, reset)
                            }
                        },
                        enabled = recordedTaps.isNotEmpty() || cleanProfile.hasCustomRhythm,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (cleanProfile.hasCustomRhythm && recordedTaps.isEmpty()) "Use Preset" else "Reset")
                    }

                    FilledTonalButton(
                        onClick = {
                            val built = VariableVibrationProfile.fromTapTimestamps(
                                tapTimestampsMs = recordedTaps,
                                intensityScale = cleanProfile.intensityScale,
                                tempoScale = cleanProfile.tempoScale
                            )
                            onProfileChanged(built)
                            onPreviewPattern(selectedPattern, built)
                            recordedTaps = emptyList()
                        },
                        enabled = recordedTaps.size >= 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save & Feel", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun VibrationWaveformBar(
    timings: LongArray,
    amplitudes: IntArray,
    accentColor: Color,
    idleColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (timings.size < 2 || size.width <= 0f || size.height <= 0f) return@Canvas

        // Exclude trailing loop rest slightly so the active pulses span nicely across the canvas
        val lastIdx = timings.lastIndex
        val visibleCount = if (lastIdx % 2 == 0 && lastIdx >= 2) lastIdx else timings.size
        var totalMs = 0L
        for (i in 1 until visibleCount) {
            totalMs += timings[i].coerceAtLeast(1L)
        }
        if (totalMs <= 0L) return@Canvas

        val centerY = size.height / 2f
        val baselineHeight = 2.dp.toPx()
        drawRoundRect(
            color = idleColor,
            topLeft = Offset(0f, centerY - baselineHeight / 2f),
            size = Size(size.width, baselineHeight),
            cornerRadius = CornerRadius(baselineHeight / 2f, baselineHeight / 2f)
        )

        val minPulseW = 5.dp.toPx()
        val maxBarH = size.height * 0.90f
        val minBarH = size.height * 0.24f
        var cursorX = 0f

        for (i in 1 until visibleCount) {
            val segMs = timings[i].coerceAtLeast(1L)
            val segW = (segMs.toFloat() / totalMs.toFloat()) * size.width
            val isActive = (i % 2 == 1)
            if (isActive) {
                val amp = amplitudes.getOrElse(i) { 180 }.coerceIn(0, 255)
                val ampFraction = (amp / 255f).coerceIn(0.15f, 1f)
                val barH = minBarH + (maxBarH - minBarH) * ampFraction
                val drawW = segW.coerceAtLeast(minPulseW).coerceAtMost(size.width - cursorX)
                if (drawW > 0f) {
                    val radius = (drawW / 2f).coerceAtMost(barH / 2f).coerceAtMost(8.dp.toPx())
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.45f + 0.55f * ampFraction),
                        topLeft = Offset(cursorX, centerY - barH / 2f),
                        size = Size(drawW, barH),
                        cornerRadius = CornerRadius(radius, radius)
                    )
                }
            }
            cursorX += segW
        }
    }
}
