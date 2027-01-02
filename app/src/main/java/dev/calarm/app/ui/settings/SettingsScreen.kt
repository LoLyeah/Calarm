package dev.calarm.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.DiagnosticCheckId
import dev.calarm.app.domain.diagnostics.DiagnosticCheckStatus
import dev.calarm.app.domain.diagnostics.SystemHealthSnapshot
import dev.calarm.app.domain.model.AlarmSoundTokens
import dev.calarm.app.domain.model.AlertMode
import dev.calarm.app.domain.model.BackgroundStyle
import dev.calarm.app.domain.model.BlurQuality
import dev.calarm.app.domain.model.DismissChallenge
import dev.calarm.app.domain.model.GradientPreset
import dev.calarm.app.domain.model.LiveIslandWindow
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
import dev.calarm.app.ui.components.PriorityTierSelector
import dev.calarm.app.ui.components.VariableVibrationDesigner
import dev.calarm.app.ui.components.formatByteSize
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import dev.calarm.app.ui.theme.calarmFastEffectsSpec
import dev.calarm.app.ui.theme.calarmFastSpatialSpec
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val SETTINGS_LAST_CHECKED_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMM d, HH:mm")

enum class SettingsCategory(
    val title: String,
    val shortLabel: String,
    val icon: ImageVector
) {
    HEALTH("Permissions & Reliability", "Health", Icons.Rounded.VerifiedUser),
    PRIORITIES("Priority Defaults", "Priorities", Icons.Rounded.Tune),
    SOUND("Alarm Sound & Volume", "Sound", Icons.Rounded.MusicNote),
    ANTI_IGNORE("Anti-Ignore & Gates", "Anti-Ignore", Icons.Rounded.Shield),
    BACKDROP("Appearance & Glass", "Appearance", Icons.Rounded.Palette),
    ISLAND("Live Capsule", "Live Capsule", Icons.Rounded.SmartButton),
    CLOCK("Clock & Delay", "Clock", Icons.Rounded.Schedule),
    UPDATES("App Updates", "Updates", Icons.Rounded.SystemUpdate)
}

internal data class SettingsSectionGroup(
    val label: String,
    val categories: List<SettingsCategory>
)

