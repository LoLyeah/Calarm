package dev.calarm.app.ui.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.model.ActiveAlertState
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ResolvedAlarmInstance
import dev.calarm.app.domain.model.SafetyNetState
import dev.calarm.app.service.AlarmTriggerPayload
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.CountdownPill
import dev.calarm.app.ui.components.CustomModifiedBadge
import dev.calarm.app.ui.components.DelaySplitButton
import dev.calarm.app.ui.components.ExpressiveConnectedButtonGroup
import dev.calarm.app.ui.components.ExpressiveTemplateBadge
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.InlinePermissionGuardrail
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PriorityAccentRail
import dev.calarm.app.ui.components.PriorityBadge
import dev.calarm.app.ui.components.formatPreReminderSummary
import dev.calarm.app.ui.theme.CalarmAdaptiveInfo
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val TODAY_DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE")
private val TODAY_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d")

internal fun splitFormattedTimeParts(formatted: String): Pair<String, String?> {
    val trimmed = formatted.trim()
    val spaceIdx = trimmed.indexOf(' ')
    if (spaceIdx <= 0 || spaceIdx >= trimmed.lastIndex) return trimmed to null
    return trimmed.substring(0, spaceIdx) to trimmed.substring(spaceIdx + 1).trim()
}

internal fun resolveClampedHeroFontSp(baseSp: Float, fontScale: Float): Float {
    if (!fontScale.isFinite() || fontScale <= 0f) return baseSp
    return baseSp * (fontScale.coerceIn(0.85f, 1.15f) / fontScale)
}

internal fun resolveLaterTodayHeaderLabel(
    allDisabled: Boolean,
    filteredOnly: Boolean,
    shownCount: Int,
    totalCount: Int
): String = when {
    allDisabled -> "TURNED OFF ($totalCount)"
    filteredOnly -> "LATER TODAY ($shownCount/$totalCount)"
    else -> "LATER TODAY ($totalCount)"
}

internal enum class TodayPaneMode {
    SINGLE_COLUMN,
    TWO_PANE_LANDSCAPE,
    TWO_PANE_TABLET
}

internal data class TodayLayoutMetrics(
    val paneMode: TodayPaneMode,
    val primaryPaneWeight: Float,
    val secondaryPaneWeight: Float,
    val horizontalPaddingDp: Int,
    val heroClockSp: Float
)

internal fun resolveTodayLayoutMetrics(adaptive: CalarmAdaptiveInfo): TodayLayoutMetrics = when {
    adaptive.isExpandedTablet && adaptive.contentWidthDp >= 700 -> TodayLayoutMetrics(
        paneMode = TodayPaneMode.TWO_PANE_TABLET,
        primaryPaneWeight = 0.52f,
        secondaryPaneWeight = 0.48f,
        horizontalPaddingDp = 22,
        heroClockSp = 56f
    )
    adaptive.isCompactLandscape && adaptive.contentWidthDp >= 600 -> TodayLayoutMetrics(
        paneMode = TodayPaneMode.TWO_PANE_LANDSCAPE,
        primaryPaneWeight = 0.48f,
        secondaryPaneWeight = 0.52f,
        horizontalPaddingDp = 16,
        heroClockSp = 48f
    )
    adaptive.isMediumTablet && adaptive.contentWidthDp >= 700 -> TodayLayoutMetrics(
        paneMode = TodayPaneMode.TWO_PANE_TABLET,
        primaryPaneWeight = 0.52f,
        secondaryPaneWeight = 0.48f,
        horizontalPaddingDp = 20,
        heroClockSp = 52f
    )
    else -> TodayLayoutMetrics(
        paneMode = TodayPaneMode.SINGLE_COLUMN,
        primaryPaneWeight = 1f,
        secondaryPaneWeight = 1f,
        horizontalPaddingDp = if (adaptive.isNarrowCompact) 14 else 16,
        heroClockSp = if (adaptive.isNarrowCompact) 48f else 56f
    )
}

