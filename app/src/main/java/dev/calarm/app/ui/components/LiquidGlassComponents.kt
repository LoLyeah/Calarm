package dev.calarm.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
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
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.ui.theme.LocalBlurQuality
import dev.calarm.app.ui.theme.LocalHazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.glass.hazeGlassContainer

/**
 * Refractive Liquid Glass container with specular rim lighting and inner highlight sheen.
 * Adapts cleanly across Liquid Glass (Haze optical refraction), Soft Blur, and Solid Material 3 Expressive.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    tintColor: Color = Color(0xFF131A2E),
    tintAlpha: Float = 0.50f,
    borderAlpha: Float = 0.30f,
    blurRadius: Dp = 22.dp,
    clearGlass: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val blurQuality = LocalBlurQuality.current

    val glassStyle = remember(shape, clearGlass) {
        val base = if (clearGlass) GlassStyle.clear else GlassStyle.regular
        base.then { shape(shape) }
    }
    val softBlurStyle = remember(blurRadius) {
        HazeBlurStyle { blurRadius(blurRadius) }
    }

    val effectModifier = when (blurQuality) {
        BlurQuality.LIQUID_GLASS -> Modifier
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle
            )
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.08f),
                        tintColor.copy(alpha = tintAlpha * 0.65f),
                        tintColor.copy(alpha = tintAlpha * 0.80f)
                    )
                )
            )

        BlurQuality.SOFT_BLUR -> Modifier
            .clip(shape)
            .hazeBlur(
                input = HazeInput.Sources(hazeState),
                style = softBlurStyle
            )
            .background(tintColor.copy(alpha = tintAlpha))

        BlurQuality.SOLID_MATERIAL -> Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f))
    }

    val specularRim = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = borderAlpha * 1.25f),
            Color.White.copy(alpha = borderAlpha * 0.22f),
            Color.White.copy(alpha = borderAlpha * 0.62f)
        )
    )

    Box(
        modifier = modifier
            .then(effectModifier)
            .border(width = 1.dp, brush = specularRim, shape = shape),
        content = content
    )
}

/**
 * Material 3 Expressive organic shape badge tinted with a luminous glass edge.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveTemplateBadge(
    iconName: String,
    accentColor: Color,
    size: Dp = 46.dp,
    iconSize: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val shape = TemplateVisuals.expressiveShapeFor(iconName)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.36f),
                        accentColor.copy(alpha = 0.18f)
                    )
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.55f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = TemplateVisuals.iconFor(iconName),
            contentDescription = null,
            tint = accentColor,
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

/**
 * Proximity-merging Liquid Glass Navigation Dock + Expressive Quick Action Orb.
 * Uses Haze `hazeGlassContainer` so the nav capsule and floating action orb optically merge.
 */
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
            tintColor = Color(0xFF0E1426),
            tintAlpha = 0.62f,
            borderAlpha = 0.34f,
            clearGlass = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CalarmTab.entries.forEach { tab ->
                    val selected = tab == selectedTab
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) accent.copy(alpha = 0.28f) else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "navPillBg"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "navTint"
                    )
                    val horizontalPad by animateDpAsState(
                        targetValue = if (selected) 14.dp else 11.dp,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "navPad"
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(26.dp))
                            .background(pillBg)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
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
                            modifier = Modifier.size(21.dp)
                        )
                        if (selected) {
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

        if (onQuickAction != null) {
            LiquidGlassSurface(
                modifier = Modifier
                    .size(56.dp)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickAction()
                    },
                shape = RoundedCornerShape(28.dp),
                tintColor = accent,
                tintAlpha = 0.42f,
                borderAlpha = 0.46f,
                clearGlass = true
            ) {
                Box(
                    modifier = Modifier.matchParentSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = quickActionIcon,
                        contentDescription = quickActionDescription,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Floating Liquid Glass "Next Up" capsule with Material 3 Expressive wavy countdown bar
 * and one-tap quick delay action.
 */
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
    val accent = Color(nextInstance.template.accentColorArgb)

    LiquidGlassSurface(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenDelaySheet()
            },
        shape = RoundedCornerShape(26.dp),
        tintColor = Color(0xFF11182C),
        tintAlpha = 0.66f,
        borderAlpha = 0.34f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveTemplateBadge(
                    iconName = if (nextInstance.item.alertMode == AlertMode.VIBRATE_ONLY) "vibrate" else nextInstance.template.iconName,
                    accentColor = accent,
                    size = 40.dp,
                    iconSize = 19.dp
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextInstance.item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$formattedTime • $countdownText • ${nextInstance.template.name}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(8.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(accent.copy(alpha = 0.24f))
                        .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onQuickDelay()
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreTime,
                        contentDescription = "Delay",
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "+${defaultDelayMinutes}m",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                }
            }

            LinearWavyProgressIndicator(
                progress = { countdownProgress.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp),
                color = accent,
                trackColor = Color.White.copy(alpha = 0.12f)
            )
        }
    }
}

/**
 * Native Material 3 Expressive `SplitButtonLayout` for quick delay actions:
 * leading half delays immediately by the default interval; trailing button morphs and opens
 * quick presets (+5m, +10m, +15m, +30m, +1h) and the Cascade Template Shift sheet.
 */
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
    val haptics = LocalHapticFeedback.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (menuExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "splitChevron"
    )

    val buttonColors = ButtonDefaults.buttonColors(
        containerColor = accentColor.copy(alpha = 0.24f),
        contentColor = Color.White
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
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreTime,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Delay +${defaultMinutes}m",
                        style = MaterialTheme.typography.labelLarge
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
                        tint = accentColor,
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
            containerColor = Color(0xFF171E34),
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
                        color = accentColor,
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

    val accentSwatches: List<Long> = listOf(
        0xFF6B8AFF, // Cobalt Glow
        0xFFA78BFA, // Electric Violet
        0xFFFF7A90, // Coral Rose
        0xFFFF9B63, // Dawn Amber
        0xFF4CD4A9, // Mint Aurora
        0xFF4CC9F0, // Glacier Cyan
        0xFFF6C453  // Solar Gold
    )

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