internal val SETTINGS_GROUPS: List<SettingsSectionGroup> = listOf(
    SettingsSectionGroup(
        label = "Alerts & Reliability",
        categories = listOf(
            SettingsCategory.HEALTH,
            SettingsCategory.PRIORITIES,
            SettingsCategory.SOUND,
            SettingsCategory.ANTI_IGNORE
        )
    ),
    SettingsSectionGroup(
        label = "Appearance & Live Status",
        categories = listOf(
            SettingsCategory.BACKDROP,
            SettingsCategory.ISLAND
        )
    ),
    SettingsSectionGroup(
        label = "General",
        categories = listOf(
            SettingsCategory.CLOCK,
            SettingsCategory.UPDATES
        )
    )
)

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
    onShowMessage: (String) -> Unit = {}
) {
    val prefs = state.preferences
    val health = state.systemHealth
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val adaptive = LocalCalarmAdaptive.current
    val haptics = LocalHapticFeedback.current
    val soundManager = LocalAlarmSoundManager.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()
    val bottomClearance = LocalBottomChromePadding.current

    var selectedRailCategory by rememberSaveable { mutableStateOf(SettingsCategory.HEALTH) }
    var activeMobileCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    var selectedPriorityTier by rememberSaveable { mutableStateOf(PriorityTier.HIGH) }

    DisposableEffect(Unit) {
        onDispose {
            onStopVibrationPreview()
            soundManager?.stopPreview()
        }
    }

    val selectedProfile = state.prioritySettings.profileFor(selectedPriorityTier)
    val highProfile = state.prioritySettings.high
    val vhProfile = state.prioritySettings.veryHigh
    val vhConfig = vhProfile.veryHighConfig
    val isAlarmVolumeMuted = remember(health.checks) {
        health.checks.any {
            it.id == DiagnosticCheckId.ALARM_AUDIO_VOLUME && it.status != DiagnosticCheckStatus.OK
        }
    }

    val updateTelemetry = when (updateState) {
        is AppUpdateState.Checking -> "Checking…"
        is AppUpdateState.UpdateAvailable -> "v${updateState.release.versionName} available"
        is AppUpdateState.Downloading -> "Downloading ${(updateState.progress * 100f).roundToInt()}%"
        is AppUpdateState.ReadyToInstall -> "v${updateState.release.versionName} ready"
        is AppUpdateState.UpToDate -> "v${BuildConfig.VERSION_NAME} · Up to date"
        is AppUpdateState.Error -> "Check failed · Retry"
        AppUpdateState.Idle -> "v${BuildConfig.VERSION_NAME}"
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

    fun categoryTitle(category: SettingsCategory): String = when (category) {
        SettingsCategory.ISLAND -> deviceIslandInfo.featureName
        else -> category.title
    }

    fun categoryTelemetry(category: SettingsCategory): String = when (category) {
        SettingsCategory.HEALTH -> resolveHealthTelemetrySubtitle(health)
        SettingsCategory.PRIORITIES -> "${selectedPriorityTier.displayName} · ${selectedProfile.vibrationPattern.displayName}"
        SettingsCategory.SOUND -> soundTelemetry
        SettingsCategory.ANTI_IGNORE -> if (vhConfig.safetyNetEnabled) {
            "${vhConfig.dismissalMode.displayName} · Every ${vhConfig.safetyNetIntervalMinutes}m"
        } else {
            "${vhConfig.dismissalMode.displayName} · Safety Net off"
        }
        SettingsCategory.BACKDROP -> "$backdropShortTag · ${prefs.blurQuality.displayName}"
        SettingsCategory.ISLAND -> if (canPostPromotedLiveUpdates) {
            prefs.liveIslandWindow.displayName
        } else {
            "Permission needed in OS"
        }
        SettingsCategory.CLOCK -> "${if (prefs.use24HourClock) "24-hour" else "12-hour"} · +${prefs.defaultQuickDelayMinutes}m delay"
        SettingsCategory.UPDATES -> updateTelemetry
    }

    fun categoryBadge(category: SettingsCategory): Pair<String, Pair<Color, Color>>? = when (category) {
        SettingsCategory.HEALTH -> when {
            health.blockingCount > 0 -> "${health.blockingCount} fix" to (semanticColors.statusDangerContainer to semanticColors.statusDanger)
            health.warningCount > 0 -> "${health.warningCount}" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
            else -> null
        }
        SettingsCategory.SOUND -> if (isAlarmVolumeMuted) {
            "Muted" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
        } else {
            null
        }
        SettingsCategory.ISLAND -> if (!canPostPromotedLiveUpdates) {
            "Setup" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
        } else {
            null
        }
        SettingsCategory.UPDATES -> when (updateState) {
            is AppUpdateState.UpdateAvailable -> "New" to (accent.copy(alpha = 0.18f) to adaptedAccent)
            is AppUpdateState.ReadyToInstall -> "Install" to (semanticColors.statusSuccessContainer to semanticColors.statusSuccess)
            is AppUpdateState.Error -> "Retry" to (semanticColors.statusWarningContainer to semanticColors.statusWarning)
            else -> null
        }
        else -> null
    }

    fun categoryIconTint(category: SettingsCategory): Color = when (category) {
        SettingsCategory.HEALTH -> when {
            isHealthPending -> adaptedAccent
            health.blockingCount > 0 -> semanticColors.statusDanger
            health.warningCount > 0 -> semanticColors.statusWarning
            else -> semanticColors.statusSuccess
        }
        SettingsCategory.ANTI_IGNORE -> semanticColors.veryHigh.accent
        SettingsCategory.SOUND -> if (isAlarmVolumeMuted) semanticColors.statusWarning else adaptedAccent
        else -> adaptedAccent
    }

    val applySilentTierUpdate: (TierDefaultProfile) -> Unit = { updated ->
        if (onUpdateTierDefaultSilent != null) {
            onUpdateTierDefaultSilent(updated)
        } else {
            onUpdateTierDefault(updated)
        }
    }

    val stopAllPreviews = {
        onStopVibrationPreview()
        soundManager?.stopPreview()
        Unit
    }

    val openMobileCategory: (SettingsCategory) -> Unit = { category ->
        selectedRailCategory = category
        activeMobileCategory = category
    }

    val selectRailCategory: (SettingsCategory) -> Unit = { category ->
        selectedRailCategory = category
        if (activeMobileCategory != null) {
            activeMobileCategory = category
        }
    }

    val previewTierWithCleanup: (PriorityTier) -> Unit = { tier ->
        stopAllPreviews()
        onPreviewTierAlert(tier)
    }

    val isSingleColumn = adaptive.isCompactPortrait || adaptive.contentWidthDp < 620

    if (isSingleColumn) {
        BackHandler(enabled = activeMobileCategory != null) {
            stopAllPreviews()
            activeMobileCategory = null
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
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        item(key = "hub_header") {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Settings",
                                    style = MaterialTheme.typography.headlineLargeEmphasized,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "Customize alert priorities, sounds, appearance, and reliability.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        item(key = "hub_reliability_summary") {
                            ReliabilitySummaryBanner(
                                isPending = isHealthPending,
                                passedCount = health.overallPassedCount,
                                totalCount = health.overallApplicableCount,
                                blockingCount = health.blockingCount,
                                warningCount = health.warningCount,
                                isAlarmVolumeMuted = isAlarmVolumeMuted,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    openMobileCategory(SettingsCategory.HEALTH)
                                }
                            )
                        }

                        SETTINGS_GROUPS.forEach { group ->
                            item(key = "group_${group.label}") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = group.label,
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        group.categories.forEachIndexed { idx, category ->
                                            val rowShape = segmentedRowShape(idx, group.categories.size)
                                            val badge = categoryBadge(category)
                                            SettingsHubRow(
                                                title = categoryTitle(category),
                                                subtitle = categoryTelemetry(category),
                                                icon = category.icon,
                                                iconTint = categoryIconTint(category),
                                                badgeLabel = badge?.first,
                                                badgeContainerColor = badge?.second?.first,
                                                badgeContentColor = badge?.second?.second,
                                                shape = rowShape,
                                                onClick = {
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    openMobileCategory(category)
                                                }
                                            )
                                        }
                                    }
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
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    SettingsDetailTopBar(
                        title = categoryTitle(detailCategory),
                        onBack = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            stopAllPreviews()
                            activeMobileCategory = null
                        },
                        trailingAction = when (detailCategory) {
                            SettingsCategory.HEALTH -> {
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
                                selectedPriorityTier = selectedPriorityTier,
                                onSelectPriorityTier = { selectedPriorityTier = it },
                                onFixCheck = onFixCheck,
                                onRefreshHealth = onRefreshHealth,
                                onUpdateTierDefault = onUpdateTierDefault,
                                onUpdateTierDefaultSilent = applySilentTierUpdate,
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
        val railWidth = when {
            adaptive.isCompactLandscape -> 212.dp
            adaptive.contentWidthDp < 780 -> 236.dp
            else -> 288.dp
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    SETTINGS_GROUPS.forEach { group ->
                        item(key = "rail_hdr_${group.label}") {
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelSmallEmphasized,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 2.dp)
                            )
                        }

                        items(group.categories, key = { it.name }) { category ->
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
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(itemBg)
                                    .semantics {
                                        role = Role.Tab
                                        selected = isSelected
                                    }
                                    .clickable {
                                        if (!isSelected) {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            stopAllPreviews()
                                            selectRailCategory(category)
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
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
                                        text = if (adaptive.isCompactLandscape) category.shortLabel else categoryTitle(category),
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
                                Text(
                                    text = categoryTitle(activeCategory),
                                    style = MaterialTheme.typography.headlineSmallEmphasized,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (activeCategory == SettingsCategory.HEALTH) {
                                    IconButton(
                                        onClick = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRefreshHealth()
                                        },
                                        modifier = Modifier.size(44.dp)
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
                            selectedPriorityTier = selectedPriorityTier,
                            onSelectPriorityTier = { selectedPriorityTier = it },
                            onFixCheck = onFixCheck,
                            onRefreshHealth = onRefreshHealth,
                            onUpdateTierDefault = onUpdateTierDefault,
                            onUpdateTierDefaultSilent = applySilentTierUpdate,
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
}

internal fun isHealthEvaluationPending(health: SystemHealthSnapshot): Boolean =
    health.evaluatedAtEpochMs == 0L && health.overallApplicableCount == 0

internal fun resolveHealthTelemetrySubtitle(health: SystemHealthSnapshot): String = when {
    isHealthEvaluationPending(health) -> "Checking device permissions…"
    health.blockingCount > 0 -> "${health.blockingCount} critical fix needed"
    health.warningCount > 0 -> "${health.overallPassedCount}/${health.overallApplicableCount} ready · ${health.warningCount} recommended"
    else -> "${health.overallPassedCount}/${health.overallApplicableCount} checks passing"
}

internal fun fallbackAlarmSoundTitle(uri: String?, storedTitle: String?): String = when {
    uri.isNullOrBlank() || uri == AlarmSoundTokens.SYSTEM_DEFAULT_URI ->
        AlarmSoundTokens.SYSTEM_DEFAULT_TITLE
    uri == AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_URI ->
        AlarmSoundTokens.BUILTIN_CALARM_CLASSIC_TITLE
    !storedTitle.isNullOrBlank() -> storedTitle.trim()
    else -> "Custom Sound"
}

internal fun resolveSoundTelemetrySubtitle(
    isAlarmVolumeMuted: Boolean,
    highUri: String?,
    highTitle: String?,
    veryHighUri: String?,
    veryHighTitle: String?,
    resolveTitle: (uri: String?, storedTitle: String?) -> String = ::fallbackAlarmSoundTitle
): String {
    if (isAlarmVolumeMuted) return "Alarm volume muted"

    val highIsDefault = highUri.isNullOrBlank() || highUri == AlarmSoundTokens.SYSTEM_DEFAULT_URI
    val vhIsDefault = veryHighUri.isNullOrBlank() || veryHighUri == AlarmSoundTokens.SYSTEM_DEFAULT_URI

    val resolvedHigh = resolveTitle(highUri, highTitle).trim()
        .ifBlank { fallbackAlarmSoundTitle(highUri, highTitle) }
    val resolvedVh = resolveTitle(veryHighUri, veryHighTitle).trim()
        .ifBlank { fallbackAlarmSoundTitle(veryHighUri, veryHighTitle) }

    return when {
        resolvedHigh == resolvedVh -> resolvedHigh
        highIsDefault && !vhIsDefault -> "Very High: $resolvedVh"
        !highIsDefault && vhIsDefault -> "High: $resolvedHigh"
        else -> "$resolvedHigh · $resolvedVh"
    }
}

internal fun segmentedRowShape(index: Int, count: Int): RoundedCornerShape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(8.dp)
}

@Composable
private fun ReliabilitySummaryBanner(
    isPending: Boolean,
    passedCount: Int,
    totalCount: Int,
    blockingCount: Int,
    warningCount: Int,
    isAlarmVolumeMuted: Boolean,
    onClick: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val primary = MaterialTheme.colorScheme.primary
    val (bg, fg, icon, headline, detail) = when {
        isPending -> Quintuple(
            MaterialTheme.colorScheme.surfaceContainerHigh,
            primary,
            Icons.Rounded.VerifiedUser,
            "Checking device reliability…",
            "Verifying exact alarms, notifications & background status"
        )
        blockingCount > 0 -> Quintuple(
            semanticColors.statusDangerContainer,
            semanticColors.statusDanger,
            Icons.Rounded.ErrorOutline,
            "$blockingCount required permission${if (blockingCount == 1) "" else "s"} missing",
            "$passedCount of $totalCount checks ready · Tap to fix"
        )
        warningCount > 0 || isAlarmVolumeMuted -> Quintuple(
            semanticColors.statusWarningContainer,
            semanticColors.statusWarning,
            Icons.Rounded.WarningAmber,
            if (isAlarmVolumeMuted) "Alarm volume is muted" else "$warningCount reliability improvement${if (warningCount == 1) "" else "s"}",
            "$passedCount of $totalCount checks ready · Review"
        )
        else -> Quintuple(
            semanticColors.statusSuccessContainer,
            semanticColors.statusSuccess,
            Icons.Rounded.VerifiedUser,
            "All $totalCount reliability checks ready",
            "Exact alarms, background delivery & lock screen active"
        )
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

private data class Quintuple<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E
)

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
            .heightIn(min = 64.dp)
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
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconTint.copy(alpha = if (isLight) 0.13f else 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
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
    selectedPriorityTier: PriorityTier,
    onSelectPriorityTier: (PriorityTier) -> Unit,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onRefreshHealth: () -> Unit,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onUpdateTierDefaultSilent: (TierDefaultProfile) -> Unit,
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
        SettingsCategory.HEALTH -> healthDetailItems(
            state = state,
            onFixCheck = onFixCheck,
            onRefreshHealth = onRefreshHealth
        )

        SettingsCategory.PRIORITIES -> prioritiesDetailItems(
            state = state,
            selectedPriorityTier = selectedPriorityTier,
            onSelectPriorityTier = onSelectPriorityTier,
            onUpdateTierDefault = onUpdateTierDefault,
            onUpdateTierDefaultSilent = onUpdateTierDefaultSilent,
            onPreviewTierAlert = onPreviewTierAlert,
            onPreviewVibration = onPreviewVibration,
            onRecorderTap = onRecorderTap,
            onStopVibrationPreview = onStopVibrationPreview,
            onRefreshHealth = onRefreshHealth,
            onShowMessage = onShowMessage
        )

        SettingsCategory.SOUND -> soundDetailItems(
            state = state,
            onUpdateTierDefault = onUpdateTierDefault,
            onOpenSystemSoundSettings = onOpenSystemSoundSettings,
            onRefreshHealth = onRefreshHealth,
            onShowMessage = onShowMessage
        )

        SettingsCategory.ANTI_IGNORE -> antiIgnoreDetailItems(
            state = state,
            onUpdateTierDefault = onUpdateTierDefault
        )

        SettingsCategory.BACKDROP -> backdropDetailItems(
            state = state,
            onSetBackgroundStyle = onSetBackgroundStyle,
            onSetGradientPreset = onSetGradientPreset,
            onSetThemePolarity = onSetThemePolarity,
            onPickWallpaper = onPickWallpaper,
            onClearWallpaper = onClearWallpaper,
            onSetWallpaperDimAlpha = onSetWallpaperDimAlpha,
            onSetWallpaperUseLightText = onSetWallpaperUseLightText,
            onSetBlurQuality = onSetBlurQuality
        )

        SettingsCategory.ISLAND -> islandDetailItems(
            state = state,
            deviceIslandInfo = deviceIslandInfo,
            canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
            onSetLiveIslandWindow = onSetLiveIslandWindow,
            onTestLiveIsland = onTestLiveIsland,
            onOpenLiveIslandSettings = onOpenLiveIslandSettings
        )

        SettingsCategory.CLOCK -> clockDetailItems(
            state = state,
            onSet24HourClock = onSet24HourClock,
            onSetDefaultDelay = onSetDefaultDelay
        )

        SettingsCategory.UPDATES -> updatesDetailItems(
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
}

private fun LazyListScope.healthDetailItems(
    state: CalarmUiState,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onRefreshHealth: () -> Unit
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
        item(key = "health_passing_header") {
            Text(
                text = "Passing (${passing.size})",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        items(passing, key = { "pass_${it.id.name}" }) { check ->
            DiagnosticCheckRow(
                check = check,
                onFix = { onFixCheck(check) }
            )
        }
    }
}

private fun LazyListScope.prioritiesDetailItems(
    state: CalarmUiState,
    selectedPriorityTier: PriorityTier,
    onSelectPriorityTier: (PriorityTier) -> Unit,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onUpdateTierDefaultSilent: (TierDefaultProfile) -> Unit,
    onPreviewTierAlert: (PriorityTier) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopVibrationPreview: () -> Unit,
    onRefreshHealth: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val selectedProfile = state.prioritySettings.profileFor(selectedPriorityTier)
    val vhConfig = state.prioritySettings.veryHigh.veryHighConfig

    item(key = "priority_tier_selector") {
        SettingsSectionSurface {
            PriorityTierSelector(
                selected = selectedPriorityTier,
                veryHighDismissalMode = vhConfig.dismissalMode,
                onSelect = { tier ->
                    onStopVibrationPreview()
                    onSelectPriorityTier(tier)
                }
            )
        }
    }

    item(key = "priority_pre_reminders") {
        SettingsSectionSurface {
            PreReminderSelector(
                selectedMinutes = selectedProfile.preReminders.leadMinutes,
                defaultMinutes = selectedProfile.preReminders.leadMinutes,
                isOverridden = false,
                liveCountdownEnabled = selectedProfile.preReminders.enableLiveCountdown,
                showLiveCountdownToggle = selectedPriorityTier == PriorityTier.HIGH ||
                    selectedPriorityTier == PriorityTier.VERY_HIGH,
                onMinutesChange = { updated ->
                    onUpdateTierDefault(
                        selectedProfile.copy(
                            preReminders = selectedProfile.preReminders.copy(leadMinutes = updated)
                        )
                    )
                },
                onLiveCountdownChange = { enabled ->
                    onUpdateTierDefault(
                        selectedProfile.copy(
                            preReminders = selectedProfile.preReminders.copy(enableLiveCountdown = enabled)
                        )
                    )
                },
                onResetToDefault = {},
                tier = selectedPriorityTier
            )
        }
    }

    if (selectedPriorityTier == PriorityTier.HIGH || selectedPriorityTier == PriorityTier.VERY_HIGH) {
        item(key = "priority_audio_behavior_${selectedPriorityTier.name}") {
            val tierColors = LocalCalarmColors.current.forTier(selectedPriorityTier)
            SettingsSectionSurface {
                if (selectedPriorityTier == PriorityTier.HIGH) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default alert mode", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = AlertMode.entries,
                            selectedOption = selectedProfile.alertMode,
                            onSelect = { mode ->
                                onUpdateTierDefault(selectedProfile.copy(alertMode = mode))
                            },
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent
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

                    if (selectedProfile.alertMode != AlertMode.VIBRATE_ONLY) {
                        AlarmSoundSelectorRow(
                            title = "Default alarm sound",
                            selectedUri = selectedProfile.ringtoneUri,
                            selectedTitle = selectedProfile.ringtoneTitle,
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent,
                            onSelectSound = { uri, title ->
                                onUpdateTierDefault(
                                    selectedProfile.copy(ringtoneUri = uri, ringtoneTitle = title)
                                )
                            },
                            onError = onShowMessage,
                            onVolumeChanged = onRefreshHealth
                        )

                        SettingsSwitchRow(
                            title = "Gradual volume crescendo",
                            subtitle = "Smoothly ramps High alarm volume over 20s",
                            checked = selectedProfile.crescendoEnabled,
                            accent = tierColors.accent,
                            onAccent = tierColors.onAccent,
                            onCheckedChange = { enabled ->
                                onUpdateTierDefault(selectedProfile.copy(crescendoEnabled = enabled))
                            }
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default High dismiss style", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = DismissChallenge.entries,
                            selectedOption = selectedProfile.highDismissChallenge,
                            onSelect = { challenge ->
                                onUpdateTierDefault(selectedProfile.copy(highDismissChallenge = challenge))
                            },
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent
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
                } else {
                    AlarmSoundSelectorRow(
                        title = "Default alarm sound",
                        selectedUri = selectedProfile.ringtoneUri,
                        selectedTitle = selectedProfile.ringtoneTitle,
                        accentColor = tierColors.accent,
                        onAccentColor = tierColors.onAccent,
                        onSelectSound = { uri, title ->
                            onUpdateTierDefault(
                                selectedProfile.copy(ringtoneUri = uri, ringtoneTitle = title)
                            )
                        },
                        onError = onShowMessage,
                        onVolumeChanged = onRefreshHealth
                    )
                }
            }
        }
    }

    if (selectedPriorityTier != PriorityTier.HIGH || selectedProfile.alertMode != AlertMode.SOUND_ONLY) {
        item(key = "priority_vibration_${selectedPriorityTier.name}") {
            val tierColors = LocalCalarmColors.current.forTier(selectedPriorityTier)
            var pendingProfile by remember(selectedProfile) { mutableStateOf(selectedProfile) }
            SettingsSectionSurface {
                key(selectedPriorityTier) {
                    VariableVibrationDesigner(
                        selectedPattern = selectedProfile.vibrationPattern,
                        profile = selectedProfile.vibrationProfile,
                        accentColor = tierColors.accent,
                        onAccentColor = tierColors.onAccent,
                        onPatternSelected = { pat ->
                            val next = pendingProfile.copy(vibrationPattern = pat)
                            pendingProfile = next
                            onUpdateTierDefault(next)
                        },
                        onProfileChanged = { updatedProfile ->
                            val next = pendingProfile.copy(vibrationProfile = updatedProfile)
                            pendingProfile = next
                            onUpdateTierDefaultSilent(next)
                        },
                        onPreviewPattern = onPreviewVibration,
                        onRecorderTap = onRecorderTap,
                        title = "Default vibration pattern",
                        onStopPreview = onStopVibrationPreview
                    )
                }

                if (selectedPriorityTier == PriorityTier.VERY_HIGH) {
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

    if (selectedPriorityTier != PriorityTier.LOW) {
        item(key = "priority_snooze_${selectedPriorityTier.name}") {
            val tierColors = LocalCalarmColors.current.forTier(selectedPriorityTier)
            SettingsSectionSurface {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default snooze duration", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = listOf(5, 10, 15, 20, 30),
                        selectedOption = selectedProfile.snoozeDurationMin,
                        onSelect = { mins ->
                            onUpdateTierDefault(selectedProfile.copy(snoozeDurationMin = mins))
                        },
                        accentColor = tierColors.accent,
                        onAccentColor = tierColors.onAccent,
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

                if (selectedPriorityTier == PriorityTier.MEDIUM || selectedPriorityTier == PriorityTier.HIGH) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Max snoozes allowed", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = listOf(0, 1, 2, 3, 5),
                            selectedOption = selectedProfile.maxSnoozeCount,
                            onSelect = { maxVal ->
                                onUpdateTierDefault(selectedProfile.copy(maxSnoozeCount = maxVal))
                            },
                            accentColor = tierColors.accent,
                            onAccentColor = tierColors.onAccent,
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
    }

    item(key = "priority_preview_cta") {
        val tierColors = LocalCalarmColors.current.forTier(selectedPriorityTier)
        Button(
            onClick = { onPreviewTierAlert(selectedPriorityTier) },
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
                text = "Preview ${selectedPriorityTier.displayName} Alert",
                style = MaterialTheme.typography.titleMediumEmphasized
            )
        }
    }
}

private fun LazyListScope.soundDetailItems(
    state: CalarmUiState,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onOpenSystemSoundSettings: () -> Unit,
    onRefreshHealth: () -> Unit,
    onShowMessage: (String) -> Unit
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
                text = "Choose default sounds for audible tiers. Individual alarms can override these inside any template.",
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
        SettingsSectionSurface {
            AlarmVolumeControlPanel(
                accentColor = accent,
                onOpenSystemSoundSettings = onOpenSystemSoundSettings,
                onVolumeChanged = onRefreshHealth
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.antiIgnoreDetailItems(
    state: CalarmUiState,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit
) {
    val vhProfile = state.prioritySettings.veryHigh
    val vhConfig = vhProfile.veryHighConfig

    item(key = "anti_ignore_gate") {
        val vhColors = LocalCalarmColors.current.veryHigh
        SettingsSectionSurface(accentRimColor = vhColors.accent.copy(alpha = 0.65f)) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Dismissal gate",
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Very High alerts require deliberate confirmation to stop and disarm re-triggers.",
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
                                onClick = {
                                    onUpdateTierDefault(
                                        vhProfile.copy(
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
                                onUpdateTierDefault(
                                    vhProfile.copy(
                                        veryHighConfig = vhConfig.copy(holdDurationSeconds = secs)
                                    )
                                )
                            },
                            accentColor = vhColors.accent,
                            onAccentColor = vhColors.onAccent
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
                                onUpdateTierDefault(
                                    vhProfile.copy(
                                        veryHighConfig = vhConfig.copy(mathProblemCount = count)
                                    )
                                )
                            },
                            accentColor = vhColors.accent,
                            onAccentColor = vhColors.onAccent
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
                                onUpdateTierDefault(
                                    vhProfile.copy(
                                        veryHighConfig = vhConfig.copy(patternNodeCount = count)
                                    )
                                )
                            },
                            accentColor = vhColors.accent,
                            onAccentColor = vhColors.onAccent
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
                                        onUpdateTierDefault(
                                            vhProfile.copy(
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

    item(key = "anti_ignore_escalation") {
        val vhColors = LocalCalarmColors.current.veryHigh
        SettingsSectionSurface {
            Text(
                text = "Escalation & Safety Net",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Escalation delay before Stage 2", style = MaterialTheme.typography.labelLargeEmphasized)
                ExpressiveConnectedButtonGroup(
                    options = listOf(15, 30, 60),
                    selectedOption = vhConfig.escalationDelaySeconds,
                    onSelect = { secs ->
                        onUpdateTierDefault(
                            vhProfile.copy(
                                veryHighConfig = vhConfig.copy(escalationDelaySeconds = secs)
                            )
                        )
                    },
                    accentColor = vhColors.accent,
                    onAccentColor = vhColors.onAccent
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
                        onUpdateTierDefault(vhProfile.copy(veryHighConfig = updated))
                    },
                    accentColor = vhColors.accent,
                    onAccentColor = vhColors.onAccent,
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
                            onUpdateTierDefault(
                                vhProfile.copy(
                                    veryHighConfig = vhConfig.copy(safetyNetMaxRetriggers = maxVal)
                                )
                            )
                        },
                        accentColor = vhColors.accent,
                        onAccentColor = vhColors.onAccent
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
        }
    }

    item(key = "anti_ignore_overrides") {
        val vhColors = LocalCalarmColors.current.veryHigh
        SettingsSectionSurface {
            Text(
                text = "System overrides",
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            SettingsSwitchRow(
                title = "Boost alarm volume during escalation",
                subtitle = "Temporarily raises low system alarm volume and restores it afterward",
                checked = vhConfig.boostSystemAlarmStream,
                accent = vhColors.accent,
                onAccent = vhColors.onAccent,
                onCheckedChange = { checked ->
                    onUpdateTierDefault(
                        vhProfile.copy(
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
                    onUpdateTierDefault(
                        vhProfile.copy(
                            veryHighConfig = vhConfig.copy(bypassDndWhenPermitted = checked)
                        )
                    )
                }
            )
        }
    }
}

private fun LazyListScope.backdropDetailItems(
    state: CalarmUiState,
    onSetBackgroundStyle: (BackgroundStyle) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetThemePolarity: (ThemePolarity) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperUseLightText: (Boolean) -> Unit,
    onSetBlurQuality: (BlurQuality) -> Unit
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
}

private fun LazyListScope.islandDetailItems(
    state: CalarmUiState,
    deviceIslandInfo: DeviceIslandInfo,
    canPostPromotedLiveUpdates: Boolean,
    onSetLiveIslandWindow: (LiveIslandWindow) -> Unit,
    onTestLiveIsland: () -> Unit,
    onOpenLiveIslandSettings: () -> Unit
) {
    item(key = "island_status") {
        val semanticColors = LocalCalarmColors.current
        val isLight = LocalIsLightTheme.current
        val adaptedAccent = MaterialTheme.colorScheme.primary.adaptForTextOnSurface(isLight)

        SettingsSectionSurface {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(deviceIslandInfo.featureName, style = MaterialTheme.typography.titleMediumEmphasized)
                    Text(
                        text = deviceIslandInfo.osName,
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = adaptedAccent
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (canPostPromotedLiveUpdates) semanticColors.statusSuccessContainer
                            else semanticColors.statusDangerContainer
                        )
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (canPostPromotedLiveUpdates) "Ready" else "Allow in OS",
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = if (canPostPromotedLiveUpdates) {
                            semanticColors.onStatusSuccessContainer
                        } else {
                            semanticColors.onStatusDangerContainer
                        }
                    )
                }
            }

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
        }
    }

    item(key = "island_controls") {
        val prefs = state.preferences
        val accent = MaterialTheme.colorScheme.primary
        val onAccent = accent.accessibleInkColor()

        SettingsSectionSurface {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("When to show live countdown capsule", style = MaterialTheme.typography.labelLargeEmphasized)
                ExpressiveConnectedButtonGroup(
                    options = LiveIslandWindow.entries,
                    selectedOption = prefs.liveIslandWindow,
                    onSelect = onSetLiveIslandWindow,
                    accentColor = accent,
                    onAccentColor = onAccent,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                ) { window, isSelected ->
                    val shortLabel = when (window) {
                        LiveIslandWindow.OFF -> "Off"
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
                        maxLines = 1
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

private fun LazyListScope.clockDetailItems(
    state: CalarmUiState,
    onSet24HourClock: (Boolean) -> Unit,
    onSetDefaultDelay: (Int) -> Unit
) {
    item(key = "clock_defaults") {
        val prefs = state.preferences
        val accent = MaterialTheme.colorScheme.primary
        val onAccent = accent.accessibleInkColor()

        SettingsSectionSurface {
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
                    Text("GitHub Releases", style = MaterialTheme.typography.titleMediumEmphasized)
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

    item(key = "updates_about") {
        AboutCalarmCard()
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
    modifier: Modifier = Modifier
) {
    val vhColors = LocalCalarmColors.current.veryHigh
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
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .clickable { onCheckedChange(!checked) }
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
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccent,
                checkedTrackColor = accent
            )
        )
    }
}