@Composable
fun TodayScreen(
    state: CalarmUiState,
    activeAlertState: ActiveAlertState?,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onOpenActiveAlert: () -> Unit,
    onDismissActiveAlert: (ActiveAlertState) -> Unit,
    onOpenSafetyNetVerification: (SafetyNetState) -> Unit,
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
    val adaptive = LocalCalarmAdaptive.current
    val layoutMetrics = remember(adaptive) { resolveTodayLayoutMetrics(adaptive) }
    val bottomClearance = LocalBottomChromePadding.current
    val primaryListState = rememberLazyListState()
    val secondaryListState = rememberLazyListState()

    val dayTitle = remember(state.now.toLocalDate()) {
        state.now.toLocalDate().format(TODAY_DAY_FMT)
    }
    val datePill = remember(state.now.toLocalDate()) {
        state.now.toLocalDate().format(TODAY_DATE_FMT)
    }

    val upcomingToday = remember(state.todayInstances, state.nowEpochMs) {
        state.todayInstances.filter { inst ->
            inst.item.isEnabled && !inst.isCompleted && !inst.isSkipped && state.isUpcoming(inst)
        }
    }
    val heroInstance = upcomingToday.firstOrNull()
    val laterTodayAll = remember(state.todayInstances, state.nowEpochMs, heroInstance) {
        state.todayInstances.filter { inst ->
            inst.instanceKey != heroInstance?.instanceKey &&
                !inst.isCompleted &&
                !inst.isSkipped &&
                state.isUpcoming(inst)
        }
    }
    val completedAndPast = remember(state.todayInstances, state.nowEpochMs) {
        state.todayInstances.filter { inst ->
            inst.isCompleted || inst.isSkipped || !state.isUpcoming(inst)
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

    LaunchedEffect(showUrgencyFilter) {
        if (!showUrgencyFilter && highPriorityFilterOnly) {
            highPriorityFilterOnly = false
        }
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

    val statusSubtitle = remember(state.isLoaded, activeAlertState, pendingSafetyNets.size, upcomingToday.size) {
        when {
            !state.isLoaded -> "Syncing schedule…"
            activeAlertState != null -> "Active alert ringing · ${upcomingToday.size} scheduled"
            pendingSafetyNets.isNotEmpty() -> "${pendingSafetyNets.size} safety net armed · ${upcomingToday.size} ahead"
            upcomingToday.isEmpty() -> "No alerts remaining today"
            upcomingToday.size == 1 -> "1 alert ahead today"
            else -> "${upcomingToday.size} alerts ahead today"
        }
    }

    LaunchedEffect(primaryListState, heroInstance?.instanceKey, layoutMetrics.paneMode) {
        if (heroInstance == null) {
            onHeroVisibilityChanged(false)
        } else {
            snapshotFlow {
                primaryListState.layoutInfo.visibleItemsInfo.any { it.key == "up_next_hero" }
            }.collect { visible ->
                onHeroVisibilityChanged(visible)
            }
        }
    }

    if (layoutMetrics.paneMode != TodayPaneMode.SINGLE_COLUMN) {
        val hPad = layoutMetrics.horizontalPaddingDp.dp
        Row(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = hPad),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            LazyColumn(
                state = primaryListState,
                modifier = Modifier
                    .weight(layoutMetrics.primaryPaneWeight)
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                todayHeaderAndPrimaryItems(
                    state = state,
                    dayTitle = dayTitle,
                    datePill = datePill,
                    statusSubtitle = statusSubtitle,
                    todayPermissionIssues = todayPermissionIssues,
                    activeAlertState = activeAlertState,
                    pendingSafetyNets = pendingSafetyNets,
                    heroInstance = heroInstance,
                    heroClockSp = layoutMetrics.heroClockSp,
                    showTemplatesInPrimary = layoutMetrics.paneMode == TodayPaneMode.TWO_PANE_TABLET,
                    onFixCheck = onFixCheck,
                    onOpenActiveAlert = onOpenActiveAlert,
                    onDismissActiveAlert = onDismissActiveAlert,
                    onOpenSafetyNetVerification = onOpenSafetyNetVerification,
                    onOpenTemplate = onOpenTemplate,
                    onDelayInstance = onDelayInstance,
                    onOpenDelaySheet = onOpenDelaySheet,
                    onMarkCompleted = onMarkCompleted,
                    onSkipInstance = onSkipInstance,
                    onRestoreInstance = onRestoreInstance,
                    onToggleItemEnabled = onToggleItemEnabled,
                    onOpenQuickSchedule = onOpenQuickSchedule,
                    onBrowseTemplates = onBrowseTemplates
                )
            }

            LazyColumn(
                state = secondaryListState,
                modifier = Modifier
                    .weight(layoutMetrics.secondaryPaneWeight)
                    .fillMaxSize(),
                contentPadding = PaddingValues(top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (layoutMetrics.paneMode == TodayPaneMode.TWO_PANE_LANDSCAPE && state.isLoaded && state.todayTemplates.isNotEmpty()) {
                    todayActiveTemplatesItem(
                        state = state,
                        onOpenTemplate = onOpenTemplate
                    )
                }

                if (!state.isLoaded) {
                    items(2, key = { "sec_skeleton_$it" }) {
                        TodaySkeletonCard(isHero = false)
                    }
                } else {
                    todayLaterAndPastItems(
                        state = state,
                        laterTodayAll = laterTodayAll,
                        laterTodayDisplayed = laterTodayDisplayed,
                        completedAndPast = completedAndPast,
                        showUrgencyFilter = showUrgencyFilter,
                        highPriorityFilterOnly = highPriorityFilterOnly,
                        showPastSection = showPastSection,
                        expandedLaterKey = expandedLaterKey,
                        onChangeHighPriorityFilter = { highPriorityFilterOnly = it },
                        onTogglePastSection = { showPastSection = !showPastSection },
                        onToggleExpandedLater = { key ->
                            expandedLaterKey = if (expandedLaterKey == key) null else key
                        },
                        onDelayInstance = onDelayInstance,
                        onOpenDelaySheet = onOpenDelaySheet,
                        onMarkCompleted = onMarkCompleted,
                        onSkipInstance = onSkipInstance,
                        onRestoreInstance = onRestoreInstance,
                        onToggleItemEnabled = onToggleItemEnabled
                    )

                    if (laterTodayAll.isEmpty() && completedAndPast.isEmpty()) {
                        item(key = "secondary_quiet_card") {
                            SecondaryQuietTimelineCard(
                                dayTitle = dayTitle,
                                onQuickSchedule = onOpenQuickSchedule
                            )
                        }
                    }
                }
            }
        }
    } else {
        val hPad = layoutMetrics.horizontalPaddingDp.dp
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = primaryListState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 740.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = bottomClearance),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                todayHeaderAndPrimaryItems(
                    state = state,
                    dayTitle = dayTitle,
                    datePill = datePill,
                    statusSubtitle = statusSubtitle,
                    todayPermissionIssues = todayPermissionIssues,
                    activeAlertState = activeAlertState,
                    pendingSafetyNets = pendingSafetyNets,
                    heroInstance = heroInstance,
                    heroClockSp = layoutMetrics.heroClockSp,
                    showTemplatesInPrimary = true,
                    onFixCheck = onFixCheck,
                    onOpenActiveAlert = onOpenActiveAlert,
                    onDismissActiveAlert = onDismissActiveAlert,
                    onOpenSafetyNetVerification = onOpenSafetyNetVerification,
                    onOpenTemplate = onOpenTemplate,
                    onDelayInstance = onDelayInstance,
                    onOpenDelaySheet = onOpenDelaySheet,
                    onMarkCompleted = onMarkCompleted,
                    onSkipInstance = onSkipInstance,
                    onRestoreInstance = onRestoreInstance,
                    onToggleItemEnabled = onToggleItemEnabled,
                    onOpenQuickSchedule = onOpenQuickSchedule,
                    onBrowseTemplates = onBrowseTemplates
                )

                if (state.isLoaded) {
                    todayLaterAndPastItems(
                        state = state,
                        laterTodayAll = laterTodayAll,
                        laterTodayDisplayed = laterTodayDisplayed,
                        completedAndPast = completedAndPast,
                        showUrgencyFilter = showUrgencyFilter,
                        highPriorityFilterOnly = highPriorityFilterOnly,
                        showPastSection = showPastSection,
                        expandedLaterKey = expandedLaterKey,
                        onChangeHighPriorityFilter = { highPriorityFilterOnly = it },
                        onTogglePastSection = { showPastSection = !showPastSection },
                        onToggleExpandedLater = { key ->
                            expandedLaterKey = if (expandedLaterKey == key) null else key
                        },
                        onDelayInstance = onDelayInstance,
                        onOpenDelaySheet = onOpenDelaySheet,
                        onMarkCompleted = onMarkCompleted,
                        onSkipInstance = onSkipInstance,
                        onRestoreInstance = onRestoreInstance,
                        onToggleItemEnabled = onToggleItemEnabled
                    )
                }
            }
        }
    }
}

