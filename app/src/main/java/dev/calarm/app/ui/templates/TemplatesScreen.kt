package dev.calarm.app.ui.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.chrisbanes.haze.glass.hazeGlassContainer

@Composable
fun TemplatesScreen(
    state: CalarmUiState,
    onCreateTemplate: () -> Unit,
    onEditTemplate: (AlarmTemplate) -> Unit,
    onToggleTemplate: (String, Boolean) -> Unit,
    onDuplicateTemplate: (AlarmTemplate) -> Unit,
    onDeleteTemplate: (AlarmTemplate) -> Unit,
    onExportTemplate: (AlarmTemplate) -> Unit,
    onExportAll: () -> Unit,
    onOpenImport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bottomClearance = if (state.nextUpcoming != null) 202.dp else 118.dp

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Templates",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(onClick = onCreateTemplate)
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New template",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "New",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }

        // Proximity-merging Liquid Glass Import / Export Capsules
        item(key = "transfer_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hazeGlassContainer(mergeDistance = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenImport),
                    shape = RoundedCornerShape(22.dp),
                    tintAlpha = 0.54f,
                    clearGlass = true
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Import JSON/XML",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = state.templates.isNotEmpty(), onClick = onExportAll),
                    shape = RoundedCornerShape(22.dp),
                    tintAlpha = 0.54f,
                    clearGlass = true
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = null,
                            tint = Color(0xFF4CD4A9),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Export All",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (state.templates.isEmpty()) {
            item(key = "empty") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                        Text("No templates yet", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Create a Day Template with multiple alarms and reminders, or import a JSON/XML pack.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.templates, key = { it.id }) { template ->
                TemplateGlassCard(
                    template = template,
                    formatHourMinute = state::formatHourMinute,
                    onEdit = { onEditTemplate(template) },
                    onToggle = { enabled -> onToggleTemplate(template.id, enabled) },
                    onExport = { onExportTemplate(template) },
                    onDuplicate = { onDuplicateTemplate(template) },
                    onDelete = { onDeleteTemplate(template) }
                )
            }
        }
    }
}

@Composable
private fun TemplateGlassCard(
    template: AlarmTemplate,
    formatHourMinute: (Int, Int) -> String,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = Color(template.accentColorArgb)
    val alarmCount = template.items.count { it.entryType == EntryType.ALARM }
    val reminderCount = template.items.count { it.entryType == EntryType.REMINDER }
    val hasVibrateOnly = template.items.any { it.alertMode == AlertMode.VIBRATE_ONLY }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit),
        shape = RoundedCornerShape(30.dp),
        tintAlpha = if (template.isEnabled) 0.58f else 0.36f,
        borderAlpha = if (template.isEnabled) 0.32f else 0.16f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveTemplateBadge(
                    iconName = template.iconName,
                    accentColor = accent,
                    size = 48.dp,
                    iconSize = 24.dp
                )

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = template.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (template.isOverlay) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF4CD4A9).copy(alpha = 0.22f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Overlay",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF4CD4A9)
                                )
                            }
                        }
                    }

                    Text(
                        text = scheduleSummary(template),
                        style = MaterialTheme.typography.bodyMedium,
                        color = accent
                    )
                }

                Switch(
                    checked = template.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF060A14),
                        checkedTrackColor = accent
                    )
                )
            }

            if (template.description.isNotBlank()) {
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (template.items.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    template.items.take(4).forEach { item ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (item.alertMode == AlertMode.VIBRATE_ONLY) {
                                Icon(
                                    imageVector = Icons.Rounded.Vibration,
                                    contentDescription = null,
                                    tint = Color(0xFF4CD4A9),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = formatHourMinute(item.hour, item.minute),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (template.items.size > 4) {
                        Text(
                            text = "+${template.items.size - 4}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildString {
                        append("$alarmCount alarm${if (alarmCount == 1) "" else "s"}")
                        append(" • $reminderCount reminder${if (reminderCount == 1) "" else "s"}")
                        if (hasVibrateOnly) append(" • Vibrate-only")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onExport, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Export template",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate template",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete template",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

fun scheduleSummary(template: AlarmTemplate): String = when (template.scheduleType) {
    ScheduleType.DAILY -> if (template.intervalDays <= 1) "Daily" else "Every ${template.intervalDays} days"
    ScheduleType.WEEKLY -> {
        if (template.daysOfWeek.size == 7) {
            "Every day"
        } else if (template.daysOfWeek.isEmpty()) {
            "No weekdays selected"
        } else {
            template.daysOfWeek
                .sortedBy { it.value }
                .joinToString(", ") { it.name.take(3).lowercase().replaceFirstChar { c -> c.uppercase() } }
        }
    }
    ScheduleType.SPECIFIC_DATES -> {
        val count = template.specificDates.size
        if (count == 0) "No dates picked" else "$count specific date${if (count == 1) "" else "s"}"
    }
    ScheduleType.MANUAL -> {
        if (template.specificDates.isEmpty()) "Manual activation"
        else "Manual • ${template.specificDates.size} pinned"
    }
}
