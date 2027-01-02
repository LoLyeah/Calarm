package dev.calarm.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.DiagnosticCheckId
import dev.calarm.app.domain.diagnostics.DiagnosticCheckStatus
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.DeleteProfileMode
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.LiveIslandWindow
import dev.calarm.app.domain.model.PriorityProfile
import dev.calarm.app.domain.model.PriorityTier
import dev.calarm.app.domain.model.ThemePolarity
import dev.calarm.app.domain.model.TierDefaultProfile
import dev.calarm.app.domain.model.VariableVibrationProfile
import dev.calarm.app.domain.model.VeryHighDismissalMode
import dev.calarm.app.domain.model.VibrationPattern
import dev.calarm.app.domain.update.AppReleaseInfo
import dev.calarm.app.domain.update.AppUpdateState
import dev.calarm.app.service.DeviceIslandInfo
import dev.calarm.app.ui.CalarmUiState
import dev.calarm.app.ui.components.AlarmSoundSelectorRow
import dev.calarm.app.ui.components.AlarmVolumeControlPanel
import dev.calarm.app.ui.components.ExpressiveConnectedButtonGroup
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.LocalAlarmSoundManager
import dev.calarm.app.ui.components.PreReminderSelector
import dev.calarm.app.ui.components.PriorityProfileSelector
import dev.calarm.app.ui.components.PriorityTierSelector
import dev.calarm.app.ui.components.SaveAsPriorityGroupDialog
import dev.calarm.app.ui.components.VariableVibrationDesigner
import dev.calarm.app.ui.components.formatByteSize
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.PriorityColorSet
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmDefaultSpatialSpec
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val SETTINGS_LAST_CHECKED_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")