private fun LazyListScope.todayHeaderAndPrimaryItems(
    state: CalarmUiState,
    dayTitle: String,
    datePill: String,
    statusSubtitle: String,
    todayPermissionIssues: Pair<PriorityTier?, List<DiagnosticCheck>>,
    activeAlertState: ActiveAlertState?,
    pendingSafetyNets: List<SafetyNetState>,
    heroInstance: ResolvedAlarmInstance?,
    heroClockSp: Float,
    showTemplatesInPrimary: Boolean,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onOpenActiveAlert: () -> Unit,
    onDismissActiveAlert: (ActiveAlertState) -> Unit,
    onOpenSafetyNetVerification: (SafetyNetState) -> Unit,
    onOpenTemplate: (String) -> Unit,
    onDelayInstance: (ResolvedAlarmInstance, Int, Boolean) -> Unit,
    onOpenDelaySheet: (ResolvedAlarmInstance) -> Unit,
    onMarkCompleted: (ResolvedAlarmInstance) -> Unit,
    onSkipInstance: (ResolvedAlarmInstance) -> Unit,
    onRestoreInstance: (ResolvedAlarmInstance) -> Unit,
    onToggleItemEnabled: (String, Boolean) -> Unit,
    onOpenQuickSchedule: () -> Unit,
    onBrowseTemplates: () -> Unit
) {
    item(key = "header") {
        val isLight = LocalIsLightTheme.current
        val reducedMotion = LocalReducedMotion.current
        val haptics = LocalHapticFeedback.current
        val primary = MaterialTheme.colorScheme.primary
        val addInteraction = remember { MutableInteractionSource() }
        val addPressed by addInteraction.collectIsPressedAsState()
        val addScale by animateFloatAsState(
            targetValue = if (addPressed && !reducedMotion) 0.94f else 1f,
            animationSpec = calarmFastSpatialSpec(),
            label = "todayQuickAddScale"
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = dayTitle,
                    style = MaterialTheme.typography.headlineLargeEmphasized,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = statusSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    role = GlassSurfaceRole.HERO,
                    clearGlass = true
                ) {
                    Text(
                        text = datePill,
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = primary.adaptForTextOnSurface(isLight),
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer {
                            scaleX = addScale
                            scaleY = addScale
                        }
                        .clip(RoundedCornerShape(16.dp))
                        .background(primary)
                        .semantics { role = Role.Button }
                        .clickable(
                            interactionSource = addInteraction,
                            indication = null
                        ) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onOpenQuickSchedule()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Quick schedule",
                        tint = primary.accessibleInkColor(),
                        modifier = Modifier.size(22.dp)
                    )
                }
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
                val semanticColors = LocalCalarmColors.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "ACTIVE NOW",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = semanticColors.veryHigh.accent,
                        modifier = Modifier.semantics { heading() }
                    )

                    if (activeAlertState != null) {
                        ActiveRingingNowCard(
                            activeAlert = activeAlertState,
                            formattedTime = state.formatAlertTime(activeAlertState.formattedTime),
                            onOpenAlert = onOpenActiveAlert,
                            onDismissAlert = { onDismissActiveAlert(activeAlertState) }
                        )
                    }

                    pendingSafetyNets.forEach { safetyNet ->
                        val matchingInstance = state.todayInstances.firstOrNull {
                            it.instanceKey == safetyNet.instanceKey
                        }
                        val snapshotTitle = remember(safetyNet.payloadSnapshotJson) {
                            AlarmTriggerPayload.fromJson(safetyNet.payloadSnapshotJson)
                                ?.title
                                ?.takeIf { it.isNotBlank() }
                        }
                        SafetyNetPendingCard(
                            safetyNet = safetyNet,
                            title = matchingInstance?.item?.title
                                ?: snapshotTitle
                                ?: "Critical Alert Pending Confirmation",
                            onOpenVerification = { onOpenSafetyNetVerification(safetyNet) }
                        )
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
                val semanticColors = LocalCalarmColors.current
                val heroPolicy = heroInstance.effectivePolicy
                val heroColors = semanticColors.forResolvedPolicy(
                    tier = heroPolicy.tier,
                    profileId = heroPolicy.priorityProfileId,
                    profileAccentArgb = heroPolicy.priorityProfileAccentArgb
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "UP NEXT",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.semantics { heading() }
                        )
                        CountdownPill(
                            targetEpochMs = heroInstance.effectiveEpochMs,
                            tier = heroPolicy.tier,
                            customColors = heroColors
                        )
                    }

                    HeroUpcomingCard(
                        instance = heroInstance,
                        nowEpochMs = state.nowEpochMs,
                        formattedEffective = state.formatTime(heroInstance.effectiveTime),
                        formattedOriginal = state.formatTime(heroInstance.originalTime),
                        heroClockSp = heroClockSp,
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

        if (showTemplatesInPrimary && state.todayTemplates.isNotEmpty()) {
            todayActiveTemplatesItem(
                state = state,
                onOpenTemplate = onOpenTemplate
            )
        }
    }
}

