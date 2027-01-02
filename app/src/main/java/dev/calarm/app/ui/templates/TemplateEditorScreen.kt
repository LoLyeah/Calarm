package dev.calarm.app.ui.templates

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PrioritySettings
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.policy.EffectiveAlertPolicyResolver
import dev.calarm.app.ui.components.AlarmSoundSelectorRow
import dev.calarm.app.ui.components.CompactTimeSelector
import dev.calarm.app.ui.components.CustomModifiedBadge
import dev.calarm.app.ui.components.CustomOverridesActionBar
import dev.calarm.app.ui.components.ExpressiveConnectedButtonGroup
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.LocalAlarmSoundManager
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.InlinePermissionGuardrail
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PreReminderSelector
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.PriorityProfileSelector
import dev.calarm.app.ui.components.SaveAsPriorityGroupDialog
import dev.calarm.app.ui.components.TemplateVisuals
import dev.calarm.app.ui.components.VibrationSelectorRow
import dev.calarm.app.ui.components.formatPreReminderSummary
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TemplateEditorScreen(
    initialTemplate: AlarmTemplate?,
    prioritySettings: PrioritySettings,
    systemHealth: SystemHealthSnapshot,
    use24HourClock: Boolean,
    formatHourMinute: (Int, Int) -> String,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onAccentPreviewChange: (Long?) -> Unit,
    onSave: (AlarmTemplate) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    priorityProfiles: List<PriorityProfile> = PriorityProfile.builtInDefaults(prioritySettings),
    onStopPreviewVibration: () -> Unit = {},
    onSaveOverridesAsPriorityProfile: (
        name: String,
        baseTier: PriorityTier,
        accentColorArgb: Long?,
        baseProfile: TierDefaultProfile,
        overrides: ItemPriorityOverrides,
        linkItemId: String?,
        onCreated: (PriorityProfile) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> }
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val adaptive = LocalCalarmAdaptive.current
    val isTwoPane = adaptive.isExpandedTablet ||
        adaptive.isCompactLandscape ||
        (adaptive.isMediumTablet && adaptive.widthDp >= 700)

    val templateId = remember(initialTemplate) { initialTemplate?.id ?: UUID.randomUUID().toString() }
    val initialDays = remember(initialTemplate) {
        initialTemplate?.daysOfWeek ?: setOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY
        )
    }

    var name by remember(initialTemplate) { mutableStateOf(initialTemplate?.name ?: "") }
    var description by remember(initialTemplate) { mutableStateOf(initialTemplate?.description ?: "") }
    var iconName by remember(initialTemplate) { mutableStateOf(initialTemplate?.iconName ?: "schedule") }
    var accentColorArgb by remember(initialTemplate) {
        mutableLongStateOf(initialTemplate?.accentColorArgb ?: 0xFF5B7FFF)
    }
    var scheduleType by remember(initialTemplate) {
        mutableStateOf(initialTemplate?.scheduleType ?: ScheduleType.WEEKLY)
    }
    var anchorDate by remember(initialTemplate) {
        mutableStateOf(initialTemplate?.anchorDate ?: LocalDate.now())
    }
    var daysOfWeek by remember(initialTemplate) { mutableStateOf(initialDays) }
    var intervalDays by remember(initialTemplate) { mutableIntStateOf(initialTemplate?.intervalDays ?: 1) }
    val initialSpecificDates: Set<LocalDate> = remember(initialTemplate) {
        initialTemplate?.specificDates ?: emptySet<LocalDate>()
    }
    val initialItems: List<TemplateItem> = remember(initialTemplate) {
        initialTemplate?.items ?: emptyList<TemplateItem>()
    }

    var specificDates by remember(initialTemplate) { mutableStateOf(initialSpecificDates) }
    var isOverlay by remember(initialTemplate) { mutableStateOf(initialTemplate?.isOverlay ?: false) }
    var items by remember(initialTemplate) { mutableStateOf(initialItems) }

    var editingItem by remember { mutableStateOf<TemplateItem?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasUnsavedChanges = name != (initialTemplate?.name ?: "") ||
        description != (initialTemplate?.description ?: "") ||
        iconName != (initialTemplate?.iconName ?: "schedule") ||
        accentColorArgb != (initialTemplate?.accentColorArgb ?: 0xFF5B7FFF) ||
        scheduleType != (initialTemplate?.scheduleType ?: ScheduleType.WEEKLY) ||
        daysOfWeek != initialDays ||
        intervalDays != (initialTemplate?.intervalDays ?: 1) ||
        specificDates != initialSpecificDates ||
        isOverlay != (initialTemplate?.isOverlay ?: false) ||
        items != initialItems

    fun buildTemplateToSave(): AlarmTemplate = AlarmTemplate(
        id = templateId,
        name = name.trim().ifBlank { "Untitled Template" },
        description = description.trim(),
        iconName = iconName,
        accentColorArgb = accentColorArgb,
        isEnabled = initialTemplate?.isEnabled ?: true,
        scheduleType = scheduleType,
        daysOfWeek = daysOfWeek,
        intervalDays = intervalDays,
        anchorDate = anchorDate,
        specificDates = specificDates,
        isOverlay = isOverlay,
        priority = initialTemplate?.priority ?: 1,
        items = items.sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute }),
        createdAtEpochMs = initialTemplate?.createdAtEpochMs ?: System.currentTimeMillis(),
        updatedAtEpochMs = System.currentTimeMillis()
    )

    fun handleAttemptExit() {
        if (hasUnsavedChanges) {
            showDiscardDialog = true
        } else {
            onAccentPreviewChange(null)
            onBack()
        }
    }

    val effectiveProfiles = remember(priorityProfiles, prioritySettings) {
        if (priorityProfiles.isNotEmpty()) priorityProfiles else PriorityProfile.builtInDefaults(prioritySettings)
    }
    val profilesById = remember(effectiveProfiles) { effectiveProfiles.associateBy { it.id } }

    fun openNewAlarm() {
        editingItem = TemplateItem(
            templateId = templateId,
            title = "New Alarm",
            entryType = EntryType.ALARM,
            hour = 7,
            minute = 0,
            priorityTier = PriorityTier.HIGH,
            priorityProfileId = PriorityProfile.BUILT_IN_HIGH_ID,
            useGlobalTierDefaults = true
        )
    }

    fun openNewReminder() {
        editingItem = TemplateItem(
            templateId = templateId,
            title = "New Reminder",
            entryType = EntryType.REMINDER,
            hour = 12,
            minute = 0,
            priorityTier = PriorityTier.LOW,
            priorityProfileId = PriorityProfile.BUILT_IN_LOW_ID,
            useGlobalTierDefaults = true
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            onAccentPreviewChange(null)
        }
    }

    BackHandler {
        handleAttemptExit()
    }

    val accent = Color(accentColorArgb)
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()
    val sortedItems = remember(items) {
        items.sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute })
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isTwoPane) 20.dp else 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = ::handleAttemptExit,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = if (initialTemplate == null) "New Template" else "Edit Template",
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Button(
                onClick = {
                    onAccentPreviewChange(null)
                    onSave(buildTemplateToSave())
                },
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent
                )
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Save", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }

        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    identityAndScheduleItems(
                        name = name,
                        onNameChange = { name = it },
                        description = description,
                        onDescriptionChange = { description = it },
                        accentColorArgb = accentColorArgb,
                        onAccentChange = { swatch ->
                            accentColorArgb = swatch
                            onAccentPreviewChange(swatch)
                        },
                        iconName = iconName,
                        onIconChange = { iconName = it },
                        scheduleType = scheduleType,
                        onScheduleTypeChange = { nextType ->
                            if (scheduleType != ScheduleType.DAILY && nextType == ScheduleType.DAILY) {
                                anchorDate = LocalDate.now()
                            }
                            scheduleType = nextType
                        },
                        intervalDays = intervalDays,
                        onIntervalDaysChange = { intervalDays = it },
                        daysOfWeek = daysOfWeek,
                        onDaysOfWeekChange = { daysOfWeek = it },
                        specificDates = specificDates,
                        onSpecificDatesChange = { specificDates = it },
                        onOpenDatePicker = { showDatePicker = true },
                        isOverlay = isOverlay,
                        onOverlayChange = { isOverlay = it },
                        accent = accent,
                        adaptedAccent = adaptedAccent,
                        onAccent = onAccent
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    templateItemsSection(
                        sortedItems = sortedItems,
                        prioritySettings = prioritySettings,
                        profilesById = profilesById,
                        formatHourMinute = formatHourMinute,
                        onAddAlarm = { openNewAlarm() },
                        onAddReminder = { openNewReminder() },
                        onEditItem = { editingItem = it },
                        onToggleItemEnabled = { target, enabled ->
                            items = items.map { if (it.id == target.id) it.copy(isEnabled = enabled) else it }
                        },
                        onDeleteItem = { target -> items = items.filterNot { it.id == target.id } }
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 740.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    identityAndScheduleItems(
                        name = name,
                        onNameChange = { name = it },
                        description = description,
                        onDescriptionChange = { description = it },
                        accentColorArgb = accentColorArgb,
                        onAccentChange = { swatch ->
                            accentColorArgb = swatch
                            onAccentPreviewChange(swatch)
                        },
                        iconName = iconName,
                        onIconChange = { iconName = it },
                        scheduleType = scheduleType,
                        onScheduleTypeChange = { nextType ->
                            if (scheduleType != ScheduleType.DAILY && nextType == ScheduleType.DAILY) {
                                anchorDate = LocalDate.now()
                            }
                            scheduleType = nextType
                        },
                        intervalDays = intervalDays,
                        onIntervalDaysChange = { intervalDays = it },
                        daysOfWeek = daysOfWeek,
                        onDaysOfWeekChange = { daysOfWeek = it },
                        specificDates = specificDates,
                        onSpecificDatesChange = { specificDates = it },
                        onOpenDatePicker = { showDatePicker = true },
                        isOverlay = isOverlay,
                        onOverlayChange = { isOverlay = it },
                        accent = accent,
                        adaptedAccent = adaptedAccent,
                        onAccent = onAccent
                    )

                    templateItemsSection(
                        sortedItems = sortedItems,
                        prioritySettings = prioritySettings,
                        profilesById = profilesById,
                        formatHourMinute = formatHourMinute,
                        onAddAlarm = { openNewAlarm() },
                        onAddReminder = { openNewReminder() },
                        onEditItem = { editingItem = it },
                        onToggleItemEnabled = { target, enabled ->
                            items = items.map { if (it.id == target.id) it.copy(isEnabled = enabled) else it }
                        },
                        onDeleteItem = { target -> items = items.filterNot { it.id == target.id } }
                    )
                }
            }
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Unsaved changes",
                    style = MaterialTheme.typography.headlineSmallEmphasized
                )
            },
            text = {
                Text(
                    text = "Save your changes to this template before leaving?",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onAccentPreviewChange(null)
                        onSave(buildTemplateToSave())
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    )
                ) {
                    Text("Save", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { showDiscardDialog = false }) {
                        Text("Keep editing")
                    }
                    TextButton(
                        onClick = {
                            showDiscardDialog = false
                            onAccentPreviewChange(null)
                            onBack()
                        }
                    ) {
                        Text(
                            text = "Discard",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = semanticColors.statusDanger
                        )
                    }
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        specificDates = specificDates + picked
                    }
                    showDatePicker = false
                }) {
                    Text("Add Date", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    editingItem?.let { current ->
        TemplateItemEditorSheet(
            item = current,
            prioritySettings = prioritySettings,
            priorityProfiles = effectiveProfiles,
            systemHealth = systemHealth,
            use24HourClock = use24HourClock,
            formatHourMinute = formatHourMinute,
            onFixCheck = onFixCheck,
            onPreviewVibration = onPreviewVibration,
            onRecorderTap = onRecorderTap,
            onStopPreviewVibration = onStopPreviewVibration,
            onSaveOverridesAsPriorityProfile = onSaveOverridesAsPriorityProfile,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                val synced = updated.withSyncedLegacyFields(prioritySettings, profilesById)
                val exists = items.any { it.id == synced.id }
                items = if (exists) {
                    items.map { if (it.id == synced.id) synced else it }
                } else {
                    items + synced
                }
                editingItem = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.identityAndScheduleItems(
    name: String,
    onNameChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    accentColorArgb: Long,
    onAccentChange: (Long) -> Unit,
    iconName: String,
    onIconChange: (String) -> Unit,
    scheduleType: ScheduleType,
    onScheduleTypeChange: (ScheduleType) -> Unit,
    intervalDays: Int,
    onIntervalDaysChange: (Int) -> Unit,
    daysOfWeek: Set<DayOfWeek>,
    onDaysOfWeekChange: (Set<DayOfWeek>) -> Unit,
    specificDates: Set<LocalDate>,
    onSpecificDatesChange: (Set<LocalDate>) -> Unit,
    onOpenDatePicker: () -> Unit,
    isOverlay: Boolean,
    onOverlayChange: (Boolean) -> Unit,
    accent: Color,
    adaptedAccent: Color,
    onAccent: Color
) {
    item(key = "identity") {
        val semanticColors = LocalCalarmColors.current
        val reducedMotion = LocalReducedMotion.current
        val swatchScaleSpec = calarmFastSpatialSpec<Float>()

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            role = GlassSurfaceRole.CARD
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChange,
                    label = { Text("Template name") },
                    placeholder = { Text("e.g., Deep Workday, Exam Day") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = onDescriptionChange,
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Accent glow",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(TemplateVisuals.accentSwatchEntries) { (swatch, swatchLabel) ->
                        val isSelected = swatch == accentColorArgb
                        val swatchColor = Color(swatch)
                        val swatchScale by animateFloatAsState(
                            targetValue = if (isSelected && !reducedMotion) 1.08f else 1f,
                            animationSpec = swatchScaleSpec,
                            label = "swatchScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = swatchScale
                                    scaleY = swatchScale
                                }
                                .clip(CircleShape)
                                .semantics {
                                    contentDescription = swatchLabel
                                    role = Role.RadioButton
                                    selected = isSelected
                                }
                                .clickable { onAccentChange(swatch) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 40.dp else 36.dp)
                                    .clip(CircleShape)
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                .padding(3.dp)
                                                .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                        } else {
                                            Modifier.border(1.dp, semanticColors.hairlineBorder, CircleShape)
                                        }
                                    )
                                    .clip(CircleShape)
                                    .background(swatchColor),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = swatchColor.accessibleInkColor(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Text(
                    text = "Shape & icon",
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(TemplateVisuals.iconChoices) { (key, _) ->
                        val isSelected = key == iconName
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .semantics {
                                    contentDescription = key
                                    role = Role.RadioButton
                                    selected = isSelected
                                }
                                .clickable { onIconChange(key) },
                            contentAlignment = Alignment.Center
                        ) {
                            ExpressiveTemplateBadge(
                                iconName = key,
                                accentColor = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                size = 44.dp,
                                iconSize = 20.dp
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "schedule") {
        val semanticColors = LocalCalarmColors.current
        val isLight = LocalIsLightTheme.current

        LiquidGlassSurface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            role = GlassSurfaceRole.CARD
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                ExpressiveConnectedButtonGroup(
                    options = listOf(
                        ScheduleType.DAILY,
                        ScheduleType.WEEKLY,
                        ScheduleType.SPECIFIC_DATES,
                        ScheduleType.MANUAL
                    ),
                    selectedOption = scheduleType,
                    onSelect = onScheduleTypeChange,
                    accentColor = accent,
                    onAccentColor = onAccent,
                    minHeight = 46.dp,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) { type, isSelected ->
                    val label = when (type) {
                        ScheduleType.DAILY -> "Daily"
                        ScheduleType.WEEKLY -> "Weekly"
                        ScheduleType.SPECIFIC_DATES -> "Dates"
                        ScheduleType.MANUAL -> "Manual"
                    }
                    Text(
                        text = label,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when (scheduleType) {
                    ScheduleType.DAILY -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (intervalDays == 1) "Runs every day" else "Runs every $intervalDays days",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { onIntervalDaysChange((intervalDays - 1).coerceAtLeast(1)) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("-", style = MaterialTheme.typography.titleMediumEmphasized, color = adaptedAccent)
                                }
                                Text("${intervalDays}d", style = MaterialTheme.typography.titleMediumEmphasized)
                                TextButton(
                                    onClick = { onIntervalDaysChange((intervalDays + 1).coerceAtMost(30)) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("+", style = MaterialTheme.typography.titleMediumEmphasized, color = adaptedAccent)
                                }
                            }
                        }
                    }

                    ScheduleType.WEEKLY -> {
                        val days = DayOfWeek.entries
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            days.forEachIndexed { index, day ->
                                val isSelected = day in daysOfWeek
                                val shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    days.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                ToggleButton(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        onDaysOfWeekChange(
                                            if (isSelected) daysOfWeek - day else daysOfWeek + day
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                    shapes = shapes,
                                    border = if (isSelected) null else BorderStroke(0.75.dp, semanticColors.hairlineBorder),
                                    contentPadding = PaddingValues(0.dp),
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = accent,
                                        checkedContentColor = onAccent
                                    )
                                ) {
                                    Text(
                                        text = day.name.take(1),
                                        style = if (isSelected) {
                                            MaterialTheme.typography.labelLargeEmphasized
                                        } else {
                                            MaterialTheme.typography.labelLarge
                                        }
                                    )
                                }
                            }
                        }
                    }

                    ScheduleType.SPECIFIC_DATES, ScheduleType.MANUAL -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = LocalDate.now() in specificDates,
                                    onClick = {
                                        val today = LocalDate.now()
                                        onSpecificDatesChange(
                                            if (today in specificDates) specificDates - today else specificDates + today
                                        )
                                    },
                                    label = { Text("+ Today") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                FilterChip(
                                    selected = LocalDate.now().plusDays(1) in specificDates,
                                    onClick = {
                                        val tmr = LocalDate.now().plusDays(1)
                                        onSpecificDatesChange(
                                            if (tmr in specificDates) specificDates - tmr else specificDates + tmr
                                        )
                                    },
                                    label = { Text("+ Tomorrow") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = onOpenDatePicker,
                                    leadingIcon = {
                                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    label = { Text("Pick Date") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }

                            if (specificDates.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    specificDates.sorted().forEach { date ->
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(accent.copy(alpha = if (isLight) 0.16f else 0.24f))
                                                .clickable { onSpecificDatesChange(specificDates - date) }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = date.toString(),
                                                style = MaterialTheme.typography.labelMediumEmphasized,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove $date",
                                                tint = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                        .toggleable(
                            value = isOverlay,
                            role = Role.Switch,
                            onValueChange = onOverlayChange
                        )
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Overlay mode", style = MaterialTheme.typography.titleMediumEmphasized)
                        Text(
                            "Stack alongside other active templates (great for medication or hydration)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Switch(
                        checked = isOverlay,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = onAccent,
                            checkedTrackColor = accent
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.templateItemsSection(
    sortedItems: List<TemplateItem>,
    prioritySettings: PrioritySettings,
    profilesById: Map<String, PriorityProfile>,
    formatHourMinute: (Int, Int) -> String,
    onAddAlarm: () -> Unit,
    onAddReminder: () -> Unit,
    onEditItem: (TemplateItem) -> Unit,
    onToggleItemEnabled: (TemplateItem, Boolean) -> Unit,
    onDeleteItem: (TemplateItem) -> Unit
) {
    item(key = "items_header") {
        val semanticColors = LocalCalarmColors.current
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Alarms & Reminders (${sortedItems.size})",
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(semanticColors.high.container)
                        .border(1.dp, semanticColors.high.border, RoundedCornerShape(16.dp))
                        .clickable(onClick = onAddAlarm)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = semanticColors.high.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Alarm",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = semanticColors.high.onContainer
                    )
                }

                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(semanticColors.low.container)
                        .border(1.dp, semanticColors.low.border, RoundedCornerShape(16.dp))
                        .clickable(onClick = onAddReminder)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = semanticColors.low.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Reminder",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = semanticColors.low.onContainer
                    )
                }
            }
        }
    }

    if (sortedItems.isEmpty()) {
        item(key = "items_empty") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                role = GlassSurfaceRole.SUBTLE
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "No scheduled entries yet",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap + Alarm or + Reminder above to populate this template timeline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    items(sortedItems, key = { it.id }) { item ->
        val semanticColors = LocalCalarmColors.current
        val resolvedPolicy = EffectiveAlertPolicyResolver.resolve(item, prioritySettings, profilesById)
        val tierColors = semanticColors.forResolvedPolicy(
            tier = resolvedPolicy.tier,
            profileId = resolvedPolicy.priorityProfileId,
            profileAccentArgb = resolvedPolicy.priorityProfileAccentArgb
        )
        val preSummary = formatPreReminderSummary(
            leadMinutes = resolvedPolicy.preReminders.leadMinutes,
            liveCountdown = resolvedPolicy.preReminders.enableLiveCountdown
        )
        val isDisabled = !item.isEnabled

        LiquidGlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onEditItem(item) },
            shape = RoundedCornerShape(24.dp),
            role = if (isDisabled) GlassSurfaceRole.SUBTLE else GlassSurfaceRole.CARD,
            accentRimColor = if (item.isEnabled && resolvedPolicy.tier.rank >= PriorityTier.HIGH.rank) {
                tierColors.accent
            } else {
                null
            }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatHourMinute(item.hour, item.minute),
                            style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                                textDecoration = if (isDisabled) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurface
                        )
                        PriorityBadge(
                            tier = resolvedPolicy.tier,
                            compact = true,
                            customLabel = resolvedPolicy.priorityProfileName,
                            customColors = tierColors
                        )
                        if (!item.useGlobalTierDefaults) {
                            CustomModifiedBadge()
                        }
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMediumEmphasized.copy(
                            textDecoration = if (isDisabled) TextDecoration.LineThrough else TextDecoration.None
                        ),
                        color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            if (isDisabled) append("Off · ")
                            if (preSummary != "Off") append("Pre: $preSummary · ")
                            when {
                                resolvedPolicy.tier == PriorityTier.LOW -> append("Quiet reminder")
                                resolvedPolicy.allowSnooze -> append("Snooze ${resolvedPolicy.snoozeDurationMin}m")
                                else -> append("No snooze")
                            }
                            if (resolvedPolicy.veryHighDismissalMode != null) {
                                append(" · ${resolvedPolicy.veryHighDismissalMode.displayName}")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = item.isEnabled,
                    onCheckedChange = { enabled -> onToggleItemEnabled(item, enabled) },
                    modifier = Modifier.semantics {
                        contentDescription = "Enable ${item.title}"
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tierColors.onAccent,
                        checkedTrackColor = tierColors.accent
                    )
                )

                IconButton(
                    onClick = { onDeleteItem(item) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${item.title}",
                        tint = semanticColors.statusDanger
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TemplateItemEditorSheet(
    item: TemplateItem,
    prioritySettings: PrioritySettings,
    priorityProfiles: List<PriorityProfile>,
    systemHealth: SystemHealthSnapshot,
    use24HourClock: Boolean,
    formatHourMinute: (Int, Int) -> String,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopPreviewVibration: () -> Unit = {},
    onSaveOverridesAsPriorityProfile: (
        name: String,
        baseTier: PriorityTier,
        accentColorArgb: Long?,
        baseProfile: TierDefaultProfile,
        overrides: ItemPriorityOverrides,
        linkItemId: String?,
        onCreated: (PriorityProfile) -> Unit
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onDismiss: () -> Unit,
    onSave: (TemplateItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalCalarmColors.current
    val soundManager = LocalAlarmSoundManager.current

    DisposableEffect(soundManager) {
        onDispose {
            soundManager?.stopPreview()
        }
    }

    val profilesById = remember(priorityProfiles) { priorityProfiles.associateBy { it.id } }
    val initialPolicy = remember(item, prioritySettings, profilesById) {
        EffectiveAlertPolicyResolver.resolve(item, prioritySettings, profilesById)
    }

    var hour by remember(item) { mutableIntStateOf(item.hour) }
    var minute by remember(item) { mutableIntStateOf(item.minute) }
    var title by remember(item) { mutableStateOf(item.title) }
    var note by remember(item) { mutableStateOf(item.note) }
    var selectedProfileId by remember(item) {
        mutableStateOf(
            item.priorityProfileId?.takeIf { it in profilesById }
                ?: PriorityProfile.builtInIdFor(item.priorityTier)
        )
    }
    val selectedProfile = remember(priorityProfiles, selectedProfileId) {
        priorityProfiles.firstOrNull { it.id == selectedProfileId }
            ?: priorityProfiles.firstOrNull { it.id == PriorityProfile.builtInIdFor(item.priorityTier) }
            ?: priorityProfiles.first()
    }
    val priorityTier = selectedProfile.baseTier
    val activeProfile = selectedProfile.config
    val tierColors = semanticColors.forProfile(selectedProfile)

    var hasCustomPreReminders by remember(item) {
        mutableStateOf(!item.useGlobalTierDefaults && item.overrides?.preReminders != null)
    }
    var preMinutes by remember(item) {
        mutableStateOf(initialPolicy.preReminders.leadMinutes)
    }
    var liveCountdownEnabled by remember(item) {
        mutableStateOf(initialPolicy.preReminders.enableLiveCountdown)
    }

    var alertMode by remember(item) { mutableStateOf(initialPolicy.alertMode) }
    var vibrationPattern by remember(item) { mutableStateOf(initialPolicy.vibrationPattern) }
    var vibrationProfile by remember(item) { mutableStateOf(initialPolicy.vibrationProfile) }
    var ringtoneUri by remember(item) {
        mutableStateOf(
            if (item.useGlobalTierDefaults) {
                null
            } else {
                (item.overrides?.ringtoneUri ?: item.ringtoneUri)?.takeIf { it.isNotBlank() }
            }
        )
    }
    var ringtoneTitle by remember(item) {
        mutableStateOf(
            if (ringtoneUri.isNullOrBlank()) {
                null
            } else {
                (item.overrides?.ringtoneTitle ?: item.ringtoneTitle)?.takeIf { it.isNotBlank() }
            }
        )
    }
    var crescendo by remember(item) { mutableStateOf(initialPolicy.crescendoEnabled) }
    var allowSnooze by remember(item) { mutableStateOf(initialPolicy.allowSnooze) }
    var snoozeMin by remember(item) { mutableIntStateOf(initialPolicy.snoozeDurationMin) }
    var maxSnoozeCount by remember(item) { mutableIntStateOf(initialPolicy.maxSnoozeCount) }
    var dismissChallenge by remember(item) { mutableStateOf(initialPolicy.highDismissChallenge) }
    var veryHighDismissalOverride by remember(item) {
        mutableStateOf(item.overrides?.veryHighConfig?.dismissalMode)
    }
    var showSaveGroupDialog by remember { mutableStateOf(false) }

    fun applyProfileDefaults(profile: TierDefaultProfile) {
        hasCustomPreReminders = false
        preMinutes = profile.preReminders.leadMinutes
        liveCountdownEnabled = profile.preReminders.enableLiveCountdown
        alertMode = profile.alertMode
        vibrationPattern = profile.vibrationPattern
        vibrationProfile = profile.vibrationProfile
        ringtoneUri = null
        ringtoneTitle = null
        crescendo = profile.crescendoEnabled
        allowSnooze = profile.allowSnooze
        snoozeMin = profile.snoozeDurationMin
        maxSnoozeCount = profile.maxSnoozeCount
        dismissChallenge = profile.highDismissChallenge
        veryHighDismissalOverride = null
    }

    fun computeOverrides(): ItemPriorityOverrides? {
        val existingPre = item.overrides?.preReminders
        val preChanged = preMinutes.sortedDescending() != activeProfile.preReminders.leadMinutes.sortedDescending() ||
            liveCountdownEnabled != activeProfile.preReminders.enableLiveCountdown
        val preOverride = if (hasCustomPreReminders || preChanged) {
            PreReminderConfig(
                leadMinutes = preMinutes,
                enableLiveCountdown = liveCountdownEnabled,
                liveCountdownLeadMinutes = existingPre?.liveCountdownLeadMinutes
                    ?: activeProfile.preReminders.liveCountdownLeadMinutes,
                subtleVibrate = existingPre?.subtleVibrate
                    ?: activeProfile.preReminders.subtleVibrate
            )
        } else {
            null
        }
        val customMode = if (priorityTier == PriorityTier.HIGH && alertMode != activeProfile.alertMode) {
            alertMode
        } else {
            null
        }
        val customVib = if (vibrationPattern != activeProfile.vibrationPattern) vibrationPattern else null
        val cleanVibProfile = vibrationProfile.sanitized()
        val customVibProfile = if (cleanVibProfile != activeProfile.vibrationProfile.sanitized()) {
            cleanVibProfile
        } else {
            null
        }
        val playsAudio = priorityTier == PriorityTier.VERY_HIGH ||
            (priorityTier == PriorityTier.HIGH && alertMode != AlertMode.VIBRATE_ONLY)
        val customRingtoneUri = if (playsAudio) {
            ringtoneUri?.takeIf { it.isNotBlank() && it != activeProfile.ringtoneUri }
        } else {
            null
        }
        val customRingtoneTitle = if (customRingtoneUri != null) {
            ringtoneTitle?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val customCresc = if (priorityTier == PriorityTier.HIGH && crescendo != activeProfile.crescendoEnabled) {
            crescendo
        } else {
            null
        }
        val customAllowSnooze = if (priorityTier != PriorityTier.LOW && allowSnooze != activeProfile.allowSnooze) {
            allowSnooze
        } else {
            null
        }
        val customSnooze = if (priorityTier != PriorityTier.LOW && allowSnooze && snoozeMin != activeProfile.snoozeDurationMin) {
            snoozeMin
        } else {
            null
        }
        val customMaxSnooze = if (
            (priorityTier == PriorityTier.MEDIUM || priorityTier == PriorityTier.HIGH) &&
            allowSnooze &&
            maxSnoozeCount != activeProfile.maxSnoozeCount
        ) {
            maxSnoozeCount
        } else {
            null
        }
        val customChallenge = if (
            priorityTier == PriorityTier.HIGH &&
            dismissChallenge != activeProfile.highDismissChallenge
        ) {
            dismissChallenge
        } else {
            null
        }
        val existingVh = item.overrides?.veryHighConfig
        val customVhConfig = if (priorityTier == PriorityTier.VERY_HIGH) {
            when {
                veryHighDismissalOverride != null && veryHighDismissalOverride != activeProfile.veryHighConfig.dismissalMode ->
                    (existingVh ?: activeProfile.veryHighConfig).copy(
                        dismissalMode = veryHighDismissalOverride!!
                    )
                existingVh != null -> {
                    val resetMode = existingVh.copy(
                        dismissalMode = activeProfile.veryHighConfig.dismissalMode
                    )
                    if (resetMode != activeProfile.veryHighConfig) resetMode else null
                }
                else -> null
            }
        } else {
            null
        }

        val anyOverride = preOverride != null ||
            customMode != null ||
            customVib != null ||
            customVibProfile != null ||
            customRingtoneUri != null ||
            customCresc != null ||
            customAllowSnooze != null ||
            customSnooze != null ||
            customMaxSnooze != null ||
            customChallenge != null ||
            customVhConfig != null

        if (!anyOverride) return null
        return ItemPriorityOverrides(
            preReminders = preOverride,
            alertMode = customMode,
            vibrationPattern = customVib,
            vibrationProfile = customVibProfile,
            ringtoneUri = customRingtoneUri,
            ringtoneTitle = customRingtoneTitle,
            crescendoEnabled = customCresc,
            allowSnooze = customAllowSnooze,
            snoozeDurationMin = customSnooze,
            maxSnoozeCount = customMaxSnooze,
            highDismissChallenge = customChallenge,
            veryHighConfig = customVhConfig
        )
    }

    val currentOverrides = computeOverrides()
    val hasActiveOverrides = currentOverrides != null

    val tierIssues = remember(systemHealth, priorityTier) {
        systemHealth.issuesFor(priorityTier)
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
                .imePadding()
                .navigationBarsPadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "sheet_title") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Configure Item",
                            style = MaterialTheme.typography.headlineMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (hasActiveOverrides) {
                                CustomModifiedBadge()
                            }
                            PriorityBadge(
                                tier = priorityTier,
                                compact = true,
                                customLabel = selectedProfile.name,
                                customColors = tierColors
                            )
                        }
                    }
                }

                item(key = "time_selector") {
                    CompactTimeSelector(
                        hour = hour,
                        minute = minute,
                        use24HourClock = use24HourClock,
                        timeRevision = 0,
                        formattedTime = formatHourMinute(hour, minute),
                        relativeCaption = "Tap to adjust with Keypad or Clock Dial",
                        accentColor = tierColors.accent,
                        onTimeChanged = { newH, newM ->
                            hour = newH
                            minute = newM
                        }
                    )
                }

                item(key = "label_fields") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Note / Checklist (optional)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                item(key = "priority_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Priority Group",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PriorityProfileSelector(
                            profiles = priorityProfiles,
                            selectedProfileId = selectedProfile.id,
                            selectedTier = priorityTier,
                            veryHighDismissalMode = veryHighDismissalOverride
                                ?: activeProfile.veryHighConfig.dismissalMode,
                            onSelectProfile = { nextProfile ->
                                selectedProfileId = nextProfile.id
                                applyProfileDefaults(nextProfile.config)
                            }
                        )
                    }
                }

                if (hasActiveOverrides) {
                    item(key = "custom_overrides_bar") {
                        CustomOverridesActionBar(
                            profileName = selectedProfile.name,
                            accentColors = tierColors,
                            onResetOverrides = { applyProfileDefaults(activeProfile) },
                            onSaveAsGroup = { showSaveGroupDialog = true }
                        )
                    }
                }

                item(key = "permission_guardrail") {
                    InlinePermissionGuardrail(
                        tier = priorityTier,
                        issues = tierIssues,
                        onFixCheck = onFixCheck
                    )
                }

                item(key = "pre_reminders") {
                    PreReminderSelector(
                        selectedMinutes = preMinutes,
                        defaultMinutes = activeProfile.preReminders.leadMinutes,
                        isOverridden = hasCustomPreReminders,
                        liveCountdownEnabled = liveCountdownEnabled,
                        showLiveCountdownToggle = priorityTier == PriorityTier.HIGH || priorityTier == PriorityTier.VERY_HIGH,
                        onMinutesChange = { updated ->
                            preMinutes = updated
                            hasCustomPreReminders = updated.sortedDescending() != activeProfile.preReminders.leadMinutes.sortedDescending() ||
                                liveCountdownEnabled != activeProfile.preReminders.enableLiveCountdown
                        },
                        onLiveCountdownChange = { enabled ->
                            liveCountdownEnabled = enabled
                            hasCustomPreReminders = preMinutes.sortedDescending() != activeProfile.preReminders.leadMinutes.sortedDescending() ||
                                enabled != activeProfile.preReminders.enableLiveCountdown
                        },
                        onResetToDefault = {
                            hasCustomPreReminders = false
                            preMinutes = activeProfile.preReminders.leadMinutes
                            liveCountdownEnabled = activeProfile.preReminders.enableLiveCountdown
                        },
                        tier = priorityTier,
                        customColors = tierColors,
                        profileDisplayName = selectedProfile.name
                    )
                }

                if (priorityTier == PriorityTier.HIGH) {
                    item(key = "alert_mode") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Alert Mode",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            ExpressiveConnectedButtonGroup(
                                options = listOf(
                                    AlertMode.SOUND_AND_VIBRATE,
                                    AlertMode.VIBRATE_ONLY,
                                    AlertMode.SOUND_ONLY
                                ),
                                selectedOption = alertMode,
                                onSelect = { alertMode = it },
                                accentColor = tierColors.accent,
                                onAccentColor = tierColors.onAccent,
                                minHeight = 48.dp,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) { mode, isSelected ->
                                val label = when (mode) {
                                    AlertMode.SOUND_AND_VIBRATE -> "Sound+Vibe"
                                    AlertMode.VIBRATE_ONLY -> "Vibrate"
                                    AlertMode.SOUND_ONLY -> "Sound"
                                }
                                Text(
                                    text = label,
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelMediumEmphasized
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (priorityTier == PriorityTier.VERY_HIGH || (priorityTier == PriorityTier.HIGH && alertMode != AlertMode.VIBRATE_ONLY)) {
                    item(key = "alarm_sound") {
                        AlarmSoundSelectorRow(
                            title = "Alarm sound",
                            selectedUri = ringtoneUri,
                            selectedTitle = ringtoneTitle,
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent,
                            allowUseTierDefault = true,
                            tierDefaultUri = activeProfile.ringtoneUri,
                            tierDefaultTitle = activeProfile.ringtoneTitle,
                            onSelectSound = { uri, label ->
                                ringtoneUri = uri
                                ringtoneTitle = label
                            }
                        )
                    }
                }

                if (priorityTier != PriorityTier.HIGH || alertMode != AlertMode.SOUND_ONLY) {
                    item(key = "vibration_pattern") {
                        VibrationSelectorRow(
                            selectedPattern = vibrationPattern,
                            profile = vibrationProfile,
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent,
                            onPatternSelected = { vibrationPattern = it },
                            onProfileChanged = { vibrationProfile = it },
                            onPreviewPattern = onPreviewVibration,
                            onRecorderTap = onRecorderTap,
                            onStopPreview = onStopPreviewVibration
                        )
                    }
                }

                if (priorityTier == PriorityTier.HIGH && alertMode != AlertMode.VIBRATE_ONLY) {
                    item(key = "crescendo") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                .toggleable(
                                    value = crescendo,
                                    role = Role.Switch,
                                    onValueChange = { crescendo = it }
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Gradual volume fade-in", style = MaterialTheme.typography.titleMediumEmphasized)
                                Text(
                                    "Smoothly raises alarm volume over 20 seconds",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = crescendo,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = tierColors.onAccent,
                                    checkedTrackColor = tierColors.accent
                                )
                            )
                        }
                    }
                }

                if (priorityTier != PriorityTier.LOW) {
                    item(key = "snooze") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    .toggleable(
                                        value = allowSnooze,
                                        role = Role.Switch,
                                        onValueChange = { allowSnooze = it }
                                    )
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Allow snooze", style = MaterialTheme.typography.titleMediumEmphasized)
                                    Text(
                                        text = if (priorityTier == PriorityTier.VERY_HIGH) {
                                            "When off, dismissal gate is required; anti-ignore still re-triggers if missed"
                                        } else {
                                            "Show snooze options while this alarm rings"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = allowSnooze,
                                    onCheckedChange = null,
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = tierColors.onAccent,
                                        checkedTrackColor = tierColors.accent
                                    )
                                )
                            }

                            if (allowSnooze) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "Snooze duration",
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    ExpressiveConnectedButtonGroup(
                                        options = listOf(5, 10, 15, 20, 30),
                                        selectedOption = snoozeMin,
                                        onSelect = { snoozeMin = it },
                                        accentColor = tierColors.accent,
                                        onAccentColor = tierColors.onAccent,
                                        minHeight = 48.dp,
                                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                    ) { mins, isSelected ->
                                        Text(
                                            text = "${mins}m",
                                            style = if (isSelected) {
                                                MaterialTheme.typography.labelMediumEmphasized
                                            } else {
                                                MaterialTheme.typography.labelMedium
                                            }
                                        )
                                    }
                                }

                                if (priorityTier == PriorityTier.MEDIUM || priorityTier == PriorityTier.HIGH) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "Max snoozes allowed",
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        ExpressiveConnectedButtonGroup(
                                            options = listOf(0, 1, 2, 3, 5),
                                            selectedOption = maxSnoozeCount,
                                            onSelect = { maxSnoozeCount = it },
                                            accentColor = tierColors.accent,
                                            onAccentColor = tierColors.onAccent,
                                            minHeight = 48.dp,
                                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                                        ) { count, isSelected ->
                                            Text(
                                                text = if (count == 0) "∞" else "${count}x",
                                                style = if (isSelected) {
                                                    MaterialTheme.typography.labelMediumEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelMedium
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (priorityTier == PriorityTier.HIGH) {
                    item(key = "high_dismiss") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Dismiss style",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                DismissChallenge.entries.forEach { challenge ->
                                    FilterChip(
                                        selected = dismissChallenge == challenge,
                                        onClick = { dismissChallenge = challenge },
                                        label = { Text(challenge.displayName) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = tierColors.container,
                                            selectedLabelColor = tierColors.onContainer
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                if (priorityTier == PriorityTier.VERY_HIGH) {
                    item(key = "very_high_gate") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Dismissal gate",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val defaultGate = activeProfile.veryHighConfig.dismissalMode
                                val activeGate = veryHighDismissalOverride ?: defaultGate
                                VeryHighDismissalMode.entries.forEach { mode ->
                                    val chipLabel = if (mode == defaultGate) {
                                        "${mode.displayName} (Default)"
                                    } else {
                                        mode.displayName
                                    }
                                    FilterChip(
                                        selected = activeGate == mode,
                                        onClick = {
                                            veryHighDismissalOverride = if (mode == defaultGate) null else mode
                                        },
                                        label = { Text(chipLabel) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = tierColors.container,
                                            selectedLabelColor = tierColors.onContainer
                                        ),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(6.dp)) }
            }

            HorizontalDivider(color = semanticColors.hairlineBorder)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Button(
                    onClick = {
                        val overrides = computeOverrides()
                        onSave(
                            item.copy(
                                title = title.trim().ifBlank { "${selectedProfile.name} Alert" },
                                note = note.trim(),
                                hour = hour,
                                minute = minute,
                                ringtoneUri = overrides?.ringtoneUri,
                                ringtoneTitle = overrides?.ringtoneTitle,
                                priorityTier = priorityTier,
                                priorityProfileId = selectedProfile.id,
                                useGlobalTierDefaults = overrides == null,
                                overrides = overrides
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tierColors.accent,
                        contentColor = tierColors.onAccent
                    )
                ) {
                    Text(
                        text = "Save ${selectedProfile.name} Item",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showSaveGroupDialog && currentOverrides != null) {
        SaveAsPriorityGroupDialog(
            baseTier = priorityTier,
            existingProfiles = priorityProfiles,
            initialAccentArgb = selectedProfile.accentColorArgb,
            onDismiss = { showSaveGroupDialog = false },
            onConfirm = { name, accentArgb ->
                showSaveGroupDialog = false
                onSaveOverridesAsPriorityProfile(
                    name,
                    priorityTier,
                    accentArgb,
                    activeProfile,
                    currentOverrides,
                    item.id
                ) { created ->
                    selectedProfileId = created.id
                    applyProfileDefaults(created.config)
                }
            }
        )
    }
}
