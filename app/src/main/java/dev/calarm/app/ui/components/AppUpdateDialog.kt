package dev.calarm.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.calarm.app.domain.update.AppReleaseInfo
import dev.calarm.app.domain.update.AppUpdateState
import dev.calarm.app.domain.update.AppVersionComparator
import dev.calarm.app.ui.theme.accessibleInkColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppUpdateDialog(
    updateState: AppUpdateState,
    onDownload: (AppReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onInstallApk: (String) -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val accent = MaterialTheme.colorScheme.primary
    val onAccent = accent.accessibleInkColor()

    val release: AppReleaseInfo = when (updateState) {
        is AppUpdateState.UpdateAvailable -> updateState.release
        is AppUpdateState.Downloading -> updateState.release
        is AppUpdateState.ReadyToInstall -> updateState.release
        else -> return
    }

    val titleText = when (updateState) {
        is AppUpdateState.Downloading -> "Downloading Update"
        is AppUpdateState.ReadyToInstall -> "Ready to Install"
        else -> "Update Available"
    }

    val headerIcon = when (updateState) {
        is AppUpdateState.ReadyToInstall -> Icons.Rounded.InstallMobile
        is AppUpdateState.Downloading -> Icons.Rounded.Download
        else -> Icons.Rounded.SystemUpdate
    }

    AlertDialog(
        onDismissRequest = {
            if (updateState !is AppUpdateState.Downloading) onDismiss()
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        icon = {
            Icon(
                imageVector = headerIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = titleText,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // Version pill + file size
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (release.apkSizeBytes > 0L) {
                        Text(
                            text = formatByteSize(release.apkSizeBytes),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                when (updateState) {
                    is AppUpdateState.Downloading -> {
                        val pct = (updateState.progress * 100f).roundToInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (updateState.totalBytes > 0L) {
                                LinearWavyProgressIndicator(
                                    progress = { updateState.progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = accent
                                )
                                Text(
                                    text = "$pct% · ${formatByteSize(updateState.downloadedBytes)} / ${formatByteSize(updateState.totalBytes)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                LinearWavyProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = accent
                                )
                                Text(
                                    text = "Downloaded ${formatByteSize(updateState.downloadedBytes)}…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is AppUpdateState.ReadyToInstall -> {
                        Text(
                            text = "The update package is downloaded and ready. Tap Install Now to open the Android installer.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    is AppUpdateState.UpdateAvailable -> {
                        if (release.releaseNotes.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                    .verticalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = release.releaseNotes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            Text(
                                text = "A new open-source release (${release.tagName}) is available on GitHub.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (updateState) {
                is AppUpdateState.UpdateAvailable -> {
                    if (release.apkDownloadUrl != null) {
                        Button(
                            onClick = { onDownload(release) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Download & Install", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = { onOpenReleasePage(release.htmlUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open GitHub", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallApk(updateState.apkPath) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent
                        )
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Install Now", fontWeight = FontWeight.Bold)
                    }
                }

                is AppUpdateState.Downloading -> {
                    TextButton(onClick = onCancelDownload) {
                        Text("Cancel")
                    }
                }

                else -> Unit
            }
        },
        dismissButton = {
            when (updateState) {
                is AppUpdateState.UpdateAvailable -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (release.htmlUrl.isNotBlank() && release.apkDownloadUrl != null) {
                            TextButton(onClick = { onOpenReleasePage(release.htmlUrl) }) {
                                Text("GitHub")
                            }
                        }
                        TextButton(onClick = { onSkipVersion(release.tagName) }) {
                            Text("Skip")
                        }
                        TextButton(onClick = onDismiss) {
                            Text("Later")
                        }
                    }
                }

                is AppUpdateState.ReadyToInstall -> {
                    TextButton(onClick = onDismiss) {
                        Text("Later")
                    }
                }

                else -> Unit
            }
        }
    )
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
