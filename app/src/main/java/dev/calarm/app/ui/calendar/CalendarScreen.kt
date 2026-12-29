package dev.calarm.app.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.formatPreReminderSummary
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun CalendarScreen(
    state: CalarmUiState,
    onSelectMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onToggleDatePin: (templateId: String, date: LocalDate, assign: Boolean) -> Unit,
    onQuickScheduleOnDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isTwoPane = configuration.screenWidthDp >= 600
    val bottomClearance = LocalBottomChromePadding.current
    val month = state.selectedCalendarMonth
    val selectedDate = state.selectedCalendarDate
    val today = state.now.toLocalDate()

    val monthCells = remember(month) {
        val firstDay = month.atDay(1)
        val leadingEmpty = firstDay.dayOfWeek.value - 1
        val totalDays = month.lengthOfMonth()
        val cells = mutableListOf<LocalDate?>()
        repeat(leadingEmpty) { cells.add(null) }
        for (d in 1..totalDays) {
            cells.add(month.atDay(d))
        }
        while (cells.size % 7 != 0) cells.add(null)
        cells.chunked(7)
    }

    if (isTwoPane) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") {
                    CalendarMonthHeader(
                        month = month,
                        onSelectMonth = onSelectMonth
                    )
                }
                item(key = "month_card") {
                    CalendarMonthGridCard(
                        monthCells = monthCells,
                        selectedDate = selectedDate,
                        today = today,
                        state = state,
                        onSelectDate = onSelectDate
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                selectedDaySections(
                    state = state,
                    selectedDate = selectedDate,
                    onToggleDatePin = onToggleDatePin,
                    onQuickScheduleOnDate = onQuickScheduleOnDate
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                CalendarMonthHeader(
                    month = month,
                    onSelectMonth = onSelectMonth
                )
            }
            item(key = "month_card") {
                CalendarMonthGridCard(
                    monthCells = monthCells,
                    selectedDate = selectedDate,
                    today = today,
                    state = state,
                    onSelectDate = onSelectDate
                )
            }
            selectedDaySections(
                state = state,
                selectedDate = selectedDate,
                onToggleDatePin = onToggleDatePin,
                onQuickScheduleOnDate = onQuickScheduleOnDate
            )
        }
    }
}

@Composable
private fun CalendarMonthHeader(
    month: YearMonth,
    onSelectMonth: (YearMonth) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = month.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )

        LiquidGlassSurface(
            shape = RoundedCornerShape(50),
            tintAlpha = 0.50f,
            clearGlass = true
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { onSelectMonth(month.minusMonths(1)) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronLeft,
                        contentDescription = "Previous month",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { onSelectMonth(month.plusMonths(1)) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = "Next month",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarMonthGridCard(
    monthCells: List<List<LocalDate?>>,
    selectedDate: LocalDate,
    today: LocalDate,
    state: CalarmUiState,
    onSelectDate: (LocalDate) -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.56f
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { day ->
                    Text(
                        text = day.name.take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            monthCells.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { cellDate ->
                        if (cellDate == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            val activeOnDay = remember(cellDate, state.templates) {
                                ScheduleResolver.templatesActiveOn(cellDate, state.templates)
                            }
                            val isSelected = cellDate == selectedDate
                            val isToday = cellDate == today

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .aspectRatio(0.95f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            isToday -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (isSelected || isToday) 1.dp else 0.dp,
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            isToday -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                            else -> Color.Transparent
                                        },
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectDate(cellDate) }
                                    .padding(vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cellDate.dayOfMonth.toString(),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    activeOnDay.take(3).forEach { tpl ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color(tpl.accentColorArgb))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.selectedDaySections(
    state: CalarmUiState,
    selectedDate: LocalDate,
    onToggleDatePin: (templateId: String, date: LocalDate, assign: Boolean) -> Unit,
    onQuickScheduleOnDate: (LocalDate) -> Unit
) {
    item(key = "selected_header") {
        val primary = MaterialTheme.colorScheme.primary
        val shortDate = remember(selectedDate) {
            selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Pin any template to override this date or schedule a one-time alert.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onQuickScheduleOnDate(selectedDate) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = primary,
                    contentColor = primary.accessibleInkColor()
                )
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Schedule on $shortDate",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    val pinnableTemplates = state.templates.filterNot { it.id.startsWith("quick_schedule_") }
    if (pinnableTemplates.isNotEmpty()) {
        item(key = "pin_templates") {
            val isLight = LocalIsLightTheme.current
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                tintAlpha = 0.54f
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pinnableTemplates.forEach { tpl ->
                        val isPinned = selectedDate in tpl.specificDates
                        val isActive = state.selectedDateTemplates.any { it.id == tpl.id }
                        val accent = Color(tpl.accentColorArgb)
                        val adaptedAccent = accent.adaptForTextOnSurface(isLight)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(
                                    if (isActive) accent.copy(alpha = if (isLight) 0.14f else 0.18f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                )
                                .border(
                                    1.dp,
                                    if (isPinned) adaptedAccent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                    RoundedCornerShape(18.dp)
                                )
                                .clickable { onToggleDatePin(tpl.id, selectedDate, !isPinned) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ExpressiveTemplateBadge(
                                iconName = tpl.iconName,
                                accentColor = accent,
                                size = 34.dp,
                                iconSize = 17.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    tpl.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isPinned -> "Pinned override for this date"
                                        isActive -> "Active via regular schedule"
                                        else -> "Tap to pin on this date"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPinned) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = if (isPinned) "Unpin template" else "Pin to date",
                                tint = if (isPinned) adaptedAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.selectedDateInstances.isNotEmpty()) {
        item(key = "preview_title") {
            Text(
                text = "Scheduled (${state.selectedDateInstances.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(state.selectedDateInstances, key = { it.instanceKey }) { inst ->
            val semanticColors = LocalCalarmColors.current
            val tier = inst.effectivePolicy.tier
            val tierColors = semanticColors.forTier(tier)
            val preSummary = formatPreReminderSummary(
                leadMinutes = inst.effectivePolicy.preReminders.leadMinutes,
                liveCountdown = inst.effectivePolicy.preReminders.enableLiveCountdown
            )

            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tintAlpha = 0.52f,
                accentRimColor = if (tier.rank >= PriorityTier.HIGH.rank) tierColors.accent else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = state.formatTime(inst.effectiveTime),
                        style = MaterialTheme.typography.titleLarge,
                        color = tierColors.accent
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = inst.item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            PriorityBadge(tier = tier, compact = true)
                        }
                        Text(
                            text = buildString {
                                append(inst.template.name)
                                if (preSummary != "Off") append(" · Pre: $preSummary")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (inst.effectivePolicy.alertMode == AlertMode.VIBRATE_ONLY) {
                        Icon(
                            imageVector = Icons.Rounded.Vibration,
                            contentDescription = "Vibrate only",
                            tint = semanticColors.statusSuccess,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
