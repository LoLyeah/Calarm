package dev.calarm.app.ui.transfer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.transfer.ImportConflictStrategy
import dev.calarm.app.domain.transfer.ImportPreview
import dev.calarm.app.domain.transfer.TemplateTransferFormat
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.accessibleInkColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportTemplatesSheet(
    templates: List<AlarmTemplate>,
    onDismiss: () -> Unit,
    onSaveToFile: (TemplateTransferFormat, includePriorityDefaults: Boolean) -> Unit,
    onShareFile: (TemplateTransferFormat, includePriorityDefaults: Boolean) -> Unit,
    onCopyClipboard: (TemplateTransferFormat, includePriorityDefaults: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var format by remember { mutableStateOf(TemplateTransferFormat.JSON) }
    var includePriorityDefaults by remember { mutableStateOf(false) }
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = accent.accessibleInkColor()
    val title = if (templates.size == 1) {
        "Export \"${templates.first().name}\""
    } else {
        "Export ${templates.size} Templates"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Choose JSON or XML to save, share with friends, or back up your day templates.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TemplateTransferFormat.entries.forEach { fmt ->
                    val selected = format == fmt
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                if (selected) accent.copy(alpha = 0.20f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                            )
                            .border(
                                1.dp,
                                if (selected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { format = fmt }
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = fmt.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                    .clickable { includePriorityDefaults = !includePriorityDefaults }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Include global priority defaults",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Embeds your 4-tier pre-reminders & escalation settings in the export",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(10.dp))
                Switch(
                    checked = includePriorityDefaults,
                    onCheckedChange = { includePriorityDefaults = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = onAccent,
                        checkedTrackColor = accent
                    )
                )
            }

            Button(
                onClick = {
                    onSaveToFile(format, includePriorityDefaults)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
            ) {
                Icon(Icons.Rounded.SaveAlt, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save to Device", fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onShareFile(format, includePriorityDefaults)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }

                OutlinedButton(
                    onClick = {
                        onCopyClipboard(format, includePriorityDefaults)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Copy")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportTemplatesSheet(
    onDismiss: () -> Unit,
    onPickFile: () -> Unit,
    onParseRawText: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pastedText by remember { mutableStateOf("") }
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = accent.accessibleInkColor()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Import Templates", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Open any .calarm.json or .calarm.xml file, or paste raw JSON / XML below.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    onPickFile()
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Browse JSON / XML File", fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = pastedText,
                onValueChange = { pastedText = it },
                label = { Text("Or paste JSON / XML here") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    onParseRawText(pastedText)
                    onDismiss()
                },
                enabled = pastedText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("Preview Pasted Template")
            }
        }
    }
}

@Composable
fun ImportPreviewDialog(
    preview: ImportPreview,
    onDismiss: () -> Unit,
    onConfirm: (ImportConflictStrategy, applyPriorityDefaults: Boolean) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = accent.accessibleInkColor()
    var strategy by remember { mutableStateOf(ImportConflictStrategy.IMPORT_AS_COPY) }
    var applyPriorityDefaults by remember(preview) { mutableStateOf(preview.priorityDefaults != null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        title = {
            Text("Import ${preview.templates.size} Template${if (preview.templates.size == 1) "" else "s"}")
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = buildString {
                        append("Detected ${preview.format.name} (schema v${preview.schemaVersion})")
                        if (preview.priorityDefaults != null) {
                            append(" · Priority defaults included")
                        }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                if (preview.priorityDefaults != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .clickable { applyPriorityDefaults = !applyPriorityDefaults }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Apply imported priority defaults",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Updates global 4-tier pre-reminders & escalation settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = applyPriorityDefaults,
                            onCheckedChange = { applyPriorityDefaults = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = onAccent,
                                checkedTrackColor = accent
                            )
                        )
                    }
                }

                preview.templates.forEach { tpl ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tpl.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${tpl.items.size} items · ${tpl.scheduleType.name.lowercase()}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (preview.warnings.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(semanticColors.statusWarningContainer)
                            .border(
                                1.dp,
                                semanticColors.statusWarning.copy(alpha = 0.40f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = semanticColors.statusWarning,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = preview.warnings.joinToString("\n"),
                            style = MaterialTheme.typography.bodyMedium,
                            color = semanticColors.onStatusWarningContainer
                        )
                    }
                }

                Text("If a template name already exists:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = strategy == ImportConflictStrategy.IMPORT_AS_COPY,
                        onClick = { strategy = ImportConflictStrategy.IMPORT_AS_COPY },
                        label = { Text("Keep Both") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    FilterChip(
                        selected = strategy == ImportConflictStrategy.REPLACE_EXISTING,
                        onClick = { strategy = ImportConflictStrategy.REPLACE_EXISTING },
                        label = { Text("Replace") },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(strategy, applyPriorityDefaults) }) {
                Text("Import", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
