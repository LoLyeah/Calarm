package dev.calarm.app.ui.templates

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.CustomModifiedBadge
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.PriorityShapeEmblem
import dev.calarm.app.ui.components.formatPreReminderSummary
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmFastSpatialSpec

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
    onOpenAiPrompt: () -> Unit,
    onReorderTemplates: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val adaptive = LocalCalarmAdaptive.current
    val bottomClearance = LocalBottomChromePadding.current

    var inspectedTemplateId by remember {
        mutableStateOf<String?>(null)
    }
    val inspectedTemplate = remember(state.templates, inspectedTemplateId) {
        state.templates.firstOrNull { it.id == inspectedTemplateId } ?: state.templates.firstOrNull()
    }
    val reorderableIds = remember(state.templates) {
        state.templates.filterNot { it.id.startsWith("quick_schedule_") }.map { it.id }
    }

    fun moveTemplatePriority(templateId: String, delta: Int) {
        val currentIdx = reorderableIds.indexOf(templateId)
        val targetIdx = currentIdx + delta
        if (currentIdx < 0 || targetIdx !in reorderableIds.indices) return
        val mutable = reorderableIds.toMutableList()
        val moved = mutable.removeAt(currentIdx)
        mutable.add(targetIdx, moved)
        onReorderTemplates(mutable)
    }

    when {
        adaptive.isExpandedTablet -> {
            Row(
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 22.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(top = 16.dp, bottom = bottomClearance),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "header") {
                        TemplatesHeader(
                            activeCount = state.templates.count { it.isEnabled },
                            totalCount = state.templates.size,
                            onCreateTemplate = onCreateTemplate
                        )
                    }
                    item(key = "transfer_bar") {
                        ConnectedTransferActionBar(
                            canExportAll = state.templates.isNotEmpty(),
                            onOpenImport = onOpenImport,
                            onExportAll = onExportAll,
                            onOpenAiPrompt = onOpenAiPrompt
                        )
                    }
                    if (state.templates.isEmpty()) {
                        item(key = "empty") {
                            EmptyTemplatesCard(
                                onCreateTemplate = onCreateTemplate,
                                onOpenImport = onOpenImport
                            )
                        }
                    } else {
                        items(state.templates, key = { it.id }) { template ->
                            val isSelected = inspectedTemplate?.id == template.id
                            val orderIdx = reorderableIds.indexOf(template.id)
                            TemplateGlassCard(
                                template = template,
                                formatHourMinute = state::formatHourMinute,
                                isSelected = isSelected,
                                showQuickEditButton = true,
                                canMoveUp = reorderableIds.size > 1 && orderIdx > 0,
                                canMoveDown = reorderableIds.size > 1 && orderIdx in 0 until reorderableIds.lastIndex,
                                onMoveUp = { moveTemplatePriority(template.id, -1) },
                                onMoveDown = { moveTemplatePriority(template.id, 1) },
                                onCardClick = { inspectedTemplateId = template.id },
                                onEdit = { onEditTemplate(template) },
                                onToggle = { enabled -> onToggleTemplate(template.id, enabled) },
                                onExport = { onExportTemplate(template) },
                                onDuplicate = { onDuplicateTemplate(template) },
                                onDelete = { onDeleteTemplate(template) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(0.48f)
                        .fillMaxHeight()
                        .padding(top = 16.dp, bottom = bottomClearance)
                ) {
                    if (inspectedTemplate != null) {
                        TemplateInspectorPane(
                            template = inspectedTemplate,
                            state = state,
                            onEdit = { onEditTemplate(inspectedTemplate) },
                            onToggle = { enabled -> onToggleTemplate(inspectedTemplate.id, enabled) },
                            onDuplicate = { onDuplicateTemplate(inspectedTemplate) },
                            onExport = { onExportTemplate(inspectedTemplate) },
                            onDelete = { onDeleteTemplate(inspectedTemplate) }
                        )
                    } else {
                        EmptyTemplatesCard(
                            onCreateTemplate = onCreateTemplate,
                            onOpenImport = onOpenImport
                        )
                    }
                }
            }
        }

        adaptive.isMediumTablet || adaptive.isCompactLandscape -> {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 16.dp,
                    bottom = bottomClearance
                ),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header", span = { GridItemSpan(maxLineSpan) }) {
                    TemplatesHeader(
                        activeCount = state.templates.count { it.isEnabled },
                        totalCount = state.templates.size,
                        onCreateTemplate = onCreateTemplate
                    )
                }
                item(key = "transfer_bar", span = { GridItemSpan(maxLineSpan) }) {
                    ConnectedTransferActionBar(
                        canExportAll = state.templates.isNotEmpty(),
                        onOpenImport = onOpenImport,
                        onExportAll = onExportAll,
                        onOpenAiPrompt = onOpenAiPrompt
                    )
                }
                if (state.templates.isEmpty()) {
                    item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyTemplatesCard(
                            onCreateTemplate = onCreateTemplate,
                            onOpenImport = onOpenImport
                        )
                    }
                } else {
                    items(state.templates, key = { it.id }) { template ->
                        val orderIdx = reorderableIds.indexOf(template.id)
                        TemplateGlassCard(
                            template = template,
                            formatHourMinute = state::formatHourMinute,
                            isSelected = false,
                            showQuickEditButton = false,
                            canMoveUp = reorderableIds.size > 1 && orderIdx > 0,
                            canMoveDown = reorderableIds.size > 1 && orderIdx in 0 until reorderableIds.lastIndex,
                            onMoveUp = { moveTemplatePriority(template.id, -1) },
                            onMoveDown = { moveTemplatePriority(template.id, 1) },
                            onCardClick = { onEditTemplate(template) },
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

        else -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 740.dp)
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "header") {
                        TemplatesHeader(
                            activeCount = state.templates.count { it.isEnabled },
                            totalCount = state.templates.size,
                            onCreateTemplate = onCreateTemplate
                        )
                    }
                    item(key = "transfer_bar") {
                        ConnectedTransferActionBar(
                            canExportAll = state.templates.isNotEmpty(),
                            onOpenImport = onOpenImport,
                            onExportAll = onExportAll,
                            onOpenAiPrompt = onOpenAiPrompt
                        )
                    }
                    if (state.templates.isEmpty()) {
                        item(key = "empty") {
                            EmptyTemplatesCard(
                                onCreateTemplate = onCreateTemplate,
                                onOpenImport = onOpenImport
                            )
                        }
                    } else {
                        items(state.templates, key = { it.id }) { template ->
                            val orderIdx = reorderableIds.indexOf(template.id)
                            TemplateGlassCard(
                                template = template,
                                formatHourMinute = state::formatHourMinute,
                                isSelected = false,
                                showQuickEditButton = false,
                                canMoveUp = reorderableIds.size > 1 && orderIdx > 0,
                                canMoveDown = reorderableIds.size > 1 && orderIdx in 0 until reorderableIds.lastIndex,
                                onMoveUp = { moveTemplatePriority(template.id, -1) },
                                onMoveDown = { moveTemplatePriority(template.id, 1) },
                                onCardClick = { onEditTemplate(template) },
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
        }
    }
}

@Composable
private fun TemplatesHeader(
    activeCount: Int,
    totalCount: Int,
    onCreateTemplate: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Templates",
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (totalCount == 0) {
                    "Reusable schedules & routines"
                } else {
                    "$activeCount active · $totalCount total"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(primary)
                .clickable(onClick = onCreateTemplate)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                tint = primary.accessibleInkColor(),
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "New",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = primary.accessibleInkColor()
            )
        }
    }
}

