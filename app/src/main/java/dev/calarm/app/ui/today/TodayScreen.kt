package dev.calarm.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.CountdownPill
import dev.calarm.app.ui.components.DelaySplitButton
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.InlinePermissionGuardrail
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityAccentRail
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.formatPreReminderSummary
import dev.calarm.app.ui.theme.CalarmMotion
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun TodayScreen(
    state: CalarmUiState,
    activeAlertState: ActiveAlertState?,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onOpenActiveAlert: () -> Unit,
    onConfirmSafetyNet: (instanceKey: String, markCompleted: Boolean) -> Unit,
    onMarkCompleted: (ResolvedAlarmInstance) -> Unit,
    onDelayInstance: (ResolvedAlarmInstance, Int, Boolean) -> Unit,
    onSkipInstance: (ResolvedAlarmInstance) -> Unit,
    onRestoreInstance: (ResolvedAlarmInstance) -> Unit,
    onToggleItemEnabled: (String, Boolean) -> Unit,
    onOpenTemplate: (String) -> Unit,
    onOpenDelaySheet: (ResolvedAlarmInstance) -> Unit,
    onOpenQuickSchedule: () -> Unit,
    onBrowseTemplates: () -> Unit,
    onHeroVisibilityChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val bottomClearance = LocalBottomChromePadding.current
    val listState = rememberLazyListState()

    val dayTitle = remember(state.now.toLocalDate()) {
        state.now.toLocalDate().format(DateTimeFormatter.ofPattern("EEEE"))
    }
    val datePill = remember(state.now.toLocalDate()) {
        state.now.toLocalDate().format(DateTimeFormatter.ofPattern("MMM d"))
    }

    val upcomingToday = remember(state.todayInstances, state.now) {
        state.todayInstances.filter { inst ->
            !inst.isCompleted && !inst.isSkipped && !inst.effectiveTime.isBefore(state.now)
        }
    }
    val heroInstance = upcomingToday.firstOrNull()
    val laterTodayAll = remember(upcomingToday) {
        if (upcomingToday.size > 1) upcomingToday.drop(1) else emptyList()
    }
    val completedAndPast = remember(state.todayInstances, state.now) {
        state.todayInstances.filter { inst ->
            inst.isCompleted || inst.isSkipped || inst.effectiveTime.isBefore(state.now)
        }
    }

    var highPriorityFilterOnly by remember { mutableStateOf(false) }
    var showPastSection by remember { mutableStateOf(false) }
    var expandedLaterKey by remember { mutableStateOf<String?>(null) }

    val laterTodayDisplayed = remember(laterTodayAll, highPriorityFilterOnly) {
        if (highPriorityFilterOnly) {
            laterTodayAll.filter { it.effectivePolicy.tier.rank >= PriorityTier.HIGH.rank }
        } else {
            laterTodayAll
        }
    }
    val showUrgencyFilter = remember(laterTodayAll) {
        laterTodayAll.size > 3 &&
            laterTodayAll.any { it.effectivePolicy.tier.rank >= PriorityTier.HIGH.rank } &&
            laterTodayAll.any { it.effectivePolicy.tier.rank < PriorityTier.HIGH.rank }
    }

    val todayPermissionIssues = remember(upcomingToday, state.systemHealth) {
        val activeTiers = upcomingToday.map { it.effectivePolicy.tier }.toSet()
        val highestTier = activeTiers.maxByOrNull { it.rank }
        val checks = activeTiers
            .flatMap { tier -> state.systemHealth.missingRequiredFor(tier) }
            .distinctBy { it.id }
        highestTier to checks
    }

    val pendingSafetyNets = remember(state.activeSafetyNets, activeAlertState) {
        state.activeSafetyNets.filter { sn ->
            sn.isPendingRetrigger && sn.instanceKey != activeAlertState?.instanceKey
        }
    }

    LaunchedEffect(listState, heroInstance?.instanceKey) {
        if (heroInstance == null) {
            onHeroVisibilityChanged(false)
        } else {
            snapshotFlow {
                listState.layoutInfo.visibleItemsInfo.any { it.key == "up_next_hero" }
            }.collect { visible ->
                onHeroVisibilityChanged(visible)
            }
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 740.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomClearance),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dayTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    LiquidGlassSurface(
                        shape = RoundedCornerShape(50),
                        tintAlpha = 0.50f,
                        clearGlass = true
                    ) {
                        Text(
                            text = datePill,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary.adaptForTextOnSurface(isLight),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            if (!state.isLoaded) {
                items(3, key = { "skeleton_$it" }) { idx ->
                    TodaySkeletonCard(isHero = idx == 0)
                }
            } else {
                val (highestNeededTier, missingChecks) = todayPermissionIssues
                if (highestNeededTier != null && missingChecks.isNotEmpty()) {
                    item(key = "tier_permission_banner") {
                        InlinePermissionGuardrail(
                            tier = highestNeededTier,
                            issues = missingChecks,
                            onFixCheck = onFixCheck
                        )
                    }
                }

                if (activeAlertState != null || pendingSafetyNets.isNotEmpty()) {
                    item(key = "active_now_section") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "ACTIVE NOW",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semanticColors.veryHigh.accent
                            )

                            if (activeAlertState != null) {
                                ActiveRingingNowCard(
                                    activeAlert = activeAlertState,
                                    onOpenAlert = onOpenActiveAlert,
                                    onConfirmImOnIt = { onConfirmSafetyNet(activeAlertState.instanceKey, false) }
                                )
                            }

                            pendingSafetyNets.forEach { safetyNet ->
                                val matchingInstance = state.todayInstances.firstOrNull {
                                    it.instanceKey == safetyNet.instanceKey
                                }
                                SafetyNetPendingCard(
                                    safetyNet = safetyNet,
                                    title = matchingInstance?.item?.title ?: "Critical Alert Pending Confirmation",
                                    onImOnIt = { onConfirmSafetyNet(safetyNet.instanceKey, false) },
                                    onCompleted = { onConfirmSafetyNet(safetyNet.instanceKey, true) }
                                )
                            }
                        }
                    }
                }

                if (state.todayTemplates.isNotEmpty()) {
                    item(key = "active_templates") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.todayTemplates, key = { it.id }) { tpl ->
                                val accent = Color(tpl.accentColorArgb)
                                val adaptedAccent = accent.adaptForTextOnSurface(isLight)
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onOpenTemplate(tpl.id) },
                                    shape = RoundedCornerShape(22.dp),
                                    tintAlpha = 0.56f,
                                    clearGlass = true
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ExpressiveTemplateBadge(
                                            iconName = tpl.iconName,
                                            accentColor = accent,
                                            size = 34.dp,
                                            iconSize = 17.dp
                                        )
                                        Column {
                                            Text(
                                                text = tpl.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (tpl.isOverlay) {
                                                    "Overlay · ${tpl.items.count { it.isEnabled }} items"
                                                } else {
                                                    "${tpl.items.count { it.isEnabled }} scheduled"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = adaptedAccent
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (state.todayInstances.isEmpty()) {
                    item(key = "empty_day") {
                        EmptyDayCard(
                            dayTitle = dayTitle,
                            onQuickSchedule = onOpenQuickSchedule,
                            onBrowseTemplates = onBrowseTemplates
                        )
                    }
                } else if (heroInstance == null) {
                    item(key = "all_clear") {
                        AllClearTodayCard(
                            dayTitle = dayTitle,
                            nextUpcoming = state.nextUpcoming,
                            formatTime = state::formatTime,
                            onQuickSchedule = onOpenQuickSchedule
                        )
                    }
                } else {
                    item(key = "up_next_hero") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UP NEXT",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                CountdownPill(
                                    targetEpochMs = heroInstance.effectiveEpochMs,
                                    tier = heroInstance.effectivePolicy.tier
                                )
                            }

                            HeroUpcomingCard(
                                instance = heroInstance,
                                now = state.now,
                                formattedEffective = state.formatTime(heroInstance.effectiveTime),
                                formattedOriginal = state.formatTime(heroInstance.originalTime),
                                defaultDelayMin = state.preferences.defaultQuickDelayMinutes,
                                onDelay = { mins -> onDelayInstance(heroInstance, mins, false) },
                                onOpenAdvancedDelay = { onOpenDelaySheet(heroInstance) },
                                onDone = { onMarkCompleted(heroInstance) },
                                onSkip = { onSkipInstance(heroInstance) },
                                onRestore = { onRestoreInstance(heroInstance) },
                                onToggleEnabled = { enabled -> onToggleItemEnabled(heroInstance.item.id, enabled) }
                            )
                        }
                    }
                }

                if (laterTodayAll.isNotEmpty()) {
                    item(key = "later_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "LATER TODAY (${laterTodayAll.size})",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (showUrgencyFilter) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilterChip(
                                        selected = !highPriorityFilterOnly,
                                        onClick = { highPriorityFilterOnly = false },
                                        label = { Text("All") },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                    FilterChip(
                                        selected = highPriorityFilterOnly,
                                        onClick = { highPriorityFilterOnly = true },
                                        label = { Text("High+") },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }

                    items(laterTodayDisplayed, key = { it.instanceKey }) { instance ->
                        val expanded = expandedLaterKey == instance.instanceKey
                        CompactLaterCard(
                            instance = instance,
                            formattedEffective = state.formatTime(instance.effectiveTime),
                            formattedOriginal = state.formatTime(instance.originalTime),
                            countdownLabel = state.formatCountdown(instance),
                            expanded = expanded,
                            defaultDelayMin = state.preferences.defaultQuickDelayMinutes,
                            onToggleExpand = {
                                expandedLaterKey = if (expanded) null else instance.instanceKey
                            },
                            onDelay = { mins -> onDelayInstance(instance, mins, false) },
                            onOpenAdvancedDelay = { onOpenDelaySheet(instance) },
                            onDone = { onMarkCompleted(instance) },
                            onSkip = { onSkipInstance(instance) },
                            onRestore = { onRestoreInstance(instance) },
                            onToggleEnabled = { enabled -> onToggleItemEnabled(instance.item.id, enabled) }
                        )
                    }
                }

                if (completedAndPast.isNotEmpty()) {
                    item(key = "completed_past_toggle") {
                        val completedCount = completedAndPast.count { it.isCompleted }
                        val skippedCount = completedAndPast.count { it.isSkipped }
                        val pastCount = (completedAndPast.size - completedCount - skippedCount).coerceAtLeast(0)
                        val summaryLabel = buildList {
                            if (completedCount > 0) add("$completedCount completed")
                            if (skippedCount > 0) add("$skippedCount skipped")
                            if (pastCount > 0) add("$pastCount past")
                        }.joinToString(" · ")

                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable { showPastSection = !showPastSection },
                            shape = RoundedCornerShape(22.dp),
                            tintAlpha = 0.46f
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = semanticColors.statusSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "$summaryLabel today",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (showPastSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = if (showPastSection) "Collapse completed items" else "Expand completed items",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (showPastSection) {
                        items(completedAndPast, key = { "past_${it.instanceKey}" }) { instance ->
                            CompletedOrPastRow(
                                instance = instance,
                                formattedTime = state.formatTime(instance.effectiveTime),
                                onRestore = { onRestoreInstance(instance) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveRingingNowCard(
    activeAlert: ActiveAlertState,
    onOpenAlert: () -> Unit,
    onConfirmImOnIt: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val tierColors = semanticColors.forTier(activeAlert.tier)

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintColor = tierColors.container,
        tintAlpha = 0.88f,
        accentRimColor = tierColors.accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriorityBadge(tier = activeAlert.tier)
                Text(
                    text = if (activeAlert.tier == PriorityTier.VERY_HIGH) {
                        "Stage ${activeAlert.escalationStage + 1} · ${activeAlert.elapsedSeconds}s"
                    } else {
                        "Active · ${activeAlert.elapsedSeconds}s"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tierColors.onContainer
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = activeAlert.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = tierColors.onContainer
                )
                Text(
                    text = "${activeAlert.formattedTime} · ${activeAlert.templateName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tierColors.onContainer.copy(alpha = 0.82f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenAlert,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tierColors.accent,
                        contentColor = tierColors.onAccent
                    )
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open Alert", fontWeight = FontWeight.Bold)
                }

                if (activeAlert.tier != PriorityTier.VERY_HIGH) {
                    OutlinedButton(
                        onClick = onConfirmImOnIt,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("I'm on it", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SafetyNetPendingCard(
    safetyNet: SafetyNetState,
    title: String,
    onImOnIt: () -> Unit,
    onCompleted: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val vhColors = semanticColors.veryHigh

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        tintColor = vhColors.container,
        tintAlpha = 0.86f,
        accentRimColor = vhColors.accent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = vhColors.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Safety Net Armed · Attempt #${safetyNet.attemptCount + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = vhColors.onContainer
                    )
                }

                safetyNet.nextRetriggerEpochMs?.let { nextMs ->
                    CountdownPill(targetEpochMs = nextMs, tier = PriorityTier.VERY_HIGH)
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vhColors.onContainer
            )

            Text(
                text = "Will re-trigger automatically until confirmed.",
                style = MaterialTheme.typography.bodyMedium,
                color = vhColors.onContainer.copy(alpha = 0.82f)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onImOnIt,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = vhColors.accent,
                        contentColor = vhColors.onAccent
                    )
                ) {
                    Text("I'm on it", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = onCompleted,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = semanticColors.statusSuccessContainer,
                        contentColor = semanticColors.onStatusSuccessContainer
                    )
                ) {
                    Icon(Icons.Rounded.TaskAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Completed", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HeroUpcomingCard(
    instance: ResolvedAlarmInstance,
    now: LocalDateTime,
    formattedEffective: String,
    formattedOriginal: String,
    defaultDelayMin: Int,
    onDelay: (Int) -> Unit,
    onOpenAdvancedDelay: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    onRestore: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val tier = instance.effectivePolicy.tier
    val tierColors = semanticColors.forTier(tier)
    val accent = Color(instance.template.accentColorArgb)

    val minsLeft = Duration.between(now, instance.effectiveTime).toMinutes().coerceIn(0, 720)
    val progress = 1f - (minsLeft / 720f)
    val preSummary = formatPreReminderSummary(
        leadMinutes = instance.effectivePolicy.preReminders.leadMinutes,
        liveCountdown = instance.effectivePolicy.preReminders.enableLiveCountdown
    )

    val timeWeight = when (tier) {
        PriorityTier.LOW -> FontWeight.SemiBold
        PriorityTier.MEDIUM -> FontWeight.Bold
        PriorityTier.HIGH -> FontWeight.ExtraBold
        PriorityTier.VERY_HIGH -> FontWeight.Black
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        tintAlpha = when (tier) {
            PriorityTier.LOW -> 0.50f
            PriorityTier.MEDIUM -> 0.58f
            PriorityTier.HIGH -> 0.66f
            PriorityTier.VERY_HIGH -> 0.74f
        },
        accentRimColor = if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) tierColors.accent else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PriorityAccentRail(tier = tier)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formattedEffective,
                                style = MaterialTheme.typography.displayMedium.copy(fontWeight = timeWeight),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PriorityBadge(tier = tier)
                        }

                        if (instance.isDelayed || instance.isSnoozed) {
                            Text(
                                text = "Originally $formattedOriginal",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = TextDecoration.LineThrough
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = instance.item.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (instance.item.note.isNotBlank()) {
                            Text(
                                text = instance.item.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Switch(
                        checked = instance.item.isEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tierColors.onAccent,
                            checkedTrackColor = tierColors.accent
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(instance.template.name)
                            if (preSummary != "Off") append(" · Pre: $preSummary")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    AlertModeStatusTag(instance = instance)
                }

                LinearProgressIndicator(
                    progress = { progress.coerceIn(0.04f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50)),
                    color = tierColors.accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DelaySplitButton(
                        defaultMinutes = defaultDelayMin,
                        accentColor = if (tier == PriorityTier.LOW) accent else tierColors.accent,
                        onDelay = onDelay,
                        onOpenAdvancedDelay = onOpenAdvancedDelay
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (instance.isDelayed || instance.isSnoozed) {
                            ActionPillButton(
                                label = "Reset",
                                icon = Icons.Rounded.Restore,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                onClick = onRestore
                            )
                        }

                        ActionPillButton(
                            label = "Done",
                            icon = Icons.Rounded.Check,
                            tint = semanticColors.statusSuccess,
                            container = semanticColors.statusSuccessContainer,
                            onClick = onDone
                        )

                        ActionPillButton(
                            label = "Skip",
                            icon = Icons.Rounded.SkipNext,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            onClick = onSkip
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactLaterCard(
    instance: ResolvedAlarmInstance,
    formattedEffective: String,
    formattedOriginal: String,
    countdownLabel: String,
    expanded: Boolean,
    defaultDelayMin: Int,
    onToggleExpand: () -> Unit,
    onDelay: (Int) -> Unit,
    onOpenAdvancedDelay: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    onRestore: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val tier = instance.effectivePolicy.tier
    val tierColors = semanticColors.forTier(tier)
    val accent = Color(instance.template.accentColorArgb)

    val preSummary = formatPreReminderSummary(
        leadMinutes = instance.effectivePolicy.preReminders.leadMinutes,
        liveCountdown = instance.effectivePolicy.preReminders.enableLiveCountdown
    )

    val timeWeight = when (tier) {
        PriorityTier.LOW -> FontWeight.SemiBold
        PriorityTier.MEDIUM -> FontWeight.Bold
        PriorityTier.HIGH -> FontWeight.ExtraBold
        PriorityTier.VERY_HIGH -> FontWeight.Black
    }

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(26.dp),
        tintAlpha = when (tier) {
            PriorityTier.LOW -> 0.48f
            PriorityTier.MEDIUM -> 0.56f
            PriorityTier.HIGH -> 0.64f
            PriorityTier.VERY_HIGH -> 0.72f
        },
        accentRimColor = if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) tierColors.accent else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PriorityAccentRail(tier = tier)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = formattedEffective,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = timeWeight),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            PriorityBadge(tier = tier, compact = true)
                            Text(
                                text = countdownLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = instance.item.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (tier.rank >= PriorityTier.HIGH.rank) FontWeight.Bold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    append(instance.template.name)
                                    if (preSummary != "Off") append(" · Pre: $preSummary")
                                    if (instance.isDelayed) append(" · +${instance.delayMinutes}m")
                                    else if (instance.isSnoozed) append(" · Snoozed")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            AlertModeStatusTag(instance = instance)
                        }
                    }

                    Switch(
                        checked = instance.item.isEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = tierColors.onAccent,
                            checkedTrackColor = tierColors.accent
                        )
                    )
                }

                AnimatedVisibility(
                    visible = expanded,
                    enter = if (reducedMotion) EnterTransition.None else expandVertically(
                        animationSpec = CalarmMotion.CardExpandSpring
                    ) + fadeIn(tween(150)),
                    exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                        animationSpec = CalarmMotion.CardExpandSpring
                    ) + fadeOut(tween(110))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (instance.item.note.isNotBlank()) {
                            Text(
                                text = instance.item.note,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (instance.isDelayed || instance.isSnoozed) {
                            Text(
                                text = "Original time: $formattedOriginal",
                                style = MaterialTheme.typography.labelSmall,
                                color = semanticColors.statusWarning
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            DelaySplitButton(
                                defaultMinutes = defaultDelayMin,
                                accentColor = if (tier == PriorityTier.LOW) accent else tierColors.accent,
                                onDelay = onDelay,
                                onOpenAdvancedDelay = onOpenAdvancedDelay
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (instance.isDelayed || instance.isSnoozed) {
                                    ActionPillButton(
                                        label = "Reset",
                                        icon = Icons.Rounded.Restore,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                        onClick = onRestore
                                    )
                                }
                                ActionPillButton(
                                    label = "Done",
                                    icon = Icons.Rounded.Check,
                                    tint = semanticColors.statusSuccess,
                                    container = semanticColors.statusSuccessContainer,
                                    onClick = onDone
                                )
                                ActionPillButton(
                                    label = "Skip",
                                    icon = Icons.Rounded.SkipNext,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                    onClick = onSkip
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompletedOrPastRow(
    instance: ResolvedAlarmInstance,
    formattedTime: String,
    onRestore: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current

    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(0.76f),
        shape = RoundedCornerShape(22.dp),
        tintAlpha = 0.44f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.titleMedium.copy(
                    textDecoration = if (instance.isSkipped || instance.isCompleted) {
                        TextDecoration.LineThrough
                    } else {
                        TextDecoration.None
                    }
                ),
                color = semanticColors.inkMuted
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = instance.item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        instance.isCompleted -> "Completed · ${instance.template.name}"
                        instance.isSkipped -> "Skipped · ${instance.template.name}"
                        else -> "Past · ${instance.template.name}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (instance.isCompleted) semanticColors.statusSuccess else semanticColors.inkMuted
                )
            }

            if (instance.isSkipped || instance.isCompleted || instance.isDelayed || instance.isSnoozed) {
                ActionPillButton(
                    label = "Restore",
                    icon = Icons.Rounded.Restore,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                    onClick = onRestore
                )
            }
        }
    }
}

@Composable
private fun AlertModeStatusTag(instance: ResolvedAlarmInstance) {
    val semanticColors = LocalCalarmColors.current
    when {
        instance.isDelayed -> CompactStatusChip(
            text = "+${instance.delayMinutes}m",
            icon = Icons.Rounded.FastForward,
            tint = semanticColors.statusWarning,
            container = semanticColors.statusWarningContainer
        )
        instance.isSnoozed -> CompactStatusChip(
            text = "Snoozed",
            icon = Icons.Rounded.FastForward,
            tint = semanticColors.statusDanger,
            container = semanticColors.statusDangerContainer
        )
        instance.effectivePolicy.alertMode == AlertMode.VIBRATE_ONLY -> CompactStatusChip(
            text = "Vibrate",
            icon = Icons.Rounded.Vibration,
            tint = semanticColors.statusSuccess,
            container = semanticColors.statusSuccessContainer
        )
        instance.effectivePolicy.alertMode == AlertMode.SOUND_ONLY -> CompactStatusChip(
            text = "Sound",
            icon = Icons.AutoMirrored.Rounded.VolumeOff,
            tint = semanticColors.statusWarning,
            container = semanticColors.statusWarningContainer
        )
    }
}

@Composable
private fun CompactStatusChip(
    text: String,
    icon: ImageVector,
    tint: Color,
    container: Color
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(container)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = tint
        )
    }
}

@Composable
private fun ActionPillButton(
    label: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = tint
        )
    }
}

@Composable
private fun TodaySkeletonCard(isHero: Boolean) {
    val barColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isHero) 30.dp else 26.dp),
        tintAlpha = 0.48f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(if (isHero) 150.dp else 110.dp)
                    .height(if (isHero) 34.dp else 24.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(barColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor)
            )
            if (isHero) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun EmptyDayCard(
    dayTitle: String,
    onQuickSchedule: () -> Unit,
    onBrowseTemplates: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.56f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nothing scheduled for $dayTitle",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Add a quick one-time alert in seconds or activate a Day Template routine.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onQuickSchedule,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = accent.accessibleInkColor()
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Quick Schedule", fontWeight = FontWeight.Bold)
                }

                FilledTonalButton(
                    onClick = onBrowseTemplates,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Templates")
                }
            }
        }
    }
}

@Composable
private fun AllClearTodayCard(
    dayTitle: String,
    nextUpcoming: ResolvedAlarmInstance?,
    formatTime: (LocalDateTime) -> String,
    onQuickSchedule: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintAlpha = 0.56f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(semanticColors.statusSuccessContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TaskAlt,
                        contentDescription = null,
                        tint = semanticColors.statusSuccess,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "All clear for $dayTitle",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (nextUpcoming != null) {
                        Text(
                            text = "Next: ${formatTime(nextUpcoming.effectiveTime)} · ${nextUpcoming.item.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onQuickSchedule,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Quick Schedule")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DelayOptionsSheet(
    instance: ResolvedAlarmInstance,
    formattedCurrentTime: String,
    onDismiss: () -> Unit,
    onApplyDelay: (minutes: Int, cascadeTemplate: Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMinutes by remember { mutableIntStateOf(15) }
    var cascadeTemplate by remember { mutableStateOf(false) }
    val isLight = LocalIsLightTheme.current
    val tierColors = LocalCalarmColors.current.forTier(instance.effectivePolicy.tier)
    val accent = tierColors.accent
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
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Delay \"${instance.item.title}\"",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Scheduled at $formattedCurrentTime · ${instance.template.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(5, 10, 15, 30, 60).forEach { mins ->
                    ToggleButton(
                        checked = selectedMinutes == mins,
                        onCheckedChange = { selectedMinutes = mins },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            checkedContainerColor = accent,
                            checkedContentColor = onAccent
                        )
                    ) {
                        Text(
                            text = if (mins == 60) "+1h" else "+${mins}m",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Custom offset", style = MaterialTheme.typography.titleMedium)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TextButton(
                        onClick = { selectedMinutes = (selectedMinutes - 5).coerceAtLeast(1) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("-5m", color = accent.adaptForTextOnSurface(isLight), fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = "+${selectedMinutes} min",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { selectedMinutes = (selectedMinutes + 5).coerceAtMost(240) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("+5m", color = accent.adaptForTextOnSurface(isLight), fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(tierColors.container.copy(alpha = 0.72f))
                    .border(1.dp, tierColors.border, RoundedCornerShape(22.dp))
                    .clickable { cascadeTemplate = !cascadeTemplate }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cascade shift template",
                        style = MaterialTheme.typography.titleMedium,
                        color = tierColors.onContainer
                    )
                    Text(
                        text = "Also shift remaining items in \"${instance.template.name}\" today by +${selectedMinutes}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tierColors.onContainer.copy(alpha = 0.82f)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = cascadeTemplate,
                    onCheckedChange = { cascadeTemplate = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = onAccent,
                        checkedTrackColor = accent
                    )
                )
            }

            Button(
                onClick = {
                    onApplyDelay(selectedMinutes, cascadeTemplate)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent
                )
            ) {
                Text(
                    text = if (cascadeTemplate) {
                        "Shift Template by +${selectedMinutes}m"
                    } else {
                        "Delay by +${selectedMinutes}m"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
