package dev.calarm.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.ui.theme.LocalBlurQuality
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalHazeState
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer

enum class GlassSurfaceRole {
    CHROME,
    HERO,
    CARD,
    SUBTLE
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    tintColor: Color? = null,
    tintAlpha: Float? = null,
    borderAlpha: Float = 0.28f,
    accentRimColor: Color? = null,
    blurRadius: Dp = 22.dp,
    clearGlass: Boolean = false,
    role: GlassSurfaceRole = GlassSurfaceRole.CARD,
    contentColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val blurQuality = LocalBlurQuality.current
    val isLight = LocalIsLightTheme.current
    val semanticColors = LocalCalarmColors.current
    val colorScheme = MaterialTheme.colorScheme
    val isAmoled = !isLight && colorScheme.background == Color.Black

    val hasCustomTint = tintColor != null
    val roleDefaultAlpha = when (role) {
        GlassSurfaceRole.CHROME -> when {
            isLight -> 0.84f
            isAmoled -> 0.88f
            else -> 0.80f
        }
        GlassSurfaceRole.HERO -> when {
            isLight -> 0.68f
            isAmoled -> 0.82f
            else -> 0.72f
        }
        GlassSurfaceRole.CARD -> when {
            isLight -> 0.62f
            isAmoled -> 0.76f
            else -> 0.64f
        }
        GlassSurfaceRole.SUBTLE -> when {
            isLight -> 0.48f
            isAmoled -> 0.64f
            else -> 0.52f
        }
    }
    val effectiveAlpha = (tintAlpha ?: roleDefaultAlpha).let { raw ->
        if (!isLight && !hasCustomTint && isAmoled) raw.coerceAtLeast(0.64f) else raw
    }

    val resolvedTint = tintColor ?: when {
        isLight && role == GlassSurfaceRole.CHROME -> colorScheme.surface
        isLight -> colorScheme.surface
        role == GlassSurfaceRole.CHROME -> colorScheme.surfaceContainerHigh
        role == GlassSurfaceRole.HERO -> colorScheme.surfaceContainerHigh
        role == GlassSurfaceRole.SUBTLE -> colorScheme.surfaceContainerLow
        else -> colorScheme.surfaceContainer
    }

    val resolvedContentColor = contentColor
        ?: tintColor?.accessibleInkColor()
        ?: colorScheme.onSurface

    val useRealtimeBackdrop = role == GlassSurfaceRole.CHROME && blurQuality != BlurQuality.SOLID_MATERIAL

    val glassStyle = remember(shape, clearGlass) {
        val base = if (clearGlass) GlassStyle.clear else GlassStyle.regular
        base.then { shape(shape) }
    }
    val softBlurStyle = remember(blurRadius) {
        HazeBlurStyle { blurRadius(blurRadius) }
    }

    val cardGlassAlpha = remember(effectiveAlpha, blurQuality, isLight, hasCustomTint, isAmoled) {
        when (blurQuality) {
            BlurQuality.LIQUID_GLASS -> when {
                hasCustomTint -> (effectiveAlpha + 0.08f).coerceIn(0.62f, 0.94f)
                isLight -> (effectiveAlpha + 0.16f).coerceIn(0.76f, 0.94f)
                isAmoled -> (effectiveAlpha + 0.10f).coerceIn(0.78f, 0.94f)
                else -> (effectiveAlpha + 0.14f).coerceIn(0.72f, 0.92f)
            }
            BlurQuality.SOFT_BLUR -> when {
                hasCustomTint -> (effectiveAlpha + 0.12f).coerceIn(0.66f, 0.95f)
                isLight -> (effectiveAlpha + 0.22f).coerceIn(0.82f, 0.95f)
                else -> (effectiveAlpha + 0.18f).coerceIn(0.78f, 0.94f)
            }
            BlurQuality.SOLID_MATERIAL -> 1f
        }
    }

