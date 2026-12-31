package dev.calarm.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.scheduler.ScheduleResolver
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.formatPreReminderSummary
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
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
    val adaptive = LocalCalarmAdaptive.current
    val isTwoPane = adaptive.isTwoPaneRecommended
    val bottomClearance = LocalBottomChromePadding.current
    val month = state.selectedCalendarMonth
    val selectedDate = state.selectedCalendarDate
    val today = state.now.toLocalDate()
    val showJumpToday = selectedDate != today || month != YearMonth.from(today)

    if (isTwoPane) {
        val leftWeight = if (adaptive.isExpandedTablet) 0.50f else 0.52f
        val rightWeight = 1f - leftWeight
        Row(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = if (adaptive.isCompactLandscape) 16.dp else 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LazyColumn(
                modifier = Modifier.weight(leftWeight),
                contentPadding = PaddingValues(top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "header") {
                    CalendarMonthHeader(
                        month = month,
                        showJumpToday = showJumpToday,
                        onSelectMonth = onSelectMonth,
                        onJumpToday = { onSelectDate(today) }
                    )
                }
                item(key = "month_card") {
                    CalendarMonthGridCard(
                        month = month,
                        selectedDate = selectedDate,
                        today = today,
                        state = state,
                        compactLandscape = adaptive.isCompactLandscape,
                        onSelectDate = onSelectDate
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(rightWeight),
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
                    CalendarMonthHeader(
                        month = month,
                        showJumpToday = showJumpToday,
                        onSelectMonth = onSelectMonth,
                        onJumpToday = { onSelectDate(today) }
                    )
                }
                item(key = "month_card") {
                    CalendarMonthGridCard(
                        month = month,
                        selectedDate = selectedDate,
                        today = today,
                        state = state,
                        compactLandscape = false,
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
}

@Composable
private fun CalendarMonthHeader(
    month: YearMonth,
    showJumpToday: Boolean,
    onSelectMonth: (YearMonth) -> Unit,
    onJumpToday: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val primary = MaterialTheme.colorScheme.primary
    val adaptedPrimary = primary.adaptForTextOnSurface(isLight)
    val slideSpec = calarmFastSpatialSpec<IntOffset>()
    val fadeSpec = calarmFastEffectsSpec<Float>()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    val forward = targetState.isAfter(initialState)
                    (slideInHorizontally(slideSpec) { width ->
                        val delta = (width / 10).coerceIn(14, 32)
                        if (forward) delta else -delta
                    } + fadeIn(fadeSpec)) togetherWith (slideOutHorizontally(slideSpec) { width ->
                        val delta = (width / 10).coerceIn(14, 32)
                        if (forward) -delta else delta
                    } + fadeOut(fadeSpec))
                }
            },
            modifier = Modifier.weight(1f),
            label = "calendarMonthTitle"
        ) { targetMonth ->
            Text(
                text = targetMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")),
                style = MaterialTheme.typography.headlineLargeEmphasized,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = showJumpToday,
                enter = if (reducedMotion) EnterTransition.None else expandHorizontally(
                    animationSpec = calarmFastSpatialSpec()
                ) + fadeIn(fadeSpec),
                exit = if (reducedMotion) ExitTransition.None else shrinkHorizontally(
                    animationSpec = calarmFastSpatialSpec()
                ) + fadeOut(fadeSpec)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onJumpToday()
                        },
                    shape = RoundedCornerShape(50),
                    role = GlassSurfaceRole.CHROME,
                    clearGlass = true
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = adaptedPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                    )
                }
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(50),
                role = GlassSurfaceRole.CHROME,
                clearGlass = true
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMonth(month.minusMonths(1))
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectMonth(month.plusMonths(1))
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CalendarMonthGridCard(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    state: CalarmUiState,
    compactLandscape: Boolean,
    onSelectDate: (LocalDate) -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val semanticColors = LocalCalarmColors.current
    val primary = MaterialTheme.colorScheme.primary
    val adaptedPrimary = primary.adaptForTextOnSurface(isLight)
    val onPrimary = primary.accessibleInkColor()
    val selectedShape = MaterialShapes.Cookie7Sided.toShape()
    val scaleSpec = calarmFastSpatialSpec<Float>()
    val slideSpec = calarmFastSpatialSpec<IntOffset>()
    val fadeSpec = calarmFastEffectsSpec<Float>()
    val colorSpec = calarmFastEffectsSpec<Color>()

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        role = GlassSurfaceRole.CARD
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 5.dp else 8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { day ->
                    Text(
                        text = day.name.take(2),
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            AnimatedContent(
                targetState = month,
                transitionSpec = {
                    if (reducedMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        val forward = targetState.isAfter(initialState)
                        (slideInHorizontally(slideSpec) { width ->
                            val delta = (width / 12).coerceIn(18, 42)
                            if (forward) delta else -delta
                        } + fadeIn(fadeSpec)) togetherWith (slideOutHorizontally(slideSpec) { width ->
                            val delta = (width / 12).coerceIn(18, 42)
                            if (forward) -delta else delta
                        } + fadeOut(fadeSpec))
                    }
                },
                label = "calendarMonthGrid"
            ) { targetMonth ->
                val monthCells = remember(targetMonth) {
                    val firstDay = targetMonth.atDay(1)
                    val leadingEmpty = firstDay.dayOfWeek.value - 1
                    val totalDays = targetMonth.lengthOfMonth()
                    val cells = mutableListOf<LocalDate?>()
                    repeat(leadingEmpty) { cells.add(null) }
                    for (d in 1..totalDays) {
                        cells.add(targetMonth.atDay(d))
                    }
                    while (cells.size % 7 != 0) cells.add(null)
                    cells.chunked(7)
                }

                Column(verticalArrangement = Arrangement.spacedBy(if (compactLandscape) 5.dp else 8.dp)) {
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
                                    val dayDotColors = remember(activeOnDay, semanticColors) {
                                        val topTiers = activeOnDay
                                            .flatMap { it.items }
                                            .filter { it.isEnabled }
                                            .map { it.priorityTier }
                                            .distinct()
                                            .sortedByDescending { it.rank }
                                            .take(3)
                                        if (topTiers.isNotEmpty()) {
                                            topTiers.map { tier -> semanticColors.forTier(tier).accent }
                                        } else {
                                            activeOnDay.take(3).map { tpl -> Color(tpl.accentColorArgb) }
                                        }
                                    }

                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == today
                                    val badgeScale by animateFloatAsState(
                                        targetValue = if (isSelected && !reducedMotion) 1.06f else 1f,
                                        animationSpec = scaleSpec,
                                        label = "calendarDateScale"
                                    )
                                    val dateTextColor by animateColorAsState(
                                        targetValue = when {
                                            isSelected -> onPrimary
                                            isToday -> adaptedPrimary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                        animationSpec = colorSpec,
                                        label = "calendarDateTextColor"
                                    )

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = if (compactLandscape) 42.dp else 48.dp)
                                            .aspectRatio(if (compactLandscape) 1.22f else 0.95f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onSelectDate(cellDate)
                                            }
                                            .padding(vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(if (compactLandscape) 28.dp else 32.dp)
                                                .graphicsLayer {
                                                    scaleX = badgeScale
                                                    scaleY = badgeScale
                                                }
                                                .then(
                                                    when {
                                                        isSelected -> Modifier
                                                            .clip(selectedShape)
                                                            .background(primary)
                                                        isToday -> Modifier
                                                            .clip(CircleShape)
                                                            .background(primary.copy(alpha = if (isLight) 0.14f else 0.22f))
                                                            .border(1.25.dp, adaptedPrimary, CircleShape)
                                                        else -> Modifier
                                                    }
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cellDate.dayOfMonth.toString(),
                                                style = if (isSelected || isToday) {
                                                    MaterialTheme.typography.labelLargeEmphasized
                                                } else {
                                                    MaterialTheme.typography.labelLarge
                                                },
                                                color = dateTextColor
                                            )
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            dayDotColors.forEach { dotColor ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(dotColor)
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
                    style = MaterialTheme.typography.titleLargeEmphasized,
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
                    style = MaterialTheme.typography.labelLargeEmphasized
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
                role = GlassSurfaceRole.CARD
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
                                    text = tpl.name,
                                    style = MaterialTheme.typography.titleMediumEmphasized,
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
                                    style = MaterialTheme.typography.labelSmallEmphasized,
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
            val activeCount = state.selectedDateInstances.count {
                it.item.isEnabled && !it.isSkipped && !it.isCompleted
            }
            Text(
                text = "Scheduled ($activeCount)",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(state.selectedDateInstances, key = { it.instanceKey }) { inst ->
            val semanticColors = LocalCalarmColors.current
            val isLight = LocalIsLightTheme.current
            val tier = inst.effectivePolicy.tier
            val tierColors = semanticColors.forTier(tier)
            val isInactive = !inst.item.isEnabled || inst.isSkipped || inst.isCompleted
            val preSummary = formatPreReminderSummary(
                leadMinutes = inst.effectivePolicy.preReminders.leadMinutes,
                liveCountdown = inst.effectivePolicy.preReminders.enableLiveCountdown
            )

            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isInactive) 0.56f else 1f),
                shape = RoundedCornerShape(22.dp),
                role = GlassSurfaceRole.CARD,
                accentRimColor = if (!isInactive && tier.rank >= PriorityTier.HIGH.rank) tierColors.accent else null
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
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = tierColors.accent.adaptForTextOnSurface(isLight)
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
                                style = MaterialTheme.typography.titleMediumEmphasized,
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
                                when {
                                    !inst.item.isEnabled -> append(" · Off")
                                    inst.isCompleted -> append(" · Done")
                                    inst.isSkipped -> append(" · Skipped")
                                    preSummary != "Off" -> append(" · Pre: $preSummary")
                                }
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
                            tint = semanticColors.statusSuccess.adaptForTextOnSurface(isLight),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
