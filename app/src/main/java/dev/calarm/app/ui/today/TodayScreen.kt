package dev.calarm.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.DelaySplitButton
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.TemplateVisuals
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    state: CalarmUiState,
    needsExactAlarmPermission: Boolean,
    needsNotificationPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onDelayInstance: (ResolvedAlarmInstance, Int, Boolean) -> Unit,
    onSkipInstance: (ResolvedAlarmInstance) -> Unit,
    onRestoreInstance: (ResolvedAlarmInstance) -> Unit,
    onToggleItemEnabled: (String, Boolean) -> Unit,
    onOpenTemplate: (String) -> Unit,
    onOpenDelaySheet: (ResolvedAlarmInstance) -> Unit,
    modifier: Modifier = Modifier
) {
    val dateLabel = remember(state.now.toLocalDate()) {
        state.now.toLocalDate().format(DateTimeFormatter.ofPattern("EEEE, MMM d"))
    }
    val bottomClearance = if (state.nextUpcoming != null) 186.dp else 112.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = dateLabel.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Today's Flow",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // Permission Health Banner (only if needed)
        if (needsExactAlarmPermission || needsNotificationPermission) {
            item(key = "permission_banner") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tintColor = Color(0xFF2B1C1E),
                    tintAlpha = 0.72f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFFFFB74D),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable reliable alarms",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Grant notifications & exact alarms so Calarm rings on time.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = onRequestPermissions) {
                            Text("Fix", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Active Templates Ribbon
        item(key = "active_templates") {
            if (state.todayTemplates.isEmpty()) {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No template scheduled today",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Enable a template in the Templates tab or pin one to today in Calendar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.todayTemplates, key = { it.id }) { tpl ->
                        val accent = Color(tpl.accentColorArgb)
                        LiquidGlassSurface(
                            modifier = Modifier.clickable { onOpenTemplate(tpl.id) },
                            shape = RoundedCornerShape(20.dp),
                            tintColor = Color(0xFF151C32),
                            tintAlpha = 0.64f
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = TemplateVisuals.iconFor(tpl.iconName),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = tpl.name,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = if (tpl.isOverlay) "Overlay • ${tpl.items.count { it.isEnabled }} items"
                                        else "Active • ${tpl.items.count { it.isEnabled }} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chronological Timeline Cards
        if (state.todayInstances.isNotEmpty()) {
            items(state.todayInstances, key = { it.instanceKey }) { instance ->
                val isPast = instance.effectiveTime.isBefore(state.now) && !instance.isSkipped
                TimelineAlarmCard(
                    instance = instance,
                    formattedEffective = state.formatTime(instance.effectiveTime),
                    formattedOriginal = state.formatTime(instance.originalTime),
                    isPast = isPast,
                    defaultDelayMin = state.preferences.defaultQuickDelayMinutes,
                    onDelay = { mins -> onDelayInstance(instance, mins, false) },
                    onOpenAdvancedDelay = { onOpenDelaySheet(instance) },
                    onSkip = { onSkipInstance(instance) },
                    onRestore = { onRestoreInstance(instance) },
                    onToggleEnabled = { enabled -> onToggleItemEnabled(instance.item.id, enabled) }
                )
            }
        }
    }
}

@Composable
private fun TimelineAlarmCard(
    instance: ResolvedAlarmInstance,
    formattedEffective: String,
    formattedOriginal: String,
    isPast: Boolean,
    defaultDelayMin: Int,
    onDelay: (Int) -> Unit,
    onOpenAdvancedDelay: () -> Unit,
    onSkip: () -> Unit,
    onRestore: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val accent = Color(instance.template.accentColorArgb)
    val cardAlpha = when {
        instance.isSkipped -> 0.52f
        isPast -> 0.62f
        else -> 1f
    }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(cardAlpha)
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioLowBouncy)),
        shape = RoundedCornerShape(26.dp),
        tintColor = Color(0xFF141A2E),
        tintAlpha = 0.60f,
        borderAlpha = if (instance.isDelayed || instance.isSnoozed) 0.42f else 0.22f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Time & Shift Display
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = formattedEffective,
                            style = MaterialTheme.typography.displayMedium.copy(
                                textDecoration = if (instance.isSkipped) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (instance.isDelayed || instance.isSnoozed) {
                            Text(
                                text = formattedOriginal,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = instance.item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (instance.item.note.isNotBlank()) {
                        Text(
                            text = instance.item.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Switch(
                    checked = instance.item.isEnabled && !instance.isSkipped,
                    onCheckedChange = { checked ->
                        if (instance.isSkipped && checked) {
                            onRestore()
                        } else {
                            onToggleEnabled(checked)
                        }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF070A14),
                        checkedTrackColor = accent
                    )
                )
            }

            // Badges Row (Type, Vibrate-Only, Template, Delayed/Snoozed/Skipped)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = if (instance.item.entryType == EntryType.ALARM) "Alarm" else "Reminder",
                    icon = if (instance.item.entryType == EntryType.ALARM) Icons.Rounded.Alarm else Icons.Rounded.NotificationsNone,
                    color = accent
                )

                if (instance.item.alertMode == AlertMode.VIBRATE_ONLY) {
                    StatusPill(
                        text = "Vibrate Only",
                        icon = Icons.Rounded.Vibration,
                        color = Color(0xFF4CD4A9)
                    )
                } else if (instance.item.alertMode == AlertMode.SOUND_ONLY) {
                    StatusPill(
                        text = "Sound Only",
                        icon = Icons.Rounded.VolumeOff,
                        color = Color(0xFFFFB74D)
                    )
                }

                if (instance.isDelayed) {
                    StatusPill(
                        text = "+${instance.delayMinutes}m delayed",
                        icon = Icons.Rounded.FastForward,
                        color = Color(0xFFF6C453)
                    )
                } else if (instance.isSnoozed) {
                    StatusPill(
                        text = "Snoozed",
                        icon = Icons.Rounded.FastForward,
                        color = Color(0xFFFF7A90)
                    )
                } else if (instance.isSkipped) {
                    StatusPill(
                        text = "Skipped today",
                        icon = Icons.Rounded.SkipNext,
                        color = Color(0xFFB3BDDA)
                    )
                }
            }

            // Action Bar: Delay Split Button + Skip / Restore
            AnimatedVisibility(visible = !isPast || instance.isSkipped || instance.isDelayed) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!instance.isSkipped) {
                        DelaySplitButton(
                            defaultMinutes = defaultDelayMin,
                            accentColor = accent,
                            onDelay = onDelay,
                            onOpenAdvancedDelay = onOpenAdvancedDelay
                        )
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (instance.isSkipped || instance.isDelayed || instance.isSnoozed) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable(onClick = onRestore)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Restore,
                                    contentDescription = "Reset",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (!instance.isSkipped) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .clickable(onClick = onSkip)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "Skip today",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Skip",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DelayOptionsSheet(
    instance: ResolvedAlarmInstance,
    formattedCurrentTime: String,
    onDismiss: () -> Unit,
    onApplyDelay: (minutes: Int, cascadeTemplate: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var cascadeTemplate by remember { mutableStateOf(false) }
    val accent = Color(instance.template.accentColorArgb)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF13182A),
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Delay \"${instance.item.title}\"",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Text(
                    text = "Currently at $formattedCurrentTime • ${instance.template.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Quick Delay Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5, 10, 15, 30, 60).forEach { mins ->
                    val selected = selectedMinutes == mins
                    FilterChip(
                        selected = selected,
                        onClick = { selectedMinutes = mins },
                        label = {
                            Text(if (mins == 60) "+1h" else "+${mins}m")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.28f),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Custom fine-tune row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Custom delay", style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextButton(onClick = { selectedMinutes = (selectedMinutes - 5).coerceAtLeast(1) }) {
                        Text("-5m", color = accent, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "+${selectedMinutes} min",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    TextButton(onClick = { selectedMinutes = (selectedMinutes + 5).coerceAtMost(240) }) {
                        Text("+5m", color = accent, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Cascade Template Shift Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(accent.copy(alpha = 0.12f))
                    .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(20.dp))
                    .clickable { cascadeTemplate = !cascadeTemplate }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cascade shift template",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Also push all remaining items in \"${instance.template.name}\" today by +${selectedMinutes}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = cascadeTemplate,
                    onCheckedChange = { cascadeTemplate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF070A14),
                        checkedTrackColor = accent
                    )
                )
            }

            Button(
                onClick = {
                    onApplyDelay(selectedMinutes, cascadeTemplate)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = Color(0xFF070A14)
                )
            ) {
                Text(
                    text = if (cascadeTemplate) "Shift Template by +${selectedMinutes}m"
                    else "Delay by +${selectedMinutes}m",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