    val overlayBrush = remember(isLight, hasCustomTint, resolvedTint, effectiveAlpha, cardGlassAlpha, useRealtimeBackdrop) {
        val baseAlpha = if (useRealtimeBackdrop) effectiveAlpha else cardGlassAlpha
        when {
            isLight && hasCustomTint -> Brush.verticalGradient(
                colors = listOf(
                    resolvedTint.copy(alpha = (baseAlpha + 0.06f).coerceIn(0.62f, 0.96f)),
                    resolvedTint.copy(alpha = baseAlpha.coerceIn(0.56f, 0.94f))
                )
            )

            isLight -> Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (baseAlpha + 0.16f).coerceIn(0.76f, 0.96f)),
                    resolvedTint.copy(alpha = (baseAlpha + 0.08f).coerceIn(0.68f, 0.92f))
                )
            )

            hasCustomTint -> Brush.verticalGradient(
                colors = listOf(
                    lerp(resolvedTint, Color.White, 0.05f).copy(alpha = (baseAlpha * 0.92f).coerceIn(0.58f, 0.95f)),
                    resolvedTint.copy(alpha = baseAlpha.coerceIn(0.62f, 0.96f))
                )
            )

            else -> Brush.verticalGradient(
                colors = listOf(
                    lerp(resolvedTint, Color.White, 0.06f).copy(alpha = (baseAlpha * 0.90f).coerceIn(0.62f, 0.95f)),
                    resolvedTint.copy(alpha = (baseAlpha * 0.95f).coerceIn(0.66f, 0.97f)),
                    lerp(resolvedTint, Color.Black, 0.05f).copy(alpha = (baseAlpha * 0.98f).coerceIn(0.70f, 0.98f))
                )
            )
        }
    }

    val solidFallbackColor = when {
        hasCustomTint -> resolvedTint
        role == GlassSurfaceRole.CHROME -> colorScheme.surfaceContainerHighest
        role == GlassSurfaceRole.HERO -> colorScheme.surfaceContainerHigh
        role == GlassSurfaceRole.CARD -> colorScheme.surfaceContainer
        else -> colorScheme.surfaceContainerLow
    }

    val effectModifier = when {
        blurQuality == BlurQuality.SOLID_MATERIAL -> Modifier
            .clip(shape)
            .background(solidFallbackColor)

        !useRealtimeBackdrop -> Modifier
            .clip(shape)
            .background(overlayBrush)

        blurQuality == BlurQuality.LIQUID_GLASS -> Modifier
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle
            )
            .background(overlayBrush)

        else -> Modifier
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = softBlurStyle
            )
            .background(
                when {
                    hasCustomTint -> resolvedTint.copy(alpha = (effectiveAlpha + 0.10f).coerceAtMost(0.94f))
                    isLight -> resolvedTint.copy(alpha = (effectiveAlpha + 0.20f).coerceAtMost(0.92f))
                    else -> resolvedTint.copy(alpha = (effectiveAlpha + 0.14f).coerceIn(0.64f, 0.92f))
                }
            )
    }

    val borderWidth = when {
        accentRimColor != null -> 1.5.dp
        role == GlassSurfaceRole.CHROME -> 1.25.dp
        else -> 1.dp
    }
    val specularRim = remember(accentRimColor, isLight, semanticColors.hairlineBorder, borderAlpha) {
        when {
            accentRimColor != null -> Brush.linearGradient(
                colors = listOf(
                    accentRimColor.copy(alpha = if (isLight) 0.62f else 0.76f),
                    accentRimColor.copy(alpha = if (isLight) 0.24f else 0.28f),
                    accentRimColor.copy(alpha = if (isLight) 0.44f else 0.54f)
                )
            )

            isLight -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    semanticColors.hairlineBorder,
                    semanticColors.hairlineBorder.copy(alpha = (semanticColors.hairlineBorder.alpha + 0.05f).coerceAtMost(0.24f))
                )
            )

            else -> Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = (borderAlpha * 1.20f).coerceAtMost(0.48f)),
                    Color.White.copy(alpha = borderAlpha * 0.22f),
                    Color.White.copy(alpha = borderAlpha * 0.52f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .then(effectModifier)
            .border(width = borderWidth, brush = specularRim, shape = shape)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides resolvedContentColor
        ) {
            content()
        }
    }
}

