package dev.calarm.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.CompactTimeSelector
import dev.calarm.app.ui.components.InlinePermissionGuardrail
import dev.calarm.app.ui.components.PreReminderSelector
import dev.calarm.app.ui.components.PriorityTierSelector
import dev.calarm.app.ui.components.VariableVibrationDesigner
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalReducedMotion
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private enum class QuickDestination {
    TODAY,
    TOMORROW,
    PICK_DATE,
    TEMPLATE
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickScheduleSheet(
    state: CalarmUiState,
    initialDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onFixPermission: (DiagnosticCheck) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (Float) -> Unit,
    onCreate: (
        title: String,
        hour: Int,
        minute: Int,
        priorityTier: PriorityTier,
        targetDate: LocalDate,
        targetTemplateId: String?,
        note: String,
        useGlobalTierDefaults: Boolean,
        overrides: ItemPriorityOverrides?,
        alertMode: AlertMode?,
        vibrationPattern: VibrationPattern?,
        snoozeDurationMin: Int?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }

    val today = remember { LocalDate.now() }
    val defaultTrigger = remember(initialDate) {
        val nowPlus30 = LocalDateTime.now().plusMinutes(30)
        if (initialDate == today) {
            nowPlus30.toLocalTime()
        } else {
            LocalTime.of(9, 0)
        }
    }

    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(defaultTrigger.hour) }
    var minute by remember { mutableIntStateOf(defaultTrigger.minute) }
    var timeRevision by remember { mutableIntStateOf(0) }

    var selectedTier by remember { mutableStateOf(PriorityTier.HIGH) }
    val activeProfile = state.prioritySettings.profileFor(selectedTier)

    var hasCustomPreReminders by remember { mutableStateOf(false) }
    var selectedPreMinutes by remember {
        mutableStateOf(activeProfile.preReminders.leadMinutes)
    }
    var liveCountdownEnabled by remember {
        mutableStateOf(activeProfile.preReminders.enableLiveCountdown)
    }

    var destination by remember(initialDate) {
        mutableStateOf(
            when (initialDate) {
                today -> QuickDestination.TODAY
                today.plusDays(1) -> QuickDestination.TOMORROW
                else -> QuickDestination.PICK_DATE
            }
        )
    }
    var pickedDate by remember(initialDate) { mutableStateOf(initialDate) }
    var showDatePicker by remember { mutableStateOf(false) }

    val userTemplates = remember(state.templates) {
        state.templates.filterNot { it.id.startsWith("quick_schedule_") }
    }
    var selectedTemplateId by remember(userTemplates) {
        mutableStateOf(userTemplates.firstOrNull()?.id)
    }

    var showMoreOptions by remember { mutableStateOf(false) }
    var customAlertMode by remember { mutableStateOf<AlertMode?>(null) }
    var customVibration by remember { mutableStateOf<VibrationPattern?>(null) }
    var customVibrationProfile by remember { mutableStateOf<VariableVibrationProfile?>(null) }
    var customSnoozeMin by remember { mutableStateOf<Int?>(null) }
    var customVeryHighDismissal by remember { mutableStateOf<VeryHighDismissalMode?>(null) }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val tierColors = semanticColors.forTier(selectedTier)
    val effectiveDate = remember(destination, pickedDate, hour, minute, today) {
        when (destination) {
            QuickDestination.TODAY -> {
                val candidate = LocalDateTime.of(today, LocalTime.of(hour, minute))
                if (candidate.isBefore(LocalDateTime.now().plusSeconds(5))) {
                    today.plusDays(1)
                } else {
                    today
                }
            }
            QuickDestination.TOMORROW -> today.plusDays(1)
            QuickDestination.PICK_DATE -> pickedDate
            QuickDestination.TEMPLATE -> today
        }
    }

    val relativeCaption = remember(effectiveDate, hour, minute, destination, today) {
        if (destination == QuickDestination.TEMPLATE) {
            val tplName = userTemplates.firstOrNull { it.id == selectedTemplateId }?.name ?: "Template"
            "Adds directly to \"$tplName\""
        } else {
            val targetDt = LocalDateTime.of(effectiveDate, LocalTime.of(hour, minute))
            val mins = Duration.between(LocalDateTime.now(), targetDt).toMinutes().coerceAtLeast(1)
            val datePrefix = when (effectiveDate) {
                today -> "Today"
                today.plusDays(1) -> if (destination == QuickDestination.TODAY) "Tomorrow (passed today)" else "Tomorrow"
                else -> effectiveDate.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
            }
            val delta = when {
                mins >= 1440 -> "in ${mins / 1440}d ${(mins % 1440) / 60}h"
                mins >= 60 -> "in ${mins / 60}h ${mins % 60}m"
                else -> "in ${mins}m"
            }
            "$datePrefix · $delta"
        }
    }

    val formattedTime = state.formatHourMinute(hour, minute)
    val quickSuggestions = remember { listOf("Medication", "Meeting", "Call", "Laundry", "Stretch") }
    val tierIssues = remember(state.systemHealth, selectedTier) {
        state.systemHealth.issuesFor(selectedTier)
    }

    fun applyQuickOffset(addMinutes: Long) {
        val dt = LocalDateTime.now().plusMinutes(addMinutes)
        hour = dt.hour
        minute = dt.minute
        timeRevision++
        if (destination != QuickDestination.TEMPLATE) {
            destination = if (dt.toLocalDate() == today) QuickDestination.TODAY else QuickDestination.TOMORROW
            pickedDate = dt.toLocalDate()
        }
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
                item(key = "sheet_header") {
                    Text(
                        text = "Quick Schedule",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                item(key = "title_input") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("What needs to happen?") },
                            placeholder = { Text("e.g., Take medication, Design review") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { keyboardController?.hide() }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )

                        AnimatedVisibility(
                            visible = title.isBlank(),
                            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut()
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickSuggestions) { suggestion ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { title = suggestion },
                                        label = { Text(suggestion) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "time_picker") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CompactTimeSelector(
                            hour = hour,
                            minute = minute,
                            use24HourClock = state.preferences.use24HourClock,
                            timeRevision = timeRevision,
                            formattedTime = formattedTime,
                            relativeCaption = relativeCaption,
                            accentColor = tierColors.accent,
                            onTimeChanged = { newH, newM ->
                                hour = newH
                                minute = newM
                            }
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { applyQuickOffset(15L) },
                                    label = { Text("+15m") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { applyQuickOffset(30L) },
                                    label = { Text("+30m") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { applyQuickOffset(60L) },
                                    label = { Text("+1h") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = { applyQuickOffset(120L) },
                                    label = { Text("+2h") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                            item {
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        hour = 8
                                        minute = 0
                                        timeRevision++
                                        if (destination != QuickDestination.TEMPLATE) {
                                            destination = QuickDestination.TOMORROW
                                            pickedDate = today.plusDays(1)
                                        }
                                    },
                                    label = { Text("Tomorrow 8 AM") },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }
                }

                item(key = "priority_selector") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Priority Tier",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        PriorityTierSelector(
                            selected = selectedTier,
                            veryHighDismissalMode = customVeryHighDismissal
                                ?: state.prioritySettings.veryHigh.veryHighConfig.dismissalMode,
                            onSelect = { nextTier ->
                                selectedTier = nextTier
                                val nextProfile = state.prioritySettings.profileFor(nextTier)
                                if (!hasCustomPreReminders) {
                                    selectedPreMinutes = nextProfile.preReminders.leadMinutes
                                    liveCountdownEnabled = nextProfile.preReminders.enableLiveCountdown
                                }
                            }
                        )
                    }
                }

                item(key = "permission_guardrail") {
                    InlinePermissionGuardrail(
                        tier = selectedTier,
                        issues = tierIssues,
                        onFixCheck = onFixPermission
                    )
                }

                item(key = "pre_reminders") {
                    PreReminderSelector(
                        selectedMinutes = selectedPreMinutes,
                        defaultMinutes = activeProfile.preReminders.leadMinutes,
                        isOverridden = hasCustomPreReminders,
                        liveCountdownEnabled = liveCountdownEnabled,
                        showLiveCountdownToggle = selectedTier == PriorityTier.HIGH || selectedTier == PriorityTier.VERY_HIGH,
                        onMinutesChange = { updated ->
                            selectedPreMinutes = updated
                            hasCustomPreReminders = updated.sortedDescending() != activeProfile.preReminders.leadMinutes.sortedDescending() ||
                                liveCountdownEnabled != activeProfile.preReminders.enableLiveCountdown
                        },
                        onLiveCountdownChange = { enabled ->
                            liveCountdownEnabled = enabled
                            hasCustomPreReminders = selectedPreMinutes.sortedDescending() != activeProfile.preReminders.leadMinutes.sortedDescending() ||
                                enabled != activeProfile.preReminders.enableLiveCountdown
                        },
                        onResetToDefault = {
                            hasCustomPreReminders = false
                            selectedPreMinutes = activeProfile.preReminders.leadMinutes
                            liveCountdownEnabled = activeProfile.preReminders.enableLiveCountdown
                        },
                        tier = selectedTier
                    )
                }

                item(key = "destination") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "When & Where",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = destination == QuickDestination.TODAY,
                                onClick = {
                                    destination = QuickDestination.TODAY
                                    pickedDate = today
                                },
                                label = { Text("Today") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tierColors.container,
                                    selectedLabelColor = tierColors.onContainer
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            FilterChip(
                                selected = destination == QuickDestination.TOMORROW,
                                onClick = {
                                    destination = QuickDestination.TOMORROW
                                    pickedDate = today.plusDays(1)
                                },
                                label = { Text("Tomorrow") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tierColors.container,
                                    selectedLabelColor = tierColors.onContainer
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            FilterChip(
                                selected = destination == QuickDestination.PICK_DATE,
                                onClick = { showDatePicker = true },
                                leadingIcon = {
                                    Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = {
                                    Text(
                                        if (destination == QuickDestination.PICK_DATE) {
                                            pickedDate.format(DateTimeFormatter.ofPattern("MMM d"))
                                        } else {
                                            "Pick Date"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tierColors.container,
                                    selectedLabelColor = tierColors.onContainer
                                ),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                            if (userTemplates.isNotEmpty()) {
                                FilterChip(
                                    selected = destination == QuickDestination.TEMPLATE,
                                    onClick = { destination = QuickDestination.TEMPLATE },
                                    label = { Text("Add to Template") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = tierColors.container,
                                        selectedLabelColor = tierColors.onContainer
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = destination == QuickDestination.TEMPLATE && userTemplates.isNotEmpty(),
                            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut()
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(userTemplates, key = { it.id }) { tpl ->
                                    FilterChip(
                                        selected = selectedTemplateId == tpl.id,
                                        onClick = { selectedTemplateId = tpl.id },
                                        label = { Text(tpl.name) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "more_options") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f))
                            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showMoreOptions = !showMoreOptions }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = null,
                                    tint = tierColors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "More alert options",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = if (showMoreOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = if (showMoreOptions) "Collapse options" else "Expand options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        AnimatedVisibility(
                            visible = showMoreOptions,
                            enter = if (reducedMotion) EnterTransition.None else expandVertically() + fadeIn(),
                            exit = if (reducedMotion) ExitTransition.None else shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedTextField(
                                    value = note,
                                    onValueChange = { note = it },
                                    label = { Text("Note / Checklist (optional)") },
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (selectedTier == PriorityTier.HIGH) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Alert mode", style = MaterialTheme.typography.labelLarge)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            val currentMode = customAlertMode ?: activeProfile.alertMode
                                            listOf(
                                                AlertMode.SOUND_AND_VIBRATE to "Sound + Vibrate",
                                                AlertMode.VIBRATE_ONLY to "Vibrate Only",
                                                AlertMode.SOUND_ONLY to "Sound Only"
                                            ).forEach { (mode, label) ->
                                                FilterChip(
                                                    selected = currentMode == mode,
                                                    onClick = { customAlertMode = mode },
                                                    label = { Text(label) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                )
                                            }
                                        }
                                    }
                                }

                                val effectiveAlertMode = customAlertMode ?: activeProfile.alertMode
                                if (selectedTier != PriorityTier.HIGH || effectiveAlertMode != AlertMode.SOUND_ONLY) {
                                    val currentVib = customVibration ?: activeProfile.vibrationPattern
                                    val currentVibProfile = customVibrationProfile ?: activeProfile.vibrationProfile
                                    VariableVibrationDesigner(
                                        selectedPattern = currentVib,
                                        profile = currentVibProfile,
                                        accentColor = tierColors.accent,
                                        onAccentColor = tierColors.onAccent,
                                        onPatternSelected = { customVibration = it },
                                        onProfileChanged = { customVibrationProfile = it },
                                        onPreviewPattern = onPreviewVibration,
                                        onRecorderTap = onRecorderTap,
                                        title = "Vibration pattern"
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Snooze duration", style = MaterialTheme.typography.labelLarge)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        val currentSnooze = customSnoozeMin ?: activeProfile.snoozeDurationMin
                                        listOf(5, 10, 15, 20, 30).forEach { mins ->
                                            FilterChip(
                                                selected = currentSnooze == mins,
                                                onClick = { customSnoozeMin = mins },
                                                label = { Text("${mins}m") },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                        }
                                    }
                                }

                                if (selectedTier == PriorityTier.VERY_HIGH) {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("Dismissal gate override", style = MaterialTheme.typography.labelLarge)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            val currentGate = customVeryHighDismissal
                                                ?: activeProfile.veryHighConfig.dismissalMode
                                            VeryHighDismissalMode.entries.forEach { mode ->
                                                FilterChip(
                                                    selected = currentGate == mode,
                                                    onClick = { customVeryHighDismissal = mode },
                                                    label = { Text(mode.displayName) },
                                                    modifier = Modifier.minimumInteractiveComponentSize()
                                                )
                                            }
                                        }
                                    }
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
                        val preOverride = if (hasCustomPreReminders) {
                            PreReminderConfig(
                                leadMinutes = selectedPreMinutes,
                                enableLiveCountdown = liveCountdownEnabled,
                                liveCountdownLeadMinutes = activeProfile.preReminders.liveCountdownLeadMinutes
                            )
                        } else {
                            null
                        }
                        val vhOverride = customVeryHighDismissal?.let { mode ->
                            activeProfile.veryHighConfig.copy(dismissalMode = mode)
                        }
                        val cleanCustomVibProfile = customVibrationProfile?.sanitized()?.takeIf {
                            it != activeProfile.vibrationProfile.sanitized()
                        }
                        val itemOverrides = if (
                            preOverride != null ||
                            customAlertMode != null ||
                            customVibration != null ||
                            cleanCustomVibProfile != null ||
                            customSnoozeMin != null ||
                            vhOverride != null
                        ) {
                            ItemPriorityOverrides(
                                preReminders = preOverride,
                                alertMode = customAlertMode,
                                vibrationPattern = customVibration,
                                vibrationProfile = cleanCustomVibProfile,
                                snoozeDurationMin = customSnoozeMin,
                                veryHighConfig = vhOverride
                            )
                        } else {
                            null
                        }

                        onCreate(
                            title.trim().ifBlank { "${selectedTier.displayName} Alert" },
                            hour,
                            minute,
                            selectedTier,
                            effectiveDate,
                            if (destination == QuickDestination.TEMPLATE) selectedTemplateId else null,
                            note.trim(),
                            itemOverrides == null,
                            itemOverrides,
                            customAlertMode,
                            customVibration,
                            customSnoozeMin
                        )
                        onDismiss()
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
                        text = "Schedule ${selectedTier.displayName} Alert · $formattedTime",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        destination = QuickDestination.PICK_DATE
                    }
                    showDatePicker = false
                }) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
