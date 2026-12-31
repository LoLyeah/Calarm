package dev.calarm.app.ui.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.rounded.OpenInNew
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.calarm.app.BuildConfig
import dev.calarm.app.domain.diagnostics.DiagnosticCheck
import dev.calarm.app.domain.diagnostics.DiagnosticCheckStatus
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
import dev.calarm.app.ui.components.ExpressiveConnectedButtonGroup
import dev.calarm.app.ui.components.GlassSurfaceRole
import dev.calarm.app.ui.components.LiquidGlassSurface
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
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class SettingsCategory(
    val title: String,
    val shortLabel: String,
    val icon: ImageVector
) {
    HEALTH("Permission & Reliability", "Health", Icons.Rounded.VerifiedUser),
    PRIORITIES("Priority Defaults", "Priorities", Icons.Rounded.Tune),
    ANTI_IGNORE("Anti-Ignore & Gates", "Anti-Ignore", Icons.Rounded.Shield),
    BACKDROP("Backdrop & Glass", "Backdrop", Icons.Rounded.Palette),
    ISLAND("Live Capsule", "Island", Icons.Rounded.SmartButton),
    CLOCK("Clock & Delay", "Clock", Icons.Rounded.Schedule),
    UPDATES("App Updates", "Updates", Icons.Rounded.SystemUpdate)
}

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
    onUpdateTierDefaultSilent: ((TierDefaultProfile) -> Unit)? = null
) {
    val prefs = state.preferences
    val health = state.systemHealth
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val adaptive = LocalCalarmAdaptive.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()
    val bottomClearance = LocalBottomChromePadding.current

    var selectedCategory by rememberSaveable { mutableStateOf(SettingsCategory.HEALTH) }
    var selectedPriorityTier by rememberSaveable { mutableStateOf(PriorityTier.HIGH) }

    val selectedProfile = state.prioritySettings.profileFor(selectedPriorityTier)
    val vhProfile = state.prioritySettings.veryHigh
    val vhConfig = vhProfile.veryHighConfig

    val updateTelemetry = when (updateState) {
        is AppUpdateState.Checking -> "Checking…"
        is AppUpdateState.UpdateAvailable -> "v${updateState.release.versionName} New"
        is AppUpdateState.Downloading -> "${(updateState.progress * 100f).roundToInt()}%"
        is AppUpdateState.ReadyToInstall -> "Ready"
        is AppUpdateState.UpToDate -> "Up to date"
        is AppUpdateState.Error -> "Retry"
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

    fun categoryTelemetry(category: SettingsCategory): String = when (category) {
        SettingsCategory.HEALTH -> "${health.overallPassedCount}/${health.overallApplicableCount} Ready"
        SettingsCategory.PRIORITIES -> "${selectedPriorityTier.displayName} · ${selectedProfile.vibrationPattern.displayName}"
        SettingsCategory.ANTI_IGNORE -> vhConfig.dismissalMode.displayName
        SettingsCategory.BACKDROP -> backdropShortTag
        SettingsCategory.ISLAND -> if (canPostPromotedLiveUpdates) prefs.liveIslandWindow.displayName else "Allow in OS"
        SettingsCategory.CLOCK -> "${if (prefs.use24HourClock) "24h" else "12h"} · +${prefs.defaultQuickDelayMinutes}m"
        SettingsCategory.UPDATES -> updateTelemetry
    }

    fun categoryAlertTint(category: SettingsCategory): Color? = when (category) {
        SettingsCategory.HEALTH -> when {
            health.blockingCount > 0 -> semanticColors.statusDanger
            health.warningCount > 0 -> semanticColors.statusWarning
            else -> semanticColors.statusSuccess
        }
        SettingsCategory.ISLAND -> if (!canPostPromotedLiveUpdates) semanticColors.statusWarning else null
        SettingsCategory.UPDATES -> when (updateState) {
            is AppUpdateState.UpdateAvailable -> adaptedAccent
            is AppUpdateState.ReadyToInstall -> semanticColors.statusSuccess
            is AppUpdateState.Error -> semanticColors.statusWarning
            else -> null
        }
        else -> null
    }

    val applySilentTierUpdate: (TierDefaultProfile) -> Unit = { updated ->
        if (onUpdateTierDefaultSilent != null) {
            onUpdateTierDefaultSilent(updated)
        } else {
            onUpdateTierDefault(updated)
        }
    }

    if (adaptive.isCompactPortrait || adaptive.contentWidthDp < 620) {
        val listState = rememberLazyListState()
        val pillRowState = rememberLazyListState()
        val scope = rememberCoroutineScope()
        val categories = SettingsCategory.entries

        val activeVisibleCategory by remember {
            derivedStateOf {
                val index = listState.firstVisibleItemIndex.coerceIn(0, categories.lastIndex)
                categories[index]
            }
        }

        LaunchedEffect(activeVisibleCategory) {
            pillRowState.animateScrollToItem(activeVisibleCategory.ordinal)
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLargeEmphasized,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val readyBg = when {
                    health.blockingCount > 0 -> semanticColors.statusDangerContainer
                    health.warningCount > 0 -> semanticColors.statusWarningContainer
                    else -> semanticColors.statusSuccessContainer
                }
                val readyFg = when {
                    health.blockingCount > 0 -> semanticColors.statusDanger
                    health.warningCount > 0 -> semanticColors.statusWarning
                    else -> semanticColors.statusSuccess
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(readyBg)
                        .clickable {
                            scope.launch { listState.animateScrollToItem(SettingsCategory.HEALTH.ordinal) }
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${health.overallPassedCount}/${health.overallApplicableCount} Ready",
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        color = readyFg
                    )
                }
            }

            val haptics = LocalHapticFeedback.current
            val pillColorSpec = calarmFastEffectsSpec<Color>()
            LazyRow(
                state = pillRowState,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(categories, key = { it.name }) { category ->
                    val isActive = category == activeVisibleCategory
                    val dotTint = categoryAlertTint(category)
                    val chipBg by animateColorAsState(
                        targetValue = if (isActive) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        animationSpec = pillColorSpec,
                        label = "settingsPillBg"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isActive) accent else semanticColors.hairlineBorder,
                        animationSpec = pillColorSpec,
                        label = "settingsPillBorder"
                    )
                    val chipIconTint by animateColorAsState(
                        targetValue = if (isActive) onAccent else adaptedAccent,
                        animationSpec = pillColorSpec,
                        label = "settingsPillIconTint"
                    )
                    val chipTextColor by animateColorAsState(
                        targetValue = if (isActive) onAccent else MaterialTheme.colorScheme.onSurface,
                        animationSpec = pillColorSpec,
                        label = "settingsPillTextColor"
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(chipBg)
                            .border(
                                width = 0.75.dp,
                                color = chipBorder,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .semantics {
                                role = Role.Tab
                                selected = isActive
                            }
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch { listState.animateScrollToItem(category.ordinal) }
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = chipIconTint,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = category.shortLabel,
                            style = if (isActive) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = chipTextColor,
                            maxLines = 1
                        )
                        if (dotTint != null && !isActive) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotTint)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomClearance),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                item(key = SettingsCategory.HEALTH.name) {
                    PermissionHealthCard(
                        state = state,
                        onFixCheck = onFixCheck,
                        onRefreshHealth = onRefreshHealth
                    )
                }
                item(key = SettingsCategory.PRIORITIES.name) {
                    PriorityDefaultsCard(
                        state = state,
                        selectedPriorityTier = selectedPriorityTier,
                        onSelectPriorityTier = { selectedPriorityTier = it },
                        onUpdateTierDefault = onUpdateTierDefault,
                        onUpdateTierDefaultSilent = applySilentTierUpdate,
                        onPreviewTierAlert = onPreviewTierAlert,
                        onPreviewVibration = onPreviewVibration,
                        onRecorderTap = onRecorderTap,
                        onStopVibrationPreview = onStopVibrationPreview
                    )
                }
                item(key = SettingsCategory.ANTI_IGNORE.name) {
                    AntiIgnoreCard(
                        state = state,
                        onUpdateTierDefault = onUpdateTierDefault
                    )
                }
                item(key = SettingsCategory.BACKDROP.name) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        BackdropContrastCard(
                            state = state,
                            onSetBackgroundStyle = onSetBackgroundStyle,
                            onSetGradientPreset = onSetGradientPreset,
                            onSetThemePolarity = onSetThemePolarity,
                            onPickWallpaper = onPickWallpaper,
                            onClearWallpaper = onClearWallpaper,
                            onSetWallpaperDimAlpha = onSetWallpaperDimAlpha,
                            onSetWallpaperUseLightText = onSetWallpaperUseLightText
                        )
                        LiquidGlassQualityCard(
                            state = state,
                            onSetBlurQuality = onSetBlurQuality
                        )
                    }
                }
                item(key = SettingsCategory.ISLAND.name) {
                    LiveIslandCard(
                        state = state,
                        deviceIslandInfo = deviceIslandInfo,
                        canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
                        onSetLiveIslandWindow = onSetLiveIslandWindow,
                        onTestLiveIsland = onTestLiveIsland,
                        onOpenLiveIslandSettings = onOpenLiveIslandSettings
                    )
                }
                item(key = SettingsCategory.CLOCK.name) {
                    ClockDefaultsCard(
                        state = state,
                        onSet24HourClock = onSet24HourClock,
                        onSetDefaultDelay = onSetDefaultDelay
                    )
                }
                item(key = SettingsCategory.UPDATES.name) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        AppUpdatesCard(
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
                        AboutCalarmCard()
                    }
                }
            }
            }
        }
    } else {
        val railWidth = when {
            adaptive.isCompactLandscape -> 200.dp
            adaptive.contentWidthDp < 780 -> 224.dp
            else -> 284.dp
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
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }

                    items(SettingsCategory.entries, key = { it.name }) { category ->
                        val haptics = LocalHapticFeedback.current
                        val railColorSpec = calarmFastEffectsSpec<Color>()
                        val isSelected = category == selectedCategory
                        val telemetry = categoryTelemetry(category)
                        val alertTint = categoryAlertTint(category)
                        val itemBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                accent.copy(alpha = if (isLight) 0.16f else 0.24f)
                            } else {
                                Color.Transparent
                            },
                            animationSpec = railColorSpec,
                            label = "settingsRailBg"
                        )
                        val itemBorder by animateColorAsState(
                            targetValue = if (isSelected) adaptedAccent.copy(alpha = 0.55f) else Color.Transparent,
                            animationSpec = railColorSpec,
                            label = "settingsRailBorder"
                        )
                        val badgeBg by animateColorAsState(
                            targetValue = if (isSelected) accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                            animationSpec = railColorSpec,
                            label = "settingsRailIconBg"
                        )
                        val badgeTint by animateColorAsState(
                            targetValue = if (isSelected) onAccent else adaptedAccent,
                            animationSpec = railColorSpec,
                            label = "settingsRailIconTint"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(itemBg)
                                .border(
                                    width = 1.dp,
                                    color = itemBorder,
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .semantics {
                                    role = Role.Tab
                                    selected = isSelected
                                }
                                .clickable {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = category
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(12.dp))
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
                                    color = alertTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (alertTint != null) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(alertTint)
                                )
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
                    targetState = selectedCategory,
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
                        when (activeCategory) {
                            SettingsCategory.HEALTH -> {
                                item(key = "detail_health") {
                                    PermissionHealthCard(
                                        state = state,
                                        onFixCheck = onFixCheck,
                                        onRefreshHealth = onRefreshHealth
                                    )
                                }
                            }

                            SettingsCategory.PRIORITIES -> {
                                item(key = "detail_priorities") {
                                    PriorityDefaultsCard(
                                        state = state,
                                        selectedPriorityTier = selectedPriorityTier,
                                        onSelectPriorityTier = { selectedPriorityTier = it },
                                        onUpdateTierDefault = onUpdateTierDefault,
                                        onUpdateTierDefaultSilent = applySilentTierUpdate,
                                        onPreviewTierAlert = onPreviewTierAlert,
                                        onPreviewVibration = onPreviewVibration,
                                        onRecorderTap = onRecorderTap,
                                        onStopVibrationPreview = onStopVibrationPreview
                                    )
                                }
                            }

                            SettingsCategory.ANTI_IGNORE -> {
                                item(key = "detail_anti_ignore") {
                                    AntiIgnoreCard(
                                        state = state,
                                        onUpdateTierDefault = onUpdateTierDefault
                                    )
                                }
                            }

                            SettingsCategory.BACKDROP -> {
                                item(key = "detail_backdrop") {
                                    BackdropContrastCard(
                                        state = state,
                                        onSetBackgroundStyle = onSetBackgroundStyle,
                                        onSetGradientPreset = onSetGradientPreset,
                                        onSetThemePolarity = onSetThemePolarity,
                                        onPickWallpaper = onPickWallpaper,
                                        onClearWallpaper = onClearWallpaper,
                                        onSetWallpaperDimAlpha = onSetWallpaperDimAlpha,
                                        onSetWallpaperUseLightText = onSetWallpaperUseLightText
                                    )
                                }
                                item(key = "detail_glass_quality") {
                                    LiquidGlassQualityCard(
                                        state = state,
                                        onSetBlurQuality = onSetBlurQuality
                                    )
                                }
                            }

                            SettingsCategory.ISLAND -> {
                                item(key = "detail_island") {
                                    LiveIslandCard(
                                        state = state,
                                        deviceIslandInfo = deviceIslandInfo,
                                        canPostPromotedLiveUpdates = canPostPromotedLiveUpdates,
                                        onSetLiveIslandWindow = onSetLiveIslandWindow,
                                        onTestLiveIsland = onTestLiveIsland,
                                        onOpenLiveIslandSettings = onOpenLiveIslandSettings
                                    )
                                }
                            }

                            SettingsCategory.CLOCK -> {
                                item(key = "detail_clock") {
                                    ClockDefaultsCard(
                                        state = state,
                                        onSet24HourClock = onSet24HourClock,
                                        onSetDefaultDelay = onSetDefaultDelay
                                    )
                                }
                            }

                            SettingsCategory.UPDATES -> {
                                item(key = "detail_updates") {
                                    AppUpdatesCard(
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
                                item(key = "detail_about") {
                                    AboutCalarmCard()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionHealthCard(
    state: CalarmUiState,
    onFixCheck: (DiagnosticCheck) -> Unit,
    onRefreshHealth: () -> Unit
) {
    val health = state.systemHealth
    val semanticColors = LocalCalarmColors.current
    val applicableChecks = health.checks.filter { it.status != DiagnosticCheckStatus.NOT_APPLICABLE }
    val readyBadgeBg = when {
        health.blockingCount > 0 -> semanticColors.statusDangerContainer
        health.warningCount > 0 -> semanticColors.statusWarningContainer
        else -> semanticColors.statusSuccessContainer
    }
    val readyBadgeFg = when {
        health.blockingCount > 0 -> semanticColors.statusDanger
        health.warningCount > 0 -> semanticColors.statusWarning
        else -> semanticColors.statusSuccess
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD,
        accentRimColor = if (health.blockingCount > 0) semanticColors.statusDanger else null
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = readyBadgeFg
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Permission & Reliability",
                        style = MaterialTheme.typography.titleLargeEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(readyBadgeBg)
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "${health.overallPassedCount}/${health.overallApplicableCount} Ready",
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = readyBadgeFg
                        )
                    }

                    IconButton(
                        onClick = onRefreshHealth,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh permission diagnostics",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            applicableChecks.forEach { check ->
                DiagnosticCheckRow(
                    check = check,
                    onFix = { onFixCheck(check) }
                )
            }
        }
    }
}

@Composable
private fun PriorityDefaultsCard(
    state: CalarmUiState,
    selectedPriorityTier: PriorityTier,
    onSelectPriorityTier: (PriorityTier) -> Unit,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit,
    onUpdateTierDefaultSilent: (TierDefaultProfile) -> Unit,
    onPreviewTierAlert: (PriorityTier) -> Unit,
    onPreviewVibration: (VibrationPattern, VariableVibrationProfile) -> Unit,
    onRecorderTap: (VariableVibrationProfile) -> Unit,
    onStopVibrationPreview: () -> Unit
) {
    val semanticColors = LocalCalarmColors.current
    val selectedProfile = state.prioritySettings.profileFor(selectedPriorityTier)
    var pendingProfile by remember(selectedProfile) { mutableStateOf(selectedProfile) }
    val selectedTierColors = semanticColors.forTier(selectedPriorityTier)
    val vhConfig = state.prioritySettings.veryHigh.veryHighConfig

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Tune, contentDescription = null, tint = selectedTierColors.accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Priority Defaults & Pre-Reminders",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
            }

            PriorityTierSelector(
                selected = selectedPriorityTier,
                veryHighDismissalMode = vhConfig.dismissalMode,
                onSelect = onSelectPriorityTier
            )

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

            if (selectedPriorityTier == PriorityTier.HIGH) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Default alert mode", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = AlertMode.entries,
                        selectedOption = selectedProfile.alertMode,
                        onSelect = { mode ->
                            onUpdateTierDefault(selectedProfile.copy(alertMode = mode))
                        },
                        accentColor = selectedTierColors.accent,
                        onAccentColor = selectedTierColors.onAccent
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
                    SettingsSwitchRow(
                        title = "Gradual volume crescendo",
                        subtitle = "Smoothly ramps High alarm volume over 20s",
                        checked = selectedProfile.crescendoEnabled,
                        accent = selectedTierColors.accent,
                        onAccent = selectedTierColors.onAccent,
                        onCheckedChange = { enabled ->
                            onUpdateTierDefault(selectedProfile.copy(crescendoEnabled = enabled))
                        }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Default High dismiss style", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = DismissChallenge.entries,
                        selectedOption = selectedProfile.highDismissChallenge,
                        onSelect = { challenge ->
                            onUpdateTierDefault(selectedProfile.copy(highDismissChallenge = challenge))
                        },
                        accentColor = selectedTierColors.accent,
                        onAccentColor = selectedTierColors.onAccent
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

            if (selectedPriorityTier != PriorityTier.HIGH || selectedProfile.alertMode != AlertMode.SOUND_ONLY) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    key(selectedPriorityTier) {
                        VariableVibrationDesigner(
                            selectedPattern = selectedProfile.vibrationPattern,
                            profile = selectedProfile.vibrationProfile,
                            accentColor = selectedTierColors.accent,
                            onAccentColor = selectedTierColors.onAccent,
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
                                .background(selectedTierColors.container.copy(alpha = 0.65f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = selectedTierColors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Stage 2 escalation overrides to maximum urgency pulse",
                                style = MaterialTheme.typography.labelMedium,
                                color = selectedTierColors.onContainer
                            )
                        }
                    }
                }
            }

            if (selectedPriorityTier != PriorityTier.LOW) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Default snooze duration", style = MaterialTheme.typography.labelLargeEmphasized)
                    ExpressiveConnectedButtonGroup(
                        options = listOf(5, 10, 15, 20, 30),
                        selectedOption = selectedProfile.snoozeDurationMin,
                        onSelect = { mins ->
                            onUpdateTierDefault(selectedProfile.copy(snoozeDurationMin = mins))
                        },
                        accentColor = selectedTierColors.accent,
                        onAccentColor = selectedTierColors.onAccent,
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Max snoozes allowed", style = MaterialTheme.typography.labelLargeEmphasized)
                        ExpressiveConnectedButtonGroup(
                            options = listOf(0, 1, 2, 3, 5),
                            selectedOption = selectedProfile.maxSnoozeCount,
                            onSelect = { maxVal ->
                                onUpdateTierDefault(selectedProfile.copy(maxSnoozeCount = maxVal))
                            },
                            accentColor = selectedTierColors.accent,
                            onAccentColor = selectedTierColors.onAccent,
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

            Button(
                onClick = { onPreviewTierAlert(selectedPriorityTier) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = selectedTierColors.accent,
                    contentColor = selectedTierColors.onAccent
                )
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Preview ${selectedPriorityTier.displayName} Alert",
                    style = MaterialTheme.typography.labelLargeEmphasized
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AntiIgnoreCard(
    state: CalarmUiState,
    onUpdateTierDefault: (TierDefaultProfile) -> Unit
) {
    val vhProfile = state.prioritySettings.veryHigh
    val vhConfig = vhProfile.veryHighConfig
    val vhColors = LocalCalarmColors.current.veryHigh

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD,
        accentRimColor = vhColors.accent
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = vhColors.accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Very High Anti-Ignore & Dismissal",
                    style = MaterialTheme.typography.titleLargeEmphasized
                )
            }

            Text(
                text = "Dismissal gate",
                style = MaterialTheme.typography.labelLargeEmphasized,
                color = MaterialTheme.colorScheme.onSurface
            )

            val modeRows = VeryHighDismissalMode.entries.chunked(2)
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

            SettingsSwitchRow(
                title = "Boost alarm volume during escalation",
                subtitle = "Temporarily raises low system alarm stream volume and restores it afterward",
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
                title = "Bypass DND when permitted",
                subtitle = "Breaks through Do Not Disturb when Android policy access is granted",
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

@Composable
private fun BackdropContrastCard(
    state: CalarmUiState,
    onSetBackgroundStyle: (BackgroundStyle) -> Unit,
    onSetGradientPreset: (GradientPreset) -> Unit,
    onSetThemePolarity: (ThemePolarity) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetWallpaperUseLightText: (Boolean) -> Unit
) {
    val prefs = state.preferences
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()

    var localWallpaperDim by remember(prefs.wallpaperDimAlpha) {
        mutableFloatStateOf(prefs.wallpaperDimAlpha)
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = adaptedAccent)
                Spacer(Modifier.width(8.dp))
                Text("Backdrop & Contrast", style = MaterialTheme.typography.titleLargeEmphasized)
            }

            val topStyles = listOf(
                BackgroundStyle.MATERIAL_DYNAMIC,
                BackgroundStyle.PURE_BLACK,
                BackgroundStyle.PURE_WHITE
            )
            val bottomStyles = listOf(
                BackgroundStyle.GRADIENT,
                BackgroundStyle.TEMPLATE_TONAL,
                BackgroundStyle.CUSTOM_WALLPAPER
            )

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
                            items(GradientPreset.entries) { preset ->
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
private fun LiquidGlassQualityCard(
    state: CalarmUiState,
    onSetBlurQuality: (BlurQuality) -> Unit
) {
    val prefs = state.preferences
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = adaptedAccent)
                Spacer(Modifier.width(8.dp))
                Text("Liquid Glass Surface", style = MaterialTheme.typography.titleLargeEmphasized)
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

@Composable
private fun LiveIslandCard(
    state: CalarmUiState,
    deviceIslandInfo: DeviceIslandInfo,
    canPostPromotedLiveUpdates: Boolean,
    onSetLiveIslandWindow: (LiveIslandWindow) -> Unit,
    onTestLiveIsland: () -> Unit,
    onOpenLiveIslandSettings: () -> Unit
) {
    val prefs = state.preferences
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SmartButton, contentDescription = null, tint = adaptedAccent)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(deviceIslandInfo.featureName, style = MaterialTheme.typography.titleLargeEmphasized)
                        Text(
                            deviceIslandInfo.osName,
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = adaptedAccent
                        )
                    }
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

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

@Composable
private fun ClockDefaultsCard(
    state: CalarmUiState,
    onSet24HourClock: (Boolean) -> Unit,
    onSetDefaultDelay: (Int) -> Unit
) {
    val prefs = state.preferences
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = adaptedAccent)
                Spacer(Modifier.width(8.dp))
                Text("Clock & Quick Delay Defaults", style = MaterialTheme.typography.titleLargeEmphasized)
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
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppUpdatesCard(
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
            "Last checked ${dt.format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))}"
        }
    }

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        role = GlassSurfaceRole.CARD,
        accentRimColor = if (updateState is AppUpdateState.UpdateAvailable || updateState is AppUpdateState.ReadyToInstall) {
            accent
        } else {
            null
        }
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = adaptedAccent)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text("App Updates", style = MaterialTheme.typography.titleLargeEmphasized)
                        Text(
                            text = lastCheckedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Releases")
                }
            }
        }
    }
}

