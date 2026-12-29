package dev.calarm.app.ui.settings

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import dev.calarm.app.ui.components.LiquidGlassSurface
import dev.calarm.app.ui.components.PreReminderSelector
import dev.calarm.app.ui.components.PriorityTierSelector
import dev.calarm.app.ui.components.VariableVibrationDesigner
import dev.calarm.app.ui.components.formatByteSize
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import dev.calarm.app.ui.theme.LocalBottomChromePadding
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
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
    onRecorderTap: (Float) -> Unit,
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
    modifier: Modifier = Modifier
) {
    val prefs = state.preferences
    val health = state.systemHealth
    val semanticColors = LocalCalarmColors.current
    val isLight = LocalIsLightTheme.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()
    val bottomClearance = LocalBottomChromePadding.current

    var selectedPriorityTier by remember { mutableStateOf(PriorityTier.HIGH) }
    val selectedProfile = state.prioritySettings.profileFor(selectedPriorityTier)
    val selectedTierColors = semanticColors.forTier(selectedPriorityTier)

    val vhProfile = state.prioritySettings.veryHigh
    val vhConfig = vhProfile.veryHighConfig
    val vhColors = semanticColors.veryHigh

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
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item(key = "permission_health_dashboard") {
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
                    tintAlpha = 0.60f,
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
                                    style = MaterialTheme.typography.titleLarge,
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
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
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

            item(key = "priority_defaults") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    tintAlpha = 0.58f
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = selectedTierColors.accent)
                            Spacer(Modifier.width(8.dp))
                            Text("Priority Defaults & Pre-Reminders", style = MaterialTheme.typography.titleLarge)
                        }

                        PriorityTierSelector(
                            selected = selectedPriorityTier,
                            veryHighDismissalMode = vhConfig.dismissalMode,
                            onSelect = { selectedPriorityTier = it }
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
                                Text("Default alert mode", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        AlertMode.SOUND_AND_VIBRATE to "Sound + Vibrate",
                                        AlertMode.VIBRATE_ONLY to "Vibrate Only",
                                        AlertMode.SOUND_ONLY to "Sound Only"
                                    ).forEach { (mode, label) ->
                                        ToggleButton(
                                            checked = selectedProfile.alertMode == mode,
                                            onCheckedChange = {
                                                onUpdateTierDefault(selectedProfile.copy(alertMode = mode))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                checkedContainerColor = selectedTierColors.accent,
                                                checkedContentColor = selectedTierColors.onAccent
                                            )
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }

                            if (selectedProfile.alertMode != AlertMode.VIBRATE_ONLY) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                        .clickable {
                                            onUpdateTierDefault(
                                                selectedProfile.copy(crescendoEnabled = !selectedProfile.crescendoEnabled)
                                            )
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Gradual volume crescendo", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "Smoothly ramps High alarm volume over 20s",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Switch(
                                        checked = selectedProfile.crescendoEnabled,
                                        onCheckedChange = { enabled ->
                                            onUpdateTierDefault(selectedProfile.copy(crescendoEnabled = enabled))
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = selectedTierColors.onAccent,
                                            checkedTrackColor = selectedTierColors.accent
                                        )
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Default High dismiss style", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DismissChallenge.entries.forEach { challenge ->
                                        FilterChip(
                                            selected = selectedProfile.highDismissChallenge == challenge,
                                            onClick = {
                                                onUpdateTierDefault(selectedProfile.copy(highDismissChallenge = challenge))
                                            },
                                            label = { Text(challenge.displayName) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                            }
                        }

                        if (selectedPriorityTier != PriorityTier.HIGH || selectedProfile.alertMode != AlertMode.SOUND_ONLY) {
                            VariableVibrationDesigner(
                                selectedPattern = selectedProfile.vibrationPattern,
                                profile = selectedProfile.vibrationProfile,
                                accentColor = selectedTierColors.accent,
                                onAccentColor = selectedTierColors.onAccent,
                                onPatternSelected = { pat ->
                                    onUpdateTierDefault(selectedProfile.copy(vibrationPattern = pat))
                                },
                                onProfileChanged = { updatedProfile ->
                                    onUpdateTierDefault(selectedProfile.copy(vibrationProfile = updatedProfile))
                                },
                                onPreviewPattern = onPreviewVibration,
                                onRecorderTap = onRecorderTap,
                                title = "Default vibration pattern"
                            )
                        }

                        if (selectedPriorityTier != PriorityTier.LOW) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Default snooze duration", style = MaterialTheme.typography.labelLarge)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                                        ToggleButton(
                                            checked = selectedProfile.snoozeDurationMin == mins,
                                            onCheckedChange = {
                                                onUpdateTierDefault(selectedProfile.copy(snoozeDurationMin = mins))
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                checkedContainerColor = selectedTierColors.accent,
                                                checkedContentColor = selectedTierColors.onAccent
                                            )
                                        ) {
                                            Text("${mins}m")
                                        }
                                    }
                                }
                            }

                            if (selectedPriorityTier == PriorityTier.MEDIUM || selectedPriorityTier == PriorityTier.HIGH) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Max snoozes allowed", style = MaterialTheme.typography.labelLarge)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0 to "Unlimited", 1 to "1x", 2 to "2x", 3 to "3x", 5 to "5x").forEach { (maxVal, label) ->
                                            ToggleButton(
                                                checked = selectedProfile.maxSnoozeCount == maxVal,
                                                onCheckedChange = {
                                                    onUpdateTierDefault(selectedProfile.copy(maxSnoozeCount = maxVal))
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                    checkedContainerColor = selectedTierColors.accent,
                                                    checkedContentColor = selectedTierColors.onAccent
                                                )
                                            ) {
                                                Text(label, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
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
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item(key = "very_high_anti_ignore") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    tintAlpha = 0.60f,
                    accentRimColor = vhColors.accent
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Shield, contentDescription = null, tint = vhColors.accent)
                            Spacer(Modifier.width(8.dp))
                            Text("Very High Anti-Ignore & Dismissal", style = MaterialTheme.typography.titleLarge)
                        }

                        Text(
                            text = "Dismissal gate",
                            style = MaterialTheme.typography.labelLarge,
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
                                    Text("Hold duration", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(2, 3, 5).forEach { secs ->
                                            ToggleButton(
                                                checked = vhConfig.holdDurationSeconds == secs,
                                                onCheckedChange = {
                                                    onUpdateTierDefault(
                                                        vhProfile.copy(
                                                            veryHighConfig = vhConfig.copy(holdDurationSeconds = secs)
                                                        )
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                    checkedContainerColor = vhColors.accent,
                                                    checkedContentColor = vhColors.onAccent
                                                )
                                            ) {
                                                Text("${secs}s")
                                            }
                                        }
                                    }
                                }
                            }

                            VeryHighDismissalMode.MATH_CHALLENGE -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Math problems to solve", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(1, 2, 3).forEach { count ->
                                            ToggleButton(
                                                checked = vhConfig.mathProblemCount == count,
                                                onCheckedChange = {
                                                    onUpdateTierDefault(
                                                        vhProfile.copy(
                                                            veryHighConfig = vhConfig.copy(mathProblemCount = count)
                                                        )
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                    checkedContainerColor = vhColors.accent,
                                                    checkedContentColor = vhColors.onAccent
                                                )
                                            ) {
                                                Text("$count")
                                            }
                                        }
                                    }
                                }
                            }

                            VeryHighDismissalMode.PATTERN_CHECK -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Pattern nodes to trace", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(4, 5, 6).forEach { count ->
                                            ToggleButton(
                                                checked = vhConfig.patternNodeCount == count,
                                                onCheckedChange = {
                                                    onUpdateTierDefault(
                                                        vhProfile.copy(
                                                            veryHighConfig = vhConfig.copy(patternNodeCount = count)
                                                        )
                                                    )
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                    checkedContainerColor = vhColors.accent,
                                                    checkedContentColor = vhColors.onAccent
                                                )
                                            ) {
                                                Text("$count nodes")
                                            }
                                        }
                                    }
                                }
                            }

                            VeryHighDismissalMode.TYPE_CONFIRMATION -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Wake confirmation phrase", style = MaterialTheme.typography.labelLarge)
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

                            else -> Unit
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Escalation delay before Stage 2", style = MaterialTheme.typography.labelLarge)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(15, 30, 60).forEach { secs ->
                                    ToggleButton(
                                        checked = vhConfig.escalationDelaySeconds == secs,
                                        onCheckedChange = {
                                            onUpdateTierDefault(
                                                vhProfile.copy(
                                                    veryHighConfig = vhConfig.copy(escalationDelaySeconds = secs)
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = vhColors.accent,
                                            checkedContentColor = vhColors.onAccent
                                        )
                                    ) {
                                        Text("${secs}s")
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Anti-ignore re-trigger interval", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val intervalOptions = listOf(0 to "Off", 3 to "3m", 4 to "4m", 5 to "5m", 10 to "10m")
                                intervalOptions.forEach { (mins, label) ->
                                    val isSelected = if (mins == 0) {
                                        !vhConfig.safetyNetEnabled
                                    } else {
                                        vhConfig.safetyNetEnabled && vhConfig.safetyNetIntervalMinutes == mins
                                    }
                                    ToggleButton(
                                        checked = isSelected,
                                        onCheckedChange = {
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
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = vhColors.accent,
                                            checkedContentColor = vhColors.onAccent
                                        )
                                    ) {
                                        Text(label)
                                    }
                                }
                            }
                        }

                        if (vhConfig.safetyNetEnabled) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Max safety-net re-triggers", style = MaterialTheme.typography.labelLarge)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(3 to "3x", 6 to "6x", 0 to "Until Confirmed").forEach { (maxVal, label) ->
                                        ToggleButton(
                                            checked = vhConfig.safetyNetMaxRetriggers == maxVal,
                                            onCheckedChange = {
                                                onUpdateTierDefault(
                                                    vhProfile.copy(
                                                        veryHighConfig = vhConfig.copy(safetyNetMaxRetriggers = maxVal)
                                                    )
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                checkedContainerColor = vhColors.accent,
                                                checkedContentColor = vhColors.onAccent
                                            )
                                        ) {
                                            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                        }
                                    }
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

            item(key = "backdrop_studio") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    tintAlpha = 0.58f
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Palette, contentDescription = null, tint = adaptedAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Backdrop & Contrast", style = MaterialTheme.typography.titleLarge)
                        }

                        val rows = BackgroundStyle.entries.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                                ) {
                                    pair.forEach { style ->
                                        BackdropStyleTile(
                                            style = style,
                                            selected = prefs.backgroundStyle == style,
                                            accent = accent,
                                            onClick = { onSetBackgroundStyle(style) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        when (prefs.backgroundStyle) {
                            BackgroundStyle.MATERIAL_DYNAMIC, BackgroundStyle.TEMPLATE_TONAL -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Surface polarity", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ThemePolarity.entries.forEach { polarity ->
                                            ToggleButton(
                                                checked = prefs.themePolarity == polarity,
                                                onCheckedChange = { onSetThemePolarity(polarity) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp),
                                                colors = ToggleButtonDefaults.colors(
                                                    containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                                    checkedContainerColor = accent,
                                                    checkedContentColor = onAccent
                                                )
                                            ) {
                                                Text(polarity.displayName, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }

                            BackgroundStyle.GRADIENT -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Studio gradient preset", style = MaterialTheme.typography.labelLarge)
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
                                                if (prefs.customWallpaperPath == null) "Choose Photo" else "Change Photo",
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
                                            Text("Contrast scrim", style = MaterialTheme.typography.labelLarge)
                                            val lowScrim = prefs.wallpaperDimAlpha < 0.25f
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
                                                        "${(prefs.wallpaperDimAlpha * 100).roundToInt()}% · Low scrim"
                                                    } else {
                                                        "${(prefs.wallpaperDimAlpha * 100).roundToInt()}% · Optimal"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (lowScrim) {
                                                        semanticColors.onStatusWarningContainer
                                                    } else {
                                                        semanticColors.onStatusSuccessContainer
                                                    }
                                                )
                                            }
                                        }
                                        Slider(
                                            value = prefs.wallpaperDimAlpha,
                                            onValueChange = onSetWallpaperDimAlpha,
                                            valueRange = 0f..0.80f
                                        )
                                        if (prefs.wallpaperDimAlpha < 0.25f) {
                                            Text(
                                                text = "Increase scrim to at least 25% for stronger legibility over bright or detailed photos.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = semanticColors.statusWarning
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ToggleButton(
                                            checked = prefs.wallpaperUseLightText,
                                            onCheckedChange = { onSetWallpaperUseLightText(true) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                checkedContainerColor = accent,
                                                checkedContentColor = onAccent
                                            )
                                        ) {
                                            Text("Dark Glass / Light Text", style = MaterialTheme.typography.labelSmall)
                                        }
                                        ToggleButton(
                                            checked = !prefs.wallpaperUseLightText,
                                            onCheckedChange = { onSetWallpaperUseLightText(false) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp),
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                checkedContainerColor = accent,
                                                checkedContentColor = onAccent
                                            )
                                        ) {
                                            Text("Bright Glass / Dark Text", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            BackgroundStyle.PURE_BLACK, BackgroundStyle.PURE_WHITE -> Unit
                        }
                    }
                }
            }

            item(key = "live_island") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    tintAlpha = 0.58f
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SmartButton, contentDescription = null, tint = adaptedAccent)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(deviceIslandInfo.featureName, style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        deviceIslandInfo.osName,
                                        style = MaterialTheme.typography.labelSmall,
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
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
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

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("When to show live countdown capsule", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiveIslandWindow.entries.forEach { window ->
                                    ToggleButton(
                                        checked = prefs.liveIslandWindow == window,
                                        onCheckedChange = { onSetLiveIslandWindow(window) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = accent,
                                            checkedContentColor = onAccent
                                        )
                                    ) {
                                        Text(window.displayName, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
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

            item(key = "visual_engine") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    tintAlpha = 0.58f
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = adaptedAccent)
                            Spacer(Modifier.width(8.dp))
                            Text("Liquid Glass Surface", style = MaterialTheme.typography.titleLarge)
                        }

                        BlurQuality.entries.forEach { quality ->
                            val isSelected = prefs.blurQuality == quality
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(18.dp)
                                    )
                                    .semantics {
                                        role = Role.RadioButton
                                        selected = isSelected
                                    }
                                    .clickable { onSetBlurQuality(quality) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(quality.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        quality.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = adaptedAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "alarm_defaults") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(30.dp),
                    tintAlpha = 0.58f
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Clock & Quick Delay Defaults", style = MaterialTheme.typography.titleLarge)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable { onSet24HourClock(!prefs.use24HourClock) },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("24-hour clock", style = MaterialTheme.typography.titleMedium)
                            Switch(
                                checked = prefs.use24HourClock,
                                onCheckedChange = onSet24HourClock
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Default quick delay", style = MaterialTheme.typography.labelLarge)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(5, 10, 15, 30).forEach { mins ->
                                    ToggleButton(
                                        checked = prefs.defaultQuickDelayMinutes == mins,
                                        onCheckedChange = { onSetDefaultDelay(mins) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                                            contentColor = MaterialTheme.colorScheme.onSurface,
                                            checkedContainerColor = accent,
                                            checkedContentColor = onAccent
                                        )
                                    ) {
                                        Text("+${mins}m")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "app_updates") {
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
                    tintAlpha = 0.58f,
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
                                    Text("App Updates", style = MaterialTheme.typography.titleLarge)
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
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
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
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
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
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    if (updateState.totalBytes > 0L) {
                                        LinearWavyProgressIndicator(
                                            progress = { updateState.progress.coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth(),
                                            color = accent
                                        )
                                    } else {
                                        LinearWavyProgressIndicator(
                                            modifier = Modifier.fillMaxWidth(),
                                            color = accent
                                        )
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
                                Text(
                                    text = updateState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = semanticColors.statusWarning
                                )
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
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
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

            item(key = "about") {
                LiquidGlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    tintAlpha = 0.52f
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
                                style = MaterialTheme.typography.titleMedium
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
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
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
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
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
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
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

@Composable
private fun BackdropStyleTile(
    style: BackgroundStyle,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val swatchBrush = when (style) {
        BackgroundStyle.MATERIAL_DYNAMIC -> Brush.linearGradient(
            listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainerHigh)
        )
        BackgroundStyle.PURE_BLACK -> Brush.linearGradient(listOf(Color.Black, Color(0xFF141418)))
        BackgroundStyle.PURE_WHITE -> Brush.linearGradient(listOf(Color.White, Color(0xFFEAEEF6)))
        BackgroundStyle.GRADIENT -> Brush.linearGradient(
            listOf(Color(0xFF0E131D), Color(0xFF1E324B), Color(0xFF152822))
        )
        BackgroundStyle.TEMPLATE_TONAL -> Brush.linearGradient(
            listOf(accent.copy(alpha = 0.45f), MaterialTheme.colorScheme.surfaceContainer)
        )
        BackgroundStyle.CUSTOM_WALLPAPER -> Brush.linearGradient(
            listOf(Color(0xFF394A6D), Color(0xFF526D82), Color(0xFF9DB2BF))
        )
    }

    val rightEdgeColor = when (style) {
        BackgroundStyle.MATERIAL_DYNAMIC -> MaterialTheme.colorScheme.surfaceContainerHigh
        BackgroundStyle.PURE_BLACK -> Color(0xFF141418)
        BackgroundStyle.PURE_WHITE -> Color(0xFFEAEEF6)
        BackgroundStyle.GRADIENT -> Color(0xFF152822)
        BackgroundStyle.TEMPLATE_TONAL -> MaterialTheme.colorScheme.surfaceContainer
        BackgroundStyle.CUSTOM_WALLPAPER -> Color(0xFF9DB2BF)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) accent.copy(alpha = 0.16f)
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(20.dp)
            )
            .semantics {
                role = Role.RadioButton
                this.selected = selected
            }
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(swatchBrush)
                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.CenterEnd
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Selected",
                    tint = rightEdgeColor.accessibleInkColor(),
                    modifier = Modifier
                        .padding(end = 7.dp)
                        .size(18.dp)
                )
            }
        }
        Column {
            Text(
                text = style.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = style.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
