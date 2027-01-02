package dev.calarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.calarm.app.domain.update.AppReleaseInfo
import dev.calarm.app.domain.update.AppUpdateState
import dev.calarm.app.domain.update.AppVersionComparator
import dev.calarm.app.domain.update.ReleaseNoteLine
import dev.calarm.app.domain.update.ReleaseNotesFormatter
import dev.calarm.app.ui.theme.LocalCalarmAdaptive
import dev.calarm.app.ui.theme.LocalCalarmColors
import dev.calarm.app.ui.theme.LocalIsLightTheme
import dev.calarm.app.ui.theme.LocalReducedMotion
import dev.calarm.app.ui.theme.accessibleInkColor
import dev.calarm.app.ui.theme.adaptForTextOnSurface
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateDialog(
    updateState: AppUpdateState,
    onDownload: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (String) -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit,
    onRetryDownload: ((AppReleaseInfo) -> Unit)? = null,
    canRequestPackageInstalls: Boolean = true
) {
    val isDisplayable = updateState is AppUpdateState.Checking ||
        updateState is AppUpdateState.UpdateAvailable ||
        updateState is AppUpdateState.Downloading ||
        updateState is AppUpdateState.ReadyToInstall ||
        updateState is AppUpdateState.Error
    if (!isDisplayable) return

    val adaptive = LocalCalarmAdaptive.current
    val dismissAllowed = updateState !is AppUpdateState.Downloading

    if (adaptive.isExpandedTablet) {
        Dialog(
            onDismissRequest = { if (dismissAllowed) onDismiss() },
            properties = DialogProperties(
                dismissOnBackPress = dismissAllowed,
                dismissOnClickOutside = dismissAllowed,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(32.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        1.dp,
                        LocalCalarmColors.current.hairlineBorder,
                        RoundedCornerShape(32.dp)
                    )
                    .padding(24.dp)
            ) {
                AppUpdateSheetContent(
                    updateState = updateState,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onInstallApk = onInstallApk,
                    onOpenReleasePage = onOpenReleasePage,
                    onSkipVersion = onSkipVersion,
                    onDismiss = onDismiss,
                    onRetryDownload = onRetryDownload,
                    canRequestPackageInstalls = canRequestPackageInstalls
                )
            }
        }
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (dismissAllowed) onDismiss() },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp)
            ) {
                AppUpdateSheetContent(
                    updateState = updateState,
                    onDownload = onDownload,
                    onCancelDownload = onCancelDownload,
                    onInstallApk = onInstallApk,
                    onOpenReleasePage = onOpenReleasePage,
                    onSkipVersion = onSkipVersion,
                    onDismiss = onDismiss,
                    onRetryDownload = onRetryDownload,
                    canRequestPackageInstalls = canRequestPackageInstalls
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppUpdateSheetContent(
    updateState: AppUpdateState,
    onDownload: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (String) -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit,
    onRetryDownload: ((AppReleaseInfo) -> Unit)?,
    canRequestPackageInstalls: Boolean
) {
    val isLight = LocalIsLightTheme.current
    val reducedMotion = LocalReducedMotion.current
    val adaptive = LocalCalarmAdaptive.current
    val semanticColors = LocalCalarmColors.current
    val accent = MaterialTheme.colorScheme.primary
    val adaptedAccent = accent.adaptForTextOnSurface(isLight)
    val onAccent = accent.accessibleInkColor()

    val release: AppReleaseInfo? = when (updateState) {
        is AppUpdateState.UpdateAvailable -> updateState.release
        is AppUpdateState.Downloading -> updateState.release
        is AppUpdateState.ReadyToInstall -> updateState.release
        is AppUpdateState.Error -> updateState.release
        else -> null
    }

    val titleText = when (updateState) {
        is AppUpdateState.Checking -> "Checking Releases"
        is AppUpdateState.Downloading -> "Downloading Update"
        is AppUpdateState.ReadyToInstall -> "Ready to Install"
        is AppUpdateState.Error -> "Update Interrupted"
        else -> "Update Available"
    }

    val headerIcon = when (updateState) {
        is AppUpdateState.ReadyToInstall -> Icons.Rounded.InstallMobile
        is AppUpdateState.Downloading -> Icons.Rounded.Download
        is AppUpdateState.Error -> Icons.Rounded.ErrorOutline
        else -> Icons.Rounded.SystemUpdate
    }

    val badgeTint = when (updateState) {
        is AppUpdateState.ReadyToInstall -> semanticColors.statusSuccess
        is AppUpdateState.Error -> semanticColors.statusWarning
        else -> accent
    }
    val badgeShape = MaterialShapes.SoftBurst.toShape()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(badgeShape)
                    .background(badgeTint.copy(alpha = if (isLight) 0.16f else 0.24f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = badgeTint.adaptForTextOnSurface(isLight),
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "GitHub Releases · LoLyeah/Calarm",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (release != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = if (isLight) 0.12f else 0.18f))
                    .border(0.75.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val versionSummary = if (updateState is AppUpdateState.UpdateAvailable) {
                    "v${AppVersionComparator.normalize(updateState.currentVersion)} → v${release.versionName}"
                } else {
                    "Calarm v${release.versionName}"
                }
                Text(
                    text = versionSummary,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (release.apkSizeBytes > 0L) {
                        Text(
                            text = formatByteSize(release.apkSizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(semanticColors.statusSuccessContainer)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = semanticColors.statusSuccess,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "HTTPS",
                            style = MaterialTheme.typography.labelSmallEmphasized,
                            color = semanticColors.onStatusSuccessContainer
                        )
                    }
                }
            }
        }

        when (updateState) {
            is AppUpdateState.Checking -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (reducedMotion) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = if (isLight) 0.14f else 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = adaptedAccent,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    } else {
                        ContainedLoadingIndicator(
                            containerColor = accent.copy(alpha = if (isLight) 0.14f else 0.22f),
                            indicatorColor = adaptedAccent
                        )
                    }
                    Text(
                        text = "Contacting GitHub Releases…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            is AppUpdateState.Downloading -> {
                val pct = (updateState.progress * 100f).roundToInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.labelLargeEmphasized,
                                color = adaptedAccent
                            )
                            Text(
                                text = "${formatByteSize(updateState.downloadedBytes)} / ${formatByteSize(updateState.totalBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        Text(
                            text = if (updateState.downloadedBytes > 0L) {
                                "Downloaded ${formatByteSize(updateState.downloadedBytes)}…"
                            } else {
                                "Starting secure download…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedButton(
                        onClick = onCancelDownload,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Cancel Download", style = MaterialTheme.typography.labelLargeEmphasized)
                    }
                }
            }

            is AppUpdateState.ReadyToInstall -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "The verified APK package is ready. Tap Install Now to launch the Android package installer.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!canRequestPackageInstalls) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(semanticColors.statusWarningContainer)
                                .border(0.75.dp, semanticColors.statusWarning.copy(alpha = 0.40f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = semanticColors.statusWarning,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "One-time Android permission required: allow Calarm to install updates, then return here and installation resumes automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semanticColors.onStatusWarningContainer
                            )
                        }
                    }

                    Button(
                        onClick = { onInstallApk(updateState.apkPath) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = semanticColors.statusSuccess,
                            contentColor = semanticColors.statusSuccess.accessibleInkColor()
                        )
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (canRequestPackageInstalls) "Install Now" else "Allow & Install",
                            style = MaterialTheme.typography.titleMediumEmphasized
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Later")
                        }
                    }
                }
            }

            is AppUpdateState.UpdateAvailable -> {
                val targetRelease = updateState.release
                val parsedNotes = remember(targetRelease.releaseNotes) {
                    ReleaseNotesFormatter.parse(targetRelease.releaseNotes)
                }

                if (parsedNotes.isNotEmpty()) {
                    ReleaseNotesBlock(
                        lines = parsedNotes,
                        accentColor = adaptedAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = if (adaptive.isCompactLandscape) 120.dp else 220.dp)
                    )
                } else {
                    Text(
                        text = "A new open-source release (${targetRelease.tagName}) is available on GitHub.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (targetRelease.apkDownloadUrl != null) {
                        Button(
                            onClick = { onDownload(targetRelease) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Download & Install", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                    } else {
                        Button(
                            onClick = { onOpenReleasePage(targetRelease.htmlUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open GitHub Release", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (targetRelease.htmlUrl.isNotBlank() && targetRelease.apkDownloadUrl != null) {
                            TextButton(
                                onClick = { onOpenReleasePage(targetRelease.htmlUrl) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("GitHub", color = adaptedAccent)
                            }
                        } else {
                            Spacer(Modifier.width(4.dp))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(
                                onClick = { onSkipVersion(targetRelease.tagName) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Skip")
                            }
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Later")
                            }
                        }
                    }
                }
            }

            is AppUpdateState.Error -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(semanticColors.statusWarningContainer)
                            .border(0.75.dp, semanticColors.statusWarning.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    ) {
                        Text(
                            text = updateState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = semanticColors.onStatusWarningContainer
                        )
                    }

                    val retryable = updateState.release
                    if (retryable != null && retryable.apkDownloadUrl != null) {
                        Button(
                            onClick = {
                                if (onRetryDownload != null) {
                                    onRetryDownload(retryable)
                                } else {
                                    onDownload(retryable)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(22.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Retry Download", style = MaterialTheme.typography.titleMediumEmphasized)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (retryable != null && retryable.htmlUrl.isNotBlank()) {
                            TextButton(
                                onClick = { onOpenReleasePage(retryable.htmlUrl) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Open GitHub", color = adaptedAccent)
                            }
                        } else {
                            Spacer(Modifier.width(4.dp))
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun ReleaseNotesBlock(
    lines: List<ReleaseNoteLine>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
            .border(0.75.dp, LocalCalarmColors.current.hairlineBorder, RoundedCornerShape(18.dp))
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        lines.forEach { line ->
            when (line) {
                is ReleaseNoteLine.Heading -> {
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                is ReleaseNoteLine.Bullet -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is ReleaseNoteLine.Paragraph -> {
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) {
        "%.1f MB".format(mb)
    } else {
        "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    }
}