@Composable
private fun AboutCalarmCard() {
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)

    LiquidGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        role = GlassSurfaceRole.SUBTLE
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.16f)),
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
                    text = "Free & Open Source · GNU GPL v3.0 · Liquid Glass × Material 3 Expressive",
                    style = MaterialTheme.typography.bodyMedium,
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
    val (statusIcon, statusTint, rowContainer) = when (check.status) {
        DiagnosticCheckStatus.OK -> Triple(
            Icons.Rounded.CheckCircle,
            semanticColors.statusSuccess,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
        )
        DiagnosticCheckStatus.WARNING -> Triple(
            Icons.Rounded.WarningAmber,
            semanticColors.statusWarning,
            semanticColors.statusWarningContainer.copy(alpha = 0.55f)
        )
        DiagnosticCheckStatus.BLOCKING -> Triple(
            Icons.Rounded.ErrorOutline,
            semanticColors.statusDanger,
            semanticColors.statusDangerContainer.copy(alpha = 0.65f)
        )
        DiagnosticCheckStatus.NOT_APPLICABLE -> Triple(
            Icons.Rounded.CheckCircle,
            semanticColors.inkMuted,
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.03f)
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(rowContainer)
            .border(
                width = 1.dp,
                color = if (check.status == DiagnosticCheckStatus.OK) {
                    semanticColors.hairlineBorder
                } else {
                    statusTint.copy(alpha = 0.35f)
                },
                shape = RoundedCornerShape(18.dp)
            )
            .clickable(enabled = check.status != DiagnosticCheckStatus.OK, onClick = onFix)
            .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    style = MaterialTheme.typography.titleMedium,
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
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (check.affectedTiers.isNotEmpty()) {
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
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