@Composable
fun SettingsScreen(
    state: CalarmUiState,
    deviceIslandInfo: DeviceIslandInfo,
    canPostPromotedLiveUpdates: Boolean,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onRefreshHealth: () -> Unit,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onPreviewTierAlert: (PriorityTier) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onSetLiveIslandWindow: (LiveIslandWindow) -> Unit,
    onTestLiveIsland: () -> Unit,
    onOpenLiveIslandSettings: () -> Unit,
    onSetBackgroundStyle: (BackgroundStyle) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetThemePolarity: (ThemePolarity) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperUseLightText: (Boolean) -> Unit,
    onSetBlurQuality: (BlurQuality) -> Unit,
    onSet24HourClock: (Boolean) -> Unit,
    onSetDefaultDelay: (Int) -> Unit,
    updateState: AppUpdateState,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onInstallUpdate: (String) -> Unit,
    onOpenUpdateDetails: () -> Unit,
    onOpenReleasesPage: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryUpdateDownload: (() -> Unit)? = null,
    onStopVibrationPreview: () -> Unit = {},
    onUpdateTierDefaultSilent: ((TierDefaultProfile) -> Unit)? = null,
    onOpenSystemSoundSettings: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onCreatePriorityProfile: (name: String, baseTier: PriorityTier, accentColorArgb: Long?, onCreated: (PriorityProfile) -> Unit) -> Unit = { _, _, _, _ -> },
    onDuplicatePriorityProfile: (profileId: String, onCreated: (PriorityProfile) -> Unit) -> Unit = { _, _ -> },
    onRenamePriorityProfile: (profileId: String, newName: String) -> Unit = { _, _ -> },
    onReorderPriorityProfiles: (orderedIds: List<String>) -> Unit = {},
    onUpdatePriorityProfile: (profile: PriorityProfile, applyToExistingLinked: Boolean, silent: Boolean) -> Unit = { _, _, _ -> },
    onDeletePriorityProfile: (profileId: String, mode: DeleteProfileMode) -> Unit = { _, _ -> },
    onResetBuiltInProfile: (tier: PriorityTier) -> Unit = {},
    onResetAllBuiltInProfiles: () -> Unit = {}
) {
    val prefs = state.preferences
    val health = state.systemHealth
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val adaptive = LocalCalarmAdaptive.current
    val haptics = LocalHapticFeedback.current
    val soundManager = LocalAlarmSoundManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()
    val bottomClearance = LocalBottomChromePadding.current

    var selectedRailCategory by rememberSaveable { mutableStateOf(SettingsCategory.SOUND_AND_TIMING) }
    var activeMobileCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    var selectedProfileId by rememberSaveable { mutableStateOf(PriorityProfile.BUILT_IN_HIGH_ID) }
    var applyEditsToExistingLinked by rememberSaveable { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var createGroupBaseTier by remember { mutableStateOf(PriorityTier.HIGH) }
    var editingGroupMeta by remember { mutableStateOf<PriorityProfile?>(null) }
    var deletingGroup by remember { mutableStateOf<PriorityProfile?>(null) }
    var confirmingResetTier by remember { mutableStateOf<PriorityTier?>(null) }
    var confirmingResetAllBuiltIns by remember { mutableStateOf(false) }

    var audioAdvancedExpanded by rememberSaveable { mutableStateOf(false) }
    var vibrationStudioExpanded by rememberSaveable { mutableStateOf(false) }
    var antiIgnoreAdvancedExpanded by rememberSaveable { mutableStateOf(false) }
    var liveCapsuleExpanded by rememberSaveable { mutableStateOf(!canPostPromotedLiveUpdates) }
    var passingChecksExpanded by rememberSaveable { mutableStateOf(false) }

    val availableProfiles = remember(state.priorityProfiles, state.prioritySettings) {
        if (state.priorityProfiles.isNotEmpty()) {
            state.priorityProfiles
        } else {
            PriorityProfile.builtInDefaults(state.prioritySettings)
        }
    }
    val selectedProfile = remember(availableProfiles, selectedProfileId) {
        availableProfiles.firstOrNull { it.id == selectedProfileId }
            ?: availableProfiles.firstOrNull { it.id == PriorityProfile.BUILT_IN_HIGH_ID }
            ?: availableProfiles.first()
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopVibrationPreview()
            soundManager?.stopPreview()
        }
    }

    val highProfile = state.prioritySettings.high
    val vhProfile = state.prioritySettings.veryHigh
    val vhConfig = vhProfile.veryHighConfig
    val isAlarmVolumeMuted = remember(health.checks) {
        health.checks.any {
            it.id == DiagnosticCheckId.ALARM_AUDIO_VOLUME && it.status != DiagnosticCheckStatus.OK
        }
    }

    val backdropShortTag = when (prefs.backgroundStyle) {
        BackgroundStyle.MATERIAL_DYNAMIC -> "Material 3"
        BackgroundStyle.PURE_BLACK -> "AMOLED"
        BackgroundStyle.PURE_WHITE -> "Paper"
        BackgroundStyle.GRADIENT -> prefs.gradientPreset.displayName
        BackgroundStyle.TEMPLATE_TONAL -> "Template Tint"
        BackgroundStyle.CUSTOM_WALLPAPER -> "Custom Photo"
    }

    val isHealthPending = isHealthEvaluationPending(health)
    val soundTelemetry = remember(
        isAlarmVolumeMuted,
        highProfile.ringtoneUri,
        highProfile.ringtoneTitle,
        vhProfile.ringtoneUri,
        vhProfile.ringtoneTitle,
        soundManager
    ) {
        resolveSoundTelemetrySubtitle(
            isAlarmVolumeMuted = isAlarmVolumeMuted,
            highUri = highProfile.ringtoneUri,
            highTitle = highProfile.ringtoneTitle,
            veryHighUri = vhProfile.ringtoneUri,
            veryHighTitle = vhProfile.ringtoneTitle,
            resolveTitle = { uri, storedTitle ->
                soundManager?.resolveDisplayTitle(uri, storedTitle)
                    ?: fallbackAlarmSoundTitle(uri, storedTitle)
            }
        )
    }

    val searchResults = remember(searchQuery, deviceIslandInfo.featureName) {
        searchSettingsEntries(
            query = searchQuery,
            islandFeatureName = deviceIslandInfo.featureName,
            enableSelfUpdate = BuildConfig.ENABLE_SELF_UPDATE
        )
    }

    val attentionBannerTarget = remember(health, isAlarmVolumeMuted) {
        resolveAttentionBannerTarget(health, isAlarmVolumeMuted)
    }

    fun categoryTelemetry(category: SettingsCategory): String = when (category) {
        SettingsCategory.SOUND_AND_TIMING -> {
            val clockTag = if (prefs.use24HourClock) "24h" else "12h"
            "$soundTelemetry · $clockTag · +${prefs.defaultQuickDelayMinutes}m"
        }
        SettingsCategory.ALERTS_AND_HAPTICS -> {
            val customCount = availableProfiles.count { !it.isBuiltIn }
            if (customCount > 0) {
                "${availableProfiles.size} groups · ${vhConfig.dismissalMode.displayName}"
            } else {
                "4 tiers · ${vhConfig.dismissalMode.displayName}"
            }
        }
        SettingsCategory.APPEARANCE_AND_STATUS -> {
            if (!canPostPromotedLiveUpdates) {
                "$backdropShortTag · ${deviceIslandInfo.featureName} setup"
            } else {
                "$backdropShortTag · ${prefs.blurQuality.displayName}"
            }
        }
        SettingsCategory.PERMISSIONS_AND_APP -> {
            val healthText = resolveHealthTelemetrySubtitle(health)
            if (BuildConfig.ENABLE_SELF_UPDATE) {
                when (updateState) {
                    is AppUpdateState.UpdateAvailable -> "v${updateState.release.versionName} available · $healthText"
                    is AppUpdateState.ReadyToInstall -> "Update ready · $healthText"
                    else -> "$healthText · v${BuildConfig.VERSION_NAME}"
                }
            } else {
                healthText
            }
        }
    }

    fun categoryBadge(category: SettingsCategory): Pair<String, Pair<Color, Color>>? = when (category) {
        SettingsCategory.SOUND_AND_TIMING -> if (isAlarmVolumeMuted) {
            "Muted" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
        } else {
            null
        }
        SettingsCategory.ALERTS_AND_HAPTICS -> null
        SettingsCategory.APPEARANCE_AND_STATUS -> if (!canPostPromotedLiveUpdates) {
            "Setup" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
        } else {
            null
        }
        SettingsCategory.PERMISSIONS_AND_APP -> when {
            health.blockingCount > 0 -> "${health.blockingCount} fix" to (semanticColors.statusDangerContainer to semanticColors.statusDanger)
            BuildConfig.ENABLE_SELF_UPDATE && updateState is AppUpdateState.ReadyToInstall ->
                "Install" to (semanticColors.statusSuccessContainer to semanticColors.statusSuccess)
            BuildConfig.ENABLE_SELF_UPDATE && updateState is AppUpdateState.UpdateAvailable ->
                "Update" to (accent.copy(alpha = 0.18f) to adaptedAccent)
            health.warningCount > 0 -> "${health.warningCount}" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
            else -> null
        }
    }

    fun categoryIconTint(category: SettingsCategory): Color = when (category) {
        SettingsCategory.SOUND_AND_TIMING -> if (isAlarmVolumeMuted) semanticColors.statusWarning else adaptedAccent
        SettingsCategory.ALERTS_AND_HAPTICS -> semanticColors.high.accent
        SettingsCategory.APPEARANCE_AND_STATUS -> adaptedAccent
        SettingsCategory.PERMISSIONS_AND_APP -> when {
            isHealthPending -> adaptedAccent
            health.blockingCount > 0 -> semanticColors.statusDanger
            health.warningCount > 0 -> semanticColors.statusWarning
            else -> semanticColors.statusSuccess
        }
    }

    val stopAllPreviews = {
        onStopVibrationPreview()
        soundManager?.stopPreview()
        Unit
    }

    val applyExpandSection: (SettingsExpandSection?) -> Unit = { section ->
        when (section) {
            SettingsExpandSection.AUDIO_ADVANCED -> audioAdvancedExpanded = true
            SettingsExpandSection.VIBRATION_STUDIO -> vibrationStudioExpanded = true
            SettingsExpandSection.ANTI_IGNORE_ADVANCED -> antiIgnoreAdvancedExpanded = true
            SettingsExpandSection.LIVE_CAPSULE -> liveCapsuleExpanded = true
            SettingsExpandSection.PASSING_CHECKS -> passingChecksExpanded = true
            null -> Unit
        }
    }

    val openMobileCategory: (SettingsCategory) -> Unit = { category ->
        stopAllPreviews()
        selectedRailCategory = category
        activeMobileCategory = category
    }

    val selectRailCategory: (SettingsCategory) -> Unit = { category ->
        stopAllPreviews()
        selectedRailCategory = category
        if (activeMobileCategory != null) {
            activeMobileCategory = category
        }
    }

    val openSearchResult: (SettingsSearchEntry, Boolean) -> Unit = { entry, isMobile ->
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        keyboardController?.hide()
        focusManager.clearFocus()
        stopAllPreviews()
        entry.targetTier?.let { selectedProfileId = PriorityProfile.builtInIdFor(it) }
        applyExpandSection(entry.expandSection)
        searchQuery = ""
        selectedRailCategory = entry.category
        if (isMobile) {
            activeMobileCategory = entry.category
        }
    }

    val previewTierWithCleanup: (PriorityTier) -> Unit = { tier ->
        stopAllPreviews()
        onPreviewTierAlert(tier)
    }

    val isSingleColumn = adaptive.isCompactPortrait || adaptive.contentWidthDp < 620

    if (isSingleColumn) {
        BackHandler(enabled = searchQuery.isNotBlank() || activeMobileCategory != null) {
            if (searchQuery.isNotBlank() && activeMobileCategory == null) {
                searchQuery = ""
                keyboardController?.hide()
                focusManager.clearFocus()
            } else {
                stopAllPreviews()
                activeMobileCategory = null
            }
        }

        val slideSpec = calarmFastSpatialSpec<IntOffset>()
        val fadeSpec = calarmFastEffectsSpec<Float>()

        AnimatedContent(
            targetState = activeMobileCategory,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else if (targetState != null) {
                    (slideInHorizontally(slideSpec) { it / 5 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { -it / 10 } + fadeOut(fadeSpec))
                } else {
                    (slideInHorizontally(slideSpec) { -it / 5 } + fadeIn(fadeSpec)) togetherWith
                        (slideOutHorizontally(slideSpec) { it / 8 } + fadeOut(fadeSpec))
                }
            },
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding(),
            label = "settingsHubNavigation"
        ) { detailCategory ->
            if (detailCategory == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 14.dp,
                            bottom = bottomClearance
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "hub_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.headlineLargeEmphasized,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Choose a category or search any option.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        item(key = "hub_search") {
                            SettingsSearchBar(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onClear = {
                                    searchQuery = ""
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                }
                            )
                        }

                        if (searchQuery.isNotBlank()) {
                            if (searchResults.isEmpty()) {
                                item(key = "search_empty") {
                                    SettingsSearchEmptyState(
                                        query = searchQuery,
                                        onClear = { searchQuery = "" }
                                    )
                                }
                            } else {
                                item(key = "search_results_header") {
                                    Text(
                                        text = "${searchResults.size} matching setting${if (searchResults.size == 1) "" else "s"}",
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }
                                item(key = "search_results_list") {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        searchResults.forEachIndexed { idx, entry ->
                                            SettingsSearchResultRow(
                                                entry = entry,
                                                iconTint = categoryIconTint(entry.category),
                                                shape = segmentedRowShape(idx, searchResults.size),
                                                onClick = { openSearchResult(entry, true) }
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            if (attentionBannerTarget != null) {
                                item(key = "hub_attention_banner") {
                                    ReliabilityAttentionBanner(
                                        passedCount = health.overallPassedCount,
                                        totalCount = health.overallApplicableCount,
                                        blockingCount = health.blockingCount,
                                        warningCount = health.warningCount,
                                        isAlarmVolumeMuted = isAlarmVolumeMuted,
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            openMobileCategory(attentionBannerTarget)
                                        }
                                    )
                                }
                            }

                            item(key = "hub_categories") {
                                val categories = SettingsCategory.entries
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    categories.forEachIndexed { idx, category ->
                                        val badge = categoryBadge(category)
                                        SettingsHubRow(
                                            title = category.title,
                                            subtitle = categoryTelemetry(category),
                                            icon = category.icon,
                                            iconTint = categoryIconTint(category),
                                            badgeLabel = badge?.first,
                                            badgeContainerColor = badge?.second?.first,
                                            badgeContentColor = badge?.second?.second,
                                            shape = segmentedRowShape(idx, categories.size),
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                openMobileCategory(category)
                                            }
                                        )
                                    }
                                }
                            }

                            item(key = "hub_about_footer") {
                                Text(
                                    text = "Calarm v${BuildConfig.VERSION_NAME} · Open Source · GNU GPL v3.0",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    SettingsDetailTopBar(
                        title = detailCategory.title,
                        onBack = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            stopAllPreviews()
                            activeMobileCategory = null
                        },
                        trailingAction = when (detailCategory) {
                            SettingsCategory.PERMISSIONS_AND_APP -> {
                                {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRefreshHealth()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh permission diagnostics",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            else -> null
                        }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = bottomClearance
                            ),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            settingsDetailItems(
                                category = detailCategory,
                                state = state,
                                deviceIslandInfo = deviceIslandInfo,
                                canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
                                availableProfiles = availableProfiles,
                                selectedProfile = selectedProfile,
                                applyEditsToExistingLinked = applyEditsToExistingLinked,
                                onSelectProfile = { selectedProfileId = it.id },
                                onChangeApplyEditsToExisting = { applyEditsToExistingLinked = it },
                                onRequestCreateGroup = {
                                    createGroupBaseTier = selectedProfile.baseTier
                                    showCreateGroupDialog = true
                                },
                                onDuplicateGroup = { profile ->
                                    onDuplicatePriorityProfile(profile.id) { created ->
                                        selectedProfileId = created.id
                                    }
                                },
                                onRequestEditGroupMeta = { editingGroupMeta = it },
                                onRequestDeleteGroup = { deletingGroup = it },
                                onMoveCustomGroup = { profile, delta ->
                                    val builtIns = availableProfiles.filter { it.isBuiltIn }
                                    val customs = availableProfiles.filterNot { it.isBuiltIn }.toMutableList()
                                    val idx = customs.indexOfFirst { it.id == profile.id }
                                    val nextIdx = idx + delta
                                    if (idx >= 0 && nextIdx in customs.indices) {
                                        val moved = customs.removeAt(idx)
                                        customs.add(nextIdx, moved)
                                        onReorderPriorityProfiles((builtIns + customs).map { it.id })
                                    }
                                },
                                onRequestResetBuiltIn = { confirmingResetTier = it },
                                onRequestResetAllBuiltIns = { confirmingResetAllBuiltIns = true },
                                audioAdvancedExpanded = audioAdvancedExpanded,
                                onToggleAudioAdvanced = { audioAdvancedExpanded = !audioAdvancedExpanded },
                                vibrationStudioExpanded = vibrationStudioExpanded,
                                onToggleVibrationStudio = { vibrationStudioExpanded = !vibrationStudioExpanded },
                                antiIgnoreAdvancedExpanded = antiIgnoreAdvancedExpanded,
                                onToggleAntiIgnoreAdvanced = { antiIgnoreAdvancedExpanded = !antiIgnoreAdvancedExpanded },
                                liveCapsuleExpanded = liveCapsuleExpanded,
                                onToggleLiveCapsule = { liveCapsuleExpanded = !liveCapsuleExpanded },
                                passingChecksExpanded = passingChecksExpanded,
                                onTogglePassingChecks = { passingChecksExpanded = !passingChecksExpanded },
                                onFixCheck = onFixCheck,
                                onRefreshHealth = onRefreshHealth,
                                onUpdateTierDefault = onUpdateTierDefault,
                                onUpdatePriorityProfile = onUpdatePriorityProfile,
                                onPreviewTierAlert = previewTierWithCleanup,
                                onPreviewVibration = onPreviewVibration,
                                onRecorderTap = onRecorderTap,
                                onStopVibrationPreview = onStopVibrationPreview,
                                onSetLiveIslandWindow = onSetLiveIslandWindow,
                                onTestLiveIsland = onTestLiveIsland,
                                onOpenLiveIslandSettings = onOpenLiveIslandSettings,
                                onSetBackgroundStyle = onSetBackgroundStyle,
                                onSetGradientPreset = onSetGradientPreset,
                                onSetThemePolarity = onSetThemePolarity,
                                onPickWallpaper = onPickWallpaper,
                                onClearWallpaper = onClearWallpaper,
                                onSetWallpaperDimAlpha = onSetWallpaperDimAlpha,
                                onSetWallpaperUseLightText = onSetWallpaperUseLightText,
                                onSetBlurQuality = onSetBlurQuality,
                                onSet24HourClock = onSet24HourClock,
                                onSetDefaultDelay = onSetDefaultDelay,
                                updateState = updateState,
                                onSetAutoCheckUpdates = onSetAutoCheckUpdates,
                                onCheckForUpdates = onCheckForUpdates,
                                onDownloadUpdate = onDownloadUpdate,
                                onRetryUpdateDownload = onRetryUpdateDownload,
                                onInstallUpdate = onInstallUpdate,
                                onOpenUpdateDetails = onOpenUpdateDetails,
                                onOpenReleasesPage = onOpenReleasesPage,
                                onOpenSystemSoundSettings = onOpenSystemSoundSettings,
                                onShowMessage = onShowMessage
                            )
                        }
                    }
                }
            }
        }
    } else {
        BackHandler(enabled = searchQuery.isNotBlank()) {
            searchQuery = ""
            keyboardController?.hide()
            focusManager.clearFocus()
        }

        val railWidth = when {
            adaptive.isCompactLandscape -> 230.dp
            adaptive.contentWidthDp < 780 -> 252.dp
            else -> 300.dp
        }
        val paneFadeSpec = calarmFastEffectsSpec<Float>()

        Row(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .width(railWidth)
                    .fillMaxHeight()
                    .padding(bottom = (bottomClearance - 12.dp).coerceAtLeast(0.dp)),
                shape = RoundedCornerShape(28.dp),
                role = GlassSurfaceRole.CARD
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "settings_rail_header") {
                        Text(
                            text = "Settings",
                            style = if (adaptive.isCompactLandscape) {
                                MaterialTheme.typography.titleLargeEmphasized
                            } else {
                                MaterialTheme.typography.headlineSmallEmphasized
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    item(key = "settings_rail_search") {
                        SettingsSearchBar(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onClear = {
                                searchQuery = ""
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            },
                            compact = true
                        )
                    }

                    if (searchQuery.isNotBlank()) {
                        if (searchResults.isEmpty()) {
                            item(key = "rail_search_empty") {
                                Text(
                                    text = "No matching settings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)
                                )
                            }
                        } else {
                            items(searchResults, key = { "rail_res_${it.id}" }) { entry ->
                                val iconTint = categoryIconTint(entry.category)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                        .clickable { openSearchResult(entry, false) }
                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(iconTint.copy(alpha = if (isLight) 0.13f else 0.19f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = entry.category.icon,
                                            contentDescription = null,
                                            tint = iconTint,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.labelLargeEmphasized,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.category.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(SettingsCategory.entries, key = { it.name }) { category ->
                            val railColorSpec = calarmFastEffectsSpec<Color>()
                            val isSelected = category == selectedRailCategory
                            val telemetry = categoryTelemetry(category)
                            val badge = categoryBadge(category)
                            val iconColor = categoryIconTint(category)
                            val itemBg by animateColorAsState(
                                targetValue = if (isSelected) {
                                    accent.copy(alpha = if (isLight) 0.14f else 0.22f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = railColorSpec,
                                label = "settingsRailBg"
                            )
                            val badgeBg by animateColorAsState(
                                targetValue = if (isSelected) accent else iconColor.copy(alpha = if (isLight) 0.12f else 0.18f),
                                animationSpec = railColorSpec,
                                label = "settingsRailIconBg"
                            )
                            val badgeTint by animateColorAsState(
                                targetValue = if (isSelected) onAccent else iconColor,
                                animationSpec = railColorSpec,
                                label = "settingsRailIconTint"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(itemBg)
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    }
                                    .clickable {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectRailCategory(category)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(badgeBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = category.icon,
                                        contentDescription = null,
                                        tint = badgeTint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (adaptive.isCompactLandscape) category.shortLabel else category.title,
                                        style = if (isSelected) {
                                            MaterialTheme.typography.titleSmallEmphasized
                                        } else {
                                            MaterialTheme.typography.titleSmall
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = telemetry,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = badge?.second?.second ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (badge != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(badge.second.second)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.TopCenter
            ) {
                val paneSlideSpec = calarmFastSpatialSpec<IntOffset>()
                AnimatedContent(
                    targetState = selectedRailCategory,
                    transitionSpec = {
                        if (reducedMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val downward = targetState.ordinal >= initialState.ordinal
                            (slideInVertically(paneSlideSpec) { height ->
                                val delta = (height / 24).coerceIn(14, 28)
                                if (downward) delta else -delta
                            } + fadeIn(paneFadeSpec)) togetherWith (slideOutVertically(paneSlideSpec) { height ->
                                val delta = (height / 24).coerceIn(14, 28)
                                if (downward) -delta else delta
                            } + fadeOut(paneFadeSpec))
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    label = "settingsDetailPane"
                ) { activeCategory ->
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomClearance),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item(key = "pane_title_${activeCategory.name}") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = activeCategory.title,
                                        style = MaterialTheme.typography.headlineSmallEmphasized,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = activeCategory.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (activeCategory == SettingsCategory.PERMISSIONS_AND_APP) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRefreshHealth()
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = "Refresh permission diagnostics",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        settingsDetailItems(
                            category = activeCategory,
                            state = state,
                            deviceIslandInfo = deviceIslandInfo,
                            canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
                            availableProfiles = availableProfiles,
                            selectedProfile = selectedProfile,
                            applyEditsToExistingLinked = applyEditsToExistingLinked,
                            onSelectProfile = { selectedProfileId = it.id },
                            onChangeApplyEditsToExisting = { applyEditsToExistingLinked = it },
                            onRequestCreateGroup = {
                                createGroupBaseTier = selectedProfile.baseTier
                                showCreateGroupDialog = true
                            },
                            onDuplicateGroup = { profile ->
                                onDuplicatePriorityProfile(profile.id) { created ->
                                    selectedProfileId = created.id
                                }
                            },
                            onRequestEditGroupMeta = { editingGroupMeta = it },
                            onRequestDeleteGroup = { deletingGroup = it },
                            onMoveCustomGroup = { profile, delta ->
                                val builtIns = availableProfiles.filter { it.isBuiltIn }
                                val customs = availableProfiles.filterNot { it.isBuiltIn }.toMutableList()
                                val idx = customs.indexOfFirst { it.id == profile.id }
                                val nextIdx = idx + delta
                                if (idx >= 0 && nextIdx in customs.indices) {
                                    val moved = customs.removeAt(idx)
                                    customs.add(nextIdx, moved)
                                    onReorderPriorityProfiles((builtIns + customs).map { it.id })
                                }
                            },
                            onRequestResetBuiltIn = { confirmingResetTier = it },
                            onRequestResetAllBuiltIns = { confirmingResetAllBuiltIns = true },
                            audioAdvancedExpanded = audioAdvancedExpanded,
                            onToggleAudioAdvanced = { audioAdvancedExpanded = !audioAdvancedExpanded },
                            vibrationStudioExpanded = vibrationStudioExpanded,
                            onToggleVibrationStudio = { vibrationStudioExpanded = !vibrationStudioExpanded },
                            antiIgnoreAdvancedExpanded = antiIgnoreAdvancedExpanded,
                            onToggleAntiIgnoreAdvanced = { antiIgnoreAdvancedExpanded = !antiIgnoreAdvancedExpanded },
                            liveCapsuleExpanded = liveCapsuleExpanded,
                            onToggleLiveCapsule = { liveCapsuleExpanded = !liveCapsuleExpanded },
                            passingChecksExpanded = passingChecksExpanded,
                            onTogglePassingChecks = { passingChecksExpanded = !passingChecksExpanded },
                            onFixCheck = onFixCheck,
                            onRefreshHealth = onRefreshHealth,
                            onUpdateTierDefault = onUpdateTierDefault,
                            onUpdatePriorityProfile = onUpdatePriorityProfile,
                            onPreviewTierAlert = previewTierWithCleanup,
                            onPreviewVibration = onPreviewVibration,
                            onRecorderTap = onRecorderTap,
                            onStopVibrationPreview = onStopVibrationPreview,
                            onSetLiveIslandWindow = onSetLiveIslandWindow,
                            onTestLiveIsland = onTestLiveIsland,
                            onOpenLiveIslandSettings = onOpenLiveIslandSettings,
                            onSetBackgroundStyle = onSetBackgroundStyle,
                            onSetGradientPreset = onSetGradientPreset,
                            onSetThemePolarity = onSetThemePolarity,
                            onPickWallpaper = onPickWallpaper,
                            onClearWallpaper = onClearWallpaper,
                            onSetWallpaperDimAlpha = onSetWallpaperDimAlpha,
                            onSetWallpaperUseLightText = onSetWallpaperUseLightText,
                            onSetBlurQuality = onSetBlurQuality,
                            onSet24HourClock = onSet24HourClock,
                            onSetDefaultDelay = onSetDefaultDelay,
                            updateState = updateState,
                            onSetAutoCheckUpdates = onSetAutoCheckUpdates,
                            onCheckForUpdates = onCheckForUpdates,
                            onDownloadUpdate = onDownloadUpdate,
                            onRetryUpdateDownload = onRetryUpdateDownload,
                            onInstallUpdate = onInstallUpdate,
                            onOpenUpdateDetails = onOpenUpdateDetails,
                            onOpenReleasesPage = onOpenReleasesPage,
                            onOpenSystemSoundSettings = onOpenSystemSoundSettings,
                            onShowMessage = onShowMessage
                        )
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        CreatePriorityGroupDialog(
            initialBaseTier = createGroupBaseTier,
            existingProfiles = availableProfiles,
            onDismiss = { showCreateGroupDialog = false },
            onConfirm = { name, baseTier, accentArgb ->
                showCreateGroupDialog = false
                onCreatePriorityProfile(name, baseTier, accentArgb) { created ->
                    selectedProfileId = created.id
                }
            }
        )
    }

    editingGroupMeta?.let { target ->
        SaveAsPriorityGroupDialog(
            baseTier = target.baseTier,
            existingProfiles = availableProfiles.filterNot { it.id == target.id },
            initialName = target.name,
            initialAccentArgb = target.accentColorArgb,
            titleText = "Edit Priority Group",
            confirmLabel = "Save",
            onDismiss = { editingGroupMeta = null },
            onConfirm = { updatedName, updatedAccent ->
                editingGroupMeta = null
                if (updatedName != target.name) {
                    onRenamePriorityProfile(target.id, updatedName)
                }
                if (updatedAccent != target.accentColorArgb) {
                    onUpdatePriorityProfile(
                        target.copy(name = updatedName, accentColorArgb = updatedAccent),
                        applyEditsToExistingLinked,
                        false
                    )
                }
            }
        )
    }

    deletingGroup?.let { target ->
        val linkedCount = state.linkedItemCountsByProfileId[target.id] ?: 0
        val reassignOptions = availableProfiles.filterNot { it.id == target.id }
        DeletePriorityGroupDialog(
            profile = target,
            linkedCount = linkedCount,
            reassignOptions = reassignOptions,
            onDismiss = { deletingGroup = null },
            onConfirmDelete = { mode ->
                deletingGroup = null
                onDeletePriorityProfile(target.id, mode)
                selectedProfileId = PriorityProfile.builtInIdFor(target.baseTier)
            }
        )
    }

    confirmingResetTier?.let { tierToReset ->
        AlertDialog(
            onDismissRequest = { confirmingResetTier = null },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Reset ${tierToReset.displayName} defaults?") },
            text = { Text("Restores ${tierToReset.displayName} pre-reminders, snooze, vibration, and alert settings to Calarm defaults.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingResetTier = null
                        onResetBuiltInProfile(tierToReset)
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmingResetTier = null },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (confirmingResetAllBuiltIns) {
        AlertDialog(
            onDismissRequest = { confirmingResetAllBuiltIns = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Reset all built-in presets?") },
            text = { Text("Resets Low, Medium, High, and Very High back to factory defaults. Custom priority groups are kept.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmingResetAllBuiltIns = false
                        onResetAllBuiltInProfiles()
                    },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmingResetAllBuiltIns = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    compact: Boolean = false
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (isLight) 0.90f else 0.84f
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (compact) 44.dp else 50.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(surfaceColor)
            .border(0.75.dp, semanticColors.hairlineBorder, RoundedCornerShape(24.dp))
            .padding(start = if (compact) 12.dp else 14.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(if (compact) 18.dp else 20.dp)
        )

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (query.isEmpty()) {
                Text(
                    text = if (compact) "Search settings…" else "Search sound, snooze, theme, DND…",
                    style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = (if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium)
                    .copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboardController?.hide() }),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (query.isNotEmpty()) {
            IconButton(
                onClick = onClear,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SettingsSearchResultRow(
    entry: SettingsSearchEntry,
    iconTint: Color,
    shape: Shape,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val semanticColors = LocalCalarmColors.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (isLight) 0.88f else 0.84f
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(surfaceColor)
            .border(0.75.dp, semanticColors.hairlineBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = if (isLight) 0.13f else 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = entry.category.icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${entry.category.title} · ${entry.subtitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSearchEmptyState(
    query: String,
    onClear: () -> Unit
) {
    SettingsSectionSurface {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = "No settings found for \"${query.trim()}\"",
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Try searching for sound, volume, snooze, vibration, math, DND, theme, or permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            TextButton(onClick = onClear) {
                Text("Clear search", style = MaterialTheme.typography.labelLargeEmphasized)
            }
        }
    }
}

@Composable
private fun ExpandableSettingsSection(
    title: String,
    summary: String,
    icon: ImageVector,
    iconTint: Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentRimColor: Color? = null,
    badgeLabel: String? = null,
    badgeContainerColor: Color? = null,
    badgeContentColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val isLight = LocalIsLightTheme.current
    val haptics = LocalHapticFeedback.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = calarmFastSpatialSpec(),
        label = "expandableChevron"
    )

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        role = GlassSurfaceRole.CARD,
        borderAlpha = 0.20f,
        accentRimColor = accentRimColor
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clickable {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggle()
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconTint.copy(alpha = if (isLight) 0.13f else 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (badgeLabel != null && badgeContainerColor != null && badgeContentColor != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(badgeContainerColor)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = badgeContentColor
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = chevronRotation }
                )
            }

            AnimatedVisibility(
                visible = expanded,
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
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun ReliabilityAttentionBanner(
    passedCount: Int,
    totalCount: Int,
    blockingCount: Int,
    warningCount: Int,
    isAlarmVolumeMuted: Boolean,
    onClick: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val isBlocking = blockingCount > 0
    val bg = if (isBlocking) semanticColors.statusDangerContainer else semanticColors.statusWarningContainer
    val fg = if (isBlocking) semanticColors.statusDanger else semanticColors.statusWarning
    val icon = if (isBlocking) Icons.Rounded.ErrorOutline else Icons.Rounded.WarningAmber
    val headline = when {
        isBlocking -> "$blockingCount required permission${if (blockingCount == 1) "" else "s"} missing"
        isAlarmVolumeMuted && warningCount <= 1 -> "Alarm volume is muted"
        isAlarmVolumeMuted -> "Alarm muted · $warningCount check${if (warningCount == 1) "" else "s"} to review"
        else -> "$warningCount reliability improvement${if (warningCount == 1) "" else "s"}"
    }
    val detail = when {
        isBlocking -> "$passedCount of $totalCount checks ready · Tap to fix"
        isAlarmVolumeMuted && warningCount <= 1 -> "Tap to adjust system alarm volume"
        else -> "$passedCount of $totalCount checks ready · Review"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(bg.copy(alpha = 0.85f))
            .border(1.dp, fg.copy(alpha = 0.30f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(fg.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = headline,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    badgeLabel: String?,
    badgeContainerColor: Color?,
    badgeContentColor: Color?,
    shape: Shape,
    onClick: () -> Unit
) {
    val isLight = LocalIsLightTheme.current
    val semanticColors = LocalCalarmColors.current
    val surfaceColor = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (isLight) 0.88f else 0.84f
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(shape)
            .background(surfaceColor)
            .border(0.75.dp, semanticColors.hairlineBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(iconTint.copy(alpha = if (isLight) 0.13f else 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (badgeLabel != null && badgeContainerColor != null && badgeContentColor != null) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(badgeContainerColor)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = badgeContentColor
                )
            }
        }

        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsDetailTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to Settings",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        trailingAction?.invoke()
    }
}

@Composable
private fun SettingsSectionSurface(
    modifier: Modifier = Modifier,
    accentRimColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    LiquidGlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        role = GlassSurfaceRole.CARD,
        borderAlpha = 0.20f,
        accentRimColor = accentRimColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

private fun LazyListScope.settingsDetailItems(
    category: SettingsCategory,
    state: CalarmUiState,
    deviceIslandInfo: DeviceIslandInfo,
    canPostPromotedLiveUpdates: Boolean,
    availableProfiles: List<PriorityProfile>,
    selectedProfile: PriorityProfile,
    applyEditsToExistingLinked: Boolean,
    onSelectProfile: (PriorityProfile) -> Unit,
    onChangeApplyEditsToExisting: (Boolean) -> Unit,
    onRequestCreateGroup: () -> Unit,
    onDuplicateGroup: (PriorityProfile) -> Unit,
    onRequestEditGroupMeta: (PriorityProfile) -> Unit,
    onRequestDeleteGroup: (PriorityProfile) -> Unit,
    onMoveCustomGroup: (PriorityProfile, Int) -> Unit,
    onRequestResetBuiltIn: (PriorityTier) -> Unit,
    onRequestResetAllBuiltIns: () -> Unit,
    audioAdvancedExpanded: Boolean,
    onToggleAudioAdvanced: () -> Unit,
    vibrationStudioExpanded: Boolean,
    onToggleVibrationStudio: () -> Unit,
    antiIgnoreAdvancedExpanded: Boolean,
    onToggleAntiIgnoreAdvanced: () -> Unit,
    liveCapsuleExpanded: Boolean,
    onToggleLiveCapsule: () -> Unit,
    passingChecksExpanded: Boolean,
    onTogglePassingChecks: () -> Unit,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onRefreshHealth: () -> Unit,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onUpdatePriorityProfile: (PriorityProfile, Boolean, Boolean) -> Unit,
    onPreviewTierAlert: (PriorityTier) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopVibrationPreview: () -> Unit,
    onSetLiveIslandWindow: (LiveIslandWindow) -> Unit,
    onTestLiveIsland: () -> Unit,
    onOpenLiveIslandSettings: () -> Unit,
    onSetBackgroundStyle: (BackgroundStyle) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetThemePolarity: (ThemePolarity) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperUseLightText: (Boolean) -> Unit,
    onSetBlurQuality: (BlurQuality) -> Unit,
    onSet24HourClock: (Boolean) -> Unit,
    onSetDefaultDelay: (Int) -> Unit,
    updateState: AppUpdateState,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onRetryUpdateDownload: (() -> Unit)?,
    onInstallUpdate: (String) -> Unit,
    onOpenUpdateDetails: () -> Unit,
    onOpenReleasesPage: () -> Unit,
    onOpenSystemSoundSettings: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    when (category) {
        SettingsCategory.SOUND_AND_TIMING -> soundAndTimingDetailItems(
            state = state,
            audioAdvancedExpanded = audioAdvancedExpanded,
            onToggleAudioAdvanced = onToggleAudioAdvanced,
            onUpdateTierDefault = onUpdateTierDefault,
            onOpenSystemSoundSettings = onOpenSystemSoundSettings,
            onRefreshHealth = onRefreshHealth,
            onShowMessage = onShowMessage,
            onSet24HourClock = onSet24HourClock,
            onSetDefaultDelay = onSetDefaultDelay
        )

        SettingsCategory.ALERTS_AND_HAPTICS -> alertsAndHapticsDetailItems(
            state = state,
            availableProfiles = availableProfiles,
            selectedProfile = selectedProfile,
            applyEditsToExistingLinked = applyEditsToExistingLinked,
            onSelectProfile = onSelectProfile,
            onChangeApplyEditsToExisting = onChangeApplyEditsToExisting,
            onRequestCreateGroup = onRequestCreateGroup,
            onDuplicateGroup = onDuplicateGroup,
            onRequestEditGroupMeta = onRequestEditGroupMeta,
            onRequestDeleteGroup = onRequestDeleteGroup,
            onMoveCustomGroup = onMoveCustomGroup,
            onRequestResetBuiltIn = onRequestResetBuiltIn,
            onRequestResetAllBuiltIns = onRequestResetAllBuiltIns,
            vibrationStudioExpanded = vibrationStudioExpanded,
            onToggleVibrationStudio = onToggleVibrationStudio,
            antiIgnoreAdvancedExpanded = antiIgnoreAdvancedExpanded,
            onToggleAntiIgnoreAdvanced = onToggleAntiIgnoreAdvanced,
            onUpdatePriorityProfile = onUpdatePriorityProfile,
            onPreviewTierAlert = onPreviewTierAlert,
            onPreviewVibration = onPreviewVibration,
            onRecorderTap = onRecorderTap,
            onStopVibrationPreview = onStopVibrationPreview,
            onShowMessage = onShowMessage,
            onRefreshHealth = onRefreshHealth
        )

        SettingsCategory.APPEARANCE_AND_STATUS -> appearanceAndStatusDetailItems(
            state = state,
            deviceIslandInfo = deviceIslandInfo,
            canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
            liveCapsuleExpanded = liveCapsuleExpanded,
            onToggleLiveCapsule = onToggleLiveCapsule,
            onSetBackgroundStyle = onSetBackgroundStyle,
            onSetGradientPreset = onSetGradientPreset,
            onSetThemePolarity = onSetThemePolarity,
            onPickWallpaper = onPickWallpaper,
            onClearWallpaper = onClearWallpaper,
            onSetWallpaperDimAlpha = onSetWallpaperDimAlpha,
            onSetWallpaperUseLightText = onSetWallpaperUseLightText,
            onSetBlurQuality = onSetBlurQuality,
            onSetLiveIslandWindow = onSetLiveIslandWindow,
            onTestLiveIsland = onTestLiveIsland,
            onOpenLiveIslandSettings = onOpenLiveIslandSettings
        )

        SettingsCategory.PERMISSIONS_AND_APP -> permissionsAndAppDetailItems(
            state = state,
            passingChecksExpanded = passingChecksExpanded,
            onTogglePassingChecks = onTogglePassingChecks,
            onFixCheck = onFixCheck,
            onRefreshHealth = onRefreshHealth,
            updateState = updateState,
            onSetAutoCheckUpdates = onSetAutoCheckUpdates,
            onCheckForUpdates = onCheckForUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onRetryUpdateDownload = onRetryUpdateDownload,
            onInstallUpdate = onInstallUpdate,
            onOpenUpdateDetails = onOpenUpdateDetails,
            onOpenReleasesPage = onOpenReleasesPage
        )
    }
}

private fun LazyListScope.soundAndTimingDetailItems(
    state: CalarmUiState,
    audioAdvancedExpanded: Boolean,
    onToggleAudioAdvanced: () -> Unit,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onOpenSystemSoundSettings: () -> Unit,
    onRefreshHealth: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSet24HourClock: (Boolean) -> Unit,
    onSetDefaultDelay: (Int) -> Unit
) {
    item(key = "sound_tier_tones") {
        val semanticColors = LocalCalarmColors.current
        val highProfile = state.prioritySettings.high
        val vhProfile = state.prioritySettings.veryHigh

        SettingsSectionSurface {
            Text(
                text = "Default alarm tones",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Pick default tones for audible alarms. You can also set a custom sound per alarm inside any template.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            AlarmSoundSelectorRow(
                title = "High priority sound",
                selectedUri = highProfile.ringtoneUri,
                selectedTitle = highProfile.ringtoneTitle,
                accentColor = semanticColors.high.accent,
                onAccentColor = semanticColors.high.onAccent,
                onSelectSound = { uri, title ->
                    onUpdateTierDefault(highProfile.copy(ringtoneUri = uri, ringtoneTitle = title))
                },
                onError = onShowMessage,
                onVolumeChanged = onRefreshHealth
            )

            AlarmSoundSelectorRow(
                title = "Very High priority sound",
                selectedUri = vhProfile.ringtoneUri,
                selectedTitle = vhProfile.ringtoneTitle,
                accentColor = semanticColors.veryHigh.accent,
                onAccentColor = semanticColors.veryHigh.onAccent,
                onSelectSound = { uri, title ->
                    onUpdateTierDefault(vhProfile.copy(ringtoneUri = uri, ringtoneTitle = title))
                },
                onError = onShowMessage,
                onVolumeChanged = onRefreshHealth
            )
        }
    }

    item(key = "sound_alarm_volume") {
        val accent = MaterialTheme.colorScheme.primary
        AlarmVolumeControlPanel(
            accentColor = accent,
            onOpenSystemSoundSettings = onOpenSystemSoundSettings,
            onVolumeChanged = onRefreshHealth
        )
    }

    item(key = "clock_defaults") {
        val prefs = state.preferences
        val isLight = LocalIsLightTheme.current
        val accent = MaterialTheme.colorScheme.primary
        val adaptedAccent = accent.adaptForTextOnSurface(isLight)
        val onAccent = accent.accessibleInkColor()

        SettingsSectionSurface {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = adaptedAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Clock & Quick Delay", style = MaterialTheme.typography.titleMediumEmphasized)
            }

            SettingsSwitchRow(
                title = "24-hour clock",
                subtitle = "Format all alarm times, timelines, and ringing dials in 24-hour time",
                checked = prefs.use24HourClock,
                accent = accent,
                onAccent = onAccent,
                onCheckedChange = onSet24HourClock
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Default quick delay", style = MaterialTheme.typography.labelLargeEmphasized)
                ExpressiveConnectedButtonGroup(
                    options = listOf(5, 10, 15, 30),
                    selectedOption = prefs.defaultQuickDelayMinutes,
                    onSelect = onSetDefaultDelay,
                    accentColor = accent,
                    onAccentColor = onAccent
                ) { mins, isSelected ->
                    Text(
                        text = "+${mins}m",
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

    item(key = "sound_audio_advanced") {
        val highProfile = state.prioritySettings.high
        val highColors = LocalCalarmColors.current.high
        val summary = if (highProfile.crescendoEnabled) {
            "20s gradual fade-in enabled for High alarms"
        } else {
            "Starts immediately at full alarm volume"
        }

        ExpandableSettingsSection(
            title = "Audio Fade-In",
            summary = summary,
            icon = Icons.Rounded.GraphicEq,
            iconTint = highColors.accent,
            expanded = audioAdvancedExpanded,
            onToggle = onToggleAudioAdvanced
        ) {
            SettingsSwitchRow(
                title = "Gradual volume crescendo",
                subtitle = "Smoothly ramps High alarm volume over 20 seconds instead of startling immediately",
                checked = highProfile.crescendoEnabled,
                accent = highColors.accent,
                onAccent = highColors.onAccent,
                onCheckedChange = { enabled ->
                    onUpdateTierDefault(highProfile.copy(crescendoEnabled = enabled))
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.alertsAndHapticsDetailItems(
    state: CalarmUiState,
    availableProfiles: List<PriorityProfile>,
    selectedProfile: PriorityProfile,
    applyEditsToExistingLinked: Boolean,
    onSelectProfile: (PriorityProfile) -> Unit,
    onChangeApplyEditsToExisting: (Boolean) -> Unit,
    onRequestCreateGroup: () -> Unit,
    onDuplicateGroup: (PriorityProfile) -> Unit,
    onRequestEditGroupMeta: (PriorityProfile) -> Unit,
    onRequestDeleteGroup: (PriorityProfile) -> Unit,
    onMoveCustomGroup: (PriorityProfile, Int) -> Unit,
    onRequestResetBuiltIn: (PriorityTier) -> Unit,
    onRequestResetAllBuiltIns: () -> Unit,
    vibrationStudioExpanded: Boolean,
    onToggleVibrationStudio: () -> Unit,
    antiIgnoreAdvancedExpanded: Boolean,
    onToggleAntiIgnoreAdvanced: () -> Unit,
    onUpdatePriorityProfile: (PriorityProfile, Boolean, Boolean) -> Unit,
    onPreviewTierAlert: (PriorityTier) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopVibrationPreview: () -> Unit,
    onShowMessage: (String) -> Unit,
    onRefreshHealth: () -> Unit
) {
    val selectedTier = selectedProfile.baseTier
    val selectedConfig = selectedProfile.config
    val vhConfig = selectedConfig.veryHighConfig
    val linkedCount = state.linkedItemCountsByProfileId[selectedProfile.id] ?: 0
    val customProfiles = availableProfiles.filterNot { it.isBuiltIn }
    val customIndex = customProfiles.indexOfFirst { it.id == selectedProfile.id }

    fun saveConfig(updatedConfig: TierDefaultProfile, silent: Boolean = false) {
        onUpdatePriorityProfile(
            selectedProfile.copy(config = updatedConfig),
            applyEditsToExistingLinked,
            silent
        )
    }

    item(key = "priority_group_manager") {
        val semanticColors = LocalCalarmColors.current
        val activeColors = semanticColors.forProfile(selectedProfile)
        SettingsSectionSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Priority Groups",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${availableProfiles.size} groups · 4 built-in, ${customProfiles.size} custom",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FilledTonalButton(
                    onClick = onRequestCreateGroup,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("New Group", style = MaterialTheme.typography.labelLargeEmphasized)
                }
            }

            PriorityProfileSelector(
                profiles = availableProfiles,
                selectedProfileId = selectedProfile.id,
                selectedTier = selectedTier,
                veryHighDismissalMode = vhConfig.dismissalMode,
                onSelectProfile = { profile ->
                    onStopVibrationPreview()
                    onSelectProfile(profile)
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.045f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (selectedProfile.isBuiltIn) {
                            "${selectedProfile.name} · Built-in tier"
                        } else {
                            "${selectedProfile.name} · Custom (${selectedTier.displayName})"
                        },
                        style = MaterialTheme.typography.labelLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (linkedCount == 0) {
                            "Not linked to any schedules yet"
                        } else {
                            "Used by $linkedCount schedule${if (linkedCount == 1) "" else "s"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = activeColors.accent
                    )
                }
            }

            if (linkedCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Apply edits to",
                        style = MaterialTheme.typography.labelMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExpressiveConnectedButtonGroup(
                        options = listOf(true, false),
                        selectedOption = applyEditsToExistingLinked,
                        onSelect = onChangeApplyEditsToExisting,
                        accentColor = activeColors.accent,
                        onAccentColor = activeColors.onAccent,
                        minHeight = 48.dp,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                    ) { applyAll, isSelected ->
                        Text(
                            text = if (applyAll) "All $linkedCount linked" else "New schedules only",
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

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onDuplicateGroup(selectedProfile) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Duplicate", style = MaterialTheme.typography.labelMediumEmphasized)
                }

                if (!selectedProfile.isBuiltIn) {
                    OutlinedButton(
                        onClick = { onRequestEditGroupMeta(selectedProfile) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Rename / Color", style = MaterialTheme.typography.labelMediumEmphasized)
                    }

                    if (customProfiles.size > 1) {
                        IconButton(
                            onClick = { onMoveCustomGroup(selectedProfile, -1) },
                            enabled = customIndex > 0,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = "Move ${selectedProfile.name} earlier"
                            )
                        }
                        IconButton(
                            onClick = { onMoveCustomGroup(selectedProfile, 1) },
                            enabled = customIndex in 0 until customProfiles.lastIndex,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = "Move ${selectedProfile.name} later"
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { onRequestDeleteGroup(selectedProfile) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = semanticColors.statusDanger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Delete",
                            style = MaterialTheme.typography.labelMediumEmphasized,
                            color = semanticColors.statusDanger
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = { onRequestResetBuiltIn(selectedTier) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Reset to default", style = MaterialTheme.typography.labelMediumEmphasized)
                    }
                }

                TextButton(
                    onClick = onRequestResetAllBuiltIns,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Reset all built-in",
                        style = MaterialTheme.typography.labelMediumEmphasized
                    )
                }
            }
        }
    }

    if (selectedTier == PriorityTier.VERY_HIGH) {
        item(key = "priority_vh_gate_${selectedProfile.id}") {
            val tierColors = LocalCalarmColors.current.forProfile(selectedProfile)
            SettingsSectionSurface(
                accentRimColor = tierColors.accent.copy(alpha = 0.55f)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Dismissal Gate",
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Require deliberate confirmation to stop ${selectedProfile.name} alerts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val modeRows = remember { VeryHighDismissalMode.entries.chunked(2) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    modeRows.forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowModes.forEach { mode ->
                                DismissalModeTile(
                                    mode = mode,
                                    selected = vhConfig.dismissalMode == mode,
                                    patternNodeCount = vhConfig.patternNodeCount,
                                    tierColors = tierColors,
                                    onClick = {
                                        saveConfig(
                                            selectedConfig.copy(
                                                veryHighConfig = vhConfig.copy(dismissalMode = mode)
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowModes.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                when (vhConfig.dismissalMode) {
                    VeryHighDismissalMode.PRESS_AND_HOLD -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Hold duration", style = MaterialTheme.typography.labelLargeEmphasized)
                            ExpressiveConnectedButtonGroup(
                                options = listOf(2, 3, 5),
                                selectedOption = vhConfig.holdDurationSeconds,
                                onSelect = { secs ->
                                    saveConfig(
                                        selectedConfig.copy(
                                            veryHighConfig = vhConfig.copy(holdDurationSeconds = secs)
                                        )
                                    )
                                },
                                accentColor = tierColors.accent,
                                onAccentColor = tierColors.onAccent,
                                minHeight = 48.dp
                            ) { secs, isSelected ->
                                Text(
                                    text = "${secs}s",
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    }
                                )
                            }
                        }
                    }

                    VeryHighDismissalMode.MATH_CHALLENGE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Math problems to solve", style = MaterialTheme.typography.labelLargeEmphasized)
                            ExpressiveConnectedButtonGroup(
                                options = listOf(1, 2, 3),
                                selectedOption = vhConfig.mathProblemCount,
                                onSelect = { count ->
                                    saveConfig(
                                        selectedConfig.copy(
                                            veryHighConfig = vhConfig.copy(mathProblemCount = count)
                                        )
                                    )
                                },
                                accentColor = tierColors.accent,
                                onAccentColor = tierColors.onAccent,
                                minHeight = 48.dp
                            ) { count, isSelected ->
                                Text(
                                    text = "$count",
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    }
                                )
                            }
                        }
                    }

                    VeryHighDismissalMode.PATTERN_CHECK -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Pattern nodes to trace", style = MaterialTheme.typography.labelLargeEmphasized)
                            ExpressiveConnectedButtonGroup(
                                options = listOf(4, 5, 6),
                                selectedOption = vhConfig.patternNodeCount,
                                onSelect = { count ->
                                    saveConfig(
                                        selectedConfig.copy(
                                            veryHighConfig = vhConfig.copy(patternNodeCount = count)
                                        )
                                    )
                                },
                                accentColor = tierColors.accent,
                                onAccentColor = tierColors.onAccent,
                                minHeight = 48.dp
                            ) { count, isSelected ->
                                Text(
                                    text = "$count nodes",
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelMediumEmphasized
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    }
                                )
                            }
                        }
                    }

                    VeryHighDismissalMode.TYPE_CONFIRMATION -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Wake confirmation phrase", style = MaterialTheme.typography.labelLargeEmphasized)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("ON IT", "AWAKE", "READY", "FOCUS").forEach { phrase ->
                                    FilterChip(
                                        selected = vhConfig.confirmationPhrase.equals(phrase, ignoreCase = true),
                                        onClick = {
                                            saveConfig(
                                                selectedConfig.copy(
                                                    veryHighConfig = vhConfig.copy(confirmationPhrase = phrase)
                                                )
                                            )
                                        },
                                        label = { Text(phrase) },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    )
                                }
                            }
                        }
                    }

                    VeryHighDismissalMode.DRAG_TO_UNLOCK -> Unit
                }
            }
        }
    }

    item(key = "priority_core_behavior_${selectedProfile.id}") {
        val tierColors = LocalCalarmColors.current.forProfile(selectedProfile)
        SettingsSectionSurface {
            if (selectedTier == PriorityTier.VERY_HIGH) {
                Text(
                    text = "Snooze & Pre-Reminders",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (selectedTier == PriorityTier.HIGH) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default alert mode", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = AlertMode.entries,
                        selectedOption = selectedConfig.alertMode,
                        onSelect = { mode ->
                            saveConfig(selectedConfig.copy(alertMode = mode))
                        },
                        accentColor = tierColors.accent,
                        onAccentColor = tierColors.onAccent,
                        minHeight = 48.dp
                    ) { mode, isSelected ->
                        val shortLabel = when (mode) {
                            AlertMode.SOUND_AND_VIBRATE -> "Sound+Vib"
                            AlertMode.VIBRATE_ONLY -> "Vibrate"
                            AlertMode.SOUND_ONLY -> "Sound"
                        }
                        Text(
                            text = shortLabel,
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

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dismiss style", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = DismissChallenge.entries,
                        selectedOption = selectedConfig.highDismissChallenge,
                        onSelect = { challenge ->
                            saveConfig(selectedConfig.copy(highDismissChallenge = challenge))
                        },
                        accentColor = tierColors.accent,
                        onAccentColor = tierColors.onAccent,
                        minHeight = 48.dp
                    ) { challenge, isSelected ->
                        val shortLabel = when (challenge) {
                            DismissChallenge.NONE -> "Tap"
                            DismissChallenge.SLIDE -> "Slide"
                            DismissChallenge.MATH -> "Math"
                        }
                        Text(
                            text = shortLabel,
                            style = if (isSelected) {
                                MaterialTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1
                        )
                    }
                }
            }

            if (!selectedProfile.isBuiltIn &&
                (selectedTier == PriorityTier.VERY_HIGH || (selectedTier == PriorityTier.HIGH && selectedConfig.alertMode != AlertMode.VIBRATE_ONLY))
            ) {
                AlarmSoundSelectorRow(
                    title = "${selectedProfile.name} alarm sound",
                    selectedUri = selectedConfig.ringtoneUri,
                    selectedTitle = selectedConfig.ringtoneTitle,
                    accentColor = tierColors.accent,
                    onAccentColor = tierColors.onAccent,
                    onSelectSound = { uri, title ->
                        saveConfig(selectedConfig.copy(ringtoneUri = uri, ringtoneTitle = title))
                    },
                    onError = onShowMessage,
                    onVolumeChanged = onRefreshHealth
                )
            }

            if (selectedTier != PriorityTier.LOW) {
                SettingsSwitchRow(
                    title = "Allow snooze",
                    subtitle = if (selectedTier == PriorityTier.VERY_HIGH) {
                        "When off, dismissal gate is required; anti-ignore re-triggers still run if missed"
                    } else {
                        "Show snooze options while ringing and in alarm notifications"
                    },
                    checked = selectedConfig.allowSnooze,
                    accent = tierColors.accent,
                    onAccent = tierColors.onAccent,
                    onCheckedChange = { enabled ->
                        saveConfig(selectedConfig.copy(allowSnooze = enabled))
                    }
                )

                if (selectedConfig.allowSnooze) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default snooze duration", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = listOf(5, 10, 15, 20, 30),
                            selectedOption = selectedConfig.snoozeDurationMin,
                            onSelect = { mins ->
                                saveConfig(selectedConfig.copy(snoozeDurationMin = mins))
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
                                },
                                maxLines = 1
                            )
                        }
                    }

                    if (selectedTier == PriorityTier.MEDIUM || selectedTier == PriorityTier.HIGH) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Max snoozes allowed", style = MaterialTheme.typography.labelLargeEmphasized)
                            ExpressiveConnectedButtonGroup(
                                options = listOf(0, 1, 2, 3, 5),
                                selectedOption = selectedConfig.maxSnoozeCount,
                                onSelect = { maxVal ->
                                    saveConfig(selectedConfig.copy(maxSnoozeCount = maxVal))
                                },
                                accentColor = tierColors.accent,
                                onAccentColor = tierColors.onAccent,
                                minHeight = 48.dp,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                            ) { maxVal, isSelected ->
                                Text(
                                    text = if (maxVal == 0) "∞" else "${maxVal}x",
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelMediumEmphasized
                                    } else {
                                        MaterialTheme.typography.labelMedium
                                    },
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            PreReminderSelector(
                selectedMinutes = selectedConfig.preReminders.leadMinutes,
                defaultMinutes = selectedConfig.preReminders.leadMinutes,
                isOverridden = false,
                liveCountdownEnabled = selectedConfig.preReminders.enableLiveCountdown,
                showLiveCountdownToggle = selectedTier == PriorityTier.HIGH ||
                    selectedTier == PriorityTier.VERY_HIGH,
                onMinutesChange = { updated ->
                    saveConfig(
                        selectedConfig.copy(
                            preReminders = selectedConfig.preReminders.copy(leadMinutes = updated)
                        )
                    )
                },
                onLiveCountdownChange = { enabled ->
                    saveConfig(
                        selectedConfig.copy(
                            preReminders = selectedConfig.preReminders.copy(enableLiveCountdown = enabled)
                        )
                    )
                },
                onResetToDefault = {},
                tier = selectedTier,
                customColors = tierColors,
                profileDisplayName = selectedProfile.name
            )
        }
    }

    if (selectedTier != PriorityTier.HIGH || selectedConfig.alertMode != AlertMode.SOUND_ONLY) {
        item(key = "priority_vibration_${selectedProfile.id}") {
            val tierColors = LocalCalarmColors.current.forProfile(selectedProfile)
            var pendingConfig by remember(selectedProfile.id, selectedConfig) { mutableStateOf(selectedConfig) }
            val vibSummary = buildString {
                append(selectedConfig.vibrationPattern.displayName)
                if (selectedConfig.vibrationProfile.hasCustomRhythm) {
                    append(" · Custom rhythm")
                } else {
                    append(" · ${(selectedConfig.vibrationProfile.intensityScale * 100f).roundToInt()}% intensity")
                }
            }

            ExpandableSettingsSection(
                title = "Vibration & Haptics Studio",
                summary = vibSummary,
                icon = Icons.Rounded.Vibration,
                iconTint = tierColors.accent,
                expanded = vibrationStudioExpanded,
                onToggle = {
                    if (vibrationStudioExpanded) onStopVibrationPreview()
                    onToggleVibrationStudio()
                }
            ) {
                key(selectedProfile.id) {
                    VariableVibrationDesigner(
                        selectedPattern = selectedConfig.vibrationPattern,
                        profile = selectedConfig.vibrationProfile,
                        accentColor = tierColors.accent,
                        onAccentColor = tierColors.onAccent,
                        onPatternSelected = { pat ->
                            val next = pendingConfig.copy(vibrationPattern = pat)
                            pendingConfig = next
                            saveConfig(next, silent = false)
                        },
                        onProfileChanged = { updatedProfile ->
                            val next = pendingConfig.copy(vibrationProfile = updatedProfile)
                            pendingConfig = next
                            saveConfig(next, silent = true)
                        },
                        onPreviewPattern = onPreviewVibration,
                        onRecorderTap = onRecorderTap,
                        title = "Default vibration pattern",
                        onStopPreview = onStopVibrationPreview
                    )
                }

                if (selectedTier == PriorityTier.VERY_HIGH) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(tierColors.container.copy(alpha = 0.65f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = tierColors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Stage 2 escalation overrides to maximum urgency pulse",
                            style = MaterialTheme.typography.labelMedium,
                            color = tierColors.onContainer
                        )
                    }
                }
            }
        }
    }

    if (selectedTier == PriorityTier.VERY_HIGH) {
        item(key = "very_high_anti_ignore_advanced_${selectedProfile.id}") {
            val vhColors = LocalCalarmColors.current.forProfile(selectedProfile)
            val antiIgnoreSummary = buildString {
                if (vhConfig.safetyNetEnabled) {
                    append("Re-trigger every ${vhConfig.safetyNetIntervalMinutes}m")
                } else {
                    append("Safety Net off")
                }
                if (vhConfig.bypassDndWhenPermitted) append(" · DND bypass")
            }

            ExpandableSettingsSection(
                title = "Anti-Ignore & System Overrides",
                summary = antiIgnoreSummary,
                icon = Icons.Rounded.Shield,
                iconTint = vhColors.accent,
                accentRimColor = vhColors.accent.copy(alpha = 0.45f),
                expanded = antiIgnoreAdvancedExpanded,
                onToggle = onToggleAntiIgnoreAdvanced
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Escalation delay before Stage 2", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = listOf(15, 30, 60),
                        selectedOption = vhConfig.escalationDelaySeconds,
                        onSelect = { secs ->
                            saveConfig(
                                selectedConfig.copy(
                                    veryHighConfig = vhConfig.copy(escalationDelaySeconds = secs)
                                )
                            )
                        },
                        accentColor = vhColors.accent,
                        onAccentColor = vhColors.onAccent,
                        minHeight = 48.dp
                    ) { secs, isSelected ->
                        Text(
                            text = "${secs}s",
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            }
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Anti-ignore re-trigger interval", style = MaterialTheme.typography.labelLargeEmphasized)
                    val selectedInterval = if (!vhConfig.safetyNetEnabled) 0 else vhConfig.safetyNetIntervalMinutes
                    ExpressiveConnectedButtonGroup(
                        options = listOf(0, 3, 4, 5, 10),
                        selectedOption = selectedInterval,
                        onSelect = { mins ->
                            val updated = if (mins == 0) {
                                vhConfig.copy(safetyNetEnabled = false)
                            } else {
                                vhConfig.copy(
                                    safetyNetEnabled = true,
                                    safetyNetIntervalMinutes = mins
                                )
                            }
                            saveConfig(selectedConfig.copy(veryHighConfig = updated))
                        },
                        accentColor = vhColors.accent,
                        onAccentColor = vhColors.onAccent,
                        minHeight = 48.dp,
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                    ) { mins, isSelected ->
                        Text(
                            text = if (mins == 0) "Off" else "${mins}m",
                            style = if (isSelected) {
                                MaterialTheme.typography.labelMediumEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            maxLines = 1
                        )
                    }
                }

                if (vhConfig.safetyNetEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Max safety-net re-triggers", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = listOf(3, 6, 0),
                            selectedOption = vhConfig.safetyNetMaxRetriggers,
                            onSelect = { maxVal ->
                                saveConfig(
                                    selectedConfig.copy(
                                        veryHighConfig = vhConfig.copy(safetyNetMaxRetriggers = maxVal)
                                    )
                                )
                            },
                            accentColor = vhColors.accent,
                            onAccentColor = vhColors.onAccent,
                            minHeight = 48.dp
                        ) { maxVal, isSelected ->
                            val label = when (maxVal) {
                                3 -> "3x"
                                6 -> "6x"
                                else -> "Unlimited"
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

                SettingsSwitchRow(
                    title = "Boost alarm volume during escalation",
                    subtitle = "Temporarily raises low system alarm volume and restores it afterward",
                    checked = vhConfig.boostSystemAlarmStream,
                    accent = vhColors.accent,
                    onAccent = vhColors.onAccent,
                    onCheckedChange = { checked ->
                        saveConfig(
                            selectedConfig.copy(
                                veryHighConfig = vhConfig.copy(boostSystemAlarmStream = checked)
                            )
                        )
                    }
                )

                SettingsSwitchRow(
                    title = "Bypass Do Not Disturb when permitted",
                    subtitle = "Breaks through DND when Android policy access is granted",
                    checked = vhConfig.bypassDndWhenPermitted,
                    accent = vhColors.accent,
                    onAccent = vhColors.onAccent,
                    onCheckedChange = { checked ->
                        saveConfig(
                            selectedConfig.copy(
                                veryHighConfig = vhConfig.copy(bypassDndWhenPermitted = checked)
                            )
                        )
                    }
                )
            }
        }
    }

    item(key = "priority_preview_cta") {
        val tierColors = LocalCalarmColors.current.forProfile(selectedProfile)
        Button(
            onClick = { onPreviewTierAlert(selectedTier) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp),
            shape = RoundedCornerShape(22.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = tierColors.accent,
                contentColor = tierColors.onAccent
            )
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Preview ${selectedProfile.name} Alert",
                style = MaterialTheme.typography.titleMediumEmphasized
            )
        }
    }
}

private fun LazyListScope.appearanceAndStatusDetailItems(
    state: CalarmUiState,
    deviceIslandInfo: DeviceIslandInfo,
    canPostPromotedLiveUpdates: Boolean,
    liveCapsuleExpanded: Boolean,
    onToggleLiveCapsule: () -> Unit,
    onSetBackgroundStyle: (BackgroundStyle) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetThemePolarity: (ThemePolarity) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperUseLightText: (Boolean) -> Unit,
    onSetBlurQuality: (BlurQuality) -> Unit,
    onSetLiveIslandWindow: (LiveIslandWindow) -> Unit,
    onTestLiveIsland: () -> Unit,
    onOpenLiveIslandSettings: () -> Unit
) {
    item(key = "backdrop_style") {
        val prefs = state.preferences
        val semanticColors = LocalCalarmColors.current
        val accent = MaterialTheme.colorScheme.primary
        val onAccent = accent.accessibleInkColor()

        var localWallpaperDim by remember(prefs.wallpaperDimAlpha) {
            mutableFloatStateOf(prefs.wallpaperDimAlpha)
        }

        SettingsSectionSurface {
            Text(
                text = "Backdrop & Contrast",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            val topStyles = remember {
                listOf(
                    BackgroundStyle.MATERIAL_DYNAMIC,
                    BackgroundStyle.PURE_BLACK,
                    BackgroundStyle.PURE_WHITE
                )
            }
            val bottomStyles = remember {
                listOf(
                    BackgroundStyle.GRADIENT,
                    BackgroundStyle.TEMPLATE_TONAL,
                    BackgroundStyle.CUSTOM_WALLPAPER
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ExpressiveConnectedButtonGroup(
                    options = topStyles,
                    selectedOption = prefs.backgroundStyle,
                    onSelect = onSetBackgroundStyle,
                    accentColor = accent,
                    onAccentColor = onAccent,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) { style, isSelected ->
                    BackdropStyleSegmentContent(style = style, isSelected = isSelected, accent = accent)
                }

                ExpressiveConnectedButtonGroup(
                    options = bottomStyles,
                    selectedOption = prefs.backgroundStyle,
                    onSelect = onSetBackgroundStyle,
                    accentColor = accent,
                    onAccentColor = onAccent,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
                ) { style, isSelected ->
                    BackdropStyleSegmentContent(style = style, isSelected = isSelected, accent = accent)
                }

                Text(
                    text = "${prefs.backgroundStyle.displayName} · ${prefs.backgroundStyle.subtitle}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            when (prefs.backgroundStyle) {
                BackgroundStyle.MATERIAL_DYNAMIC, BackgroundStyle.TEMPLATE_TONAL -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Surface polarity", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = ThemePolarity.entries,
                            selectedOption = prefs.themePolarity,
                            onSelect = onSetThemePolarity,
                            accentColor = accent,
                            onAccentColor = onAccent
                        ) { polarity, isSelected ->
                            Text(
                                text = polarity.displayName,
                                style = if (isSelected) {
                                    MaterialTheme.typography.labelMediumEmphasized
                                } else {
                                    MaterialTheme.typography.labelMedium
                                }
                            )
                        }
                    }
                }

                BackgroundStyle.GRADIENT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Studio gradient preset", style = MaterialTheme.typography.labelLargeEmphasized)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(GradientPreset.entries, key = { it.name }) { preset ->
                                val isSelected = prefs.gradientPreset == preset
                                Column(
                                    modifier = Modifier
                                        .width(108.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .semantics {
                                            role = Role.RadioButton
                                            selected = isSelected
                                        }
                                        .clickable { onSetGradientPreset(preset) }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(54.dp)
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(
                                                        Color(preset.startArgb),
                                                        Color(preset.midArgb),
                                                        Color(preset.endArgb)
                                                    )
                                                )
                                            )
                                    )
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                BackgroundStyle.CUSTOM_WALLPAPER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onPickWallpaper,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = onAccent
                                )
                            ) {
                                Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (prefs.customWallpaperPath == null) "Choose Photo" else "Change Photo",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (prefs.customWallpaperPath != null) {
                                OutlinedButton(
                                    onClick = onClearWallpaper,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(18.dp)
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove wallpaper")
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Contrast scrim", style = MaterialTheme.typography.labelLargeEmphasized)
                                val lowScrim = localWallpaperDim < 0.25f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (lowScrim) semanticColors.statusWarningContainer
                                            else semanticColors.statusSuccessContainer
                                        )
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (lowScrim) {
                                            "${(localWallpaperDim * 100).roundToInt()}% · Low scrim"
                                        } else {
                                            "${(localWallpaperDim * 100).roundToInt()}% · Optimal"
                                        },
                                        style = MaterialTheme.typography.labelSmallEmphasized,
                                        color = if (lowScrim) {
                                            semanticColors.onStatusWarningContainer
                                        } else {
                                            semanticColors.onStatusSuccessContainer
                                        }
                                    )
                                }
                            }
                            Slider(
                                value = localWallpaperDim,
                                onValueChange = { localWallpaperDim = it.coerceIn(0f, 0.80f) },
                                onValueChangeFinished = { onSetWallpaperDimAlpha(localWallpaperDim) },
                                valueRange = 0f..0.80f
                            )
                            if (localWallpaperDim < 0.25f) {
                                Text(
                                    text = "Increase scrim to at least 25% for stronger legibility over bright or detailed photos.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semanticColors.statusWarning
                                )
                            }
                        }

                        ExpressiveConnectedButtonGroup(
                            options = listOf(true, false),
                            selectedOption = prefs.wallpaperUseLightText,
                            onSelect = onSetWallpaperUseLightText,
                            accentColor = accent,
                            onAccentColor = onAccent
                        ) { useLightText, isSelected ->
                            Text(
                                text = if (useLightText) "Dark Glass" else "Bright Glass",
                                style = if (isSelected) {
                                    MaterialTheme.typography.labelMediumEmphasized
                                } else {
                                    MaterialTheme.typography.labelMedium
                                },
                                maxLines = 1
                            )
                        }
                    }
                }

                BackgroundStyle.PURE_BLACK, BackgroundStyle.PURE_WHITE -> Unit
            }
        }
    }

    item(key = "backdrop_glass_quality") {
        val prefs = state.preferences
        val isLight = LocalIsLightTheme.current
        val accent = MaterialTheme.colorScheme.primary
        val adaptedAccent = accent.adaptForTextOnSurface(isLight)
        val onAccent = accent.accessibleInkColor()

        SettingsSectionSurface {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = adaptedAccent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Glass & Blur Quality", style = MaterialTheme.typography.titleMediumEmphasized)
            }

            ExpressiveConnectedButtonGroup(
                options = BlurQuality.entries,
                selectedOption = prefs.blurQuality,
                onSelect = onSetBlurQuality,
                accentColor = accent,
                onAccentColor = onAccent
            ) { quality, isSelected ->
                val shortLabel = when (quality) {
                    BlurQuality.LIQUID_GLASS -> "Liquid"
                    BlurQuality.SOFT_BLUR -> "Soft Blur"
                    BlurQuality.SOLID_MATERIAL -> "Solid"
                }
                Text(
                    text = shortLabel,
                    style = if (isSelected) {
                        MaterialTheme.typography.labelMediumEmphasized
                    } else {
                        MaterialTheme.typography.labelMedium
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "${prefs.blurQuality.displayName} · ${prefs.blurQuality.subtitle}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    item(key = "appearance_live_capsule") {
        val prefs = state.preferences
        val semanticColors = LocalCalarmColors.current
        val isLight = LocalIsLightTheme.current
        val accent = MaterialTheme.colorScheme.primary
        val adaptedAccent = accent.adaptForTextOnSurface(isLight)
        val onAccent = accent.accessibleInkColor()

        val capsuleSummary = if (canPostPromotedLiveUpdates) {
            "${prefs.liveIslandWindow.displayName} · ${deviceIslandInfo.osName}"
        } else {
            "OS permission needed · ${deviceIslandInfo.osName}"
        }

        ExpandableSettingsSection(
            title = deviceIslandInfo.featureName,
            summary = capsuleSummary,
            icon = Icons.Rounded.SmartButton,
            iconTint = if (canPostPromotedLiveUpdates) adaptedAccent else semanticColors.statusWarning,
            expanded = liveCapsuleExpanded,
            onToggle = onToggleLiveCapsule,
            badgeLabel = if (canPostPromotedLiveUpdates) "Ready" else "Setup",
            badgeContainerColor = if (canPostPromotedLiveUpdates) {
                semanticColors.statusSuccessContainer
            } else {
                semanticColors.statusWarningContainer
            },
            badgeContentColor = if (canPostPromotedLiveUpdates) {
                semanticColors.onStatusSuccessContainer
            } else {
                semanticColors.onStatusWarningContainer
            }
        ) {
            Text(
                text = deviceIslandInfo.setupHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Supports Vivo Origin Island, Samsung Now Bar, Xiaomi Hyper Island, OPPO/OnePlus/Realme Live Alerts, Honor Magic Capsule & Android 16 Live Updates.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("When to show live countdown capsule", style = MaterialTheme.typography.labelLargeEmphasized)
                ExpressiveConnectedButtonGroup(
                    options = LiveIslandWindow.entries,
                    selectedOption = prefs.liveIslandWindow,
                    onSelect = onSetLiveIslandWindow,
                    accentColor = accent,
                    onAccentColor = onAccent,
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp)
                ) { window, isSelected ->
                    val shortLabel = when (window) {
                        LiveIslandWindow.OFF -> "Off"
                        LiveIslandWindow.WITHIN_5_MINUTES -> "5m"
                        LiveIslandWindow.PRE_RING_AND_SNOOZE -> "30m"
                        LiveIslandWindow.WITHIN_2_HOURS -> "2h"
                        LiveIslandWindow.ALWAYS_NEXT -> "Always"
                    }
                    Text(
                        text = shortLabel,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelMediumEmphasized
                        } else {
                            MaterialTheme.typography.labelMedium
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = "Active mode: ${prefs.liveIslandWindow.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTestLiveIsland,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    )
                ) {
                    Text("Test Capsule", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onOpenLiveIslandSettings,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("OS Permission")
                }
            }
        }
    }
}

private fun LazyListScope.permissionsAndAppDetailItems(
    state: CalarmUiState,
    passingChecksExpanded: Boolean,
    onTogglePassingChecks: () -> Unit,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onRefreshHealth: () -> Unit,
    updateState: AppUpdateState,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onRetryUpdateDownload: (() -> Unit)?,
    onInstallUpdate: (String) -> Unit,
    onOpenUpdateDetails: () -> Unit,
    onOpenReleasesPage: () -> Unit
) {
    val health = state.systemHealth
    val applicable = health.checks.filter { it.status != DiagnosticCheckStatus.NOT_APPLICABLE }
    val needsAttention = applicable.filter { it.status != DiagnosticCheckStatus.OK }
    val passing = applicable.filter { it.status == DiagnosticCheckStatus.OK }

    item(key = "health_overview") {
        val semanticColors = LocalCalarmColors.current
        val isPending = isHealthEvaluationPending(health)
        val (bg, fg) = when {
            isPending -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.primary
            health.blockingCount > 0 -> semanticColors.statusDangerContainer to semanticColors.statusDanger
            health.warningCount > 0 -> semanticColors.statusWarningContainer to semanticColors.statusWarning
            else -> semanticColors.statusSuccessContainer to semanticColors.statusSuccess
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(bg.copy(alpha = 0.80f))
                .border(1.dp, fg.copy(alpha = 0.28f), RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (isPending) {
                        "Checking device reliability…"
                    } else {
                        "${health.overallPassedCount} of ${health.overallApplicableCount} checks ready"
                    },
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        isPending -> "Verifying exact alarms, notifications & background status."
                        health.blockingCount > 0 -> "Fix blocking permissions so scheduled alarms fire reliably."
                        health.warningCount > 0 -> "Core delivery works; optional checks can improve lock-screen behavior."
                        else -> "Your device is configured for dependable alarm delivery."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            FilledTonalButton(
                onClick = onRefreshHealth,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Recheck", style = MaterialTheme.typography.labelMediumEmphasized)
            }
        }
    }

    if (needsAttention.isNotEmpty()) {
        item(key = "health_attention_header") {
            Text(
                text = "Needs Attention (${needsAttention.size})",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
        items(needsAttention, key = { "attn_${it.id.name}" }) { check ->
            DiagnosticCheckRow(
                check = check,
                onFix = { onFixCheck(check) }
            )
        }
    }

    if (passing.isNotEmpty()) {
        item(key = "health_passing_expandable") {
            val semanticColors = LocalCalarmColors.current
            ExpandableSettingsSection(
                title = "Passing Checks (${passing.size})",
                summary = if (passingChecksExpanded) "Tap to collapse details" else "All active and verified · Tap to inspect",
                icon = Icons.Rounded.CheckCircle,
                iconTint = semanticColors.statusSuccess,
                expanded = passingChecksExpanded,
                onToggle = onTogglePassingChecks
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    passing.forEach { check ->
                        DiagnosticCheckRow(
                            check = check,
                            onFix = { onFixCheck(check) }
                        )
                    }
                }
            }
        }
    }

    if (BuildConfig.ENABLE_SELF_UPDATE) {
        updatesDetailItems(
            state = state,
            updateState = updateState,
            onSetAutoCheckUpdates = onSetAutoCheckUpdates,
            onCheckForUpdates = onCheckForUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onRetryUpdateDownload = onRetryUpdateDownload,
            onInstallUpdate = onInstallUpdate,
            onOpenUpdateDetails = onOpenUpdateDetails,
            onOpenReleasesPage = onOpenReleasesPage
        )
    }

    item(key = "permissions_about") {
        AboutCalarmCard()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.updatesDetailItems(
    state: CalarmUiState,
    updateState: AppUpdateState,
    onSetAutoCheckUpdates: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (AppReleaseInfo) -> Unit,
    onRetryUpdateDownload: (() -> Unit)?,
    onInstallUpdate: (String) -> Unit,
    onOpenUpdateDetails: () -> Unit,
    onOpenReleasesPage: () -> Unit
) {
    item(key = "updates_panel") {
        val prefs = state.preferences
        val semanticColors = LocalCalarmColors.current
        val isLight = LocalIsLightTheme.current
        val reducedMotion = LocalReducedMotion.current
        val accent = MaterialTheme.colorScheme.primary
        val adaptedAccent = accent.adaptForTextOnSurface(isLight)
        val onAccent = accent.accessibleInkColor()

        val badgeBg: Color
        val badgeFg: Color
        val badgeLabel: String
        when (updateState) {
            is AppUpdateState.Checking -> {
                badgeBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
                badgeLabel = "Checking…"
            }
            is AppUpdateState.UpdateAvailable -> {
                badgeBg = accent.copy(alpha = 0.18f)
                badgeFg = adaptedAccent
                badgeLabel = "v${updateState.release.versionName} New"
            }
            is AppUpdateState.Downloading -> {
                badgeBg = accent.copy(alpha = 0.18f)
                badgeFg = adaptedAccent
                badgeLabel = "${(updateState.progress * 100f).roundToInt()}%"
            }
            is AppUpdateState.ReadyToInstall -> {
                badgeBg = semanticColors.statusSuccessContainer
                badgeFg = semanticColors.statusSuccess
                badgeLabel = "Ready"
            }
            is AppUpdateState.UpToDate -> {
                badgeBg = semanticColors.statusSuccessContainer
                badgeFg = semanticColors.statusSuccess
                badgeLabel = "Up to date"
            }
            is AppUpdateState.Error -> {
                badgeBg = semanticColors.statusWarningContainer
                badgeFg = semanticColors.statusWarning
                badgeLabel = "Retry"
            }
            AppUpdateState.Idle -> {
                badgeBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                badgeFg = MaterialTheme.colorScheme.onSurfaceVariant
                badgeLabel = "v${BuildConfig.VERSION_NAME}"
            }
        }

        val lastCheckedLabel = remember(prefs.lastUpdateCheckEpochMs) {
            if (prefs.lastUpdateCheckEpochMs <= 0L) {
                "Checks GitHub Releases (LoLyeah/Calarm)"
            } else {
                val dt = Instant.ofEpochMilli(prefs.lastUpdateCheckEpochMs)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime()
                "Last checked ${dt.format(SETTINGS_LAST_CHECKED_FMT)}"
            }
        }

        SettingsSectionSurface(
            accentRimColor = if (updateState is AppUpdateState.UpdateAvailable || updateState is AppUpdateState.ReadyToInstall) {
                accent
            } else {
                null
            }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Updates", style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        text = lastCheckedLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = badgeFg
                    )
                }
            }

            SettingsSwitchRow(
                title = "Auto-check on launch",
                subtitle = "Quietly check GitHub Releases once a day (no tracking)",
                checked = prefs.autoCheckUpdates,
                accent = accent,
                onAccent = onAccent,
                onCheckedChange = onSetAutoCheckUpdates
            )

            when (updateState) {
                is AppUpdateState.UpdateAvailable -> {
                    val rel = updateState.release
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(accent.copy(alpha = 0.12f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                            .clickable { onOpenUpdateDetails() }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Calarm v${rel.versionName} available",
                                style = MaterialTheme.typography.titleMediumEmphasized,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (rel.apkSizeBytes > 0L) {
                                Text(
                                    text = formatByteSize(rel.apkSizeBytes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (rel.releaseNotes.isNotBlank()) {
                            Text(
                                text = rel.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = {
                                if (rel.apkDownloadUrl != null) onDownloadUpdate(rel)
                                else onOpenUpdateDetails()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download & Install", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is AppUpdateState.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Downloading v${updateState.release.versionName}…",
                            style = MaterialTheme.typography.titleSmallEmphasized
                        )
                        if (updateState.totalBytes > 0L) {
                            if (reducedMotion) {
                                LinearProgressIndicator(
                                    progress = { updateState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = adaptedAccent
                                )
                            } else {
                                LinearWavyProgressIndicator(
                                    progress = { updateState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = adaptedAccent
                                )
                            }
                        } else {
                            if (reducedMotion) {
                                LinearProgressIndicator(
                                    progress = { 0.35f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = adaptedAccent
                                )
                            } else {
                                LinearWavyProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = adaptedAccent
                                )
                            }
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallUpdate(updateState.apkPath) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.statusSuccess,
                            contentColor = semanticColors.statusSuccess.accessibleInkColor()
                        )
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install v${updateState.release.versionName}", fontWeight = FontWeight.Bold)
                    }
                }

                is AppUpdateState.Error -> {
                    val retryRelease = updateState.release
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(semanticColors.statusWarningContainer)
                            .border(0.75.dp, semanticColors.statusWarning.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = semanticColors.onStatusWarningContainer
                        )
                        Button(
                            onClick = {
                                if (retryRelease != null && retryRelease.apkDownloadUrl != null) {
                                    if (onRetryUpdateDownload != null) {
                                        onRetryUpdateDownload()
                                    } else {
                                        onDownloadUpdate(retryRelease)
                                    }
                                } else {
                                    onCheckForUpdates()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = semanticColors.statusWarning,
                                contentColor = semanticColors.statusWarning.accessibleInkColor()
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (retryRelease != null && retryRelease.apkDownloadUrl != null) {
                                    "Retry Download"
                                } else {
                                    "Retry Check"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                else -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onCheckForUpdates,
                    enabled = updateState !is AppUpdateState.Checking && updateState !is AppUpdateState.Downloading,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    if (updateState is AppUpdateState.Checking) {
                        if (reducedMotion) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = adaptedAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            LoadingIndicator(
                                modifier = Modifier.size(22.dp),
                                color = adaptedAccent
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Checking…", fontWeight = FontWeight.SemiBold)
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check Now", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = onOpenReleasesPage,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Releases")
                }
            }
        }
    }
}

@Composable
private fun BackdropStyleSegmentContent(
    style: BackgroundStyle,
    isSelected: Boolean,
    accent: Color
) {
    val swatchColor = when (style) {
        BackgroundStyle.MATERIAL_DYNAMIC -> MaterialTheme.colorScheme.primaryContainer
        BackgroundStyle.PURE_BLACK -> Color(0xFF0A0A0D)
        BackgroundStyle.PURE_WHITE -> Color(0xFFF6F8FC)
        BackgroundStyle.GRADIENT -> Color(0xFF1E324B)
        BackgroundStyle.TEMPLATE_TONAL -> accent
        BackgroundStyle.CUSTOM_WALLPAPER -> Color(0xFF526D82)
    }
    val shortLabel = when (style) {
        BackgroundStyle.MATERIAL_DYNAMIC -> "Material"
        BackgroundStyle.PURE_BLACK -> "AMOLED"
        BackgroundStyle.PURE_WHITE -> "Paper"
        BackgroundStyle.GRADIENT -> "Gradient"
        BackgroundStyle.TEMPLATE_TONAL -> "Tonal"
        BackgroundStyle.CUSTOM_WALLPAPER -> "Photo"
    }
    val onAccent = accent.accessibleInkColor()
    val swatchBorderColor = if (isSelected) {
        onAccent.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(swatchColor)
                .border(0.75.dp, swatchBorderColor, CircleShape)
        )
        Text(
            text = shortLabel,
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

@Composable
private fun AboutCalarmCard() {
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        role = GlassSurfaceRole.SUBTLE,
        borderAlpha = 0.16f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Code, contentDescription = null, tint = adaptedAccent)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Calarm v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleMediumEmphasized
                )
                Text(
                    text = "Free & Open Source · GNU GPL v3.0 · Material 3 Expressive",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticCheckRow(
    check: DiagnosticCheck,
    onFix: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val (statusIcon, statusTint, rowContainer) = when (check.status) {
        DiagnosticCheckStatus.OK -> Triple(
            Icons.Rounded.CheckCircle,
            semanticColors.statusSuccess,
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (isLight) 0.86f else 0.78f)
        )
        DiagnosticCheckStatus.WARNING -> Triple(
            Icons.Rounded.WarningAmber,
            semanticColors.statusWarning,
            semanticColors.statusWarningContainer.copy(alpha = 0.65f)
        )
        DiagnosticCheckStatus.BLOCKING -> Triple(
            Icons.Rounded.ErrorOutline,
            semanticColors.statusDanger,
            semanticColors.statusDangerContainer.copy(alpha = 0.72f)
        )
        DiagnosticCheckStatus.NOT_APPLICABLE -> Triple(
            Icons.Rounded.CheckCircle,
            semanticColors.inkMuted,
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.50f)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(rowContainer)
            .border(
                width = 1.dp,
                color = if (check.status == DiagnosticCheckStatus.OK) {
                    semanticColors.hairlineBorder
                } else {
                    statusTint.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(enabled = check.status != DiagnosticCheckStatus.OK, onClick = onFix)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = statusIcon,
            contentDescription = null,
            tint = statusTint,
            modifier = Modifier.size(20.dp)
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
                    text = check.title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = check.summary,
                    style = MaterialTheme.typography.labelSmallEmphasized,
                    color = statusTint
                )
            }

            if (check.status != DiagnosticCheckStatus.OK) {
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (check.affectedTiers.isNotEmpty() && check.status != DiagnosticCheckStatus.OK) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    check.affectedTiers.sortedBy { it.rank }.forEach { tier ->
                        val tColors = semanticColors.forTier(tier)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(tColors.container.copy(alpha = 0.72f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = tier.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = tColors.onContainer
                            )
                        }
                    }
                }
            }
        }

        val actionLabel = check.actionLabel
        if (check.status != DiagnosticCheckStatus.OK && actionLabel != null) {
            FilledTonalButton(
                onClick = onFix,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = statusTint,
                    contentColor = statusTint.accessibleInkColor()
                ),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMediumEmphasized
                )
            }
        }
    }
}

@Composable
private fun DismissalModeTile(
    mode: VeryHighDismissalMode,
    selected: Boolean,
    patternNodeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tierColors: PriorityColorSet = LocalCalarmColors.current.veryHigh
) {
    val vhColors = tierColors
    val icon: ImageVector = when (mode) {
        VeryHighDismissalMode.PRESS_AND_HOLD -> Icons.Rounded.TouchApp
        VeryHighDismissalMode.DRAG_TO_UNLOCK -> Icons.Rounded.ChevronRight
        VeryHighDismissalMode.MATH_CHALLENGE -> Icons.Rounded.Calculate
        VeryHighDismissalMode.PATTERN_CHECK -> Icons.Rounded.Apps
        VeryHighDismissalMode.TYPE_CONFIRMATION -> Icons.Rounded.Keyboard
    }
    val subtitle = when (mode) {
        VeryHighDismissalMode.PRESS_AND_HOLD -> "Continuous hold & haptic ramp"
        VeryHighDismissalMode.DRAG_TO_UNLOCK -> "Full-width slide with detent"
        VeryHighDismissalMode.MATH_CHALLENGE -> "Built-in numeric keypad check"
        VeryHighDismissalMode.PATTERN_CHECK -> "Guided $patternNodeCount-node 3×3 trace"
        VeryHighDismissalMode.TYPE_CONFIRMATION -> "Type short wake phrase"
    }

    Column(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) vhColors.container
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) vhColors.accent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(18.dp)
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) vhColors.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = mode.displayName,
                style = if (selected) {
                    MaterialTheme.typography.labelLargeEmphasized
                } else {
                    MaterialTheme.typography.labelLarge
                },
                color = if (selected) vhColors.onContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) vhColors.onContainer.copy(alpha = 0.80f) else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onAccent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccent,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun CreatePriorityGroupDialog(
    initialBaseTier: PriorityTier,
    existingProfiles: List<PriorityProfile>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, baseTier: PriorityTier, accentColorArgb: Long) -> Unit
) {
    var baseTier by remember(initialBaseTier) { mutableStateOf(initialBaseTier) }
    var groupName by remember { mutableStateOf("") }
    var accentArgb by remember(baseTier) {
        mutableStateOf(PriorityProfile.defaultAccentFor(baseTier))
    }
    var showStepTwo by remember { mutableStateOf(false) }

    if (!showStepTwo) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(28.dp),
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Choose Base Urgency Tier", style = MaterialTheme.typography.headlineSmallEmphasized) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your custom priority group inherits audio, lock-screen, and anti-ignore guarantees from this tier.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PriorityTierSelector(
                        selected = baseTier,
                        onSelect = { tier ->
                            baseTier = tier
                            accentArgb = PriorityProfile.defaultAccentFor(tier)
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showStepTwo = true },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Next", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    } else {
        SaveAsPriorityGroupDialog(
            baseTier = baseTier,
            existingProfiles = existingProfiles,
            initialName = groupName,
            initialAccentArgb = accentArgb,
            titleText = "New ${baseTier.displayName} Group",
            confirmLabel = "Create Group",
            onDismiss = onDismiss,
            onConfirm = { name, colorArgb ->
                onConfirm(name, baseTier, colorArgb)
            }
        )
    }
}

@Composable
private fun DeletePriorityGroupDialog(
    profile: PriorityProfile,
    linkedCount: Int,
    reassignOptions: List<PriorityProfile>,
    onDismiss: () -> Unit,
    onConfirmDelete: (DeleteProfileMode) -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val defaultTargetId = remember(profile, reassignOptions) {
        reassignOptions.firstOrNull { it.id == PriorityProfile.builtInIdFor(profile.baseTier) }?.id
            ?: reassignOptions.firstOrNull()?.id
            ?: PriorityProfile.builtInIdFor(profile.baseTier)
    }
    var reassignSelected by remember { mutableStateOf(true) }
    var targetProfileId by remember(defaultTargetId) { mutableStateOf(defaultTargetId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                text = "Delete \"${profile.name}\"?",
                style = MaterialTheme.typography.headlineSmallEmphasized
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (linkedCount == 0) {
                    Text(
                        text = "No schedules are linked to this priority group.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Text(
                        text = "$linkedCount schedule${if (linkedCount == 1) "" else "s"} use this group. Choose what happens to them:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (reassignSelected) 0.09f else 0.04f))
                            .semantics {
                                role = Role.RadioButton
                                selected = reassignSelected
                            }
                            .clickable { reassignSelected = true }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (reassignSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (reassignSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Reassign $linkedCount schedule${if (linkedCount == 1) "" else "s"} to another group",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (reassignSelected) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(reassignOptions, key = { it.id }) { option ->
                                val isTarget = targetProfileId == option.id
                                FilterChip(
                                    selected = isTarget,
                                    onClick = { targetProfileId = option.id },
                                    label = { Text(option.name) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (!reassignSelected) 0.09f else 0.04f))
                            .semantics {
                                role = Role.RadioButton
                                selected = !reassignSelected
                            }
                            .clickable { reassignSelected = false }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (!reassignSelected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (!reassignSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Detach & keep their current alert settings",
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mode = if (linkedCount > 0 && reassignSelected) {
                        DeleteProfileMode.ReassignTo(targetProfileId)
                    } else {
                        DeleteProfileMode.DetachKeepOverrides
                    }
                    onConfirmDelete(mode)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = semanticColors.statusDanger,
                    contentColor = semanticColors.statusDanger.accessibleInkColor()
                ),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Delete", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
