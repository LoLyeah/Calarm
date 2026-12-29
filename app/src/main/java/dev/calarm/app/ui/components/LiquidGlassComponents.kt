package dev.calarm.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.ui.theme.CalarmMotion
import dev.calarm.app.ui.theme.LocalBlurQuality
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalHazeState
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    tintColor: Color? = null,
    tintAlpha: Float = 0.56f,
    borderAlpha: Float = 0.28f,
    accentRimColor: Color? = null,
    blurRadius: Dp = 22.dp,
    clearGlass: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val blurQuality = LocalBlurQuality.current
    val isLight = LocalIsLightTheme.current
    val semanticColors = LocalCalarmColors.current

    val hasCustomTint = tintColor != null
    val resolvedTint = tintColor ?: if (isLight) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }

    val glassStyle = remember(shape, clearGlass) {
        val base = if (clearGlass) GlassStyle.clear else GlassStyle.regular
        base.then { shape(shape) }
    }
    val softBlurStyle = remember(blurRadius) {
        HazeBlurStyle { blurRadius(blurRadius) }
    }

    val overlayBrush = when {
        isLight && hasCustomTint -> Brush.verticalGradient(
            colors = listOf(
                resolvedTint.copy(alpha = (tintAlpha + 0.08f).coerceIn(0.55f, 0.94f)),
                resolvedTint.copy(alpha = tintAlpha.coerceIn(0.50f, 0.90f))
            )
        )

        isLight -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (tintAlpha + 0.22f).coerceAtMost(0.86f)),
                resolvedTint.copy(alpha = (tintAlpha + 0.12f).coerceAtMost(0.78f))
            )
        )

        hasCustomTint -> Brush.verticalGradient(
            colors = listOf(
                resolvedTint.copy(alpha = (tintAlpha * 0.88f).coerceIn(0.42f, 0.90f)),
                resolvedTint.copy(alpha = tintAlpha.coerceIn(0.48f, 0.94f))
            )
        )

        else -> Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.06f),
                resolvedTint.copy(alpha = tintAlpha * 0.78f),
                resolvedTint.copy(alpha = tintAlpha * 0.90f)
            )
        )
    }

    val effectModifier = when (blurQuality) {
        BlurQuality.LIQUID_GLASS -> Modifier
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle
            )
            .background(overlayBrush)

        BlurQuality.SOFT_BLUR -> Modifier
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = softBlurStyle
            )
            .background(
                when {
                    hasCustomTint -> resolvedTint.copy(alpha = (tintAlpha + 0.10f).coerceAtMost(0.92f))
                    isLight -> resolvedTint.copy(alpha = (tintAlpha + 0.20f).coerceAtMost(0.88f))
                    else -> resolvedTint.copy(alpha = (tintAlpha + 0.12f).coerceAtMost(0.85f))
                }
            )

        BlurQuality.SOLID_MATERIAL -> Modifier
            .clip(shape)
            .background(
                if (hasCustomTint) resolvedTint else MaterialTheme.colorScheme.surfaceContainerHigh
            )
    }

    val borderWidth = if (accentRimColor != null) 1.5.dp else 1.dp
    val specularRim = when {
        accentRimColor != null -> Brush.linearGradient(
            colors = listOf(
                accentRimColor.copy(alpha = if (isLight) 0.60f else 0.72f),
                accentRimColor.copy(alpha = if (isLight) 0.22f else 0.26f),
                accentRimColor.copy(alpha = if (isLight) 0.42f else 0.50f)
            )
        )

        isLight -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.90f),
                semanticColors.hairlineBorder,
                semanticColors.hairlineBorder.copy(alpha = (semanticColors.hairlineBorder.alpha + 0.04f).coerceAtMost(0.22f))
            )
        )

        else -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderAlpha * 1.15f),
                Color.White.copy(alpha = borderAlpha * 0.20f),
                Color.White.copy(alpha = borderAlpha * 0.50f)
            )
        )
    }

    Box(
        modifier = modifier
            .then(effectModifier)
            .border(width = borderWidth, brush = specularRim, shape = shape)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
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
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val accent = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .hazeGlassContainer(mergeDistance = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassSurface(
            modifier = Modifier.weight(1f),
            shape = RoundedCornerShape(34.dp),
            tintAlpha = if (isLight) 0.80f else 0.78f,
            borderAlpha = 0.36f,
            clearGlass = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalarmTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()

                    val pressScaleState = animateFloatAsState(
                        targetValue = if (isPressed && !reducedMotion) 0.94f else 1f,
                        animationSpec = CalarmMotion.PressScaleSpring,
                        label = "navPressScale"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (isSelected) {
                            accent.copy(alpha = if (isLight) 0.16f else 0.24f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(if (reducedMotion) 0 else CalarmMotion.MICRO_COLOR_MS),
                        label = "navPillBg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(if (reducedMotion) 0 else CalarmMotion.MICRO_COLOR_MS),
                        label = "navTint"
                    )
                    val horizontalPad by animateDpAsState(
                        targetValue = if (isSelected) 14.dp else 12.dp,
                        animationSpec = if (reducedMotion) tween(0) else spring(
                            dampingRatio = 0.78f,
                            stiffness = 560f
                        ),
                        label = "navPad"
                    )

                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .graphicsLayer {
                                val s = pressScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(RoundedCornerShape(26.dp))
                            .background(pillBg)
                            .semantics {
                                role = Role.Tab
                                selected = isSelected
                            }
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                            .padding(horizontal = horizontalPad, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                        AnimatedVisibility(
                            visible = isSelected,
                            enter = if (reducedMotion) EnterTransition.None else expandHorizontally(
                                animationSpec = tween(CalarmMotion.TAB_FADE_MS, easing = CalarmMotion.StandardEasing)
                            ) + fadeIn(tween(CalarmMotion.TAB_FADE_MS)),
                            exit = if (reducedMotion) ExitTransition.None else shrinkHorizontally(
                                animationSpec = tween(140, easing = CalarmMotion.StandardEasing)
                            ) + fadeOut(tween(120))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (onQuickAction != null) {
            val orbInteraction = remember { MutableInteractionSource() }
            val orbPressed by orbInteraction.collectIsPressedAsState()
            val orbScaleState = animateFloatAsState(
                targetValue = if (orbPressed && !reducedMotion) 0.92f else 1f,
                animationSpec = CalarmMotion.PressScaleSpring,
                label = "orbPressScale"
            )

            LiquidGlassSurface(
                modifier = Modifier
                    .size(56.dp)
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
                        onQuickAction()
                    },
                shape = RoundedCornerShape(28.dp),
                tintColor = accent,
                tintAlpha = if (isLight) 0.92f else 0.86f,
                borderAlpha = 0.44f,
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
                        modifier = Modifier.size(25.dp)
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

    LiquidGlassSurface(
        modifier = modifier
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 12.dp, top = 12.dp, bottom = 12.dp)
            .width(84.dp)
            .fillMaxHeight(),
        shape = RoundedCornerShape(30.dp),
        tintAlpha = 0.72f,
        borderAlpha = 0.34f,
        clearGlass = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onQuickAction != null) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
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
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) {
                        accent.copy(alpha = if (isLight) 0.18f else 0.26f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = tween(if (reducedMotion) 0 else CalarmMotion.MICRO_COLOR_MS),
                    label = "railBg"
                )
                val tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(pillBg)
                        .semantics {
                            role = Role.Tab
                            selected = isSelected
                        }
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectTab(tab)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NextUpMiniBar(
    nextInstance: ResolvedAlarmInstance,
    countdownText: String,
    countdownProgress: Float,
    formattedTime: String,
    defaultDelayMinutes: Int,
    onQuickDelay: () -> Unit,
    onOpenDelaySheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val tier = nextInstance.effectivePolicy.tier
    val tierColors = LocalCalarmColors.current.forTier(tier)
    val accent = Color(nextInstance.template.accentColorArgb)
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)

    LiquidGlassSurface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenDelaySheet()
            },
        shape = RoundedCornerShape(26.dp),
        tintAlpha = 0.72f,
        borderAlpha = 0.34f,
        accentRimColor = if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) tierColors.accent else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveTemplateBadge(
                    iconName = if (nextInstance.effectivePolicy.alertMode == AlertMode.VIBRATE_ONLY) "vibrate" else nextInstance.template.iconName,
                    accentColor = accent,
                    size = 40.dp,
                    iconSize = 19.dp
                )

                Spacer(Modifier.width(12.dp))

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
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        PriorityBadge(tier = tier, compact = true)
                    }
                    Text(
                        text = "$formattedTime · $countdownText · ${nextInstance.template.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(tierColors.container)
                        .border(1.dp, tierColors.border, RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickDelay()
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreTime,
                        contentDescription = "Delay by $defaultDelayMinutes minutes",
                        tint = tierColors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "+${defaultDelayMinutes}m",
                        style = MaterialTheme.typography.labelLarge,
                        color = tierColors.onContainer
                    )
                }
            }

            if (reducedMotion || tier == PriorityTier.LOW || tier == PriorityTier.MEDIUM) {
                LinearProgressIndicator(
                    progress = { countdownProgress.coerceIn(0.04f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (tier == PriorityTier.LOW) adaptedAccent else tierColors.accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )
            } else {
                LinearWavyProgressIndicator(
                    progress = { countdownProgress.coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp),
                    color = tierColors.accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val adaptedAccent = accentColor.adaptForTextOnSurface(isLight)
    val chevronRotationState = animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = Spring.DampingRatioMediumBouncy),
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
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            trailingButton = {
                SplitButtonDefaults.TrailingButton(
                    checked = menuExpanded,
                    onCheckedChange = { menuExpanded = it },
                    colors = buttonColors
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "More delay options",
                        tint = adaptedAccent,
                        modifier = Modifier
                            .size(SplitButtonDefaults.TrailingIconSize)
                            .graphicsLayer { rotationZ = chevronRotationState.value }
                    )
                }
            }
        )

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(22.dp)
        ) {
            listOf(5, 10, 15, 30, 60).forEach { mins ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = if (mins == 60) "Delay +1 hour" else "Delay +$mins min",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelay(mins)
                    }
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        text = "Cascade shift / custom…",
                        color = adaptedAccent,
                        fontWeight = FontWeight.Bold
                    )
                },
                onClick = {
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