private fun LazyListScope.todayActiveTemplatesItem(
    state: CalarmUiState,
    onOpenTemplate: (String) -> Unit
) {
    item(key = "active_templates") {
        val isLight = LocalIsLightTheme.current
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.todayTemplates, key = { it.id }) { tpl ->
                val accent = Color(tpl.accentColorArgb)
                val adaptedAccent = accent.adaptForTextOnSurface(isLight)
                LiquidGlassSurface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onOpenTemplate(tpl.id) },
                    shape = RoundedCornerShape(22.dp),
                    role = GlassSurfaceRole.CARD,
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
                                style = MaterialTheme.typography.labelLargeEmphasized,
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

private fun LazyListScope.todayLaterAndPastItems(
    state: CalarmUiState,
    laterTodayAll: List<ResolvedAlarmInstance>,
    laterTodayDisplayed: List<ResolvedAlarmInstance>,
    completedAndPast: List<ResolvedAlarmInstance>,
    showUrgencyFilter: Boolean,
    highPriorityFilterOnly: Boolean,
    showPastSection: Boolean,
    expandedLaterKey: String?,
    onChangeHighPriorityFilter: (Boolean) -> Unit,
    onTogglePastSection: () -> Unit,
    onToggleExpandedLater: (String) -> Unit,
    onDelayInstance: (ResolvedAlarmInstance, Int, Boolean) -> Unit,
    onOpenDelaySheet: (ResolvedAlarmInstance) -> Unit,
    onMarkCompleted: (ResolvedAlarmInstance) -> Unit,
    onSkipInstance: (ResolvedAlarmInstance) -> Unit,
    onRestoreInstance: (ResolvedAlarmInstance) -> Unit,
    onToggleItemEnabled: (String, Boolean) -> Unit
) {
    if (laterTodayAll.isNotEmpty()) {
        item(key = "later_header") {
            val headerText = resolveLaterTodayHeaderLabel(
                allDisabled = laterTodayAll.all { !it.item.isEnabled },
                filteredOnly = highPriorityFilterOnly,
                shownCount = laterTodayDisplayed.size,
                totalCount = laterTodayAll.size
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = headerText,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.semantics { heading() }
                )

                if (showUrgencyFilter) {
                    ExpressiveConnectedButtonGroup(
                        options = listOf(false, true),
                        selectedOption = highPriorityFilterOnly,
                        onSelect = onChangeHighPriorityFilter,
                        minHeight = 48.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.width(156.dp)
                    ) { isHighOnly, isSelected ->
                        Text(
                            text = if (isHighOnly) "High+" else "All",
                            style = if (isSelected) {
                                MaterialTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1
                        )
                    }
                } else if (highPriorityFilterOnly) {
                    TextButton(
                        onClick = { onChangeHighPriorityFilter(false) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Clear High+ filter", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }
        }

        if (highPriorityFilterOnly && laterTodayDisplayed.isEmpty()) {
            item(key = "later_filter_empty") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    role = GlassSurfaceRole.SUBTLE
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No High+ alerts left",
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        FilledTonalButton(
                            onClick = { onChangeHighPriorityFilter(false) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Show all (${laterTodayAll.size})", style = MaterialTheme.typography.labelLargeEmphasized)
                        }
                    }
                }
            }
        }

        items(laterTodayDisplayed, key = { it.instanceKey }) { instance ->
            val reducedMotion = LocalReducedMotion.current
            val expanded = expandedLaterKey == instance.instanceKey
            CompactLaterCard(
                instance = instance,
                formattedEffective = state.formatTime(instance.effectiveTime),
                formattedOriginal = state.formatTime(instance.originalTime),
                countdownLabel = state.formatCountdown(instance),
                expanded = expanded,
                defaultDelayMin = state.preferences.defaultQuickDelayMinutes,
                onToggleExpand = { onToggleExpandedLater(instance.instanceKey) },
                onDelay = { mins -> onDelayInstance(instance, mins, false) },
                onOpenAdvancedDelay = { onOpenDelaySheet(instance) },
                onDone = { onMarkCompleted(instance) },
                onSkip = { onSkipInstance(instance) },
                onRestore = { onRestoreInstance(instance) },
                onToggleEnabled = { enabled -> onToggleItemEnabled(instance.item.id, enabled) },
                modifier = if (reducedMotion) {
                    Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
                } else {
                    Modifier.animateItem()
                }
            )
        }
    }

    if (completedAndPast.isNotEmpty()) {
        item(key = "completed_past_toggle") {
            val semanticColors = LocalCalarmColors.current
            val reducedMotion = LocalReducedMotion.current
            val haptics = LocalHapticFeedback.current
            val completedCount = completedAndPast.count { it.isCompleted }
            val skippedCount = completedAndPast.count { it.isSkipped }
            val pastCount = (completedAndPast.size - completedCount - skippedCount).coerceAtLeast(0)
            val summaryLabel = buildList {
                if (completedCount > 0) add("$completedCount completed")
                if (skippedCount > 0) add("$skippedCount skipped")
                if (pastCount > 0) add("$pastCount past")
            }.joinToString(" · ")
            val chevronRotation by animateFloatAsState(
                targetValue = if (showPastSection) 180f else 0f,
                animationSpec = calarmFastSpatialSpec(),
                label = "pastSectionChevron"
            )

            Column(
                modifier = if (reducedMotion) {
                    Modifier.animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = null)
                } else {
                    Modifier.animateItem()
                },
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePastSection()
                        },
                    shape = RoundedCornerShape(22.dp),
                    role = GlassSurfaceRole.SUBTLE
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
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = if (showPastSection) "Collapse completed items" else "Expand completed items",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                        )
                    }
                }

                AnimatedVisibility(
                    visible = showPastSection,
                    enter = if (reducedMotion) EnterTransition.None else expandVertically(
                        animationSpec = calarmDefaultSpatialSpec()
                    ) + fadeIn(calarmFastEffectsSpec()),
                    exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                        animationSpec = calarmDefaultSpatialSpec()
                    ) + fadeOut(calarmFastEffectsSpec())
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        completedAndPast.forEach { instance ->
                            CompletedOrPastRow(
                                instance = instance,
                                formattedTime = state.formatTime(instance.effectiveTime),
                                onRestore = { onRestoreInstance(instance) },
                                onToggleEnabled = { enabled -> onToggleItemEnabled(instance.item.id, enabled) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryQuietTimelineCard(
    dayTitle: String,
    onQuickSchedule: () -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        role = GlassSurfaceRole.SUBTLE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Clear afternoon ahead",
                style = MaterialTheme.typography.titleLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "No additional alerts queued later for $dayTitle.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(
                onClick = onQuickSchedule,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quick Schedule", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
    }
}

@Composable
private fun ActiveRingingNowCard(
    activeAlert: ActiveAlertState,
    formattedTime: String,
    onOpenAlert: () -> Unit,
    onDismissAlert: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val resolvedProfileId = activeAlert.priorityProfileId ?: activeAlert.policy.priorityProfileId
    val resolvedProfileAccent = activeAlert.priorityProfileAccentArgb ?: activeAlert.policy.priorityProfileAccentArgb
    val resolvedProfileName = activeAlert.priorityProfileName ?: activeAlert.policy.priorityProfileName
    val isCustomGroup = !resolvedProfileId.isNullOrBlank() &&
        resolvedProfileId != PriorityProfile.builtInIdFor(activeAlert.tier)
    val tierColors = semanticColors.forResolvedPolicy(
        tier = activeAlert.tier,
        profileId = resolvedProfileId,
        profileAccentArgb = resolvedProfileAccent
    )
    val customGroupLabel = if (isCustomGroup) {
        resolvedProfileName?.takeIf { it.isNotBlank() }
    } else {
        null
    }
    val canDismissInline = activeAlert.tier != PriorityTier.VERY_HIGH &&
        activeAlert.policy.allowDirectNotificationDismiss

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        tintColor = tierColors.container,
        tintAlpha = 0.90f,
        accentRimColor = tierColors.accent,
        role = GlassSurfaceRole.HERO,
        contentColor = tierColors.onContainer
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
                PriorityBadge(
                    tier = activeAlert.tier,
                    customLabel = customGroupLabel,
                    customColors = if (isCustomGroup) tierColors else null
                )
                Text(
                    text = if (activeAlert.tier == PriorityTier.VERY_HIGH) {
                        "Stage ${activeAlert.escalationStage + 1} · ${activeAlert.elapsedSeconds}s"
                    } else {
                        "Active · ${activeAlert.elapsedSeconds}s"
                    },
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    color = tierColors.onContainer
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = activeAlert.title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = tierColors.onContainer
                )
                Text(
                    text = "$formattedTime · ${activeAlert.templateName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tierColors.onContainer.copy(alpha = 0.84f)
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
                    Text("Open Alert", style = MaterialTheme.typography.labelLargeEmphasized)
                }

                if (canDismissInline) {
                    OutlinedButton(
                        onClick = onDismissAlert,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = if (activeAlert.tier == PriorityTier.MEDIUM) "Turn Off" else "Dismiss",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = tierColors.onContainer
                        )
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
    onOpenVerification: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val vhColors = semanticColors.veryHigh

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        tintColor = vhColors.container,
        tintAlpha = 0.88f,
        accentRimColor = vhColors.accent,
        role = GlassSurfaceRole.HERO,
        contentColor = vhColors.onContainer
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
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = vhColors.onContainer
                    )
                }

                safetyNet.nextRetriggerEpochMs?.let { nextMs ->
                    CountdownPill(targetEpochMs = nextMs, tier = PriorityTier.VERY_HIGH)
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = vhColors.onContainer
            )

            Text(
                text = "Complete your verification gate to disarm anti-ignore re-triggers.",
                style = MaterialTheme.typography.bodyMedium,
                color = vhColors.onContainer.copy(alpha = 0.84f)
            )

            Button(
                onClick = onOpenVerification,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = vhColors.accent,
                    contentColor = vhColors.onAccent
                )
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Open Verification to Confirm", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroUpcomingCard(
    instance: ResolvedAlarmInstance,
    nowEpochMs: Long,
    formattedEffective: String,
    formattedOriginal: String,
    heroClockSp: Float,
    defaultDelayMin: Int,
    onDelay: (Int) -> Unit,
    onOpenAdvancedDelay: () -> Unit,
    onDone: () -> Unit,
    onSkip: () -> Unit,
    onRestore: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val density = LocalDensity.current
    val policy = instance.effectivePolicy
    val tier = policy.tier
    val tierColors = semanticColors.forResolvedPolicy(
        tier = tier,
        profileId = policy.priorityProfileId,
        profileAccentArgb = policy.priorityProfileAccentArgb
    )
    val accent = Color(instance.template.accentColorArgb)

    val minsLeft = ((instance.effectiveEpochMs - nowEpochMs) / 60_000L).coerceIn(0L, 720L)
    val progress = 1f - (minsLeft / 720f)
    val preSummary = formatPreReminderSummary(
        leadMinutes = policy.preReminders.leadMinutes,
        liveCountdown = policy.preReminders.enableLiveCountdown
    )

    val timeWeight = when (tier) {
        PriorityTier.LOW -> FontWeight.Bold
        PriorityTier.MEDIUM -> FontWeight.ExtraBold
        PriorityTier.HIGH -> FontWeight.Black
        PriorityTier.VERY_HIGH -> FontWeight.Black
    }
    val (clockDigits, amPmPart) = remember(formattedEffective) {
        splitFormattedTimeParts(formattedEffective)
    }
    val clampedHeroSp = remember(heroClockSp, density.fontScale) {
        resolveClampedHeroFontSp(heroClockSp, density.fontScale)
    }
    val clampedAmPmSp = remember(density.fontScale) {
        resolveClampedHeroFontSp(18f, density.fontScale)
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.HERO,
        accentRimColor = if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) tierColors.accent else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PriorityAccentRail(tier = tier, customColors = tierColors)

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
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = clockDigits,
                                style = MaterialTheme.typography.displayLargeEmphasized.copy(
                                    fontSize = clampedHeroSp.sp,
                                    lineHeight = (clampedHeroSp + 4f).sp,
                                    fontWeight = timeWeight
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (amPmPart != null) {
                                Text(
                                    text = amPmPart,
                                    style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                        fontSize = clampedAmPmSp.sp,
                                        lineHeight = (clampedAmPmSp + 4f).sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(bottom = 7.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            PriorityBadge(
                                tier = tier,
                                customLabel = policy.priorityProfileName,
                                customColors = tierColors
                            )
                            if (!instance.item.useGlobalTierDefaults) {
                                CustomModifiedBadge()
                            }
                        }

                        if (instance.isDelayed || instance.isSnoozed) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(semanticColors.statusWarningContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "Originally $formattedOriginal",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        textDecoration = TextDecoration.LineThrough
                                    ),
                                    color = semanticColors.onStatusWarningContainer
                                )
                            }
                        }

                        Text(
                            text = instance.item.title,
                            style = MaterialTheme.typography.titleLargeEmphasized,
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
                        modifier = Modifier.semantics {
                            contentDescription = "Enable ${instance.item.title} alarm"
                        },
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
                        .height(if (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH) 7.dp else 6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = tierColors.accent,
                    trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DelaySplitButton(
                        defaultMinutes = defaultDelayMin,
                        accentColor = if (tier == PriorityTier.LOW) accent else tierColors.accent,
                        onDelay = onDelay,
                        onOpenAdvancedDelay = onOpenAdvancedDelay
                    )

                    Spacer(Modifier.weight(1f))

                    if (instance.isDelayed || instance.isSnoozed) {
                        ActionPillButton(
                            label = "Reset",
                            icon = Icons.Rounded.Restore,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            compact = true,
                            onClick = onRestore
                        )
                    }

                    ActionPillButton(
                        label = "Done",
                        icon = Icons.Rounded.Check,
                        tint = semanticColors.onStatusSuccessContainer,
                        container = semanticColors.statusSuccessContainer,
                        compact = true,
                        onClick = onDone
                    )

                    ActionPillButton(
                        label = "Skip",
                        icon = Icons.Rounded.SkipNext,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        container = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        compact = true,
                        onClick = onSkip
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    onToggleEnabled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val semanticColors = LocalCalarmColors.current
    val reducedMotion = LocalReducedMotion.current
    val haptics = LocalHapticFeedback.current
    val policy = instance.effectivePolicy
    val tier = policy.tier
    val tierColors = semanticColors.forResolvedPolicy(
        tier = tier,
        profileId = policy.priorityProfileId,
        profileAccentArgb = policy.priorityProfileAccentArgb
    )
    val accent = Color(instance.template.accentColorArgb)
    val isDisabled = !instance.item.isEnabled
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded && !isDisabled) 180f else 0f,
        animationSpec = calarmFastSpatialSpec(),
        label = "laterCardChevron"
    )

    val preSummary = formatPreReminderSummary(
        leadMinutes = policy.preReminders.leadMinutes,
        liveCountdown = policy.preReminders.enableLiveCountdown
    )

    val timeWeight = when (tier) {
        PriorityTier.LOW -> FontWeight.SemiBold
        PriorityTier.MEDIUM -> FontWeight.Bold
        PriorityTier.HIGH -> FontWeight.ExtraBold
        PriorityTier.VERY_HIGH -> FontWeight.Black
    }

    LiquidGlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = !isDisabled) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpand()
            },
        shape = RoundedCornerShape(26.dp),
        role = if (isDisabled) GlassSurfaceRole.SUBTLE else GlassSurfaceRole.CARD,
        accentRimColor = if (!isDisabled && (tier == PriorityTier.HIGH || tier == PriorityTier.VERY_HIGH)) {
            tierColors.accent
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 14.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!isDisabled) {
                PriorityAccentRail(tier = tier, customColors = tierColors)
            }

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
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formattedEffective,
                                style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                                    fontWeight = timeWeight,
                                    textDecoration = if (isDisabled) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false
                            )
                            PriorityBadge(
                                tier = tier,
                                compact = true,
                                customLabel = policy.priorityProfileName,
                                customColors = tierColors
                            )
                            if (!instance.item.useGlobalTierDefaults) {
                                CustomModifiedBadge()
                            }
                            Text(
                                text = if (isDisabled) "Off" else countdownLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Text(
                            text = instance.item.title,
                            style = (if (tier.rank >= PriorityTier.HIGH.rank) {
                                MaterialTheme.typography.titleMediumEmphasized
                            } else {
                                MaterialTheme.typography.titleMedium
                            }).copy(
                                textDecoration = if (isDisabled) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurface,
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
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            AlertModeStatusTag(instance = instance)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!isDisabled) {
                            Icon(
                                imageVector = Icons.Rounded.ExpandMore,
                                contentDescription = if (expanded) "Collapse actions" else "Expand actions",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = chevronRotation }
                            )
                        }
                        Switch(
                            checked = instance.item.isEnabled,
                            onCheckedChange = onToggleEnabled,
                            modifier = Modifier.semantics {
                                contentDescription = "Enable ${instance.item.title} alarm"
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = tierColors.onAccent,
                                checkedTrackColor = tierColors.accent
                            )
                        )
                    }
                }

                AnimatedVisibility(
                    visible = expanded && !isDisabled,
                    enter = if (reducedMotion) EnterTransition.None else expandVertically(
                        animationSpec = calarmDefaultSpatialSpec()
                    ) + fadeIn(calarmFastEffectsSpec()),
                    exit = if (reducedMotion) ExitTransition.None else shrinkVertically(
                        animationSpec = calarmDefaultSpatialSpec()
                    ) + fadeOut(calarmFastEffectsSpec())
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
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = semanticColors.statusWarning
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            itemVerticalAlignment = Alignment.CenterVertically
                        ) {
                            DelaySplitButton(
                                defaultMinutes = defaultDelayMin,
                                accentColor = if (tier == PriorityTier.LOW) accent else tierColors.accent,
                                onDelay = onDelay,
                                onOpenAdvancedDelay = onOpenAdvancedDelay
                            )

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
                                tint = semanticColors.onStatusSuccessContainer,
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

@Composable
private fun CompletedOrPastRow(
    instance: ResolvedAlarmInstance,
    formattedTime: String,
    onRestore: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val policy = instance.effectivePolicy
    val tierColors = semanticColors.forResolvedPolicy(
        tier = policy.tier,
        profileId = policy.priorityProfileId,
        profileAccentArgb = policy.priorityProfileAccentArgb
    )
    val isDisabled = !instance.item.isEnabled
    val struckThrough = isDisabled || instance.isSkipped || instance.isCompleted

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        role = GlassSurfaceRole.SUBTLE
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
                    textDecoration = if (struckThrough) {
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
                    style = MaterialTheme.typography.titleMedium.copy(
                        textDecoration = if (struckThrough) TextDecoration.LineThrough else TextDecoration.None
                    ),
                    color = if (isDisabled) semanticColors.inkMuted else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        isDisabled -> "Off · ${instance.template.name}"
                        instance.isCompleted -> "Completed · ${instance.template.name}"
                        instance.isSkipped -> "Skipped · ${instance.template.name}"
                        else -> "Past · ${instance.template.name}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (!isDisabled && instance.isCompleted) semanticColors.statusSuccess else semanticColors.inkMuted
                )
            }

            if (isDisabled) {
                Switch(
                    checked = false,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.semantics {
                        contentDescription = "Enable ${instance.item.title} alarm"
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = tierColors.onAccent,
                        checkedTrackColor = tierColors.accent
                    )
                )
            } else if (instance.isSkipped || instance.isCompleted || instance.isDelayed || instance.isSnoozed) {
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
            icon = Icons.AutoMirrored.Rounded.VolumeUp,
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
            style = MaterialTheme.typography.labelSmallEmphasized,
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
    onClick: () -> Unit,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(container)
            .semantics {
                role = Role.Button
                if (compact) {
                    contentDescription = label
                }
            }
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 10.dp else 11.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        if (!compact) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMediumEmphasized,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TodaySkeletonCard(isHero: Boolean) {
    val reducedMotion = LocalReducedMotion.current
    val pulseAlphaState = if (reducedMotion) {
        null
    } else {
        val transition = rememberInfiniteTransition(label = "todaySkeletonPulse")
        transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "todaySkeletonAlpha"
        )
    }
    val barColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (isHero) 30.dp else 26.dp),
        role = if (isHero) GlassSurfaceRole.HERO else GlassSurfaceRole.SUBTLE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { alpha = pulseAlphaState?.value ?: 0.7f }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(if (isHero) 156.dp else 112.dp)
                    .height(if (isHero) 38.dp else 24.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(barColor)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.72f)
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
        role = GlassSurfaceRole.HERO
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Nothing scheduled for $dayTitle",
                style = MaterialTheme.typography.titleLargeEmphasized,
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
                    Text("Quick Schedule", style = MaterialTheme.typography.labelLargeEmphasized)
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
                    Text("Templates", style = MaterialTheme.typography.labelLargeEmphasized)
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
        role = GlassSurfaceRole.HERO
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
                        style = MaterialTheme.typography.titleLargeEmphasized,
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
                Text("Add Quick Schedule", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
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
    val policy = instance.effectivePolicy
    val tierColors = LocalCalarmColors.current.forResolvedPolicy(
        tier = policy.tier,
        profileId = policy.priorityProfileId,
        profileAccentArgb = policy.priorityProfileAccentArgb
    )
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
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Delay \"${instance.item.title}\"",
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Scheduled at $formattedCurrentTime · ${instance.template.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            ExpressiveConnectedButtonGroup(
                options = listOf(5, 10, 15, 30, 60),
                selectedOption = selectedMinutes,
                onSelect = { selectedMinutes = it },
                accentColor = accent,
                onAccentColor = onAccent,
                minHeight = 48.dp,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp)
            ) { mins, isSelected ->
                Text(
                    text = if (mins == 60) "+1h" else "+${mins}m",
                    style = if (isSelected) {
                        MaterialTheme.typography.labelMediumEmphasized
                    } else {
                        MaterialTheme.typography.labelMedium
                    }
                )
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
                        Text(
                            text = "-5m",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = accent.adaptForTextOnSurface(isLight)
                        )
                    }
                    Text(
                        text = "+${selectedMinutes} min",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { selectedMinutes = (selectedMinutes + 5).coerceAtMost(240) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(
                            text = "+5m",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = accent.adaptForTextOnSurface(isLight)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(tierColors.container.copy(alpha = 0.72f))
                    .border(1.dp, tierColors.border, RoundedCornerShape(22.dp))
                    .toggleable(
                        value = cascadeTemplate,
                        role = Role.Switch,
                        onValueChange = { cascadeTemplate = it }
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cascade shift template",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = tierColors.onContainer
                    )
                    Text(
                        text = "Also shift remaining items in \"${instance.template.name}\" today by +${selectedMinutes}m",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tierColors.onContainer.copy(alpha = 0.84f)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = cascadeTemplate,
                    onCheckedChange = null,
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
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
            }
        }
    }
}
