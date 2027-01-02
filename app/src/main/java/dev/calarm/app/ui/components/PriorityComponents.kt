package dev.calarm.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CrisisAlert
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.DiagnosticCheckStatus
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import dev.calarm.app.domain.policy.PriorityProfileLifecycleRules
import dev.calarm.app.ui.theme.CalarmHaptics
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.PriorityColorSet
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import dev.calarm.app.ui.theme.derivePriorityColorSet
import dev.calarm.app.ui.theme.wcagContrastRatio
import kotlinx.coroutines.delay

internal enum class PrioritySelectorLayoutMode {
    CONNECTED_SEGMENT_BAR,
    SCROLLABLE_PILL_STRIP
}

internal fun resolvePrioritySelectorLayoutMode(
    profileCount: Int,
    isNarrowCompact: Boolean,
    fontScale: Float
): PrioritySelectorLayoutMode = if (
    profileCount <= 4 && !isNarrowCompact && fontScale <= 1.15f
) {
    PrioritySelectorLayoutMode.CONNECTED_SEGMENT_BAR
} else {
    PrioritySelectorLayoutMode.SCROLLABLE_PILL_STRIP
}

fun priorityIcon(tier: PriorityTier): ImageVector = when (tier) {
    PriorityTier.LOW -> Icons.Rounded.NotificationsNone
    PriorityTier.MEDIUM -> Icons.Rounded.Alarm
    PriorityTier.HIGH -> Icons.Rounded.Bolt
    PriorityTier.VERY_HIGH -> Icons.Rounded.CrisisAlert
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun priorityShape(tier: PriorityTier): RoundedPolygon = when (tier) {
    PriorityTier.LOW -> MaterialShapes.Circle
    PriorityTier.MEDIUM -> MaterialShapes.Cookie4Sided
    PriorityTier.HIGH -> MaterialShapes.SoftBurst
    PriorityTier.VERY_HIGH -> MaterialShapes.Boom
}

fun priorityBehaviorSummary(
    tier: PriorityTier,
    veryHighDismissalMode: VeryHighDismissalMode? = null
): String = when (tier) {
    PriorityTier.LOW -> "Quiet notification banner · No audio interruption"
    PriorityTier.MEDIUM -> "Persistent vibration until turned off · Quick snooze"
    PriorityTier.HIGH -> "Full-screen urgent alarm · Sound & strong vibration"
    PriorityTier.VERY_HIGH -> "Full-screen takeover · Anti-ignore escalation + ${veryHighDismissalMode?.displayName ?: "Press & Hold"} gate"
}

fun formatLeadMinutes(minutes: Int): String = when {
    minutes >= 60 && minutes % 60 == 0 -> "${minutes / 60}h"
    minutes > 60 -> "${minutes / 60}h ${minutes % 60}m"
    else -> "${minutes}m"
}

fun formatPreReminderSummary(
    leadMinutes: List<Int>,
    liveCountdown: Boolean = false
): String {
    val sorted = leadMinutes.distinct().sortedDescending()
    val leadPart = sorted.joinToString(", ") { formatLeadMinutes(it) }
    return when {
        leadPart.isBlank() && liveCountdown -> "Live countdown"
        leadPart.isBlank() -> "Off"
        liveCountdown -> "$leadPart · Live"
        else -> leadPart
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PriorityShapeEmblem(
    tier: PriorityTier,
    size: Dp = 20.dp,
    iconSize: Dp = 12.dp,
    filled: Boolean = false,
    inverted: Boolean = false,
    customColors: PriorityColorSet? = null,
    modifier: Modifier = Modifier
) {
    val colors = customColors ?: LocalCalarmColors.current.forTier(tier)
    val shape = priorityShape(tier).toShape()
    val bgColor = when {
        inverted -> colors.onAccent.copy(alpha = 0.22f)
        filled -> colors.accent
        else -> colors.accent.copy(alpha = 0.18f)
    }
    val fgColor = when {
        inverted -> colors.onAccent
        filled -> colors.onAccent
        else -> colors.accent
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = priorityIcon(tier),
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun PriorityBadge(
    tier: PriorityTier,
    compact: Boolean = false,
    customLabel: String? = null,
    customColors: PriorityColorSet? = null,
    modifier: Modifier = Modifier
) {
    val colors = customColors ?: LocalCalarmColors.current.forTier(tier)
    val shape = RoundedCornerShape(14.dp)
    val displayLabel = customLabel?.trim()?.takeIf { it.isNotBlank() } ?: tier.displayName

    val containerColor = when (tier) {
        PriorityTier.LOW -> colors.container
        PriorityTier.MEDIUM -> colors.container
        PriorityTier.HIGH -> colors.container
        PriorityTier.VERY_HIGH -> colors.accent
    }
    val contentColor = when (tier) {
        PriorityTier.LOW -> colors.onContainer
        PriorityTier.MEDIUM -> colors.onContainer
        PriorityTier.HIGH -> colors.onContainer
        PriorityTier.VERY_HIGH -> colors.onAccent
    }
    val borderWidth = when (tier) {
        PriorityTier.LOW -> 1.dp
        PriorityTier.MEDIUM -> 1.dp
        PriorityTier.HIGH -> 1.25.dp
        PriorityTier.VERY_HIGH -> 0.dp
    }

    Row(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, colors.border, shape)
                } else {
                    Modifier
                }
            )
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        PriorityShapeEmblem(
            tier = tier,
            size = if (compact) 16.dp else 18.dp,
            iconSize = if (compact) 10.dp else 11.dp,
            filled = tier == PriorityTier.HIGH,
            inverted = tier == PriorityTier.VERY_HIGH,
            customColors = colors
        )
        Text(
            text = displayLabel,
            style = if (compact) {
                MaterialTheme.typography.labelSmallEmphasized
            } else {
                MaterialTheme.typography.labelMediumEmphasized
            },
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CustomModifiedBadge(
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(semanticColors.statusWarningContainer)
            .border(1.dp, semanticColors.statusWarning.copy(alpha = 0.55f), shape)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = "Custom",
            style = MaterialTheme.typography.labelSmallEmphasized,
            color = semanticColors.onStatusWarningContainer,
            maxLines = 1
        )
    }
}

@Composable
fun PriorityAccentRail(
    tier: PriorityTier,
    customColors: PriorityColorSet? = null,
    modifier: Modifier = Modifier
) {
    if (tier == PriorityTier.LOW) return
    val colors = customColors ?: LocalCalarmColors.current.forTier(tier)
    val railWidth = when (tier) {
        PriorityTier.LOW -> 0.dp
        PriorityTier.MEDIUM -> 3.dp
        PriorityTier.HIGH -> 3.5.dp
        PriorityTier.VERY_HIGH -> 4.dp
    }
    val heightFraction = when (tier) {
        PriorityTier.LOW -> 0f
        PriorityTier.MEDIUM -> 0.58f
        PriorityTier.HIGH -> 0.78f
        PriorityTier.VERY_HIGH -> 1f
    }

    Box(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight(heightFraction)
                .clip(RoundedCornerShape(50))
                .background(colors.accent)
        )
    }
}

@Composable
fun PriorityTierSelector(
    selected: PriorityTier,
    onSelect: (PriorityTier) -> Unit,
    showBehaviorSummary: Boolean = true,
    veryHighDismissalMode: VeryHighDismissalMode? = null,
    modifier: Modifier = Modifier
) {
    val builtIns = remember { PriorityProfile.builtInDefaults() }
    PriorityProfileSelector(
        profiles = builtIns,
        selectedProfileId = PriorityProfile.builtInIdFor(selected),
        selectedTier = selected,
        onSelectProfile = { profile -> onSelect(profile.baseTier) },
        showBehaviorSummary = showBehaviorSummary,
        veryHighDismissalMode = veryHighDismissalMode,
        modifier = modifier
    )
}

@Composable
fun PriorityProfileSelector(
    profiles: List<PriorityProfile>,
    selectedProfileId: String?,
    selectedTier: PriorityTier,
    onSelectProfile: (PriorityProfile) -> Unit,
    showBehaviorSummary: Boolean = true,
    veryHighDismissalMode: VeryHighDismissalMode? = null,
    onManageProfiles: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val adaptive = LocalCalarmAdaptive.current
    val density = LocalDensity.current
    val spatialFloatSpec = calarmFastSpatialSpec<Float>()

    val effectiveProfiles = remember(profiles) {
        if (profiles.isEmpty()) PriorityProfile.builtInDefaults() else profiles
    }
    val selectedProfile = remember(effectiveProfiles, selectedProfileId, selectedTier) {
        effectiveProfiles.firstOrNull { it.id == selectedProfileId }
            ?: effectiveProfiles.firstOrNull { it.isBuiltIn && it.baseTier == selectedTier }
            ?: effectiveProfiles.first()
    }
    val layoutMode = resolvePrioritySelectorLayoutMode(
        profileCount = effectiveProfiles.size,
        isNarrowCompact = adaptive.isNarrowCompact,
        fontScale = density.fontScale
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (layoutMode == PrioritySelectorLayoutMode.CONNECTED_SEGMENT_BAR) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically
            ) {
                effectiveProfiles.forEachIndexed { index, profile ->
                    val isSelected = profile.id == selectedProfile.id
                    val profileColors = semanticColors.forProfile(profile)
                    val shapes = when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        effectiveProfiles.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    val emblemScaleState = animateFloatAsState(
                        targetValue = if (isSelected && !reducedMotion) 1.12f else 1f,
                        animationSpec = spatialFloatSpec,
                        label = "profileEmblemScale"
                    )
                    val isSolidSelected = profile.baseTier == PriorityTier.VERY_HIGH
                    val checkedContainer = if (isSolidSelected) {
                        profileColors.accent
                    } else {
                        profileColors.container
                    }
                    val checkedContent = if (isSolidSelected) {
                        profileColors.onAccent
                    } else {
                        profileColors.onContainer
                    }
                    val border = when {
                        isSelected && isSolidSelected -> null
                        isSelected -> BorderStroke(1.25.dp, profileColors.border)
                        else -> BorderStroke(0.75.dp, semanticColors.hairlineBorder)
                    }

                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = {
                            if (!isSelected) {
                                CalarmHaptics.selectionTick(
                                    context = context,
                                    highUrgency = profile.baseTier == PriorityTier.VERY_HIGH
                                )
                                onSelectProfile(profile)
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 58.dp),
                        shapes = shapes,
                        border = border,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = checkedContainer,
                            checkedContentColor = checkedContent
                        )
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PriorityShapeEmblem(
                                tier = profile.baseTier,
                                size = 22.dp,
                                iconSize = 13.dp,
                                filled = isSelected && !isSolidSelected,
                                inverted = isSelected && isSolidSelected,
                                customColors = profileColors,
                                modifier = Modifier.graphicsLayer {
                                    val s = emblemScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                            )
                            Text(
                                text = profile.name,
                                style = if (isSelected) {
                                    MaterialTheme.typography.labelSmallEmphasized
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = if (isSelected) checkedContent else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            if (onManageProfiles != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onManageProfiles,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Manage priority groups", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(effectiveProfiles, key = { it.id }) { profile ->
                    val isSelected = profile.id == selectedProfile.id
                    val profileColors = semanticColors.forProfile(profile)
                    val isSolidSelected = profile.baseTier == PriorityTier.VERY_HIGH
                    val bgColor = when {
                        isSelected && isSolidSelected -> profileColors.accent
                        isSelected -> profileColors.container
                        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                    }
                    val fgColor = when {
                        isSelected && isSolidSelected -> profileColors.onAccent
                        isSelected -> profileColors.onContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    val borderColor = when {
                        isSelected && isSolidSelected -> profileColors.accent
                        isSelected -> profileColors.border
                        else -> semanticColors.hairlineBorder
                    }

                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(bgColor)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .semantics {
                                role = Role.RadioButton
                                selected = isSelected
                            }
                            .clickable {
                                if (!isSelected) {
                                    CalarmHaptics.selectionTick(
                                        context = context,
                                        highUrgency = profile.baseTier == PriorityTier.VERY_HIGH
                                    )
                                    onSelectProfile(profile)
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        PriorityShapeEmblem(
                            tier = profile.baseTier,
                            size = 22.dp,
                            iconSize = 13.dp,
                            filled = isSelected && !isSolidSelected,
                            inverted = isSelected && isSolidSelected,
                            customColors = profileColors
                        )
                        Text(
                            text = profile.name,
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            color = fgColor,
                            maxLines = 1
                        )
                    }
                }

                if (onManageProfiles != null) {
                    item(key = "manage_groups_chip") {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
                                .semantics { role = Role.Button }
                                .clickable(onClick = onManageProfiles)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (showBehaviorSummary) {
            val captionFadeSpec = calarmFastEffectsSpec<Float>()
            AnimatedContent(
                targetState = selectedProfile,
                transitionSpec = {
                    if (reducedMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        fadeIn(captionFadeSpec) togetherWith fadeOut(captionFadeSpec)
                    }
                },
                label = "priorityCaption"
            ) { active ->
                val activeColors = semanticColors.forProfile(active)
                val summaryText = buildString {
                    if (!active.isBuiltIn) {
                        append("${active.name} (${active.baseTier.displayName}) · ")
                    }
                    append(
                        priorityBehaviorSummary(
                            tier = active.baseTier,
                            veryHighDismissalMode = veryHighDismissalMode ?: active.config.veryHighConfig.dismissalMode
                        )
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(activeColors.container.copy(alpha = 0.80f))
                        .border(1.dp, activeColors.border.copy(alpha = 0.72f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PriorityShapeEmblem(
                        tier = active.baseTier,
                        size = 20.dp,
                        iconSize = 12.dp,
                        filled = active.baseTier == PriorityTier.VERY_HIGH,
                        customColors = activeColors
                    )
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = activeColors.onContainer
                    )
                }
            }
        }
    }
}

@Composable
fun CustomOverridesActionBar(
    profileName: String,
    accentColors: PriorityColorSet,
    onResetOverrides: () -> Unit,
    onSaveAsGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(semanticColors.statusWarningContainer.copy(alpha = 0.75f))
            .border(1.dp, semanticColors.statusWarning.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Custom overrides active",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = semanticColors.onStatusWarningContainer
                )
                Text(
                    text = "Modified from $profileName defaults",
                    style = MaterialTheme.typography.bodySmall,
                    color = semanticColors.onStatusWarningContainer
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TextButton(
                onClick = onResetOverrides,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Restore,
                    contentDescription = null,
                    tint = semanticColors.onStatusWarningContainer,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Reset",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = semanticColors.onStatusWarningContainer
                )
            }
            FilledTonalButton(
                onClick = onSaveAsGroup,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = accentColors.accent,
                    contentColor = accentColors.onAccent
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.BookmarkAdd,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Save as group",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveAsPriorityGroupDialog(
    baseTier: PriorityTier,
    existingProfiles: List<PriorityProfile>,
    initialName: String = "",
    initialAccentArgb: Long = PriorityProfile.defaultAccentFor(baseTier),
    titleText: String = "Save as Priority Group",
    confirmLabel: String = "Save Group",
    onDismiss: () -> Unit,
    onConfirm: (name: String, accentColorArgb: Long) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    var groupName by remember(initialName) { mutableStateOf(initialName) }
    var selectedAccentArgb by remember(initialAccentArgb) {
        mutableLongStateOf(PriorityProfile.ensureOpaqueColor(initialAccentArgb))
    }

    val validationError = remember(groupName, existingProfiles) {
        if (groupName.isEmpty()) null else PriorityProfileLifecycleRules.validateName(groupName, existingProfiles)
    }
    val canSubmit = groupName.trim().isNotBlank() && validationError == null

    val swatchOptions = remember {
        (TemplateVisuals.accentSwatches + listOf(0xFF009688L, 0xFFFF69B4L, 0xFF767676L)).distinct()
    }
    val previewLight = remember(selectedAccentArgb) {
        derivePriorityColorSet(Color(selectedAccentArgb), isLight = true, isAmoled = false)
    }
    val previewDark = remember(selectedAccentArgb) {
        derivePriorityColorSet(Color(selectedAccentArgb), isLight = false, isAmoled = false)
    }
    val lightRatio = remember(previewLight) {
        wcagContrastRatio(previewLight.onAccent, previewLight.accent)
    }
    val darkRatio = remember(previewDark) {
        wcagContrastRatio(previewDark.onAccent, previewDark.accent)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        title = { Text(titleText, style = MaterialTheme.typography.headlineSmallEmphasized) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it.take(40) },
                    label = { Text("Priority group name") },
                    placeholder = { Text("e.g., Exam Morning, Medication") },
                    singleLine = true,
                    isError = validationError != null,
                    supportingText = if (validationError != null) {
                        { Text(validationError, color = semanticColors.statusDanger) }
                    } else {
                        null
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Accent color",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    swatchOptions.forEach { argb ->
                        val isPicked = selectedAccentArgb == argb
                        val swatchColor = Color(argb)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isPicked) 3.dp else 1.dp,
                                    color = if (isPicked) MaterialTheme.colorScheme.onSurface else semanticColors.hairlineBorder,
                                    shape = CircleShape
                                )
                                .semantics {
                                    role = Role.RadioButton
                                    selected = isPicked
                                    contentDescription = TemplateVisuals.swatchName(argb)
                                }
                                .clickable { selectedAccentArgb = argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isPicked) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = swatchColor.accessibleInkColor(),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFE7ECF5))
                            .border(1.dp, previewLight.border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(previewLight.accent)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = groupName.trim().ifBlank { baseTier.displayName },
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = previewLight.onAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Light AA ${"%.1f".format(lightRatio)}:1",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF1E293B)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1A202E))
                            .border(1.dp, previewDark.border, RoundedCornerShape(14.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(previewDark.accent)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = groupName.trim().ifBlank { baseTier.displayName },
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = previewDark.onAccent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Dark AA ${"%.1f".format(darkRatio)}:1",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFE2E8F0)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(groupName.trim(), selectedAccentArgb) },
                enabled = canSubmit,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreReminderSelector(
    selectedMinutes: List<Int>,
    defaultMinutes: List<Int>,
    isOverridden: Boolean,
    liveCountdownEnabled: Boolean,
    showLiveCountdownToggle: Boolean,
    onMinutesChange: (List<Int>) -> Unit,
    onLiveCountdownChange: (Boolean) -> Unit,
    onResetToDefault: () -> Unit,
    tier: PriorityTier = PriorityTier.HIGH,
    customColors: PriorityColorSet? = null,
    profileDisplayName: String = tier.displayName,
    pastLeadMinutes: Set<Int> = emptySet(),
    modifier: Modifier = Modifier
) {
    val tierColors = customColors ?: LocalCalarmColors.current.forTier(tier)
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val presets = remember { listOf(5, 10, 15, 30, 60) }
    val normalizedSelected = remember(selectedMinutes) { selectedMinutes.distinct().sortedDescending() }
    val customSelected = remember(normalizedSelected) { normalizedSelected.filterNot { it in presets } }

    var showCustomStepper by remember { mutableStateOf(false) }
    var customMinutes by remember { mutableIntStateOf(45) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Pre-reminders",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (isOverridden) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tierColors.container)
                        .clickable(onClick = onResetToDefault)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Restore,
                        contentDescription = null,
                        tint = tierColors.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Custom · Reset",
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = tierColors.onContainer
                    )
                }
            } else {
                Text(
                    text = if (defaultMinutes.isEmpty()) {
                        "Default ($profileDisplayName: Off)"
                    } else {
                        "Default for $profileDisplayName"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = normalizedSelected.isEmpty(),
                onClick = { onMinutesChange(emptyList()) },
                label = { Text("Off") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = tierColors.container,
                    selectedLabelColor = tierColors.onContainer
                ),
                modifier = Modifier.minimumInteractiveComponentSize()
            )

            presets.forEach { mins ->
                val isSelected = mins in normalizedSelected
                val isPast = isSelected && mins in pastLeadMinutes
                val labelText = if (isPast) {
                    "${formatLeadMinutes(mins)} skipped (in past)"
                } else {
                    formatLeadMinutes(mins)
                }
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        val updated = if (isSelected) {
                            normalizedSelected - mins
                        } else {
                            (normalizedSelected + mins)
                                .distinct()
                                .sortedDescending()
                                .take(EffectiveAlertPolicyResolver.MAX_PRE_REMINDERS)
                        }
                        onMinutesChange(updated)
                    },
                    label = { Text(labelText) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (isPast) semanticColors.statusWarningContainer else tierColors.container,
                        selectedLabelColor = if (isPast) semanticColors.onStatusWarningContainer else tierColors.onContainer
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }

            customSelected.forEach { mins ->
                val isPast = mins in pastLeadMinutes
                val labelText = if (isPast) {
                    "${formatLeadMinutes(mins)} skipped (in past)"
                } else {
                    formatLeadMinutes(mins)
                }
                FilterChip(
                    selected = true,
                    onClick = { onMinutesChange(normalizedSelected - mins) },
                    label = { Text(labelText) },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove ${formatLeadMinutes(mins)}",
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = if (isPast) semanticColors.statusWarningContainer else tierColors.container,
                        selectedLabelColor = if (isPast) semanticColors.onStatusWarningContainer else tierColors.onContainer,
                        selectedTrailingIconColor = if (isPast) semanticColors.onStatusWarningContainer else tierColors.onContainer
                    ),
                    modifier = Modifier.minimumInteractiveComponentSize()
                )
            }

            FilterChip(
                selected = showCustomStepper,
                onClick = { showCustomStepper = !showCustomStepper },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Custom") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = tierColors.container,
                    selectedLabelColor = tierColors.onContainer
                ),
                modifier = Modifier.minimumInteractiveComponentSize()
            )
        }

        AnimatedVisibility(
            visible = showCustomStepper,
            enter = if (reducedMotion) EnterTransition.None else expandVertically(
                animationSpec = calarmDefaultSpatialSpec()
            ) + fadeIn(calarmFastEffectsSpec()),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                animationSpec = calarmDefaultSpatialSpec()
            ) + fadeOut(calarmFastEffectsSpec())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TextButton(
                        onClick = {
                            val step = if (customMinutes > 15) 5 else 1
                            customMinutes = (customMinutes - step).coerceAtLeast(1)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (customMinutes > 15) "-5m" else "-1m",
                            color = tierColors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = formatLeadMinutes(customMinutes),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    TextButton(
                        onClick = {
                            val step = if (customMinutes >= 15) 5 else 1
                            customMinutes = (customMinutes + step).coerceAtMost(180)
                        },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = if (customMinutes >= 15) "+5m" else "+1m",
                            color = tierColors.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                FilledTonalButton(
                    onClick = {
                        val updated = (normalizedSelected + customMinutes)
                            .distinct()
                            .sortedDescending()
                            .take(EffectiveAlertPolicyResolver.MAX_PRE_REMINDERS)
                        onMinutesChange(updated)
                        showCustomStepper = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = tierColors.accent,
                        contentColor = tierColors.onAccent
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showLiveCountdownToggle) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .toggleable(
                        value = liveCountdownEnabled,
                        role = Role.Switch,
                        onValueChange = onLiveCountdownChange
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live status capsule countdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Show live countdown in notification capsule before trigger",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = liveCountdownEnabled,
                    onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tierColors.onAccent,
                        checkedTrackColor = tierColors.accent
                    )
                )
            }
        }
    }
}

@Composable
fun InlinePermissionGuardrail(
    tier: PriorityTier,
    issues: List<DiagnosticCheck>,
    onFixCheck: (DiagnosticCheck) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current

    AnimatedVisibility(
        visible = issues.isNotEmpty(),
        enter = if (reducedMotion) EnterTransition.None else expandVertically(
            animationSpec = calarmDefaultSpatialSpec()
        ) + fadeIn(calarmFastEffectsSpec()),
        exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
            animationSpec = calarmDefaultSpatialSpec()
        ) + fadeOut(calarmFastEffectsSpec()),
        modifier = modifier
    ) {
        val primaryIssue = issues.firstOrNull { it.status == DiagnosticCheckStatus.BLOCKING }
            ?: issues.firstOrNull()
            ?: return@AnimatedVisibility
        val isBlocking = primaryIssue.status == DiagnosticCheckStatus.BLOCKING
        val containerColor = if (isBlocking) {
            semanticColors.statusDangerContainer
        } else {
            semanticColors.statusWarningContainer
        }
        val onContainerColor = if (isBlocking) {
            semanticColors.onStatusDangerContainer
        } else {
            semanticColors.onStatusWarningContainer
        }
        val accentColor = if (isBlocking) {
            semanticColors.statusDanger
        } else {
            semanticColors.statusWarning
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(containerColor)
                .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${tier.displayName} alert needs ${primaryIssue.title}",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = onContainerColor
                )
                Text(
                    text = buildString {
                        append(primaryIssue.detail)
                        if (issues.size > 1) {
                            append(" (+${issues.size - 1} more)")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = onContainerColor.copy(alpha = 0.88f)
                )
            }
            val actionLabel = primaryIssue.actionLabel
            if (actionLabel != null) {
                FilledTonalButton(
                    onClick = { onFixCheck(primaryIssue) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = accentColor,
                        contentColor = accentColor.accessibleInkColor()
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMediumEmphasized
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CountdownPill(
    targetEpochMs: Long,
    tier: PriorityTier,
    customColors: PriorityColorSet? = null,
    modifier: Modifier = Modifier
) {
    var nowMs by remember(targetEpochMs) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(targetEpochMs) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            val remainingSec = (targetEpochMs - current) / 1000L
            if (remainingSec <= 0L) break
            delay(if (remainingSec <= 600L) 1_000L else 15_000L)
        }
    }

    val remainingSec = ((targetEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
    val label = remember(remainingSec) {
        when {
            remainingSec <= 0L -> "Now"
            remainingSec <= 600L -> {
                val mins = remainingSec / 60L
                val secs = remainingSec % 60L
                "%02d:%02d".format(mins, secs)
            }
            remainingSec >= 86_400L -> {
                val days = remainingSec / 86_400L
                val hours = (remainingSec % 86_400L) / 3_600L
                "in ${days}d ${hours}h"
            }
            remainingSec >= 3_600L -> {
                val hours = remainingSec / 3_600L
                val mins = (remainingSec % 3_600L) / 60L
                "in ${hours}h ${mins}m"
            }
            else -> "in ${(remainingSec / 60L).coerceAtLeast(1L)}m"
        }
    }

    val tierColors = customColors ?: LocalCalarmColors.current.forTier(tier)
    val dotShape = priorityShape(tier).toShape()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tierColors.container)
            .border(1.dp, tierColors.border.copy(alpha = 0.78f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(dotShape)
                .background(tierColors.accent)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = tierColors.onContainer
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompactTimeSelector(
    hour: Int,
    minute: Int,
    use24HourClock: Boolean,
    timeRevision: Int,
    formattedTime: String,
    relativeCaption: String,
    accentColor: Color,
    onTimeChanged: (hour: Int, minute: Int) -> Unit,
    expandedByDefault: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val semanticColors = LocalCalarmColors.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    var pickerExpanded by remember { mutableStateOf(expandedByDefault) }
    var useDial by remember { mutableStateOf(false) }
    var nudgeRevision by remember { mutableIntStateOf(0) }

    val timeState = key(timeRevision, nudgeRevision, use24HourClock) {
        rememberTimePickerState(
            initialHour = hour.coerceIn(0, 23),
            initialMinute = minute.coerceIn(0, 59),
            is24Hour = use24HourClock
        )
    }

    LaunchedEffect(timeState.hour, timeState.minute) {
        if (timeState.hour != hour || timeState.minute != minute) {
            onTimeChanged(timeState.hour, timeState.minute)
        }
    }

    fun applyNudge(deltaMinutes: Int) {
        val totalMinutes = ((hour * 60 + minute + deltaMinutes) % 1440 + 1440) % 1440
        onTimeChanged(totalMinutes / 60, totalMinutes % 60)
        nudgeRevision++
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                .border(
                    width = if (pickerExpanded) 1.5.dp else 1.dp,
                    color = if (pickerExpanded) accentColor else semanticColors.hairlineBorder,
                    shape = RoundedCornerShape(22.dp)
                )
                .clickable { pickerExpanded = !pickerExpanded }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.displayMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = relativeCaption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = if (isLight) 0.14f else 0.20f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (useDial) Icons.Rounded.AccessTime else Icons.Rounded.Keyboard,
                    contentDescription = null,
                    tint = adaptedAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (pickerExpanded) "Done" else "Edit Time",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        AnimatedVisibility(
            visible = pickerExpanded,
            enter = if (reducedMotion) EnterTransition.None else expandVertically(
                animationSpec = calarmDefaultSpatialSpec()
            ) + fadeIn(calarmFastEffectsSpec()),
            exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                animationSpec = calarmDefaultSpatialSpec()
            ) + fadeOut(calarmFastEffectsSpec())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                    .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(22.dp))
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressiveConnectedButtonGroup(
                    options = listOf(false, true),
                    selectedOption = useDial,
                    onSelect = { useDial = it },
                    accentColor = accentColor,
                    onAccentColor = accentColor.accessibleInkColor(),
                    minHeight = 48.dp
                ) { isDialMode, isSelected ->
                    Icon(
                        imageVector = if (isDialMode) Icons.Rounded.AccessTime else Icons.Rounded.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isDialMode) "Clock Dial" else "Keypad",
                        style = if (isSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        }
                    )
                }

                if (useDial) {
                    TimePicker(state = timeState)
                } else {
                    TimeInput(state = timeState)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-15 to "-15m", -5 to "-5m", 5 to "+5m", 15 to "+15m").forEach { (delta, label) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
                                .border(0.75.dp, semanticColors.hairlineBorder, RoundedCornerShape(14.dp))
                                .semantics { role = Role.Button }
                                .clickable { applyNudge(delta) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = adaptedAccent
                            )
                        }
                    }
                }
            }
        }
    }
}
