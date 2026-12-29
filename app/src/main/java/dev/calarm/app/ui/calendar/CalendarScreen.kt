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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Vibration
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.LiquidGlassSurface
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
    modifier: Modifier = Modifier
) {
    val month = state.selectedCalendarMonth
    val selectedDate = state.selectedCalendarDate
    val today = state.now.toLocalDate()
    val bottomClearance = if (state.nextUpcoming != null) 202.dp else 118.dp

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = bottomClearance),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Direct Month Heading with inline navigation (no eyebrow kicker)
        item(key = "header") {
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
                    tintAlpha = 0.48f,
                    clearGlass = true
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSelectMonth(month.minusMonths(1)) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = MaterialTheme.colorScheme.onSurface)
                        }
                        IconButton(
                            onClick = { onSelectMonth(month.plusMonths(1)) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        // Liquid Glass Month Grid
        item(key = "month_card") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                tintAlpha = 0.56f
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                            .aspectRatio(0.95f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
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

        // Selected Date Pin / Override Section
        item(key = "selected_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, MMMM d")),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Pin any template to override this specific date.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "pin_templates") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                tintAlpha = 0.54f
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.templates.forEach { tpl ->
                        val isPinned = selectedDate in tpl.specificDates
                        val isActive = state.selectedDateTemplates.any { it.id == tpl.id }
                        val accent = Color(tpl.accentColorArgb)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isActive) accent.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                )
                                .border(
                                    1.dp,
                                    if (isPinned) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                    RoundedCornerShape(20.dp)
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
                                Text(tpl.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    text = when {
                                        isPinned -> "Pinned override for this date"
                                        isActive -> "Active via regular schedule"
                                        else -> "Tap to pin on this date"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPinned) accent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = "Pin to date",
                                tint = if (isPinned) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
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
                val accent = Color(inst.template.accentColorArgb)
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    tintAlpha = 0.50f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.formatTime(inst.effectiveTime),
                            style = MaterialTheme.typography.titleLarge,
                            color = accent
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inst.item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                inst.template.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (inst.item.alertMode == AlertMode.VIBRATE_ONLY) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = "Vibrate only",
                                tint = Color(0xFF4CD4A9),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