@Composable
fun LiquidGlassSnackbar(
    snackbarData: SnackbarData,
    modifier: Modifier = Modifier
) {
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary.adaptForTextOnSurface(isLight)

    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        role = GlassSurfaceRole.CHROME,
        borderAlpha = 0.36f,
        clearGlass = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = snackbarData.visuals.message,
                style = MaterialTheme.typography.bodyMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            val actionLabel = snackbarData.visuals.actionLabel
            if (actionLabel != null) {
                Spacer(Modifier.width(8.dp))
                TextButton(
                    onClick = { snackbarData.performAction() },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
fun <T> ExpressiveConnectedButtonGroup(
    options: List<T>,
    selectedOption: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onAccentColor: Color = accentColor.accessibleInkColor(),
    unselectedContainerColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
    unselectedContentColor: Color = MaterialTheme.colorScheme.onSurface,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
    borderForOption: ((T, Boolean) -> BorderStroke?)? = null,
    optionContent: @Composable RowScope.(option: T, selected: Boolean) -> Unit
) {
    val semanticColors = LocalCalarmColors.current

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selectedOption
            val shapes = when {
                options.size <= 1 -> ToggleButtonDefaults.shapesFor(ToggleButtonDefaults.size)
                index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                index == options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
            }
            val border = borderForOption?.invoke(option, isSelected)
                ?: if (isSelected) null else BorderStroke(0.75.dp, semanticColors.hairlineBorder)

            ToggleButton(
                checked = isSelected,
                onCheckedChange = {
                    if (!isSelected) {
                        onSelect(option)
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = minHeight),
                shapes = shapes,
                border = border,
                contentPadding = contentPadding,
                colors = ToggleButtonDefaults.colors(
                    containerColor = unselectedContainerColor,
                    contentColor = unselectedContentColor,
                    checkedContainerColor = accentColor,
                    checkedContentColor = onAccentColor
                )
            ) {
                optionContent(option, isSelected)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTemplateBadge(
    iconName: String,
    accentColor: Color,
    size: Dp = 46.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val isLight = LocalIsLightTheme.current
    val adaptedInk = accentColor.adaptForTextOnSurface(isLight)
    val shape = TemplateVisuals.expressiveShapeFor(iconName)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                accentColor.copy(alpha = if (isLight) 0.16f else 0.24f)
            )
            .border(1.dp, adaptedInk.copy(alpha = if (isLight) 0.40f else 0.52f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TemplateVisuals.iconFor(iconName),
            contentDescription = null,
            tint = adaptedInk,
            modifier = Modifier.size(iconSize)
        )
    }
}

enum class CalarmTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Today),
    TEMPLATES("Templates", Icons.Rounded.Layers),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

@Composable
fun FloatingGlassNavBar(
    selectedTab: CalarmTab,
    onSelectTab: (CalarmTab) -> Unit,
    onQuickAction: (() -> Unit)? = null,
    quickActionIcon: ImageVector = Icons.Rounded.Add,
    quickActionDescription: String = "Quick action",
    modifier: Modifier = Modifier
) {
    FloatingGlassDock(
        selectedTab = selectedTab,
        onSelectTab = onSelectTab,
        onQuickAction = onQuickAction,
        quickActionIcon = quickActionIcon,
        quickActionDescription = quickActionDescription,
        modifier = modifier
    )
}

@Composable
fun FloatingGlassDock(
    selectedTab: CalarmTab,
    onSelectTab: (CalarmTab) -> Unit,
    onQuickAction: (() -> Unit)? = null,
    quickActionIcon: ImageVector = Icons.Rounded.Add,
    quickActionDescription: String = "Quick action",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val adaptive = LocalCalarmAdaptive.current
    val isNarrow = adaptive.isNarrowCompact
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)

    val spatialFloatSpec = calarmFastSpatialSpec<Float>()
    val spatialDpSpec = calarmFastSpatialSpec<Dp>()
    val effectsColorSpec = calarmFastEffectsSpec<Color>()
    val slotHeight = if (isNarrow) 52.dp else 56.dp

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = if (isNarrow) 12.dp else 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .hazeGlassContainer(mergeDistance = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassSurface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(32.dp),
            role = GlassSurfaceRole.CHROME,
            borderAlpha = 0.36f,
            clearGlass = true
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                val tabs = CalarmTab.entries
                val slotWidth = maxWidth / tabs.size
                val indicatorOffsetState = animateDpAsState(
                    targetValue = slotWidth * selectedTab.ordinal,
                    animationSpec = spatialDpSpec,
                    label = "navIndicatorOffset"
                )

                Box(
                    modifier = Modifier
                        .graphicsLayer { translationX = indicatorOffsetState.value.toPx() }
                        .width(slotWidth)
                        .height(slotHeight)
                        .clip(RoundedCornerShape(26.dp))
                        .background(accent.copy(alpha = if (isLight) 0.16f else 0.24f))
                        .border(
                            width = 0.75.dp,
                            color = adaptedAccent.copy(alpha = if (isLight) 0.28f else 0.38f),
                            shape = RoundedCornerShape(26.dp)
                        )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val pressScaleState = animateFloatAsState(
                            targetValue = if (isPressed && !reducedMotion) 0.94f else 1f,
                            animationSpec = spatialFloatSpec,
                            label = "navPressScale"
                        )
                        val iconScaleState = animateFloatAsState(
                            targetValue = if (isSelected && !reducedMotion) 1.06f else 1f,
                            animationSpec = spatialFloatSpec,
                            label = "navIconScale"
                        )
                        val iconTintState = animateColorAsState(
                            targetValue = if (isSelected) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = effectsColorSpec,
                            label = "navIconTint"
                        )
                        val labelColorState = animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = effectsColorSpec,
                            label = "navLabelColor"
                        )
                        val iconPainter = rememberVectorPainter(tab.icon)
                        val labelStyle = if (isSelected) {
                            MaterialTheme.typography.labelSmallEmphasized
                        } else {
                            MaterialTheme.typography.labelSmall
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(slotHeight)
                                .graphicsLayer {
                                    val s = pressScaleState.value
                                    scaleX = s
                                    scaleY = s
                                }
                                .clip(RoundedCornerShape(26.dp))
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelectTab(tab)
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isNarrow) 20.dp else 21.dp)
                                    .graphicsLayer {
                                        val s = iconScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .drawBehind {
                                        with(iconPainter) {
                                            draw(
                                                size = size,
                                                colorFilter = ColorFilter.tint(iconTintState.value)
                                            )
                                        }
                                    }
                            )
                            Spacer(Modifier.height(2.dp))
                            BasicText(
                                text = tab.label,
                                style = labelStyle,
                                color = { labelColorState.value },
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = onQuickAction != null,
            enter = if (reducedMotion) EnterTransition.None else expandHorizontally(
                animationSpec = calarmFastSpatialSpec()
            ) + scaleIn(
                initialScale = 0.85f,
                animationSpec = calarmFastSpatialSpec()
            ) + fadeIn(calarmFastEffectsSpec()),
            exit = if (reducedMotion) ExitTransition.None else shrinkHorizontally(
                animationSpec = calarmFastSpatialSpec()
            ) + scaleOut(
                targetScale = 0.85f,
                animationSpec = calarmFastSpatialSpec()
            ) + fadeOut(calarmFastEffectsSpec())
        ) {
            val action = onQuickAction ?: return@AnimatedVisibility
            val orbInteraction = remember { MutableInteractionSource() }
            val orbPressed by orbInteraction.collectIsPressedAsState()
            val orbScaleState = animateFloatAsState(
                targetValue = if (orbPressed && !reducedMotion) 0.92f else 1f,
                animationSpec = spatialFloatSpec,
                label = "orbPressScale"
            )
            val fabSize = if (isNarrow) 52.dp else 56.dp

            LiquidGlassSurface(
                modifier = Modifier
                    .size(fabSize)
                    .graphicsLayer {
                        val s = orbScaleState.value
                        scaleX = s
                        scaleY = s
                    }
                    .clickable(
                        interactionSource = orbInteraction,
                        indication = null
                    ) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        action()
                    },
                shape = RoundedCornerShape(28.dp),
                tintColor = accent,
                tintAlpha = if (isLight) 0.94f else 0.88f,
                borderAlpha = 0.44f,
                role = GlassSurfaceRole.CHROME,
                contentColor = accent.accessibleInkColor(),
                clearGlass = false
            ) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = quickActionIcon,
                        contentDescription = quickActionDescription,
                        tint = accent.accessibleInkColor(),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CompactLandscapeSideDock(
    selectedTab: CalarmTab,
    onSelectTab: (CalarmTab) -> Unit,
    onQuickAction: (() -> Unit)? = null,
    quickActionIcon: ImageVector = Icons.Rounded.Add,
    quickActionDescription: String = "Quick action",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val spatialFloatSpec = calarmFastSpatialSpec<Float>()
    val effectsColorSpec = calarmFastEffectsSpec<Color>()

    LiquidGlassSurface(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
            .width(68.dp),
        shape = RoundedCornerShape(28.dp),
        role = GlassSurfaceRole.CHROME,
        borderAlpha = 0.36f,
        clearGlass = true
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (onQuickAction != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(accent)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickAction()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = quickActionIcon,
                        contentDescription = quickActionDescription,
                        tint = accent.accessibleInkColor(),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            CalarmTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScaleState = animateFloatAsState(
                    targetValue = if (isPressed && !reducedMotion) 0.92f else 1f,
                    animationSpec = spatialFloatSpec,
                    label = "compactSideDockPress"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        accent.copy(alpha = if (isLight) 0.18f else 0.26f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = effectsColorSpec,
                    label = "compactSideDockBg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (isSelected) {
                        adaptedAccent.copy(alpha = if (isLight) 0.30f else 0.40f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = effectsColorSpec,
                    label = "compactSideDockBorder"
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = effectsColorSpec,
                    label = "compactSideDockTint"
                )

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            val s = pressScaleState.value
                            scaleX = s
                            scaleY = s
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillBg)
                        .border(0.75.dp, pillBorder, RoundedCornerShape(16.dp))
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalarmNavigationRail(
    selectedTab: CalarmTab,
    onSelectTab: (CalarmTab) -> Unit,
    onQuickAction: (() -> Unit)? = null,
    quickActionIcon: ImageVector = Icons.Rounded.Add,
    quickActionDescription: String = "Quick action",
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val spatialFloatSpec = calarmFastSpatialSpec<Float>()
    val effectsColorSpec = calarmFastEffectsSpec<Color>()

    LiquidGlassSurface(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(88.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CHROME,
        borderAlpha = 0.34f,
        clearGlass = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onQuickAction != null) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickAction()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = quickActionIcon,
                        contentDescription = quickActionDescription,
                        tint = accent.accessibleInkColor(),
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            CalarmTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val pressScale by animateFloatAsState(
                    targetValue = if (isPressed && !reducedMotion) 0.94f else 1f,
                    animationSpec = spatialFloatSpec,
                    label = "railPress"
                )
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        accent.copy(alpha = if (isLight) 0.18f else 0.26f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = effectsColorSpec,
                    label = "railBg"
                )
                val pillBorder by animateColorAsState(
                    targetValue = if (isSelected) {
                        adaptedAccent.copy(alpha = if (isLight) 0.28f else 0.38f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = effectsColorSpec,
                    label = "railBorder"
                )
                val tint by animateColorAsState(
                    targetValue = if (isSelected) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = effectsColorSpec,
                    label = "railTint"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = effectsColorSpec,
                    label = "railLabel"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .graphicsLayer {
                            scaleX = pressScale
                            scaleY = pressScale
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillBg)
                        .border(0.75.dp, pillBorder, RoundedCornerShape(20.dp))
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelSmallEmphasized
                        } else {
                            MaterialTheme.typography.labelSmall
                        },
                        color = labelColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CalarmWideNavigationRail(
    selectedTab: CalarmTab,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSelectTab: (CalarmTab) -> Unit,
    onQuickAction: (() -> Unit)? = null,
    quickActionIcon: ImageVector = Icons.Rounded.Add,
    quickActionLabel: String = "Quick Schedule",
    quickActionDescription: String = "Quick action",
    footerContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val railWidth by animateDpAsState(
        targetValue = if (expanded) 228.dp else 88.dp,
        animationSpec = calarmFastSpatialSpec(),
        label = "wideRailWidth"
    )
    val spatialFloatSpec = calarmFastSpatialSpec<Float>()
    val effectsColorSpec = calarmFastEffectsSpec<Color>()
    val effectsFloatSpec = calarmFastEffectsSpec<Float>()

    LiquidGlassSurface(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(railWidth)
            .fillMaxHeight(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CHROME,
        borderAlpha = 0.34f,
        clearGlass = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (expanded) Arrangement.SpaceBetween else Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedVisibility(
                    visible = expanded,
                    enter = if (reducedMotion) EnterTransition.None else expandHorizontally(
                        animationSpec = calarmDefaultSpatialSpec()
                    ) + fadeIn(effectsFloatSpec),
                    exit = if (reducedMotion) ExitTransition.None else shrinkHorizontally(
                        animationSpec = calarmFastSpatialSpec()
                    ) + fadeOut(effectsFloatSpec)
                ) {
                    Text(
                        text = "Calarm",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleExpanded()
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    AnimatedContent(
                        targetState = expanded,
                        transitionSpec = {
                            if (reducedMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                (fadeIn(effectsFloatSpec) + scaleIn(initialScale = 0.8f, animationSpec = spatialFloatSpec))
                                    .togetherWith(fadeOut(effectsFloatSpec) + scaleOut(targetScale = 0.8f, animationSpec = spatialFloatSpec))
                            }
                        },
                        label = "wideRailToggleIcon"
                    ) { isExpanded ->
                        Icon(
                            imageVector = if (isExpanded) Icons.Rounded.ChevronLeft else Icons.Rounded.Menu,
                            contentDescription = if (isExpanded) "Collapse navigation rail" else "Expand navigation rail",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            if (onQuickAction != null) {
                Row(
                    modifier = Modifier
                        .then(if (expanded) Modifier.fillMaxWidth() else Modifier.size(56.dp))
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(accent)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickAction()
                        }
                        .padding(horizontal = if (expanded) 16.dp else 0.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = quickActionIcon,
                        contentDescription = if (expanded) null else quickActionDescription,
                        tint = accent.accessibleInkColor(),
                        modifier = Modifier.size(22.dp)
                    )
                    AnimatedVisibility(
                        visible = expanded,
                        enter = if (reducedMotion) EnterTransition.None else expandHorizontally(
                            animationSpec = calarmDefaultSpatialSpec()
                        ) + fadeIn(effectsFloatSpec),
                        exit = if (reducedMotion) ExitTransition.None else shrinkHorizontally(
                            animationSpec = calarmFastSpatialSpec()
                        ) + fadeOut(effectsFloatSpec)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = quickActionLabel,
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = accent.accessibleInkColor(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = if (expanded) Alignment.Start else Alignment.CenterHorizontally
            ) {
                CalarmTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (isPressed && !reducedMotion) 0.96f else 1f,
                        animationSpec = spatialFloatSpec,
                        label = "wideRailPress"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            accent.copy(alpha = if (isLight) 0.18f else 0.26f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = effectsColorSpec,
                        label = "wideRailBg"
                    )
                    val pillBorder by animateColorAsState(
                        targetValue = if (isSelected) {
                            adaptedAccent.copy(alpha = if (isLight) 0.28f else 0.38f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = effectsColorSpec,
                        label = "wideRailBorder"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = effectsColorSpec,
                        label = "wideRailTint"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = effectsColorSpec,
                        label = "wideRailLabel"
                    )

                    AnimatedContent(
                        targetState = expanded,
                        transitionSpec = {
                            if (reducedMotion) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                fadeIn(effectsFloatSpec) togetherWith fadeOut(effectsFloatSpec)
                            }
                        },
                        label = "wideRailTabLayout"
                    ) { isExpanded ->
                        if (isExpanded) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .graphicsLayer {
                                        scaleX = pressScale
                                        scaleY = pressScale
                                    }
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(pillBg)
                                    .border(0.75.dp, pillBorder, RoundedCornerShape(20.dp))
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    }
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(tab)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = tab.label,
                                    style = if (isSelected) {
                                        MaterialTheme.typography.titleMediumEmphasized
                                    } else {
                                        MaterialTheme.typography.titleMedium
                                    },
                                    color = labelColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .graphicsLayer {
                                        scaleX = pressScale
                                        scaleY = pressScale
                                    }
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(pillBg)
                                    .border(0.75.dp, pillBorder, RoundedCornerShape(20.dp))
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    }
                                    .clickable(
                                        interactionSource = interactionSource,
                                        indication = null
                                    ) {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectTab(tab)
                                        }
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = tint,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = tab.label,
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelSmallEmphasized
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    color = labelColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded && footerContent != null,
                enter = if (reducedMotion) EnterTransition.None else expandVertically(
                    animationSpec = calarmDefaultSpatialSpec()
                ) + fadeIn(effectsFloatSpec),
                exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                    animationSpec = calarmFastSpatialSpec()
                ) + fadeOut(effectsFloatSpec)
            ) {
                if (footerContent != null) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        footerContent()
                    }
                }
            }
        }
    }
}

@Composable
fun NextUpMiniBar(
    nextInstance: ResolvedAlarmInstance,
    countdownText: String,
    countdownProgress: Float,
    formattedTime: String,
    defaultDelayMinutes: Int,
    onQuickDelay: () -> Unit,
    onOpenDelaySheet: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    surfaceRole: GlassSurfaceRole = GlassSurfaceRole.CHROME
) {
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val semanticColors = LocalCalarmColors.current
    val policy = nextInstance.effectivePolicy
    val tier = policy.tier
    val tierColors = semanticColors.forResolvedPolicy(
        tier = tier,
        profileId = policy.priorityProfileId,
        profileAccentArgb = policy.priorityProfileAccentArgb
    )
    val accent = Color(nextInstance.template.accentColorArgb)
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)

    LiquidGlassSurface(
        modifier = modifier
            .padding(horizontal = if (compact) 0.dp else 16.dp)
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenDelaySheet()
            },
        shape = RoundedCornerShape(if (compact) 22.dp else 26.dp),
        role = surfaceRole,
        borderAlpha = 0.34f,
        accentRimColor = if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) tierColors.accent else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = if (compact) 9.dp else 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!compact) {
                    ExpressiveTemplateBadge(
                        iconName = if (nextInstance.effectivePolicy.alertMode == AlertMode.VIBRATE_ONLY) "vibrate" else nextInstance.template.iconName,
                        accentColor = accent,
                        size = 40.dp,
                        iconSize = 19.dp
                    )
                    Spacer(Modifier.width(12.dp))
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = nextInstance.item.title,
                            style = if (compact) {
                                MaterialTheme.typography.titleSmallEmphasized
                            } else {
                                MaterialTheme.typography.titleMediumEmphasized
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!compact) {
                            PriorityBadge(
                                tier = tier,
                                compact = true,
                                customLabel = policy.priorityProfileName,
                                customColors = tierColors
                            )
                        }
                    }
                    Text(
                        text = if (compact) {
                            "$formattedTime · $countdownText"
                        } else {
                            "$formattedTime · $countdownText · ${nextInstance.template.name}"
                        },
                        style = if (compact) MaterialTheme.typography.labelSmall else MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = if (compact) 40.dp else 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(tierColors.container)
                        .border(1.dp, tierColors.border, RoundedCornerShape(16.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickDelay()
                        }
                        .padding(horizontal = if (compact) 9.dp else 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreTime,
                        contentDescription = "Delay by $defaultDelayMinutes minutes",
                        tint = tierColors.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "+${defaultDelayMinutes}m",
                        style = if (compact) {
                            MaterialTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelLargeEmphasized
                        },
                        color = tierColors.onContainer
                    )
                }
            }

            LinearProgressIndicator(
                progress = { countdownProgress.coerceIn(0.04f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) 6.dp else 5.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (tier == PriorityTier.LOW) adaptedAccent else tierColors.accent,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
            )
        }
    }
}

@Composable
fun DelaySplitButton(
    defaultMinutes: Int,
    accentColor: Color,
    onDelay: (minutes: Int) -> Unit,
    onOpenAdvancedDelay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val isLight = LocalIsLightTheme.current
    val semanticColors = LocalCalarmColors.current
    val haptics = LocalHapticFeedback.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    val chevronRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = calarmFastSpatialSpec(),
        label = "splitChevron"
    )

    val buttonColors = ButtonDefaults.buttonColors(
        containerColor = adaptedAccent.copy(alpha = if (isLight) 0.14f else 0.22f),
        contentColor = MaterialTheme.colorScheme.onSurface
    )

    Box(modifier = modifier) {
        SplitButtonLayout(
            leadingButton = {
                SplitButtonDefaults.LeadingButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDelay(defaultMinutes)
                    },
                    colors = buttonColors,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreTime,
                        contentDescription = null,
                        tint = adaptedAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Delay +${defaultMinutes}m",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = menuExpanded,
                    onCheckedChange = { expanded ->
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = expanded
                    },
                    colors = buttonColors
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "More delay options",
                        tint = adaptedAccent,
                        modifier = Modifier
                            .size(SplitButtonDefaults.TrailingIconSize)
                            .graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            }
        )

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            offset = DpOffset(0.dp, 6.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, semanticColors.hairlineBorder),
            shape = RoundedCornerShape(22.dp)
        ) {
            listOf(5, 10, 15, 30, 60).forEach { mins ->
                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    text = {
                        Text(
                            text = if (mins == 60) "Delay +1 hour" else "Delay +$mins min",
                            style = MaterialTheme.typography.bodyMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        menuExpanded = false
                        onDelay(mins)
                    }
                )
            }
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                color = semanticColors.hairlineBorder
            )
            DropdownMenuItem(
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = adaptedAccent,
                        modifier = Modifier.size(18.dp)
                    )
                },
                text = {
                    Text(
                        text = "Cascade shift / custom…",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = adaptedAccent,
                        fontWeight = FontWeight.Bold
                    )
                },
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    menuExpanded = false
                    onOpenAdvancedDelay()
                }
            )
        }
    }
}

object TemplateVisuals {
    val iconChoices: List<Pair<String, ImageVector>> = listOf(
        "work" to Icons.Rounded.WorkOutline,
        "weekend" to Icons.Rounded.Weekend,
        "study" to Icons.AutoMirrored.Rounded.MenuBook,
        "fitness" to Icons.Rounded.FitnessCenter,
        "medication" to Icons.Rounded.Medication,
        "travel" to Icons.Rounded.FlightTakeoff,
        "sun" to Icons.Rounded.WbSunny,
        "moon" to Icons.Rounded.Bedtime,
        "schedule" to Icons.Rounded.Schedule
    )

    val accentSwatchEntries: List<Pair<Long, String>> = listOf(
        0xFF5B7FFF to "Cobalt",
        0xFF8B6EFF to "Violet",
        0xFFE85D75 to "Coral Rose",
        0xFFE8864A to "Warm Amber",
        0xFF1FBF92 to "Emerald Mint",
        0xFF28A9D9 to "Sky Cyan",
        0xFFD9A62E to "Ochre Gold"
    )

    val accentSwatches: List<Long> = accentSwatchEntries.map { it.first }

    fun swatchName(argb: Long): String =
        accentSwatchEntries.firstOrNull { it.first == argb }?.second ?: "Custom accent"

    fun iconFor(name: String): ImageVector = when (name) {
        "vibrate" -> Icons.Rounded.Vibration
        else -> iconChoices.firstOrNull { it.first == name }?.second ?: Icons.Rounded.Schedule
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    fun expressiveShapeFor(iconName: String): Shape = when (iconName) {
        "work" -> MaterialShapes.Cookie4Sided.toShape()
        "weekend" -> MaterialShapes.Sunny.toShape()
        "study" -> MaterialShapes.Arch.toShape()
        "fitness" -> MaterialShapes.SoftBurst.toShape()
        "medication" -> MaterialShapes.Clover4Leaf.toShape()
        "travel" -> MaterialShapes.Gem.toShape()
        "sun" -> MaterialShapes.Cookie9Sided.toShape()
        "moon" -> MaterialShapes.Flower.toShape()
        "vibrate" -> MaterialShapes.Cookie6Sided.toShape()
        else -> MaterialShapes.Slanted.toShape()
    }
}