@Composable
private fun ConnectedTransferActionBar(
    canExportAll: Boolean,
    onOpenImport: () -> Unit,
    onExportAll: () -> Unit,
    onOpenAiPrompt: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val adaptedPrimary = MaterialTheme.colorScheme.primary.adaptForTextOnSurface(isLight)
    val adaptedSecondary = MaterialTheme.colorScheme.secondary.adaptForTextOnSurface(isLight)
    val adaptedSuccess = semanticColors.statusSuccess.adaptForTextOnSurface(isLight)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onOpenImport),
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                role = GlassSurfaceRole.CARD,
                clearGlass = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileDownload,
                        contentDescription = null,
                        tint = adaptedPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Import JSON/XML",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clickable(enabled = canExportAll, onClick = onExportAll),
                shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 24.dp, bottomEnd = 24.dp),
                role = GlassSurfaceRole.CARD,
                clearGlass = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileUpload,
                        contentDescription = null,
                        tint = if (canExportAll) adaptedSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Export All",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = if (canExportAll) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClick = onOpenAiPrompt),
            shape = RoundedCornerShape(22.dp),
            role = GlassSurfaceRole.CARD,
            clearGlass = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = adaptedSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AI Template Prompt",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Copy a JSON/XML prompt for any AI, then paste here",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyTemplatesCard(
    onCreateTemplate: () -> Unit,
    onOpenImport: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val primary = MaterialTheme.colorScheme.primary
    val adaptedPrimary = primary.adaptForTextOnSurface(isLight)
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        role = GlassSurfaceRole.HERO
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Layers,
                contentDescription = null,
                tint = adaptedPrimary,
                modifier = Modifier.size(38.dp)
            )
            Text(
                text = "No templates yet",
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Create a Day Template with prioritized alarms and reminders, or import a JSON/XML pack.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onCreateTemplate,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = primary.accessibleInkColor()
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Create Template", style = MaterialTheme.typography.labelLargeEmphasized)
                }
                FilledTonalButton(
                    onClick = onOpenImport,
                    modifier = Modifier
                        .weight(0.85f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Import", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateGlassCard(
    template: AlarmTemplate,
    formatHourMinute: (Int, Int) -> String,
    isSelected: Boolean,
    showQuickEditButton: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onCardClick: () -> Unit,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val accent = Color(template.accentColorArgb)
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)

    val cardScale by animateFloatAsState(
        targetValue = if (isSelected && !reducedMotion) 1.012f else 1f,
        animationSpec = calarmFastSpatialSpec(),
        label = "templateCardScale"
    )

    val priorityComposition = remember(template.items) {
        PriorityTier.entries
            .sortedByDescending { it.rank }
            .mapNotNull { tier ->
                val count = template.items.count { it.priorityTier == tier }
                if (count > 0) "$count ${tier.displayName}" else null
            }
            .joinToString(" · ")
            .ifBlank { "No items yet" }
    }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clickable(onClick = onCardClick),
        shape = RoundedCornerShape(28.dp),
        role = if (isSelected) GlassSurfaceRole.HERO else GlassSurfaceRole.CARD,
        tintAlpha = when {
            isSelected -> null
            template.isEnabled -> 0.58f
            else -> 0.40f
        },
        borderAlpha = if (template.isEnabled) 0.34f else 0.16f,
        accentRimColor = if (isSelected) accent else null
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
                            style = MaterialTheme.typography.titleLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (template.isOverlay) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(semanticColors.statusSuccessContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (template.id.startsWith("quick_schedule_")) "Quick" else "Overlay",
                                    style = MaterialTheme.typography.labelSmallEmphasized,
                                    color = semanticColors.onStatusSuccessContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = scheduleSummary(template),
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        color = adaptedAccent
                    )
                }

                Switch(
                    checked = template.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.semantics {
                        contentDescription = "Enable ${template.name} template"
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = accent.accessibleInkColor(),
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
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    template.items.take(4).forEach { item ->
                        val itemTierColors = semanticColors.forTier(item.priorityTier)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(itemTierColors.accent)
                            )
                            Text(
                                text = formatHourMinute(item.hour, item.minute),
                                style = MaterialTheme.typography.labelMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (template.items.size > 4) {
                        Text(
                            text = "+${template.items.size - 4}",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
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
                    text = priorityComposition,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    if (canMoveUp || canMoveDown) {
                        IconButton(
                            onClick = onMoveUp,
                            enabled = canMoveUp,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Raise ${template.name} priority",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onMoveDown,
                            enabled = canMoveDown,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Lower ${template.name} priority",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (showQuickEditButton) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit ${template.name}",
                                tint = adaptedAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(onClick = onExport, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.FileUpload,
                            contentDescription = "Export ${template.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Duplicate ${template.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${template.name}",
                            tint = semanticColors.statusDanger,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TemplateInspectorPane(
    template: AlarmTemplate,
    state: CalarmUiState,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val accent = Color(template.accentColorArgb)
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val sortedItems = remember(template.items) {
        template.items.sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute })
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.HERO,
        accentRimColor = accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ExpressiveTemplateBadge(
                    iconName = template.iconName,
                    accentColor = accent,
                    size = 56.dp,
                    iconSize = 28.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = template.name,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = scheduleSummary(template),
                        style = MaterialTheme.typography.bodyMediumEmphasized,
                        color = adaptedAccent
                    )
                }
                Switch(
                    checked = template.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.semantics {
                        contentDescription = "Enable ${template.name} template"
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = accent.accessibleInkColor(),
                        checkedTrackColor = accent
                    )
                )
            }

            if (template.description.isNotBlank()) {
                Text(
                    text = template.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PriorityTier.entries.sortedByDescending { it.rank }.forEach { tier ->
                    val count = sortedItems.count { it.priorityTier == tier }
                    if (count > 0) {
                        val tierColors = semanticColors.forTier(tier)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(tierColors.container)
                                .border(0.75.dp, tierColors.border, RoundedCornerShape(14.dp))
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            PriorityShapeEmblem(
                                tier = tier,
                                size = 16.dp,
                                iconSize = 10.dp,
                                filled = tier == PriorityTier.VERY_HIGH
                            )
                            Text(
                                text = "$count ${tier.displayName}",
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = tierColors.onContainer
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = semanticColors.hairlineBorder)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "TIMELINE PREVIEW (${sortedItems.size})",
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (sortedItems.isEmpty()) {
                    Text(
                        text = "No alarms or reminders yet. Open Edit Template to build this schedule.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val profilesById = remember(state.priorityProfiles) {
                        state.priorityProfiles.associateBy { it.id }
                    }
                    sortedItems.forEach { item ->
                        val resolved = EffectiveAlertPolicyResolver.resolve(item, state.prioritySettings, profilesById)
                        val tierColors = semanticColors.forResolvedPolicy(
                            tier = resolved.tier,
                            profileId = resolved.priorityProfileId,
                            profileAccentArgb = resolved.priorityProfileAccentArgb
                        )
                        val preSummary = formatPreReminderSummary(
                            leadMinutes = resolved.preReminders.leadMinutes,
                            liveCountdown = resolved.preReminders.enableLiveCountdown
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                .border(0.75.dp, semanticColors.hairlineBorder, RoundedCornerShape(18.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PriorityShapeEmblem(
                                tier = resolved.tier,
                                size = 28.dp,
                                iconSize = 15.dp,
                                filled = resolved.tier.rank >= PriorityTier.HIGH.rank,
                                customColors = tierColors
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    itemVerticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = state.formatHourMinute(item.hour, item.minute),
                                        style = MaterialTheme.typography.titleMediumEmphasized,
                                        color = tierColors.accent.adaptForTextOnSurface(isLight)
                                    )
                                    PriorityBadge(
                                        tier = resolved.tier,
                                        compact = true,
                                        customLabel = resolved.priorityProfileName,
                                        customColors = tierColors
                                    )
                                    if (!item.useGlobalTierDefaults) {
                                        CustomModifiedBadge()
                                    }
                                }
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.bodyMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        if (preSummary != "Off") append("Pre: $preSummary · ")
                                        when {
                                            resolved.tier == PriorityTier.LOW -> append("Quiet reminder")
                                            resolved.allowSnooze -> append("Snooze ${resolved.snoozeDurationMin}m")
                                            else -> append("No snooze")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = semanticColors.hairlineBorder)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEdit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = accent.accessibleInkColor()
                    )
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Edit Template", style = MaterialTheme.typography.titleMediumEmphasized)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onDuplicate,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Duplicate", style = MaterialTheme.typography.labelLargeEmphasized)
                    }

                    FilledTonalButton(
                        onClick = onExport,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export", style = MaterialTheme.typography.labelLargeEmphasized)
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${template.name}",
                            tint = semanticColors.statusDanger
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
        else "Manual · ${template.specificDates.size} pinned"
    }
}
