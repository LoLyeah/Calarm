package dev.calarm.app.ui.templates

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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlarmTemplate
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.EntryType
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ScheduleType
import dev.calarm.app.domain.model.TemplateItem
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.TemplateVisuals
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
fun TemplateEditorScreen(
    initialTemplate: AlarmTemplate?,
    use24HourClock: Boolean,
    formatHourMinute: (Int, Int) -> String,
    onAccentPreviewChange: (Long?) -> Unit,
    onSave: (AlarmTemplate) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val templateId = remember(initialTemplate) { initialTemplate?.id ?: UUID.randomUUID().toString() }
    var name by remember(initialTemplate) { mutableStateOf(initialTemplate?.name ?: "") }
    var description by remember(initialTemplate) { mutableStateOf(initialTemplate?.description ?: "") }
    var iconName by remember(initialTemplate) { mutableStateOf(initialTemplate?.iconName ?: "schedule") }
    var accentColorArgb by remember(initialTemplate) {
        mutableLongStateOf(initialTemplate?.accentColorArgb ?: 0xFF6B8AFF)
    }
    var scheduleType by remember(initialTemplate) {
        mutableStateOf(initialTemplate?.scheduleType ?: ScheduleType.WEEKLY)
    }
    var daysOfWeek by remember(initialTemplate) {
        mutableStateOf(
            initialTemplate?.daysOfWeek ?: setOf(
                DayOfWeek.MONDAY,
                DayOfWeek.TUESDAY,
                DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY,
                DayOfWeek.FRIDAY
            )
        )
    }
    var intervalDays by remember(initialTemplate) { mutableIntStateOf(initialTemplate?.intervalDays ?: 1) }
    var specificDates by remember(initialTemplate) {
        mutableStateOf(initialTemplate?.specificDates ?: emptySet())
    }
    var isOverlay by remember(initialTemplate) { mutableStateOf(initialTemplate?.isOverlay ?: false) }
    var items by remember(initialTemplate) { mutableStateOf(initialTemplate?.items ?: emptyList()) }

    var editingItem by remember { mutableStateOf<TemplateItem?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val accent = Color(accentColorArgb)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top App Bar
        item(key = "topbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        onAccentPreviewChange(null)
                        onBack()
                    }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = if (initialTemplate == null) "New Template" else "Edit Template",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Button(
                    onClick = {
                        val finalTemplate = AlarmTemplate(
                            id = templateId,
                            name = name.trim().ifBlank { "Untitled Template" },
                            description = description.trim(),
                            iconName = iconName,
                            accentColorArgb = accentColorArgb,
                            isEnabled = initialTemplate?.isEnabled ?: true,
                            scheduleType = scheduleType,
                            daysOfWeek = daysOfWeek,
                            intervalDays = intervalDays,
                            anchorDate = initialTemplate?.anchorDate ?: LocalDate.now(),
                            specificDates = specificDates,
                            isOverlay = isOverlay,
                            priority = initialTemplate?.priority ?: 1,
                            items = items.sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute }),
                            createdAtEpochMs = initialTemplate?.createdAtEpochMs ?: System.currentTimeMillis(),
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                        onAccentPreviewChange(null)
                        onSave(finalTemplate)
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = Color(0xFF060A14)
                    )
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Identity & Theme Card
        item(key = "identity") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Template name") },
                        placeholder = { Text("e.g., Deep Workday, Exam Day") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description (optional)") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Accent glow", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(TemplateVisuals.accentSwatches) { swatch ->
                            val selected = swatch == accentColorArgb
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color(swatch))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        accentColorArgb = swatch
                                        onAccentPreviewChange(swatch)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(0xFF060A14),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text("Shape & icon", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(TemplateVisuals.iconChoices) { (key, _) ->
                            val selected = key == iconName
                            Box(
                                modifier = Modifier
                                    .clickable { iconName = key }
                                    .padding(2.dp)
                            ) {
                                ExpressiveTemplateBadge(
                                    iconName = key,
                                    accentColor = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    size = 44.dp,
                                    iconSize = 20.dp
                                )
                            }
                        }
                    }
                }
            }
        }

        // Schedule Activation Card using Expressive Morphing ToggleButtons
        item(key = "schedule") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                tintAlpha = 0.58f
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Schedule",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            ScheduleType.DAILY to "Daily",
                            ScheduleType.WEEKLY to "Weekly",
                            ScheduleType.SPECIFIC_DATES to "Dates",
                            ScheduleType.MANUAL to "Manual"
                        ).forEach { (type, label) ->
                            ToggleButton(
                                checked = scheduleType == type,
                                onCheckedChange = { scheduleType = type },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    checkedContainerColor = accent,
                                    checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium)
                            }
                        }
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
                                    TextButton(onClick = { intervalDays = (intervalDays - 1).coerceAtLeast(1) }) {
                                        Text("-", color = accent, fontWeight = FontWeight.Bold)
                                    }
                                    Text("${intervalDays}d", style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = { intervalDays = (intervalDays + 1).coerceAtMost(30) }) {
                                        Text("+", color = accent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        ScheduleType.WEEKLY -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                DayOfWeek.entries.forEach { day ->
                                    val selected = day in daysOfWeek
                                    ToggleButton(
                                        checked = selected,
                                        onCheckedChange = {
                                            daysOfWeek = if (selected) daysOfWeek - day else daysOfWeek + day
                                        },
                                        modifier = Modifier.weight(1f),
                                        contentPadding = PaddingValues(0.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = accent,
                                            checkedContentColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                    ) {
                                        Text(
                                            text = day.name.take(1),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        ScheduleType.SPECIFIC_DATES, ScheduleType.MANUAL -> {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = LocalDate.now() in specificDates,
                                        onClick = {
                                            val today = LocalDate.now()
                                            specificDates = if (today in specificDates) specificDates - today else specificDates + today
                                        },
                                        label = { Text("+ Today") }
                                    )
                                    FilterChip(
                                        selected = LocalDate.now().plusDays(1) in specificDates,
                                        onClick = {
                                            val tmr = LocalDate.now().plusDays(1)
                                            specificDates = if (tmr in specificDates) specificDates - tmr else specificDates + tmr
                                        },
                                        label = { Text("+ Tomorrow") }
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = { showDatePicker = true },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Pick Date") }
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
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(accent.copy(alpha = 0.24f))
                                                    .clickable { specificDates = specificDates - date }
                                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(date.toString(), style = MaterialTheme.typography.labelMedium)
                                                Spacer(Modifier.width(4.dp))
                                                Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(14.dp))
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
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Overlay mode", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Stack alongside other active templates (great for medication or hydration)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Switch(
                            checked = isOverlay,
                            onCheckedChange = { isOverlay = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF060A14),
                                checkedTrackColor = accent
                            )
                        )
                    }
                }
            }
        }

        // Items Header + Add Buttons
        item(key = "items_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Alarms & Reminders (${items.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(accent.copy(alpha = 0.20f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable {
                                editingItem = TemplateItem(
                                    templateId = templateId,
                                    title = "New Alarm",
                                    entryType = EntryType.ALARM,
                                    hour = 7,
                                    minute = 0
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Alarm", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1FBF92).copy(alpha = 0.20f))
                            .border(1.dp, Color(0xFF1FBF92).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .clickable {
                                editingItem = TemplateItem(
                                    templateId = templateId,
                                    title = "New Reminder",
                                    entryType = EntryType.REMINDER,
                                    hour = 12,
                                    minute = 0,
                                    alertMode = AlertMode.VIBRATE_ONLY,
                                    vibrationPattern = VibrationPattern.PULSE,
                                    priorityTier = PriorityTier.LOW
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF1FBF92), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reminder", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        items(items.sortedWith(compareBy<TemplateItem> { it.hour }.thenBy { it.minute }), key = { it.id }) { item ->
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { editingItem = item },
                shape = RoundedCornerShape(24.dp),
                tintAlpha = 0.56f
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formatHourMinute(item.hour, item.minute),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (item.entryType == EntryType.ALARM) "Alarm" else "Reminder",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                            if (item.alertMode == AlertMode.VIBRATE_ONLY) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.Vibration,
                                        contentDescription = null,
                                        tint = Color(0xFF4CD4A9),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        "Vibrate Only",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF4CD4A9)
                                    )
                                }
                            }
                            Text(
                                text = "Snooze ${item.snoozeDurationMin}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = { items = items.filterNot { it.id == item.id } }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete item",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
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
                    Text("Add Date")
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
            accentColor = accent,
            use24HourClock = use24HourClock,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                val exists = items.any { it.id == updated.id }
                items = if (exists) {
                    items.map { if (it.id == updated.id) updated else it }
                } else {
                    items + updated
                }
                editingItem = null
            }
        )
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalLayoutApi::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
private fun TemplateItemEditorSheet(
    item: TemplateItem,
    accentColor: Color,
    use24HourClock: Boolean,
    onDismiss: () -> Unit,
    onSave: (TemplateItem) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val timeState = rememberTimePickerState(
        initialHour = item.hour,
        initialMinute = item.minute,
        is24Hour = use24HourClock
    )

    var title by remember(item) { mutableStateOf(item.title) }
    var note by remember(item) { mutableStateOf(item.note) }
    var entryType by remember(item) { mutableStateOf(item.entryType) }
    var alertMode by remember(item) { mutableStateOf(item.alertMode) }
    var vibrationPattern by remember(item) { mutableStateOf(item.vibrationPattern) }
    var crescendo by remember(item) { mutableStateOf(item.crescendoEnabled) }
    var snoozeMin by remember(item) { mutableIntStateOf(item.snoozeDurationMin) }
    var preNotifyMin by remember(item) { mutableIntStateOf(item.preNotifyMinutes) }
    var dismissChallenge by remember(item) { mutableStateOf(item.dismissChallenge) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = if (entryType == EntryType.ALARM) "Configure Alarm" else "Configure Reminder",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimePicker(state = timeState)
                }
            }

            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Checklist (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Entry Type ToggleButtons
            item {
                Text("Type", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ToggleButton(
                        checked = entryType == EntryType.ALARM,
                        onCheckedChange = { entryType = EntryType.ALARM },
                        modifier = Modifier.weight(1f),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = Color.White,
                            checkedContainerColor = accentColor,
                            checkedContentColor = Color(0xFF060A14)
                        )
                    ) {
                        Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Alarm")
                    }
                    ToggleButton(
                        checked = entryType == EntryType.REMINDER,
                        onCheckedChange = { entryType = EntryType.REMINDER },
                        modifier = Modifier.weight(1f),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = Color.White.copy(alpha = 0.08f),
                            contentColor = Color.White,
                            checkedContainerColor = Color(0xFF4CD4A9),
                            checkedContentColor = Color(0xFF041711)
                        )
                    ) {
                        Icon(Icons.Rounded.NotificationsNone, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reminder")
                    }
                }
            }

            // Alert Mode (including Vibrate Only)
            item {
                Text("Alert Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AlertMode.SOUND_AND_VIBRATE to "Sound + Vibrate",
                        AlertMode.VIBRATE_ONLY to "Vibrate Only",
                        AlertMode.SOUND_ONLY to "Sound Only"
                    ).forEach { (mode, label) ->
                        ToggleButton(
                            checked = alertMode == mode,
                            onCheckedChange = { alertMode = mode },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = Color.White.copy(alpha = 0.08f),
                                contentColor = Color.White,
                                checkedContainerColor = if (mode == AlertMode.VIBRATE_ONLY) Color(0xFF4CD4A9) else accentColor,
                                checkedContentColor = Color(0xFF060A14)
                            )
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            if (alertMode != AlertMode.SOUND_ONLY) {
                item {
                    Text("Vibration Pattern", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VibrationPattern.entries.forEach { pat ->
                            FilterChip(
                                selected = vibrationPattern == pat,
                                onClick = { vibrationPattern = pat },
                                label = { Text(pat.displayName) }
                            )
                        }
                    }
                }
            }

            if (alertMode != AlertMode.VIBRATE_ONLY && entryType == EntryType.ALARM) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gradual volume fade-in", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Smoothly raises alarm volume over 20 seconds",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = crescendo, onCheckedChange = { crescendo = it })
                    }
                }
            }

            item {
                Text("Snooze duration", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                        FilterChip(
                            selected = snoozeMin == mins,
                            onClick = { snoozeMin = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
            }

            item {
                Text("Upcoming pre-notification (with quick Delay)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 5, 10, 15, 30).forEach { mins ->
                        FilterChip(
                            selected = preNotifyMin == mins,
                            onClick = { preNotifyMin = mins },
                            label = { Text(if (mins == 0) "Off" else "${mins}m before") }
                        )
                    }
                }
            }

            if (entryType == EntryType.ALARM) {
                item {
                    Text("Dismiss style", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DismissChallenge.entries.forEach { challenge ->
                            FilterChip(
                                selected = dismissChallenge == challenge,
                                onClick = { dismissChallenge = challenge },
                                label = { Text(challenge.displayName) }
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        onSave(
                            item.copy(
                                title = title.trim().ifBlank {
                                    if (entryType == EntryType.ALARM) "Alarm" else "Reminder"
                                },
                                note = note.trim(),
                                entryType = entryType,
                                hour = timeState.hour,
                                minute = timeState.minute,
                                alertMode = alertMode,
                                vibrationPattern = vibrationPattern,
                                crescendoEnabled = crescendo,
                                snoozeDurationMin = snoozeMin,
                                preNotifyMinutes = preNotifyMin,
                                dismissChallenge = dismissChallenge
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color(0xFF060A14)
                    )
                ) {
                    Text("Save Item", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
