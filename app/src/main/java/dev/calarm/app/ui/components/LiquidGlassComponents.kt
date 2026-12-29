package dev.calarm.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Weekend
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

/**
 * BitChord-inspired frosted Liquid Glass surface with specular rim lighting.
 * Automatically adapts between Haze Liquid Glass, Soft Blur, and Solid Material 3 Expressive.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(26.dp),
    tintColor: Color = Color(0xFF141A2D),
    tintAlpha: Float = 0.56f,
    borderAlpha: Float = 0.24f,
    blurRadius: Dp = 22.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val hazeState = LocalHazeState.current
    val blurQuality = LocalBlurQuality.current

    val glassStyle = remember(shape) {
        GlassStyle.regular.then {
            shape(shape)
        }
    }
    val softBlurStyle = remember(blurRadius) {
        HazeBlurStyle {
            blurRadius(blurRadius)
        }
    }

    val effectModifier = when (blurQuality) {
        BlurQuality.LIQUID_GLASS -> Modifier
            .clip(shape)
            .hazeGlass(
                input = HazeInput.Sources(hazeState),
                style = glassStyle
            )
            .background(tintColor.copy(alpha = tintAlpha * 0.72f))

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

    val rimBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = borderAlpha),
            Color.White.copy(alpha = borderAlpha * 0.25f),
            Color.White.copy(alpha = borderAlpha * 0.55f)
        )
    )

    Box(
        modifier = modifier
            .then(effectModifier)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
        content = content
    )
}

enum class CalarmTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Today),
    TEMPLATES("Templates", Icons.Rounded.Layers),
    CALENDAR("Calendar", Icons.Rounded.CalendarMonth),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

/**
 * Floating Liquid Glass navigation pill inspired by BitChord's frosted bottom dock.
 */
@Composable
fun FloatingGlassNavBar(
    selectedTab: CalarmTab,
    onSelectTab: (CalarmTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    LiquidGlassSurface(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        tintColor = Color(0xFF101526),
        tintAlpha = 0.68f,
        borderAlpha = 0.28f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CalarmTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val pillBg by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                    } else {
                        Color.Transparent
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navPillBg"
                )
                val iconTint by animateColorAsState(
                    targetValue = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "navTint"
                )
                val horizontalPad by animateDpAsState(
                    targetValue = if (selected) 16.dp else 12.dp,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "navPad"
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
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
                        modifier = Modifier.size(22.dp)
                    )
                    if (selected) {
                        Spacer(Modifier.width(7.dp))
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

/**
 * Floating "Next Up" Glass Mini-Bar inspired by BitChord's floating mini-player.
 * Displays live countdown to the next scheduled alarm/reminder with a one-tap quick delay pill.
 */
@Composable
fun NextUpMiniBar(
    nextInstance: ResolvedAlarmInstance,
    countdownText: String,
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
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onOpenDelaySheet()
            },
        shape = RoundedCornerShape(24.dp),
        tintColor = Color(0xFF141B30),
        tintAlpha = 0.72f,
        borderAlpha = 0.30f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (nextInstance.item.alertMode == AlertMode.VIBRATE_ONLY) {
                        Icons.Rounded.Vibration
                    } else {
                        Icons.Rounded.Alarm
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = nextInstance.item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.20f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickDelay()
                    }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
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
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

/**
 * Expressive Split Delay Button: primary half delays immediately by default minutes;
 * trailing chevron opens quick options (+5m, +10m, +15m, +30m, +1h, or Cascade Shift sheet).
 */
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

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                    .background(accentColor.copy(alpha = 0.20f))
                    .border(
                        1.dp,
                        accentColor.copy(alpha = 0.42f),
                        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 6.dp, bottomEnd = 6.dp)
                    )
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDelay(defaultMinutes)
                    }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreTime,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Delay +${defaultMinutes}m",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp))
                    .background(accentColor.copy(alpha = 0.20f))
                    .border(
                        1.dp,
                        accentColor.copy(alpha = 0.42f),
                        RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp, topEnd = 16.dp, bottomEnd = 16.dp)
                    )
                    .clickable { menuExpanded = true }
                    .padding(horizontal = 7.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "More delay options",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false },
            containerColor = Color(0xFF1A2036)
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
                        text = "Custom / Cascade Shift...",
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold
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
        "study" to Icons.Rounded.MenuBook,
        "fitness" to Icons.Rounded.FitnessCenter,
        "medication" to Icons.Rounded.Medication,
        "travel" to Icons.Rounded.FlightTakeoff,
        "sun" to Icons.Rounded.WbSunny,
        "moon" to Icons.Rounded.Bedtime,
        "schedule" to Icons.Rounded.Schedule
    )

    val accentSwatches: List<Long> = listOf(
        0xFF6B8AFF, // Cobalt Glow
        0xFF9F7BFF, // Electric Violet
        0xFFFF7A90, // Coral Rose
        0xFFFF9B63, // Dawn Amber
        0xFF4CD4A9, // Mint Aurora
        0xFF4CC9F0, // Glacier Cyan
        0xFFF6C453  // Solar Gold
    )

    fun iconFor(name: String): ImageVector =
        iconChoices.firstOrNull { it.first == name }?.second ?: Icons.Rounded.Schedule
}
