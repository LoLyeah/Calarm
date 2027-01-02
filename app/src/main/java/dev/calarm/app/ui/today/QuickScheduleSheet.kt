package dev.calarm.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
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
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.ItemPriorityOverrides
import dev.calarm.app.domain.model.PreReminderConfig
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.AlarmSoundSelectorRow
import dev.calarm.app.ui.components.CompactTimeSelector
import dev.calarm.app.ui.components.CustomModifiedBadge
import dev.calarm.app.ui.components.CustomOverridesActionBar
import dev.calarm.app.ui.components.ExpressiveConnectedButtonGroup
import dev.calarm.app.ui.components.InlinePermissionGuardrail
import dev.calarm.app.ui.components.PreReminderSelector
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.PriorityProfileSelector
import dev.calarm.app.ui.components.SaveAsPriorityGroupDialog
import dev.calarm.app.ui.components.VibrationSelectorRow
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

private val QUICK_EEE_MMM_D_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val QUICK_MMM_D_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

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
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopPreviewVibration: () -> Unit = {},
    onSaveOverridesAsPriorityProfile: (
        name: String,
        baseTier: PriorityTier,
        accentColorArgb: Long?,
        baseProfile: TierDefaultProfile,
        overrides: ItemPriorityOverrides,
        onCreated: (PriorityProfile) -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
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
        snoozeDurationMin: Int?,
        ringtoneUri: String?,
        ringtoneTitle: String?,
        priorityProfileId: String?
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val today = state.now.toLocalDate()
    val defaultTrigger = remember(initialDate) {
        val nowPlus30 = LocalDateTime.now().plusMinutes(30)
        if (initialDate == today) {
            nowPlus30.toLocalTime()
        } else {
            LocalTime.of(9, 0)
        }
    }

    val availableProfiles = remember(state.priorityProfiles, state.prioritySettings) {
        if (state.priorityProfiles.isNotEmpty()) {
            state.priorityProfiles
        } else {
            PriorityProfile.builtInDefaults(state.prioritySettings)
        }
    }

    var title by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var hour by remember { mutableIntStateOf(defaultTrigger.hour) }
    var minute by remember { mutableIntStateOf(defaultTrigger.minute) }
    var timeRevision by remember { mutableIntStateOf(0) }

    var selectedProfileId by remember { mutableStateOf(PriorityProfile.BUILT_IN_HIGH_ID) }
    val selectedProfile = remember(availableProfiles, selectedProfileId) {
        availableProfiles.firstOrNull { it.id == selectedProfileId }
            ?: availableProfiles.firstOrNull { it.id == PriorityProfile.BUILT_IN_HIGH_ID }
            ?: availableProfiles.first()
    }
    val selectedTier = selectedProfile.baseTier
    val activeProfile = selectedProfile.config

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
    var showSaveGroupDialog by remember { mutableStateOf(false) }
    var customAlertMode by remember { mutableStateOf<AlertMode?>(null) }
    var customVibration by remember { mutableStateOf<VibrationPattern?>(null) }
    var customVibrationProfile by remember { mutableStateOf<VariableVibrationProfile?>(null) }
    var customRingtoneUri by remember { mutableStateOf<String?>(null) }
    var customRingtoneTitle by remember { mutableStateOf<String?>(null) }
    var customAllowSnooze by remember { mutableStateOf<Boolean?>(null) }
    var customSnoozeMin by remember { mutableStateOf<Int?>(null) }
    var customVeryHighDismissal by remember { mutableStateOf<VeryHighDismissalMode?>(null) }

    val tierColors = semanticColors.forProfile(selectedProfile)
    val adaptedTierAccent = tierColors.accent.adaptForTextOnSurface(isLight)
    val effectiveDate = remember(destination, pickedDate, hour, minute, today, state.nowEpochMs) {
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
            QuickDestination.PICK_DATE -> if (pickedDate.isBefore(today)) today else pickedDate
            QuickDestination.TEMPLATE -> today
        }
    }

    val pastPreReminderMinutes = remember(effectiveDate, hour, minute, destination, selectedPreMinutes, state.nowEpochMs) {
        if (destination == QuickDestination.TEMPLATE) {
            emptySet()
        } else {
            val targetDt = LocalDateTime.of(effectiveDate, LocalTime.of(hour, minute))
            val minutesUntil = Duration.between(LocalDateTime.now(), targetDt).toMinutes()
            selectedPreMinutes.filter { it.toLong() >= minutesUntil }.toSet()
        }
    }

    fun buildCurrentOverrides(): ItemPriorityOverrides? {
        val preOverride = if (
            selectedPreMinutes.sortedDescending() != activeProfile.preReminders.leadMinutes.sortedDescending() ||
            liveCountdownEnabled != activeProfile.preReminders.enableLiveCountdown
        ) {
            PreReminderConfig(
                leadMinutes = selectedPreMinutes,
                enableLiveCountdown = liveCountdownEnabled,
                liveCountdownLeadMinutes = activeProfile.preReminders.liveCountdownLeadMinutes,
                subtleVibrate = activeProfile.preReminders.subtleVibrate
            )
        } else {
            null
        }
        val effectiveCustomAlertMode = customAlertMode?.takeIf {
            selectedTier == PriorityTier.HIGH && it != activeProfile.alertMode
        }
        val effectiveCustomVibration = customVibration?.takeIf {
            it != activeProfile.vibrationPattern
        }
        val cleanCustomVibProfile = customVibrationProfile?.sanitized()?.takeIf {
            it != activeProfile.vibrationProfile.sanitized()
        }
        val effectiveMode = effectiveCustomAlertMode ?: activeProfile.alertMode
        val playsAudio = selectedTier == PriorityTier.VERY_HIGH ||
            (selectedTier == PriorityTier.HIGH && effectiveMode != AlertMode.VIBRATE_ONLY)
        val effectiveCustomRingtoneUri = if (playsAudio) {
            customRingtoneUri?.takeIf { it.isNotBlank() && it != activeProfile.ringtoneUri }
        } else {
            null
        }
        val effectiveCustomRingtoneTitle = if (effectiveCustomRingtoneUri != null) {
            customRingtoneTitle?.takeIf { it.isNotBlank() }
        } else {
            null
        }
        val effectiveAllowSnooze = if (selectedTier != PriorityTier.LOW) {
            customAllowSnooze?.takeIf { it != activeProfile.allowSnooze }
        } else {
            null
        }
        val effectiveSnoozeEnabled = effectiveAllowSnooze ?: activeProfile.allowSnooze
        val effectiveCustomSnoozeMin = if (selectedTier != PriorityTier.LOW && effectiveSnoozeEnabled) {
            customSnoozeMin?.takeIf { it != activeProfile.snoozeDurationMin }
        } else {
            null
        }
        val vhOverride = customVeryHighDismissal
            ?.takeIf { selectedTier == PriorityTier.VERY_HIGH && it != activeProfile.veryHighConfig.dismissalMode }
            ?.let { mode ->
                activeProfile.veryHighConfig.copy(dismissalMode = mode)
            }

        val hasAny = preOverride != null ||
            effectiveCustomAlertMode != null ||
            effectiveCustomVibration != null ||
            cleanCustomVibProfile != null ||
            effectiveCustomRingtoneUri != null ||
            effectiveAllowSnooze != null ||
            effectiveCustomSnoozeMin != null ||
            vhOverride != null
        if (!hasAny) return null
        return ItemPriorityOverrides(
            preReminders = preOverride,
            alertMode = effectiveCustomAlertMode,
            vibrationPattern = effectiveCustomVibration,
            vibrationProfile = cleanCustomVibProfile,
            ringtoneUri = effectiveCustomRingtoneUri,
            ringtoneTitle = effectiveCustomRingtoneTitle,
            allowSnooze = effectiveAllowSnooze,
            snoozeDurationMin = effectiveCustomSnoozeMin,
            veryHighConfig = vhOverride
        )
    }

    fun resetOverridesToActiveProfile(profile: TierDefaultProfile) {
        hasCustomPreReminders = false
        selectedPreMinutes = profile.preReminders.leadMinutes
        liveCountdownEnabled = profile.preReminders.enableLiveCountdown
        customAlertMode = null
        customVibration = null
        customVibrationProfile = null
        customRingtoneUri = null
        customRingtoneTitle = null
        customAllowSnooze = null
        customSnoozeMin = null
        customVeryHighDismissal = null
    }

    val currentOverrides = buildCurrentOverrides()
    val hasActiveOverrides = currentOverrides != null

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
                else -> effectiveDate.format(QUICK_EEE_MMM_D_FMT)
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

    val destinationOptions = remember(userTemplates.isNotEmpty()) {
        buildList {
            add(QuickDestination.TODAY)
            add(QuickDestination.TOMORROW)
            add(QuickDestination.PICK_DATE)
            if (userTemplates.isNotEmpty()) {
                add(QuickDestination.TEMPLATE)
            }
        }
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Schedule",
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
                                tier = selectedTier,
                                compact = true,
                                customLabel = selectedProfile.name,
                                customColors = tierColors
                            )
                        }
                    }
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
                            modifier = Modifier.fillMaxWidth()
                        )

                        AnimatedVisibility(
                            visible = title.isBlank(),
                            enter = if (reducedMotion) EnterTransition.None else expandVertically(
                                animationSpec = calarmDefaultSpatialSpec()
                            ) + fadeIn(calarmFastEffectsSpec()),
                            exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                                animationSpec = calarmDefaultSpatialSpec()
                            ) + fadeOut(calarmFastEffectsSpec())
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(quickSuggestions) { suggestion ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { title = suggestion },
                                        label = { Text(suggestion, style = MaterialTheme.typography.labelMedium) },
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
                            listOf(
                                15L to "+15m",
                                30L to "+30m",
                                60L to "+1h",
                                120L to "+2h"
                            ).forEach { (mins, label) ->
                                item(key = "offset_$mins") {
                                    FilterChip(
                                        selected = false,
                                        onClick = { applyQuickOffset(mins) },
                                        label = {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMediumEmphasized,
                                                color = adaptedTierAccent
                                            )
                                        },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                            item(key = "offset_tomorrow_8am") {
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
                                    label = {
                                        Text(
                                            text = "Tomorrow 8 AM",
                                            style = MaterialTheme.typography.labelMediumEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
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
                            profiles = availableProfiles,
                            selectedProfileId = selectedProfile.id,
                            selectedTier = selectedTier,
                            veryHighDismissalMode = customVeryHighDismissal
                                ?: activeProfile.veryHighConfig.dismissalMode,
                            onSelectProfile = { nextProfile ->
                                selectedProfileId = nextProfile.id
                                resetOverridesToActiveProfile(nextProfile.config)
                            }
                        )
                    }
                }

                if (hasActiveOverrides) {
                    item(key = "custom_overrides_bar") {
                        CustomOverridesActionBar(
                            profileName = selectedProfile.name,
                            accentColors = tierColors,
                            onResetOverrides = { resetOverridesToActiveProfile(activeProfile) },
                            onSaveAsGroup = { showSaveGroupDialog = true }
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
                        tier = selectedTier,
                        customColors = tierColors,
                        profileDisplayName = selectedProfile.name,
                        pastLeadMinutes = pastPreReminderMinutes
                    )
                }

                item(key = "destination") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "When & Where",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ExpressiveConnectedButtonGroup(
                            options = destinationOptions,
                            selectedOption = destination,
                            onSelect = { nextDest ->
                                when (nextDest) {
                                    QuickDestination.TODAY -> {
                                        destination = QuickDestination.TODAY
                                        pickedDate = today
                                    }
                                    QuickDestination.TOMORROW -> {
                                        destination = QuickDestination.TOMORROW
                                        pickedDate = today.plusDays(1)
                                    }
                                    QuickDestination.PICK_DATE -> {
                                        showDatePicker = true
                                    }
                                    QuickDestination.TEMPLATE -> {
                                        destination = QuickDestination.TEMPLATE
                                    }
                                }
                            },
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent,
                            minHeight = 48.dp,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        ) { opt, isSelected ->
                            val label = when (opt) {
                                QuickDestination.TODAY -> "Today"
                                QuickDestination.TOMORROW -> "Tomorrow"
                                QuickDestination.PICK_DATE -> if (destination == QuickDestination.PICK_DATE) {
                                    pickedDate.format(QUICK_MMM_D_FMT)
                                } else {
                                    "Date"
                                }
                                QuickDestination.TEMPLATE -> "Template"
                            }
                            if (opt == QuickDestination.PICK_DATE && destinationOptions.size <= 3) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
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

                        if (destination == QuickDestination.PICK_DATE) {
                            TextButton(
                                onClick = { showDatePicker = true },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarToday,
                                    contentDescription = null,
                                    tint = adaptedTierAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Change date (${pickedDate.format(QUICK_EEE_MMM_D_FMT)})",
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    color = adaptedTierAccent
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = destination == QuickDestination.TEMPLATE && userTemplates.isNotEmpty(),
                            enter = if (reducedMotion) EnterTransition.None else expandVertically(
                                animationSpec = calarmDefaultSpatialSpec()
                            ) + fadeIn(calarmFastEffectsSpec()),
                            exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                                animationSpec = calarmDefaultSpatialSpec()
                            ) + fadeOut(calarmFastEffectsSpec())
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(userTemplates, key = { it.id }) { tpl ->
                                    FilterChip(
                                        selected = selectedTemplateId == tpl.id,
                                        onClick = { selectedTemplateId = tpl.id },
                                        label = { Text(tpl.name) },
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

                item(key = "more_options") {
                    val haptics = LocalHapticFeedback.current
                    val moreOptionsChevron by animateFloatAsState(
                        targetValue = if (showMoreOptions) 180f else 0f,
                        animationSpec = calarmFastSpatialSpec(),
                        label = "quickScheduleMoreChevron"
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            .border(1.dp, semanticColors.hairlineBorder, RoundedCornerShape(22.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showMoreOptions = !showMoreOptions
                                }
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
                                    tint = adaptedTierAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "More alert options",
                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (showMoreOptions) "Collapse options" else "Expand options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.graphicsLayer { rotationZ = moreOptionsChevron }
                            )
                        }

                        AnimatedVisibility(
                            visible = showMoreOptions,
                            enter = if (reducedMotion) EnterTransition.None else expandVertically(
                                animationSpec = calarmDefaultSpatialSpec()
                            ) + fadeIn(calarmFastEffectsSpec()),
                            exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                                animationSpec = calarmDefaultSpatialSpec()
                            ) + fadeOut(calarmFastEffectsSpec())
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
                                        Text(
                                            text = "Alert mode",
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val currentMode = customAlertMode ?: activeProfile.alertMode
                                        ExpressiveConnectedButtonGroup(
                                            options = listOf(
                                                AlertMode.SOUND_AND_VIBRATE,
                                                AlertMode.VIBRATE_ONLY,
                                                AlertMode.SOUND_ONLY
                                            ),
                                            selectedOption = currentMode,
                                            onSelect = { selected ->
                                                customAlertMode = if (selected == activeProfile.alertMode) null else selected
                                            },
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

                                val effectiveAlertMode = customAlertMode ?: activeProfile.alertMode
                                if (selectedTier == PriorityTier.VERY_HIGH ||
                                    (selectedTier == PriorityTier.HIGH && effectiveAlertMode != AlertMode.VIBRATE_ONLY)
                                ) {
                                    AlarmSoundSelectorRow(
                                        title = "Alarm sound",
                                        selectedUri = customRingtoneUri,
                                        selectedTitle = customRingtoneTitle,
                                        accentColor = tierColors.accent,
                                        onAccentColor = tierColors.onAccent,
                                        allowUseTierDefault = true,
                                        tierDefaultUri = activeProfile.ringtoneUri,
                                        tierDefaultTitle = activeProfile.ringtoneTitle,
                                        onSelectSound = { uri, label ->
                                            customRingtoneUri = uri
                                            customRingtoneTitle = label
                                        }
                                    )
                                }

                                if (selectedTier != PriorityTier.HIGH || effectiveAlertMode != AlertMode.SOUND_ONLY) {
                                    val currentVib = customVibration ?: activeProfile.vibrationPattern
                                    val currentVibProfile = customVibrationProfile ?: activeProfile.vibrationProfile
                                    VibrationSelectorRow(
                                        selectedPattern = currentVib,
                                        profile = currentVibProfile,
                                        accentColor = tierColors.accent,
                                        onAccentColor = tierColors.onAccent,
                                        onPatternSelected = { selected ->
                                            customVibration = if (selected == activeProfile.vibrationPattern) null else selected
                                        },
                                        onProfileChanged = { updatedProfile ->
                                            val clean = updatedProfile.sanitized()
                                            customVibrationProfile = if (clean == activeProfile.vibrationProfile.sanitized()) {
                                                null
                                            } else {
                                                clean
                                            }
                                        },
                                        onPreviewPattern = onPreviewVibration,
                                        onRecorderTap = onRecorderTap,
                                        onStopPreview = onStopPreviewVibration,
                                        title = "Vibration pattern"
                                    )
                                }

                                if (selectedTier != PriorityTier.LOW) {
                                    val currentAllowSnooze = customAllowSnooze ?: activeProfile.allowSnooze
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                                .toggleable(
                                                    value = currentAllowSnooze,
                                                    role = Role.Switch,
                                                    onValueChange = { enabled ->
                                                        customAllowSnooze = if (enabled == activeProfile.allowSnooze) null else enabled
                                                    }
                                                )
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Allow snooze",
                                                    style = MaterialTheme.typography.titleMediumEmphasized,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = if (selectedTier == PriorityTier.VERY_HIGH) {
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
                                                checked = currentAllowSnooze,
                                                onCheckedChange = null,
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = tierColors.onAccent,
                                                    checkedTrackColor = tierColors.accent
                                                )
                                            )
                                        }

                                        if (currentAllowSnooze) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "Snooze duration",
                                                    style = MaterialTheme.typography.labelLargeEmphasized,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                val currentSnooze = customSnoozeMin ?: activeProfile.snoozeDurationMin
                                                ExpressiveConnectedButtonGroup(
                                                    options = listOf(5, 10, 15, 20, 30),
                                                    selectedOption = currentSnooze,
                                                    onSelect = { selected ->
                                                        customSnoozeMin = if (selected == activeProfile.snoozeDurationMin) null else selected
                                                    },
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
                                        }
                                    }
                                }

                                if (selectedTier == PriorityTier.VERY_HIGH) {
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
                                            val currentGate = customVeryHighDismissal ?: defaultGate
                                            VeryHighDismissalMode.entries.forEach { mode ->
                                                val chipLabel = if (mode == defaultGate) {
                                                    "${mode.displayName} (Default)"
                                                } else {
                                                    mode.displayName
                                                }
                                                FilterChip(
                                                    selected = currentGate == mode,
                                                    onClick = {
                                                        customVeryHighDismissal = if (mode == defaultGate) null else mode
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
                        val submitNow = LocalDateTime.now()
                        val submitToday = submitNow.toLocalDate()
                        val resolvedTargetDate = when (destination) {
                            QuickDestination.TODAY -> {
                                val candidate = LocalDateTime.of(submitToday, LocalTime.of(hour, minute))
                                if (candidate.isBefore(submitNow.plusSeconds(5))) {
                                    submitToday.plusDays(1)
                                } else {
                                    submitToday
                                }
                            }
                            QuickDestination.TOMORROW -> submitToday.plusDays(1)
                            QuickDestination.PICK_DATE -> {
                                val safeDate = if (pickedDate.isBefore(submitToday)) submitToday else pickedDate
                                val candidate = LocalDateTime.of(safeDate, LocalTime.of(hour, minute))
                                if (safeDate == submitToday && candidate.isBefore(submitNow.plusSeconds(5))) {
                                    submitToday.plusDays(1)
                                } else {
                                    safeDate
                                }
                            }
                            QuickDestination.TEMPLATE -> submitToday
                        }

                        val itemOverrides = buildCurrentOverrides()
                        onCreate(
                            title.trim().ifBlank { "${selectedProfile.name} Alert" },
                            hour,
                            minute,
                            selectedTier,
                            resolvedTargetDate,
                            if (destination == QuickDestination.TEMPLATE) selectedTemplateId else null,
                            note.trim(),
                            itemOverrides == null,
                            itemOverrides,
                            itemOverrides?.alertMode,
                            itemOverrides?.vibrationPattern,
                            itemOverrides?.snoozeDurationMin,
                            itemOverrides?.ringtoneUri,
                            itemOverrides?.ringtoneTitle,
                            selectedProfile.id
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
                        text = "Schedule ${selectedProfile.name} · $formattedTime",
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
            baseTier = selectedTier,
            existingProfiles = availableProfiles,
            initialAccentArgb = selectedProfile.accentColorArgb,
            onDismiss = { showSaveGroupDialog = false },
            onConfirm = { name, accentArgb ->
                showSaveGroupDialog = false
                onSaveOverridesAsPriorityProfile(
                    name,
                    selectedTier,
                    accentArgb,
                    activeProfile,
                    currentOverrides
                ) { created ->
                    selectedProfileId = created.id
                    resetOverridesToActiveProfile(created.config)
                }
            }
        )
    }

    if (showDatePicker) {
        val todayStartUtcMillis = remember(today) {
            today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = pickedDate
                .let { if (it.isBefore(today)) today else it }
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis >= todayStartUtcMillis
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val selected = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            val safeSelected = if (selected.isBefore(today)) today else selected
                            pickedDate = safeSelected
                            destination = when (safeSelected) {
                                today -> QuickDestination.TODAY
                                today.plusDays(1) -> QuickDestination.TOMORROW
                                else -> QuickDestination.PICK_DATE
                            }
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Select", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
